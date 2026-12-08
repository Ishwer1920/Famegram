package com.example.engine

import com.example.model.DirectoryPersona
import java.util.Calendar
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sqrt
import kotlin.random.Random

enum class LiveQuickReaction(
    val id: String,
    val emoji: String,
    val label: String
) {
    HEART("HEART", "❤️", "Heart"),
    FIRE("FIRE", "🔥", "Fire"),
    LAUGH("LAUGH", "😂", "Laugh"),
    CLAP("CLAP", "👏", "Clap"),
    WOW("WOW", "😮", "Wow")
}

enum class LiveGrowthPhase(val label: String) {
    STARTING("Starting (0 viewers)"),
    WARMING_UP("Notifications Delivering"),
    GROWING("Organic Discovery"),
    SURGE("Trending Surge"),
    PLATEAU("Steady Retention"),
    DIP("Natural Viewer Exits"),
    RECOVERY("Second Wave Discovery")
}

data class LiveGrowthConfig(
    val followerCount: Long,
    val reputation: Long,
    val category: String,
    val hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    val subscriptionTier: SubscriptionTier = SubscriptionTier.FREE,
    val configuredGlobalCap: Long = LiveAudienceSimulationEngine.DEFAULT_MAX_CONCURRENT_VIEWERS,
    val adminGrowthScaleFactor: Double = 1.0,
    val seed: Long = System.currentTimeMillis(),
    val linkedCommunityMembers: Long = 0L,
    val loyaltyScore: Int = 55,
    val trendBoostMultiplier: Double = 1.0
)

data class LiveSettlementMetrics(
    val durationSeconds: Long,
    val uniqueViewers: Long,
    val peakConcurrentViewers: Long,
    val avgConcurrentViewers: Long,
    val totalComments: Long,
    val totalReactions: Long,
    val newFollowersGained: Long,
    val newCommunityMembersGained: Long,
    val simulatedGiftsCount: Long,
    val simulatedGiftCoins: Long,
    val confirmedRevenueCoins: Long,
    val retentionPct: Int
)

data class LiveAudienceState(
    val elapsedSeconds: Long = 0L,
    val currentSimulatedViewers: Long = 0L,
    val peakObservedViewers: Long = 0L,
    val targetSessionCeiling: Long = 0L,
    val phase: LiveGrowthPhase = LiveGrowthPhase.STARTING,
    val phaseRemainingSeconds: Long = 8L,
    val momentum: Double = 1.0,
    val retentionFactor: Double = 0.94,
    val discoveryBoosterMultiplier: Double = 1.0,
    val effectiveCap: Long = LiveAudienceSimulationEngine.DEFAULT_MAX_CONCURRENT_VIEWERS,
    val tierLabel: String = "Rising Creator",
    val rngSeedState: Long = 1L,
    val uniqueObservedViewers: Long = 0L,
    val viralDiscoveryActive: Boolean = false
)

data class LiveAudienceSnapshot(
    val targetPeakViewers: Long,
    val currentSimulatedViewers: Long,
    val effectiveCap: Long,
    val tierLabel: String
)

/**
 * Rebuilt Realistic Non-Linear Live Audience Simulation Engine (Phases 6 & 7).
 *
 * Core guarantees:
 * 1. EVERY new live stream starts strictly at `0` concurrent viewers (`createInitialState`).
 * 2. Growth is organic, gradual, and non-linear: it can warm up slowly, surge, pause,
 *    stabilize, drop slightly as viewers exit, experience discovery spikes, and recover.
 * 3. Scales realistically with creator popularity (1K followers -> dozens; 1B followers ->
 *    ~0s: 0, ~30s: ~800, ~1m: ~2.5K, ~2m: ~5K, ~3m: ~10K, ~5m: ~22K, ~10m: ~60K, climbing
 *    further on long sessions while strictly bounded by [configuredGlobalCap] <= 100,000,000).
 * 4. Premium discovery tiers (Basic / Pro / Max) boost discovery probability & inflow curve
 *    smoothly without ever injecting fixed artificial viewer numbers.
 * 5. Aggregate counters & sampled viewer identities ONLY — never writes per-viewer documents.
 */
object LiveAudienceSimulationEngine {

    const val DEFAULT_MAX_CONCURRENT_VIEWERS = 100_000_000L
    const val MIN_CONFIGURABLE_CAP = 1_000L
    const val SLOW_CHAT_USER_COOLDOWN_MS = 8_000L
    const val NORMAL_CHAT_USER_COOLDOWN_MS = 1_200L

    /**
     * Always initializes a live stream strictly at 0 concurrent viewers.
     */
    fun createInitialState(config: LiveGrowthConfig): LiveAudienceState {
        val safeCap = config.configuredGlobalCap.coerceIn(MIN_CONFIGURABLE_CAP, DEFAULT_MAX_CONCURRENT_VIEWERS)
        val rng = Random(config.seed)
        val discoveryMult = discoveryMultiplierForTier(config.subscriptionTier)
        val effectiveReachFollowers = config.followerCount.coerceAtLeast(0L) +
            (config.linkedCommunityMembers.coerceAtLeast(0L) * 0.35).roundToLong()
        val loyaltyBoost = 0.90 + (config.loyaltyScore.coerceIn(0, 100) / 100.0) * 0.28
        val trendBoost = config.trendBoostMultiplier.coerceIn(0.85, 1.40)
        val ceiling = computePeakTargetViewers(
            followerCount = effectiveReachFollowers,
            reputation = config.reputation,
            category = config.category,
            hourOfDay = config.hourOfDay,
            configuredGlobalCap = safeCap,
            subscriptionTier = config.subscriptionTier,
            adminGrowthScaleFactor = config.adminGrowthScaleFactor * loyaltyBoost * trendBoost,
            random = rng
        )
        return LiveAudienceState(
            elapsedSeconds = 0L,
            currentSimulatedViewers = 0L,
            peakObservedViewers = 0L,
            targetSessionCeiling = ceiling,
            phase = LiveGrowthPhase.STARTING,
            phaseRemainingSeconds = rng.nextLong(6L, 14L),
            momentum = 1.0,
            retentionFactor = rng.nextDouble(0.89, 0.97),
            discoveryBoosterMultiplier = discoveryMult,
            effectiveCap = safeCap,
            tierLabel = audienceTierLabel(max(config.followerCount, effectiveReachFollowers)),
            rngSeedState = rng.nextLong()
        )
    }

    /**
     * Estimates an honest min–max simulated audience range for Pre-Live Setup based on
     * followers, optional linked community size, category, loyalty, and subscription tier.
     */
    fun estimateAudienceRange(config: LiveGrowthConfig): Pair<Long, Long> {
        val effectiveBase = config.followerCount.coerceAtLeast(0L) +
            (config.linkedCommunityMembers.coerceAtLeast(0L) * 0.35).roundToLong()
        val safeCap = config.configuredGlobalCap.coerceIn(MIN_CONFIGURABLE_CAP, DEFAULT_MAX_CONCURRENT_VIEWERS)
        if (effectiveBase <= 0L) {
            return 5L to 20L
        }
        val tierMult = discoveryMultiplierForTier(config.subscriptionTier)
        val catMult = categoryMultiplier(config.category)
        val loyaltyMult = 0.88 + (config.loyaltyScore.coerceIn(0, 100) / 100.0) * 0.25
        val baseRatio = when {
            effectiveBase < 1_000L -> 0.06
            effectiveBase < 25_000L -> 0.045
            effectiveBase < 500_000L -> 0.032
            effectiveBase < 10_000_000L -> 0.025
            else -> 0.018
        }
        val mid = (effectiveBase * baseRatio * tierMult * catMult * loyaltyMult).roundToLong().coerceIn(8L, safeCap)
        val low = (mid * 0.55).roundToLong().coerceAtLeast(4L)
        val high = (mid * 1.45).roundToLong().coerceIn(low + 5L, safeCap)
        return low to high
    }

    fun discoveryMultiplierForTier(tier: SubscriptionTier): Double = when (tier) {
        SubscriptionTier.FREE -> 1.00
        SubscriptionTier.BASIC -> 1.15
        SubscriptionTier.PRO -> 1.38
        SubscriptionTier.MAX -> 1.65
    }

    /**
     * Advances the live audience simulation by 1 second using a seeded non-linear stochastic
     * state machine. Never jumps immediately to a huge audience at t=0 or t=1.
     */
    fun advanceOneSecond(
        state: LiveAudienceState,
        config: LiveGrowthConfig
    ): LiveAudienceState {
        val rng = Random(state.rngSeedState xor ((state.elapsedSeconds + 1L) * 0x9E3779B97F4A7C15UL.toLong()))
        val nextSec = state.elapsedSeconds + 1L
        val safeCap = state.effectiveCap.coerceIn(MIN_CONFIGURABLE_CAP, DEFAULT_MAX_CONCURRENT_VIEWERS)
        val adminScale = config.adminGrowthScaleFactor.coerceIn(0.25, 3.0)
        val timeMult = timeOfDayMultiplier(config.hourOfDay)
        val catMult = categoryMultiplier(config.category)
        val engMult = 0.85 + (config.reputation.coerceIn(0L, 1_000L) / 1_000.0) * 0.40
        val discoveryMult = state.discoveryBoosterMultiplier

        // Transition audience phase naturally so counts pause, surge, dip, stabilize, and recover
        var nextPhase = state.phase
        var remaining = state.phaseRemainingSeconds - 1L
        if (nextSec <= 4L) {
            nextPhase = LiveGrowthPhase.WARMING_UP
        } else if (remaining <= 0L) {
            val roll = rng.nextDouble()
            nextPhase = when {
                nextSec < 45L -> if (roll < 0.78) LiveGrowthPhase.GROWING else LiveGrowthPhase.WARMING_UP
                roll < 0.34 -> LiveGrowthPhase.GROWING
                roll < 0.54 -> LiveGrowthPhase.SURGE
                roll < 0.72 -> LiveGrowthPhase.PLATEAU
                roll < 0.86 -> LiveGrowthPhase.DIP
                else -> LiveGrowthPhase.RECOVERY
            }
            remaining = when (nextPhase) {
                LiveGrowthPhase.WARMING_UP -> rng.nextLong(6L, 14L)
                LiveGrowthPhase.GROWING -> rng.nextLong(14L, 35L)
                LiveGrowthPhase.SURGE -> rng.nextLong(8L, 20L)
                LiveGrowthPhase.PLATEAU -> rng.nextLong(10L, 24L)
                LiveGrowthPhase.DIP -> rng.nextLong(6L, 16L)
                LiveGrowthPhase.RECOVERY -> rng.nextLong(12L, 26L)
                LiveGrowthPhase.STARTING -> 5L
            }
        }

        val effectiveFollowers = config.followerCount.coerceAtLeast(0L) +
            (config.linkedCommunityMembers.coerceAtLeast(0L) * 0.35).roundToLong()
        val desiredEnvelope = computeOrganicEnvelope(
            followerCount = effectiveFollowers,
            elapsedSeconds = nextSec,
            timeMult = timeMult,
            catMult = catMult,
            engMult = engMult,
            discoveryMult = discoveryMult,
            adminScale = adminScale * config.trendBoostMultiplier.coerceIn(0.85, 1.40),
            ceiling = state.targetSessionCeiling
        )

        val current = state.currentSimulatedViewers
        val phaseDriftMultiplier = when (nextPhase) {
            LiveGrowthPhase.STARTING -> 0.15
            LiveGrowthPhase.WARMING_UP -> rng.nextDouble(0.45, 0.85)
            LiveGrowthPhase.GROWING -> rng.nextDouble(0.92, 1.18)
            LiveGrowthPhase.SURGE -> rng.nextDouble(1.18, 1.48)
            LiveGrowthPhase.PLATEAU -> rng.nextDouble(0.96, 1.04)
            LiveGrowthPhase.DIP -> rng.nextDouble(0.86, 0.96)
            LiveGrowthPhase.RECOVERY -> rng.nextDouble(1.06, 1.28)
        }

        val nextViewers = if (nextPhase == LiveGrowthPhase.DIP && current > 3L) {
            // Natural viewer exits (1.5% to 5.5% gentle exit wave)
            val exitFraction = rng.nextDouble(0.012, 0.048) * (2.0 - state.retentionFactor)
            val exits = max(1L, (current * exitFraction).roundToLong())
            val smallArrivals = if (rng.nextDouble() < 0.35 * discoveryMult) rng.nextLong(0L, max(1L, exits / 2L + 1L)) else 0L
            (current - exits + smallArrivals).coerceIn(0L, safeCap)
        } else if (nextPhase == LiveGrowthPhase.PLATEAU && current > 0L) {
            // Slight ±2.5% stabilization wobble
            val wobble = (current * rng.nextDouble(-0.022, 0.026)).roundToLong()
            val nudge = if (desiredEnvelope > current && rng.nextDouble() < 0.45) {
                ((desiredEnvelope - current) * 0.04).roundToLong()
            } else {
                0L
            }
            (current + wobble + nudge).coerceIn(0L, safeCap)
        } else {
            val targetWithPhase = (desiredEnvelope * phaseDriftMultiplier).coerceAtMost(safeCap.toDouble())
            val gap = targetWithPhase - current.toDouble()
            val stepFraction = when {
                nextSec <= 5L -> 0.18
                nextPhase == LiveGrowthPhase.SURGE -> 0.24
                nextPhase == LiveGrowthPhase.RECOVERY -> 0.20
                else -> 0.14
            }
            val rawDelta = (gap * stepFraction).roundToLong()
            // For very small creators (0..500 followers), allow organic single-viewer arrivals
            val smallCreatorTick = if (rawDelta == 0L && desiredEnvelope > current.toDouble()) {
                if (rng.nextDouble() < (0.28 * discoveryMult).coerceAtMost(0.85)) 1L else 0L
            } else {
                0L
            }
            val boundedDelta = when {
                rawDelta > 0L -> rawDelta
                rawDelta < 0L -> (rawDelta / 2L)
                else -> smallCreatorTick
            }
            (current + boundedDelta).coerceIn(0L, safeCap)
        }

        val viralActive = nextPhase == LiveGrowthPhase.SURGE && nextSec >= 20L
        val reconciled = LiveStudio40Engine.reconcileAudienceCounters(
            previousUnique = state.uniqueObservedViewers,
            previousPeak = state.peakObservedViewers,
            previousConcurrent = state.currentSimulatedViewers,
            newConcurrent = nextViewers,
            viralDiscoveryActive = viralActive
        )

        return state.copy(
            elapsedSeconds = nextSec,
            currentSimulatedViewers = reconciled.concurrentViewers,
            peakObservedViewers = reconciled.peakConcurrentViewers,
            uniqueObservedViewers = reconciled.uniqueViewers,
            viralDiscoveryActive = reconciled.viralDiscoveryActive,
            phase = nextPhase,
            phaseRemainingSeconds = remaining.coerceAtLeast(1L),
            momentum = phaseDriftMultiplier,
            rngSeedState = rng.nextLong()
        )
    }

    /**
     * Smooth sub-linear + super-linear gradual inflow curve:
     * At 1B followers (base multipliers = 1.0):
     *   0s -> 0
     *   30s -> ~800
     *   60s -> ~2,500
     *   120s -> ~5,500
     *   180s -> ~10,000
     *   300s -> ~21,500
     *   600s -> ~60,000
     * At 1,000 followers:
     *   30s -> ~1–2, 60s -> ~3–5, 5m -> ~12–25, 10m -> ~18–40.
     */
    private fun computeOrganicEnvelope(
        followerCount: Long,
        elapsedSeconds: Long,
        timeMult: Double,
        catMult: Double,
        engMult: Double,
        discoveryMult: Double,
        adminScale: Double,
        ceiling: Long
    ): Double {
        if (elapsedSeconds <= 0L) return 0.0
        val t = elapsedSeconds.toDouble()
        val effectiveFollowers = followerCount.coerceAtLeast(15L).toDouble()

        // Smooth popularity scale: 1B -> 1.0, 10M -> 0.056, 100K -> 0.0032, 1K -> 0.00018
        val popularityRatio = (effectiveFollowers / 1_000_000_000.0).pow(0.62)

        // Base 1B-follower reference curve over time (smoothly rising power curve)
        // t=30 -> ~820, t=60 -> ~2,300, t=120 -> ~6,200, t=180 -> ~10,800, t=300 -> ~22,200, t=600 -> ~59,800
        val billionFollowerRef = 5.4 * t.pow(1.455)

        // Small creators get a tiny organic discovery floor so 0-follower accounts can still see 0..6 curious viewers
        val discoveryCuriosity = if (followerCount < 5_000L) {
            sqrt(t) * 0.42 * discoveryMult * engMult
        } else {
            0.0
        }

        val combined = (billionFollowerRef * popularityRatio + discoveryCuriosity) *
            timeMult * catMult * engMult * discoveryMult * adminScale

        // Soft saturation approaching session ceiling so growth never shoots past realistic bounds
        val safeCeiling = ceiling.coerceAtLeast(5L).toDouble()
        return safeCeiling * (1.0 - kotlin.math.exp(-combined / safeCeiling))
    }

    /**
     * Computes a realistic stochastic upper ceiling for a creator's broadcast session.
     */
    fun computePeakTargetViewers(
        followerCount: Long,
        reputation: Long,
        category: String,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        configuredGlobalCap: Long = DEFAULT_MAX_CONCURRENT_VIEWERS,
        subscriptionTier: SubscriptionTier = SubscriptionTier.FREE,
        adminGrowthScaleFactor: Double = 1.0,
        random: Random = Random.Default
    ): Long {
        val safeCap = configuredGlobalCap.coerceIn(MIN_CONFIGURABLE_CAP, DEFAULT_MAX_CONCURRENT_VIEWERS)
        val discoveryMult = discoveryMultiplierForTier(subscriptionTier)
        val adminScale = adminGrowthScaleFactor.coerceIn(0.25, 3.0)

        if (followerCount <= 0L) {
            return (random.nextLong(6L, 22L) * discoveryMult * adminScale).roundToLong().coerceIn(4L, safeCap)
        }

        val baseActiveRatio = when {
            followerCount < 1_000L -> random.nextDouble(0.04, 0.14)
            followerCount < 25_000L -> random.nextDouble(0.03, 0.095)
            followerCount < 500_000L -> random.nextDouble(0.022, 0.075)
            followerCount < 10_000_000L -> random.nextDouble(0.018, 0.062)
            followerCount < 100_000_000L -> random.nextDouble(0.015, 0.055)
            else -> random.nextDouble(0.012, 0.050)
        }

        val timeMultiplier = timeOfDayMultiplier(hourOfDay)
        val catMultiplier = categoryMultiplier(category)
        val repFactor = 1.0 + (reputation.coerceIn(0L, 1000L) / 1000.0) * 0.30
        val eventMomentum = if (random.nextDouble() < 0.20) random.nextDouble(1.18, 1.45) else random.nextDouble(0.90, 1.12)

        val rawEstimate = (
            followerCount.toDouble() *
                baseActiveRatio *
                timeMultiplier *
                catMultiplier *
                repFactor *
                eventMomentum *
                discoveryMult *
                adminScale
            ).roundToLong()

        val logicalFloor = when {
            followerCount < 500L -> random.nextLong(8L, 30L)
            followerCount < 10_000L -> (followerCount * 0.025).roundToLong().coerceAtLeast(20L)
            else -> (followerCount * 0.008).roundToLong()
        }
        val logicalUpper = if (followerCount >= 1_000_000L) {
            (followerCount * 0.10).roundToLong().coerceAtMost(safeCap)
        } else {
            safeCap
        }

        return rawEstimate
            .coerceAtLeast(logicalFloor)
            .coerceAtMost(logicalUpper)
            .coerceAtMost(safeCap)
    }

    /**
     * Backward-compatible helper that strictly returns 0 at elapsedSeconds <= 0 and ramps smoothly thereafter.
     */
    fun computeCurrentViewers(
        peakTarget: Long,
        elapsedSeconds: Long,
        previousViewers: Long,
        configuredGlobalCap: Long = DEFAULT_MAX_CONCURRENT_VIEWERS,
        random: Random = Random.Default
    ): Long {
        if (elapsedSeconds <= 0L) return 0L
        val safeCap = configuredGlobalCap.coerceIn(MIN_CONFIGURABLE_CAP, DEFAULT_MAX_CONCURRENT_VIEWERS)
        val clampedPeak = peakTarget.coerceIn(5L, safeCap)

        // Gradual non-linear ramp over minutes (never jumps to full peak in seconds)
        val t = elapsedSeconds.toDouble()
        val rampProgress = (1.0 - kotlin.math.exp(-t / 420.0)).coerceIn(0.0, 1.0)
        val retentionDrift = random.nextDouble(0.95, 1.05)
        val desired = (clampedPeak * rampProgress * retentionDrift).roundToLong().coerceIn(0L, safeCap)

        val delta = desired - previousViewers.coerceAtLeast(0L)
        val next = previousViewers.coerceAtLeast(0L) + (delta * 0.28).roundToLong()
        return next.coerceIn(0L, safeCap)
    }

    private fun timeOfDayMultiplier(hourOfDay: Int): Double = when (hourOfDay) {
        in 18..23 -> 1.22
        in 12..17 -> 1.05
        in 8..11 -> 0.94
        else -> 0.80
    }

    private fun categoryMultiplier(category: String): Double = when (category.lowercase()) {
        "music", "music & jam", "concert" -> 1.20
        "gaming", "gaming arena", "esports" -> 1.16
        "celebrity", "q&a", "creator q&a", "premiere" -> 1.14
        "fitness", "travel", "fashion" -> 1.04
        else -> 1.0
    }

    fun audienceTierLabel(followerCount: Long): String = when {
        followerCount >= 100_000_000L -> "Global Superstar"
        followerCount >= 1_000_000L -> "Major Creator"
        followerCount >= 50_000L -> "Popular Creator"
        followerCount >= 2_500L -> "Growing Creator"
        else -> "Rising Creator"
    }

    fun simulatedChatIntervalSeconds(
        currentViewers: Long,
        slowChatEnabled: Boolean
    ): Long {
        val baseInterval = when {
            currentViewers <= 0L -> 12L
            currentViewers >= 1_000_000L -> 2L
            currentViewers >= 50_000L -> 3L
            currentViewers >= 2_000L -> 4L
            currentViewers >= 50L -> 5L
            else -> 7L
        }
        return if (slowChatEnabled) (baseInterval * 3L).coerceAtLeast(8L) else baseInterval
    }

    fun remainingSlowChatCooldownSeconds(
        slowChatEnabled: Boolean,
        lastMessageEpochMs: Long,
        nowEpochMs: Long
    ): Long {
        val requiredMs = if (slowChatEnabled) SLOW_CHAT_USER_COOLDOWN_MS else NORMAL_CHAT_USER_COOLDOWN_MS
        val elapsed = nowEpochMs - lastMessageEpochMs
        if (elapsed >= requiredMs) return 0L
        return ((requiredMs - elapsed + 999L) / 1000L).coerceAtLeast(1L)
    }

    fun pickSimulatedReaction(
        category: String,
        persona: DirectoryPersona?,
        random: Random = Random.Default
    ): LiveQuickReaction {
        val cat = category.lowercase()
        val niche = persona?.niche?.lowercase().orEmpty()
        val weightedPool: List<LiveQuickReaction> = when {
            cat.contains("comedy") || niche.contains("comedy") ->
                listOf(LiveQuickReaction.LAUGH, LiveQuickReaction.LAUGH, LiveQuickReaction.CLAP, LiveQuickReaction.FIRE)
            cat.contains("music") || niche.contains("music") ->
                listOf(LiveQuickReaction.HEART, LiveQuickReaction.HEART, LiveQuickReaction.CLAP, LiveQuickReaction.FIRE)
            cat.contains("gaming") || cat.contains("sport") || niche.contains("sport") ->
                listOf(LiveQuickReaction.FIRE, LiveQuickReaction.FIRE, LiveQuickReaction.WOW, LiveQuickReaction.CLAP)
            cat.contains("q&a") || cat.contains("chat") ->
                listOf(LiveQuickReaction.HEART, LiveQuickReaction.CLAP, LiveQuickReaction.LAUGH, LiveQuickReaction.WOW)
            else ->
                listOf(
                    LiveQuickReaction.HEART,
                    LiveQuickReaction.FIRE,
                    LiveQuickReaction.CLAP,
                    LiveQuickReaction.WOW,
                    LiveQuickReaction.LAUGH
                )
        }
        return weightedPool[random.nextInt(weightedPool.size)]
    }

    fun computeReactionLikeBurst(currentViewers: Long, random: Random = Random.Default): Long {
        if (currentViewers <= 0L) return 0L
        val logScale = ln(currentViewers.toDouble() + 2.0).pow(1.65)
        return (logScale * random.nextDouble(0.5, 1.5)).roundToLong().coerceIn(1L, 12_500L)
    }

    /**
     * Generates contextual, varied live chat messages referencing the stream title,
     * category, and optional linked community (never generic filler).
     */
    fun buildContextualLiveComment(
        title: String,
        category: String,
        communityName: String,
        currentViewers: Long,
        tickIndex: Int
    ): String {
        val shortTitle = title.trim().take(34).ifBlank { "this stream" }
        val cleanCat = category.trim().ifBlank { "Creator" }
        val pool = buildList {
            add("Caught \"$shortTitle\" right on time — what is your main goal today?")
            add("Best $cleanCat stream on FameGram this week, energy is top tier!")
            add("How long did it take to prep for $shortTitle?")
            if (communityName.isNotBlank()) {
                add("Came straight from the $communityName notification — squad is here!")
                add("Everyone in $communityName was waiting for this live!")
            }
            add("Watching with ${if (currentViewers >= 1_000L) "${currentViewers / 1_000L}K+" else "$currentViewers"} people live right now feels electric!")
            add("Can you run a quick live poll on what we do next?")
            add("Audio and pacing are super smooth today, keep going!")
            add("Dropping a follow after seeing this — can we get a Q&A round?")
            add("Big W moment right there! Clipping that for the community feed.")
            add("Who else is watching this live from the start? Let's hit the stream goal!")
        }
        return pool[tickIndex.coerceAtLeast(0) % pool.size]
    }

    /**
     * Occasionally rolls a simulated viewer gift proportional to active audience size.
     */
    fun rollSimulatedGift(currentViewers: Long, rng: Random = Random.Default): Pair<String, Long>? {
        if (currentViewers < 12L) return null
        val prob = when {
            currentViewers >= 50_000L -> 0.34
            currentViewers >= 2_000L -> 0.24
            currentViewers >= 200L -> 0.16
            else -> 0.09
        }
        if (rng.nextDouble() > prob) return null
        val gifts = listOf(
            "Sparkler" to 10L,
            "Neon Mic" to 25L,
            "Spotlight" to 50L,
            "Gold Crown" to 100L,
            "Rocket Boost" to 250L
        )
        val maxTier = when {
            currentViewers >= 25_000L -> gifts.size
            currentViewers >= 1_000L -> 4
            else -> 3
        }
        return gifts[rng.nextInt(maxTier)]
    }

    /**
     * Deterministic post-live summary & reward calculation from actual collected session metrics.
     */
    fun computeLiveSettlementMetrics(
        durationSeconds: Long,
        uniqueViewers: Long,
        peakConcurrentViewers: Long,
        avgConcurrentViewers: Long,
        totalComments: Long,
        totalReactions: Long,
        simulatedGiftsCount: Long,
        simulatedGiftCoins: Long,
        hasLinkedCommunity: Boolean
    ): LiveSettlementMetrics {
        val safeDuration = durationSeconds.coerceAtLeast(1L)
        val safePeak = peakConcurrentViewers.coerceAtLeast(0L)
        val safeUnique = max(uniqueViewers, safePeak)
        val safeAvg = avgConcurrentViewers.coerceIn(0L, safePeak.coerceAtLeast(1L))
        val retention = if (safePeak > 0L) {
            ((safeAvg.toDouble() / safePeak.toDouble()) * 100.0).roundToLong().toInt().coerceIn(18, 98)
        } else {
            0
        }
        val durationFactor = (safeDuration.toDouble() / 120.0).coerceIn(0.15, 2.5)
        val newFollowers = if (safeUnique > 0L) {
            (safeUnique * 0.032 * durationFactor).roundToLong().coerceIn(0L, max(1L, safeUnique / 4L))
        } else 0L
        val newCommunityMembers = if (hasLinkedCommunity && safeUnique > 0L) {
            (safeUnique * 0.018 * durationFactor).roundToLong().coerceIn(0L, max(1L, safeUnique / 6L))
        } else 0L
        val watchBonusCoins = ((safeUnique / 40L) + (totalReactions / 60L)).coerceIn(0L, 12_000L)
        val confirmedCoins = (simulatedGiftCoins + watchBonusCoins).coerceIn(0L, 100_000L)

        return LiveSettlementMetrics(
            durationSeconds = safeDuration,
            uniqueViewers = safeUnique,
            peakConcurrentViewers = safePeak,
            avgConcurrentViewers = safeAvg,
            totalComments = totalComments.coerceAtLeast(0L),
            totalReactions = totalReactions.coerceAtLeast(0L),
            newFollowersGained = newFollowers,
            newCommunityMembersGained = newCommunityMembers,
            simulatedGiftsCount = simulatedGiftsCount.coerceAtLeast(0L),
            simulatedGiftCoins = simulatedGiftCoins.coerceAtLeast(0L),
            confirmedRevenueCoins = confirmedCoins,
            retentionPct = retention
        )
    }
}
