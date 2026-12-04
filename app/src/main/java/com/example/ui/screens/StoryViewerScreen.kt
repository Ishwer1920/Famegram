package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.core.formatRelativeTime
import com.example.engine.CelebrityCatalog
import com.example.engine.DemoCommunityAccounts
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.StoryCanvasCodec
import com.example.engine.StoryDeckNavigator
import com.example.engine.StoryPollEngine
import com.example.engine.StoryTopViewerEngine
import com.example.engine.StoryViewerEntry
import com.example.model.ChatThread
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.AnimatedExactCounterText
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.ExoReelPlayer
import com.example.ui.components.MediaArtwork
import com.example.ui.components.StoryCanvasReadOnlyOverlayLayer
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.ChatSentCoral
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Single segment inside an account's Story deck.
 */
data class StorySegmentItem(
    val id: String,
    val mediaKey: String,
    val videoUrl: String = "",
    val overlayText: String = "",
    val sticker: String = "",
    val musicTrack: String = "",
    val location: String = "",
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val pollVotes: List<Long> = emptyList(),
    val pollVoterHandles: List<String> = emptyList(),
    val questionPrompt: String = "",
    val countdownTitle: String = "",
    val countdownEpochMs: Long = 0L,
    val countdownTimezone: String = "",
    val audience: String = "PUBLIC",
    val canvasElementsJson: String = "",
    val timeLabel: String = "Just now",
    val viewsCount: Long = 0L,
    val reactionsCount: Long = 0L,
    val viewers: List<String> = emptyList(),
    val replies: List<String> = emptyList(),
    val highlightTitle: String = "",
    val promotedCommunityId: String = "",
    val promotedCommunityName: String = "",
    val linkUrl: String = ""
)

/**
 * An account's stack of Story segments (either the player's own stories or a DirectoryPersona's story).
 */
data class StoryAccountDeck(
    val accountKey: String,
    val isOwner: Boolean,
    val handle: String,
    val displayName: String,
    val initials: String,
    val avatarColorHex: String,
    val avatarMediaKey: String? = null,
    val verified: Boolean = false,
    val persona: DirectoryPersona? = null,
    val segments: List<StorySegmentItem>
)

private data class FloatingEmojiParticle(
    val id: Long,
    val emoji: String,
    val xFraction: Float
)

/**
 * Full-screen immersive Story Viewer supporting:
 * - Multi-segment & multi-account story decks
 * - Tap right/left to advance/rewind segments or accounts
 * - Long press to pause & release to resume
 * - Double tap to like with heart burst & haptic feedback
 * - Horizontal swipe left/right to switch accounts
 * - Vertical swipe down to close smoothly
 * - Vertical swipe up on OWN stories ONLY to slide up the detailed Story Viewers Panel
 *   (with top story thumbnail switcher, avatar heart/reaction/online badges, Delete button & direct Message buttons)
 * - Other accounts' stories: "Send message" reply bar + 6-emoji Quick Reactions grid with floating emoji particle bursts
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractiveStoryViewerScreen(
    decks: List<StoryAccountDeck>,
    initialAccountIndex: Int,
    initialSegmentIndex: Int = 0,
    ownerProfile: PlayerProfile = PlayerProfile(),
    chatThreads: List<ChatThread> = emptyList(),
    onUpdateTopViewersLimit: (Int) -> Unit = {},
    onClose: () -> Unit,
    onPinToHighlight: (storyId: String, title: String) -> Unit,
    onDeleteOwnStory: (storyId: String) -> Unit,
    onSendStoryReply: (persona: DirectoryPersona, storySummary: String, replyOrEmoji: String) -> Unit,
    onOpenPersonaProfile: (DirectoryPersona) -> Unit,
    onOpenPersonaChat: (DirectoryPersona) -> Unit,
    onReportStory: (storyId: String, reason: String) -> Unit,
    onVoteStoryPoll: (storyId: String, optionIndex: Int) -> Unit = { _, _ -> },
    onCountdownExpired: (storyId: String, countdownTitle: String) -> Unit = { _, _ -> },
    onOpenCommunity: (String) -> Unit = {}
) {
    if (decks.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var accountIndex by remember { mutableIntStateOf(initialAccountIndex.coerceIn(0, decks.lastIndex)) }
    val safeAccountIndex = accountIndex.coerceIn(0, decks.lastIndex)
    val currentDeck = decks[safeAccountIndex]
    if (currentDeck.segments.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val segmentCount = currentDeck.segments.size.coerceAtLeast(1)

    var segmentIndex by remember(safeAccountIndex) {
        mutableIntStateOf(
            if (safeAccountIndex == initialAccountIndex) initialSegmentIndex.coerceIn(0, segmentCount - 1)
            else 0
        )
    }
    val safeSegmentIndex = segmentIndex.coerceIn(0, currentDeck.segments.lastIndex)
    val currentSegment = currentDeck.segments[safeSegmentIndex]

    var progress by remember(currentDeck.accountKey, currentSegment.id) { mutableFloatStateOf(0f) }
    var lastNavTapMs by remember { mutableLongStateOf(0L) }
    val latestDecks by rememberUpdatedState(decks)
    var isHoldingPause by remember { mutableStateOf(false) }
    var showViewersSheet by remember { mutableStateOf(false) }
    var showHighlightDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showQuickReactions by remember { mutableStateOf(false) }
    var replyDraft by remember { mutableStateOf("") }
    var isMuted by remember { mutableStateOf(false) }
    var likedSegments by remember { mutableStateOf(setOf<String>()) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var highlightDraft by remember(currentSegment.id) {
        mutableStateOf(currentSegment.highlightTitle.ifBlank { "Moments" })
    }
    var dragDismissOffsetY by remember { mutableFloatStateOf(0f) }

    val floatingParticles = remember { mutableStateListOf<FloatingEmojiParticle>() }

    val isVideoStory = currentSegment.videoUrl.isNotBlank()
    val isPaused = isHoldingPause || showViewersSheet || showHighlightDialog ||
        showDeleteConfirm || showMoreMenu || showQuickReactions || replyDraft.isNotEmpty()
    val isSegmentLiked = currentSegment.id in likedSegments

    fun applyDeckPosition(next: com.example.engine.StoryDeckPosition) {
        if (next.shouldClose) {
            onClose()
        } else {
            val maxAcctIdx = (latestDecks.size - 1).coerceAtLeast(0)
            accountIndex = next.accountIndex.coerceIn(0, maxAcctIdx)
            segmentIndex = next.segmentIndex.coerceAtLeast(0)
            progress = 0f
            showQuickReactions = false
            replyDraft = ""
        }
    }

    fun launchEmojiBurst(emoji: String) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        val baseId = System.currentTimeMillis()
        repeat(7) { idx ->
            val particle = FloatingEmojiParticle(
                id = baseId + idx,
                emoji = emoji,
                xFraction = 0.18f + (idx * 0.1f) + Random.nextFloat() * 0.08f
            )
            floatingParticles.add(particle)
            scope.launch {
                delay(1_450L)
                floatingParticles.removeAll { it.id == particle.id }
            }
        }
    }

    // Auto-advance progress bar keyed stably on (accountKey, segmentId, isPaused) so live view updates NEVER reset or exit
    LaunchedEffect(currentDeck.accountKey, currentSegment.id, isPaused) {
        if (isPaused) return@LaunchedEffect
        while (progress < 1f) {
            delay(if (isVideoStory) 95L else 60L)
            progress = (progress + 0.01f).coerceAtMost(1f)
        }
        if (progress >= 1f) {
            val counts = latestDecks.map { it.segments.size }
            applyDeckPosition(StoryDeckNavigator.nextSegmentOrAccount(counts, safeAccountIndex, safeSegmentIndex))
        }
    }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(750L)
            showHeartBurst = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .offset { IntOffset(0, dragDismissOffsetY.roundToInt().coerceAtLeast(0)) }
            .pointerInput(safeAccountIndex, safeSegmentIndex, currentDeck.isOwner, decks.size) {
                var accumX = 0f
                var accumY = 0f
                detectDragGestures(
                    onDragStart = {
                        accumX = 0f
                        accumY = 0f
                        isHoldingPause = true
                    },
                    onDragEnd = {
                        isHoldingPause = false
                        val counts = decks.map { it.segments.size }
                        if (abs(accumX) > abs(accumY)) {
                            when {
                                accumX < -90f -> applyDeckPosition(
                                    StoryDeckNavigator.nextAccount(counts.size, safeAccountIndex)
                                )
                                accumX > 90f -> applyDeckPosition(
                                    StoryDeckNavigator.previousAccount(counts.size, safeAccountIndex)
                                )
                            }
                        } else {
                            when {
                                accumY > 110f -> onClose()
                                accumY < -90f && currentDeck.isOwner -> {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showViewersSheet = true
                                }
                                accumY < -90f && !currentDeck.isOwner -> {
                                    showQuickReactions = true
                                }
                            }
                        }
                        dragDismissOffsetY = 0f
                    },
                    onDragCancel = {
                        isHoldingPause = false
                        dragDismissOffsetY = 0f
                    }
                ) { change, dragAmount ->
                    change.consume()
                    accumX += dragAmount.x
                    accumY += dragAmount.y
                    if (accumY > 0f && abs(accumY) > abs(accumX)) {
                        dragDismissOffsetY = (accumY * 0.65f).coerceIn(0f, 340f)
                    }
                }
            }
            .pointerInput(safeAccountIndex, safeSegmentIndex, currentSegment.id, decks.size) {
                detectTapGestures(
                    onPress = {
                        isHoldingPause = true
                        tryAwaitRelease()
                        isHoldingPause = false
                    },
                    onDoubleTap = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val wasAlreadyLiked = currentSegment.id in likedSegments
                        likedSegments = likedSegments + currentSegment.id
                        showHeartBurst = true
                        if (!currentDeck.isOwner && !wasAlreadyLiked) {
                            currentDeck.persona?.let { p ->
                                onSendStoryReply(p, currentSegment.overlayText.ifBlank { p.sampleStoryText }, "❤️")
                            }
                        }
                    },
                    onTap = { offset ->
                        val nowMs = System.currentTimeMillis()
                        if (nowMs - lastNavTapMs < 150L) return@detectTapGestures
                        lastNavTapMs = nowMs
                        val counts = latestDecks.map { it.segments.size }
                        if (offset.x < size.width * 0.34f) {
                            applyDeckPosition(
                                StoryDeckNavigator.previousSegmentOrAccount(counts, safeAccountIndex, safeSegmentIndex)
                            )
                        } else {
                            applyDeckPosition(
                                StoryDeckNavigator.nextSegmentOrAccount(counts, safeAccountIndex, safeSegmentIndex)
                            )
                        }
                    }
                )
            }
            .testTag("story_viewer_root")
    ) {
        // Story Media Layer (Photo or ExoPlayer Video)
        if (isVideoStory) {
            ExoReelPlayer(
                videoUrl = currentSegment.videoUrl,
                thumbnailMediaKey = currentSegment.mediaKey,
                isActive = !isPaused,
                isUserPaused = isPaused,
                isMuted = isMuted,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            MediaArtwork(
                mediaKey = currentSegment.mediaKey,
                contentDescription = currentSegment.overlayText.ifBlank { "Story media" },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top & Bottom Editorial Scrims
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xAA000000),
                        0.28f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1f to Color(0xEE000000)
                    )
                )
        )

        // Top Area: Multi-Segment Progress Bars + Author Header + Actions
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter)
                .pointerInput(Unit) { detectTapGestures { /* isolate top controls from tap-to-advance */ } },
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                currentDeck.segments.forEachIndexed { idx, _ ->
                    val segProgress = when {
                        idx < safeSegmentIndex -> 1f
                        idx == safeSegmentIndex -> progress.let { if (it.isNaN()) 0f else it.coerceIn(0f, 1f) }
                        else -> 0f
                    }
                    LinearProgressIndicator(
                        progress = { segProgress },
                        color = Color.White,
                        trackColor = Color(0x55FFFFFF),
                        modifier = Modifier
                            .weight(1f)
                            .height(2.8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = currentDeck.persona != null) {
                            currentDeck.persona?.let { onOpenPersonaProfile(it) }
                        }
                ) {
                    CreatorAvatar(
                        initials = currentDeck.initials,
                        colorHex = currentDeck.avatarColorHex,
                        mediaKey = currentDeck.avatarMediaKey,
                        size = 36.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (currentDeck.isOwner) "Your story" else currentDeck.handle,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (currentDeck.verified) {
                                Spacer(Modifier.width(4.dp))
                                VerifiedBadgeIcon(size = 14.dp)
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = currentSegment.timeLabel,
                                color = Color(0xCCFFFFFF),
                                fontSize = 12.sp
                            )
                        }
                        if (currentSegment.musicTrack.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = BrandAmber,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = currentSegment.musicTrack,
                                    color = Color(0xFFE5E0F2),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isVideoStory) {
                        IconButton(onClick = { isMuted = !isMuted }) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = if (isMuted) "Unmute story" else "Mute story",
                                tint = Color.White
                            )
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.testTag("story_more_button")
                        ) {
                            Icon(Icons.Default.MoreHoriz, contentDescription = "Story options", tint = Color.White)
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            if (currentDeck.isOwner) {
                                DropdownMenuItem(
                                    text = { Text("Pin to Highlight") },
                                    leadingIcon = { Icon(Icons.Default.BookmarkAdd, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showHighlightDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Story", color = BrandCoral) },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = BrandCoral) },
                                    onClick = {
                                        showMoreMenu = false
                                        showDeleteConfirm = true
                                    }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Report Story") },
                                    leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        onReportStory(currentSegment.id, "Reported Story")
                                    }
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("story_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close story", tint = Color.White)
                    }
                }
            }
        }

        // Canvas Overlay Layer (draggable text overlays, location, badge sticker, interactive poll & live countdown)
        val decodedCanvasLayout = remember(currentSegment.canvasElementsJson) {
            StoryCanvasCodec.decode(currentSegment.canvasElementsJson)
        }
        StoryCanvasReadOnlyOverlayLayer(
            layout = decodedCanvasLayout,
            fallbackOverlayText = currentSegment.overlayText,
            sticker = currentSegment.sticker,
            location = currentSegment.location,
            pollQuestion = currentSegment.pollQuestion,
            pollOptions = currentSegment.pollOptions,
            pollVotes = currentSegment.pollVotes,
            pollVoterHandles = currentSegment.pollVoterHandles,
            currentViewerHandle = ownerProfile.username,
            countdownTitle = currentSegment.countdownTitle,
            countdownEpochMs = currentSegment.countdownEpochMs,
            countdownTimezone = currentSegment.countdownTimezone,
            interactivePoll = currentSegment.pollQuestion.isNotBlank() && currentSegment.pollOptions.size >= 2,
            onVotePoll = { optionIdx ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onVoteStoryPoll(currentSegment.id, optionIdx)
            },
            onCountdownExpired = {
                onCountdownExpired(currentSegment.id, currentSegment.countdownTitle)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Double-Tap Heart Burst Animation
        androidx.compose.animation.AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn(initialScale = 0.4f) + fadeIn(),
            exit = scaleOut(targetScale = 1.4f) + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = "Liked story",
                tint = BrandCoral,
                modifier = Modifier.size(98.dp)
            )
        }

        // Floating Emoji Particle Burst Layer (matching reference screenshots)
        floatingParticles.forEach { particle ->
            FloatingEmojiOverlay(particle = particle)
        }

        // Interactive Q&A Sticker Card (shows prompt + live AI fan answers)
        if (currentSegment.questionPrompt.isNotBlank()) {
            val bottomClearance = if (currentSegment.promotedCommunityId.isNotBlank()) 164.dp else 108.dp
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xD9121522),
                border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.65f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 22.dp, end = 22.dp, bottom = bottomClearance)
                    .fillMaxWidth()
                    .pointerInput(Unit) { detectTapGestures { /* isolate Q&A card from tap-to-advance */ } }
                    .testTag("story_viewer_qa_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Q&A • ${currentSegment.questionPrompt}",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val latestReplies = currentSegment.replies.takeLast(2)
                    if (latestReplies.isEmpty()) {
                        Text(
                            text = "Waiting for live fan answers...",
                            color = Color(0xBBFFFFFF),
                            fontSize = 11.sp
                        )
                    } else {
                        latestReplies.forEach { replyLine ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = replyLine,
                                    color = Color(0xFFF1F5F9),
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive Surgical-Glass Community Promo CTA Pill (never clipped, isolated from tap-to-advance)
        if (currentSegment.promotedCommunityId.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = 96.dp)
                    .pointerInput(currentSegment.promotedCommunityId) {
                        detectTapGestures(onTap = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenCommunity(currentSegment.promotedCommunityId)
                        })
                    }
            ) {
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenCommunity(currentSegment.promotedCommunityId)
                    },
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xCC121522),
                    border = BorderStroke(1.2.dp, com.example.ui.theme.VioletCyanGradient),
                    shadowElevation = 10.dp,
                    modifier = Modifier.testTag("story_join_community_cta")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = com.example.ui.theme.NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (currentSegment.promotedCommunityName.isNotBlank()) {
                                "JOIN COMMUNITY • ${currentSegment.promotedCommunityName} ›"
                            } else {
                                "JOIN COMMUNITY ›"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Bottom Controls: Owner-Only Viewers Bar vs. Other Account Reply + Quick Reactions
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .pointerInput(Unit) { detectTapGestures { /* isolate bottom bar from tap-to-advance */ } },
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (currentDeck.isOwner) {
                val parsedViewers = remember(currentSegment.viewers) {
                    currentSegment.viewers.map { QuotaAndLoyaltyEngine.parseStoryViewer(it) }
                }

                if (currentSegment.viewsCount == 0L) {
                    Surface(color = Color(0x9914141F), shape = RoundedCornerShape(50)) {
                        Text(
                            text = "0 views • Updates live as viewers watch",
                            color = BrandAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                // Own Story Bottom Bar (Overlapping mini viewer avatars + AnimatedExactCounterText + Highlight + Delete)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color(0x88141218),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                showViewersSheet = true
                            }
                            .testTag("story_viewers_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            // Overlapping mini viewer avatars
                            val previewAvatars = parsedViewers.take(3)
                            if (previewAvatars.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                                    previewAvatars.forEach { viewer ->
                                        CreatorAvatar(
                                            initials = viewer.displayName.take(2),
                                            colorHex = viewer.avatarColorHex,
                                            size = 24.dp,
                                            modifier = Modifier.border(1.5.dp, Color.Black, CircleShape)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                            } else {
                                Icon(
                                    Icons.Default.Visibility,
                                    contentDescription = "Views",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            AnimatedExactCounterText(
                                targetValue = currentSegment.viewsCount,
                                suffix = if (currentSegment.viewsCount == 1L) " view" else " views",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                showLiveDelta = true
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Default.KeyboardArrowUp,
                                contentDescription = "Swipe up for viewers",
                                tint = BrandAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = BrandAmber.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showHighlightDialog = true }
                                .testTag("story_highlight_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Highlight", color = BrandAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Surface(
                            color = Color(0x88141218),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { showDeleteConfirm = true }
                                .testTag("story_delete_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete story", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            } else {
                // Other Account's Story: Quick Reactions Grid (matching screenshots 3, 5, 6) + "Send message" pill + Heart
                androidx.compose.animation.AnimatedVisibility(visible = showQuickReactions) {
                    Surface(
                        color = Color(0xCC161220),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Quick Reactions",
                                color = Color(0xFFD9D0EB),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val row1 = listOf("😂", "😮", "😍")
                            val row2 = listOf("😢", "👏", "🔥")
                            listOf(row1, row2).forEach { emojiRow ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    emojiRow.forEach { emoji ->
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.1f),
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    launchEmojiBurst(emoji)
                                                    currentDeck.persona?.let { p ->
                                                        onSendStoryReply(p, currentSegment.overlayText.ifBlank { p.sampleStoryText }, emoji)
                                                    }
                                                    showQuickReactions = false
                                                }
                                                .testTag("story_quick_react_$emoji")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(emoji, fontSize = 26.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = { replyDraft = it.take(300) },
                        placeholder = {
                            Text("Send message to @${currentDeck.handle}...", color = Color(0xCCFFFFFF), fontSize = 13.sp)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(alpha = 0.7f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                            focusedContainerColor = Color.Black.copy(alpha = 0.45f),
                            unfocusedContainerColor = Color.Black.copy(alpha = 0.38f)
                        ),
                        trailingIcon = {
                            IconButton(onClick = { showQuickReactions = !showQuickReactions }) {
                                Icon(
                                    Icons.Default.EmojiEmotions,
                                    contentDescription = "Quick reactions",
                                    tint = if (showQuickReactions) BrandGold else Color.White
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_reply_input")
                    )

                    if (replyDraft.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = ChatSentCoral,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val toSend = replyDraft.trim()
                                    replyDraft = ""
                                    showQuickReactions = false
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    currentDeck.persona?.let { p ->
                                        onSendStoryReply(p, currentSegment.overlayText.ifBlank { p.sampleStoryText }, toSend)
                                    }
                                }
                                .testTag("story_reply_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send story reply", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    } else {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (isSegmentLiked) {
                                    likedSegments = likedSegments - currentSegment.id
                                } else {
                                    likedSegments = likedSegments + currentSegment.id
                                    launchEmojiBurst("❤️")
                                    currentDeck.persona?.let { p ->
                                        onSendStoryReply(p, currentSegment.overlayText.ifBlank { p.sampleStoryText }, "❤️")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("story_like_button")
                        ) {
                            Icon(
                                imageVector = if (isSegmentLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Like story",
                                tint = if (isSegmentLiked) BrandCoral else Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // OWNER-ONLY Story Viewers Bottom Sheet (inspired by reference images 1, 2, 4, 7, 8, 10)
    if (showViewersSheet && currentDeck.isOwner) {
        val parsedViewers = remember(currentSegment.viewers) {
            val rawList = currentSegment.viewers.map { QuotaAndLoyaltyEngine.parseStoryViewer(it) }
            if (rawList.isNotEmpty()) {
                rawList
            } else {
                // Show realistic starter preview if viewers haven't populated yet
                emptyList()
            }
        }
        val likesCount = remember(parsedViewers, currentSegment.reactionsCount) {
            parsedViewers.count { it.liked }.toLong().coerceAtLeast(currentSegment.reactionsCount)
        }

        ModalBottomSheet(
            onDismissRequest = { showViewersSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                // Horizontal Story Thumbnail Switcher at Top (matching screenshots 2, 4, 7, 10)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(currentDeck.segments, key = { _, seg -> seg.id }) { idx, seg ->
                        val selected = idx == safeSegmentIndex
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(width = if (selected) 70.dp else 56.dp, height = if (selected) 104.dp else 84.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) BrandAmber else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        segmentIndex = idx
                                        progress = 0f
                                    }
                            ) {
                                MediaArtwork(
                                    mediaKey = seg.mediaKey,
                                    contentDescription = "Story thumbnail",
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .background(Color.Black.copy(alpha = 0.62f))
                                        .padding(vertical = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = formatCompactCount(seg.viewsCount),
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (selected) {
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(BrandAmber)
                                )
                            }
                        }
                    }
                }

                // Summary Bar (Views count + Likes count + Delete Story Trash Icon)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Default.Visibility, contentDescription = "Total views", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                            AnimatedExactCounterText(
                                targetValue = currentSegment.viewsCount,
                                suffix = if (currentSegment.viewsCount == 1L) " view" else " views",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                showLiveDelta = true
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Filled.Favorite, contentDescription = "Total likes", tint = BrandCoral, modifier = Modifier.size(18.dp))
                            AnimatedExactCounterText(
                                targetValue = likesCount,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                showLiveDelta = true
                            )
                        }
                    }
                    IconButton(onClick = {
                        showViewersSheet = false
                        showDeleteConfirm = true
                    }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete story", tint = BrandCoral)
                    }
                }

                // Owner Poll Results Breakdown (Phase 9)
                if (currentSegment.pollQuestion.isNotBlank() && currentSegment.pollOptions.size >= 2) {
                    val alignedVotes = List(currentSegment.pollOptions.size) { i -> currentSegment.pollVotes.getOrElse(i) { 0L } }
                    val pcts = StoryPollEngine.computePercentages(alignedVotes)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Poll Results • ${currentSegment.pollQuestion}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            currentSegment.pollOptions.forEachIndexed { idx, opt ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(opt, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${alignedVotes[idx]} votes (${pcts[idx]}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BrandAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                val presentation = remember(
                    currentSegment.id,
                    currentSegment.viewers,
                    currentSegment.replies,
                    currentSegment.viewsCount,
                    ownerProfile.followerCount,
                    ownerProfile.storyTopViewersCount,
                    chatThreads
                ) {
                    StoryTopViewerEngine.buildPresentation(
                        story = CreatorStory(
                            id = currentSegment.id,
                            viewsCount = currentSegment.viewsCount,
                            reactionsCount = currentSegment.reactionsCount,
                            viewers = currentSegment.viewers,
                            replies = currentSegment.replies
                        ),
                        profile = ownerProfile,
                        chatThreads = chatThreads,
                        configuredTopLimit = ownerProfile.storyTopViewersCount
                    )
                }

                if (presentation.isTopViewersMode) {
                    // Phase 16: Accounts >= 1M followers -> Dedicated Top Viewers section (30-100, default 35)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Top Viewers (${presentation.displayedViewers.size} of ${presentation.configuredTopLimit})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.testTag("story_top_viewers_header")
                                )
                                Text(
                                    text = presentation.explanationBanner,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(35, 50, 75, 100).forEach { limitOption ->
                                val selected = presentation.configuredTopLimit == limitOption
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) BrandAmber else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onUpdateTopViewersLimit(limitOption) }
                                        .testTag("top_viewers_limit_$limitOption")
                                ) {
                                    Text(
                                        text = "Top $limitOption",
                                        color = if (selected) Color(0xFF1A1002) else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(330.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(
                            presentation.displayedViewers,
                            key = { idx, item -> "top_${idx}_${item.handle}" }
                        ) { idx, ranked ->
                            val matchingPersona = remember(ranked.handle) {
                                CelebrityCatalog.DIRECTORY.firstOrNull {
                                    it.handle.equals(ranked.handle, ignoreCase = true)
                                }
                            }
                            val entry = StoryViewerEntry(
                                handle = ranked.handle,
                                displayName = ranked.displayName,
                                avatarColorHex = ranked.avatarColorHex,
                                liked = ranked.reactionEmoji == "❤️",
                                reactionEmoji = ranked.reactionEmoji,
                                isOnline = ranked.relationshipLevel >= 30L
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        color = BrandGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = ranked.scoreBreakdown,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 10.sp
                                    )
                                }
                                StoryViewerRow(
                                    viewer = entry,
                                    hasDirectoryPersona = matchingPersona != null,
                                    onOpenProfile = {
                                        matchingPersona?.let {
                                            showViewersSheet = false
                                            onOpenPersonaProfile(it)
                                        }
                                    },
                                    onMessage = {
                                        val target = matchingPersona ?: CelebrityCatalog.DIRECTORY.first()
                                        showViewersSheet = false
                                        onOpenPersonaChat(target)
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Viewers (${parsedViewers.size} shown)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )

                    if (parsedViewers.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No viewers yet — views start at 0 and update live as people watch your story.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(parsedViewers, key = { "${it.handle}_${it.viewedAtEpochMs}" }) { viewer ->
                                val matchingPersona = remember(viewer.handle) {
                                    CelebrityCatalog.DIRECTORY.firstOrNull {
                                        it.handle.equals(viewer.handle, ignoreCase = true)
                                    }
                                }
                                StoryViewerRow(
                                    viewer = viewer,
                                    hasDirectoryPersona = matchingPersona != null,
                                    onOpenProfile = {
                                        matchingPersona?.let {
                                            showViewersSheet = false
                                            onOpenPersonaProfile(it)
                                        }
                                    },
                                    onMessage = {
                                        matchingPersona?.let { target ->
                                            showViewersSheet = false
                                            onOpenPersonaChat(target)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Highlight Pin Dialog
    if (showHighlightDialog && currentDeck.isOwner) {
        AlertDialog(
            onDismissRequest = { showHighlightDialog = false },
            title = { Text("Add to Story Highlight") },
            text = {
                OutlinedTextField(
                    value = highlightDraft,
                    onValueChange = { highlightDraft = it.take(30) },
                    label = { Text("Highlight Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onPinToHighlight(currentSegment.id, highlightDraft)
                    showHighlightDialog = false
                }) { Text("Save Highlight") }
            },
            dismissButton = {
                TextButton(onClick = { showHighlightDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Delete Own Story Confirmation Dialog
    if (showDeleteConfirm && currentDeck.isOwner) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this Story?") },
            text = { Text("This story and its viewer insights will be permanently removed.") },
            confirmButton = {
                Button(
                    onClick = {
                        val idToDelete = currentSegment.id
                        showDeleteConfirm = false
                        onDeleteOwnStory(idToDelete)
                        if (currentDeck.segments.size <= 1) {
                            onClose()
                        } else {
                            segmentIndex = (safeSegmentIndex - 1).coerceAtLeast(0)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCoral)
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StoryViewerRow(
    viewer: StoryViewerEntry,
    hasDirectoryPersona: Boolean,
    onOpenProfile: () -> Unit,
    onMessage: () -> Unit
) {
    val subtitle = when {
        viewer.reactionEmoji.isNotBlank() -> "reacted ${viewer.reactionEmoji} to your Story"
        viewer.liked -> "liked your Story"
        viewer.viewedAtEpochMs > 0L -> {
            val mins = ((System.currentTimeMillis() - viewer.viewedAtEpochMs) / 60_000L).coerceAtLeast(0L)
            if (mins < 1L) "viewed just now" else "viewed ${mins}m ago"
        }
        else -> "@${viewer.handle}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = hasDirectoryPersona, onClick = onOpenProfile)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            CreatorAvatar(
                initials = viewer.displayName.take(2),
                colorHex = viewer.avatarColorHex,
                size = 44.dp
            )
            // Mini Heart / Reaction Emoji / Online Presence Badge at bottom-right (matching reference screenshots)
            when {
                viewer.reactionEmoji.isNotBlank() -> {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(viewer.reactionEmoji, fontSize = 11.sp)
                        }
                    }
                }
                viewer.liked -> {
                    Surface(
                        shape = CircleShape,
                        color = BrandCoral,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .size(19.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.Favorite,
                                contentDescription = "Liked",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
                viewer.isOnline -> {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(BrandEmerald)
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            val isDemoViewer = remember(viewer.handle) {
                DemoCommunityAccounts.ACCOUNTS.any { it.handle.equals(viewer.handle, ignoreCase = true) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = viewer.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isDemoViewer) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Demo",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (hasDirectoryPersona) {
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onMessage,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text("Message", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FloatingEmojiOverlay(particle: FloatingEmojiParticle) {
    val progress = remember(particle.id) { Animatable(0f) }
    LaunchedEffect(particle.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1_350, easing = FastOutSlowInEasing)
        )
    }

    val yOffsetDp = (-40f - progress.value * 440f).dp
    val scale = 0.7f + (progress.value * 0.65f)
    val alpha = (1f - (progress.value * progress.value)).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        Text(
            text = particle.emoji,
            fontSize = 36.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = (particle.xFraction * 300f).dp)
                .offset(y = yOffsetDp)
                .scale(scale)
                .alpha(alpha)
        )
    }
}
