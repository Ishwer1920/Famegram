package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.ThumbDownOffAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.motion.LiveRollingNumberCounter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import android.content.Intent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.engine.AiCreatorPublishingEngine
import com.example.engine.AvatarCatalog
import com.example.engine.CelebrityCatalog
import com.example.engine.CuratedVideoReel
import com.example.engine.ReelsCatalog
import com.example.model.AiCharacter
import com.example.model.CreatorPost
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.ExoReelPlayer
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta
import kotlinx.coroutines.delay

private sealed interface ReelEntry {
    data class OwnReel(val post: CreatorPost) : ReelEntry
    data class CuratedReel(val reel: CuratedVideoReel, val persona: DirectoryPersona?) : ReelEntry
    data class AiReel(val post: AiCreatorPublishingEngine.AiPublishedFeedPost) : ReelEntry
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelsScreen(
    profile: PlayerProfile,
    posts: List<CreatorPost>,
    likedDirectoryPosts: Set<String>,
    savedDirectoryPosts: Set<String>,
    onCreateReel: () -> Unit,
    onLikeOwnReel: (CreatorPost) -> Unit,
    onSaveOwnReel: (CreatorPost) -> Unit,
    onShareOwnReel: (CreatorPost) -> Unit,
    onCommentOwnReel: (CreatorPost, String) -> Unit = { _, _ -> },
    onRecordReelWatchStats: (CreatorPost, Long, Long) -> Unit = { _, _, _ -> },
    onToggleLikeDirectory: (String) -> Unit,
    onToggleSaveDirectory: (String) -> Unit,
    onOpenPersonaProfile: (DirectoryPersona) -> Unit,
    onReportContent: (String, String) -> Unit = { _, _ -> },
    onSwitchToFeed: () -> Unit = {},
    initialReelIndex: Int = 0,
    initialReelId: String? = null,
    onReelIndexChanged: (Int) -> Unit = {},
    onOpenOwnProfile: () -> Unit = {},
    onPromoteOwnReel: (CreatorPost) -> Unit = {},
    onNotInterested: (String) -> Unit = {},
    activePromotedPostIds: Set<String> = emptySet(),
    aiCharacters: List<AiCharacter> = emptyList()
) {
    val context = LocalContext.current
    var isMuted by remember { mutableStateOf(false) }
    var activeCommentOwnReelId by remember { mutableStateOf<String?>(null) }
    var activeCommentCuratedReel by remember { mutableStateOf<CuratedVideoReel?>(null) }
    var activeCommentAiReel by remember { mutableStateOf<AiCreatorPublishingEngine.AiPublishedFeedPost?>(null) }
    var activeAudioInfo by remember { mutableStateOf<Pair<String, String>?>(null) }
    var commentDraft by remember { mutableStateOf("") }
    val localCuratedComments = remember { mutableStateMapOf<String, List<String>>() }

    val ownReels = remember(posts) { posts.filter { it.mediaType == "REEL" } }
    val aiReels = remember(aiCharacters, profile.blockedAccountIds, profile.notInterestedIds) {
        AiCreatorPublishingEngine.generateScheduledAiReels(
            personas = CelebrityCatalog.DIRECTORY,
            aiCharacters = aiCharacters,
            profile = profile,
            refreshSeed = 0,
            maxReels = 12
        )
    }
    val feedEntries = remember(ownReels, aiReels, profile.blockedAccountIds, profile.notInterestedIds) {
        buildList<ReelEntry> {
            ownReels.forEach { add(ReelEntry.OwnReel(it)) }
            val curatedList = ReelsCatalog.DISCOVERY_REELS
                .filter { it.personaId !in profile.blockedAccountIds && it.id !in profile.notInterestedIds }
                .map { ReelEntry.CuratedReel(it, CelebrityCatalog.findById(it.personaId)) }
            val aiMapped = aiReels.map { ReelEntry.AiReel(it) }
            // Interleave AI creator Reels with Curated Reels for lively variety
            val maxPair = maxOf(curatedList.size, aiMapped.size)
            for (i in 0 until maxPair) {
                if (i < curatedList.size) add(curatedList[i])
                if (i < aiMapped.size) add(aiMapped[i])
            }
        }
    }

    val matchedIdIndex = remember(initialReelId, feedEntries) {
        val target = initialReelId?.trim().orEmpty()
        if (target.isBlank()) -1
        else feedEntries.indexOfFirst { entry ->
            when (entry) {
                is ReelEntry.OwnReel -> entry.post.id == target
                is ReelEntry.CuratedReel -> entry.reel.id == target || entry.reel.personaId == target
                is ReelEntry.AiReel -> entry.post.id == target || entry.post.persona.id == target
            }
        }
    }
    val safeInitialPage = (if (matchedIdIndex >= 0) matchedIdIndex else initialReelIndex)
        .coerceIn(0, (feedEntries.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(
        initialPage = safeInitialPage,
        pageCount = { feedEntries.size.coerceAtLeast(1) }
    )
    LaunchedEffect(initialReelId, matchedIdIndex) {
        if (matchedIdIndex >= 0 && pagerState.currentPage != matchedIdIndex) {
            pagerState.scrollToPage(matchedIdIndex)
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        onReelIndexChanged(pagerState.currentPage)
    }

    var swipeToFeedAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { swipeToFeedAccum = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        swipeToFeedAccum += dragAmount
                        if (swipeToFeedAccum > 140f) {
                            swipeToFeedAccum = 0f
                            onSwitchToFeed()
                        }
                    }
                )
            }
    ) {
        if (feedEntries.isNotEmpty()) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val entry = feedEntries[page]
                val isPageActive = pagerState.currentPage == page
                var isUserPaused by remember(page) { mutableStateOf(false) }
                var playbackProgress by remember(page) { mutableFloatStateOf(0f) }

                when (entry) {
                    is ReelEntry.OwnReel -> {
                        val reel = entry.post
                        val videoUri = reel.videoUrl.ifBlank { ReelsCatalog.defaultVideoForPreset(reel.mediaKey) }
                        val ownerHandle = reel.authorHandle.ifBlank { profile.username }
                        val reelHandleLabel = if (com.example.engine.CollaboratorAccessEngine.shouldDisplayAsCollaborativePost(reel)) {
                            "@${ownerHandle.removePrefix("@")} × @${reel.collaboratorHandle.removePrefix("@")}"
                        } else {
                            ownerHandle
                        }
                        ReelPlayerPage(
                            videoUrl = videoUri,
                            thumbnailMediaKey = reel.mediaKey,
                            handle = reelHandleLabel,
                            initials = (reel.authorDisplayName.ifBlank { profile.displayName }).take(2),
                            avatarMediaKey = profile.avatarPreset,
                            verified = profile.verifiedBadge,
                            caption = reel.caption,
                            hashtags = reel.hashtags,
                            audioTrack = reel.audioTrack.ifBlank { "Original Creator Audio" },
                            likesCount = reel.likesCount,
                            commentsCount = reel.commentsCount,
                            sharesCount = reel.sharesCount,
                            viewsCount = reel.viewsCount,
                            avgWatchSeconds = reel.avgWatchSeconds,
                            completionRatePct = reel.completionRatePct.coerceAtLeast(58L),
                            isViral = reel.viralBoost,
                            isLiked = reel.likedByPlayer,
                            isSaved = reel.savedByPlayer,
                            isSimulated = false,
                            isOwnReel = true,
                            isPromoted = reel.id in activePromotedPostIds,
                            isActive = isPageActive,
                            isUserPaused = isUserPaused,
                            isMuted = isMuted,
                            progress = playbackProgress,
                            onProgressChanged = { p -> playbackProgress = p },
                            onWatchSample = { sec, pct -> onRecordReelWatchStats(reel, sec, pct) },
                            onTogglePlay = { isUserPaused = !isUserPaused },
                            onToggleMute = { isMuted = !isMuted },
                            onLike = { onLikeOwnReel(reel) },
                            onOpenComments = {
                                activeCommentOwnReelId = reel.id
                                commentDraft = ""
                            },
                            onShare = { onShareOwnReel(reel) },
                            onSave = { onSaveOwnReel(reel) },
                            onReport = { onReportContent(reel.id, "Reel Flagged") },
                            onCreatorClick = onOpenOwnProfile,
                            onPromoteClick = { onPromoteOwnReel(reel) },
                            onNotInterested = {},
                            onOpenAudioInfo = { activeAudioInfo = (reel.audioTrack.ifBlank { "Original Creator Audio" } to "@${profile.username}") }
                        )
                    }

                    is ReelEntry.CuratedReel -> {
                        val curated = entry.reel
                        val persona = entry.persona
                        val isLiked = curated.id in likedDirectoryPosts
                        val isSaved = curated.id in savedDirectoryPosts
                        val extraComments = localCuratedComments[curated.id].orEmpty().size
                        ReelPlayerPage(
                            videoUrl = curated.videoUrl,
                            thumbnailMediaKey = curated.thumbnailKey,
                            handle = curated.creatorHandle,
                            initials = persona?.initials ?: curated.creatorName.take(2),
                            avatarMediaKey = null,
                            avatarColorHex = persona?.avatarColorHex ?: "#E1306C",
                            verified = curated.verified,
                            caption = curated.caption,
                            hashtags = curated.hashtags,
                            audioTrack = curated.audioTitle,
                            likesCount = curated.baseLikes + if (isLiked) 1L else 0L,
                            commentsCount = curated.baseComments + extraComments,
                            sharesCount = curated.baseShares,
                            viewsCount = curated.baseViews,
                            avgWatchSeconds = curated.durationSeconds,
                            completionRatePct = curated.completionRatePct,
                            isViral = true,
                            isLiked = isLiked,
                            isSaved = isSaved,
                            isSimulated = true,
                            isOwnReel = false,
                            isPromoted = false,
                            isActive = isPageActive,
                            isUserPaused = isUserPaused,
                            isMuted = isMuted,
                            progress = playbackProgress,
                            onProgressChanged = { p -> playbackProgress = p },
                            onWatchSample = { _, _ -> },
                            onTogglePlay = { isUserPaused = !isUserPaused },
                            onToggleMute = { isMuted = !isMuted },
                            onLike = { onToggleLikeDirectory(curated.id) },
                            onOpenComments = {
                                activeCommentCuratedReel = curated
                                commentDraft = ""
                            },
                            onShare = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Watch @${curated.creatorHandle}'s Reel on FameGram: \"${curated.caption}\""
                                    )
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Reel"))
                                }
                            },
                            onSave = { onToggleSaveDirectory(curated.id) },
                            onReport = { onReportContent(curated.id, "Inappropriate Reel") },
                            onCreatorClick = { persona?.let(onOpenPersonaProfile) },
                            onPromoteClick = null,
                            onNotInterested = { onNotInterested(curated.id) },
                            onOpenAudioInfo = { activeAudioInfo = (curated.audioTitle to "@${curated.creatorHandle}") }
                        )
                    }

                    is ReelEntry.AiReel -> {
                        val aiPost = entry.post
                        val persona = aiPost.persona
                        val isLiked = aiPost.id in likedDirectoryPosts
                        val isSaved = aiPost.id in savedDirectoryPosts
                        val extraComments = localCuratedComments[aiPost.id].orEmpty().size
                        val avatarKey = remember(persona.id, persona.name, persona.niche) {
                            AvatarCatalog.avatarKeyForPersona(persona.id, persona.name, persona.niche)
                        }
                        ReelPlayerPage(
                            videoUrl = aiPost.videoUrl,
                            thumbnailMediaKey = aiPost.mediaKey,
                            handle = persona.handle,
                            initials = persona.initials,
                            avatarMediaKey = avatarKey,
                            avatarColorHex = persona.avatarColorHex,
                            verified = persona.verifiedSimulated,
                            caption = aiPost.caption,
                            hashtags = aiPost.hashtags,
                            audioTrack = "${persona.niche} Original Sound",
                            likesCount = aiPost.likesCount + if (isLiked) 1L else 0L,
                            commentsCount = aiPost.commentsCount + extraComments,
                            sharesCount = (aiPost.likesCount / 14L).coerceAtLeast(12L),
                            viewsCount = (aiPost.likesCount * 9L).coerceAtLeast(1_500L),
                            avgWatchSeconds = 14L,
                            completionRatePct = 66L,
                            isViral = aiPost.likesCount >= 10_000L,
                            isLiked = isLiked,
                            isSaved = isSaved,
                            isSimulated = true,
                            isOwnReel = false,
                            isPromoted = false,
                            isActive = isPageActive,
                            isUserPaused = isUserPaused,
                            isMuted = isMuted,
                            progress = playbackProgress,
                            onProgressChanged = { p -> playbackProgress = p },
                            onWatchSample = { _, _ -> },
                            onTogglePlay = { isUserPaused = !isUserPaused },
                            onToggleMute = { isMuted = !isMuted },
                            onLike = { onToggleLikeDirectory(aiPost.id) },
                            onOpenComments = {
                                activeCommentAiReel = aiPost
                                commentDraft = ""
                            },
                            onShare = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Watch @${persona.handle}'s Reel on FameGram: \"${aiPost.caption}\""
                                    )
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Reel"))
                                }
                            },
                            onSave = { onToggleSaveDirectory(aiPost.id) },
                            onReport = { onReportContent(aiPost.id, "Inappropriate AI Reel") },
                            onCreatorClick = { onOpenPersonaProfile(persona) },
                            onPromoteClick = null,
                            onNotInterested = { onNotInterested(aiPost.id) },
                            onOpenAudioInfo = { activeAudioInfo = ("${persona.niche} Original Sound" to "@${persona.handle}") }
                        )
                    }
                }
            }
        }

        // Top Switcher Bar inspired by reference mockup: Feed • Following • Reels + Mute/Create
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Feed",
                    color = Color.White.copy(alpha = 0.65f),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    modifier = Modifier.clickable(onClick = onSwitchToFeed)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Reels",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(BrandAmber)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reels_mute_toggle")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "Unmute video" else "Mute video",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                FloatingActionButton(
                    onClick = onCreateReel,
                    containerColor = BrandAmber,
                    contentColor = Color(0xFF1A1002),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reels_create_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create Reel")
                }
            }
        }
    }

    // Comments Sheet for Own Reel
    val activeOwnReel = activeCommentOwnReelId?.let { id -> posts.firstOrNull { it.id == id } }
    if (activeOwnReel != null) {
        ModalBottomSheet(
            onDismissRequest = { activeCommentOwnReelId = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Reel Comments (${formatCompactCount(activeOwnReel.commentsCount)})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                if (activeOwnReel.sampleComments.isEmpty()) {
                    Text(
                        text = "Comments are rolling in! Drop the first creator reply below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    activeOwnReel.sampleComments.take(8).forEach { entry ->
                        val parts = entry.split("|", limit = 2)
                        val author = parts.getOrNull(0) ?: "fan"
                        val body = parts.getOrNull(1) ?: entry
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CreatorAvatar(initials = author.take(2), size = 30.dp)
                            Column {
                                Text("@$author", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(body, fontSize = 13.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it.take(300) },
                        placeholder = { Text("Add a comment as @${profile.username}...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (commentDraft.isNotBlank()) {
                                onCommentOwnReel(activeOwnReel, commentDraft)
                                commentDraft = ""
                            }
                        }
                    ) {
                        Text("Post")
                    }
                }
            }
        }
    }

    // Comments Sheet for Discovery Reel
    val curatedTarget = activeCommentCuratedReel
    if (curatedTarget != null) {
        val currentList = localCuratedComments[curatedTarget.id] ?: listOf(
            "maya.vibes|This lighting transition is unreal!!",
            "rohan.vlogs|Saving this for my next shoot",
            "arjun.creates|Cleanest pacing on the feed today"
        )
        ModalBottomSheet(
            onDismissRequest = { activeCommentCuratedReel = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Comments (${formatCompactCount(curatedTarget.baseComments + localCuratedComments[curatedTarget.id].orEmpty().size)})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                currentList.take(8).forEach { entry ->
                    val parts = entry.split("|", limit = 2)
                    val author = parts.getOrNull(0) ?: "creator"
                    val body = parts.getOrNull(1) ?: entry
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CreatorAvatar(initials = author.take(2), size = 30.dp)
                        Column {
                            Text("@$author", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(body, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it.take(300) },
                        placeholder = { Text("Comment on @${curatedTarget.creatorHandle}'s reel...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (commentDraft.isNotBlank()) {
                                val next = listOf("${profile.username}|${commentDraft.trim()}") + currentList
                                localCuratedComments[curatedTarget.id] = next
                                commentDraft = ""
                            }
                        }
                    ) {
                        Text("Post")
                    }
                }
            }
        }
    }

    // Comments Sheet for AI Creator Reel
    val aiReelTarget = activeCommentAiReel
    if (aiReelTarget != null) {
        val currentList = localCuratedComments[aiReelTarget.id] ?: listOf(
            "kai.studio|The pacing on this cut is super clean!",
            "nova.frames|Drop the lighting setup for this clip"
        )
        ModalBottomSheet(
            onDismissRequest = { activeCommentAiReel = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Comments (${formatCompactCount(aiReelTarget.commentsCount + localCuratedComments[aiReelTarget.id].orEmpty().size)})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                currentList.take(8).forEach { entry ->
                    val parts = entry.split("|", limit = 2)
                    val author = parts.getOrNull(0) ?: "creator"
                    val body = parts.getOrNull(1) ?: entry
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CreatorAvatar(initials = author.take(2), size = 30.dp)
                        Column {
                            Text("@$author", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(body, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it.take(300) },
                        placeholder = { Text("Comment on @${aiReelTarget.persona.handle}'s reel...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (commentDraft.isNotBlank()) {
                                val next = listOf("${profile.username}|${commentDraft.trim()}") + currentList
                                localCuratedComments[aiReelTarget.id] = next
                                commentDraft = ""
                            }
                        }
                    ) {
                        Text("Post")
                    }
                }
            }
        }
    }

    // Audio Info Bottom Sheet (Phase 6)
    val audioInfo = activeAudioInfo
    if (audioInfo != null) {
        ModalBottomSheet(
            onDismissRequest = { activeAudioInfo = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(28.dp))
                    Column {
                        Text(audioInfo.first, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Original / Featured by ${audioInfo.second}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(
                    onClick = {
                        activeAudioInfo = null
                        onCreateReel()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Use This Audio in Your Reel")
                }
            }
        }
    }
}

@Composable
private fun ReelPlayerPage(
    videoUrl: String,
    thumbnailMediaKey: String,
    handle: String,
    initials: String,
    avatarMediaKey: String?,
    avatarColorHex: String = "#E1306C",
    verified: Boolean,
    caption: String,
    hashtags: List<String>,
    audioTrack: String,
    likesCount: Long,
    commentsCount: Long,
    sharesCount: Long,
    viewsCount: Long,
    avgWatchSeconds: Long,
    completionRatePct: Long,
    isViral: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isSimulated: Boolean,
    isOwnReel: Boolean = false,
    isPromoted: Boolean = false,
    isActive: Boolean,
    isUserPaused: Boolean,
    isMuted: Boolean,
    progress: Float,
    onProgressChanged: (Float) -> Unit,
    onWatchSample: (Long, Long) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleMute: () -> Unit,
    onLike: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onReport: () -> Unit,
    onCreatorClick: () -> Unit,
    onPromoteClick: (() -> Unit)? = null,
    onNotInterested: () -> Unit = {},
    onOpenAudioInfo: () -> Unit = {}
) {
    var showHeartBurst by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650)
            showHeartBurst = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isLiked) {
                detectTapGestures(
                    onTap = { onTogglePlay() },
                    onDoubleTap = {
                        if (!isLiked) onLike()
                        showHeartBurst = true
                    }
                )
            }
    ) {
        // Real Media3 ExoPlayer video stream
        ExoReelPlayer(
            videoUrl = videoUrl,
            thumbnailMediaKey = thumbnailMediaKey,
            isActive = isActive,
            isUserPaused = isUserPaused,
            isMuted = isMuted,
            modifier = Modifier.fillMaxSize(),
            onProgressChanged = { frac, _, _ -> onProgressChanged(frac) },
            onWatchTimeSample = onWatchSample
        )

        // Editorial dark scrims for crystal-clear legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x66000000),
                        0.38f to Color.Transparent,
                        0.68f to Color(0x22000000),
                        1f to Color(0xE6000000)
                    )
                )
        )

        // Double-Tap Heart Burst
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = BrandCoral.copy(alpha = 0.94f),
                modifier = Modifier.size(104.dp)
            )
        }

        // Right Action Rail (aligned with mockup)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            CreatorAvatar(
                initials = initials,
                colorHex = avatarColorHex,
                mediaKey = avatarMediaKey,
                size = 44.dp,
                showStoryRing = true,
                modifier = Modifier
                    .clickable(onClick = onCreatorClick)
                    .testTag("reel_creator_avatar_$handle")
            )
            com.example.ui.components.SparkReaction(
                active = isLiked,
                count = likesCount,
                onClick = onLike,
                sphereSize = 42.dp,
                verticalLayout = true,
                testTag = "motion_spark_${handle}"
            )
            com.example.ui.components.EchoReaction(
                count = commentsCount,
                onClick = onOpenComments,
                sphereSize = 42.dp,
                verticalLayout = true,
                testTag = "motion_echo_${handle}"
            )
            com.example.ui.components.AmplifyReaction(
                count = sharesCount,
                onClick = onShare,
                sphereSize = 42.dp,
                verticalLayout = true,
                testTag = "motion_amplify_${handle}"
            )
            com.example.ui.components.VaultReaction(
                saved = isSaved,
                onClick = onSave,
                sphereSize = 42.dp,
                useSphereBackdrop = true,
                showLabel = true,
                testTag = "motion_vault_${handle}"
            )
            // Owner-only Promote button (NEVER rendered on non-owner Reels!)
            if (isOwnReel && onPromoteClick != null) {
                ReelActionMetric(
                    icon = Icons.Default.Campaign,
                    tint = BrandAmber,
                    countText = if (isPromoted) "Active" else "Promote",
                    description = "Promote your reel",
                    onClick = onPromoteClick
                )
            }
            Box {
                IconButton(
                    onClick = { showMoreMenu = true },
                    modifier = Modifier.testTag("reel_more_menu_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More reel options",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                    if (isOwnReel && onPromoteClick != null) {
                        DropdownMenuItem(
                            text = { Text("Promote Reel (150–250 Coins)", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.Campaign, contentDescription = null, tint = BrandAmber) },
                            onClick = {
                                showMoreMenu = false
                                onPromoteClick()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Audio Info") },
                        leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null) },
                        onClick = {
                            showMoreMenu = false
                            onOpenAudioInfo()
                        }
                    )
                    if (!isOwnReel) {
                        DropdownMenuItem(
                            text = { Text("Not Interested") },
                            leadingIcon = { Icon(Icons.Default.ThumbDownOffAlt, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                onNotInterested()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Report Reel", color = BrandCoral) },
                        leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, tint = BrandCoral) },
                        onClick = {
                            showMoreMenu = false
                            onReport()
                        }
                    )
                }
            }
        }

        // Bottom Left Creator Details, Watch Time & Audio Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 86.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isViral) {
                    Surface(color = BrandCoral, shape = RoundedCornerShape(50)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Text("TRENDING", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (isSimulated) {
                    FictionalSimulationBadge(text = "HD Discovery Reel")
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onCreatorClick)
            ) {
                Text(
                    text = "@$handle",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                if (verified) {
                    Spacer(modifier = Modifier.width(5.dp))
                    VerifiedBadgeIcon(size = 16.dp)
                }
            }

            Text(
                text = caption,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (hashtags.isNotEmpty()) {
                Text(
                    text = hashtags.joinToString(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = Color(0xFFE0E0F0), modifier = Modifier.size(14.dp))
                    LiveRollingNumberCounter(
                        value = viewsCount,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE0E0F0),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFFE0E0F0), modifier = Modifier.size(14.dp))
                    Text("${avgWatchSeconds}s • ${completionRatePct}% completion", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE0E0F0))
                }
            }

            Surface(
                color = Color(0x77000000),
                shape = RoundedCornerShape(50),
                modifier = Modifier.clickable(onClick = onOpenAudioInfo)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(14.dp))
                    Text(
                        text = audioTrack,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Live ExoPlayer Playback Scrubber Bar
        LinearProgressIndicator(
            progress = { progress },
            color = BrandAmber,
            trackColor = Color(0x38FFFFFF),
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ReelActionMetric(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    countText: String,
    countValue: Long? = null,
    description: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.34f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = tint,
                modifier = Modifier
                    .padding(8.dp)
                    .size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        if (countValue != null) {
            LiveRollingNumberCounter(
                value = countValue,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        } else {
            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
