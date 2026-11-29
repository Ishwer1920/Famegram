package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.core.copyPickedImageToAppStorage
import com.example.core.copyPickedMediaToAppStorage
import com.example.engine.CelebrityCatalog
import com.example.engine.FollowerSimulationEngine
import com.example.engine.MediaLibraryCatalog
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.QuotaAction
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.BrandSponsorship
import com.example.model.PlayerProfile
import com.example.ui.components.CameraXLivePreview
import com.example.ui.components.ExoReelPlayer
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.capturePhotoToAppStorage
import java.io.File
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandLiveRed
import com.example.ui.theme.BrandMagenta
import kotlinx.coroutines.launch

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
    val scheduledForEpochMs: Long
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
    val audience: String
)

private val PHOTO_FILTER_PRESETS = listOf("ORIGINAL", "NOIR", "WARM", "CINEMA", "FADE")
private val POST_AUDIENCES = listOf("PUBLIC", "FOLLOWERS", "CLOSE_FRIENDS")
private val ASPECT_RATIOS = listOf("4:5" to 0.85f, "1:1" to 1.0f, "16:9" to 1.45f)

/**
 * Upgraded v4.0.0 Creator Studio supporting all 6 modern creation flows:
 * 0 = Image Post (multi-image carousel, CameraX capture, crop/rotate/filters/adjustments, alt text, audience)
 * 1 = Video Post (gallery picker, ExoPlayer preview, trim start/end, cover frame)
 * 2 = Reel (vertical video, ExoPlayer preview, trim, trending audio, text overlay)
 * 3 = 24h Story (photo/video/CameraX, text, stickers, mentions, location, music, interactive Poll/Question/Countdown/Link)
 * 4 = Schedule Post (queued post on real-world timeline)
 * + Direct Go Live Studio launch button in header.
 */
@Composable
fun CreateContentScreen(
    initialTab: Int = 0, // 0=Photo, 1=Video, 2=Reel, 3=Story, 4=Schedule
    profile: PlayerProfile = PlayerProfile(),
    activeSponsorships: List<BrandSponsorship>,
    isPublishing: Boolean,
    onPublishPostPayload: (PostPublishPayload) -> Unit,
    onPublishStoryPayload: (StoryPublishPayload) -> Unit,
    onOpenGoLive: () -> Unit = {},
    onOpenPremium: () -> Unit = {},
    onNavigateAfterPublish: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var mediaKey by remember { mutableStateOf("preset_lifestyle") }
    var mediaKeys by remember { mutableStateOf(listOf("preset_lifestyle")) }
    var pickedVideoUri by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var altText by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("PUBLIC") }
    var hashtagsRaw by remember { mutableStateOf("#creator #aesthetic #trending") }
    var location by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedAudio by remember { mutableStateOf(MilestoneAndTaskCatalog.TRENDING_AUDIOS.first().title) }
    var selectedDealId by remember { mutableStateOf<String?>(null) }

    // Image editing controls
    var filterPreset by remember { mutableStateOf("ORIGINAL") }
    var rotationDegrees by remember { mutableFloatStateOf(0f) }
    var selectedAspectIdx by remember { mutableIntStateOf(0) }
    var brightnessAdj by remember { mutableFloatStateOf(0f) }
    var contrastAdj by remember { mutableFloatStateOf(1f) }
    var saturationAdj by remember { mutableFloatStateOf(1f) }
    var showCameraModal by remember { mutableStateOf(false) }

    // Video / Reel trim controls
    var trimStartSec by remember { mutableLongStateOf(0L) }
    var trimEndSec by remember { mutableLongStateOf(30L) }

    // Schedule Post delay hours
    var scheduleDelayHours by remember { mutableIntStateOf(6) }

    // Story-specific state
    var storyMediaType by remember { mutableStateOf("PHOTO") }
    var storyOverlayText by remember { mutableStateOf("") }
    var storySticker by remember { mutableStateOf("SPARK") }
    var storyMusic by remember { mutableStateOf("Golden Hour Lo-Fi") }
    var storyLocation by remember { mutableStateOf("") }
    var storyPollQuestion by remember { mutableStateOf("") }
    var storyPollOptA by remember { mutableStateOf("") }
    var storyPollOptB by remember { mutableStateOf("") }
    var storyQuestionPrompt by remember { mutableStateOf("") }
    var storyCountdownTitle by remember { mutableStateOf("") }
    var storyLinkUrl by remember { mutableStateOf("") }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val postQuota = remember(profile.isPremium, profile.quotaPostTimestamps) {
        QuotaAndLoyaltyEngine.evaluate(QuotaAction.POST, profile.quotaPostTimestamps, profile.isPremium)
    }
    val storyQuota = remember(profile.isPremium, profile.quotaStoryTimestamps) {
        QuotaAndLoyaltyEngine.evaluate(QuotaAction.STORY, profile.quotaStoryTimestamps, profile.isPremium)
    }

    // Zero-permission multi-photo picker (up to 5 photos for carousel)
    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val savedPaths = uris.mapNotNull { uri ->
                    copyPickedImageToAppStorage(context, uri) ?: uri.toString().take(300)
                }
                if (savedPaths.isNotEmpty()) {
                    mediaKey = savedPaths.first()
                    mediaKeys = savedPaths
                }
            }
        }
    }

    // Zero-permission Video Picker
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = copyPickedMediaToAppStorage(context, uri, "mp4")
                if (saved != null) {
                    pickedVideoUri = saved
                    if (selectedTab == 3) storyMediaType = "VIDEO"
                }
            }
        }
    }

    // Camera permission for real CameraX photo capture
    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showCameraModal = true
    }

    // Real video recording via Android Camera + FileProvider (Phase 5)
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
    var selectedMediaCategory by remember { mutableStateOf("All") }
    val filteredPresets = remember(selectedMediaCategory) {
        if (selectedMediaCategory == "All") MediaLibraryCatalog.ASSETS
        else MediaLibraryCatalog.byCategory(selectedMediaCategory)
    }

    val taggableAccounts = remember {
        CelebrityCatalog.DIRECTORY.take(10).map { "@${it.handle}" }
    }

    val parsedHashtags = remember(hashtagsRaw) {
        hashtagsRaw.split(" ", ",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
    }
    val isVideoOrReelTab = selectedTab == 1 || selectedTab == 2
    val isStoryTab = selectedTab == 3
    val isScheduleTab = selectedTab == 4

    val previewQuality = remember(selectedTab, caption, parsedHashtags, location, selectedTags, selectedAudio, mediaKeys.size) {
        FollowerSimulationEngine.calculateContentQuality(
            caption = caption,
            hashtags = parsedHashtags,
            location = location,
            taggedUsers = selectedTags,
            audioTrack = selectedAudio,
            isReel = isVideoOrReelTab
        ).coerceAtMost(100)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Creator Studio",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onOpenGoLive,
                    shape = RoundedCornerShape(16.dp),
                    color = BrandLiveRed.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, BrandLiveRed.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("create_go_live_shortcut")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.LiveTv, contentDescription = null, tint = BrandLiveRed, modifier = Modifier.size(14.dp))
                        Text("Go Live", color = BrandLiveRed, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                val activeQuota = if (isStoryTab) storyQuota else postQuota
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (activeQuota.isUnlimited) BrandGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (activeQuota.remaining == 0) BrandCoral else BrandAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.clickable(onClick = onOpenPremium)
                ) {
                    Text(
                        text = if (activeQuota.isUnlimited) "VIP ∞" else "${activeQuota.remaining}/${activeQuota.limit}",
                        color = if (activeQuota.isUnlimited) BrandGold else if (activeQuota.remaining == 0) BrandCoral else MaterialTheme.colorScheme.onSurface,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Image Post") }, modifier = Modifier.testTag("create_tab_photo"))
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Video Post") }, modifier = Modifier.testTag("create_tab_video"))
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Reel") }, modifier = Modifier.testTag("create_tab_reel"))
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("24h Story") }, modifier = Modifier.testTag("create_tab_story"))
            Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text("Schedule") }, modifier = Modifier.testTag("create_tab_schedule"))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Media Preview Canvas (with real ExoPlayer for picked videos + filter tint overlay + rotation)
            item(key = "media_preview") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val previewAspect = if (selectedTab == 0 || selectedTab == 4) ASPECT_RATIOS[selectedAspectIdx].second else 0.92f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(previewAspect)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF14141B))
                    ) {
                        if (pickedVideoUri.isNotBlank() && (isVideoOrReelTab || (isStoryTab && storyMediaType == "VIDEO"))) {
                            ExoReelPlayer(
                                videoUrl = pickedVideoUri,
                                thumbnailMediaKey = mediaKey,
                                isActive = true,
                                isUserPaused = false,
                                isMuted = true,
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
                        }

                        // Subtle editorial filter & exposure preview overlay
                        val filterTint = when (filterPreset) {
                            "NOIR" -> Color(0x66121218)
                            "WARM" -> Color(0x33F59E0B)
                            "CINEMA" -> Color(0x331E3A5F)
                            "FADE" -> Color(0x33D6D3D1)
                            else -> Color.Transparent
                        }
                        if (filterTint != Color.Transparent) {
                            Box(modifier = Modifier.fillMaxSize().background(filterTint))
                        }

                        if (mediaKeys.size > 1 && (selectedTab == 0 || selectedTab == 4)) {
                            Surface(
                                color = Color(0xAA000000),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                            ) {
                                Text(
                                    text = "${mediaKeys.size} Photos Carousel",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (isStoryTab && storyOverlayText.isNotBlank()) {
                            Surface(
                                color = Color(0xB8000000),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.align(Alignment.Center).padding(16.dp)
                            ) {
                                Text(
                                    text = storyOverlayText,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (isStoryTab && storyPollQuestion.isNotBlank()) {
                            Surface(
                                color = Color(0xCC181822),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.6f)),
                                modifier = Modifier.align(Alignment.BottomCenter).padding(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(storyPollQuestion, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(
                                        "${storyPollOptA.ifBlank { "Yes" }}  •  ${storyPollOptB.ifBlank { "No" }}",
                                        color = BrandAmber,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    // Multi-image thumbnail strip if user picked >1 image
                    if (mediaKeys.size > 1 && (selectedTab == 0 || selectedTab == 4)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(mediaKeys) { idx, key ->
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            if (mediaKey == key) 2.dp else 1.dp,
                                            if (mediaKey == key) BrandAmber else MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { mediaKey = key }
                                ) {
                                    MediaArtwork(mediaKey = key, contentDescription = "Slide ${idx + 1}", modifier = Modifier.fillMaxSize())
                                }
                            }
                        }
                    }

                    // Gallery / CameraX / Video Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                multiPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("pick_gallery_media_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(if (selectedTab == 0) "Gallery (1-5)" else "Pick Cover", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                if (granted) showCameraModal = true else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("capture_camera_photo_button")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Camera", fontSize = 12.sp)
                        }

                        if (isVideoOrReelTab || isStoryTab) {
                            OutlinedButton(
                                onClick = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("pick_video_media_button")
                            ) {
                                Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Video", fontSize = 12.sp)
                            }
                        }
                    }

                    if (isVideoOrReelTab || isStoryTab) {
                        OutlinedButton(
                            onClick = {
                                val dir = File(context.filesDir, "captured_media").apply { mkdirs() }
                                val outFile = File(dir, "reel_${System.currentTimeMillis()}.mp4")
                                pendingRecordedVideoFile = outFile
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    outFile
                                )
                                recordVideoLauncher.launch(uri)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("record_video_camera_button")
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Record Video with Camera", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Expanded 10-Category Curated Media Library (20 Editorial Presets)
                    Text(
                        "Creator Media Library (${MediaLibraryCatalog.ASSETS.size} presets • 10 categories)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandAmber
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("All") + MediaLibraryCatalog.CATEGORIES) { cat ->
                            FilterChip(
                                selected = selectedMediaCategory == cat,
                                onClick = { selectedMediaCategory = cat },
                                label = { Text(cat, fontSize = 11.sp) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredPresets, key = { it.key }) { preset ->
                            val isSelected = mediaKey == preset.key
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(78.dp)
                                    .clickable {
                                        mediaKey = preset.key
                                        if (preset.key !in mediaKeys) {
                                            mediaKeys = listOf(preset.key)
                                        }
                                    }
                                    .testTag("media_preset_${preset.key}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) BrandAmber else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    MediaArtwork(mediaKey = preset.key, contentDescription = preset.title, modifier = Modifier.fillMaxSize())
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = BrandAmber,
                                            modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(16.dp)
                                        )
                                    }
                                }
                                Text(preset.title, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Image Edit Tools (Aspect, Rotate, Filters, Brightness/Contrast/Saturation)
            if (selectedTab == 0 || isScheduleTab) {
                item(key = "image_editor_tools") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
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
                                Text("Crop, Rotate & Filters", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                IconButton(
                                    onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f },
                                    modifier = Modifier.testTag("create_rotate_image")
                                ) {
                                    Icon(Icons.Default.RotateRight, contentDescription = "Rotate image 90 degrees")
                                }
                            }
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
                            Text("Brightness (${"%.2f".format(brightnessAdj)}) • Contrast (${"%.2f".format(contrastAdj)}) • Saturation (${"%.2f".format(saturationAdj)})", style = MaterialTheme.typography.labelSmall)
                            Slider(value = brightnessAdj, onValueChange = { brightnessAdj = it }, valueRange = -0.4f..0.4f)
                            Slider(value = contrastAdj, onValueChange = { contrastAdj = it }, valueRange = 0.6f..1.6f)
                            Slider(value = saturationAdj, onValueChange = { saturationAdj = it }, valueRange = 0f..1.8f)
                        }
                    }
                }
            }

            // Video / Reel Trim Controls
            if (isVideoOrReelTab) {
                item(key = "video_trim_tools") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Clip Trim: ${trimStartSec}s – ${trimEndSec}s (${(trimEndSec - trimStartSec).coerceAtLeast(3)}s cut)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(
                                value = trimStartSec.toFloat(),
                                onValueChange = { v ->
                                    trimStartSec = v.toLong().coerceAtMost((trimEndSec - 3L).coerceAtLeast(0L))
                                },
                                valueRange = 0f..55f
                            )
                            Slider(
                                value = trimEndSec.toFloat(),
                                onValueChange = { v ->
                                    trimEndSec = v.toLong().coerceAtLeast(trimStartSec + 3L)
                                },
                                valueRange = 3f..60f
                            )
                        }
                    }
                }
            }

            // Schedule Post Time Selector
            if (isScheduleTab) {
                item(key = "schedule_selector") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = BrandAmber)
                                Text("Schedule Release on Real-World Clock", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1 to "+1h", 6 to "+6h", 24 to "+24h", 72 to "+3d").forEach { (hrs, lbl) ->
                                    FilterChip(
                                        selected = scheduleDelayHours == hrs,
                                        onClick = { scheduleDelayHours = hrs },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isStoryTab) {
                item(key = "quality_preview") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(18.dp))
                                    Text("Projected Content Quality", style = MaterialTheme.typography.labelLarge)
                                }
                                Text("$previewQuality / 100", color = if (previewQuality >= 80) BrandEmerald else BrandAmber, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { previewQuality / 100f },
                                color = if (previewQuality >= 80) BrandEmerald else BrandCoral,
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }

                item(key = "post_fields") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it.take(500) },
                            label = { Text("Write a compelling caption...") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("create_caption_input")
                        )
                        OutlinedTextField(
                            value = hashtagsRaw,
                            onValueChange = { hashtagsRaw = it },
                            label = { Text("Hashtags (space separated)") },
                            leadingIcon = { Icon(Icons.Default.Tag, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("create_hashtags_input")
                        )
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it.take(80) },
                            label = { Text("Add Location (e.g., Mumbai, Tokyo, Santorini)") },
                            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("create_location_input")
                        )
                        OutlinedTextField(
                            value = altText,
                            onValueChange = { altText = it.take(200) },
                            label = { Text("Accessibility Alt Text (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Audience Visibility", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            POST_AUDIENCES.forEach { aud ->
                                FilterChip(
                                    selected = audience == aud,
                                    onClick = { audience = aud },
                                    label = { Text(aud.replace("_", " ")) }
                                )
                            }
                        }
                    }
                }

                if (isVideoOrReelTab) {
                    item(key = "reel_audio") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = BrandCoral)
                                Text("Trending Audio Track", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(MilestoneAndTaskCatalog.TRENDING_AUDIOS, key = { it.id }) { audio ->
                                    FilterChip(
                                        selected = selectedAudio == audio.title,
                                        onClick = { selectedAudio = audio.title },
                                        label = { Text("${audio.title} (+${audio.viralBonusPct}%)") }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "tag_users") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Tag Collaborators / Creators", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(taggableAccounts) { handle ->
                                val isTagged = handle in selectedTags
                                FilterChip(
                                    selected = isTagged,
                                    onClick = {
                                        selectedTags = if (isTagged) selectedTags - handle else (selectedTags + handle).take(10)
                                    },
                                    label = { Text(handle) }
                                )
                            }
                        }
                    }
                }

                val matchingDeals = activeSponsorships.filter {
                    it.status == "ACTIVE" &&
                        ((!isVideoOrReelTab && it.deliverableType == "PHOTO") ||
                            (isVideoOrReelTab && it.deliverableType == "REEL"))
                }
                if (matchingDeals.isNotEmpty()) {
                    item(key = "sponsor_attachment") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Attach Active Brand Sponsorship", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = BrandAmber)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(matchingDeals, key = { it.id }) { deal ->
                                    FilterChip(
                                        selected = selectedDealId == deal.id,
                                        onClick = { selectedDealId = if (selectedDealId == deal.id) null else deal.id },
                                        label = { Text("${deal.brandName} (${deal.completedPosts}/${deal.requiredPosts})") }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "publish_post_cta") {
                    Button(
                        onClick = {
                            val type = when (selectedTab) {
                                1 -> "VIDEO"
                                2 -> "REEL"
                                else -> "PHOTO"
                            }
                            val scheduledMs = if (isScheduleTab) {
                                System.currentTimeMillis() + scheduleDelayHours * 3_600_000L
                            } else {
                                0L
                            }
                            onPublishPostPayload(
                                PostPublishPayload(
                                    mediaType = type,
                                    mediaKey = mediaKey,
                                    mediaKeys = mediaKeys,
                                    caption = caption,
                                    hashtagsRaw = hashtagsRaw,
                                    location = location,
                                    taggedUsers = selectedTags,
                                    audioTrack = if (isVideoOrReelTab) selectedAudio else "",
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
                                    scheduledForEpochMs = scheduledMs
                                )
                            )
                            if (postQuota.allowed) {
                                caption = ""
                                pickedVideoUri = ""
                                selectedDealId = null
                                onNavigateAfterPublish()
                            }
                        },
                        enabled = !isPublishing,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("publish_content_button")
                    ) {
                        if (isPublishing) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = when (selectedTab) {
                                    1 -> "Publish Video Post"
                                    2 -> "Publish HD Video Reel"
                                    4 -> "Schedule Post (+${scheduleDelayHours}h)"
                                    else -> "Share Photo Post"
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                // Full 24h Story Studio (Polls, Questions, Countdowns, Mentions, Location, Link, Audience)
                item(key = "story_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = storyMediaType == "PHOTO", onClick = { storyMediaType = "PHOTO" }, label = { Text("Photo Story") })
                            FilterChip(selected = storyMediaType == "VIDEO", onClick = { storyMediaType = "VIDEO" }, label = { Text("Video Story") })
                        }
                        OutlinedTextField(
                            value = storyOverlayText,
                            onValueChange = { storyOverlayText = it.take(200) },
                            label = { Text("Story Text Overlay") },
                            placeholder = { Text("Behind the scenes at sunset...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("story_text_input")
                        )
                        OutlinedTextField(
                            value = storyLocation,
                            onValueChange = { storyLocation = it.take(60) },
                            label = { Text("Location Sticker (Optional)") },
                            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = storyPollQuestion,
                            onValueChange = { storyPollQuestion = it.take(100) },
                            label = { Text("Interactive Poll Question (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (storyPollQuestion.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = storyPollOptA,
                                    onValueChange = { storyPollOptA = it.take(30) },
                                    label = { Text("Option A") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = storyPollOptB,
                                    onValueChange = { storyPollOptB = it.take(30) },
                                    label = { Text("Option B") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = storyQuestionPrompt,
                            onValueChange = { storyQuestionPrompt = it.take(100) },
                            label = { Text("Ask Me Anything Question Prompt (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = storyCountdownTitle,
                            onValueChange = { storyCountdownTitle = it.take(60) },
                            label = { Text("24h Drop Countdown Label (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = storyLinkUrl,
                            onValueChange = { storyLinkUrl = it.take(180) },
                            label = { Text("Link Sticker URL (Optional)") },
                            leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Sticker & Music", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("SPARK", "POLL", "Q&A", "NEW DROP", "LIVE BTS", "COUNTDOWN")) { st ->
                                FilterChip(selected = storySticker == st, onClick = { storySticker = st }, label = { Text(st) })
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MilestoneAndTaskCatalog.TRENDING_AUDIOS, key = { it.id }) { audio ->
                                FilterChip(selected = storyMusic == audio.title, onClick = { storyMusic = audio.title }, label = { Text(audio.title) })
                            }
                        }
                        Text("Story Audience", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            POST_AUDIENCES.forEach { aud ->
                                FilterChip(selected = audience == aud, onClick = { audience = aud }, label = { Text(aud.replace("_", " ")) })
                            }
                        }
                        Button(
                            onClick = {
                                val pollOpts = if (storyPollQuestion.isNotBlank()) {
                                    listOf(storyPollOptA.ifBlank { "Yes" }, storyPollOptB.ifBlank { "No" })
                                } else {
                                    emptyList()
                                }
                                onPublishStoryPayload(
                                    StoryPublishPayload(
                                        mediaType = storyMediaType,
                                        mediaKey = mediaKey,
                                        overlayText = storyOverlayText,
                                        sticker = storySticker,
                                        musicTrack = storyMusic,
                                        videoUrl = if (storyMediaType == "VIDEO") pickedVideoUri else "",
                                        mentions = selectedTags,
                                        location = storyLocation,
                                        pollQuestion = storyPollQuestion,
                                        pollOptions = pollOpts,
                                        questionPrompt = storyQuestionPrompt,
                                        countdownTitle = storyCountdownTitle,
                                        countdownEpochMs = if (storyCountdownTitle.isNotBlank()) System.currentTimeMillis() + 86_400_000L else 0L,
                                        linkUrl = storyLinkUrl,
                                        audience = audience
                                    )
                                )
                                if (storyQuota.allowed) {
                                    storyOverlayText = ""
                                    storyPollQuestion = ""
                                    storyQuestionPrompt = ""
                                    pickedVideoUri = ""
                                    onNavigateAfterPublish()
                                }
                            },
                            enabled = !isPublishing,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("publish_story_button")
                        ) {
                            Text("Publish 24h Story", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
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
                                mediaKeys = (listOf(uriStr) + mediaKeys.filterNot { it == "preset_lifestyle" }).distinct().take(5)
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
