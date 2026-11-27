package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCount
import com.example.engine.CelebrityCatalog
import com.example.model.CreatorPost
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.MediaArtwork
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandMagenta
import kotlinx.coroutines.delay

private sealed interface ReelEntry {
    data class OwnReel(val post: CreatorPost) : ReelEntry
    data class DirectoryReel(val persona: DirectoryPersona) : ReelEntry
}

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
    onToggleLikeDirectory: (String) -> Unit,
    onToggleSaveDirectory: (String) -> Unit,
    onOpenPersonaProfile: (DirectoryPersona) -> Unit
) {
    val ownReels = remember(posts) { posts.filter { it.mediaType == "REEL" } }
    val feedEntries = remember(ownReels) {
        buildList<ReelEntry> {
            ownReels.forEach { add(ReelEntry.OwnReel(it)) }
            CelebrityCatalog.DIRECTORY
                .filter { it.id in setOf("celeb_mrbeast", "celeb_khaby", "inf_arjun", "celeb_carryminati", "celeb_ranveer", "celeb_cristiano") }
                .forEach { add(ReelEntry.DirectoryReel(it)) }
        }
    }

    val pagerState = rememberPagerState(pageCount = { feedEntries.size })

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val entry = feedEntries[page]
            var isPlaying by remember(page) { mutableStateOf(true) }
            var playbackProgress by remember(page) { mutableFloatStateOf(0f) }

            LaunchedEffect(page, isPlaying) {
                while (isPlaying) {
                    delay(80L)
                    playbackProgress = (playbackProgress + 0.01f).let { if (it >= 1f) 0f else it }
                }
            }

            when (entry) {
                is ReelEntry.OwnReel -> {
                    val reel = entry.post
                    ReelPlayerPage(
                        mediaKey = reel.mediaKey,
                        handle = profile.username,
                        initials = profile.displayName.take(2),
                        avatarMediaKey = profile.avatarPreset,
                        verified = profile.verifiedBadge,
                        caption = reel.caption,
                        audioTrack = reel.audioTrack.ifBlank { "Original Creator Audio" },
                        likesCount = reel.likesCount,
                        commentsCount = reel.commentsCount,
                        sharesCount = reel.sharesCount,
                        viewsCount = reel.viewsCount,
                        avgWatchSeconds = reel.avgWatchSeconds,
                        isViral = reel.viralBoost,
                        isLiked = reel.likedByPlayer,
                        isSaved = reel.savedByPlayer,
                        isSimulatedCelebrity = false,
                        isPlaying = isPlaying,
                        progress = playbackProgress,
                        onTogglePlay = { isPlaying = !isPlaying },
                        onLike = { onLikeOwnReel(reel) },
                        onShare = { onShareOwnReel(reel) },
                        onSave = { onSaveOwnReel(reel) },
                        onCreatorClick = {}
                    )
                }
                is ReelEntry.DirectoryReel -> {
                    val persona = entry.persona
                    val isLiked = persona.id in likedDirectoryPosts
                    val isSaved = persona.id in savedDirectoryPosts
                    ReelPlayerPage(
                        mediaKey = persona.samplePostMediaKey,
                        handle = persona.handle,
                        initials = persona.initials,
                        avatarMediaKey = null,
                        avatarColorHex = persona.avatarColorHex,
                        verified = persona.verifiedSimulated,
                        caption = persona.samplePostCaption,
                        audioTrack = "Trending Creator Mix • ${persona.niche}",
                        likesCount = persona.samplePostLikes + if (isLiked) 1L else 0L,
                        commentsCount = (persona.samplePostLikes / 35L).coerceAtLeast(12L),
                        sharesCount = (persona.samplePostLikes / 50L).coerceAtLeast(8L),
                        viewsCount = persona.samplePostLikes * 7L,
                        avgWatchSeconds = 24L,
                        isViral = true,
                        isLiked = isLiked,
                        isSaved = isSaved,
                        isSimulatedCelebrity = true,
                        isPlaying = isPlaying,
                        progress = playbackProgress,
                        onTogglePlay = { isPlaying = !isPlaying },
                        onLike = { onToggleLikeDirectory(persona.id) },
                        onShare = {},
                        onSave = { onToggleSaveDirectory(persona.id) },
                        onCreatorClick = { onOpenPersonaProfile(persona) }
                    )
                }
            }
        }

        // Top Header + Create Reel button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Reels",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            FloatingActionButton(
                onClick = onCreateReel,
                containerColor = BrandMagenta,
                contentColor = Color.White,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("reels_create_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Reel")
            }
        }
    }
}

@Composable
private fun ReelPlayerPage(
    mediaKey: String,
    handle: String,
    initials: String,
    avatarMediaKey: String?,
    avatarColorHex: String = "#E1306C",
    verified: Boolean,
    caption: String,
    audioTrack: String,
    likesCount: Long,
    commentsCount: Long,
    sharesCount: Long,
    viewsCount: Long,
    avgWatchSeconds: Long,
    isViral: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isSimulatedCelebrity: Boolean,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onLike: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onCreatorClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onTogglePlay)
    ) {
        MediaArtwork(
            mediaKey = mediaKey,
            contentDescription = caption,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x66000000),
                        0.45f to Color.Transparent,
                        1f to Color(0xDD000000)
                    )
                )
        )

        if (!isPlaying) {
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .background(Color(0x88000000))
                    .align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Paused",
                    tint = Color.White,
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        // Right Action Column
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ReelActionMetric(
                icon = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                tint = if (isLiked) BrandCoral else Color.White,
                countText = formatCompactCount(likesCount),
                description = "Like reel",
                onClick = onLike
            )
            ReelActionMetric(
                icon = Icons.Default.ChatBubbleOutline,
                tint = Color.White,
                countText = formatCompactCount(commentsCount),
                description = "Comments",
                onClick = onCreatorClick
            )
            ReelActionMetric(
                icon = Icons.AutoMirrored.Filled.Send,
                tint = Color.White,
                countText = formatCompactCount(sharesCount),
                description = "Share reel",
                onClick = onShare
            )
            ReelActionMetric(
                icon = if (isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                tint = if (isSaved) BrandAmber else Color.White,
                countText = "Save",
                description = "Save reel",
                onClick = onSave
            )
            IconButton(onClick = onTogglePlay) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Toggle playback",
                    tint = Color.White
                )
            }
        }

        // Bottom Left Creator Info, Watch Time & Audio Ticker
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 80.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Text("VIRAL", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (isSimulatedCelebrity) {
                    FictionalSimulationBadge(text = "Simulated Reel")
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onCreatorClick)
            ) {
                CreatorAvatar(
                    initials = initials,
                    colorHex = avatarColorHex,
                    mediaKey = avatarMediaKey,
                    size = 38.dp,
                    showStoryRing = true
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "@$handle",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                if (verified) {
                    Spacer(modifier = Modifier.width(4.dp))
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

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = Color(0xFFE0E0F0), modifier = Modifier.size(15.dp))
                    Text("${formatCompactCount(viewsCount)} views", style = MaterialTheme.typography.labelMedium, color = Color(0xFFE0E0F0))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFFE0E0F0), modifier = Modifier.size(15.dp))
                    Text("Avg ${avgWatchSeconds}s watch", style = MaterialTheme.typography.labelMedium, color = Color(0xFFE0E0F0))
                }
            }

            Surface(
                color = Color(0x66000000),
                shape = RoundedCornerShape(50)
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

        // Playback Progress Bar
        LinearProgressIndicator(
            progress = { progress },
            color = BrandCoral,
            trackColor = Color(0x44FFFFFF),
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
    description: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = countText,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
    }
}
