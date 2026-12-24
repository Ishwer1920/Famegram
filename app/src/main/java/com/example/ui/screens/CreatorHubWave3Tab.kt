package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.NumberDisplayFormatter
import com.example.core.NumberDisplayMode
import com.example.core.formatCompactCount
import com.example.data.AffiliateLinkItem
import com.example.data.AutoReplyRule
import com.example.data.CreatorExpansionWave3Engine
import com.example.data.CreatorExpansionWave3Store
import com.example.data.FanTierPerk
import com.example.data.HashtagPerfItem
import com.example.data.RemixQueueItem
import com.example.data.Wave3State
import com.example.model.PlayerProfile
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.CrystalLossCoral
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.SparkAmber
import java.util.UUID

@Composable
fun CreatorHubWave3Tab(
    profile: PlayerProfile,
    state: Wave3State,
    store: CreatorExpansionWave3Store,
    coins: Long,
    followerCount: Long,
    streakDays: Int,
    businessLifetimeRev: Long,
    onSetNumberDisplayMode: (String) -> Unit,
    onCoinsDelta: (Long, String, String) -> Unit,
    onFollowersDelta: (Long, String) -> Unit,
    onMessage: (String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 Growth (8), 1 Studio (8), 2 Biz+ (8)
    val subTabs = listOf("Growth (8)", "Studio (8)", "Biz+ (8)")

    var hashtagInput by remember { mutableStateOf("") }
    var ruleKeyword by remember { mutableStateOf("") }
    var ruleReply by remember { mutableStateOf("") }
    var remixInput by remember { mutableStateOf("") }
    var affLabel by remember { mutableStateOf("") }
    var affCode by remember { mutableStateOf("") }
    var perkTier by remember { mutableStateOf("") }
    var perkDesc by remember { mutableStateOf("") }
    var pressInput by remember { mutableStateOf(state.pressHeadline) }

    val displayMode = NumberDisplayFormatter.currentMode
    val milestone = remember(followerCount) { CreatorExpansionWave3Engine.computeMilestone(followerCount) }
    val splitResult = remember(businessLifetimeRev, coins, state.splitManagerPct, state.splitEditorPct, state.splitTaxPct) {
        CreatorExpansionWave3Engine.calculateRevenueSplit(
            totalRevenue = (businessLifetimeRev + coins).coerceAtLeast(1000L),
            managerPct = state.splitManagerPct,
            editorPct = state.splitEditorPct,
            taxPct = state.splitTaxPct
        )
    }
    val projectedMonthly = remember(state.simPostsPerDay, state.simReachPerPost, state.accountHealth, state.crossPostSyncEnabled) {
        CreatorExpansionWave3Engine.simulateMonthlyConnections(
            postsPerDay = state.simPostsPerDay,
            avgReach = state.simReachPerPost,
            healthScore = state.accountHealth,
            crossPost = state.crossPostSyncEnabled
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            subTabs.forEachIndexed { idx, label ->
                val sel = subTab == idx
                Surface(
                    onClick = { subTab = idx },
                    shape = RoundedCornerShape(50),
                    color = if (sel) PrismCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, if (sel) PrismCyan else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.height(48.dp).testTag("wave3_subtab_$idx")
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (sel) PrismCyan else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (subTab) {
                0 -> {
                    item {
                        HubGlassCard(variant = GlassVariant.PREMIUM) {
                            Text("1. Analog / Digital Number Format", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text("Switch instantly between exact digits (1,000,000) and compact (1M).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumberDisplayMode.entries.forEach { m ->
                                    val sel = m == displayMode
                                    Surface(
                                        onClick = {
                                            onSetNumberDisplayMode(m.id)
                                            onMessage("${m.displayName} mode active (${m.sampleMillion})")
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (sel) BrandGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) BrandGold else MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("wave3_num_mode_${m.id.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("${m.displayName} (${m.sampleMillion})", fontSize = 12.sp, fontWeight = FontWeight.Black, color = if (sel) BrandGold else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("2. Audience Mood & Loyalty", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                                Text("${state.audienceMood}%", fontWeight = FontWeight.Black, color = BrandEmerald)
                            }
                            LinearProgressIndicator(
                                progress = { state.audienceMood / 100f },
                                color = BrandEmerald,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                            )
                            Button(
                                onClick = {
                                    if (coins < 20L) {
                                        onMessage("Need 20 coins to host a Fan Appreciation Flash.")
                                    } else {
                                        onCoinsDelta(-20L, "Lab+", "Fan Appreciation Flash")
                                        store.update { it.copy(audienceMood = (it.audienceMood + 9).coerceAtMost(100)) }
                                        onFollowersDelta(18L, "Loyal Fans")
                                        onMessage("Audience mood boosted! +18 Connections.")
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Boost Loyalty (-20 coins)", fontWeight = FontWeight.Bold) }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("3. Next Milestone Countdown • ${milestone.currentLabel}", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${formatCompactCount(followerCount)} / ${formatCompactCount(milestone.targetCount)} (${formatCompactCount(milestone.remaining)} left)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { milestone.progressFraction },
                                color = BrandGold,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                            )
                        }
                    }
                    item {
                        val mult = CreatorExpansionWave3Engine.viralStreakMultiplier(state.viralStreakCharges, streakDays)
                        HubGlassCard {
                            Text("4. Viral Streak Multiplier • ${String.format("%.2f", mult)}x", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text("Charges: ${state.viralStreakCharges}/5 • Streak: $streakDays days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(
                                onClick = {
                                    if (state.viralStreakCharges >= 5) {
                                        onMessage("Viral streak already at max charge!")
                                    } else if (coins < 35L) {
                                        onMessage("Need 35 coins to charge streak.")
                                    } else {
                                        onCoinsDelta(-35L, "Lab+", "Viral Streak Charge")
                                        store.update { it.copy(viralStreakCharges = (it.viralStreakCharges + 1).coerceAtMost(5)) }
                                        onMessage("Streak multiplier charged!")
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Charge Streak (-35 coins)", fontWeight = FontWeight.Bold) }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("5. Hashtag Performance Matrix", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = hashtagInput,
                                    onValueChange = { hashtagInput = it.take(20) },
                                    label = { Text("Add #tag") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val clean = hashtagInput.trim().let { if (it.startsWith("#")) it else "#$it" }.lowercase()
                                        if (clean.length > 1) {
                                            store.update { s ->
                                                s.copy(hashtags = (listOf(HashtagPerfItem(clean, 68 + (clean.length * 3) % 25, 1)) + s.hashtags.filterNot { it.tag == clean }).take(8))
                                            }
                                            hashtagInput = ""
                                            onMessage("Tracked $clean in matrix.")
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.height(48.dp)
                                ) { Text("Track") }
                            }
                            state.hashtags.forEach { h ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${h.tag} (${h.uses} uses)", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Score ${h.score}/100", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SparkAmber)
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("6. Account Health & Shadowban Recovery", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text("Health: ${state.accountHealth}/100 • Risk: ${state.shadowbanRisk}%", style = MaterialTheme.typography.bodySmall, color = if (state.accountHealth >= 75) BrandEmerald else CrystalLossCoral)
                            OutlinedButton(
                                onClick = {
                                    val (nh, nr) = CreatorExpansionWave3Engine.applyHealthCleanse(state.accountHealth, state.shadowbanRisk)
                                    store.update { it.copy(accountHealth = nh, shadowbanRisk = nr) }
                                    onMessage("Account health review complete: $nh/100.")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Run Health Cleanse & Appeal", fontWeight = FontWeight.Bold) }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("7. Quick Growth Simulator", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text("Posts/day: ${state.simPostsPerDay} • Projected 30d: +${formatCompactCount(projectedMonthly)} Connections", style = MaterialTheme.typography.bodySmall, color = PrismCyan, fontWeight = FontWeight.Bold)
                            Slider(
                                value = state.simPostsPerDay.toFloat(),
                                onValueChange = { v -> store.update { it.copy(simPostsPerDay = v.toInt().coerceIn(1, 10)) } },
                                valueRange = 1f..10f,
                                steps = 8
                            )
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("8. Audio Trend Radar", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            CreatorExpansionWave3Engine.AUDIO_TRENDS.forEach { (track, lift) ->
                                val active = track == state.selectedAudioTrend
                                Surface(
                                    onClick = {
                                        store.update { it.copy(selectedAudioTrend = track) }
                                        onMessage("Selected trending audio: $track ($lift)")
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) PrismCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, if (active) PrismCyan else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(track, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(lift, fontSize = 11.sp, color = BrandEmerald, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        HubGlassCard {
                            Text("9. Auto-Reply Bot Rules", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            OutlinedTextField(value = ruleKeyword, onValueChange = { ruleKeyword = it.take(16) }, label = { Text("Trigger keyword") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = ruleReply, onValueChange = { ruleReply = it.take(80) }, label = { Text("Auto-reply message") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    if (ruleKeyword.isNotBlank() && ruleReply.isNotBlank()) {
                                        store.update { s ->
                                            s.copy(autoReplies = (listOf(AutoReplyRule("ar_${UUID.randomUUID().toString().take(6)}", ruleKeyword.trim(), ruleReply.trim(), true)) + s.autoReplies).take(10))
                                        }
                                        ruleKeyword = ""; ruleReply = ""
                                        onMessage("Auto-reply rule saved.")
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Add Rule", fontWeight = FontWeight.Bold) }
                            state.autoReplies.forEach { r ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text("\"${r.keyword}\" → ${r.replyText}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 2)
                                    }
                                    Switch(checked = r.enabled, onCheckedChange = { en ->
                                        store.update { s -> s.copy(autoReplies = s.autoReplies.map { if (it.id == r.id) it.copy(enabled = en) else it }) }
                                    })
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("10. Collab Matchmaker (${state.collabBoostCount} collabs)", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            CreatorExpansionWave3Engine.COLLAB_PARTNERS.forEach { (name, role, gain) ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text(name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text("$role • +${formatCompactCount(gain)} Connections", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            store.update { it.copy(collabBoostCount = it.collabBoostCount + 1) }
                                            onFollowersDelta(gain, "Collab w/ $name")
                                            onMessage("Collab booked with $name! +$gain Connections.")
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.height(48.dp)
                                    ) { Text("Pitch", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("11. Bio Generator Templates", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Minimal", "Luxury", "Tech", "Funny").forEach { vibe ->
                                    val sel = state.selectedBioVibe == vibe
                                    Surface(
                                        onClick = {
                                            val bio = CreatorExpansionWave3Engine.generateBio(vibe, profile.displayName)
                                            store.update { it.copy(selectedBioVibe = vibe, generatedBio = bio) }
                                            onMessage("$vibe bio generated!")
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = if (sel) BrandGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                            Text(vibe, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) BrandGold else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                            Text(state.generatedBio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("12. Flash Poll Templates", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            CreatorExpansionWave3Engine.POLL_TEMPLATES.forEach { tpl ->
                                val active = tpl == state.lastPollTemplate
                                Surface(
                                    onClick = {
                                        store.update { it.copy(lastPollTemplate = tpl) }
                                        onMessage("Queued poll: $tpl")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) BrandEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                                        Text(tpl, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("13. Content Remix Queue", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = remixInput, onValueChange = { remixInput = it.take(40) }, label = { Text("Remix idea") }, singleLine = true, modifier = Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        if (remixInput.isNotBlank()) {
                                            store.update { s ->
                                                s.copy(remixQueue = (listOf(RemixQueueItem("rm_${UUID.randomUUID().toString().take(6)}", remixInput.trim(), "Motion", false)) + s.remixQueue).take(12))
                                            }
                                            remixInput = ""
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.height(48.dp)
                                ) { Text("Add") }
                            }
                            state.remixQueue.forEach { item ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(item.title, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                    OutlinedButton(
                                        onClick = {
                                            store.update { s -> s.copy(remixQueue = s.remixQueue.map { if (it.id == item.id) it.copy(done = !it.done) else it }) }
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.height(48.dp)
                                    ) { Text(if (item.done) "Done" else "Mark", fontSize = 11.5.sp) }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("14. Timezone Posting Scheduler", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            val window = CreatorExpansionWave3Engine.TIMEZONE_WINDOWS[state.selectedTimezone] ?: "7:00 PM – 10:00 PM"
                            Text("Best window: $window", style = MaterialTheme.typography.bodySmall, color = PrismCyan, fontWeight = FontWeight.Bold)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CreatorExpansionWave3Engine.TIMEZONE_WINDOWS.keys.forEach { tz ->
                                    val sel = state.selectedTimezone == tz
                                    Surface(
                                        onClick = { store.update { it.copy(selectedTimezone = tz) } },
                                        shape = RoundedCornerShape(50),
                                        color = if (sel) PrismCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                            Text(tz, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) PrismCyan else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text("15. Cross-Post Sync", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Auto-link Moments & Motion (+22% projected reach)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = state.crossPostSyncEnabled, onCheckedChange = { v -> store.update { it.copy(crossPostSyncEnabled = v) } })
                            }
                        }
                    }
                    item {
                        val hit = followerCount >= state.weeklyGoalTarget
                        HubGlassCard {
                            Text("16. Weekly Goal Check-In", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text("Goal: ${formatCompactCount(state.weeklyGoalTarget)} Connections • Now: ${formatCompactCount(followerCount)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(
                                enabled = hit && !state.weeklyGoalClaimed,
                                onClick = {
                                    store.update { it.copy(weeklyGoalClaimed = true, weeklyGoalTarget = it.weeklyGoalTarget * 2L) }
                                    onCoinsDelta(150L, "Lab+", "Weekly Goal Reward")
                                    onMessage("Goal crushed! +150 coins claimed.")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(if (state.weeklyGoalClaimed) "Next Goal Unlocked" else if (hit) "Claim +150 coins" else "Keep Growing", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                else -> {
                    item {
                        val pitchScore = ((state.audienceMood + state.accountHealth) / 2).coerceIn(10, 100)
                        HubGlassCard(variant = GlassVariant.PREMIUM) {
                            Text("17. Brand Pitch Deck Card", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text("Readiness: $pitchScore/100 • Reach: ${formatCompactCount(followerCount)} • Mood: ${state.audienceMood}%", style = MaterialTheme.typography.bodySmall, color = BrandGold, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { onMessage("Pitch deck ready for @${profile.username} ($pitchScore/100 score)!") },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Generate Pitch Summary", fontWeight = FontWeight.Bold) }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("18. Drop Countdown Timer", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text("${state.dropTitle} • ${state.dropDaysLeft}d left • Hype ${state.dropHype}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LinearProgressIndicator(
                                progress = { state.dropHype / 100f },
                                color = SparkAmber,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                            )
                            Button(
                                onClick = {
                                    store.update { it.copy(dropHype = (it.dropHype + 12).coerceAtMost(100), dropDaysLeft = (it.dropDaysLeft - 1).coerceAtLeast(0)) }
                                    onMessage("Drop teaser posted! Hype climbed +12%.")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Tease Drop (+12% Hype)", fontWeight = FontWeight.Bold) }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("19. Fan Tier Perks Manager", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            OutlinedTextField(value = perkTier, onValueChange = { perkTier = it.take(18) }, label = { Text("Tier name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = perkDesc, onValueChange = { perkDesc = it.take(50) }, label = { Text("Perk benefit") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedButton(
                                onClick = {
                                    if (perkTier.isNotBlank() && perkDesc.isNotBlank()) {
                                        store.update { s -> s.copy(fanPerks = (listOf(FanTierPerk("fp_${UUID.randomUUID().toString().take(6)}", perkTier.trim(), perkDesc.trim(), true)) + s.fanPerks).take(8)) }
                                        perkTier = ""; perkDesc = ""
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Add Fan Perk", fontWeight = FontWeight.Bold) }
                            state.fanPerks.forEach { p ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.tierName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                        Text(p.perkText, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = p.active, onCheckedChange = { a ->
                                        store.update { s -> s.copy(fanPerks = s.fanPerks.map { if (it.id == p.id) it.copy(active = a) else it }) }
                                    })
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("20. Affiliate Link Manager", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = affLabel, onValueChange = { affLabel = it.take(20) }, label = { Text("Product") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = affCode, onValueChange = { affCode = it.uppercase().take(10) }, label = { Text("Code") }, singleLine = true, modifier = Modifier.weight(0.7f))
                            }
                            Button(
                                onClick = {
                                    if (affLabel.isNotBlank() && affCode.isNotBlank()) {
                                        store.update { s -> s.copy(affiliateLinks = (listOf(AffiliateLinkItem("af_${UUID.randomUUID().toString().take(6)}", affLabel.trim(), affCode.trim(), 0L, 0L)) + s.affiliateLinks).take(8)) }
                                        affLabel = ""; affCode = ""
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Create Affiliate Link", fontWeight = FontWeight.Bold) }
                            state.affiliateLinks.forEach { l ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${l.label} (${l.code})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${formatCompactCount(l.clicks)} clicks • ${formatCompactCount(l.earnedCoins)} coins", fontSize = 11.sp, color = BrandEmerald)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val bonus = 15L + (followerCount / 10_000L).coerceAtMost(80L)
                                            store.update { s ->
                                                s.copy(affiliateLinks = s.affiliateLinks.map { if (it.id == l.id) it.copy(clicks = it.clicks + 12L, earnedCoins = it.earnedCoins + bonus) else it })
                                            }
                                            onCoinsDelta(bonus, "Affiliate", l.code)
                                            onMessage("Affiliate click payout +$bonus coins!")
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.height(48.dp)
                                    ) { Text("Collect", fontSize = 11.5.sp) }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("21. Press Release Builder", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            OutlinedTextField(value = pressInput, onValueChange = { pressInput = it.take(70) }, label = { Text("Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            val pr = CreatorExpansionWave3Engine.buildPressRelease(profile.displayName, profile.username, formatCompactCount(followerCount), pressInput)
                            Text(pr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(
                                onClick = {
                                    store.update { it.copy(pressHeadline = pressInput) }
                                    onMessage("Press release saved & shared to Media Desk!")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Publish Press Note", fontWeight = FontWeight.Bold) }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("22. Revenue Split Calculator", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "You keep ${splitResult.creatorPct}% (${formatCompactCount(splitResult.creatorAmount)} coins) • Mgr ${splitResult.managerPct}% • Ed ${splitResult.editorPct}% • Tax ${splitResult.taxPct}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Manager Cut: ${state.splitManagerPct}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(value = state.splitManagerPct.toFloat(), onValueChange = { v -> store.update { it.copy(splitManagerPct = v.toInt()) } }, valueRange = 0f..35f)
                            Text("Editor Cut: ${state.splitEditorPct}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(value = state.splitEditorPct.toFloat(), onValueChange = { v -> store.update { it.copy(splitEditorPct = v.toInt()) } }, valueRange = 0f..35f)
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("23. Burnout Check-In • ${state.burnoutMoodLabel}", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Energized", "Steady", "Take Break").forEach { mood ->
                                    val sel = state.burnoutMoodLabel == mood
                                    Surface(
                                        onClick = {
                                            store.update { it.copy(burnoutMoodLabel = mood, audienceMood = (it.audienceMood + 2).coerceAtMost(100)) }
                                            onMessage("Check-in logged: $mood")
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = if (sel) BrandEmerald.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(mood, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) BrandEmerald else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard(variant = GlassVariant.PREMIUM) {
                            Text("24. Trophy Export Snapshot", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "@${profile.username} • ${formatCompactCount(followerCount)} Connections • ${formatCompactCount(coins)} coins • Health ${state.accountHealth}/100 • ${displayMode.displayName} mode",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandGold
                            )
                            Button(
                                onClick = { onMessage("Snapshot ready: @${profile.username} (${formatCompactCount(followerCount)} Connections)") },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Capture Trophy Summary", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
