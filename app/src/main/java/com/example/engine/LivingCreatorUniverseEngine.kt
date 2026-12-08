package com.example.engine

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * FameGram 7.0 — Living Creator Universe Engine (Phase 4):
 *
 * 1. Audience Intelligence & Dynamic Viral Algorithm 4.0 (6 lifecycle curves, configurable quality score)
 * 2. Intelligent Simulated Creator Personalities (8 archetypes, bounded active population, clearly Simulated)
 * 3. Global Trending Engine 4.0 (Emerging -> Growing -> Trending -> Peak -> Declining -> Expired lifecycle)
 * 4. FameGram World Events (10 rotating timestamped world events affecting discovery, live, brands & community)
 *
 * Performance & Reliability Guarantees:
 * - Pure deterministic O(1) / bounded O(N <= 24) computation with zero continuous external AI API calls.
 * - Never guarantees viral success for every post (balanced stochastic variance + audience mood/fatigue).
 */
object LivingCreatorUniverseEngine {

    const val MAX_ACTIVE_SIMULATED_CREATORS = 16
    const val ONE_HOUR_MS = 3_600_000L
    const val ONE_DAY_MS = 86_400_000L

    // --- 1. DYNAMIC VIRAL ALGORITHM & CONTENT STUDIO 4.0 QUALITY ASSESSMENT ---

    enum class ViralLifecycleCurve(val id: String, val label: String) {
        INSTANT_SPIKE("INSTANT_SPIKE", "Instant Viral Spike"),
        STEADY_ORGANIC("STEADY_ORGANIC", "Steady Organic Growth"),
        SLOW_BURN("SLOW_BURN", "Slow-Burn Sleeper"),
        DELAYED_DISCOVERY("DELAYED_DISCOVERY", "Delayed Discovery Wave"),
        VIRAL_WAVE("VIRAL_WAVE", "Multi-Wave Viral Surge"),
        NICHE_HIT("NICHE_HIT", "Strong Niche Favorite")
    }

    enum class CreationMode(val id: String, val label: String) {
        QUICK("QUICK", "Quick Studio"),
        ADVANCED("ADVANCED", "Advanced Studio")
    }

    enum class PromotionStrategy(val id: String, val label: String, val boostFactor: Double) {
        ORGANIC_ONLY("ORGANIC_ONLY", "Pure Organic", 1.0),
        TREND_RIDE("TREND_RIDE", "Ride Active Trend", 1.16),
        COMMUNITY_FIRST("COMMUNITY_FIRST", "Community Premiere", 1.14),
        CROSS_COLLAB("CROSS_COLLAB", "Cross-Creator Push", 1.22),
        LIVE_TEASER("LIVE_TEASER", "Live Teaser Funnel", 1.18)
    }

    data class ContentProductionSpec(
        val niche: String,
        val topic: String,
        val hookStyle: String = "Curiosity Hook",
        val visualStyle: String = "Cinematic",
        val editingQuality: Int = 72, // 0..100
        val publishHour: Int = 19,    // 0..23
        val targetAudience: String = "General Fans",
        val collaboratorCompatibility: Int = 0, // 0..100
        val promotionStrategy: PromotionStrategy = PromotionStrategy.ORGANIC_ONLY,
        val matchingTrendStage: TrendStage? = null,
        val equipmentBonusPct: Int = 0, // from Creator HQ equipment
        val staffBonusPct: Int = 0,     // from Creator Agency staff
        val recentPostFrequencyToday: Int = 0, // fatigue penalty if spamming
        val activeWorldEvents: List<WorldEvent> = emptyList(),
        val seed: Long = 0L
    )

    data class ContentQualityAssessment(
        val qualityScore: Int, // 0..100
        val viralTierLabel: String,
        val lifecycleCurve: ViralLifecycleCurve,
        val estimatedReachMultiplier: Double,
        val audienceFatiguePenalty: Double,
        val recommendations: List<String>
    )

    fun assessContentProduction(spec: ContentProductionSpec): ContentQualityAssessment {
        val editingPart = (spec.editingQuality.coerceIn(10, 100) * 0.42)
        val hookBonus = when (spec.hookStyle.lowercase()) {
            "curiosity hook", "storytime opener", "challenge reveal" -> 12.0
            "tutorial breakdown", "behind the scenes" -> 10.0
            else -> 7.0
        }
        val topicBonus = if (spec.topic.trim().length >= 8) 10.0 else 4.0
        val timingBonus = when (spec.publishHour.coerceIn(0, 23)) {
            in 18..22 -> 10.0
            in 12..17 -> 7.5
            in 8..11 -> 6.0
            else -> 3.5
        }
        val trendBonus = when (spec.matchingTrendStage) {
            TrendStage.EMERGING -> 14.0
            TrendStage.GROWING -> 11.0
            TrendStage.TRENDING -> 8.0
            TrendStage.PEAK -> 5.0
            TrendStage.DECLINING -> -2.0
            TrendStage.EXPIRED -> -5.0
            null -> 0.0
        }
        val collabBonus = (spec.collaboratorCompatibility.coerceIn(0, 100) * 0.09)
        val empireBonus = (spec.equipmentBonusPct.coerceIn(0, 35) * 0.35) +
            (spec.staffBonusPct.coerceIn(0, 35) * 0.30)

        // Audience fatigue if spamming > 5 posts/day or during Audience Fatigue world event
        val spamPenalty = if (spec.recentPostFrequencyToday > 5) {
            ((spec.recentPostFrequencyToday - 5) * 0.07).coerceAtMost(0.35)
        } else {
            0.0
        }
        val eventDiscoveryMult = spec.activeWorldEvents.fold(1.0) { acc, ev -> acc * ev.discoveryMultiplier }
        val fatigueFromEvent = if (spec.activeWorldEvents.any { it.type == WorldEventType.AUDIENCE_FATIGUE }) 0.14 else 0.0
        val totalFatigue = (spamPenalty + fatigueFromEvent).coerceIn(0.0, 0.45)

        val rawScore = (editingPart + hookBonus + topicBonus + timingBonus + trendBonus + collabBonus + empireBonus) *
            (1.0 - totalFatigue * 0.6)
        val finalScore = rawScore.roundToInt().coerceIn(15, 99)

        val rng = Random(if (spec.seed != 0L) spec.seed else (spec.topic.hashCode().toLong() * 31L + finalScore))
        val variance = rng.nextDouble(0.72, 1.32)
        val reachMult = ((0.55 + (finalScore / 100.0) * 1.15) * spec.promotionStrategy.boostFactor * eventDiscoveryMult * (1.0 - totalFatigue) * variance)
            .coerceIn(0.35, 2.85)

        val curve = when {
            finalScore >= 85 && spec.matchingTrendStage == TrendStage.EMERGING && variance >= 1.12 -> ViralLifecycleCurve.VIRAL_WAVE
            finalScore >= 78 && variance >= 1.15 -> ViralLifecycleCurve.INSTANT_SPIKE
            spec.matchingTrendStage == TrendStage.GROWING -> ViralLifecycleCurve.DELAYED_DISCOVERY
            spec.visualStyle.equals("Documentary", ignoreCase = true) || spec.hookStyle.contains("Tutorial", ignoreCase = true) -> ViralLifecycleCurve.SLOW_BURN
            spec.targetAudience.contains("Community", ignoreCase = true) || spec.targetAudience.contains("Niche", ignoreCase = true) -> ViralLifecycleCurve.NICHE_HIT
            else -> ViralLifecycleCurve.STEADY_ORGANIC
        }

        val label = when {
            finalScore >= 86 -> "Breakout Potential"
            finalScore >= 72 -> "Strong Performer"
            finalScore >= 55 -> "Solid Organic"
            else -> "Experimental Draft"
        }

        val tips = buildList {
            if (spec.matchingTrendStage == null) add("Pair with an Emerging or Growing trend for extra discovery.")
            if (spec.matchingTrendStage == TrendStage.EXPIRED || spec.matchingTrendStage == TrendStage.DECLINING) {
                add("Selected trend is cooling down; switch to an Emerging topic.")
            }
            if (spec.editingQuality < 65) add("Upgrade HQ editing gear or polish pacing to boost retention.")
            if (spec.publishHour !in 12..22) add("Peak audience hours (18:00–22:00) improve early velocity.")
            if (spamPenalty > 0.0) add("High daily posting frequency detected — spacing posts avoids audience fatigue.")
            if (isEmpty()) add("Strong setup! Audience mood and lifecycle variance still keep every launch exciting.")
        }

        return ContentQualityAssessment(
            qualityScore = finalScore,
            viralTierLabel = label,
            lifecycleCurve = curve,
            estimatedReachMultiplier = reachMult,
            audienceFatiguePenalty = totalFatigue,
            recommendations = tips
        )
    }

    /**
     * Evaluates normalized progress [0.0..1.0] at [ageMinutes] for any [ViralLifecycleCurve].
     */
    fun viralCurveFraction(ageMinutes: Double, curve: ViralLifecycleCurve): Double {
        if (ageMinutes <= 0.0) return 0.0
        val base = (1.0 - exp(-ageMinutes / 480.0)).coerceIn(0.0, 1.0)
        return when (curve) {
            ViralLifecycleCurve.INSTANT_SPIKE -> (1.0 - exp(-ageMinutes / 110.0)).coerceIn(0.0, 1.0)
            ViralLifecycleCurve.STEADY_ORGANIC -> base
            ViralLifecycleCurve.SLOW_BURN -> (1.0 - exp(-ageMinutes / 1_440.0)).coerceIn(0.0, 1.0)
            ViralLifecycleCurve.DELAYED_DISCOVERY -> {
                if (ageMinutes < 180.0) (ageMinutes / 180.0) * 0.14
                else (0.14 + 0.86 * (1.0 - exp(-(ageMinutes - 180.0) / 420.0))).coerceIn(0.0, 1.0)
            }
            ViralLifecycleCurve.VIRAL_WAVE -> {
                val wave1 = 0.55 * (1.0 - exp(-ageMinutes / 150.0))
                val wave2 = if (ageMinutes > 360.0) 0.45 * (1.0 - exp(-(ageMinutes - 360.0) / 360.0)) else 0.0
                (wave1 + wave2).coerceIn(0.0, 1.0)
            }
            ViralLifecycleCurve.NICHE_HIT -> (1.0 - exp(-ageMinutes / 320.0)).coerceIn(0.0, 1.0)
        }
    }

    // --- 2. INTELLIGENT SIMULATED CREATOR PERSONALITIES (BOUNDED POPULATION) ---

    enum class CreatorPersonalityArchetype(
        val id: String,
        val label: String,
        val collabOpenness: Int,
        val rivalryIntensity: Int
    ) {
        FRIENDLY_COLLABORATOR("FRIENDLY_COLLABORATOR", "Friendly Collaborator", 92, 18),
        COMPETITIVE_CREATOR("COMPETITIVE_CREATOR", "Competitive Creator", 48, 86),
        GAMING_ENTERTAINER("GAMING_ENTERTAINER", "Gaming Entertainer", 76, 54),
        LUXURY_INFLUENCER("LUXURY_INFLUENCER", "Luxury Influencer", 58, 64),
        TREND_SPECIALIST("TREND_SPECIALIST", "Trend Specialist", 80, 46),
        PROFESSIONAL_EDUCATOR("PROFESSIONAL_EDUCATOR", "Professional Educator", 70, 22),
        COMMUNITY_FOCUSED("COMMUNITY_FOCUSED", "Community-Focused", 88, 28),
        AMBITIOUS_ENTREPRENEUR("AMBITIOUS_ENTREPRENEUR", "Ambitious Entrepreneur", 66, 72)
    }

    data class SimulatedCreatorProfile(
        val id: String,
        val displayName: String,
        val handle: String,
        val niche: String,
        val archetype: CreatorPersonalityArchetype,
        val followerCount: Long,
        val weeklyMomentumScore: Int,
        val recentActivityHeadline: String,
        val isSimulated: Boolean = true
    )

    private val SIMULATED_CREATOR_ROSTER: List<SimulatedCreatorProfile> = listOf(
        SimulatedCreatorProfile("sim_cr_01", "Kai Blaze", "kaiblaze.gg", "Gaming", CreatorPersonalityArchetype.GAMING_ENTERTAINER, 4_850_000L, 91, "Hosted a 4-guest ranked showdown"),
        SimulatedCreatorProfile("sim_cr_02", "Maya Sol", "mayasol.creates", "Lifestyle", CreatorPersonalityArchetype.FRIENDLY_COLLABORATOR, 2_120_000L, 84, "Open for weekend duet collabs"),
        SimulatedCreatorProfile("sim_cr_03", "Dante Lux", "dantelux.co", "Fashion", CreatorPersonalityArchetype.LUXURY_INFLUENCER, 6_400_000L, 88, "Dropped a capsule brand showcase"),
        SimulatedCreatorProfile("sim_cr_04", "Nova Tech", "novatech.lab", "Tech", CreatorPersonalityArchetype.PROFESSIONAL_EDUCATOR, 1_950_000L, 79, "Published a studio lighting breakdown"),
        SimulatedCreatorProfile("sim_cr_05", "Riku Pulse", "rikupulse", "Music", CreatorPersonalityArchetype.TREND_SPECIALIST, 3_320_000L, 94, "Spotted an emerging remix sound early"),
        SimulatedCreatorProfile("sim_cr_06", "Zara Reign", "zarareign", "Entertainment", CreatorPersonalityArchetype.COMPETITIVE_CREATOR, 8_200_000L, 96, "Leading the Global Creator Awards race"),
        SimulatedCreatorProfile("sim_cr_07", "Toby Hearth", "tobyhearth", "Community", CreatorPersonalityArchetype.COMMUNITY_FOCUSED, 980_000L, 82, "Ran a 24h community Q&A marathon"),
        SimulatedCreatorProfile("sim_cr_08", "Elena Venture", "elenaventure", "Business", CreatorPersonalityArchetype.AMBITIOUS_ENTREPRENEUR, 5_100_000L, 89, "Expanded her virtual media agency"),
        SimulatedCreatorProfile("sim_cr_09", "Sora Beats", "sorabeats", "Music", CreatorPersonalityArchetype.FRIENDLY_COLLABORATOR, 1_420_000L, 77, "Shared free hook templates with peers"),
        SimulatedCreatorProfile("sim_cr_10", "Vex Titan", "vextitan.tv", "Gaming", CreatorPersonalityArchetype.COMPETITIVE_CREATOR, 7_150_000L, 93, "Challenged top gaming hubs to a War"),
        SimulatedCreatorProfile("sim_cr_11", "Priya Frames", "priyaframes", "Photography", CreatorPersonalityArchetype.PROFESSIONAL_EDUCATOR, 890_000L, 74, "Reviewed camera setups for new creators"),
        SimulatedCreatorProfile("sim_cr_12", "Leo Drift", "leodrift", "Travel", CreatorPersonalityArchetype.TREND_SPECIALIST, 2_760_000L, 85, "Filmed a sunrise slow-burn travel reel"),
        SimulatedCreatorProfile("sim_cr_13", "Chloe Spark", "chloespark", "Comedy", CreatorPersonalityArchetype.COMMUNITY_FOCUSED, 3_880_000L, 87, "Reacted live to top fan polls"),
        SimulatedCreatorProfile("sim_cr_14", "Marcus Forge", "marcusforge", "Fitness", CreatorPersonalityArchetype.AMBITIOUS_ENTREPRENEUR, 4_250_000L, 83, "Launched a virtual coaching line"),
        SimulatedCreatorProfile("sim_cr_15", "Amina Glow", "aminaglow", "Beauty", CreatorPersonalityArchetype.LUXURY_INFLUENCER, 5_640_000L, 90, "Partnered with Lumina Studio (Simulated)"),
        SimulatedCreatorProfile("sim_cr_16", "Devon Pixel", "devonpixel", "Gaming", CreatorPersonalityArchetype.GAMING_ENTERTAINER, 1_610_000L, 80, "Streaming a retro speedrun live")
    )

    fun getActiveSimulatedCreators(
        limit: Int = MAX_ACTIVE_SIMULATED_CREATORS,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<SimulatedCreatorProfile> {
        val bounded = limit.coerceIn(1, MAX_ACTIVE_SIMULATED_CREATORS)
        val daySeed = nowEpochMs / ONE_DAY_MS
        return SIMULATED_CREATOR_ROSTER.take(bounded).map { creator ->
            val drift = (((creator.id.hashCode().toLong() xor daySeed) % 9L) - 4L).toInt()
            creator.copy(
                weeklyMomentumScore = (creator.weeklyMomentumScore + drift).coerceIn(45, 99),
                isSimulated = true
            )
        }
    }

    // --- 3. GLOBAL TRENDING ENGINE 4.0 ---

    enum class TrendStage(val id: String, val label: String, val discoveryBoost: Double) {
        EMERGING("EMERGING", "Emerging", 1.32),
        GROWING("GROWING", "Growing", 1.24),
        TRENDING("TRENDING", "Trending", 1.16),
        PEAK("PEAK", "Peak", 1.08),
        DECLINING("DECLINING", "Declining", 0.94),
        EXPIRED("EXPIRED", "Expired", 0.85)
    }

    data class GlobalTrendItem(
        val id: String,
        val hashtag: String,
        val title: String,
        val niche: String,
        val stage: TrendStage,
        val momentumScore: Int, // 0..100
        val discoveryBoost: Double,
        val startedAtEpochMs: Long,
        val expiresAtEpochMs: Long,
        val simulatedPostVolume: Long
    )

    data class TrendHistoryEntry(
        val trendId: String,
        val hashtag: String,
        val peakStage: TrendStage,
        val recordedAtEpochMs: Long
    )

    private data class TrendBlueprint(
        val id: String,
        val hashtag: String,
        val title: String,
        val niche: String,
        val offsetHours: Long,
        val lifespanHours: Long
    )

    private val TREND_BLUEPRINTS = listOf(
        TrendBlueprint("tr_night_setup", "#CreatorDeskGlow", "Creator Desk Glow-Up", "Tech", 0L, 48L),
        TrendBlueprint("tr_speedrun", "#ZeroHitRun", "Zero-Hit Boss Challenge", "Gaming", 8L, 42L),
        TrendBlueprint("tr_hook60", "#3SecondHook", "3-Second Story Hook", "Education", 14L, 54L),
        TrendBlueprint("tr_unplugged", "#StudioUnplugged", "Acoustic Live Sessions", "Music", 22L, 48L),
        TrendBlueprint("tr_capsule", "#MinimalCapsule", "Minimalist Streetwear Drop", "Fashion", 30L, 44L),
        TrendBlueprint("tr_behind", "#DayInTheHQ", "Behind The Creator HQ", "Business", 38L, 60L),
        TrendBlueprint("tr_squadlive", "#4GuestShowdown", "4-Guest Live Debate", "Entertainment", 46L, 40L),
        TrendBlueprint("tr_microvlog", "#CitySunsetReel", "60-Second Sunset Reel", "Travel", 54L, 48L)
    )

    /**
     * Deterministically computes the lifecycle stage (Emerging -> Growing -> Trending -> Peak ->
     * Declining -> Expired) of global trends from game time so trends genuinely evolve over time.
     */
    fun evaluateGlobalTrends(
        nowEpochMs: Long = System.currentTimeMillis(),
        activeWorldEvents: List<WorldEvent> = getActiveWorldEvents(nowEpochMs)
    ): List<GlobalTrendItem> {
        val cycleHours = 72L
        val currentHour = (nowEpochMs / ONE_HOUR_MS).coerceAtLeast(0L)
        val cycleIndex = currentHour / cycleHours
        val cycleStartMs = cycleIndex * cycleHours * ONE_HOUR_MS
        val eventBoost = activeWorldEvents.fold(1.0) { acc, e -> acc * e.discoveryMultiplier }

        return TREND_BLUEPRINTS.map { bp ->
            val startMs = cycleStartMs + bp.offsetHours * ONE_HOUR_MS
            val endMs = startMs + bp.lifespanHours * ONE_HOUR_MS
            val progress = when {
                nowEpochMs < startMs -> -1.0
                nowEpochMs >= endMs -> 1.1
                else -> (nowEpochMs - startMs).toDouble() / (bp.lifespanHours * ONE_HOUR_MS).toDouble()
            }
            val stage = when {
                progress < 0.0 -> TrendStage.EMERGING
                progress < 0.18 -> TrendStage.EMERGING
                progress < 0.38 -> TrendStage.GROWING
                progress < 0.62 -> TrendStage.TRENDING
                progress < 0.80 -> TrendStage.PEAK
                progress < 1.0 -> TrendStage.DECLINING
                else -> TrendStage.EXPIRED
            }
            val momentum = when (stage) {
                TrendStage.EMERGING -> 42
                TrendStage.GROWING -> 68
                TrendStage.TRENDING -> 88
                TrendStage.PEAK -> 96
                TrendStage.DECLINING -> 48
                TrendStage.EXPIRED -> 14
            }
            val volume = (momentum * 1_850L * eventBoost).toLong().coerceAtLeast(500L)
            GlobalTrendItem(
                id = "${bp.id}_c$cycleIndex",
                hashtag = bp.hashtag,
                title = bp.title,
                niche = bp.niche,
                stage = stage,
                momentumScore = momentum,
                discoveryBoost = (stage.discoveryBoost * eventBoost).coerceIn(0.80, 1.65),
                startedAtEpochMs = startMs,
                expiresAtEpochMs = endMs,
                simulatedPostVolume = volume
            )
        }.sortedByDescending { it.momentumScore }
    }

    fun recordTrendHistorySnapshot(
        existingHistory: List<TrendHistoryEntry>,
        trends: List<GlobalTrendItem>,
        nowEpochMs: Long = System.currentTimeMillis(),
        maxHistorySize: Int = 40
    ): List<TrendHistoryEntry> {
        val byId = existingHistory.associateBy { it.trendId }.toMutableMap()
        trends.filter { it.stage == TrendStage.PEAK || it.stage == TrendStage.EXPIRED }.forEach { t ->
            byId[t.id] = TrendHistoryEntry(
                trendId = t.id,
                hashtag = t.hashtag,
                peakStage = t.stage,
                recordedAtEpochMs = nowEpochMs
            )
        }
        return byId.values.sortedByDescending { it.recordedAtEpochMs }.take(maxHistorySize)
    }

    // --- 4. FAMEGRAM WORLD EVENTS ---

    enum class WorldEventType(
        val id: String,
        val title: String,
        val summary: String,
        val discoveryMultiplier: Double,
        val sponsorshipMultiplier: Double,
        val liveAudienceMultiplier: Double,
        val communityXpMultiplier: Double
    ) {
        VIRAL_WEEKEND("VIRAL_WEEKEND", "Viral Weekend", "Organic discovery surges across posts, reels, and emerging hashtags.", 1.24, 1.05, 1.15, 1.10),
        ALGORITHM_UPDATE("ALGORITHM_UPDATE", "Algorithm Update", "High-retention hooks and originality outweigh raw posting volume.", 1.12, 1.00, 1.05, 1.05),
        CREATOR_AWARDS_SEASON("CREATOR_AWARDS_SEASON", "Global Creator Awards Season", "Nominations are live! Consistent engagement boosts award standing.", 1.10, 1.15, 1.12, 1.15),
        BRAND_FESTIVAL("BRAND_FESTIVAL", "Brand Sponsorship Festival", "Fictional marketplace sponsors offer elevated virtual campaign budgets.", 1.04, 1.35, 1.05, 1.05),
        COMMUNITY_CHAMPIONSHIP("COMMUNITY_CHAMPIONSHIP", "Community Championship", "Community Wars and polls grant bonus XP and league momentum.", 1.08, 1.05, 1.10, 1.40),
        GAMING_FESTIVAL("GAMING_FESTIVAL", "Gaming Arena Festival", "Gaming streams, multi-guest lobbies, and highlight reels trend globally.", 1.15, 1.12, 1.25, 1.15),
        LIVE_STREAMING_FESTIVAL("LIVE_STREAMING_FESTIVAL", "Live Streaming Festival", "Live discovery boosts multi-guest shows and creator raids.", 1.08, 1.10, 1.32, 1.12),
        COLLABORATION_WEEK("COLLABORATION_WEEK", "Collaboration Week", "Joint creator drops unlock stronger audience crossover compatibility.", 1.18, 1.15, 1.18, 1.15),
        GLOBAL_CREATOR_SUMMIT("GLOBAL_CREATOR_SUMMIT", "Global Creator Summit", "Agency productivity and reputation gains receive a summit spotlight.", 1.12, 1.20, 1.12, 1.20),
        AUDIENCE_FATIGUE("AUDIENCE_FATIGUE", "Audience Fatigue Wave", "Viewers are selective — focus on quality, community, and fresh niches.", 0.88, 0.95, 0.92, 1.05)
    }

    data class WorldEvent(
        val id: String,
        val type: WorldEventType,
        val title: String,
        val summary: String,
        val startEpochMs: Long,
        val endEpochMs: Long,
        val discoveryMultiplier: Double,
        val sponsorshipMultiplier: Double,
        val liveAudienceMultiplier: Double,
        val communityXpMultiplier: Double,
        val isActive: Boolean
    )

    /**
     * Returns the authoritative active World Events for [nowEpochMs] (rotating 48-hour windows
     * so the creator universe always feels alive without requiring continuous server writes).
     */
    fun getActiveWorldEvents(nowEpochMs: Long = System.currentTimeMillis()): List<WorldEvent> {
        val windowMs = 48L * ONE_HOUR_MS
        val slot = (nowEpochMs / windowMs).coerceAtLeast(0L)
        val startMs = slot * windowMs
        val endMs = startMs + windowMs
        val allTypes = WorldEventType.entries
        val primaryIdx = abs((slot % allTypes.size).toInt())
        val secondaryIdx = abs(((slot + 3L) % allTypes.size).toInt())

        val selected = listOf(allTypes[primaryIdx], allTypes[secondaryIdx]).distinct()
        return selected.map { type ->
            WorldEvent(
                id = "we_${type.id}_$slot",
                type = type,
                title = type.title,
                summary = type.summary,
                startEpochMs = startMs,
                endEpochMs = endMs,
                discoveryMultiplier = type.discoveryMultiplier,
                sponsorshipMultiplier = type.sponsorshipMultiplier,
                liveAudienceMultiplier = type.liveAudienceMultiplier,
                communityXpMultiplier = type.communityXpMultiplier,
                isActive = nowEpochMs in startMs until endMs
            )
        }
    }
}
