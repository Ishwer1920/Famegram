package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCount
import com.example.engine.CreatorEcosystemEngine
import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.LiveStreamSession
import com.example.model.PlayerProfile
import com.example.ui.theme.FameAmber
import com.example.ui.theme.FameEmerald
import com.example.ui.theme.FameGold
import com.example.ui.theme.FameRose

/**
 * 7-Dimension Creator Reputation & Audience Loyalty Card (FameGram 5.0).
 */
@Composable
fun CreatorReputation7DimensionsCard(
    profile: PlayerProfile,
    posts: List<CreatorPost>,
    communities: List<Community>
) {
    val rep = remember(profile, posts.size, communities.size) {
        CreatorEcosystemEngine.evaluateCreatorReputation(profile, posts, communities)
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("creator_reputation_7d_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = FameGold)
                    Column {
                        Text("Creator Reputation 2.0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Loyalty ${rep.audienceLoyaltyScore}/100 • Sponsors ${"%.2f".format(rep.sponsorshipMultiplier)}x • Live ${"%.2f".format(rep.liveAttendanceMultiplier)}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = FameEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = FameGold.copy(alpha = 0.2f)) {
                    Text(
                        text = "${rep.overallScore}/100",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = FameGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            val dims = listOf(
                "Popularity" to rep.popularity,
                "Audience Trust" to rep.audienceTrust,
                "Content Consistency" to rep.contentConsistency,
                "Engagement Quality" to rep.engagementQuality,
                "Community Leadership" to rep.communityLeadership,
                "Collaboration Rep" to rep.collaborationReputation,
                "Brand Suitability" to rep.brandSuitability
            )
            dims.forEach { (label, score) ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text("$score/100", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(
                        progress = { (score / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }

            Text(
                text = rep.summaryExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Dynamic Trend Radar 2.0 Card (8 Categories, 4 Lifecycle Stages, Simulated Transparency).
 */
@Composable
fun DynamicTrendRadar20Card(
    onExploreTrend: (String) -> Unit
) {
    val allTrends = remember { CreatorEcosystemEngine.getSimulatedTrends() }
    val categories = remember(allTrends) { listOf("All") + allTrends.map { it.category }.distinct() }
    var selectedCategory by remember { mutableStateOf("All") }
    val shown = remember(allTrends, selectedCategory) {
        if (selectedCategory == "All") allTrends.take(6)
        else allTrends.filter { it.category == selectedCategory }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trend_radar_20_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = FameRose)
                    Column {
                        Text("Dynamic Trend Radar 2.0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text("Simulated FameGram Trends • 8 Categories", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories, key = { it }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            shown.forEach { trend ->
                val stageColor = Color(trend.lifecycle.colorHex)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onExploreTrend(trend.hashtag) }
                        .testTag("trend_item_${trend.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(trend.topic, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Surface(shape = RoundedCornerShape(6.dp), color = stageColor.copy(alpha = 0.18f)) {
                                    Text(
                                        text = trend.lifecycle.label,
                                        color = stageColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${trend.hashtag} • ${trend.category} • ${trend.competition.label} Comp",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = FameEmerald.copy(alpha = 0.16f)) {
                            Text(
                                text = "${"%.2f".format(trend.reachBoostMultiplier)}x",
                                color = FameEmerald,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Creator Ecosystem Missions Card (Daily, Weekly, Milestone goals with idempotent claims).
 */
@Composable
fun CreatorEcosystemMissionsCard(
    profile: PlayerProfile,
    posts: List<CreatorPost>,
    communities: List<Community>,
    liveSessions: List<LiveStreamSession>,
    claimedIds: Set<String>,
    onClaimMission: (CreatorEcosystemEngine.CreatorMission) -> Unit
) {
    val missions = remember(profile, posts.size, communities, liveSessions.size, claimedIds) {
        CreatorEcosystemEngine.evaluateEcosystemMissions(
            profile = profile,
            posts = posts,
            communities = communities,
            liveSessionsCount = liveSessions.size,
            claimedIds = claimedIds
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("creator_ecosystem_missions_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = FameAmber)
                Column {
                    Text("Creator Gameplay Missions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Daily, Weekly & Milestone rewards", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            missions.forEach { m ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${m.cadence.label.uppercase()} • ${m.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(m.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.width(8.dp))
                            when {
                                m.isClaimed -> Icon(Icons.Default.CheckCircle, contentDescription = "Claimed", tint = FameEmerald)
                                m.isCompleted -> Button(
                                    onClick = { onClaimMission(m) },
                                    colors = ButtonDefaults.buttonColors(containerColor = FameGold),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("claim_mission_${m.id}")
                                ) {
                                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+${m.rewardCoins}c", color = Color.Black, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelSmall)
                                }
                                else -> Text(
                                    text = "${m.progress}/${m.target}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { m.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }
        }
    }
}

/**
 * Live Broadcast Performance Summary Card inside Creator Studio.
 */
@Composable
fun CreatorLivePerformanceCard(
    liveSessions: List<LiveStreamSession>,
    onOpenGoLive: () -> Unit
) {
    val totalPeak = liveSessions.maxOfOrNull { maxOf(it.peakConcurrentViewers, it.simulatedViewerCount) } ?: 0L
    val totalUnique = liveSessions.sumOf { maxOf(it.uniqueViewers, it.peakConcurrentViewers, it.simulatedViewerCount) }
    val totalCoins = liveSessions.sumOf { maxOf(it.confirmedRevenueCoins, it.simulatedGiftCoins) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, FameRose.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("creator_live_perf_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.LiveTv, contentDescription = null, tint = FameRose)
                Column {
                    Text("Live Studio (${liveSessions.size} Sessions)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "Peak ${formatCompactCount(totalPeak)} • Total ${formatCompactCount(totalUnique)} viewers • ${formatCompactCount(totalCoins)}c",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onOpenGoLive,
                colors = ButtonDefaults.buttonColors(containerColor = FameRose),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Go Live", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
