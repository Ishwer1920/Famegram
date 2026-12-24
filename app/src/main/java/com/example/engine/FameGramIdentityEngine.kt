package com.example.engine

import kotlin.math.roundToInt

/**
 * Original FameGram Gameplay & Reputation Systems:
 * - Aura Score: Creator reputation computed from consistency, engagement, creativity, popularity & trust.
 * - Emotion Pulse: Simulated audience sentiment breakdown across 5 emotions.
 * - Viral Wave: Expanding reach wave metadata when a Moment enters viral acceleration.
 * - Influence Map: Simulated global regional audience share.
 * - Fame Events: Dynamic creator milestones, collaborations, challenges, awards & rivalries.
 */
data class AuraBreakdown(
    val totalScore: Int,
    val tierLabel: String,
    val consistency: Int,
    val engagement: Int,
    val creativity: Int,
    val popularity: Int,
    val trust: Int
)

enum class AudienceEmotion(val label: String, val colorHex: Long) {
    HAPPINESS("Happiness", 0xFFF5A623),
    INSPIRATION("Inspiration", 0xFFA78BFA),
    EXCITEMENT("Excitement", 0xFF7CCBFF),
    CURIOSITY("Curiosity", 0xFF34D399),
    DISAPPOINTMENT("Disappointment", 0xFF94A3B8)
}

data class EmotionPulseSnapshot(
    val shares: Map<AudienceEmotion, Int>,
    val dominant: AudienceEmotion,
    val summary: String
)

data class InfluenceRegion(
    val regionName: String,
    val cityHub: String,
    val sharePercent: Int,
    val trendDelta: String
)

data class FameEventItem(
    val id: String,
    val category: String,
    val title: String,
    val detail: String,
    val rewardLabel: String,
    val isActive: Boolean = true
)

object FameGramIdentityEngine {

    fun computeAuraScore(
        connections: Long,
        momentsCount: Int,
        streakDays: Int,
        momentumScore: Int,
        totalSparks: Long,
        hasVerifiedBadge: Boolean = false
    ): AuraBreakdown {
        val consistency = (streakDays * 11 + momentumScore / 2).coerceIn(18, 100)
        val expectedSparks = (connections * 0.72).toLong().coerceAtLeast(10L)
        val engagementRatio = (totalSparks.toDouble() / expectedSparks.toDouble()).coerceIn(0.25, 1.35)
        val engagement = (engagementRatio * 74.0).roundToInt().coerceIn(22, 100)
        val creativity = (34 + momentsCount * 9).coerceIn(28, 100)
        val popularity = when {
            connections >= 1_000_000L -> 100
            connections >= 100_000L -> 92
            connections >= 25_000L -> 82
            connections >= 5_000L -> 70
            connections >= 500L -> 54
            connections >= 50L -> 38
            else -> 22
        }
        val trust = (45 + (if (hasVerifiedBadge) 24 else 0) + (momentumScore / 4)).coerceIn(30, 100)
        val total = ((consistency * 0.20) + (engagement * 0.25) + (creativity * 0.20) + (popularity * 0.15) + (trust * 0.20))
            .roundToInt()
            .coerceIn(0, 100)
        val tier = when {
            total >= 90 -> "Iconic"
            total >= 78 -> "Magnetic"
            total >= 62 -> "Rising Wave"
            total >= 45 -> "Authentic"
            else -> "Emerging"
        }
        return AuraBreakdown(
            totalScore = total,
            tierLabel = tier,
            consistency = consistency,
            engagement = engagement,
            creativity = creativity,
            popularity = popularity,
            trust = trust
        )
    }

    fun computeEmotionPulse(
        momentumScore: Int,
        recentLostFollowers: Boolean = false
    ): EmotionPulseSnapshot {
        val m = momentumScore.coerceIn(0, 100)
        val disappointment = if (recentLostFollowers) 22 else ((100 - m) / 6).coerceIn(3, 18)
        val excitement = (16 + m / 5).coerceIn(10, 38)
        val inspiration = (18 + (m / 7)).coerceIn(12, 30)
        val curiosity = (14 + ((100 - m) / 9)).coerceIn(8, 22)
        val happiness = (100 - disappointment - excitement - inspiration - curiosity).coerceAtLeast(10)

        val shares = linkedMapOf(
            AudienceEmotion.HAPPINESS to happiness,
            AudienceEmotion.EXCITEMENT to excitement,
            AudienceEmotion.INSPIRATION to inspiration,
            AudienceEmotion.CURIOSITY to curiosity,
            AudienceEmotion.DISAPPOINTMENT to disappointment
        )
        val dominant = shares.maxByOrNull { it.value }?.key ?: AudienceEmotion.HAPPINESS
        val summary = when (dominant) {
            AudienceEmotion.EXCITEMENT -> "Your audience is energized by your latest drops."
            AudienceEmotion.INSPIRATION -> "Connections see your Persona as a creative benchmark."
            AudienceEmotion.CURIOSITY -> "Viewers are waiting for your next behind-the-scenes Flash."
            AudienceEmotion.DISAPPOINTMENT -> "Post a comeback Moment to restore Aura and trust."
            AudienceEmotion.HAPPINESS -> "Warm, steady resonance across your Circles and Pulse."
        }
        return EmotionPulseSnapshot(shares = shares, dominant = dominant, summary = summary)
    }

    fun computeInfluenceMap(
        homeRegion: String,
        connections: Long
    ): List<InfluenceRegion> {
        val homeLabel = homeRegion.ifBlank { "Global" }
        val baseSurge = if (connections >= 10_000L) "+18%" else "+7%"
        return listOf(
            InfluenceRegion(homeLabel, "Home Market", 38, baseSurge),
            InfluenceRegion("North America", "New York • LA", 24, "+12%"),
            InfluenceRegion("Europe", "London • Berlin", 18, "+9%"),
            InfluenceRegion("Asia-Pacific", "Tokyo • Mumbai", 14, "+15%"),
            InfluenceRegion("Latin America", "São Paulo", 6, "+5%")
        )
    }

    fun generateFameEvents(
        connections: Long,
        momentsCount: Int,
        streakDays: Int
    ): List<FameEventItem> {
        val nextMilestone = when {
            connections < 100L -> 100L
            connections < 1_000L -> 1_000L
            connections < 10_000L -> 10_000L
            connections < 100_000L -> 100_000L
            else -> connections + 50_000L
        }
        return listOf(
            FameEventItem(
                id = "evt_milestone",
                category = "MILESTONE",
                title = "Road to ${formatMilestone(nextMilestone)} Connections",
                detail = "Stay active across Moments and Flashes to unlock a Viral Wave.",
                rewardLabel = "+250 Coins & Aura boost"
            ),
            FameEventItem(
                id = "evt_wave",
                category = "CHALLENGE",
                title = "Midnight Monochrome Wave",
                detail = "Publish a high-contrast visual Moment to trend in Waves.",
                rewardLabel = "+18% Reach multiplier"
            ),
            FameEventItem(
                id = "evt_collab",
                category = "COLLAB",
                title = "Circle Creator Spotlight",
                detail = "Cross-amplify a creator inside your active Circle.",
                rewardLabel = "+40 Aura trust"
            ),
            FameEventItem(
                id = "evt_award",
                category = "AWARD",
                title = if (streakDays >= 5) "Consistency Laureate Ready" else "5-Day Streak Award",
                detail = "Current streak: $streakDays day(s) • Moments published: $momentsCount.",
                rewardLabel = "Featured Persona badge"
            ),
            FameEventItem(
                id = "evt_rivalry",
                category = "RIVALRY",
                title = "Creator Chart Showdown",
                detail = "Out-spark top rising creators in your niche this week.",
                rewardLabel = "+500 Coins bonus"
            )
        )
    }

    private fun formatMilestone(v: Long): String = when {
        v >= 1_000_000L -> "${v / 1_000_000L}M"
        v >= 1_000L -> "${v / 1_000L}K"
        else -> v.toString()
    }
}
