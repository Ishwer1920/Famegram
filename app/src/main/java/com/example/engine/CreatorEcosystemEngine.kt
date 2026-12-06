package com.example.engine

import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.LiveStreamSession
import com.example.model.PlayerProfile
import kotlin.math.abs
import kotlin.math.ln1p
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * FameGram 5.0 — Creator Reputation (7 Dimensions), Dynamic Trend Radar 2.0 (8 Categories),
 * Gameplay Missions, and Safe Input Validation Guard.
 */
object CreatorEcosystemEngine {

    // --- 1. CREATOR REPUTATION SYSTEM (7 DIMENSIONS) ---

    data class CreatorReputationProfile(
        val overallScore: Int, // 0..100
        val popularity: Int,
        val audienceTrust: Int,
        val contentConsistency: Int,
        val engagementQuality: Int,
        val communityLeadership: Int,
        val collaborationReputation: Int,
        val brandSuitability: Int,
        val audienceLoyaltyScore: Int,
        val sponsorshipMultiplier: Double,
        val liveAttendanceMultiplier: Double,
        val summaryExplanation: String
    )

    fun evaluateCreatorReputation(
        profile: PlayerProfile,
        posts: List<CreatorPost>,
        ownedCommunities: List<Community>,
        liveSessions: List<LiveStreamSession> = emptyList(),
        completedSponsorships: Int = 0
    ): CreatorReputationProfile {
        val popularity = (ln1p(profile.followerCount.coerceAtLeast(0L).toDouble()) * 6.2).roundToInt().coerceIn(5, 100)
        val totalInteractions = profile.totalLikes + profile.totalComments + profile.totalShares
        val engRatio = if (profile.followerCount > 0L) {
            (totalInteractions.toDouble() / profile.followerCount.toDouble()).coerceIn(0.0, 3.0)
        } else 0.25
        val engagementQuality = (32.0 + engRatio * 24.0).roundToInt().coerceIn(15, 100)

        val contentConsistency = (
            28 +
                min(36, posts.size * 4) +
                min(24, profile.dailyLoginStreak.toInt() * 4) +
                min(12, liveSessions.size * 4)
            ).coerceIn(15, 100)

        val avgCommHealth = if (ownedCommunities.isNotEmpty()) {
            ownedCommunities.map { it.healthScore.coerceIn(0, 100) }.average().roundToInt()
        } else 40
        val communityLeadership = (
            (if (ownedCommunities.isNotEmpty()) 30 else 10) +
                (avgCommHealth * 0.55).roundToInt() +
                min(15, ownedCommunities.sumOf { it.eventsCompletedCount }.toInt() * 5)
            ).coerceIn(10, 100)

        val audienceTrust = (
            42 +
                (if (profile.verifiedBadge) 18 else 0) +
                min(20, (profile.reputation / 25L).toInt()) +
                (if (ownedCommunities.isNotEmpty()) (avgCommHealth / 5) else 5)
            ).coerceIn(20, 100)

        val collabCount = posts.count { it.collaboratorHandle.isNotBlank() } + liveSessions.count { it.guestHandles.isNotEmpty() }
        val collaborationReputation = (35 + min(45, collabCount * 12) + (profile.followingCount.coerceAtMost(20L).toInt())).coerceIn(20, 100)

        val brandSuitability = (
            (audienceTrust * 0.35 + engagementQuality * 0.30 + contentConsistency * 0.20 + popularity * 0.15)
                .roundToInt() + min(10, completedSponsorships * 3)
            ).coerceIn(20, 100)

        val overall = (
            popularity * 0.16 +
                audienceTrust * 0.18 +
                contentConsistency * 0.14 +
                engagementQuality * 0.16 +
                communityLeadership * 0.14 +
                collaborationReputation * 0.10 +
                brandSuitability * 0.12
            ).roundToInt().coerceIn(10, 100)

        val loyalty = ((audienceTrust * 0.45 + communityLeadership * 0.35 + contentConsistency * 0.20).roundToInt()).coerceIn(15, 100)
        val sponsorMult = (0.85 + (brandSuitability / 100.0) * 0.55).coerceIn(0.85, 1.40)
        val liveMult = (0.90 + (loyalty / 100.0) * 0.35).coerceIn(0.90, 1.25)

        val explanation = when {
            overall >= 80 -> "Elite creator standing — strong trust & active communities boost sponsorships and live turnout."
            overall >= 60 -> "Solid creator momentum — consistent posts and community events are lifting audience loyalty."
            communityLeadership < 45 -> "Engage your community with polls or events to unlock stronger leadership & brand deals."
            else -> "Post consistently and host live Q&As to raise trust, loyalty, and sponsorship offers."
        }

        return CreatorReputationProfile(
            overallScore = overall,
            popularity = popularity,
            audienceTrust = audienceTrust,
            contentConsistency = contentConsistency,
            engagementQuality = engagementQuality,
            communityLeadership = communityLeadership,
            collaborationReputation = collaborationReputation,
            brandSuitability = brandSuitability,
            audienceLoyaltyScore = loyalty,
            sponsorshipMultiplier = sponsorMult,
            liveAttendanceMultiplier = liveMult,
            summaryExplanation = explanation
        )
    }

    // --- 2. DYNAMIC SIMULATED TREND RADAR 2.0 (8 CATEGORIES + LIFECYCLE) ---

    enum class TrendLifecycle(val label: String, val reachMultiplier: Double, val colorHex: Long) {
        EMERGING("Emerging", 1.22, 0xFF00C2A8L),
        TRENDING("Trending", 1.42, 0xFFF59E0BL),
        PEAK("Peak", 1.65, 0xFFE1306CL),
        DECLINING("Declining", 0.92, 0xFF8B949EL)
    }

    enum class CompetitionLevel(val label: String) {
        LOW("Low"),
        MEDIUM("Medium"),
        HIGH("High")
    }

    data class SimulatedTrend(
        val id: String,
        val category: String,
        val topic: String,
        val hashtag: String,
        val formatHint: String,
        val lifecycle: TrendLifecycle,
        val relevancePct: Int,
        val competition: CompetitionLevel,
        val isSimulatedNotice: String = "Simulated FameGram Trend"
    ) {
        val reachBoostMultiplier: Double get() = lifecycle.reachMultiplier
        val isSimulatedTrendLabel: String get() = isSimulatedNotice
    }

    val TREND_CATEGORIES = listOf(
        "Gaming", "Entertainment", "Technology", "Lifestyle",
        "Music", "Sports", "Education", "Comedy"
    )

    private val BASE_TRENDS = listOf(
        Triple("Gaming", "Zero-HUD Rank Challenge", "#ZeroHudRank"),
        Triple("Entertainment", "30-Second Plot Twist", "#30SecTwist"),
        Triple("Technology", "Minimalist Desk Build", "#DeskBuild26"),
        Triple("Lifestyle", "24h Creative Reset", "#CreativeReset"),
        Triple("Music", "One-Take Acoustic Loop", "#OneTakeLoop"),
        Triple("Sports", "60-Second Skill Drill", "#SkillDrill60"),
        Triple("Education", "Explain Like I'm 10", "#MicroLesson"),
        Triple("Comedy", "Creator Behind-the-Scenes Fail", "#StudioOuttakes"),
        Triple("Gaming", "Co-Op Boss Clutch", "#BossClutch"),
        Triple("Technology", "AI Workflow Speedrun", "#WorkflowSpeedrun"),
        Triple("Lifestyle", "Golden Hour Framing", "#GoldenFrame"),
        Triple("Music", "Midnight Synth Session", "#MidnightSynth")
    )

    fun getSimulatedTrends(
        nowMs: Long = System.currentTimeMillis(),
        creatorCategory: String = "",
        categoryFilter: String = "All"
    ): List<SimulatedTrend> {
        val hourSlot = (nowMs / 3_600_000L).coerceAtLeast(0L)
        val lifecycles = TrendLifecycle.entries
        val formats = listOf("Reel", "Live", "Post", "Story")
        val competitions = CompetitionLevel.entries

        return BASE_TRENDS.mapIndexed { idx, (cat, topic, tag) ->
            val phaseIdx = ((hourSlot + idx * 3L) % lifecycles.size).toInt()
            val lifecycle = lifecycles[phaseIdx]
            val comp = competitions[abs(idx + hourSlot.toInt()) % competitions.size]
            val catMatch = cat.equals(creatorCategory.trim(), ignoreCase = true) ||
                creatorCategory.lowercase().contains(cat.lowercase().take(4))
            val baseRel = if (catMatch) 84 else 52
            val relevance = (baseRel + (abs((idx * 17 + hourSlot).toInt()) % 15)).coerceIn(40, 99)
            SimulatedTrend(
                id = "sim_trend_${idx}_$phaseIdx",
                category = cat,
                topic = topic,
                hashtag = tag,
                formatHint = formats[idx % formats.size],
                lifecycle = lifecycle,
                relevancePct = relevance,
                competition = comp
            )
        }.filter {
            categoryFilter == "All" || it.category.equals(categoryFilter, ignoreCase = true)
        }.sortedByDescending { it.relevancePct }
    }

    // --- 3. GAMEPLAY MISSIONS (DAILY / WEEKLY / LONG-TERM) ---

    enum class MissionCadence(val label: String) {
        DAILY("Daily"),
        WEEKLY("Weekly"),
        MILESTONE("Milestone")
    }

    data class CreatorMission(
        val id: String,
        val cadence: MissionCadence,
        val title: String,
        val description: String,
        val progress: Long,
        val target: Long,
        val rewardCoins: Long,
        val rewardReputation: Long = 12L,
        val isCompleted: Boolean,
        val isClaimed: Boolean
    ) {
        val progressFraction: Float
            get() = if (target > 0L) (progress.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f
    }

    fun evaluateEcosystemMissions(
        profile: PlayerProfile,
        posts: List<CreatorPost> = emptyList(),
        communities: List<Community>,
        liveSessionsCount: Int = 0,
        claimedIds: Set<String> = emptySet(),
        nowMs: Long = System.currentTimeMillis()
    ): List<CreatorMission> {
        val dayKey = nowMs / 86_400_000L
        val weekKey = dayKey / 7L
        val maxHealth = communities.maxOfOrNull { it.healthScore } ?: 0
        val totalEvents = communities.sumOf { it.eventsCompletedCount }
        val totalPollVotes = communities.sumOf { it.activePollVotesCount }

        val mLiveId = "eco_daily_live_$dayKey"
        val mPostId = "eco_daily_posts_$dayKey"
        val mHealthId = "eco_weekly_health_$weekKey"
        val mPollId = "eco_weekly_poll_$weekKey"
        val mEventId = "eco_milestone_event"
        val mRepId = "eco_milestone_rep"

        return listOf(
            CreatorMission(
                id = mLiveId,
                cadence = MissionCadence.DAILY,
                title = "Host a Live Session",
                description = "Go live with your followers or community and finish a stream",
                progress = min(liveSessionsCount.toLong(), 1L),
                target = 1L,
                rewardCoins = 120L,
                rewardReputation = 8L,
                isCompleted = liveSessionsCount >= 1,
                isClaimed = mLiveId in claimedIds
            ),
            CreatorMission(
                id = mPostId,
                cadence = MissionCadence.DAILY,
                title = "Publish 3 Creator Posts",
                description = "Maintain posting cadence to raise consistency & audience trust",
                progress = min(posts.size.toLong(), 3L),
                target = 3L,
                rewardCoins = 100L,
                rewardReputation = 6L,
                isCompleted = posts.size >= 3,
                isClaimed = mPostId in claimedIds
            ),
            CreatorMission(
                id = mHealthId,
                cadence = MissionCadence.WEEKLY,
                title = "Reach Healthy Community (70+)",
                description = "Keep your community health at 70/100 or higher",
                progress = min(maxHealth.toLong(), 70L),
                target = 70L,
                rewardCoins = 220L,
                rewardReputation = 15L,
                isCompleted = maxHealth >= 70,
                isClaimed = mHealthId in claimedIds
            ),
            CreatorMission(
                id = mPollId,
                cadence = MissionCadence.WEEKLY,
                title = "Rally 50 Community Poll Votes",
                description = "Run engaging polls inside your communities",
                progress = min(totalPollVotes, 50L),
                target = 50L,
                rewardCoins = 180L,
                rewardReputation = 12L,
                isCompleted = totalPollVotes >= 50L,
                isClaimed = mPollId in claimedIds
            ),
            CreatorMission(
                id = mEventId,
                cadence = MissionCadence.MILESTONE,
                title = "Organize a Community Event",
                description = "Launch and complete a community Q&A, challenge, or live event",
                progress = min(totalEvents, 1L),
                target = 1L,
                rewardCoins = 300L,
                rewardReputation = 20L,
                isCompleted = totalEvents >= 1L,
                isClaimed = mEventId in claimedIds
            ),
            CreatorMission(
                id = mRepId,
                cadence = MissionCadence.MILESTONE,
                title = "Grow Creator Reputation to 500",
                description = "Build trust, community activity, and audience loyalty",
                progress = min(profile.reputation, 500L),
                target = 500L,
                rewardCoins = 400L,
                rewardReputation = 25L,
                isCompleted = profile.reputation >= 500L,
                isClaimed = mRepId in claimedIds
            )
        )
    }

    // --- 4. CENTRALIZED INPUT VALIDATION & SAFETY GUARD (SECTION 27) ---

    fun validateLiveTitle(title: String): String? {
        val clean = title.trim()
        return when {
            clean.length < 3 -> "Enter a live stream title (at least 3 characters)."
            clean.length > 90 -> "Live stream title must be 90 characters or fewer."
            else -> null
        }
    }

    fun validateCommunityPoll(
        question: String,
        options: List<String>,
        durationHours: Long = 0L
    ): String? {
        val cleanQ = question.trim()
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        return when {
            cleanQ.length < 3 -> "Poll question must be at least 3 characters."
            cleanQ.length > 180 -> "Poll question must be 180 characters or fewer."
            cleanOpts.size < 2 -> "Add at least 2 distinct poll options."
            cleanOpts.size > 6 -> "Polls support up to 6 options."
            durationHours !in 0L..168L -> "Poll duration must be between 0 and 168 hours."
            else -> null
        }
    }

    fun validateChannelName(name: String, existingChannels: List<String> = emptyList()): String? {
        val clean = name.trim()
        return when {
            clean.length < 2 -> "Channel name must be at least 2 characters."
            clean.length > 28 -> "Channel name must be 28 characters or fewer."
            existingChannels.any { it.equals(clean, ignoreCase = true) } ->
                "A channel named \"$clean\" already exists."
            existingChannels.size >= 12 -> "Communities support up to 12 channels."
            else -> null
        }
    }

    fun safeAddNonNegative(a: Long, b: Long, cap: Long = Long.MAX_VALUE / 2L): Long {
        val safeA = a.coerceAtLeast(0L)
        val safeB = b.coerceAtLeast(0L)
        return if (safeA > cap - safeB) cap else (safeA + safeB)
    }

    fun safeSpendBalance(balance: Long, cost: Long): Long? {
        if (cost < 0L || balance < cost) return null
        return (balance - cost).coerceAtLeast(0L)
    }

    fun userSafeErrorMessage(error: Throwable?, fallback: String = "Something went wrong. Please try again."): String {
        val raw = error?.message?.trim().orEmpty()
        if (raw.isBlank()) return fallback
        val lower = raw.lowercase()
        return when {
            lower.contains("permission_denied") || lower.contains("permission denied") ->
                "You don't have permission for this action. Check your sign-in status and try again."
            lower.contains("unavailable") || lower.contains("network") || lower.contains("timeout") ->
                "Connection interrupted. Your progress is safe — please retry once back online."
            lower.contains("exception") || lower.contains("java.") || lower.contains("kotlin.") ->
                fallback
            else -> raw.take(160)
        }
    }
}
