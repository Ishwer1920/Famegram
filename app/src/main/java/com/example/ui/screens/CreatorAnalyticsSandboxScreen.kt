package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.engine.AnalyticsMetricChannel
import com.example.engine.AnalyticsTimeframe
import com.example.engine.CreatorDifficultyEngine
import com.example.engine.DifficultyMode
import com.example.engine.FameGramIdentityEngine
import com.example.engine.FollowerEvent
import com.example.engine.MetricSnapshot
import com.example.engine.PerformanceAnalyticsEngine
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.MomentumMeterGlassCard
import com.example.ui.theme.AmplifyIceBlue
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.CrystalLossCoral
import com.example.ui.theme.EchoViolet
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.SparkAmber
import kotlin.math.abs

/**
 * Persona -> Insights & Pro Sandbox hub:
 * - Open to ALL users: Instagram-style Performance Analytics (24h, 7d, 30d, 1y),
 *   posting pace / negative interaction meter, Aura Score, Emotion Pulse, Influence Map,
 *   Fame Events, and live Connections momentum meter.
 * - Strictly Pro-gated (via Promo/Redeem Code): Creator Sandbox Boosters.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorAnalyticsSandboxScreen(
    creatorId: String,
    followerCount: Long,
    coins: Long,
    lastDelta: Long,
    lastReason: String,
    showDeltaPill: Boolean,
    momentumScore: Int,
    streakDays: Int,
    hoursSinceLastPost: Int,
    difficultyMode: DifficultyMode,
    recentEvents: List<FollowerEvent>,
    onSelectDifficulty: (DifficultyMode) -> Unit,
    onSandboxAddFollowers: (Long, String) -> Unit,
    onSandboxAddCoins: (Long) -> Unit,
    onSimulateIdleDrop: () -> Unit,
    onOpenBusinessHub: () -> Unit,
    onBack: () -> Unit,
    momentsCount: Int = 0,
    totalSparks: Long = 0L,
    homeRegion: String = "Global",
    onOpenFrameStudio: () -> Unit = {},
    isPro: Boolean = false,
    onOpenProRedeem: () -> Unit = {},
    metricSnapshots: List<MetricSnapshot> = emptyList(),
    recentPostsCount24h: Int = 0
) {
    var selectedTimeframeIdx by remember { mutableIntStateOf(0) }
    var selectedChannel by remember { mutableStateOf(AnalyticsMetricChannel.CONNECTIONS) }
    val timeframes = AnalyticsTimeframe.entries
    val activeTimeframe = timeframes[selectedTimeframeIdx.coerceIn(0, timeframes.lastIndex)]

    val summary = remember(metricSnapshots, activeTimeframe, selectedChannel) {
        PerformanceAnalyticsEngine.summarize(
            snapshots = metricSnapshots,
            timeframe = activeTimeframe,
            channel = selectedChannel
        )
    }

    val aura = remember(followerCount, momentsCount, streakDays, momentumScore, totalSparks) {
        FameGramIdentityEngine.computeAuraScore(
            connections = followerCount,
            momentsCount = momentsCount,
            streakDays = streakDays,
            momentumScore = momentumScore,
            totalSparks = totalSparks
        )
    }
    val recentLost = remember(recentEvents) { recentEvents.firstOrNull()?.delta?.let { it < 0L } == true }
    val emotionPulse = remember(momentumScore, recentLost) {
        FameGramIdentityEngine.computeEmotionPulse(momentumScore, recentLost)
    }
    val regions = remember(homeRegion, followerCount) {
        FameGramIdentityEngine.computeInfluenceMap(homeRegion, followerCount)
    }
    val fameEvents = remember(followerCount, momentsCount, streakDays) {
        FameGramIdentityEngine.generateFameEvents(followerCount, momentsCount, streakDays)
    }

    val fatigueLabel = CreatorDifficultyEngine.fatigueRiskLabel(recentPostsCount24h)
    val fatigueRiskPct = ((difficultyMode.hateWavePostChance +
        CreatorDifficultyEngine.fatiguePenaltyChance(recentPostsCount24h)) * 100.0).toInt()
    val fatigueColor = when (fatigueLabel) {
        "Over-posting" -> CrystalLossCoral
        "Warming" -> SparkAmber
        "Active" -> AmplifyIceBlue
        else -> BrandEmerald
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Column {
                        Text("Insights", fontWeight = FontWeight.Black, fontSize = 20.sp)
                        Text(
                            text = "ID $creatorId • Aura ${aura.totalScore} (${aura.tierLabel})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("analytics_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    LiquidGlassPill(
                        variant = GlassVariant.FLOATING_ACTION,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = "Coins", tint = BrandGold, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(formatCompactCount(coins), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Instagram-Style Performance Overview (24h / 7d / 30d / 1y) — FREE FOR ALL
            item {
                LiquidGlassCard(
                    variant = GlassVariant.PREMIUM,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = BrandEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "PERFORMANCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandEmerald,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.08f)
                        ) {
                            Text(
                                text = "ER ${PerformanceAnalyticsEngine.formatPercent(summary.engagementRatePct)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmplifyIceBlue,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    GlassSegmentedControl(
                        options = timeframes.map { it.shortLabel },
                        selectedIndex = selectedTimeframeIdx,
                        onSelect = { selectedTimeframeIdx = it },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(14.dp))

                    // Net Connections hero row
                    val netSign = when {
                        summary.connectionsNet > 0L -> "+"
                        else -> ""
                    }
                    val netColor = when {
                        summary.connectionsNet > 0L -> BrandEmerald
                        summary.connectionsNet < 0L -> CrystalLossCoral
                        else -> Color.White
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = activeTimeframe.fullLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "$netSign${formatCompactCount(summary.connectionsNet)}",
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Black,
                                    color = netColor,
                                    modifier = Modifier.testTag("insights_connections_net")
                                )
                                Text(
                                    text = "Connections",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "+${formatCompactCount(summary.connectionsGained)} gained",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandEmerald
                            )
                            Text(
                                text = "-${formatCompactCount(summary.connectionsLost)} lost",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (summary.connectionsLost > 0L) CrystalLossCoral else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // 2x2 metric tiles (Sparks, Echoes, Amplify, Reach)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InsightMetricTile(
                            label = "Sparks",
                            value = "+${formatCompactCount(summary.sparksGained)}",
                            tint = SparkAmber,
                            modifier = Modifier.weight(1f)
                        )
                        InsightMetricTile(
                            label = "Echoes",
                            value = "+${formatCompactCount(summary.echoesGained)}",
                            tint = EchoViolet,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InsightMetricTile(
                            label = "Amplify",
                            value = "+${formatCompactCount(summary.amplifyGained)}",
                            tint = AmplifyIceBlue,
                            modifier = Modifier.weight(1f)
                        )
                        InsightMetricTile(
                            label = "Reach",
                            value = "+${formatCompactCount(summary.reachGained)}",
                            tint = Color(0xFFF5F5F7),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Channel chips for chart
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AnalyticsMetricChannel.entries.forEach { ch ->
                            val selected = ch == selectedChannel
                            val chColor = channelColor(ch)
                            Surface(
                                onClick = { selectedChannel = ch },
                                shape = RoundedCornerShape(50),
                                color = if (selected) chColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) chColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f)
                                )
                            ) {
                                Text(
                                    text = ch.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) chColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Liquid Glass Bar Chart
                    PerformanceBarChart(
                        values = summary.buckets,
                        accent = channelColor(selectedChannel),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    )

                    if (summary.connectionsGained == 0L && summary.sparksGained == 0L && summary.reachGained == 0L) {
                        Text(
                            text = "Publish a Moment or Motion clip to start tracking real ${activeTimeframe.shortLabel} performance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }

            // 2. Posting Pace & Negative Interaction Monitor
            item {
                LiquidGlassCard(
                    variant = GlassVariant.SETTINGS,
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = fatigueColor, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Audience Pace (Last 24h)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Text(
                                    text = "$recentPostsCount24h uploads • ~$fatigueRiskPct% backlash risk • ${summary.negativeEventsCount} negative events (${activeTimeframe.shortLabel})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = fatigueColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, fatigueColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = fatigueLabel,
                                color = fatigueColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 3. Aura Score Breakdown
            item {
                LiquidGlassCard(
                    variant = GlassVariant.SETTINGS,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("AURA SCORE", style = MaterialTheme.typography.labelSmall, color = SparkAmber, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                            Text(
                                text = aura.tierLabel,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SparkAmber.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SparkAmber.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "${aura.totalScore}",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = SparkAmber,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    AuraMetricRow("Consistency", aura.consistency, SparkAmber)
                    AuraMetricRow("Engagement", aura.engagement, EchoViolet)
                    AuraMetricRow("Creativity", aura.creativity, AmplifyIceBlue)
                    AuraMetricRow("Popularity", aura.popularity, Color(0xFFF5F5F7))
                    AuraMetricRow("Audience Trust", aura.trust, BrandEmerald)
                }
            }

            // 4. Emotion Pulse
            item {
                LiquidGlassCard(
                    variant = GlassVariant.SETTINGS,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text("EMOTION PULSE", style = MaterialTheme.typography.labelSmall, color = EchoViolet, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = emotionPulse.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    emotionPulse.shares.forEach { (emotion, pct) ->
                        val tint = Color(emotion.colorHex)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(emotion.label, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(104.dp))
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50)),
                                color = tint,
                                trackColor = Color.White.copy(alpha = 0.08f)
                            )
                            Text("$pct%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tint, modifier = Modifier.width(34.dp))
                        }
                    }
                }
            }

            // 5. Influence Map
            item {
                LiquidGlassCard(
                    variant = GlassVariant.SETTINGS,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = AmplifyIceBlue, modifier = Modifier.size(18.dp))
                        Text("INFLUENCE MAP", style = MaterialTheme.typography.labelSmall, color = AmplifyIceBlue, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    regions.forEach { r ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.regionName, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Text(r.cityHub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${r.sharePercent}%", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                Text(r.trendDelta, color = BrandEmerald, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }

            // 6. Fame Events
            item {
                Text(
                    text = "Fame Events",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(fameEvents, key = { it.id }) { evt ->
                LiquidGlassCard(
                    variant = GlassVariant.SETTINGS,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(evt.category, fontSize = 10.sp, fontWeight = FontWeight.Black, color = SparkAmber, letterSpacing = 1.sp)
                        Text(evt.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(evt.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(evt.rewardLabel, style = MaterialTheme.typography.labelSmall, color = BrandEmerald, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 7. Live Momentum Meter
            item {
                MomentumMeterGlassCard(
                    followerCount = followerCount,
                    lastDelta = lastDelta,
                    lastReason = lastReason,
                    showDeltaPill = showDeltaPill,
                    momentumScore = momentumScore,
                    streakDays = streakDays,
                    hoursSinceLastPost = hoursSinceLastPost,
                    difficultyMode = difficultyMode,
                    recentEvents = recentEvents,
                    onSelectDifficulty = onSelectDifficulty,
                    onSimulateIdleTest = onSimulateIdleDrop
                )
            }

            // 8. Creator Sandbox Boosters — STRICTLY PRO-GATED (Promo Code required)
            item {
                if (isPro) {
                    LiquidGlassCard(
                        variant = GlassVariant.PREMIUM,
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = PrismCyan)
                            Text("Creator Sandbox Boosters", fontWeight = FontWeight.Black, fontSize = 16.sp)
                            Spacer(Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = BrandEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "PRO",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = BrandEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "Test Viral Waves, boost Coins for promotions & Business Hub, or simulate inactivity drops.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )

                        Text("Boost Connections", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(100L to "+100", 1_000L to "+1K", 10_000L to "+10K").forEach { (amt, lbl) ->
                                OutlinedButton(
                                    onClick = { onSandboxAddFollowers(amt, "Sandbox Boost") },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("sandbox_followers_$amt")
                                ) {
                                    Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("Boost Wallet Coins", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(500L to "+500c", 2_500L to "+2.5Kc", 10_000L to "+10Kc").forEach { (amt, lbl) ->
                                OutlinedButton(
                                    onClick = { onSandboxAddCoins(amt) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("sandbox_coins_$amt")
                                ) {
                                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = BrandGold, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSandboxAddFollowers(350L, "Viral Wave") },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f).height(46.dp).testTag("sandbox_viral_push")
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Viral Wave", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = onSimulateIdleDrop,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, CrystalLossCoral.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f).height(46.dp).testTag("sandbox_test_drop")
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = CrystalLossCoral, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Test Drop", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrystalLossCoral)
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenBusinessHub,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = BrandEmerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Business Hub", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = onOpenFrameStudio,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = EchoViolet, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Frames", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                } else {
                    LiquidGlassCard(
                        variant = GlassVariant.SETTINGS,
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.testTag("sandbox_locked_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(BrandGold.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Sandbox Locked", tint = BrandGold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sandbox Locked (Pro Only)", fontWeight = FontWeight.Black, fontSize = 16.sp)
                                Text(
                                    text = "Enter a Promo Code to unlock follower boosters, coin boosts, and Viral Wave testing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onOpenProRedeem,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sandbox_unlock_promo_button")
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Enter Promo Code to Unlock", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            if (recentEvents.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Connections Activity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(recentEvents.take(12), key = { it.id }) { ev ->
                    val isGain = ev.delta >= 0L
                    val tint = if (isGain) BrandEmerald else CrystalLossCoral
                    val sign = if (isGain) "+${ev.delta}" else "${ev.delta}"
                    LiquidGlassCard(
                        variant = GlassVariant.SETTINGS,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ev.reason, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = tint.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = sign,
                                    color = tint,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(36.dp)) }
        }
    }
}

private fun channelColor(channel: AnalyticsMetricChannel): Color = when (channel) {
    AnalyticsMetricChannel.CONNECTIONS -> BrandEmerald
    AnalyticsMetricChannel.SPARKS -> SparkAmber
    AnalyticsMetricChannel.ECHOES -> EchoViolet
    AnalyticsMetricChannel.AMPLIFY -> AmplifyIceBlue
    AnalyticsMetricChannel.REACH -> Color(0xFFF5F5F7)
}

@Composable
private fun InsightMetricTile(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontWeight = FontWeight.Black, fontSize = 18.sp, color = tint)
        }
    }
}

@Composable
private fun PerformanceBarChart(
    values: List<Long>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            val count = values.size.coerceAtLeast(1)
            val maxAbs = values.maxOfOrNull { abs(it) }?.coerceAtLeast(1L) ?: 1L
            val slotW = size.width / count
            val barW = (slotW * 0.56f).coerceAtLeast(6f)
            val baselineY = size.height

            // Subtle baseline
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(0f, baselineY),
                end = Offset(size.width, baselineY),
                strokeWidth = 1.5f
            )

            values.forEachIndexed { idx, raw ->
                val x = idx * slotW + (slotW - barW) / 2f
                val isNeg = raw < 0L
                val frac = (abs(raw).toFloat() / maxAbs.toFloat()).coerceIn(0f, 1f)
                val barH = if (raw == 0L) 4f else (size.height * frac).coerceAtLeast(10f)
                val topY = baselineY - barH
                val color = if (isNeg) CrystalLossCoral else accent
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(color, color.copy(alpha = if (raw == 0L) 0.18f else 0.35f)),
                        startY = topY,
                        endY = baselineY
                    ),
                    topLeft = Offset(x, topY),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
    }
}

@Composable
private fun AuraMetricRow(label: String, score: Int, tint: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(104.dp))
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50)),
            color = tint,
            trackColor = Color.White.copy(alpha = 0.08f)
        )
        Text("$score", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tint, modifier = Modifier.width(28.dp))
    }
}
