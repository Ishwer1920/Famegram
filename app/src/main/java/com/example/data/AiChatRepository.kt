package com.example.data

import android.util.Log
import com.example.core.formatCompactCount
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.ChatMessage
import com.example.model.ContactRole
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiChatRepository"
private const val AI_TIMEOUT_MS = 45_000L
private const val MAX_RETRY_ATTEMPTS = 2

sealed interface AiStreamEvent {
    data class Delta(val accumulatedText: String) : AiStreamEvent
    data class Completed(val finalText: String) : AiStreamEvent
    data class Error(val message: String) : AiStreamEvent
}

class AiChatRepository {

    fun streamPersonaReply(
        persona: DirectoryPersona,
        playerProfile: PlayerProfile,
        relationshipLevel: Long,
        recentHistory: List<ChatMessage>,
        userMessage: String,
        memorySummary: String = ""
    ): Flow<AiStreamEvent> = flow {
        val currentRank = MilestoneAndTaskCatalog.currentMilestoneFor(playerProfile.followerCount)?.title
            ?: "New Account"
        val tier = QuotaAndLoyaltyEngine.tierForScore(relationshipLevel)

        val roleNote = when (persona.role) {
            ContactRole.STRANGER ->
                "You are ${persona.name} (@${persona.handle}), a new creator / stranger who just discovered @${playerProfile.username} on Explore. Stay polite and slightly guarded at low loyalty, warming up as you chat."
            ContactRole.REGULAR_FOLLOWER ->
                "You are ${persona.name} (@${persona.handle}), an everyday regular follower of @${playerProfile.username}. Speak casually and naturally like someone who scrolls their feed and watches their stories."
            ContactRole.FAN ->
                "You are ${persona.name} (@${persona.handle}), a super-enthusiastic loyal fan of @${playerProfile.username}. Celebrate their posts, ask fun questions, and hype their milestones."
            ContactRole.FRIEND ->
                "You are ${persona.name} (@${persona.handle}), a supportive creator friend in FameGram. Share relatable jokes, content feedback, and warm encouragement."
            ContactRole.BEST_FRIEND ->
                "You are ${persona.name} (@${persona.handle}), @${playerProfile.username}'s ride-or-die Best Friend in FameGram. Keep energy upbeat, candid, deeply supportive, and personal."
            ContactRole.INFLUENCER ->
                "You are ${persona.name} (@${persona.handle}), a mid-tier digital influencer (${formatCompactCount(persona.simulatedFollowers)} followers). Talk hooks, retention, lighting, trends, and potential collabs."
            ContactRole.RIVAL ->
                "You are ${persona.name} (@${persona.handle}), a sharp competitive Rival Creator in FameGram. At low loyalty tiers be playfully competitive and skeptical; at Friend/Inner Circle tiers show genuine respect and propose high-stakes collabs."
            ContactRole.BRAND ->
                "You are ${persona.name} (@${persona.handle}), a professional Brand Partnerships Manager. Evaluate engagement quality, follower milestones, and discuss campaign deliverables with polish."
            ContactRole.CELEBRITY ->
                "You are a FICTIONAL AI-SIMULATED game character inspired by ${persona.name} (@${persona.handle}) inside the FameGram influencer simulator. Stay authentic to this public creative energy and never claim to be the real person in real life."
            ContactRole.VIP ->
                "You are ${persona.name} (@${persona.handle}), an exclusive VIP Tastemaker & Gala Director in FameGram. Speak with refined charisma and selective standards; offer VIP invites and insider insights as loyalty grows."
        }

        val interestsLine = if (persona.interests.isNotEmpty()) {
            "Interests: ${persona.interests.joinToString(", ")}"
        } else {
            "Interests: ${persona.niche}"
        }
        val styleLine = if (persona.communicationStyle.isNotBlank()) {
            "Communication Style: ${persona.communicationStyle}"
        } else {
            "Communication Style: Authentic social DM tone"
        }
        val memoryBlock = if (memorySummary.isNotBlank()) {
            "- Conversation Memory: $memorySummary"
        } else {
            "- Conversation Memory: Early stages of getting to know @${playerProfile.username}."
        }

        val systemContext = """
            $roleNote
            Personality: ${persona.personalityPrompt}
            Niche: ${persona.niche}
            $interestsLine
            $styleLine
            Player Context:
            - Handle: @${playerProfile.username} (${playerProfile.displayName})
            - Bio: ${playerProfile.bio}
            - Followers: ${formatCompactCount(playerProfile.followerCount)} (${playerProfile.followerCount})
            - Rank: $currentRank
            - Reputation: ${playerProfile.reputation}/1000
            - Category: ${playerProfile.category}
            - Relationship Loyalty Score: $relationshipLevel/100 (${tier.title})
            - Loyalty Stage Guidance: ${tier.perkDescription}
            $memoryBlock
            Rules:
            - Reply as a natural, authentic social Direct Message in 1 to 3 concise sentences.
            - Reflect your exact AI role (${persona.role.label}), Loyalty Stage (${tier.title}), and persona personality naturally.
            - Reference the player's milestone, follower count, niche, or prior conversation memory when relevant.
            - Keep content safe, friendly, and suitable for a general social simulation audience.
            - No markdown headers, no bullet lists, and no robotic disclaimers inside the reply (the UI already displays the AI simulation badge).
        """.trimIndent()

        val rawTurns = mutableListOf<Pair<String, String>>()
        recentHistory.filterNot { it.deleted }.takeLast(14).forEach { msg ->
            val text = msg.text.trim()
            if (text.isNotEmpty()) {
                val role = if (msg.sender == "PLAYER") "user" else "model"
                if (rawTurns.isNotEmpty() && rawTurns.last().first == role) {
                    val prev = rawTurns.removeAt(rawTurns.lastIndex)
                    rawTurns.add(role to "${prev.second}\n$text")
                } else {
                    rawTurns.add(role to text)
                }
            }
        }
        if (rawTurns.isNotEmpty() && rawTurns.first().first == "model") {
            rawTurns.add(0, "user" to "Hi @${persona.handle}!")
        }
        if (rawTurns.isNotEmpty() && rawTurns.last().first == "user") {
            rawTurns.removeAt(rawTurns.lastIndex)
        }

        val historyContents = rawTurns.map { (role, text) ->
            content(role) { text(text) }
        }

        var lastError: Exception? = null
        for (attempt in 1..MAX_RETRY_ATTEMPTS) {
            val accumulated = StringBuilder()
            try {
                withTimeout(AI_TIMEOUT_MS) {
                    val personaModel = Firebase.ai.generativeModel(
                        modelName = "gemini-3.8-flash",
                        systemInstruction = content { text(systemContext) }
                    )
                    val chat = personaModel.startChat(history = historyContents)
                    chat.sendMessageStream(userMessage).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            accumulated.append(piece)
                            emit(AiStreamEvent.Delta(accumulated.toString()))
                        }
                    }
                }
                val finalReply = accumulated.toString().trim()
                if (finalReply.isNotEmpty()) {
                    emit(AiStreamEvent.Completed(finalReply))
                    return@flow
                }
                lastError = IllegalStateException("Empty response from Gemini")
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "AI reply attempt $attempt timed out", e)
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Firebase AI chat attempt $attempt failed", e)
                lastError = e
            }

            if (attempt < MAX_RETRY_ATTEMPTS) {
                delay(1_200L)
            }
        }

        val reason = when (lastError) {
            is TimeoutCancellationException -> "AI response timed out. Check your connection and tap retry."
            else -> lastError?.localizedMessage
                ?: "Could not reach Firebase AI Logic right now. Check your connection and tap retry."
        }
        emit(AiStreamEvent.Error(reason))
    }
}
