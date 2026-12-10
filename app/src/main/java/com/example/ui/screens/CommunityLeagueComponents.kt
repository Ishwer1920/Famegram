package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCount
import com.example.engine.CommunityLeagueEngine
import com.example.engine.EntitlementResolver
import com.example.engine.LivingCommunityEngine
import com.example.model.Community
import com.example.model.CommunityPost
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import com.example.ui.components.MediaArtwork
import com.example.ui.theme.FameAmber
import com.example.ui.theme.FameEmerald
import com.example.ui.theme.FameGold
import com.example.ui.theme.FameRose

/**
 * Community 2.0 Global League Leaderboard UI:
 * - Rolling period chips (24h, 48h, 7d, 30d, 365d)
 * - 4 Leaderboard modes (Fastest Growing, Most Members, Most Active, Category Leaders)
 * - Search + Category filter
 * - Gold / Silver / Bronze Top-3 Podium
 * - Top 100 ranked list with movement indicators & honest insufficient-history state
 * - Pinned Player Community card even when outside Top 100
 */
@Composable
fun GlobalCommunityLeaguePanel(
    communities: List<Community>,
    profile: PlayerProfile,
    onOpenCommunity: (String) -> Unit,
    initialPeriod: CommunityLeagueEngine.LeaderboardPeriod = CommunityLeagueEngine.LeaderboardPeriod.HOURS_24,
    initialMode: CommunityLeagueEngine.LeaderboardMode = CommunityLeagueEngine.LeaderboardMode.FASTEST_GROWING,
    initialCategory: String = "All",
    showSearchAndCategory: Boolean = true,
    maxRows: Int = 100
) {
    var selectedPeriod by remember { mutableStateOf(initialPeriod) }
    var selectedMode by remember { mutableStateOf(initialMode) }
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var searchQuery by remember { mutableStateOf("") }
    var organicOnly by remember { mutableStateOf(true) }

    val categories = remember(communities) {
        listOf("All") + communities.map { it.category }.distinct().sorted()
    }

    val snapshot = remember(
        communities,
        selectedPeriod,
        selectedMode,
        selectedCategory,
        searchQuery,
        organicOnly,
        profile.userId,
        profile.activeProfileId,
        profile.joinedCommunityIds
    ) {
        val sandboxIds = if (EntitlementResolver.hasActiveSandbox(profile)) {
            communities.filter { it.ownerUid == profile.userId }.map { it.id }.toSet()
        } else {
            emptySet()
        }
        CommunityLeagueEngine.buildLeaderboard(
            communities = communities,
            period = selectedPeriod,
            mode = selectedMode,
            categoryFilter = selectedCategory,
            searchQuery = searchQuery,
            playerUserId = profile.userId,
            playerProfileId = profile.activeProfileId,
            joinedCommunityIds = profile.joinedCommunityIds.toSet(),
            topLimit = maxRows,
            excludeSandboxAssisted = organicOnly,
            sandboxAssistedCommunityIds = sandboxIds
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_league_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(FameGold.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Community League",
                        tint = FameGold,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Global Community League",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${snapshot.totalEvaluated} communities ranked • ${selectedPeriod.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Rolling Period selector (24h, 48h, 7d, 30d, 365d)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("league_period_row")
        ) {
            items(CommunityLeagueEngine.LeaderboardPeriod.entries, key = { it.id }) { period ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { selectedPeriod = period },
                    label = { Text(period.shortLabel, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("league_period_${period.id}")
                )
            }
        }

        // Mode selector (Fastest Growing, Most Members, Most Active, Category Leaders, Overall)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("league_mode_row")
        ) {
            items(CommunityLeagueEngine.LeaderboardMode.entries, key = { it.id }) { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("league_mode_${mode.id}")
                )
            }
            item(key = "organic_only_toggle") {
                FilterChip(
                    selected = organicOnly,
                    onClick = { organicOnly = !organicOnly },
                    label = { Text(if (organicOnly) "Organic Competitive" else "Include Sandbox") },
                    modifier = Modifier.testTag("league_organic_filter_chip")
                )
            }
        }

        // FameGram 5.0 Size-Normalized Community Wars Strip
        var selectedWarCategory by remember { mutableStateOf(LivingCommunityEngine.CompetitionCategory.HIGHEST_ENGAGEMENT) }
        val warStandings = remember(communities, selectedWarCategory) {
            communities
                .map { comm ->
                    Triple(
                        comm,
                        LivingCommunityEngine.computeNormalizedWarScore(comm, selectedWarCategory),
                        LivingCommunityEngine.sizeBracketFor(comm.reconciledMemberCount)
                    )
                }
                .sortedByDescending { it.second }
                .take(5)
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("community_wars_normalized_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Community Wars • Size-Normalized Brackets",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LivingCommunityEngine.CompetitionCategory.entries, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedWarCategory == cat,
                            onClick = { selectedWarCategory = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("war_cat_${cat.id}")
                        )
                    }
                }
                warStandings.forEachIndexed { idx, (comm, warScore, bracket) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCommunity(comm.id) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                fontWeight = FontWeight.ExtraBold,
                                color = if (idx == 0) FameGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text(comm.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "$bracket • Health ${comm.healthScore}/100",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = FameEmerald.copy(alpha = 0.16f)) {
                            Text(
                                text = "$warScore pts",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = FameEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showSearchAndCategory) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ranked communities...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("league_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories, key = { "cat_$it" }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        // Pinned Player Community Card (always shown if player owns a community, even outside Top 100)
        if (snapshot.playerCommunityEntries.isNotEmpty()) {
            val topPlayer = snapshot.playerCommunityEntries.first()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCommunity(topPlayer.community.id) }
                    .testTag("league_pinned_player_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "YOUR COMMUNITY RANKING",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    LeaderboardEntryRow(
                        entry = topPlayer,
                        mode = selectedMode,
                        onClick = { onOpenCommunity(topPlayer.community.id) },
                        embeddedInCard = true
                    )
                }
            }
        }

        // Honest insufficient history note if some legacy communities lack rolling bucket history
        if (snapshot.insufficientHistoryCount > 0 && selectedMode == CommunityLeagueEngine.LeaderboardMode.FASTEST_GROWING) {
            Text(
                text = "${snapshot.insufficientHistoryCount} newly tracked communities are still building ${selectedPeriod.shortLabel} history.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Top 3 Gold / Silver / Bronze Podium
        if (snapshot.topEntries.size >= 3) {
            LeagueTopThreePodium(
                first = snapshot.topEntries[0],
                second = snapshot.topEntries[1],
                third = snapshot.topEntries[2],
                mode = selectedMode,
                onOpenCommunity = onOpenCommunity
            )
        }

        // Remaining ranked list (or full list if < 3 entries)
        val listEntries = if (snapshot.topEntries.size >= 3) {
            snapshot.topEntries.drop(3)
        } else {
            snapshot.topEntries
        }

        if (snapshot.topEntries.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No communities matched this leaderboard filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listEntries.forEach { entry ->
                    LeaderboardEntryRow(
                        entry = entry,
                        mode = selectedMode,
                        onClick = { onOpenCommunity(entry.community.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LeagueTopThreePodium(
    first: CommunityLeagueEngine.LeaderboardEntry,
    second: CommunityLeagueEngine.LeaderboardEntry,
    third: CommunityLeagueEngine.LeaderboardEntry,
    mode: CommunityLeagueEngine.LeaderboardMode,
    onOpenCommunity: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("league_podium"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        PodiumSpotCard(
            entry = second,
            medalLabel = "#2",
            accentColor = Color(0xFFB0BEC5),
            topOffsetDp = 16,
            mode = mode,
            onClick = { onOpenCommunity(second.community.id) },
            modifier = Modifier.weight(1f)
        )
        PodiumSpotCard(
            entry = first,
            medalLabel = "#1",
            accentColor = FameGold,
            topOffsetDp = 0,
            mode = mode,
            onClick = { onOpenCommunity(first.community.id) },
            modifier = Modifier.weight(1.12f)
        )
        PodiumSpotCard(
            entry = third,
            medalLabel = "#3",
            accentColor = Color(0xFFCD7F32),
            topOffsetDp = 24,
            mode = mode,
            onClick = { onOpenCommunity(third.community.id) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PodiumSpotCard(
    entry: CommunityLeagueEngine.LeaderboardEntry,
    medalLabel: String,
    accentColor: Color,
    topOffsetDp: Int,
    mode: CommunityLeagueEngine.LeaderboardMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.8f)),
        modifier = modifier.padding(top = topOffsetDp.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = accentColor
            ) {
                Text(
                    text = medalLabel,
                    color = Color.Black,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            MediaArtwork(
                mediaKey = entry.community.coverPreset,
                contentDescription = entry.community.name,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
            )
            Text(
                text = entry.community.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = formatLeaderboardPrimaryMetric(entry, mode),
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = entry.tier.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LeaderboardEntryRow(
    entry: CommunityLeagueEngine.LeaderboardEntry,
    mode: CommunityLeagueEngine.LeaderboardMode,
    onClick: () -> Unit,
    embeddedInCard: Boolean = false
) {
    val tierColor = Color(entry.tier.badgeColorHex)
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (embeddedInCard) 0.dp else 12.dp, vertical = if (embeddedInCard) 2.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(34.dp)
            ) {
                Text(
                    text = "#${entry.rank}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                if (entry.rankMovement != 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (entry.rankMovement > 0) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = if (entry.rankMovement > 0) FameEmerald else FameRose,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "${kotlin.math.abs(entry.rankMovement)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.rankMovement > 0) FameEmerald else FameRose
                        )
                    }
                }
            }
            MediaArtwork(
                mediaKey = entry.community.coverPreset,
                contentDescription = entry.community.name,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = entry.community.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (entry.community.verifiedCommunity) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Verified Community",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${formatCompactCount(entry.community.reconciledMemberCount)} members • ${entry.community.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatLeaderboardPrimaryMetric(entry, mode),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (entry.periodStats.hasSufficientHistory || mode != CommunityLeagueEngine.LeaderboardMode.FASTEST_GROWING) {
                        FameEmerald
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = tierColor.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = entry.tier.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tierColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }

    if (embeddedInCard) {
        content()
    } else {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = if (entry.isPlayerOwned) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("league_row_${entry.community.id}")
        ) {
            content()
        }
    }
}

private fun formatLeaderboardPrimaryMetric(
    entry: CommunityLeagueEngine.LeaderboardEntry,
    mode: CommunityLeagueEngine.LeaderboardMode
): String = when (mode) {
    CommunityLeagueEngine.LeaderboardMode.FASTEST_GROWING -> {
        if (!entry.periodStats.hasSufficientHistory) "Building history"
        else {
            val net = entry.periodStats.netNewMembers
            if (net >= 0L) "+${formatCompactCount(net)}" else formatCompactCount(net)
        }
    }
    CommunityLeagueEngine.LeaderboardMode.MOST_MEMBERS ->
        formatCompactCount(entry.community.reconciledMemberCount)
    CommunityLeagueEngine.LeaderboardMode.MOST_ACTIVE ->
        "${formatCompactCount(entry.activityScore)} pts"
    CommunityLeagueEngine.LeaderboardMode.CATEGORY_LEADERS -> {
        if (entry.periodStats.hasSufficientHistory && entry.periodStats.netNewMembers > 0L) {
            "+${formatCompactCount(entry.periodStats.netNewMembers)}"
        } else {
            formatCompactCount(entry.community.reconciledMemberCount)
        }
    }
    CommunityLeagueEngine.LeaderboardMode.OVERALL_PERFORMANCE -> {
        val lvl = CommunityLeagueEngine.computeCommunityXpAndLevel(entry.community).level
        "Lv.$lvl • ${formatCompactCount(entry.activityScore)}"
    }
}

/**
 * Community Competition, League Tiers, Daily/Weekly Missions & Milestones with Idempotent Reward Claims.
 */
@Composable
fun CommunityChallengesPanel(
    community: Community,
    posts: List<CommunityPost>,
    campaigns: List<PromotionCampaign>,
    globalRank: Int,
    categoryRank: Int,
    isOwner: Boolean,
    onClaimReward: (rewardId: String, isMission: Boolean, title: String, coinReward: Long, repReward: Long) -> Unit
) {
    val tier = remember(community.reconciledMemberCount) {
        CommunityLeagueEngine.LeagueTier.forMemberCount(community.reconciledMemberCount)
    }
    val nextTier = remember(tier) { CommunityLeagueEngine.LeagueTier.nextTier(tier) }
    val milestones = remember(community, globalRank, categoryRank) {
        CommunityLeagueEngine.evaluateMilestones(community, globalRank, categoryRank)
    }
    val missions = remember(community, posts, campaigns, categoryRank) {
        CommunityLeagueEngine.evaluateMissions(community, posts, campaigns, categoryRank)
    }
    val tierColor = Color(tier.badgeColorHex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_challenges_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // League Tier Progression Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, tierColor.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = tierColor)
                        Column {
                            Text(
                                text = "${tier.label} League Tier",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Global #${globalRank.coerceAtLeast(1)} • ${community.category} #${categoryRank.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(50), color = tierColor.copy(alpha = 0.2f)) {
                        Text(
                            text = formatCompactCount(community.reconciledMemberCount),
                            color = tierColor,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (nextTier != null) {
                    val progress = ((community.reconciledMemberCount - tier.minMembers).toFloat() /
                        (nextTier.minMembers - tier.minMembers).coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progress },
                        color = tierColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "Next tier: ${nextTier.label} at ${formatCompactCount(nextTier.minMembers)} members",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Maximum Legendary League Tier unlocked!",
                        style = MaterialTheme.typography.labelSmall,
                        color = FameGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Daily & Weekly Missions
        Text(
            text = "Community Missions",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold
        )
        missions.forEach { mission ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (mission.cadence == "DAILY") FameAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = mission.cadence,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = mission.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = mission.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (mission.claimed) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Claimed", tint = FameEmerald)
                        } else if (mission.completed && isOwner) {
                            Button(
                                onClick = {
                                    onClaimReward(mission.id, true, mission.title, mission.coinReward, 15L)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FameAmber, contentColor = Color.Black),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("claim_mission_${mission.id}")
                            ) {
                                Text("+${mission.coinReward}c", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = FameGold, modifier = Modifier.size(15.dp))
                                Text("+${mission.coinReward}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { mission.progressFraction },
                        color = if (mission.completed) FameEmerald else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Text(
                        text = "${formatCompactCount(mission.currentValue)} / ${formatCompactCount(mission.targetValue)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Community Milestones
        Text(
            text = "Community Milestones",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold
        )
        milestones.forEach { m ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (m.achieved) Icons.Default.LocalFireDepartment else Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = if (m.achieved) FameGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(m.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${m.description} • ${m.progressLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    when {
                        m.claimed -> Icon(Icons.Default.CheckCircle, contentDescription = "Claimed", tint = FameEmerald)
                        m.achieved && isOwner -> Button(
                            onClick = { onClaimReward(m.id, false, m.title, m.coinReward, m.reputationReward) },
                            colors = ButtonDefaults.buttonColors(containerColor = FameGold, contentColor = Color.Black),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("claim_milestone_${m.id}")
                        ) {
                            Text("Claim +${m.coinReward}c", fontWeight = FontWeight.Bold)
                        }
                        else -> Text(
                            "+${m.coinReward}c",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Super Community 6.0 Wars, Divisions (Bronze -> Global Champion) & Community Levels/XP Hub.
 */
@Composable
fun CommunityWarsAndLevelsPanel(
    communities: List<Community>,
    profile: PlayerProfile,
    onOpenCommunity: (String) -> Unit
) {
    val matchups = remember(communities) {
        CommunityLeagueEngine.buildCommunityWarMatchups(communities = communities, maxMatchups = 6)
    }
    val ownedCommunities = remember(communities, profile.userId, profile.activeProfileId) {
        communities.filter {
            !it.isSimulatedSeed && it.ownerUid == profile.userId
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_wars_panel"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 8-Division League Ladder Summary
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "8 League Divisions • Bronze to Global Champion",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CommunityLeagueEngine.LeagueTier.entries, key = { it.id }) { tier ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(tier.badgeColorHex).copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color(tier.badgeColorHex).copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = tier.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(tier.badgeColorHex)
                                )
                                Text(
                                    text = if (tier.minMembers == 0L) "Starter" else "${formatCompactCount(tier.minMembers)}+",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Owned Community Levels & XP
        if (ownedCommunities.isNotEmpty()) {
            Text(
                text = "Your Community Levels & XP",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            ownedCommunities.forEach { comm ->
                val lvl = remember(comm) { CommunityLeagueEngine.computeCommunityXpAndLevel(comm) }
                val tier = remember(comm.reconciledMemberCount) {
                    CommunityLeagueEngine.LeagueTier.forMemberCount(comm.reconciledMemberCount)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCommunity(comm.id) }
                        .testTag("community_level_card_${comm.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(comm.name, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "Lv.${lvl.level} • ${tier.label}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(tier.badgeColorHex)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { lvl.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = "${formatCompactCount(lvl.currentXp)} / ${formatCompactCount(lvl.xpForNextLevel)} XP • Perks: ${lvl.unlockedPerks.lastOrNull() ?: "Core"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Weekly Community Wars Matchups
        Text(
            text = "Weekly Community Wars",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        if (matchups.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "At least two active communities are needed to form weekly division war matchups.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            matchups.forEach { war ->
                val totalScore = (war.challengerScore + war.defenderScore).coerceAtLeast(1L)
                val challengerShare = (war.challengerScore.toFloat() / totalScore.toFloat()).coerceIn(0.08f, 0.92f)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                    border = BorderStroke(1.dp, Color(war.division.badgeColorHex).copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("community_war_matchup_${war.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${war.division.label} Division • ${war.category}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(war.division.badgeColorHex)
                            )
                            Text(
                                text = "Ends in ${war.endsInHours}h",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenCommunity(war.challenger.id) }
                            ) {
                                Text(
                                    text = war.challenger.name,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatCompactCount(war.challengerScore)} pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FameEmerald
                                )
                            }
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = FameGold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenCommunity(war.defender.id) },
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = war.defender.name,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End
                                )
                                Text(
                                    text = "${formatCompactCount(war.defenderScore)} pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FameAmber
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { challengerShare },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = "Simulated War Prize: +${war.prizeCoins} virtual coins & +${war.prizeReputation} rep",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

