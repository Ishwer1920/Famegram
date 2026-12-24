package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatRelativeTime
import com.example.data.LocalInboxThread
import com.example.data.LocalNotificationItem
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.theme.AmplifyIceBlue
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandInstagramBlue
import com.example.ui.theme.CrystalLossCoral
import com.example.ui.theme.EchoViolet
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.SparkAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalNotificationsScreen(
    notifications: List<LocalNotificationItem>,
    onMarkAllRead: () -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Growth", "Backlash", "Business", "Live", "Social")
    val filtered = remember(notifications, selectedCategory) {
        if (selectedCategory == "All") notifications
        else notifications.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    BackHandler(onBack = onBack)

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
                title = { Text("Notifications", fontWeight = FontWeight.Black, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("notifications_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Pulse")
                    }
                },
                actions = {
                    if (notifications.isNotEmpty()) {
                        TextButton(onClick = onMarkAllRead) {
                            Text("Read all", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onClearAll) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear notifications")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val selected = cat == selectedCategory
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = cat,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Text("No notifications yet", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "Your real growth spikes, promotions, business updates, live crowds, and backlash alerts will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val (icon, tint) = when (item.category) {
                            "Backlash" -> Icons.Rounded.WarningAmber to CrystalLossCoral
                            "Business" -> Icons.Rounded.Campaign to BrandGold
                            "Live" -> Icons.Rounded.LiveTv to PrismRoseTint
                            "Social" -> Icons.Rounded.MailOutline to EchoViolet
                            else -> Icons.Rounded.Bolt to BrandEmerald
                        }
                        LiquidGlassCard(
                            variant = if (item.read) GlassVariant.SETTINGS else GlassVariant.PREMIUM,
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(tint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(item.title, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Text(
                                            text = formatRelativeTime(item.timestampEpochMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = item.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val PrismRoseTint = Color(0xFFFB7185)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalInboxScreen(
    threads: List<LocalInboxThread>,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onSendReply: (threadId: String, text: String) -> Unit,
    onBack: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Inbox, 1 = Requests
    var openedThreadId by remember { mutableStateOf<String?>(null) }
    var draftMessage by remember { mutableStateOf("") }

    val openedThread = remember(threads, openedThreadId) {
        threads.firstOrNull { it.id == openedThreadId }
    }

    val acceptedThreads = remember(threads) { threads.filter { !it.isRequest } }
    val celebrityRequests = remember(threads) { threads.filter { it.isRequest && it.isVerified } }
    val fanRequests = remember(threads) { threads.filter { it.isRequest && !it.isVerified } }

    BackHandler {
        if (openedThreadId != null) openedThreadId = null else onBack()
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
                    if (openedThread != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(openedThread.displayName, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            if (openedThread.isVerified) {
                                Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = BrandInstagramBlue, modifier = Modifier.size(16.dp))
                            }
                        }
                    } else {
                        Text("Inbox", fontWeight = FontWeight.Black, fontSize = 20.sp)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { if (openedThreadId != null) openedThreadId = null else onBack() },
                        modifier = Modifier.testTag("inbox_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (openedThread != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                if (openedThread.isRequest) {
                    Surface(
                        color = SparkAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, SparkAmber.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (openedThread.isVerified) "Celebrity / Verified Request" else "Fan Message Request",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                Text(
                                    text = "Accept to move this chat into your Inbox.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        onDeclineRequest(openedThread.id)
                                        openedThreadId = null
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("Decline", fontSize = 11.sp, color = CrystalLossCoral)
                                }
                                Button(
                                    onClick = { onAcceptRequest(openedThread.id) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("Accept", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(openedThread.messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isFromPlayer) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (msg.isFromPlayer) AmplifyIceBlue.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, if (msg.isFromPlayer) AmplifyIceBlue.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                                    Text(msg.text, fontSize = 14.sp)
                                    Text(
                                        text = formatRelativeTime(msg.timestampEpochMs),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftMessage,
                        onValueChange = { draftMessage = it },
                        placeholder = { Text("Reply to @${openedThread.handle}…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = draftMessage.trim()
                            if (clean.isNotEmpty()) {
                                if (openedThread.isRequest) onAcceptRequest(openedThread.id)
                                onSendReply(openedThread.id, clean)
                                draftMessage = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = AmplifyIceBlue)
                    }
                }
            }
        } else {
            val reqCount = celebrityRequests.size + fanRequests.size
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    GlassSegmentedControl(
                        options = listOf(
                            "Inbox (${acceptedThreads.size})",
                            "Requests ($reqCount)"
                        ),
                        selectedIndex = activeTab,
                        onSelect = { activeTab = it },
                        testTagPrefix = "inbox_tab"
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeTab == 0) {
                        if (acceptedThreads.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.MailOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                                        Text("Your Inbox is empty", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text(
                                            "You haven't messaged anyone yet. Check Requests to accept DMs from Verified Creators or Fans.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(acceptedThreads, key = { it.id }) { t ->
                                ThreadRowCard(thread = t, onClick = { openedThreadId = t.id })
                            }
                        }
                    } else {
                        // Separate Verified Celebrities vs Fans
                        item {
                            Text(
                                text = "VERIFIED & CELEBRITIES (${celebrityRequests.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandInstagramBlue,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                        }
                        if (celebrityRequests.isEmpty()) {
                            item {
                                Text(
                                    "No verified creator requests yet. Grow your Connections to attract blue-tick collaborations.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(celebrityRequests, key = { it.id }) { t ->
                                ThreadRowCard(thread = t, onClick = { openedThreadId = t.id })
                            }
                        }

                        item { Spacer(Modifier.height(6.dp)) }
                        item {
                            Text(
                                text = "FAN REQUESTS (${fanRequests.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = EchoViolet,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                        }
                        if (fanRequests.isEmpty()) {
                            item {
                                Text(
                                    "No fan message requests yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(fanRequests, key = { it.id }) { t ->
                                ThreadRowCard(thread = t, onClick = { openedThreadId = t.id })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreadRowCard(
    thread: LocalInboxThread,
    onClick: () -> Unit
) {
    val lastMsg = thread.messages.lastOrNull()
    val initials = thread.displayName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "FG" }
    val bgColor = runCatching { Color(android.graphics.Color.parseColor(thread.avatarColorHex)) }.getOrDefault(AmplifyIceBlue)

    LiquidGlassCard(
        variant = GlassVariant.SETTINGS,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.testTag("inbox_thread_${thread.id}")
    ) {
        Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(bgColor.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(initials, fontWeight = FontWeight.Black, color = Color.White, fontSize = 14.sp)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(thread.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (thread.isVerified) {
                            Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = BrandInstagramBlue, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(
                        text = lastMsg?.text ?: "@${thread.handle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (lastMsg != null) {
                    Text(
                        text = formatRelativeTime(lastMsg.timestampEpochMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
