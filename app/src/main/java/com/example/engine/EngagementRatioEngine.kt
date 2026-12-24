package com.example.engine

import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Creator engagement calculator:
 * - Newly published Moments, Motion clips, and Flashes ALWAYS start at 0 externally
 *   and grow gradually over time toward organic targets calculated here.
 * - New creators with 0 Connections experience gentle, realistic early discovery rather
 *   than instant fake likes/views.
 */
data class PostEngagementMetrics(
    val likes: Long,
    val comments: Long,
    val shares: Long,
    val views: Long,
    val isViral: Boolean
)

data class StoryEngagementMetrics(
    val views: Long,
    val likes: Long,
    val isViral: Boolean,
    val viewerHandles: List<String>
)

data class OrganicGrowthTargets(
    val targetLikes: Long,
    val targetComments: Long,
    val targetShares: Long,
    val targetViews: Long,
    val targetFollowers: Long,
    val isViral: Boolean
)

object EngagementRatioEngine {

    private val VIEWER_POOL = listOf(
        "aarav.creates", "mira.travels", "kai.visuals", "nova.studio",
        "aria.music", "jin.street", "elena.lux", "chloe.film",
        "devon.fit", "zara.style", "mateo.lens", "mika.live",
        "noah.frames", "kira.moves", "sienna.edit", "liam.sound",
        "rohan.tech", "ananya.vlogs", "priya.daily", "kabir.drops",
        "diya.glow", "vikram.fit", "tara.art", "leo.design"
    )

    /**
     * Legacy helper now respects 0-follower creators honestly:
     * returns all zeros when [followerCount] <= 0 so new creators start genuinely at 0.
     */
    fun computePostEngagement(
        followerCount: Long,
        isViral: Boolean = false,
        isSponsored: Boolean = false,
        random: Random = Random.Default
    ): PostEngagementMetrics {
        if (followerCount <= 0L) {
            return PostEngagementMetrics(0L, 0L, 0L, 0L, isViral = false)
        }
        val viralBoost = when {
            isViral -> 1.35
            isSponsored -> 1.18
            else -> 1.0
        }

        val likeRatio = random.nextDouble(0.18, 0.34) * viralBoost
        val commentRatio = random.nextDouble(0.05, 0.12) * viralBoost
        val shareRatio = random.nextDouble(0.03, 0.08) * viralBoost
        val viewMultiplier = random.nextDouble(0.85, 1.35) * viralBoost

        val views = (followerCount * viewMultiplier).roundToLong().coerceAtLeast(1L)
        val likes = (followerCount * likeRatio).roundToLong().coerceIn(0L, views)
        val comments = (followerCount * commentRatio).roundToLong().coerceIn(0L, maxOf(1L, likes))
        val shares = (followerCount * shareRatio).roundToLong().coerceIn(0L, maxOf(1L, likes))

        return PostEngagementMetrics(
            likes = likes,
            comments = comments,
            shares = shares,
            views = views,
            isViral = isViral
        )
    }

    /**
     * Computes gradual organic targets that a freshly published 0-stat Moment or Motion
     * will slowly climb toward over live simulation ticks.
     * - 0-connection new creators get tiny real discovery (e.g., 2–9 reach, 0–3 sparks, 0–1 echoes).
     * - Over-posting in a 24h window slightly dampens organic discovery (audience fatigue).
     */
    fun computeOrganicGrowthTargets(
        followerCount: Long,
        isReel: Boolean = false,
        isViral: Boolean = false,
        isSponsored: Boolean = false,
        recentPostsCount24h: Int = 0,
        random: Random = Random.Default
    ): OrganicGrowthTargets {
        val reelBoost = if (isReel) 1.35 else 1.0
        val viralBoost = when {
            isViral -> 2.1
            isSponsored -> 1.45
            else -> 1.0
        }
        // Posting too frequently causes mild reach fatigue
        val fatigueMult = when {
            recentPostsCount24h <= 1 -> 1.0
            recentPostsCount24h == 2 -> 0.88
            recentPostsCount24h == 3 -> 0.74
            else -> 0.58
        }

        if (followerCount <= 0L) {
            val baseReach = if (isReel) random.nextLong(4L, 14L) else random.nextLong(2L, 9L)
            val reach = (baseReach * viralBoost * fatigueMult).roundToLong().coerceAtLeast(2L)
            val likes = ((reach * random.nextDouble(0.22, 0.45))).roundToLong().coerceIn(1L, reach)
            val comments = if (random.nextDouble() < (if (isViral) 0.8 else 0.45)) 1L else 0L
            val shares = if (random.nextDouble() < (if (isViral) 0.65 else 0.3)) 1L else 0L
            val folGain = if (isViral) random.nextLong(1L, 4L) else if (random.nextDouble() < 0.65) 1L else 0L
            return OrganicGrowthTargets(
                targetLikes = likes,
                targetComments = comments,
                targetShares = shares,
                targetViews = reach,
                targetFollowers = folGain,
                isViral = isViral
            )
        }

        val reach = (followerCount * random.nextDouble(0.55, 1.15) * reelBoost * viralBoost * fatigueMult)
            .roundToLong().coerceAtLeast(3L)
        val likes = (reach * random.nextDouble(0.18, 0.34)).roundToLong().coerceIn(1L, reach)
        val comments = (likes * random.nextDouble(0.14, 0.32)).roundToLong().coerceIn(0L, likes)
        val shares = (likes * random.nextDouble(0.08, 0.22)).roundToLong().coerceIn(0L, likes)
        val folGain = (reach * random.nextDouble(0.03, 0.08) * viralBoost)
            .roundToLong().coerceAtLeast(if (isViral) 3L else 1L)

        return OrganicGrowthTargets(
            targetLikes = likes,
            targetComments = comments,
            targetShares = shares,
            targetViews = reach,
            targetFollowers = folGain,
            isViral = isViral
        )
    }

    fun computeStoryEngagement(
        followerCount: Long,
        isViral: Boolean = false,
        random: Random = Random.Default
    ): StoryEngagementMetrics {
        if (followerCount <= 0L) {
            return StoryEngagementMetrics(
                views = 0L,
                likes = 0L,
                isViral = false,
                viewerHandles = emptyList()
            )
        }
        val viewRatio = if (isViral) {
            random.nextDouble(0.75, 1.05)
        } else {
            random.nextDouble(0.45, 0.72)
        }
        val views = (followerCount * viewRatio).roundToLong().coerceAtLeast(1L)
        val likeRatio = random.nextDouble(0.25, 0.45)
        val likes = (views * likeRatio).roundToLong().coerceIn(0L, views)

        val viewerCount = views.coerceIn(1L, VIEWER_POOL.size.toLong()).toInt()
        val viewers = VIEWER_POOL.shuffled(random).take(viewerCount)

        return StoryEngagementMetrics(
            views = views,
            likes = likes,
            isViral = isViral,
            viewerHandles = viewers
        )
    }

    fun pickSampleViewers(count: Int, random: Random = Random.Default): List<String> =
        VIEWER_POOL.shuffled(random).take(count.coerceIn(0, VIEWER_POOL.size))
}
