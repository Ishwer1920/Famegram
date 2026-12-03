package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.filled.Speed
import com.example.core.formatCompactCount
import com.example.engine.CelebrityCatalog
import com.example.engine.LiveQuickReaction
import com.example.model.DirectoryPersona
import com.example.model.LiveChatMessage
import com.example.model.PlayerProfile
import com.example.ui.components.AnimatedCompactCounterText
import com.example.ui.components.CameraOffAvatarCanvas
import com.example.ui.components.CameraXLivePreview
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.GlassMetricPill
import com.example.ui.components.GlassPillSurface
import com.example.ui.components.LiveBadgePill
import com.example.ui.components.MediaArtwork
import com.example.ui.components.MiniSparkline
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCopperSoft
import com.example.ui.theme.BrandLiveRed
import com.example.ui.theme.GlassBorderDark
import com.example.ui.theme.GlassPanelDark
import com.example.viewmodel.ActiveLiveUiState
import com.example.webrtc.RealtimeSessionEngine

private val LIVE_CATEGORIES = listOf(
    "Just Chatting", "Music", "Gaming", "Fashion", "Fitness", "Tech", "Travel", "Creator Q&A"
)

private val LIVE_AUDIENCES = listOf("PUBLIC", "FOLLOWERS", "CLOSE_FRIENDS")

/**
 * Full-featured Go Live Setup + Cinematic Live Broadcast Studio styled directly after
 * the matte charcoal & glassmorphic reference UI.
 *
 * Includes real CameraX front/rear preview, camera-off centered avatar fallback, mic toggle,
 * 2x3 multi-guest stage, Firestore-persisted live chat, moderation controls, and honest
 * signaling/transport transparency.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoLiveScreen(
    profile: PlayerProfile,
    liveState: ActiveLiveUiState,
    chatMessages: List<LiveChatMessage>,
    onStartLive: (
        title: String,
        category: String,
        audience: String,
        coverMediaKey: String,
        cameraEnabled: Boolean,
        micEnabled: Boolean,
        useFrontCamera: Boolean
    ) -> Unit,
    onToggleCamera: () -> Unit,
    onToggleMic: () -> Unit,
    onFlipCamera: () -> Unit,
    onSendComment: (String) -> Unit,
    onSendHeart: () -> Unit,
    onToggleSlowChat: () -> Unit = {},
    onSendQuickReaction: (LiveQuickReaction) -> Unit = { onSendHeart() },
    onInviteGuest: (DirectoryPersona) -> Unit,
    onRemoveGuest: (String) -> Unit,
    onMuteViewer: (String) -> Unit,
    onEndLive: () -> Unit,
    onShareLive: () -> Unit,
    onBack: () -> Unit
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
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPerm = results[Manifest.permission.CAMERA] == true || hasCameraPerm
        hasMicPerm = results[Manifest.permission.RECORD_AUDIO] == true || hasMicPerm
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPerm || !hasMicPerm) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    BackHandler {
        if (liveState.isLive) {
            onEndLive()
        }
        onBack()
    }

    if (!liveState.isLive) {
        PreLiveSetupScreen(
            profile = profile,
            hasCameraPerm = hasCameraPerm,
            hasMicPerm = hasMicPerm,
            onRequestPermissions = {
                permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
            },
            onStartLive = onStartLive,
            onBack = onBack
        )
    } else {
        ActiveLiveStudioScreen(
            profile = profile,
            liveState = liveState,
            hasCameraPerm = hasCameraPerm,
            chatMessages = chatMessages,
            onToggleCamera = onToggleCamera,
            onToggleMic = onToggleMic,
            onFlipCamera = onFlipCamera,
            onSendComment = onSendComment,
            onSendHeart = onSendHeart,
            onToggleSlowChat = onToggleSlowChat,
            onSendQuickReaction = onSendQuickReaction,
            onInviteGuest = onInviteGuest,
            onRemoveGuest = onRemoveGuest,
            onMuteViewer = onMuteViewer,
            onEndLive = {
                onEndLive()
                onBack()
            },
            onShareLive = onShareLive
        )
    }
}

@Composable
private fun PreLiveSetupScreen(
    profile: PlayerProfile,
    hasCameraPerm: Boolean,
    hasMicPerm: Boolean,
    onRequestPermissions: () -> Unit,
    onStartLive: (String, String, String, String, Boolean, Boolean, Boolean) -> Unit,
    onBack: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Just Chatting") }
    var audience by remember { mutableStateOf("PUBLIC") }
    var coverMediaKey by remember { mutableStateOf("preset_studio") }
    var cameraEnabled by remember { mutableStateOf(true) }
    var micEnabled by remember { mutableStateOf(true) }
    var useFrontCamera by remember { mutableStateOf(true) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) coverMediaKey = uri.toString()
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0D))) {
        // Real CameraX preview background (or clean circular avatar when camera is toggled off)
        CameraXLivePreview(
            cameraEnabled = cameraEnabled && hasCameraPerm,
            useFrontCamera = useFrontCamera,
            avatarMediaKey = profile.avatarPreset,
            displayName = profile.displayName,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle editorial vignette for legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xA608080B), Color(0x2808080B), Color(0xE808080B))
                    )
                )
        )

        // Top controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCircleButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Exit Go Live setup",
                onClick = onBack,
                modifier = Modifier.testTag("go_live_back")
            )
            LiveBadgePill(text = "LIVE STUDIO")
            GlassCircleButton(
                icon = Icons.Default.Cameraswitch,
                contentDescription = "Switch front and rear camera",
                onClick = { useFrontCamera = !useFrontCamera },
                modifier = Modifier.testTag("go_live_pre_flip")
            )
        }

        // Bottom glass setup panel
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasCameraPerm || !hasMicPerm) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xCC241818),
                    border = BorderStroke(1.dp, BrandLiveRed.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Camera & Microphone permissions needed for live video/audio.",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandLiveRed),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Grant", fontSize = 12.sp)
                        }
                    }
                }
            }

            GlassPillSurface(
                shape = RoundedCornerShape(26.dp),
                containerColor = Color(0xCC121218)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 90) title = it },
                        label = { Text("Live Stream Title", color = Color(0xFFA9A7B4)) },
                        placeholder = { Text("Late night creator studio Q&A...", color = Color(0xFF706E7B)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = BrandAmber,
                            unfocusedBorderColor = GlassBorderDark
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("go_live_title_input")
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LIVE_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat, fontSize = 12.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LIVE_AUDIENCES.forEach { aud ->
                                FilterChip(
                                    selected = audience == aud,
                                    onClick = { audience = aud },
                                    label = { Text(aud.replace("_", " "), fontSize = 11.sp) }
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                coverPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("go_live_cover_picker")
                        ) {
                            Icon(
                                Icons.Default.PhotoLibrary,
                                contentDescription = "Pick live cover thumbnail",
                                tint = BrandAmber
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassCircleButton(
                            icon = if (cameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                            contentDescription = "Toggle camera",
                            onClick = { cameraEnabled = !cameraEnabled },
                            active = cameraEnabled,
                            modifier = Modifier.testTag("go_live_pre_camera_toggle")
                        )
                        GlassCircleButton(
                            icon = if (micEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                            contentDescription = "Toggle microphone",
                            onClick = { micEnabled = !micEnabled },
                            active = micEnabled,
                            modifier = Modifier.testTag("go_live_pre_mic_toggle")
                        )
                        Button(
                            onClick = {
                                onStartLive(
                                    title,
                                    category,
                                    audience,
                                    coverMediaKey,
                                    cameraEnabled,
                                    micEnabled,
                                    useFrontCamera
                                )
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandLiveRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("go_live_start_button")
                        ) {
                            Text("Go Live Now", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveLiveStudioScreen(
    profile: PlayerProfile,
    liveState: ActiveLiveUiState,
    hasCameraPerm: Boolean,
    chatMessages: List<LiveChatMessage>,
    onToggleCamera: () -> Unit,
    onToggleMic: () -> Unit,
    onFlipCamera: () -> Unit,
    onSendComment: (String) -> Unit,
    onSendHeart: () -> Unit,
    onToggleSlowChat: () -> Unit,
    onSendQuickReaction: (LiveQuickReaction) -> Unit,
    onInviteGuest: (DirectoryPersona) -> Unit,
    onRemoveGuest: (String) -> Unit,
    onMuteViewer: (String) -> Unit,
    onEndLive: () -> Unit,
    onShareLive: () -> Unit
) {
    var commentDraft by remember { mutableStateOf("") }
    var showGuestSheet by remember { mutableStateOf(false) }
    var showTransportInfo by remember { mutableStateOf(false) }
    var moderationTarget by remember { mutableStateOf<LiveChatMessage?>(null) }
    var viewerHistory by remember(liveState.sessionId) { mutableStateOf(listOf(liveState.simulatedViewerCount)) }
    var hypeState by remember(liveState.sessionId) { mutableStateOf(com.example.engine.ViralGameplayEngine.LiveHypeState()) }
    LaunchedEffect(liveState.simulatedViewerCount) {
        if (viewerHistory.lastOrNull() != liveState.simulatedViewerCount) {
            viewerHistory = (viewerHistory + liveState.simulatedViewerCount).takeLast(24)
            hypeState = com.example.engine.ViralGameplayEngine.applyLiveInteraction(hypeState, 1)
            val gift = com.example.engine.ViralGameplayEngine.rollSuperGift(
                activeViewers = liveState.simulatedViewerCount,
                hypeMultiplier = hypeState.hypeMultiplier
            )
            if (gift > 0L) {
                hypeState = hypeState.copy(totalSuperGiftCoins = hypeState.totalSuperGiftCoins + gift)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0D))) {
        // Main stage: either single full-screen host CameraX OR 2x3 multi-guest stage matching reference UI
        if (liveState.activeGuests.isEmpty()) {
            CameraXLivePreview(
                cameraEnabled = liveState.cameraEnabled && hasCameraPerm,
                useFrontCamera = liveState.useFrontCamera,
                avatarMediaKey = profile.avatarPreset,
                displayName = profile.displayName,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = 64.dp, bottom = 220.dp, start = 12.dp, end = 12.dp)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .aspectRatio(0.85f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF181820))
                        ) {
                            CameraXLivePreview(
                                cameraEnabled = liveState.cameraEnabled && hasCameraPerm,
                                useFrontCamera = liveState.useFrontCamera,
                                avatarMediaKey = profile.avatarPreset,
                                displayName = profile.displayName,
                                showCameraOffLabel = false,
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = "You (Host)",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .background(Color(0x99000000), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    items(liveState.activeGuests, key = { it.id }) { guest ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(0.85f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF1A1A24))
                                .clickable { onRemoveGuest(guest.id) }
                        ) {
                            CameraOffAvatarCanvas(
                                avatarMediaKey = "",
                                displayName = guest.name,
                                statusLabel = "Guest (Simulated)",
                                showStatusLabel = false,
                                modifier = Modifier.fillMaxSize()
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color(0xAA000000))
                                    .padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = guest.name.substringBefore(" "),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Sim • Tap to remove",
                                    color = BrandAmber,
                                    fontSize = 8.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom atmospheric scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x8808080B),
                        0.35f to Color.Transparent,
                        0.68f to Color(0xAA08080B),
                        1f to Color(0xF008080B)
                    )
                )
        )

        // Top HUD: Host pill + elapsed time + transport info + End button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassPillSurface(shape = RoundedCornerShape(24.dp)) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiveBadgePill(text = "LIVE")
                        Text(
                            text = RealtimeSessionEngine.formatCallDuration(liveState.elapsedSeconds),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• ${liveState.realViewerCount} real",
                            color = Color(0xFF9EE7B8),
                            fontSize = 11.sp
                        )
                        AnimatedCompactCounterText(
                            targetValue = liveState.simulatedViewerCount,
                            prefix = "• ",
                            suffix = " sim",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = BrandAmber,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("live_simulated_viewer_count")
                        )
                        if (liveState.slowChatEnabled) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = BrandCopper.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, BrandCopperSoft)
                            ) {
                                Text(
                                    text = "SLOW",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${liveState.audiencePhaseLabel} • ${liveState.discoveryBoostLabel}",
                        color = Color(0xFFD2D0DC),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassCircleButton(
                    icon = Icons.Default.Info,
                    contentDescription = "Live transport info",
                    onClick = { showTransportInfo = !showTransportInfo },
                    size = 44.dp
                )
                GlassCircleButton(
                    icon = Icons.Default.Close,
                    contentDescription = "End live stream",
                    onClick = onEndLive,
                    size = 44.dp,
                    inactiveBackground = BrandLiveRed.copy(alpha = 0.85f),
                    modifier = Modifier.testTag("go_live_end_button")
                )
            }
        }

        if (showTransportInfo) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xE014141C),
                border = BorderStroke(1.dp, GlassBorderDark),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 74.dp, start = 16.dp, end = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Audience Telemetry (${liveState.audienceTierLabel})",
                        color = BrandAmber,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Real viewers: ${liveState.realViewerCount} • Simulated audience: ${formatCompactCount(liveState.simulatedViewerCount)} (Cap: ${formatCompactCount(liveState.configuredViewerCap)})\nPhase: ${liveState.audiencePhaseLabel} • ${liveState.discoveryBoostLabel}",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (viewerHistory.size >= 2) {
                        MiniSparkline(
                            points = viewerHistory,
                            lineColor = BrandAmber,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                        )
                    }
                    Text(
                        text = "Hype Combo: ${hypeState.hypeMultiplier}x${if (hypeState.viralSurgeActive) " VIRAL SURGE" else ""} • Super-Gifts: +${formatCompactCount(hypeState.totalSuperGiftCoins)} coins",
                        color = com.example.ui.theme.NeonCyan,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = liveState.transportNotice,
                        color = Color(0xFFDAD7E3),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Floating Quick Reactions column on right edge (Phase 15)
        if (liveState.floatingReactions.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                liveState.floatingReactions.takeLast(6).forEach { floating ->
                    Surface(
                        shape = CircleShape,
                        color = Color(0x88141316),
                        border = BorderStroke(1.dp, BrandCopper.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = floating.reaction.emoji,
                            fontSize = 22.sp,
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                }
            }
        }

        // Bottom Editorial Live Studio Controls + Glass Live Chat (matching reference UI)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Host name & stream title banner
            Text(
                text = profile.displayName,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = liveState.title,
                color = Color(0xFFC8C6D3),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Translucent glass scrolling live chat
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(chatMessages.takeLast(12), key = { it.id }) { msg ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x9914141B),
                        border = BorderStroke(1.dp, GlassBorderDark),
                        modifier = Modifier.clickable {
                            if (msg.senderHandle != profile.username && msg.messageType != "SYSTEM") {
                                moderationTarget = msg
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "@${msg.senderHandle}",
                                color = if (msg.isSimulatedAccount) BrandAmber else Color(0xFF9EE7B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = msg.text,
                                color = Color.White,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 5-button circular action strip matching the attached reference image
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    icon = if (liveState.cameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                    contentDescription = "Toggle live camera",
                    onClick = onToggleCamera,
                    active = liveState.cameraEnabled,
                    modifier = Modifier.testTag("live_toggle_camera")
                )
                GlassCircleButton(
                    icon = if (liveState.micEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                    contentDescription = "Toggle live microphone",
                    onClick = onToggleMic,
                    active = liveState.micEnabled,
                    modifier = Modifier.testTag("live_toggle_mic")
                )
                GlassCircleButton(
                    icon = Icons.Default.PersonAdd,
                    contentDescription = "Invite live guest",
                    onClick = { showGuestSheet = true },
                    badgeCount = liveState.guestRequestHandles.size,
                    modifier = Modifier.testTag("live_invite_guest")
                )
                GlassCircleButton(
                    icon = Icons.Default.Cameraswitch,
                    contentDescription = "Flip camera",
                    onClick = onFlipCamera,
                    modifier = Modifier.testTag("live_flip_camera")
                )
                GlassCircleButton(
                    icon = Icons.Default.Share,
                    contentDescription = "Share live stream",
                    onClick = onShareLive,
                    modifier = Modifier.testTag("live_share_button")
                )
            }

            // Reference-inspired 3 glass metric pills (Requests / Audience / Hearts)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassMetricPill(
                    icon = Icons.Default.FrontHand,
                    count = liveState.guestRequestHandles.size.toLong(),
                    contentDescription = "Guest requests",
                    onClick = { showGuestSheet = true },
                    modifier = Modifier.weight(1f)
                )
                GlassMetricPill(
                    icon = Icons.Default.Headphones,
                    count = liveState.realViewerCount + liveState.simulatedViewerCount,
                    contentDescription = "Audience viewers",
                    onClick = { showTransportInfo = !showTransportInfo },
                    modifier = Modifier.weight(1f)
                )
                GlassMetricPill(
                    icon = Icons.Default.Favorite,
                    count = liveState.likeCount,
                    contentDescription = "Send heart reaction",
                    onClick = { onSendQuickReaction(LiveQuickReaction.HEART) },
                    tint = BrandLiveRed,
                    modifier = Modifier.weight(1f).testTag("live_heart_pill")
                )
            }

            // Phase 14 & 15: Five Quick Live Reactions + Slow Chat Mode toggle beside reactions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiveQuickReaction.entries.forEach { reaction ->
                        Surface(
                            shape = CircleShape,
                            color = GlassPanelDark,
                            border = BorderStroke(1.dp, GlassBorderDark),
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable { onSendQuickReaction(reaction) }
                                .testTag("live_reaction_${reaction.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = reaction.emoji, fontSize = 19.sp)
                            }
                        }
                    }
                }

                // Slow Chat Mode toggle button right next to reactions
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (liveState.slowChatEnabled) BrandCopper else GlassPanelDark,
                    border = BorderStroke(
                        1.dp,
                        if (liveState.slowChatEnabled) BrandCopperSoft else GlassBorderDark
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onToggleSlowChat() }
                        .testTag("live_slow_chat_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = "Toggle Slow Chat Mode",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (liveState.slowChatEnabled) "Slow ON" else "Slow",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Live comment composer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = { commentDraft = it },
                    placeholder = { Text("Say something in live chat...", color = Color(0xFF9E9BA8), fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = GlassPanelDark,
                        unfocusedContainerColor = GlassPanelDark,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = BrandAmber,
                        unfocusedBorderColor = GlassBorderDark
                    ),
                    modifier = Modifier.weight(1f).testTag("live_chat_input")
                )
                GlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send live comment",
                    onClick = {
                        if (commentDraft.isNotBlank()) {
                            onSendComment(commentDraft)
                            commentDraft = ""
                        }
                    },
                    active = commentDraft.isNotBlank(),
                    modifier = Modifier.testTag("live_chat_send")
                )
            }
        }
    }

    if (showGuestSheet) {
        ModalBottomSheet(
            onDismissRequest = { showGuestSheet = false },
            containerColor = Color(0xFF14141B),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Invite Live Guests (2x3 Stage)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Simulated FameGram characters can join your live stage for collaborative creator streams.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9C9AA6)
                )
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CelebrityCatalog.DIRECTORY.take(10), key = { it.id }) { persona ->
                        val isJoined = liveState.activeGuests.any { it.id == persona.id }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF1E1E27),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(persona.name, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("@${persona.handle} • ${persona.category}", fontSize = 12.sp, color = Color(0xFF9C9AA6))
                                }
                                Button(
                                    onClick = {
                                        if (isJoined) onRemoveGuest(persona.id) else onInviteGuest(persona)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isJoined) Color(0xFF343442) else BrandAmber,
                                        contentColor = if (isJoined) Color.White else Color(0xFF141008)
                                    )
                                ) {
                                    Text(if (isJoined) "Remove" else "Invite", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    moderationTarget?.let { msg ->
        ModalBottomSheet(
            onDismissRequest = { moderationTarget = null },
            containerColor = Color(0xFF14141B),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Moderate @${msg.senderHandle}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("\"${msg.text}\"", color = Color(0xFFB5B2C2), style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = {
                        onMuteViewer(msg.senderHandle)
                        moderationTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandLiveRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mute Viewer in This Stream")
                }
            }
        }
    }
}
