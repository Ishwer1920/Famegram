package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatRelativeTime
import com.example.engine.CelebrityCatalog
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.ContactRole
import com.example.model.DirectoryPersona
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandMagenta
import com.example.viewmodel.AiChatUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectMessagesInboxScreen(
    threads: List<ChatThread>,
    onBack: () -> Unit,
    onOpenChat: (DirectoryPersona) -> Unit
) {
    var roleFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Celebrities", "Brands", "Influencers", "Friends & Fans")

    val threadsById = remember(threads) { threads.associateBy { it.contactId } }

    val contacts = remember(roleFilter, threads) {
        val filtered = CelebrityCatalog.DIRECTORY.filter { p ->
            when (roleFilter) {
                "Celebrities" -> p.role == ContactRole.CELEBRITY
                "Brands" -> p.role == ContactRole.BRAND
                "Influencers" -> p.role == ContactRole.INFLUENCER
                "Friends & Fans" -> p.role == ContactRole.FRIEND || p.role == ContactRole.FAN
                else -> true
            }
        }
        // Sort active conversations first, then celebrities/community
        filtered.sortedByDescending { p ->
            threadsById[p.id]?.updatedAt?.seconds ?: 0L
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("AI Direct Messages", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("dm_inbox_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { chip ->
                FilterChip(
                    selected = roleFilter == chip,
                    onClick = { roleFilter = chip },
                    label = { Text(chip) }
                )
            }
        }

        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            FictionalSimulationBadge(
                text = "AI-powered fictional conversations • Celebrities are simulated personas"
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(contacts, key = { it.id }) { persona ->
                val thread = threadsById[persona.id]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenChat(persona) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("dm_thread_${persona.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CreatorAvatar(
                        initials = persona.initials,
                        colorHex = persona.avatarColorHex,
                        accentHex = persona.accentColorHex,
                        size = 52.dp,
                        showStoryRing = thread != null && thread.unreadCount > 0L
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = persona.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (persona.verifiedSimulated) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadgeIcon(size = 15.dp)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (persona.role == ContactRole.CELEBRITY) "SIM CELEB" else persona.role.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandCoral,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = thread?.lastMessage ?: "Tap to start AI chat with @${persona.handle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        if (thread != null) {
                            Text(
                                text = formatRelativeTime(thread.updatedAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (thread.unreadCount > 0L) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(BrandCoral),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = thread.unreadCount.toString(),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectMessageRoomScreen(
    persona: DirectoryPersona,
    thread: ChatThread?,
    messages: List<ChatMessage>,
    aiState: AiChatUiState,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRetryFailed: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val relationshipLevel = thread?.relationshipLevel ?: 15L

    val quickPrompts = remember(persona.role) {
        when (persona.role) {
            ContactRole.CELEBRITY -> listOf(
                "Any tips for hitting 1M followers?",
                "Would you ever do a collab reel?",
                "What keeps you consistent every day?"
            )
            ContactRole.BRAND -> listOf(
                "I'd love to pitch a Reel sponsorship!",
                "What follower tier unlocks luxury deals?",
                "Check out my recent engagement stats!"
            )
            ContactRole.INFLUENCER -> listOf(
                "Let's collaborate on a trending Reel!",
                "Which audio is blowing up right now?",
                "Rate my creator growth strategy!"
            )
            else -> listOf(
                "What did you think of my latest post?",
                "I'm aiming for 10K followers next!",
                "Any viral content ideas?"
            )
        }
    }

    LaunchedEffect(messages.size, aiState.streamingText) {
        val target = (messages.size + if (aiState.isStreaming) 1 else 0).coerceAtLeast(0)
        if (target > 0) {
            listState.animateScrollToItem(target - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CreatorAvatar(
                        initials = persona.initials,
                        colorHex = persona.avatarColorHex,
                        accentHex = persona.accentColorHex,
                        size = 36.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = persona.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (persona.verifiedSimulated) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadgeIcon(size = 15.dp)
                            }
                        }
                        Text(
                            text = "@${persona.handle} • Relationship Lv $relationshipLevel/100",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_room_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        // Relationship meter & Fictional Celebrity Disclosure
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (persona.role == ContactRole.CELEBRITY) {
                FictionalSimulationBadge(
                    text = "Fictional AI Simulation — Not a real conversation with ${persona.name}"
                )
            }
            LinearProgressIndicator(
                progress = { (relationshipLevel / 100f).coerceIn(0f, 1f) },
                color = BrandCoral,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
            )
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isPlayer = msg.sender == "PLAYER"
                ChatBubble(text = msg.text, isPlayer = isPlayer)
            }

            if (aiState.isStreaming) {
                item(key = "streaming_bubble") {
                    ChatBubble(
                        text = aiState.streamingText.ifBlank { "${persona.handle} is typing..." },
                        isPlayer = false,
                        isStreaming = true
                    )
                }
            }

            if (aiState.errorMessage != null) {
                item(key = "ai_error_card") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = aiState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            val retryText = aiState.lastFailedMessage
                            if (retryText != null) {
                                IconButton(
                                    onClick = { onRetryFailed(retryText) },
                                    modifier = Modifier.testTag("chat_retry_button")
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Retry AI reply",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Reply Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                FilterChip(
                    selected = false,
                    onClick = {
                        if (!aiState.isStreaming) onSendMessage(prompt)
                    },
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(500) },
                placeholder = { Text("Message @${persona.handle}...") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )
            Button(
                onClick = {
                    if (draft.isNotBlank() && !aiState.isStreaming) {
                        val toSend = draft
                        draft = ""
                        onSendMessage(toSend)
                    }
                },
                enabled = draft.isNotBlank() && !aiState.isStreaming,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_button")
            ) {
                if (aiState.isStreaming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    text: String,
    isPlayer: Boolean,
    isStreaming: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isPlayer) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isPlayer) 18.dp else 4.dp,
                bottomEnd = if (isPlayer) 4.dp else 18.dp
            ),
            color = if (isPlayer) BrandMagenta else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isPlayer) Color.White else MaterialTheme.colorScheme.onSurface
                )
                if (isStreaming) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "AI live response...",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandCoral
                    )
                }
            }
        }
    }
}
