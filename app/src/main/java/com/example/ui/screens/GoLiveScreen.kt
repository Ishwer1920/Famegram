package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.formatCompactCount
import com.example.engine.CelebrityCatalog
import com.example.engine.CommunityDiscoveryEngine
import com.example.engine.CreatorEcosystemEngine
import com.example.engine.LiveAudienceSimulationEngine
import com.example.engine.LiveGrowthConfig
import com.example.engine.LiveQuickReaction
import com.example.engine.LiveStudio40Engine
import com.example.engine.MediaLibraryCatalog
import kotlinx.coroutines.delay
import kotlin.math.sin
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.Community
import com.example.model.DirectoryPersona
import com.example.model.LiveChatMessage
import com.example.model.LiveStreamSession
import com.example.model.PlayerProfile
import com.example.ui.components.CameraXLivePreview
import com.example.ui.components.MediaArtwork
import com.example.ui.frames.AnimatedProfileAvatar
import com.example.ui.motion.LiveRollingNumberCounter
import com.example.ui.theme.FameAmber
import com.example.ui.theme.FameEmerald
import com.example.ui.theme.FameGold
import com.example.ui.theme.FameRose
import com.example.viewmodel.ActiveLiveUiState
import com.example.viewmodel.PostLiveSummaryState

/**
 * Live Experience 3.0:
 * 1. Clean Pre-Live Setup (cover, validated title, category, Everyone / My Community / Followers,
 *    Estimated Audience range pill, collapsible Advanced Settings, on-demand camera/mic permission only).
 * 2. Uncluttered Immersive Live Screen (top LIVE + avatar + rolling viewers + duration + End;
 *    translucent bottom scrim chat; single bottom bar + Glass Live Controls bottom sheet).
 * 3. Post-Live Summary with single idempotent reward settlement + Live Insights & Live History.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoLiveScreen(
    profile: PlayerProfile,
    liveState: ActiveLiveUiState,
    liveChat: List<LiveChatMessage>,
    communities: List<Community> = emptyList(),
    liveSessions: List<LiveStreamSession> = emptyList(),
    onBack: () -> Unit,
    onStartLive: (
        title: String,
        category: String,
        audience: String,
        coverKey: String,
        cam: Boolean,
        mic: Boolean,
        front: Boolean,
        linkedCommunityId: String,
        linkedCommunityName: String,
        linkedCommunityMembers: Long,
        goalLabel: String,
        goalTarget: Long
    ) -> Unit,
    onToggleCamera: () -> Unit,
    onToggleMic: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleSlowChat: () -> Unit,
    onSendComment: (String) -> Unit,
    onQuickReaction: (LiveQuickReaction) -> Unit,
    onInviteGuest: (DirectoryPersona) -> Unit,
    onRemoveGuest: (String) -> Unit,
    onMuteViewer: (String) -> Unit,
    onPinComment: (String) -> Unit = {},
    onClearPinnedComment: () -> Unit = {},
    onSetLiveGoal: (String, Long) -> Unit = { _, _ -> },
    onStartLivePoll: (String, List<String>) -> Unit = { _, _ -> },
    onVoteLivePoll: (Int) -> Unit = {},
    onCloseLivePoll: () -> Unit = {},
    onEndLive: () -> Unit,
    onDismissSummary: () -> Unit = {}
) {
    val context = LocalContext.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var pendingCamEnable by remember { mutableStateOf(false) }
    var pendingMicEnable by remember { mutableStateOf(false) }

    // Pre-live form state (Camera & Mic default OFF — NO automatic permission prompt!)
    var streamTitle by remember { mutableStateOf("${profile.displayName} Live Q&A") }
    var titleTouched by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("Gaming") }
    var selectedAudience by remember { mutableStateOf("EVERYONE") }
    var selectedCover by remember { mutableStateOf("preset_studio") }
    var preCam by remember { mutableStateOf(false) }
    var preMic by remember { mutableStateOf(false) }
    var preFront by remember { mutableStateOf(true) }
    var showCoverPicker by remember { mutableStateOf(false) }
    var showAdvancedSettings by remember { mutableStateOf(false) }
    var preGoalLabel by remember { mutableStateOf("") }
    var preGoalTargetText by remember { mutableStateOf("1000") }
    var showInsightsSheet by remember { mutableStateOf(false) }
    var showEndConfirm by remember { mutableStateOf(false) }

    val ownedOrJoinedCommunities = remember(communities, profile) {
        communities.filter {
            !it.isSimulatedSeed && (
                CommunityDiscoveryEngine.isProfileOwner(it, profile) ||
                    CommunityDiscoveryEngine.isProfileMember(it, profile)
                )
        }
    }
    var selectedCommunityId by remember(ownedOrJoinedCommunities) {
        mutableStateOf(ownedOrJoinedCommunities.firstOrNull()?.id.orEmpty())
    }
    val selectedCommunity = remember(ownedOrJoinedCommunities, selectedCommunityId) {
        ownedOrJoinedCommunities.firstOrNull { it.id == selectedCommunityId }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
        if (granted && pendingCamEnable) {
            if (liveState.isLive && !liveState.cameraEnabled) onToggleCamera()
            else preCam = true
        }
        pendingCamEnable = false
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPerm = granted
        if (granted && pendingMicEnable) {
            if (liveState.isLive && !liveState.micEnabled) onToggleMic()
            else preMic = true
        }
        pendingMicEnable = false
    }

    fun requestOrEnableCamera(forActiveLive: Boolean) {
        if (hasCameraPerm) {
            if (forActiveLive) onToggleCamera() else preCam = !preCam
        } else {
            pendingCamEnable = true
            camPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun requestOrEnableMic(forActiveLive: Boolean) {
        if (hasMicPerm) {
            if (forActiveLive) onToggleMic() else preMic = !preMic
        } else {
            pendingMicEnable = true
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    BackHandler {
        when {
            liveState.isLive -> showEndConfirm = true
            liveState.postLiveSummary != null -> {
                onDismissSummary()
                onBack()
            }
            else -> onBack()
        }
    }

    when {
        // 1. POST-LIVE SUMMARY SCREEN
        liveState.postLiveSummary != null -> {
            PostLiveSummaryView(
                summary = liveState.postLiveSummary,
                onViewInsights = { showInsightsSheet = true },
                onDone = {
                    onDismissSummary()
                    onBack()
                },
                onBack = {
                    onDismissSummary()
                    onBack()
                }
            )
        }

        // 2. ACTIVE IMMERSIVE LIVE SCREEN
        liveState.isLive -> {
            ActiveImmersiveLiveView(
                profile = profile,
                liveState = liveState,
                liveChat = liveChat,
                hasCameraPerm = hasCameraPerm,
                onRequestToggleCamera = {
                    if (liveState.cameraEnabled) onToggleCamera()
                    else requestOrEnableCamera(forActiveLive = true)
                },
                onRequestToggleMic = {
                    if (liveState.micEnabled) onToggleMic()
                    else requestOrEnableMic(forActiveLive = true)
                },
                onFlipCamera = onFlipCamera,
                onToggleSlowChat = onToggleSlowChat,
                onSendComment = onSendComment,
                onQuickReaction = onQuickReaction,
                onInviteGuest = onInviteGuest,
                onRemoveGuest = onRemoveGuest,
                onMuteViewer = onMuteViewer,
                onPinComment = onPinComment,
                onClearPinnedComment = onClearPinnedComment,
                onSetLiveGoal = onSetLiveGoal,
                onStartLivePoll = onStartLivePoll,
                onVoteLivePoll = onVoteLivePoll,
                onCloseLivePoll = onCloseLivePoll,
                onOpenInsights = { showInsightsSheet = true },
                onRequestEndLive = { showEndConfirm = true }
            )
        }

        // 3. CLEAN PRE-LIVE SETUP SCREEN
        else -> {
            val validationError = if (titleTouched) CreatorEcosystemEngine.validateLiveTitle(streamTitle) else null
            val activeTier = remember(profile) { QuotaAndLoyaltyEngine.resolveActiveTier(profile) }
            val estRange = remember(profile.followerCount, profile.reputation, selectedCategory, selectedAudience, selectedCommunity, activeTier) {
                val commMembers = if (selectedAudience == "COMMUNITY") selectedCommunity?.reconciledMemberCount ?: 0L else 0L
                LiveAudienceSimulationEngine.estimateAudienceRange(
                    LiveGrowthConfig(
                        followerCount = profile.followerCount,
                        reputation = profile.reputation,
                        category = selectedCategory,
                        subscriptionTier = activeTier,
                        linkedCommunityMembers = commMembers
                    )
                )
            }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Go Live", fontWeight = FontWeight.ExtraBold) },
                        navigationIcon = {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("go_live_back_btn")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            TextButton(
                                onClick = { showInsightsSheet = true },
                                modifier = Modifier.testTag("live_history_open_btn")
                            ) {
                                Icon(Icons.Default.History, contentDescription = "Live History", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("History (${liveSessions.size})", fontWeight = FontWeight.Bold)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                    )
                },
                bottomBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = FameRose, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Est. Audience: ${formatCompactCount(estRange.first)} – ${formatCompactCount(estRange.second)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    text = "Simulated",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    titleTouched = true
                                    if (CreatorEcosystemEngine.validateLiveTitle(streamTitle) == null) {
                                        val comm = if (selectedAudience == "COMMUNITY") selectedCommunity else null
                                        val goalTarget = preGoalTargetText.toLongOrNull() ?: 0L
                                        onStartLive(
                                            streamTitle.trim(),
                                            selectedCategory,
                                            selectedAudience,
                                            selectedCover,
                                            preCam && hasCameraPerm,
                                            preMic && hasMicPerm,
                                            preFront,
                                            comm?.id.orEmpty(),
                                            comm?.name.orEmpty(),
                                            comm?.reconciledMemberCount ?: 0L,
                                            preGoalLabel.trim(),
                                            if (preGoalLabel.isNotBlank()) goalTarget else 0L
                                        )
                                    }
                                },
                                enabled = !liveState.isStarting && CreatorEcosystemEngine.validateLiveTitle(streamTitle) == null,
                                shape = RoundedCornerShape(28.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FameRose),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("go_live_start_button")
                            ) {
                                if (liveState.isStarting) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Starting Live...", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                } else {
                                    Text("Start Live", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Cover / Optional Camera Preview Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        if (preCam && hasCameraPerm) {
                            CameraXLivePreview(
                                cameraEnabled = true,
                                useFrontCamera = preFront,
                                avatarMediaKey = profile.avatarPreset,
                                displayName = profile.displayName.ifBlank { profile.username },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            MediaArtwork(
                                mediaKey = selectedCover,
                                contentDescription = "Live Cover",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
                        )
                        Surface(
                            onClick = { showCoverPicker = !showCoverPicker },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .testTag("live_edit_cover_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Edit Cover", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = if (preCam && hasCameraPerm) "Camera Preview Active" else "Studio Cover Mode",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showCoverPicker) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MediaLibraryCatalog.ASSETS.take(10), key = { it.key }) { asset ->
                                val picked = selectedCover == asset.key
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(if (picked) 2.5.dp else 0.dp, FameRose, RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedCover = asset.key
                                            preCam = false
                                        }
                                ) {
                                    MediaArtwork(mediaKey = asset.key, contentDescription = asset.key, modifier = Modifier.fillMaxSize())
                                }
                            }
                        }
                    }

                    // Live Title with inline validation
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Live Title *", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = streamTitle,
                            onValueChange = {
                                streamTitle = it
                                titleTouched = true
                            },
                            placeholder = { Text("e.g. Gaming Rank Push — Join Now!") },
                            singleLine = true,
                            isError = validationError != null || liveState.startError != null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("go_live_title_input")
                        )
                        val activeErr = validationError ?: liveState.startError
                        if (activeErr != null) {
                            Text(activeErr, color = FameRose, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // Category Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val categories = listOf("Gaming", "Just Chatting", "Music", "Creator Q&A", "Technology", "Fitness", "Comedy", "Community Event")
                            items(categories, key = { it }) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) },
                                    modifier = Modifier.testTag("live_cat_$cat")
                                )
                            }
                        }
                    }

                    // Go Live To (Everyone, My Community, Followers)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Go Live To", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AudienceTargetCard(
                                label = "Everyone",
                                icon = Icons.Default.Public,
                                selected = selectedAudience == "EVERYONE",
                                onClick = { selectedAudience = "EVERYONE" },
                                modifier = Modifier.weight(1f).testTag("live_aud_everyone")
                            )
                            AudienceTargetCard(
                                label = "My Community",
                                icon = Icons.Default.Groups,
                                selected = selectedAudience == "COMMUNITY",
                                onClick = { selectedAudience = "COMMUNITY" },
                                modifier = Modifier.weight(1f).testTag("live_aud_community")
                            )
                            AudienceTargetCard(
                                label = "Followers",
                                icon = Icons.Default.Favorite,
                                selected = selectedAudience == "FOLLOWERS",
                                onClick = { selectedAudience = "FOLLOWERS" },
                                modifier = Modifier.weight(1f).testTag("live_aud_followers")
                            )
                        }
                        if (selectedAudience == "COMMUNITY") {
                            if (ownedOrJoinedCommunities.isEmpty()) {
                                Text(
                                    text = "Create or join a community first to notify its members directly.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ownedOrJoinedCommunities, key = { it.id }) { comm ->
                                        FilterChip(
                                            selected = selectedCommunityId == comm.id,
                                            onClick = { selectedCommunityId = comm.id },
                                            label = { Text("${comm.name} (${formatCompactCount(comm.reconciledMemberCount)})") }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Collapsible Advanced Settings (Camera, Mic, Flip, Live Goal)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showAdvancedSettings = !showAdvancedSettings }
                                    .testTag("live_advanced_toggle"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Advanced Settings (Camera, Mic, Goal)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                }
                                Icon(
                                    if (showAdvancedSettings) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle Advanced Settings"
                                )
                            }
                            AnimatedVisibility(visible = showAdvancedSettings) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Device Camera", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                            Text("Optional — requests camera permission only when ON", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = preCam && hasCameraPerm,
                                            onCheckedChange = { want ->
                                                if (want) requestOrEnableCamera(forActiveLive = false) else preCam = false
                                            },
                                            modifier = Modifier.testTag("pre_live_cam_switch")
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Microphone Audio", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                            Text("Optional — requests mic permission only when ON", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = preMic && hasMicPerm,
                                            onCheckedChange = { want ->
                                                if (want) requestOrEnableMic(forActiveLive = false) else preMic = false
                                            },
                                            modifier = Modifier.testTag("pre_live_mic_switch")
                                        )
                                    }
                                    if (preCam && hasCameraPerm) {
                                        OutlinedButton(onClick = { preFront = !preFront }, modifier = Modifier.fillMaxWidth()) {
                                            Icon(Icons.Default.Cameraswitch, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (preFront) "Front Camera Selected (Tap to Flip)" else "Back Camera Selected (Tap to Flip)")
                                        }
                                    }
                                    OutlinedTextField(
                                        value = preGoalLabel,
                                        onValueChange = { preGoalLabel = it },
                                        label = { Text("Optional Live Goal (e.g. Hit 5K Likes)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (preGoalLabel.isNotBlank()) {
                                        OutlinedTextField(
                                            value = preGoalTargetText,
                                            onValueChange = { preGoalTargetText = it.filter { ch -> ch.isDigit() } },
                                            label = { Text("Target Count") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showEndConfirm) {
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            title = { Text("End Live Broadcast?", fontWeight = FontWeight.Bold) },
            text = { Text("Your stream summary, simulated gifts, and earned rewards will be finalized.") },
            confirmButton = {
                Button(
                    onClick = {
                        showEndConfirm = false
                        onEndLive()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FameRose),
                    modifier = Modifier.testTag("confirm_end_live_btn")
                ) { Text("End Live", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showEndConfirm = false }) { Text("Keep Streaming") } }
        )
    }

    if (showInsightsSheet) {
        LiveInsightsAndHistoryBottomSheet(
            liveSessions = liveSessions,
            activeLive = if (liveState.isLive) liveState else null,
            onDismiss = { showInsightsSheet = false }
        )
    }
}

@Composable
private fun AudienceTargetCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) FameRose.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) FameRose else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) FameRose else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) FameRose else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Uncluttered Immersive Active Live View:
 * Clean top HUD, optional overlays (Pinned Comment, Live Goal, Live Poll),
 * bottom gradient chat stream, and ONE streamlined bottom bar with Glass Live Controls sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveImmersiveLiveView(
    profile: PlayerProfile,
    liveState: ActiveLiveUiState,
    liveChat: List<LiveChatMessage>,
    hasCameraPerm: Boolean,
    onRequestToggleCamera: () -> Unit,
    onRequestToggleMic: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleSlowChat: () -> Unit,
    onSendComment: (String) -> Unit,
    onQuickReaction: (LiveQuickReaction) -> Unit,
    onInviteGuest: (DirectoryPersona) -> Unit,
    onRemoveGuest: (String) -> Unit,
    onMuteViewer: (String) -> Unit,
    onPinComment: (String) -> Unit,
    onClearPinnedComment: () -> Unit,
    onSetLiveGoal: (String, Long) -> Unit,
    onStartLivePoll: (String, List<String>) -> Unit,
    onVoteLivePoll: (Int) -> Unit,
    onCloseLivePoll: () -> Unit,
    onOpenInsights: () -> Unit,
    onRequestEndLive: () -> Unit
) {
    var chatInput by remember { mutableStateOf("") }
    var showControlsSheet by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showGuestDialog by remember { mutableStateOf(false) }
    var showRaidDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var selectedStageLayout by remember { mutableStateOf(LiveStudio40Engine.LiveStageLayout.SOLO_OR_1V1) }
    var executedRaidIds by remember { mutableStateOf(setOf<String>()) }
    var reactionParticles by remember { mutableStateOf<List<LiveStudio40Engine.FloatingReactionParticle>>(emptyList()) }
    var particleClockMs by remember { mutableStateOf(System.currentTimeMillis()) }

    val totalViewers = liveState.realViewerCount + liveState.simulatedViewerCount

    // Sync high-volume bounded floating reactions (1.8s..3.2s) from both user taps and active audience
    LaunchedEffect(liveState.floatingReactions.size, liveState.likeCount) {
        val latest = liveState.floatingReactions.lastOrNull()?.reaction ?: LiveQuickReaction.HEART
        val now = System.currentTimeMillis()
        if (liveState.likeCount > 0L || liveState.floatingReactions.isNotEmpty()) {
            val burst = LiveStudio40Engine.visualBurstSizeForAudience(totalViewers)
            reactionParticles = LiveStudio40Engine.spawnReactionBurst(
                existing = reactionParticles,
                reaction = latest,
                burstCount = burst,
                nowMs = now,
                maxActiveParticles = LiveStudio40Engine.MAX_ACTIVE_PARTICLES_BALANCED
            )
        }
    }
    LaunchedEffect(reactionParticles.isNotEmpty()) {
        while (reactionParticles.isNotEmpty()) {
            val now = System.currentTimeMillis()
            particleClockMs = now
            val alive = LiveStudio40Engine.pruneExpiredParticles(reactionParticles, now)
            if (alive.size != reactionParticles.size) {
                reactionParticles = alive
            }
            delay(33L) // ~30 FPS lightweight UI clock, pauses automatically when empty
        }
    }
    LaunchedEffect(liveState.activeGuests.size) {
        if (liveState.activeGuests.isNotEmpty()) {
            selectedStageLayout = LiveStudio40Engine.LiveStageLayout.forGuestCount(liveState.activeGuests.size)
        }
    }

    val chatListState = rememberLazyListState()
    LaunchedEffect(liveChat.size) {
        if (liveChat.isNotEmpty()) {
            chatListState.animateScrollToItem((liveChat.size - 1).coerceAtLeast(0))
        }
    }

    val mins = liveState.elapsedSeconds / 60L
    val secs = liveState.elapsedSeconds % 60L
    val durationText = "%02d:%02d".format(mins, secs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("active_live_immersive_stage")
    ) {
        // Full-bleed background stage
        if (liveState.cameraEnabled && hasCameraPerm) {
            CameraXLivePreview(
                cameraEnabled = true,
                useFrontCamera = liveState.useFrontCamera,
                avatarMediaKey = profile.avatarPreset,
                displayName = profile.displayName.ifBlank { profile.username },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            MediaArtwork(mediaKey = liveState.coverMediaKey, contentDescription = liveState.title, modifier = Modifier.fillMaxSize())
        }

        // Subtle top & bottom gradient scrims for guaranteed legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
        )

        // Clean Top HUD ONLY: Avatar + Handle | LIVE | Rolling Viewers | End
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                AnimatedProfileAvatar(
                    initials = profile.displayName.ifBlank { profile.username }.take(2).uppercase(),
                    mediaKey = profile.avatarPreset,
                    size = 38.dp,
                    frameId = profile.equippedProfileFrameId.ifBlank { null },
                    customTintHex = profile.profileFrameColor,
                    animationSpeed = profile.profileFrameAnimationSpeed,
                    animationIntensity = profile.profileFrameAnimationIntensity,
                    isLive = true
                )
                Column {
                    Text(
                        text = profile.displayName.ifBlank { profile.username },
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$durationText • ${liveState.category}",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(shape = RoundedCornerShape(50), color = FameRose) {
                    Text(
                        text = "LIVE",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.RemoveRedEye, contentDescription = "Viewers", tint = Color.White, modifier = Modifier.size(14.dp))
                        LiveRollingNumberCounter(
                            value = totalViewers,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Surface(
                    onClick = onRequestEndLive,
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.testTag("go_live_end_button")
                ) {
                    Text(
                        text = "End",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Optional Contextual Stage Overlays (Pinned Comment / Goal / Live Poll / Active Guests)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 66.dp, start = 14.dp, end = 14.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (liveState.pinnedCommentText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, FameAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.PushPin, contentDescription = null, tint = FameAmber, modifier = Modifier.size(14.dp))
                        Text(liveState.pinnedCommentText, color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), maxLines = 2)
                        IconButton(onClick = onClearPinnedComment, modifier = Modifier.size(22.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Unpin", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            if (liveState.liveGoalLabel.isNotBlank() && liveState.liveGoalTarget > 0L) {
                val progress = (liveState.likeCount.toFloat() / liveState.liveGoalTarget.toFloat()).coerceIn(0f, 1f)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.52f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Goal: ${liveState.liveGoalLabel}", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text("${formatCompactCount(liveState.likeCount)} / ${formatCompactCount(liveState.liveGoalTarget)}", color = FameGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                            color = FameGold,
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                    }
                }
            }

            if (liveState.activeLivePollOptions.size >= 2) {
                val totalPollVotes = liveState.activeLivePollVotes.sum().coerceAtLeast(1L)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("📊 ${liveState.activeLivePollQuestion}", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            IconButton(onClick = onCloseLivePoll, modifier = Modifier.size(22.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close live poll", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                        liveState.activeLivePollOptions.forEachIndexed { idx, opt ->
                            val votes = liveState.activeLivePollVotes.getOrElse(idx) { 0L }
                            val pct = ((votes * 100L) / totalPollVotes).toInt()
                            val chosen = liveState.userVotedLivePollIndex == idx
                            Surface(
                                onClick = { onVoteLivePoll(idx) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (chosen) FameRose.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(opt, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                    Text("$pct%", color = FameGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (liveState.activeGuests.isNotEmpty()) {
                // Live Studio 4.0 Multi-Guest Stage Grid (1v1 / 2-Guest / 3-Guest / 4-Guest Squad)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(1.dp, FameEmerald.copy(alpha = 0.48f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_multiguest_stage_${selectedStageLayout.id}")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Stage: ${selectedStageLayout.label} (${liveState.activeGuests.size}/${LiveStudio40Engine.MAX_GUESTS_ON_STAGE})",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(LiveStudio40Engine.LiveStageLayout.entries, key = { it.id }) { layout ->
                                    Surface(
                                        onClick = { selectedStageLayout = layout },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selectedStageLayout == layout) FameRose else Color.White.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = layout.id.replace("_", " "),
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        val shownGuests = liveState.activeGuests.take(selectedStageLayout.maxGuests)
                        val rows = shownGuests.chunked(if (selectedStageLayout == LiveStudio40Engine.LiveStageLayout.SOLO_OR_1V1) 1 else 2)
                        rows.forEach { rowGuests ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowGuests.forEach { guest ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, FameEmerald.copy(alpha = 0.55f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = guest.name,
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Simulated Guest",
                                                    color = FameEmerald,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 9.sp
                                                )
                                            }
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Remove guest",
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .size(15.dp)
                                                    .clickable { onRemoveGuest(guest.id) }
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

        // Live Studio 4.0 High-Volume Bounded Floating Reactions (1.8s..3.2s smooth float & fade)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 14.dp, bottom = 84.dp)
                .width(86.dp)
                .height(220.dp)
                .testTag("live_floating_reactions_layer")
        ) {
            reactionParticles.forEach { particle ->
                val p = particle.progressAt(particleClockMs)
                val alphaVal = when {
                    p < 0.12f -> (p / 0.12f).coerceIn(0f, 1f)
                    p > 0.72f -> ((1f - p) / 0.28f).coerceIn(0f, 1f)
                    else -> 1f
                }
                val swayX = (sin((p * 6.283f + particle.horizontalOffsetFraction * 3f).toDouble()).toFloat() * 14f) +
                    (particle.horizontalOffsetFraction * 20f)
                val riseY = -p * 195f
                Text(
                    text = particle.reaction.emoji,
                    fontSize = (20f * particle.scale).sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer {
                            translationX = swayX
                            translationY = riseY
                            alpha = alphaVal
                            scaleX = particle.scale * (0.85f + 0.25f * (1f - p))
                            scaleY = particle.scale * (0.85f + 0.25f * (1f - p))
                        }
                )
            }
        }

        // Bottom Area: Translucent Scrolling Chat + Streamlined 1-Row Composer/Action Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LazyColumn(
                state = chatListState,
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(176.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(liveChat.takeLast(25), key = { it.id.ifBlank { "${it.senderHandle}_${it.text.hashCode()}" } }) { msg ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when (msg.messageType) {
                            "GIFT" -> FameGold.copy(alpha = 0.28f)
                            "SYSTEM" -> Color.Black.copy(alpha = 0.42f)
                            else -> Color.Black.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.clickable {
                            if (msg.messageType == "CHAT") onPinComment("@${msg.senderHandle}: ${msg.text}")
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = msg.senderName.ifBlank { msg.senderHandle },
                                        color = if (msg.messageType == "GIFT") FameGold else Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    if (msg.isSimulatedAccount) {
                                        Text("Sim", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
                                    }
                                }
                                Text(
                                    text = msg.text,
                                    color = Color.White.copy(alpha = 0.94f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // Streamlined Bottom Bar: Input • Send • Heart • More Controls (...)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text("Say something...", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                cursorColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("go_live_chat_input")
                        )
                        IconButton(
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    onSendComment(chatInput)
                                    chatInput = ""
                                }
                            },
                            modifier = Modifier.testTag("go_live_chat_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Comment", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Surface(
                    onClick = { onQuickReaction(LiveQuickReaction.HEART) },
                    shape = CircleShape,
                    color = FameRose,
                    modifier = Modifier
                        .size(46.dp)
                        .testTag("go_live_heart_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Favorite, contentDescription = "Send Heart", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }

                Surface(
                    onClick = { showControlsSheet = true },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .size(46.dp)
                        .testTag("go_live_controls_more_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MoreHoriz, contentDescription = "Live Controls", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }

    // Glass Live Controls Bottom Sheet
    if (showControlsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showControlsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding()
                    .testTag("live_controls_glass_sheet"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Controls", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    IconButton(onClick = { showControlsSheet = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Close Controls")
                    }
                }

                // Quick AV row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onRequestToggleCamera,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(if (liveState.cameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (liveState.cameraEnabled) "Cam On" else "Cam Off", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onRequestToggleMic,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(if (liveState.micEnabled) Icons.Default.Mic else Icons.Default.MicOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (liveState.micEnabled) "Mic On" else "Mic Off", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onFlipCamera,
                        enabled = liveState.cameraEnabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Cameraswitch, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Flip", style = MaterialTheme.typography.labelSmall)
                    }
                }

                LiveControlRow(
                    icon = Icons.Default.PersonAdd,
                    title = "Invite Guest & Layout (${selectedStageLayout.label})",
                    subtitle = "Search creators • up to 4 guests (${liveState.activeGuests.size}/${LiveStudio40Engine.MAX_GUESTS_ON_STAGE} on stage)"
                ) {
                    showControlsSheet = false
                    showGuestDialog = true
                }
                LiveControlRow(
                    icon = Icons.Default.Groups,
                    title = "Launch Live Raid",
                    subtitle = "Transfer active viewers (${formatCompactCount(totalViewers)}) to another creator without duplication"
                ) {
                    showControlsSheet = false
                    showRaidDialog = true
                }
                LiveControlRow(
                    icon = Icons.Default.Shield,
                    title = "Moderation & Slow Chat",
                    subtitle = if (liveState.slowChatEnabled) "Slow Chat ON (8s cooldown)" else "Normal chat pace — tap to toggle Slow Chat"
                ) {
                    onToggleSlowChat()
                }
                LiveControlRow(
                    icon = Icons.Default.Poll,
                    title = "Live Poll",
                    subtitle = "Create a quick interactive viewer poll"
                ) {
                    showControlsSheet = false
                    showPollDialog = true
                }
                LiveControlRow(
                    icon = Icons.Default.Flag,
                    title = "Live Goals",
                    subtitle = if (liveState.liveGoalLabel.isNotBlank()) "Active: ${liveState.liveGoalLabel}" else "Set a viewer or reaction goal"
                ) {
                    showControlsSheet = false
                    showGoalDialog = true
                }
                LiveControlRow(
                    icon = Icons.Default.PushPin,
                    title = "Pin Comment",
                    subtitle = "Highlight an announcement at the top of chat"
                ) {
                    showControlsSheet = false
                    showPinDialog = true
                }
                LiveControlRow(
                    icon = Icons.Default.BarChart,
                    title = "Live Insights",
                    subtitle = "Peak ${formatCompactCount(liveState.peakConcurrentViewers)} • Gifts ${formatCompactCount(liveState.simulatedGiftCoins)} Coins"
                ) {
                    showControlsSheet = false
                    onOpenInsights()
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showPollDialog) {
        var q by remember { mutableStateOf("") }
        var o1 by remember { mutableStateOf("") }
        var o2 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPollDialog = false },
            title = { Text("Start Live Poll", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = q, onValueChange = { q = it }, label = { Text("Poll Question") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = o1, onValueChange = { o1 = it }, label = { Text("Option 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = o2, onValueChange = { o2 = it }, label = { Text("Option 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onStartLivePoll(q, listOf(o1, o2))
                    showPollDialog = false
                }) { Text("Launch Poll") }
            },
            dismissButton = { TextButton(onClick = { showPollDialog = false }) { Text("Cancel") } }
        )
    }

    if (showGoalDialog) {
        var lbl by remember { mutableStateOf(liveState.liveGoalLabel.ifBlank { "Reaction Milestone" }) }
        var tgt by remember { mutableStateOf((liveState.liveGoalTarget.takeIf { it > 0L } ?: 2500L).toString()) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("Set Live Goal", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lbl, onValueChange = { lbl = it }, label = { Text("Goal Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tgt, onValueChange = { tgt = it.filter { c -> c.isDigit() } }, label = { Text("Target Reactions") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSetLiveGoal(lbl, tgt.toLongOrNull() ?: 1000L)
                    showGoalDialog = false
                }) { Text("Save Goal") }
            },
            dismissButton = { TextButton(onClick = { showGoalDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPinDialog) {
        var pinText by remember { mutableStateOf(liveState.pinnedCommentText) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Pin Announcement", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(value = pinText, onValueChange = { pinText = it }, label = { Text("Pinned text") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    onPinComment(pinText)
                    showPinDialog = false
                }) { Text("Pin") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }

    if (showGuestDialog) {
        var guestSearchQuery by remember { mutableStateOf("") }
        val activeIds = remember(liveState.activeGuests) { liveState.activeGuests.map { it.id }.toSet() }
        val candidates = remember(guestSearchQuery, activeIds) {
            LiveStudio40Engine.searchGuestCandidates(
                query = guestSearchQuery,
                simulatedDirectory = CelebrityCatalog.DIRECTORY,
                activeGuestIds = activeIds
            ).take(10)
        }
        AlertDialog(
            onDismissRequest = { showGuestDialog = false },
            title = { Text("Multi-Guest Live Studio", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Simulated creators join instantly; real creators always require explicit consent.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = guestSearchQuery,
                        onValueChange = { guestSearchQuery = it },
                        label = { Text("Search guests by name or niche") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_guest_search_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LiveStudio40Engine.LiveStageLayout.entries, key = { it.id }) { layout ->
                            FilterChip(
                                selected = selectedStageLayout == layout,
                                onClick = { selectedStageLayout = layout },
                                label = { Text(layout.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    candidates.forEach { candidate ->
                        val persona = CelebrityCatalog.DIRECTORY.firstOrNull { it.id == candidate.id }
                        val onStage = candidate.inviteStatus == LiveStudio40Engine.GuestInviteStatus.ACCEPTED_ON_STAGE
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${candidate.name} ${if (candidate.isSimulated) "(Simulated)" else "(Real)"}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${candidate.handle} • ${candidate.niche}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                enabled = onStage || liveState.activeGuests.size < LiveStudio40Engine.MAX_GUESTS_ON_STAGE,
                                onClick = {
                                    if (onStage) {
                                        onRemoveGuest(candidate.id)
                                    } else if (persona != null) {
                                        onInviteGuest(persona)
                                    }
                                }
                            ) {
                                Text(if (onStage) "Remove" else "Invite", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showGuestDialog = false }) { Text("Done") } }
        )
    }

    if (showRaidDialog) {
        val raidTargets = remember { CelebrityCatalog.DIRECTORY.take(6) }
        var raidError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showRaidDialog = false },
            title = { Text("Launch Live Raid", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Send your active audience (${formatCompactCount(totalViewers)} viewers) to support another creator. Viewers transfer cleanly without duplicating.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    raidError?.let { err ->
                        Text(err, color = FameRose, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                    raidTargets.forEach { target ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${target.name} (Simulated)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                Text("@${target.handle} • ${target.niche}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(
                                onClick = {
                                    val raidId = "raid_${liveState.sessionId}_${target.id}"
                                    val plan = LiveStudio40Engine.planLiveRaid(
                                        raidId = raidId,
                                        sourceHostHandle = profile.username,
                                        sourceConcurrentViewers = totalViewers,
                                        target = target,
                                        executedRaidIds = executedRaidIds
                                    )
                                    plan.fold(
                                        onSuccess = { p ->
                                            executedRaidIds = executedRaidIds + p.raidId
                                            onSendComment("🚀 Live Raid launched! Sending ${formatCompactCount(p.transferredViewers)} viewers to @${p.targetCreatorHandle}!")
                                            showRaidDialog = false
                                            onRequestEndLive()
                                        },
                                        onFailure = { e ->
                                            raidError = e.message ?: "Unable to launch raid right now."
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("live_raid_target_${target.id}")
                            ) {
                                Text("Raid", fontWeight = FontWeight.ExtraBold, color = FameRose)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRaidDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun LiveControlRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Clean Post-Live Summary Screen:
 * Displays all real collected session metrics (duration, unique, peak, avg, comments,
 * reactions, new followers, new community members, simulated gifts, confirmed coins, retention).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostLiveSummaryView(
    summary: PostLiveSummaryState,
    onViewInsights: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit
) {
    val durMin = summary.durationSeconds / 60L
    val durSec = summary.durationSeconds % 60L
    val durFormatted = "%02d:%02d".format(durMin, durSec)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live Summary", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("post_live_summary_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Stream Thumbnail + Duration Badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                MediaArtwork(mediaKey = summary.coverMediaKey, contentDescription = summary.title, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                ) {
                    Text("Duration $durFormatted", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(summary.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = "Live ended • ${summary.category}" +
                        (if (summary.linkedCommunityName.isNotBlank()) " • ${summary.linkedCommunityName}" else "") +
                        " • Retention ${summary.retentionPct}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3x3 Metric Grid matching FameGram 5.0 Design Reference
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricTile(formatCompactCount(summary.uniqueViewers), "Unique Viewers", Modifier.weight(1f))
                SummaryMetricTile(formatCompactCount(summary.peakConcurrentViewers), "Peak Viewers", Modifier.weight(1f))
                SummaryMetricTile(durFormatted, "Duration", Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricTile(formatCompactCount(summary.totalComments), "Comments", Modifier.weight(1f))
                SummaryMetricTile(formatCompactCount(summary.totalReactions), "Reactions", Modifier.weight(1f))
                SummaryMetricTile("+${formatCompactCount(summary.newFollowersGained)}", "New Followers", Modifier.weight(1f), highlight = FameEmerald)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (summary.linkedCommunityId.isNotBlank()) {
                    SummaryMetricTile("+${formatCompactCount(summary.newCommunityMembersGained)}", "New Members", Modifier.weight(1f), highlight = FameEmerald)
                } else {
                    SummaryMetricTile(formatCompactCount(summary.avgConcurrentViewers), "Avg Viewers", Modifier.weight(1f))
                }
                SummaryMetricTile("${formatCompactCount(summary.simulatedGiftCoins)}c", "Gifts (Sim)", Modifier.weight(1f), highlight = FameGold)
                SummaryMetricTile("+${formatCompactCount(summary.confirmedRevenueCoins)}c", "Revenue (Sim)", Modifier.weight(1f), highlight = FameGold)
            }

            Text(
                text = "Simulated audience & in-game Creator Coins settled once to your wallet.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onViewInsights,
                    colors = ButtonDefaults.buttonColors(containerColor = FameRose),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("post_live_view_insights_btn")
                ) {
                    Text("View Insights", color = Color.White, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onDone,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("post_live_done_button")
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    highlight: Color? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = highlight ?: MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Live Insights & Live History Bottom Sheet:
 * Shows 24h / 7d / 30d window overview, real viewer trend sparkline across past sessions,
 * and full All Live Sessions history.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveInsightsAndHistoryBottomSheet(
    liveSessions: List<LiveStreamSession>,
    activeLive: ActiveLiveUiState? = null,
    onDismiss: () -> Unit
) {
    var windowDays by remember { mutableStateOf(7) }
    val nowMs = remember { System.currentTimeMillis() }
    val filtered = remember(liveSessions, windowDays) {
        val cutoff = nowMs - windowDays.toLong() * 24L * 3_600_000L
        liveSessions.filter { it.startedAtEpochMs >= cutoff || it.startedAtEpochMs == 0L }
    }
    val totalViewers = filtered.sumOf { maxOf(it.uniqueViewers, it.peakConcurrentViewers, it.simulatedViewerCount) } +
        (activeLive?.uniqueViewers ?: 0L)
    val totalFollowers = filtered.sumOf { it.newFollowersGained }
    val totalCommJoins = filtered.sumOf { it.newCommunityMembersGained }
    val totalCoins = filtered.sumOf { maxOf(it.confirmedRevenueCoins, it.simulatedGiftCoins) } +
        (activeLive?.simulatedGiftCoins ?: 0L)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .testTag("live_insights_history_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Live Insights & History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "24h", 7 to "7d", 30 to "30d").forEach { (days, lbl) ->
                    FilterChip(selected = windowDays == days, onClick = { windowDays = days }, label = { Text(lbl, fontWeight = FontWeight.Bold) })
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricTile(formatCompactCount(totalViewers), "Total Viewers", Modifier.weight(1f))
                SummaryMetricTile("+${formatCompactCount(totalFollowers)}", "New Followers", Modifier.weight(1f), highlight = FameEmerald)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricTile("+${formatCompactCount(totalCommJoins)}", "Community Joins", Modifier.weight(1f), highlight = FameEmerald)
                SummaryMetricTile("${formatCompactCount(totalCoins)}c", "Gifts & Revenue", Modifier.weight(1f), highlight = FameGold)
            }

            // Simple Viewer Trend Chart across recent sessions
            val trendPoints = remember(filtered) {
                filtered.take(10).reversed().map { maxOf(it.peakConcurrentViewers, it.simulatedViewerCount).toFloat() }
            }
            if (trendPoints.size >= 2) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Viewer Trend (${trendPoints.size} sessions)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Canvas(modifier = Modifier.fillMaxWidth().height(76.dp)) {
                            val maxVal = (trendPoints.maxOrNull() ?: 1f).coerceAtLeast(1f)
                            val stepX = size.width / (trendPoints.size - 1).coerceAtLeast(1)
                            val path = Path()
                            trendPoints.forEachIndexed { idx, v ->
                                val x = idx * stepX
                                val y = size.height - ((v / maxVal) * (size.height - 12f)) - 6f
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                drawCircle(color = FameRose, radius = 4.dp.toPx(), center = Offset(x, y))
                            }
                            drawPath(path = path, color = FameRose, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                }
            }

            Text("All Live Sessions (${liveSessions.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            if (liveSessions.isEmpty()) {
                Text("No past live sessions yet. Start your first live broadcast to build creator analytics!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                liveSessions.take(20).forEach { s ->
                    val mins = s.durationSeconds / 60L
                    val secs = s.durationSeconds % 60L
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MediaArtwork(
                                mediaKey = s.coverMediaKey,
                                contentDescription = s.title,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.title.ifBlank { "Live Session" }, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${formatCompactCount(maxOf(s.peakConcurrentViewers, s.simulatedViewerCount))} peak • %02d:%02d • +${formatCompactCount(s.confirmedRevenueCoins)}c".format(mins, secs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
