package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.core.persistPickedImageWithValidation
import com.example.core.persistPickedVideoWithThumbnail
import com.example.engine.CollaboratorAccessEngine
import com.example.engine.DemoCommunityAccount
import com.example.engine.LivingCreatorUniverseEngine
import com.example.engine.MediaLibraryCatalog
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
    val promotedProfileDisplayName: String = ""
)

private val PHOTO_FILTER_PRESETS = listOf("ORIGINAL", "NOIR", "WARM", "CINEMA", "FADE")
private val ASPECT_RATIOS = listOf("4:5" to 0.85f, "1:1" to 1.0f, "16:9" to 1.45f)

/**
 * Modern Creator Studio (Phases 3–10):
 * 0 = Photo Post | 1 = Video Post | 2 = Reel | 3 = 24h Story (Full-screen StoryEditorScreen) | 4 = Schedule
 * - Unmuted video preview with Play/Pause, Mute/Unmute, Volume slider, Scrubber, Replay & silent-track indicator.
 * - Curated visual presets with 8 categories & preview before apply (old unwanted presets removed).
 * - Empty hashtags by default, optional music with trending suggestions toggle, Public default + Close Friends check.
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
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var mediaKey by remember { mutableStateOf(MediaLibraryCatalog.DEFAULT_PRESET_KEY) }
    var mediaKeys by remember { mutableStateOf(listOf(MediaLibraryCatalog.DEFAULT_PRESET_KEY)) }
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

    // Tagging, Paid Collaborators & Cross-Profile Promotion (Phase 8)
    var selectedTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedCollaborator by remember { mutableStateOf<DemoCommunityAccount?>(null) }
    var promotedSiblingSlot by remember { mutableStateOf<com.example.model.CreatorProfileSlot?>(null) }
    var selectedDealId by remember { mutableStateOf<String?>(null) }

    val activeProfileIdNormalized = remember(profile.activeProfileId) {
        com.example.engine.ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
    }
    val siblingProfiles = remember(creatorProfiles, activeProfileIdNormalized) {
        creatorProfiles.filter { it.id != activeProfileIdNormalized && it.username.isNotBlank() }
    }
    val siblingPickerAccounts = remember(siblingProfiles) {
        siblingProfiles.map { slot ->
            DemoCommunityAccount(
                id = "own_slot_${slot.id}",
                displayName = slot.displayName.ifBlank { slot.username },
                handle = slot.username,
                bio = if (slot.isCelebrityProfile) "Your Celebrity Star Profile" else "Your Creator Profile",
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
    var scheduleDelayHours by remember { mutableIntStateOf(6) }

    // Modals & Bottom Sheets
    var showCameraModal by remember { mutableStateOf(false) }
    var showPresetsSheet by remember { mutableStateOf(false) }
    var showCloseFriendsSheet by remember { mutableStateOf(false) }
    var showTagPickerSheet by remember { mutableStateOf(false) }
    var showCollaboratorPickerSheet by remember { mutableStateOf(false) }
    var showCollaboratorUpgradeDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val canInviteCollaborator = remember(profile.isPremium, profile.subscriptionTier, profile.premiumExpiresAtEpochMs) {
        CollaboratorAccessEngine.canInviteCollaborators(profile)
    }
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

    // Zero-permission multi-photo picker with validation & safe compression to durable storage
    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                mediaProcessing = true
                mediaValidationError = null
                onResetPublishState()
                val savedPaths = mutableListOf<String>()
                var firstError: String? = null
                for (uri in uris) {
                    val res = persistPickedImageWithValidation(context, uri)
                    if (res.isSuccess && res.mediaUri.isNotBlank()) {
                        savedPaths += res.mediaUri
                    } else if (firstError == null) {
                        firstError = res.errorMessage
                    }
                }
                if (savedPaths.isNotEmpty()) {
                    mediaKey = savedPaths.first()
                    mediaKeys = savedPaths
                    draftSubmissionNonce = System.currentTimeMillis()
                    if (selectedTab == 3) storyMediaType = "PHOTO"
                }
                if (firstError != null) {
                    mediaValidationError = firstError
                }
                mediaProcessing = false
            }
        }
    }

    // Zero-permission Video Picker (validates, persists bytes + extracts durable cover thumbnail)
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
                    pickedVideoUri = res.mediaUri
                    if (res.thumbnailUri.isNotBlank()) {
                        mediaKey = res.thumbnailUri
                        mediaKeys = listOf(res.thumbnailUri)
                    }
                    draftSubmissionNonce = System.currentTimeMillis()
                    if (selectedTab == 3) storyMediaType = "VIDEO"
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
        if (granted) showCameraModal = true
    }

    var pendingRecordedVideoFile by remember { mutableStateOf<File?>(null) }
    val recordVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val file = pendingRecordedVideoFile
        if (success && file != null && file.exists() && file.length() > 0L) {
            pickedVideoUri = file.absolutePath
            if (selectedTab == 3) storyMediaType = "VIDEO"
        }
    }

    fun launchCameraSafely() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) showCameraModal = true else cameraPermLauncher.launch(Manifest.permission.CAMERA)
    }

    fun launchVideoRecorder() {
        val mediaDir = File(context.filesDir, "captured_media").apply { mkdirs() }
        val videoFile = File(mediaDir, "fg_video_${System.currentTimeMillis()}.mp4")
        pendingRecordedVideoFile = videoFile
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", videoFile)
        recordVideoLauncher.launch(uri)
    }

    val isVideoOrReelTab = selectedTab == 1 || selectedTab == 2
    val isStoryTab = selectedTab == 3
    val isScheduleTab = selectedTab == 4

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Editorial Composer Header: X close + "New post" + inline active profile avatar switcher pill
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
                    onClick = onClose,
                    modifier = Modifier.testTag("create_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close composer"
                    )
                }
                Text(
                    text = when (selectedTab) {
                        1 -> "New video"
                        2 -> "New reel"
                        3 -> "New story"
                        4 -> "Schedule"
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

        // Mode Selector Tabs
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp,
            divider = {}
        ) {
            listOf("Photo", "Video", "Reel", "Story", "Schedule").forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.ExtraBold else FontWeight.Medium) },
                    modifier = Modifier.testTag("create_tab_${title.lowercase()}")
                )
            }
        }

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
                            multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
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

            // Structured Photo / Video / Reel / Schedule Creator Flow
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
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

                // SECTION 1: Media Selection & Live Unmuted Preview
                item {
                    StudioSectionCard(title = "1. Media & Preview") {
                        val previewRatio = when {
                            selectedTab == 2 -> 9f / 14f
                            selectedTab == 1 -> 16f / 10f
                            else -> ASPECT_RATIOS[selectedAspectIdx].second
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(previewRatio)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF0E0D16))
                                .testTag("studio_media_preview_box")
                        ) {
                            if (isVideoOrReelTab && pickedVideoUri.isNotBlank()) {
                                var videoPreviewMuted by remember(pickedVideoUri, keepOriginalAudio) { mutableStateOf(!keepOriginalAudio) }
                                var videoPreviewVolume by remember(pickedVideoUri) { mutableFloatStateOf(1f) }
                                StudioVideoPreviewPlayer(
                                    videoUrl = pickedVideoUri,
                                    thumbnailMediaKey = mediaKey,
                                    isMuted = videoPreviewMuted,
                                    volume = videoPreviewVolume,
                                    onToggleMute = { videoPreviewMuted = !videoPreviewMuted },
                                    onVolumeChange = { videoPreviewVolume = it },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                MediaArtwork(
                                    mediaKey = mediaKey,
                                    contentDescription = "Selected media preview",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .rotate(rotationDegrees)
                                )
                                if (isVideoOrReelTab && pickedVideoUri.isBlank()) {
                                    Surface(
                                        color = Color(0xCC11101B),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = "Pick a video from gallery or record to preview with full audio",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Horizontal Selected-Media Thumbnail Strip with X remove buttons
                        if (!isVideoOrReelTab && mediaKeys.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(mediaKeys.indices.toList(), key = { idx -> "${mediaKeys[idx]}_$idx" }) { idx ->
                                    val keyItem = mediaKeys[idx]
                                    val isCurrent = keyItem == mediaKey
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { mediaKey = keyItem }
                                    ) {
                                        MediaArtwork(
                                            mediaKey = keyItem,
                                            contentDescription = "Selected media ${idx + 1}",
                                            modifier = Modifier.fillMaxSize()
                                        )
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
                                                    mediaKeys = updated.ifEmpty { listOf(MediaLibraryCatalog.DEFAULT_PRESET_KEY) }
                                                    if (mediaKey !in mediaKeys) mediaKey = mediaKeys.first()
                                                },
                                                shape = CircleShape,
                                                color = Color(0xCC0F172A),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(22.dp)
                                                    .testTag("remove_media_thumb_$idx")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Remove photo",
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
                            if (isVideoOrReelTab) {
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
                                            multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        modifier = Modifier.testTag("pick_photo_gallery_button")
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (mediaKeys.size > 1) "Photos (${mediaKeys.size})" else "Gallery")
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
                            if (!isVideoOrReelTab) {
                                IconButton(onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f }) {
                                    Icon(Icons.Default.RotateRight, contentDescription = "Rotate 90 degrees")
                                }
                            }
                        }

                        if (showEditControls) {
                            if (!isVideoOrReelTab) {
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

                        if (isScheduleTab) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = BrandAmber)
                                Text("Schedule in +${scheduleDelayHours} hours", fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = scheduleDelayHours.toFloat(),
                                onValueChange = { scheduleDelayHours = it.roundToInt().coerceIn(1, 72) },
                                valueRange = 1f..72f
                            )
                        }
                    }
                }

                // SECTION 3: Audio & Optional Music Controls (Phase 7)
                item {
                    StudioSectionCard(title = "3. Audio & Optional Music") {
                        if (isVideoOrReelTab) {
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

                        // Collaborator Invitation (Pro & Max only)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (canInviteCollaborator) BrandMagenta.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (canInviteCollaborator) BrandMagenta.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (canInviteCollaborator) {
                                        showCollaboratorPickerSheet = true
                                    } else {
                                        showCollaboratorUpgradeDialog = true
                                    }
                                }
                                .testTag("invite_collaborator_button")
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
                                    Icon(
                                        imageVector = if (canInviteCollaborator) Icons.Default.GroupAdd else Icons.Default.Lock,
                                        contentDescription = "Invite collaborator",
                                        tint = if (canInviteCollaborator) BrandMagenta else BrandGold
                                    )
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Invite Collaborator", fontWeight = FontWeight.Bold)
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (canInviteCollaborator) BrandMagenta else BrandGold.copy(alpha = 0.22f)
                                            ) {
                                                Text(
                                                    text = if (canInviteCollaborator) "PRO / MAX" else "PRO / MAX LOCKED",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (canInviteCollaborator) Color.White else BrandGold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = selectedCollaborator?.let {
                                                "Pending invite: @${it.handle} (co-author display after acceptance)"
                                            } ?: if (canInviteCollaborator) {
                                                "Search & invite a creator to co-author (@you × @collaborator)"
                                            } else {
                                                "Upgrade to Pro or Max to invite co-authors"
                                            },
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
                    val mediaType = when (selectedTab) {
                        1 -> "VIDEO"
                        2 -> "REEL"
                        else -> "PHOTO"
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
                                videoUrl = if (isVideoOrReelTab) pickedVideoUri else "",
                                altText = altText,
                                audience = audience,
                                filterPreset = filterPreset,
                                brightnessAdj = brightnessAdj,
                                contrastAdj = contrastAdj,
                                saturationAdj = saturationAdj,
                                trimStartSec = trimStartSec,
                                trimEndSec = trimEndSec,
                                scheduledForEpochMs = if (isScheduleTab) System.currentTimeMillis() + (scheduleDelayHours * 3_600_000L) else 0L,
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
                                text = when (selectedTab) {
                                    1 -> "Post Video"
                                    2 -> "Post Reel"
                                    4 -> "Schedule Post (+${scheduleDelayHours}h)"
                                    else -> "Post"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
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
            subtitle = "Co-author with one of your profiles or another creator (@you × @collaborator)",
            followers = followers,
            selectedHandles = setOfNotNull(selectedCollaborator?.handle),
            singleSelect = true,
            onSelectAccount = { acct -> selectedCollaborator = acct },
            onDismiss = { showCollaboratorPickerSheet = false },
            extraAccounts = siblingPickerAccounts
        )
    }

    if (showCollaboratorUpgradeDialog) {
        CollaboratorUpgradeDialog(
            onUpgradeClick = onOpenPremium,
            onDismiss = { showCollaboratorUpgradeDialog = false }
        )
    }

    // Real CameraX Photo Capture Dialog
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
                                mediaKeys = (listOf(uriStr) + mediaKeys.filterNot { it == MediaLibraryCatalog.DEFAULT_PRESET_KEY }).distinct().take(5)
                                if (selectedTab == 3) storyMediaType = "PHOTO"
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
