package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.CallSession
import com.example.model.ChatMessage
import com.example.model.GroupChatThread
import com.example.model.LiveChatMessage
import com.example.model.LiveStreamSession
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Modular Firestore repository for FameGram v4.0.0 real-time social features:
 * - Live Streaming sessions, signaling, moderation & live chat
 * - Voice & Video Call signaling (SDP/ICE) & call history
 * - Group Chats & Group Messages
 * - Post editing & Story Archive/Highlight/Poll updates
 */
class RealtimeSocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user mismatch." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- LIVE SESSIONS & LIVE CHAT ---

    fun observeLiveSessions(userId: String): Flow<List<LiveStreamSession>> = flow {
        val uid = requireUserId(userId)
        emitAll(
            userDoc(uid).collection("liveSessions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        LiveStreamSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeLiveChat(userId: String, sessionId: String): Flow<List<LiveChatMessage>> = flow {
        val uid = requireUserId(userId)
        emitAll(
            userDoc(uid).collection("liveSessions").document(sessionId).collection("chat")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(120)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        LiveChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun createLiveSession(userId: String, session: LiveStreamSession): Result<String> {
        var path = "users/$userId/liveSessions"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("liveSessions").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "profileId" to com.example.engine.ProfileIsolationEngine.normalizeProfileId(session.profileId).take(64),
                "hostUsername" to session.hostUsername.take(40),
                "hostDisplayName" to session.hostDisplayName.take(60),
                "hostAvatarKey" to session.hostAvatarKey.take(300),
                "title" to session.title.take(140),
                "category" to session.category.take(50),
                "audience" to session.audience,
                "coverMediaKey" to session.coverMediaKey.take(300),
                "status" to session.status,
                "cameraEnabled" to session.cameraEnabled,
                "micEnabled" to session.micEnabled,
                "usingFrontCamera" to session.usingFrontCamera,
                "viewerCount" to session.viewerCount.coerceAtLeast(0L),
                "simulatedViewerCount" to session.simulatedViewerCount.coerceAtLeast(0L),
                "likeCount" to session.likeCount.coerceAtLeast(0L),
                "guestRequestCount" to session.guestRequestCount.coerceAtLeast(0L),
                "guestHandles" to session.guestHandles.take(10),
                "mutedHandles" to session.mutedHandles.take(30),
                "transportMode" to session.transportMode,
                "signalingOffer" to session.signalingOffer.take(1500),
                "startedAtEpochMs" to session.startedAtEpochMs,
                "endedAtEpochMs" to session.endedAtEpochMs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLiveSession(
        userId: String,
        sessionId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId/liveSessions/$sessionId"
        return try {
            val uid = requireUserId(userId)
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).collection("liveSessions").document(sessionId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendLiveChatMessage(
        userId: String,
        sessionId: String,
        msg: LiveChatMessage
    ): Result<Unit> {
        val path = "users/$userId/liveSessions/$sessionId/chat"
        return try {
            val uid = requireUserId(userId)
            val payload = mapOf(
                "userId" to uid,
                "senderHandle" to msg.senderHandle.take(40),
                "senderName" to msg.senderName.take(60),
                "avatarColorHex" to msg.avatarColorHex.take(12),
                "text" to msg.text.take(300).ifBlank { "🔥" },
                "messageType" to msg.messageType,
                "isSimulatedAccount" to msg.isSimulatedAccount,
                "createdAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("liveSessions").document(sessionId).collection("chat")
                .add(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- VOICE & VIDEO CALL SIGNALING + HISTORY ---

    fun observeCallHistory(userId: String): Flow<List<CallSession>> = flow {
        val uid = requireUserId(userId)
        emitAll(
            userDoc(uid).collection("calls")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CallSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun createCallSession(userId: String, call: CallSession): Result<String> {
        var path = "users/$userId/calls"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("calls").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "peerId" to call.peerId.take(80),
                "peerName" to call.peerName.take(60),
                "peerHandle" to call.peerHandle.take(40),
                "peerAvatarHex" to call.peerAvatarHex.take(12),
                "callType" to call.callType,
                "direction" to call.direction,
                "status" to call.status,
                "durationSeconds" to call.durationSeconds.coerceAtLeast(0L),
                "sdpOffer" to call.sdpOffer.take(1500),
                "sdpAnswer" to call.sdpAnswer.take(1500),
                "transportMode" to call.transportMode,
                "isSimulatedPeer" to call.isSimulatedPeer,
                "startedAtEpochMs" to call.startedAtEpochMs,
                "endedAtEpochMs" to call.endedAtEpochMs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCallSession(
        userId: String,
        callId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId/calls/$callId"
        return try {
            val uid = requireUserId(userId)
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).collection("calls").document(callId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- GROUP CHATS ---

    fun observeGroupChats(userId: String): Flow<List<GroupChatThread>> = flow {
        val uid = requireUserId(userId)
        emitAll(
            userDoc(uid).collection("groupChats")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        GroupChatThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeGroupMessages(userId: String, groupId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId(userId)
        emitAll(
            userDoc(uid).collection("groupChats").document(groupId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun createGroupChat(userId: String, group: GroupChatThread): Result<String> {
        var path = "users/$userId/groupChats"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("groupChats").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to group.name.trim().take(60).ifBlank { "Creator Circle" },
                "avatarColorHex" to group.avatarColorHex.take(12),
                "adminUserId" to uid,
                "memberIds" to group.memberIds.take(30),
                "memberNames" to group.memberNames.take(30),
                "lastMessage" to group.lastMessage.take(200),
                "unreadCount" to 0L,
                "notificationsMuted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroupChat(
        userId: String,
        groupId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId/groupChats/$groupId"
        return try {
            val uid = requireUserId(userId)
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).collection("groupChats").document(groupId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendGroupMessage(
        userId: String,
        groupId: String,
        sender: String,
        senderName: String,
        text: String,
        messageType: String = "TEXT",
        mediaUri: String = "",
        voiceDurationSec: Long = 0L
    ): Result<Unit> {
        val path = "users/$userId/groupChats/$groupId/messages"
        return try {
            val uid = requireUserId(userId)
            val payload = mapOf(
                "userId" to uid,
                "sender" to sender,
                "senderName" to senderName.take(60),
                "text" to text.take(1000).ifBlank { "Shared update" },
                "messageType" to messageType,
                "mediaUri" to mediaUri.take(400),
                "voiceDurationSec" to voiceDurationSec.coerceIn(0L, 600L),
                "replyToText" to "",
                "reaction" to "",
                "edited" to false,
                "deleted" to false,
                "readReceipt" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val groupRef = userDoc(uid).collection("groupChats").document(groupId)
            groupRef.collection("messages").add(payload).await()
            groupRef.update(
                mapOf(
                    "lastMessage" to "$senderName: ${text.take(120)}",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- POST EDITING & STORY ARCHIVE/POLLS ---

    suspend fun editPostDetails(
        userId: String,
        postId: String,
        caption: String,
        location: String,
        altText: String,
        audience: String,
        commentsHidden: Boolean
    ): Result<Unit> {
        val path = "users/$userId/posts/$postId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("posts").document(postId).update(
                mapOf(
                    "caption" to caption.take(500),
                    "location" to location.take(80),
                    "altText" to altText.take(240),
                    "audience" to audience,
                    "commentsHidden" to commentsHidden,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStoryArchiveOrHighlight(
        userId: String,
        storyId: String,
        highlightTitle: String? = null,
        archived: Boolean? = null,
        pollVotes: List<Long>? = null
    ): Result<Unit> {
        val path = "users/$userId/stories/$storyId"
        return try {
            val uid = requireUserId(userId)
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            highlightTitle?.let { updates["highlightTitle"] = it.take(40) }
            archived?.let { updates["archived"] = it }
            pollVotes?.let { updates["pollVotes"] = it }
            userDoc(uid).collection("stories").document(storyId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
