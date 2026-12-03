package com.example.engine

import com.example.model.Community
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Phase 2: Smart & Context-Aware AI Audience Decision Engine for Community Promotions.
 *
 * Evaluates niche/topic affinity, community readiness, active CTA presence,
 * channel multipliers, and audience fatigue in O(1) bounded math safe up to 1B followers.
 */
object SmartAudienceConversionEngine {

    enum class PromoChannel(val id: String, val label: String) {
        STORY("STORY", "Story"),
        POST("POST", "Feed Post"),
        REEL("REEL", "Reel"),
        AD("AD", "FameGram Ad");

        companion object {
            fun fromId(raw: String?): PromoChannel =
                entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: POST
        }
    }

    data class ConversionProjection(
        val projectedViews: Long,
        val projectedClicks: Long,
        val projectedJoins: Long,
        val affinityScore: Double,
        val readinessScore: Double,
        val fatigueFactor: Double,
        val effectiveCtr: Double,
        val effectiveJoinRate: Double
    )

    data class ConversionDelta(
        val clicksDelta: Long,
        val joinsDelta: Long,
        val conversionRatePct: Double
    )

    fun computeAffinityScore(
        creatorCategory: String,
        promoCaption: String,
        community: Community
    ): Double {
        val creatorTokens = tokenize("$creatorCategory $promoCaption")
        val communityTokens = tokenize(
            "${community.name} ${community.category} ${community.description} ${community.interestTags.joinToString(" ")}"
        )
        val overlap = creatorTokens.intersect(communityTokens).size
        val categoryExact = creatorCategory.isNotBlank() &&
            community.category.equals(creatorCategory, ignoreCase = true)
        val base = when {
            categoryExact && overlap >= 2 -> 1.55
            categoryExact || overlap >= 2 -> 1.32
            overlap == 1 -> 1.12
            else -> 0.85
        }
        return base.coerceIn(0.55, 1.65)
    }

    fun computeCommunityReadiness(community: Community): Double {
        var score = 0.60
        if (community.description.trim().length >= 20) score += 0.25
        if (community.coverMediaKey.isNotBlank()) score += 0.15
        if (community.rules.trim().length >= 15) score += 0.10
        if (community.postCount > 0L || community.pinnedAnnouncement.isNotBlank()) score += 0.20
        return score.coerceIn(0.50, 1.35)
    }

    fun computeFatigueFactor(recentPromosForSameCommunity: Int): Double {
        val safeCount = recentPromosForSameCommunity.coerceAtLeast(0)
        return (1.0 / (1.0 + 0.28 * safeCount)).coerceIn(0.25, 1.0)
    }

    fun channelMultiplier(
        channel: PromoChannel,
        hasInteractiveCta: Boolean,
        adPlanId: String = ""
    ): Double {
        val ctaFactor = if (hasInteractiveCta) 1.0 else 0.45
        val base = when (channel) {
            PromoChannel.STORY -> 1.35
            PromoChannel.POST -> 1.15
            PromoChannel.REEL -> 1.48
            PromoChannel.AD -> when (adPlanId.uppercase()) {
                "LARGE" -> 2.65
                "MEDIUM" -> 2.05
                else -> 1.65
            }
        }
        return base * ctaFactor
    }

    /**
     * Computes realistic projected reach, clicks, and member joins for a community promo.
     * Safe for 0 followers (organic discovery / paid ad seed) up to 1,000,000,000 followers.
     */
    fun projectCommunityPromo(
        followerCount: Long,
        creatorCategory: String,
        promoCaption: String,
        community: Community,
        channel: PromoChannel,
        hasInteractiveCta: Boolean = true,
        adPlanId: String = "",
        recentPromosForSameCommunity: Int = 0
    ): ConversionProjection {
        val safeFollowers = followerCount.coerceIn(0L, 1_000_000_000L)
        val affinity = computeAffinityScore(creatorCategory, promoCaption, community)
        val readiness = computeCommunityReadiness(community)
        val fatigue = computeFatigueFactor(recentPromosForSameCommunity)
        val chanMult = channelMultiplier(channel, hasInteractiveCta, adPlanId)

        // O(1) sublinear reach curve: 0 followers still gets discovery seed (especially for Reels/Ads),
        // while 1B followers scales smoothly without integer overflow.
        val organicSeed = when (channel) {
            PromoChannel.AD -> when (adPlanId.uppercase()) {
                "LARGE" -> 6_500.0
                "MEDIUM" -> 2_400.0
                else -> 750.0
            }
            PromoChannel.REEL -> 180.0
            PromoChannel.STORY -> 95.0
            PromoChannel.POST -> 110.0
        }
        val followerReach = if (safeFollowers <= 0L) {
            0.0
        } else {
            val ratio = when (channel) {
                PromoChannel.STORY -> 0.14
                PromoChannel.POST -> 0.18
                PromoChannel.REEL -> 0.28
                PromoChannel.AD -> 0.22
            }
            // Sublinear damping above 100K so 1B followers produces realistic tens-of-millions reach
            val damped = safeFollowers.toDouble().pow(0.84) * (1.0 + ln(safeFollowers.toDouble() + 10.0) * 0.05)
            damped * ratio
        }

        val projectedViews = ((organicSeed + followerReach) * chanMult * (0.75 + affinity * 0.25) * fatigue)
            .roundToLong()
            .coerceIn(25L, 250_000_000L)

        val baseCtr = when (channel) {
            PromoChannel.STORY -> if (hasInteractiveCta) 0.085 else 0.018
            PromoChannel.POST -> if (hasInteractiveCta) 0.055 else 0.015
            PromoChannel.REEL -> if (hasInteractiveCta) 0.068 else 0.016
            PromoChannel.AD -> if (hasInteractiveCta) 0.095 else 0.025
        }
        val effectiveCtr = (baseCtr * affinity * readiness * fatigue).coerceIn(0.01, 0.28)
        val effectiveJoinRate = (0.36 * affinity * readiness).coerceIn(0.12, 0.72)

        val projectedClicks = (projectedViews * effectiveCtr).roundToLong().coerceAtLeast(1L)
        val projectedJoins = (projectedClicks * effectiveJoinRate).roundToLong().coerceAtLeast(1L)

        return ConversionProjection(
            projectedViews = projectedViews,
            projectedClicks = projectedClicks,
            projectedJoins = projectedJoins,
            affinityScore = affinity,
            readinessScore = readiness,
            fatigueFactor = fatigue,
            effectiveCtr = effectiveCtr,
            effectiveJoinRate = effectiveJoinRate
        )
    }

    /**
     * Converts newly accrued views/impressions into incremental CTA clicks and new community members.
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
        adPlanId: String = "",
        recentPromosForSameCommunity: Int = 0
    ): ConversionDelta {
        if (viewsDelta <= 0L) {
            val rate = if (totalViewsAfterDelta > 0L) {
                (totalJoinedSoFar.toDouble() * 100.0) / totalViewsAfterDelta.toDouble()
            } else 0.0
            return ConversionDelta(0L, 0L, rate)
        }
        val affinity = computeAffinityScore(creatorCategory, promoCaption, community)
        val readiness = computeCommunityReadiness(community)
        val fatigue = computeFatigueFactor(recentPromosForSameCommunity)
        val baseCtr = when (channel) {
            PromoChannel.STORY -> if (hasInteractiveCta) 0.085 else 0.018
            PromoChannel.POST -> if (hasInteractiveCta) 0.055 else 0.015
            PromoChannel.REEL -> if (hasInteractiveCta) 0.068 else 0.016
            PromoChannel.AD -> if (hasInteractiveCta) 0.095 else 0.025
        }
        val effectiveCtr = (baseCtr * affinity * readiness * fatigue).coerceIn(0.01, 0.28)
        val effectiveJoinRate = (0.36 * affinity * readiness).coerceIn(0.12, 0.72)

        val clicks = (viewsDelta * effectiveCtr).roundToLong().coerceAtLeast(if (viewsDelta >= 12L) 1L else 0L)
        val joins = (clicks * effectiveJoinRate).roundToLong().coerceAtLeast(if (clicks >= 3L) 1L else 0L)
        val nextTotalJoins = totalJoinedSoFar + joins
        val rate = if (totalViewsAfterDelta > 0L) {
            (nextTotalJoins.toDouble() * 100.0) / totalViewsAfterDelta.toDouble()
        } else 0.0

        return ConversionDelta(
            clicksDelta = clicks,
            joinsDelta = joins,
            conversionRatePct = rate
        )
    }

    private fun tokenize(text: String): Set<String> =
        text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 }
            .toSet()
}
