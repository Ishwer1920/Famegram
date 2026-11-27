package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CURATED_MEDIA_PRESETS
import com.example.core.copyPickedImageToAppStorage
import com.example.core.formatCompactCount
import com.example.core.formatRelativeTime
import com.example.engine.CelebrityCatalog
import com.example.engine.FollowerSimulationEngine
import com.example.model.AppNotification
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.model.SimulatedFollower
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.MediaArtwork
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.profileThemeGradient
import kotlinx.coroutines.delay

// --- 1. FOLLOWERS & FOLLOWING BROWSER ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowersAndFollowingScreen(
    initialTab: Int,
    profile: PlayerProfile,
    persistedFollowers: List<SimulatedFollower>,
    onBack: () -> Unit,
    onOpenPersonaProfile: (DirectoryPersona) -> Unit,
    onToggleFollowPersona: (DirectoryPersona) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var visibleLimit by remember { mutableIntStateOf(40) }

    // Combine persisted Firestore followers + deterministic paged simulated accounts so huge audiences (100K/10M) never look empty
    val displayedFollowers = remember(persistedFollowers, profile.followerCount, visibleLimit) {
        val total = profile.followerCount.coerceAtMost(visibleLimit.toLong()).toInt()
        if (persistedFollowers.size >= total) {
            persistedFollowers.take(total)
        } else {
            val extraNeeded = total - persistedFollowers.size
            val extras = (0 until extraNeeded).map { offset ->
                val idx = persistedFollowers.size.toLong() + offset.toLong()
                val src = if (idx < profile.purchasedFollowers) "SANDBOX" else "ORGANIC"
                FollowerSimulationEngine.generateDeterministicFollowerAt(profile.userId, idx, src)
            }
            persistedFollowers + extras
        }
    }

    val followingPersonas = remember(profile.followingIds) {
        profile.followingIds.mapNotNull { CelebrityCatalog.findById(it) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("@${profile.username}", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("followers_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Followers (${formatCompactCount(profile.followerCount)})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Following (${formatCompactCount(profile.followingCount)})") }
            )
        }

        if (selectedTab == 0) {
            if (profile.followerCount == 0L) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No followers yet. Publish your first post or reel to attract real simulated fans!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(displayedFollowers, key = { index, f -> "${f.id.ifBlank { f.username }}_$index" }) { _, f ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CreatorAvatar(
                                    initials = f.avatarInitials,
                                    colorHex = f.avatarColorHex,
                                    size = 46.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "@${f.username}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = if (f.source == "SANDBOX") BrandAmber.copy(alpha = 0.2f) else BrandEmerald.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = f.activityStatus.replace("_", " "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (f.source == "SANDBOX") BrandAmber else BrandEmerald,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${f.displayName} • ${f.personality}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandCoral
                                    )
                                    Text(
                                        text = f.bio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatCompactCount(f.followerCount)} followers • ${formatCompactCount(f.followingCount)} following • ${f.engagementRatePct}% engagement • ${f.interests.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (profile.followerCount > displayedFollowers.size.toLong()) {
                        item(key = "load_more_followers") {
                            OutlinedButton(
                                onClick = { visibleLimit += 40 },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Load More Simulated Followers (${displayedFollowers.size} / ${formatCompactCount(profile.followerCount)})")
                            }
                        }
                    }
                }
            }
        } else {
            if (followingPersonas.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "You're not following anyone yet. Visit Explore to follow celebrities, influencers, and friends!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(followingPersonas, key = { it.id }) { p ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPersonaProfile(p) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CreatorAvatar(initials = p.initials, colorHex = p.avatarColorHex, accentHex = p.accentColorHex, size = 46.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("@${p.handle} • ${p.niche}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { onToggleFollowPersona(p) }) {
                                    Text("Following")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- 2. CELEBRITY / INFLUENCER PROFILE SCREEN ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonaProfileScreen(
    persona: DirectoryPersona,
    playerProfile: PlayerProfile,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onSendDm: () -> Unit,
    onOpenStory: () -> Unit
) {
    val isFollowing = persona.id in playerProfile.followingIds
    val collabUnlocked = playerProfile.followerCount >= persona.collabMinFollowers

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("@${persona.handle}", fontWeight = FontWeight.Bold)
                    if (persona.verifiedSimulated) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBadgeIcon(size = 16.dp)
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("persona_profile_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "disclosure") {
                FictionalSimulationBadge(
                    text = "Fictional AI-Simulated Account • Not affiliated with or operated by the real person"
                )
            }

            item(key = "persona_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CreatorAvatar(
                        initials = persona.initials,
                        colorHex = persona.avatarColorHex,
                        accentHex = persona.accentColorHex,
                        size = 82.dp,
                        showStoryRing = true,
                        modifier = Modifier.clickable(onClick = onOpenStory)
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("142", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Posts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(formatCompactCount(persona.simulatedFollowers), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Followers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(formatCompactCount(persona.simulatedFollowing), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Following", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item(key = "persona_bio") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(persona.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${persona.role.label} • ${persona.niche}", style = MaterialTheme.typography.labelLarge, color = BrandCoral)
                    Text(persona.bio, style = MaterialTheme.typography.bodyMedium)
                }
            }

            item(key = "persona_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onToggleFollow,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else BrandMagenta
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("persona_follow_button")
                    ) {
                        Text(
                            text = if (isFollowing) "Following" else "Follow",
                            color = if (isFollowing) MaterialTheme.colorScheme.onSurface else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = onSendDm,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("persona_dm_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI DM", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item(key = "collab_card") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (collabUnlocked) "Collaboration Unlocked!" else "Collaboration Opportunity",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (collabUnlocked) BrandEmerald else BrandAmber
                        )
                        Text(
                            text = if (collabUnlocked) {
                                "You meet @${persona.handle}'s requirement! Pitch a co-created Reel via AI DM or tag @${persona.handle} in your next post."
                            } else {
                                "Reach ${formatCompactCount(persona.collabMinFollowers)} followers to unlock direct collaboration pitches with @${persona.handle}."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "persona_sample_post") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Featured Simulated Post", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    MediaArtwork(
                        mediaKey = persona.samplePostMediaKey,
                        contentDescription = persona.samplePostCaption,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.1f)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Text(
                        text = "${formatCompactCount(persona.samplePostLikes)} likes • ${persona.samplePostCaption}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

// --- 3. FULL-SCREEN STORY VIEWER ---

@Composable
fun StoryViewerScreen(
    handle: String,
    initials: String,
    avatarColorHex: String,
    mediaKey: String,
    overlayText: String,
    sticker: String,
    musicTrack: String,
    viewsCount: Long,
    reactionsCount: Long,
    replies: List<String>,
    ownStoryId: String?,
    highlightTitle: String,
    onClose: () -> Unit,
    onPinToHighlight: ((String, String) -> Unit)? = null
) {
    var progress by remember { mutableFloatStateOf(0f) }
    var highlightDraft by remember { mutableStateOf(highlightTitle.ifBlank { "Moments" }) }
    var showHighlightBox by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (progress < 1f) {
            delay(75L)
            progress = (progress + 0.01f).coerceAtMost(1f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        MediaArtwork(
            mediaKey = mediaKey,
            contentDescription = overlayText,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x99000000),
                        0.4f to Color.Transparent,
                        1f to Color(0xDD000000)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LinearProgressIndicator(
                progress = { progress },
                color = Color.White,
                trackColor = Color(0x55FFFFFF),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CreatorAvatar(initials = initials, colorHex = avatarColorHex, size = 36.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("@$handle", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (musicTrack.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(13.dp))
                                Text(musicTrack, color = Color(0xFFE0E0F0), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("story_close_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Close story", tint = Color.White)
                }
            }
        }

        // Center Text & Sticker
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (sticker.isNotBlank()) {
                Surface(color = BrandCoral, shape = RoundedCornerShape(50)) {
                    Text(
                        text = sticker,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
            if (overlayText.isNotBlank()) {
                Surface(color = Color(0xAA000000), shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = overlayText,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Bottom Metrics, Replies & Highlight Pin
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("${formatCompactCount(viewsCount)} views", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(18.dp))
                        Text("${formatCompactCount(reactionsCount)} reactions", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (ownStoryId != null && onPinToHighlight != null) {
                    Button(
                        onClick = { showHighlightBox = !showHighlightBox },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandAmber),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("story_highlight_toggle")
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Highlight", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (showHighlightBox && ownStoryId != null && onPinToHighlight != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = highlightDraft,
                        onValueChange = { highlightDraft = it.take(30) },
                        label = { Text("Highlight Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onPinToHighlight(ownStoryId, highlightDraft)
                            showHighlightBox = false
                        }
                    ) {
                        Text("Pin")
                    }
                }
            }

            if (replies.isNotEmpty()) {
                Surface(color = Color(0x8814141F), shape = RoundedCornerShape(14.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Story Replies", color = BrandAmber, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        replies.take(3).forEach { entry ->
                            val parts = entry.split("|", limit = 2)
                            Text(
                                text = "@${parts.getOrElse(0) { "fan" }}: ${parts.getOrElse(1) { entry }}",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- 4. NOTIFICATIONS ACTIVITY SCREEN ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkRead: () -> Unit
) {
    LaunchedEffect(notifications.size) {
        onMarkRead()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Activity & Notifications", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        if (notifications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No activity yet. Publish a post or chat with a celebrity to see live notifications!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(notifications, key = { idx, n -> "${n.id.ifBlank { "notif" }}_$idx" }) { _, n ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (!n.readFlag) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CreatorAvatar(initials = n.actorHandle.take(2), size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "@${n.actorHandle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = n.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = formatRelativeTime(n.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- 5. EDIT PROFILE & PUBLIC PREVIEW SCREEN ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileAndPreviewScreen(
    profile: PlayerProfile,
    postsCount: Int,
    startInPreview: Boolean,
    onBack: () -> Unit,
    onSave: (
        username: String,
        displayName: String,
        bio: String,
        website: String,
        category: String,
        avatarPreset: String,
        profileTheme: String,
        profileLayout: String,
        verifiedBadge: Boolean
    ) -> Unit
) {
    var selectedTab by remember(startInPreview) { mutableIntStateOf(if (startInPreview) 1 else 0) }
    var username by remember(profile.username) { mutableStateOf(profile.username) }
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var website by remember(profile.website) { mutableStateOf(profile.website) }
    var category by remember(profile.category) { mutableStateOf(profile.category) }
    var avatarPreset by remember(profile.avatarPreset) { mutableStateOf(profile.avatarPreset) }
    var profileTheme by remember(profile.profileTheme) { mutableStateOf(profile.profileTheme) }
    var profileLayout by remember(profile.profileLayout) { mutableStateOf(profile.profileLayout) }
    var verifiedBadge by remember(profile.verifiedBadge) { mutableStateOf(profile.verifiedBadge) }

    val context = LocalContext.current
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            avatarPreset = copyPickedImageToAppStorage(context, uri) ?: uri.toString().take(300)
        }
    }

    val categories = listOf("Digital Creator", "Fashion", "Technology", "Lifestyle", "Travel", "Fitness", "Gaming", "Food", "Entertainment")
    val themes = listOf("SUNSET", "MIDNIGHT", "ROSE", "EMERALD", "GOLD")
    val layouts = listOf("GRID", "EDITORIAL", "COMPACT")

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Profile Studio", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("edit_profile_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Customize") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Public Preview") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "avatar_picker") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CreatorAvatar(
                            initials = displayName.take(2),
                            mediaKey = avatarPreset,
                            size = 86.dp,
                            showStoryRing = true
                        )
                        OutlinedButton(
                            onClick = {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Choose Profile Photo")
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CURATED_MEDIA_PRESETS, key = { it.key }) { preset ->
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (avatarPreset == preset.key) 2.5.dp else 1.dp,
                                            color = if (avatarPreset == preset.key) BrandCoral else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                        .clickable { avatarPreset = preset.key }
                                ) {
                                    MediaArtwork(preset.key, preset.label, Modifier.fillMaxSize())
                                }
                            }
                        }
                    }
                }

                item(key = "text_inputs") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it.take(30) },
                            label = { Text("Username") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_username_input")
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(50) },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_display_name_input")
                        )
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it.take(200) },
                            label = { Text("Bio") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_bio_input")
                        )
                        OutlinedTextField(
                            value = website,
                            onValueChange = { website = it.take(120) },
                            label = { Text("Website Link") },
                            placeholder = { Text("https://yourbrand.co") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item(key = "category_chips") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Creator Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories) { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }
                }

                item(key = "theme_and_layout") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Profile Theme Banner", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(themes) { t ->
                                FilterChip(
                                    selected = profileTheme == t,
                                    onClick = { profileTheme = t },
                                    label = { Text(t) }
                                )
                            }
                        }
                        Text("Feed Grid Layout", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            layouts.forEach { layout ->
                                FilterChip(
                                    selected = profileLayout == layout,
                                    onClick = { profileLayout = layout },
                                    label = { Text(layout) }
                                )
                            }
                        }
                    }
                }

                item(key = "verified_badge_toggle") {
                    val eligible = profile.followerCount >= 10_000L || profile.sandboxUnlimited
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Verified-Style Creator Badge", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (eligible) "Unlocked! Toggle badge visibility on your public profile." else "Unlocks at 10,000 followers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = verifiedBadge && eligible,
                                enabled = eligible,
                                onCheckedChange = { verifiedBadge = it }
                            )
                        }
                    }
                }

                item(key = "save_profile_btn") {
                    Button(
                        onClick = {
                            onSave(
                                username,
                                displayName,
                                bio,
                                website,
                                category,
                                avatarPreset,
                                profileTheme,
                                profileLayout,
                                verifiedBadge
                            )
                            onBack()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_profile_button")
                    ) {
                        Text("Save Profile Changes", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Live Public Profile Preview
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "preview_card") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(80.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(profileThemeGradient(profileTheme)),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "PUBLIC PROFILE PREVIEW",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CreatorAvatar(
                                    initials = displayName.take(2),
                                    mediaKey = avatarPreset,
                                    size = 72.dp,
                                    showStoryRing = true
                                )
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        if (verifiedBadge) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            VerifiedBadgeIcon(tier = profile.creatorBadgeTier, size = 18.dp)
                                        }
                                    }
                                    Text("@$username • $category", style = MaterialTheme.typography.bodySmall, color = BrandCoral)
                                    Text(
                                        text = "$postsCount posts • ${formatCompactCount(profile.followerCount)} followers • ${formatCompactCount(profile.followingCount)} following",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (bio.isNotBlank()) {
                                Text(bio, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (website.isNotBlank()) {
                                Text(website, style = MaterialTheme.typography.bodySmall, color = BrandAmber)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Theme: $profileTheme • Layout: $profileLayout",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
