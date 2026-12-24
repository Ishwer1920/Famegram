package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.core.persistPickedImageWithValidation
import com.example.core.persistPickedVideoWithThumbnail
import com.example.engine.CollaboratorAccessEngine
import com.example.engine.DemoCommunityAccount
import com.example.engine.LivingCreatorUniverseEngine
import com.example.engine.MediaLibraryCatalog
import com.example.engine.MediaValidationEngine
import com.example.engine.MixedMediaCarouselHelper
import com.example.viewmodel.PostPublishState
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.QuotaAction
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.BrandSponsorship
import com.example.model.PlayerProfile
import com.example.model.SimulatedFollower
import com.example.ui.components.AccountSearchPickerSheet
import com.example.ui.components.CameraXLivePreview
import com.example.ui.components.CloseFriendsManagerSheet
import com.example.ui.components.CollaboratorUpgradeDialog
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.CuratedMediaPickerSheet
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.StudioVideoPreviewPlayer
import com.example.ui.components.capturePhotoToAppStorage
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandLiveRed
import com.example.ui.theme.BrandMagenta
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

data class PostPublishPayload(
    val mediaType: String,
    val mediaKey: String,
    val mediaKeys: List<String>,
    val caption: String,
    val hashtagsRaw: String,
    val location: String,
    val taggedUsers: List<String>,
    val audioTrack: String,
    val sponsoredDealId: String?,
    val videoUrl: String,
    val altText: String,
    val audience: String,
    val filterPreset: String,
    val brightnessAdj: Float,
    val contrastAdj: Float,
    val saturationAdj: Float,
    val trimStartSec: Long,
    val trimEndSec: Long,
    val scheduledForEpochMs: Long,
    val collaboratorHandle: String = "",
    val collaboratorDisplayName: String = "",
    val collaboratorAvatarHex: String = "#DF2C83",
    val keepOriginalAudio: Boolean = true,
    val promotedProfileId: String = "",
    val promotedProfileHandle: String = "",
    val promotedProfileDisplayName: String = "",
    val submissionNonce: Long = 0L
)

data class StoryPublishPayload(
    val mediaType: String,
    val mediaKey: String,
    val overlayText: String,
    val sticker: String,
    val musicTrack: String,
    val videoUrl: String,
    val mentions: List<String>,
    val location: String,
    val pollQuestion: String,
    val pollOptions: List<String>,
    val questionPrompt: String,
    val countdownTitle: String,
    val countdownEpochMs: Long,
    val linkUrl: String,
    val audience: String,
    val countdownTimezone: String = "",
    val keepOriginalAudio: Boolean = true,
    val canvasElementsJson: String = "",
    val promotedProfileId: String = "",
    val promotedProfileHandle: String = "",
    val promotedProfileDisplayName: String = "",
    val collaboratorHandle: String = "",
    val collaboratorDisplayName: String = ""
)

private val PHOTO_FILTER_PRESETS = listOf("ORIGINAL", "NOIR", "WARM", "CINEMA", "FADE")
private val ASPECT_RATIOS = listOf("4:5" to 0.85f, "1:1" to 1.0f, "16:9" to 1.45f)

/**
 * Modern Creator Studio (Movie Life Sim Camera-First Composer):
 * 0 = POST (Camera + Mixed Photo & Video Carousel up to 10) | 1 = REEL (Vertical Camera / Video) | 2 = STORY (24h Story Editor)
 * - Live CameraX hero on open when permission is granted, or a dark-glass Enable Camera prompt.
 * - Inline real-world Date + Time schedule drop picker (5 min up to 30 days).
 * - Empty hashtags by default, optional music, Public default + Close Friends check.
 * - Standard @tagging for all tiers + Pro/Max gated Collaborator invitations.
 */
@Composable
fun CreateContentScreen(
    initialTab: Int = 0,
    profile: PlayerProfile = PlayerProfile(),
    followers: List<SimulatedFollower> = emptyList(),
    activeSponsorships: List<BrandSponsorship>,
    isPublishing: Boolean,
    postPublishState: PostPublishState = PostPublishState.Idle,
    onResetPublishState: () -> Unit = {},
    onPublishPostPayload: (PostPublishPayload) -> Unit,
    onPublishStoryPayload: (StoryPublishPayload) -> Unit,
    onUpdateCloseFriends: (List<String>) -> Unit = {},
    onOpenGoLive: () -> Unit = {},
    onOpenPremium: () -> Unit = {},
    onClose: () -> Unit = {},
    onOpenAccountSwitcher: () -> Unit = {},
    onNavigateAfterPublish: () -> Unit,
    creatorProfiles: List<com.example.model.CreatorProfileSlot> = emptyList()
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var composerStep by remember(selectedTab) { mutableIntStateOf(0) } // 0 = Capture & Media, 1 = Caption, Collabs & Share
    var mediaKey by remember { mutableStateOf(MediaLibraryCatalog.DEFAULT_PRESET_KEY) }
    var mediaKeys by remember { mutableStateOf(listOf(MediaLibraryCatalog.DEFAULT_PRESET_KEY)) }
    var selectedSlideIdx by remember { mutableIntStateOf(0) }
    var pickedVideoUri by remember { mutableStateOf("") }
    var storyMediaType by remember { mutableStateOf("PHOTO") }

    // Caption & Hashtags — Hashtags MUST start empty by default (Phase 6)
    var caption by remember { mutableStateOf("") }
    var hashtagsRaw by remember { mutableStateOf("") }
    var altText by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }

    // Audience — Public default (Phase 6)
    var audience by remember { mutableStateOf("PUBLIC") }

    // Audio & Music — NEVER forced by default (Phase 7)
    var selectedAudio by remember { mutableStateOf("") }
    var showTrendingAudio by remember { mutableStateOf(false) }
    var keepOriginalAudio by remember { mutableStateOf(true) }
    var previewAudioPlaying by remember { mutableStateOf(false) }
    var previewAudioMuted by remember { mutableStateOf(false) }

    // Tagging, Collaborators & Cross-Profile Promotion
    var selectedTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedCollaborator by remember { mutableStateOf<DemoCommunityAccount?>(null) }
    var promotedSiblingSlot by remember { mutableStateOf<com.example.model.CreatorProfileSlot?>(null) }
    var selectedDealId by remember { mutableStateOf<String?>(null) }

    val activeProfileIdNormalized = remember(profile.activeProfileId) {
        com.example.engine.ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
    }
    val activeCollabId = remember(activeProfileIdNormalized) {
        CollaboratorAccessEngine.collabIdFor(activeProfileIdNormalized)
    }
    var copiedOwnCollabId by remember { mutableStateOf(false) }
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val siblingProfiles = remember(creatorProfiles, activeProfileIdNormalized) {
        creatorProfiles.filter { it.id != activeProfileIdNormalized && it.username.isNotBlank() }
    }
    val siblingPickerAccounts = remember(siblingProfiles) {
        siblingProfiles.map { slot ->
            val slotCollabId = CollaboratorAccessEngine.collabIdFor(slot.id)
            DemoCommunityAccount(
                id = "own_slot_${slot.id}",
                displayName = slot.displayName.ifBlank { slot.username },
                handle = slot.username,
                bio = "Your Profile • $slotCollabId",
                avatarColorHex = "#E1306C",
                initials = slot.displayName.ifBlank { slot.username }.take(2).uppercase(),
                isDemoAccount = false
            )
        }
    }

    // Photo/Video edit adjustments
    var showEditControls by remember { mutableStateOf(false) }
    var filterPreset by remember { mutableStateOf("ORIGINAL") }
    var rotationDegrees by remember { mutableFloatStateOf(0f) }
    var selectedAspectIdx by remember { mutableIntStateOf(0) }
    var brightnessAdj by remember { mutableFloatStateOf(0f) }
    var contrastAdj by remember { mutableFloatStateOf(1f) }
    var saturationAdj by remember { mutableFloatStateOf(1f) }
    var trimStartSec by remember { mutableLongStateOf(0L) }
    var trimEndSec by remember { mutableLongStateOf(30L) }
    var isScheduledDrop by remember { mutableStateOf(false) }
    var scheduledEpochMs by remember { mutableLongStateOf(System.currentTimeMillis() + 6L * 3_600_000L) }
    var showSchedulePickerDialog by remember { mutableStateOf(false) }

    // Camera-First Hero & Modals
    var showCameraHero by remember { mutableStateOf(true) }
    var useFrontCameraHero by remember { mutableStateOf(false) }
    var heroImageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var showCameraModal by remember { mutableStateOf(false) }
    var showPresetsSheet by remember { mutableStateOf(false) }
    var showCloseFriendsSheet by remember { mutableStateOf(false) }
    var showTagPickerSheet by remember { mutableStateOf(false) }
    var showCollaboratorPickerSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val canInviteCollaborator = true
    val postQuota = remember(profile.isPremium, profile.quotaPostTimestamps) {
        QuotaAndLoyaltyEngine.evaluate(QuotaAction.POST, profile.quotaPostTimestamps, profile.isPremium)
    }
    val storyQuota = remember(profile.isPremium, profile.quotaStoryTimestamps) {
        QuotaAndLoyaltyEngine.evaluate(QuotaAction.STORY, profile.quotaStoryTimestamps, profile.isPremium)
    }

    var mediaProcessing by remember { mutableStateOf(false) }
    var mediaValidationError by remember { mutableStateOf<String?>(null) }
    var draftSubmissionNonce by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Clear draft & navigate ONLY after confirmed backend publish success
    LaunchedEffect(postPublishState) {
        if (postPublishState is PostPublishState.Success) {
            caption = ""
            hashtagsRaw = ""
            selectedAudio = ""
            selectedTags = emptyList()
            selectedCollaborator = null
            promotedSiblingSlot = null
            pickedVideoUri = ""
            mediaValidationError = null
            draftSubmissionNonce = System.currentTimeMillis()
            onResetPublishState()
            onNavigateAfterPublish()
        }
    }

    // Zero-permission mixed photo+video picker (up to 10 items) with durable storage validation
    val multiMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                mediaProcessing = true
                mediaValidationError = null
                onResetPublishState()
                val savedSlides = mutableListOf<String>()
                var firstThumbnailKey: String? = null
                var firstVideoUrl: String? = null
                var firstError: String? = null
                for (uri in uris.take(10)) {
                    val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                    if (mime.startsWith("video/")) {
                        val res = persistPickedVideoWithThumbnail(context, uri)
                        if (res.isSuccess && res.mediaUri.isNotBlank()) {
                            val thumb = res.thumbnailUri.ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY }
                            savedSlides += MixedMediaCarouselHelper.encodeVideoSlide(res.mediaUri, thumb)
                            if (firstVideoUrl == null) firstVideoUrl = res.mediaUri
                            if (firstThumbnailKey == null) firstThumbnailKey = thumb
                        } else if (firstError == null) {
                            firstError = res.errorMessage
                        }
                    } else {
                        val res = persistPickedImageWithValidation(context, uri)
                        if (res.isSuccess && res.mediaUri.isNotBlank()) {
                            savedSlides += res.mediaUri
                            if (firstThumbnailKey == null) firstThumbnailKey = res.mediaUri
                        } else if (firstError == null) {
                            firstError = res.errorMessage
                        }
                    }
                }
                if (savedSlides.isNotEmpty()) {
                    mediaKeys = savedSlides.take(10)
                    selectedSlideIdx = 0
                    val firstParsed = MixedMediaCarouselHelper.parseSlide(savedSlides.first())
                    mediaKey = firstThumbnailKey ?: firstParsed.mediaKey
                    pickedVideoUri = firstVideoUrl ?: firstParsed.videoUrl
                    showCameraHero = false
                    draftSubmissionNonce = System.currentTimeMillis()
                    if (selectedTab == 2) {
                        storyMediaType = if (firstParsed.isVideo || firstVideoUrl != null) "VIDEO" else "PHOTO"
                    }
                }
                if (firstError != null) {
                    mediaValidationError = firstError
                }
                mediaProcessing = false
            }
        }
    }

    // Zero-permission single Video Picker (validates, persists bytes + extracts durable cover thumbnail)
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                mediaProcessing = true
                mediaValidationError = null
                onResetPublishState()
                val res = persistPickedVideoWithThumbnail(context, uri)
                if (res.isSuccess && res.mediaUri.isNotBlank()) {
                    val thumb = res.thumbnailUri.ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY }
                    pickedVideoUri = res.mediaUri
                    mediaKey = thumb
                    mediaKeys = listOf(MixedMediaCarouselHelper.encodeVideoSlide(res.mediaUri, thumb))
                    selectedSlideIdx = 0
                    showCameraHero = false
                    draftSubmissionNonce = System.currentTimeMillis()
                    if (selectedTab == 2) storyMediaType = "VIDEO"
                } else {
                    mediaValidationError = res.errorMessage ?: "Could not load the selected video."
                }
                mediaProcessing = false
            }
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            showCameraHero = true
        }
    }

    var pendingRecordedVideoFile by remember { mutableStateOf<File?>(null) }
    val recordVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val file = pendingRecordedVideoFile
        if (success && file != null && file.exists() && file.length() > 0L) {
            val encoded = MixedMediaCarouselHelper.encodeVideoSlide(file.absolutePath, MediaLibraryCatalog.DEFAULT_PRESET_KEY)
            val cleaned = mediaKeys.filterNot { it == MediaLibraryCatalog.DEFAULT_PRESET_KEY }
            val updated = (cleaned + encoded).take(10)
            mediaKeys = updated
            selectedSlideIdx = (updated.size - 1).coerceAtLeast(0)
            pickedVideoUri = file.absolutePath
            showCameraHero = false
            draftSubmissionNonce = System.currentTimeMillis()
            if (selectedTab == 2) storyMediaType = "VIDEO"
        }
    }

    fun launchCameraSafely() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        hasCameraPermission = granted
        if (granted) {
            if (selectedTab == 2) showCameraModal = true else showCameraHero = true
        } else {
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchVideoRecorder() {
        val mediaDir = File(context.filesDir, "captured_media").apply { mkdirs() }
        val videoFile = File(mediaDir, "fg_video_${System.currentTimeMillis()}.mp4")
        pendingRecordedVideoFile = videoFile
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", videoFile)
        recordVideoLauncher.launch(uri)
    }

    val isReelTab = selectedTab == 1
    val isStoryTab = selectedTab == 2
    val currentSlide = remember(mediaKeys, selectedSlideIdx, mediaKey, pickedVideoUri) {
        val raw = mediaKeys.getOrNull(selectedSlideIdx) ?: mediaKeys.firstOrNull() ?: mediaKey
        MixedMediaCarouselHelper.parseSlide(raw, fallbackPreset = mediaKey)
    }
    val hasActiveVideo = isReelTab || currentSlide.isVideo || pickedVideoUri.isNotBlank()

    BackHandler(enabled = !isStoryTab && composerStep == 1) {
        composerStep = 0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Editorial Composer Header: Back/Close + Title + Next (when in capture step) + Profile pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = {
                        if (!isStoryTab && composerStep == 1) {
                            composerStep = 0
                        } else {
                            onClose()
                        }
                    },
                    modifier = Modifier.testTag("create_close_button")
                ) {
                    Icon(
                        imageVector = if (!isStoryTab && composerStep == 1) {
                            Icons.AutoMirrored.Filled.ArrowBack
                        } else {
                            Icons.Default.Close
                        },
                        contentDescription = if (!isStoryTab && composerStep == 1) "Back to camera" else "Close composer"
                    )
                }
                Text(
                    text = when {
                        selectedTab == 1 && composerStep == 1 -> "Reel details"
                        selectedTab == 1 -> "New reel"
                        selectedTab == 2 -> "New story"
                        composerStep == 1 -> "Post details"
                        else -> "New post"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    onClick = onOpenAccountSwitcher,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("composer_account_switcher_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CreatorAvatar(
                            initials = profile.displayName.take(2).ifBlank { "FG" },
                            mediaKey = profile.avatarPreset.ifBlank { null },
                            size = 24.dp
                        )
                        Text(
                            text = "@${profile.username}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (!isStoryTab && composerStep == 0) {
                Button(
                    onClick = { composerStep = 1 },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("studio_next_step_btn")
                ) {
                    Text("Next", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                }
            } else {
                val activeQuota = if (isStoryTab) storyQuota else postQuota
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (activeQuota.isUnlimited) BrandGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (activeQuota.remaining == 0) BrandCoral else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clickable(onClick = onOpenPremium)
                ) {
                    Text(
                        text = if (activeQuota.isUnlimited) "Unlimited" else "${activeQuota.remaining} left",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (activeQuota.remaining == 0) BrandCoral else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (isStoryTab) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                item {
                    StoryEditorScreen(
                        profile = profile,
                        followers = followers,
                        mediaType = storyMediaType,
                        mediaKey = mediaKey,
                        videoUrl = pickedVideoUri,
                        isPublishing = isPublishing,
                        onPickPhoto = {
                            multiMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickVideo = {
                            videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        onOpenCamera = { launchCameraSafely() },
                        onSelectCuratedMedia = { key ->
                            mediaKey = key
                            storyMediaType = "PHOTO"
                            pickedVideoUri = ""
                        },
                        onUpdateCloseFriends = onUpdateCloseFriends,
                        onPublishStoryPayload = { payload ->
                            onPublishStoryPayload(payload)
                            pickedVideoUri = ""
                        },
                        onNavigateAfterPublish = onNavigateAfterPublish,
                        creatorProfiles = creatorProfiles
                    )
                }
            }
        } else {
            // Content Studio 4.0 Quick vs Advanced Creation Mode State
            var creationMode by remember { mutableStateOf(LivingCreatorUniverseEngine.CreationMode.QUICK) }
            var advNiche by remember { mutableStateOf(profile.category.ifBlank { "Lifestyle" }) }
            var advHookStyle by remember { mutableStateOf("Curiosity Hook") }
            var advVisualStyle by remember { mutableStateOf("Cinematic") }
            var advEditingQuality by remember { mutableIntStateOf(76) }
            var advPromotion by remember { mutableStateOf(LivingCreatorUniverseEngine.PromotionStrategy.ORGANIC_ONLY) }
            val activeTrends = remember { LivingCreatorUniverseEngine.evaluateGlobalTrends().take(6) }
            val activeWorldEvents = remember { LivingCreatorUniverseEngine.getActiveWorldEvents() }
            var selectedTrendId by remember { mutableStateOf<String?>(null) }
            val selectedTrend = remember(activeTrends, selectedTrendId) {
                activeTrends.firstOrNull { it.id == selectedTrendId }
            }
            val qualityAssessment = remember(
                advNiche,
                caption,
                advHookStyle,
                advVisualStyle,
                advEditingQuality,
                advPromotion,
                selectedTrend,
                activeWorldEvents
            ) {
                LivingCreatorUniverseEngine.assessContentProduction(
                    LivingCreatorUniverseEngine.ContentProductionSpec(
                        niche = advNiche,
                        topic = caption.ifBlank { "$advNiche drop" },
                        hookStyle = advHookStyle,
                        visualStyle = advVisualStyle,
                        editingQuality = advEditingQuality,
                        promotionStrategy = advPromotion,
                        matchingTrendStage = selectedTrend?.stage,
                        activeWorldEvents = activeWorldEvents
                    )
                )
            }

            // Structured Instagram 2-Step Photo / Video / Reel Composer Flow
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (composerStep == 0) {
                // Content Studio 4.0 Mode Switcher (Quick vs Advanced)
                item(key = "content_studio_40_mode") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("content_studio_mode_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Content Studio 4.0",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LivingCreatorUniverseEngine.CreationMode.entries.forEach { m ->
                                        FilterChip(
                                            selected = creationMode == m,
                                            onClick = { creationMode = m },
                                            label = { Text(m.label, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.testTag("studio_mode_${m.id}")
                                        )
                                    }
                                }
                            }
                            if (creationMode == LivingCreatorUniverseEngine.CreationMode.ADVANCED) {
                                Text("Hook Style", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val hooks = listOf("Curiosity Hook", "Storytime Opener", "Challenge Reveal", "Tutorial Breakdown", "Behind The Scenes")
                                    items(hooks) { h ->
                                        FilterChip(
                                            selected = advHookStyle == h,
                                            onClick = { advHookStyle = h },
                                            label = { Text(h, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                Text("Attach Active Global Trend", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(activeTrends, key = { it.id }) { trend ->
                                        FilterChip(
                                            selected = selectedTrendId == trend.id,
                                            onClick = {
                                                selectedTrendId = if (selectedTrendId == trend.id) null else trend.id
                                                if (selectedTrendId != null && !hashtagsRaw.contains(trend.hashtag, ignoreCase = true)) {
                                                    hashtagsRaw = (hashtagsRaw.trim() + " " + trend.hashtag).trim()
                                                }
                                            },
                                            label = { Text("${trend.hashtag} (${trend.stage.label})", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Editing Polish: $advEditingQuality%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text("Score: ${qualityAssessment.qualityScore}/100 • ${qualityAssessment.viralTierLabel}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = BrandEmerald)
                                }
                                Slider(
                                    value = advEditingQuality.toFloat(),
                                    onValueChange = { advEditingQuality = it.roundToInt() },
                                    valueRange = 20f..100f
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(LivingCreatorUniverseEngine.PromotionStrategy.entries, key = { it.id }) { strat ->
                                        FilterChip(
                                            selected = advPromotion == strat,
                                            onClick = { advPromotion = strat },
                                            label = { Text(strat.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                Text(
                                    text = "Projected Lifecycle: ${qualityAssessment.lifecycleCurve.label} • ${qualityAssessment.recommendations.firstOrNull().orEmpty()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "Quick Mode active for fast publishing. Switch to Advanced Studio for hook tuning, global trend boosts & lifecycle forecasting.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // SECTION 1: Camera-First Hero, Gallery Picker & Mixed Photo/Video Carousel (up to 10)
                item {
                    StudioSectionCard(title = "1. Camera, Gallery & Carousel") {
                        val previewRatio = when {
                            isReelTab -> 9f / 14f
                            hasActiveVideo && currentSlide.isVideo -> 4f / 5f
                            else -> ASPECT_RATIOS[selectedAspectIdx].second
                        }

                        if (!isStoryTab) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = showCameraHero,
                                    onClick = {
                                        if (hasCameraPermission) showCameraHero = true
                                        else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    label = { Text("Live Camera", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("composer_mode_camera_chip")
                                )
                                FilterChip(
                                    selected = !showCameraHero,
                                    onClick = { showCameraHero = false },
                                    label = { Text("Media Preview", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("composer_mode_preview_chip")
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(previewRatio)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF0E0D16))
                                .testTag("studio_media_preview_box")
                        ) {
                            if (showCameraHero) {
                                if (hasCameraPermission) {
                                    CameraXLivePreview(
                                        cameraEnabled = true,
                                        useFrontCamera = useFrontCameraHero,
                                        avatarMediaKey = profile.avatarPreset,
                                        displayName = profile.displayName,
                                        onImageCaptureReady = { heroImageCaptureRef = it },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    // Top flip & quick gallery overlay
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.TopCenter)
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0x990A0B12)
                                        ) {
                                            Text(
                                                text = if (isReelTab) "REEL CAM" else "POST CAM",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                        GlassCircleButton(
                                            icon = Icons.Default.Cameraswitch,
                                            contentDescription = "Flip camera",
                                            onClick = { useFrontCameraHero = !useFrontCameraHero }
                                        )
                                    }
                                    // Bottom capture controls: Gallery (left) + Shutter (center) + Record Video (right)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.BottomCenter)
                                            .background(Color(0x8807080E))
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                if (isReelTab) {
                                                    videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                                } else {
                                                    multiMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                                }
                                            },
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                            modifier = Modifier.testTag("hero_gallery_button")
                                        ) {
                                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Gallery", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Surface(
                                            onClick = {
                                                val cap = heroImageCaptureRef ?: return@Surface
                                                capturePhotoToAppStorage(
                                                    context = context,
                                                    imageCapture = cap,
                                                    onCaptured = { uriStr ->
                                                        val cleaned = mediaKeys.filterNot { it == MediaLibraryCatalog.DEFAULT_PRESET_KEY }
                                                        val updated = (cleaned + uriStr).take(10)
                                                        mediaKeys = updated
                                                        mediaKey = uriStr
                                                        selectedSlideIdx = (updated.size - 1).coerceAtLeast(0)
                                                        showCameraHero = false
                                                        draftSubmissionNonce = System.currentTimeMillis()
                                                    },
                                                    onError = { msg -> mediaValidationError = msg }
                                                )
                                            },
                                            shape = CircleShape,
                                            color = Color.White,
                                            border = BorderStroke(3.dp, BrandAmber),
                                            modifier = Modifier
                                                .size(56.dp)
                                                .testTag("hero_camera_shutter_button")
                                        ) {}

                                        OutlinedButton(
                                            onClick = { launchVideoRecorder() },
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.7f)),
                                            modifier = Modifier.testTag("hero_record_video_button")
                                        ) {
                                            Icon(Icons.Default.Videocam, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Rec", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    // Sleek Dark-Glass Camera Permission Prompt Card
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                            modifier = Modifier.size(64.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.CameraAlt,
                                                    contentDescription = "Camera permission",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            text = "Camera-First Creator Studio",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Enable camera for live shoots, or pick up to 10 photos & videos from your gallery.",
                                            color = Color(0xFFB5B2C8),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.testTag("enable_camera_hero_button")
                                            ) {
                                                Text("Enable Camera", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    if (isReelTab) {
                                                        videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                                    } else {
                                                        multiMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                                    }
                                                },
                                                shape = RoundedCornerShape(50),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                                            ) {
                                                Text("Pick Gallery", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            } else {
                                val slideVideoUrl = currentSlide.videoUrl.ifBlank { if (isReelTab) pickedVideoUri else "" }
                                if ((currentSlide.isVideo || isReelTab) && slideVideoUrl.isNotBlank()) {
                                    var videoPreviewMuted by remember(slideVideoUrl, keepOriginalAudio) { mutableStateOf(!keepOriginalAudio) }
                                    var videoPreviewVolume by remember(slideVideoUrl) { mutableFloatStateOf(1f) }
                                    StudioVideoPreviewPlayer(
                                        videoUrl = slideVideoUrl,
                                        thumbnailMediaKey = currentSlide.thumbnailKey.ifBlank { mediaKey },
                                        isMuted = videoPreviewMuted,
                                        volume = videoPreviewVolume,
                                        onToggleMute = { videoPreviewMuted = !videoPreviewMuted },
                                        onVolumeChange = { videoPreviewVolume = it },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    MediaArtwork(
                                        mediaKey = currentSlide.mediaKey.ifBlank { mediaKey },
                                        contentDescription = "Selected media preview",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .rotate(rotationDegrees)
                                    )
                                    if (isReelTab && slideVideoUrl.isBlank()) {
                                        Surface(
                                            color = Color(0xCC11101B),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = "Pick a video from gallery or tap Live Camera to record a Reel",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Horizontal Selected-Media Thumbnail Strip with Video badges & X remove buttons (up to 10 slides)
                        if (mediaKeys.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(mediaKeys.indices.toList(), key = { idx -> "${mediaKeys[idx]}_$idx" }) { idx ->
                                    val keyItem = mediaKeys[idx]
                                    val parsedSlide = remember(keyItem) { MixedMediaCarouselHelper.parseSlide(keyItem, mediaKey) }
                                    val isCurrent = idx == selectedSlideIdx && !showCameraHero
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedSlideIdx = idx
                                                mediaKey = parsedSlide.mediaKey
                                                if (parsedSlide.isVideo) pickedVideoUri = parsedSlide.videoUrl
                                                showCameraHero = false
                                            }
                                    ) {
                                        MediaArtwork(
                                            mediaKey = parsedSlide.thumbnailKey.ifBlank { parsedSlide.mediaKey },
                                            contentDescription = "Selected media ${idx + 1}",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (parsedSlide.isVideo) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xB307080E),
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(4.dp)
                                                    .size(22.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = "Video slide",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (isCurrent) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color.Transparent,
                                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                                modifier = Modifier.fillMaxSize()
                                            ) {}
                                        }
                                        if (mediaKeys.size > 1) {
                                            Surface(
                                                onClick = {
                                                    val updated = mediaKeys.toMutableList().apply { removeAt(idx) }
                                                    val nextList = updated.ifEmpty { listOf(MediaLibraryCatalog.DEFAULT_PRESET_KEY) }
                                                    mediaKeys = nextList
                                                    selectedSlideIdx = selectedSlideIdx.coerceIn(0, (nextList.size - 1).coerceAtLeast(0))
                                                    val nextParsed = MixedMediaCarouselHelper.parseSlide(nextList[selectedSlideIdx])
                                                    mediaKey = nextParsed.mediaKey
                                                    if (nextParsed.isVideo) pickedVideoUri = nextParsed.videoUrl
                                                },
                                                shape = CircleShape,
                                                color = Color(0xCC0F172A),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .minimumInteractiveComponentSize()
                                                    .size(24.dp)
                                                    .testTag("remove_media_thumb_$idx")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Remove media",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isReelTab) {
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                        },
                                        modifier = Modifier.testTag("pick_video_gallery_button")
                                    ) {
                                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Gallery Video")
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = { launchVideoRecorder() },
                                        modifier = Modifier.testTag("record_video_button")
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Record")
                                    }
                                }
                            } else {
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            multiMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                        },
                                        modifier = Modifier.testTag("pick_photo_gallery_button")
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (mediaKeys.size > 1) "Carousel (${mediaKeys.size}/10)" else "Gallery (Photos/Videos)")
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = { launchCameraSafely() },
                                        modifier = Modifier.testTag("open_camera_button")
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Camera")
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = { launchVideoRecorder() },
                                        modifier = Modifier.testTag("record_video_button")
                                    ) {
                                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Record Clip")
                                    }
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = { showPresetsSheet = true },
                                    modifier = Modifier.testTag("open_curated_presets_button")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BrandMagenta, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Curated Visuals")
                                }
                            }
                        }

                        // Expandable clean Edit Tools (Aspect / Rotate / Filters / Trim)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { showEditControls = !showEditControls },
                                modifier = Modifier.testTag("toggle_edit_tools_button")
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (showEditControls) "Hide Edit Tools" else "Edit, Filter & Trim")
                            }
                            if (!hasActiveVideo) {
                                IconButton(onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f }) {
                                    Icon(Icons.Default.RotateRight, contentDescription = "Rotate 90 degrees")
                                }
                            }
                        }

                        if (showEditControls) {
                            if (!hasActiveVideo) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ASPECT_RATIOS.forEachIndexed { idx, (label, _) ->
                                        FilterChip(
                                            selected = selectedAspectIdx == idx,
                                            onClick = { selectedAspectIdx = idx },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(PHOTO_FILTER_PRESETS) { preset ->
                                        FilterChip(
                                            selected = filterPreset == preset,
                                            onClick = { filterPreset = preset },
                                            label = { Text(preset) }
                                        )
                                    }
                                }
                                Text("Brightness: ${(brightnessAdj * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                                Slider(value = brightnessAdj, onValueChange = { brightnessAdj = it }, valueRange = -0.35f..0.35f)
                                Text("Contrast: ${(contrastAdj * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                                Slider(value = contrastAdj, onValueChange = { contrastAdj = it }, valueRange = 0.65f..1.5f)
                            } else {
                                Text("Trim Range: ${trimStartSec}s – ${trimEndSec}s", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = trimStartSec.toFloat(),
                                    onValueChange = { trimStartSec = it.toLong().coerceAtMost((trimEndSec - 3L).coerceAtLeast(0L)) },
                                    valueRange = 0f..55f
                                )
                                Slider(
                                    value = trimEndSec.toFloat(),
                                    onValueChange = { trimEndSec = it.toLong().coerceAtLeast(trimStartSec + 3L) },
                                    valueRange = 5f..60f
                                )
                            }
                        }
                    }
                }

                // Step 0 Primary Action Row: Go Live quick shortcut + Next -> Details & Share
                item(key = "step_zero_next_cta") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenGoLive,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("studio_quick_go_live_btn")
                        ) {
                            Icon(Icons.Default.LiveTv, contentDescription = null, tint = BrandLiveRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Go Live", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { composerStep = 1 },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("studio_next_step_cta")
                        ) {
                            Text("Next: Details & Collabs", fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                } else {
                // Step 1 Selected Media Summary Card with Back-to-Capture button
                item(key = "step_one_media_summary") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MediaArtwork(
                                mediaKey = currentSlide.thumbnailKey.ifBlank { mediaKey },
                                contentDescription = "Selected media thumbnail",
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isReelTab) "Reel Ready" else if (mediaKeys.size > 1) "${mediaKeys.size} Carousel Slides Ready" else "Media Ready",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (showCameraHero) "Tap Edit Media to capture or pick from gallery" else "Filter: $filterPreset • Aspect: ${ASPECT_RATIOS[selectedAspectIdx].first}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { composerStep = 0 },
                                modifier = Modifier.testTag("studio_edit_media_btn")
                            ) {
                                Text("Edit Media", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // SECTION 2: Caption, Hashtags (Empty Default!) & Audience
                item {
                    StudioSectionCard(title = "2. Caption, Hashtags & Audience") {
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it.take(400) },
                            label = { Text("Write a caption...") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("post_caption_input")
                        )

                        OutlinedTextField(
                            value = hashtagsRaw,
                            onValueChange = { hashtagsRaw = it.take(180) },
                            label = { Text("Hashtags (optional)") },
                            placeholder = { Text("Add your own hashtags, e.g. #photography #design") },
                            leadingIcon = { Icon(Icons.Default.Tag, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("post_hashtags_input")
                        )

                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it.take(60) },
                            label = { Text("Location (optional)") },
                            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("post_location_input")
                        )

                        Text("Audience", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                Triple("PUBLIC", "Public", Icons.Default.Public),
                                Triple("FOLLOWERS", "Followers", Icons.Default.Group),
                                Triple("CLOSE_FRIENDS", "Close Friends", Icons.Default.Star)
                            ).forEach { (key, label, icon) ->
                                FilterChip(
                                    selected = audience == key,
                                    onClick = {
                                        audience = key
                                        if (key == "CLOSE_FRIENDS" && profile.closeFriendsIds.isEmpty()) {
                                            showCloseFriendsSheet = true
                                        }
                                    },
                                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(label, fontSize = 12.sp) },
                                    modifier = Modifier.testTag("audience_chip_$key")
                                )
                            }
                        }

                        if (audience == "CLOSE_FRIENDS") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BrandEmerald.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (profile.closeFriendsIds.isEmpty()) {
                                            "Close Friends list is empty. Add people before publishing — we will never silently post to Public."
                                        } else {
                                            "Sharing privately with ${profile.closeFriendsIds.size} Close Friend${if (profile.closeFriendsIds.size == 1) "" else "s"}."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { showCloseFriendsSheet = true },
                                        modifier = Modifier.testTag("manage_close_friends_button")
                                    ) {
                                        Text("Manage", color = BrandEmerald, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = BrandAmber)
                                Column {
                                    Text("Schedule Drop", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = if (isScheduledDrop) {
                                            SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()).format(scheduledEpochMs)
                                        } else {
                                            "Queue up to 30 days ahead"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isScheduledDrop) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = isScheduledDrop,
                                onCheckedChange = { checked ->
                                    isScheduledDrop = checked
                                    if (checked && MediaValidationEngine.validateScheduleEpochMs(scheduledEpochMs) != null) {
                                        scheduledEpochMs = System.currentTimeMillis() + 6L * 3_600_000L
                                    }
                                },
                                modifier = Modifier.testTag("schedule_drop_switch")
                            )
                        }

                        if (isScheduledDrop) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val nowMs = System.currentTimeMillis()
                                    val presets = listOf(
                                        "+1h" to (nowMs + 3_600_000L),
                                        "+6h" to (nowMs + 6L * 3_600_000L),
                                        "+24h" to (nowMs + 24L * 3_600_000L),
                                        "+7d" to (nowMs + 7L * 24L * 3_600_000L),
                                        "+30d" to (nowMs + 30L * 24L * 3_600_000L)
                                    )
                                    items(presets, key = { it.first }) { (label, epoch) ->
                                        FilterChip(
                                            selected = kotlin.math.abs(scheduledEpochMs - epoch) < 120_000L,
                                            onClick = { scheduledEpochMs = epoch },
                                            label = { Text(label, fontSize = 11.sp) }
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { showSchedulePickerDialog = true },
                                    modifier = Modifier.testTag("open_schedule_picker_button")
                                ) {
                                    Text("Date & Time", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // SECTION 3: Audio & Optional Music Controls (Phase 7)
                item {
                    StudioSectionCard(title = "3. Audio & Optional Music") {
                        if (hasActiveVideo) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Keep Original Video Audio", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text("Preserves your video's native voice & sound when published", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = keepOriginalAudio,
                                    onCheckedChange = { keepOriginalAudio = it },
                                    modifier = Modifier.testTag("keep_original_audio_switch")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Trending Audio Suggestions", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text("Optional — leave off to publish without background music", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = showTrendingAudio,
                                onCheckedChange = { showTrendingAudio = it },
                                modifier = Modifier.testTag("toggle_trending_audio_switch")
                            )
                        }

                        if (selectedAudio.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BrandAmber.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(selectedAudio, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { previewAudioPlaying = !previewAudioPlaying }) {
                                            Icon(
                                                if (previewAudioPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = "Preview audio"
                                            )
                                        }
                                        IconButton(onClick = { previewAudioMuted = !previewAudioMuted }) {
                                            Icon(
                                                if (previewAudioMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                                contentDescription = "Mute audio preview"
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                selectedAudio = ""
                                                previewAudioPlaying = false
                                            },
                                            modifier = Modifier.testTag("remove_selected_audio_button")
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove music", tint = BrandCoral)
                                        }
                                    }
                                }
                            }
                        }

                        if (showTrendingAudio) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(MilestoneAndTaskCatalog.TRENDING_AUDIOS, key = { it.id }) { audio ->
                                    val chosen = selectedAudio == audio.title
                                    FilterChip(
                                        selected = chosen,
                                        onClick = { selectedAudio = if (chosen) "" else audio.title },
                                        label = { Text(audio.title, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                    }
                }

                // SECTION 4: Tag People & Paid Collaborator Invitations (Phase 8)
                item {
                    StudioSectionCard(title = "4. Tag People & Collaborators") {
                        // Standard Tagging (Free, Basic, Pro, Max)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tag People", fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (selectedTags.isEmpty()) "Mention accounts in this post"
                                    else selectedTags.joinToString(", ") { "@$it" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { showTagPickerSheet = true },
                                modifier = Modifier.testTag("tag_people_button")
                            ) {
                                Icon(Icons.Default.AlternateEmail, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tag (${selectedTags.size})")
                            }
                        }

                        // Collaborator Invitation via Owned Profiles or Collab ID (unlocked & realistic)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BrandMagenta.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, BrandMagenta.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showCollaboratorPickerSheet = true }
                                .testTag("invite_collaborator_button")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GroupAdd,
                                            contentDescription = "Invite collaborator",
                                            tint = BrandMagenta
                                        )
                                        Column {
                                            Text("Invite Collaborator (Collab ID)", fontWeight = FontWeight.Bold)
                                            Text(
                                                text = selectedCollaborator?.let {
                                                    "Pending invite: @${it.handle} (co-author display after acceptance)"
                                                } ?: "Invite by Collab ID (FG-...) or pick one of your creator profiles",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (selectedCollaborator != null) {
                                        IconButton(onClick = { selectedCollaborator = null }) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove collaborator", tint = BrandCoral)
                                        }
                                    }
                                }
                                Surface(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(activeCollabId))
                                        copiedOwnCollabId = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("studio_copy_collab_id_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Collab ID", tint = BrandMagenta, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = if (copiedOwnCollabId) "Copied $activeCollabId" else "Your Collab ID: $activeCollabId (tap to copy)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandMagenta
                                        )
                                    }
                                }
                            }
                        }

                        // Cross-Profile Promotion (promote another creator profile under your account)
                        if (siblingProfiles.isNotEmpty()) {
                            Text(
                                text = "Promote One of Your Profiles (optional)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Adds a clickable @profile spotlight badge and +15% discovery reach boost",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(siblingProfiles, key = { "promo_slot_${it.id}" }) { slot ->
                                    val chosen = promotedSiblingSlot?.id == slot.id
                                    FilterChip(
                                        selected = chosen,
                                        onClick = { promotedSiblingSlot = if (chosen) null else slot },
                                        label = { Text("@${slot.username}", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                        modifier = Modifier.testTag("promo_profile_chip_${slot.id}")
                                    )
                                }
                            }
                        }

                        // Optional Active Sponsorship Tagging
                        if (activeSponsorships.isNotEmpty()) {
                            Text("Brand Partnership (optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(activeSponsorships, key = { it.id }) { deal ->
                                    FilterChip(
                                        selected = selectedDealId == deal.id,
                                        onClick = { selectedDealId = if (selectedDealId == deal.id) null else deal.id },
                                        label = { Text(deal.brandName) }
                                    )
                                }
                            }
                        }
                    }
                }

                // SECTION 5: Publish Action (Real state-driven progress + Retry on failure)
                item {
                    val hasSingleVideoOnly = mediaKeys.size == 1 && MixedMediaCarouselHelper.isEncodedVideoSlide(mediaKeys.first())
                    val mediaType = when {
                        isReelTab -> "REEL"
                        hasSingleVideoOnly -> "VIDEO"
                        else -> "PHOTO"
                    }
                    val resolvedVideoUrl = when {
                        isReelTab -> pickedVideoUri.ifBlank { currentSlide.videoUrl }
                        hasSingleVideoOnly -> currentSlide.videoUrl.ifBlank { pickedVideoUri }
                        else -> mediaKeys
                            .firstOrNull { MixedMediaCarouselHelper.isEncodedVideoSlide(it) }
                            ?.let { MixedMediaCarouselHelper.parseSlide(it).videoUrl }
                            .orEmpty()
                    }
                    val publishError = (postPublishState as? PostPublishState.Error)?.message ?: mediaValidationError
                    val publishStage = when {
                        mediaProcessing -> "Preparing selected media..."
                        postPublishState is PostPublishState.Publishing -> postPublishState.stage
                        else -> null
                    }

                    fun submitCurrentDraft() {
                        if (audience == "CLOSE_FRIENDS" && profile.closeFriendsIds.isEmpty()) {
                            showCloseFriendsSheet = true
                            return
                        }
                        if (isScheduledDrop) {
                            val scheduleErr = MediaValidationEngine.validateScheduleEpochMs(scheduledEpochMs)
                            if (scheduleErr != null) {
                                mediaValidationError = scheduleErr
                                showSchedulePickerDialog = true
                                return
                            }
                        }
                        mediaValidationError = null
                        onPublishPostPayload(
                            PostPublishPayload(
                                mediaType = mediaType,
                                mediaKey = mediaKey,
                                mediaKeys = mediaKeys,
                                caption = caption,
                                hashtagsRaw = hashtagsRaw,
                                location = location,
                                taggedUsers = selectedTags,
                                audioTrack = selectedAudio,
                                sponsoredDealId = selectedDealId,
                                videoUrl = resolvedVideoUrl,
                                altText = altText,
                                audience = audience,
                                filterPreset = filterPreset,
                                brightnessAdj = brightnessAdj,
                                contrastAdj = contrastAdj,
                                saturationAdj = saturationAdj,
                                trimStartSec = trimStartSec,
                                trimEndSec = trimEndSec,
                                scheduledForEpochMs = if (isScheduledDrop) scheduledEpochMs else 0L,
                                collaboratorHandle = selectedCollaborator?.handle.orEmpty(),
                                collaboratorDisplayName = selectedCollaborator?.displayName.orEmpty(),
                                collaboratorAvatarHex = selectedCollaborator?.avatarColorHex ?: "#DF2C83",
                                keepOriginalAudio = keepOriginalAudio,
                                promotedProfileId = promotedSiblingSlot?.id.orEmpty(),
                                promotedProfileHandle = promotedSiblingSlot?.username.orEmpty(),
                                promotedProfileDisplayName = promotedSiblingSlot?.displayName.orEmpty(),
                                submissionNonce = draftSubmissionNonce
                            )
                        )
                    }

                    if (!publishError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = BrandCoral.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .testTag("publish_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Publish issue",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BrandCoral
                                    )
                                    Text(
                                        text = publishError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                OutlinedButton(
                                    onClick = { submitCurrentDraft() },
                                    enabled = !isPublishing && !mediaProcessing,
                                    modifier = Modifier.testTag("publish_retry_button")
                                ) {
                                    Text("Retry", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { submitCurrentDraft() },
                        enabled = !isPublishing && !mediaProcessing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("publish_post_button")
                    ) {
                        if (isPublishing || mediaProcessing) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = publishStage ?: "Publishing...",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Text(
                                text = when {
                                    isScheduledDrop -> "Schedule Drop"
                                    isReelTab -> "Post Reel"
                                    hasSingleVideoOnly -> "Post Video"
                                    mediaKeys.size > 1 -> "Post Carousel (${mediaKeys.size})"
                                    else -> "Post"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                } // end composerStep else
            }
        }
        }

        // Bottom Scrollable Sequence-Wise 3-Mode Selector Pills: POST | REEL | STORY
        // Modern Updated Instagram Bottom Mode Switcher (POST | STORY | REEL | LIVE)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF1A1C22),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val modes = listOf(
                        Triple(0, "POST", "Post"),
                        Triple(2, "STORY", "Story"),
                        Triple(1, "REEL", "Reel")
                    )
                    modes.forEach { (tabIdx, label, desc) ->
                        val selected = selectedTab == tabIdx
                        Surface(
                            onClick = { selectedTab = tabIdx },
                            shape = RoundedCornerShape(50),
                            color = if (selected) Color.White else Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("create_tab_${label.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.Black else Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                    letterSpacing = 0.7.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Live Broadcast Icon Button directly beside Reel (modern Instagram Live slot)
                    Surface(
                        onClick = onOpenGoLive,
                        shape = RoundedCornerShape(50),
                        color = BrandLiveRed.copy(alpha = 0.16f),
                        border = BorderStroke(0.75.dp, BrandLiveRed.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("create_tab_live")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LiveTv,
                                contentDescription = "Go Live",
                                tint = BrandLiveRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "LIVE",
                                color = BrandLiveRed,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.7.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheets & Dialogs
    if (showPresetsSheet) {
        CuratedMediaPickerSheet(
            currentMediaKey = mediaKey,
            onSelectAsset = { asset ->
                mediaKey = asset.key
                mediaKeys = listOf(asset.key)
                pickedVideoUri = ""
            },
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

    if (showTagPickerSheet) {
        AccountSearchPickerSheet(
            title = "Tag People",
            subtitle = "Select accounts to tag in this post",
            followers = followers,
            selectedHandles = selectedTags.toSet(),
            singleSelect = false,
            onSelectAccount = { acct ->
                selectedTags = if (acct.handle in selectedTags) {
                    selectedTags - acct.handle
                } else {
                    (selectedTags + acct.handle).take(10)
                }
            },
            onDismiss = { showTagPickerSheet = false },
            extraAccounts = siblingPickerAccounts
        )
    }

    if (showCollaboratorPickerSheet) {
        AccountSearchPickerSheet(
            title = "Invite Collaborator",
            subtitle = "Co-author using a creator's Collab ID or one of your own profiles",
            followers = followers,
            selectedHandles = setOfNotNull(selectedCollaborator?.handle),
            singleSelect = true,
            onSelectAccount = { acct -> selectedCollaborator = acct },
            onDismiss = { showCollaboratorPickerSheet = false },
            extraAccounts = siblingPickerAccounts,
            allowManualCollabId = true,
            activeCollabId = activeCollabId,
            activeProfileId = activeProfileIdNormalized,
            ownedProfiles = creatorProfiles
        )
    }

    // Real-World Date & Time Schedule Drop Picker (minSdk 24 safe, up to 30 days ahead)
    if (showSchedulePickerDialog) {
        var draftEpochMs by remember(scheduledEpochMs) { mutableLongStateOf(scheduledEpochMs) }
        val validationError = remember(draftEpochMs) { MediaValidationEngine.validateScheduleEpochMs(draftEpochMs) }
        val dateText = remember(draftEpochMs) {
            SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(draftEpochMs)
        }
        val timeText = remember(draftEpochMs) {
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(draftEpochMs)
        }

        fun shiftSchedule(field: Int, amount: Int) {
            val cal = Calendar.getInstance().apply { timeInMillis = draftEpochMs }
            cal.add(field, amount)
            val minFuture = System.currentTimeMillis() + MediaValidationEngine.MIN_SCHEDULE_LEAD_MS
            val maxFuture = System.currentTimeMillis() + MediaValidationEngine.MAX_SCHEDULE_WINDOW_MS
            draftEpochMs = cal.timeInMillis.coerceIn(minFuture, maxFuture)
        }

        Dialog(onDismissRequest = { showSchedulePickerDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_picker_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Schedule Drop (up to 30 Days)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(dateText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(timeText, color = BrandAmber, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { shiftSchedule(Calendar.DAY_OF_YEAR, -1) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) { Text("-1 Day", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { shiftSchedule(Calendar.DAY_OF_YEAR, 1) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) { Text("+1 Day", fontSize = 12.sp) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { shiftSchedule(Calendar.HOUR_OF_DAY, -1) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) { Text("-1 Hr", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { shiftSchedule(Calendar.HOUR_OF_DAY, 1) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) { Text("+1 Hr", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { shiftSchedule(Calendar.MINUTE, 15) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) { Text("+15m", fontSize = 12.sp) }
                    }
                    if (validationError != null) {
                        Text(validationError, color = BrandCoral, style = MaterialTheme.typography.labelSmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showSchedulePickerDialog = false }) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                scheduledEpochMs = draftEpochMs
                                isScheduledDrop = true
                                showSchedulePickerDialog = false
                            },
                            enabled = validationError == null,
                            shape = RoundedCornerShape(50)
                        ) { Text("Set Drop Time", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    // Real CameraX Photo Capture Dialog (used by Story editor)
    if (showCameraModal) {
        var useFront by remember { mutableStateOf(false) }
        var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
        Dialog(
            onDismissRequest = { showCameraModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                CameraXLivePreview(
                    cameraEnabled = true,
                    useFrontCamera = useFront,
                    avatarMediaKey = profile.avatarPreset,
                    displayName = profile.displayName,
                    onImageCaptureReady = { imageCaptureRef = it },
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GlassCircleButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Close camera",
                        onClick = { showCameraModal = false }
                    )
                    GlassCircleButton(
                        icon = Icons.Default.Cameraswitch,
                        contentDescription = "Flip camera",
                        onClick = { useFront = !useFront }
                    )
                }
                Surface(
                    onClick = {
                        val cap = imageCaptureRef ?: return@Surface
                        capturePhotoToAppStorage(
                            context = context,
                            imageCapture = cap,
                            onCaptured = { uriStr ->
                                mediaKey = uriStr
                                val cleaned = mediaKeys.filterNot { it == MediaLibraryCatalog.DEFAULT_PRESET_KEY }
                                mediaKeys = (listOf(uriStr) + cleaned).distinct().take(10)
                                selectedSlideIdx = 0
                                if (selectedTab == 2) storyMediaType = "PHOTO"
                                showCameraModal = false
                            },
                            onError = { showCameraModal = false }
                        )
                    },
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(4.dp, BrandAmber),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 28.dp)
                        .size(72.dp)
                        .testTag("camera_shutter_button")
                ) {}
            }
        }
    }
}

@Composable
private fun StudioSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
