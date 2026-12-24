package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.data.AlgorithmMood
import com.example.data.CreatorLifeState
import com.example.data.CreatorLifeStore
import com.example.data.DraftPostItem
import com.example.data.RivalryEvent
import com.example.data.ScheduledPostItem
import com.example.engine.CreatorLifeEngine
import com.example.model.CreatorPost
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.CrystalLossCoral
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.SparkAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun CreatorHubViralTab(
    lifeState: CreatorLifeState,
    lifeStore: CreatorLifeStore,
    posts: List<CreatorPost>,
    coins: Long,
    onCoinsDelta: (Long, String, String) -> Unit,
    onFollowersDelta: (Long, String) -> Unit,
    onPublishMoment: (caption: String, mediaType: String, mediaKey: String, isViralBoost: Boolean) -> Unit,
    onMessage: (String) -> Unit
) {
    var draftCaption by remember { mutableStateOf("") }
    var draftTitle by remember { mutableStateOf("") }
    var altCaption by remember { mutableStateOf("") }
    var scheduleHours by remember { mutableIntStateOf(2) }
    var filterToken by remember { mutableStateOf("") }

    val grade = remember(draftCaption, lifeState.energy, lifeState.gear, lifeState.algorithmMood, lifeState.trends, lifeState.staff) {
        CreatorLifeEngine.gradePostCaption(draftCaption, "PHOTO", lifeState.energy, lifeState.gear, lifeState.algorithmMood, lifeState.trends, lifeState.staff)
    }
    val altGrade = remember(altCaption, lifeState.energy, lifeState.gear, lifeState.algorithmMood, lifeState.trends, lifeState.staff) {
        if (altCaption.isBlank()) null
        else CreatorLifeEngine.gradePostCaption(altCaption, "PHOTO", lifeState.energy, lifeState.gear, lifeState.algorithmMood, lifeState.trends, lifeState.staff)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 9. Algorithm Mood Meter
        item {
            HubGlassCard(variant = GlassVariant.PREMIUM) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Algorithm Mood: ${lifeState.algorithmMood.displayName}", fontWeight = FontWeight.Black, fontSize = 15.sp, color = SparkAmber)
                        Text(lifeState.algorithmMood.tip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = {
                            val all = AlgorithmMood.entries
                            val next = all[(all.indexOf(lifeState.algorithmMood) + 1) % all.size]
                            lifeStore.update { it.copy(algorithmMood = next, moodLastRotatedEpochMs = System.currentTimeMillis()) }
                            onMessage("Algorithm radar refreshed: ${next.displayName}")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Refresh", fontSize = 11.5.sp) }
                }
            }
        }

        // 7. Rivalry & Beef Event System
        item {
            HubSectionHeader("Rivalry & Drama", "Handle creator feuds to protect Aura or farm headlines.")
            val rv = lifeState.activeRivalry
            if (rv != null && !rv.resolved) {
                HubGlassCard(variant = GlassVariant.PREMIUM) {
                    Text("${rv.rivalName} (@${rv.rivalHandle}) called you out!", fontWeight = FontWeight.Black, color = CrystalLossCoral)
                    Text("\"${rv.accusation}\"", style = MaterialTheme.typography.bodySmall)
                    val prCut = CreatorLifeEngine.prShieldReduction(lifeState.staff)
                    if (prCut > 0.0) {
                        Text("PR Shield active: -${(prCut * 100).toInt()}% backlash risk", fontSize = 11.sp, color = BrandEmerald, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                lifeStore.update { s ->
                                    val next = s.copy(auraScore = (s.auraScore + 6).coerceIn(0, 100), activeRivalry = null)
                                    lifeStore.grantXp(lifeStore.addLedgerAndLog(next, "Drama", "Calm reply defused @${rv.rivalHandle}", 0L, "Defused Rivalry", "Aura +6"), 35)
                                }
                                onFollowersDelta(45L, "Calm Reply Respect")
                                onMessage("Classy reply! +6 Aura, +45 Connections.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Calm Reply", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = {
                                val lossPenalty = if (prCut > 0.0) 15L else 40L
                                lifeStore.update { s ->
                                    val next = s.copy(auraScore = (s.auraScore - 4).coerceIn(0, 100), activeRivalry = null)
                                    lifeStore.grantXp(lifeStore.addLedgerAndLog(next, "Drama", "Clapped back at @${rv.rivalHandle}", 0L, "Viral Clap Back", "Huge buzz, minor Aura dip"), 45)
                                }
                                onFollowersDelta(120L - lossPenalty, "Rivalry Buzz")
                                onMessage("Drama went viral! Big reach spike, -4 Aura.")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrystalLossCoral),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Clap Back", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                lifeStore.update { s -> s.copy(auraScore = (s.auraScore + 3).coerceIn(0, 100), activeRivalry = null) }
                                onMessage("Apology posted. Aura +3.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Apologize", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = {
                                lifeStore.update { s -> s.copy(activeRivalry = null) }
                                onMessage("Ignored the drama and stayed focused.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Ignore", fontSize = 11.sp) }
                    }
                }
            } else {
                HubGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Timeline is quiet right now.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = {
                                val rival = listOf(
                                    RivalryEvent("rv_${UUID.randomUUID().toString().take(6)}", "hype.rex", "Rex Vance", "Copied my exact editing style without credit!", 2),
                                    RivalryEvent("rv_${UUID.randomUUID().toString().take(6)}", "zara.drama", "Zara Cole", "Your latest drop is massively overpriced.", 1)
                                ).random()
                                lifeStore.update { it.copy(activeRivalry = rival) }
                                onMessage("New rivalry started with @${rival.rivalHandle}!")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Check Buzz", fontSize = 12.sp) }
                    }
                }
            }
        }

        // 1. Live Trending Challenges Board
        item { HubSectionHeader("Trending Challenges", "Complete hot tags for bonus coins & XP.") }
        items(lifeState.challenges, key = { it.id }) { ch ->
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ch.title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text("${ch.hashtag} • +${ch.rewardCoins}c • +${ch.bonusXp} XP", style = MaterialTheme.typography.labelSmall, color = SparkAmber)
                    }
                    Button(
                        onClick = {
                            onPublishMoment("Jumping on the ${ch.title} challenge! ${ch.hashtag} #famegram", "REEL", "avatar_scene_03", true)
                            onCoinsDelta(ch.rewardCoins, "Challenge", ch.title)
                            lifeStore.update { s ->
                                val next = s.copy(challenges = s.challenges.map { if (it.id == ch.id) it.copy(completed = true) else it })
                                lifeStore.grantXp(next, ch.bonusXp)
                            }
                            onMessage("Challenge posted! +${ch.rewardCoins} coins & +${ch.bonusXp} XP.")
                        },
                        enabled = !ch.completed,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) { Text(if (ch.completed) "Done" else "Join", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        // 2. Hashtag Trend Surge Radar
        item {
            HubSectionHeader("Trend Surge Radar", "Tap any tag to copy it into your Hook Grader.")
            HubGlassCard {
                lifeState.trends.forEach { t ->
                    val tint = if (t.momentumPct >= 0) BrandEmerald else CrystalLossCoral
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(if (t.momentumPct >= 0) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                            Column {
                                Text(t.tag, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(t.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (t.momentumPct >= 0) "+${t.momentumPct}%" else "${t.momentumPct}%", fontWeight = FontWeight.Black, color = tint, fontSize = 12.5.sp)
                            OutlinedButton(
                                onClick = { draftCaption = (draftCaption + " " + t.tag).trim() },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.height(48.dp)
                            ) { Text("Use", fontSize = 11.sp) }
                        }
                    }
                }
            }
        }

        // 3, 4, 5, 10: Hook Grader + A/B Caption Tester + Drafts + Scheduled Queue
        item {
            HubSectionHeader("Hook Grader, A/B Test & Queue", "Score hooks, save drafts, or schedule peak drops.")
            HubGlassCard {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it.take(40) },
                    label = { Text("Draft Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draftCaption,
                    onValueChange = { draftCaption = it.take(280) },
                    label = { Text("Caption A (Main Hook)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("hook_grader_input")
                )
                Surface(shape = RoundedCornerShape(12.dp), color = SparkAmber.copy(alpha = 0.14f)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Hook Score A: ${grade.score}/100 (${grade.label})", fontWeight = FontWeight.Black, color = SparkAmber, fontSize = 13.sp)
                        grade.tips.forEach { tip ->
                            Text("• $tip", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    value = altCaption,
                    onValueChange = { altCaption = it.take(280) },
                    label = { Text("Caption B (Optional A/B Test)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (altGrade != null) {
                    val winner = if (grade.score >= altGrade.score) "Caption A wins (+${grade.score - altGrade.score})" else "Caption B wins (+${altGrade.score - grade.score})"
                    Text("A/B Test Result: B = ${altGrade.score}/100 • $winner", fontWeight = FontWeight.Bold, color = BrandEmerald, fontSize = 12.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(1 to "1h", 2 to "2h", 6 to "6h").forEach { (h, lbl) ->
                        val sel = scheduleHours == h
                        Surface(
                            onClick = { scheduleHours = h },
                            shape = RoundedCornerShape(50),
                            color = if (sel) PrismCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Box(contentAlignment = Alignment.Center) { Text("Queue +$lbl", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) PrismCyan else MaterialTheme.colorScheme.onSurface) } }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            if (draftCaption.isBlank()) {
                                onMessage("Write a caption first.")
                                return@OutlinedButton
                            }
                            val draft = DraftPostItem("dr_${UUID.randomUUID().toString().take(6)}", draftTitle.ifBlank { "Untitled Draft" }, draftCaption, "PHOTO", "avatar_studio_01", System.currentTimeMillis())
                            lifeStore.update { it.copy(drafts = (listOf(draft) + it.drafts).take(20)) }
                            draftTitle = ""; draftCaption = ""
                            onMessage("Draft saved locally!")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Save Draft", fontSize = 11.5.sp) }
                    Button(
                        onClick = {
                            val chosen = if (altGrade != null && altGrade.score > grade.score) altCaption else draftCaption
                            if (chosen.isBlank()) {
                                onMessage("Write a caption first.")
                                return@Button
                            }
                            val schedMs = System.currentTimeMillis() + scheduleHours * 3_600_000L
                            val lbl = SimpleDateFormat("MMM d • h:mm a", Locale.US).format(Date(schedMs))
                            val schedBonus = if (lifeState.staff.any { it.role == com.example.data.StaffRole.SOCIAL_SCHEDULER }) 35 else 20
                            val item = ScheduledPostItem("sp_${UUID.randomUUID().toString().take(6)}", chosen, "PHOTO", "avatar_studio_01", schedMs, lbl, schedBonus)
                            lifeStore.update { s ->
                                s.copy(
                                    scheduledPosts = (listOf(item) + s.scheduledPosts).take(15),
                                    abTestWins = s.abTestWins + if (altGrade != null) 1 else 0
                                )
                            }
                            draftCaption = ""; altCaption = ""
                            onMessage("Queued for $lbl (+$schedBonus% peak bonus)!")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Schedule", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        // Scheduled Post Queue list
        if (lifeState.scheduledPosts.any { !it.published }) {
            item { HubSectionHeader("Scheduled Queue") }
            items(lifeState.scheduledPosts.filter { !it.published }, key = { it.id }) { sp ->
                HubGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sp.caption, maxLines = 1, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${sp.dateLabel} • +${sp.peakBonusPct}% peak reach", style = MaterialTheme.typography.labelSmall, color = PrismCyan)
                        }
                        Button(
                            onClick = {
                                onPublishMoment(sp.caption, sp.mediaType, sp.mediaKey, true)
                                lifeStore.update { s -> s.copy(scheduledPosts = s.scheduledPosts.map { if (it.id == sp.id) it.copy(published = true) else it }) }
                                onMessage("Scheduled Moment published early!")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Post Now", fontSize = 11.sp) }
                    }
                }
            }
        }

        // Saved Drafts list
        if (lifeState.drafts.isNotEmpty()) {
            item { HubSectionHeader("Saved Drafts (${lifeState.drafts.size})") }
            items(lifeState.drafts, key = { it.id }) { dr ->
                HubGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dr.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(dr.caption, maxLines = 1, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            draftTitle = dr.title; draftCaption = dr.caption
                            onMessage("Loaded draft into editor above.")
                        }) { Icon(Icons.Rounded.AutoAwesome, contentDescription = "Load draft", tint = PrismCyan) }
                        IconButton(onClick = {
                            lifeStore.update { s -> s.copy(drafts = s.drafts.filterNot { it.id == dr.id }) }
                        }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete draft", tint = CrystalLossCoral) }
                    }
                }
            }
        }

        // 8. Viral Remix & Duet Chain
        item {
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Viral Remix & Duet Chain", fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Text("Remixed ${lifeState.remixCount} times • Piggyback trending Motion reach.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            val fatigue = lifeState.remixCount >= 4
                            onPublishMoment("My remix take on the viral #FameGlow Motion! What do you think?", "REEL", "avatar_scene_09", !fatigue)
                            lifeStore.update { s -> lifeStore.grantXp(s.copy(remixCount = s.remixCount + 1), if (fatigue) 10 else 30) }
                            onMessage(if (fatigue) "Remix posted (mild originality fatigue)." else "Viral remix live! Riding trend wave.")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Remix", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        // 6. Creator Collaboration Invites
        item { HubSectionHeader("Collab Invites", "Co-author Moments for shared audience spillover.") }
        items(lifeState.collabs, key = { it.id }) { col ->
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${col.creatorName} (@${col.handle})", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text("${col.niche} • ${formatCompactCount(col.followerCount)} fans • Est +${formatCompactCount(col.estGainConnections)}", style = MaterialTheme.typography.labelSmall, color = PrismCyan)
                    }
                    if (col.status == "OPEN") {
                        Button(
                            onClick = {
                                if (coins < col.feeCoins) {
                                    onMessage("Need ${col.feeCoins} coins to co-produce this collab.")
                                    return@Button
                                }
                                onCoinsDelta(-col.feeCoins, "Collab", "Collab with @${col.handle}")
                                onFollowersDelta(col.estGainConnections, "Collab w/ @${col.handle}")
                                onPublishMoment("Epic collab drop with @${col.handle}! #collab #famegram", "REEL", "avatar_studio_02", true)
                                lifeStore.update { s ->
                                    val next = s.copy(collabs = s.collabs.map { if (it.id == col.id) it.copy(status = "ACCEPTED") else it })
                                    lifeStore.grantXp(next, 60)
                                }
                                onMessage("Collab live! +${formatCompactCount(col.estGainConnections)} Connections.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("${col.feeCoins}c", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    } else {
                        Text("Done", color = BrandEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // 11. Pin Best Moments & Comment Moderation
        item {
            HubSectionHeader("Pin Moments & Echo Filter", "Pin up to 3 top Moments & block troll keywords.")
            HubGlassCard {
                Text("Pinned: ${lifeState.pinnedPostIds.size}/3", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = BrandGold)
                if (posts.isEmpty()) {
                    Text("Publish Moments first to pin your favorites.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    posts.take(4).forEach { post ->
                        val pinned = post.id in lifeState.pinnedPostIds
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(post.caption.ifBlank { "Moment" }.take(28), maxLines = 1, modifier = Modifier.weight(1f), fontSize = 12.5.sp)
                            OutlinedButton(
                                onClick = {
                                    lifeStore.update { s ->
                                        val next = if (pinned) s.pinnedPostIds - post.id
                                        else (s.pinnedPostIds + post.id).distinct().take(CreatorLifeEngine.MAX_PINNED_POSTS)
                                        s.copy(pinnedPostIds = next)
                                    }
                                    onMessage(if (pinned) "Unpinned." else "Pinned to Persona!")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (pinned) BrandGold else MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.width(4.dp))
                                Text(if (pinned) "Pinned" else "Pin", fontSize = 11.sp)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = filterToken,
                        onValueChange = { filterToken = it.take(24) },
                        label = { Text("Block echo word") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val tok = filterToken.trim().lowercase()
                            if (tok.isNotBlank()) {
                                lifeStore.update { s -> s.copy(hiddenCommentTokens = (s.hiddenCommentTokens + tok).distinct().take(20)) }
                                filterToken = ""
                                onMessage("Filtering \"$tok\" from Echoes.")
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Hide", fontSize = 12.sp) }
                }
                if (lifeState.hiddenCommentTokens.isNotEmpty()) {
                    Text("Filtered: ${lifeState.hiddenCommentTokens.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
