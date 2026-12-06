package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.core.formatCompactCount
import com.example.engine.CelebrityCatalog
import com.example.model.CollaborationInvite
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoinGold
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandViolet

/**
 * Collaboration Marketplace & Creator Events Hub.
 * Supports:
 * - Joint Posts & Joint Reels with influencers and celebrities
 * - VIP Events, Award Ceremonies & Brand Launch Invites
 * - Interactive Accept, Negotiate (+25% coins), Reject, and Complete Deliverable flows
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollaborationsAndEventsScreen(
    profile: PlayerProfile,
    collaborations: List<CollaborationInvite>,
    onBack: () -> Unit,
    onScoutNewInvites: () -> Unit,
    onAcceptCollab: (CollaborationInvite) -> Unit,
    onNegotiateCollab: (CollaborationInvite) -> Unit,
    onRejectCollab: (CollaborationInvite) -> Unit,
    onCompleteCollab: (CollaborationInvite) -> Unit,
    onOpenPartnerChat: (DirectoryPersona) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Invites & Active, 1=VIP Events, 2=Completed

    val activeCollabs = remember(collaborations) {
        collaborations.filter {
            it.collabType in listOf("JOINT_POST", "JOINT_REEL") &&
                it.status in listOf("INVITED", "NEGOTIATING", "ACCEPTED")
        }
    }
    val vipEvents = remember(collaborations) {
        collaborations.filter {
            it.collabType in listOf("VIP_EVENT", "AWARD_CEREMONY", "BRAND_LAUNCH") &&
                it.status in listOf("INVITED", "NEGOTIATING", "ACCEPTED")
        }
    }
    val completedCollabs = remember(collaborations) {
        collaborations.filter { it.status == "COMPLETED" || it.status == "REJECTED" }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Collaborations & Events", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("collabs_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = onScoutNewInvites,
                    modifier = Modifier.testTag("collabs_scout_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Scout new invites")
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Collabs (${activeCollabs.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("VIP Events (${vipEvents.size})") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("History (${completedCollabs.size})") }
            )
        }

        val visibleList = when (selectedTab) {
            0 -> activeCollabs
            1 -> vipEvents
            else -> completedCollabs
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "sim_badge") {
                FictionalSimulationBadge(
                    text = "Simulated Creator Marketplace • Complete joint drops & VIP events for audience & coin boosts"
                )
            }

            if (visibleList.isEmpty()) {
                item(key = "empty_collabs") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (selectedTab == 1) Icons.Default.EmojiEvents else Icons.Default.Handshake,
                                contentDescription = null,
                                tint = BrandAmber,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = when (selectedTab) {
                                    0 -> "No Open Collaboration Invites"
                                    1 -> "No Active VIP Event Invites"
                                    else -> "No Completed Collaborations Yet"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Scout new invites matched to your ${formatCompactCount(profile.followerCount)} followers and ${profile.reputation} reputation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedTab != 2) {
                                Button(
                                    onClick = onScoutNewInvites,
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("collabs_empty_scout_btn")
                                ) {
                                    Text("Scout Creator Invites", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                items(visibleList, key = { it.id }) { collab ->
                    CollaborationInviteCard(
                        collab = collab,
                        onAccept = { onAcceptCollab(collab) },
                        onNegotiate = { onNegotiateCollab(collab) },
                        onReject = { onRejectCollab(collab) },
                        onComplete = { onCompleteCollab(collab) },
                        onOpenPartnerChat = {
                            CelebrityCatalog.findById(collab.partnerId)?.let(onOpenPartnerChat)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CollaborationInviteCard(
    collab: CollaborationInvite,
    onAccept: () -> Unit,
    onNegotiate: () -> Unit,
    onReject: () -> Unit,
    onComplete: () -> Unit,
    onOpenPartnerChat: () -> Unit
) {
    val persona = remember(collab.partnerId) { CelebrityCatalog.findById(collab.partnerId) }
    val statusColor = when (collab.status) {
        "ACCEPTED" -> BrandAmber
        "NEGOTIATING" -> BrandViolet
        "COMPLETED" -> BrandEmerald
        "REJECTED" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> BrandCoral
    }
    val typeLabel = when (collab.collabType) {
        "JOINT_POST" -> "Joint Photo Post"
        "JOINT_REEL" -> "Joint Viral Reel"
        "VIP_EVENT" -> "VIP Red Carpet Event"
        "AWARD_CEREMONY" -> "Creator Award Ceremony"
        "BRAND_LAUNCH" -> "Exclusive Brand Launch"
        else -> "Creator Collab"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("collab_card_${collab.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CreatorAvatar(
                    initials = persona?.initials ?: collab.partnerName.take(2),
                    colorHex = persona?.avatarColorHex ?: "#E8A23B",
                    accentHex = persona?.accentColorHex ?: "#FF6B57",
                    size = 48.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = typeLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandAmber,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = collab.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "with ${collab.partnerName} (@${collab.partnerHandle})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(color = statusColor.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                    Text(
                        text = collab.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = collab.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RewardPill(
                    icon = Icons.Default.AutoAwesome,
                    text = "+${formatCompactCount(collab.rewardCoins)} coins",
                    tint = BrandCoinGold
                )
                RewardPill(
                    icon = Icons.Default.GroupAdd,
                    text = "+${formatCompactCount(collab.followerBoost)} fans",
                    tint = BrandEmerald
                )
                RewardPill(
                    icon = Icons.Default.TrendingUp,
                    text = "+${collab.reputationBoost} rep",
                    tint = BrandGold
                )
            }

            when (collab.status) {
                "INVITED", "NEGOTIATING" -> {
                    var connecting by remember(collab.id) { mutableStateOf(false) }
                    LaunchedEffect(connecting) {
                        if (connecting) {
                            kotlinx.coroutines.delay(950L)
                            onAccept()
                            connecting = false
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.ui.motion.AlienConnectButton(
                            state = if (connecting) com.example.ui.motion.AlienConnectState.CONNECTING else com.example.ui.motion.AlienConnectState.IDLE,
                            idleLabel = "Connect & Accept",
                            connectedLabel = "Connected",
                            onClick = { if (!connecting) connecting = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("collab_accept_${collab.id}")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                        if (collab.status == "INVITED") {
                            OutlinedButton(
                                onClick = onNegotiate,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("collab_negotiate_${collab.id}")
                            ) {
                                Text("Negotiate")
                            }
                        }
                        OutlinedButton(
                            onClick = onReject,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("collab_reject_${collab.id}")
                        ) {
                            Text("Decline")
                        }
                        }
                    }
                }
                "ACCEPTED" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onComplete,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("collab_complete_${collab.id}")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (collab.collabType.startsWith("JOINT")) "Publish & Collect" else "Attend & Collect",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (persona != null) {
                            OutlinedButton(
                                onClick = onOpenPartnerChat,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("DM")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = tint, fontWeight = FontWeight.Bold)
        }
    }
}
