package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.engine.CollaboratorAccessEngine
import com.example.engine.DemoCommunityAccount
import com.example.engine.MediaLibraryCatalog
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.StoryCanvasCodec
import com.example.engine.StoryCanvasLayout
import com.example.engine.StoryCountdownEngine
import com.example.engine.StoryStickerTransform
import com.example.engine.StoryTextOverlayItem
import com.example.model.PlayerProfile
import com.example.model.SimulatedFollower
import com.example.ui.components.AccountSearchPickerSheet
import com.example.ui.components.CloseFriendsManagerSheet
import com.example.ui.components.CuratedMediaPickerSheet
import com.example.ui.components.MediaArtwork
import com.example.ui.components.StoryCanvasReadOnlyOverlayLayer
import com.example.ui.components.StoryTextOverlayChip
import com.example.ui.components.StudioVideoPreviewPlayer
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

private enum class StoryToolSheet {
    NONE, TEXT, STICKER, LOCATION, POLL, QUESTION, COUNTDOWN, MUSIC, AUDIENCE
}

private val STORY_TEXT_COLORS = listOf(
    "#FFFFFF", "#111118", "#DF2C83", "#F59E0B", "#10B981", "#38BDF8", "#A78BFA"
)
private val STORY_FONT_STYLES = listOf("SANS", "BOLD", "SERIF", "MONO")
private val STORY_BG_STYLES = listOf("NONE", "FROSTED", "SOLID", "ACCENT")
private val STORY_OPTIONAL_STICKERS = listOf(
    "NEW DROP", "BEHIND THE SCENES", "LIMITED", "ASK ME", "VIBE CHECK", "MOOD"
)

/**
 * Full-Screen 9:16 Modern Story Editor & Final Preview (Phases 9 & 10).
 * - Zero forced defaults (text, sticker, location, poll, countdown, music all start empty & optional).
 * - Interactive draggable canvas for text overlays, location, sticker, poll, and countdown.
 * - Full-screen Final Story Preview before publishing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryEditorScreen(
    profile: PlayerProfile,
    followers: List<SimulatedFollower>,
    mediaType: String,
    mediaKey: String,
    videoUrl: String,
    isPublishing: Boolean,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onOpenCamera: () -> Unit,
    onSelectCuratedMedia: (String) -> Unit,
    onUpdateCloseFriends: (List<String>) -> Unit,
    onPublishStoryPayload: (StoryPublishPayload) -> Unit,
    onNavigateAfterPublish: () -> Unit,
    creatorProfiles: List<com.example.model.CreatorProfileSlot> = emptyList()
) {
    // Story elements — ALL optional & empty by default
    var textItems by remember { mutableStateOf<List<StoryTextOverlayItem>>(emptyList()) }
    var selectedTextId by remember { mutableStateOf<String?>(null) }

    var sticker by remember { mutableStateOf("") }
    var stickerTransform by remember { mutableStateOf(StoryStickerTransform(0.5f, 0.24f)) }

    var location by remember { mutableStateOf("") }
    var locationTransform by remember { mutableStateOf(StoryStickerTransform(0.5f, 0.16f)) }

    var pollQuestion by remember { mutableStateOf("") }
    var pollOptions by remember { mutableStateOf(listOf("", "")) }
    var pollTransform by remember { mutableStateOf(StoryStickerTransform(0.5f, 0.64f)) }

    var questionPrompt by remember { mutableStateOf("") }

    var countdownTitle by remember { mutableStateOf("") }
    var countdownEpochMs by remember { mutableLongStateOf(0L) }
    var countdownTimezone by remember { mutableStateOf(TimeZone.getDefault().id) }
    var countdownTransform by remember { mutableStateOf(StoryStickerTransform(0.5f, 0.50f)) }

    // Optional music — empty by default, never forced
    var musicTrack by remember { mutableStateOf("") }
    var showTrendingMusicSuggestions by remember { mutableStateOf(false) }
    var keepOriginalAudio by remember { mutableStateOf(true) }
    var previewMusicPlaying by remember { mutableStateOf(false) }
    var previewMusicMuted by remember { mutableStateOf(false) }

    // Audience — Public default, Close Friends check
    var audience by remember { mutableStateOf("PUBLIC") }
    var promotedSiblingSlot by remember { mutableStateOf<com.example.model.CreatorProfileSlot?>(null) }
    var selectedStoryCollaborator by remember { mutableStateOf<DemoCommunityAccount?>(null) }
    var showStoryCollabPicker by remember { mutableStateOf(false) }
    val activePid = remember(profile.activeProfileId) {
        com.example.engine.ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
    }
    val activeCollabId = remember(activePid) {
        CollaboratorAccessEngine.collabIdFor(activePid)
    }
    val siblingProfiles = remember(creatorProfiles, activePid) {
        creatorProfiles.filter { it.id != activePid && it.username.isNotBlank() }
    }
    val siblingPickerAccounts = remember(siblingProfiles) {
        siblingProfiles.map { slot ->
            DemoCommunityAccount(
                id = "own_slot_${slot.id}",
                displayName = slot.displayName.ifBlank { slot.username },
                handle = slot.username,
                bio = "Your Profile • ${CollaboratorAccessEngine.collabIdFor(slot.id)}",
                avatarColorHex = "#E1306C",
                initials = slot.displayName.ifBlank { slot.username }.take(2).uppercase(),
                isDemoAccount = false
            )
        }
    }

    // Sheets & Modals
    var activeSheet by remember { mutableStateOf(StoryToolSheet.NONE) }
    var showPresetsSheet by remember { mutableStateOf(false) }
    var showCloseFriendsSheet by remember { mutableStateOf(false) }
    var showFinalPreview by remember { mutableStateOf(false) }

    val resolvedMediaKey = mediaKey.ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY }
    val isVideo = mediaType == "VIDEO" && videoUrl.isNotBlank()
    val cleanPollOptions = remember(pollOptions) { pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(4) }
    val hasActivePoll = pollQuestion.isNotBlank() && cleanPollOptions.size >= 2
    val hasActiveCountdown = countdownEpochMs > 0L

    val canvasLayout = remember(textItems, stickerTransform, locationTransform, pollTransform, countdownTransform) {
        StoryCanvasLayout(
            textItems = textItems,
            stickerTransform = stickerTransform,
            locationTransform = locationTransform,
            pollTransform = pollTransform,
            countdownTransform = countdownTransform
        )
    }

    fun buildPublishPayload(): StoryPublishPayload {
        val summaryText = textItems.firstOrNull()?.text.orEmpty()
        return StoryPublishPayload(
            mediaType = if (isVideo) "VIDEO" else "PHOTO",
            mediaKey = resolvedMediaKey,
            overlayText = summaryText,
            sticker = sticker.trim(),
            musicTrack = musicTrack.trim(),
            videoUrl = if (isVideo) videoUrl else "",
            mentions = emptyList(),
            location = location.trim(),
            pollQuestion = if (hasActivePoll) pollQuestion.trim() else "",
            pollOptions = if (hasActivePoll) cleanPollOptions else emptyList(),
            questionPrompt = questionPrompt.trim(),
            countdownTitle = if (hasActiveCountdown) countdownTitle.trim().ifBlank { "Event Countdown" } else "",
            countdownEpochMs = if (hasActiveCountdown) countdownEpochMs else 0L,
            countdownTimezone = if (hasActiveCountdown) countdownTimezone else "",
            linkUrl = "",
            audience = audience,
            keepOriginalAudio = keepOriginalAudio,
            canvasElementsJson = StoryCanvasCodec.encode(canvasLayout),
            promotedProfileId = promotedSiblingSlot?.id.orEmpty(),
            promotedProfileHandle = promotedSiblingSlot?.username.orEmpty(),
            promotedProfileDisplayName = promotedSiblingSlot?.displayName.orEmpty(),
            collaboratorHandle = selectedStoryCollaborator?.handle.orEmpty(),
            collaboratorDisplayName = selectedStoryCollaborator?.displayName.orEmpty()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Media Source Strip (Gallery Photo, Gallery Video, Camera, Curated Presets)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                StoryMediaActionChip(
                    icon = Icons.Default.PhotoLibrary,
                    label = "Photo",
                    onClick = onPickPhoto,
                    tag = "story_pick_photo_btn"
                )
            }
            item {
                StoryMediaActionChip(
                    icon = Icons.Default.Videocam,
                    label = "Video",
                    onClick = onPickVideo,
                    tag = "story_pick_video_btn"
                )
            }
            item {
                StoryMediaActionChip(
                    icon = Icons.Default.CameraAlt,
                    label = "Camera",
                    onClick = onOpenCamera,
                    tag = "story_camera_btn"
                )
            }
            item {
                StoryMediaActionChip(
                    icon = Icons.Default.AutoAwesome,
                    label = "Curated Visuals",
                    onClick = { showPresetsSheet = true },
                    tag = "story_curated_presets_btn"
                )
            }
        }

        // 2. Full 9:16 Interactive Story Canvas
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0A0910),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f)
                .testTag("story_editor_canvas")
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                // Background Media Layer
                if (isVideo) {
                    var storyVideoMuted by remember(videoUrl, keepOriginalAudio) { mutableStateOf(!keepOriginalAudio) }
                    var storyVideoVolume by remember(videoUrl) { mutableFloatStateOf(1f) }
                    StudioVideoPreviewPlayer(
                        videoUrl = videoUrl,
                        thumbnailMediaKey = resolvedMediaKey,
                        isMuted = storyVideoMuted,
                        volume = storyVideoVolume,
                        onToggleMute = { storyVideoMuted = !storyVideoMuted },
                        onVolumeChange = { storyVideoVolume = it },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    MediaArtwork(
                        mediaKey = resolvedMediaKey,
                        contentDescription = "Story background",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Subtle top/bottom contrast gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x77000000),
                                0.18f to Color.Transparent,
                                0.80f to Color.Transparent,
                                1f to Color(0xAA000000)
                            )
                        )
                )

                // Top floating status chips (Audience & Optional Music)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xB312111C),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { activeSheet = StoryToolSheet.AUDIENCE }
                            .testTag("story_audience_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = when (audience) {
                                    "CLOSE_FRIENDS" -> Icons.Default.Star
                                    "FOLLOWERS" -> Icons.Default.Group
                                    else -> Icons.Default.Public
                                },
                                contentDescription = "Audience",
                                tint = if (audience == "CLOSE_FRIENDS") BrandEmerald else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = when (audience) {
                                    "CLOSE_FRIENDS" -> "Close Friends (${profile.closeFriendsIds.size})"
                                    "FOLLOWERS" -> "Followers"
                                    else -> "Public"
                                },
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (musicTrack.isNotBlank()) {
                        Surface(
                            color = Color(0xB312111C),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { activeSheet = StoryToolSheet.MUSIC }
                                .testTag("story_music_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(13.dp))
                                Text(
                                    text = musicTrack,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Right-side floating vertical creative tool rail (non-obstructive)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 56.dp, end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StoryToolRailButton(
                        icon = Icons.Default.TextFields,
                        label = "Text",
                        active = textItems.isNotEmpty(),
                        tag = "story_tool_text",
                        onClick = {
                            if (textItems.isEmpty()) {
                                val newId = "txt_${System.currentTimeMillis()}"
                                textItems = listOf(
                                    StoryTextOverlayItem(
                                        id = newId,
                                        text = "Tap to edit text",
                                        xFrac = 0.5f,
                                        yFrac = 0.36f
                                    )
                                )
                                selectedTextId = newId
                            } else if (selectedTextId == null) {
                                selectedTextId = textItems.first().id
                            }
                            activeSheet = StoryToolSheet.TEXT
                        }
                    )
                    StoryToolRailButton(
                        icon = Icons.Default.EmojiEmotions,
                        label = "Sticker",
                        active = sticker.isNotBlank(),
                        tag = "story_tool_sticker",
                        onClick = { activeSheet = StoryToolSheet.STICKER }
                    )
                    StoryToolRailButton(
                        icon = Icons.Default.LocationOn,
                        label = "Location",
                        active = location.isNotBlank(),
                        tag = "story_tool_location",
                        onClick = { activeSheet = StoryToolSheet.LOCATION }
                    )
                    StoryToolRailButton(
                        icon = Icons.Default.Poll,
                        label = "Poll",
                        active = hasActivePoll,
                        tag = "story_tool_poll",
                        onClick = { activeSheet = StoryToolSheet.POLL }
                    )
                    StoryToolRailButton(
                        icon = Icons.Default.QuestionAnswer,
                        label = "Q&A",
                        active = questionPrompt.isNotBlank(),
                        tag = "story_tool_question",
                        onClick = { activeSheet = StoryToolSheet.QUESTION }
                    )
                    StoryToolRailButton(
                        icon = Icons.Default.Timer,
                        label = "Timer",
                        active = hasActiveCountdown,
                        tag = "story_tool_countdown",
                        onClick = { activeSheet = StoryToolSheet.COUNTDOWN }
                    )
                    StoryToolRailButton(
                        icon = Icons.Default.MusicNote,
                        label = "Music",
                        active = musicTrack.isNotBlank(),
                        tag = "story_tool_music",
                        onClick = { activeSheet = StoryToolSheet.MUSIC }
                    )
                }

                // Draggable Location Sticker
                if (location.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset {
                                IntOffset(
                                    x = ((locationTransform.xFrac - 0.5f) * widthPx).roundToInt(),
                                    y = (locationTransform.yFrac * heightPx).roundToInt()
                                )
                            }
                            .fillMaxWidth()
                            .pointerInput(location) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    locationTransform = locationTransform.copy(
                                        xFrac = (locationTransform.xFrac + drag.x / widthPx).coerceIn(0.12f, 0.88f),
                                        yFrac = (locationTransform.yFrac + drag.y / heightPx).coerceIn(0.10f, 0.82f)
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xCC12111A),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .scale(locationTransform.scale)
                                .clickable { activeSheet = StoryToolSheet.LOCATION }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(15.dp))
                                Text(location, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Draggable Badge Sticker
                if (sticker.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset {
                                IntOffset(
                                    x = ((stickerTransform.xFrac - 0.5f) * widthPx).roundToInt(),
                                    y = (stickerTransform.yFrac * heightPx).roundToInt()
                                )
                            }
                            .fillMaxWidth()
                            .pointerInput(sticker) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    stickerTransform = stickerTransform.copy(
                                        xFrac = (stickerTransform.xFrac + drag.x / widthPx).coerceIn(0.12f, 0.88f),
                                        yFrac = (stickerTransform.yFrac + drag.y / heightPx).coerceIn(0.10f, 0.82f)
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = BrandCoral,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .scale(stickerTransform.scale)
                                .clickable { activeSheet = StoryToolSheet.STICKER }
                        ) {
                            Text(
                                text = sticker,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Draggable Text Overlays
                textItems.forEach { item ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset {
                                IntOffset(
                                    x = ((item.xFrac - 0.5f) * widthPx).roundToInt(),
                                    y = (item.yFrac * heightPx).roundToInt()
                                )
                            }
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .pointerInput(item.id) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    textItems = textItems.map { current ->
                                        if (current.id == item.id) {
                                            current.copy(
                                                xFrac = (current.xFrac + drag.x / widthPx).coerceIn(0.12f, 0.88f),
                                                yFrac = (current.yFrac + drag.y / heightPx).coerceIn(0.10f, 0.82f)
                                            )
                                        } else current
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        StoryTextOverlayChip(
                            item = item,
                            isSelected = item.id == selectedTextId,
                            modifier = Modifier.clickable {
                                selectedTextId = item.id
                                activeSheet = StoryToolSheet.TEXT
                            }
                        )
                    }
                }

                // Draggable Countdown Preview
                if (hasActiveCountdown) {
                    var tickNow by remember(countdownEpochMs) { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(countdownEpochMs) {
                        while (true) {
                            tickNow = System.currentTimeMillis()
                            if (tickNow >= countdownEpochMs) break
                            delay(1_000L)
                        }
                    }
                    val cdState = remember(countdownEpochMs, tickNow, countdownTimezone) {
                        StoryCountdownEngine.evaluate(countdownEpochMs, tickNow, countdownTimezone)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset {
                                IntOffset(
                                    x = ((countdownTransform.xFrac - 0.5f) * widthPx).roundToInt(),
                                    y = (countdownTransform.yFrac * heightPx).roundToInt()
                                )
                            }
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp)
                            .pointerInput(countdownEpochMs) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    countdownTransform = countdownTransform.copy(
                                        xFrac = (countdownTransform.xFrac + drag.x / widthPx).coerceIn(0.12f, 0.88f),
                                        yFrac = (countdownTransform.yFrac + drag.y / heightPx).coerceIn(0.12f, 0.78f)
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xDD151324),
                            border = BorderStroke(1.5.dp, if (cdState.isExpired) BrandEmerald else BrandAmber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(countdownTransform.scale)
                                .clickable { activeSheet = StoryToolSheet.COUNTDOWN }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = countdownTitle.ifBlank { "EVENT COUNTDOWN" }.uppercase(),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (cdState.isExpired) "Completed" else cdState.formattedRemaining,
                                    color = if (cdState.isExpired) BrandEmerald else BrandGold,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                // Draggable Poll Preview
                if (hasActivePoll) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset {
                                IntOffset(
                                    x = ((pollTransform.xFrac - 0.5f) * widthPx).roundToInt(),
                                    y = (pollTransform.yFrac * heightPx).roundToInt()
                                )
                            }
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp)
                            .pointerInput(pollQuestion, cleanPollOptions) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    pollTransform = pollTransform.copy(
                                        xFrac = (pollTransform.xFrac + drag.x / widthPx).coerceIn(0.12f, 0.88f),
                                        yFrac = (pollTransform.yFrac + drag.y / heightPx).coerceIn(0.14f, 0.78f)
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xE8161422),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(pollTransform.scale)
                                .clickable { activeSheet = StoryToolSheet.POLL }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(pollQuestion, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                cleanPollOptions.forEach { opt ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = opt,
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Q&A Question Sticker Preview
                if (questionPrompt.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xE8161422),
                        border = BorderStroke(1.2.dp, BrandEmerald.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 28.dp, vertical = 22.dp)
                            .fillMaxWidth()
                            .clickable { activeSheet = StoryToolSheet.QUESTION }
                            .testTag("story_qa_preview_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Q&A STICKER",
                                color = BrandEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = questionPrompt,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Type a reply...",
                                    color = Color(0xBBFFFFFF),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Helpful hint when canvas is clean
                if (textItems.isEmpty() && sticker.isBlank() && location.isBlank() && !hasActivePoll && questionPrompt.isBlank() && !hasActiveCountdown && !isVideo) {
                    Surface(
                        color = Color(0x88100F18),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = "Use the side tools to add optional text, polls, timers or drag items anywhere",
                            color = Color(0xDDFFFFFF),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Close Friends Warning Banner if selected with 0 close friends
        if (audience == "CLOSE_FRIENDS" && profile.closeFriendsIds.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BrandEmerald.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Your Close Friends list is empty. Add at least 1 person before publishing.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = { showCloseFriendsSheet = true },
                        modifier = Modifier.testTag("story_manage_close_friends_cta")
                    ) {
                        Text("Manage", color = BrandEmerald, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (siblingProfiles.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Promote One of Your Profiles (optional)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(siblingProfiles, key = { "story_promo_slot_${it.id}" }) { slot ->
                        val chosen = promotedSiblingSlot?.id == slot.id
                        FilterChip(
                            selected = chosen,
                            onClick = { promotedSiblingSlot = if (chosen) null else slot },
                            label = { Text("@${slot.username}", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }
        }

        // Story Collaborator Invite Card (via Collab ID or Sibling Profile)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = BrandMagenta.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, BrandMagenta.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { showStoryCollabPicker = true }
                .testTag("story_invite_collaborator_button")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.GroupAdd, contentDescription = "Invite story collaborator", tint = BrandMagenta)
                    Column {
                        Text("Story Collaborator (Collab ID)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = selectedStoryCollaborator?.let {
                                "Inviting @${it.handle} (shares to both stories when accepted)"
                            } ?: "Invite by Collab ID ($activeCollabId) or one of your profiles",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (selectedStoryCollaborator != null) {
                    IconButton(onClick = { selectedStoryCollaborator = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Remove story collaborator", tint = BrandCoral)
                    }
                }
            }
        }

        // 3. Bottom Action Row: Preview Story (Phase 10) & Direct Publish
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { showFinalPreview = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("story_preview_button")
            ) {
                Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Preview Story", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    if (audience == "CLOSE_FRIENDS" && profile.closeFriendsIds.isEmpty()) {
                        showCloseFriendsSheet = true
                    } else {
                        onPublishStoryPayload(buildPublishPayload())
                        onNavigateAfterPublish()
                    }
                },
                enabled = !isPublishing,
                colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1.25f)
                    .height(50.dp)
                    .testTag("publish_story_button")
            ) {
                if (isPublishing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text("Publish Story (24h)", color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    // --- TOOL BOTTOM SHEETS ---
    when (activeSheet) {
        StoryToolSheet.TEXT -> {
            val activeText = textItems.firstOrNull { it.id == selectedTextId } ?: textItems.firstOrNull()
            ModalBottomSheet(onDismissRequest = { activeSheet = StoryToolSheet.NONE }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Text Overlays (${textItems.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        OutlinedButton(
                            onClick = {
                                val nextId = "txt_${System.currentTimeMillis()}"
                                textItems = textItems + StoryTextOverlayItem(
                                    id = nextId,
                                    text = "New text",
                                    xFrac = 0.5f,
                                    yFrac = (0.30f + textItems.size * 0.08f).coerceAtMost(0.76f)
                                )
                                selectedTextId = nextId
                            },
                            modifier = Modifier.testTag("story_add_text_overlay_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Layer")
                        }
                    }

                    if (activeText != null) {
                        OutlinedTextField(
                            value = activeText.text,
                            onValueChange = { updated ->
                                textItems = textItems.map { if (it.id == activeText.id) it.copy(text = updated.take(140)) else it }
                            },
                            label = { Text("Overlay Text") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("story_text_overlay_input")
                        )

                        // Font styles
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(STORY_FONT_STYLES) { style ->
                                FilterChip(
                                    selected = activeText.fontStyle == style,
                                    onClick = {
                                        textItems = textItems.map { if (it.id == activeText.id) it.copy(fontStyle = style) else it }
                                    },
                                    label = { Text(style) }
                                )
                            }
                        }

                        // Background styles
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(STORY_BG_STYLES) { bg ->
                                FilterChip(
                                    selected = activeText.bgStyle == bg,
                                    onClick = {
                                        textItems = textItems.map { if (it.id == activeText.id) it.copy(bgStyle = bg) else it }
                                    },
                                    label = { Text("BG: $bg", fontSize = 11.sp) }
                                )
                            }
                        }

                        // Color swatches
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(STORY_TEXT_COLORS) { hex ->
                                val isSel = activeText.colorHex.equals(hex, ignoreCase = true)
                                val parsedSwatch = remember(hex) {
                                    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.White)
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = parsedSwatch,
                                    border = BorderStroke(if (isSel) 3.dp else 1.dp, if (isSel) BrandMagenta else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            textItems = textItems.map { if (it.id == activeText.id) it.copy(colorHex = hex) else it }
                                        }
                                ) {}
                            }
                        }

                        // Size & Rotation sliders
                        Text("Font Size: ${activeText.fontSizeSp.roundToInt()}sp", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = activeText.fontSizeSp,
                            onValueChange = { sz ->
                                textItems = textItems.map { if (it.id == activeText.id) it.copy(fontSizeSp = sz) else it }
                            },
                            valueRange = 14f..40f
                        )

                        Text("Rotation: ${activeText.rotationDeg.roundToInt()}°", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = activeText.rotationDeg,
                            onValueChange = { rot ->
                                textItems = textItems.map { if (it.id == activeText.id) it.copy(rotationDeg = rot) else it }
                            },
                            valueRange = -45f..45f
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val dupId = "txt_${System.currentTimeMillis()}"
                                    val dup = activeText.copy(
                                        id = dupId,
                                        yFrac = (activeText.yFrac + 0.08f).coerceAtMost(0.82f)
                                    )
                                    textItems = textItems + dup
                                    selectedTextId = dupId
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Duplicate")
                            }
                            OutlinedButton(
                                onClick = {
                                    textItems = textItems.filterNot { it.id == activeText.id }
                                    selectedTextId = textItems.firstOrNull()?.id
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = BrandCoral)
                            }
                        }
                    }

                    Button(
                        onClick = { activeSheet = StoryToolSheet.NONE },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Done") }
                }
            }
        }

        StoryToolSheet.STICKER -> {
            ModalBottomSheet(onDismissRequest = { activeSheet = StoryToolSheet.NONE }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Optional Sticker Badge", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        if (sticker.isNotBlank()) {
                            TextButton(onClick = { sticker = "" }) {
                                Text("Remove", color = BrandCoral)
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(STORY_OPTIONAL_STICKERS) { option ->
                            FilterChip(
                                selected = sticker == option,
                                onClick = { sticker = if (sticker == option) "" else option },
                                label = { Text(option) }
                            )
                        }
                    }
                    if (sticker.isNotBlank()) {
                        Text("Sticker Scale: ${(stickerTransform.scale * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = stickerTransform.scale,
                            onValueChange = { stickerTransform = stickerTransform.copy(scale = it) },
                            valueRange = 0.7f..1.6f
                        )
                    }
                    Button(onClick = { activeSheet = StoryToolSheet.NONE }, modifier = Modifier.fillMaxWidth()) {
                        Text("Done")
                    }
                }
            }
        }

        StoryToolSheet.LOCATION -> {
            ModalBottomSheet(onDismissRequest = { activeSheet = StoryToolSheet.NONE }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Optional Location Tag", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        if (location.isNotBlank()) {
                            TextButton(onClick = { location = "" }) { Text("Remove", color = BrandCoral) }
                        }
                    }
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it.take(60) },
                        label = { Text("City, venue, or landmark") },
                        placeholder = { Text("e.g., Mumbai, India") },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_location_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Mumbai, India", "Bengaluru, India", "Alpine Ridge", "Monsoon Valley", "New Delhi")) { suggestion ->
                            FilterChip(
                                selected = location == suggestion,
                                onClick = { location = suggestion },
                                label = { Text(suggestion, fontSize = 12.sp) }
                            )
                        }
                    }
                    if (location.isNotBlank()) {
                        Text("Location Scale: ${(locationTransform.scale * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = locationTransform.scale,
                            onValueChange = { locationTransform = locationTransform.copy(scale = it) },
                            valueRange = 0.75f..1.5f
                        )
                    }
                    Button(onClick = { activeSheet = StoryToolSheet.NONE }, modifier = Modifier.fillMaxWidth()) {
                        Text("Done")
                    }
                }
            }
        }

        StoryToolSheet.POLL -> {
            ModalBottomSheet(onDismissRequest = { activeSheet = StoryToolSheet.NONE }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Interactive Story Poll", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        if (pollQuestion.isNotBlank() || pollOptions.any { it.isNotBlank() }) {
                            TextButton(onClick = {
                                pollQuestion = ""
                                pollOptions = listOf("", "")
                            }) {
                                Text("Remove Poll", color = BrandCoral)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = pollQuestion,
                        onValueChange = { pollQuestion = it.take(100) },
                        label = { Text("Poll Question") },
                        placeholder = { Text("Ask your viewers something...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_poll_question_input")
                    )
                    pollOptions.forEachIndexed { idx, optText ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = optText,
                                onValueChange = { updated ->
                                    pollOptions = pollOptions.toMutableList().also { it[idx] = updated.take(40) }
                                },
                                label = { Text("Option ${idx + 1}") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("story_poll_opt_input_$idx")
                            )
                            if (pollOptions.size > 2) {
                                IconButton(onClick = {
                                    pollOptions = pollOptions.toMutableList().also { it.removeAt(idx) }
                                }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove option", tint = BrandCoral)
                                }
                            }
                        }
                    }
                    if (pollOptions.size < 4) {
                        OutlinedButton(
                            onClick = { pollOptions = pollOptions + "" },
                            modifier = Modifier.testTag("story_poll_add_option_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Poll Option (max 4)")
                        }
                    }
                    Button(onClick = { activeSheet = StoryToolSheet.NONE }, modifier = Modifier.fillMaxWidth()) {
                        Text("Apply Poll")
                    }
                }
            }
        }

        StoryToolSheet.QUESTION -> {
            ModalBottomSheet(onDismissRequest = { activeSheet = StoryToolSheet.NONE }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Interactive Q&A Sticker", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        if (questionPrompt.isNotBlank()) {
                            TextButton(onClick = { questionPrompt = "" }) {
                                Text("Remove", color = BrandCoral)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = questionPrompt,
                        onValueChange = { questionPrompt = it.take(100) },
                        label = { Text("Ask your followers a question") },
                        placeholder = { Text("Ask me anything!") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_question_prompt_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf(
                                "Ask me anything!",
                                "Rate this look 1–10",
                                "What should I film next?",
                                "Drop your hot take"
                            )
                        ) { preset ->
                            FilterChip(
                                selected = questionPrompt == preset,
                                onClick = { questionPrompt = preset },
                                label = { Text(preset, fontSize = 12.sp) }
                            )
                        }
                    }
                    Button(
                        onClick = { activeSheet = StoryToolSheet.NONE },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_question_apply_btn")
                    ) {
                        Text("Apply Q&A Sticker")
                    }
                }
            }
        }

        StoryToolSheet.COUNTDOWN -> {
            var daysOffset by remember(countdownEpochMs) { mutableIntStateOf(0) }
            var hoursOffset by remember(countdownEpochMs) { mutableIntStateOf(2) }
            var minutesOffset by remember(countdownEpochMs) { mutableIntStateOf(0) }

            ModalBottomSheet(onDismissRequest = { activeSheet = StoryToolSheet.NONE }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Story Countdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        if (hasActiveCountdown) {
                            TextButton(onClick = {
                                countdownTitle = ""
                                countdownEpochMs = 0L
                            }) { Text("Remove", color = BrandCoral) }
                        }
                    }
                    OutlinedTextField(
                        value = countdownTitle,
                        onValueChange = { countdownTitle = it.take(60) },
                        label = { Text("Countdown Label") },
                        placeholder = { Text("e.g., New Film Drop") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_countdown_title_input")
                    )

                    Text("Date & Time Offset: +${daysOffset}d ${hoursOffset}h ${minutesOffset}m", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            "15 min" to Triple(0, 0, 15),
                            "1 hour" to Triple(0, 1, 0),
                            "6 hours" to Triple(0, 6, 0),
                            "24 hours" to Triple(1, 0, 0)
                        ).forEach { (lbl, triple) ->
                            FilterChip(
                                selected = daysOffset == triple.first && hoursOffset == triple.second && minutesOffset == triple.third,
                                onClick = {
                                    daysOffset = triple.first
                                    hoursOffset = triple.second
                                    minutesOffset = triple.third
                                },
                                label = { Text(lbl, fontSize = 11.sp) }
                            )
                        }
                    }

                    Text("Days: $daysOffset", style = MaterialTheme.typography.labelSmall)
                    Slider(value = daysOffset.toFloat(), onValueChange = { daysOffset = it.roundToInt() }, valueRange = 0f..14f)
                    Text("Hours: $hoursOffset", style = MaterialTheme.typography.labelSmall)
                    Slider(value = hoursOffset.toFloat(), onValueChange = { hoursOffset = it.roundToInt() }, valueRange = 0f..23f)
                    Text("Minutes: $minutesOffset", style = MaterialTheme.typography.labelSmall)
                    Slider(value = minutesOffset.toFloat(), onValueChange = { minutesOffset = it.roundToInt() }, valueRange = 0f..59f)

                    Text("Timezone", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StoryCountdownEngine.COMMON_TIMEZONES) { tz ->
                            FilterChip(
                                selected = countdownTimezone == tz,
                                onClick = { countdownTimezone = tz },
                                label = { Text(tz, fontSize = 11.sp) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val totalMs = ((daysOffset * 86_400L) + (hoursOffset * 3_600L) + (minutesOffset * 60L))
                                .coerceAtLeast(60L) * 1_000L
                            countdownEpochMs = System.currentTimeMillis() + totalMs
                            if (countdownTitle.isBlank()) countdownTitle = "Live Countdown"
                            activeSheet = StoryToolSheet.NONE
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandAmber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_apply_countdown_btn")
                    ) {
                        Text("Set Countdown", color = Color(0xFF1A1002), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        StoryToolSheet.MUSIC -> {
            ModalBottomSheet(onDismissRequest = { activeSheet = StoryToolSheet.NONE }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Audio & Optional Music", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        if (musicTrack.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    musicTrack = ""
                                    previewMusicPlaying = false
                                },
                                modifier = Modifier.testTag("story_remove_music_btn")
                            ) {
                                Text("Remove Music", color = BrandCoral)
                            }
                        }
                    }

                    // Keep Original Audio Option
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keep Original Video Audio", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text("Preserves your gallery video's native soundtrack", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = keepOriginalAudio, onCheckedChange = { keepOriginalAudio = it })
                    }

                    // Toggle Trending Audio Suggestions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Trending Audio Suggestions", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text("Music is always optional — publish cleanly without a track", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = showTrendingMusicSuggestions,
                            onCheckedChange = { showTrendingMusicSuggestions = it },
                            modifier = Modifier.testTag("story_toggle_trending_audio")
                        )
                    }

                    if (musicTrack.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BrandAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = BrandAmber)
                                    Spacer(Modifier.width(8.dp))
                                    Text(musicTrack, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row {
                                    IconButton(onClick = { previewMusicPlaying = !previewMusicPlaying }) {
                                        Icon(
                                            if (previewMusicPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Preview track"
                                        )
                                    }
                                    IconButton(onClick = { previewMusicMuted = !previewMusicMuted }) {
                                        Icon(
                                            if (previewMusicMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                            contentDescription = "Toggle track mute"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showTrendingMusicSuggestions) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(MilestoneAndTaskCatalog.TRENDING_AUDIOS, key = { it.id }) { track ->
                                val isChosen = musicTrack == track.title
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isChosen) BrandMagenta.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { musicTrack = if (isChosen) "" else track.title }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(track.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text("${track.artist} • ${track.tag}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (isChosen) Icon(Icons.Default.Check, contentDescription = "Selected", tint = BrandMagenta)
                                    }
                                }
                            }
                        }
                    }

                    Button(onClick = { activeSheet = StoryToolSheet.NONE }, modifier = Modifier.fillMaxWidth()) {
                        Text("Done")
                    }
                }
            }
        }

        StoryToolSheet.AUDIENCE -> {
            ModalBottomSheet(onDismissRequest = { activeSheet = StoryToolSheet.NONE }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Story Audience", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    listOf(
                        Triple("PUBLIC", "Public", "Anyone on FameGram can view this story"),
                        Triple("FOLLOWERS", "Followers", "Only accounts following you can view"),
                        Triple("CLOSE_FRIENDS", "Close Friends", "${profile.closeFriendsIds.size} selected in your Close Friends list")
                    ).forEach { (key, label, desc) ->
                        val selected = audience == key
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) BrandMagenta.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, if (selected) BrandMagenta else Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    audience = key
                                    if (key == "CLOSE_FRIENDS" && profile.closeFriendsIds.isEmpty()) {
                                        activeSheet = StoryToolSheet.NONE
                                        showCloseFriendsSheet = true
                                    }
                                }
                                .testTag("story_audience_opt_$key")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, fontWeight = FontWeight.Bold)
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (selected) Icon(Icons.Default.Check, contentDescription = "Selected", tint = BrandMagenta)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            activeSheet = StoryToolSheet.NONE
                            showCloseFriendsSheet = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Manage Close Friends (${profile.closeFriendsIds.size})")
                    }
                }
            }
        }

        StoryToolSheet.NONE -> Unit
    }

    if (showPresetsSheet) {
        CuratedMediaPickerSheet(
            currentMediaKey = resolvedMediaKey,
            onSelectAsset = { asset -> onSelectCuratedMedia(asset.key) },
            onDismiss = { showPresetsSheet = false }
        )
    }

    if (showCloseFriendsSheet) {
        CloseFriendsManagerSheet(
            currentCloseFriends = profile.closeFriendsIds,
            followers = followers,
            onSaveCloseFriends = onUpdateCloseFriends,
            onDismiss = { showCloseFriendsSheet = false }
        )
    }

    if (showStoryCollabPicker) {
        AccountSearchPickerSheet(
            title = "Invite Story Collaborator",
            subtitle = "Co-share this 24h story via Collab ID or one of your profiles",
            followers = followers,
            selectedHandles = setOfNotNull(selectedStoryCollaborator?.handle),
            singleSelect = true,
            onSelectAccount = { acct -> selectedStoryCollaborator = acct },
            onDismiss = { showStoryCollabPicker = false },
            extraAccounts = siblingPickerAccounts,
            allowManualCollabId = true,
            activeCollabId = activeCollabId,
            activeProfileId = activePid,
            ownedProfiles = creatorProfiles
        )
    }

    // Phase 10: Full-Screen Final Story Preview before Publishing
    if (showFinalPreview) {
        val previewPayload = buildPublishPayload()
        Dialog(
            onDismissRequest = { showFinalPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .testTag("story_final_preview_dialog")
            ) {
                if (isVideo) {
                    var previewVideoMuted by remember(videoUrl, keepOriginalAudio) { mutableStateOf(!keepOriginalAudio) }
                    var previewVideoVolume by remember(videoUrl) { mutableFloatStateOf(1f) }
                    StudioVideoPreviewPlayer(
                        videoUrl = videoUrl,
                        thumbnailMediaKey = resolvedMediaKey,
                        isMuted = previewVideoMuted,
                        volume = previewVideoVolume,
                        onToggleMute = { previewVideoMuted = !previewVideoMuted },
                        onVolumeChange = { previewVideoVolume = it },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    MediaArtwork(
                        mediaKey = resolvedMediaKey,
                        contentDescription = "Final story preview",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                StoryCanvasReadOnlyOverlayLayer(
                    layout = canvasLayout,
                    fallbackOverlayText = previewPayload.overlayText,
                    sticker = previewPayload.sticker,
                    location = previewPayload.location,
                    pollQuestion = previewPayload.pollQuestion,
                    pollOptions = previewPayload.pollOptions,
                    pollVotes = List(previewPayload.pollOptions.size) { 0L },
                    pollVoterHandles = emptyList(),
                    currentViewerHandle = profile.username,
                    countdownTitle = previewPayload.countdownTitle,
                    countdownEpochMs = previewPayload.countdownEpochMs,
                    countdownTimezone = previewPayload.countdownTimezone,
                    interactivePoll = false,
                    modifier = Modifier.fillMaxSize()
                )

                // Top Preview Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(14.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = Color(0xBB14121E), shape = RoundedCornerShape(50)) {
                        Text(
                            text = "Final Story Preview • ${
                                when (audience) {
                                    "CLOSE_FRIENDS" -> "Close Friends"
                                    "FOLLOWERS" -> "Followers"
                                    else -> "Public"
                                }
                            }",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(onClick = { showFinalPreview = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Close preview", tint = Color.White)
                    }
                }

                // Bottom Edit / Publish CTA Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .background(Color(0xCC0A0910))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showFinalPreview = false },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("story_preview_back_to_edit_btn")
                    ) {
                        Text("Back to Edit", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            if (audience == "CLOSE_FRIENDS" && profile.closeFriendsIds.isEmpty()) {
                                showFinalPreview = false
                                showCloseFriendsSheet = true
                            } else {
                                showFinalPreview = false
                                onPublishStoryPayload(previewPayload)
                                onNavigateAfterPublish()
                            }
                        },
                        enabled = !isPublishing,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("story_preview_publish_btn")
                    ) {
                        Text("Publish Story", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryMediaActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StoryToolRailButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(2.dp)
            .testTag(tag)
    ) {
        Surface(
            shape = CircleShape,
            color = if (active) BrandMagenta else Color(0xAA12111C),
            border = BorderStroke(1.dp, if (active) Color.White else Color.White.copy(alpha = 0.25f)),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
