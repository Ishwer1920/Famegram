package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.engine.CommunityLeagueEngine
import com.example.engine.CreatorEcosystemEngine
import com.example.engine.LivingCommunityEngine
import com.example.model.Community
import com.example.model.CommunityChatMessage
import com.example.model.CommunityPost
import com.example.ui.theme.FameAmber
import com.example.ui.theme.FameEmerald
import com.example.ui.theme.FameGold
import com.example.ui.theme.FameRose

/**
 * Super Community 3.0 Overview Card:
 * Displays Total Members, Active Today, Online Now (Sim), Circular Health Score Ring (0–100),
 * Loyalty Score, 7-day growth, and actionable creator health recommendations.
 */
@Composable
fun CommunityOverview30Card(
    community: Community,
    posts: List<CommunityPost>,
    chatCount: Int,
    globalRank: Int
) {
    val nowMs = remember(posts.size, chatCount, community.lastEngagementTickEpochMs) { System.currentTimeMillis() }
    val healthReport = remember(community, posts, chatCount) {
        LivingCommunityEngine.computeCommunityHealth(
            community = community,
            recentPosts = posts,
            recentChatCount = chatCount,
            nowMs = nowMs
        )
    }
    val cohorts = remember(community.effectiveSimulatedMemberCount, healthReport) {
        LivingCommunityEngine.computeAudienceCohorts(
            totalSimulatedMembers = community.effectiveSimulatedMemberCount,
            healthReport = healthReport,
            nowMs = nowMs
        )
    }
    val growth7d = remember(community) {
        CommunityLeagueEngine.computePeriodGrowth(community, CommunityLeagueEngine.LeaderboardPeriod.DAYS_7)
    }
    val tierColor = Color(healthReport.tier.colorHex)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_overview_30_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top KPI Strip: Members • Active Today • Health Ring
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatCompactCount(community.reconciledMemberCount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Members",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatCompactCount(maxOf(community.dailyActiveSimulatedCount, cohorts.dailyActiveMembers)),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = FameEmerald
                    )
                    Text(
                        text = "Active (Sim)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.weight(1.2f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
                        val sweep = (healthReport.score.coerceIn(0, 100) / 100f) * 360f
                        Canvas(modifier = Modifier.size(44.dp)) {
                            drawArc(
                                color = tierColor.copy(alpha = 0.2f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = tierColor,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${healthReport.score}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = tierColor
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${healthReport.score}/100",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = healthReport.tier.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tierColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Live Pulse + Loyalty + 7d Growth Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FameEmerald.copy(alpha = 0.14f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(FameEmerald)
                        )
                        Column {
                            Text(
                                text = "${formatCompactCount(maxOf(community.onlineSimulatedCount, cohorts.onlineNowMembers))} Online",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = FameEmerald
                            )
                            Text("Simulated pulse", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = "Loyalty ${healthReport.loyaltyScore}/100",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (growth7d.hasSufficientHistory && growth7d.netNewMembers > 0L)
                                "+${formatCompactCount(growth7d.netNewMembers)} (7d)"
                            else if (globalRank > 0) "Global #$globalRank" else "Building history",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Health Bar & Factors
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = tierColor, modifier = Modifier.size(16.dp))
                        Text("Community Health", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "${healthReport.score}/100 • ${healthReport.tier.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tierColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                LinearProgressIndicator(
                    progress = { (healthReport.score / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = tierColor,
                    trackColor = tierColor.copy(alpha = 0.16f)
                )
                if (healthReport.recommendations.isNotEmpty()) {
                    healthReport.recommendations.take(2).forEach { tip ->
                        Text(
                            text = "• $tip",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Super Community 3.0 Chat & Topic Channels Panel:
 * - Topic channel pills (`#General`, `#Announcements`, `#Discussions`, `#Polls`, `#Events`, `#Tips`, `#Off-Topic` + custom)
 * - Owner channel management dialog
 * - Pinned message banner
 * - Personality-tagged simulated & real messages with clear `(Sim)` transparency badge
 * - Emoji reactions, reply-to threading, `@mentions`, and live composer
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityChatAndChannelsSection(
    community: Community,
    chatMessages: List<CommunityChatMessage>,
    selectedChannel: String,
    isOwner: Boolean,
    isJoined: Boolean,
    onSelectChannel: (String) -> Unit,
    onSendMessage: (channel: String, text: String, replyToHandle: String, replyToSnippet: String) -> Unit,
    onReactMessage: (messageId: String, emoji: String) -> Unit,
    onTogglePinMessage: (messageId: String, pinned: Boolean) -> Unit,
    onUpdateChannels: (List<String>) -> Unit
) {
    val channels = remember(community.channels) { community.effectiveChannels }
    val channelMessages = remember(chatMessages, selectedChannel) {
        chatMessages.filter { it.channelName.equals(selectedChannel, ignoreCase = true) }
    }
    val pinnedMsg = remember(channelMessages) { channelMessages.lastOrNull { it.pinned } }

    var input by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<CommunityChatMessage?>(null) }
    var showChannelManager by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_chat_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Channel selector header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Forum, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Topic Channels", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            }
            if (isOwner) {
                TextButton(
                    onClick = { showChannelManager = true },
                    modifier = Modifier.testTag("manage_channels_btn")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Channels", fontWeight = FontWeight.Bold)
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("community_channels_row")
        ) {
            items(channels, key = { it }) { channel ->
                val active = channel.equals(selectedChannel, ignoreCase = true)
                FilterChip(
                    selected = active,
                    onClick = { onSelectChannel(channel) },
                    leadingIcon = { Icon(Icons.Default.Tag, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text(channel, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("channel_chip_$channel")
                )
            }
        }

        // Pinned message banner
        if (pinnedMsg != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FameAmber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, FameAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = FameAmber, modifier = Modifier.size(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pinned • ${pinnedMsg.senderDisplayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FameAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Text(pinnedMsg.text, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (isOwner) {
                        IconButton(onClick = { onTogglePinMessage(pinnedMsg.id, false) }) {
                            Icon(Icons.Default.Close, contentDescription = "Unpin", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Message list
        if (channelMessages.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("#$selectedChannel is ready!", fontWeight = FontWeight.Bold)
                    Text(
                        "Say hello or ask your ${formatCompactCount(community.reconciledMemberCount)} members a question — active simulated fans will jump in with contextual replies.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                channelMessages.takeLast(30).forEach { msg ->
                    CommunityChatMessageBubble(
                        message = msg,
                        isOwner = isOwner,
                        onReply = { replyTarget = msg },
                        onReact = { emoji -> onReactMessage(msg.id, emoji) },
                        onTogglePin = { onTogglePinMessage(msg.id, !msg.pinned) }
                    )
                }
            }
        }

        // Reply-to chip
        val currentReply = replyTarget
        if (currentReply != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Replying to @${currentReply.senderHandle}: ${currentReply.text.take(40)}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { replyTarget = null }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel reply", modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Message composer
        if (isJoined || isOwner) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Message #$selectedChannel...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("community_chat_input")
                )
                Button(
                    onClick = {
                        val trimmed = input.trim()
                        if (trimmed.isNotEmpty()) {
                            onSendMessage(
                                selectedChannel,
                                trimmed,
                                currentReply?.senderHandle.orEmpty(),
                                currentReply?.text?.take(48).orEmpty()
                            )
                            input = ""
                            replyTarget = null
                        }
                    },
                    enabled = input.trim().isNotEmpty(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.testTag("community_chat_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", modifier = Modifier.size(18.dp))
                }
            }
        } else {
            Text(
                text = "Join ${community.name} to chat in #$selectedChannel.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showChannelManager) {
        ManageChannelsDialog(
            existingChannels = channels,
            onDismiss = { showChannelManager = false },
            onSave = { updated ->
                onUpdateChannels(updated)
                showChannelManager = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommunityChatMessageBubble(
    message: CommunityChatMessage,
    isOwner: Boolean,
    onReply: () -> Unit,
    onReact: (String) -> Unit,
    onTogglePin: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (message.senderRole == "OWNER")
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = if (message.pinned) BorderStroke(1.dp, FameAmber.copy(alpha = 0.6f)) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = message.senderDisplayName.ifBlank { message.senderHandle },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (message.senderRole == "OWNER") {
                        Surface(shape = RoundedCornerShape(6.dp), color = FameRose.copy(alpha = 0.18f)) {
                            Text("Admin", color = FameRose, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                        }
                    } else if (message.isSimulated) {
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)) {
                            Text(
                                text = "${message.personalityTag.ifBlank { "Member" }} • Sim",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onReply, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = "Reply", modifier = Modifier.size(16.dp))
                    }
                    if (isOwner) {
                        IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = if (message.pinned) "Unpin" else "Pin",
                                tint = if (message.pinned) FameAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (message.replyToHandle.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "↩ @${message.replyToHandle}: ${message.replyToSnippet}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(text = message.text, style = MaterialTheme.typography.bodyMedium)

            // Quick emoji reactions
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("❤️", "🔥", "👏", "😂").forEach { emoji ->
                    val count = message.reactionCounts[emoji] ?: 0L
                    Surface(
                        onClick = { onReact(emoji) },
                        shape = RoundedCornerShape(50),
                        color = if (count > 0L) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = if (count > 0L) "$emoji ${formatCompactCount(count)}" else emoji,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageChannelsDialog(
    existingChannels: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val editable = remember(existingChannels) { mutableStateListOf(*existingChannels.toTypedArray()) }
    var newChannel by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Community Channels", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Organize community discussions across topic channels (up to 12).", style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newChannel,
                        onValueChange = {
                            newChannel = it
                            errorMsg = null
                        },
                        label = { Text("New channel name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val err = CreatorEcosystemEngine.validateChannelName(newChannel)
                            if (err != null) {
                                errorMsg = err
                            } else if (editable.size >= 12) {
                                errorMsg = "Maximum 12 channels reached."
                            } else {
                                val clean = newChannel.trim()
                                if (editable.none { it.equals(clean, ignoreCase = true) }) {
                                    editable.add(clean)
                                }
                                newChannel = ""
                            }
                        }
                    ) { Icon(Icons.Default.Add, contentDescription = "Add Channel") }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = FameRose, style = MaterialTheme.typography.labelSmall)
                }
                editable.forEachIndexed { idx, ch ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("#$ch", fontWeight = FontWeight.SemiBold)
                        if (editable.size > 1 && !ch.equals("General", ignoreCase = true)) {
                            IconButton(onClick = { editable.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Remove $ch", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(editable.toList()) }) { Text("Save Channels", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/**
 * Super Community 3.0 Events Section:
 * Displays upcoming, live, and completed community events with participant counters,
 * rules, rewards, and idempotent reward claiming.
 */
@Composable
fun CommunityEventsSection(
    community: Community,
    eventPosts: List<CommunityPost>,
    isOwner: Boolean,
    onCreateEvent: () -> Unit,
    onClaimEventReward: (eventPostId: String, eventTitle: String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_events_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isOwner) {
            Button(
                onClick = onCreateEvent,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_event_cta_btn")
            ) {
                Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Host Community Event (Challenge, Q&A, Live)", fontWeight = FontWeight.Bold)
            }
        }

        if (eventPosts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("No Community Events Yet", fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Events boost Community Health, Loyalty, and League standings while attracting simulated audience participation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            eventPosts.forEach { ev ->
                val statusLabel = ev.eventStatus.ifBlank { "LIVE" }.uppercase()
                val statusColor = when (statusLabel) {
                    "LIVE" -> FameEmerald
                    "COMPLETED" -> FameGold
                    "CANCELLED" -> FameRose
                    else -> FameAmber
                }
                val title = ev.eventTitle.ifBlank { ev.text.lines().firstOrNull().orEmpty().ifBlank { "Community Event" } }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("community_event_card_${ev.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.18f)) {
                                    Text(
                                        text = statusLabel,
                                        color = statusColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                if (ev.eventType.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)) {
                                        Text(
                                            text = ev.eventType.replace("_", " "),
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "+${ev.eventRewardCoins.coerceAtLeast(25L)} Coins",
                                style = MaterialTheme.typography.labelMedium,
                                color = FameGold,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        if (ev.eventDateLabel.isNotBlank()) {
                            Text(ev.eventDateLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        if (ev.eventRules.isNotBlank()) {
                            Text("Rules: ${ev.eventRules}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = FameEmerald, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${formatCompactCount(ev.eventParticipantCount.coerceAtLeast(1L))} participants (Sim)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (isOwner) {
                                if (ev.eventRewardClaimed) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Claimed", tint = FameEmerald, modifier = Modifier.size(16.dp))
                                        Text("Reward Claimed", color = FameEmerald, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = { onClaimEventReward(ev.id, title) },
                                        colors = ButtonDefaults.buttonColors(containerColor = FameGold),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("claim_event_reward_${ev.id}")
                                    ) {
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Claim", color = Color.Black, fontWeight = FontWeight.ExtraBold)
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

/**
 * Super Community 3.0 Audience Cohort Breakdown Card (O(1) Scalable for 100..100M+ Members):
 * Transparently visualizes the 10 simulated audience segments without creating millions of docs.
 */
@Composable
fun CommunityAudienceCohortsCard(
    community: Community,
    posts: List<CommunityPost>
) {
    val nowMs = remember(posts.size, community.lastEngagementTickEpochMs) { System.currentTimeMillis() }
    val health = remember(community, posts) {
        LivingCommunityEngine.computeCommunityHealth(community, posts, 0, nowMs)
    }
    val cohorts = remember(community.effectiveSimulatedMemberCount, health) {
        LivingCommunityEngine.computeAudienceCohorts(community.effectiveSimulatedMemberCount, health, nowMs)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_audience_cohorts_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = FameAmber)
                Column {
                    Text("Living Audience Cohorts (Simulated)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Daily Active: ${formatCompactCount(cohorts.dailyActiveMembers)} • Online Now: ${formatCompactCount(cohorts.onlineNowMembers)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = FameEmerald,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            val total = cohorts.totalSimulatedMembers.coerceAtLeast(1L)
            LivingCommunityEngine.AudienceSegment.entries.forEach { seg ->
                val count = cohorts.segmentCounts[seg] ?: 0L
                val frac = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(seg.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${formatCompactCount(count)} (${(frac * 100f).toInt()}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}
