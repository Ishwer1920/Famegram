package com.example

import com.example.data.AiChatRepository
import com.example.data.AiStreamEvent
import com.example.data.AiTextTransport
import com.example.data.CharacterPersonalityConfig
import com.example.data.SanitizedHistoryTurn
import com.example.engine.CelebrityCatalog
import com.example.model.ChatMessage
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import java.net.UnknownHostException
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprehensive verification suite for the Gemini AI Chat Repair across 5 distinct AI characters
 * and all 10 required conversational & failure scenarios:
 *  1. Hello / initial greeting + gemini-3.8-flash primary model verification
 *  2. Personal questions (character bio, @handle, interests, traits, style, relationship tier)
 *  3. Questions about previous conversations (rolling memory retention + history recall)
 *  4. Gaming conversations (Kai Cenat persona)
 *  5. Music conversations (Badshah persona)
 *  6. Long conversations (24+ turns -> bounded sliding window + older-history digest)
 *  7. Multiple simultaneous conversations (parallel streams with zero cross-character leakage)
 *  8. Network failure (immediate honest error, never fabricated reply)
 *  9. API rate limits (429 fallback to gemini-3.5-flash-lite + honest error when all models exhausted)
 * 10. Empty AI response (streaming + unary blank -> honest error, never fabricated reply)
 */
class AiChatRepairTest {

    private data class RecordedRequest(
        val channel: String,
        val modelName: String,
        val systemPrompt: String,
        val history: List<SanitizedHistoryTurn>,
        val userMessage: String
    )

    private val testPlayer = PlayerProfile(
        username = "arjun_creates",
        displayName = "Arjun",
        category = "Entertainment",
        interests = listOf("Gaming", "Music", "Tech"),
        followerCount = 48_500L,
        reputation = 72L
    )

    private fun requirePersona(id: String): DirectoryPersona {
        val persona = CelebrityCatalog.findById(id)
        assertNotNull("Expected persona '$id' in CelebrityCatalog.DIRECTORY", persona)
        return persona!!
    }

    private val kaiCenat by lazy { requirePersona("celeb_kaicenat") }      // Character 1: Gaming / Streaming
    private val badshah by lazy { requirePersona("celeb_badshah") }        // Character 2: Music / Hip-Hop
    private val cristiano by lazy { requirePersona("celeb_cristiano") }    // Character 3: Sports / Fitness
    private val mkbhd by lazy { requirePersona("celeb_mkbhd") }            // Character 4: Tech / YouTube
    private val maya by lazy { requirePersona("bestfriend_maya") }         // Character 5: Best Friend

    @Test
    fun modelConfigurationUsesSupportedGemini3ModelsOnly() {
        assertTrue(AiChatRepository.PRIMARY_MODEL.startsWith("gemini-"))
        assertEquals("gemini-3.5-flash-lite", AiChatRepository.FALLBACK_MODEL)
        assertFalse(AiChatRepository.PRIMARY_MODEL.contains("2.5"))
        assertFalse(AiChatRepository.FALLBACK_MODEL.contains("2.5"))
    }

    // Scenario 1: Hello + streaming primary model (gemini-3.8-flash)
    @Test
    fun scenario01_helloGreetingStreamsFromGemini38Flash() = runTest {
        val recorded = CopyOnWriteArrayList<RecordedRequest>()
        val transport = object : AiTextTransport {
            override fun generateStream(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): Flow<String> = flow {
                recorded.add(RecordedRequest("stream", modelName, systemPrompt, history, userMessage))
                emit("Yo Arjun! ")
                emit("Good to see you on FameGram.")
            }

            override suspend fun generateUnary(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): String = error("Unary should not run when streaming succeeds")
        }

        val repo = AiChatRepository(transport = transport, retryDelayMs = 0L)
        val events = repo.streamPersonaReply(
            persona = maya,
            playerProfile = testPlayer,
            relationshipLevel = 65L,
            recentHistory = emptyList(),
            userMessage = "Hello!"
        ).toList()

        assertEquals(1, recorded.size)
        assertEquals(AiChatRepository.PRIMARY_MODEL, recorded.first().modelName)
        assertEquals("Hello!", recorded.first().userMessage)
        assertTrue(events.any { it is AiStreamEvent.Delta && it.accumulatedText == "Yo Arjun! " })
        val completed = events.last() as AiStreamEvent.Completed
        assertEquals("Yo Arjun! Good to see you on FameGram.", completed.finalText)
        assertEquals(AiChatRepository.PRIMARY_MODEL, completed.modelUsed)
    }

    // Scenario 2: Personal questions — all 5 characters have distinct personality configurations
    @Test
    fun scenario02_personalQuestionsInjectDistinctCharacterConfigsAcrossFiveCharacters() = runTest {
        val fiveCharacters = listOf(kaiCenat, badshah, cristiano, mkbhd, maya)
        val recordedPrompts = mutableMapOf<String, String>()

        val transport = object : AiTextTransport {
            override fun generateStream(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): Flow<String> = flow {
                emit("Staying true to my craft every day.")
            }

            override suspend fun generateUnary(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): String = ""
        }

        val repo = AiChatRepository(transport = transport, retryDelayMs = 0L)
        for (persona in fiveCharacters) {
            val config = CharacterPersonalityConfig.from(
                persona = persona,
                relationshipLevel = 42L,
                memorySummary = "User asked about daily routine with ${persona.name}"
            )
            val prompt = AiChatRepository.buildSystemPrompt(
                persona = persona,
                playerProfile = testPlayer,
                relationshipLevel = 42L,
                memorySummary = config.conversationMemory
            )
            recordedPrompts[persona.id] = prompt

            assertTrue("Prompt must include name", prompt.contains(persona.name))
            assertTrue("Prompt must include @username", prompt.contains("@${persona.handle}"))
            assertTrue("Prompt must include biography", prompt.contains(persona.bio))
            assertTrue("Prompt must include traits", prompt.contains(persona.personalityPrompt))
            assertTrue("Prompt must include style", prompt.contains(persona.communicationStyle))
            assertTrue("Prompt must include relationship score", prompt.contains("42/100"))
            persona.interests.forEach { interest ->
                assertTrue("Prompt must include interest '$interest'", prompt.contains(interest))
            }

            val events = repo.streamPersonaReply(
                persona = persona,
                playerProfile = testPlayer,
                relationshipLevel = 42L,
                recentHistory = emptyList(),
                userMessage = "What inspired your journey and how do you handle pressure?"
            ).toList()
            assertTrue(events.last() is AiStreamEvent.Completed)
        }

        // Every one of the 5 characters must produce a completely distinct personality prompt
        assertEquals(5, recordedPrompts.values.toSet().size)
    }

    // Scenario 3: Questions about previous conversations — rolling memory + history recall
    @Test
    fun scenario03_previousConversationMemoryPreservesFactsAcrossTurns() = runTest {
        val mem1 = AiChatRepository.updateConversationMemory(
            existingMemory = "",
            latestUserMessage = "I'm launching my midnight gaming reel from Mumbai next Friday!",
            latestAiReply = "Let's go! Mumbai late-night stream energy hits different."
        )
        val mem2 = AiChatRepository.updateConversationMemory(
            existingMemory = mem1,
            latestUserMessage = "Also bought a new Sony FX3 camera for the shoot.",
            latestAiReply = "FX3 low-light footage is going to look crisp."
        )

        // Both facts must remain preserved in rolling memory (not overwritten!)
        assertTrue(mem2.contains("Mumbai"))
        assertTrue(mem2.contains("Sony FX3"))
        assertTrue(mem2.length <= AiChatRepository.MAX_MEMORY_LENGTH)

        val history = listOf(
            ChatMessage(id = "m1", sender = "PLAYER", text = "I'm launching my midnight reel from Mumbai!"),
            ChatMessage(id = "m2", sender = "AI", text = "Mumbai late-night energy is unmatched."),
            ChatMessage(id = "m3", sender = "PLAYER", text = "Also picked up a Sony FX3 camera."),
            ChatMessage(id = "m4", sender = "AI", text = "FX3 low-light looks super crisp.")
        )

        var capturedReq: RecordedRequest? = null
        val transport = object : AiTextTransport {
            override fun generateStream(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): Flow<String> = flow {
                capturedReq = RecordedRequest("stream", modelName, systemPrompt, history, userMessage)
                emit("Of course! Your Mumbai shoot with the Sony FX3 is going to crush it.")
            }

            override suspend fun generateUnary(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): String = ""
        }

        val repo = AiChatRepository(transport = transport, retryDelayMs = 0L)
        val events = repo.streamPersonaReply(
            persona = mkbhd,
            playerProfile = testPlayer,
            relationshipLevel = 55L,
            recentHistory = history,
            userMessage = "Do you remember which camera and city I mentioned earlier?",
            memorySummary = mem2
        ).toList()

        assertTrue(events.last() is AiStreamEvent.Completed)
        val req = requireNotNull(capturedReq)
        assertTrue(req.systemPrompt.contains("Mumbai"))
        assertTrue(req.systemPrompt.contains("Sony FX3"))
        assertEquals(4, req.history.size)
        assertEquals(listOf("user", "model", "user", "model"), req.history.map { it.role })
    }

    // Scenario 4: Gaming conversations (Kai Cenat)
    @Test
    fun scenario04_gamingConversationUsesGamingCharacterContext() = runTest {
        var capturedPrompt = ""
        var capturedUserMsg = ""
        val transport = object : AiTextTransport {
            override fun generateStream(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): Flow<String> = flow {
                capturedPrompt = systemPrompt
                capturedUserMsg = userMessage
                emit("CHAT! A 24-hour Elden Ring marathon with squad co-op is pure cinema, let's run it!")
            }

            override suspend fun generateUnary(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): String = ""
        }

        val repo = AiChatRepository(transport = transport, retryDelayMs = 0L)
        val events = repo.streamPersonaReply(
            persona = kaiCenat,
            playerProfile = testPlayer,
            relationshipLevel = 50L,
            recentHistory = emptyList(),
            userMessage = "Should I do a 24-hour gaming marathon stream or speedrun boss fights?"
        ).toList()

        assertTrue(capturedPrompt.contains(kaiCenat.name))
        assertTrue(capturedPrompt.contains("Gaming", ignoreCase = true) || capturedPrompt.contains("Stream", ignoreCase = true))
        assertTrue(capturedUserMsg.contains("24-hour gaming marathon"))
        assertTrue(events.last() is AiStreamEvent.Completed)
    }

    // Scenario 5: Music conversations (Badshah)
    @Test
    fun scenario05_musicConversationUsesMusicCharacterContext() = runTest {
        var capturedPrompt = ""
        val transport = object : AiTextTransport {
            override fun generateStream(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): Flow<String> = flow {
                capturedPrompt = systemPrompt
                emit("Keep the 808 bounce tight and drop the hook in the first 7 seconds so reels replay it.")
            }

            override suspend fun generateUnary(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): String = ""
        }

        val repo = AiChatRepository(transport = transport, retryDelayMs = 0L)
        val events = repo.streamPersonaReply(
            persona = badshah,
            playerProfile = testPlayer,
            relationshipLevel = 48L,
            recentHistory = emptyList(),
            userMessage = "How should I structure the beat drop and chorus for my new hip-hop single?"
        ).toList()

        assertTrue(capturedPrompt.contains(badshah.name))
        assertTrue(capturedPrompt.contains("Music", ignoreCase = true) || capturedPrompt.contains("Hip-Hop", ignoreCase = true))
        assertFalse("Music persona prompt must not mention gaming persona", capturedPrompt.contains(kaiCenat.name))
        assertTrue(events.last() is AiStreamEvent.Completed)
    }

    // Scenario 6: Long conversations (24+ turns -> bounded sliding window + older-history digest)
    @Test
    fun scenario06_longConversationSummarizesOlderTurnsAndBoundsActiveWindow() = runTest {
        val longHistory = (1..14).flatMap { turn ->
            listOf(
                ChatMessage(
                    id = "p_$turn",
                    sender = "PLAYER",
                    text = if (turn == 2) "My dream goal is hitting 1M followers with fitness reels" else "Training update #$turn today!"
                ),
                ChatMessage(
                    id = "a_$turn",
                    sender = "AI",
                    text = if (turn == 2) "Discipline and daily consistency will get you to 1M." else "Keep pushing on session #$turn!"
                )
            )
        } // 28 total messages

        var capturedReq: RecordedRequest? = null
        val transport = object : AiTextTransport {
            override fun generateStream(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): Flow<String> = flow {
                capturedReq = RecordedRequest("stream", modelName, systemPrompt, history, userMessage)
                emit("Remember your 1M goal — consistency never lies.")
            }

            override suspend fun generateUnary(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): String = ""
        }

        val repo = AiChatRepository(transport = transport, retryDelayMs = 0L)
        val events = repo.streamPersonaReply(
            persona = cristiano,
            playerProfile = testPlayer,
            relationshipLevel = 70L,
            recentHistory = longHistory,
            userMessage = "I'm tired today, should I skip filming?"
        ).toList()

        assertTrue(events.last() is AiStreamEvent.Completed)
        val req = requireNotNull(capturedReq)
        // Active sliding window must stay bounded to <= MAX_HISTORY_MESSAGES (16) and alternate cleanly
        assertTrue(req.history.size <= AiChatRepository.MAX_HISTORY_MESSAGES)
        assertEquals("user", req.history.first().role)
        assertEquals("model", req.history.last().role)
        for (i in 1 until req.history.size) {
            assertNotEquals(req.history[i - 1].role, req.history[i].role)
        }
        // Older turns outside the 16-message window must be distilled into Earlier Conversation Summary
        assertTrue(req.systemPrompt.contains("Earlier Conversation Summary"))
        assertTrue(req.systemPrompt.contains("1M followers"))
    }

    // Scenario 7: Multiple simultaneous conversations without cross-character leakage
    @Test
    fun scenario07_multipleSimultaneousConversationsRemainStrictlyIsolated() = runTest {
        val requestsByMessage = CopyOnWriteArrayList<RecordedRequest>()
        val transport = object : AiTextTransport {
            override fun generateStream(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): Flow<String> = flow {
                requestsByMessage.add(RecordedRequest("stream", modelName, systemPrompt, history, userMessage))
                delay(15L)
                when {
                    systemPrompt.contains(kaiCenat.name) -> emit("KAI_REPLY: Twitch stream ready!")
                    systemPrompt.contains(badshah.name) -> emit("BADSHAH_REPLY: Studio beat locked!")
                    systemPrompt.contains(mkbhd.name) -> emit("MKBHD_REPLY: 8K RED camera rolling!")
                    else -> emit("UNKNOWN")
                }
            }

            override suspend fun generateUnary(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): String = ""
        }

        val repo = AiChatRepository(transport = transport, retryDelayMs = 0L)

        val kaiHistory = listOf(
            ChatMessage(id = "k1", sender = "PLAYER", text = "SECRET_KAI_VALORANT"),
            ChatMessage(id = "k2", sender = "AI", text = "Let's queue Valorant!")
        )
        val badshahHistory = listOf(
            ChatMessage(id = "b1", sender = "PLAYER", text = "SECRET_BADSHAH_BASSLINE"),
            ChatMessage(id = "b2", sender = "AI", text = "Heavy bassline incoming.")
        )
        val mkbhdHistory = listOf(
            ChatMessage(id = "t1", sender = "PLAYER", text = "SECRET_MKBHD_MATTE_BLACK"),
            ChatMessage(id = "t2", sender = "AI", text = "Matte black everything.")
        )

        val results = awaitAll(
            async {
                repo.streamPersonaReply(
                    persona = kaiCenat,
                    playerProfile = testPlayer,
                    recentHistory = kaiHistory,
                    userMessage = "Ready to stream?",
                    memorySummary = "MEMORY_KAI_ONLY"
                ).toList()
            },
            async {
                repo.streamPersonaReply(
                    persona = badshah,
                    playerProfile = testPlayer,
                    recentHistory = badshahHistory,
                    userMessage = "Ready for studio?",
                    memorySummary = "MEMORY_BADSHAH_ONLY"
                ).toList()
            },
            async {
                repo.streamPersonaReply(
                    persona = mkbhd,
                    playerProfile = testPlayer,
                    recentHistory = mkbhdHistory,
                    userMessage = "Ready for review?",
                    memorySummary = "MEMORY_MKBHD_ONLY"
                ).toList()
            }
        )

        assertEquals("KAI_REPLY: Twitch stream ready!", (results[0].last() as AiStreamEvent.Completed).finalText)
        assertEquals("BADSHAH_REPLY: Studio beat locked!", (results[1].last() as AiStreamEvent.Completed).finalText)
        assertEquals("MKBHD_REPLY: 8K RED camera rolling!", (results[2].last() as AiStreamEvent.Completed).finalText)

        // Verify zero history or memory bleed between characters
        val kaiReq = requestsByMessage.first { it.userMessage == "Ready to stream?" }
        val badshahReq = requestsByMessage.first { it.userMessage == "Ready for studio?" }
        val mkbhdReq = requestsByMessage.first { it.userMessage == "Ready for review?" }

        assertTrue(kaiReq.systemPrompt.contains("MEMORY_KAI_ONLY"))
        assertFalse(kaiReq.systemPrompt.contains("MEMORY_BADSHAH_ONLY"))
        assertTrue(kaiReq.history.any { it.text.contains("SECRET_KAI_VALORANT") })
        assertFalse(kaiReq.history.any { it.text.contains("SECRET_BADSHAH_BASSLINE") })

        assertTrue(badshahReq.systemPrompt.contains("MEMORY_BADSHAH_ONLY"))
        assertFalse(badshahReq.systemPrompt.contains("MEMORY_MKBHD_ONLY"))

        assertTrue(mkbhdReq.systemPrompt.contains("MEMORY_MKBHD_ONLY"))
        assertFalse(mkbhdReq.systemPrompt.contains("SECRET_KAI_VALORANT"))
    }

    // Scenario 8: Network failure — immediate fail-fast honest error, NEVER fabricated reply
    @Test
    fun scenario08_networkFailureEmitsHonestErrorWithoutFabricatedReply() = runTest {
        var calls = 0
        val offlineTransport = object : AiTextTransport {
            override fun generateStream(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): Flow<String> = flow {
                calls++
                throw UnknownHostException("Unable to resolve host \"firebasevertexai.googleapis.com\": No address associated with hostname")
            }

            override suspend fun generateUnary(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): String {
                calls++
                throw UnknownHostException("Unable to resolve host")
            }
        }

        val repo = AiChatRepository(transport = offlineTransport, retryDelayMs = 0L)
        val events = repo.streamPersonaReply(
            persona = cristiano,
            playerProfile = testPlayer,
            recentHistory = emptyList(),
            userMessage = "Hey Cristiano, how's training?"
        ).toList()

        // Must fail fast on hard offline error (1 attempt, no fabricated completion!)
        assertEquals(1, calls)
        assertFalse(events.any { it is AiStreamEvent.Completed })
        assertFalse(events.any { it is AiStreamEvent.Delta })
        val error = events.single() as AiStreamEvent.Error
        assertTrue(error.message.contains("No internet connection", ignoreCase = true))
        assertTrue(error.message.contains("Retry", ignoreCase = true))
    }

    // Scenario 9: API rate limits (429 / RESOURCE_EXHAUSTED)
    @Test
    fun scenario09_rateLimitFallsBackToGemini35FlashLiteAndReportsHonestErrorWhenExhausted() = runTest {
        // Part A: Primary gemini-3.8-flash hits 429 -> seamlessly falls back to gemini-3.5-flash-lite
        val attemptedModels = CopyOnWriteArrayList<String>()
        val fallbackTransport = object : AiTextTransport {
            override fun generateStream(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): Flow<String> = flow {
                attemptedModels.add(modelName)
                if (modelName == AiChatRepository.PRIMARY_MODEL) {
                    throw IllegalStateException("HTTP 429 RESOURCE_EXHAUSTED: Rate limit exceeded")
                }
                emit("Recovered cleanly on Flash-Lite!")
            }

            override suspend fun generateUnary(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): String {
                if (modelName == AiChatRepository.PRIMARY_MODEL) {
                    throw IllegalStateException("HTTP 429 RESOURCE_EXHAUSTED")
                }
                return "Recovered cleanly on Flash-Lite!"
            }
        }

        val fallbackRepo = AiChatRepository(transport = fallbackTransport, retryDelayMs = 0L)
        val fallbackEvents = fallbackRepo.streamPersonaReply(
            persona = maya,
            playerProfile = testPlayer,
            recentHistory = emptyList(),
            userMessage = "Are you free to collab tonight?"
        ).toList()

        assertTrue(attemptedModels.contains(AiChatRepository.PRIMARY_MODEL))
        assertTrue(attemptedModels.contains(AiChatRepository.FALLBACK_MODEL))
        val completed = fallbackEvents.last() as AiStreamEvent.Completed
        assertEquals("Recovered cleanly on Flash-Lite!", completed.finalText)
        assertEquals(AiChatRepository.FALLBACK_MODEL, completed.modelUsed)

        // Part B: Both primary and fallback hit 429 -> honest rate-limit error, never fabricated text
        val allRateLimitedTransport = object : AiTextTransport {
            override fun generateStream(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): Flow<String> = flow {
                throw IllegalStateException("429 RESOURCE_EXHAUSTED: quota exceeded")
            }

            override suspend fun generateUnary(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): String {
                throw IllegalStateException("429 RESOURCE_EXHAUSTED: quota exceeded")
            }
        }

        val exhaustedRepo = AiChatRepository(transport = allRateLimitedTransport, retryDelayMs = 0L)
        val exhaustedEvents = exhaustedRepo.streamPersonaReply(
            persona = maya,
            playerProfile = testPlayer,
            recentHistory = emptyList(),
            userMessage = "Hello again?"
        ).toList()

        assertFalse(exhaustedEvents.any { it is AiStreamEvent.Completed })
        val err = exhaustedEvents.single() as AiStreamEvent.Error
        assertTrue(err.message.contains("rate-limited", ignoreCase = true))
        assertTrue(err.message.contains("Retry", ignoreCase = true))
    }

    // Scenario 10: Empty AI response (both stream & unary return blank -> honest error, never fake reply)
    @Test
    fun scenario10_emptyAiResponseEmitsHonestErrorNeverFabricatedReply() = runTest {
        val emptyTransport = object : AiTextTransport {
            override fun generateStream(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): Flow<String> = flow {
                emit("   ")
            }

            override suspend fun generateUnary(
                modelName: String,
                systemPrompt: String,
                history: List<SanitizedHistoryTurn>,
                userMessage: String
            ): String = "   "
        }

        val repo = AiChatRepository(transport = emptyTransport, retryDelayMs = 0L)
        val events = repo.streamPersonaReply(
            persona = mkbhd,
            playerProfile = testPlayer,
            recentHistory = emptyList(),
            userMessage = "What do you think of the latest flagship phone?"
        ).toList()

        assertFalse(events.any { it is AiStreamEvent.Completed })
        val err = events.last() as AiStreamEvent.Error
        assertTrue(err.message.contains("empty response", ignoreCase = true))
        assertTrue(err.message.contains("Retry", ignoreCase = true))
    }
}
