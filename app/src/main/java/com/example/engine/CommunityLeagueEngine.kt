package com.example.engine

import com.example.model.Community
import com.example.model.CommunityPost
import com.example.model.PromotionCampaign
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Community 2.0 Global League, Rolling Leaderboards, Gamification (Tiers, Milestones, Missions),
 * and Reconciled Analytics Engine.
 *
 * Key integrity guarantees:
 * - Rolling 24h / 48h / 7d / 30d / 365d growth is computed strictly from timestamped
 *   `Community.growthBuckets` (hourly `h_`/`hl_` and daily `d_`/`dl_` buckets).
 * - Never fabricates fake historical growth for pre-migration communities; returns an
 *   honest `hasSufficientHistory = false` status instead.
 * - Deterministic tie-breaking: primaryScore desc -> netGrowth desc -> totalMembers desc -> id asc.
 */
object CommunityLeagueEngine {

    const val ONE_HOUR_MS = 3_600_000L
    const val ONE_DAY_MS = 86_400_000L
    private const val MAX_HOURLY_RETENTION_HOURS = 192L // 8 days of hourly buckets
    private const val MAX_DAILY_RETENTION_DAYS = 370L   // 370 days of daily buckets

    enum class LeaderboardPeriod(
        val id: String,
        val label: String,
        val shortLabel: String,
        val hours: Long
    ) {
        HOURS_24("24H", "Last 24 Hours", "24h", 24L),
        HOURS_48("48H", "Last 48 Hours", "48h", 48L),
        DAYS_7("7D", "Last 7 Days", "7d", 168L),
        DAYS_30("30D", "Last 30 Days", "30d", 720L),
        DAYS_365("365D", "Last 365 Days", "365d", 8760L);

        companion object {
            fun fromId(raw: String?): LeaderboardPeriod =
                entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: HOURS_24
        }
    }

    enum class LeaderboardMode(val id: String, val label: String) {
        FASTEST_GROWING("FASTEST_GROWING", "Fastest Growing"),
        MOST_MEMBERS("MOST_MEMBERS", "Most Members"),
        MOST_ACTIVE("MOST_ACTIVE", "Most Active"),
        CATEGORY_LEADERS("CATEGORY_LEADERS", "Category Leaders")
    }

    enum class LeagueTier(
        val id: String,
        val label: String,
        val minMembers: Long,
        val badgeColorHex: Long
    ) {
        BRONZE("BRONZE", "Bronze", 0L, 0xFFCD7F32),
        SILVER("SILVER", "Silver", 500L, 0xFFB0BEC5),
        GOLD("GOLD", "Gold", 2_500L, 0xFFF5B727),
        PLATINUM("PLATINUM", "Platinum", 10_000L, 0xFF38BDF8),
        DIAMOND("DIAMOND", "Diamond", 50_000L, 0xFF818CF8),
        ELITE("ELITE", "Elite", 250_000L, 0xFFEC4899),
        LEGENDARY("LEGENDARY", "Legendary", 1_000_000L, 0xFFFF6B35);

        companion object {
            fun forMemberCount(members: Long): LeagueTier =
                entries.lastOrNull { members >= it.minMembers } ?: BRONZE

            fun nextTier(current: LeagueTier): LeagueTier? {
                val idx = entries.indexOf(current)
                return entries.getOrNull(idx + 1)
            }
        }
    }

    data class PeriodGrowthStats(
        val period: LeaderboardPeriod,
        val grossJoins: Long,
        val departures: Long,
        val netNewMembers: Long,
        val hasSufficientHistory: Boolean
    )

    data class LeaderboardEntry(
        val rank: Int,
        val community: Community,
        val tier: LeagueTier,
        val periodStats: PeriodGrowthStats,
        val activityScore: Long,
        val rankMovement: Int, // positive = moved up, negative = moved down, 0 = unchanged
        val isPlayerOwned: Boolean,
        val isPlayerJoined: Boolean
    )

    data class LeaderboardSnapshot(
        val period: LeaderboardPeriod,
        val mode: LeaderboardMode,
        val categoryFilter: String,
        val topEntries: List<LeaderboardEntry>,
        val playerCommunityEntries: List<LeaderboardEntry>,
        val totalEvaluated: Int,
        val insufficientHistoryCount: Int
    )

    data class CommunityMilestoneDef(
        val id: String,
        val title: String,
        val description: String,
        val coinReward: Long,
        val reputationReward: Long,
        val achieved: Boolean,
        val claimed: Boolean,
        val progressLabel: String
    )

    data class CommunityMissionDef(
        val id: String,
        val cadence: String, // DAILY, WEEKLY
        val title: String,
        val description: String,
        val currentValue: Long,
        val targetValue: Long,
        val coinReward: Long,
        val completed: Boolean,
        val claimed: Boolean
    ) {
        val progressFraction: Float
            get() = if (targetValue > 0L) (currentValue.toFloat() / targetValue.toFloat()).coerceIn(0f, 1f) else 0f
    }

    data class GrowthChartPoint(
        val label: String,
        val netJoins: Long,
        val grossJoins: Long
    )

    data class CommunityAnalyticsSummary(
        val totalMembers: Long,
        val realMembers: Long,
        val simulatedMembers: Long,
        val growth24h: PeriodGrowthStats,
        val growth48h: PeriodGrowthStats,
        val growth7d: PeriodGrowthStats,
        val growth30d: PeriodGrowthStats,
        val growth365d: PeriodGrowthStats,
        val totalMembersLost: Long,
        val activeMembersEstimate: Long,
        val engagementRatePct: Double,
        val promoConversionRatePct: Double,
        val pollVotesTotal: Long,
        val globalRank: Int,
        val leagueTier: LeagueTier,
        val bestPerformingPromo: PromotionCampaign?,
        val acquisitionBySource: Map<String, Long>,
        val last7DaysChart: List<GrowthChartPoint>
    )

    // --- BUCKET RECORDING & ROLLING WINDOW QUERIES ---

    fun hourBucketKey(epochMs: Long): String = "h_${epochMs / ONE_HOUR_MS}"
    fun hourLossBucketKey(epochMs: Long): String = "hl_${epochMs / ONE_HOUR_MS}"
    fun dayBucketKey(epochMs: Long): String = "d_${epochMs / ONE_DAY_MS}"
    fun dayLossBucketKey(epochMs: Long): String = "dl_${epochMs / ONE_DAY_MS}"

    /**
     * Records gross joins and departures into bounded hourly & daily rolling buckets.
     * Prunes stale keys so the Firestore map never grows unboundedly.
     */
    fun recordGrowthInBuckets(
        existingBuckets: Map<String, Long>,
        joinedDelta: Long,
        lostDelta: Long = 0L,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Map<String, Long> {
        val currentHour = nowEpochMs / ONE_HOUR_MS
        val currentDay = nowEpochMs / ONE_DAY_MS
        val minKeepHour = currentHour - MAX_HOURLY_RETENTION_HOURS
        val minKeepDay = currentDay - MAX_DAILY_RETENTION_DAYS

        val result = LinkedHashMap<String, Long>()
        existingBuckets.forEach { (k, v) ->
            if (v <= 0L) return@forEach
            val keep = when {
                k.startsWith("h_") -> (k.removePrefix("h_").toLongOrNull() ?: 0L) >= minKeepHour
                k.startsWith("hl_") -> (k.removePrefix("hl_").toLongOrNull() ?: 0L) >= minKeepHour
                k.startsWith("d_") -> (k.removePrefix("d_").toLongOrNull() ?: 0L) >= minKeepDay
                k.startsWith("dl_") -> (k.removePrefix("dl_").toLongOrNull() ?: 0L) >= minKeepDay
                else -> false
            }
            if (keep) result[k] = v
        }

        if (joinedDelta > 0L) {
            val hk = hourBucketKey(nowEpochMs)
            val dk = dayBucketKey(nowEpochMs)
            result[hk] = (result[hk] ?: 0L) + joinedDelta
            result[dk] = (result[dk] ?: 0L) + joinedDelta
        }
        if (lostDelta > 0L) {
            val hlk = hourLossBucketKey(nowEpochMs)
            val dlk = dayLossBucketKey(nowEpochMs)
            result[hlk] = (result[hlk] ?: 0L) + lostDelta
            result[dlk] = (result[dlk] ?: 0L) + lostDelta
        }
        return result
    }

    /**
     * Computes exact rolling growth for [period] strictly from recorded `growthBuckets`.
     * Never fabricates pre-migration history: if no growth buckets exist and `historyStartedAtEpochMs == 0L`,
     * returns `hasSufficientHistory = false` with 0 net growth.
     */
    fun computePeriodGrowth(
        community: Community,
        period: LeaderboardPeriod,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PeriodGrowthStats {
        val buckets = community.growthBuckets
        val hasHistoryMarker = buckets.isNotEmpty() || community.historyStartedAtEpochMs > 0L
        if (!hasHistoryMarker) {
            return PeriodGrowthStats(
                period = period,
                grossJoins = 0L,
                departures = 0L,
                netNewMembers = 0L,
                hasSufficientHistory = false
            )
        }

        val useHourly = period == LeaderboardPeriod.HOURS_24 ||
            period == LeaderboardPeriod.HOURS_48 ||
            period == LeaderboardPeriod.DAYS_7

        var gross = 0L
        var lost = 0L

        if (useHourly) {
            val currentHour = nowEpochMs / ONE_HOUR_MS
            val minHour = currentHour - (period.hours - 1L)
            buckets.forEach { (key, count) ->
                if (count <= 0L) return@forEach
                when {
                    key.startsWith("h_") -> {
                        val h = key.removePrefix("h_").toLongOrNull() ?: return@forEach
                        if (h in minHour..currentHour) gross += count
                    }
                    key.startsWith("hl_") -> {
                        val h = key.removePrefix("hl_").toLongOrNull() ?: return@forEach
                        if (h in minHour..currentHour) lost += count
                    }
                }
            }
        } else {
            val currentDay = nowEpochMs / ONE_DAY_MS
            val days = (period.hours / 24L).coerceAtLeast(1L)
            val minDay = currentDay - (days - 1L)
            buckets.forEach { (key, count) ->
                if (count <= 0L) return@forEach
                when {
                    key.startsWith("d_") -> {
                        val d = key.removePrefix("d_").toLongOrNull() ?: return@forEach
                        if (d in minDay..currentDay) gross += count
                    }
                    key.startsWith("dl_") -> {
                        val d = key.removePrefix("dl_").toLongOrNull() ?: return@forEach
                        if (d in minDay..currentDay) lost += count
                    }
                }
            }
        }

        return PeriodGrowthStats(
            period = period,
            grossJoins = gross,
            departures = lost,
            netNewMembers = gross - lost,
            hasSufficientHistory = true
        )
    }

    /**
     * Computes deterministic activity score used for `MOST_ACTIVE` mode.
     */
    fun computeActivityScore(community: Community, growth24h: PeriodGrowthStats): Long {
        return (community.postCount * 45L) +
            (community.activePollVotesCount * 3L) +
            (growth24h.grossJoins.coerceAtLeast(0L) * 2L) +
            (community.activePromotionsCount * 120L)
    }

    /**
     * Builds the Global Community League Leaderboard for the selected rolling period, mode,
     * category filter, and optional search query.
     *
     * Deterministic tie-breaking:
     * 1. Primary metric descending
     * 2. Period net new members descending
     * 3. Total reconciled members descending
     * 4. Community ID ascending
     */
    fun buildLeaderboard(
        communities: List<Community>,
        period: LeaderboardPeriod,
        mode: LeaderboardMode = LeaderboardMode.FASTEST_GROWING,
        categoryFilter: String = "All",
        searchQuery: String = "",
        playerUserId: String = "",
        playerProfileId: String = "",
        joinedCommunityIds: Set<String> = emptySet(),
        nowEpochMs: Long = System.currentTimeMillis(),
        topLimit: Int = 100
    ): LeaderboardSnapshot {
        val q = searchQuery.trim().lowercase()
        val eligible = communities.filter { c ->
            val catOk = categoryFilter == "All" || c.category.equals(categoryFilter, ignoreCase = true)
            val queryOk = q.isEmpty() ||
                c.name.lowercase().contains(q) ||
                c.category.lowercase().contains(q) ||
                c.ownerHandle.lowercase().contains(q)
            catOk && queryOk
        }

        data class ScoredRow(
            val community: Community,
            val stats: PeriodGrowthStats,
            val activityScore: Long,
            val primaryScore: Long,
            val hasSufficientHistory: Boolean
        )

        val rows = eligible.map { c ->
            val stats = computePeriodGrowth(c, period, nowEpochMs)
            val growth24 = if (period == LeaderboardPeriod.HOURS_24) stats else computePeriodGrowth(c, LeaderboardPeriod.HOURS_24, nowEpochMs)
            val activity = computeActivityScore(c, growth24)
            val primary = when (mode) {
                LeaderboardMode.FASTEST_GROWING -> if (stats.hasSufficientHistory) stats.netNewMembers else Long.MIN_VALUE / 2
                LeaderboardMode.MOST_MEMBERS -> c.reconciledMemberCount
                LeaderboardMode.MOST_ACTIVE -> activity
                LeaderboardMode.CATEGORY_LEADERS -> if (stats.hasSufficientHistory) {
                    stats.netNewMembers * 3L + c.reconciledMemberCount
                } else {
                    c.reconciledMemberCount
                }
            }
            ScoredRow(
                community = c,
                stats = stats,
                activityScore = activity,
                primaryScore = primary,
                hasSufficientHistory = stats.hasSufficientHistory
            )
        }

        val sorted = rows.sortedWith(
            compareByDescending<ScoredRow> { it.primaryScore }
                .thenByDescending { it.stats.netNewMembers }
                .thenByDescending { it.community.reconciledMemberCount }
                .thenBy { it.community.id }
        )

        val finalList = if (mode == LeaderboardMode.CATEGORY_LEADERS && categoryFilter == "All") {
            // Best community per category first, followed by runners-up
            val seenCats = mutableSetOf<String>()
            val leaders = sorted.filter { seenCats.add(it.community.category.lowercase()) }
            val rest = sorted.filterNot { it in leaders }
            leaders + rest
        } else {
            sorted
        }

        val entries = finalList.mapIndexed { idx, row ->
            val rank = idx + 1
            val prev = row.community.previousRank24h
            val movement = if (prev > 0) prev - rank else 0
            val isOwner = !row.community.isSimulatedSeed &&
                playerUserId.isNotBlank() &&
                row.community.ownerUid == playerUserId &&
                ProfileIsolationEngine.belongsToActiveProfile(row.community.ownerProfileId, playerProfileId)
            val isJoined = row.community.id in joinedCommunityIds || isOwner
            LeaderboardEntry(
                rank = rank,
                community = row.community,
                tier = LeagueTier.forMemberCount(row.community.reconciledMemberCount),
                periodStats = row.stats,
                activityScore = row.activityScore,
                rankMovement = movement,
                isPlayerOwned = isOwner,
                isPlayerJoined = isJoined
            )
        }

        val insufficientCount = entries.count { !it.periodStats.hasSufficientHistory }
        return LeaderboardSnapshot(
            period = period,
            mode = mode,
            categoryFilter = categoryFilter,
            topEntries = entries.take(topLimit),
            playerCommunityEntries = entries.filter { it.isPlayerOwned },
            totalEvaluated = entries.size,
            insufficientHistoryCount = insufficientCount
        )
    }

    // --- MILESTONES & MISSIONS ---

    fun evaluateMilestones(
        community: Community,
        globalRank: Int,
        categoryRank: Int
    ): List<CommunityMilestoneDef> {
        val members = community.reconciledMemberCount
        val claimed = community.claimedMilestoneIds.toSet()

        fun item(
            id: String,
            title: String,
            desc: String,
            coins: Long,
            rep: Long,
            achieved: Boolean,
            progress: String
        ) = CommunityMilestoneDef(
            id = id,
            title = title,
            description = desc,
            coinReward = coins,
            reputationReward = rep,
            achieved = achieved,
            claimed = id in claimed,
            progressLabel = progress
        )

        return listOf(
            item("cm_100", "100 Members", "Grow your community to 100 members", 100L, 15L, members >= 100L, "${min(members, 100L)}/100"),
            item("cm_1k", "1K Club", "Reach 1,000 community members", 250L, 40L, members >= 1_000L, "${min(members, 1_000L)}/1,000"),
            item("cm_10k", "10K Movement", "Reach 10,000 community members", 600L, 90L, members >= 10_000L, "${min(members, 10_000L)}/10,000"),
            item("cm_100k", "100K Powerhouse", "Reach 100,000 community members", 1_500L, 200L, members >= 100_000L, "${min(members, 100_000L)}/100,000"),
            item("cm_1m", "1M Legend", "Reach 1,000,000 community members", 5_000L, 500L, members >= 1_000_000L, "${min(members, 1_000_000L)}/1M"),
            item("cm_top100", "Global Top 100", "Enter the Global Community League Top 100", 300L, 50L, globalRank in 1..100, if (globalRank > 0) "Rank #$globalRank" else "Unranked"),
            item("cm_cat1", "Category Leader", "Claim #1 in ${community.category}", 800L, 120L, categoryRank == 1, if (categoryRank > 0) "#$categoryRank in ${community.category}" else "Unranked"),
            item("cm_global1", "Global #1 Community", "Hold #1 on the Global Community League", 2_500L, 350L, globalRank == 1, if (globalRank > 0) "Rank #$globalRank" else "Unranked")
        )
    }

    fun evaluateMissions(
        community: Community,
        posts: List<CommunityPost>,
        campaigns: List<PromotionCampaign>,
        categoryRank: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<CommunityMissionDef> {
        val claimed = community.claimedMissionIds.toSet()
        val dayKey = nowEpochMs / ONE_DAY_MS
        val weekKey = dayKey / 7L
        val growth24 = computePeriodGrowth(community, LeaderboardPeriod.HOURS_24, nowEpochMs).netNewMembers.coerceAtLeast(0L)
        val totalPosts = max(community.postCount, posts.size.toLong())
        val commCampaigns = campaigns.count { it.targetCommunityId == community.id }
        val totalPollVotes = max(
            community.activePollVotesCount,
            posts.filter { it.postType == "POLL" }.sumOf { it.effectivePollVotes().sum() }
        )

        val m1Id = "daily_grow_500_$dayKey"
        val m2Id = "daily_posts_3_$dayKey"
        val m3Id = "daily_promo_1_$dayKey"
        val m4Id = "weekly_poll_100_$weekKey"
        val m5Id = "weekly_top10_cat_$weekKey"

        return listOf(
            CommunityMissionDef(
                id = m1Id,
                cadence = "DAILY",
                title = "Gain 500 Members in 24h",
                description = "Promote via Stories, Feed, Reels, Bio, or Ads",
                currentValue = min(growth24, 500L),
                targetValue = 500L,
                coinReward = 120L,
                completed = growth24 >= 500L,
                claimed = m1Id in claimed
            ),
            CommunityMissionDef(
                id = m2Id,
                cadence = "DAILY",
                title = "Publish 3 Community Posts",
                description = "Keep your members engaged with updates & discussions",
                currentValue = min(totalPosts, 3L),
                targetValue = 3L,
                coinReward = 80L,
                completed = totalPosts >= 3L,
                claimed = m2Id in claimed
            ),
            CommunityMissionDef(
                id = m3Id,
                cadence = "DAILY",
                title = "Run a Community Promotion",
                description = "Launch a Story, Post, Reel, or Ad campaign",
                currentValue = min(commCampaigns.toLong(), 1L),
                targetValue = 1L,
                coinReward = 100L,
                completed = commCampaigns >= 1,
                claimed = m3Id in claimed
            ),
            CommunityMissionDef(
                id = m4Id,
                cadence = "WEEKLY",
                title = "Receive 100 Poll Votes",
                description = "Create a community poll and rally member votes",
                currentValue = min(totalPollVotes, 100L),
                targetValue = 100L,
                coinReward = 200L,
                completed = totalPollVotes >= 100L,
                claimed = m4Id in claimed
            ),
            CommunityMissionDef(
                id = m5Id,
                cadence = "WEEKLY",
                title = "Reach Top 10 in ${community.category}",
                description = "Climb your category rankings this week",
                currentValue = if (categoryRank in 1..10) 1L else 0L,
                targetValue = 1L,
                coinReward = 350L,
                completed = categoryRank in 1..10,
                claimed = m5Id in claimed
            )
        )
    }

    // --- ANALYTICS DASHBOARD ---

    fun buildAnalyticsSummary(
        community: Community,
        posts: List<CommunityPost>,
        campaigns: List<PromotionCampaign>,
        globalRank: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): CommunityAnalyticsSummary {
        val g24 = computePeriodGrowth(community, LeaderboardPeriod.HOURS_24, nowEpochMs)
        val g48 = computePeriodGrowth(community, LeaderboardPeriod.HOURS_48, nowEpochMs)
        val g7 = computePeriodGrowth(community, LeaderboardPeriod.DAYS_7, nowEpochMs)
        val g30 = computePeriodGrowth(community, LeaderboardPeriod.DAYS_30, nowEpochMs)
        val g365 = computePeriodGrowth(community, LeaderboardPeriod.DAYS_365, nowEpochMs)

        val totalMembers = community.reconciledMemberCount
        val realMembers = community.effectiveRealMemberCount
        val simMembers = community.effectiveSimulatedMemberCount
        val commCampaigns = campaigns.filter { it.targetCommunityId == community.id }
        val totalEligible = commCampaigns.sumOf {
            if (it.eligibleNonMemberReach > 0L) it.eligibleNonMemberReach else it.reach
        }
        val totalPromoJoined = commCampaigns.sumOf { it.membersJoined }
        val promoConvPct = if (totalEligible > 0L) {
            ((totalPromoJoined.toDouble() / totalEligible.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        } else 0.0

        val pollVotesTotal = max(
            community.activePollVotesCount,
            posts.filter { it.postType == "POLL" }.sumOf { it.effectivePollVotes().sum() }
        )
        val postInteractions = posts.sumOf { it.likesCount + it.comments.size.toLong() } + pollVotesTotal
        val activeMembersEstimate = if (totalMembers > 0L) {
            (totalMembers * 0.24 + g24.grossJoins * 0.65 + postInteractions).roundToLong()
                .coerceIn(min(1L, totalMembers), totalMembers)
        } else 0L
        val engagementRatePct = if (totalMembers > 0L) {
            ((activeMembersEstimate.toDouble() / totalMembers.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        } else 0.0

        val bestPromo = commCampaigns.maxByOrNull { it.membersJoined }

        // Build reconciled acquisition breakdown across all 7 canonical sources
        val sources = linkedMapOf(
            "STORY" to (community.acquisitionBySource["STORY"] ?: 0L),
            "POST" to (community.acquisitionBySource["POST"] ?: 0L),
            "REEL" to (community.acquisitionBySource["REEL"] ?: 0L),
            "BIO" to (community.acquisitionBySource["BIO"] ?: 0L),
            "AD" to (community.acquisitionBySource["AD"] ?: 0L),
            "ORGANIC" to (community.acquisitionBySource["ORGANIC"] ?: 0L),
            "DIRECT" to (community.acquisitionBySource["DIRECT"] ?: 0L)
        )

        // Build 7-day daily growth chart from real `d_`/`dl_` buckets
        val currentDay = nowEpochMs / ONE_DAY_MS
        val chartPoints = (6 downTo 0).map { offset ->
            val day = currentDay - offset
            val gross = community.growthBuckets["d_$day"] ?: 0L
            val lost = community.growthBuckets["dl_$day"] ?: 0L
            val label = if (offset == 0) "Today" else "D-$offset"
            GrowthChartPoint(label = label, netJoins = gross - lost, grossJoins = gross)
        }

        return CommunityAnalyticsSummary(
            totalMembers = totalMembers,
            realMembers = realMembers,
            simulatedMembers = simMembers,
            growth24h = g24,
            growth48h = g48,
            growth7d = g7,
            growth30d = g30,
            growth365d = g365,
            totalMembersLost = community.simulatedMembersLostTotal,
            activeMembersEstimate = activeMembersEstimate,
            engagementRatePct = engagementRatePct,
            promoConversionRatePct = promoConvPct,
            pollVotesTotal = pollVotesTotal,
            globalRank = globalRank,
            leagueTier = LeagueTier.forMemberCount(totalMembers),
            bestPerformingPromo = bestPromo,
            acquisitionBySource = sources,
            last7DaysChart = chartPoints
        )
    }
}
