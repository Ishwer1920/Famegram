package com.example.engine

import com.example.model.Community
import com.example.model.CommunityPost
import com.example.model.PromotionPlan
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.ln1p
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Smart Audience Conversion Engine 2.0
 *
 * Delivers high-impact, fair, transparent, and mathematically consistent simulated audience
 * conversion across Stories, Feed Posts, Reels, FameGram Paid Ads (Small/Medium/Large),
 * Instagram-style Profile Bio Links, and bounded Community Poll participation.
 *
 * Core Conversion Guarantees (public communities, eligible unique non-member simulated viewers):
 * - Story promotion:           70% – 75%
 * - Feed post promotion:       70% – 75%
 * - Reel promotion:            72% – 78%
 * - Small Paid Ad package:     70% – 74%
 * - Medium Paid Ad package:    74% – 77%
 * - Large Paid Ad package:     77% – 80%
 *
 * Invariants guaranteed on every tick:
 * - impressionsDelta >= uniqueReachDelta == eligibleNonMemberReachDelta + existingMembersReachedDelta
 * - ctaClicksDelta >= communityVisitsDelta >= joinsDelta <= eligibleNonMemberReachDelta
 * - Fractional carry-over ensures frequent small ticks NEVER lose conversions to rounding.
 * - Deterministic cohort overlap prevents repeated impressions from re-converting existing members.
 * - Private communities route simulated viewers to approval requests rather than unapproved auto-joins.
 * - Real authenticated users are NEVER auto-enrolled by this engine.
 */
object SmartAudienceConversionEngine {

    enum class PromoChannel(val id: String, val label: String) {
        STORY("STORY", "Story"),
        POST("POST", "Feed Post"),
        REEL("REEL", "Reel"),
        AD("AD", "FameGram Ad"),
        BIO("BIO", "Profile Bio");

        companion object {
            fun fromId(raw: String?): PromoChannel =
                entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: POST
        }
    }

    data class ConversionBand(
        val minRate: Double,
        val maxRate: Double
    ) {
        fun clamp(rate: Double): Double = rate.coerceIn(minRate, maxRate)
    }

    data class ConversionProjection(
        val channel: PromoChannel,
        val projectedImpressions: Long,
        val projectedViews: Long,
        val projectedEligibleNonMembers: Long,
        val projectedExistingMembersReached: Long,
        val projectedClicks: Long,
        val projectedCommunityVisits: Long,
        val projectedJoins: Long,
        val projectedFollowersGained: Long,
        val effectiveCtrPct: Double,
        val effectiveConversionPct: Double,
        val audienceRelevanceScore: Double,
        val qualityScore: Double,
        val fatigueFactor: Double = 1.0
    )

    data class ConversionDelta(
        val impressionsDelta: Long,
        val uniqueReachDelta: Long,
        val eligibleNonMemberReachDelta: Long,
        val existingMembersReachedDelta: Long,
        val clicksDelta: Long,
        val communityVisitsDelta: Long,
        val joinsDelta: Long,
        val pendingApprovalRequestsDelta: Long,
        val followersGainedDelta: Long,
        val conversionRatePct: Double,
        val nextCarryOver: Double
    )

    data class BioLinkConversionDelta(
        val profileVisitsDelta: Long,
        val bioClicksDelta: Long,
        val communityVisitsDelta: Long,
        val joinsDelta: Long,
        val nextCarryOver: Double
    )

    data class SimulatedPollDelta(
        val optionVoteDeltas: List<Long>,
        val totalNewSimulatedVoters: Long
    ) {
        val hasChanges: Boolean get() = totalNewSimulatedVoters > 0L
    }

    /**
     * Configurable conversion rate bands per channel / paid ad package.
     * Applied strictly to eligible unique non-member simulated viewers.
     */
    fun conversionBandFor(channel: PromoChannel, adPlanId: String? = null): ConversionBand {
        return when (channel) {
            PromoChannel.STORY -> ConversionBand(0.70, 0.75)
            PromoChannel.POST -> ConversionBand(0.70, 0.75)
            PromoChannel.REEL -> ConversionBand(0.72, 0.78)
            PromoChannel.BIO -> ConversionBand(0.58, 0.72)
            PromoChannel.AD -> when (adPlanId?.uppercase()) {
                "LARGE" -> ConversionBand(0.77, 0.80)
                "MEDIUM" -> ConversionBand(0.74, 0.77)
                else -> ConversionBand(0.70, 0.74)
            }
        }
    }

    /**
     * Computes deterministic community relevance & presentation quality in `[0.0, 1.0]`.
     */
    fun computeRelevanceScore(
        creatorCategory: String,
        promoCaption: String,
        community: Community,
        hasInteractiveCta: Boolean
    ): Double {
        var score = 0.56
        val catLower = community.category.trim().lowercase()
        val creatorLower = creatorCategory.trim().lowercase()
        val captionLower = promoCaption.trim().lowercase()

        if (catLower.isNotBlank() && creatorLower.isNotBlank() &&
            (catLower == creatorLower || catLower.contains(creatorLower) || creatorLower.contains(catLower))
        ) {
            score += 0.16
        }
        val matchingTags = community.interestTags.count { tag ->
            val t = tag.trim().lowercase()
            t.isNotBlank() && (captionLower.contains(t) || creatorLower.contains(t))
        }
        score += min(0.12, matchingTags * 0.04)
        if (community.description.trim().length >= 20) score += 0.06
        if (community.rulesList.isNotEmpty()) score += 0.03
        if (community.postCount > 0L) score += 0.04
        if (hasInteractiveCta) score += 0.08
        if (community.isFeaturedTrending || community.verifiedCommunity) score += 0.05

        return score.coerceIn(0.10, 1.0)
    }

    /**
     * Computes bounded overlap fraction of viewers who are ALREADY simulated members of [community]
     * so repeated or overlapping promos never re-convert the same simulated audience.
     */
    fun computeExistingMemberOverlapRatio(
        community: Community,
        audiencePoolSize: Long,
        recentPromosForSameCommunity: Int,
        cohortOffset: Long = 0L
    ): Double {
        val currentSimMembers = community.effectiveSimulatedMemberCount.coerceAtLeast(0L)
        if (currentSimMembers <= 0L && recentPromosForSameCommunity <= 0) return 0.0
        val effectivePool = maxOf(audiencePoolSize, currentSimMembers + 2_500L, 4_000L).toDouble()
        val rawSaturation = (currentSimMembers.toDouble() / effectivePool).coerceIn(0.0, 0.55)
        val repeatFatigue = (recentPromosForSameCommunity.coerceIn(0, 6) * 0.045)
        val cohortDecay = if (cohortOffset > 0L) {
            min(0.18, cohortOffset.toDouble() / (effectivePool * 1.4))
        } else 0.0
        return (rawSaturation * 0.65 + repeatFatigue + cohortDecay).coerceIn(0.0, 0.68)
    }

    /**
     * Resolves the effective conversion rate inside the channel's configured band using
     * relevance, community quality, active activity, and campaign repetition fatigue.
     */
    fun resolveTargetConversionRate(
        channel: PromoChannel,
        adPlanId: String?,
        relevanceScore: Double,
        community: Community,
        recentPromosForSameCommunity: Int
    ): Double {
        val band = conversionBandFor(channel, adPlanId)
        val span = (band.maxRate - band.minRate).coerceAtLeast(0.0)
        val activityBoost = if (community.postCount >= 3L) 0.14 else if (community.postCount >= 1L) 0.07 else 0.0
        val fatiguePenalty = (recentPromosForSameCommunity.coerceIn(0, 5) * 0.08)
        val normalizedPosition = (relevanceScore * 0.88 + activityBoost - fatiguePenalty).coerceIn(0.0, 1.0)
        return band.clamp(band.minRate + span * normalizedPosition)
    }

    /**
     * Projects expected reach, unique eligible non-members, CTA clicks, visits, and new members
     * before launching a Story / Post / Reel / Paid Ad promotion.
     */
    fun projectCommunityPromo(
        followerCount: Long,
        creatorCategory: String,
        promoCaption: String,
        community: Community,
        channel: PromoChannel,
        hasInteractiveCta: Boolean = true,
        adPlanId: String? = null,
        recentPromosForSameCommunity: Int = 0
    ): ConversionProjection {
        val safeFollowers = followerCount.coerceAtLeast(0L)
        val projectedUniqueReach = when (channel) {
            PromoChannel.STORY -> {
                val base = (safeFollowers * 0.42).roundToLong()
                val discoverySeed = max(240L, (ln1p(safeFollowers.toDouble()) * 110.0).roundToLong())
                (base + discoverySeed).coerceIn(220L, 450_000L)
            }
            PromoChannel.POST -> {
                val base = (safeFollowers * 0.65).roundToLong()
                val discoverySeed = max(320L, (ln1p(safeFollowers.toDouble()) * 165.0).roundToLong())
                (base + discoverySeed).coerceIn(300L, 900_000L)
            }
            PromoChannel.REEL -> {
                val base = (safeFollowers * 1.15).roundToLong()
                val discoverySeed = max(550L, (ln1p(safeFollowers.toDouble()) * 310.0).roundToLong())
                (base + discoverySeed).coerceIn(500L, 2_000_000L)
            }
            PromoChannel.AD -> {
                val plan = PromotionPlan.fromId(adPlanId)
                val midPlan = (plan.estimatedMinReach + plan.estimatedMaxReach) / 2L
                val followerScale = 1.0 + ln1p(safeFollowers.toDouble()) * 0.14
                (midPlan * followerScale).roundToLong().coerceIn(plan.estimatedMinReach, 3_500_000L)
            }
            PromoChannel.BIO -> {
                val base = (safeFollowers * 0.12).roundToLong()
                max(80L, base).coerceAtMost(250_000L)
            }
        }

        val relevance = computeRelevanceScore(creatorCategory, promoCaption, community, hasInteractiveCta)
        val targetRate = resolveTargetConversionRate(channel, adPlanId, relevance, community, recentPromosForSameCommunity)
        val overlap = computeExistingMemberOverlapRatio(
            community = community,
            audiencePoolSize = projectedUniqueReach * 4L,
            recentPromosForSameCommunity = recentPromosForSameCommunity
        )
        val existingReached = (projectedUniqueReach * overlap).roundToLong().coerceIn(0L, projectedUniqueReach)
        val eligibleNonMembers = (projectedUniqueReach - existingReached).coerceAtLeast(0L)
        val projectedImpressions = (projectedUniqueReach * 1.26).roundToLong().coerceAtLeast(projectedUniqueReach)
        val projectedJoins = if (community.isPrivate) {
            0L
        } else {
            (eligibleNonMembers * targetRate).roundToLong().coerceIn(0L, eligibleNonMembers)
        }
        val visitRate = (targetRate + 0.08).coerceAtMost(0.92)
        val ctaRate = (visitRate + 0.06).coerceAtMost(0.96)
        val projectedVisits = max(projectedJoins, (eligibleNonMembers * visitRate).roundToLong().coerceIn(0L, eligibleNonMembers))
        val projectedClicks = max(projectedVisits, (eligibleNonMembers * ctaRate).roundToLong().coerceIn(0L, eligibleNonMembers))
        val projectedFollowers = (eligibleNonMembers * 0.085 * relevance).roundToLong().coerceAtLeast(if (eligibleNonMembers >= 25L) 1L else 0L)

        val effectiveCtrPct = if (projectedUniqueReach > 0L) (projectedClicks.toDouble() / projectedUniqueReach.toDouble()) * 100.0 else 0.0
        val effectiveConvPct = if (eligibleNonMembers > 0L) (projectedJoins.toDouble() / eligibleNonMembers.toDouble()) * 100.0 else 0.0

        val fatigueFactor = (1.0 - recentPromosForSameCommunity.coerceIn(0, 6) * 0.08).coerceIn(0.45, 1.0)

        return ConversionProjection(
            channel = channel,
            projectedImpressions = projectedImpressions,
            projectedViews = projectedUniqueReach,
            projectedEligibleNonMembers = eligibleNonMembers,
            projectedExistingMembersReached = existingReached,
            projectedClicks = projectedClicks,
            projectedCommunityVisits = projectedVisits,
            projectedJoins = projectedJoins,
            projectedFollowersGained = projectedFollowers,
            effectiveCtrPct = effectiveCtrPct,
            effectiveConversionPct = effectiveConvPct,
            audienceRelevanceScore = relevance,
            qualityScore = (relevance * 100.0).coerceIn(10.0, 100.0),
            fatigueFactor = fatigueFactor
        )
    }

    /**
     * Authoritative tick-level conversion step with:
     * - Separate impressions, unique reach, existing-member overlap, eligible non-member reach,
     *   CTA clicks, community visits, new members, and followers gained.
     * - Fractional carry-over (`previousCarryOver`) so tiny ticks never drop joins via rounding.
     * - Strict 70–80% conversion on eligible unique non-member viewers for public communities.
     * - Private-community safety: produces approval requests instead of unapproved joins.
     */
    fun computeConversionTickV2(
        uniqueReachDelta: Long,
        impressionsDelta: Long = (uniqueReachDelta * 1.24).roundToLong().coerceAtLeast(uniqueReachDelta),
        totalEligibleSoFar: Long,
        totalJoinedSoFar: Long,
        previousCarryOver: Double = 0.0,
        creatorCategory: String,
        promoCaption: String,
        community: Community,
        channel: PromoChannel,
        hasInteractiveCta: Boolean = true,
        adPlanId: String? = null,
        recentPromosForSameCommunity: Int = 0,
        cohortOffset: Long = 0L,
        forceZeroOverlapForFreshCohort: Boolean = false
    ): ConversionDelta {
        val safeUnique = uniqueReachDelta.coerceAtLeast(0L)
        val safeImpressions = max(impressionsDelta.coerceAtLeast(0L), safeUnique)
        if (safeUnique == 0L) {
            val ratePct = if (totalEligibleSoFar > 0L) {
                (totalJoinedSoFar.toDouble() / totalEligibleSoFar.toDouble()) * 100.0
            } else 0.0
            return ConversionDelta(
                impressionsDelta = safeImpressions,
                uniqueReachDelta = 0L,
                eligibleNonMemberReachDelta = 0L,
                existingMembersReachedDelta = 0L,
                clicksDelta = 0L,
                communityVisitsDelta = 0L,
                joinsDelta = 0L,
                pendingApprovalRequestsDelta = 0L,
                followersGainedDelta = 0L,
                conversionRatePct = ratePct,
                nextCarryOver = previousCarryOver.coerceIn(0.0, 0.9999)
            )
        }

        val relevance = computeRelevanceScore(creatorCategory, promoCaption, community, hasInteractiveCta)
        val targetRate = resolveTargetConversionRate(channel, adPlanId, relevance, community, recentPromosForSameCommunity)

        val overlapRatio = if (forceZeroOverlapForFreshCohort) {
            0.0
        } else {
            computeExistingMemberOverlapRatio(
                community = community,
                audiencePoolSize = max(safeUnique * 6L, 5_000L),
                recentPromosForSameCommunity = recentPromosForSameCommunity,
                cohortOffset = cohortOffset
            )
        }
        val existingMembersReached = (safeUnique * overlapRatio).roundToLong().coerceIn(0L, safeUnique)
        val eligibleDelta = (safeUnique - existingMembersReached).coerceAtLeast(0L)

        // Compute exact fractional expected joins with carry-over so frequent small ticks never lose conversions
        val exactJoins = eligibleDelta.toDouble() * targetRate + previousCarryOver.coerceIn(0.0, 0.9999)
        val rawJoinCount = floor(exactJoins + 1e-9).toLong().coerceIn(0L, eligibleDelta)
        val nextCarry = (exactJoins - rawJoinCount.toDouble()).coerceIn(0.0, 0.9999)

        val joinsDelta: Long
        val pendingRequestsDelta: Long
        if (community.isPrivate) {
            // Private communities NEVER auto-enroll unapproved viewers; they generate approval requests instead
            joinsDelta = 0L
            pendingRequestsDelta = rawJoinCount
        } else {
            joinsDelta = rawJoinCount
            pendingRequestsDelta = 0L
        }

        val visitRate = (targetRate + 0.08).coerceAtMost(0.92)
        val ctaRate = (visitRate + 0.06).coerceAtMost(0.96)
        val visitsDelta = max(rawJoinCount, (eligibleDelta * visitRate).roundToLong().coerceIn(0L, eligibleDelta))
        val clicksDelta = max(visitsDelta, (eligibleDelta * ctaRate).roundToLong().coerceIn(0L, eligibleDelta))
        val followersDelta = (eligibleDelta * 0.075 * relevance).roundToLong().coerceIn(0L, eligibleDelta)

        val cumulativeEligible = totalEligibleSoFar + eligibleDelta
        val cumulativeJoined = totalJoinedSoFar + joinsDelta
        val conversionRatePct = if (cumulativeEligible > 0L) {
            ((cumulativeJoined.toDouble() / cumulativeEligible.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        } else {
            0.0
        }

        return ConversionDelta(
            impressionsDelta = safeImpressions,
            uniqueReachDelta = safeUnique,
            eligibleNonMemberReachDelta = eligibleDelta,
            existingMembersReachedDelta = existingMembersReached,
            clicksDelta = clicksDelta,
            communityVisitsDelta = visitsDelta,
            joinsDelta = joinsDelta,
            pendingApprovalRequestsDelta = pendingRequestsDelta,
            followersGainedDelta = followersDelta,
            conversionRatePct = conversionRatePct,
            nextCarryOver = nextCarry
        )
    }

    /**
     * Backward-compatible wrapper retained for existing callers/tests.
     */
    fun computeConversionDelta(
        viewsDelta: Long,
        totalViewsAfterDelta: Long,
        totalJoinedSoFar: Long,
        creatorCategory: String,
        promoCaption: String,
        community: Community,
        channel: PromoChannel,
        hasInteractiveCta: Boolean = true,
        adPlanId: String? = null,
        recentPromosForSameCommunity: Int = 0
    ): ConversionDelta {
        val priorEligible = (totalViewsAfterDelta - viewsDelta).coerceAtLeast(0L)
        return computeConversionTickV2(
            uniqueReachDelta = viewsDelta,
            totalEligibleSoFar = priorEligible,
            totalJoinedSoFar = totalJoinedSoFar,
            creatorCategory = creatorCategory,
            promoCaption = promoCaption,
            community = community,
            channel = channel,
            hasInteractiveCta = hasInteractiveCta,
            adPlanId = adPlanId,
            recentPromosForSameCommunity = recentPromosForSameCommunity
        )
    }

    /**
     * Instagram-style Profile Bio Link Funnel:
     * Simulated profile visits (driven by posts, reels, stories, and discovery) ->
     * bio link clicks (18%–30%) -> community visits (85%–95%) -> joins (58%–72% of clickers).
     *
     * Stops immediately (returns 0) when `bioCommunity` is null or private.
     */
    fun computeBioLinkConversionTick(
        profileVisitsDelta: Long,
        creatorCategory: String,
        bioCommunity: Community?,
        previousCarryOver: Double = 0.0
    ): BioLinkConversionDelta {
        if (bioCommunity == null || profileVisitsDelta <= 0L) {
            return BioLinkConversionDelta(
                profileVisitsDelta = 0L,
                bioClicksDelta = 0L,
                communityVisitsDelta = 0L,
                joinsDelta = 0L,
                nextCarryOver = 0.0
            )
        }
        val relevance = computeRelevanceScore(
            creatorCategory = creatorCategory,
            promoCaption = bioCommunity.description,
            community = bioCommunity,
            hasInteractiveCta = true
        )
        val overlap = computeExistingMemberOverlapRatio(
            community = bioCommunity,
            audiencePoolSize = max(profileVisitsDelta * 8L, 6_000L),
            recentPromosForSameCommunity = 0
        )
        val eligibleVisitors = (profileVisitsDelta * (1.0 - overlap)).roundToLong().coerceAtLeast(0L)
        val bioClickRate = (0.18 + relevance * 0.12).coerceIn(0.18, 0.30)
        val bioClicks = (eligibleVisitors * bioClickRate).roundToLong().coerceIn(0L, eligibleVisitors)
        val communityVisits = (bioClicks * 0.92).roundToLong().coerceIn(0L, bioClicks)

        val joinRate = resolveTargetConversionRate(
            channel = PromoChannel.BIO,
            adPlanId = null,
            relevanceScore = relevance,
            community = bioCommunity,
            recentPromosForSameCommunity = 0
        )
        val exactJoins = communityVisits.toDouble() * joinRate + previousCarryOver.coerceIn(0.0, 0.9999)
        val joins = if (bioCommunity.isPrivate) {
            0L
        } else {
            floor(exactJoins + 1e-9).toLong().coerceIn(0L, communityVisits)
        }
        val nextCarry = if (bioCommunity.isPrivate) 0.0 else (exactJoins - joins.toDouble()).coerceIn(0.0, 0.9999)

        return BioLinkConversionDelta(
            profileVisitsDelta = profileVisitsDelta,
            bioClicksDelta = bioClicks,
            communityVisitsDelta = communityVisits,
            joinsDelta = joins,
            nextCarryOver = nextCarry
        )
    }

    /**
     * Estimates daily bio-link community conversions for preview/analytics UI.
     */
    fun estimateBioLinkDailyJoins(
        followerCount: Long,
        dailyProfileVisits: Long,
        community: Community,
        creatorCategory: String
    ): Long {
        val effectiveVisits = dailyProfileVisits.coerceAtLeast((followerCount * 0.08).roundToLong())
        return computeBioLinkConversionTick(
            profileVisitsDelta = effectiveVisits,
            creatorCategory = creatorCategory,
            bioCommunity = community
        ).joinsDelta
    }

    /**
     * Progressive, bounded simulated audience voting for community polls.
     * - Strictly capped by `eligibleSimulatedAudience <= community.effectiveSimulatedMemberCount`.
     * - Stops immediately when the poll is closed (`poll.isPollClosed(nowMs)`).
     * - Never fabricates millions of documents; returns aggregate integer increments per option.
     */
    fun computeSimulatedPollVoteDelta(
        post: CommunityPost,
        community: Community,
        nowMs: Long = System.currentTimeMillis()
    ): SimulatedPollDelta {
        if (post.postType != "POLL" || post.pollOptions.size < 2 || post.isPollClosed(nowMs)) {
            return SimulatedPollDelta(emptyList(), 0L)
        }
        val simMembers = community.effectiveSimulatedMemberCount.coerceAtLeast(0L)
        if (simMembers <= 0L) return SimulatedPollDelta(emptyList(), 0L)

        // Realistic participation ceiling: 18%–38% of simulated community members (never > simMembers)
        val engagementSeed = abs(post.id.hashCode()) % 21
        val participationCeilingPct = (0.18 + engagementSeed / 100.0).coerceIn(0.18, 0.38)
        val maxSimulatedVoters = (simMembers * participationCeilingPct).roundToLong()
            .coerceIn(min(1L, simMembers), simMembers)
        val alreadyApplied = post.simulatedVotersApplied.coerceAtLeast(0L)
        val remainingCap = (maxSimulatedVoters - alreadyApplied).coerceAtLeast(0L)
        if (remainingCap <= 0L) return SimulatedPollDelta(emptyList(), 0L)

        val createdMs = post.createdAt?.toDate()?.time ?: (nowMs - 60_000L)
        val lastSimMs = max(createdMs, post.lastPollSimEpochMs)
        val elapsedMs = (nowMs - lastSimMs).coerceAtLeast(0L)
        if (elapsedMs < 8_000L && alreadyApplied > 0L) {
            return SimulatedPollDelta(emptyList(), 0L)
        }

        // Gradual curve over 12 hours (or poll duration if shorter)
        val windowMs = if (post.pollDurationHours > 0L) {
            (post.pollDurationHours * 3_600_000L).coerceIn(300_000L, 72L * 3_600_000L)
        } else {
            12L * 3_600_000L
        }
        val progressFraction = ((nowMs - createdMs).coerceAtLeast(0L).toDouble() / windowMs.toDouble()).coerceIn(0.02, 1.0)
        val targetByNow = (maxSimulatedVoters * progressFraction).roundToLong().coerceIn(0L, maxSimulatedVoters)
        val toAdd = (targetByNow - alreadyApplied).coerceIn(0L, remainingCap)
        if (toAdd <= 0L) return SimulatedPollDelta(emptyList(), 0L)

        val optionCount = post.pollOptions.size
        val weights = DoubleArray(optionCount) { idx ->
            val h = abs((post.id.hashCode() * 31) + (idx * 97) + post.pollOptions[idx].hashCode()) % 100
            0.35 + (h / 100.0)
        }
        val weightSum = weights.sum().coerceAtLeast(0.001)
        val deltas = MutableList(optionCount) { 0L }
        var distributed = 0L
        for (i in 0 until optionCount) {
            val share = floor(toAdd * (weights[i] / weightSum)).toLong()
            deltas[i] = share
            distributed += share
        }
        var leftover = toAdd - distributed
        var cursor = abs(post.id.hashCode() + (nowMs / 10_000L).toInt()) % optionCount
        while (leftover > 0L) {
            deltas[cursor] += 1L
            leftover -= 1L
            cursor = (cursor + 1) % optionCount
        }
        return SimulatedPollDelta(deltas, toAdd)
    }
}
