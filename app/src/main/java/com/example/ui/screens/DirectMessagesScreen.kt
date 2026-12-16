package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Forward
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.copyPickedMediaToAppStorage
import com.example.core.formatClockTime
import com.example.core.formatRelativeTime
import com.example.engine.AvatarCatalog
import com.example.engine.CelebrityCatalog
import com.example.engine.ModerationEngine
import com.example.engine.QuotaAction
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.BrandSponsorship
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.CollaborationInvite
import com.example.model.ContactRole
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.ExoReelPlayer
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.MediaArtwork
import com.example.ui.components.VerifiedBadgeIcon
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableLongStateOf
import com.example.model.GroupChatThread
import com.example.ui.components.LiveAudioWaveformIndicator
import com.example.ui.components.VoiceNoteController
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandLiveRed
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.ChatSentCoral
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.navigation.DmInboxPreservedState
import com.example.viewmodel.AiChatUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class ChatGlassTheme(val label: String, val accent: Color) {
    EDITORIAL("Editorial", ChatSentCoral),
    AURORA("Aurora", Color(0xFF4CC9F0)),
    ROSE_GLASS("Rose Glass", Color(0xFFE05297)),
    OBSIDIAN_GOLD("Gold", BrandGold)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectMessagesInboxScreen(
    profile: PlayerProfile = PlayerProfile(),
    threads: List<ChatThread>,
    groupChats: List<GroupChatThread> = emptyList(),
    onBack: () -> Unit,
    onOpenChat: (DirectoryPersona) -> Unit,
    onOpenGroupChat: (GroupChatThread) -> Unit = {},
    onCreateGroupChat: (name: String, members: List<DirectoryPersona>) -> Unit = { _, _ -> },
    onOpenCallHistory: () -> Unit = {},
    onTogglePin: (String, Boolean) -> Unit = { _, _ -> },
    onToggleArchive: (String, Boolean) -> Unit = { _, _ -> },
    onOpenPremium: () -> Unit = {},
    pendingCollabs: List<CollaborationInvite> = emptyList(),
    pendingSponsorships: List<BrandSponsorship> = emptyList(),
    onAcceptCollab: (CollaborationInvite) -> Unit = {},
    onAcceptSponsorship: (BrandSponsorship) -> Unit = {},
    onNegotiateSponsorship: (BrandSponsorship) -> Unit = {},
    onAcceptRequest: (DirectoryPersona) -> Unit = {},
    onDeclineRequest: (String) -> Unit = {},
    onBlockContact: (String, String) -> Unit = { _, _ -> },
    embeddedInFeed: Boolean = false,
    preservedState: DmInboxPreservedState = DmInboxPreservedState(),
    onPreservedStateChanged: (DmInboxPreservedState) -> Unit = {}
) {
    var roleFilter by remember { mutableStateOf(preservedState.roleFilter) }
    var searchQuery by remember { mutableStateOf(preservedState.searchQuery) }
    var showNewMessageSheet by remember { mutableStateOf(false) }
    var showCreateGroupSheet by remember { mutableStateOf(false) }

    LaunchedEffect(roleFilter, searchQuery) {
        onPreservedStateChanged(
            preservedState.copy(
                roleFilter = roleFilter,
                searchQuery = searchQuery
            )
        )
    }

    val filters = listOf(
        "All", "Groups", "Admin AI", "Pinned", "Requests", "VIP & Celebs", "Influencers",
        "Rivals", "Brands", "Friends & Fans", "New & Followers", "Archived"
    )

    val threadsById = remember(threads) { threads.associateBy { it.contactId } }
    val dmQuota = remember(
        profile.isPremium,
        profile.subscriptionTier,
        profile.premiumSubscriptionStatus,
        profile.premiumExpiresAtEpochMs,
        profile.quotaDmTimestamps
    ) {
        QuotaAndLoyaltyEngine.evaluateForProfile(QuotaAction.DIRECT_MESSAGE, profile.quotaDmTimestamps, profile)
    }

    val trustedRoles = remember { setOf(ContactRole.ADMIN, ContactRole.BEST_FRIEND, ContactRole.FRIEND) }
    val blockedSet = remember(profile.blockedAccountIds) { profile.blockedAccountIds.toSet() }
    val followedSet = remember(profile.followingIds) { profile.followingIds.toSet() }

    fun isPendingRequest(p: DirectoryPersona, thread: ChatThread?): Boolean {
        if (thread?.archived == true) return false
        if (p.role in trustedRoles) return false
        if (thread != null) return thread.isRequest
        if (p.id in followedSet || p.role == ContactRole.BRAND) return false
        return true
    }

    val pendingRequestCount = remember(threads, profile.blockedAccountIds, profile.followingIds) {
        CelebrityCatalog.DIRECTORY.count { p ->
            p.id !in blockedSet && isPendingRequest(p, threadsById[p.id])
        }
    }

    val contacts = remember(roleFilter, searchQuery, threads, profile.blockedAccountIds, profile.followingIds) {
        val q = searchQuery.trim().lowercase()
        val filtered = CelebrityCatalog.DIRECTORY
            .filter { it.id !in blockedSet }
            .filter { p ->
                val thread = threadsById[p.id]
                val isArchived = thread?.archived == true
                val pendingReq = isPendingRequest(p, thread)
                val roleMatch = when (roleFilter) {
                    "Admin AI" -> p.role == ContactRole.ADMIN && !isArchived
                    "Pinned" -> thread?.pinned == true && !isArchived && !pendingReq
                    "Requests" -> pendingReq && !isArchived
                    "Archived" -> isArchived
                    "VIP & Celebs" -> (p.role == ContactRole.CELEBRITY || p.role == ContactRole.VIP) && !isArchived && !pendingReq
                    "Influencers" -> p.role == ContactRole.INFLUENCER && !isArchived && !pendingReq
                    "Rivals" -> p.role == ContactRole.RIVAL && !isArchived && !pendingReq
                    "Brands" -> p.role == ContactRole.BRAND && !isArchived
                    "Friends & Fans" -> (p.role == ContactRole.BEST_FRIEND || p.role == ContactRole.FRIEND || p.role == ContactRole.FAN) && !isArchived && !pendingReq
                    "New & Followers" -> (p.role == ContactRole.STRANGER || p.role == ContactRole.REGULAR_FOLLOWER) && !isArchived && !pendingReq
                    else -> !isArchived && !pendingReq
                }
                val queryMatch = q.isEmpty() ||
                    p.name.lowercase().contains(q) ||
                    p.handle.lowercase().contains(q) ||
                    p.role.label.lowercase().contains(q) ||
                    (thread?.lastMessage?.lowercase()?.contains(q) == true)
                roleMatch && queryMatch
            }
        filtered.sortedWith(
            compareByDescending<DirectoryPersona> { threadsById[it.id]?.pinned == true }
                .thenByDescending { threadsById[it.id]?.updatedAt?.seconds ?: 0L }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!embeddedInFeed) {
            TopAppBar(
                title = { Text("Chats", fontWeight = FontWeight.Black, fontSize = 22.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("dm_inbox_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (dmQuota.isUnlimited) BrandGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (dmQuota.remaining == 0) ChatSentCoral else BrandAmber.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clickable(onClick = onOpenPremium)
                    ) {
                        Text(
                            text = if (dmQuota.isUnlimited) "VIP ∞" else "${dmQuota.remaining}/${dmQuota.limit} DMs",
                            color = if (dmQuota.isUnlimited) BrandGold else if (dmQuota.remaining == 0) ChatSentCoral else MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenCallHistory,
                        modifier = Modifier.testTag("dm_call_history_button")
                    ) {
                        Icon(Icons.Default.History, contentDescription = "Call history")
                    }
                    IconButton(
                        onClick = { showCreateGroupSheet = true },
                        modifier = Modifier.testTag("dm_create_group_button")
                    ) {
                        Icon(Icons.Default.GroupAdd, contentDescription = "Create group chat", tint = BrandAmber)
                    }
                    IconButton(
                        onClick = { showNewMessageSheet = true },
                        modifier = Modifier.testTag("dm_new_message_button")
                    ) {
                        Icon(Icons.Default.AddComment, contentDescription = "New message", tint = ChatSentCoral)
                    }
                }
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Messages",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${threads.size} active conversations • AI & creator chats",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (dmQuota.isUnlimited) BrandGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (dmQuota.remaining == 0) ChatSentCoral else BrandAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.clickable(onClick = onOpenPremium)
                    ) {
                        Text(
                            text = if (dmQuota.isUnlimited) "VIP ∞" else "${dmQuota.remaining}/${dmQuota.limit}",
                            color = if (dmQuota.isUnlimited) BrandGold else if (dmQuota.remaining == 0) ChatSentCoral else MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onOpenCallHistory, modifier = Modifier.testTag("dm_call_history_button")) {
                        Icon(Icons.Default.History, contentDescription = "Call history")
                    }
                    IconButton(onClick = { showCreateGroupSheet = true }, modifier = Modifier.testTag("dm_create_group_button")) {
                        Icon(Icons.Default.GroupAdd, contentDescription = "Create group chat", tint = BrandAmber)
                    }
                    IconButton(onClick = { showNewMessageSheet = true }, modifier = Modifier.testTag("dm_new_message_button")) {
                        Icon(Icons.Default.AddComment, contentDescription = "New message", tint = ChatSentCoral)
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("dm_search_input")
        )

        // Instagram-Style "Active Now & Notes" Horizontal Circular Avatar Strip
        if (searchQuery.isBlank() && roleFilter != "Archived") {
            val activeCreators = remember(profile.blockedAccountIds) {
                CelebrityCatalog.DIRECTORY
                    .filter { it.id !in profile.blockedAccountIds }
                    .take(10)
            }
            val noteSnippets = remember {
                listOf("Editing reel 🎬", "Live soon 🔴", "In studio 🎧", "New drop ✨", "Collab?", "Coffee run ☕", "On set 📸", "Q&A tonight", "Vibe check", "Writing ✍️")
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.testTag("dm_active_notes_strip")
            ) {
                item(key = "your_dm_note") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable { showNewMessageSheet = true }
                    ) {
                        Box(contentAlignment = Alignment.TopCenter) {
                            Box(modifier = Modifier.padding(top = 14.dp)) {
                                CreatorAvatar(
                                    initials = profile.displayName.take(2).ifBlank { "FG" },
                                    mediaKey = profile.avatarPreset,
                                    size = 58.dp
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 2.dp
                            ) {
                                Text(
                                    text = "Note...",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Your note",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                items(activeCreators.indices.toList(), key = { "active_note_${activeCreators[it].id}" }) { idx ->
                    val creator = activeCreators[idx]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable { onOpenChat(creator) }
                    ) {
                        Box(contentAlignment = Alignment.TopCenter) {
                            Box(modifier = Modifier.padding(top = 14.dp)) {
                                CreatorAvatar(
                                    initials = creator.initials,
                                    colorHex = creator.avatarColorHex,
                                    accentHex = creator.accentColorHex,
                                    mediaKey = AvatarCatalog.avatarKeyForPersona(creator.id, creator.name, creator.niche),
                                    size = 58.dp
                                )
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.background)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(BrandEmerald)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                shadowElevation = 2.dp
                            ) {
                                Text(
                                    text = noteSnippets[idx % noteSnippets.size],
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = creator.name.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { chip ->
                val chipLabel = if (chip == "Requests" && pendingRequestCount > 0) {
                    "Requests ($pendingRequestCount)"
                } else {
                    chip
                }
                FilterChip(
                    selected = roleFilter == chip,
                    onClick = { roleFilter = chip },
                    label = {
                        Text(
                            chipLabel,
                            fontWeight = if (roleFilter == chip) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = if (chip == "Requests") Modifier.testTag("dm_filter_requests") else Modifier
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = if (embeddedInFeed) 108.dp else 96.dp)
        ) {
            val openCollabs = pendingCollabs.filter { it.status == "INVITED" }
            val openDeals = pendingSponsorships.filter { it.status == "OFFERED" }
            if (roleFilter in listOf("All", "Brands", "Influencers", "Requests") && (openCollabs.isNotEmpty() || openDeals.isNotEmpty())) {
                item(key = "dm_collabs_and_deals_strip") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Creator Collabs & Brand Deals",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("dm_collabs_deals_row")
                        ) {
                            items(openCollabs, key = { "collab_${it.id}" }) { invite ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .width(248.dp)
                                        .testTag("dm_collab_card_${invite.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "COLLAB INVITE • @${invite.partnerHandle}",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = invite.title.ifBlank { "${invite.partnerName} Collab" },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "+${invite.followerBoost} followers • +${invite.rewardCoins} coins",
                                            color = BrandEmerald,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Button(
                                            onClick = { onAcceptCollab(invite) },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("dm_accept_collab_${invite.id}")
                                        ) {
                                            Text("Accept Collab", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            items(openDeals, key = { "deal_${it.id}" }) { deal ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .width(260.dp)
                                        .testTag("dm_deal_card_${deal.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "BRAND OFFER • ${deal.brandName.uppercase()}",
                                            color = BrandAmber,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = deal.campaignTitle.ifBlank { deal.brandName },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${deal.rewardCoins} coins • ${deal.requiredPosts}x ${deal.deliverableType}",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 12.sp
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = { onNegotiateSponsorship(deal) },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("dm_negotiate_deal_${deal.id}")
                                            ) {
                                                Text("+25%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = { onAcceptSponsorship(deal) },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .testTag("dm_accept_deal_${deal.id}")
                                            ) {
                                                Text("Accept", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
            if (roleFilter == "Groups" || (roleFilter == "All" && groupChats.isNotEmpty())) {
                items(groupChats, key = { "grp_${it.id}" }) { group ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenGroupChat(group) }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("dm_group_${group.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = BrandAmber.copy(alpha = 0.2f),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(26.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${group.memberIds.size + 1} members • ${group.lastMessage.ifBlank { "Tap to open group chat" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
            if (roleFilter != "Groups") {
            items(contacts, key = { it.id }) { persona ->
                val thread = threadsById[persona.id]
                val tier = QuotaAndLoyaltyEngine.tierForScore(thread?.relationshipLevel ?: 15L)
                var rowMenuOpen by remember { mutableStateOf(false) }

                val hasUnread = thread != null && thread.unreadCount > 0L
                val personaAvatarKey = remember(persona.id, persona.name, persona.niche) {
                    AvatarCatalog.avatarKeyForPersona(persona.id, persona.name, persona.niche)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenChat(persona) }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("dm_thread_${persona.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        CreatorAvatar(
                            initials = persona.initials,
                            colorHex = persona.avatarColorHex,
                            accentHex = persona.accentColorHex,
                            mediaKey = personaAvatarKey,
                            size = 56.dp,
                            showStoryRing = hasUnread
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(BrandEmerald)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (thread?.pinned == true) {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = "Pinned",
                                    tint = BrandAmber,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = persona.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (hasUnread) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (persona.verifiedSimulated) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadgeIcon(size = 14.dp)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = tier.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = thread?.lastMessage ?: "${persona.role.label} • Tap to chat",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (thread != null) {
                                Text(
                                    text = "· ${formatRelativeTime(thread.updatedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasUnread) ChatSentCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    val rowIsPendingRequest = isPendingRequest(persona, thread)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (rowIsPendingRequest) {
                            Surface(
                                onClick = { onAcceptRequest(persona) },
                                shape = RoundedCornerShape(50),
                                color = BrandEmerald.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dm_accept_req_${persona.id}")
                            ) {
                                Text(
                                    text = "Accept",
                                    color = BrandEmerald,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                onClick = { onDeclineRequest(persona.id) },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dm_decline_req_${persona.id}")
                            ) {
                                Text(
                                    text = "Decline",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        } else if (hasUnread && thread != null) {
                            Surface(
                                shape = CircleShape,
                                color = ChatSentCoral
                            ) {
                                Text(
                                    text = if (thread.unreadCount > 99) "99+" else thread.unreadCount.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { rowMenuOpen = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = "Thread actions",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(expanded = rowMenuOpen, onDismissRequest = { rowMenuOpen = false }) {
                                if (rowIsPendingRequest) {
                                    DropdownMenuItem(
                                        text = { Text("Accept Message Request", color = BrandEmerald) },
                                        leadingIcon = { Icon(Icons.Default.DoneAll, contentDescription = null, tint = BrandEmerald) },
                                        onClick = {
                                            rowMenuOpen = false
                                            onAcceptRequest(persona)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Decline Request") },
                                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                        onClick = {
                                            rowMenuOpen = false
                                            onDeclineRequest(persona.id)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(if (thread?.pinned == true) "Unpin Chat" else "Pin to Top") },
                                    leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                    onClick = {
                                        rowMenuOpen = false
                                        onTogglePin(persona.id, thread?.pinned != true)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (thread?.archived == true) "Unarchive" else "Archive Chat") },
                                    leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null) },
                                    onClick = {
                                        rowMenuOpen = false
                                        onToggleArchive(persona.id, thread?.archived != true)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Block @${persona.handle}", color = BrandLiveRed) },
                                    leadingIcon = { Icon(Icons.Default.Close, contentDescription = null, tint = BrandLiveRed) },
                                    onClick = {
                                        rowMenuOpen = false
                                        onBlockContact(persona.id, persona.handle)
                                    }
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

    // Create Group Chat Modal Sheet
    if (showCreateGroupSheet) {
        var groupNameDraft by remember { mutableStateOf("") }
        var selectedMembers by remember { mutableStateOf<List<DirectoryPersona>>(emptyList()) }
        ModalBottomSheet(onDismissRequest = { showCreateGroupSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Create Group Chat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = groupNameDraft,
                    onValueChange = { groupNameDraft = it.take(40) },
                    label = { Text("Group Name (e.g., Collab Squad)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_group_name_input")
                )
                Text("Select Participants (${selectedMembers.size} selected)", style = MaterialTheme.typography.labelLarge)
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(CelebrityCatalog.DIRECTORY.take(14), key = { "gpick_${it.id}" }) { p ->
                        val picked = selectedMembers.any { it.id == p.id }
                        Surface(
                            onClick = {
                                selectedMembers = if (picked) selectedMembers.filterNot { it.id == p.id } else (selectedMembers + p).take(6)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (picked) BrandAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (picked) BrandAmber else Color.Transparent)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${p.name} (@${p.handle})", fontWeight = FontWeight.Medium)
                                Text(if (picked) "Added ✓" else "Add", color = BrandAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        onCreateGroupChat(groupNameDraft, selectedMembers)
                        showCreateGroupSheet = false
                    },
                    enabled = selectedMembers.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_group_confirm_btn")
                ) {
                    Text("Create Group (${selectedMembers.size + 1} Members)")
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    // New Message Contact Picker Modal Sheet
    if (showNewMessageSheet) {
        var pickerQuery by remember { mutableStateOf("") }
        val pickerList = remember(pickerQuery, profile.blockedAccountIds) {
            val q = pickerQuery.trim().lowercase()
            CelebrityCatalog.DIRECTORY
                .filter { it.id !in profile.blockedAccountIds }
                .filter {
                    q.isEmpty() || it.name.lowercase().contains(q) ||
                        it.handle.lowercase().contains(q) ||
                        it.role.label.lowercase().contains(q)
                }
        }
        ModalBottomSheet(onDismissRequest = { showNewMessageSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text("New Direct Message", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    placeholder = { Text("Find any AI creator, VIP, or brand...") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(pickerList, key = { "pick_${it.id}" }) { persona ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showNewMessageSheet = false
                                    onOpenChat(persona)
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CreatorAvatar(
                                initials = persona.initials,
                                colorHex = persona.avatarColorHex,
                                accentHex = persona.accentColorHex,
                                mediaKey = AvatarCatalog.avatarKeyForPersona(persona.id, persona.name, persona.niche),
                                size = 44.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(persona.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "@${persona.handle} • ${persona.role.label}",
                                    fontSize = 12.sp,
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DirectMessageRoomScreen(
    persona: DirectoryPersona,
    thread: ChatThread?,
    messages: List<ChatMessage>,
    aiState: AiChatUiState,
    onBack: () -> Unit,
    onSendMessage: (text: String, messageType: String, mediaUri: String, replyToText: String, voiceDurationSec: Long) -> Unit,
    onRetryFailed: (String) -> Unit,
    onReactMessage: (messageId: String, emoji: String) -> Unit = { _, _ -> },
    onEditMessage: (messageId: String, newText: String) -> Unit = { _, _ -> },
    onDeleteMessage: (messageId: String) -> Unit = {},
    onStartVoiceCall: () -> Unit = {},
    onStartVideoCall: () -> Unit = {},
    onForwardMessageTo: (DirectoryPersona, String) -> Unit = { _, _ -> },
    onSubmitModerationAppeal: (ChatThread, String) -> Unit = { _, _ -> },
    onAcceptRequest: () -> Unit = {},
    onDeclineRequest: () -> Unit = {},
    onBlockContact: () -> Unit = {}
) {
    var draft by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf(false) }
    var messageSearchQuery by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ChatMessage?>(null) }
    var actionTargetMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardTargetText by remember { mutableStateOf<String?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editDraft by remember { mutableStateOf("") }
    var showSharedMediaSheet by remember { mutableStateOf(false) }
    var fullScreenMediaMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var showAppealDialog by remember { mutableStateOf(false) }
    var appealReasonDraft by remember { mutableStateOf("") }
    var chatTheme by remember(persona.id) { mutableStateOf(ChatGlassTheme.EDITORIAL) }
    var pinnedMessageId by remember(persona.id) { mutableStateOf<String?>(null) }
    val pinnedMessage = remember(messages, pinnedMessageId) {
        pinnedMessageId?.let { pid -> messages.firstOrNull { it.id == pid && !it.deleted } }
    }
    val isConversationBlocked = remember(thread?.moderationBlocked, thread?.warningCount) {
        ModerationEngine.isConversationBlocked(thread)
    }

    val listState = rememberLazyListState()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // Real Android MediaRecorder / MediaPlayer Voice Note Controller
    val voiceController = remember(context) { VoiceNoteController(context) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var voiceRecordingSeconds by remember { mutableLongStateOf(0L) }
    var pendingVoiceClip by remember { mutableStateOf<Pair<String, Long>?>(null) }
    var playingVoiceMsgId by remember { mutableStateOf<String?>(null) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && voiceController.startRecording()) {
            isRecordingVoice = true
            voiceRecordingSeconds = 0L
        }
    }

    LaunchedEffect(isRecordingVoice) {
        while (isRecordingVoice) {
            delay(1_000L)
            voiceRecordingSeconds++
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceController.releaseAll() }
    }

    val relationshipLevel = thread?.relationshipLevel ?: 15L
    val tier = remember(relationshipLevel) { QuotaAndLoyaltyEngine.tierForScore(relationshipLevel) }

    val visibleMessages = remember(messages, messageSearchQuery) {
        val q = messageSearchQuery.trim().lowercase()
        if (q.isEmpty()) messages else messages.filter { it.text.lowercase().contains(q) }
    }

    val sharedMediaMessages = remember(messages) {
        messages.filter { !it.deleted && (it.messageType == "IMAGE" || it.messageType == "VIDEO") && it.mediaUri.isNotBlank() }
    }

    // Zero-permission Android Photo & Video Picker (Google Play compliant)
    val mediaAttachLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val isVideo = mime.startsWith("video/")
                val ext = if (isVideo) "mp4" else "jpg"
                val saved = copyPickedMediaToAppStorage(context, uri, ext)
                if (saved != null) {
                    val caption = if (isVideo) "Shared a video clip with you!" else "Shared a photo with you!"
                    val msgType = if (isVideo) "VIDEO" else "IMAGE"
                    onSendMessage(caption, msgType, saved, replyingTo?.text.orEmpty(), 0L)
                    replyingTo = null
                }
            }
        }
    }

    val quickPrompts = remember(persona.role) {
        when (persona.role) {
            ContactRole.CELEBRITY, ContactRole.VIP -> listOf(
                "Any tips for hitting 1M followers?",
                "Would you ever do a collab reel?",
                "What keeps your brand iconic?"
            )
            ContactRole.RIVAL -> listOf(
                "Watch my next Reel beat your reach!",
                "Respect the hustle—collab challenge?",
                "What's your secret retention hook?"
            )
            ContactRole.BEST_FRIEND -> listOf(
                "Bestie, rate my latest reel idea!",
                "Let's film a sunset collab tonight!",
                "Need honest feedback on my aesthetic!"
            )
            ContactRole.BRAND -> listOf(
                "I'd love to pitch a Reel sponsorship!",
                "What follower tier unlocks luxury deals?",
                "Check out my recent engagement stats!"
            )
            else -> listOf(
                "What did you think of my latest post?",
                "I'm aiming for 10K followers next!",
                "Any viral content ideas?"
            )
        }
    }

    LaunchedEffect(visibleMessages.size, aiState.streamingText) {
        val target = (visibleMessages.size + if (aiState.isStreaming) 1 else 0).coerceAtLeast(0)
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
                        size = 38.dp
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
                        val isPersonaTyping = aiState.isStreaming && (aiState.contactId == null || aiState.contactId == persona.id)
                        Text(
                            text = if (isPersonaTyping) "Typing..." else "${tier.title} • Loyalty $relationshipLevel/100",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPersonaTyping) ChatSentCoral else BrandAmber
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_room_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = onStartVoiceCall,
                    modifier = Modifier.testTag("chat_voice_call_button")
                ) {
                    Icon(Icons.Default.Call, contentDescription = "Voice call ${persona.name}")
                }
                IconButton(
                    onClick = onStartVideoCall,
                    modifier = Modifier.testTag("chat_video_call_button")
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = "Video call ${persona.name}")
                }
                IconButton(
                    onClick = { showSharedMediaSheet = true },
                    modifier = Modifier.testTag("chat_shared_media_button")
                ) {
                    Icon(Icons.Default.Collections, contentDescription = "Shared media gallery")
                }
                IconButton(onClick = {
                    searchMode = !searchMode
                    if (!searchMode) messageSearchQuery = ""
                }) {
                    Icon(Icons.Default.Search, contentDescription = "Search messages")
                }
            }
        )

        if (searchMode) {
            OutlinedTextField(
                value = messageSearchQuery,
                onValueChange = { messageSearchQuery = it },
                placeholder = { Text("Search in conversation...") },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // 6-Tier Loyalty Bar & AI Character Disclosure
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (persona.role == ContactRole.CELEBRITY || persona.role == ContactRole.VIP) {
                FictionalSimulationBadge(
                    text = "Fictional AI Simulation — Not a real conversation with ${persona.name}"
                )
            }
            LinearProgressIndicator(
                progress = { (relationshipLevel / 100f).coerceIn(0f, 1f) },
                color = ChatSentCoral,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
            )
            Text(
                text = "${persona.role.label} • ${tier.title} Perk: ${tier.description}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // Compact Liquid Glass Chat Theme & Quick Share Strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(ChatGlassTheme.entries, key = { "theme_${it.name}" }) { themeOpt ->
                    val selected = chatTheme == themeOpt
                    LiquidGlassPill(
                        accentColor = if (selected) themeOpt.accent else MaterialTheme.colorScheme.outline,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .clickable { chatTheme = themeOpt }
                            .testTag("chat_theme_${themeOpt.name.lowercase()}")
                    ) {
                        Text(
                            text = themeOpt.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) themeOpt.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                item(key = "quick_share_milestone") {
                    LiquidGlassPill(
                        accentColor = BrandEmerald,
                        modifier = Modifier
                            .clickable {
                                if (!aiState.isStreaming && !isConversationBlocked) {
                                    onSendMessage(
                                        "Just unlocked a new creator milestone on FameGram! Would love your reaction.",
                                        "TEXT",
                                        "",
                                        "",
                                        0L
                                    )
                                }
                            }
                            .testTag("chat_quick_share_milestone")
                    ) {
                        Text(
                            text = "Share Milestone",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandEmerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (pinnedMessage != null) {
                LiquidGlassSurface(
                    variant = GlassVariant.MESSAGING,
                    shape = RoundedCornerShape(14.dp),
                    accentColor = chatTheme.accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_pinned_message_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned message",
                            tint = chatTheme.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = pinnedMessage.text,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { pinnedMessageId = null },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Unpin", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
            if (thread?.isRequest == true) {
                LiquidGlassSurface(
                    variant = GlassVariant.MESSAGING,
                    shape = RoundedCornerShape(16.dp),
                    accentColor = BrandAmber,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_room_request_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "@${persona.handle} wants to message you",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "You haven't accepted this request yet. Accept to move this chat to your main inbox, or decline/block.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onAcceptRequest,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_room_accept_request_btn")
                            ) {
                                Text("Accept", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onDeclineRequest,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_room_decline_request_btn")
                            ) {
                                Text("Decline")
                            }
                            OutlinedButton(
                                onClick = onBlockContact,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BrandLiveRed.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("chat_room_block_request_btn")
                            ) {
                                Text("Block", color = BrandLiveRed)
                            }
                        }
                    }
                }
            }
        }

        // Messages List with Swipe-Right-to-Reply & Animated Arrivals
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(visibleMessages, key = { it.id }) { msg ->
                val isPlayer = msg.sender == "PLAYER"
                Box(modifier = Modifier.animateItem()) {
                    SwipeableChatBubble(
                        message = msg,
                        isPlayer = isPlayer,
                        bubbleAccent = chatTheme.accent,
                        isPlayingVoice = playingVoiceMsgId == msg.id,
                        onTogglePlayVoice = {
                            if (playingVoiceMsgId == msg.id) {
                                voiceController.stopPlayback()
                                playingVoiceMsgId = null
                            } else if (msg.mediaUri.isNotBlank()) {
                                playingVoiceMsgId = msg.id
                                voiceController.playVoiceNote(
                                    uriOrPath = msg.mediaUri,
                                    onCompleted = { playingVoiceMsgId = null },
                                    onError = { playingVoiceMsgId = null }
                                )
                            }
                        },
                        onOpenActions = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            actionTargetMessage = msg
                        },
                        onSwipeReply = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            replyingTo = msg
                        },
                        onOpenMedia = { fullScreenMediaMsg = msg }
                    )
                }
            }

            val matchesCurrentPersona = aiState.contactId == null || aiState.contactId == persona.id
            if (aiState.isStreaming && matchesCurrentPersona) {
                item(key = "streaming_bubble") {
                    if (aiState.streamingText.isBlank()) {
                        com.example.ui.motion.AiCreatorTypingIndicator(
                            creatorName = persona.name,
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("ai_creator_typing_indicator")
                        )
                    } else {
                        SwipeableChatBubble(
                            message = ChatMessage(
                                sender = "AI",
                                text = aiState.streamingText
                            ),
                            isPlayer = false,
                            isStreaming = true,
                            onOpenActions = {},
                            onSwipeReply = {},
                            onOpenMedia = {}
                        )
                    }
                }
            }

            if (aiState.moderationWarningBanner != null && matchesCurrentPersona && !isConversationBlocked) {
                item(key = "moderation_warning_banner") {
                    Surface(
                        color = BrandLiveRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, BrandLiveRed.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_moderation_warning_banner")
                    ) {
                        Text(
                            text = aiState.moderationWarningBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (aiState.errorMessage != null && matchesCurrentPersona) {
                item(key = "ai_error_card") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_ai_error_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = aiState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            val retryText = aiState.lastFailedMessage
                            if (retryText != null) {
                                TextButton(
                                    onClick = { onRetryFailed(retryText) },
                                    modifier = Modifier.testTag("chat_retry_button")
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Retry AI reply",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Retry",
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reply-To Banner
        val replyMsg = replyingTo
        if (replyMsg != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Replying to: ${replyMsg.text}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { replyingTo = null }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel reply", modifier = Modifier.size(16.dp))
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
                        if (!aiState.isStreaming) {
                            onSendMessage(prompt, "TEXT", "", replyingTo?.text.orEmpty(), 0L)
                            replyingTo = null
                        }
                    },
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Real Voice Note Recording or Preview Bar
        val previewClip = pendingVoiceClip
        if (isRecordingVoice) {
            Surface(
                color = BrandLiveRed.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, BrandLiveRed.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiveAudioWaveformIndicator(isActive = true, barColor = BrandLiveRed, barCount = 7)
                        Text("Recording ${voiceRecordingSeconds}s", color = BrandLiveRed, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            voiceController.cancelRecording()
                            isRecordingVoice = false
                        }) { Text("Cancel") }
                        Button(
                            onClick = {
                                val recorded = voiceController.stopRecording()
                                isRecordingVoice = false
                                pendingVoiceClip = recorded
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandLiveRed)
                        ) { Text("Stop", color = Color.White) }
                    }
                }
            }
        } else if (previewClip != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = {
                            if (playingVoiceMsgId == "preview") {
                                voiceController.stopPlayback()
                                playingVoiceMsgId = null
                            } else {
                                playingVoiceMsgId = "preview"
                                voiceController.playVoiceNote(
                                    uriOrPath = previewClip.first,
                                    onCompleted = { playingVoiceMsgId = null },
                                    onError = { playingVoiceMsgId = null }
                                )
                            }
                        }) {
                            Icon(
                                imageVector = if (playingVoiceMsgId == "preview") Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = "Preview voice message"
                            )
                        }
                        Text("Voice Note (${previewClip.second}s)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = {
                            voiceController.stopPlayback()
                            playingVoiceMsgId = null
                            pendingVoiceClip = null
                        }) { Text("Discard") }
                        Button(
                            onClick = {
                                voiceController.stopPlayback()
                                playingVoiceMsgId = null
                                onSendMessage(
                                    "Voice message (${previewClip.second}s)",
                                    "VOICE",
                                    previewClip.first,
                                    replyingTo?.text.orEmpty(),
                                    previewClip.second
                                )
                                pendingVoiceClip = null
                                replyingTo = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChatSentCoral)
                        ) { Text("Send", color = Color.White) }
                    }
                }
            }
        } else if (isConversationBlocked) {
            // Phase 9: Per-conversation moderation block (ONLY this chat is locked; other conversations remain open)
            Surface(
                color = BrandLiveRed.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, BrandLiveRed.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("chat_blocked_panel")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = ModerationEngine.WARNING_3_TEXT,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Only this conversation with ${persona.name} is blocked. All other conversations remain open. Appealing is completely free.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val appealStatus = thread?.appealStatus.orEmpty()
                    if (appealStatus == "PENDING") {
                        Text(
                            text = "Appeal Status: Under Review (submitted free of charge)",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandAmber,
                            fontWeight = FontWeight.Bold
                        )
                    } else if (thread != null) {
                        Button(
                            onClick = { showAppealDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ChatSentCoral),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_submit_appeal_button")
                        ) {
                            Text("Submit Free Appeal / Review", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (showAppealDialog && thread != null) {
                AlertDialog(
                    onDismissRequest = { showAppealDialog = false },
                    title = { Text("Request Conversation Review (Free)") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Explain why you believe this conversation block should be reviewed. Submitting an appeal is always free.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedTextField(
                                value = appealReasonDraft,
                                onValueChange = { appealReasonDraft = it.take(400) },
                                label = { Text("Your explanation") },
                                minLines = 3,
                                maxLines = 5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("appeal_reason_input")
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (appealReasonDraft.trim().length >= 5) {
                                    onSubmitModerationAppeal(thread, appealReasonDraft.trim())
                                    appealReasonDraft = ""
                                    showAppealDialog = false
                                }
                            },
                            enabled = appealReasonDraft.trim().length >= 5,
                            modifier = Modifier.testTag("appeal_submit_confirm")
                        ) {
                            Text("Submit Appeal")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAppealDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        } else {
            // Tactile Composer Bar (Photo & Video Picker + Real MediaRecorder Voice Note + Send)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        mediaAttachLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("chat_attach_media_button")
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = "Attach photo or video", tint = ChatSentCoral)
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(500) },
                    placeholder = { Text("Type a message...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (!aiState.isStreaming) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (ok) {
                                        if (voiceController.startRecording()) {
                                            isRecordingVoice = true
                                            voiceRecordingSeconds = 0L
                                        }
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("chat_voice_record_button")
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Record real voice message", tint = ChatSentCoral, modifier = Modifier.size(20.dp))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Button(
                    onClick = {
                        if (draft.isNotBlank() && !aiState.isStreaming) {
                            val toSend = draft
                            draft = ""
                            onSendMessage(toSend, "TEXT", "", replyingTo?.text.orEmpty(), 0L)
                            replyingTo = null
                        }
                    },
                    enabled = draft.isNotBlank() && !aiState.isStreaming,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ChatSentCoral),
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

    // Shared Media Gallery Sheet
    if (showSharedMediaSheet) {
        ModalBottomSheet(onDismissRequest = { showSharedMediaSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Shared Media (${sharedMediaMessages.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                if (sharedMediaMessages.isEmpty()) {
                    Text(
                        text = "No photos or videos shared in this chat yet. Tap the paperclip icon to send photos or clips!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                    ) {
                        items(sharedMediaMessages, key = { "media_${it.id}" }) { mediaMsg ->
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black)
                                    .clickable {
                                        showSharedMediaSheet = false
                                        fullScreenMediaMsg = mediaMsg
                                    }
                            ) {
                                MediaArtwork(
                                    mediaKey = mediaMsg.mediaUri,
                                    contentDescription = "Shared media",
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (mediaMsg.messageType == "VIDEO") {
                                    Icon(
                                        Icons.Default.PlayCircleFilled,
                                        contentDescription = "Video",
                                        tint = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(34.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    // Full-Screen Media Viewer with Swipe-Down to Close
    val viewerMsg = fullScreenMediaMsg
    if (viewerMsg != null) {
        var dismissDragY by remember { mutableFloatStateOf(0f) }
        Dialog(
            onDismissRequest = { fullScreenMediaMsg = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .offset { IntOffset(0, dismissDragY.roundToInt().coerceAtLeast(0)) }
                    .pointerInput(viewerMsg.id) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dismissDragY > 140f) {
                                    fullScreenMediaMsg = null
                                }
                                dismissDragY = 0f
                            },
                            onDragCancel = { dismissDragY = 0f }
                        ) { change, dragAmount ->
                            change.consume()
                            if (dragAmount > 0f || dismissDragY > 0f) {
                                dismissDragY = (dismissDragY + dragAmount).coerceAtLeast(0f)
                            }
                        }
                    }
            ) {
                if (viewerMsg.messageType == "VIDEO") {
                    ExoReelPlayer(
                        videoUrl = viewerMsg.mediaUri,
                        thumbnailMediaKey = "preset_studio",
                        isActive = true,
                        isUserPaused = false,
                        isMuted = false,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    MediaArtwork(
                        mediaKey = viewerMsg.mediaUri,
                        contentDescription = viewerMsg.text,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                IconButton(
                    onClick = { fullScreenMediaMsg = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close media viewer", tint = Color.White)
                }
            }
        }
    }

    // Message Action Dialog (React / Reply / Edit / Delete)
    val selectedMsg = actionTargetMessage
    if (selectedMsg != null && selectedMsg.id.isNotBlank() && !selectedMsg.deleted) {
        AlertDialog(
            onDismissRequest = { actionTargetMessage = null },
            title = { Text("Message Actions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf("❤️", "🔥", "😂", "😮", "👏").forEach { emoji ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable {
                                        onReactMessage(selectedMsg.id, emoji)
                                        actionTargetMessage = null
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(emoji, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            replyingTo = selectedMsg
                            actionTargetMessage = null
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reply")
                        }
                        TextButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("FameGram message", selectedMsg.text))
                            actionTargetMessage = null
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        TextButton(onClick = {
                            pinnedMessageId = if (pinnedMessageId == selectedMsg.id) null else selectedMsg.id
                            actionTargetMessage = null
                        }) {
                            Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (pinnedMessageId == selectedMsg.id) "Unpin" else "Pin")
                        }
                        TextButton(onClick = {
                            forwardTargetText = selectedMsg.text
                            actionTargetMessage = null
                        }) {
                            Icon(Icons.Default.Forward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Forward")
                        }
                    }
                    if (selectedMsg.sender == "PLAYER") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                editingMessage = selectedMsg
                                editDraft = selectedMsg.text
                                actionTargetMessage = null
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                            TextButton(onClick = {
                                onDeleteMessage(selectedMsg.id)
                                actionTargetMessage = null
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = ChatSentCoral, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Unsend", color = ChatSentCoral)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTargetMessage = null }) { Text("Close") }
            }
        )
    }

    // Forward Message Contact Picker Sheet
    val fwdText = forwardTargetText
    if (fwdText != null) {
        ModalBottomSheet(onDismissRequest = { forwardTargetText = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Forward Message To", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CelebrityCatalog.DIRECTORY.filter { it.id != persona.id }.take(10), key = { "fwd_${it.id}" }) { target ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onForwardMessageTo(target, "Forwarded: $fwdText")
                                    forwardTargetText = null
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CreatorAvatar(initials = target.initials, colorHex = target.avatarColorHex, accentHex = target.accentColorHex, size = 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(target.name, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // Edit Player Message Dialog
    val editMsg = editingMessage
    if (editMsg != null) {
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            title = { Text("Edit Message") },
            text = {
                OutlinedTextField(
                    value = editDraft,
                    onValueChange = { editDraft = it.take(500) },
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onEditMessage(editMsg.id, editDraft)
                    editingMessage = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeableChatBubble(
    message: ChatMessage,
    isPlayer: Boolean,
    bubbleAccent: Color = ChatSentCoral,
    isStreaming: Boolean = false,
    isPlayingVoice: Boolean = false,
    onTogglePlayVoice: () -> Unit = {},
    onOpenActions: () -> Unit,
    onSwipeReply: () -> Unit,
    onOpenMedia: () -> Unit
) {
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(targetValue = dragOffsetX, label = "dm_swipe_reply")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(message.id, message.deleted) {
                if (message.deleted || isStreaming) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragOffsetX > 65f) {
                            onSwipeReply()
                        }
                        dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f }
                ) { change, dragAmount ->
                    if (dragAmount > 0f || dragOffsetX > 0f) {
                        change.consume()
                        dragOffsetX = (dragOffsetX + dragAmount).coerceIn(0f, 110f)
                    }
                }
            }
    ) {
        if (animatedOffset > 14f) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Reply,
                contentDescription = "Swipe to reply",
                tint = BrandAmber,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(20.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffset.roundToInt(), 0) },
            horizontalAlignment = if (isPlayer) Alignment.End else Alignment.Start
        ) {
            val bubbleShape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isPlayer) 18.dp else 4.dp,
                bottomEnd = if (isPlayer) 4.dp else 18.dp
            )
            val bubbleModifier = Modifier
                .widthIn(max = 296.dp)
                .combinedClickable(
                    onClick = {
                        if ((message.messageType == "IMAGE" || message.messageType == "VIDEO") && message.mediaUri.isNotBlank()) {
                            onOpenMedia()
                        } else {
                            onOpenActions()
                        }
                    },
                    onLongClick = onOpenActions
                )
            val bubbleBody: @Composable () -> Unit = {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (message.replyToText.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = "↪ ${message.replyToText}",
                                fontSize = 11.sp,
                                color = if (isPlayer) Color(0xFFFFE5E5) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if ((message.messageType == "IMAGE" || message.messageType == "VIDEO") && message.mediaUri.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(166.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black)
                                .clickable(onClick = onOpenMedia)
                        ) {
                            MediaArtwork(
                                mediaKey = message.mediaUri,
                                contentDescription = if (message.messageType == "VIDEO") "Shared video" else "Shared photo",
                                modifier = Modifier.fillMaxSize()
                            )
                            if (message.messageType == "VIDEO") {
                                Icon(
                                    Icons.Default.PlayCircleFilled,
                                    contentDescription = "Play video",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(46.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    if (message.messageType == "VOICE" && message.mediaUri.isNotBlank() && !message.deleted) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clickable(onClick = onTogglePlayVoice)
                                .padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlayingVoice) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = "Play or stop voice note",
                                tint = if (isPlayer) Color.White else bubbleAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            LiveAudioWaveformIndicator(
                                isActive = isPlayingVoice,
                                barColor = if (isPlayer) Color.White else MaterialTheme.colorScheme.onSurface,
                                barCount = 8
                            )
                            Text(
                                text = "${message.voiceDurationSec.coerceAtLeast(1L)}s",
                                color = if (isPlayer) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = if (message.deleted) FontStyle.Italic else FontStyle.Normal,
                            color = if (isPlayer) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = formatClockTime(message.createdAt) + if (message.edited) " • edited" else "",
                            fontSize = 10.sp,
                            color = if (isPlayer) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isPlayer && message.readReceipt && !message.deleted) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = "Read",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        if (isStreaming) {
                            Text(
                                text = "• live AI",
                                fontSize = 10.sp,
                                color = BrandAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            if (isPlayer) {
                Surface(
                    shape = bubbleShape,
                    color = bubbleAccent,
                    modifier = bubbleModifier
                ) {
                    bubbleBody()
                }
            } else {
                LiquidGlassSurface(
                    variant = GlassVariant.MESSAGING,
                    shape = bubbleShape,
                    accentColor = bubbleAccent.copy(alpha = 0.6f),
                    modifier = bubbleModifier
                ) {
                    bubbleBody()
                }
            }
            if (message.reaction.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.padding(top = 2.dp, start = 8.dp, end = 8.dp)
                ) {
                    Text(
                        text = message.reaction,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
