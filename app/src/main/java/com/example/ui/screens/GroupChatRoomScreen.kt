package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.formatClockTime
import com.example.engine.CelebrityCatalog
import com.example.model.ChatMessage
import com.example.model.DirectoryPersona
import com.example.model.GroupChatThread
import com.example.ui.components.LiveAudioWaveformIndicator
import com.example.ui.components.VoiceNoteController
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandLiveRed
import com.example.ui.theme.ChatSentCoral
import com.example.viewmodel.GroupAiUiState
import kotlinx.coroutines.delay

/**
 * Full Group Chat Room with participant management (Add/Remove members, Admin badge),
 * Firestore-persisted messages, real Gemini AI streaming replies, and real MediaRecorder voice messages.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupChatRoomScreen(
    group: GroupChatThread,
    messages: List<ChatMessage>,
    aiState: GroupAiUiState = GroupAiUiState(),
    onBack: () -> Unit,
    onSendGroupMessage: (text: String, messageType: String, mediaUri: String, voiceDurationSec: Long) -> Unit,
    onRetryAiReply: (String) -> Unit = {},
    onAddMember: (DirectoryPersona) -> Unit,
    onRemoveMember: (String) -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var showMembersSheet by remember { mutableStateOf(false) }

    val voiceController = remember(context) { VoiceNoteController(context) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSec by remember { mutableLongStateOf(0L) }
    var playingMsgId by remember { mutableStateOf<String?>(null) }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && voiceController.startRecording()) {
            isRecording = true
            recordingSec = 0L
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1_000L)
            recordingSec++
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceController.releaseAll() }
    }

    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(group.name, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${group.memberIds.size + 1} participants • Admin: You",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandAmber
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("group_chat_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = { showMembersSheet = true },
                    modifier = Modifier.testTag("group_chat_members_btn")
                ) {
                    Icon(Icons.Default.Group, contentDescription = "Manage group members")
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isPlayer = msg.sender == "PLAYER"
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isPlayer) Alignment.End else Alignment.Start
                ) {
                    if (!isPlayer && msg.senderName.isNotBlank()) {
                        Text(
                            text = "${msg.senderName} (AI)",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandAmber,
                            modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isPlayer) ChatSentCoral else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.widthIn(max = 290.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            if (msg.messageType == "VOICE" && msg.mediaUri.isNotBlank()) {
                                val isPlaying = playingMsgId == msg.id
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.clickable {
                                        if (isPlaying) {
                                            voiceController.stopPlayback()
                                            playingMsgId = null
                                        } else {
                                            playingMsgId = msg.id
                                            voiceController.playVoiceNote(
                                                uriOrPath = msg.mediaUri,
                                                onCompleted = { playingMsgId = null },
                                                onError = { playingMsgId = null }
                                            )
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = "Play voice message",
                                        tint = Color.White
                                    )
                                    LiveAudioWaveformIndicator(isActive = isPlaying, barCount = 7)
                                    Text(
                                        text = "${msg.voiceDurationSec.coerceAtLeast(1L)}s",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Text(
                                    text = msg.text,
                                    color = if (isPlayer) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = formatClockTime(msg.createdAt),
                                fontSize = 10.sp,
                                color = if (isPlayer) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (aiState.isStreaming && (aiState.groupId == null || aiState.groupId == group.id)) {
                item(key = "group_streaming_bubble") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = "${aiState.responderName.ifBlank { "Creator" }} (AI)",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandAmber,
                            modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Text(
                                text = aiState.streamingText.ifBlank { "${aiState.responderName.ifBlank { "Creator" }} is typing..." },
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            if (aiState.errorMessage != null && (aiState.groupId == null || aiState.groupId == group.id)) {
                item(key = "group_ai_error") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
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
                            val retryPrompt = aiState.lastFailedPrompt
                            if (retryPrompt != null) {
                                TextButton(onClick = { onRetryAiReply(retryPrompt) }) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Retry group AI reply",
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

        // Composer with real MediaRecorder voice note recording
        if (isRecording) {
            Surface(
                color = BrandLiveRed.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, BrandLiveRed.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiveAudioWaveformIndicator(isActive = true, barColor = BrandLiveRed, barCount = 7)
                        Text("Recording ${recordingSec}s", color = BrandLiveRed, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                voiceController.cancelRecording()
                                isRecording = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) { Text("Cancel") }
                        Button(
                            onClick = {
                                val res = voiceController.stopRecording()
                                isRecording = false
                                if (res != null) {
                                    onSendGroupMessage("Voice message (${res.second}s)", "VOICE", res.first, res.second)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandLiveRed)
                        ) { Text("Send", color = Color.White) }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(500) },
                    placeholder = { Text("Message ${group.name}...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (ok) {
                                    if (voiceController.startRecording()) {
                                        isRecording = true
                                        recordingSec = 0L
                                    }
                                } else {
                                    audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.testTag("group_voice_record_btn")
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Record voice note", tint = ChatSentCoral)
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("group_chat_input")
                )
                Button(
                    onClick = {
                        if (draft.isNotBlank()) {
                            val txt = draft
                            draft = ""
                            onSendGroupMessage(txt, "TEXT", "", 0L)
                        }
                    },
                    enabled = draft.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ChatSentCoral),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(48.dp).testTag("group_chat_send")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send group message", tint = Color.White)
                }
            }
        }
    }

    if (showMembersSheet) {
        ModalBottomSheet(onDismissRequest = { showMembersSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Group Participants (${group.memberIds.size + 1})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("You (Group Admin)", color = BrandAmber, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                group.memberIds.forEachIndexed { idx, memberId ->
                    val name = group.memberNames.getOrNull(idx) ?: memberId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(name, fontWeight = FontWeight.Medium)
                        IconButton(onClick = { onRemoveMember(memberId) }) {
                            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Remove $name", tint = BrandLiveRed)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Add More Creators", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyColumn(
                    modifier = Modifier.height(200.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val available = CelebrityCatalog.DIRECTORY.filter { it.id !in group.memberIds }.take(10)
                    items(available, key = { it.id }) { persona ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAddMember(persona) }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${persona.name} (@${persona.handle})")
                            Icon(Icons.Default.PersonAdd, contentDescription = "Add ${persona.name}", tint = BrandAmber)
                        }
                    }
                }
            }
        }
    }
}
