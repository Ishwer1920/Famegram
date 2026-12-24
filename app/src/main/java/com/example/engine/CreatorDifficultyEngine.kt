package com.example.engine

import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Selectable creator challenge modes controlling inactivity follower decay,
 * hate-wave frequency, and comeback bonus multipliers.
 */
enum class DifficultyMode(
    val id: String,
    val displayName: String,
    val shortBadge: String,
    val graceHours: Int,
    val decayMinFraction: Double,
    val decayMaxFraction: Double,
    val hateWavePostChance: Double,
    val hateWaveIdleChance: Double,
    val comebackMultiplier: Double,
    val summary: String
) {
    NORMAL(
        id = "NORMAL",
        displayName = "Normal",
        shortBadge = "STD",
        graceHours = 24,
        decayMinFraction = 0.01,
        decayMaxFraction = 0.025,
        hateWavePostChance = 0.14,
        hateWaveIdleChance = 0.25,
        comebackMultiplier = 1.5,
        summary = "24h grace window • 1–2.5% idle decay • Moderate hate risk • 1.5× comeback boost"
    ),
    HARDCORE(
        id = "HARDCORE",
        displayName = "Hardcore",
        shortBadge = "PRO",
        graceHours = 12,
        decayMinFraction = 0.03,
        decayMaxFraction = 0.06,
        hateWavePostChance = 0.28,
        hateWaveIdleChance = 0.55,
        comebackMultiplier = 2.5,
        summary = "12h grace window • 3–6% idle decay • Intense hate waves • 2.5× comeback boost"
    );

    companion object {
        fun fromId(raw: String?): DifficultyMode =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: NORMAL
    }
}

enum class FollowerEventType {
    GAIN,
    DECAY,
    HATE_WAVE,
    COMEBACK
}

data class FollowerEvent(
    val id: String,
    val delta: Long,
    val reason: String,
    val type: FollowerEventType,
    val timestampEpochMs: Long
) {
    companion object {
        private const val FIELD_SEP = "\u001F"
        private const val RECORD_SEP = "\u001E"

        private fun sanitizeField(value: String): String =
            value.replace(FIELD_SEP, " ").replace(RECORD_SEP, " ")

        fun encodeList(events: List<FollowerEvent>): String =
            events.take(25).joinToString(RECORD_SEP) { ev ->
                listOf(
                    sanitizeField(ev.id),
                    ev.delta.toString(),
                    sanitizeField(ev.reason),
                    ev.type.name,
                    ev.timestampEpochMs.toString()
                ).joinToString(FIELD_SEP)
            }

        fun decodeList(raw: String?): List<FollowerEvent> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(RECORD_SEP).mapNotNull { record ->
                val parts = record.split(FIELD_SEP)
                if (parts.size < 5) return@mapNotNull null
                val delta = parts[1].toLongOrNull() ?: return@mapNotNull null
                val ts = parts[4].toLongOrNull() ?: return@mapNotNull null
                val type = FollowerEventType.entries.firstOrNull { it.name == parts[3] }
                    ?: FollowerEventType.GAIN
                FollowerEvent(
                    id = parts[0],
                    delta = delta,
                    reason = parts[2],
                    type = type,
                    timestampEpochMs = ts
                )
            }
        }
    }
}

enum class MomentumStatus(val label: String) {
    HOT_STREAK("Hot Streak"),
    STEADY("Steady"),
    COOLING("Cooling"),
    UNDER_FIRE("Under Fire")
}

enum class HateWaveResponse {
    RESPOND_CALMLY,
    POST_COMEBACK,
    IGNORE
}

data class DecayOutcome(
    val missedCycles: Int,
    val hoursAway: Int,
    val lostFollowers: Long,
    val newFollowerCount: Long,
    val newMomentumScore: Int,
    val triggeredHateWave: Boolean,
    val hateComments: List<String>,
    val headline: String,
    val event: FollowerEvent
)

data class PostImpactOutcome(
    val delta: Long,
    val newFollowerCount: Long,
    val newMomentumScore: Int,
    val newStreakDays: Int,
    val isViral: Boolean,
    val isHateWave: Boolean,
    val isComeback: Boolean,
    val label: String,
    val comments: List<String>,
    val event: FollowerEvent
)

data class HateResolutionOutcome(
    val followerDelta: Long,
    val momentumDelta: Int,
    val summary: String,
    val event: FollowerEvent
)

object CreatorDifficultyEngine {

    private const val MS_PER_HOUR = 3_600_000L

    private val HATE_COMMENTS = listOf(
        "@harsh_critic: Same vibe again? Unfollowing for now.",
        "@scroll_police: Ghosted the feed for days and expects hype?",
        "@trend_watch: Honestly the algorithm moved past this style.",
        "@real_talk_ai: Feeling kind of rushed lately, hope you bounce back.",
        "@no_filter_feed: Not your strongest drop. Taking a break."
    )

    private val VIRAL_COMMENTS = listOf(
        "@aria_lens: THIS edit is unreal!! Reposting to my story!",
        "@dev_frames: Algorithm just blessed you, deserved!",
        "@maya_vibe: Instant save. Easily your cleanest drop yet.",
        "@rohan_reels: Everyone in my feed is sharing this right now!"
    )

    private val STEADY_COMMENTS = listOf(
        "@aria_lens: Super clean light! Loving the consistency.",
        "@dev_frames: Nice framing, keep the streak alive!",
        "@nina_studio: Smooth color grade on this one."
    )

    private val FATIGUE_COMMENTS = listOf(
        "@feed_watcher: Another upload already? Slow down a bit.",
        "@scroll_police: Flooding my Pulse feed today honestly.",
        "@real_talk_ai: Quality over quantity — space these out!",
        "@no_filter_feed: Feels rushed since you just posted."
    )

    fun fatigueRiskLabel(recentPostsCount24h: Int): String = when {
        recentPostsCount24h <= 1 -> "Fresh"
        recentPostsCount24h == 2 -> "Active"
        recentPostsCount24h == 3 -> "Warming"
        else -> "Over-posting"
    }

    fun fatiguePenaltyChance(recentPostsCount24h: Int): Double = when {
        recentPostsCount24h <= 1 -> 0.0
        recentPostsCount24h == 2 -> 0.08
        recentPostsCount24h == 3 -> 0.16
        else -> ((recentPostsCount24h - 1) * 0.08).coerceAtMost(0.36)
    }

    fun momentumStatus(score: Int): MomentumStatus = when {
        score >= 76 -> MomentumStatus.HOT_STREAK
        score >= 48 -> MomentumStatus.STEADY
        score >= 28 -> MomentumStatus.COOLING
        else -> MomentumStatus.UNDER_FIRE
    }

    fun hoursSince(timestampEpochMs: Long, nowEpochMs: Long): Int {
        if (timestampEpochMs <= 0L || nowEpochMs <= timestampEpochMs) return 0
        return ((nowEpochMs - timestampEpochMs) / MS_PER_HOUR).toInt().coerceAtLeast(0)
    }

    /**
     * Evaluates follower decay after inactivity. Uses a pure deterministic Random input
     * so unit tests can assert exact Normal vs Hardcore ranges and floor clamping.
     */
    fun evaluateInactivityDecay(
        currentFollowers: Long,
        currentMomentum: Int,
        lastPostEpochMs: Long,
        lastDecayCheckEpochMs: Long,
        nowEpochMs: Long,
        difficulty: DifficultyMode,
        random: Random = Random.Default
    ): DecayOutcome? {
        if (currentFollowers <= 0L) return null
        val anchor = maxOf(lastPostEpochMs, lastDecayCheckEpochMs)
        if (anchor <= 0L || nowEpochMs <= anchor) return null

        val elapsedHours = ((nowEpochMs - anchor) / MS_PER_HOUR).toInt()
        if (elapsedHours < difficulty.graceHours) return null

        val totalHoursIdle = hoursSince(lastPostEpochMs.takeIf { it > 0L } ?: anchor, nowEpochMs)
        val missedCycles = (elapsedHours / difficulty.graceHours).coerceIn(1, 6)

        var remaining = currentFollowers
        var totalLost = 0L
        repeat(missedCycles) {
            if (remaining <= 0L) return@repeat
            val rate = difficulty.decayMinFraction +
                (difficulty.decayMaxFraction - difficulty.decayMinFraction) * random.nextDouble()
            val minStep = if (difficulty == DifficultyMode.HARDCORE) 3L else 1L
            val lost = maxOf(minStep, (remaining * rate).roundToLong()).coerceAtMost(remaining)
            remaining -= lost
            totalLost += lost
        }

        if (totalLost <= 0L) return null

        val hateWave = random.nextDouble() < difficulty.hateWaveIdleChance ||
            (difficulty == DifficultyMode.HARDCORE && missedCycles >= 2)
        val momentumDrop = missedCycles * (if (difficulty == DifficultyMode.HARDCORE) 14 else 8) +
            (if (hateWave) 12 else 0)
        val newMomentum = (currentMomentum - momentumDrop).coerceIn(0, 100)

        val pickedComments = if (hateWave) {
            HATE_COMMENTS.shuffled(random).take(if (difficulty == DifficultyMode.HARDCORE) 3 else 2)
        } else {
            emptyList()
        }

        val headline = when {
            hateWave && difficulty == DifficultyMode.HARDCORE -> "Cold Streak & Hate Wave"
            hateWave -> "Backlash While Away"
            else -> "Inactive Decay"
        }

        val event = FollowerEvent(
            id = "decay_$nowEpochMs",
            delta = -totalLost,
            reason = if (hateWave) "Hate Wave & Idle" else "Inactive ${totalHoursIdle}h",
            type = if (hateWave) FollowerEventType.HATE_WAVE else FollowerEventType.DECAY,
            timestampEpochMs = nowEpochMs
        )

        return DecayOutcome(
            missedCycles = missedCycles,
            hoursAway = totalHoursIdle,
            lostFollowers = totalLost,
            newFollowerCount = remaining.coerceAtLeast(0L),
            newMomentumScore = newMomentum,
            triggeredHateWave = hateWave,
            hateComments = pickedComments,
            headline = headline,
            event = event
        )
    }

    /**
     * Simulates audience response when publishing a Post, Reel, or Story.
     * Supports viral spikes, steady growth, comeback bonuses after cold streaks,
     * and occasional hate waves (more punishing in Hardcore mode or when over-posting).
     * Brand-new 0-follower creators start cleanly at 0 instant delta and grow gradually via ticks.
     */
    fun evaluatePostOutcome(
        contentTypeLabel: String,
        currentFollowers: Long,
        currentMomentum: Int,
        currentStreakDays: Int,
        lastPostEpochMs: Long,
        nowEpochMs: Long,
        difficulty: DifficultyMode,
        recentPostsCount24h: Int = 0,
        random: Random = Random.Default
    ): PostImpactOutcome {
        val baseGain = when {
            currentFollowers <= 0L -> 0L
            contentTypeLabel.equals("Reel", ignoreCase = true) -> random.nextLong(3L, 12L)
            contentTypeLabel.equals("Live", ignoreCase = true) -> random.nextLong(5L, 16L)
            contentTypeLabel.equals("Story", ignoreCase = true) -> random.nextLong(1L, 5L)
            else -> random.nextLong(2L, 8L)
        }

        val isComeback = currentMomentum <= 38 && lastPostEpochMs > 0L &&
            hoursSince(lastPostEpochMs, nowEpochMs) >= difficulty.graceHours
        val streakUpdated = when {
            lastPostEpochMs <= 0L -> 1
            hoursSince(lastPostEpochMs, nowEpochMs) in 18..40 -> (currentStreakDays + 1).coerceAtMost(365)
            hoursSince(lastPostEpochMs, nowEpochMs) > 48 -> 1
            else -> currentStreakDays.coerceAtLeast(1)
        }

        val roll = random.nextDouble()
        val overpostPenalty = fatiguePenaltyChance(recentPostsCount24h)
        val hateThreshold = (difficulty.hateWavePostChance +
            (if (currentMomentum < 30) 0.12 else 0.0) +
            overpostPenalty).coerceAtMost(0.62)
        val isOverposted = recentPostsCount24h >= 2
        val isHateWave = currentFollowers >= 12L && !isComeback && roll < hateThreshold
        val isViral = !isHateWave && roll > (if (difficulty == DifficultyMode.HARDCORE) 0.85 else 0.81)

        val rawDelta: Long
        val newMomentum: Int
        val label: String
        val type: FollowerEventType
        val comments: List<String>

        when {
            isHateWave -> {
                val pct = if (difficulty == DifficultyMode.HARDCORE) 0.045 else 0.02
                val overpostExtra = if (isOverposted) 0.01 else 0.0
                val minDrop = if (difficulty == DifficultyMode.HARDCORE) 4L else 2L
                rawDelta = -maxOf(minDrop, (currentFollowers * (pct + overpostExtra)).roundToLong()).coerceAtMost(currentFollowers)
                newMomentum = (currentMomentum - (if (difficulty == DifficultyMode.HARDCORE) 18 else 11)).coerceIn(0, 100)
                label = if (isOverposted) "Audience Fatigue" else "Hate Wave"
                type = FollowerEventType.HATE_WAVE
                val pool = if (isOverposted) FATIGUE_COMMENTS + HATE_COMMENTS else HATE_COMMENTS
                comments = pool.shuffled(random).take(if (difficulty == DifficultyMode.HARDCORE) 3 else 2)
            }
            isComeback -> {
                rawDelta = (baseGain * difficulty.comebackMultiplier).roundToLong()
                newMomentum = (currentMomentum + 24).coerceIn(0, 100)
                label = "Comeback $contentTypeLabel"
                type = FollowerEventType.COMEBACK
                comments = if (currentFollowers <= 0L) emptyList() else VIRAL_COMMENTS.shuffled(random).take(2)
            }
            isViral -> {
                val viralBoost = if (difficulty == DifficultyMode.HARDCORE) 2.2 else 1.9
                rawDelta = (baseGain * viralBoost).roundToLong()
                newMomentum = (currentMomentum + 18).coerceIn(0, 100)
                label = "Viral $contentTypeLabel"
                type = FollowerEventType.GAIN
                comments = if (currentFollowers <= 0L) emptyList() else VIRAL_COMMENTS.shuffled(random).take(2)
            }
            else -> {
                val streakMult = 1.0 + (streakUpdated.coerceAtMost(10) * 0.04)
                val diffMult = if (difficulty == DifficultyMode.HARDCORE) 0.92 else 1.0
                val fatigueMult = if (isOverposted) 0.78 else 1.0
                rawDelta = if (currentFollowers <= 0L) 0L else (baseGain * streakMult * diffMult * fatigueMult).roundToLong().coerceAtLeast(1L)
                newMomentum = (currentMomentum + if (isOverposted) 2 else 8).coerceIn(0, 100)
                label = if (isOverposted) "Posted (High Pace)" else "$contentTypeLabel Published"
                type = FollowerEventType.GAIN
                comments = when {
                    currentFollowers <= 0L -> emptyList()
                    isOverposted && random.nextDouble() < 0.55 -> listOf(FATIGUE_COMMENTS.random(random))
                    else -> STEADY_COMMENTS.shuffled(random).take(1)
                }
            }
        }

        val newCount = (currentFollowers + rawDelta).coerceAtLeast(0L)
        val event = FollowerEvent(
            id = "post_$nowEpochMs",
            delta = rawDelta,
            reason = label,
            type = type,
            timestampEpochMs = nowEpochMs
        )

        return PostImpactOutcome(
            delta = rawDelta,
            newFollowerCount = newCount,
            newMomentumScore = newMomentum,
            newStreakDays = streakUpdated,
            isViral = isViral,
            isHateWave = isHateWave,
            isComeback = isComeback,
            label = label,
            comments = comments,
            event = event
        )
    }

    fun resolveHateWave(
        choice: HateWaveResponse,
        currentFollowers: Long,
        difficulty: DifficultyMode,
        nowEpochMs: Long = System.currentTimeMillis()
    ): HateResolutionOutcome {
        return when (choice) {
            HateWaveResponse.RESPOND_CALMLY -> {
                val gain = if (difficulty == DifficultyMode.HARDCORE) 14L else 9L
                HateResolutionOutcome(
                    followerDelta = gain,
                    momentumDelta = 16,
                    summary = "Calm reply won fans back (+$gain followers).",
                    event = FollowerEvent("calm_$nowEpochMs", gain, "Calm Reply", FollowerEventType.COMEBACK, nowEpochMs)
                )
            }
            HateWaveResponse.POST_COMEBACK -> {
                val gain = if (difficulty == DifficultyMode.HARDCORE) 26L else 18L
                HateResolutionOutcome(
                    followerDelta = gain,
                    momentumDelta = 22,
                    summary = "Comeback momentum triggered (+$gain followers)!",
                    event = FollowerEvent("comeback_$nowEpochMs", gain, "Comeback Boost", FollowerEventType.COMEBACK, nowEpochMs)
                )
            }
            HateWaveResponse.IGNORE -> {
                val loss = if (difficulty == DifficultyMode.HARDCORE) {
                    minOf(currentFollowers, maxOf(4L, (currentFollowers * 0.015).roundToLong()))
                } else {
                    0L
                }
                HateResolutionOutcome(
                    followerDelta = -loss,
                    momentumDelta = if (difficulty == DifficultyMode.HARDCORE) -6 else -2,
                    summary = if (loss > 0L) "Silence cooled your feed (-$loss followers)." else "Drama passed quietly.",
                    event = FollowerEvent("ignore_$nowEpochMs", -loss, "Ignored Backlash", FollowerEventType.DECAY, nowEpochMs)
                )
            }
        }
    }
}
