package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.data.CreatorExpansionWave2Store
import com.example.data.CreatorExpansionWave3Store
import com.example.data.CreatorLifeState
import com.example.data.CreatorLifeStore
import com.example.data.Wave2State
import com.example.data.Wave3State
import com.example.engine.CreatorLifeEngine
import com.example.engine.DifficultyMode
import com.example.model.CreatorPost
import com.example.model.PlayerProfile
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.CrystalLossCoral
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.SparkAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorHubScreen(
    profile: PlayerProfile,
    coins: Long,
    followerCount: Long,
    streakDays: Int,
    difficulty: DifficultyMode,
    isPro: Boolean,
    lifeState: CreatorLifeState,
    lifeStore: CreatorLifeStore,
    wave2State: Wave2State = Wave2State(),
    wave2Store: CreatorExpansionWave2Store? = null,
    wave3State: Wave3State = Wave3State(),
    wave3Store: CreatorExpansionWave3Store? = null,
    businessLifetimeRev: Long = 0L,
    posts: List<CreatorPost>,
    onSetNumberDisplayMode: (String) -> Unit = {},
    onCoinsDelta: (Long, String, String) -> Unit,
    onFollowersDelta: (Long, String) -> Unit,
    onPublishMoment: (caption: String, mediaType: String, mediaKey: String, isViralBoost: Boolean) -> Unit,
    onOpenLiveStudio: () -> Unit,
    onOpenProRedeem: () -> Unit,
    onOpenCreateStory: () -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0=Viral, 1=Wealth, 2=Fame, 3=Life, 4=Tools, 5=Empire+, 6=Lab+
    val tabs = listOf(
        Triple("Viral", Icons.Rounded.Bolt, SparkAmber),
        Triple("Wealth", Icons.Rounded.Paid, BrandEmerald),
        Triple("Fame", Icons.Rounded.EmojiEvents, BrandGold),
        Triple("Life", Icons.Rounded.Workspaces, PrismCyan),
        Triple("Tools", Icons.Rounded.Tune, Color(0xFFC084FC)),
        Triple("Empire+", Icons.Rounded.Bolt, BrandGold),
        Triple("Lab+", Icons.Rounded.AutoAwesome, PrismCyan)
    )

    BackHandler(onBack = onBack)

    val netWorth = remember(coins, lifeState) {
        CreatorLifeEngine.computeNetWorth(coins, lifeState)
    }
    val xpNeed = remember(lifeState.level) {
        CreatorLifeEngine.xpRequiredForLevel(lifeState.level)
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Creator Hub", fontWeight = FontWeight.Black, fontSize = 20.sp)
                            if (isPro) {
                                Surface(shape = RoundedCornerShape(50), color = BrandGold.copy(alpha = 0.2f)) {
                                    Text(
                                        "VIP PRO",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = BrandGold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Lv ${lifeState.level} ${CreatorLifeEngine.levelTitle(lifeState.level)} • Net Worth ${formatCompactCount(netWorth)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("creator_hub_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Compact Obsidian Glass Telemetry Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HubStatChip("Coins", formatCompactCount(coins), BrandGold, Modifier.weight(1f))
                HubStatChip("Aura", "${lifeState.auraScore}/100", PrismCyan, Modifier.weight(1f))
                HubStatChip(
                    "Energy",
                    if (lifeState.isBurnedOut) "${lifeState.energy}!" else "${lifeState.energy}",
                    if (lifeState.energy < 30 || lifeState.isBurnedOut) CrystalLossCoral else BrandEmerald,
                    Modifier.weight(1f)
                )
                HubStatChip("XP", "${formatCompactCount(lifeState.xp)}", SparkAmber, Modifier.weight(1f))
            }

            // XP Progress Bar
            LinearProgressIndicator(
                progress = { (lifeState.xp.coerceAtMost(xpNeed).toFloat() / xpNeed.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f) },
                color = BrandGold,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
            )

            // Pillar Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, (label, icon, tint) ->
                    val selected = activeTab == idx
                    Surface(
                        onClick = { activeTab = idx },
                        shape = RoundedCornerShape(50),
                        color = if (selected) tint.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(
                            if (selected) 1.4.dp else 0.8.dp,
                            if (selected) tint else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("creator_hub_tab_${label.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                            Text(label, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold, color = if (selected) tint else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // Tab Body
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    0 -> CreatorHubViralTab(
                        lifeState = lifeState,
                        lifeStore = lifeStore,
                        posts = posts,
                        coins = coins,
                        onCoinsDelta = onCoinsDelta,
                        onFollowersDelta = onFollowersDelta,
                        onPublishMoment = onPublishMoment,
                        onMessage = onMessage
                    )
                    1 -> CreatorHubWealthTab(
                        lifeState = lifeState,
                        lifeStore = lifeStore,
                        coins = coins,
                        followerCount = followerCount,
                        difficulty = difficulty,
                        isPro = isPro,
                        onCoinsDelta = onCoinsDelta,
                        onOpenProRedeem = onOpenProRedeem,
                        onMessage = onMessage
                    )
                    2 -> CreatorHubFameTab(
                        profile = profile,
                        lifeState = lifeState,
                        lifeStore = lifeStore,
                        coins = coins,
                        followerCount = followerCount,
                        streakDays = streakDays,
                        netWorth = netWorth,
                        isPro = isPro,
                        onCoinsDelta = onCoinsDelta,
                        onFollowersDelta = onFollowersDelta,
                        onPublishMoment = onPublishMoment,
                        onMessage = onMessage
                    )
                    3 -> CreatorHubLifeTab(
                        lifeState = lifeState,
                        lifeStore = lifeStore,
                        coins = coins,
                        isPro = isPro,
                        onCoinsDelta = onCoinsDelta,
                        onFollowersDelta = onFollowersDelta,
                        onOpenProRedeem = onOpenProRedeem,
                        onMessage = onMessage
                    )
                    4 -> CreatorHubToolsTab(
                        profile = profile,
                        lifeState = lifeState,
                        lifeStore = lifeStore,
                        followerCount = followerCount,
                        posts = posts,
                        isPro = isPro,
                        onCoinsDelta = onCoinsDelta,
                        onFollowersDelta = onFollowersDelta,
                        onOpenLiveStudio = onOpenLiveStudio,
                        onOpenCreateStory = onOpenCreateStory,
                        onOpenProRedeem = onOpenProRedeem,
                        onMessage = onMessage
                    )
                    5 -> if (wave2Store != null) {
                        CreatorHubWave2Tab(
                            state = wave2State,
                            store = wave2Store,
                            coins = coins,
                            followerCount = followerCount,
                            businessLifetimeRev = businessLifetimeRev,
                            isPro = isPro,
                            onCoinsDelta = onCoinsDelta,
                            onFollowersDelta = onFollowersDelta,
                            onMessage = onMessage
                        )
                    }
                    6 -> if (wave3Store != null) {
                        CreatorHubWave3Tab(
                            profile = profile,
                            state = wave3State,
                            store = wave3Store,
                            coins = coins,
                            followerCount = followerCount,
                            streakDays = streakDays,
                            businessLifetimeRev = businessLifetimeRev,
                            onSetNumberDisplayMode = onSetNumberDisplayMode,
                            onCoinsDelta = onCoinsDelta,
                            onFollowersDelta = onFollowersDelta,
                            onMessage = onMessage
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HubStatChip(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(0.7.dp, tint.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
            Text(label, fontSize = 10.sp, color = tint, fontWeight = FontWeight.Bold)
            Text(value, fontSize = 12.5.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

@Composable
internal fun HubSectionHeader(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun HubGlassCard(
    variant: GlassVariant = GlassVariant.SETTINGS,
    content: @Composable () -> Unit
) {
    LiquidGlassCard(
        variant = variant,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}
