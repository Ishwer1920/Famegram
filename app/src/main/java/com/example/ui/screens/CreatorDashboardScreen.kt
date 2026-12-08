package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCount
import com.example.engine.CelebrityCatalog
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.BrandSponsorship
import com.example.model.ChatThread
import com.example.model.CreatorPost
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import com.example.ui.components.AnimatedCompactCounterText
import com.example.ui.components.AnimatedHorizontalMetricBar
import com.example.ui.components.AnimatedMiniCompletionRing
import com.example.ui.components.AnimatedStackedDonutChart
import com.example.ui.components.AnimatedStatKpiCard
import com.example.ui.components.AnimatedVerticalBarChart
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.CreatorCredCircularGauge
import com.example.ui.components.DonutChartSegment
import com.example.ui.components.InteractiveGrowthAreaChart
import com.example.ui.components.MediaArtwork
import com.example.ui.components.StatisticsMath
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoinGold
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandVerifiedBlue
import com.example.ui.theme.BrandViolet
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorDashboardScreen(
    profile: PlayerProfile,
    posts: List<CreatorPost>,
    sponsorships: List<BrandSponsorship>,
    chatThreads: List<ChatThread> = emptyList(),
    promotions: List<PromotionCampaign> = emptyList(),
    onBack: () -> Unit,
    onAcceptDeal: (BrandSponsorship) -> Unit,
    onDeclineDeal: (BrandSponsorship) -> Unit,
    onRefreshOffers: () -> Unit,
    onOpenChat: (DirectoryPersona) -> Unit = {},
    onOpenCollaborations: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
    onOpenVerification: () -> Unit = {},
    onPromotePost: (CreatorPost) -> Unit = {},
    communities: List<com.example.model.Community> = emptyList(),
    onExploreTrend: (String) -> Unit = {},
    liveSessions: List<com.example.model.LiveStreamSession> = emptyList(),
    claimedEcosystemMissionIds: Set<String> = emptySet(),
    onClaimEcosystemMission: (com.example.engine.CreatorEcosystemEngine.CreatorMission) -> Unit = {},
    onOpenGoLive: () -> Unit = {},
    onFlexMilestone: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Analytics, 1=Loyalty, 2=Brand Deals, 3=Milestones
    var weeklyPeriod by remember { mutableStateOf(true) }

    val totalInteractions = profile.totalLikes + profile.totalComments + profile.totalShares
    val totalSaves = remember(posts) { posts.sumOf { it.savesCount } }
    val avgWatchSec = remember(posts) {
        val reels = posts.filter { it.mediaType == "REEL" }
        if (reels.isEmpty()) 0L else reels.sumOf { it.avgWatchSeconds } / reels.size
    }
    val avgCompletion = remember(posts) {
        val reels = posts.filter { it.mediaType == "REEL" }
        if (reels.isEmpty()) 0L else reels.sumOf { it.completionRatePct } / reels.size
    }
    val engagementRate = remember(profile.followerCount, totalInteractions, profile.totalReach) {
        val denom = profile.followerCount.coerceAtLeast(profile.totalReach).coerceAtLeast(1L)
        ((totalInteractions.toDouble() / denom.toDouble()) * 100.0).coerceIn(0.0, 99.9)
    }
    val bestPost = remember(posts) {
        posts.maxByOrNull { it.likesCount + it.viewsCount }
    }
    val followerGrowth = remember(profile.growthHistory) {
        if (profile.growthHistory.size >= 2) {
            (profile.growthHistory.last() - profile.growthHistory.first()).coerceAtLeast(0L)
        } else {
            profile.followerCount
        }
    }
    val demographics = remember(profile.category, profile.followerCount) {
        QuotaAndLoyaltyEngine.computeAudienceDemographics(profile.category, profile.followerCount)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Creator Dashboard", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("dashboard_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                OutlinedButton(
                    onClick = onOpenWallet,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .height(34.dp)
                        .testTag("dashboard_open_wallet")
                ) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = BrandGold, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(formatCompactCount(profile.coins), style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenCollaborations,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .height(34.dp)
                        .testTag("dashboard_open_collabs")
                ) {
                    Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Collabs", style = MaterialTheme.typography.labelMedium)
                }
            }
        )

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Analytics") },
                modifier = Modifier.testTag("dash_tab_analytics")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Loyalty") },
                modifier = Modifier.testTag("dash_tab_loyalty")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Brand Deals") },
                modifier = Modifier.testTag("dash_tab_sponsorships")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Milestones") },
                modifier = Modifier.testTag("dash_tab_milestones")
            )
            Tab(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                text = { Text("Empire & HQ") },
                modifier = Modifier.testTag("dash_tab_empire")
            )
            Tab(
                selected = selectedTab == 5,
                onClick = { selectedTab = 5 },
                text = { Text("Career & Awards") },
                modifier = Modifier.testTag("dash_tab_career_awards")
            )
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "period_toggle") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Creator Insights",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = weeklyPeriod,
                                    onClick = { weeklyPeriod = true },
                                    label = { Text("7D") }
                                )
                                FilterChip(
                                    selected = !weeklyPeriod,
                                    onClick = { weeklyPeriod = false },
                                    label = { Text("30D") }
                                )
                            }
                        }
                    }

                    // FameGram 5.0 Creator Ecosystem Cards (Live Perf, 7D Reputation, Trend Radar 2.0, Missions)
                    item(key = "fg50_live_perf") {
                        CreatorLivePerformanceCard(
                            liveSessions = liveSessions,
                            onOpenGoLive = onOpenGoLive
                        )
                    }
                    item(key = "fg50_reputation_7d") {
                        CreatorReputation7DimensionsCard(
                            profile = profile,
                            posts = posts,
                            communities = communities
                        )
                    }
                    item(key = "fg50_trend_radar_20") {
                        DynamicTrendRadar20Card(onExploreTrend = onExploreTrend)
                    }
                    item(key = "fg50_ecosystem_missions") {
                        CreatorEcosystemMissionsCard(
                            profile = profile,
                            posts = posts,
                            communities = communities,
                            liveSessions = liveSessions,
                            claimedIds = claimedEcosystemMissionIds,
                            onClaimMission = onClaimEcosystemMission
                        )
                    }

                    // Detailed Creator's Hub Bento Stats (Total Reach, Engagement, Follower Growth, Communities, Promotions)
                    item(key = "hub_bento_stats_grid") {
                        val engPctText = String.format(java.util.Locale.US, "%.1f%%", engagementRate)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                com.example.ui.components.BentoStatTile(
                                    label = "Total Reach",
                                    value = formatCompactCount(profile.totalReach),
                                    accent = com.example.ui.theme.ElectricViolet,
                                    subtitle = "${formatCompactCount(profile.totalReelViews)} reel views",
                                    modifier = Modifier.weight(1f)
                                )
                                com.example.ui.components.BentoStatTile(
                                    label = "Engagement",
                                    value = engPctText,
                                    accent = BrandGold,
                                    subtitle = "${formatCompactCount(totalInteractions)} interactions",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                com.example.ui.components.BentoStatTile(
                                    label = "Follower Growth",
                                    value = "+${formatCompactCount(followerGrowth)}",
                                    accent = com.example.ui.theme.NeonCyan,
                                    subtitle = "${profile.dailyLoginStreak.coerceAtLeast(1)}d streak",
                                    modifier = Modifier.weight(1f)
                                )
                                com.example.ui.components.BentoStatTile(
                                    label = "Communities",
                                    value = "${profile.joinedCommunityIds.size}",
                                    accent = BrandEmerald,
                                    subtitle = "${promotions.size} promo(s) • Tap Ads",
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = onOpenWallet)
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenVerification,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (profile.verifiedBadge) "Blue Tick Verified ✓" else "Apply for Blue Tick Verification",
                                    color = com.example.ui.theme.ElectricBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Relocated Creator's Hub Trend Radar (Phase 9)
                    item(key = "creator_hub_trend_radar") {
                        val activeTrends = remember { com.example.engine.ViralGameplayEngine.getActiveTrends() }
                        val trendingCommunities = remember(communities) {
                            communities.sortedByDescending { it.memberCount }.take(3)
                        }
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("creator_hub_trend_radar_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TrendingUp,
                                            contentDescription = "Trend Radar",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Trend Radar",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "Trending hashtags, niches & opportunities for ${profile.category.ifBlank { "Creators" }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "LIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(activeTrends, key = { it.id }) { trend ->
                                        val statusTint = when (trend.status) {
                                            com.example.engine.ViralGameplayEngine.TrendStatus.PEAK -> BrandEmerald
                                            com.example.engine.ViralGameplayEngine.TrendStatus.RISING -> MaterialTheme.colorScheme.primary
                                            com.example.engine.ViralGameplayEngine.TrendStatus.FADING -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        val matchesNiche = profile.interests.any {
                                            trend.hashtag.contains(it, ignoreCase = true) || trend.formatHint.contains(it, ignoreCase = true)
                                        }
                                        Surface(
                                            onClick = { onExploreTrend(trend.hashtag) },
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, statusTint.copy(alpha = 0.42f)),
                                            modifier = Modifier
                                                .width(210.dp)
                                                .testTag("trend_radar_item_${trend.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = trend.hashtag,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = statusTint.copy(alpha = 0.16f)
                                                    ) {
                                                        Text(
                                                            text = trend.status.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = statusTint,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "${trend.audioHook} • ${trend.formatHint}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = if (matchesNiche) "High relevance to your niche • Tap to explore" else "Tap to explore public posts",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (trendingCommunities.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        trendingCommunities.forEach { comm ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { onExploreTrend(comm.category.ifBlank { comm.name }) },
                                                label = {
                                                    Text(
                                                        text = "${comm.category} • ${formatCompactCount(comm.memberCount)}",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Reference-inspired luminous Creator Cred circular progress ring
                    item(key = "creator_cred_ring") {
                        val nextMs = MilestoneAndTaskCatalog.nextMilestoneFor(profile.followerCount)
                        val credPoints = (profile.reputation * 10L + profile.followerCount / 25L + posts.size * 45L).coerceAtLeast(10L)
                        val ringProgress = if (nextMs != null && nextMs.requiredFollowers > 0L) {
                            (profile.followerCount.toFloat() / nextMs.requiredFollowers.toFloat()).coerceIn(0.08f, 1f)
                        } else {
                            1f
                        }
                        CreatorCredCircularGauge(
                            primaryValueText = formatCompactCount(credPoints),
                            primaryLabel = "Creator Cred",
                            badgePillText = nextMs?.let { formatCompactCount(it.requiredFollowers) } ?: "MAX",
                            progress = ringProgress,
                            headline = "Your Influence Score",
                            subtitle = "Amplify your reach, publish authentic posts, reels & live streams to unlock ${nextMs?.title ?: "Global Legend"} status."
                        )
                    }

                    // Interactive Cubic-Bezier Growth Area Chart Card
                    item(key = "growth_chart") {
                        val points = remember(profile.growthHistory, weeklyPeriod) {
                            if (weeklyPeriod) profile.growthHistory.takeLast(7) else profile.growthHistory
                        }
                        val periodDeltaPct = remember(points) {
                            if (points.size >= 2) StatisticsMath.computePercentDelta(points.first(), points.last())
                            else if (profile.followerCount > 0L) 100.0 else 0.0
                        }
                        val pointLabels = remember(points.size, weeklyPeriod) {
                            points.indices.map { idx ->
                                if (weeklyPeriod) "Day ${idx + 1}" else "Pt ${idx + 1}"
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column {
                                        Text(
                                            text = "Total Followers",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        AnimatedCompactCounterText(
                                            targetValue = profile.followerCount,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Surface(color = BrandEmerald.copy(alpha = 0.18f), shape = RoundedCornerShape(50)) {
                                            Text(
                                                text = "+${formatCompactCount(followerGrowth)} (${StatisticsMath.formatPercentDelta(periodDeltaPct)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrandEmerald,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                        Text(
                                            text = if (weeklyPeriod) "Last 7 checkpoints" else "Full history",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                InteractiveGrowthAreaChart(
                                    points = points,
                                    pointLabels = pointLabels,
                                    unitLabel = "followers",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Expanded Animated KPI Grid (Impressions, Engagement, Likes, Comments, Saves, Reels, Watch, Completion, Stories, Shares)
                    item(key = "kpi_grid") {
                        val reachSparkline = remember(profile.growthHistory, profile.totalReach) {
                            if (profile.growthHistory.size >= 2) {
                                profile.growthHistory.takeLast(7).map { (it * 2L).coerceAtLeast(0L) }
                            } else {
                                listOf(0L, profile.totalReach)
                            }
                        }
                        val postLikesSparkline = remember(posts, profile.totalLikes) {
                            val recent = posts.take(7).reversed().map { it.likesCount }
                            if (recent.size >= 2) recent else listOf(0L, profile.totalLikes)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AnimatedStatKpiCard(
                                    label = "Impressions",
                                    numericValue = profile.totalReach,
                                    icon = Icons.Default.Visibility,
                                    accentColor = BrandCopper,
                                    sparklinePoints = reachSparkline,
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedStatKpiCard(
                                    label = "Engagement",
                                    valueText = String.format(Locale.US, "%.1f%%", engagementRate),
                                    icon = Icons.Default.TrendingUp,
                                    accentColor = BrandEmerald,
                                    deltaBadge = if (engagementRate >= 4.0) "Strong" else "Growing",
                                    deltaPositive = true,
                                    sparklinePoints = postLikesSparkline,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AnimatedStatKpiCard(
                                    label = "Total Likes",
                                    numericValue = profile.totalLikes,
                                    icon = Icons.Default.Favorite,
                                    accentColor = BrandCoral,
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedStatKpiCard(
                                    label = "Comments",
                                    numericValue = profile.totalComments,
                                    icon = Icons.Default.ChatBubble,
                                    accentColor = BrandAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedStatKpiCard(
                                    label = "Saves",
                                    numericValue = totalSaves,
                                    icon = Icons.Default.Bookmark,
                                    accentColor = BrandViolet,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AnimatedStatKpiCard(
                                    label = "Reel Views",
                                    numericValue = profile.totalReelViews,
                                    icon = Icons.Default.Movie,
                                    accentColor = BrandGold,
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedStatKpiCard(
                                    label = "Avg Watch",
                                    valueText = "${avgWatchSec}s",
                                    icon = Icons.Default.PlayCircle,
                                    accentColor = BrandVerifiedBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedStatKpiCard(
                                    label = "Completion",
                                    valueText = "${avgCompletion}%",
                                    icon = Icons.Default.CheckCircle,
                                    accentColor = BrandEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AnimatedStatKpiCard(
                                    label = "Story Views",
                                    numericValue = profile.totalStoryViews,
                                    icon = Icons.Default.Insights,
                                    accentColor = BrandViolet,
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedStatKpiCard(
                                    label = "Shares",
                                    numericValue = profile.totalShares,
                                    icon = Icons.Default.Share,
                                    accentColor = BrandCopper,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Views vs Reach vs Impressions Animated Donut Breakdown Card (Phase 13)
                    item(key = "views_reach_impressions_card") {
                        val totalViews = posts.sumOf { it.viewsCount }
                        val uniqueReach = profile.totalReach.coerceAtLeast((totalViews * 0.72).toLong())
                        val totalImpressions = (uniqueReach * 1.38).toLong().coerceAtLeast(totalViews)
                        val funnelSegments = remember(totalViews, uniqueReach, totalImpressions) {
                            listOf(
                                DonutChartSegment("Impressions", totalImpressions, BrandCopper),
                                DonutChartSegment("Unique Reach", uniqueReach, BrandEmerald),
                                DonutChartSegment("Content Views", totalViews, BrandGold)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Insights, contentDescription = null, tint = BrandEmerald, modifier = Modifier.size(20.dp))
                                    Text("Views vs. Reach vs. Impressions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                AnimatedStackedDonutChart(
                                    segments = funnelSegments,
                                    centerValueText = formatCompactCount(totalImpressions),
                                    centerLabel = "Impressions",
                                    ringSize = 136.dp,
                                    strokeWidth = 16.dp
                                )
                                Text(
                                    text = "Tap any slice to inspect. Views count full opens & plays, Reach estimates unique viewers, and Impressions include repeat feed deliveries.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Promotion Analytics Summary Card
                    item(key = "promotion_analytics_summary") {
                        val activePromos = promotions.count { it.status == "ACTIVE" }
                        val promoImpressions = promotions.sumOf { it.impressions }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Campaign, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(20.dp))
                                        Text("Promotions & Discovery Boosts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = "$activePromos active",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (activePromos > 0) BrandEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "${promotions.size} campaigns • ${formatCompactCount(promoImpressions)} organic discovery impressions delivered. Promotions expand feed reach naturally without buying fake likes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onOpenWallet,
                                        modifier = Modifier.weight(1f).testTag("dashboard_wallet_promos_btn")
                                    ) {
                                        Text("Wallet & Analytics")
                                    }
                                    if (bestPost != null) {
                                        Button(
                                            onClick = { onPromotePost(bestPost) },
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandAmber),
                                            modifier = Modifier.weight(1f).testTag("dashboard_promote_top_post_btn")
                                        ) {
                                            Text("Promote Top Post", color = Color(0xFF1A1002), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Best Posting Time Recommendation Card
                    item(key = "best_posting_time") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(28.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Best Posting Window", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Peak simulated audience activity for ${profile.category.ifBlank { "Creators" }} is 7:00 PM – 9:30 PM IST. Reels with trending audio earn up to 2.4x reach.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Simulated Audience Demographics Card
                    item(key = "audience_demographics") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Simulated Audience Demographics",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Age Breakdown",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrandAmber,
                                    fontWeight = FontWeight.Bold
                                )
                                demographics.ageGroups.forEach { (bucket, pct) ->
                                    DemographicBarRow(label = bucket, pct = pct, barColor = BrandAmber)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Top Regions",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrandViolet,
                                    fontWeight = FontWeight.Bold
                                )
                                demographics.topRegions.forEach { (region, pct) ->
                                    DemographicBarRow(label = region, pct = pct, barColor = BrandViolet)
                                }
                            }
                        }
                    }

                    // Animated Spring Vertical Engagement Breakdown Bar Chart
                    item(key = "engagement_bar_chart") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (weeklyPeriod) "Weekly Engagement Mix" else "Monthly Performance Mix",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap any bar to highlight exact interaction volume",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                val multiplier = if (weeklyPeriod) 1L else 4L
                                AnimatedVerticalBarChart(
                                    labels = listOf("Likes", "Comments", "Shares", "Reels", "Stories"),
                                    values = listOf(
                                        (profile.totalLikes * multiplier).coerceAtLeast(0L),
                                        (profile.totalComments * multiplier).coerceAtLeast(0L),
                                        (profile.totalShares * multiplier).coerceAtLeast(0L),
                                        (profile.totalReelViews * multiplier).coerceAtLeast(0L),
                                        (profile.totalStoryViews * multiplier).coerceAtLeast(0L)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Best-Performing Post
                    item(key = "best_post") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = BrandAmber)
                                    Text(
                                        text = "Best-Performing Post",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (bestPost != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        MediaArtwork(
                                            mediaKey = bestPost.mediaKey,
                                            contentDescription = bestPost.caption,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = bestPost.caption,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${formatCompactCount(bestPost.likesCount)} likes • ${formatCompactCount(bestPost.viewsCount)} views • ${formatCompactCount(bestPost.savesCount)} saves",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = BrandCoral
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Publish your first photo or reel to unlock post performance insights.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Relationship & Loyalty Dashboard Tab
                val sortedThreads = remember(chatThreads) {
                    chatThreads.sortedByDescending { it.relationshipLevel }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "loyalty_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "AI Relationship & Loyalty Hub",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Build lasting creator bonds from Stranger (0) to Inner Circle (85+). High loyalty unlocks collabs, shoutouts, and exclusive brand invites.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (sortedThreads.isEmpty()) {
                        item(key = "no_loyalty_yet") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Start chatting with celebrities, rivals, best friends, or brand managers in DMs to build your loyalty network!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(sortedThreads, key = { it.contactId }) { thread ->
                            val persona = CelebrityCatalog.findById(thread.contactId)
                            val tier = QuotaAndLoyaltyEngine.tierForScore(thread.relationshipLevel)
                            val frac = (thread.relationshipLevel.toFloat() / 100f).coerceIn(0f, 1f)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (persona != null) onOpenChat(persona)
                                    }
                                    .testTag("loyalty_card_${thread.contactId}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CreatorAvatar(
                                            initials = persona?.initials ?: thread.contactName.take(2),
                                            colorHex = persona?.avatarColorHex ?: "#E8A23B",
                                            accentHex = persona?.accentColorHex ?: "#FF6B57",
                                            size = 46.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = thread.contactName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "@${thread.contactHandle} • ${thread.contactRole.replace("_", " ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            color = BrandGold.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Favorite, contentDescription = null, tint = BrandGold, modifier = Modifier.size(13.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "${tier.title} (${thread.relationshipLevel})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BrandGold,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    AnimatedHorizontalMetricBar(
                                        label = "Relationship Depth",
                                        progress = frac,
                                        valueText = "${thread.relationshipLevel}/100",
                                        barColor = if (thread.relationshipLevel >= 70) BrandGold else BrandCopper,
                                        secondaryColor = BrandAmber,
                                        barHeight = 7.dp
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Perk: ${tier.description}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (persona != null) {
                                            OutlinedButton(
                                                onClick = { onOpenChat(persona) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Chat", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Brand Sponsorships Tab
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "sponsor_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Brand Sponsorships",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Accept deals, then tag them when creating a Photo or Reel to collect payouts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onRefreshOffers,
                                modifier = Modifier.testTag("refresh_sponsorships_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Check new brand offers")
                            }
                        }
                    }

                    if (sponsorships.isEmpty()) {
                        item(key = "no_deals") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("No Active Offers Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Tap Refresh Offers to check for brands matching your follower count and reputation.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(onClick = onRefreshOffers) {
                                        Text("Find Brand Offers")
                                    }
                                }
                            }
                        }
                    } else {
                        items(sponsorships, key = { it.id }) { deal ->
                            SponsorshipCard(
                                deal = deal,
                                onAccept = { onAcceptDeal(deal) },
                                onDecline = { onDeclineDeal(deal) }
                            )
                        }
                    }
                }
            }

            4 -> {
                CreatorEmpireTabContent(profile = profile)
            }

            5 -> {
                CompetitiveCareerTabContent(
                    profile = profile,
                    posts = posts,
                    communities = communities,
                    liveSessions = liveSessions
                )
            }

            else -> {
                // Zero-to-Star Achievements + 13-Tier Influencer Milestones Tab
                val zeroToStarAchievements = remember(profile, posts, sponsorships) {
                    MilestoneAndTaskCatalog.evaluateZeroToStarAchievements(
                        profile = profile,
                        postsCount = posts.size,
                        hasViralReel = posts.any { it.mediaType == "REEL" && (it.viralBoost || it.viewsCount >= 10_000L) },
                        hasCollab = profile.reputation >= 25L,
                        hasBrandOffer = sponsorships.isNotEmpty(),
                        hasCompletedLive = profile.totalReach >= 500L
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "zero_to_star_header") {
                        val unlockedMilestones = MilestoneAndTaskCatalog.MILESTONES.count { profile.followerCount >= it.requiredFollowers }
                        val unlockedAchievements = zeroToStarAchievements.count { it.achieved }
                        val totalItems = MilestoneAndTaskCatalog.MILESTONES.size + zeroToStarAchievements.size
                        val totalUnlocked = unlockedMilestones + unlockedAchievements
                        val overallPct = StatisticsMath.computeMilestoneRatio(totalUnlocked.toLong(), totalItems.toLong())
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                AnimatedMiniCompletionRing(
                                    progress = overallPct,
                                    centerText = "${(overallPct * 100).toInt()}%",
                                    accentColor = BrandGold,
                                    ringSize = 62.dp
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "Creator Journey: Starting From Zero",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$unlockedAchievements/${zeroToStarAchievements.size} Career Achievements • $unlockedMilestones/${MilestoneAndTaskCatalog.MILESTONES.size} Follower Tiers unlocked",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item(key = "creator_hub_flex_trophies") {
                        val plaques = remember { com.example.engine.ViralGameplayEngine.PLAQUES }
                        com.example.ui.theme.LiquidGlassCard(
                            variant = com.example.ui.theme.GlassVariant.CARD,
                            accentColor = BrandAmber,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("creator_hub_flex_trophies_card")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Flex Milestone & Streak Trophies",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Tap any unlocked plaque to share a celebratory Flex post",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BrandAmber)
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("creator_hub_milestone_badges_row")
                                ) {
                                    items(plaques, key = { it.id }) { plaque ->
                                        val unlocked = profile.followerCount >= plaque.thresholdFollowers
                                        val accent = remember(plaque.accentHex) {
                                            runCatching { Color(android.graphics.Color.parseColor(plaque.accentHex)) }
                                                .getOrDefault(BrandAmber)
                                        }
                                        val shortBadge = when (plaque.thresholdFollowers) {
                                            1_000L -> "1K"
                                            10_000L -> "10K"
                                            100_000L -> "100K"
                                            1_000_000L -> "1M"
                                            10_000_000L -> "10M"
                                            100_000_000L -> "100M"
                                            else -> "1B"
                                        }
                                        Surface(
                                            onClick = { if (unlocked) onFlexMilestone(plaque.title) },
                                            enabled = unlocked,
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (unlocked) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                1.dp,
                                                if (unlocked) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .size(width = 66.dp, height = 56.dp)
                                                .testTag("creator_hub_badge_${plaque.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = shortBadge,
                                                    color = if (unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                    fontWeight = FontWeight.Black,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = if (unlocked) "Flex" else "Locked",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    item(key = "streak_badge") {
                                        val streakDays = profile.dailyLoginStreak.coerceAtLeast(1L)
                                        val streakColor = Color(0xFFF97316)
                                        Surface(
                                            onClick = { onFlexMilestone("${streakDays}d Creator Streak") },
                                            shape = RoundedCornerShape(14.dp),
                                            color = streakColor.copy(alpha = 0.15f),
                                            border = BorderStroke(1.dp, streakColor.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .size(width = 78.dp, height = 56.dp)
                                                .testTag("creator_hub_badge_streak")
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = "${streakDays}d 🔥",
                                                    color = streakColor,
                                                    fontWeight = FontWeight.Black,
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                Text(
                                                    text = "Streak",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(zeroToStarAchievements, key = { it.id }) { ach ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (ach.achieved) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (ach.achieved) Icons.Default.CheckCircle else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (ach.achieved) BrandEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ach.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(ach.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = if (ach.achieved) "Unlocked" else "${(ach.progressRatio * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ach.achieved) BrandEmerald else BrandAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    item(key = "ms_intro") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Influencer Milestone Ladder (10 → 100M+)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(MilestoneAndTaskCatalog.MILESTONES, key = { it.id }) { ms ->
                        val achieved = profile.followerCount >= ms.requiredFollowers
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (achieved) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (achieved) Icons.Default.EmojiEvents else Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = if (achieved) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column {
                                            Text(
                                                text = ms.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${formatCompactCount(ms.requiredFollowers)} followers • +${formatCompactCount(ms.rewardCoins)} coins",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = BrandCoinGold
                                            )
                                        }
                                    }
                                    if (achieved) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Unlocked", tint = BrandEmerald)
                                    }
                                }
                                Text(
                                    text = "Unlocks: ${ms.unlocks.joinToString(" • ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DemographicBarRow(
    label: String,
    pct: Int,
    barColor: Color
) {
    AnimatedHorizontalMetricBar(
        label = label,
        progress = (pct / 100f).coerceIn(0f, 1f),
        valueText = "$pct%",
        barColor = barColor,
        secondaryColor = BrandGold,
        barHeight = 7.dp
    )
}

@Composable
private fun AnalyticsKpiCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SponsorshipCard(
    deal: BrandSponsorship,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val badgeColor = when (deal.status) {
        "ACTIVE" -> BrandAmber
        "COMPLETED" -> BrandEmerald
        "DECLINED" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> BrandCoral
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sponsorship_card_${deal.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${deal.brandName} • ${deal.category}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandCoral,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = deal.campaignTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(color = badgeColor.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                    Text(
                        text = deal.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = deal.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Deliverable: ${deal.requiredPosts} ${deal.deliverableType}(s) • Payout: +${formatCompactCount(deal.rewardCoins)} coins • +${deal.reputationBoost} rep • ${deal.deadlineDays}d deadline",
                style = MaterialTheme.typography.labelMedium,
                color = BrandCoinGold,
                fontWeight = FontWeight.SemiBold
            )

            if (deal.status == "ACTIVE" || deal.status == "COMPLETED") {
                val frac = (deal.completedPosts.toFloat() / deal.requiredPosts.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                AnimatedHorizontalMetricBar(
                    label = "Deliverables published",
                    progress = frac,
                    valueText = "${deal.completedPosts} / ${deal.requiredPosts}",
                    barColor = if (deal.status == "COMPLETED") BrandEmerald else BrandCopper,
                    secondaryColor = BrandGold,
                    barHeight = 7.dp
                )
            }

            if (deal.status == "OFFERED") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAccept,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accept_deal_${deal.id}")
                    ) {
                        Text("Accept Deal", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = onDecline,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Decline")
                    }
                }
            }
        }
    }
}
