package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.core.formatRelativeTime
import com.example.data.CreatorLifeState
import com.example.data.CreatorLifeStore
import com.example.data.VaultFolder
import com.example.engine.CreatorLifeEngine
import com.example.model.CreatorPost
import com.example.model.PlayerProfile
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.SparkAmber
import java.util.UUID

@Composable
fun CreatorHubToolsTab(
    profile: PlayerProfile,
    lifeState: CreatorLifeState,
    lifeStore: CreatorLifeStore,
    followerCount: Long,
    posts: List<CreatorPost>,
    isPro: Boolean,
    onCoinsDelta: (Long, String, String) -> Unit,
    onFollowersDelta: (Long, String) -> Unit,
    onOpenLiveStudio: () -> Unit,
    onOpenCreateStory: () -> Unit,
    onOpenProRedeem: () -> Unit,
    onMessage: (String) -> Unit
) {
    var newFolderName by remember { mutableStateOf("") }
    val mediaKit = remember(followerCount, lifeState.auraScore, lifeState.level, profile.category) {
        CreatorLifeEngine.buildMediaKit(followerCount, lifeState.auraScore, lifeState.level, profile.category)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 51. Creator Media Kit Generator
        item {
            HubGlassCard(variant = GlassVariant.PREMIUM) {
                Text("Creator Media Kit", fontWeight = FontWeight.Black, fontSize = 16.sp, color = BrandGold)
                Text("${profile.displayName} (@${profile.username}) • Lv ${mediaKit.level} • Aura ${mediaKit.auraScore}/100", style = MaterialTheme.typography.bodySmall)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Connections: ${formatCompactCount(mediaKit.connections)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrismCyan)
                    Text("Avg Reach: ${formatCompactCount(mediaKit.avgReachPerPost)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandEmerald)
                }
                Text("Suggested Rates — Moment: ${formatCompactCount(mediaKit.suggestedPostRateCoins)}c • Motion: ${formatCompactCount(mediaKit.suggestedReelRateCoins)}c • Live: ${formatCompactCount(mediaKit.suggestedLiveRateCoins)}c", style = MaterialTheme.typography.labelSmall, color = SparkAmber)
            }
        }

        // 47, 48, 49: Quick Launch Studio Shortcuts (Flash Polls, Co-Host Live, Audio Room Podcast)
        item {
            HubSectionHeader("Creator Studios", "Jump into Flash stickers, Co-Host Live & Audio Rooms.")
            HubGlassCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onOpenCreateStory, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Flash + Poll", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = onOpenLiveStudio, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Live / Audio", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 53 & 54: Daily/Weekly Quest Board & Creator Level 1–50
        item {
            HubSectionHeader("Daily & Weekly Quests", "Level ${lifeState.level} / 50 • Earn coins & XP.")
        }
        items(lifeState.quests, key = { it.id }) { q ->
            val ready = q.progress >= q.target
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${q.title} (${q.period})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Text("${q.progress}/${q.target} • +${q.rewardCoins}c • +${q.rewardXp} XP", style = MaterialTheme.typography.labelSmall, color = BrandGold)
                        LinearProgressIndicator(progress = { (q.progress.toFloat() / q.target.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f) }, color = SparkAmber, modifier = Modifier.fillMaxWidth().height(4.dp))
                    }
                    if (ready && !q.claimed) {
                        Button(
                            onClick = {
                                onCoinsDelta(q.rewardCoins, "Quest", q.title)
                                lifeStore.update { s ->
                                    lifeStore.grantXp(s.copy(quests = s.quests.map { if (it.id == q.id) it.copy(claimed = true) else it }), q.rewardXp)
                                }
                                onMessage("Quest claimed! +${q.rewardCoins}c & +${q.rewardXp} XP.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Claim", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                    } else if (q.claimed) {
                        Text("Done", color = BrandEmerald, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                }
            }
        }

        // 45. Creator Circles (Niche Communities)
        item { HubSectionHeader("Creator Circles", "Join niche circles for organic growth & networking.") }
        items(lifeState.circles, key = { it.id }) { c ->
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.name, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        Text("${c.niche} • ${formatCompactCount(c.members)} members", style = MaterialTheme.typography.labelSmall, color = PrismCyan)
                    }
                    OutlinedButton(
                        onClick = {
                            val joining = !c.joined
                            if (joining) onFollowersDelta(12L, "Joined ${c.name}")
                            lifeStore.update { s ->
                                s.copy(circles = s.circles.map { if (it.id == c.id) it.copy(joined = joining, members = it.members + if (joining) 1L else -1L) else it })
                            }
                            onMessage(if (joining) "Joined ${c.name}! (+12 Connections)" else "Left ${c.name}.")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) { Text(if (c.joined) "Joined" else "Join", fontSize = 11.5.sp) }
                }
            }
        }

        // 46. Community Polls
        item { HubSectionHeader("Community Polls", "Vote to earn quick coin rewards.") }
        items(lifeState.polls, key = { it.id }) { pl ->
            HubGlassCard {
                Text(pl.question, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            if (pl.votedOption.isNotBlank()) return@OutlinedButton
                            onCoinsDelta(pl.rewardCoins, "Poll", "Voted in community poll")
                            lifeStore.update { s ->
                                lifeStore.advanceQuest(
                                    s.copy(polls = s.polls.map { if (it.id == pl.id) it.copy(votesA = it.votesA + 1L, votedOption = "A") else it }),
                                    "POLL"
                                )
                            }
                            onMessage("Vote recorded! +${pl.rewardCoins}c.")
                        },
                        enabled = pl.votedOption.isBlank(),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("${pl.optionA} (${formatCompactCount(pl.votesA)})", fontSize = 11.sp, maxLines = 1) }
                    OutlinedButton(
                        onClick = {
                            if (pl.votedOption.isNotBlank()) return@OutlinedButton
                            onCoinsDelta(pl.rewardCoins, "Poll", "Voted in community poll")
                            lifeStore.update { s ->
                                lifeStore.advanceQuest(
                                    s.copy(polls = s.polls.map { if (it.id == pl.id) it.copy(votesB = it.votesB + 1L, votedOption = "B") else it }),
                                    "POLL"
                                )
                            }
                            onMessage("Vote recorded! +${pl.rewardCoins}c.")
                        },
                        enabled = pl.votedOption.isBlank(),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("${pl.optionB} (${formatCompactCount(pl.votesB)})", fontSize = 11.sp, maxLines = 1) }
                }
            }
        }

        // 50. Custom Vault Collections
        item {
            HubSectionHeader("Vault Collections", "Organize saved Moments into custom folders.")
            HubGlassCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newFolderName, onValueChange = { newFolderName = it.take(24) }, label = { Text("New folder name") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            val nm = newFolderName.trim()
                            if (nm.isBlank()) return@Button
                            lifeStore.update { s -> s.copy(vaultFolders = s.vaultFolders + VaultFolder("vf_${UUID.randomUUID().toString().take(6)}", nm)) }
                            newFolderName = ""
                            onMessage("Created Vault folder \"$nm\".")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Add", fontSize = 12.sp) }
                }
                lifeState.vaultFolders.forEach { f ->
                    val savedCount = posts.count { it.savedByPlayer }
                    Text("• ${f.name} (${f.postIds.size} linked • $savedCount saved in Vault)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // 55. VIP Pro Redeem Perks Bundle
        item {
            HubGlassCard(variant = GlassVariant.PREMIUM) {
                Text("VIP Pro Perks Bundle", fontWeight = FontWeight.Black, color = BrandGold, fontSize = 15.sp)
                Text("• 0% Stock Market Trading Fees\n• +1 Extra Creator Team Slot (5 total)\n• Gold Awards Pass (+bonus coins & fans)\n• Faster Energy Recharge on Trips\n• Exclusive Creator Sandbox Unlock", style = MaterialTheme.typography.bodySmall)
                if (!isPro) {
                    Button(onClick = onOpenProRedeem, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Redeem Pro Code", fontWeight = FontWeight.Black)
                    }
                } else {
                    Text("ACTIVE — All VIP Perks Unlocked!", color = BrandEmerald, fontWeight = FontWeight.Black, fontSize = 12.5.sp)
                }
            }
        }

        // 52. Career Timeline / Life Log
        item { HubSectionHeader("Career Timeline", "Every milestone, viral hit & major launch.") }
        if (lifeState.timeline.isEmpty()) {
            item { HubGlassCard { Text("Your story starts today. Achievements appear here automatically.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        } else {
            items(lifeState.timeline.take(15), key = { it.id }) { t ->
                HubGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.headline, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(t.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(formatRelativeTime(t.timestampEpochMs), style = MaterialTheme.typography.labelSmall, color = PrismCyan)
                    }
                }
            }
        }
    }
}
