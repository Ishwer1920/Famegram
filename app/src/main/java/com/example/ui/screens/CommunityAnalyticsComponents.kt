package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCount
import com.example.engine.CommunityLeagueEngine
import com.example.engine.SmartAudienceConversionEngine
import com.example.model.Community
import com.example.model.CommunityPost
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import com.example.model.PromotionPlan
import com.example.ui.components.MediaArtwork
import com.example.ui.theme.FameAmber
import com.example.ui.theme.FameEmerald
import com.example.ui.theme.FameGold
import com.example.ui.theme.FameRose
import kotlin.math.max

/**
 * Community 2.0 Reconciled Analytics Dashboard:
 * - Total / Real / Simulated reconciled member counts
 * - Rolling 24h / 48h / 7d / 30d / 365d growth cards (honest insufficient-history states)
 * - 7-day Compose Canvas growth bar chart
 * - 7-source acquisition breakdown (Story, Post, Reel, Bio, Ad, Organic, Direct)
 * - Active members, engagement %, promo conversion %, poll votes, rank, and Best Promotion card
 */
@Composable
fun CommunityAnalyticsDashboard(
    community: Community,
    posts: List<CommunityPost>,
    campaigns: List<PromotionCampaign>,
    globalRank: Int
) {
    val summary = remember(community, posts, campaigns, globalRank) {
        CommunityLeagueEngine.buildAnalyticsSummary(
            community = community,
            posts = posts,
            campaigns = campaigns,
            globalRank = globalRank
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_analytics_dashboard"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Reconciled Member Breakdown Header
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.AutoGraph, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Community Growth Analytics", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsStatChip("Total", formatCompactCount(summary.totalMembers), Modifier.weight(1f))
                    AnalyticsStatChip("Real Users", formatCompactCount(summary.realMembers), Modifier.weight(1f))
                    AnalyticsStatChip("Simulated", formatCompactCount(summary.simulatedMembers), Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsStatChip("Active Est.", formatCompactCount(summary.activeMembersEstimate), Modifier.weight(1f))
                    AnalyticsStatChip("Engagement", "${"%.1f".format(summary.engagementRatePct)}%", Modifier.weight(1f))
                    AnalyticsStatChip("Promo Conv.", "${"%.1f".format(summary.promoConversionRatePct)}%", Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsStatChip("Poll Votes", formatCompactCount(summary.pollVotesTotal), Modifier.weight(1f))
                    AnalyticsStatChip("Global Rank", if (summary.globalRank > 0) "#${summary.globalRank}" else "Unranked", Modifier.weight(1f))
                    AnalyticsStatChip("Departed", formatCompactCount(summary.totalMembersLost), Modifier.weight(1f))
                }
            }
        }

        // Rolling Window Growth Strip (24h, 48h, 7d, 30d, 365d)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Rolling Growth Windows", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val periods = listOf(
                    summary.growth24h,
                    summary.growth48h,
                    summary.growth7d,
                    summary.growth30d,
                    summary.growth365d
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    periods.forEach { stat ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stat.period.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (!stat.hasSufficientHistory) "—"
                                    else if (stat.netNewMembers >= 0L) "+${formatCompactCount(stat.netNewMembers)}"
                                    else formatCompactCount(stat.netNewMembers),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (!stat.hasSufficientHistory) MaterialTheme.colorScheme.onSurfaceVariant
                                    else if (stat.netNewMembers >= 0L) FameEmerald else FameRose,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7-Day Daily Growth Bar Chart (Canvas)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("7-Day Daily Growth Trend", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val points = summary.last7DaysChart
                val maxVal = max(1L, points.maxOfOrNull { max(it.grossJoins, 0L) } ?: 1L)
                val barColor = MaterialTheme.colorScheme.primary
                val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    val count = points.size.coerceAtLeast(1)
                    val slotW = size.width / count
                    val barW = (slotW * 0.56f).coerceAtLeast(10f)
                    points.forEachIndexed { idx, pt ->
                        val left = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 6f),
                            size = Size(barW, size.height - 12f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        val ratio = (pt.grossJoins.coerceAtLeast(0L).toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                        val barH = ((size.height - 12f) * ratio).coerceAtLeast(if (pt.grossJoins > 0L) 8f else 0f)
                        if (barH > 0f) {
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(left, size.height - 6f - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.forEach { pt ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (pt.netJoins >= 0L) "+${formatCompactCount(pt.netJoins)}" else formatCompactCount(pt.netJoins),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 7-Source Acquisition Breakdown
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Member Acquisition by Source", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val totalTracked = summary.acquisitionBySource.values.sum().coerceAtLeast(1L)
                val labels = mapOf(
                    "STORY" to "Story Promotions",
                    "POST" to "Feed Post Promotions",
                    "REEL" to "Reel Promotions",
                    "BIO" to "Profile Bio Link",
                    "AD" to "FameGram Ads",
                    "ORGANIC" to "Organic Discovery",
                    "DIRECT" to "Direct Joins"
                )
                summary.acquisitionBySource.forEach { (sourceKey, count) ->
                    val frac = (count.toFloat() / totalTracked.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(labels[sourceKey] ?: sourceKey, style = MaterialTheme.typography.labelMedium)
                            Text(
                                "${formatCompactCount(count)} (${(frac * 100f).toInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }

        // Best Performing Promotion
        summary.bestPerformingPromo?.let { best ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = FameAmber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, FameAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = FameAmber)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Best Performing Promotion", style = MaterialTheme.typography.labelSmall, color = FameAmber, fontWeight = FontWeight.Bold)
                        Text(best.planName.ifBlank { "${best.promoChannel} Campaign" }, fontWeight = FontWeight.Bold)
                        Text(
                            "+${formatCompactCount(best.membersJoined)} joined • ${formatCompactCount(best.reach)} reached • ${"%.1f".format(best.conversionRatePct)}% conv.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/**
 * Community 2.0 Live Promotion Launcher & Active Campaign Dashboard Bottom Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityPromotionDashboardSheet(
    community: Community,
    profile: PlayerProfile,
    campaigns: List<PromotionCampaign>,
    onDismiss: () -> Unit,
    onShareCommunity: (Community, String) -> Unit,
    onLaunchCommunityAd: (Community, PromotionPlan) -> Unit
) {
    var selectedChannel by remember { mutableStateOf(SmartAudienceConversionEngine.PromoChannel.STORY) }
    var selectedPlan by remember { mutableStateOf(PromotionPlan.SMALL) }

    val communityCampaigns = remember(campaigns, community.id) {
        campaigns
            .filter { it.targetCommunityId == community.id }
            .sortedByDescending { it.startedAtEpochMs }
    }
    val priorCount = communityCampaigns.size
    val projection = remember(profile.followerCount, profile.category, community, selectedChannel, selectedPlan, priorCount) {
        SmartAudienceConversionEngine.projectCommunityPromo(
            followerCount = profile.followerCount,
            creatorCategory = profile.category,
            promoCaption = "Join ${community.name}: ${community.description}",
            community = community,
            channel = selectedChannel,
            hasInteractiveCta = true,
            adPlanId = if (selectedChannel == SmartAudienceConversionEngine.PromoChannel.AD) selectedPlan.id else null,
            recentPromosForSameCommunity = priorCount
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Community Cover Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MediaArtwork(
                    mediaKey = community.coverPreset,
                    contentDescription = community.name,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Promote ${community.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatCompactCount(community.reconciledMemberCount)} members • ${profile.coins} Coins available",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Channel Selector
            Text("Select Promotion Channel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    SmartAudienceConversionEngine.PromoChannel.STORY to "Story",
                    SmartAudienceConversionEngine.PromoChannel.POST to "Post",
                    SmartAudienceConversionEngine.PromoChannel.REEL to "Reel",
                    SmartAudienceConversionEngine.PromoChannel.AD to "Paid Ad"
                ).forEach { (ch, label) ->
                    FilterChip(
                        selected = selectedChannel == ch,
                        onClick = { selectedChannel = ch },
                        label = { Text(label) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("promo_channel_${ch.id}")
                    )
                }
            }

            if (selectedChannel == SmartAudienceConversionEngine.PromoChannel.AD) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PromotionPlan.entries.forEach { plan ->
                        FilterChip(
                            selected = selectedPlan == plan,
                            onClick = { selectedPlan = plan },
                            label = { Text("${plan.id} (${plan.defaultCoinCost}c)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("promo_plan_${plan.id}")
                        )
                    }
                }
            }

            // Live Projection Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val costLabel = if (selectedChannel == SmartAudienceConversionEngine.PromoChannel.AD) {
                        "${selectedPlan.defaultCoinCost} Creator Coins"
                    } else {
                        "Free Organic Share"
                    }
                    val durationLabel = when (selectedChannel) {
                        SmartAudienceConversionEngine.PromoChannel.STORY -> "24h"
                        SmartAudienceConversionEngine.PromoChannel.POST,
                        SmartAudienceConversionEngine.PromoChannel.REEL -> "48h"
                        else -> "${selectedPlan.durationHours}h"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Estimated Reach", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatCompactCount(projection.projectedViews), fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Est. New Members", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("+${formatCompactCount(projection.projectedJoins)}", color = FameEmerald, fontWeight = FontWeight.ExtraBold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Eligible Conversion", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${"%.1f".format(projection.effectiveConversionPct)}%", fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Duration • Cost", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$durationLabel • $costLabel", fontWeight = FontWeight.Bold)
                    }
                    if (community.isPrivate) {
                        Text(
                            text = "Private community: simulated viewers send join requests instead of auto-joining.",
                            style = MaterialTheme.typography.labelSmall,
                            color = FameAmber
                        )
                    }
                }
            }

            // Primary Launch Button
            val hasSandboxCoins = com.example.engine.EntitlementResolver.hasActiveSandbox(profile)
            val canAfford = selectedChannel != SmartAudienceConversionEngine.PromoChannel.AD ||
                com.example.engine.EntitlementResolver.canAffordVirtualSpend(profile, selectedPlan.defaultCoinCost)
            Button(
                onClick = {
                    onDismiss()
                    if (selectedChannel == SmartAudienceConversionEngine.PromoChannel.AD) {
                        onLaunchCommunityAd(community, selectedPlan)
                    } else {
                        onShareCommunity(community, selectedChannel.id)
                    }
                },
                enabled = canAfford,
                colors = ButtonDefaults.buttonColors(containerColor = FameAmber, contentColor = Color.Black),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("launch_community_promo_btn")
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (selectedChannel == SmartAudienceConversionEngine.PromoChannel.AD) {
                        when {
                            hasSandboxCoins -> "Launch ${selectedPlan.title} Ad (Sandbox Unlimited)"
                            canAfford -> "Launch ${selectedPlan.title} Ad (${selectedPlan.defaultCoinCost} Coins)"
                            else -> "Need ${selectedPlan.defaultCoinCost} Coins"
                        }
                    } else {
                        "Publish ${selectedChannel.label} with JOIN CTA"
                    },
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Live & Recent Campaigns Dashboard
            if (communityCampaigns.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Live & Recent Campaigns (${communityCampaigns.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                communityCampaigns.take(5).forEach { camp ->
                    LiveCampaignStatusCard(camp)
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
fun LiveCampaignStatusCard(campaign: PromotionCampaign) {
    val nowMs = System.currentTimeMillis()
    val totalMs = (campaign.endsAtEpochMs - campaign.startedAtEpochMs).coerceAtLeast(1L)
    val elapsedMs = (nowMs - campaign.startedAtEpochMs).coerceIn(0L, totalMs)
    val progress = if (campaign.status == "COMPLETED") 1f else (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    val remainingHours = ((campaign.endsAtEpochMs - nowMs).coerceAtLeast(0L) / 3_600_000L)
    val costPerMember = if (campaign.coinsSpent > 0L && campaign.membersJoined > 0L) {
        "${"%.2f".format(campaign.coinsSpent.toDouble() / campaign.membersJoined.toDouble())} c/member"
    } else if (campaign.coinsSpent == 0L) {
        "Organic (0c)"
    } else {
        "Calculating..."
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = campaign.planName.ifBlank { "${campaign.promoChannel} Promo" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (campaign.status == "ACTIVE") FameEmerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (campaign.status == "ACTIVE") "${remainingHours}h left" else campaign.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (campaign.status == "ACTIVE") FameEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                color = if (campaign.status == "ACTIVE") FameAmber else FameEmerald,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Reach: ${formatCompactCount(campaign.reach)}", style = MaterialTheme.typography.labelSmall)
                Text("+${formatCompactCount(campaign.membersJoined)} joined", style = MaterialTheme.typography.labelSmall, color = FameEmerald, fontWeight = FontWeight.Bold)
                Text("${"%.1f".format(campaign.conversionRatePct)}% • $costPerMember", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (campaign.pendingMembersToSync > 0L) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = FameAmber, modifier = Modifier.size(13.dp))
                    Text(
                        text = "Syncing ${campaign.pendingMembersToSync} pending member(s) automatically...",
                        style = MaterialTheme.typography.labelSmall,
                        color = FameAmber
                    )
                }
            }
        }
    }
}
