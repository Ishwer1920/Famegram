package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.data.ScheduledLiveItem
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.CrystalLossCoral
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.SparkAmber
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Interactive FameGram On Air Live Studio + Live Scheduling & Crowd Hype Promotion.
 * - Viewer counts scale realistically by Connections:
 *   A 1,000,000-follower creator draws ~60% peak watching, surging past 30% within ~2 minutes
 *   (and even faster when starting a promoted scheduled live!).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalLiveStudioScreen(
    displayName: String,
    username: String,
    followerCount: Long,
    scheduledLives: List<ScheduledLiveItem>,
    onScheduleLive: (ScheduledLiveItem) -> Unit,
    onPromoteScheduledLive: (ScheduledLiveItem) -> Unit,
    onLiveEnded: (peakViewers: Long, newConnections: Long, earnedCoins: Long, earnedSparks: Long, title: String) -> Unit,
    onBack: () -> Unit
) {
    var isOnAir by remember { mutableStateOf(false) }
    var liveTitle by remember { mutableStateOf("Q&A + Behind the Scenes") }
    var activeScheduledId by remember { mutableStateOf<String?>(null) }
    var hypeMultiplier by remember { mutableStateOf(1.0f) }

    // Schedule form state
    var schedTitle by remember { mutableStateOf("Big Announcement Live") }
    var schedOffsetHours by remember { mutableIntStateOf(24) }

    // Live telemetry
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var viewersNow by remember { mutableLongStateOf(0L) }
    var peakViewers by remember { mutableLongStateOf(0L) }
    var liveSparks by remember { mutableLongStateOf(0L) }
    var newConnections by remember { mutableLongStateOf(0L) }
    var earnedCoins by remember { mutableLongStateOf(0L) }
    val liveChat = remember { mutableStateListOf<String>() }

    // Co-Host, Audio Room / Podcast Mode & Viewer Poll Battle state
    var isAudioRoom by remember { mutableStateOf(false) }
    var coHostHandle by remember { mutableStateOf("") }
    var pollActive by remember { mutableStateOf(false) }
    var pollVotesA by remember { mutableLongStateOf(0L) }
    var pollVotesB by remember { mutableLongStateOf(0L) }
    var superChatTotal by remember { mutableLongStateOf(0L) }

    val peakTarget = remember(followerCount, hypeMultiplier, coHostHandle) {
        val base = when {
            followerCount <= 0L -> 12L
            followerCount < 1_000L -> maxOf(10L, (followerCount * 0.28).roundToLong())
            followerCount < 100_000L -> (followerCount * 0.42).roundToLong()
            else -> (followerCount * 0.60).roundToLong() // 1M -> ~600,000 watching!
        }
        val coHostMult = if (coHostHandle.isNotBlank()) 1.25f else 1.0f
        (base * hypeMultiplier * coHostMult).roundToLong().coerceAtLeast(8L)
    }

    val chatPool = remember {
        listOf(
            "@aria_lens: FINALLY YOU'RE LIVE!!",
            "@mira.travels: Hello from Mumbai!!",
            "@kai.visuals: Viewer count is flying up!!",
            "@rohan.tech: Been waiting for this scheduled stream!",
            "@diya.glow: Sending Sparks!",
            "@jin.street: Drop the next announcement!",
            "@tara.art: Best stream on FameGram right now!"
        )
    }

    LaunchedEffect(isOnAir) {
        if (!isOnAir) return@LaunchedEffect
        while (isOnAir) {
            delay(1_000L)
            elapsedSeconds += 1
            // Reach ~30% of followers by ~120s (and climb smoothly toward 60% peak target)
            val twoMinuteProgress = (elapsedSeconds / 120f).coerceIn(0f, 1f)
            val extendedProgress = ((elapsedSeconds - 120).coerceAtLeast(0) / 180f).coerceIn(0f, 1f)
            val targetAtSec = (peakTarget * (0.50f * twoMinuteProgress + 0.50f * extendedProgress))
                .roundToLong()
                .coerceAtLeast(1L)
            val jitter = if (targetAtSec > 20L) Random.nextLong(-targetAtSec / 40L, targetAtSec / 25L + 1L) else Random.nextLong(0L, 3L)
            viewersNow = (maxOf(viewersNow, targetAtSec) + jitter).coerceIn(1L, (peakTarget * 1.15f).roundToLong())
            if (viewersNow > peakViewers) peakViewers = viewersNow

            val sparkBump = maxOf(1L, (viewersNow / 180L).coerceAtMost(9_000L))
            liveSparks += sparkBump
            if (elapsedSeconds % 3 == 0) {
                val folGain = maxOf(1L, (viewersNow / 2500L).coerceAtMost(1_500L))
                newConnections += folGain
                earnedCoins += maxOf(1L, (viewersNow / 4000L).coerceAtMost(120L))
                liveChat.add(0, chatPool.random())
                if (pollActive) {
                    pollVotesA += maxOf(1L, (viewersNow / 280L).coerceAtLeast(1L))
                    pollVotesB += maxOf(1L, (viewersNow / 340L).coerceAtLeast(1L))
                }
                if (elapsedSeconds % 9 == 0) {
                    val gift = listOf("Prism Rose" to 15L, "Golden Bolt" to 35L, "Crown Drop" to 90L).random()
                    superChatTotal += gift.second
                    earnedCoins += gift.second
                    liveChat.add(0, "SUPER-CHAT: Fan sent ${gift.first} (+${gift.second}c)!")
                }
                if (liveChat.size > 16) liveChat.removeAt(liveChat.lastIndex)
            }
        }
    }

    fun endLive() {
        isOnAir = false
        onLiveEnded(peakViewers, newConnections, earnedCoins, liveSparks, liveTitle)
        elapsedSeconds = 0
        viewersNow = 0L
        peakViewers = 0L
        liveSparks = 0L
        newConnections = 0L
        earnedCoins = 0L
        liveChat.clear()
        pollActive = false
        pollVotesA = 0L
        pollVotesB = 0L
        superChatTotal = 0L
        hypeMultiplier = 1.0f
        activeScheduledId = null
    }

    BackHandler {
        if (isOnAir) endLive() else onBack()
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (isOnAir) "ON AIR" else "Live Studio", fontWeight = FontWeight.Black, fontSize = 20.sp)
                        if (isOnAir) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(CrystalLossCoral))
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { if (isOnAir) endLive() else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (isOnAir) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF1A0710),
                                Color(0xFF060608),
                                Color(0xFF000000)
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides Color.White
                ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    // Top telemetry bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(displayName, fontWeight = FontWeight.Black, fontSize = 16.sp)
                            Text("@$username • $liveTitle", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = CrystalLossCoral.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, CrystalLossCoral)
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text(formatCompactCount(viewersNow), fontWeight = FontWeight.Black, fontSize = 12.sp)
                                }
                            }
                            Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.12f)) {
                                Text(
                                    text = "${elapsedSeconds / 60}:${(elapsedSeconds % 60).toString().padStart(2, '0')}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Live stat pills
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.08f)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Sparks", fontSize = 10.sp, color = SparkAmber, fontWeight = FontWeight.Bold)
                                Text(formatCompactCount(liveSparks), fontWeight = FontWeight.Black, fontSize = 15.sp)
                            }
                        }
                        Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.08f)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("+Connections", fontSize = 10.sp, color = BrandEmerald, fontWeight = FontWeight.Bold)
                                Text(formatCompactCount(newConnections), fontWeight = FontWeight.Black, fontSize = 15.sp)
                            }
                        }
                        Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.08f)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Coins", fontSize = 10.sp, color = BrandGold, fontWeight = FontWeight.Bold)
                                Text(formatCompactCount(earnedCoins), fontWeight = FontWeight.Black, fontSize = 15.sp)
                            }
                        }
                    }

                    // Flowing chat comments
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        reverseLayout = true,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(liveChat) { msg ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.55f),
                                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f))
                            ) {
                                Text(msg, fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                        }
                    }

                    // Co-Host & Poll Battle Live Controls
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        OutlinedButton(
                            onClick = {
                                pollActive = !pollActive
                                if (pollActive) {
                                    liveChat.add(0, "POLL STARTED: Team Drop vs Team Q&A — vote now!")
                                }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(
                                text = if (pollActive) "Poll: ${formatCompactCount(pollVotesA)} vs ${formatCompactCount(pollVotesB)}" else "Start Poll Battle",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = BrandGold.copy(alpha = 0.16f)) {
                            Text(
                                text = "Gifts +${formatCompactCount(superChatTotal)}c",
                                color = BrandGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                modifier = androidx.compose.ui.Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { endLive() },
                        colors = ButtonDefaults.buttonColors(containerColor = CrystalLossCoral),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("end_live_button")
                    ) {
                        Text(if (isAudioRoom) "End Audio Room & Save" else "End Live & Save Stats", fontWeight = FontWeight.Black)
                    }
                }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Start Live Now card
                item {
                    LiquidGlassCard(
                        variant = GlassVariant.PREMIUM,
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = CrystalLossCoral)
                            Text("Go Live Now", fontWeight = FontWeight.Black, fontSize = 17.sp)
                        }
                        Text(
                            text = "Expected peak crowd: ${formatCompactCount(peakTarget)} viewers based on your ${formatCompactCount(followerCount)} Connections.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                        )
                        OutlinedTextField(
                            value = liveTitle,
                            onValueChange = { liveTitle = it.take(60) },
                            label = { Text(if (isAudioRoom) "Audio Room / Podcast Topic" else "Live Stream Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                onClick = { isAudioRoom = !isAudioRoom },
                                shape = RoundedCornerShape(50),
                                color = if (isAudioRoom) BrandGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, if (isAudioRoom) BrandGold else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(if (isAudioRoom) "Audio Room ON" else "Audio Room", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (isAudioRoom) BrandGold else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            Surface(
                                onClick = { coHostHandle = if (coHostHandle.isBlank()) "kai.visuals" else "" },
                                shape = RoundedCornerShape(50),
                                color = if (coHostHandle.isNotBlank()) BrandEmerald.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, if (coHostHandle.isNotBlank()) BrandEmerald else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(if (coHostHandle.isNotBlank()) "Co-Host: @kai" else "+ Invite Co-Host", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (coHostHandle.isNotBlank()) BrandEmerald else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                hypeMultiplier = 1.0f
                                isOnAir = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrystalLossCoral),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_live_now_button")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAudioRoom) "Start Audio Podcast Room" else "Start Live Broadcast", fontWeight = FontWeight.Black)
                        }
                    }
                }

                // Schedule a Live card
                item {
                    LiquidGlassCard(
                        variant = GlassVariant.SETTINGS,
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Event, contentDescription = null, tint = SparkAmber)
                            Text("Schedule a Live Event", fontWeight = FontWeight.Black, fontSize = 16.sp)
                        }
                        Text(
                            text = "Announce your Live early and promote it on Pulse to trigger a massive crowd multiplier when you go live!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                        )
                        OutlinedTextField(
                            value = schedTitle,
                            onValueChange = { schedTitle = it.take(60) },
                            label = { Text("Event Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(6 to "In 6h", 24 to "Tomorrow", 48 to "In 2 Days").forEach { (hrs, lbl) ->
                                val selected = schedOffsetHours == hrs
                                Surface(
                                    onClick = { schedOffsetHours = hrs },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) SparkAmber.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, if (selected) SparkAmber else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (selected) SparkAmber else MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val targetMs = System.currentTimeMillis() + schedOffsetHours * 3_600_000L
                                val fmt = SimpleDateFormat("MMM d • h:mm a", Locale.US).format(Date(targetMs))
                                val item = ScheduledLiveItem(
                                    id = "live_${UUID.randomUUID().toString().take(8)}",
                                    title = schedTitle.ifBlank { "Scheduled Live" },
                                    scheduledEpochMs = targetMs,
                                    dateLabel = fmt,
                                    promotedOnFeed = false,
                                    hypeMultiplier = 1.25f
                                )
                                onScheduleLive(item)
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("schedule_live_button")
                        ) {
                            Text("Save Scheduled Live", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Scheduled Lives list
                if (scheduledLives.isNotEmpty()) {
                    item {
                        Text("Your Scheduled Lives", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    items(scheduledLives, key = { it.id }) { item ->
                        LiquidGlassCard(
                            variant = GlassVariant.SETTINGS,
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                                        Text(item.dateLabel, style = MaterialTheme.typography.labelSmall, color = SparkAmber)
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = BrandEmerald.copy(alpha = 0.16f)) {
                                        Text(
                                            text = "${item.hypeMultiplier}x Crowd",
                                            color = BrandEmerald,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onPromoteScheduledLive(item) },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = BrandGold, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (item.promotedOnFeed) "Promoted" else "Promote Feed", fontSize = 11.5.sp)
                                    }
                                    Button(
                                        onClick = {
                                            liveTitle = item.title
                                            activeScheduledId = item.id
                                            hypeMultiplier = item.hypeMultiplier
                                            isOnAir = true
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CrystalLossCoral),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Go Live", fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
