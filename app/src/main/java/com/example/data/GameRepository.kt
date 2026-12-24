package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.engine.AccessCodeGrant
import com.example.engine.MediaLibraryCatalog
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.ProfileIsolationEngine
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.RedeemCodeEngine
import com.example.engine.SubscriptionTier
import com.example.model.AppNotification
import com.example.model.BrandSponsorship
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.CoinTransaction
import com.example.model.CollaborationInvite
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.CreatorStory
import com.example.model.ModerationAppeal
import com.example.model.NotificationPreferences
import com.example.model.PlayerProfile
import com.example.model.PublicProfileRecord
import com.example.model.SimulatedFollower
import com.example.model.VerificationApplication
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import com.google.firebase.functions.functions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class ProfileInitOutcome(
    val wasCreated: Boolean,
    val transferredSubscriptionLabel: String? = null
)

data class SubscriptionEntitlementSnapshot(
    val isPremium: Boolean = false,
    val subscriptionTier: String = "FREE",
    val premiumPurchaseState: String = "NONE",
    val premiumSubscriptionStatus: String = "NONE",
    val premiumSource: String = "NONE",
    val premiumExpiresAtEpochMs: Long = 0L,
    val premiumAutoRenewing: Boolean = false,
    val premiumPurchaseToken: String = "",
    val sandboxUnlimited: Boolean = false,
    val sandboxPurchaseState: String = "NONE",
    val sandboxSubscriptionStatus: String = "NONE",
    val sandboxSource: String = "NONE",
    val sandboxExpiresAtEpochMs: Long = 0L,
    val sandboxAutoRenewing: Boolean = false,
    val sandboxPurchaseToken: String = ""
)

object SubscriptionTransferLogic {
    fun normalizeEmailKey(email: String?): String? {
        val clean = email?.trim()?.lowercase().orEmpty()
        return if (clean.length in 3..160 && clean.contains("@") && !clean.contains("/")) clean else null
    }

    fun extractSnapshot(profile: PlayerProfile): SubscriptionEntitlementSnapshot =
        SubscriptionEntitlementSnapshot(
            isPremium = profile.isPremium,
            subscriptionTier = profile.subscriptionTier.ifBlank { "FREE" },
            premiumPurchaseState = profile.premiumPurchaseState.ifBlank { "NONE" },
            premiumSubscriptionStatus = profile.premiumSubscriptionStatus.ifBlank { "NONE" },
            premiumSource = profile.premiumSource.ifBlank { "NONE" },
            premiumExpiresAtEpochMs = profile.premiumExpiresAtEpochMs.coerceAtLeast(0L),
            premiumAutoRenewing = profile.premiumAutoRenewing,
            premiumPurchaseToken = profile.premiumPurchaseToken.take(500),
            sandboxUnlimited = profile.sandboxUnlimited,
            sandboxPurchaseState = profile.sandboxPurchaseState.ifBlank { "NONE" },
            sandboxSubscriptionStatus = profile.sandboxSubscriptionStatus.ifBlank { "NONE" },
            sandboxSource = profile.sandboxSource.ifBlank { "NONE" },
            sandboxExpiresAtEpochMs = profile.sandboxExpiresAtEpochMs.coerceAtLeast(0L),
            sandboxAutoRenewing = profile.sandboxAutoRenewing,
            sandboxPurchaseToken = profile.sandboxPurchaseToken.take(500)
        )

    fun extractSnapshotFromMap(data: Map<String, Any?>): SubscriptionEntitlementSnapshot =
        SubscriptionEntitlementSnapshot(
            isPremium = (data["isPremium"] as? Boolean) ?: false,
            subscriptionTier = (data["subscriptionTier"] as? String)?.ifBlank { "FREE" } ?: "FREE",
            premiumPurchaseState = (data["premiumPurchaseState"] as? String)?.ifBlank { "NONE" } ?: "NONE",
            premiumSubscriptionStatus = (data["premiumSubscriptionStatus"] as? String)?.ifBlank { "NONE" } ?: "NONE",
            premiumSource = (data["premiumSource"] as? String)?.ifBlank { "NONE" } ?: "NONE",
            premiumExpiresAtEpochMs = ((data["premiumExpiresAtEpochMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            premiumAutoRenewing = (data["premiumAutoRenewing"] as? Boolean) ?: false,
            premiumPurchaseToken = ((data["premiumPurchaseToken"] as? String) ?: "").take(500),
            sandboxUnlimited = (data["sandboxUnlimited"] as? Boolean) ?: false,
            sandboxPurchaseState = (data["sandboxPurchaseState"] as? String)?.ifBlank { "NONE" } ?: "NONE",
            sandboxSubscriptionStatus = (data["sandboxSubscriptionStatus"] as? String)?.ifBlank { "NONE" } ?: "NONE",
            sandboxSource = (data["sandboxSource"] as? String)?.ifBlank { "NONE" } ?: "NONE",
            sandboxExpiresAtEpochMs = ((data["sandboxExpiresAtEpochMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            sandboxAutoRenewing = (data["sandboxAutoRenewing"] as? Boolean) ?: false,
            sandboxPurchaseToken = ((data["sandboxPurchaseToken"] as? String) ?: "").take(500)
        )

    fun toProfileProbe(snapshot: SubscriptionEntitlementSnapshot): PlayerProfile = PlayerProfile(
        isPremium = snapshot.isPremium,
        subscriptionTier = snapshot.subscriptionTier,
        premiumPurchaseState = snapshot.premiumPurchaseState,
        premiumSubscriptionStatus = snapshot.premiumSubscriptionStatus,
        premiumSource = snapshot.premiumSource,
        premiumExpiresAtEpochMs = snapshot.premiumExpiresAtEpochMs,
        premiumAutoRenewing = snapshot.premiumAutoRenewing,
        premiumPurchaseToken = snapshot.premiumPurchaseToken,
        sandboxUnlimited = snapshot.sandboxUnlimited,
        sandboxPurchaseState = snapshot.sandboxPurchaseState,
        sandboxSubscriptionStatus = snapshot.sandboxSubscriptionStatus,
        sandboxSource = snapshot.sandboxSource,
        sandboxExpiresAtEpochMs = snapshot.sandboxExpiresAtEpochMs,
        sandboxAutoRenewing = snapshot.sandboxAutoRenewing,
        sandboxPurchaseToken = snapshot.sandboxPurchaseToken
    )

    fun hasTransferableSubscription(
        snapshot: SubscriptionEntitlementSnapshot,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val probe = toProfileProbe(snapshot)
        val hasActivePremium = QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(probe, nowMs)
        val hasPendingPremium = snapshot.premiumPurchaseState == "PENDING_VERIFICATION" &&
            snapshot.premiumPurchaseToken.isNotBlank()
        val hasActiveSandbox = QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(probe, nowMs)
        val hasPendingSandbox = snapshot.sandboxPurchaseState == "PENDING_VERIFICATION" &&
            snapshot.sandboxPurchaseToken.isNotBlank()
        return hasActivePremium || hasPendingPremium || hasActiveSandbox || hasPendingSandbox
    }

    fun activeSubscriptionLabel(
        snapshot: SubscriptionEntitlementSnapshot,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        val probe = toProfileProbe(snapshot)
        val parts = mutableListOf<String>()
        if (QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(probe, nowMs)) {
            val tier = QuotaAndLoyaltyEngine.resolveActiveTier(probe, nowMs)
            parts.add("${tier.displayName} Plan")
        } else if (snapshot.premiumPurchaseState == "PENDING_VERIFICATION" && snapshot.premiumPurchaseToken.isNotBlank()) {
            parts.add("Premium Subscription")
        }
        if (QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(probe, nowMs)) {
            parts.add("Sandbox Membership")
        } else if (snapshot.sandboxPurchaseState == "PENDING_VERIFICATION" && snapshot.sandboxPurchaseToken.isNotBlank()) {
            parts.add("Sandbox Subscription")
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(" + ")
    }

    fun entitlementFieldMap(snapshot: SubscriptionEntitlementSnapshot): Map<String, Any> = mapOf(
        "isPremium" to snapshot.isPremium,
        "subscriptionTier" to snapshot.subscriptionTier,
        "premiumPurchaseState" to snapshot.premiumPurchaseState,
        "premiumSubscriptionStatus" to snapshot.premiumSubscriptionStatus,
        "premiumSource" to snapshot.premiumSource,
        "premiumExpiresAtEpochMs" to snapshot.premiumExpiresAtEpochMs,
        "premiumAutoRenewing" to snapshot.premiumAutoRenewing,
        "premiumPurchaseToken" to snapshot.premiumPurchaseToken,
        "sandboxUnlimited" to snapshot.sandboxUnlimited,
        "sandboxPurchaseState" to snapshot.sandboxPurchaseState,
        "sandboxSubscriptionStatus" to snapshot.sandboxSubscriptionStatus,
        "sandboxSource" to snapshot.sandboxSource,
        "sandboxExpiresAtEpochMs" to snapshot.sandboxExpiresAtEpochMs,
        "sandboxAutoRenewing" to snapshot.sandboxAutoRenewing,
        "sandboxPurchaseToken" to snapshot.sandboxPurchaseToken
    )
}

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

    @Volatile
    var activeProfileIdHint: String = ProfileIsolationEngine.PRIMARY_PROFILE_ID

    private fun resolveWriteProfileId(explicitProfileId: String? = null): String {
        val cleaned = explicitProfileId?.trim().orEmpty()
        return if (cleaned.isNotBlank()) {
            ProfileIsolationEngine.normalizeProfileId(cleaned).take(64)
        } else {
            ProfileIsolationEngine.normalizeProfileId(activeProfileIdHint).take(64)
        }
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeCreatorProfiles(userId: String): Flow<List<CreatorProfileSlot>> = flow {
        val uid = requireUserId(userId)
        emitAll(
            userDoc(uid).collection("profiles")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CreatorProfileSlot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<CreatorProfileSlot> { !it.isPrimary }
                            .thenBy { it.createdAtEpochMs }
                            .thenBy { it.id }
                    )
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun checkCloudProfileExists(userId: String): Result<PlayerProfile?> {
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            val profile = if (snap.exists()) {
                snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCreatorProfileSlot(
        userId: String,
        profileId: String
    ): CreatorProfileSlot? {
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).collection("profiles").document(profileId).get().await()
            if (snap.exists()) {
                snap.toObject(CreatorProfileSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun applyProfileSlotPromotionGrowthAtomic(
        userId: String,
        targetProfileId: String,
        reachDelta: Long,
        followersDelta: Long
    ): Result<Unit> {
        val cleanPid = targetProfileId.trim()
        if (cleanPid.isBlank() || (reachDelta <= 0L && followersDelta <= 0L)) return Result.success(Unit)
        return try {
            val uid = requireUserId(userId)
            val slotRef = userDoc(uid).collection("profiles").document(cleanPid)
            db.runTransaction { tx ->
                val snap = tx.get(slotRef)
                if (!snap.exists()) return@runTransaction null
                val curFollowers = (snap.getLong("followerCount") ?: 0L).coerceAtLeast(0L)
                val curReach = (snap.getLong("totalReach") ?: 0L).coerceAtLeast(0L)
                val nextFollowers = (curFollowers + followersDelta.coerceAtLeast(0L)).coerceAtMost(2_000_000_000L)
                val nextReach = curReach + reachDelta.coerceAtLeast(0L)
                val updates = mutableMapOf<String, Any>(
                    "followerCount" to nextFollowers,
                    "totalReach" to nextReach,
                    "creatorBadgeTier" to MilestoneAndTaskCatalog.badgeTierFor(nextFollowers),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(slotRef, updates)
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun upsertCreatorProfileSlot(
        userId: String,
        slot: CreatorProfileSlot,
        skipPublicIndexAwait: Boolean = false
    ): Result<String> {
        val slotId = slot.id.ifBlank { "prof_${System.currentTimeMillis()}" }
        val path = "users/$userId/profiles/$slotId"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("profiles").document(slotId)
            val existingSnap = if (skipPublicIndexAwait && slot.createdAtEpochMs > 0L) null else ref.get().await()
            val resolvedCreatedAtMs = (
                if (slot.createdAtEpochMs > 0L) slot.createdAtEpochMs
                else existingSnap?.getLong("createdAtEpochMs") ?: System.currentTimeMillis()
                ).coerceAtLeast(0L)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "username" to slot.username.trim().lowercase().replace(Regex("[^a-z0-9._]"), "").take(30).ifBlank { "creator" },
                "displayName" to slot.displayName.trim().take(50).ifBlank { "Creator" },
                "bio" to slot.bio.trim().take(200),
                "website" to slot.website.trim().take(120),
                "category" to slot.category.trim().take(40).ifBlank { "Digital Creator" },
                "avatarPreset" to slot.avatarPreset.ifBlank { "preset_studio" }.take(300),
                "coverBannerPreset" to slot.coverBannerPreset.ifBlank { "preset_travel" }.take(300),
                "profileTheme" to slot.profileTheme.ifBlank { "SUNSET" },
                "profileLayout" to slot.profileLayout.ifBlank { "GRID" },
                "privateAccount" to slot.privateAccount,
                "interests" to slot.interests.take(15),
                "contentPreferences" to slot.contentPreferences.take(10),
                "followerCount" to slot.followerCount.coerceAtLeast(0L),
                "followingCount" to slot.followingCount.coerceAtLeast(0L),
                "coins" to slot.coins.coerceAtLeast(0L),
                "reputation" to slot.reputation.coerceIn(0L, 100_000L),
                "totalLikes" to slot.totalLikes.coerceAtLeast(0L),
                "totalComments" to slot.totalComments.coerceAtLeast(0L),
                "totalShares" to slot.totalShares.coerceAtLeast(0L),
                "totalReach" to slot.totalReach.coerceAtLeast(0L),
                "verifiedBadge" to slot.verifiedBadge,
                "creatorBadgeTier" to slot.creatorBadgeTier.ifBlank { "NONE" },
                "isPrimary" to slot.isPrimary,
                "purchasedFollowers" to slot.purchasedFollowers.coerceAtLeast(0L),
                "totalReelViews" to slot.totalReelViews.coerceAtLeast(0L),
                "totalStoryViews" to slot.totalStoryViews.coerceAtLeast(0L),
                "totalCoinsEarned" to slot.totalCoinsEarned.coerceAtLeast(0L),
                "totalCoinsSpent" to slot.totalCoinsSpent.coerceAtLeast(0L),
                "dailyLoginStreak" to slot.dailyLoginStreak.coerceAtLeast(0L),
                "lastLoginDayKey" to slot.lastLoginDayKey.take(32),
                "followingIds" to slot.followingIds.take(200),
                "closeFriendsIds" to slot.closeFriendsIds.take(100),
                "savedDirectoryPostIds" to slot.savedDirectoryPostIds.take(200),
                "blockedAccountIds" to slot.blockedAccountIds.take(200),
                "restrictedAccountIds" to slot.restrictedAccountIds.take(200),
                "reportedContentIds" to slot.reportedContentIds.take(200),
                "notInterestedIds" to slot.notInterestedIds.take(200),
                "completedTaskIds" to slot.completedTaskIds.take(100),
                "unlockedMilestoneIds" to slot.unlockedMilestoneIds.take(100),
                "highlights" to slot.highlights.take(50),
                "growthHistory" to slot.growthHistory.takeLast(60),
                "joinedCommunityIds" to slot.joinedCommunityIds.take(100),
                "recentSearches" to slot.recentSearches.take(30),
                "bioCommunityId" to slot.bioCommunityId.take(120),
                "bioCommunityName" to slot.bioCommunityName.take(80),
                "equippedProfileFrameId" to slot.equippedProfileFrameId.take(40),
                "preferredProfileFrameId" to slot.preferredProfileFrameId.take(40),
                "profileFrameColor" to slot.profileFrameColor.take(16),
                "profileFrameAnimationSpeed" to slot.profileFrameAnimationSpeed.coerceIn(0.5f, 1.5f),
                "profileFrameAnimationIntensity" to slot.profileFrameAnimationIntensity.coerceIn(0.3f, 1.3f),
                "profileFrameUpdatedAt" to slot.profileFrameUpdatedAt.coerceAtLeast(0L),
                "isCelebrityProfile" to slot.isCelebrityProfile,
                "celebrityPersonaId" to slot.celebrityPersonaId.take(80),
                "celebrityTrialStartedAtEpochMs" to slot.celebrityTrialStartedAtEpochMs.coerceAtLeast(0L),
                "createdAtEpochMs" to resolvedCreatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingSnap == null) {
                ref.set(payload, SetOptions.merge()).await()
            } else {
                if (!existingSnap.exists()) {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                } else {
                    existingSnap.getTimestamp("createdAt")?.let { payload["createdAt"] = it }
                }
                ref.set(payload).await()
            }
            if (!skipPublicIndexAwait) {
                syncPublicProfileIndex(uid, slot.copy(id = slotId))
            }
            Result.success(slotId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Idempotently recovers a legacy primary profile stored on `/users/{uid}` into
     * `/users/{uid}/profiles/primary` if the `primary` slot does not yet exist.
     * Never overwrites an existing `primary` slot and preserves all original stats & bio.
     */
    suspend fun recoverLegacyPrimaryProfileIfMissing(
        userId: String,
        legacyProfile: PlayerProfile
    ): Boolean {
        return try {
            val uid = requireUserId(userId)
            val primaryRef = userDoc(uid).collection("profiles").document("primary")
            val primarySnap = primaryRef.get().await()
            if (primarySnap.exists()) {
                return false
            }
            val slot = ProfileIsolationEngine.snapshotToSlot(
                profile = legacyProfile,
                ownerUid = uid,
                slotId = "primary",
                isPrimary = true
            )
            upsertCreatorProfileSlot(uid, slot).isSuccess
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun publicProfileDocId(userId: String, profileId: String): String {
        val cleanProfileId = profileId.ifBlank { "primary" }
        return "${userId}_$cleanProfileId"
    }

    suspend fun syncPublicProfileIndex(userId: String, slot: CreatorProfileSlot) {
        try {
            val uid = requireUserId(userId)
            val slotId = slot.id.ifBlank { "primary" }
            val docId = publicProfileDocId(uid, slotId)
            val payload = mapOf(
                "profileId" to slotId,
                "ownerUserId" to uid,
                "username" to slot.username.trim().take(30),
                "usernameLower" to slot.username.trim().lowercase().take(30),
                "displayName" to slot.displayName.trim().take(50),
                "displayNameLower" to slot.displayName.trim().lowercase().take(50),
                "bio" to slot.bio.take(180),
                "category" to slot.category.take(40),
                "avatarPreset" to slot.avatarPreset,
                "coverBannerPreset" to slot.coverBannerPreset,
                "followerCount" to slot.followerCount.coerceAtLeast(0L),
                "followingCount" to slot.followingCount.coerceAtLeast(0L),
                "verifiedBadge" to slot.verifiedBadge,
                "creatorBadgeTier" to slot.creatorBadgeTier.ifBlank { "NONE" },
                "privateAccount" to slot.privateAccount,
                "bioCommunityId" to slot.bioCommunityId.take(120),
                "bioCommunityName" to slot.bioCommunityName.take(80),
                "equippedProfileFrameId" to slot.equippedProfileFrameId.take(40),
                "profileFrameColor" to slot.profileFrameColor.take(16),
                "profileFrameAnimationSpeed" to slot.profileFrameAnimationSpeed.coerceIn(0.5f, 1.5f),
                "profileFrameAnimationIntensity" to slot.profileFrameAnimationIntensity.coerceIn(0.3f, 1.3f),
                "isCelebrityProfile" to slot.isCelebrityProfile,
                "celebrityPersonaId" to slot.celebrityPersonaId.take(80),
                "updatedAtEpochMs" to System.currentTimeMillis()
            )
            db.collection("public_profiles").document(docId).set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal: search index sync should never block profile writes offline.
        }
    }

    fun observePublicProfiles(limit: Long = 50L): Flow<List<PublicProfileRecord>> = flow {
        val query = db.collection("public_profiles")
            .orderBy("followerCount", Query.Direction.DESCENDING)
            .limit(limit)
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(PublicProfileRecord::class.java)?.copy(
                        profileId = doc.getString("profileId").orEmpty().ifBlank { doc.id }
                    )
                }.filter { !it.privateAccount }
            }
        )
    }.catch {
        emit(emptyList())
    }

    suspend fun searchPublicProfiles(queryText: String, limit: Long = 30L): List<PublicProfileRecord> {
        return try {
            val clean = queryText.trim().lowercase().removePrefix("@")
            if (clean.isBlank()) {
                val topSnap = db.collection("public_profiles")
                    .orderBy("followerCount", Query.Direction.DESCENDING)
                    .limit(limit)
                    .get()
                    .await()
                return topSnap.documents.mapNotNull { doc ->
                    doc.toObject(PublicProfileRecord::class.java)?.copy(
                        profileId = doc.getString("profileId").orEmpty().ifBlank { doc.id }
                    )
                }.filter { !it.privateAccount }
            }
            val endBound = clean + "\uf8ff"
            val byUsername = db.collection("public_profiles")
                .orderBy("usernameLower")
                .startAt(clean)
                .endAt(endBound)
                .limit(limit)
                .get()
                .await()
            val byDisplayName = db.collection("public_profiles")
                .orderBy("displayNameLower")
                .startAt(clean)
                .endAt(endBound)
                .limit(limit)
                .get()
                .await()

            val combined = LinkedHashMap<String, PublicProfileRecord>()
            for (doc in byUsername.documents + byDisplayName.documents) {
                val parsed = doc.toObject(PublicProfileRecord::class.java)?.copy(
                    profileId = doc.getString("profileId").orEmpty().ifBlank { doc.id }
                ) ?: continue
                if (!parsed.privateAccount) {
                    combined[doc.id] = parsed
                }
            }
            combined.values.sortedByDescending { it.followerCount }.take(limit.toInt())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun deleteCreatorProfileSlot(userId: String, profileId: String): Result<Unit> {
        val path = "users/$userId/profiles/$profileId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("profiles").document(profileId).delete().await()
            runCatching {
                db.collection("public_profiles").document(publicProfileDocId(uid, profileId)).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeVerificationApplications(
        userId: String,
        profileId: String
    ): Flow<List<VerificationApplication>> = flow {
        val uid = requireUserId(userId)
        val cleanPid = profileId.ifBlank { "primary" }
        val query = db.collection("verificationApplications")
            .whereEqualTo("userId", uid)
            .whereEqualTo("profileId", cleanPid)
            .limit(20)
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(VerificationApplication::class.java)?.copy(id = doc.id)
                }.sortedByDescending { it.appliedAtEpochMs }
            }
        )
    }.catch {
        emit(emptyList())
    }

    suspend fun submitVerificationApplication(
        userId: String,
        application: VerificationApplication
    ): Result<String> {
        val path = "verificationApplications"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("verificationApplications").document()
            val payload = mapOf(
                "userId" to uid,
                "profileId" to application.profileId.ifBlank { "primary" },
                "username" to application.username.trim().take(30),
                "displayName" to application.displayName.trim().take(50),
                "category" to application.category.trim().take(40),
                "followerCountAtApply" to application.followerCountAtApply.coerceAtLeast(0L),
                "tierLabel" to application.tierLabel.take(60),
                "approvalChancePercent" to application.approvalChancePercent.coerceIn(0, 100),
                "knownAsNote" to application.knownAsNote.trim().take(120),
                "proofLink" to application.proofLink.trim().take(240),
                "status" to "PENDING",
                "statusReason" to "Queued for FameGram Verification review.",
                "isGiftGrant" to false,
                "appliedAtEpochMs" to System.currentTimeMillis(),
                "reviewedAtEpochMs" to 0L
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCloudArchive(
        userId: String,
        email: String,
        snapshotJson: String,
        savedAtEpochMs: Long
    ): Result<Unit> {
        if (email.isBlank()) return Result.success(Unit)
        val emailHash = PersistentBackupManager.hashEmail(email)
        return try {
            val uid = requireUserId(userId)
            db.collection("account_archives").document(emailHash).set(
                mapOf(
                    "firebaseUid" to uid,
                    "emailHash" to emailHash,
                    "savedAtEpochMs" to savedAtEpochMs,
                    "snapshotJson" to snapshotJson.take(890_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun loadCloudArchive(userId: String, email: String): PersistentBackupManager.PhoneBackupSummary? {
        if (email.isBlank()) return null
        val emailHash = PersistentBackupManager.hashEmail(email)
        return try {
            requireUserId(userId)
            val snap = db.collection("account_archives").document(emailHash).get().await()
            if (!snap.exists()) return null
            val raw = snap.getString("snapshotJson").orEmpty()
            PersistentBackupManager.parseAndVerifyBackup(raw, "cloud_archive_$emailHash.fgbackup")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun restoreBackupSnapshotToCloud(
        userId: String,
        snapshot: PersistentBackupManager.FameGramBackupSnapshot
    ): Result<Unit> {
        return try {
            val uid = requireUserId(userId)
            val safeFields = com.example.engine.AccountLifecycleCoordinator
                .buildSafeRestorableProfileFields(uid, snapshot)
                .toMutableMap()
            safeFields["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).set(
                safeFields,
                com.google.firebase.firestore.SetOptions.merge()
            ).await()

            snapshot.creatorProfiles.forEach { slot ->
                upsertCreatorProfileSlot(uid, slot.copy(userId = uid))
            }
            snapshot.posts.forEach { post ->
                if (post.id.isNotBlank()) {
                    userDoc(uid).collection("posts").document(post.id)
                        .set(post.copy(userId = uid), com.google.firebase.firestore.SetOptions.merge())
                        .await()
                }
            }
            snapshot.stories.forEach { story ->
                if (story.id.isNotBlank()) {
                    userDoc(uid).collection("stories").document(story.id)
                        .set(story.copy(userId = uid), com.google.firebase.firestore.SetOptions.merge())
                        .await()
                }
            }
            snapshot.promotions.forEach { promo ->
                if (promo.id.isNotBlank()) {
                    userDoc(uid).collection("promotions").document(promo.id)
                        .set(promo.copy(userId = uid), com.google.firebase.firestore.SetOptions.merge())
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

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

    fun observeModerationAppeals(userId: String): Flow<List<ModerationAppeal>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/moderationAppeals"
        emitAll(
            userDoc(uid).collection("moderationAppeals")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ModerationAppeal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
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
        defaultUsername: String,
        userEmail: String = ""
    ): Result<ProfileInitOutcome> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            val normalizedEmail = userEmail.trim().lowercase().ifBlank {
                auth.currentUser?.email?.trim()?.lowercase().orEmpty()
            }
            if (snap.exists()) {
                if (normalizedEmail.isNotBlank() && snap.getString("emailLower").isNullOrBlank()) {
                    runCatching {
                        userDoc(uid).update(
                            mapOf(
                                "emailLower" to normalizedEmail,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                return Result.success(ProfileInitOutcome(wasCreated = false))
            }
            val cleanHandle = defaultUsername
                .lowercase()
                .replace(Regex("[^a-z0-9._]"), "")
                .take(26)
                .let { if (it.length < 3) "creator_${uid.take(6).lowercase()}" else it }
            val cleanName = defaultDisplayName.trim().ifBlank { "New Creator" }.take(50)

            // Zero-trust rule (Phase 4.3): New accounts ALWAYS initialize with FREE entitlements.
            // Paid subscriptions are NEVER granted merely by matching an email address; active
            // Google Play subscriptions are re-linked strictly via Play Billing Restore Purchases
            // and verified server-side purchase token ownership.
            val entitlementFields = SubscriptionTransferLogic.entitlementFieldMap(SubscriptionEntitlementSnapshot())

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "emailLower" to normalizedEmail,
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
                "privateAccount" to false,
                "followerCount" to 0L,
                "purchasedFollowers" to 0L,
                "followingCount" to 0L,
                "coins" to 0L,
                "reputation" to 10L,
                "onboardingCompleted" to false,
                "onboardingStep" to 0L,
                "dateOfBirth" to "",
                "genderOptional" to "",
                "countryRegion" to "India",
                "interests" to emptyList<String>(),
                "contentPreferences" to emptyList<String>(),
                "discoveryCreatorPreference" to "ALL",
                "discoveryPriorityTags" to emptyList<String>(),
                "prioritizeCelebrities" to false,
                "prioritizeNewCreators" to false,
                "premiumPromoDismissedCount" to 0L,
                "premiumPromoLastShownEpochMs" to 0L,
                "liveViewerCap" to 100_000_000L,
                "storyTopViewersCount" to 35,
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
                "restrictedAccountIds" to emptyList<String>(),
                "reportedContentIds" to emptyList<String>(),
                "activeProfileId" to "primary",
                "accountSuspended" to false,
                "suspensionReason" to "",
                "coverOffsetY" to 0.5,
                "purchasedCoins" to 0L,
                "totalCoinsEarned" to 0L,
                "totalCoinsSpent" to 0L,
                "notInterestedIds" to emptyList<String>(),
                "recentSearches" to emptyList<String>(),
                "joinedCommunityIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).apply {
                putAll(entitlementFields)
            }

            userDoc(uid).set(payload).await()

            // Seed default primary CreatorProfileSlot under /users/{uid}/profiles/primary
            runCatching {
                upsertCreatorProfileSlot(
                    userId = uid,
                    slot = CreatorProfileSlot(
                        id = "primary",
                        userId = uid,
                        username = cleanHandle,
                        displayName = cleanName,
                        bio = "Starting from 0 followers. Building my creator story.",
                        category = "Digital Creator",
                        isPrimary = true
                    )
                )
            }

            Result.success(
                ProfileInitOutcome(
                    wasCreated = true,
                    transferredSubscriptionLabel = null
                )
            )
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

    /**
     * Resilient minimal fallback for completing onboarding so a single legacy or
     * unexpected profile field can never prevent persisting onboardingCompleted = true.
     */
    suspend fun markOnboardingCompletedMinimal(
        userId: String,
        step: Long = 5L
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).update(
                mapOf(
                    "onboardingCompleted" to true,
                    "onboardingStep" to step.coerceIn(0L, 6L),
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
     * Zero-trust Google Play monthly subscription handoff for Basic / Pro / Max (1 month ONLY).
     * Never self-elevates `isPremium` or `subscriptionTier` locally.
     */
    suspend fun submitMonthlySubscriptionForVerification(
        userId: String,
        purchaseToken: String,
        autoRenewing: Boolean,
        requestedTier: SubscriptionTier = SubscriptionTier.MAX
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
                    "premiumPurchaseToken" to "${requestedTier.id}|${purchaseToken.take(480)}",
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
     * Zero-trust Google Play Sandbox Monthly Membership handoff (`famegram_sandbox_monthly`, ₹99 / month).
     * Strictly separate from Basic / Pro / Max Premium plans.
     */
    suspend fun submitSandboxMonthlyForVerification(
        userId: String,
        purchaseToken: String,
        autoRenewing: Boolean = true
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).update(
                mapOf(
                    "sandboxPurchaseState" to "PENDING_VERIFICATION",
                    "sandboxSubscriptionStatus" to "PENDING_VERIFICATION",
                    "sandboxSource" to "PLAY_SUBSCRIPTION",
                    "sandboxAutoRenewing" to autoRenewing,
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

    suspend fun submitSandboxLifetimeForVerification(
        userId: String,
        purchaseToken: String
    ): Result<Unit> = submitSandboxMonthlyForVerification(userId, purchaseToken, autoRenewing = true)

    /**
     * Development-build unified access code redemption supporting Basic/Pro/Max & strictly separate Sandbox grants.
     * Only invoked when `BuildConfig.DEBUG == true`; production builds route through `redeemAccessCode` Cloud Function.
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
                    "subscriptionTier" to SubscriptionTier.MAX.id,
                    "isPremium" to true,
                    "premiumPurchaseState" to "VERIFIED",
                    "premiumSubscriptionStatus" to "ACTIVE",
                    "premiumSource" to "ACCESS_CODE",
                    "premiumExpiresAtEpochMs" to 0L,
                    "premiumAutoRenewing" to false,
                    "sandboxUnlimited" to true,
                    "sandboxPurchaseState" to "VERIFIED",
                    "sandboxSubscriptionStatus" to "ACTIVE",
                    "sandboxSource" to "ACCESS_CODE",
                    "sandboxExpiresAtEpochMs" to 0L,
                    "sandboxAutoRenewing" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                AccessCodeGrant.BASIC_ONE_MONTH,
                AccessCodeGrant.PRO_ONE_MONTH,
                AccessCodeGrant.MAX_ONE_MONTH,
                AccessCodeGrant.PREMIUM_ONE_MONTH -> {
                    val tier = grant.grantedTier ?: SubscriptionTier.MAX
                    mapOf(
                        "subscriptionTier" to tier.id,
                        "isPremium" to true,
                        "premiumPurchaseState" to "VERIFIED",
                        "premiumSubscriptionStatus" to "ACTIVE",
                        "premiumSource" to "ACCESS_CODE",
                        "premiumExpiresAtEpochMs" to (nowMs + QuotaAndLoyaltyEngine.PREMIUM_SUBSCRIPTION_DURATION_MS),
                        "premiumAutoRenewing" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                AccessCodeGrant.SANDBOX_ONE_MONTH -> mapOf(
                    "sandboxUnlimited" to true,
                    "sandboxPurchaseState" to "VERIFIED",
                    "sandboxSubscriptionStatus" to "ACTIVE",
                    "sandboxSource" to "ACCESS_CODE",
                    "sandboxExpiresAtEpochMs" to (nowMs + QuotaAndLoyaltyEngine.SANDBOX_ONE_MONTH_DURATION_MS),
                    "sandboxAutoRenewing" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                AccessCodeGrant.SANDBOX_ONE_YEAR -> mapOf(
                    "sandboxUnlimited" to true,
                    "sandboxPurchaseState" to "VERIFIED",
                    "sandboxSubscriptionStatus" to "ACTIVE",
                    "sandboxSource" to "ACCESS_CODE",
                    "sandboxExpiresAtEpochMs" to (nowMs + QuotaAndLoyaltyEngine.SANDBOX_ONE_YEAR_DURATION_MS),
                    "sandboxAutoRenewing" to false,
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

    suspend fun submitModerationAppeal(
        userId: String,
        appeal: ModerationAppeal
    ): Result<String> {
        var path = "users/$userId/moderationAppeals"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("moderationAppeals").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "profileId" to resolveWriteProfileId(appeal.profileId),
                    "contactId" to appeal.contactId.take(80),
                    "contactName" to appeal.contactName.take(60),
                    "warningCountAtBlock" to appeal.warningCountAtBlock.coerceIn(1L, 10L),
                    "blockReason" to appeal.blockReason.take(200),
                    "userExplanation" to appeal.userExplanation.take(500),
                    "status" to "SUBMITTED",
                    "reviewNotes" to "Your free review request has been queued for FameGram safety review.",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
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

    /**
     * Phase 4.3 Security Rule: Never transfer subscriptions based solely on an email string.
     * Subscription restoration uses verified Google Play Billing purchase tokens (`Restore Purchases`)
     * verified on the backend. This method returns active subscription metadata only for UI notice.
     */
    suspend fun getActiveSubscriptionNoticeBeforeDelete(userId: String): String? {
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            val rawData = snap.data ?: return null
            val snapshot = SubscriptionTransferLogic.extractSnapshotFromMap(rawData)
            if (SubscriptionTransferLogic.hasTransferableSubscription(snapshot)) {
                SubscriptionTransferLogic.activeSubscriptionLabel(snapshot)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun writeAccountDeletionRequestStatus(
        userId: String,
        status: com.example.model.AccountDeletionStatus,
        backupCreated: Boolean = false,
        errorMessage: String = ""
    ): Result<Unit> {
        val path = "accountDeletionRequests/$userId"
        return try {
            val uid = requireUserId(userId)
            val nowMs = System.currentTimeMillis()
            val payload = mutableMapOf<String, Any>(
                "uid" to uid,
                "status" to status.name,
                "backupCreated" to backupCreated,
                "errorMessage" to errorMessage.take(240),
                "updatedAtEpochMs" to nowMs
            )
            if (status == com.example.model.AccountDeletionStatus.REQUESTED ||
                status == com.example.model.AccountDeletionStatus.DELETION_PENDING
            ) {
                payload["requestedAtEpochMs"] = nowMs
            }
            if (status == com.example.model.AccountDeletionStatus.COMPLETED) {
                payload["completedAtEpochMs"] = nowMs
            }
            db.collection("accountDeletionRequests").document(uid)
                .set(payload, SetOptions.merge())
                .await()
            if (status == com.example.model.AccountDeletionStatus.DELETION_PENDING) {
                runCatching {
                    userDoc(uid).update(
                        mapOf(
                            "accountDeletionStatus" to status.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(
        userId: String,
        userEmail: String = "",
        onProgress: ((com.example.model.AccountDeletionStatus) -> Unit)? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val doc = userDoc(uid)
            onProgress?.invoke(com.example.model.AccountDeletionStatus.CLEANING_DATA)

            // 1. Delete nested subcollections first so no orphaned child documents remain
            val nestedParents = listOf(
                "chats" to "messages",
                "groupChats" to "messages",
                "liveSessions" to "chat"
            )
            for ((parentCol, childCol) in nestedParents) {
                runCatching {
                    val parentSnap = doc.collection(parentCol).get().await()
                    for (parentDoc in parentSnap.documents) {
                        runCatching {
                            val childSnap = parentDoc.reference.collection(childCol).get().await()
                            childSnap.documents.chunked(200).forEach { chunk ->
                                val batch = db.batch()
                                chunk.forEach { batch.delete(it.reference) }
                                batch.commit().await()
                            }
                        }
                        runCatching { parentDoc.reference.delete().await() }
                    }
                }.onFailure { err ->
                    Log.w("GameRepository", "Nested cleanup skipped for $parentCol: ${err.message}")
                }
            }

            // 2. Delete all remaining top-level user subcollections (preserving billingAudit for legal/billing integrity)
            val subcollections = listOf(
                "profiles",
                "posts",
                "stories",
                "followers",
                "sponsorships",
                "collaborations",
                "transactions",
                "notifications",
                "fcmTokens",
                "preferences",
                "calls",
                "moderationAppeals",
                "promotions",
                "aiCharacterMemory"
            )
            for (sub in subcollections) {
                runCatching {
                    val snap = doc.collection(sub).get().await()
                    snap.documents.chunked(200).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }.onFailure { err ->
                    Log.w("GameRepository", "Subcollection cleanup skipped for $sub: ${err.message}")
                }
            }

            // 3. Delete user-owned public discovery index documents
            runCatching {
                val pubSnap = db.collection("public_profiles")
                    .whereEqualTo("ownerUserId", uid)
                    .get()
                    .await()
                pubSnap.documents.chunked(200).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }

            // 4. Delete user's account archive if present
            val normalizedEmail = userEmail.trim().lowercase().ifBlank {
                auth.currentUser?.email?.trim()?.lowercase().orEmpty()
            }
            if (normalizedEmail.isNotBlank()) {
                runCatching {
                    val emailHash = com.example.engine.AdminSecurityEngine.sha256Hex(normalizedEmail)
                    db.collection("account_archives").document(emailHash).delete().await()
                }
            }

            // 5. Remove membership from shared communities WITHOUT deleting other users' shared communities/posts
            runCatching {
                val memberCommunities = db.collection("communities")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                for (cDoc in memberCommunities.documents) {
                    val members = (cDoc.get("memberUids") as? List<*>)
                        ?.mapNotNull { it?.toString() }
                        ?.filter { it != uid }
                        .orEmpty()
                    val ownerUid = cDoc.getString("ownerUid").orEmpty()
                    if (ownerUid == uid && members.isEmpty()) {
                        val postsSnap = cDoc.reference.collection("posts").get().await()
                        postsSnap.documents.chunked(200).forEach { chunk ->
                            val batch = db.batch()
                            chunk.forEach { batch.delete(it.reference) }
                            batch.commit().await()
                        }
                        cDoc.reference.delete().await()
                    } else {
                        cDoc.reference.update(
                            mapOf(
                                "memberUids" to members,
                                "memberCount" to members.size.toLong(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            // 6. Clear admin session / attempt lockout records if any
            runCatching { db.collection("adminSessions").document(uid).delete().await() }
            runCatching { db.collection("adminAccessState").document(uid).delete().await() }

            // 7. Delete root user profile document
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
            val normalizedMediaType = com.example.engine.MediaValidationEngine.normalizeMediaType(post.mediaType)
            val payload = mapOf(
                "userId" to uid,
                "profileId" to ProfileIsolationEngine.normalizeProfileId(post.profileId).take(64),
                "authorHandle" to post.authorHandle.trim().removePrefix("@").take(40),
                "authorDisplayName" to post.authorDisplayName.trim().take(60),
                "mediaType" to normalizedMediaType,
                "mediaKey" to post.mediaKey.take(300).ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY },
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
                "collaboratorProfileId" to post.collaboratorProfileId.take(64),
                "collaboratorHandle" to post.collaboratorHandle.take(40),
                "collaboratorDisplayName" to post.collaboratorDisplayName.take(60),
                "collaboratorAvatarHex" to post.collaboratorAvatarHex.take(16),
                "collaboratorStatus" to post.collaboratorStatus.take(16).ifBlank { "NONE" },
                "audioTrack" to post.audioTrack.take(100),
                "keepOriginalAudio" to post.keepOriginalAudio,
                "promotedCommunityId" to post.promotedCommunityId.take(120),
                "promotedCommunityName" to post.promotedCommunityName.take(80),
                "promotedProfileId" to post.promotedProfileId.take(64),
                "promotedProfileHandle" to post.promotedProfileHandle.take(40),
                "promotedProfileDisplayName" to post.promotedProfileDisplayName.take(60),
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
                "profileId" to ProfileIsolationEngine.normalizeProfileId(story.profileId).take(64),
                "mediaType" to story.mediaType,
                "mediaKey" to story.mediaKey.take(300).ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY },
                "videoUrl" to story.videoUrl.take(500),
                "overlayText" to story.overlayText.take(200),
                "sticker" to story.sticker.take(60),
                "musicTrack" to story.musicTrack.take(100),
                "keepOriginalAudio" to story.keepOriginalAudio,
                "promotedCommunityId" to story.promotedCommunityId.take(120),
                "promotedCommunityName" to story.promotedCommunityName.take(80),
                "promotedProfileId" to story.promotedProfileId.take(64),
                "promotedProfileHandle" to story.promotedProfileHandle.take(40),
                "promotedProfileDisplayName" to story.promotedProfileDisplayName.take(60),
                "collaboratorProfileId" to story.collaboratorProfileId.take(64),
                "collaboratorHandle" to story.collaboratorHandle.take(40),
                "collaboratorDisplayName" to story.collaboratorDisplayName.take(60),
                "collaboratorStatus" to story.collaboratorStatus.take(16).ifBlank { "NONE" },
                "mentions" to story.mentions.take(10),
                "location" to story.location.take(80),
                "pollQuestion" to story.pollQuestion.take(140),
                "pollOptions" to story.pollOptions.take(4),
                "pollVotes" to story.pollVotes.take(4),
                "pollVoterHandles" to story.pollVoterHandles.take(200),
                "questionPrompt" to story.questionPrompt.take(140),
                "countdownTitle" to story.countdownTitle.take(80),
                "countdownEpochMs" to story.countdownEpochMs.coerceAtLeast(0L),
                "countdownTimezone" to story.countdownTimezone.take(64),
                "canvasElementsJson" to story.canvasElementsJson.take(12000),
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
                    "profileId" to ProfileIsolationEngine.normalizeProfileId(follower.profileId).take(64),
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
        memorySummary: String? = null,
        profileId: String = "",
        isRequest: Boolean = false,
        acceptRequestIfPresent: Boolean = false
    ): Result<Unit> {
        val path = "users/$userId/chats/$contactId"
        return try {
            val uid = requireUserId(userId)
            val normProfile = resolveWriteProfileId(profileId)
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
                if (acceptRequestIfPresent) {
                    updates["isRequest"] = false
                }
                ref.update(updates).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "profileId" to normProfile,
                        "contactId" to contactId,
                        "contactName" to contactName.take(60),
                        "contactHandle" to contactHandle.take(40),
                        "contactRole" to contactRole,
                        "relationshipLevel" to relationshipLevel.coerceIn(0L, 100L),
                        "lastMessage" to lastMessage.take(500),
                        "unreadCount" to unreadCount.coerceIn(0L, 999L),
                        "pinned" to false,
                        "archived" to false,
                        "isRequest" to isRequest,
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

    suspend fun declineMessageRequest(
        userId: String,
        contactId: String
    ): Result<Unit> {
        val path = "users/$userId/chats/$contactId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("chats").document(contactId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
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

    /**
     * Loads the latest messages strictly for a single [contactId] in chronological order
     * so multi-turn AI context can never bleed across different character conversations.
     */
    suspend fun getRecentChatMessages(
        userId: String,
        contactId: String,
        limit: Long = 40L
    ): List<ChatMessage> {
        val path = "users/$userId/chats/$contactId/messages"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).collection("chats").document(contactId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 100L))
                .get()
                .await()
            snap.toObjects(
                ChatMessage::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).asReversed()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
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
                    "profileId" to resolveWriteProfileId(deal.profileId),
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

    suspend fun updateSponsorshipRewardAndStatus(
        userId: String,
        sponsorshipId: String,
        newRewardCoins: Long,
        status: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("sponsorships").document(sponsorshipId).update(
                mapOf(
                    "rewardCoins" to newRewardCoins.coerceAtLeast(10L),
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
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
        balanceAfter: Long,
        profileId: String = ""
    ): Result<Unit> {
        var path = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("transactions").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "profileId" to resolveWriteProfileId(profileId),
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
                    "profileId" to resolveWriteProfileId(collab.profileId),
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

    // --- PROMOTIONS (PHASE 2: ATOMIC COIN DEDUCTION + ORGANIC DISCOVERY BOOST) ---

    fun observePromotions(userId: String): Flow<List<com.example.model.PromotionCampaign>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/promotions"
        emitAll(
            userDoc(uid).collection("promotions")
                .orderBy("startedAtEpochMs", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        com.example.model.PromotionCampaign::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { emit(emptyList()) }
        )
    }

    /**
     * Atomically verifies owner-only content ownership, prevents duplicate active campaigns,
     * verifies sufficient coin balance (>= cost), deducts coins once with idempotency key,
     * records a `CoinTransaction` (`PROMOTION`), and creates the `PromotionCampaign`.
     * NEVER grants instant fake likes, views, or followers.
     */
    suspend fun createOrganicCommunityPromoTracker(
        userId: String,
        campaign: com.example.model.PromotionCampaign
    ): Result<String> {
        val path = "users/$userId/promotions/${campaign.idempotencyKey}"
        return try {
            val uid = requireUserId(userId)
            val promoRef = userDoc(uid).collection("promotions").document(campaign.idempotencyKey.take(80))
            promoRef.set(
                mapOf(
                    "userId" to uid,
                    "profileId" to ProfileIsolationEngine.normalizeProfileId(campaign.profileId).take(64),
                    "contentId" to campaign.contentId.take(80),
                    "contentType" to campaign.contentType.take(20),
                    "promoType" to "COMMUNITY",
                    "promoChannel" to campaign.promoChannel.ifBlank { "POST" }.take(20),
                    "targetCommunityId" to campaign.targetCommunityId.take(120),
                    "targetCommunityName" to campaign.targetCommunityName.take(80),
                    "contentCaption" to campaign.contentCaption.take(120),
                    "contentMediaKey" to campaign.contentMediaKey.take(300),
                    "planId" to campaign.planId.ifBlank { "ORGANIC" }.take(20),
                    "coinsSpent" to 0L,
                    "durationHours" to campaign.durationHours.coerceIn(1L, 168L),
                    "discoveryMultiplier" to campaign.discoveryMultiplier.coerceIn(1.0, 5.0),
                    "estimatedReachMin" to campaign.estimatedReachMin.coerceAtLeast(0L),
                    "estimatedReachMax" to campaign.estimatedReachMax.coerceAtLeast(0L),
                    "impressions" to 0L,
                    "reach" to 0L,
                    "plays" to 0L,
                    "likes" to 0L,
                    "comments" to 0L,
                    "shares" to 0L,
                    "saves" to 0L,
                    "profileVisits" to 0L,
                    "followsAttributed" to 0L,
                    "ctaClicks" to 0L,
                    "membersJoined" to 0L,
                    "conversionRatePct" to 0.0,
                    "uniqueReach" to 0L,
                    "eligibleNonMemberReach" to 0L,
                    "existingMembersReached" to 0L,
                    "communityVisits" to 0L,
                    "followersGained" to 0L,
                    "conversionCarryOver" to 0.0,
                    "pendingMembersToSync" to 0L,
                    "syncedMembersJoined" to 0L,
                    "cohortOffset" to campaign.cohortOffset.coerceAtLeast(0L),
                    "lastAppliedTickId" to "",
                    "completedNotificationSent" to false,
                    "status" to "ACTIVE",
                    "idempotencyKey" to campaign.idempotencyKey.take(80),
                    "startedAtEpochMs" to campaign.startedAtEpochMs,
                    "endsAtEpochMs" to campaign.endsAtEpochMs,
                    "lastTickEpochMs" to campaign.lastTickEpochMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(promoRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun launchPromotionAtomic(
        userId: String,
        campaign: com.example.model.PromotionCampaign
    ): Result<String> {
        val path = "users/$userId/promotions/${campaign.idempotencyKey}"
        return try {
            val uid = requireUserId(userId)
            val userRef = userDoc(uid)
            val postRef = userRef.collection("posts").document(campaign.contentId)
            val promoRef = userRef.collection("promotions").document(campaign.idempotencyKey.take(80))
            val txRef = userRef.collection("transactions").document()

            val promoId = db.runTransaction { tx ->
                val existingPromo = tx.get(promoRef)
                if (existingPromo.exists()) {
                    return@runTransaction promoRef.id
                }
                if (campaign.promoType == "COMMUNITY" && campaign.contentType == "COMMUNITY") {
                    val commSnap = tx.get(db.collection("communities").document(campaign.targetCommunityId))
                    if (!commSnap.exists() || commSnap.getString("ownerUid") != uid) {
                        throw IllegalStateException("You can only run FameGram Ads for your own community.")
                    }
                } else if (campaign.promoType == "PROFILE" && campaign.contentType == "PROFILE") {
                    val slotSnap = tx.get(userRef.collection("profiles").document(campaign.contentId))
                    if (!slotSnap.exists() || slotSnap.getString("userId") != uid) {
                        throw IllegalStateException("You can only cross-promote your own creator profiles.")
                    }
                } else if (campaign.contentType == "STORY") {
                    val storySnap = tx.get(userRef.collection("stories").document(campaign.contentId))
                    if (!storySnap.exists() || storySnap.getString("userId") != uid) {
                        throw IllegalStateException("You can only promote your own stories.")
                    }
                } else {
                    val postSnap = tx.get(postRef)
                    if (!postSnap.exists() || postSnap.getString("userId") != uid) {
                        throw IllegalStateException("You can only promote your own posts or reels.")
                    }
                }
                val userSnap = tx.get(userRef)
                val currentCoins = (userSnap.getLong("coins") ?: 0L).coerceAtLeast(0L)
                val nowMs = System.currentTimeMillis()
                val sandboxFlag = userSnap.getBoolean("sandboxUnlimited") == true
                val sandboxStatus = (userSnap.getString("sandboxSubscriptionStatus") ?: "").trim().uppercase()
                val sandboxExpiry = userSnap.getLong("sandboxExpiresAtEpochMs") ?: 0L
                val inactiveStatuses = setOf("EXPIRED", "ON_HOLD", "PAUSED", "REVOKED", "CANCELLED")
                val hasActiveSandbox = sandboxFlag &&
                    sandboxStatus !in inactiveStatuses &&
                    (sandboxExpiry == 0L || sandboxExpiry > nowMs)

                val isOrganicPromo = campaign.planId.equals("ORGANIC", ignoreCase = true)
                val cost = when {
                    isOrganicPromo -> 0L
                    hasActiveSandbox -> 0L
                    else -> campaign.coinsSpent.coerceAtLeast(1L)
                }
                if (!hasActiveSandbox && !isOrganicPromo && currentCoins < cost) {
                    throw IllegalStateException("Not enough Creator Coins. Need $cost, available $currentCoins.")
                }
                // Preserve finite wallet balance completely when covered by active Sandbox
                val nextCoins = if (hasActiveSandbox) currentCoins else (currentCoins - cost).coerceAtLeast(0L)
                val prevSpent = (userSnap.getLong("totalCoinsSpent") ?: 0L).coerceAtLeast(0L)

                if (cost > 0L) {
                    tx.update(
                        userRef,
                        mapOf(
                            "coins" to nextCoins,
                            "totalCoinsSpent" to (prevSpent + cost),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.set(
                    promoRef,
                    mapOf(
                        "userId" to uid,
                        "profileId" to ProfileIsolationEngine.normalizeProfileId(campaign.profileId).take(64),
                        "contentId" to campaign.contentId.take(80),
                        "contentType" to campaign.contentType.take(20),
                        "promoType" to campaign.promoType.ifBlank { "CONTENT" }.take(20),
                        "promoChannel" to campaign.promoChannel.ifBlank { "AD" }.take(20),
                        "targetCommunityId" to campaign.targetCommunityId.take(120),
                        "targetCommunityName" to campaign.targetCommunityName.take(80),
                        "contentCaption" to campaign.contentCaption.take(120),
                        "contentMediaKey" to campaign.contentMediaKey.take(300),
                        "planId" to campaign.planId.take(20),
                        "coinsSpent" to cost,
                        "durationHours" to campaign.durationHours.coerceIn(1L, 168L),
                        "discoveryMultiplier" to campaign.discoveryMultiplier.coerceIn(1.0, 5.0),
                        "estimatedReachMin" to campaign.estimatedReachMin.coerceAtLeast(0L),
                        "estimatedReachMax" to campaign.estimatedReachMax.coerceAtLeast(0L),
                        "impressions" to 0L,
                        "reach" to 0L,
                        "plays" to 0L,
                        "likes" to 0L,
                        "comments" to 0L,
                        "shares" to 0L,
                        "saves" to 0L,
                        "profileVisits" to 0L,
                        "followsAttributed" to 0L,
                        "ctaClicks" to 0L,
                        "membersJoined" to 0L,
                        "conversionRatePct" to 0.0,
                        "uniqueReach" to 0L,
                        "eligibleNonMemberReach" to 0L,
                        "existingMembersReached" to 0L,
                        "communityVisits" to 0L,
                        "followersGained" to 0L,
                        "conversionCarryOver" to 0.0,
                        "pendingMembersToSync" to 0L,
                        "syncedMembersJoined" to 0L,
                        "cohortOffset" to campaign.cohortOffset.coerceAtLeast(0L),
                        "lastAppliedTickId" to "",
                        "completedNotificationSent" to false,
                        "status" to "ACTIVE",
                        "idempotencyKey" to campaign.idempotencyKey.take(80),
                        "startedAtEpochMs" to campaign.startedAtEpochMs,
                        "endsAtEpochMs" to campaign.endsAtEpochMs,
                        "lastTickEpochMs" to campaign.lastTickEpochMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val sandboxSuffix = if (hasActiveSandbox && !isOrganicPromo) " • Sandbox" else ""
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Promote ${campaign.contentType.lowercase().replaceFirstChar { it.uppercase() }} (${campaign.planId})$sandboxSuffix",
                        "category" to "PROMOTION",
                        "amount" to -cost,
                        "balanceAfter" to nextCoins,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                promoRef.id
            }.await()
            Result.success(promoId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePromotionMetrics(
        userId: String,
        promotionId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId/promotions/$promotionId"
        return try {
            val uid = requireUserId(userId)
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).collection("promotions").document(promotionId).update(payload).await()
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
            val resolvedTimezone = prefs.timezoneId.ifBlank { java.util.TimeZone.getDefault().id }.take(64)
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
                    "timezoneId" to resolvedTimezone,
                    "hideLockScreenPreview" to prefs.hideLockScreenPreview,
                    "groupNotifications" to prefs.groupNotifications,
                    "permissionOnboardingSeen" to prefs.permissionOnboardingSeen,
                    "newFollowers" to prefs.newFollowers,
                    "postLikes" to prefs.postLikes,
                    "comments" to prefs.comments,
                    "postShares" to prefs.postShares,
                    "postSaves" to prefs.postSaves,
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
                    "adminAnnouncements" to prefs.adminAnnouncements,
                    "importantAccountUpdates" to prefs.importantAccountUpdates,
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

    suspend fun upsertFcmToken(
        userId: String,
        token: String,
        profileId: String = "primary",
        deviceModel: String = android.os.Build.MODEL.orEmpty(),
        osVersion: String = "Android ${android.os.Build.VERSION.RELEASE ?: android.os.Build.VERSION.SDK_INT}",
        appVersion: String = com.example.BuildConfig.VERSION_NAME
    ): Result<Unit> {
        val clean = token.trim().take(400)
        if (clean.isEmpty()) return Result.success(Unit)
        val tokenDocId = com.example.notifications.FcmTokenManager.tokenDocIdFor(clean)
        val timezoneId = java.util.TimeZone.getDefault().id.take(64)
        val path = "users/$userId/fcmTokens/$tokenDocId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("fcmTokens").document(tokenDocId).set(
                mapOf(
                    "userId" to uid,
                    "token" to clean,
                    "platform" to "ANDROID",
                    "deviceModel" to deviceModel.take(80),
                    "osVersion" to osVersion.take(40),
                    "appVersion" to appVersion.take(30),
                    "profileId" to profileId.take(60),
                    "timezoneId" to timezoneId,
                    "active" to true,
                    "lastRefreshedEpochMs" to System.currentTimeMillis(),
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

    suspend fun deactivateFcmToken(userId: String, token: String): Result<Unit> {
        val clean = token.trim().take(400)
        if (clean.isEmpty()) return Result.success(Unit)
        val tokenDocId = com.example.notifications.FcmTokenManager.tokenDocIdFor(clean)
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("fcmTokens").document(tokenDocId).update(
                mapOf(
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (_: Exception) {
            Result.success(Unit)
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
        groupedCount: Long = 1L,
        priority: String = "NORMAL",
        expiresAtEpochMs: Long = 0L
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
                    "PROMOTION" -> "wallet"
                    "COMMUNITY" -> "communities"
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
                    "priority" to priority.uppercase().take(20),
                    "title" to title.take(100),
                    "actorHandle" to actorHandle.take(40).ifBlank { "famegram" },
                    "senderId" to senderId.take(80),
                    "message" to message.take(240).ifBlank { "New activity on your profile" },
                    "relatedPostId" to relatedPostId.take(80),
                    "relatedConversationId" to relatedConversationId.take(80),
                    "relatedProfileId" to relatedProfileId.take(80),
                    "deepLinkDestination" to resolvedDest.take(120),
                    "deliveryStatus" to "BACKEND_CREATED",
                    "expiresAtEpochMs" to expiresAtEpochMs.coerceAtLeast(0L),
                    "fcmErrorSummary" to "",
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

    suspend fun markNotificationOpened(userId: String, notificationDocId: String): Result<Unit> {
        if (notificationDocId.isBlank()) return Result.success(Unit)
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("notifications").document(notificationDocId).update(
                mapOf(
                    "readFlag" to true,
                    "deliveryStatus" to "OPENED"
                )
            ).await()
            Result.success(Unit)
        } catch (_: Exception) {
            Result.success(Unit)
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

    /**
     * Authoritative server-managed redeem code redemption via `redeemAccessCode` Cloud Function.
     * Validates code status, expiry, redemption limits, per-user limits, and writes entitlements atomically.
     */
    suspend fun redeemAccessCodeViaBackend(
        rawCode: String
    ): Result<RedeemCodeEngine.BackendRedemptionResult> {
        return try {
            val normalized = RedeemCodeEngine.normalizeCode(rawCode)
            val formatError = RedeemCodeEngine.validateFormat(normalized)
            if (formatError != null) {
                return Result.failure(IllegalArgumentException(formatError))
            }
            val callable = Firebase.functions.getHttpsCallable("redeemAccessCode")
            val response = callable.call(mapOf("code" to normalized)).await()
            val data = response.getData() as? Map<*, *> ?: emptyMap<String, Any>()
            val result = RedeemCodeEngine.BackendRedemptionResult(
                success = true,
                grantLabel = (data["grantType"] as? String ?: data["grant"] as? String).orEmpty().ifBlank { normalized },
                grantedTier = (data["tier"] as? String).orEmpty(),
                grantsSandbox = (data["grantsSandbox"] as? Boolean) == true,
                expiresAtEpochMs = (data["expiresAtEpochMs"] as? Number)?.toLong() ?: 0L,
                message = (data["message"] as? String).orEmpty().ifBlank { "Access code redeemed successfully." },
                alreadyApplied = (data["alreadyRedeemed"] as? Boolean) == true
            )
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Reconciles and restores any active redeemed entitlements for the signed-in account.
     */
    suspend fun syncRedeemedEntitlementsViaBackend(): Result<String> {
        return try {
            val callable = Firebase.functions.getHttpsCallable("syncAndRestoreRedeemedEntitlements")
            val response = callable.call(emptyMap<String, Any>()).await()
            val data = response.getData() as? Map<*, *> ?: emptyMap<String, Any>()
            val message = (data["message"] as? String).orEmpty().ifBlank { "Entitlements synced." }
            Result.success(message)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
