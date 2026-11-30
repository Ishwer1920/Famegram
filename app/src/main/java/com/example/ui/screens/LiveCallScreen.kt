package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.engine.CelebrityCatalog
import com.example.model.CallSession
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.CameraOffAvatarCanvas
import com.example.ui.components.CameraXLivePreview
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.GlassPillSurface
import com.example.ui.components.LiveAudioWaveformIndicator
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandLiveRed
import com.example.ui.theme.GlassBorderDark
import com.example.viewmodel.ActiveCallUiState
import com.example.webrtc.CallConnectionPhase
import com.example.webrtc.RealtimeSessionEngine

/**
 * Full-screen Editorial Voice & Video Call interface styled directly after the attached UI reference:
 * - Centered animated top audio waveform indicator
 * - Floating top-left PiP local CameraX self-preview with live timer badge
 * - Camera-off circular avatar fallback
 * - Floating circular Mute / Camera / Flip / Speaker / End Call controls
 * - Incoming call Accept / Reject flow
 */
@Composable
fun LiveCallScreen(
    profile: PlayerProfile,
    callState: ActiveCallUiState,
    onAcceptCall: () -> Unit,
    onDeclineOrEnd: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleSpeaker: () -> Unit
) {
    val context = LocalContext.current
    var hasAudioPerm by remember(callState.callId, callState.callType) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPerm by remember(callState.callId, callState.callType) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { res ->
        if (Manifest.permission.RECORD_AUDIO in res) {
            hasAudioPerm = res[Manifest.permission.RECORD_AUDIO] == true
        }
        if (Manifest.permission.CAMERA in res) {
            hasCameraPerm = res[Manifest.permission.CAMERA] == true
        }
    }

    LaunchedEffect(callState.callId, callState.callType) {
        val needed = buildList {
            if (!hasAudioPerm) add(Manifest.permission.RECORD_AUDIO)
            if (callState.callType == "VIDEO" && !hasCameraPerm) add(Manifest.permission.CAMERA)
        }
        if (needed.isNotEmpty()) {
            permLauncher.launch(needed.toTypedArray())
        }
    }

    BackHandler { onDeclineOrEnd() }

    val peer = callState.peer
    val peerName = peer?.name ?: "FameGram Creator"
    val isVideo = callState.callType == "VIDEO"
    val isIncomingRinging = callState.direction == "INCOMING" && callState.phase == CallConnectionPhase.RINGING

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0D))
    ) {
        // Main remote stage (clean editorial dark avatar portrait for simulated peer)
        CameraOffAvatarCanvas(
            avatarMediaKey = "",
            displayName = peerName,
            statusLabel = when (callState.phase) {
                CallConnectionPhase.RINGING -> if (callState.direction == "INCOMING") "Incoming ${callState.callType.lowercase()} call..." else "Ringing..."
                CallConnectionPhase.CONNECTING -> "Establishing WebRTC signaling..."
                CallConnectionPhase.CONNECTED -> "Connected • ${RealtimeSessionEngine.formatCallDuration(callState.durationSeconds)} (AI Character)"
                CallConnectionPhase.RECONNECTING -> "Reconnecting..."
                CallConnectionPhase.ENDED -> "Call Ended"
                CallConnectionPhase.MISSED -> "Missed Call"
                CallConnectionPhase.DECLINED -> "Call Declined"
            },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle vertical vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x9908080B),
                        0.45f to Color.Transparent,
                        1f to Color(0xEB08080B)
                    )
                )
        )

        // Top HUD matching reference UI: centered animated audio waveform + status pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiveAudioWaveformIndicator(
                isActive = callState.phase == CallConnectionPhase.CONNECTED && !callState.micMuted,
                barColor = Color.White,
                barCount = 11
            )
            Text(
                text = peerName,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when (callState.phase) {
                    CallConnectionPhase.RINGING -> if (isIncomingRinging) "Incoming ${callState.callType} Call" else "Calling @${peer?.handle ?: "creator"}..."
                    CallConnectionPhase.CONNECTING -> "Connecting..."
                    CallConnectionPhase.CONNECTED -> RealtimeSessionEngine.formatCallDuration(callState.durationSeconds)
                    else -> "Call Ended"
                },
                color = BrandAmber,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Reference-inspired floating top-left Picture-in-Picture CameraX self-view for Video Calls
        if (isVideo) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.2.dp, GlassBorderDark),
                shadowElevation = 12.dp,
                color = Color(0xFF14141C),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = 86.dp, start = 16.dp)
                    .size(width = 112.dp, height = 156.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    CameraXLivePreview(
                        cameraEnabled = callState.cameraEnabled && hasCameraPerm,
                        useFrontCamera = callState.useFrontCamera,
                        avatarMediaKey = profile.avatarPreset,
                        displayName = profile.displayName,
                        showCameraOffLabel = false,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xBB101015),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(BrandLiveRed)
                            )
                            Text(
                                text = RealtimeSessionEngine.formatCallDuration(callState.durationSeconds),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Bottom control cluster
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = callState.transportNotice,
                color = Color(0xFF9C9AA6),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            if (isIncomingRinging) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    GlassCircleButton(
                        icon = Icons.Default.CallEnd,
                        contentDescription = "Decline incoming call",
                        onClick = onDeclineOrEnd,
                        size = 64.dp,
                        inactiveBackground = BrandLiveRed,
                        modifier = Modifier.testTag("call_decline_button")
                    )
                    GlassCircleButton(
                        icon = if (isVideo) Icons.Default.Videocam else Icons.Default.Call,
                        contentDescription = "Accept incoming call",
                        onClick = onAcceptCall,
                        size = 64.dp,
                        inactiveBackground = BrandEmerald,
                        modifier = Modifier.testTag("call_accept_button")
                    )
                }
            } else {
                GlassPillSurface(shape = RoundedCornerShape(34.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassCircleButton(
                            icon = if (callState.micMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = "Toggle call microphone",
                            onClick = onToggleMic,
                            active = !callState.micMuted,
                            modifier = Modifier.testTag("call_toggle_mic")
                        )
                        if (isVideo) {
                            GlassCircleButton(
                                icon = if (callState.cameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                contentDescription = "Toggle call camera",
                                onClick = onToggleCamera,
                                active = callState.cameraEnabled,
                                modifier = Modifier.testTag("call_toggle_camera")
                            )
                            GlassCircleButton(
                                icon = Icons.Default.Cameraswitch,
                                contentDescription = "Switch camera",
                                onClick = onFlipCamera,
                                modifier = Modifier.testTag("call_flip_camera")
                            )
                        }
                        GlassCircleButton(
                            icon = if (callState.speakerEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle speaker",
                            onClick = onToggleSpeaker,
                            active = callState.speakerEnabled,
                            modifier = Modifier.testTag("call_toggle_speaker")
                        )
                        GlassCircleButton(
                            icon = Icons.Default.CallEnd,
                            contentDescription = "End call",
                            onClick = onDeclineOrEnd,
                            inactiveBackground = BrandLiveRed,
                            modifier = Modifier.testTag("call_end_button")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Call History & Missed Calls log with one-tap Voice & Video redial.
 */
@Composable
fun CallHistoryScreen(
    calls: List<CallSession>,
    onStartCall: (DirectoryPersona, String) -> Unit,
    onSimulateIncomingCall: (DirectoryPersona, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("call_history_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "Calls",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    onClick = {
                        val sample = CelebrityCatalog.DIRECTORY.random()
                        onSimulateIncomingCall(sample, "VIDEO")
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.testTag("call_test_incoming")
                ) {
                    Text(
                        text = "Test Incoming",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    ) { padding ->
        if (calls.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Default.Call,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp)
                    )
                    Text("No calls yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Start a Voice or Video Call from any chat room or creator profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(calls, key = { it.id }) { call ->
                    val persona = CelebrityCatalog.findById(call.peerId) ?: CelebrityCatalog.DIRECTORY.first()
                    val isMissed = call.status == "MISSED" || call.status == "DECLINED"
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when {
                                    isMissed -> Icons.Default.CallMissed
                                    call.direction == "INCOMING" -> Icons.Default.CallReceived
                                    else -> Icons.Default.CallMade
                                },
                                contentDescription = call.status,
                                tint = if (isMissed) BrandLiveRed else BrandEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(call.peerName, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${call.callType} • ${call.status} • ${RealtimeSessionEngine.formatCallDuration(call.durationSeconds)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isMissed) BrandLiveRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onStartCall(persona, "VOICE") }) {
                                Icon(Icons.Default.Call, contentDescription = "Voice redial")
                            }
                            IconButton(onClick = { onStartCall(persona, "VIDEO") }) {
                                Icon(Icons.Default.Videocam, contentDescription = "Video redial")
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}
