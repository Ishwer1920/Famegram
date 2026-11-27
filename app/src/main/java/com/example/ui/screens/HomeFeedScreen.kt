package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCount
import com.example.core.formatRelativeTime
import com.example.engine.CelebrityCatalog
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.CoinBalancePill
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.MediaArtwork
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandMagenta
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    profile: PlayerProfile,
    posts: List<CreatorPost>,
    stories: List<CreatorStory>,
    unreadNotifications: Int,
    unreadDms: Int,
    likedDirectoryPosts: Set<String>,
    savedDirectoryPosts: Set<String>,
    onOpenNotifications: () -> Unit,
    onOpenDms: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenCreateStory: () -> Unit,
    onOpenCreatePost: () -> Unit,
    onOpenOwnStory: (CreatorStory) -> Unit,
    onOpenPersonaProfile: (DirectoryPersona) -> Unit,
    onOpenPersonaStory: (DirectoryPersona) -> Unit,
    onLikeOwnPost: (CreatorPost) -> Unit,
    onSaveOwnPost: (CreatorPost) -> Unit,
    onShareOwnPost: (CreatorPost) -> Unit,
    onCommentOwnPost: (CreatorPost, String) -> Unit,
    onDeleteOwnPost: (CreatorPost) -> Unit,
    onToggleLikeDirectoryPost: (String) -> Unit,
    onToggleSaveDirectoryPost: (String) -> Unit,
    onToggleFollowPersona: (DirectoryPersona) -> Unit
) {
    var commentTargetPost by remember { mutableStateOf<CreatorPost?>(null) }
    var commentDraft by remember { mutableStateOf("") }

    val now = remember { System.currentTimeMillis() }
    val activeStories = remember(stories, now) {
        stories.filter { it.expiresAtEpochMs > now }
    }
    val featuredDirectory = remember {
        listOf("friend_riya", "inf_arjun", "celeb_virat", "celeb_cristiano", "celeb_alia", "celeb_mrbeast", "brand_nova")
            .mapNotNull { CelebrityCatalog.findById(it) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Instagram-style Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "FameGram",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CoinBalancePill(
                    coins = profile.coins,
                    unlimited = profile.sandboxUnlimited,
                    onClick = onOpenTasks
                )
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge(containerColor = BrandCoral) {
                                    Text(unreadNotifications.coerceAtMost(99).toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications"
                        )
                    }
                }
                IconButton(
                    onClick = onOpenDms,
                    modifier = Modifier.testTag("home_dm_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadDms > 0) {
                                Badge(containerColor = BrandCoral) {
                                    Text(unreadDms.coerceAtMost(99).toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Direct Messages"
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Story Tray
            item(key = "story_tray") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "your_story") {
                        val latestActive = activeStories.firstOrNull()
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clickable {
                                    if (latestActive != null) onOpenOwnStory(latestActive) else onOpenCreateStory()
                                }
                                .testTag("your_story_item")
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                CreatorAvatar(
                                    initials = profile.displayName.take(2),
                                    mediaKey = profile.avatarPreset,
                                    size = 62.dp,
                                    showStoryRing = latestActive != null
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(BrandMagenta)
                                        .clickable(onClick = onOpenCreateStory),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add story",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (latestActive != null) "Your story" else "Add story",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    items(featuredDirectory, key = { "story_${it.id}" }) { persona ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clickable { onOpenPersonaStory(persona) }
                                .testTag("story_${persona.id}")
                        ) {
                            CreatorAvatar(
                                initials = persona.initials,
                                colorHex = persona.avatarColorHex,
                                accentHex = persona.accentColorHex,
                                size = 62.dp,
                                showStoryRing = true
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = persona.handle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // Starter Creator Callout if player has 0 posts
            if (posts.isEmpty()) {
                item(key = "first_post_banner") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Start Your Influencer Journey",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "You're at ${formatCompactCount(profile.followerCount)} followers. Publish your first Photo, Reel, or 24h Story to trigger organic discovery and earn +50 Creator Coins!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onOpenCreatePost,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                                modifier = Modifier.testTag("home_create_first_post_button")
                            ) {
                                Text("Create First Post", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Player's Own Posts
            items(posts, key = { "own_${it.id}" }) { post ->
                OwnPostCard(
                    profile = profile,
                    post = post,
                    onLike = { onLikeOwnPost(post) },
                    onCommentClick = {
                        commentTargetPost = post
                        commentDraft = ""
                    },
                    onShare = { onShareOwnPost(post) },
                    onSave = { onSaveOwnPost(post) },
                    onDelete = { onDeleteOwnPost(post) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // Curated Simulated Celebrity & Community Feed Posts
            items(featuredDirectory, key = { "dir_${it.id}" }) { persona ->
                val isLiked = persona.id in likedDirectoryPosts
                val isSaved = persona.id in savedDirectoryPosts
                val isFollowing = persona.id in profile.followingIds
                DirectoryPostCard(
                    persona = persona,
                    isLiked = isLiked,
                    isSaved = isSaved,
                    isFollowing = isFollowing,
                    onOpenProfile = { onOpenPersonaProfile(persona) },
                    onToggleFollow = { onToggleFollowPersona(persona) },
                    onToggleLike = { onToggleLikeDirectoryPost(persona.id) },
                    onToggleSave = { onToggleSaveDirectoryPost(persona.id) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }

    // Comments Bottom Sheet for Player Posts
    val activePost = commentTargetPost?.let { target -> posts.firstOrNull { it.id == target.id } ?: target }
    if (activePost != null) {
        ModalBottomSheet(
            onDismissRequest = { commentTargetPost = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Comments (${formatCompactCount(activePost.commentsCount)})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                activePost.sampleComments.forEach { entry ->
                    val parts = entry.split("|", limit = 2)
                    val author = parts.getOrNull(0) ?: "fan"
                    val text = parts.getOrNull(1) ?: entry
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CreatorAvatar(initials = author.take(2), size = 32.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "@$author",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it },
                        placeholder = { Text("Add a reply as @${profile.username}...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input_field")
                    )
                    Button(
                        onClick = {
                            if (commentDraft.isNotBlank()) {
                                onCommentOwnPost(activePost, commentDraft)
                                commentDraft = ""
                            }
                        },
                        modifier = Modifier.testTag("comment_send_button")
                    ) {
                        Text("Post")
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnPostCard(
    profile: PlayerProfile,
    post: CreatorPost,
    onLike: () -> Unit,
    onCommentClick: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit
) {
    var showHeartOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartOverlay) {
        if (showHeartOverlay) {
            delay(650)
            showHeartOverlay = false
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CreatorAvatar(
                initials = profile.displayName.take(2),
                mediaKey = profile.avatarPreset,
                size = 38.dp,
                showStoryRing = true
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile.username,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (profile.verifiedBadge) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBadgeIcon(tier = profile.creatorBadgeTier, size = 15.dp)
                    }
                }
                val subtitle = buildList {
                    if (post.sponsoredBrand.isNotBlank()) add("Paid partnership with ${post.sponsoredBrand}")
                    if (post.location.isNotBlank()) add(post.location)
                    if (post.audioTrack.isNotBlank()) add("♪ ${post.audioTrack}")
                }.joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_post_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete post",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Media with double-tap to like
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (post.mediaType == "REEL") 0.85f else 1f)
                .pointerInput(post.id, post.likedByPlayer) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (!post.likedByPlayer) onLike()
                            showHeartOverlay = true
                        }
                    )
                }
        ) {
            MediaArtwork(
                mediaKey = post.mediaKey,
                contentDescription = post.caption,
                modifier = Modifier.fillMaxSize()
            )

            // Top badges for Reel / Viral Boost
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (post.viralBoost) {
                    Surface(
                        color = BrandCoral,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "VIRAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (post.mediaType == "REEL") {
                    Surface(
                        color = Color(0xAA000000),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircleFilled,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${formatCompactCount(post.viewsCount)} views",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Animated Double-Tap Heart
            androidx.compose.animation.AnimatedVisibility(
                visible = showHeartOverlay,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(92.dp)
                )
            }
        }

        // Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onLike,
                modifier = Modifier.testTag("like_post_${post.id}")
            ) {
                Icon(
                    imageVector = if (post.likedByPlayer) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Like post",
                    tint = if (post.likedByPlayer) BrandCoral else MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(
                onClick = onCommentClick,
                modifier = Modifier.testTag("comment_post_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.ChatBubbleOutline,
                    contentDescription = "Comments"
                )
            }
            IconButton(
                onClick = onShare,
                modifier = Modifier.testTag("share_post_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Share post"
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = onSave,
                modifier = Modifier.testTag("save_post_${post.id}")
            ) {
                Icon(
                    imageVector = if (post.savedByPlayer) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Save post",
                    tint = if (post.savedByPlayer) BrandAmber else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Likes, caption, hashtags, comments preview
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${formatCompactCount(post.likesCount)} likes • ${formatCompactCount(post.sharesCount)} shares • Quality ${post.qualityScore}/100",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(profile.username)
                        append(" ")
                    }
                    append(post.caption)
                    if (post.hashtags.isNotEmpty()) {
                        append(" ")
                        withStyle(SpanStyle(color = BrandCoral)) {
                            append(post.hashtags.joinToString(" "))
                        }
                    }
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (post.taggedUsers.isNotEmpty()) {
                Text(
                    text = "Tagged: ${post.taggedUsers.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (post.commentsCount > 0L) {
                Text(
                    text = "View all ${formatCompactCount(post.commentsCount)} comments",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onCommentClick)
                )
            }
            Text(
                text = formatRelativeTime(post.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun DirectoryPostCard(
    persona: DirectoryPersona,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    onOpenProfile: () -> Unit,
    onToggleFollow: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenProfile)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CreatorAvatar(
                initials = persona.initials,
                colorHex = persona.avatarColorHex,
                accentHex = persona.accentColorHex,
                size = 38.dp,
                showStoryRing = true
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = persona.handle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (persona.verifiedSimulated) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBadgeIcon(size = 15.dp)
                    }
                }
                Text(
                    text = "${persona.role.label} • ${persona.niche}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = onToggleFollow,
                modifier = Modifier.testTag("feed_follow_${persona.id}")
            ) {
                Text(
                    text = if (isFollowing) "Following" else "Follow",
                    color = if (isFollowing) MaterialTheme.colorScheme.onSurfaceVariant else BrandCoral,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.1f)
        ) {
            MediaArtwork(
                mediaKey = persona.samplePostMediaKey,
                contentDescription = persona.samplePostCaption,
                modifier = Modifier.fillMaxSize()
            )
            FictionalSimulationBadge(
                text = "Simulated Feed Post",
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleLike) {
                Icon(
                    imageVector = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Like simulated post",
                    tint = if (isLiked) BrandCoral else MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onOpenProfile) {
                Icon(
                    imageVector = Icons.Default.ChatBubbleOutline,
                    contentDescription = "View creator profile"
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onToggleSave) {
                Icon(
                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Save simulated post",
                    tint = if (isSaved) BrandAmber else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val likes = persona.samplePostLikes + if (isLiked) 1L else 0L
            Text(
                text = "${formatCompactCount(likes)} likes",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(persona.handle)
                        append(" ")
                    }
                    append(persona.samplePostCaption)
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
    }
}
