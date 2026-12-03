package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AiCharacter
import com.example.model.AiCharacterValidator
import com.example.model.AiWorldCatalog
import com.example.model.UserAiCharacterState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository for FameGram AI World Stage 2:
 * - Observes configurable `ai_characters` (merged safely with [AiWorldCatalog.SEEDED_CHARACTERS] fallback)
 * - Observes per-user `users/{uid}/aiCharacterMemory/{characterId}` state (follow, mute, memory toggle, memory summary)
 * - Performs Follow/Unfollow, Mute/Unmute, Memory toggle, and Clear Conversation + Memory operations.
 */
class AiWorldRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing AI World.")
        check(uid == expectedUserId) { "Signed-in user mismatch." }
        return uid
    }

    private fun aiCharactersCol() = db.collection("ai_characters")

    private fun userAiMemoryCol(uid: String) =
        db.collection("users").document(uid).collection("aiCharacterMemory")

    fun observeAiCharacters(): Flow<List<AiCharacter>> {
        if (auth.currentUser == null) return flowOf(AiWorldCatalog.SEEDED_CHARACTERS)
        return aiCharactersCol()
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(
                    AiCharacter::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).filter {
                    it.status != "DISABLED" && AiCharacterValidator.validate(it).isValid
                }
                val remoteIds = remote.map { it.characterId }.toSet()
                (remote + AiWorldCatalog.SEEDED_CHARACTERS.filter { it.characterId !in remoteIds })
                    .sortedByDescending { it.followerCount }
            }
            .catch { emit(AiWorldCatalog.SEEDED_CHARACTERS) }
    }

    fun observeUserAiStates(userId: String): Flow<Map<String, UserAiCharacterState>> = flow {
        val uid = requireUserId(userId)
        emitAll(
            userAiMemoryCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserAiCharacterState::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.characterId }
                }
                .catch { emit(emptyMap()) }
        )
    }

    suspend fun setFollowAiCharacter(
        userId: String,
        characterId: String,
        followed: Boolean
    ): Result<Unit> {
        val path = "users/$userId/aiCharacterMemory/$characterId"
        return try {
            val uid = requireUserId(userId)
            require(characterId.isNotBlank()) { "Character ID required" }
            userAiMemoryCol(uid).document(characterId).set(
                mapOf(
                    "characterId" to characterId,
                    "userId" to uid,
                    "followed" to followed,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setMuteAiCharacter(
        userId: String,
        characterId: String,
        muted: Boolean
    ): Result<Unit> {
        val path = "users/$userId/aiCharacterMemory/$characterId"
        return try {
            val uid = requireUserId(userId)
            require(characterId.isNotBlank()) { "Character ID required" }
            userAiMemoryCol(uid).document(characterId).set(
                mapOf(
                    "characterId" to characterId,
                    "userId" to uid,
                    "muted" to muted,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setAiMemoryEnabled(
        userId: String,
        characterId: String,
        enabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId/aiCharacterMemory/$characterId"
        return try {
            val uid = requireUserId(userId)
            require(characterId.isNotBlank()) { "Character ID required" }
            userAiMemoryCol(uid).document(characterId).set(
                mapOf(
                    "characterId" to characterId,
                    "userId" to uid,
                    "memoryEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Clears persisted conversation messages, thread memory summary, and AI memory document
     * for [characterId] while preserving follow/mute status if present.
     */
    suspend fun clearConversationAndMemory(
        userId: String,
        characterId: String
    ): Result<Unit> {
        val path = "users/$userId/chats/$characterId"
        return try {
            val uid = requireUserId(userId)
            require(characterId.isNotBlank()) { "Character ID required" }

            val chatRef = db.collection("users").document(uid).collection("chats").document(characterId)
            val msgsSnap = chatRef.collection("messages").get().await()
            msgsSnap.documents.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            val chatSnap = chatRef.get().await()
            if (chatSnap.exists()) {
                chatRef.update(
                    mapOf(
                        "memorySummary" to "",
                        "lastMessage" to "Conversation cleared",
                        "unreadCount" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            userAiMemoryCol(uid).document(characterId).set(
                mapOf(
                    "characterId" to characterId,
                    "userId" to uid,
                    "memorySummary" to "",
                    "rememberedFacts" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
