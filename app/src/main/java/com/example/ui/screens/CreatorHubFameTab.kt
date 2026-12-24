package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.currentDayKey
import com.example.core.formatCompactCount
import com.example.data.CreatorLifeState
import com.example.data.CreatorLifeStore
import com.example.data.FanGiftItem
import com.example.data.VerificationStatus
import com.example.engine.CreatorLifeEngine
import com.example.model.PlayerProfile
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandInstagramBlue
import com.example.ui.theme.CrystalLossCoral
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.SparkAmber
import java.util.UUID
import kotlin.random.Random

@Composable
fun CreatorHubFameTab(
    profile: PlayerProfile,
    lifeState: CreatorLifeState,
    lifeStore: CreatorLifeStore,
    coins: Long,
    followerCount: Long,
    streakDays: Int,
    netWorth: Long,
    isPro: Boolean,
    onCoinsDelta: (Long, String, String) -> Unit,
    onFollowersDelta: (Long, String) -> Unit,
    onPublishMoment: (caption: String, mediaType: String, mediaKey: String, isViralBoost: Boolean) -> Unit,
    onMessage: (String) -> Unit
) {
    var boardScope by remember { mutableIntStateOf(0) } // 0=Global, 1=Regional, 2=Niche
    var replyText by remember { mutableStateOf("") }
    val today = remember { currentDayKey() }

    val leaderboard = remember(profile.username, profile.displayName, profile.countryRegion, followerCount, netWorth, boardScope) {
        val all = CreatorLifeEngine.buildLeaderboard(
            playerHandle = profile.username,
            playerName = profile.displayName,
            playerRegion = profile.countryRegion.ifBlank { "India" },
            playerFollowers = followerCount,
            playerNetWorth = netWorth
        )
        when (boardScope) {
            1 -> all.filter { it.region.equals(profile.countryRegion.ifBlank { "India" }, ignoreCase = true) || it.isPlayer }
            2 -> all.filter { it.isPlayer || it.niche == "Lifestyle" || it.niche == "Film" || it.niche == "Creator" }
            else -> all
        }.mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }
    }

    val (verifyEligible, verifyMissing) = remember(followerCount, lifeState.auraScore, lifeState.totalPostsTracked, streakDays) {
        CreatorLifeEngine.checkVerificationEligibility(followerCount, lifeState.auraScore, lifeState.totalPostsTracked, maxOf(streakDays, lifeState.dailyStreak))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 33. Creator Reputation / Aura Meter
        item {
            HubGlassCard(variant = GlassVariant.PREMIUM) {
                Text("Creator Aura: ${lifeState.auraScore} / 100", fontWeight = FontWeight.Black, fontSize = 15.sp, color = PrismCyan)
                LinearProgressIndicator(
                    progress = { (lifeState.auraScore / 100f).coerceIn(0f, 1f) },
                    color = if (lifeState.auraScore >= 65) PrismCyan else if (lifeState.auraScore >= 40) SparkAmber else CrystalLossCoral,
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                )
                Text("Higher Aura boosts brand deal payouts, shields hate waves, and unlocks Blue-Tick Verification.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // 31. Daily Check-In Streak & Spin Rewards
        item {
            HubSectionHeader("Daily Streak & Reward Spin", "Streak: ${lifeState.dailyStreak} days • Freeze tokens: ${lifeState.streakFreezeTokens}")
            HubGlassCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    val checkedIn = lifeState.lastCheckInDayKey == today
                    Button(
                        onClick = {
                            val nextStreak = lifeState.dailyStreak + 1
                            val bonus = 25L + (nextStreak * 8L).coerceAtMost(120L)
                            onCoinsDelta(bonus, "Daily", "Day $nextStreak check-in bonus")
                            lifeStore.update { s -> lifeStore.grantXp(s.copy(dailyStreak = nextStreak, lastCheckInDayKey = today), 30) }
                            onMessage("Day $nextStreak claimed! +${bonus}c & +30 XP.")
                        },
                        enabled = !checkedIn,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(if (checkedIn) "Checked In" else "Check In", fontSize = 12.sp, fontWeight = FontWeight.Bold) }

                    val spun = lifeState.lastSpinDayKey == today
                    OutlinedButton(
                        onClick = {
                            val prizes = listOf(30L, 50L, 85L, 140L, 250L)
                            val win = prizes.random()
                            onCoinsDelta(win, "Spin", "Daily reward spin")
                            lifeStore.update { s -> s.copy(lastSpinDayKey = today, auraScore = (s.auraScore + 1).coerceIn(0, 100)) }
                            onMessage("Spin won +${win}c and +1 Aura!")
                        },
                        enabled = !spun,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(if (spun) "Spun Today" else "Spin Wheel", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        // 23. Paid Fan Club / VIP Membership Tiers
        item {
            val fc = lifeState.fanClub
            val payout = CreatorLifeEngine.fanClubPeriodPayout(fc)
            HubSectionHeader("Paid Fan Club (VIP Tiers)", "Bronze ${fc.bronzePrice}c • Silver ${fc.silverPrice}c • Gold ${fc.goldPrice}c")
            HubGlassCard {
                if (!fc.enabled) {
                    Text("Launch recurring supporter memberships scaled by your Connections.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = {
                            val b = maxOf(1L, followerCount / 1_500L)
                            val sl = maxOf(0L, followerCount / 5_000L)
                            val g = maxOf(0L, followerCount / 20_000L)
                            lifeStore.update { s ->
                                s.copy(fanClub = s.fanClub.copy(enabled = true, bronzeMembers = b, silverMembers = sl, goldMembers = g, lastPayoutEpochMs = System.currentTimeMillis()))
                            }
                            onMessage("Fan Club launched! Early supporters joined.")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Launch Fan Club", fontWeight = FontWeight.Black) }
                } else {
                    Text("Members — Bronze: ${formatCompactCount(fc.bronzeMembers)} • Silver: ${formatCompactCount(fc.silverMembers)} • Gold: ${formatCompactCount(fc.goldMembers)}", style = MaterialTheme.typography.bodySmall)
                    Text("Period Payout: ${formatCompactCount(payout)}c • Lifetime: ${formatCompactCount(fc.lifetimeCoins)}c", fontWeight = FontWeight.Black, color = BrandGold, fontSize = 13.sp)
                    Button(
                        onClick = {
                            val growthB = maxOf(1L, followerCount / 4_000L)
                            val collect = maxOf(payout, fc.bronzePrice)
                            onCoinsDelta(collect, "FanClub", "Fan Club membership payout")
                            lifeStore.update { s ->
                                s.copy(
                                    fanClub = s.fanClub.copy(
                                        bronzeMembers = s.fanClub.bronzeMembers + growthB,
                                        silverMembers = s.fanClub.silverMembers + if (followerCount >= 2_000L) 1L else 0L,
                                        lifetimeCoins = s.fanClub.lifetimeCoins + collect,
                                        lastPayoutEpochMs = System.currentTimeMillis()
                                    )
                                )
                            }
                            onMessage("Collected ${formatCompactCount(collect)}c from VIP supporters!")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Collect Payout & Refresh Members", fontWeight = FontWeight.Bold) }
                }
            }
        }

        // 24. Super-Chat & Fan Gift Vault
        item {
            HubSectionHeader("Super-Chat & Gift Vault", "Recent supporter tips & virtual gifts.")
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Gifts Received: ${lifeState.fanGifts.size}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    OutlinedButton(
                        onClick = {
                            val giftNames = listOf("Prism Rose" to 20L, "Golden Bolt" to 45L, "Crown Drop" to 120L, "Obsidian Star" to 75L)
                            val (gName, valCoins) = giftNames.random()
                            val gift = FanGiftItem("gf_${UUID.randomUUID().toString().take(6)}", listOf("priya.daily", "rohan.tech", "ananya.vlogs", "kabir.drops").random(), gName, valCoins, System.currentTimeMillis())
                            onCoinsDelta(valCoins, "FanGift", "Gift: $gName from @${gift.fanHandle}")
                            lifeStore.update { s -> s.copy(fanGifts = (listOf(gift) + s.fanGifts).take(20)) }
                            onMessage("Received $gName (+${valCoins}c) from @${gift.fanHandle}!")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Open Gift Box", fontSize = 11.5.sp) }
                }
                lifeState.fanGifts.take(3).forEach { g ->
                    Text("@${g.fanHandle} sent ${g.giftName} (+${g.coinValue}c)", style = MaterialTheme.typography.labelSmall, color = SparkAmber)
                }
            }
        }

        // 25. Fan Mail & Q&A Ask Box
        item {
            HubSectionHeader("Fan Mail Q&A Box", "Answer fan questions into Pulse Moments.")
            HubGlassCard {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it.take(140) },
                    label = { Text("Your Q&A answer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                lifeState.fanMail.filter { !it.answered }.take(2).forEach { mail ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("@${mail.fanHandle}: \"${mail.question}\"", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        OutlinedButton(
                            onClick = {
                                val ans = replyText.ifBlank { "Stay consistent and keep experimenting every week!" }
                                onPublishMoment("Q&A with @${mail.fanHandle}: \"${mail.question}\" — $ans #QnA #famegram", "PHOTO", "avatar_studio_02", false)
                                lifeStore.update { s ->
                                    val next = s.copy(
                                        fanMail = s.fanMail.map { if (it.id == mail.id) it.copy(answered = true, answerText = ans) else it },
                                        auraScore = (s.auraScore + 3).coerceIn(0, 100)
                                    )
                                    lifeStore.grantXp(next, 35)
                                }
                                replyText = ""
                                onMessage("Q&A Moment posted! +3 Aura & +35 XP.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Answer & Post to Pulse", fontSize = 11.5.sp) }
                    }
                }
            }
        }

        // 26 & 27: Creator Awards Season & Ceremony
        item {
            HubSectionHeader("Creator Awards — Season ${lifeState.awardsSeason}", if (isPro) "VIP Pro Gold Pass active (+15% award bonus)!" else "Hit milestones to win nominations.")
        }
        items(lifeState.awards, key = { it.id }) { aw ->
            val qualified = when (aw.id) {
                "aw_1" -> followerCount >= 1_000L
                "aw_2" -> followerCount >= 10_000L
                "aw_3" -> netWorth >= 5_000L
                else -> lifeState.totalLivesTracked >= 3L
            }
            HubGlassCard(variant = if (aw.won) GlassVariant.PREMIUM else GlassVariant.SETTINGS) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(aw.category, fontWeight = FontWeight.Black, fontSize = 14.sp, color = if (aw.won) BrandGold else MaterialTheme.colorScheme.onSurface)
                        Text(if (aw.won) "Winner! Trophy awarded" else "Goal: ${aw.minScoreLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!aw.won && qualified) {
                        Button(
                            onClick = {
                                val bonusFol = if (isPro) 350L else 220L
                                val bonusCoins = if (isPro) 320L else 220L
                                onCoinsDelta(bonusCoins, "Awards", "Won ${aw.category} Award")
                                onFollowersDelta(bonusFol, "${aw.category} Award")
                                lifeStore.update { s ->
                                    val next = s.copy(
                                        awards = s.awards.map { if (it.id == aw.id) it.copy(won = true, ceremonyDone = true) else it },
                                        auraScore = (s.auraScore + 8).coerceIn(0, 100)
                                    )
                                    lifeStore.grantXp(lifeStore.addLedgerAndLog(next, "Awards", "Accepted ${aw.category}", bonusCoins, "Won ${aw.category}!", "Acceptance speech went viral"), 120)
                                }
                                onMessage("Accepted ${aw.category}! +$bonusCoins coins & +$bonusFol Connections.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Give Speech", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                    } else if (aw.won) {
                        Text("WON", color = BrandGold, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }
            }
        }

        // 32. Verification Application Center
        item {
            HubSectionHeader("Blue-Tick Verification", "Status: ${lifeState.verificationStatus.name}")
            HubGlassCard {
                if (lifeState.verificationStatus == VerificationStatus.VERIFIED) {
                    Text("Verified Creator badge is active on your Persona!", fontWeight = FontWeight.Black, color = BrandInstagramBlue)
                } else {
                    if (verifyMissing.isNotEmpty()) {
                        verifyMissing.forEach { m ->
                            Text("• $m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(
                        onClick = {
                            if (!verifyEligible) {
                                onMessage("Complete all verification requirements first.")
                                return@Button
                            }
                            lifeStore.update { s ->
                                lifeStore.addLedgerAndLog(
                                    s.copy(verificationStatus = VerificationStatus.VERIFIED, verifiedSinceEpochMs = System.currentTimeMillis(), auraScore = (s.auraScore + 10).coerceIn(0, 100)),
                                    "Badge", "Blue-Tick Verification Approved", 0L, "Verified!", "Official Blue-Tick unlocked on Persona"
                                )
                            }
                            onMessage("Congratulations! Blue-Tick Verification APPROVED!")
                        },
                        enabled = verifyEligible,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text(if (verifyEligible) "Apply & Verify Now" else "Requirements Locked", fontWeight = FontWeight.Bold) }
                }
            }
        }

        // 28 & 29: Global, Regional & Niche Leaderboard
        item {
            HubSectionHeader("Creator Leaderboard", "Ranked with exact Connections & Net Worth.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Global", "Regional", "Niche").forEachIndexed { idx, lbl ->
                    val sel = boardScope == idx
                    Surface(
                        onClick = { boardScope = idx },
                        shape = RoundedCornerShape(50),
                        color = if (sel) BrandGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) BrandGold else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
        items(leaderboard, key = { "${boardScope}_${it.handle}" }) { row ->
            HubGlassCard(variant = if (row.isPlayer) GlassVariant.PREMIUM else GlassVariant.SETTINGS) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("#${row.rank} ${row.displayName}${if (row.isPlayer) " (YOU)" else ""}", fontWeight = if (row.isPlayer) FontWeight.Black else FontWeight.Bold, fontSize = 13.5.sp, color = if (row.isPlayer) BrandGold else MaterialTheme.colorScheme.onSurface)
                        Text("@${row.handle} • ${row.region} • Net ${formatCompactCount(row.netWorth)}c", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(formatCompactCount(row.followers), fontWeight = FontWeight.Black, fontSize = 13.sp, color = PrismCyan)
                }
            }
        }

        // 30. Achievement & Trophy Shelf (24 trophies)
        item {
            val unlockedCount = lifeState.trophies.count { it.unlocked }
            HubSectionHeader("Trophy Shelf ($unlockedCount / ${lifeState.trophies.size})", "Claim unlocked career milestones.")
        }
        items(lifeState.trophies, key = { it.id }) { t ->
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.title, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, color = if (t.unlocked) BrandGold else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${t.description} • +${t.rewardCoins}c • +${t.rewardAura} Aura", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (t.unlocked && !t.claimed) {
                        Button(
                            onClick = {
                                onCoinsDelta(t.rewardCoins, "Trophy", "Claimed: ${t.title}")
                                lifeStore.update { s ->
                                    lifeStore.grantXp(
                                        s.copy(
                                            trophies = s.trophies.map { if (it.id == t.id) it.copy(claimed = true) else it },
                                            auraScore = (s.auraScore + t.rewardAura).coerceIn(0, 100)
                                        ),
                                        40
                                    )
                                }
                                onMessage("Claimed ${t.title}! +${t.rewardCoins}c.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Claim", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                    } else if (t.claimed) {
                        Text("Claimed", fontSize = 11.sp, color = BrandEmerald, fontWeight = FontWeight.Bold)
                    } else {
                        Text("Locked", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}
