package com.example.data

import android.util.Log
import com.example.engine.CommunityDiscoveryEngine
import com.example.engine.CommunityLeagueEngine
import com.example.engine.LivingCommunityEngine
import com.example.engine.ProfileIsolationEngine
import com.example.model.Community
import com.example.model.CommunityChatMessage
import com.example.model.CommunityPost
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private const val COMM_TAG = "CommunityRepository"
private const val SYSTEM_AI_OWNER_UID = "system_ai"

/**
 * Community 2.0 Repository:
 * - Real-time observation of BOTH top global communities AND all player-owned communities
 *   (so newly created 1-member or private player communities are never dropped from memory).
 * - Strict separation of authenticated members (`realMemberCount` / `memberUids`) and
 *   bounded simulated audience (`simulatedMemberCount`), with `memberCount = real + simulated`.
 * - Atomic transaction-safe `applyCommunityGrowthAtomic` with idempotency keys (`appliedSyncKeys`),
 *   rolling `growthBuckets` updates, and `acquisitionBySource` tracking.
 * - Atomic transaction-safe `voteCommunityPoll` (prevents race conditions, duplicate votes,
 *   voting after poll close, and supports 2–6 options + separated real/simulated votes).
 * - Private community join-request approval workflow.
 * - Atomic idempotent milestone & mission reward claiming.
 */
class CommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val communitiesCol = db.collection("communities")

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in to access communities.")

    /**
     * Observes global public communities merged with all communities owned by the current user
     * and curated AI communities across all 10 major niches.
     */
    fun observeCommunities(limitCount: Long = 120L): Flow<List<Community>> = callbackFlow {
        val currentUid = auth.currentUser?.uid.orEmpty()
        var topRemote: List<Community> = emptyList()
        var ownedRemote: List<Community> = emptyList()

        fun emitMerged() {
            val remoteById = LinkedHashMap<String, Community>()
            // Owned communities first so they are always guaranteed present
            ownedRemote.forEach { remoteById[it.id] = it }
            topRemote.forEach { if (it.id !in remoteById) remoteById[it.id] = it }

            val merged = mutableListOf<Community>()
            merged.addAll(remoteById.values)
            STARTER_COMMUNITIES.forEach { seed ->
                if (seed.id !in remoteById) merged.add(seed)
            }
            trySend(
                merged.sortedWith(
                    compareByDescending<Community> { it.reconciledMemberCount }
                        .thenBy { it.id }
                )
            )
        }

        val topReg: ListenerRegistration = communitiesCol
            .orderBy("memberCount", Query.Direction.DESCENDING)
            .limit(limitCount)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(COMM_TAG, "Top communities stream warning: ${err.message}")
                    if (topRemote.isEmpty()) emitMerged()
                    return@addSnapshotListener
                }
                topRemote = snap?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(Community::class.java)?.copy(id = doc.id) }.getOrNull()
                } ?: emptyList()
                emitMerged()
            }

        val ownedReg: ListenerRegistration? = if (currentUid.isNotBlank()) {
            communitiesCol
                .whereEqualTo("ownerUid", currentUid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.w(COMM_TAG, "Owned communities stream warning: ${err.message}")
                        return@addSnapshotListener
                    }
                    ownedRemote = snap?.documents?.mapNotNull { doc ->
                        runCatching { doc.toObject(Community::class.java)?.copy(id = doc.id) }.getOrNull()
                    } ?: emptyList()
                    emitMerged()
                }
        } else null

        awaitClose {
            topReg.remove()
            ownedReg?.remove()
        }
    }

    /**
     * Direct Firestore lookup fallback for any community ID (e.g., promo target or deep link).
     */
    suspend fun getCommunityById(communityId: String): Community? {
        if (communityId.isBlank()) return null
        return try {
            val snap = communitiesCol.document(communityId).get().await()
            if (snap.exists()) {
                snap.toObject(Community::class.java)?.copy(id = snap.id)
            } else {
                STARTER_COMMUNITIES.firstOrNull { it.id == communityId }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(COMM_TAG, "getCommunityById($communityId) fallback: ${e.message}")
            STARTER_COMMUNITIES.firstOrNull { it.id == communityId }
        }
    }

    fun observeCommunityPosts(communityId: String, limitCount: Long = 80L): Flow<List<CommunityPost>> = callbackFlow {
        if (communityId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg: ListenerRegistration = communitiesCol.document(communityId)
            .collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(COMM_TAG, "Community posts stream fallback: ${err.message}")
                    trySend(starterPostsFor(communityId))
                    return@addSnapshotListener
                }
                val remote = snap?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(CommunityPost::class.java)?.copy(id = doc.id) }.getOrNull()
                }?.filterNot { it.hiddenByModeration } ?: emptyList()
                val remoteIds = remote.map { it.id }.toSet()
                val merged = remote + starterPostsFor(communityId).filterNot { it.id in remoteIds }
                trySend(merged)
            }
        awaitClose { reg.remove() }
    }

    suspend fun createCommunity(
        name: String,
        description: String,
        category: String,
        coverMediaKey: String,
        visibility: String,
        rules: String,
        ownerHandle: String,
        interestTags: List<String>,
        ownerProfileId: String = ProfileIsolationEngine.PRIMARY_PROFILE_ID
    ): Result<String> {
        return try {
            val uid = requireUid()
            val cleanName = name.trim().take(60)
            if (cleanName.length < 3) {
                return Result.failure(IllegalArgumentException("Community name must be at least 3 characters."))
            }
            val cleanProfileId = ProfileIsolationEngine.normalizeProfileId(ownerProfileId)
            val memberKey = CommunityDiscoveryEngine.membershipKey(uid, cleanProfileId)
            val nowMs = System.currentTimeMillis()
            val initialBuckets = CommunityLeagueEngine.recordGrowthInBuckets(emptyMap(), 1L, 0L, nowMs)
            val docRef = communitiesCol.document()
            docRef.set(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(300),
                    "category" to category.trim().ifBlank { "Creators" }.take(40),
                    "coverMediaKey" to coverMediaKey.ifBlank { "preset_studio" }.take(200),
                    "visibility" to if (visibility.equals("PRIVATE", ignoreCase = true)) "PRIVATE" else "PUBLIC",
                    "rules" to rules.trim().ifBlank {
                        "Be respectful, share original creator work, and keep discussions constructive."
                    }.take(500),
                    "ownerUid" to uid,
                    "ownerProfileId" to cleanProfileId,
                    "ownerHandle" to ownerHandle.trim().ifBlank { "creator" }.take(40),
                    "memberCount" to 1L,
                    "realMemberCount" to 1L,
                    "simulatedMemberCount" to 0L,
                    "simulatedMembersJoinedTotal" to 0L,
                    "simulatedMembersLostTotal" to 0L,
                    "postCount" to 0L,
                    "memberUids" to listOf(memberKey),
                    "pendingJoinRequestUids" to emptyList<String>(),
                    "adminUids" to listOf(uid),
                    "moderatorUids" to emptyList<String>(),
                    "bannedUids" to emptyList<String>(),
                    "interestTags" to interestTags.map { it.trim().take(30) }.filter { it.isNotBlank() }.take(8),
                    "pinnedAnnouncement" to "",
                    "nextEventTitle" to "",
                    "nextEventTimeLabel" to "",
                    "isFeaturedTrending" to false,
                    "isSimulatedSeed" to false,
                    "verifiedCommunity" to false,
                    "growthBuckets" to initialBuckets,
                    "acquisitionBySource" to mapOf("DIRECT" to 1L),
                    "appliedSyncKeys" to emptyList<String>(),
                    "audienceCohortSeed" to (nowMs % 100_000L),
                    "historyStartedAtEpochMs" to nowMs,
                    "lastSimulatedGrowthEpochMs" to nowMs,
                    "claimedMilestoneIds" to emptyList<String>(),
                    "claimedMissionIds" to emptyList<String>(),
                    "activePollVotesCount" to 0L,
                    "activePromotionsCount" to 0L,
                    "previousRank24h" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(COMM_TAG, "createCommunity failed", e)
            Result.failure(e)
        }
    }

    /**
     * Atomically joins, requests to join (if PRIVATE), or leaves a community.
     * Strictly maintains `memberCount == realMemberCount + simulatedMemberCount` and
     * isolates memberships per creator profile via `membershipKey(uid, activeProfileId)`.
     *
     * Returns:
     * - `"JOINED"` when the profile is now a member
     * - `"REQUESTED"` when a join request was submitted to a private community
     * - `"LEFT"` when the profile left or cancelled a join request
     */
    suspend fun joinOrLeaveCommunityStatus(
        community: Community,
        currentlyJoined: Boolean,
        activeProfileId: String = ProfileIsolationEngine.PRIMARY_PROFILE_ID
    ): Result<String> {
        return try {
            val uid = requireUid()
            val normProfile = ProfileIsolationEngine.normalizeProfileId(activeProfileId)
            val memberKey = CommunityDiscoveryEngine.membershipKey(uid, normProfile)
            val docRef = communitiesCol.document(community.id)

            // Persist starter AI community first cleanly (never hijacking ownership!)
            if (community.isSimulatedSeed) {
                ensureSeedCommunityPersisted(community)
            }

            val nowMs = System.currentTimeMillis()
            val outcome = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Community no longer exists.")
                }
                val live = snap.toObject(Community::class.java)?.copy(id = snap.id) ?: community
                val currentMembers = live.memberUids.toMutableList()
                val currentPending = live.pendingJoinRequestUids.toMutableList()
                val simCount = live.effectiveSimulatedMemberCount.coerceAtLeast(0L)

                val isMemberNow = memberKey in currentMembers ||
                    (normProfile == ProfileIsolationEngine.PRIMARY_PROFILE_ID && uid in currentMembers)
                val isOwner = !live.isSimulatedSeed && live.ownerUid == uid &&
                    ProfileIsolationEngine.belongsToActiveProfile(live.ownerProfileId, normProfile)

                val shouldLeave = currentlyJoined || isMemberNow
                if (shouldLeave) {
                    if (isOwner) {
                        throw IllegalStateException("Community owners cannot leave their own community.")
                    }
                    currentMembers.remove(memberKey)
                    if (normProfile == ProfileIsolationEngine.PRIMARY_PROFILE_ID) {
                        currentMembers.remove(uid)
                    }
                    currentPending.remove(memberKey)
                    val nextReal = currentMembers.size.toLong()
                    val nextTotal = nextReal + simCount
                    val nextBuckets = CommunityLeagueEngine.recordGrowthInBuckets(live.growthBuckets, 0L, 1L, nowMs)
                    tx.update(
                        docRef,
                        mapOf(
                            "memberUids" to currentMembers.distinct().take(500),
                            "pendingJoinRequestUids" to currentPending.distinct().take(200),
                            "realMemberCount" to nextReal,
                            "simulatedMemberCount" to simCount,
                            "memberCount" to nextTotal,
                            "growthBuckets" to nextBuckets,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    "LEFT"
                } else if (live.isPrivate && !isOwner) {
                    // Private community: toggle join request cleanly
                    if (memberKey in currentPending) {
                        currentPending.remove(memberKey)
                        tx.update(
                            docRef,
                            mapOf(
                                "pendingJoinRequestUids" to currentPending.distinct().take(200),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        "LEFT"
                    } else {
                        currentPending.add(memberKey)
                        tx.update(
                            docRef,
                            mapOf(
                                "pendingJoinRequestUids" to currentPending.distinct().take(200),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        "REQUESTED"
                    }
                } else {
                    if (memberKey !in currentMembers) currentMembers.add(memberKey)
                    currentPending.remove(memberKey)
                    val nextReal = currentMembers.size.toLong()
                    val nextTotal = nextReal + simCount
                    val nextBuckets = CommunityLeagueEngine.recordGrowthInBuckets(live.growthBuckets, 1L, 0L, nowMs)
                    val nextSources = live.acquisitionBySource.toMutableMap()
                    nextSources["DIRECT"] = (nextSources["DIRECT"] ?: 0L) + 1L
                    val historyStart = if (live.historyStartedAtEpochMs > 0L) live.historyStartedAtEpochMs else nowMs
                    tx.update(
                        docRef,
                        mapOf(
                            "memberUids" to currentMembers.distinct().take(500),
                            "pendingJoinRequestUids" to currentPending.distinct().take(200),
                            "realMemberCount" to nextReal,
                            "simulatedMemberCount" to simCount,
                            "memberCount" to nextTotal,
                            "growthBuckets" to nextBuckets,
                            "acquisitionBySource" to nextSources,
                            "historyStartedAtEpochMs" to historyStart,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    "JOINED"
                }
            }.await()
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(COMM_TAG, "joinOrLeaveCommunity failed for ${community.id}", e)
            Result.failure(e)
        }
    }

    /**
     * Backward-compatible boolean wrapper around [joinOrLeaveCommunityStatus].
     */
    suspend fun joinOrLeaveCommunity(
        community: Community,
        currentlyJoined: Boolean,
        activeProfileId: String = ProfileIsolationEngine.PRIMARY_PROFILE_ID
    ): Result<Boolean> = joinOrLeaveCommunityStatus(community, currentlyJoined, activeProfileId)
        .map { it == "JOINED" }

    /**
     * Owner/admin approval or rejection for pending join requests on a PRIVATE community.
     */
    suspend fun respondToJoinRequest(
        communityId: String,
        requesterKey: String,
        approve: Boolean
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val docRef = communitiesCol.document(communityId)
            val nowMs = System.currentTimeMillis()
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val live = snap.toObject(Community::class.java)?.copy(id = snap.id)
                    ?: throw IllegalStateException("Community not found.")
                if (live.ownerUid != uid && uid !in live.adminUids) {
                    throw IllegalStateException("Only community owners or admins can review join requests.")
                }
                val pending = live.pendingJoinRequestUids.toMutableList()
                pending.remove(requesterKey)
                val members = live.memberUids.toMutableList()
                val simCount = live.effectiveSimulatedMemberCount
                val nextBuckets = if (approve && requesterKey !in members) {
                    members.add(requesterKey)
                    CommunityLeagueEngine.recordGrowthInBuckets(live.growthBuckets, 1L, 0L, nowMs)
                } else {
                    live.growthBuckets
                }
                val nextReal = members.size.toLong()
                tx.update(
                    docRef,
                    mapOf(
                        "memberUids" to members.distinct().take(500),
                        "pendingJoinRequestUids" to pending.distinct().take(200),
                        "realMemberCount" to nextReal,
                        "simulatedMemberCount" to simCount,
                        "memberCount" to (nextReal + simCount),
                        "growthBuckets" to nextBuckets,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(COMM_TAG, "respondToJoinRequest failed", e)
            Result.failure(e)
        }
    }

    /**
     * Atomic, idempotent simulated audience growth sync for promotions, bio links, and organic discovery.
     *
     * Guarantees:
     * - Idempotent via [syncKey] inside `appliedSyncKeys` (retrying after transient error NEVER double-adds).
     * - Strictly keeps `memberCount == realMemberCount + simulatedMemberCount`.
     * - Updates `growthBuckets` (hourly & daily rolling windows for leaderboards) and `acquisitionBySource`.
     * - Returns `Result.failure` if Firestore fails so the caller retains `pendingMembersToSync` for retry.
     */
    suspend fun applyCommunityGrowthAtomic(
        communityId: String,
        joinedDelta: Long,
        lostDelta: Long = 0L,
        source: String = "ORGANIC",
        syncKey: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Result<Long> {
        if (communityId.isBlank() || (joinedDelta <= 0L && lostDelta <= 0L)) {
            return Result.success(0L)
        }
        return try {
            requireUid()
            val cleanSource = source.trim().uppercase().ifBlank { "ORGANIC" }
            val cleanKey = syncKey.trim().take(80)
            val docRef = communitiesCol.document(communityId)

            val applied = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Target community $communityId no longer exists.")
                }
                val live = snap.toObject(Community::class.java)?.copy(id = snap.id)
                    ?: throw IllegalStateException("Invalid community document.")
                if (cleanKey.isNotBlank() && cleanKey in live.appliedSyncKeys) {
                    return@runTransaction 0L
                }
                val safeJoined = joinedDelta.coerceAtLeast(0L)
                val safeLost = lostDelta.coerceAtLeast(0L)
                val realCount = live.effectiveRealMemberCount
                val currentSim = live.effectiveSimulatedMemberCount
                val nextSim = (currentSim + safeJoined - safeLost).coerceAtLeast(0L)
                val actualJoined = if (safeJoined > 0L) safeJoined else 0L
                val actualLost = (currentSim + actualJoined - nextSim).coerceAtLeast(0L)
                val nextTotal = realCount + nextSim

                val nextBuckets = CommunityLeagueEngine.recordGrowthInBuckets(
                    existingBuckets = live.growthBuckets,
                    joinedDelta = actualJoined,
                    lostDelta = actualLost,
                    nowEpochMs = nowEpochMs
                )
                val nextSources = live.acquisitionBySource.toMutableMap()
                if (actualJoined > 0L) {
                    nextSources[cleanSource] = (nextSources[cleanSource] ?: 0L) + actualJoined
                }
                val nextSyncKeys = if (cleanKey.isNotBlank()) {
                    (live.appliedSyncKeys + cleanKey).distinct().takeLast(40)
                } else {
                    live.appliedSyncKeys
                }
                val historyStart = if (live.historyStartedAtEpochMs > 0L) live.historyStartedAtEpochMs else nowEpochMs

                tx.update(
                    docRef,
                    mapOf(
                        "realMemberCount" to realCount,
                        "simulatedMemberCount" to nextSim,
                        "memberCount" to nextTotal,
                        "simulatedMembersJoinedTotal" to (live.simulatedMembersJoinedTotal + actualJoined),
                        "simulatedMembersLostTotal" to (live.simulatedMembersLostTotal + actualLost),
                        "growthBuckets" to nextBuckets,
                        "acquisitionBySource" to nextSources,
                        "appliedSyncKeys" to nextSyncKeys,
                        "historyStartedAtEpochMs" to historyStart,
                        "lastSimulatedGrowthEpochMs" to nowEpochMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                actualJoined
            }.await()
            Result.success(applied)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(COMM_TAG, "applyCommunityGrowthAtomic failed for $communityId: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Backward-compatible entry point delegating to [applyCommunityGrowthAtomic].
     */
    suspend fun incrementCommunityMembersFromPromo(
        communityId: String,
        joinedDelta: Long,
        source: String = "AD",
        syncKey: String = "promo_${communityId}_${System.currentTimeMillis() / 1000L}_$joinedDelta"
    ): Result<Long> = applyCommunityGrowthAtomic(
        communityId = communityId,
        joinedDelta = joinedDelta,
        lostDelta = 0L,
        source = source,
        syncKey = syncKey
    )

    suspend fun publishCommunityPost(
        community: Community,
        authorHandle: String,
        authorDisplayName: String,
        authorRole: String,
        postType: String,
        text: String,
        mediaKey: String = "",
        mediaType: String = "NONE",
        pollQuestion: String = "",
        pollOptions: List<String> = emptyList(),
        pollDurationHours: Long = 0L,
        eventTimeLabel: String = "",
        channelName: String = "General",
        eventType: String = "",
        eventDurationMinutes: Long = 60L,
        eventRewardCoins: Long = 100L,
        eventRules: String = "",
        allowMultipleChoice: Boolean = false
    ): Result<String> {
        return try {
            val uid = requireUid()
            val cleanType = when (postType.uppercase()) {
                "POLL", "ANNOUNCEMENT", "EVENT" -> postType.uppercase()
                else -> "POST"
            }
            val cleanOptions = pollOptions.map { it.trim().take(80) }.filter { it.isNotBlank() }.distinct().take(6)
            if (cleanType == "POLL") {
                if (pollQuestion.trim().length < 3) {
                    return Result.failure(IllegalArgumentException("Enter a poll question (at least 3 characters)."))
                }
                if (cleanOptions.size < 2) {
                    return Result.failure(IllegalArgumentException("Add at least 2 distinct poll options (up to 6)."))
                }
            }
            if (cleanType != "POLL" && text.trim().isEmpty() && mediaKey.isBlank()) {
                return Result.failure(IllegalArgumentException("Post cannot be empty."))
            }
            if (community.isSimulatedSeed) {
                ensureSeedCommunityPersisted(community)
            }
            val nowMs = System.currentTimeMillis()
            val safeDuration = pollDurationHours.coerceIn(0L, 168L)
            val closesAt = if (cleanType == "POLL" && safeDuration > 0L) nowMs + safeDuration * 3_600_000L else 0L
            val zeros = List(cleanOptions.size) { 0L }
            val safeChannel = channelName.trim().ifBlank {
                when (cleanType) {
                    "ANNOUNCEMENT" -> "Announcements"
                    "EVENT" -> "Events"
                    else -> "General"
                }
            }.take(32)
            val safeEventType = if (cleanType == "EVENT") eventType.trim().ifBlank { "Q_AND_A" }.take(32) else ""

            val postRef = communitiesCol.document(community.id).collection("posts").document()
            postRef.set(
                mapOf(
                    "communityId" to community.id,
                    "authorUid" to uid,
                    "authorHandle" to authorHandle.trim().take(40),
                    "authorDisplayName" to authorDisplayName.trim().take(60),
                    "authorRole" to authorRole.uppercase(),
                    "isSimulatedAiAuthor" to false,
                    "postType" to cleanType,
                    "channelName" to safeChannel,
                    "text" to text.trim().take(600),
                    "mediaKey" to mediaKey.take(250),
                    "mediaType" to mediaType.uppercase().ifBlank { "NONE" },
                    "pollQuestion" to pollQuestion.trim().take(180),
                    "pollOptions" to cleanOptions,
                    "pollVotes" to zeros,
                    "realPollVotes" to zeros,
                    "simulatedPollVotes" to zeros,
                    "votedUids" to emptyList<String>(),
                    "userVoteChoices" to emptyMap<String, Int>(),
                    "pollDurationHours" to safeDuration,
                    "pollClosesAtEpochMs" to closesAt,
                    "simulatedVotersApplied" to 0L,
                    "lastPollSimEpochMs" to nowMs,
                    "allowMultipleChoice" to (cleanType == "POLL" && allowMultipleChoice),
                    "eventTimeLabel" to eventTimeLabel.trim().take(60),
                    "eventType" to safeEventType,
                    "eventStatus" to if (cleanType == "EVENT") "LIVE" else "UPCOMING",
                    "eventStartEpochMs" to if (cleanType == "EVENT") nowMs else 0L,
                    "eventDurationMinutes" to eventDurationMinutes.coerceIn(15L, 1440L),
                    "eventParticipantCount" to if (cleanType == "EVENT") 1L else 0L,
                    "eventRewardCoins" to eventRewardCoins.coerceIn(25L, 500L),
                    "eventRewardClaimed" to false,
                    "eventRules" to eventRules.trim().take(240),
                    "likesCount" to 0L,
                    "simulatedLikesCount" to 0L,
                    "reactionCounts" to emptyMap<String, Long>(),
                    "likedByUids" to emptyList<String>(),
                    "comments" to emptyList<String>(),
                    "totalCommentsCount" to 0L,
                    "sharesCount" to 0L,
                    "savesCount" to 0L,
                    "reachCount" to 0L,
                    "publishedEpochMs" to nowMs,
                    "lastEngagementSimEpochMs" to 0L,
                    "reportCount" to 0L,
                    "hiddenByModeration" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val commUpdates = mutableMapOf<String, Any>(
                "postCount" to FieldValue.increment(1L),
                "lastOwnerActivityEpochMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanType == "ANNOUNCEMENT" && community.ownerUid == uid) {
                commUpdates["pinnedAnnouncement"] = text.trim().take(240)
            }
            if (cleanType == "EVENT" && community.ownerUid == uid) {
                commUpdates["nextEventTitle"] = text.trim().lines().firstOrNull().orEmpty().take(100)
                commUpdates["nextEventTimeLabel"] = eventTimeLabel.trim().take(60)
            }
            runCatching { communitiesCol.document(community.id).update(commUpdates).await() }
            Result.success(postRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(COMM_TAG, "publishCommunityPost failed", e)
            Result.failure(e)
        }
    }

    /**
     * Transaction-safe poll voting:
     * - Atomically checks that poll is open, optionIndex is in bounds, and user hasn't voted yet.
     * - Works seamlessly on both user-created polls AND persisted starter community polls.
     * - Keeps authenticated `realPollVotes` strictly separate from `simulatedPollVotes`,
     *   updating `pollVotes[i] = realPollVotes[i] + simulatedPollVotes[i]`.
     */
    suspend fun voteCommunityPoll(
        communityId: String,
        post: CommunityPost,
        optionIndex: Int
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            if (post.postType != "POLL" || optionIndex !in post.pollOptions.indices) {
                return Result.failure(IllegalArgumentException("Invalid poll option."))
            }
            val nowMs = System.currentTimeMillis()
            if (post.isPollClosed(nowMs)) {
                return Result.failure(IllegalStateException("This poll has closed."))
            }

            // If voting on a starter seed poll, persist the seed community & poll cleanly first
            if (post.id.startsWith("seed_")) {
                val seedComm = STARTER_COMMUNITIES.firstOrNull { it.id == communityId }
                if (seedComm != null) ensureSeedCommunityPersisted(seedComm)
                ensureSeedPostPersisted(communityId, post)
            }

            val postRef = communitiesCol.document(communityId).collection("posts").document(post.id)
            val commRef = communitiesCol.document(communityId)
            db.runTransaction { tx ->
                val snap = tx.get(postRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Poll no longer exists.")
                }
                val live = snap.toObject(CommunityPost::class.java)?.copy(id = snap.id) ?: post
                if (live.isPollClosed(nowMs)) {
                    throw IllegalStateException("This poll has already closed.")
                }
                if (optionIndex !in live.pollOptions.indices) {
                    throw IllegalArgumentException("Selected poll option is out of range.")
                }
                val voteChoiceKey = if (live.allowMultipleChoice) "${uid}_$optionIndex" else uid
                if (voteChoiceKey in live.votedUids || (!live.allowMultipleChoice && uid in live.votedUids)) {
                    throw IllegalStateException(
                        if (live.allowMultipleChoice) "You already selected this option."
                        else "You have already voted in this poll."
                    )
                }

                val optionCount = live.pollOptions.size
                val baseReal = if (live.realPollVotes.isNotEmpty()) {
                    List(optionCount) { idx -> live.realPollVotes.getOrElse(idx) { 0L }.coerceAtLeast(0L) }
                } else {
                    if (live.isSimulatedAiAuthor) List(optionCount) { 0L }
                    else List(optionCount) { idx -> live.pollVotes.getOrElse(idx) { 0L }.coerceAtLeast(0L) }
                }
                val baseSim = if (live.simulatedPollVotes.isNotEmpty()) {
                    List(optionCount) { idx -> live.simulatedPollVotes.getOrElse(idx) { 0L }.coerceAtLeast(0L) }
                } else {
                    if (live.isSimulatedAiAuthor) {
                        List(optionCount) { idx -> live.pollVotes.getOrElse(idx) { 0L }.coerceAtLeast(0L) }
                    } else List(optionCount) { 0L }
                }

                val nextReal = baseReal.toMutableList()
                nextReal[optionIndex] = nextReal[optionIndex] + 1L
                val nextTotal = List(optionCount) { idx -> nextReal[idx] + baseSim[idx] }
                val nextChoices = live.userVoteChoices.toMutableMap().apply { put(uid, optionIndex) }
                val nextVoters = (live.votedUids + voteChoiceKey).distinct()

                tx.update(
                    postRef,
                    mapOf(
                        "realPollVotes" to nextReal,
                        "simulatedPollVotes" to baseSim,
                        "pollVotes" to nextTotal,
                        "votedUids" to nextVoters,
                        "userVoteChoices" to nextChoices,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            runCatching {
                commRef.update(
                    mapOf(
                        "activePollVotesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(COMM_TAG, "voteCommunityPoll failed: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Atomically applies progressive, bounded simulated poll votes without touching real user votes.
     */
    suspend fun applySimulatedPollVotesAtomic(
        communityId: String,
        postId: String,
        optionDeltas: List<Long>,
        totalNewVoters: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Result<Unit> {
        if (totalNewVoters <= 0L || optionDeltas.isEmpty() || postId.startsWith("seed_")) {
            return Result.success(Unit)
        }
        return try {
            requireUid()
            val postRef = communitiesCol.document(communityId).collection("posts").document(postId)
            val commRef = communitiesCol.document(communityId)
            db.runTransaction { tx ->
                val snap = tx.get(postRef)
                if (!snap.exists()) return@runTransaction
                val live = snap.toObject(CommunityPost::class.java)?.copy(id = snap.id) ?: return@runTransaction
                if (live.postType != "POLL" || live.isPollClosed(nowMs)) return@runTransaction
                val count = live.pollOptions.size
                if (count < 2) return@runTransaction

                val baseReal = List(count) { idx -> live.realPollVotes.getOrElse(idx) { 0L }.coerceAtLeast(0L) }
                val baseSim = if (live.simulatedPollVotes.isNotEmpty()) {
                    List(count) { idx -> live.simulatedPollVotes.getOrElse(idx) { 0L }.coerceAtLeast(0L) }
                } else {
                    List(count) { idx -> (live.pollVotes.getOrElse(idx) { 0L } - baseReal[idx]).coerceAtLeast(0L) }
                }
                val nextSim = List(count) { idx -> baseSim[idx] + optionDeltas.getOrElse(idx) { 0L }.coerceAtLeast(0L) }
                val nextTotal = List(count) { idx -> baseReal[idx] + nextSim[idx] }

                tx.update(
                    postRef,
                    mapOf(
                        "realPollVotes" to baseReal,
                        "simulatedPollVotes" to nextSim,
                        "pollVotes" to nextTotal,
                        "simulatedVotersApplied" to (live.simulatedVotersApplied + totalNewVoters),
                        "lastPollSimEpochMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            runCatching {
                commRef.update(
                    mapOf(
                        "activePollVotesCount" to FieldValue.increment(totalNewVoters),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(COMM_TAG, "applySimulatedPollVotesAtomic warning: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Atomically claims a Community Milestone or Daily/Weekly Mission reward once, crediting
     * the player's Creator Coins wallet and recording a `CoinTransaction`.
     */
    suspend fun claimCommunityRewardAtomic(
        communityId: String,
        rewardId: String,
        isMission: Boolean,
        rewardTitle: String,
        coinReward: Long,
        reputationReward: Long = 0L
    ): Result<Long> {
        return try {
            val uid = requireUid()
            val commRef = communitiesCol.document(communityId)
            val userRef = db.collection("users").document(uid)
            val txDocRef = userRef.collection("transactions").document()
            val safeCoins = coinReward.coerceIn(1L, 10_000L)
            val safeRep = reputationReward.coerceIn(0L, 1_000L)

            val awarded = db.runTransaction { tx ->
                val commSnap = tx.get(commRef)
                val liveComm = commSnap.toObject(Community::class.java)?.copy(id = commSnap.id)
                    ?: throw IllegalStateException("Community not found.")
                if (liveComm.ownerUid != uid) {
                    throw IllegalStateException("Only the community owner can claim community rewards.")
                }
                val alreadyClaimed = if (isMission) {
                    rewardId in liveComm.claimedMissionIds
                } else {
                    rewardId in liveComm.claimedMilestoneIds
                }
                if (alreadyClaimed) {
                    throw IllegalStateException("Reward already claimed.")
                }

                val userSnap = tx.get(userRef)
                val curCoins = userSnap.getLong("coins") ?: 0L
                val curEarned = userSnap.getLong("totalCoinsEarned") ?: 0L
                val curRep = userSnap.getLong("reputation") ?: 0L
                val nextCoins = curCoins + safeCoins

                if (isMission) {
                    val nextClaimed = (liveComm.claimedMissionIds + rewardId).distinct().takeLast(60)
                    tx.update(
                        commRef,
                        mapOf(
                            "claimedMissionIds" to nextClaimed,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val nextClaimed = (liveComm.claimedMilestoneIds + rewardId).distinct().takeLast(40)
                    tx.update(
                        commRef,
                        mapOf(
                            "claimedMilestoneIds" to nextClaimed,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.update(
                    userRef,
                    mapOf(
                        "coins" to nextCoins,
                        "totalCoinsEarned" to (curEarned + safeCoins),
                        "reputation" to (curRep + safeRep).coerceAtMost(100_000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txDocRef,
                    mapOf(
                        "userId" to uid,
                        "category" to if (isMission) "DAILY" else "MILESTONE",
                        "title" to "Community Reward: ${rewardTitle.take(60)}",
                        "amount" to safeCoins,
                        "balanceAfter" to nextCoins,
                        "isPurchasedSource" to false,
                        "referenceId" to rewardId.take(80),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                safeCoins
            }.await()
            Result.success(awarded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(COMM_TAG, "claimCommunityRewardAtomic failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun toggleLikeCommunityPost(communityId: String, post: CommunityPost): Result<Unit> {
        return try {
            val uid = requireUid()
            if (post.id.startsWith("seed_")) {
                val seedComm = STARTER_COMMUNITIES.firstOrNull { it.id == communityId }
                if (seedComm != null) ensureSeedCommunityPersisted(seedComm)
                ensureSeedPostPersisted(communityId, post)
            }
            val postRef = communitiesCol.document(communityId).collection("posts").document(post.id)
            db.runTransaction { tx ->
                val snap = tx.get(postRef)
                val live = snap.toObject(CommunityPost::class.java)?.copy(id = snap.id) ?: post
                val liked = uid in live.likedByUids
                val nextUids = if (liked) live.likedByUids - uid else (live.likedByUids + uid).distinct()
                val nextCount = (live.likesCount + if (liked) -1L else 1L).coerceAtLeast(0L)
                tx.update(
                    postRef,
                    mapOf(
                        "likedByUids" to nextUids,
                        "likesCount" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addCommentToCommunityPost(
        communityId: String,
        post: CommunityPost,
        authorHandle: String,
        commentText: String
    ): Result<Unit> {
        return try {
            requireUid()
            val clean = commentText.trim().take(240)
            if (clean.isEmpty()) return Result.success(Unit)
            if (post.id.startsWith("seed_")) {
                val seedComm = STARTER_COMMUNITIES.firstOrNull { it.id == communityId }
                if (seedComm != null) ensureSeedCommunityPersisted(seedComm)
                ensureSeedPostPersisted(communityId, post)
            }
            val entry = "${authorHandle.trim().ifBlank { "creator" }}|$clean"
            val postRef = communitiesCol.document(communityId).collection("posts").document(post.id)
            db.runTransaction { tx ->
                val snap = tx.get(postRef)
                val live = snap.toObject(CommunityPost::class.java)?.copy(id = snap.id) ?: post
                val next = (listOf(entry) + live.comments).take(50)
                tx.update(
                    postRef,
                    mapOf(
                        "comments" to next,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reportOrHideCommunityPost(
        communityId: String,
        post: CommunityPost,
        hideForModeration: Boolean
    ): Result<Unit> {
        return try {
            requireUid()
            if (post.id.startsWith("seed_")) return Result.success(Unit)
            val updates = mutableMapOf<String, Any>(
                "reportCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (hideForModeration) updates["hiddenByModeration"] = true
            communitiesCol.document(communityId).collection("posts").document(post.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCommunityDetails(
        communityId: String,
        name: String,
        description: String,
        rules: String,
        isPrivate: Boolean
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val cleanName = name.trim().take(60)
            if (cleanName.length < 3) {
                return Result.failure(IllegalArgumentException("Community name must be at least 3 characters."))
            }
            val docRef = communitiesCol.document(communityId)
            val snap = docRef.get().await()
            if (snap.getString("ownerUid") != uid) {
                return Result.failure(IllegalStateException("Only the community owner can edit this community."))
            }
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(300),
                    "rules" to rules.trim().take(500),
                    "visibility" to if (isPrivate) "PRIVATE" else "PUBLIC",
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

    suspend fun deleteCommunity(communityId: String): Result<Unit> {
        return try {
            val uid = requireUid()
            val docRef = communitiesCol.document(communityId)
            val snap = docRef.get().await()
            if (snap.exists() && snap.getString("ownerUid") != uid) {
                return Result.failure(IllegalStateException("Only the community owner can delete this community."))
            }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- FAMEGRAM 5.0: LIVING COMMUNITY POST ENGAGEMENT, CHAT, CHANNELS & EVENTS ---

    /**
     * Fetches a bounded recent snapshot of posts for a community so background/offline
     * ticks can advance engagement & polls even when that community screen isn't open.
     */
    suspend fun getRecentCommunityPosts(communityId: String, limitCount: Long = 12L): List<CommunityPost> {
        if (communityId.isBlank()) return emptyList()
        return try {
            val snap = communitiesCol.document(communityId)
                .collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                runCatching { doc.toObject(CommunityPost::class.java)?.copy(id = doc.id) }.getOrNull()
            }.filterNot { it.hiddenByModeration }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(COMM_TAG, "getRecentCommunityPosts($communityId) warning: ${e.message}")
            emptyList()
        }
    }

    /**
     * Atomically applies simulated engagement (reach, likes, reactions, aggregate comment count,
     * bounded contextual visible comments, shares, saves, and event participants) to a community post.
     */
    suspend fun applyCommunityPostEngagementAtomic(
        communityId: String,
        postId: String,
        delta: LivingCommunityEngine.CommunityPostEngagementDelta
    ): Result<Unit> {
        if (!delta.hasChanges || postId.startsWith("seed_")) return Result.success(Unit)
        return try {
            requireUid()
            val postRef = communitiesCol.document(communityId).collection("posts").document(postId)
            val commRef = communitiesCol.document(communityId)
            db.runTransaction { tx ->
                val snap = tx.get(postRef)
                if (!snap.exists()) return@runTransaction
                val live = snap.toObject(CommunityPost::class.java)?.copy(id = snap.id) ?: return@runTransaction
                if (live.lastEngagementSimEpochMs >= delta.newLastSimEpochMs) return@runTransaction

                val nextSimLikes = live.simulatedLikesCount + delta.likesDelta
                val nextLikes = maxOf(live.likesCount + delta.likesDelta, live.likedByUids.size.toLong() + nextSimLikes)
                val mergedReactions = live.reactionCounts.toMutableMap()
                delta.reactionDeltas.forEach { (k, v) ->
                    mergedReactions[k] = (mergedReactions[k] ?: 0L) + v
                }
                val mergedComments = (delta.visibleCommentsToAdd + live.comments)
                    .distinct()
                    .take(LivingCommunityEngine.MAX_VISIBLE_COMMENTS_PER_POST)
                val nextTotalComments = maxOf(
                    live.effectiveTotalCommentsCount + delta.totalCommentsDelta,
                    mergedComments.size.toLong()
                )
                val updates = mutableMapOf<String, Any>(
                    "likesCount" to nextLikes,
                    "simulatedLikesCount" to nextSimLikes,
                    "reactionCounts" to mergedReactions,
                    "comments" to mergedComments,
                    "totalCommentsCount" to nextTotalComments,
                    "sharesCount" to (live.sharesCount + delta.sharesDelta),
                    "savesCount" to (live.savesCount + delta.savesDelta),
                    "reachCount" to (live.reachCount + delta.reachDelta),
                    "lastEngagementSimEpochMs" to delta.newLastSimEpochMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (live.postType == "EVENT") {
                    updates["eventStatus"] = delta.updatedEventStatus
                    updates["eventParticipantCount"] = maxOf(live.eventParticipantCount, delta.updatedEventParticipants)
                }
                tx.update(postRef, updates)
            }.await()

            if (delta.likesDelta > 0L || delta.totalCommentsDelta > 0L) {
                runCatching {
                    commRef.update(
                        mapOf(
                            "totalSimulatedLikes" to FieldValue.increment(delta.likesDelta),
                            "totalSimulatedComments" to FieldValue.increment(delta.totalCommentsDelta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(COMM_TAG, "applyCommunityPostEngagementAtomic warning: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Persists computed Community Health (0..100), Loyalty (0..100), Online & Daily Active cohorts.
     */
    suspend fun updateCommunityHealthAndStatsAtomic(
        communityId: String,
        healthScore: Int,
        loyaltyScore: Int,
        onlineSimulatedCount: Long,
        dailyActiveSimulatedCount: Long,
        warScore: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Result<Unit> {
        if (communityId.isBlank()) return Result.success(Unit)
        return try {
            val uid = requireUid()
            val docRef = communitiesCol.document(communityId)
            val snap = docRef.get().await()
            if (!snap.exists() || snap.getString("ownerUid") != uid) return Result.success(Unit)
            docRef.update(
                mapOf(
                    "healthScore" to healthScore.coerceIn(0, 100),
                    "loyaltyScore" to loyaltyScore.coerceIn(0, 100),
                    "onlineSimulatedCount" to onlineSimulatedCount.coerceAtLeast(0L),
                    "dailyActiveSimulatedCount" to dailyActiveSimulatedCount.coerceAtLeast(0L),
                    "communityWarScore" to warScore.coerceAtLeast(0L),
                    "lastEngagementTickEpochMs" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(COMM_TAG, "updateCommunityHealthAndStatsAtomic warning: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Saves a simulated member discussion post for an owner's active community.
     */
    suspend fun publishSimulatedMemberPost(communityId: String, post: CommunityPost): Result<Unit> {
        return try {
            val uid = requireUid()
            val commSnap = communitiesCol.document(communityId).get().await()
            if (!commSnap.exists() || commSnap.getString("ownerUid") != uid) return Result.success(Unit)
            val postRef = communitiesCol.document(communityId).collection("posts").document(post.id)
            postRef.set(
                mapOf(
                    "communityId" to communityId,
                    "authorUid" to uid,
                    "authorHandle" to post.authorHandle,
                    "authorDisplayName" to post.authorDisplayName,
                    "authorRole" to post.authorRole,
                    "isSimulatedAiAuthor" to true,
                    "postType" to "POST",
                    "channelName" to post.channelName,
                    "text" to post.text.take(400),
                    "mediaKey" to "",
                    "mediaType" to "NONE",
                    "likesCount" to 0L,
                    "simulatedLikesCount" to 0L,
                    "reactionCounts" to emptyMap<String, Long>(),
                    "likedByUids" to emptyList<String>(),
                    "comments" to emptyList<String>(),
                    "totalCommentsCount" to 0L,
                    "sharesCount" to 0L,
                    "savesCount" to 0L,
                    "reachCount" to 0L,
                    "publishedEpochMs" to post.publishedEpochMs,
                    "lastEngagementSimEpochMs" to 0L,
                    "reportCount" to 0L,
                    "hiddenByModeration" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(COMM_TAG, "publishSimulatedMemberPost warning: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Real-time observer for bounded community chat messages across channels.
     */
    fun observeCommunityChat(communityId: String, limitCount: Long = 60L): Flow<List<CommunityChatMessage>> = callbackFlow {
        if (communityId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg: ListenerRegistration = communitiesCol.document(communityId)
            .collection("chat")
            .orderBy("createdAtEpochMs", Query.Direction.DESCENDING)
            .limit(limitCount)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(COMM_TAG, "observeCommunityChat warning: ${err.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val msgs = snap?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(CommunityChatMessage::class.java)?.copy(id = doc.id) }.getOrNull()
                }?.sortedBy { it.createdAtEpochMs } ?: emptyList()
                trySend(msgs)
            }
        awaitClose { reg.remove() }
    }

    suspend fun sendCommunityChatMessage(
        community: Community,
        channelName: String,
        senderHandle: String,
        senderDisplayName: String,
        senderRole: String,
        text: String,
        replyToHandle: String = "",
        replyToSnippet: String = ""
    ): Result<String> {
        return try {
            val uid = requireUid()
            val clean = text.trim().take(320)
            if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
            if (community.isSimulatedSeed) {
                ensureSeedCommunityPersisted(community)
            }
            val nowMs = System.currentTimeMillis()
            val mentions = Regex("@([A-Za-z0-9._]+)").findAll(clean).map { it.groupValues[1] }.distinct().take(5).toList()
            val msgRef = communitiesCol.document(community.id).collection("chat").document()
            msgRef.set(
                mapOf(
                    "communityId" to community.id,
                    "channelName" to channelName.trim().ifBlank { "General" }.take(32),
                    "senderUid" to uid,
                    "senderHandle" to senderHandle.trim().take(40),
                    "senderDisplayName" to senderDisplayName.trim().take(60),
                    "senderRole" to senderRole.uppercase(),
                    "personalityTag" to if (senderRole.equals("OWNER", ignoreCase = true)) "Host" else "Member",
                    "isSimulated" to false,
                    "text" to clean,
                    "replyToHandle" to replyToHandle.trim().take(40),
                    "replyToSnippet" to replyToSnippet.trim().take(64),
                    "mentionedHandles" to mentions,
                    "reactionCounts" to emptyMap<String, Long>(),
                    "pinned" to false,
                    "createdAtEpochMs" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (community.ownerUid == uid) {
                runCatching {
                    communitiesCol.document(community.id).update(
                        mapOf(
                            "lastOwnerActivityEpochMs" to nowMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addSimulatedChatMessagesBatch(
        community: Community,
        messages: List<CommunityChatMessage>
    ): Result<Unit> {
        if (messages.isEmpty()) return Result.success(Unit)
        return try {
            val uid = requireUid()
            if (community.isSimulatedSeed) {
                ensureSeedCommunityPersisted(community)
            }
            val batch = db.batch()
            val chatCol = communitiesCol.document(community.id).collection("chat")
            messages.take(LivingCommunityEngine.MAX_SIM_CHAT_BATCH_PER_TICK).forEach { msg ->
                val ref = chatCol.document(msg.id.ifBlank { "sim_${System.currentTimeMillis()}" })
                batch.set(
                    ref,
                    mapOf(
                        "communityId" to community.id,
                        "channelName" to msg.channelName.ifBlank { "General" },
                        "senderUid" to uid,
                        "senderHandle" to msg.senderHandle,
                        "senderDisplayName" to msg.senderDisplayName,
                        "senderRole" to msg.senderRole,
                        "personalityTag" to msg.personalityTag,
                        "isSimulated" to true,
                        "text" to msg.text.take(320),
                        "replyToHandle" to msg.replyToHandle,
                        "replyToSnippet" to msg.replyToSnippet,
                        "mentionedHandles" to msg.mentionedHandles,
                        "reactionCounts" to msg.reactionCounts,
                        "pinned" to false,
                        "createdAtEpochMs" to msg.createdAtEpochMs,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            if (community.ownerUid == uid) {
                runCatching {
                    communitiesCol.document(community.id).update(
                        mapOf(
                            "totalSimulatedChatMessages" to FieldValue.increment(messages.size.toLong()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(COMM_TAG, "addSimulatedChatMessagesBatch warning: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun reactToCommunityChatMessage(communityId: String, messageId: String, emoji: String): Result<Unit> {
        return try {
            requireUid()
            val ref = communitiesCol.document(communityId).collection("chat").document(messageId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val live = snap.toObject(CommunityChatMessage::class.java) ?: return@runTransaction
                val next = live.reactionCounts.toMutableMap()
                next[emoji] = (next[emoji] ?: 0L) + 1L
                tx.update(ref, mapOf("reactionCounts" to next))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun togglePinCommunityChatMessage(communityId: String, messageId: String, pinned: Boolean): Result<Unit> {
        return try {
            requireUid()
            communitiesCol.document(communityId).collection("chat").document(messageId)
                .update(mapOf("pinned" to pinned))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCommunityChannels(communityId: String, channels: List<String>): Result<Unit> {
        return try {
            val uid = requireUid()
            val clean = channels.map { it.trim().take(28) }.filter { it.length >= 2 }.distinct().take(12)
            if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Keep at least one community channel."))
            val docRef = communitiesCol.document(communityId)
            val snap = docRef.get().await()
            if (snap.getString("ownerUid") != uid) {
                return Result.failure(IllegalStateException("Only the community owner can manage channels."))
            }
            docRef.update(
                mapOf(
                    "channels" to clean,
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

    /**
     * Strictly idempotent Community Event reward settlement (prevents duplicate claims).
     */
    suspend fun claimCommunityEventRewardAtomic(
        communityId: String,
        eventPostId: String
    ): Result<Long> {
        return try {
            val uid = requireUid()
            val commRef = communitiesCol.document(communityId)
            val postRef = commRef.collection("posts").document(eventPostId)
            val userRef = db.collection("users").document(uid)
            val txDocRef = userRef.collection("transactions").document()

            val coins = db.runTransaction { tx ->
                val commSnap = tx.get(commRef)
                val liveComm = commSnap.toObject(Community::class.java)?.copy(id = commSnap.id)
                    ?: throw IllegalStateException("Community not found.")
                if (liveComm.ownerUid != uid) {
                    throw IllegalStateException("Only the community owner can claim event rewards.")
                }
                val postSnap = tx.get(postRef)
                val livePost = postSnap.toObject(CommunityPost::class.java)?.copy(id = postSnap.id)
                    ?: throw IllegalStateException("Event not found.")
                if (livePost.postType != "EVENT") {
                    throw IllegalStateException("Selected post is not a community event.")
                }
                if (livePost.eventRewardClaimed) {
                    throw IllegalStateException("Event reward already claimed.")
                }
                val reward = livePost.eventRewardCoins.coerceIn(25L, 500L)
                val userSnap = tx.get(userRef)
                val curCoins = userSnap.getLong("coins") ?: 0L
                val curEarned = userSnap.getLong("totalCoinsEarned") ?: 0L
                val nextCoins = curCoins + reward

                tx.update(
                    postRef,
                    mapOf(
                        "eventRewardClaimed" to true,
                        "eventStatus" to "COMPLETED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    commRef,
                    mapOf(
                        "eventsCompletedCount" to (liveComm.eventsCompletedCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to nextCoins,
                        "totalCoinsEarned" to (curEarned + reward),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txDocRef,
                    mapOf(
                        "userId" to uid,
                        "category" to "MILESTONE",
                        "title" to "Event Reward: ${livePost.eventTitle.take(50)}",
                        "amount" to reward,
                        "balanceAfter" to nextCoins,
                        "isPurchasedSource" to false,
                        "referenceId" to "event_${eventPostId.take(48)}",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                reward
            }.await()
            Result.success(coins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Persists a curated AI starter community cleanly without hijacking ownership (`ownerUid = "system_ai"`).
     */
    private suspend fun ensureSeedCommunityPersisted(seed: Community) {
        val docRef = communitiesCol.document(seed.id)
        val snap = runCatching { docRef.get().await() }.getOrNull()
        if (snap != null && snap.exists()) return
        val nowMs = System.currentTimeMillis()
        runCatching {
            docRef.set(
                mapOf(
                    "name" to seed.name,
                    "description" to seed.description,
                    "category" to seed.category,
                    "coverMediaKey" to seed.coverMediaKey,
                    "visibility" to seed.visibility,
                    "rules" to seed.rules,
                    "ownerUid" to SYSTEM_AI_OWNER_UID,
                    "ownerProfileId" to "",
                    "ownerHandle" to seed.ownerHandle,
                    "memberCount" to seed.reconciledMemberCount,
                    "realMemberCount" to 0L,
                    "simulatedMemberCount" to seed.effectiveSimulatedMemberCount,
                    "simulatedMembersJoinedTotal" to seed.effectiveSimulatedMemberCount,
                    "simulatedMembersLostTotal" to 0L,
                    "postCount" to seed.postCount,
                    "memberUids" to emptyList<String>(),
                    "pendingJoinRequestUids" to emptyList<String>(),
                    "adminUids" to emptyList<String>(),
                    "moderatorUids" to emptyList<String>(),
                    "bannedUids" to emptyList<String>(),
                    "interestTags" to seed.interestTags,
                    "pinnedAnnouncement" to seed.pinnedAnnouncement,
                    "nextEventTitle" to seed.nextEventTitle,
                    "nextEventTimeLabel" to seed.nextEventTimeLabel,
                    "isFeaturedTrending" to seed.isFeaturedTrending,
                    "isSimulatedSeed" to true,
                    "verifiedCommunity" to seed.verifiedCommunity,
                    "growthBuckets" to seed.growthBuckets,
                    "acquisitionBySource" to seed.acquisitionBySource,
                    "appliedSyncKeys" to emptyList<String>(),
                    "historyStartedAtEpochMs" to (seed.historyStartedAtEpochMs.takeIf { it > 0L } ?: nowMs),
                    "lastSimulatedGrowthEpochMs" to nowMs,
                    "activePollVotesCount" to seed.activePollVotesCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun ensureSeedPostPersisted(communityId: String, post: CommunityPost) {
        val postRef = communitiesCol.document(communityId).collection("posts").document(post.id)
        val snap = runCatching { postRef.get().await() }.getOrNull()
        if (snap != null && snap.exists()) return
        val count = post.pollOptions.size
        val zeros = List(count) { 0L }
        val simVotes = List(count) { idx -> post.pollVotes.getOrElse(idx) { 0L } }
        runCatching {
            postRef.set(
                mapOf(
                    "communityId" to communityId,
                    "authorUid" to SYSTEM_AI_OWNER_UID,
                    "authorHandle" to post.authorHandle,
                    "authorDisplayName" to post.authorDisplayName,
                    "authorRole" to post.authorRole,
                    "isSimulatedAiAuthor" to true,
                    "postType" to post.postType,
                    "text" to post.text,
                    "mediaKey" to post.mediaKey,
                    "mediaType" to post.mediaType,
                    "pollQuestion" to post.pollQuestion,
                    "pollOptions" to post.pollOptions,
                    "pollVotes" to simVotes,
                    "realPollVotes" to zeros,
                    "simulatedPollVotes" to simVotes,
                    "votedUids" to emptyList<String>(),
                    "userVoteChoices" to emptyMap<String, Int>(),
                    "pollDurationHours" to 0L,
                    "pollClosesAtEpochMs" to 0L,
                    "simulatedVotersApplied" to simVotes.sum(),
                    "eventTimeLabel" to post.eventTimeLabel,
                    "likesCount" to post.likesCount,
                    "likedByUids" to emptyList<String>(),
                    "comments" to post.comments,
                    "reportCount" to 0L,
                    "hiddenByModeration" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    companion object {
        private fun seedBuckets(dailyRate: Long, nowMs: Long = System.currentTimeMillis()): Map<String, Long> {
            val map = LinkedHashMap<String, Long>()
            val curHour = nowMs / CommunityLeagueEngine.ONE_HOUR_MS
            val curDay = nowMs / CommunityLeagueEngine.ONE_DAY_MS
            val perHour = (dailyRate / 24L).coerceAtLeast(1L)
            for (h in 0 until 48) {
                map["h_${curHour - h}"] = perHour + ((h * 7) % (perHour.coerceAtMost(15L) + 1L))
            }
            for (d in 0 until 30) {
                map["d_${curDay - d}"] = dailyRate + ((d * 13) % (dailyRate / 5L + 1L))
            }
            return map
        }

        /**
         * 12 vibrant, bounded AI communities across Gaming, Movies, Music, Technology, Fashion,
         * Fitness, Entertainment, Sports, Memes, and Creator Lifestyle.
         */
        val STARTER_COMMUNITIES: List<Community> by lazy {
            val nowMs = System.currentTimeMillis()
            val startMs = nowMs - 30L * CommunityLeagueEngine.ONE_DAY_MS
            listOf(
                Community(
                    id = "comm_mumbai_creators",
                    name = "Creator Lifestyle Collective",
                    description = "Daily reels hooks, viral lighting setups, and creator collabs for fast-rising storytellers.",
                    category = "Lifestyle",
                    coverMediaKey = "preset_lifestyle",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "maya.vibes",
                    memberCount = 18_420L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 18_420L,
                    postCount = 248L,
                    interestTags = listOf("Lifestyle", "Reels", "Creator", "Vlogs"),
                    pinnedAnnouncement = "Drop your best 3-second Reel hook in the thread below for AI + community feedback!",
                    nextEventTitle = "Sunday Golden Hour Reel Challenge",
                    nextEventTimeLabel = "Sun 6:30 PM",
                    isFeaturedTrending = true,
                    isSimulatedSeed = true,
                    verifiedCommunity = true,
                    growthBuckets = seedBuckets(420L, nowMs),
                    acquisitionBySource = mapOf("REEL" to 7_400L, "STORY" to 4_120L, "ORGANIC" to 5_300L, "BIO" to 1_600L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 890L
                ),
                Community(
                    id = "comm_gaming_arena",
                    name = "Pro Gaming & Esports Guild",
                    description = "Clutch highlights, frame-rate setups, tournament watch-alongs, and livestream squad building.",
                    category = "Gaming",
                    coverMediaKey = "preset_gaming",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "arjun.creates",
                    memberCount = 42_150L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 42_150L,
                    postCount = 512L,
                    interestTags = listOf("Gaming", "Esports", "Live", "Tech"),
                    pinnedAnnouncement = "Weekly Top 10 Clutch Plays showcase opens every Friday night!",
                    nextEventTitle = "Friday Night 4v4 Creator Cup",
                    nextEventTimeLabel = "Fri 9:00 PM",
                    isFeaturedTrending = true,
                    isSimulatedSeed = true,
                    verifiedCommunity = true,
                    growthBuckets = seedBuckets(860L, nowMs),
                    acquisitionBySource = mapOf("REEL" to 18_200L, "AD" to 11_400L, "ORGANIC" to 9_550L, "BIO" to 3_000L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 2_140L
                ),
                Community(
                    id = "comm_cinema_buffs",
                    name = "Cinema & Filmmakers Lounge",
                    description = "Color grading breakdowns, director cuts, movie reviews, and indie short-film feedback.",
                    category = "Movies",
                    coverMediaKey = "curated_cinematic_alpine_lake",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "kabir.frames",
                    memberCount = 15_680L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 15_680L,
                    postCount = 186L,
                    interestTags = listOf("Movies", "Cinema", "Filmmaking", "Photography"),
                    pinnedAnnouncement = "Share a 15-second color-graded shot for Shot of the Week!",
                    isFeaturedTrending = true,
                    isSimulatedSeed = true,
                    verifiedCommunity = true,
                    growthBuckets = seedBuckets(310L, nowMs),
                    acquisitionBySource = mapOf("POST" to 5_900L, "REEL" to 4_800L, "ORGANIC" to 4_980L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 620L
                ),
                Community(
                    id = "comm_music_producers",
                    name = "Indie Beats & Sound Lab",
                    description = "Vocal chains, viral audio hooks, midnight synth loops, and collab stems for music creators.",
                    category = "Music",
                    coverMediaKey = "preset_concert",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "zoya.beats",
                    memberCount = 26_340L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 26_340L,
                    postCount = 334L,
                    interestTags = listOf("Music", "Production", "Audio", "Reels"),
                    pinnedAnnouncement = "New 128 BPM creator audio pack is live for Reels remixes.",
                    isFeaturedTrending = true,
                    isSimulatedSeed = true,
                    verifiedCommunity = true,
                    growthBuckets = seedBuckets(540L, nowMs),
                    acquisitionBySource = mapOf("REEL" to 12_100L, "STORY" to 6_240L, "ORGANIC" to 8_000L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 1_190L
                ),
                Community(
                    id = "comm_tech_builders",
                    name = "AI & Tech Builders Club",
                    description = "Gadget teardowns, desk setups, indie apps, and creator workflow automation.",
                    category = "Technology",
                    coverMediaKey = "preset_tech",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "dev.studio",
                    memberCount = 31_890L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 31_890L,
                    postCount = 408L,
                    interestTags = listOf("Technology", "Tech", "AI", "Gadgets"),
                    pinnedAnnouncement = "Post your cleanest minimalist desk setup for our Monthly Showcase!",
                    isFeaturedTrending = true,
                    isSimulatedSeed = true,
                    verifiedCommunity = true,
                    growthBuckets = seedBuckets(690L, nowMs),
                    acquisitionBySource = mapOf("POST" to 11_400L, "AD" to 9_200L, "ORGANIC" to 8_790L, "BIO" to 2_500L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 1_450L
                ),
                Community(
                    id = "comm_fashion_runway",
                    name = "Streetwear & Editorial Style",
                    description = "Lookbooks, capsule wardrobes, thrift flips, and seasonal fashion trend radar.",
                    category = "Fashion",
                    coverMediaKey = "preset_fashion",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "ananya.style",
                    memberCount = 22_740L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 22_740L,
                    postCount = 295L,
                    interestTags = listOf("Fashion", "Style", "Beauty", "Lifestyle"),
                    pinnedAnnouncement = "Monochrome Editorial Week — tag your outfit breakdowns!",
                    isFeaturedTrending = true,
                    isSimulatedSeed = true,
                    verifiedCommunity = true,
                    growthBuckets = seedBuckets(485L, nowMs),
                    acquisitionBySource = mapOf("STORY" to 8_100L, "REEL" to 7_640L, "ORGANIC" to 7_000L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 980L
                ),
                Community(
                    id = "comm_fitness_club",
                    name = "Hybrid Fitness & Wellness Hub",
                    description = "Daily training splits, clean high-protein recipes, mobility routines, and 30-day streaks.",
                    category = "Fitness",
                    coverMediaKey = "preset_fitness",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "rohan.vlogs",
                    memberCount = 19_120L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 19_120L,
                    postCount = 264L,
                    interestTags = listOf("Fitness", "Health", "Wellness", "Sports"),
                    pinnedAnnouncement = "30-Day Morning Consistency Challenge is underway — check in daily!",
                    isFeaturedTrending = false,
                    isSimulatedSeed = true,
                    verifiedCommunity = true,
                    growthBuckets = seedBuckets(370L, nowMs),
                    acquisitionBySource = mapOf("REEL" to 7_900L, "STORY" to 5_120L, "ORGANIC" to 6_100L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 740L
                ),
                Community(
                    id = "comm_entertainment_buzz",
                    name = "Pop Culture & Entertainment Central",
                    description = "Red carpet moments, viral creator drama breakdowns, and live awards watch parties.",
                    category = "Entertainment",
                    coverMediaKey = "preset_studio",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "riya.live",
                    memberCount = 36_400L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 36_400L,
                    postCount = 475L,
                    interestTags = listOf("Entertainment", "Pop Culture", "Trending", "Live"),
                    pinnedAnnouncement = "Vote in tonight's Creator of the Week live poll!",
                    isFeaturedTrending = true,
                    isSimulatedSeed = true,
                    verifiedCommunity = true,
                    growthBuckets = seedBuckets(760L, nowMs),
                    acquisitionBySource = mapOf("STORY" to 12_400L, "REEL" to 14_000L, "ORGANIC" to 10_000L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 1_820L
                ),
                Community(
                    id = "comm_sports_nation",
                    name = "Matchday Sports & Highlights",
                    description = "Cricket, football, F1, and court highlights with instant matchday reactions and polls.",
                    category = "Sports",
                    coverMediaKey = "curated_sunset_dunes",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "vikram.plays",
                    memberCount = 28_950L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 28_950L,
                    postCount = 390L,
                    interestTags = listOf("Sports", "Cricket", "Football", "Highlights"),
                    pinnedAnnouncement = "Predict tonight's MVP in the pinned poll before kickoff!",
                    isFeaturedTrending = false,
                    isSimulatedSeed = true,
                    verifiedCommunity = true,
                    growthBuckets = seedBuckets(590L, nowMs),
                    acquisitionBySource = mapOf("REEL" to 11_200L, "POST" to 8_750L, "ORGANIC" to 9_000L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 1_540L
                ),
                Community(
                    id = "comm_meme_factory",
                    name = "Viral Memes & Comedy Lab",
                    description = "Fresh meme templates, creator skits, relatable reels, and caption battles.",
                    category = "Memes",
                    coverMediaKey = "curated_street_rain",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "meme.wizard",
                    memberCount = 54_800L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 54_800L,
                    postCount = 682L,
                    interestTags = listOf("Memes", "Comedy", "Viral", "Entertainment"),
                    pinnedAnnouncement = "Caption This Weekend: top comment gets pinned for 48 hours!",
                    isFeaturedTrending = true,
                    isSimulatedSeed = true,
                    verifiedCommunity = true,
                    growthBuckets = seedBuckets(1_120L, nowMs),
                    acquisitionBySource = mapOf("REEL" to 26_800L, "STORY" to 13_000L, "ORGANIC" to 15_000L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 2_890L
                ),
                Community(
                    id = "comm_photography_craft",
                    name = "Minimalist Photography & Travel",
                    description = "Golden-hour compositions, street photography essays, and hidden travel itineraries.",
                    category = "Photography",
                    coverMediaKey = "curated_arch_minimal_gallery",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "meera.lens",
                    memberCount = 12_340L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 12_340L,
                    postCount = 178L,
                    interestTags = listOf("Photography", "Travel", "Art", "Lifestyle"),
                    pinnedAnnouncement = "Share your favorite unedited RAW vs final grade frame.",
                    isFeaturedTrending = false,
                    isSimulatedSeed = true,
                    verifiedCommunity = false,
                    growthBuckets = seedBuckets(245L, nowMs),
                    acquisitionBySource = mapOf("POST" to 5_340L, "ORGANIC" to 4_900L, "BIO" to 2_100L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 460L
                ),
                Community(
                    id = "comm_brand_deals_pro",
                    name = "Creator Monetization & Brand Deals",
                    description = "Rate cards, sponsorship negotiation scripts, media kits, and creator economy insights.",
                    category = "Business",
                    coverMediaKey = "curated_interior_linen",
                    visibility = "PUBLIC",
                    ownerUid = SYSTEM_AI_OWNER_UID,
                    ownerHandle = "nova.partners",
                    memberCount = 9_450L,
                    realMemberCount = 0L,
                    simulatedMemberCount = 9_450L,
                    postCount = 142L,
                    interestTags = listOf("Business", "Creators", "Monetization", "Brand Deals"),
                    pinnedAnnouncement = "Updated 2026 sponsorship pricing benchmarks are live in the Feed!",
                    isFeaturedTrending = false,
                    isSimulatedSeed = true,
                    verifiedCommunity = true,
                    growthBuckets = seedBuckets(210L, nowMs),
                    acquisitionBySource = mapOf("POST" to 3_800L, "BIO" to 2_950L, "ORGANIC" to 2_700L),
                    historyStartedAtEpochMs = startMs,
                    activePollVotesCount = 520L
                )
            )
        }

        fun starterPostsFor(communityId: String): List<CommunityPost> {
            val comm = STARTER_COMMUNITIES.firstOrNull { it.id == communityId }
            val host = comm?.ownerHandle?.ifBlank { "famegram.host" } ?: "famegram.host"
            val cat = comm?.category ?: "Creators"
            return listOf(
                CommunityPost(
                    id = "seed_poll_$communityId",
                    communityId = communityId,
                    authorUid = SYSTEM_AI_OWNER_UID,
                    authorHandle = host,
                    authorDisplayName = "$host (Host • AI)",
                    authorRole = "OWNER",
                    isSimulatedAiAuthor = true,
                    postType = "POLL",
                    text = "Quick community vote for this week's $cat spotlight!",
                    pollQuestion = "What should we feature in this week's $cat showcase?",
                    pollOptions = listOf(
                        "Creator Reels Challenge",
                        "Behind-the-Scenes Breakdown",
                        "Live Q&A + Collab Session",
                        "Community Member Spotlight"
                    ),
                    pollVotes = listOf(148L, 112L, 96L, 74L),
                    realPollVotes = listOf(0L, 0L, 0L, 0L),
                    simulatedPollVotes = listOf(148L, 112L, 96L, 74L),
                    simulatedVotersApplied = 430L,
                    likesCount = 164L,
                    comments = listOf("arjun.creates|Voted for the Reels Challenge — let's push the leaderboard!")
                ),
                CommunityPost(
                    id = "seed_announce_$communityId",
                    communityId = communityId,
                    authorUid = SYSTEM_AI_OWNER_UID,
                    authorHandle = host,
                    authorDisplayName = "$host (Host • AI)",
                    authorRole = "OWNER",
                    isSimulatedAiAuthor = true,
                    postType = "ANNOUNCEMENT",
                    text = comm?.pinnedAnnouncement?.ifBlank {
                        "Welcome to ${comm.name}! Introduce yourself and share your latest creator drop."
                    } ?: "Welcome! Introduce yourself and connect with fellow creators.",
                    likesCount = 92L,
                    comments = listOf("maya.vibes|Excited to grow with everyone in here!")
                )
            )
        }
    }
}
