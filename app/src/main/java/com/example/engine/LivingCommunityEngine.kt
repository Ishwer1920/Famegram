package com.example.engine

import com.example.model.Community
import com.example.model.CommunityChatMessage
import com.example.model.CommunityPost
import com.example.model.PromotionCampaign
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln1p
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * FameGram 5.0 — Living Community Audience, Health, Engagement, Chat & Events Engine.
 *
 * Directly solves the critical Community Inactivity bug where communities with millions of
 * simulated members remained silent counters with zero post engagement, chat, or event activity.
 *
 * Scalability & Integrity Guarantees:
 * - Supports 100 to 100,000,000+ simulated members in O(1) memory & O(1) CPU via aggregated cohorts.
 * - Never spawns per-member background tasks or writes per-member Firestore documents.
 * - Separates aggregate statistics (`likesCount`, `totalCommentsCount`, `sharesCount`, `savesCount`,
 *   `reachCount`, `eventParticipantCount`) from bounded visible representative samples (`<= 60` items).
 * - Strictly labels every simulated interaction/message (`isSimulated = true` / `Sim`) so simulated
 *   participants are never misrepresented as real human users.
 * - Uses configurable balancing parameters (`AudienceBalanceConfig`) and deterministic seeds for
 *   reproducible testing.
 */
object LivingCommunityEngine {

    const val MAX_VISIBLE_COMMENTS_PER_POST = 60
    const val MAX_VISIBLE_CHAT_MESSAGES_PER_CHANNEL = 60
    const val MAX_SIM_COMMENTS_PER_TICK = 4
    const val MAX_SIM_CHAT_BATCH_PER_TICK = 4

    // --- 1. CONFIGURABLE AUDIENCE SEGMENTS (10 COHORTS) ---

    enum class AudienceSegment(
        val id: String,
        val label: String,
        val baseShare: Double,
        val likeProbability: Double,
        val commentProbability: Double,
        val shareProbability: Double,
        val chatParticipationWeight: Double
    ) {
        HIGHLY_ACTIVE_SUPPORTER("SUPPORTER", "Highly Active Supporters", 0.06, 0.72, 0.14, 0.12, 0.30),
        REGULAR_PARTICIPANT("REGULAR", "Regular Participants", 0.14, 0.42, 0.06, 0.05, 0.25),
        CASUAL_MEMBER("CASUAL", "Casual Members", 0.24, 0.16, 0.015, 0.015, 0.10),
        SILENT_OBSERVER("OBSERVER", "Silent Observers", 0.22, 0.05, 0.002, 0.005, 0.01),
        NEW_MEMBER("NEW_MEMBER", "New Members", 0.09, 0.34, 0.055, 0.04, 0.14),
        LOYAL_VETERAN("VETERAN", "Loyal Veterans", 0.07, 0.64, 0.11, 0.09, 0.12),
        INACTIVE_MEMBER("INACTIVE", "Inactive Members", 0.11, 0.008, 0.0005, 0.0005, 0.00),
        RETURNING_MEMBER("RETURNING", "Returning Members", 0.04, 0.26, 0.035, 0.025, 0.04),
        SIMULATED_CREATOR("SIM_CREATOR", "Simulated Creators", 0.02, 0.58, 0.18, 0.14, 0.03),
        SIMULATED_MODERATOR("SIM_MOD", "Simulated Moderators", 0.01, 0.50, 0.12, 0.06, 0.01)
    }

    data class AudienceBalanceConfig(
        val maxHealthyReachRatio: Double = 0.28,
        val dormantReachFloorRatio: Double = 0.006,
        val peakHourMultiplier: Double = 1.22,
        val offPeakHourMultiplier: Double = 0.78,
        val inactivityGraceHours: Long = 36L,
        val maxInactivityHealthPenalty: Int = 22
    )

    val DEFAULT_CONFIG = AudienceBalanceConfig()

    data class AudienceCohortSnapshot(
        val totalSimulatedMembers: Long,
        val segmentCounts: Map<AudienceSegment, Long>,
        val dailyActiveMembers: Long,
        val onlineNowMembers: Long,
        val effectiveReachPool: Long
    ) {
        val totalPartitioned: Long get() = segmentCounts.values.sum()
    }

    // --- 2. COMMUNITY HEALTH (0-100) & LOYALTY SYSTEM ---

    enum class HealthTier(val label: String, val minScore: Int, val maxScore: Int, val colorHex: Long) {
        DORMANT("Dormant", 0, 20, 0xFF8B949EL),
        INACTIVE("Inactive", 21, 40, 0xFFEF4444L),
        DEVELOPING("Developing", 41, 60, 0xFFF59E0BL),
        HEALTHY("Healthy", 61, 80, 0xFF10B981L),
        THRIVING("Thriving", 81, 100, 0xFF00C2A8L);

        companion object {
            fun fromScore(score: Int): HealthTier =
                entries.firstOrNull { score.coerceIn(0, 100) in it.minScore..it.maxScore } ?: DEVELOPING
        }
    }

    data class CommunityHealthReport(
        val score: Int, // 0..100
        val tier: HealthTier,
        val loyaltyScore: Int, // 0..100
        val engagementFactor: Int,
        val retentionFactor: Int,
        val ownerActivityFactor: Int,
        val contentConsistencyFactor: Int,
        val eventFactor: Int,
        val recommendations: List<String>
    )

    fun computeCommunityHealth(
        community: Community,
        recentPosts: List<CommunityPost>,
        recentChatCount: Int = 0,
        nowMs: Long = System.currentTimeMillis(),
        campaigns: List<PromotionCampaign> = emptyList(),
        config: AudienceBalanceConfig = DEFAULT_CONFIG
    ): CommunityHealthReport {
        val visiblePosts = recentPosts.filterNot { it.hiddenByModeration }
        val members = community.reconciledMemberCount.coerceAtLeast(1L)
        val joinedTotal = max(community.simulatedMembersJoinedTotal, members)
        val lostTotal = community.simulatedMembersLostTotal.coerceAtLeast(0L)

        // 1. Retention score (0..100)
        val retentionRatio = (1.0 - (lostTotal.toDouble() / joinedTotal.coerceAtLeast(1L).toDouble())).coerceIn(0.20, 1.0)
        val retentionFactor = (retentionRatio * 100.0).roundToInt().coerceIn(0, 100)

        // 2. Owner & community activity freshness (gentle grace window — never punishes simply closing app)
        val latestPostMs = visiblePosts.maxOfOrNull { p ->
            max(p.publishedEpochMs, p.createdAt?.toDate()?.time ?: 0L)
        } ?: 0L
        val lastActiveMs = maxOf(
            community.lastOwnerActivityEpochMs,
            community.lastSimulatedGrowthEpochMs,
            latestPostMs,
            community.historyStartedAtEpochMs
        )
        val hoursSinceActive = if (lastActiveMs > 0L && nowMs > lastActiveMs) {
            (nowMs - lastActiveMs) / 3_600_000L
        } else {
            0L
        }
        val decayHours = (hoursSinceActive - config.inactivityGraceHours).coerceAtLeast(0L)
        val inactivityPenalty = min(config.maxInactivityHealthPenalty, (decayHours / 12L).toInt() * 2)
        val baseOwnerActivity = when {
            visiblePosts.size >= 6 -> 88
            visiblePosts.size >= 3 -> 78
            visiblePosts.size >= 1 -> 68
            community.pinnedAnnouncement.isNotBlank() -> 56
            else -> 42
        }
        val ownerActivityFactor = (baseOwnerActivity - inactivityPenalty).coerceIn(15, 100)

        // 3. Content consistency & moderation quality (0..100)
        val hasDescription = community.description.trim().length >= 20
        val hasRules = community.rulesList.isNotEmpty()
        val hasPinned = community.pinnedAnnouncement.isNotBlank()
        val pollCount = visiblePosts.count { it.postType == "POLL" }
        val contentConsistencyFactor = (
            38 +
                min(28, visiblePosts.size * 5) +
                (if (hasDescription) 10 else 0) +
                (if (hasRules) 8 else 0) +
                (if (hasPinned) 8 else 0) +
                min(8, pollCount * 4)
            ).coerceIn(10, 100)

        // 4. Recent engagement signal (0..100)
        val totalInteractions = visiblePosts.sumOf {
            it.effectiveLikesCount + it.effectiveTotalCommentsCount + it.sharesCount + it.effectivePollVotes().sum()
        } + community.totalSimulatedLikes + community.totalSimulatedChatMessages + recentChatCount.coerceAtLeast(0) * 15L
        val growth24 = CommunityLeagueEngine.computePeriodGrowth(
            community = community,
            period = CommunityLeagueEngine.LeaderboardPeriod.HOURS_24,
            nowEpochMs = nowMs
        ).grossJoins.coerceAtLeast(0L)
        val interactionNorm = ln1p((totalInteractions + growth24 * 2L).toDouble()) / ln1p(max(members.toDouble() * 0.25, 250.0))
        val engagementFactor = (30.0 + interactionNorm * 68.0).roundToInt().coerceIn(12, 100)

        // 5. Community events & promotions factor (0..100)
        val activeOrUpcomingEvents = visiblePosts.count {
            it.postType == "EVENT" && it.eventStatus in setOf("UPCOMING", "LIVE")
        }
        val activePromos = campaigns.count { it.targetCommunityId == community.id && it.isCurrentlyActive(nowMs) }
        val eventFactor = (
            42 +
                min(30, activeOrUpcomingEvents * 18) +
                min(16, community.eventsCompletedCount.toInt() * 6) +
                min(12, activePromos * 12)
            ).coerceIn(20, 100)

        // Weighted health calculation blended gently with existing score so health changes smoothly
        val computedRaw = (
            engagementFactor * 0.30 +
                retentionFactor * 0.20 +
                ownerActivityFactor * 0.20 +
                contentConsistencyFactor * 0.18 +
                eventFactor * 0.12
            ).roundToInt().coerceIn(0, 100)

        // If community explicitly has a very low stored health (e.g. dormant test scenario), blend gradually
        val prevScore = community.healthScore.coerceIn(0, 100)
        val smoothScore = if (community.lastEngagementTickEpochMs > 0L) {
            ((prevScore * 0.45) + (computedRaw * 0.55)).roundToInt().coerceIn(0, 100)
        } else {
            computedRaw
        }

        // Loyalty metric (separate from health — grows with retention, veterans, events & discussions)
        val computedLoyalty = (
            retentionFactor * 0.38 +
                contentConsistencyFactor * 0.22 +
                eventFactor * 0.20 +
                smoothScore * 0.20
            ).roundToInt().coerceIn(10, 100)

        val recommendations = buildList {
            if (visiblePosts.size < 3) add("Publish a fresh discussion post or visual update to spark member replies.")
            if (pollCount == 0) add("Launch a community poll — polls drive 2x faster simulated audience participation.")
            if (activeOrUpcomingEvents == 0) add("Schedule a Community Q&A or Creator Challenge event to lift loyalty.")
            if (!hasPinned) add("Pin a welcome announcement so newly promoted members engage immediately.")
            if (hoursSinceActive > 24L) add("Reply in General chat or post an update to revive returning members.")
            if (isEmpty()) add("Community is thriving! Host a live stream linked to this community to boost league rank.")
        }.take(3)

        return CommunityHealthReport(
            score = smoothScore,
            tier = HealthTier.fromScore(smoothScore),
            loyaltyScore = computedLoyalty,
            engagementFactor = engagementFactor,
            retentionFactor = retentionFactor,
            ownerActivityFactor = ownerActivityFactor,
            contentConsistencyFactor = contentConsistencyFactor,
            eventFactor = eventFactor,
            recommendations = recommendations
        )
    }

    // --- 3. O(1) SCALABLE AUDIENCE COHORT PARTITIONING (100 to 100M+ MEMBERS) ---

    fun computeAudienceCohorts(
        totalSimulatedMembers: Long,
        healthReport: CommunityHealthReport,
        nowMs: Long = System.currentTimeMillis(),
        config: AudienceBalanceConfig = DEFAULT_CONFIG
    ): AudienceCohortSnapshot {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return computeAudienceCohorts(
            community = Community(
                memberCount = totalSimulatedMembers + 1L,
                realMemberCount = 1L,
                simulatedMemberCount = totalSimulatedMembers,
                healthScore = healthReport.score,
                loyaltyScore = healthReport.loyaltyScore
            ),
            healthScore = healthReport.score,
            loyaltyScore = healthReport.loyaltyScore,
            hourOfDay = cal.get(Calendar.HOUR_OF_DAY),
            config = config
        )
    }

    fun computeAudienceCohorts(
        community: Community,
        healthScore: Int = community.healthScore,
        loyaltyScore: Int = community.loyaltyScore,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        config: AudienceBalanceConfig = DEFAULT_CONFIG
    ): AudienceCohortSnapshot {
        val totalSim = community.effectiveSimulatedMemberCount.coerceAtLeast(0L)
        if (totalSim == 0L) {
            return AudienceCohortSnapshot(
                totalSimulatedMembers = 0L,
                segmentCounts = AudienceSegment.entries.associateWith { 0L },
                dailyActiveMembers = community.effectiveRealMemberCount,
                onlineNowMembers = min(1L, community.effectiveRealMemberCount),
                effectiveReachPool = 0L
            )
        }

        val hNorm = (healthScore.coerceIn(0, 100) / 100.0)
        val lNorm = (loyaltyScore.coerceIn(0, 100) / 100.0)

        // Adjust segment weights smoothly by health & loyalty (unhealthy communities shift toward Inactive)
        val rawWeights = AudienceSegment.entries.associateWith { seg ->
            when (seg) {
                AudienceSegment.HIGHLY_ACTIVE_SUPPORTER -> seg.baseShare * (0.35 + hNorm * 0.95 + lNorm * 0.35)
                AudienceSegment.REGULAR_PARTICIPANT -> seg.baseShare * (0.40 + hNorm * 0.90)
                AudienceSegment.LOYAL_VETERAN -> seg.baseShare * (0.30 + lNorm * 1.15)
                AudienceSegment.NEW_MEMBER -> seg.baseShare * (0.60 + hNorm * 0.65)
                AudienceSegment.SIMULATED_CREATOR -> seg.baseShare * (0.40 + hNorm * 0.90)
                AudienceSegment.SIMULATED_MODERATOR -> seg.baseShare * (0.50 + lNorm * 0.70)
                AudienceSegment.INACTIVE_MEMBER -> seg.baseShare * (2.60 - hNorm * 1.95).coerceAtLeast(0.25)
                AudienceSegment.SILENT_OBSERVER -> seg.baseShare * (1.25 - hNorm * 0.35)
                AudienceSegment.CASUAL_MEMBER -> seg.baseShare * (0.85 + hNorm * 0.25)
                AudienceSegment.RETURNING_MEMBER -> seg.baseShare * (0.55 + lNorm * 0.65)
            }
        }
        val weightSum = rawWeights.values.sum().coerceAtLeast(0.0001)
        val counts = LinkedHashMap<AudienceSegment, Long>()
        var assigned = 0L
        AudienceSegment.entries.forEach { seg ->
            val share = (totalSim.toDouble() * ((rawWeights[seg] ?: 0.0) / weightSum)).toLong().coerceAtLeast(0L)
            counts[seg] = share
            assigned += share
        }
        // Assign any rounding remainder to CASUAL_MEMBER so sum == totalSim strictly
        val remainder = (totalSim - assigned).coerceAtLeast(0L)
        if (remainder > 0L) {
            counts[AudienceSegment.CASUAL_MEMBER] = (counts[AudienceSegment.CASUAL_MEMBER] ?: 0L) + remainder
        }

        val timeMult = when (hourOfDay) {
            in 18..23 -> config.peakHourMultiplier
            in 11..17 -> 1.05
            in 7..10 -> 0.92
            else -> config.offPeakHourMultiplier
        }

        val activeCore = (counts[AudienceSegment.HIGHLY_ACTIVE_SUPPORTER] ?: 0L) +
            (counts[AudienceSegment.REGULAR_PARTICIPANT] ?: 0L) +
            (counts[AudienceSegment.LOYAL_VETERAN] ?: 0L) +
            (counts[AudienceSegment.SIMULATED_CREATOR] ?: 0L) +
            (counts[AudienceSegment.SIMULATED_MODERATOR] ?: 0L) +
            ((counts[AudienceSegment.NEW_MEMBER] ?: 0L) * 0.65).roundToLong() +
            ((counts[AudienceSegment.CASUAL_MEMBER] ?: 0L) * 0.28).roundToLong() +
            ((counts[AudienceSegment.RETURNING_MEMBER] ?: 0L) * 0.45).roundToLong()

        val healthScale = (0.12 + hNorm * 0.95).coerceIn(0.08, 1.08)
        val dailyActive = ((activeCore * healthScale).roundToLong())
            .coerceIn(min(1L, totalSim), totalSim)
        val onlineFraction = (0.08 + hNorm * 0.14) * timeMult
        val onlineNow = ((dailyActive * onlineFraction).roundToLong())
            .coerceIn(if (healthScore <= 15 && totalSim < 500L) 0L else min(1L, dailyActive), dailyActive)

        val reachCeilingRatio = (config.dormantReachFloorRatio + hNorm * (config.maxHealthyReachRatio - config.dormantReachFloorRatio))
            .coerceIn(config.dormantReachFloorRatio, config.maxHealthyReachRatio)
        val reachPool = ((totalSim * reachCeilingRatio * timeMult).roundToLong())
            .coerceIn(min(1L, totalSim), totalSim)

        return AudienceCohortSnapshot(
            totalSimulatedMembers = totalSim,
            segmentCounts = counts,
            dailyActiveMembers = dailyActive,
            onlineNowMembers = onlineNow,
            effectiveReachPool = reachPool
        )
    }

    // --- 4. COMMUNITY POST ENGAGEMENT PIPELINE (STAGES 1..10) ---

    data class CommunityPostEngagementDelta(
        val postId: String,
        val reachDelta: Long,
        val likesDelta: Long,
        val reactionDeltas: Map<String, Long>,
        val totalCommentsDelta: Long,
        val visibleCommentsToAdd: List<String>,
        val sharesDelta: Long,
        val savesDelta: Long,
        val updatedEventStatus: String,
        val updatedEventParticipants: Long,
        val newLastSimEpochMs: Long
    ) {
        val hasChanges: Boolean
            get() = reachDelta > 0L || likesDelta > 0L || totalCommentsDelta > 0L ||
                sharesDelta > 0L || savesDelta > 0L || visibleCommentsToAdd.isNotEmpty() ||
                updatedEventParticipants > 0L
    }

    /**
     * Advances a single eligible [CommunityPost] through its simulated engagement curve.
     *
     * Guaranteed behavior:
     * - Healthy 2M-member community post organically develops tens of thousands of likes,
     *   proportional comments (aggregate total + bounded contextual visible samples), shares, and saves.
     * - Dormant/inactive community (health <= 20) sees drastically reduced engagement.
     * - Never duplicates previous ticks thanks to monotonic `lastEngagementSimEpochMs`.
     * - Never guarantees viral success for every post (seeded quality/relevance variation).
     */
    enum class PostGrowthPattern(val id: String, val label: String) {
        STEADY_ORGANIC("STEADY_ORGANIC", "Steady Organic"),
        VIRAL_SURGE("VIRAL_SURGE", "Viral Surge"),
        SLOW_BURN("SLOW_BURN", "Slow Burn"),
        DELAYED_DISCOVERY("DELAYED_DISCOVERY", "Delayed Discovery"),
        NICHE_STRONG("NICHE_STRONG", "Niche Hit")
    }

    fun selectGrowthPattern(seed: Long): PostGrowthPattern {
        val roll = abs(seed % 100L)
        return when {
            roll < 36L -> PostGrowthPattern.STEADY_ORGANIC
            roll < 56L -> PostGrowthPattern.SLOW_BURN
            roll < 74L -> PostGrowthPattern.NICHE_STRONG
            roll < 89L -> PostGrowthPattern.DELAYED_DISCOVERY
            else -> PostGrowthPattern.VIRAL_SURGE
        }
    }

    fun simulateCommunityPostEngagement(
        post: CommunityPost,
        community: Community,
        healthReport: CommunityHealthReport,
        cohorts: AudienceCohortSnapshot? = null,
        nowMs: Long = System.currentTimeMillis(),
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        seed: Long = 0L,
        config: AudienceBalanceConfig = DEFAULT_CONFIG,
        growthPattern: PostGrowthPattern? = null
    ): CommunityPostEngagementDelta {
        val emptyDelta = CommunityPostEngagementDelta(
            postId = post.id,
            reachDelta = 0L,
            likesDelta = 0L,
            reactionDeltas = emptyMap(),
            totalCommentsDelta = 0L,
            visibleCommentsToAdd = emptyList(),
            sharesDelta = 0L,
            savesDelta = 0L,
            updatedEventStatus = post.eventStatus,
            updatedEventParticipants = post.eventParticipantCount,
            newLastSimEpochMs = max(post.lastEngagementSimEpochMs, nowMs)
        )
        if (post.hiddenByModeration) return emptyDelta

        val simMembers = community.effectiveSimulatedMemberCount.coerceAtLeast(0L)
        if (simMembers <= 0L) return emptyDelta

        val publishedMs = when {
            post.publishedEpochMs > 0L -> post.publishedEpochMs
            post.createdAt != null -> post.createdAt.toDate().time
            else -> nowMs - 90_000L
        }
        val prevSimMs = max(publishedMs, post.lastEngagementSimEpochMs)
        val elapsedSinceLastSim = (nowMs - prevSimMs).coerceAtLeast(0L)
        if (elapsedSinceLastSim < 6_000L && post.lastEngagementSimEpochMs > 0L) {
            return emptyDelta
        }

        val effectiveSeed = if (seed != 0L) seed else (post.id.hashCode().toLong() * 31L + community.id.hashCode().toLong())
        val rng = Random(effectiveSeed)

        val resolvedCohorts = cohorts ?: computeAudienceCohorts(
            community = community,
            healthScore = healthReport.score,
            loyaltyScore = healthReport.loyaltyScore,
            hourOfDay = hourOfDay,
            config = config
        )

        // Content relevance & quality factor (0.55..1.45 — never guarantees viral success!)
        var qualityMult = 0.72
        if (post.text.trim().length >= 30) qualityMult += 0.14
        if (post.mediaKey.isNotBlank()) qualityMult += 0.16
        if (post.postType == "ANNOUNCEMENT" || post.postType == "EVENT") qualityMult += 0.15
        if (post.postType == "POLL") qualityMult += 0.12
        val categoryToken = community.category.trim().lowercase()
        val textLower = (post.text + " " + post.pollQuestion).lowercase()
        if (categoryToken.isNotBlank() && textLower.contains(categoryToken)) qualityMult += 0.10
        if (community.interestTags.any { it.isNotBlank() && textLower.contains(it.lowercase()) }) qualityMult += 0.08
        // Natural variance: some posts underperform (0.65x), some overperform (1.35x)
        val variance = rng.nextDouble(0.65, 1.35)
        val contentMultiplier = (qualityMult * variance).coerceIn(0.42, 1.55)

        // Health & loyalty multiplier: healthy communities thrive, dormant ones slow down sharply
        val healthMult = when (healthReport.tier) {
            HealthTier.THRIVING -> 1.18
            HealthTier.HEALTHY -> 0.96
            HealthTier.DEVELOPING -> 0.62
            HealthTier.INACTIVE -> 0.24
            HealthTier.DORMANT -> 0.06
        }
        val loyaltyMult = 0.75 + (healthReport.loyaltyScore.coerceIn(0, 100) / 100.0) * 0.45

        // Calculate target lifetime reach & engagement from aggregated audience cohorts
        val targetReach = (resolvedCohorts.effectiveReachPool * contentMultiplier * healthMult * loyaltyMult)
            .roundToLong()
            .coerceIn(if (healthReport.score <= 15 && simMembers < 500L) 0L else min(1L, simMembers), simMembers)

        // Weighted cohort engagement rates (exact population math, O(1))
        var weightedLikeRate = 0.0
        var weightedCommentRate = 0.0
        var weightedShareRate = 0.0
        AudienceSegment.entries.forEach { seg ->
            val segShare = (resolvedCohorts.segmentCounts[seg] ?: 0L).toDouble() / simMembers.toDouble()
            weightedLikeRate += segShare * seg.likeProbability
            weightedCommentRate += segShare * seg.commentProbability
            weightedShareRate += segShare * seg.shareProbability
        }

        val targetLikes = (targetReach * weightedLikeRate * healthMult * loyaltyMult)
            .roundToLong()
            .coerceIn(0L, targetReach)
        val targetComments = (targetReach * weightedCommentRate * healthMult * loyaltyMult)
            .roundToLong()
            .coerceIn(0L, max(targetLikes / 4L, 1L))
        val targetShares = (targetReach * weightedShareRate * healthMult)
            .roundToLong()
            .coerceIn(0L, max(targetLikes / 5L, 1L))
        val targetSaves = (targetLikes * rng.nextDouble(0.08, 0.22))
            .roundToLong()
            .coerceIn(0L, targetLikes)

        // Smooth gradual development over simulated age (starts at 0 on publish, climbs gradually without sudden jump)
        val resolvedPattern = growthPattern ?: selectGrowthPattern(effectiveSeed)
        val prevAgeMs = (prevSimMs - publishedMs).coerceAtLeast(0L)
        val currAgeMs = (nowMs - publishedMs).coerceAtLeast(0L)
        val prevFrac = gradualCurveForPattern(prevAgeMs, resolvedPattern)
        val currFrac = gradualCurveForPattern(currAgeMs, resolvedPattern)
        val progressStep = (currFrac - prevFrac).coerceAtLeast(0.0)

        // Never jump abruptly on a brand-new post (<15s old); use smooth organic ramp instead.
        val effectiveFrac = when {
            currAgeMs < 15_000L -> currFrac.coerceAtMost(0.008)
            post.lastEngagementSimEpochMs == 0L && currFrac < 0.025 -> max(currFrac, 0.015)
            else -> currFrac
        }
        val reachDelta = ((targetReach * effectiveFrac).roundToLong() - post.reachCount).coerceAtLeast(0L)
        val likesDelta = ((targetLikes * effectiveFrac).roundToLong() - post.simulatedLikesCount).coerceAtLeast(0L)
        val commentsDelta = ((targetComments * effectiveFrac).roundToLong() - post.effectiveTotalCommentsCount).coerceAtLeast(0L)
        val sharesDelta = ((targetShares * effectiveFrac).roundToLong() - post.sharesCount).coerceAtLeast(0L)
        val savesDelta = ((targetSaves * effectiveFrac).roundToLong() - post.savesCount).coerceAtLeast(0L)

        // Distribute likes across reactions (HEART, FIRE, CLAP, WOW, LAUGH)
        val reactionDeltas = if (likesDelta > 0L) {
            val heart = (likesDelta * 0.56).roundToLong()
            val fire = (likesDelta * 0.20).roundToLong()
            val clap = (likesDelta * 0.12).roundToLong()
            val wow = (likesDelta * 0.07).roundToLong()
            val laugh = (likesDelta - heart - fire - clap - wow).coerceAtLeast(0L)
            mapOf(
                "HEART" to heart,
                "FIRE" to fire,
                "CLAP" to clap,
                "WOW" to wow,
                "LAUGH" to laugh
            ).filterValues { it > 0L }
        } else {
            emptyMap()
        }

        // Generate bounded, contextual, non-duplicate representative visible comments
        val visibleSlotsRemaining = (MAX_VISIBLE_COMMENTS_PER_POST - post.comments.size).coerceAtLeast(0)
        val desiredVisible = when {
            commentsDelta <= 0L || visibleSlotsRemaining <= 0 -> 0
            commentsDelta >= 50L -> min(MAX_SIM_COMMENTS_PER_TICK, visibleSlotsRemaining)
            commentsDelta >= 8L -> min(2, visibleSlotsRemaining)
            else -> min(1, visibleSlotsRemaining)
        }
        val existingLower = post.comments.map { it.substringAfter("|").trim().lowercase() }.toSet()
        val visibleComments = if (desiredVisible > 0) {
            generateContextualPostComments(
                post = post,
                community = community,
                count = desiredVisible,
                existingTextsLower = existingLower,
                seed = effectiveSeed xor nowMs
            )
        } else {
            emptyList()
        }

        // Event lifecycle & participation progression if postType == EVENT
        var nextEventStatus = post.eventStatus
        var nextEventParticipants = post.eventParticipantCount
        if (post.postType == "EVENT" && post.eventStatus != "CANCELLED") {
            val startMs = if (post.eventStartEpochMs > 0L) post.eventStartEpochMs else publishedMs
            val endMs = startMs + post.eventDurationMinutes.coerceIn(15L, 1440L) * 60_000L
            nextEventStatus = when {
                nowMs < startMs -> "UPCOMING"
                nowMs in startMs..endMs -> "LIVE"
                else -> "COMPLETED"
            }
            val eventRelevance = if (nextEventStatus == "LIVE") 1.0 else if (nextEventStatus == "COMPLETED") 1.15 else 0.45
            val targetParticipants = (resolvedCohorts.dailyActiveMembers * 0.14 * eventRelevance * healthMult)
                .roundToLong()
                .coerceIn(min(1L, simMembers), resolvedCohorts.dailyActiveMembers.coerceAtLeast(1L))
            val deltaPart = ((targetParticipants * effectiveFrac).roundToLong()).coerceAtLeast(post.eventParticipantCount)
            nextEventParticipants = deltaPart.coerceAtMost(simMembers)
        }

        // Suppress tiny no-op steps if nothing changed and progressStep == 0
        if (reachDelta == 0L && likesDelta == 0L && commentsDelta == 0L && sharesDelta == 0L &&
            savesDelta == 0L && visibleComments.isEmpty() && nextEventParticipants == post.eventParticipantCount &&
            nextEventStatus == post.eventStatus && progressStep <= 0.0
        ) {
            return emptyDelta
        }

        return CommunityPostEngagementDelta(
            postId = post.id,
            reachDelta = reachDelta,
            likesDelta = likesDelta,
            reactionDeltas = reactionDeltas,
            totalCommentsDelta = commentsDelta,
            visibleCommentsToAdd = visibleComments,
            sharesDelta = sharesDelta,
            savesDelta = savesDelta,
            updatedEventStatus = nextEventStatus,
            updatedEventParticipants = nextEventParticipants,
            newLastSimEpochMs = nowMs
        )
    }

    /**
     * Smooth engagement progression curve for community posts:
     * 0m -> 0%, 15m -> 8%, 1h -> 24%, 6h -> 56%, 24h -> 86%, 72h -> 98%, >72h -> 100%.
     */
    fun communityEngagementCurve(ageMs: Long): Double {
        if (ageMs <= 0L) return 0.0
        val minutes = ageMs.toDouble() / 60_000.0
        return when {
            minutes <= 15.0 -> 0.08 * (minutes / 15.0)
            minutes <= 60.0 -> 0.08 + 0.16 * ((minutes - 15.0) / 45.0)
            minutes <= 360.0 -> 0.24 + 0.32 * ((minutes - 60.0) / 300.0)
            minutes <= 1_440.0 -> 0.56 + 0.30 * ((minutes - 360.0) / 1_080.0)
            minutes <= 4_320.0 -> 0.86 + 0.12 * ((minutes - 1_440.0) / 2_880.0)
            else -> (0.98 + 0.02 * (1.0 - exp(-(minutes - 4_320.0) / 4_320.0))).coerceIn(0.98, 1.0)
        }
    }

    /**
     * Pattern-aware gradual progression curve so posts exhibit realistic variety:
     * steady organic growth, viral surges, slow burns, delayed discoveries, or strong niche hits.
     */
    fun gradualCurveForPattern(ageMs: Long, pattern: PostGrowthPattern): Double {
        if (ageMs <= 0L) return 0.0
        val base = communityEngagementCurve(ageMs)
        val minutes = ageMs.toDouble() / 60_000.0
        return when (pattern) {
            PostGrowthPattern.STEADY_ORGANIC -> base
            PostGrowthPattern.VIRAL_SURGE -> {
                if (minutes < 1.0) base * 0.7
                else (base * 1.18).coerceAtMost(1.0)
            }
            PostGrowthPattern.SLOW_BURN -> (base * 0.72 + (minutes / 4_320.0).coerceIn(0.0, 0.28)).coerceIn(0.0, 1.0)
            PostGrowthPattern.DELAYED_DISCOVERY -> {
                if (minutes < 120.0) base * 0.42
                else (0.18 + (base - 0.18).coerceAtLeast(0.0) * 1.12).coerceIn(0.0, 1.0)
            }
            PostGrowthPattern.NICHE_STRONG -> (base * 0.94).coerceIn(0.0, 1.0)
        }
    }

    // --- 5. INTELLIGENT CONTEXTUAL COMMUNITY CHAT & COMMENTS ENGINE ---

    enum class MemberPersonality(val tag: String, val role: String) {
        ENTHUSIASTIC_SUPPORTER("Supporter", "MEMBER"),
        HELPFUL_EXPERT("Expert", "MEMBER"),
        CURIOUS_NEWCOMER("Newcomer", "MEMBER"),
        REGULAR_PARTICIPANT("Regular", "MEMBER"),
        CONSTRUCTIVE_CRITIC("Critic", "MEMBER"),
        HUMOROUS_PARTICIPANT("Humor", "MEMBER"),
        LOYAL_VETERAN("Veteran", "MODERATOR")
    }

    private data class SimMemberIdentity(
        val handle: String,
        val displayName: String,
        val personality: MemberPersonality
    )

    private val SIM_MEMBERS = listOf(
        SimMemberIdentity("rexx.plays", "Rexx", MemberPersonality.ENTHUSIASTIC_SUPPORTER),
        SimMemberIdentity("luna.craft", "Luna", MemberPersonality.CURIOUS_NEWCOMER),
        SimMemberIdentity("blade.op", "BladeOP", MemberPersonality.LOYAL_VETERAN),
        SimMemberIdentity("pixel.rift", "PixelRift", MemberPersonality.REGULAR_PARTICIPANT),
        SimMemberIdentity("nova.editz", "NovaPlayz", MemberPersonality.HELPFUL_EXPERT),
        SimMemberIdentity("milo.vibe", "Milo", MemberPersonality.HUMOROUS_PARTICIPANT),
        SimMemberIdentity("sana.builds", "Sana", MemberPersonality.CONSTRUCTIVE_CRITIC),
        SimMemberIdentity("kai.frames", "Kai", MemberPersonality.HELPFUL_EXPERT),
        SimMemberIdentity("zara.wave", "Zara", MemberPersonality.ENTHUSIASTIC_SUPPORTER),
        SimMemberIdentity("dev.pulse", "DevPulse", MemberPersonality.REGULAR_PARTICIPANT),
        SimMemberIdentity("tara.studio", "Tara", MemberPersonality.LOYAL_VETERAN),
        SimMemberIdentity("om.creates", "Om", MemberPersonality.CURIOUS_NEWCOMER)
    )

    private val BANNED_GENERIC_PHRASES = setOf(
        "nice post", "amazing", "great community", "hello everyone", "good post", "cool"
    )

    private fun extractTopicSnippet(text: String, fallbackCategory: String): String {
        val clean = text.trim()
            .replace(Regex("\\s+"), " ")
            .replace(Regex("[^A-Za-z0-9\\s#@?!'-]"), "")
            .trim()
        if (clean.length < 8) return fallbackCategory.lowercase().ifBlank { "creator" }
        val words = clean.split(" ").filter { it.length >= 3 }.take(5)
        return words.joinToString(" ").ifBlank { fallbackCategory.lowercase() }
    }

    fun generateContextualPostComments(
        post: CommunityPost,
        community: Community,
        count: Int,
        existingTextsLower: Set<String> = emptySet(),
        seed: Long = System.currentTimeMillis()
    ): List<String> {
        if (count <= 0) return emptyList()
        val rng = Random(seed)
        val cat = community.category.ifBlank { "Creators" }
        val topic = extractTopicSnippet(post.text.ifBlank { post.pollQuestion }, cat)
        val used = existingTextsLower.toMutableSet()
        val results = mutableListOf<String>()
        val shuffled = SIM_MEMBERS.shuffled(rng)

        for (member in shuffled) {
            if (results.size >= count) break
            val commentText = buildPostCommentForPersonality(
                personality = member.personality,
                category = cat,
                topic = topic,
                communityName = community.name,
                postType = post.postType,
                ownerHandle = community.ownerHandle.ifBlank { "host" }
            )
            val norm = commentText.trim().lowercase()
            if (norm in BANNED_GENERIC_PHRASES || !used.add(norm)) continue
            // Format: "handle (Sim)|comment text" clearly distinguishes simulated members
            results.add("${member.handle} (Sim)|$commentText")
        }
        return results
    }

    private fun buildPostCommentForPersonality(
        personality: MemberPersonality,
        category: String,
        topic: String,
        communityName: String,
        postType: String,
        ownerHandle: String
    ): String {
        val catLower = category.lowercase().ifBlank { "creator" }
        val shortFocus = topic.split(" ").filter { it.length >= 4 }.take(2).joinToString(" ").ifBlank { catLower }
        if (postType == "POLL") {
            return when (personality) {
                MemberPersonality.ENTHUSIASTIC_SUPPORTER -> "Voted right away! Hoping this week's $catLower thread leans into that top pick."
                MemberPersonality.HELPFUL_EXPERT -> "Good split so far — whichever wins, a quick breakdown guide in Discussions would help everyone."
                MemberPersonality.CURIOUS_NEWCOMER -> "Just joined today and already voting! Which option do regulars usually go with?"
                MemberPersonality.CONSTRUCTIVE_CRITIC -> "Really close call between the top two. Maybe we do a follow-up thread for the runner-up next week?"
                MemberPersonality.HUMOROUS_PARTICIPANT -> "Spent three minutes overthinking a $catLower poll like it was a championship tiebreaker."
                MemberPersonality.LOYAL_VETERAN -> "The turnout on polls here has jumped so much compared to last month."
                MemberPersonality.REGULAR_PARTICIPANT -> "Locked my vote in — curious to see where the percentages land before it closes."
            }
        }
        if (postType == "EVENT") {
            return when (personality) {
                MemberPersonality.ENTHUSIASTIC_SUPPORTER -> "Count me in for this session! Setting a reminder so I catch the opening."
                MemberPersonality.HELPFUL_EXPERT -> "Tip for anyone joining: jot your $shortFocus questions down early so the Q&A flies smoothly."
                MemberPersonality.CURIOUS_NEWCOMER -> "First live event here — do newcomers need to prep anything beforehand?"
                MemberPersonality.CONSTRUCTIVE_CRITIC -> "Love the format. A short recap thread afterward would really help folks in other timezones."
                MemberPersonality.HUMOROUS_PARTICIPANT -> "Clearing my calendar and grabbing snacks — this $catLower hangout is going to be fun."
                MemberPersonality.LOYAL_VETERAN -> "We'll keep the questions tidy once things kick off — see everyone there!"
                MemberPersonality.REGULAR_PARTICIPANT -> "Already shared the invite with two friends from the $catLower scene."
            }
        }
        return when (personality) {
            MemberPersonality.ENTHUSIASTIC_SUPPORTER -> "This take on $shortFocus hit right on the mark — @$ownerHandle never misses!"
            MemberPersonality.HELPFUL_EXPERT -> "Adding to that: tighter pacing plus a crisp hook in the first 3 seconds made a huge difference in my $catLower posts."
            MemberPersonality.CURIOUS_NEWCOMER -> "Still learning the ropes here — what's the best starting point if I want to try this $shortFocus approach?"
            MemberPersonality.REGULAR_PARTICIPANT -> "Tested something close to this all week and the clarity immediately improved."
            MemberPersonality.CONSTRUCTIVE_CRITIC -> "Really solid perspective. One nuance: a quick step-by-step example would make it even easier for beginners."
            MemberPersonality.HUMOROUS_PARTICIPANT -> "Me trying to pull off $shortFocus at 2 AM while insisting it's strictly $catLower research."
            MemberPersonality.LOYAL_VETERAN -> "Love seeing thoughtful $catLower threads like this — definitely bookmarking for the weekend."
        }
    }

    /**
     * Generates a bounded batch of contextual simulated community chat messages (never repetitive,
     * tailored to the active channel, recent posts, polls, live streams, and existing conversation).
     */
    fun generateContextualChatBatch(
        community: Community,
        channelName: String,
        healthReport: CommunityHealthReport,
        @Suppress("UNUSED_PARAMETER") cohorts: AudienceCohortSnapshot,
        recentPosts: List<CommunityPost>,
        recentMessages: List<CommunityChatMessage>,
        desiredCount: Int = 3,
        nowMs: Long = System.currentTimeMillis(),
        liveSessionActive: Boolean = false,
        seed: Long = 0L
    ): List<CommunityChatMessage> = generateContextualChatBatch(
        community = community,
        channelName = channelName,
        recentPosts = recentPosts,
        existingMessages = recentMessages,
        liveSessionActive = liveSessionActive,
        healthReport = healthReport,
        maxMessages = desiredCount,
        nowMs = nowMs,
        seed = seed
    )

    fun generateContextualChatBatch(
        community: Community,
        channelName: String,
        recentPosts: List<CommunityPost>,
        existingMessages: List<CommunityChatMessage>,
        liveSessionActive: Boolean = false,
        healthReport: CommunityHealthReport,
        maxMessages: Int = 3,
        nowMs: Long = System.currentTimeMillis(),
        seed: Long = 0L
    ): List<CommunityChatMessage> {
        val simMembers = community.effectiveSimulatedMemberCount.coerceAtLeast(0L)
        if (simMembers <= 0L || maxMessages <= 0) return emptyList()
        if (healthReport.tier == HealthTier.DORMANT && simMembers < 500L) return emptyList()

        val boundedCount = when {
            healthReport.tier == HealthTier.DORMANT -> min(1, maxMessages)
            healthReport.tier == HealthTier.INACTIVE -> min(1, maxMessages)
            simMembers >= 100_000L -> min(MAX_SIM_CHAT_BATCH_PER_TICK, maxMessages)
            simMembers >= 1_000L -> min(3, maxMessages)
            else -> min(2, maxMessages)
        }

        val rng = Random(if (seed != 0L) seed else (community.id.hashCode().toLong() * 17L + channelName.hashCode().toLong() + nowMs / 15_000L))
        val existingLower = existingMessages.map { it.text.trim().lowercase() }.toMutableSet()
        val cat = community.category.ifBlank { "Creators" }
        val latestPost = recentPosts.firstOrNull { !it.hiddenByModeration }
        val openPoll = recentPosts.firstOrNull { it.postType == "POLL" && !it.isPollClosed(nowMs) }
        val nextEvent = recentPosts.firstOrNull { it.postType == "EVENT" && it.eventStatus in setOf("UPCOMING", "LIVE") }
        val latestMsg = existingMessages.lastOrNull()
        val ownerHandle = community.ownerHandle.ifBlank { "host" }

        val candidates = SIM_MEMBERS.shuffled(rng)
        val out = mutableListOf<CommunityChatMessage>()

        for ((idx, member) in candidates.withIndex()) {
            if (out.size >= boundedCount) break
            val replyTarget = if (idx > 0 && out.isNotEmpty() && rng.nextDouble() < 0.45) {
                out.last()
            } else if (latestMsg != null && latestMsg.senderHandle != member.handle && rng.nextDouble() < 0.35) {
                latestMsg
            } else null

            val text = buildContextualChatLine(
                member = member,
                community = community,
                channelName = channelName,
                category = cat,
                ownerHandle = ownerHandle,
                latestPost = latestPost,
                openPoll = openPoll,
                nextEvent = nextEvent,
                liveSessionActive = liveSessionActive,
                replyTarget = replyTarget,
                rng = rng
            )
            val norm = text.trim().lowercase()
            if (norm in BANNED_GENERIC_PHRASES || !existingLower.add(norm)) continue

            val mentions = buildList {
                if (replyTarget != null) add(replyTarget.senderHandle)
                if (text.contains("@$ownerHandle")) add(ownerHandle)
            }.distinct()

            out.add(
                CommunityChatMessage(
                    id = "sim_chat_${community.id.take(8)}_${abs(seed + nowMs + idx * 997L)}",
                    communityId = community.id,
                    channelName = channelName,
                    senderUid = "sim_${member.handle}",
                    senderHandle = member.handle,
                    senderDisplayName = member.displayName,
                    senderRole = member.personality.role,
                    personalityTag = member.personality.tag,
                    isSimulated = true,
                    text = text,
                    replyToHandle = replyTarget?.senderHandle.orEmpty(),
                    replyToSnippet = replyTarget?.text?.take(48).orEmpty(),
                    mentionedHandles = mentions,
                    reactionCounts = if (rng.nextDouble() < 0.45) mapOf("🔥" to rng.nextLong(1L, 12L)) else emptyMap(),
                    pinned = false,
                    createdAtEpochMs = nowMs + idx * 450L
                )
            )
        }
        return out
    }

    private fun buildContextualChatLine(
        member: SimMemberIdentity,
        community: Community,
        channelName: String,
        category: String,
        ownerHandle: String,
        latestPost: CommunityPost?,
        openPoll: CommunityPost?,
        nextEvent: CommunityPost?,
        liveSessionActive: Boolean,
        replyTarget: CommunityChatMessage?,
        rng: Random
    ): String {
        val catLower = category.lowercase().ifBlank { "creator" }
        if (liveSessionActive && rng.nextDouble() < 0.40) {
            return "@$ownerHandle just went LIVE — half the $catLower crew is already in the stream!"
        }
        if (replyTarget != null) {
            return when (member.personality) {
                MemberPersonality.HELPFUL_EXPERT -> "@${replyTarget.senderHandle} Agreed — testing two short variations usually shows what sticks within a day."
                MemberPersonality.ENTHUSIASTIC_SUPPORTER -> "@${replyTarget.senderHandle} 100% with you on that, the vibe in here tonight is unmatched."
                MemberPersonality.CONSTRUCTIVE_CRITIC -> "@${replyTarget.senderHandle} Fair point! Balancing pacing and depth keeps casual members hooked too."
                MemberPersonality.HUMOROUS_PARTICIPANT -> "@${replyTarget.senderHandle} Careful, say that out loud and we'll all end up on a 3-hour $catLower marathon."
                else -> "@${replyTarget.senderHandle} Totally! Drop an example in Discussions if you've got one handy."
            }
        }
        val chLower = channelName.lowercase()
        return when {
            chLower.contains("intro") -> when (member.personality) {
                MemberPersonality.CURIOUS_NEWCOMER -> "Hey everyone! Found this space through a $catLower feed post — excited to swap ideas here."
                MemberPersonality.LOYAL_VETERAN -> "Welcome to all the new faces joining today! Check the pinned notes and jump into the current poll."
                else -> "Dropping in from the $catLower corner — mostly sharing behind-the-scenes clips and trading feedback."
            }
            chLower.contains("event") && nextEvent != null ->
                "Who else is prepping for the upcoming ${nextEvent.eventType.lowercase().replace('_', ' ')}? Turnout already looks stacked!"
            chLower.contains("media") ->
                "Just wrapped a quick $catLower framing test — natural lighting and clean contrast are winning this week."
            openPoll != null && rng.nextDouble() < 0.36 ->
                "Did everyone vote in the active poll yet? The top two options are practically tied!"
            latestPost != null && rng.nextDouble() < 0.38 -> {
                val shortKeyword = extractTopicSnippet(latestPost.text.ifBlank { latestPost.pollQuestion }, catLower)
                    .split(" ").filter { it.length >= 4 }.take(2).joinToString(" ").ifBlank { catLower }
                "Still thinking about the latest thread on $shortKeyword — anyone testing that in their setup today?"
            }
            else -> when (member.personality) {
                MemberPersonality.ENTHUSIASTIC_SUPPORTER -> "Wild seeing the momentum on the $catLower charts this week — everybody is bringing their A-game!"
                MemberPersonality.HELPFUL_EXPERT -> "Quick tip for anyone posting tonight: show the payoff in the opening frame, then walk through how you did it."
                MemberPersonality.CURIOUS_NEWCOMER -> "Question for the $catLower regulars: what's your go-to routine right before hitting publish?"
                MemberPersonality.REGULAR_PARTICIPANT -> "Anyone up for a weekend $catLower challenge before the weekly league table locks?"
                MemberPersonality.CONSTRUCTIVE_CRITIC -> "Honest observation: posts that end with a specific question are getting way better replies lately."
                MemberPersonality.HUMOROUS_PARTICIPANT -> "My drafts folder has 14 unfinished $catLower ideas staring at me while I hang out in chat."
                MemberPersonality.LOYAL_VETERAN -> "Shoutout to @$ownerHandle and the regulars for keeping #$channelName helpful and active."
            }
        }
    }

    /**
     * Produces a realistic simulated member discussion post for healthy active communities
     * so feeds feel alive with member-generated discussions (strictly capped & labeled `Sim`).
     */
    fun buildSimulatedMemberDiscussionPost(
        community: Community,
        healthReport: CommunityHealthReport,
        nowMs: Long = System.currentTimeMillis(),
        seed: Long = nowMs
    ): CommunityPost? {
        if (community.effectiveSimulatedMemberCount < 25L || healthReport.score < 35) return null
        val rng = Random(seed)
        val member = SIM_MEMBERS[rng.nextInt(SIM_MEMBERS.size)]
        val cat = community.category.ifBlank { "Creators" }
        val prompts = listOf(
            "Community Discussion ($cat): What's one underrated habit that leveled up your recent posts?",
            "Weekend $cat Check-In: Drop what you're working on right now and trade honest feedback below!",
            "Hot Take for ${community.name}: Consistency beats chasing one viral spike every time — agree or disagree?",
            "Question for $cat creators here: Which format is getting you the strongest saves and comments this week?"
        )
        val body = prompts[rng.nextInt(prompts.size)]
        return CommunityPost(
            id = "sim_post_${community.id.take(8)}_${abs(seed)}",
            communityId = community.id,
            authorUid = "sim_${member.handle}",
            authorHandle = member.handle,
            authorDisplayName = "${member.displayName} (Sim)",
            authorRole = member.personality.role,
            isSimulatedAiAuthor = true,
            postType = "POST",
            channelName = "Discussions",
            text = body,
            publishedEpochMs = nowMs,
            lastEngagementSimEpochMs = 0L
        )
    }

    // --- 6. COMMUNITY WARS: SIZE-NORMALIZED COMPETITIVE SCORING ---

    enum class CompetitionCategory(val id: String, val label: String) {
        FASTEST_GROWTH("GROWTH", "Fastest Growth"),
        HIGHEST_ENGAGEMENT("ENGAGEMENT", "Highest Engagement"),
        MOST_ACTIVE_DISCUSSIONS("DISCUSSIONS", "Most Active Discussions"),
        BEST_EVENT_PARTICIPATION("EVENTS", "Best Event Participation"),
        STRONGEST_RETENTION("RETENTION", "Strongest Retention"),
        HEALTH_IMPROVEMENT("HEALTH", "Health Leadership")
    }

    data class NormalizedCompetitionScore(
        val communityId: String,
        val category: CompetitionCategory,
        val normalizedScore: Double, // 0..1000 fair score across sizes
        val sizeBracket: String,
        val summaryMetric: String
    )

    fun sizeBracketFor(members: Long): String = when {
        members >= 1_000_000L -> "Mega (1M+)"
        members >= 100_000L -> "Major (100K–1M)"
        members >= 10_000L -> "Rising (10K–100K)"
        members >= 1_000L -> "Growing (1K–10K)"
        else -> "Emerging (<1K)"
    }

    fun computeNormalizedWarScore(
        community: Community,
        category: CompetitionCategory,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        val growthStats = CommunityLeagueEngine.computePeriodGrowth(
            community = community,
            period = CommunityLeagueEngine.LeaderboardPeriod.DAYS_7,
            nowEpochMs = nowMs
        )
        val health = computeCommunityHealth(community = community, recentPosts = emptyList(), nowMs = nowMs)
        return computeNormalizedWarScore(
            community = community,
            category = category,
            growthPeriodStats = growthStats,
            healthReport = health
        ).normalizedScore.roundToLong().coerceAtLeast(1L)
    }

    /**
     * Size-normalized scoring so smaller thriving communities can beat sleepy mega-communities
     * in Engagement, Retention, Health, and Normalized Growth categories!
     */
    fun computeNormalizedWarScore(
        community: Community,
        category: CompetitionCategory,
        growthPeriodStats: CommunityLeagueEngine.PeriodGrowthStats,
        healthReport: CommunityHealthReport,
        posts: List<CommunityPost> = emptyList()
    ): NormalizedCompetitionScore {
        val members = community.reconciledMemberCount.coerceAtLeast(1L)
        val bracket = sizeBracketFor(members)
        val logDenom = ln1p(members.toDouble()).coerceAtLeast(1.0)

        return when (category) {
            CompetitionCategory.FASTEST_GROWTH -> {
                val net = growthPeriodStats.netNewMembers.coerceAtLeast(0L)
                // Blend relative growth velocity (%) with log-scale momentum
                val relativeRate = (net.toDouble() / members.toDouble().coerceAtLeast(50.0)) * 100.0
                val score = (min(500.0, relativeRate * 12.0) + ln1p(net.toDouble()) * 32.0).coerceIn(0.0, 1000.0)
                NormalizedCompetitionScore(community.id, category, score, bracket, "+$net net")
            }
            CompetitionCategory.HIGHEST_ENGAGEMENT -> {
                val interactions = community.totalSimulatedLikes + community.totalSimulatedComments +
                    community.activePollVotesCount + posts.sumOf { it.effectiveLikesCount + it.effectiveTotalCommentsCount }
                val ratePerMember = (interactions.toDouble() / members.toDouble()) * 100.0
                val score = (min(650.0, ratePerMember * 18.0) + healthReport.engagementFactor * 3.5).coerceIn(0.0, 1000.0)
                NormalizedCompetitionScore(community.id, category, score, bracket, "${"%.1f".format(ratePerMember.coerceAtMost(99.9))}% eng")
            }
            CompetitionCategory.MOST_ACTIVE_DISCUSSIONS -> {
                val discussions = community.totalSimulatedComments + community.totalSimulatedChatMessages + community.postCount * 5L
                val norm = (ln1p(discussions.toDouble()) / logDenom) * 420.0 + healthReport.contentConsistencyFactor * 3.0
                NormalizedCompetitionScore(community.id, category, norm.coerceIn(0.0, 1000.0), bracket, "$discussions msgs")
            }
            CompetitionCategory.BEST_EVENT_PARTICIPATION -> {
                val part = posts.filter { it.postType == "EVENT" }.sumOf { it.eventParticipantCount }
                val completedBonus = community.eventsCompletedCount * 65.0
                val score = ((ln1p(part.toDouble()) / logDenom) * 350.0 + completedBonus + healthReport.eventFactor * 3.5).coerceIn(0.0, 1000.0)
                NormalizedCompetitionScore(community.id, category, score, bracket, "${community.eventsCompletedCount} events")
            }
            CompetitionCategory.STRONGEST_RETENTION -> {
                val score = (healthReport.retentionFactor * 6.5 + healthReport.loyaltyScore * 3.5).coerceIn(0.0, 1000.0)
                NormalizedCompetitionScore(community.id, category, score, bracket, "${healthReport.retentionFactor}% retained")
            }
            CompetitionCategory.HEALTH_IMPROVEMENT -> {
                val score = (healthReport.score * 6.5 + healthReport.loyaltyScore * 3.5).coerceIn(0.0, 1000.0)
                NormalizedCompetitionScore(community.id, category, score, bracket, "${healthReport.score}/100 ${healthReport.tier.label}")
            }
        }
    }
}
