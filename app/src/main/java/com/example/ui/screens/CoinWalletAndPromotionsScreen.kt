package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.core.formatRelativeTime
import com.example.engine.EntitlementResolver
import com.example.engine.PromotionAndWalletEngine
import com.example.engine.WalletSummary
import com.example.model.CoinTransaction
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.CreatorStory
import com.example.model.GlobalAdminConfig
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import com.example.model.PromotionPlan
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Visibility
import com.example.ui.components.AnimatedCompactCounterText
import com.example.ui.components.AnimatedHorizontalMetricBar
import com.example.ui.components.AnimatedStackedDonutChart
import com.example.ui.components.AnimatedStatKpiCard
import com.example.ui.components.DonutChartSegment
import com.example.ui.components.MediaArtwork
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.FameAmber
import com.example.ui.theme.FameAmberSoft
import com.example.ui.theme.FameEmerald
import com.example.ui.theme.FameGold
import com.example.ui.theme.FameRose

/**
 * Phase 2 & 3: Complete Creator Coin Wallet & Promotion Analytics Screen.
 * Clearly separates Earned Coins, Spent Coins, and Purchased Coins, displays full transaction history,
 * earnable activities, and detailed active/completed Promotion Campaign analytics.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoinWalletAndPromotionsScreen(
    profile: PlayerProfile,
    walletSummary: WalletSummary,
    transactions: List<CoinTransaction>,
    promotions: List<PromotionCampaign>,
    ownPosts: List<CreatorPost>,
    onBack: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenPromotePicker: (CreatorPost) -> Unit,
    availableProfiles: List<CreatorProfileSlot> = emptyList(),
    onSwitchProfile: (String) -> Unit = {},
    ownStories: List<CreatorStory> = emptyList(),
    onOpenPromoteStory: (CreatorStory) -> Unit = {},
    ownedCommunities: List<com.example.model.Community> = emptyList(),
    onShareCommunityPromo: (com.example.model.Community, String) -> Unit = { _, _ -> },
    onLaunchCommunityAd: (com.example.model.Community, PromotionPlan) -> Unit = { _, _ -> },
    globalConfig: GlobalAdminConfig = GlobalAdminConfig(),
    onPromoteProfile: (CreatorProfileSlot, PromotionPlan, Long, (Boolean, String) -> Unit) -> Unit = { _, _, _, _ -> }
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Wallet, 1 = Promotions
    var txFilter by remember { mutableStateOf("ALL") }
    var promoStatusFilter by remember { mutableStateOf("ALL") }
    var crossPromoTargetSlot by remember { mutableStateOf<CreatorProfileSlot?>(null) }

    val activeProfileId = profile.activeProfileId.ifBlank { "primary" }
    val filteredPromotions = remember(promotions, promoStatusFilter) {
        if (promoStatusFilter == "ALL") promotions
        else promotions.filter { it.status.equals(promoStatusFilter, ignoreCase = true) }
    }

    val filteredTx = remember(transactions, txFilter) {
        when (txFilter) {
            "EARNED" -> transactions.filter { it.amount > 0L }
            "PROMOTION" -> transactions.filter { it.category.equals("PROMOTION", ignoreCase = true) }
            "SPENT" -> transactions.filter { it.amount < 0L }
            else -> transactions
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Coin Wallet & Promotions",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = FameAmber
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.testTag("wallet_tab_balance"),
                    text = { Text("Coin Wallet", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.testTag("wallet_tab_promotions"),
                    text = {
                        val activeCount = promotions.count { it.status == "ACTIVE" }
                        Text(
                            if (activeCount > 0) "Promotions ($activeCount)" else "Promotions",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Balance Hero Card
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF2B1C12), Color(0xFF191614))
                                    )
                                )
                                .border(1.dp, FameAmber.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = FameGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        "CREATOR COIN BALANCE",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FameAmberSoft,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                val isSandboxActive = com.example.engine.EntitlementResolver.hasActiveSandbox(profile)
                                if (isSandboxActive) {
                                    Text(
                                        text = "Unlimited Coins (Sandbox)",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = FameGold
                                    )
                                    Text(
                                        text = "Preserved finite balance: ${formatCompactCount(walletSummary.currentBalance)} Coins (auto-restores if Sandbox expires)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.80f)
                                    )
                                } else {
                                    AnimatedCompactCounterText(
                                        targetValue = walletSummary.currentBalance,
                                        suffix = " Coins",
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    "Use Creator Coins to promote your own posts & reels for organic discovery exposure.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    WalletMetricTile(
                                        label = "Earned",
                                        value = "+${formatCompactCount(walletSummary.earnedCoins)}",
                                        accent = FameEmerald,
                                        modifier = Modifier.weight(1f)
                                    )
                                    WalletMetricTile(
                                        label = "Spent",
                                        value = "-${formatCompactCount(walletSummary.spentCoins)}",
                                        accent = FameRose,
                                        modifier = Modifier.weight(1f)
                                    )
                                    WalletMetricTile(
                                        label = "Purchased",
                                        value = formatCompactCount(walletSummary.purchasedCoins),
                                        accent = FameGold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Animated Coin Economy Flow Donut Breakdown
                    item {
                        val flowSegments = remember(walletSummary) {
                            listOf(
                                DonutChartSegment("Earned", walletSummary.earnedCoins, FameEmerald),
                                DonutChartSegment("Spent", walletSummary.spentCoins, FameRose),
                                DonutChartSegment("Purchased", walletSummary.purchasedCoins, FameGold)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    "Coin Economy Breakdown",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                AnimatedStackedDonutChart(
                                    segments = flowSegments,
                                    centerValueText = formatCompactCount(walletSummary.currentBalance),
                                    centerLabel = "Balance",
                                    ringSize = 128.dp,
                                    strokeWidth = 15.dp
                                )
                            }
                        }
                    }

                    // Ways to Earn Coins Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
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
                                    Text(
                                        "Earn More Creator Coins",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedButton(
                                        onClick = onOpenTasks,
                                        modifier = Modifier.testTag("wallet_open_tasks_btn")
                                    ) {
                                        Text("Open Challenges")
                                    }
                                }
                                Text(
                                    "• Daily Login Streak (+25 coins)\n• Publish Photos, Videos & Reels (+15–60 coins)\n• Hit Follower Milestones (10, 100, 1K, 10K+)\n• Complete Weekly Category Challenges & Brand Deals",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Filter Chips
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val filters = listOf(
                                "ALL" to "All History",
                                "EARNED" to "Earned",
                                "PROMOTION" to "Promotions",
                                "SPENT" to "All Spent"
                            )
                            items(filters) { (key, label) ->
                                FilterChip(
                                    selected = txFilter == key,
                                    onClick = { txFilter = key },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FameAmber.copy(alpha = 0.22f),
                                        selectedLabelColor = FameAmber
                                    )
                                )
                            }
                        }
                    }

                    if (filteredTx.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "No coin transactions in this category yet. Publish content or complete a daily challenge to start earning!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredTx, key = { it.id.ifBlank { "${it.title}_${it.balanceAfter}_${it.amount}" } }) { tx ->
                            val isCredit = tx.amount >= 0L
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isCredit) FameEmerald.copy(alpha = 0.16f)
                                                    else FameRose.copy(alpha = 0.16f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (tx.category == "PROMOTION") Icons.Default.Campaign else Icons.Default.MonetizationOn,
                                                contentDescription = null,
                                                tint = if (isCredit) FameEmerald else FameRose,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                tx.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${tx.category} • ${formatRelativeTime(tx.createdAt)} • Bal: ${formatCompactCount(tx.balanceAfter)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isCredit) "+${formatCompactCount(tx.amount)}" else formatCompactCount(tx.amount),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCredit) FameEmerald else FameRose
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Tab 1: Promotion Analytics & Quick Promote Your Own Content
                val revivalCandidate = remember(ownPosts, promotions) {
                    val activeIds = promotions.filter { it.status == "ACTIVE" }.map { it.contentId }.toSet()
                    val cutoffMs = System.currentTimeMillis() - 6L * 3600_000L
                    ownPosts
                        .filter { it.id !in activeIds }
                        .sortedWith(
                            compareByDescending<CreatorPost> { (it.createdAt?.toDate()?.time ?: Long.MAX_VALUE) < cutoffMs }
                                .thenBy { it.viewsCount }
                        )
                        .firstOrNull()
                }
                val siblingSlots = remember(availableProfiles, activeProfileId) {
                    availableProfiles.filter { it.id != activeProfileId }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "bento_growth_sparkline_card") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = com.example.ui.theme.BentoCardSurface,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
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
                                    Text(
                                        text = "Promote & Scale Analytics",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${formatCompactCount(profile.followerCount)} followers",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = com.example.ui.theme.NeonCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                com.example.ui.components.CreatorGrowthSparkline(
                                    points = profile.growthHistory,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                )
                            }
                        }
                    }

                    if (availableProfiles.isNotEmpty()) {
                        item(key = "promo_profile_selector") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Active Creator Profile (@${profile.username})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(availableProfiles, key = { "promo_prof_${it.id}" }) { slot ->
                                        val isSelected = slot.id == activeProfileId
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                if (!isSelected) onSwitchProfile(slot.id)
                                            },
                                            label = {
                                                Text("@${slot.username} (${formatCompactCount(slot.followerCount)})")
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        if (siblingSlots.isNotEmpty()) {
                            item(key = "cross_promote_sibling_profiles") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = FameAmber.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, FameAmber.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Cross-Promote Your Other Profiles",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = FameGold
                                        )
                                        Text(
                                            text = "Use @${profile.username}'s coins or Sandbox balance to boost a sibling creator slot organically.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            items(siblingSlots, key = { "cross_promo_${it.id}" }) { slot ->
                                                val hasActive = promotions.any {
                                                    it.promoType == PromotionAndWalletEngine.PROMO_TYPE_PROFILE &&
                                                        it.contentId == slot.id &&
                                                        it.status == "ACTIVE"
                                                }
                                                Surface(
                                                    onClick = { crossPromoTargetSlot = slot },
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    border = BorderStroke(1.dp, if (hasActive) FameEmerald else FameAmber.copy(alpha = 0.45f)),
                                                    modifier = Modifier
                                                        .width(164.dp)
                                                        .testTag("wallet_cross_promote_${slot.id}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "@${slot.username}",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${formatCompactCount(slot.followerCount)} followers • ${slot.category}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = if (hasActive) "Campaign Active" else "Boost Profile →",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (hasActive) FameEmerald else FameAmber,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (ownedCommunities.isNotEmpty()) {
                        item(key = "promote_community_card") {
                            var selectedCommunityId by remember(ownedCommunities) {
                                mutableStateOf(ownedCommunities.firstOrNull()?.id.orEmpty())
                            }
                            var selectedAdPlan by remember { mutableStateOf(PromotionPlan.SMALL) }
                            val selectedComm = ownedCommunities.firstOrNull { it.id == selectedCommunityId }
                                ?: ownedCommunities.first()
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = BrandViolet.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BrandViolet.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "Promote a Community",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = FameGold
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(ownedCommunities, key = { "promo_comm_${it.id}" }) { comm ->
                                            FilterChip(
                                                selected = comm.id == selectedComm.id,
                                                onClick = { selectedCommunityId = comm.id },
                                                label = { Text("${comm.name} (${formatCompactCount(comm.memberCount)})") }
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onShareCommunityPromo(selectedComm, "STORY") },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                        ) { Text("Story", fontSize = 11.sp) }
                                        OutlinedButton(
                                            onClick = { onShareCommunityPromo(selectedComm, "POST") },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                        ) { Text("Post", fontSize = 11.sp) }
                                        OutlinedButton(
                                            onClick = { onShareCommunityPromo(selectedComm, "REEL") },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                        ) { Text("Reel", fontSize = 11.sp) }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PromotionPlan.entries.forEach { plan ->
                                            FilterChip(
                                                selected = selectedAdPlan == plan,
                                                onClick = { selectedAdPlan = plan },
                                                label = { Text("${plan.defaultCoinCost}c", fontSize = 11.sp) }
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        Button(
                                            onClick = { onLaunchCommunityAd(selectedComm, selectedAdPlan) },
                                            colors = ButtonDefaults.buttonColors(containerColor = FameAmber),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Run Ad", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = FameAmber.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, FameAmber.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = FameAmber)
                                Column {
                                    Text(
                                        "How FameGram Promotions Work",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = FameAmber
                                    )
                                    Text(
                                        "Promotions boost your own post or reel in Explore, Home, and Reels discovery for 24–72 hours. Promotions NEVER buy instant fake likes, views, or followers — all engagement arrives organically over the campaign duration based on content quality.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (ownPosts.isNotEmpty()) {
                        item {
                            Text(
                                "Promote One of Your Posts or Reels",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(ownPosts.take(10), key = { it.id }) { post ->
                                    val hasActive = promotions.any { it.contentId == post.id && it.status == "ACTIVE" }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier
                                            .width(156.dp)
                                            .clickable { onOpenPromotePicker(post) }
                                            .testTag("wallet_promote_post_${post.id}")
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(92.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            ) {
                                                MediaArtwork(
                                                    mediaKey = post.mediaKey,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                if (hasActive) {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = FameAmber,
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(6.dp)
                                                    ) {
                                                        Text(
                                                            "ACTIVE",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.Black,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                post.caption.ifBlank { post.mediaType },
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                if (hasActive) "Boost running" else "Tap to Promote",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FameAmber
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (ownStories.isNotEmpty()) {
                        item(key = "promote_stories_row") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Promote Your Stories",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(ownStories.take(8), key = { "promo_story_${it.id}" }) { story ->
                                        val hasActive = promotions.any { it.contentId == story.id && it.status == "ACTIVE" }
                                        Surface(
                                            onClick = { onOpenPromoteStory(story) },
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                1.dp,
                                                if (hasActive) FameEmerald else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.width(140.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                MediaArtwork(
                                                    mediaKey = story.mediaKey,
                                                    contentDescription = story.overlayText,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(68.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                                Text(
                                                    text = story.overlayText.ifBlank { "Story Highlight" },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (hasActive) "Boost running" else "Promote Story",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = FameAmber
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Phase 7: Content Revival Spotlight for dormant / older published posts
                    if (revivalCandidate != null) {
                        item(key = "content_revival_spotlight") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = BrandViolet.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BrandViolet.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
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
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    ) {
                                        MediaArtwork(
                                            mediaKey = revivalCandidate.mediaKey,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            "CONTENT REVIVAL READY",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandViolet,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            revivalCandidate.caption.ifBlank { "${revivalCandidate.mediaType} Release" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${formatCompactCount(revivalCandidate.viewsCount)} views • Re-introduce to fresh Explore & Reels audiences organically",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { onOpenPromotePicker(revivalCandidate) },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandViolet),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("wallet_content_revival_btn")
                                    ) {
                                        Text("Revive", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    if (promotions.isNotEmpty()) {
                        item {
                            val totalPromoImpressions = remember(promotions) { promotions.sumOf { it.impressions } }
                            val totalPromoReach = remember(promotions) { promotions.sumOf { it.reach } }
                            val totalPromoFollows = remember(promotions) { promotions.sumOf { it.followsAttributed } }
                            val totalPromoVisits = remember(promotions) { promotions.sumOf { it.profileVisits } }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "Aggregate Discovery Performance",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AnimatedStatKpiCard(
                                        label = "Impressions",
                                        numericValue = totalPromoImpressions,
                                        icon = Icons.Default.Visibility,
                                        accentColor = FameAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AnimatedStatKpiCard(
                                        label = "Unique Reach",
                                        numericValue = totalPromoReach,
                                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                                        accentColor = FameEmerald,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AnimatedStatKpiCard(
                                        label = "New Follows",
                                        numericValue = totalPromoFollows,
                                        numericPrefix = "+",
                                        icon = Icons.Default.Groups,
                                        accentColor = BrandViolet,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AnimatedStatKpiCard(
                                        label = "Profile Visits",
                                        numericValue = totalPromoVisits,
                                        icon = Icons.Default.Campaign,
                                        accentColor = FameGold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Campaign Analytics (${filteredPromotions.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("ALL", "ACTIVE", "COMPLETED", "SCHEDULED", "PAUSED")) { status ->
                                    FilterChip(
                                        selected = promoStatusFilter == status,
                                        onClick = { promoStatusFilter = status },
                                        label = { Text(status.lowercase().replaceFirstChar { it.uppercase() }) }
                                    )
                                }
                            }
                        }
                    }

                    if (filteredPromotions.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("No matching promotion campaigns", fontWeight = FontWeight.Bold)
                                    Text(
                                        "Tap Promote on any of your own Posts, Reels, or Stories to expand organic discovery reach starting from 150 coins.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredPromotions, key = { it.id.ifBlank { it.idempotencyKey } }) { promo ->
                            PromotionCampaignAnalyticsCard(campaign = promo)
                        }
                    }
                }
            }
        }
    }

    crossPromoTargetSlot?.let { targetSlot ->
        var selectedPlan by remember(targetSlot.id) { mutableStateOf(PromotionPlan.SMALL) }
        var isSubmitting by remember(targetSlot.id) { mutableStateOf(false) }
        val hasSandbox = remember(profile) { EntitlementResolver.hasActiveSandbox(profile) }
        val preview = remember(targetSlot.id, selectedPlan, profile.followerCount, globalConfig) {
            PromotionAndWalletEngine.buildProfilePromotionPreview(
                targetSlot = targetSlot,
                plan = selectedPlan,
                activeProfile = profile,
                adminConfig = globalConfig
            )
        }
        val canAfford = EntitlementResolver.canAffordVirtualSpend(profile, preview.coinCost)
        ModalBottomSheet(
            onDismissRequest = { if (!isSubmitting) crossPromoTargetSlot = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Cross-Promote @${targetSlot.username}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (hasSandbox) "Sandbox Unlimited Active" else "Available: ${formatCompactCount(profile.coins)} Coins",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (canAfford) FameEmerald else FameRose
                )
                PromotionPlan.entries.forEach { plan ->
                    val planPreview = PromotionAndWalletEngine.buildProfilePromotionPreview(
                        targetSlot = targetSlot,
                        plan = plan,
                        activeProfile = profile,
                        adminConfig = globalConfig
                    )
                    val isSelected = selectedPlan == plan
                    Surface(
                        onClick = { selectedPlan = plan },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) FameAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (isSelected) FameAmber else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.label, fontWeight = FontWeight.Bold)
                                Text(
                                    "${plan.durationHours}h • Est. ${formatCompactCount(planPreview.estimatedReachMin)}–${formatCompactCount(planPreview.estimatedReachMax)} reach",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (hasSandbox) "FREE" else "${planPreview.coinCost} Coins",
                                fontWeight = FontWeight.ExtraBold,
                                color = FameGold
                            )
                        }
                    }
                }
                Text(
                    text = preview.disclaimer,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        isSubmitting = true
                        onPromoteProfile(targetSlot, selectedPlan, preview.coinCost) { _, _ ->
                            isSubmitting = false
                            crossPromoTargetSlot = null
                        }
                    },
                    enabled = canAfford && !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = FameAmber, contentColor = Color.Black),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        text = if (isSubmitting) "Launching..." else "Promote @${targetSlot.username}",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun WalletMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(10.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f)
        )
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
private fun PromotionCampaignAnalyticsCard(campaign: PromotionCampaign) {
    val nowMs = System.currentTimeMillis()
    val totalMs = (campaign.endsAtEpochMs - campaign.startedAtEpochMs).coerceAtLeast(1L)
    val elapsedMs = (nowMs - campaign.startedAtEpochMs).coerceIn(0L, totalMs)
    val progress = if (campaign.status == "COMPLETED") 1f else (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    val remainingHours = ((campaign.endsAtEpochMs - nowMs).coerceAtLeast(0L) / 3_600_000L)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (campaign.status == "ACTIVE") FameAmber.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MediaArtwork(
                    mediaKey = campaign.contentMediaKey,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "${campaign.planId} BOOST • ${campaign.coinsSpent} coins",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = FameAmber
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (campaign.status == "ACTIVE") FameEmerald.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                campaign.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (campaign.status == "ACTIVE") FameEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        campaign.contentCaption.ifBlank { "${campaign.contentType} Promotion" },
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (campaign.status == "ACTIVE") "${remainingHours}h remaining of ${campaign.durationHours}h campaign"
                        else "Completed ${campaign.durationHours}h discovery run",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedHorizontalMetricBar(
                label = if (campaign.status == "ACTIVE") "Campaign delivery progress" else "Campaign complete",
                progress = progress,
                valueText = "${(progress * 100).toInt()}%",
                barColor = if (campaign.status == "ACTIVE") FameAmber else FameEmerald,
                secondaryColor = FameGold,
                barHeight = 7.dp
            )

            // 8-metric organic analytics breakdown (with Community & Cross-Profile conversion metrics)
            if (campaign.promoType == "COMMUNITY") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    PromoStatPill("Views", formatCompactCount(campaign.reach.coerceAtLeast(campaign.impressions)))
                    PromoStatPill("CTA Clicks", formatCompactCount(campaign.ctaClicks))
                    PromoStatPill("Joined", "+${formatCompactCount(campaign.membersJoined)}")
                    PromoStatPill("Conv. Rate", String.format("%.1f%%", campaign.conversionRatePct))
                }
            } else if (campaign.promoType == PromotionAndWalletEngine.PROMO_TYPE_PROFILE) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    PromoStatPill("Impressions", formatCompactCount(campaign.impressions))
                    PromoStatPill("Reach", formatCompactCount(campaign.reach))
                    PromoStatPill("Profile Visits", formatCompactCount(campaign.profileVisits))
                    PromoStatPill("+Follows", "+${formatCompactCount(campaign.followsAttributed)}")
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    PromoStatPill("Impressions", formatCompactCount(campaign.impressions))
                    PromoStatPill("Reach", formatCompactCount(campaign.reach))
                    PromoStatPill("Plays", formatCompactCount(campaign.plays))
                    PromoStatPill("Follows", "+${formatCompactCount(campaign.followsAttributed)}")
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    PromoStatPill("Likes", formatCompactCount(campaign.likes))
                    PromoStatPill("Comments", formatCompactCount(campaign.comments))
                    PromoStatPill("Shares", formatCompactCount(campaign.shares))
                    PromoStatPill("Profile Visits", formatCompactCount(campaign.profileVisits))
                }
            }
        }
    }
}

@Composable
private fun PromoStatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
    }
}

/**
 * Reusable Owner-Only Promote Post / Reel Bottom Sheet.
 * Exact Default Pricing: Small = 150 coins (24h), Medium = 200 coins (48h), Large = 250 coins (72h)
 * (respecting admin global config overrides if configured).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromoteContentBottomSheet(
    post: CreatorPost,
    profile: PlayerProfile,
    globalConfig: GlobalAdminConfig,
    isLaunching: Boolean,
    onDismiss: () -> Unit,
    onConfirmPromote: (PromotionPlan, Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPlan by remember { mutableStateOf(PromotionPlan.SMALL) }

    fun priceFor(plan: PromotionPlan): Long = when (plan) {
        PromotionPlan.SMALL -> globalConfig.promoSmallCoins.coerceAtLeast(50L)
        PromotionPlan.MEDIUM -> globalConfig.promoMediumCoins.coerceAtLeast(50L)
        PromotionPlan.LARGE -> globalConfig.promoLargeCoins.coerceAtLeast(50L)
    }

    val selectedCost = priceFor(selectedPlan)
    val hasActiveSandbox = remember(profile) { EntitlementResolver.hasActiveSandbox(profile) }
    val preview = remember(post.id, selectedPlan, profile.followerCount, selectedCost, hasActiveSandbox) {
        PromotionAndWalletEngine.buildPreview(
            post = post,
            plan = selectedPlan,
            followerCount = profile.followerCount,
            customCost = selectedCost,
            hasActiveSandbox = hasActiveSandbox
        )
    }
    val hasEnoughCoins = EntitlementResolver.canAffordVirtualSpend(profile, selectedCost)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = FameAmber)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Promote Your ${if (post.mediaType == "REEL") "Reel" else "Post"}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (hasActiveSandbox) {
                            "Unlimited Coins (Sandbox) • Saved wallet: ${formatCompactCount(profile.coins)}"
                        } else {
                            "Balance: ${formatCompactCount(profile.coins)} Creator Coins"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasEnoughCoins) FameEmerald else FameRose
                    )
                }
            }

            // Content preview row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MediaArtwork(
                        mediaKey = post.mediaKey,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            post.caption.ifBlank { "Your ${post.mediaType.lowercase()}" },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Quality score ${post.qualityScore}/100 • Current views: ${formatCompactCount(post.viewsCount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Tier selector (150 / 200 / 250 coins)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PromotionPlan.entries.forEach { plan ->
                    val cost = priceFor(plan)
                    val isSelected = selectedPlan == plan
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) FameAmber.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) FameAmber else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { selectedPlan = plan }
                            .testTag("promote_plan_${plan.id.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(plan.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                    if (plan == PromotionPlan.MEDIUM) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = FameAmber) {
                                            Text(
                                                "POPULAR",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.Black,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "${plan.durationHours}h discovery window • ${plan.description}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "$cost Coins",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = FameGold
                                )
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = FameAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reach estimate + honest disclaimer
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = FameAmber, modifier = Modifier.size(16.dp))
                            Text("Estimated Discovery Reach", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "${formatCompactCount(preview.estimatedReachMin)} – ${formatCompactCount(preview.estimatedReachMax)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = FameAmber
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Text(
                            "Starts immediately • Runs ${selectedPlan.durationHours} hours",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        preview.disclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = { onConfirmPromote(selectedPlan, selectedCost) },
                enabled = hasEnoughCoins && !isLaunching,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_promote_btn"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FameAmber, contentColor = Color.Black)
            ) {
                if (isLaunching) {
                    com.example.ui.motion.RotatingCoinLoader(
                        size = 34.dp,
                        goldTheme = true,
                        modifier = Modifier.testTag("promote_coin_loader")
                    )
                } else {
                    Text(
                        if (hasEnoughCoins) "Start ${selectedPlan.label} • $selectedCost Coins"
                        else "Need ${selectedCost - profile.coins} More Coins",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
