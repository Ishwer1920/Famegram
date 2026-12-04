package com.example.data

import android.util.Log
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.ChatMessage
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val AI_CHAT_TAG = "FameGramAiChat"

sealed interface AiStreamEvent {
    data class Delta(val accumulatedText: String) : AiStreamEvent
    data class Completed(val finalText: String, val modelUsed: String = AiChatRepository.PRIMARY_MODEL) : AiStreamEvent
    data class Error(val message: String) : AiStreamEvent
}

data class SanitizedHistoryTurn(
    val role: String, // "user" or "model"
    val text: String
)

/**
 * Structured character personality profile passed into Gemini system instructions.
 * Ensures every AI character keeps a distinct voice, bio, interests, relationship tone,
 * and conversation-isolated memory.
 */
data class CharacterPersonalityConfig(
    val characterId: String,
    val name: String,
    val username: String,
    val roleLabel: String,
    val biography: String,
    val niche: String,
    val country: String,
    val interests: List<String>,
    val personalityTraits: String,
    val communicationStyle: String,
    val relationshipLevel: Long,
    val relationshipTierTitle: String,
    val relationshipTierDescription: String,
    val conversationMemory: String,
    val olderHistoryDigest: String
) {
    companion object {
        fun from(
            persona: DirectoryPersona,
            relationshipLevel: Long,
            memorySummary: String,
            olderHistoryDigest: String = ""
        ): CharacterPersonalityConfig {
            val clampedRel = relationshipLevel.coerceIn(0L, 100L)
            val tier = QuotaAndLoyaltyEngine.tierForScore(clampedRel)
            return CharacterPersonalityConfig(
                characterId = persona.id,
                name = persona.name,
                username = persona.handle,
                roleLabel = persona.role.label,
                biography = persona.bio.ifBlank { "${persona.role.label} in ${persona.niche}" },
                niche = persona.niche,
                country = persona.country,
                interests = persona.interests.ifEmpty { listOf(persona.niche, "Creator Culture") },
                personalityTraits = persona.personalityPrompt,
                communicationStyle = persona.communicationStyle,
                relationshipLevel = clampedRel,
                relationshipTierTitle = tier.title,
                relationshipTierDescription = tier.description,
                conversationMemory = memorySummary.trim(),
                olderHistoryDigest = olderHistoryDigest.trim()
            )
        }
    }
}

/**
 * Transport abstraction over Firebase AI Logic so production uses real `Firebase.ai`
 * with App Check while unit tests can deterministically exercise streaming, fallback,
 * rate limits, timeouts, network failures, empty responses, and multi-character isolation.
 */
interface AiTextTransport {
    fun generateStream(
        modelName: String,
        systemPrompt: String,
        history: List<SanitizedHistoryTurn>,
        userMessage: String
    ): Flow<String>

    suspend fun generateUnary(
        modelName: String,
        systemPrompt: String,
        history: List<SanitizedHistoryTurn>,
        userMessage: String
    ): String
}

/**
 * Default production transport backed by Firebase AI Logic (`Firebase.ai` + App Check).
 * Models are created lazily on first invocation — never eagerly at class construction time.
 */
class FirebaseAiTextTransport : AiTextTransport {

    private val aiClient by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
    }

    private fun createModel(modelName: String, systemPrompt: String) =
        aiClient.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPrompt) },
            generationConfig = generationConfig {
                temperature = 0.82f
                topP = 0.92f
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = if (modelName == AiChatRepository.FALLBACK_MODEL) {
                        ThinkingLevel.MINIMAL
                    } else {
                        ThinkingLevel.LOW
                    }
                }
            }
        )

    private fun toFirebaseHistory(history: List<SanitizedHistoryTurn>): List<Content> =
        history.map { turn ->
            content(role = turn.role) { text(turn.text) }
        }

    override fun generateStream(
        modelName: String,
        systemPrompt: String,
        history: List<SanitizedHistoryTurn>,
        userMessage: String
    ): Flow<String> = flow {
        val model = createModel(modelName, systemPrompt)
        val chat = model.startChat(history = toFirebaseHistory(history))
        chat.sendMessageStream(userMessage).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                emit(delta)
            }
        }
    }

    override suspend fun generateUnary(
        modelName: String,
        systemPrompt: String,
        history: List<SanitizedHistoryTurn>,
        userMessage: String
    ): String {
        val model = createModel(modelName, systemPrompt)
        val chat = model.startChat(history = toFirebaseHistory(history))
        val response = chat.sendMessage(userMessage)
        return response.text?.trim().orEmpty()
    }
}

/**
 * Production Gemini AI Chat Repository backed by Firebase AI Logic (`Firebase.ai` + App Check).
 *
 * Architecture:
 * 1. Primary conversational model: `gemini-3.8-flash` (supported Gemini 3.x Flash default).
 * 2. Optional lower-cost fallback model: `gemini-3.5-flash-lite` (supported Gemini 3.x Flash-Lite).
 * 3. Distinct character personality system instructions (name, @handle, bio, interests, traits,
 *    communication style, relationship tier, conversation-isolated memory & older-history summary).
 * 4. Strict alternating `user` -> `model` history sanitization (`sanitizeHistory`) so Gemini
 *    never receives invalid consecutive turns or duplicate trailing player prompts.
 * 5. Real-time streaming (`generateStream`) with automatic unary fallback, bounded timeout (45s),
 *    rate-limit backoff, cooperative `CancellationException` rethrow, and authentic error surfacing
 *    (NEVER fabricates fake AI replies).
 */
class AiChatRepository(
    private val transport: AiTextTransport = FirebaseAiTextTransport(),
    private val requestTimeoutMs: Long = DEFAULT_REQUEST_TIMEOUT_MS,
    private val retryDelayMs: Long = DEFAULT_RETRY_DELAY_MS
) {

    companion object {
        const val PRIMARY_MODEL = "gemini-4-hydrogen"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        const val DEFAULT_REQUEST_TIMEOUT_MS = 25_000L
        const val DEFAULT_RETRY_DELAY_MS = 750L
        const val MAX_HISTORY_MESSAGES = 16
        const val MAX_MEMORY_LENGTH = 380

        /**
         * Pure, unit-testable multi-turn history sanitizer.
         * Guarantees Gemini receives valid alternating `user` -> `model` turns ending in `model`
         * so the incoming `user` message never triggers `INVALID_ARGUMENT`.
         */
        fun sanitizeHistory(
            recentHistory: List<ChatMessage>,
            currentUserMessage: String
        ): List<SanitizedHistoryTurn> {
            val cleaned = recentHistory
                .filter { !it.deleted && it.text.isNotBlank() }
                .takeLast(MAX_HISTORY_MESSAGES)
                .toMutableList()

            val trimmedCurrent = currentUserMessage.trim()
            if (cleaned.isNotEmpty() &&
                cleaned.last().sender == "PLAYER" &&
                cleaned.last().text.trim() == trimmedCurrent
            ) {
                cleaned.removeAt(cleaned.lastIndex)
            }

            val merged = mutableListOf<SanitizedHistoryTurn>()
            for (msg in cleaned) {
                val role = if (msg.sender == "PLAYER") "user" else "model"
                val snippet = msg.text.trim().take(500)
                if (merged.isNotEmpty() && merged.last().role == role) {
                    val prev = merged.removeAt(merged.lastIndex)
                    merged.add(prev.copy(text = "${prev.text}\n$snippet".take(900)))
                } else {
                    merged.add(SanitizedHistoryTurn(role = role, text = snippet))
                }
            }

            while (merged.isNotEmpty() && merged.first().role != "user") {
                merged.removeAt(0)
            }
            while (merged.isNotEmpty() && merged.last().role == "user") {
                merged.removeAt(merged.lastIndex)
            }
            return merged
        }

        /**
         * Summarizes messages older than the active sliding window so long conversations
         * retain key player details, promises, and earlier topics without exceeding context budgets.
         */
        fun summarizeOlderHistory(fullHistory: List<ChatMessage>): String {
            val valid = fullHistory.filter { !it.deleted && it.text.isNotBlank() }
            if (valid.size <= MAX_HISTORY_MESSAGES) return ""
            val older = valid.dropLast(MAX_HISTORY_MESSAGES)
            val playerHighlights = older
                .filter { it.sender == "PLAYER" }
                .takeLast(5)
                .map { it.text.trim().replace(Regex("\\s+"), " ").take(70) }
            val aiHighlights = older
                .filter { it.sender != "PLAYER" }
                .takeLast(3)
                .map { it.text.trim().replace(Regex("\\s+"), " ").take(65) }

            val parts = buildList {
                if (playerHighlights.isNotEmpty()) {
                    add("User earlier mentioned: ${playerHighlights.joinToString("; ")}")
                }
                if (aiHighlights.isNotEmpty()) {
                    add("You earlier replied about: ${aiHighlights.joinToString("; ")}")
                }
            }
            return parts.joinToString(" | ").take(420)
        }

        /**
         * Updates the persistent per-conversation rolling memory stored in Firestore (`<= 380 chars`).
         * Preserves prior conversation highlights instead of overwriting everything with only the last turn.
         */
        fun updateConversationMemory(
            existingMemory: String,
            latestUserMessage: String,
            latestAiReply: String
        ): String {
            val cleanUser = latestUserMessage.trim().replace(Regex("\\s+"), " ").take(75)
            val cleanReply = latestAiReply.trim().replace(Regex("\\s+"), " ").take(65)
            val newEntry = "User: $cleanUser -> You: $cleanReply"

            val previousEntries = existingMemory
                .split(" || ")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .filterNot { it.equals(newEntry, ignoreCase = true) }

            val combined = (previousEntries + newEntry).toMutableList()
            while (combined.size > 1 && combined.joinToString(" || ").length > MAX_MEMORY_LENGTH) {
                combined.removeAt(0)
            }
            return combined.joinToString(" || ").take(MAX_MEMORY_LENGTH)
        }

        fun buildSystemPrompt(
            persona: DirectoryPersona,
            playerProfile: PlayerProfile,
            relationshipLevel: Long,
            memorySummary: String,
            olderHistoryDigest: String = "",
            extraContext: String = ""
        ): String {
            val config = CharacterPersonalityConfig.from(
                persona = persona,
                relationshipLevel = relationshipLevel,
                memorySummary = memorySummary,
                olderHistoryDigest = olderHistoryDigest
            )
            val interestsLine = if (playerProfile.interests.isNotEmpty()) {
                playerProfile.interests.joinToString(", ")
            } else {
                playerProfile.category
            }
            return buildString {
                appendLine("You are roleplaying as ${config.name} (@${config.username}) inside FameGram, a fictional social media & creator simulation app.")
                appendLine("Character Profile:")
                appendLine("- Name: ${config.name} | Username: @${config.username}")
                appendLine("- Role: ${config.roleLabel} | Niche: ${config.niche} | Country: ${config.country}")
                appendLine("- Biography: ${config.biography}")
                appendLine("- Interests: ${config.interests.joinToString(", ")}")
                appendLine("- Personality Traits: ${config.personalityTraits}")
                appendLine("- Communication Style: ${config.communicationStyle}")
                appendLine()
                appendLine("Creator You Are Messaging:")
                appendLine("- Name: ${playerProfile.displayName} (@${playerProfile.username})")
                appendLine("- Followers: ${playerProfile.followerCount} | Reputation: ${playerProfile.reputation}")
                appendLine("- Category: ${playerProfile.category} | User Interests: $interestsLine")
                appendLine("- Relationship With You: ${config.relationshipLevel}/100 (${config.relationshipTierTitle} — ${config.relationshipTierDescription})")
                if (config.conversationMemory.isNotBlank()) {
                    appendLine("- Saved Conversation Memory (strictly for @${config.username}): ${config.conversationMemory}")
                }
                if (config.olderHistoryDigest.isNotBlank()) {
                    appendLine("- Earlier Conversation Summary: ${config.olderHistoryDigest}")
                }
                if (extraContext.isNotBlank()) {
                    appendLine("- Current Context: ${extraContext.trim()}")
                }
                appendLine()
                appendLine("Strict Behavior Rules:")
                appendLine("1. Stay 100% in character as ${config.name} (@${config.username}) using your distinct voice, interests, and relationship tone.")
                appendLine("2. Actively remember and reference relevant details from this conversation's history and memory when helpful.")
                appendLine("3. Never mix in details from other characters or fabricate external real-world private contact.")
                appendLine("4. Keep replies natural, engaging, and concise (1 to 4 sentences) like authentic social media messages.")
                appendLine("5. Never output empty text, system metadata, or generic placeholder apologies.")
            }.trim()
        }

        fun humanReadableAiError(error: Throwable?): String {
            val raw = error?.message.orEmpty()
            return when {
                error is TimeoutCancellationException ||
                    raw.contains("timeout", ignoreCase = true) ||
                    raw.contains("Timed out", ignoreCase = true) ->
                    "AI response timed out. Tap Retry to resend your message."
                raw.contains("App Check", ignoreCase = true) || raw.contains("403") ->
                    "AI verification failed (App Check). Please check your connection and tap Retry."
                raw.contains("quota", ignoreCase = true) ||
                    raw.contains("429") ||
                    raw.contains("rate limit", ignoreCase = true) ||
                    raw.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ->
                    "AI service is temporarily rate-limited. Please wait a few seconds and tap Retry."
                raw.contains("Unable to resolve host", ignoreCase = true) ||
                    raw.contains("network", ignoreCase = true) ||
                    raw.contains("UnknownHost", ignoreCase = true) ||
                    raw.contains("ConnectException", ignoreCase = true) ||
                    raw.contains("offline", ignoreCase = true) ->
                    "No internet connection. Reconnect and tap Retry."
                raw.contains("no longer available", ignoreCase = true) ||
                    raw.contains("not found", ignoreCase = true) ||
                    raw.contains("404") ->
                    "AI model temporarily unavailable. Please tap Retry."
                raw.contains("empty response", ignoreCase = true) ->
                    "AI returned an empty response. Tap Retry to try again."
                raw.isNotBlank() ->
                    "AI could not respond right now: ${raw.take(120)}"
                else ->
                    "AI could not generate a reply right now. Please tap Retry."
            }
        }
    }

    fun streamPersonaReply(
        persona: DirectoryPersona,
        playerProfile: PlayerProfile,
        relationshipLevel: Long = 15L,
        recentHistory: List<ChatMessage>,
        userMessage: String,
        memorySummary: String = "",
        preferLiteModel: Boolean = false,
        extraContext: String = ""
    ): Flow<AiStreamEvent> = flow {
        val cleanPrompt = userMessage.trim()
        if (cleanPrompt.isEmpty()) {
            emit(AiStreamEvent.Error("Cannot send an empty message."))
            return@flow
        }

        val olderDigest = summarizeOlderHistory(recentHistory)
        val systemPrompt = buildSystemPrompt(
            persona = persona,
            playerProfile = playerProfile,
            relationshipLevel = relationshipLevel,
            memorySummary = memorySummary,
            olderHistoryDigest = olderDigest,
            extraContext = extraContext
        )
        val sanitizedTurns = sanitizeHistory(recentHistory, cleanPrompt)

        val modelsToTry = if (preferLiteModel) {
            listOf(FALLBACK_MODEL, PRIMARY_MODEL)
        } else {
            listOf(PRIMARY_MODEL, FALLBACK_MODEL)
        }

        var lastError: Throwable? = null

        for (modelName in modelsToTry) {
            val activeTimeoutMs = if (modelName == FALLBACK_MODEL) {
                maxOf(requestTimeoutMs, FALLBACK_TIMEOUT_MS)
            } else {
                requestTimeoutMs.coerceAtMost(PRIMARY_TIMEOUT_MS)
            }
            for (attempt in 0..1) {
                try {
                    val buffer = StringBuilder()
                    var streamSucceeded = false

                    // 1. Primary path: real-time streaming response
                    try {
                        withTimeout(activeTimeoutMs) {
                            transport.generateStream(
                                modelName = modelName,
                                systemPrompt = systemPrompt,
                                history = sanitizedTurns,
                                userMessage = cleanPrompt
                            ).collect { delta ->
                                if (delta.isNotEmpty()) {
                                    buffer.append(delta)
                                    emit(AiStreamEvent.Delta(buffer.toString()))
                                }
                            }
                        }
                        if (buffer.isNotBlank()) {
                            streamSucceeded = true
                        }
                    } catch (streamEx: TimeoutCancellationException) {
                        safeLogW("Stream timed out on $modelName attempt $attempt")
                        if (buffer.isNotBlank()) {
                            streamSucceeded = true
                        } else {
                            lastError = streamEx
                        }
                    } catch (streamEx: CancellationException) {
                        throw streamEx
                    } catch (streamEx: Exception) {
                        safeLogW("Stream failed on $modelName attempt $attempt: ${streamEx.message}")
                        if (buffer.isNotBlank()) {
                            streamSucceeded = true
                        } else {
                            lastError = streamEx
                        }
                    }

                    // 2. Automatic unary fallback if streaming returned empty or errored before emitting text
                    if (!streamSucceeded && !isNonRetryableNetworkOrAuthFailure(lastError)) {
                        try {
                            val finalUnary = withTimeout(requestTimeoutMs) {
                                transport.generateUnary(
                                    modelName = modelName,
                                    systemPrompt = systemPrompt,
                                    history = sanitizedTurns,
                                    userMessage = cleanPrompt
                                )
                            }.trim()
                            if (finalUnary.isNotEmpty()) {
                                buffer.clear()
                                buffer.append(finalUnary)
                                emit(AiStreamEvent.Delta(finalUnary))
                                streamSucceeded = true
                            } else if (lastError == null) {
                                lastError = IllegalStateException("Model $modelName returned an empty response.")
                            }
                        } catch (unaryEx: TimeoutCancellationException) {
                            lastError = unaryEx
                            safeLogW("Unary fallback timed out on $modelName attempt $attempt")
                        } catch (unaryEx: CancellationException) {
                            throw unaryEx
                        } catch (unaryEx: Exception) {
                            lastError = unaryEx
                            safeLogW("Unary fallback failed on $modelName attempt $attempt: ${unaryEx.message}")
                        }
                    }

                    if (streamSucceeded && buffer.isNotBlank()) {
                        emit(AiStreamEvent.Completed(buffer.toString().trim(), modelUsed = modelName))
                        return@flow
                    }

                    // If we hit a hard network/auth error, don't waste cycles retrying the same offline path
                    if (isNonRetryableNetworkOrAuthFailure(lastError)) {
                        emit(AiStreamEvent.Error(humanReadableAiError(lastError)))
                        return@flow
                    }

                    if (attempt == 0 && retryDelayMs > 0L) {
                        val backoff = if (isRateLimitError(lastError)) retryDelayMs * 2 else retryDelayMs
                        delay(backoff)
                    }
                } catch (e: TimeoutCancellationException) {
                    lastError = e
                    safeLogE("Gemini timed out ($modelName attempt $attempt)", e)
                    if (attempt == 0 && retryDelayMs > 0L) delay(retryDelayMs)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    safeLogE("Gemini call failed ($modelName attempt $attempt): ${e.message}", e)
                    if (isNonRetryableNetworkOrAuthFailure(e)) {
                        emit(AiStreamEvent.Error(humanReadableAiError(e)))
                        return@flow
                    }
                    if (attempt == 0 && retryDelayMs > 0L) {
                        val backoff = if (isRateLimitError(e)) retryDelayMs * 2 else retryDelayMs
                        delay(backoff)
                    }
                }
            }
        }

        emit(AiStreamEvent.Error(humanReadableAiError(lastError)))
    }

    /**
     * Generates a short, authentic, personality-aligned post caption for an AI creator
     * using the centralized Firebase AI Logic transport (bounded single-shot with failover).
     */
    suspend fun generateAiCreatorPostCaption(
        persona: DirectoryPersona,
        topic: String,
        mediaType: String
    ): Result<String> {
        val systemPrompt = buildString {
            appendLine("You are ${persona.name} (@${persona.handle}), a fictional AI creator in ${persona.niche}.")
            appendLine("Personality: ${persona.personalityPrompt}")
            appendLine("Style: ${persona.communicationStyle}")
            appendLine("Write one natural, engaging 1-2 sentence social media caption for a $mediaType post about: $topic.")
            appendLine("Avoid clichés, avoid excessive emojis, never impersonate real private individuals.")
        }.trim()
        val prompt = "Write a fresh $mediaType caption matching your niche (${persona.niche}) on the topic: $topic."
        for (modelName in listOf(PRIMARY_MODEL, FALLBACK_MODEL)) {
            val timeout = if (modelName == FALLBACK_MODEL) FALLBACK_TIMEOUT_MS else PRIMARY_TIMEOUT_MS
            try {
                val reply = withTimeout(timeout) {
                    transport.generateUnary(
                        modelName = modelName,
                        systemPrompt = systemPrompt,
                        history = emptyList(),
                        userMessage = prompt
                    )
                }.trim()
                if (reply.isNotBlank()) return Result.success(reply.take(300))
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (isNonRetryableNetworkOrAuthFailure(e)) return Result.failure(e)
            }
        }
        return Result.failure(IllegalStateException("Unable to generate AI creator caption right now."))
    }

    private fun safeLogW(message: String) {
        try {
            Log.w(AI_CHAT_TAG, message)
        } catch (_: RuntimeException) {
            // Running inside a plain JVM unit test without mocked android.util.Log
        }
    }

    private fun safeLogE(message: String, error: Throwable) {
        try {
            Log.e(AI_CHAT_TAG, message, error)
        } catch (_: RuntimeException) {
            // Running inside a plain JVM unit test without mocked android.util.Log
        }
    }

    private fun isRateLimitError(error: Throwable?): Boolean {
        val raw = error?.message.orEmpty()
        return raw.contains("429") ||
            raw.contains("rate limit", ignoreCase = true) ||
            raw.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
            raw.contains("quota", ignoreCase = true)
    }

    private fun isNonRetryableNetworkOrAuthFailure(error: Throwable?): Boolean {
        val raw = error?.message.orEmpty()
        return raw.contains("Unable to resolve host", ignoreCase = true) ||
            raw.contains("UnknownHost", ignoreCase = true) ||
            raw.contains("ConnectException", ignoreCase = true) ||
            raw.contains("App Check", ignoreCase = true) ||
            raw.contains("403")
    }
}
