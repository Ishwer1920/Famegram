package com.example.data

import android.util.Log
import com.example.core.formatCompactCount
import com.example.engine.MilestoneAndTaskCatalog
import com.example.model.ChatMessage
import com.example.model.ContactRole
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiChatRepository"

sealed interface AiStreamEvent {
    data class Delta(val accumulatedText: String) : AiStreamEvent
    data class Completed(val finalText: String) : AiStreamEvent
    data class Error(val message: String) : AiStreamEvent
}

class AiChatRepository {

    // Lazily initialized so Firebase.ai is only evaluated after App Check setup & upon first inference
    private val model by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-3.8-flash")
    }

    fun streamPersonaReply(
        persona: DirectoryPersona,
        playerProfile: PlayerProfile,
        relationshipLevel: Long,
        recentHistory: List<ChatMessage>,
        userMessage: String
    ): Flow<AiStreamEvent> = flow {
        val currentRank = MilestoneAndTaskCatalog.currentMilestoneFor(playerProfile.followerCount)?.title
            ?: "New Account"
        val roleNote = if (persona.role == ContactRole.CELEBRITY) {
            "You are a FICTIONAL AI-SIMULATED game character inspired by ${persona.name} (@${persona.handle}) inside the FameGram influencer simulator game. Stay warm, authentic to this public creative vibe, and never claim to be the real person in real life."
        } else {
            "You are ${persona.name} (@${persona.handle}), a ${persona.role.label} in the FameGram influencer simulator game."
        }

        val relationshipContext = when {
            relationshipLevel >= 70 -> "Close creative ally / inner circle (Level $relationshipLevel/100). Be enthusiastic and open to big collaborations."
            relationshipLevel >= 35 -> "Warm friendly connection (Level $relationshipLevel/100). Be encouraging, conversational, and discuss trends or collabs."
            else -> "New acquaintance (Level $relationshipLevel/100). Be polite, concise, and react realistically to the player's current follower count."
        }

        val systemContext = """
            $roleNote
            Personality: ${persona.personalityPrompt}
            Niche: ${persona.niche}
            Player Context:
            - Handle: @${playerProfile.username} (${playerProfile.displayName})
            - Followers: ${formatCompactCount(playerProfile.followerCount)} (${playerProfile.followerCount})
            - Rank: $currentRank
            - Reputation: ${playerProfile.reputation}/1000
            - Category: ${playerProfile.category}
            - Relationship Status: $relationshipContext
            Rules:
            - Reply as a natural, authentic Instagram-style Direct Message in 1 to 3 short sentences.
            - Reference the player's milestone, follower count, niche, or message naturally when relevant.
            - No markdown headers, no bullet lists, no robotic disclaimers inside the reply text (the UI already displays the simulation badge).
        """.trimIndent()

        val rawTurns = mutableListOf<Pair<String, String>>()
        recentHistory.takeLast(12).forEach { msg ->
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
        // Gemini chat history must start with "user" and end with "model" before sendMessageStream(userMessage)
        if (rawTurns.isNotEmpty() && rawTurns.first().first == "model") {
            rawTurns.add(0, "user" to "Hi @${persona.handle}!")
        }
        if (rawTurns.isNotEmpty() && rawTurns.last().first == "user") {
            rawTurns.removeAt(rawTurns.lastIndex)
        }

        val historyContents = rawTurns.map { (role, text) ->
            content(role) { text(text) }
        }

        val accumulated = StringBuilder()
        try {
            withTimeout(60_000L) {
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
            } else {
                emit(AiStreamEvent.Error("AI returned an empty reply. Tap retry to send again."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI reply generation timed out", e)
            emit(AiStreamEvent.Error("AI response timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI chat generation failed", e)
            emit(
                AiStreamEvent.Error(
                    e.localizedMessage ?: "Failed to reach Firebase AI Logic. Check connection and try again."
                )
            )
        }
    }
}
