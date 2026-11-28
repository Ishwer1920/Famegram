package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.engine.AccessCodeGrant
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.AppNotification
import com.example.model.BrandSponsorship
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.CoinTransaction
import com.example.model.CollaborationInvite
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.NotificationPreferences
import com.example.model.PlayerProfile
import com.example.model.SimulatedFollower
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- REALTIME OBSERVATION FLOWS ---

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlayerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.GET, path, uid) }
        )
    }

    fun observePosts(userId: String): Flow<List<CreatorPost>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/posts"
        emitAll(
            userDoc(uid).collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CreatorPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeStories(userId: String): Flow<List<CreatorStory>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/stories"
        emitAll(
            userDoc(uid).collection("stories")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CreatorStory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeFollowers(userId: String): Flow<List<SimulatedFollower>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/followers"
        emitAll(
            userDoc(uid).collection("followers")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(120)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SimulatedFollower::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeChats(userId: String): Flow<List<ChatThread>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/chats"
        emitAll(
            userDoc(uid).collection("chats")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeChatMessages(userId: String, contactId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/chats/$contactId/messages"
        emitAll(
            userDoc(uid).collection("chats").document(contactId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeSponsorships(userId: String): Flow<List<BrandSponsorship>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/sponsorships"
        emitAll(
            userDoc(uid).collection("sponsorships")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        BrandSponsorship::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeTransactions(userId: String): Flow<List<CoinTransaction>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            userDoc(uid).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CoinTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/notifications"
        emitAll(
            userDoc(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AppNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeCollaborations(userId: String): Flow<List<CollaborationInvite>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/collaborations"
        emitAll(
            userDoc(uid).collection("collaborations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CollaborationInvite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeNotificationPreferences(userId: String): Flow<NotificationPreferences> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/preferences/notifications"
        emitAll(
            userDoc(uid).collection("preferences").document("notifications")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            NotificationPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: NotificationPreferences(userId = uid)
                    } else {
                        NotificationPreferences(userId = uid)
                    }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.GET, path, uid) }
        )
    }

    private fun logFlowErrorAndRethrow(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- PROFILE MUTATIONS ---

    suspend fun ensureProfileInitialized(
        userId: String,
        defaultDisplayName: String,
        defaultUsername: String
    ): Result<Boolean> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            if (snap.exists()) {
                return Result.success(false)
            }
            val cleanHandle = defaultUsername
                .lowercase()
                .replace(Regex("[^a-z0-9._]"), "")
                .take(26)
                .let { if (it.length < 3) "creator_${uid.take(6).lowercase()}" else it }
            val cleanName = defaultDisplayName.trim().ifBlank { "New Creator" }.take(50)

            val payload = mapOf(
                "userId" to uid,
                "username" to cleanHandle,
                "displayName" to cleanName,
                "bio" to "Starting from 0 followers. Building my creator story.",
                "website" to "",
                "category" to "Digital Creator",
                "avatarPreset" to "preset_studio",
                "coverBannerPreset" to "preset_travel",
                "profileTheme" to "SUNSET",
                "profileLayout" to "GRID",
                "darkMode" to true,
                "followerCount" to 0L,
                "purchasedFollowers" to 0L,
                "followingCount" to 0L,
                "coins" to 0L,
                "reputation" to 10L,
                "sandboxUnlimited" to false,
                "sandboxPurchaseState" to "NONE",
                "sandboxSource" to "NONE",
                "sandboxExpiresAtEpochMs" to 0L,
                "sandboxPurchaseToken" to "",
                "isPremium" to false,
                "premiumPurchaseState" to "NONE",
                "premiumSubscriptionStatus" to "NONE",
                "premiumSource" to "NONE",
                "premiumExpiresAtEpochMs" to 0L,
                "premiumAutoRenewing" to false,
                "premiumPurchaseToken" to "",
                "lastWorldSyncEpochMs" to System.currentTimeMillis(),
                "worldSpeedMultiplier" to 1L,
                "verifiedBadge" to false,
                "creatorBadgeTier" to "NONE",
                "totalLikes" to 0L,
                "totalComments" to 0L,
                "totalShares" to 0L,
                "totalReach" to 0L,
                "totalReelViews" to 0L,
                "totalStoryViews" to 0L,
                "dailyLoginStreak" to 0L,
                "lastLoginDayKey" to "",
                "followingIds" to emptyList<String>(),
                "completedTaskIds" to emptyList<String>(),
                "unlockedMilestoneIds" to emptyList<String>(),
                "highlights" to emptyList<String>(),
                "growthHistory" to listOf(0L),
                "quotaDmTimestamps" to emptyList<Long>(),
                "quotaPostTimestamps" to emptyList<Long>(),
                "quotaStoryTimestamps" to emptyList<Long>(),
                "quotaLikeTimestamps" to emptyList<Long>(),
                "quotaCommentTimestamps" to emptyList<Long>(),
                "savedDirectoryPostIds" to emptyList<String>(),
                "blockedAccountIds" to emptyList<String>(),
                "reportedContentIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).set(payload).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileCustomization(
        userId: String,
        fields: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGameplayStats(
        userId: String,
        fields: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlockUnlimitedSandbox(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).update(
                mapOf(
                    "sandboxUnlimited" to true,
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

    /**
     * Zero-trust Google Play monthly subscription handoff:
     * Records ONLY the pending subscription token so a trusted backend validates it via
     * Google Play Developer API (`purchases.subscriptionsv2.get`) before setting `isPremium = true`.
     */
    suspend fun submitMonthlySubscriptionForVerification(
        userId: String,
        purchaseToken: String,
        autoRenewing: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).update(
                mapOf(
                    "premiumPurchaseState" to "PENDING_VERIFICATION",
                    "premiumSubscriptionStatus" to "PENDING_VERIFICATION",
                    "premiumSource" to "PLAY_SUBSCRIPTION",
                    "premiumAutoRenewing" to autoRenewing,
                    "premiumPurchaseToken" to purchaseToken.take(500),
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

    /**
     * Zero-trust Google Play one-time Sandbox purchase handoff (`famegram_sandbox_lifetime`, ₹99 INR).
     * Strictly separate from FameGram Premium (`famegram_premium_monthly`).
     */
    suspend fun submitSandboxLifetimeForVerification(
        userId: String,
        purchaseToken: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).update(
                mapOf(
                    "sandboxPurchaseState" to "PENDING_VERIFICATION",
                    "sandboxSource" to "PLAY_INAPP",
                    "sandboxPurchaseToken" to purchaseToken.take(500),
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

    /**
     * Development-build unified access code redemption supporting all 3 official codes:
     * - `wasted` -> Lifetime Premium + Lifetime Sandbox
     * - `12345`  -> Sandbox for 1 year
     * - `1234`   -> Premium for 1 month
     * Only invoked when `BuildConfig.DEBUG == true`; production builds require server-side verification.
     */
    suspend fun redeemDevAccessCode(
        userId: String,
        grant: AccessCodeGrant,
        nowMs: Long = System.currentTimeMillis()
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val updates: Map<String, Any> = when (grant) {
                AccessCodeGrant.LIFETIME_ALL -> mapOf(
                    "isPremium" to true,
                    "premiumPurchaseState" to "VERIFIED",
                    "premiumSubscriptionStatus" to "ACTIVE",
                    "premiumSource" to "ACCESS_CODE",
                    "premiumExpiresAtEpochMs" to 0L,
                    "premiumAutoRenewing" to false,
                    "sandboxUnlimited" to true,
                    "sandboxPurchaseState" to "VERIFIED",
                    "sandboxSource" to "ACCESS_CODE",
                    "sandboxExpiresAtEpochMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                AccessCodeGrant.SANDBOX_ONE_YEAR -> mapOf(
                    "sandboxUnlimited" to true,
                    "sandboxPurchaseState" to "VERIFIED",
                    "sandboxSource" to "ACCESS_CODE",
                    "sandboxExpiresAtEpochMs" to (nowMs + QuotaAndLoyaltyEngine.SANDBOX_ONE_YEAR_DURATION_MS),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                AccessCodeGrant.PREMIUM_ONE_MONTH -> mapOf(
                    "isPremium" to true,
                    "premiumPurchaseState" to "VERIFIED",
                    "premiumSubscriptionStatus" to "ACTIVE",
                    "premiumSource" to "ACCESS_CODE",
                    "premiumExpiresAtEpochMs" to (nowMs + QuotaAndLoyaltyEngine.PREMIUM_SUBSCRIPTION_DURATION_MS),
                    "premiumAutoRenewing" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Legacy helper preserved for backwards compatibility.
     */
    suspend fun redeemDevPremiumAccessCode(
        userId: String,
        expiresAtEpochMs: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).update(
                mapOf(
                    "isPremium" to true,
                    "premiumPurchaseState" to "VERIFIED",
                    "premiumSubscriptionStatus" to "ACTIVE",
                    "premiumSource" to "ACCESS_CODE",
                    "premiumExpiresAtEpochMs" to expiresAtEpochMs,
                    "premiumAutoRenewing" to false,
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

    suspend fun updateQuotaTimestamps(
        userId: String,
        fieldKey: String,
        timestamps: List<Long>
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).update(
                mapOf(
                    fieldKey to timestamps,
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

    suspend fun updateSafetyAndSavedState(
        userId: String,
        fields: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val doc = userDoc(uid)
            // Delete chats and nested messages first
            val chatsSnap = doc.collection("chats").get().await()
            for (chatDoc in chatsSnap.documents) {
                val msgsSnap = chatDoc.reference.collection("messages").get().await()
                msgsSnap.documents.chunked(200).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
                chatDoc.reference.delete().await()
            }
            val subcollections = listOf(
                "posts",
                "stories",
                "followers",
                "sponsorships",
                "collaborations",
                "transactions",
                "notifications",
                "fcmTokens",
                "preferences",
                "liveSessions",
                "calls",
                "groupChats"
            )
            for (sub in subcollections) {
                val snap = doc.collection(sub).get().await()
                snap.documents.chunked(200).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            doc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- POSTS ---

    suspend fun createPost(userId: String, post: CreatorPost): Result<String> {
        var path = "users/$userId/posts"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("posts").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "mediaType" to post.mediaType,
                "mediaKey" to post.mediaKey.take(300).ifBlank { "preset_lifestyle" },
                "mediaKeys" to post.mediaKeys.take(10),
                "videoUrl" to post.videoUrl.take(500),
                "caption" to post.caption.take(500),
                "altText" to post.altText.take(240),
                "audience" to post.audience,
                "filterPreset" to post.filterPreset.take(30),
                "brightnessAdj" to post.brightnessAdj,
                "contrastAdj" to post.contrastAdj,
                "saturationAdj" to post.saturationAdj,
                "trimStartSec" to post.trimStartSec.coerceIn(0L, 600L),
                "trimEndSec" to post.trimEndSec.coerceIn(0L, 600L),
                "scheduledForEpochMs" to post.scheduledForEpochMs.coerceAtLeast(0L),
                "status" to post.status,
                "hashtags" to post.hashtags.take(15),
                "location" to post.location.take(80),
                "taggedUsers" to post.taggedUsers.take(10),
                "audioTrack" to post.audioTrack.take(100),
                "qualityScore" to post.qualityScore.coerceIn(1L, 100L),
                "viralBoost" to post.viralBoost,
                "likesCount" to post.likesCount.coerceAtLeast(0L),
                "commentsCount" to post.commentsCount.coerceAtLeast(0L),
                "sharesCount" to post.sharesCount.coerceAtLeast(0L),
                "savesCount" to post.savesCount.coerceAtLeast(0L),
                "viewsCount" to post.viewsCount.coerceAtLeast(0L),
                "avgWatchSeconds" to post.avgWatchSeconds.coerceIn(0L, 600L),
                "completionRatePct" to post.completionRatePct.coerceIn(0L, 100L),
                "likedByPlayer" to post.likedByPlayer,
                "savedByPlayer" to post.savedByPlayer,
                "commentsHidden" to post.commentsHidden,
                "sponsoredBrand" to post.sponsoredBrand.take(80),
                "sampleComments" to post.sampleComments.take(20),
                "targetLikes" to post.targetLikes.coerceAtLeast(0L),
                "targetComments" to post.targetComments.coerceAtLeast(0L),
                "targetShares" to post.targetShares.coerceAtLeast(0L),
                "targetViews" to post.targetViews.coerceAtLeast(0L),
                "targetFollowers" to post.targetFollowers.coerceAtLeast(0L),
                "publishedEpochMs" to post.publishedEpochMs.coerceAtLeast(0L),
                "lastSimulatedEpochMs" to post.lastSimulatedEpochMs.coerceAtLeast(0L),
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

    suspend fun updatePostInteraction(
        userId: String,
        postId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId/posts/$postId"
        return try {
            val uid = requireUserId(userId)
            require(postId.isNotBlank()) { "Post ID required" }
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).collection("posts").document(postId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(userId: String, postId: String): Result<Unit> {
        val path = "users/$userId/posts/$postId"
        return try {
            val uid = requireUserId(userId)
            require(postId.isNotBlank()) { "Post ID required" }
            userDoc(uid).collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- STORIES ---

    suspend fun createStory(userId: String, story: CreatorStory): Result<String> {
        var path = "users/$userId/stories"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("stories").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "mediaType" to story.mediaType,
                "mediaKey" to story.mediaKey.take(300).ifBlank { "preset_lifestyle" },
                "videoUrl" to story.videoUrl.take(500),
                "overlayText" to story.overlayText.take(200),
                "sticker" to story.sticker.take(60),
                "musicTrack" to story.musicTrack.take(100),
                "mentions" to story.mentions.take(10),
                "location" to story.location.take(80),
                "pollQuestion" to story.pollQuestion.take(140),
                "pollOptions" to story.pollOptions.take(4),
                "pollVotes" to story.pollVotes.take(4),
                "questionPrompt" to story.questionPrompt.take(140),
                "countdownTitle" to story.countdownTitle.take(80),
                "countdownEpochMs" to story.countdownEpochMs.coerceAtLeast(0L),
                "linkUrl" to story.linkUrl.take(240),
                "audience" to story.audience,
                "archived" to story.archived,
                "viewsCount" to story.viewsCount.coerceAtLeast(0L),
                "reactionsCount" to story.reactionsCount.coerceAtLeast(0L),
                "viewers" to story.viewers.take(50),
                "replies" to story.replies.take(20),
                "highlightTitle" to story.highlightTitle.take(40),
                "expiresAtEpochMs" to story.expiresAtEpochMs.coerceAtLeast(1L),
                "targetViews" to story.targetViews.coerceAtLeast(0L),
                "targetReactions" to story.targetReactions.coerceAtLeast(0L),
                "targetFollowers" to story.targetFollowers.coerceAtLeast(0L),
                "publishedEpochMs" to story.publishedEpochMs.coerceAtLeast(0L),
                "lastSimulatedEpochMs" to story.lastSimulatedEpochMs.coerceAtLeast(0L),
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

    suspend fun pinStoryToHighlight(
        userId: String,
        storyId: String,
        highlightTitle: String
    ): Result<Unit> {
        val path = "users/$userId/stories/$storyId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("stories").document(storyId).update(
                mapOf(
                    "highlightTitle" to highlightTitle.trim().take(40),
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

    suspend fun updateStoryEngagement(
        userId: String,
        storyId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId/stories/$storyId"
        return try {
            val uid = requireUserId(userId)
            require(storyId.isNotBlank()) { "Story ID required" }
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).collection("stories").document(storyId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStory(userId: String, storyId: String): Result<Unit> {
        val path = "users/$userId/stories/$storyId"
        return try {
            val uid = requireUserId(userId)
            require(storyId.isNotBlank()) { "Story ID required" }
            userDoc(uid).collection("stories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SIMULATED FOLLOWERS ---

    suspend fun addSimulatedFollowersBatch(
        userId: String,
        followers: List<SimulatedFollower>
    ): Result<Unit> {
        val path = "users/$userId/followers"
        if (followers.isEmpty()) return Result.success(Unit)
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            followers.take(40).forEach { follower ->
                val docRef = userDoc(uid).collection("followers").document()
                val payload = mapOf(
                    "userId" to uid,
                    "username" to follower.username.take(40).ifBlank { "rising.creator" },
                    "displayName" to follower.displayName.take(50).ifBlank { "Creator Fan" },
                    "bio" to follower.bio.take(160),
                    "avatarColorHex" to follower.avatarColorHex.take(12).ifBlank { "#E1306C" },
                    "avatarInitials" to follower.avatarInitials.take(4).ifBlank { "CF" },
                    "followerCount" to follower.followerCount.coerceAtLeast(0L),
                    "followingCount" to follower.followingCount.coerceAtLeast(0L),
                    "interests" to follower.interests.take(6),
                    "personality" to follower.personality.take(40).ifBlank { "Engaged Fan" },
                    "activityStatus" to follower.activityStatus,
                    "engagementRatePct" to follower.engagementRatePct.coerceIn(1L, 100L),
                    "source" to follower.source,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- CHATS ---

    suspend fun upsertChatThread(
        userId: String,
        contactId: String,
        contactName: String,
        contactHandle: String,
        contactRole: String,
        relationshipLevel: Long,
        lastMessage: String,
        unreadCount: Long,
        memorySummary: String? = null
    ): Result<Unit> {
        val path = "users/$userId/chats/$contactId"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("chats").document(contactId)
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "relationshipLevel" to relationshipLevel.coerceIn(0L, 100L),
                    "lastMessage" to lastMessage.take(500),
                    "unreadCount" to unreadCount.coerceIn(0L, 999L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (memorySummary != null) {
                    updates["memorySummary"] = memorySummary.take(400)
                }
                ref.update(updates).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "contactId" to contactId,
                        "contactName" to contactName.take(60),
                        "contactHandle" to contactHandle.take(40),
                        "contactRole" to contactRole,
                        "relationshipLevel" to relationshipLevel.coerceIn(0L, 100L),
                        "lastMessage" to lastMessage.take(500),
                        "unreadCount" to unreadCount.coerceIn(0L, 999L),
                        "pinned" to false,
                        "archived" to false,
                        "isRequest" to false,
                        "memorySummary" to (memorySummary ?: "").take(400),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChatThreadFlags(
        userId: String,
        contactId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId/chats/$contactId"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("chats").document(contactId)
            if (ref.get().await().exists()) {
                val payload = updates.toMutableMap().apply {
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addChatMessage(
        userId: String,
        contactId: String,
        sender: String,
        text: String,
        messageType: String = "TEXT",
        mediaUri: String = "",
        replyToText: String = "",
        voiceDurationSec: Long = 0L
    ): Result<Unit> {
        var path = "users/$userId/chats/$contactId/messages"
        return try {
            val uid = requireUserId(userId)
            val trimmed = text.trim().take(1000)
            require(trimmed.isNotEmpty()) { "Message text cannot be empty" }
            val ref = userDoc(uid).collection("chats").document(contactId).collection("messages").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "sender" to sender,
                    "text" to trimmed,
                    "messageType" to messageType,
                    "mediaUri" to mediaUri.take(400),
                    "replyToText" to replyToText.take(200),
                    "voiceDurationSec" to voiceDurationSec.coerceIn(0L, 600L),
                    "reaction" to "",
                    "edited" to false,
                    "deleted" to false,
                    "readReceipt" to true,
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun updateChatMessage(
        userId: String,
        contactId: String,
        messageId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId/chats/$contactId/messages/$messageId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("chats").document(contactId)
                .collection("messages").document(messageId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markThreadRead(userId: String, contactId: String): Result<Unit> {
        val path = "users/$userId/chats/$contactId"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("chats").document(contactId)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "unreadCount" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SPONSORSHIPS ---

    suspend fun createSponsorship(userId: String, dealId: String, deal: BrandSponsorship): Result<Unit> {
        val path = "users/$userId/sponsorships/$dealId"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("sponsorships").document(dealId)
            if (ref.get().await().exists()) return Result.success(Unit)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "brandName" to deal.brandName.take(60),
                    "category" to deal.category.take(30),
                    "campaignTitle" to deal.campaignTitle.take(100),
                    "description" to deal.description.take(300),
                    "deliverableType" to deal.deliverableType,
                    "requiredPosts" to deal.requiredPosts.coerceIn(1L, 10L),
                    "completedPosts" to deal.completedPosts.coerceIn(0L, deal.requiredPosts),
                    "rewardCoins" to deal.rewardCoins.coerceAtLeast(0L),
                    "reputationBoost" to deal.reputationBoost.coerceAtLeast(0L),
                    "minFollowers" to deal.minFollowers.coerceAtLeast(0L),
                    "minReputation" to deal.minReputation.coerceAtLeast(0L),
                    "deadlineDays" to deal.deadlineDays.coerceIn(1L, 30L),
                    "status" to deal.status,
                    "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateSponsorshipStatus(
        userId: String,
        dealId: String,
        newStatus: String
    ): Result<Unit> {
        val path = "users/$userId/sponsorships/$dealId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("sponsorships").document(dealId).update(
                mapOf(
                    "status" to newStatus,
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

    suspend fun updateSponsorshipProgress(
        userId: String,
        dealId: String,
        completedPosts: Long,
        newStatus: String
    ): Result<Unit> {
        val path = "users/$userId/sponsorships/$dealId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("sponsorships").document(dealId).update(
                mapOf(
                    "completedPosts" to completedPosts,
                    "status" to newStatus,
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

    // --- TRANSACTIONS & NOTIFICATIONS ---

    suspend fun addTransaction(
        userId: String,
        title: String,
        category: String,
        amount: Long,
        balanceAfter: Long
    ): Result<Unit> {
        var path = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("transactions").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(100).ifBlank { "Creator Coins" },
                    "category" to category,
                    "amount" to amount,
                    "balanceAfter" to balanceAfter.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp()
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

    // --- COLLABORATIONS & CREATOR EVENTS ---

    suspend fun createCollaboration(
        userId: String,
        collabId: String,
        collab: CollaborationInvite
    ): Result<Unit> {
        val path = "users/$userId/collaborations/$collabId"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("collaborations").document(collabId)
            if (ref.get().await().exists()) return Result.success(Unit)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "partnerId" to collab.partnerId.take(60),
                    "partnerName" to collab.partnerName.take(60),
                    "partnerHandle" to collab.partnerHandle.take(40),
                    "partnerRole" to collab.partnerRole.take(30),
                    "collabType" to collab.collabType,
                    "title" to collab.title.take(100),
                    "description" to collab.description.take(300),
                    "rewardCoins" to collab.rewardCoins.coerceAtLeast(0L),
                    "followerBoost" to collab.followerBoost.coerceAtLeast(0L),
                    "reputationBoost" to collab.reputationBoost.coerceAtLeast(0L),
                    "minFollowers" to collab.minFollowers.coerceAtLeast(0L),
                    "expiresAtEpochMs" to collab.expiresAtEpochMs.coerceAtLeast(0L),
                    "status" to collab.status,
                    "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateCollaboration(
        userId: String,
        collabId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId/collaborations/$collabId"
        return try {
            val uid = requireUserId(userId)
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).collection("collaborations").document(collabId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATION PREFERENCES & FCM TOKENS ---

    suspend fun saveNotificationPreferences(
        userId: String,
        prefs: NotificationPreferences
    ): Result<Unit> {
        val path = "users/$userId/preferences/notifications"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("preferences").document("notifications").set(
                mapOf(
                    "userId" to uid,
                    "pushMasterEnabled" to prefs.pushMasterEnabled,
                    "inAppBannersEnabled" to prefs.inAppBannersEnabled,
                    "soundEnabled" to prefs.soundEnabled,
                    "vibrationEnabled" to prefs.vibrationEnabled,
                    "quietHoursEnabled" to prefs.quietHoursEnabled,
                    "quietHoursStartHour" to prefs.quietHoursStartHour.coerceIn(0, 23),
                    "quietHoursEndHour" to prefs.quietHoursEndHour.coerceIn(0, 23),
                    "hideLockScreenPreview" to prefs.hideLockScreenPreview,
                    "groupNotifications" to prefs.groupNotifications,
                    "permissionOnboardingSeen" to prefs.permissionOnboardingSeen,
                    "newFollowers" to prefs.newFollowers,
                    "postLikes" to prefs.postLikes,
                    "comments" to prefs.comments,
                    "reelEngagement" to prefs.reelEngagement,
                    "storyActivity" to prefs.storyActivity,
                    "directMessages" to prefs.directMessages,
                    "aiMessages" to prefs.aiMessages,
                    "callsEnabled" to prefs.callsEnabled,
                    "liveStreamsEnabled" to prefs.liveStreamsEnabled,
                    "collaborations" to prefs.collaborations,
                    "brandOpportunities" to prefs.brandOpportunities,
                    "creatorMilestones" to prefs.creatorMilestones,
                    "dailyRewards" to prefs.dailyRewards,
                    "events" to prefs.events,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertFcmToken(userId: String, token: String): Result<Unit> {
        val clean = token.trim().take(400)
        if (clean.isEmpty()) return Result.success(Unit)
        val tokenDocId = "tok_${kotlin.math.abs(clean.hashCode())}"
        val path = "users/$userId/fcmTokens/$tokenDocId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("fcmTokens").document(tokenDocId).set(
                mapOf(
                    "userId" to uid,
                    "token" to clean,
                    "platform" to "ANDROID",
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---

    suspend fun addNotification(
        userId: String,
        type: String,
        actorHandle: String,
        message: String,
        title: String = "",
        senderId: String = "",
        relatedPostId: String = "",
        relatedConversationId: String = "",
        relatedProfileId: String = "",
        deepLinkDestination: String = "",
        eventId: String = "",
        groupedCount: Long = 1L
    ): Result<Unit> {
        var path = "users/$userId/notifications"
        return try {
            val uid = requireUserId(userId)
            val collection = userDoc(uid).collection("notifications")
            val ref = if (eventId.isNotBlank()) {
                collection.document(eventId.take(80))
            } else {
                collection.document()
            }
            path = ref.path
            val resolvedDest = deepLinkDestination.ifBlank {
                when (type.uppercase()) {
                    "DM", "CELEB", "AI_DM" -> if (relatedConversationId.isNotBlank()) "chat:$relatedConversationId" else "dm_inbox"
                    "COLLAB" -> "collaborations"
                    "BRAND", "MILESTONE" -> "dashboard"
                    "REEL", "VIRAL" -> "reels"
                    "FOLLOW" -> if (relatedProfileId.isNotBlank()) "profile:$relatedProfileId" else "followers"
                    "DAILY" -> "tasks"
                    else -> "notifications"
                }
            }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "eventId" to eventId.take(80),
                    "type" to type,
                    "title" to title.take(100),
                    "actorHandle" to actorHandle.take(40).ifBlank { "famegram" },
                    "senderId" to senderId.take(80),
                    "message" to message.take(240).ifBlank { "New activity on your profile" },
                    "relatedPostId" to relatedPostId.take(80),
                    "relatedConversationId" to relatedConversationId.take(80),
                    "relatedProfileId" to relatedProfileId.take(80),
                    "deepLinkDestination" to resolvedDest.take(120),
                    "deliveryStatus" to "DELIVERED",
                    "groupedCount" to groupedCount.coerceIn(1L, 9999L),
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun markAllNotificationsRead(userId: String, notificationIds: List<String>): Result<Unit> {
        val path = "users/$userId/notifications"
        if (notificationIds.isEmpty()) return Result.success(Unit)
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            notificationIds.take(40).forEach { id ->
                val ref = userDoc(uid).collection("notifications").document(id)
                batch.update(ref, mapOf("readFlag" to true))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
