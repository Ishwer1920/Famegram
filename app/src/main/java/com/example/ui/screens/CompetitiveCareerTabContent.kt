package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.core.formatCompactCount
import com.example.engine.CompetitiveCareerEngine
import com.example.engine.EntitlementResolver
import com.example.engine.LivingCreatorUniverseEngine
import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.LiveStreamSession
import com.example.model.PlayerProfile
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandViolet

/**
 * Creator Center 4.0 — Competitive Gameplay, Career Story Mode (10 Ch), Global Creator Awards (12),
 * Living Creator Universe (World Events + Global Trends + Personalities), Rivalries & 6-Axis Reputation.
 */
@Composable
fun CompetitiveCareerTabContent(
    profile: PlayerProfile,
    posts: List<CreatorPost>,
    communities: List<Community>,
    liveSessions: List<LiveStreamSession>
) {
    var subTab by remember { mutableStateOf("STORY") } // STORY, AWARDS, UNIVERSE, COLLAB
    var selectedCadence by remember { mutableStateOf(CompetitiveCareerEngine.AwardCadence.SEASONAL) }
    var selectedCollabFormat by remember { mutableStateOf(CompetitiveCareerEngine.CollabFormat.JOINT_REEL) }
    var claimedChapters by remember(profile.activeProfileId) { mutableStateOf(setOf<String>()) }
    var claimedAwards by remember(profile.activeProfileId) { mutableStateOf(setOf<String>()) }
    var settledCollabs by remember(profile.activeProfileId) { mutableStateOf(setOf<String>()) }
    var revealTrophyAward by remember { mutableStateOf<CompetitiveCareerEngine.AwardNomination?>(null) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    val baseRep = remember(profile, posts, communities, liveSessions) {
        CompetitiveCareerEngine.computeSixAxisReputation(profile, posts, communities, liveSessions)
    }
    var activeRep by remember(baseRep) { mutableStateOf(baseRep) }
    val careerRank = remember(profile.followerCount, profile.reputation) {
        CompetitiveCareerEngine.resolveCareerRank(profile.followerCount, profile.reputation)
    }
    val chapters = remember(profile, posts, communities, liveSessions, claimedChapters) {
        CompetitiveCareerEngine.evaluateCareerStoryChapters(profile, posts, communities, liveSessions, claimedChapters)
    }
    val awards = remember(profile, posts, communities, liveSessions, activeRep, selectedCadence, claimedAwards) {
        CompetitiveCareerEngine.evaluateGlobalCreatorAwards(
            profile = profile,
            posts = posts,
            communities = communities,
            liveSessions = liveSessions,
            reputation = activeRep,
            cadence = selectedCadence,
            claimedAwardIds = claimedAwards
        )
    }
    val worldEvents = remember { LivingCreatorUniverseEngine.getActiveWorldEvents() }
    val globalTrends = remember(worldEvents) { LivingCreatorUniverseEngine.evaluateGlobalTrends(activeWorldEvents = worldEvents) }
    val simulatedCreators = remember { LivingCreatorUniverseEngine.getActiveSimulatedCreators() }
    val rivalries = remember(profile) { CompetitiveCareerEngine.buildActiveRivalries(profile) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("competitive_career_tab_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Career Rank & Multi-Axis Reputation Summary
        item(key = "career_rank_header") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, BrandViolet.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(BrandViolet.copy(alpha = 0.22f), BrandMagenta.copy(alpha = 0.14f))))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Career Rank ${careerRank.level}/7 • ${careerRank.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Overall 6-Axis Reputation: ${activeRep.overallScore}/100 • Free-Play Preserved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (EntitlementResolver.hasActiveSandbox(profile)) {
                                Surface(shape = RoundedCornerShape(50), color = BrandAmber.copy(alpha = 0.2f)) {
                                    Text(
                                        text = "Sandbox Separated",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { careerRank.level / 7f },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                        )
                        feedbackBanner?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.labelSmall, color = BrandEmerald, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Sub-tab Pills
        item(key = "career_sub_tabs") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tabs = listOf(
                    "STORY" to "Story Mode (10 Ch)",
                    "AWARDS" to "Global Awards (12)",
                    "UNIVERSE" to "Universe & Rivals",
                    "COLLAB" to "Collab Studio"
                )
                items(tabs, key = { it.first }) { (id, label) ->
                    FilterChip(
                        selected = subTab == id,
                        onClick = { subTab = id },
                        label = { Text(label, fontWeight = if (subTab == id) FontWeight.Bold else FontWeight.Medium) },
                        modifier = Modifier.testTag("career_subtab_$id")
                    )
                }
            }
        }

        when (subTab) {
            "STORY" -> {
                val doneCount = chapters.count { it.completed }
                item(key = "story_overview") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AutoStories, contentDescription = null, tint = BrandViolet)
                        Text("Career Story Mode • $doneCount/10 Chapters Completed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                }
                items(chapters, key = { "ch_${it.chapterNumber}" }) { ch ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                        border = BorderStroke(1.dp, if (ch.completed) BrandEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Chapter ${ch.chapterNumber}: ${ch.title}", fontWeight = FontWeight.ExtraBold)
                                Text(ch.objective, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${ch.currentProgressLabel} • Reward: +${formatCompactCount(ch.rewardCoins)} virtual coins", style = MaterialTheme.typography.labelSmall, color = BrandGold)
                            }
                            Spacer(Modifier.width(8.dp))
                            when {
                                ch.claimed -> Icon(Icons.Default.CheckCircle, contentDescription = "Claimed", tint = BrandEmerald)
                                ch.completed -> Button(
                                    onClick = {
                                        val key = "story_ch_${ch.chapterNumber}"
                                        if (key !in claimedChapters) {
                                            claimedChapters = claimedChapters + key
                                            feedbackBanner = "Chapter ${ch.chapterNumber} claimed (+${ch.rewardCoins} virtual coins)!"
                                        }
                                    },
                                    modifier = Modifier.testTag("claim_story_ch_${ch.chapterNumber}")
                                ) {
                                    Text("Claim")
                                }
                                else -> Text("In Progress", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            "AWARDS" -> {
                item(key = "awards_cadence_row") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BrandGold)
                            Text("Global Creator Awards • 12 Categories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CompetitiveCareerEngine.AwardCadence.entries, key = { it.id }) { cad ->
                                FilterChip(
                                    selected = selectedCadence == cad,
                                    onClick = { selectedCadence = cad },
                                    label = { Text(cad.label) }
                                )
                            }
                        }
                    }
                }
                items(awards, key = { it.awardId }) { nom ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                        border = BorderStroke(1.dp, if (nom.isWinner) BrandGold.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(nom.category.title, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                Text("${nom.compositeScore}/100", fontWeight = FontWeight.ExtraBold, color = if (nom.isWinner) BrandGold else MaterialTheme.colorScheme.primary)
                            }
                            Text(nom.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (nom.isWinner && !nom.claimed) {
                                Button(
                                    onClick = { revealTrophyAward = nom },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandGold, contentColor = Color.Black),
                                    modifier = Modifier.testTag("claim_award_${nom.category.id}")
                                ) {
                                    Text("Reveal & Claim Trophy (+${formatCompactCount(nom.virtualCoinPrize)}c)", fontWeight = FontWeight.Bold)
                                }
                            } else if (nom.claimed) {
                                Text("Hall of Fame Trophy Claimed ✓", style = MaterialTheme.typography.labelSmall, color = BrandEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            "UNIVERSE" -> {
                item(key = "world_events_header") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = BrandMagenta)
                        Text("Active FameGram World Events", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                }
                items(worldEvents, key = { it.id }) { ev ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, BrandMagenta.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(ev.title, fontWeight = FontWeight.ExtraBold, color = BrandMagenta)
                            Text(ev.summary, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Discovery x${String.format("%.2f", ev.discoveryMultiplier)} • Live x${String.format("%.2f", ev.liveAudienceMultiplier)} • Brands x${String.format("%.2f", ev.sponsorshipMultiplier)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandGold
                            )
                        }
                    }
                }

                item(key = "trends_header") {
                    Text("Global Trending Engine 4.0 Lifecycle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                items(globalTrends.take(6), key = { it.id }) { tr ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${tr.hashtag} • ${tr.title}", fontWeight = FontWeight.Bold)
                                Text("${tr.niche} • ${formatCompactCount(tr.simulatedPostVolume)} simulated posts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(shape = RoundedCornerShape(50), color = BrandViolet.copy(alpha = 0.18f)) {
                                Text(tr.stage.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = BrandViolet, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }

                item(key = "six_axis_rep_card") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("6-Axis Reputation & Recovery", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            RepBar("Audience Trust", activeRep.audienceTrust)
                            RepBar("Professionalism", activeRep.professionalism)
                            RepBar("Community Rep", activeRep.communityReputation)
                            RepBar("Brand Rep", activeRep.brandReputation)
                            RepBar("Collaboration Rep", activeRep.collaborationReputation)
                            RepBar("Creator Influence", activeRep.creatorInfluence)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CompetitiveCareerEngine.ReputationAction.entries, key = { it.id }) { action ->
                                    OutlinedButton(onClick = {
                                        activeRep = CompetitiveCareerEngine.applyReputationRecoveryAction(activeRep, action)
                                        feedbackBanner = "Completed: ${action.label}"
                                    }) {
                                        Text(action.label, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "rivals_header") {
                    Text("Creator Rivalries (Simulated Benchmarks)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                items(rivalries, key = { it.rival.id }) { match ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${match.rival.displayName} (Simulated)", fontWeight = FontWeight.ExtraBold)
                                Text(match.intensityLabel, style = MaterialTheme.typography.labelSmall, color = BrandAmber, fontWeight = FontWeight.Bold)
                            }
                            Text("@${match.rival.handle} • ${match.rival.archetype.label} • ${formatCompactCount(match.rival.followerCount)} followers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(match.narrativePrompt, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            else -> {
                item(key = "collab_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = BrandEmerald)
                            Text("Collaboration Studio • 7 Formats", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CompetitiveCareerEngine.CollabFormat.entries, key = { it.id }) { fmt ->
                                FilterChip(
                                    selected = selectedCollabFormat == fmt,
                                    onClick = { selectedCollabFormat = fmt },
                                    label = { Text(fmt.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
                items(simulatedCreators.take(10), key = { it.id }) { partner ->
                    val collabKey = "collab_${partner.id}_${selectedCollabFormat.id}"
                    val alreadyDone = collabKey in settledCollabs
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${partner.displayName} (Simulated)", fontWeight = FontWeight.Bold)
                                Text("${partner.archetype.label} • ${partner.niche} • ${formatCompactCount(partner.followerCount)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                enabled = !alreadyDone,
                                onClick = {
                                    val result = CompetitiveCareerEngine.evaluateCollaborationProposal(
                                        collabId = collabKey,
                                        playerNiche = profile.category,
                                        playerFollowers = profile.followerCount,
                                        partner = partner,
                                        format = selectedCollabFormat,
                                        isRealUserPartner = false,
                                        settledCollabIds = settledCollabs,
                                        worldEvents = worldEvents
                                    )
                                    if (result.status == CompetitiveCareerEngine.CollabProposalStatus.ACCEPTED) {
                                        settledCollabs = settledCollabs + collabKey
                                    }
                                    feedbackBanner = result.message
                                },
                                modifier = Modifier.testTag("propose_collab_${partner.id}")
                            ) {
                                Text(if (alreadyDone) "Done" else "Propose")
                            }
                        }
                    }
                }
            }
        }
    }

    // Skippable Global Creator Awards Trophy Reveal Dialog
    revealTrophyAward?.let { award ->
        AlertDialog(
            onDismissRequest = { revealTrophyAward = null },
            icon = { Icon(Icons.Default.Star, contentDescription = null, tint = BrandGold, modifier = Modifier.size(36.dp)) },
            title = { Text("Global Creator Award Winner!", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${award.cadence.label} • ${award.category.title}", fontWeight = FontWeight.Bold, color = BrandGold)
                    Text("Composite Score: ${award.compositeScore}/100")
                    Text("Prize: +${formatCompactCount(award.virtualCoinPrize)} virtual coins & Hall of Fame entry.")
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (award.awardId !in claimedAwards) {
                        claimedAwards = claimedAwards + award.awardId
                        feedbackBanner = "Award claimed: ${award.category.title} (+${formatCompactCount(award.virtualCoinPrize)} virtual coins)!"
                    }
                    revealTrophyAward = null
                }) {
                    Text("Claim Trophy")
                }
            },
            dismissButton = {
                TextButton(onClick = { revealTrophyAward = null }) {
                    Text("Skip")
                }
            }
        )
    }
}

@Composable
private fun RepBar(label: String, value: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text("$value/100", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
        )
    }
}
