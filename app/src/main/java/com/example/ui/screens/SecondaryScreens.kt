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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Slider
import com.example.engine.MediaLibraryCatalog
import java.io.File
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.sp
import com.example.core.CURATED_MEDIA_PRESETS
import com.example.core.copyPickedImageToAppStorage
import com.example.core.formatCompactCount
import com.example.core.formatRelativeTime
import com.example.engine.CelebrityCatalog
import com.example.engine.FollowerSimulationEngine
import com.example.model.AiCharacter
import com.example.model.AppNotification
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.model.SimulatedFollower
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.ExoReelPlayer
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.MediaArtwork
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.profileThemeGradient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --- 1. CONNECTIONS & FOLLOWING BROWSER ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowersAndFollowingScreen(
    initialTab: Int,
    profile: PlayerProfile,
    persistedFollowers: List<SimulatedFollower>,
    followedAiCharacters: List<AiCharacter> = emptyList(),
    onOpenAiCharacterProfile: (AiCharacter) -> Unit = {},
    onToggleFollowAiCharacter: (AiCharacter) -> Unit = {},
    onBack: () -> Unit,
    onOpenPersonaProfile: (DirectoryPersona) -> Unit,
    onToggleFollowPersona: (DirectoryPersona) -> Unit
) {
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = initialTab.coerceIn(0, 1),
        pageCount = { 2 }
    )
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var visibleLimit by remember { mutableIntStateOf(40) }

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

    val filteredFollowers = remember(displayedFollowers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) displayedFollowers else displayedFollowers.filter {
            it.username.lowercase().contains(q) ||
                it.displayName.lowercase().contains(q) ||
                it.personality.lowercase().contains(q)
        }
    }

    val followingPersonas = remember(profile.followingIds, searchQuery) {
        val base = profile.followingIds.mapNotNull { CelebrityCatalog.findById(it) }
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) base else base.filter {
            it.name.lowercase().contains(q) || it.handle.lowercase().contains(q) || it.niche.lowercase().contains(q)
        }
    }

    val filteredAi = remember(followedAiCharacters, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) followedAiCharacters else followedAiCharacters.filter {
            it.displayName.lowercase().contains(q) || it.username.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            ),
            title = {
                Text(
                    text = "Connections",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("followers_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            com.example.ui.components.GlassSegmentedControl(
                options = listOf(
                    "Connections (${formatCompactCount(profile.followerCount)})",
                    "Following (${formatCompactCount(profile.followingCount + followedAiCharacters.size.toLong())})"
                ),
                selectedIndex = pagerState.currentPage,
                onSelect = { page ->
                    scope.launch { pagerState.animateScrollToPage(page) }
                },
                testTagPrefix = "connections_tab"
            )

            com.example.ui.theme.GlassSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = if (pagerState.currentPage == 0) "Search Connections..." else "Search Following...",
                testTag = "connections_search_bar"
            )
        }

        Spacer(Modifier.height(6.dp))

        androidx.compose.foundation.pager.HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            if (page == 0) {
                if (profile.followerCount == 0L) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No Connections yet. Publish your first Moment or Motion to grow your circle!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "connections_subtitle") {
                            Text(
                                text = "People who connect with you",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        itemsIndexed(filteredFollowers, key = { index, f -> "${f.id.ifBlank { f.username }}_$index" }) { _, f ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CreatorAvatar(
                                    initials = f.avatarInitials,
                                    colorHex = f.avatarColorHex,
                                    size = 46.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = f.displayName.ifBlank { f.username },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${f.username} • ${f.personality}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    color = if (f.source == "SANDBOX") BrandAmber.copy(alpha = 0.16f) else BrandEmerald.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = f.activityStatus.replace("_", " "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (f.source == "SANDBOX") BrandAmber else BrandEmerald,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        if (profile.followerCount > displayedFollowers.size.toLong() && searchQuery.isBlank()) {
                            item(key = "load_more_followers") {
                                com.example.ui.theme.GlassButton(
                                    text = "Load More (${displayedFollowers.size} / ${formatCompactCount(profile.followerCount)})",
                                    onClick = { visibleLimit += 40 },
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                if (followingPersonas.isEmpty() && filteredAi.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "You're not following any Personas yet. Explore Discover to connect with creators!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "following_subtitle") {
                            Text(
                                text = "Creators you follow",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        if (filteredAi.isNotEmpty()) {
                            items(filteredAi, key = { "ai_${it.characterId}" }) { character ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenAiCharacterProfile(character) }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CreatorAvatar(
                                        initials = character.initials,
                                        colorHex = character.avatarColorHex,
                                        mediaKey = character.avatarMediaKey,
                                        size = 46.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(character.displayName, fontWeight = FontWeight.Bold)
                                            AiIdentityPill(label = "AI")
                                        }
                                        Text(
                                            text = "@${character.username}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onToggleFollowAiCharacter(character) },
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text("Disconnect", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        items(followingPersonas, key = { it.id }) { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenPersonaProfile(p) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CreatorAvatar(
                                    initials = p.initials,
                                    colorHex = p.avatarColorHex,
                                    accentHex = p.accentColorHex,
                                    mediaKey = com.example.engine.AvatarCatalog.avatarKeyForPersona(p.id, p.name, p.niche),
                                    size = 46.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("@${p.handle} • ${p.niche}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(
                                    onClick = { onToggleFollowPersona(p) },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("Disconnect", fontSize = 12.sp)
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
    onOpenStory: () -> Unit,
    onStartVoiceCall: () -> Unit = {},
    onStartVideoCall: () -> Unit = {},
    onBlockAccount: (String, String) -> Unit = { _, _ -> },
    onReportAccount: (String, String) -> Unit = { _, _ -> },
    onOpenReelsForPersona: (DirectoryPersona) -> Unit = {}
) {
    val isFollowing = persona.id in playerProfile.followingIds
    val isBlocked = persona.id in playerProfile.blockedAccountIds
    val collabUnlocked = playerProfile.followerCount >= persona.collabMinFollowers
    var selectedMediaTab by remember { mutableIntStateOf(0) } // 0=Posts, 1=Reels, 2=Stories
    val relatedShowcaseAssets = remember(persona.id) {
        val base = listOf(persona.samplePostMediaKey) +
            MediaLibraryCatalog.ASSETS.filter { it.key != persona.samplePostMediaKey }.take(5).map { it.key }
        base.distinct()
    }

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
            },
            actions = {
                IconButton(
                    onClick = { onReportAccount(persona.id, "Inappropriate profile") },
                    modifier = Modifier.testTag("persona_report_button")
                ) {
                    Icon(Icons.Default.Flag, contentDescription = "Report account")
                }
                IconButton(
                    onClick = { onBlockAccount(persona.id, persona.handle) },
                    modifier = Modifier.testTag("persona_block_button")
                ) {
                    Icon(
                        Icons.Default.Block,
                        contentDescription = if (isBlocked) "Unblock account" else "Block account",
                        tint = if (isBlocked) BrandCoral else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "persona_cover_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                ) {
                    MediaArtwork(
                        mediaKey = persona.samplePostMediaKey,
                        contentDescription = "${persona.name} cover banner",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color(0x44000000),
                                    1f to MaterialTheme.colorScheme.background
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp)
                    ) {
                        CreatorAvatar(
                            initials = persona.initials,
                            colorHex = persona.avatarColorHex,
                            accentHex = persona.accentColorHex,
                            size = 86.dp,
                            showStoryRing = true,
                            modifier = Modifier
                                .clickable(onClick = onOpenStory)
                                .testTag("persona_avatar_story_btn")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("142", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Posts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(formatCompactCount(persona.simulatedFollowers), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Followers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(formatCompactCount(persona.simulatedFollowing), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Following", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item(key = "disclosure") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    FictionalSimulationBadge(
                        text = "Fictional AI-Simulated Creator • Not affiliated with or operated by a real person"
                    )
                }
            }

            item(key = "persona_bio") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(persona.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${persona.role.label} • ${persona.category.ifBlank { persona.niche }} • ${persona.country.ifBlank { "Global" }}",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandCoral
                    )
                    Text(persona.bio, style = MaterialTheme.typography.bodyMedium)
                }
            }

            item(key = "persona_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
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
                    Surface(
                        onClick = onStartVoiceCall,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(46.dp).testTag("persona_voice_call_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Call, contentDescription = "Voice Call ${persona.name}", modifier = Modifier.size(20.dp))
                        }
                    }
                    Surface(
                        onClick = onStartVideoCall,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(46.dp).testTag("persona_video_call_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Videocam, contentDescription = "Video Call ${persona.name}", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            item(key = "collab_card") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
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

            item(key = "persona_content_tabs") {
                TabRow(selectedTabIndex = selectedMediaTab) {
                    Tab(selected = selectedMediaTab == 0, onClick = { selectedMediaTab = 0 }, text = { Text("Posts") })
                    Tab(selected = selectedMediaTab == 1, onClick = { selectedMediaTab = 1 }, text = { Text("Reels") })
                    Tab(selected = selectedMediaTab == 2, onClick = { selectedMediaTab = 2 }, text = { Text("Stories") })
                }
            }

            when (selectedMediaTab) {
                0 -> {
                    item(key = "persona_sample_post") {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Featured Post", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                relatedShowcaseAssets.drop(1).take(3).forEach { key ->
                                    MediaArtwork(
                                        mediaKey = key,
                                        contentDescription = "Creator gallery post",
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item(key = "persona_reels_tab") {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Reels by @${persona.handle}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                relatedShowcaseAssets.take(2).forEachIndexed { idx, key ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.65f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onOpenReelsForPersona(persona) }
                                    ) {
                                        MediaArtwork(mediaKey = key, contentDescription = "Creator Reel", modifier = Modifier.fillMaxSize())
                                        Surface(
                                            color = Color(0x99000000),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = "▶ ${formatCompactCount(persona.samplePostLikes * (3 - idx))}",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    item(key = "persona_stories_tab") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable(onClick = onOpenStory)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CreatorAvatar(
                                    initials = persona.initials,
                                    colorHex = persona.avatarColorHex,
                                    accentHex = persona.accentColorHex,
                                    size = 54.dp,
                                    showStoryRing = true
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Active 24h Story", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = persona.sampleStoryText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(onClick = onOpenStory) {
                                    Text("Watch")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- 3. NOTIFICATIONS ACTIVITY SCREEN ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkRead: () -> Unit,
    onOpenNotificationSettings: () -> Unit = {},
    onOpenNotificationTarget: (AppNotification) -> Unit = {},
    pendingCollabPosts: List<CreatorPost> = emptyList(),
    pendingCollabStories: List<CreatorStory> = emptyList(),
    onRespondCollabPost: (String, Boolean) -> Unit = { _, _ -> },
    onRespondCollabStory: (String, Boolean) -> Unit = { _, _ -> }
) {
    LaunchedEffect(notifications.size) {
        onMarkRead()
    }

    val pendingPostIds = remember(pendingCollabPosts) { pendingCollabPosts.map { it.id }.toSet() }
    val pendingStoryIds = remember(pendingCollabStories) { pendingCollabStories.map { it.id }.toSet() }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Activity & Notifications", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = onOpenNotificationSettings,
                    modifier = Modifier.testTag("notifications_open_settings")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Notification Settings")
                }
            }
        )

        if (notifications.isEmpty() && pendingCollabPosts.isEmpty() && pendingCollabStories.isEmpty()) {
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
                if (pendingCollabPosts.isNotEmpty() || pendingCollabStories.isNotEmpty()) {
                    item(key = "pending_collab_header") {
                        Text(
                            text = "Pending Collab Requests (${pendingCollabPosts.size + pendingCollabStories.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandAmber
                        )
                    }
                    items(pendingCollabPosts, key = { "pending_collab_post_${it.id}" }) { collabPost ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pending_collab_card_${collabPost.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MediaArtwork(
                                        mediaKey = collabPost.mediaKey,
                                        contentDescription = collabPost.caption,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "@${collabPost.authorHandle.ifBlank { "creator" }} invited you to collaborate",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${collabPost.mediaType} • ${collabPost.caption}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { onRespondCollabPost(collabPost.id, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("notif_accept_collab_${collabPost.id}")
                                    ) {
                                        Text("Accept Collab", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { onRespondCollabPost(collabPost.id, false) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("notif_decline_collab_${collabPost.id}")
                                    ) {
                                        Text("Decline", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    items(pendingCollabStories, key = { "pending_collab_story_${it.id}" }) { collabStory ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pending_collab_story_${collabStory.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Story Collab Request • 24h Story",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = collabStory.overlayText.ifBlank { "Invited you to co-share this 24h Story." },
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { onRespondCollabStory(collabStory.id, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Accept Story", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { onRespondCollabStory(collabStory.id, false) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Decline", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                itemsIndexed(notifications, key = { idx, n -> "${n.id.ifBlank { "notif" }}_$idx" }) { _, n ->
                    val isPendingPostNotif = n.type == "COLLAB" && n.relatedPostId in pendingPostIds
                    val isPendingStoryNotif = n.type == "COLLAB" && n.relatedPostId in pendingStoryIds
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (!n.readFlag) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenNotificationTarget(n) }
                            .testTag("notif_item_${n.id.ifBlank { "row" }}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CreatorAvatar(initials = n.actorHandle.take(2), size = 40.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = n.title.ifBlank { "@${n.actorHandle}" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (n.priority.uppercase() == "IMPORTANT" || n.priority.uppercase() == "URGENT") {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (n.priority.uppercase() == "URGENT") BrandCoral.copy(alpha = 0.22f) else BrandAmber.copy(alpha = 0.22f)
                                            ) {
                                                Text(
                                                    text = n.priority.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (n.priority.uppercase() == "URGENT") BrandCoral else BrandAmber,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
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
                            if (isPendingPostNotif || isPendingStoryNotif) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (isPendingPostNotif) onRespondCollabPost(n.relatedPostId, true)
                                            else onRespondCollabStory(n.relatedPostId, true)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Accept", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (isPendingPostNotif) onRespondCollabPost(n.relatedPostId, false)
                                            else onRespondCollabStory(n.relatedPostId, false)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Decline", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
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
        verifiedBadge: Boolean,
        coverBannerPreset: String,
        coverOffsetY: Double
    ) -> Unit,
    onOpenFrameStudio: () -> Unit = {}
) {
    var selectedTab by remember(startInPreview) { mutableIntStateOf(if (startInPreview) 1 else 0) }
    var username by remember(profile.username) { mutableStateOf(profile.username) }
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var website by remember(profile.website) { mutableStateOf(profile.website) }
    var category by remember(profile.category) { mutableStateOf(profile.category) }
    var avatarPreset by remember(profile.avatarPreset) { mutableStateOf(profile.avatarPreset) }
    var coverBannerPreset by remember(profile.coverBannerPreset) { mutableStateOf(profile.coverBannerPreset) }
    var coverOffsetY by remember(profile.coverOffsetY) { mutableFloatStateOf(profile.coverOffsetY.toFloat().coerceIn(0f, 1f)) }
    var profileTheme by remember(profile.profileTheme) { mutableStateOf(profile.profileTheme) }
    var profileLayout by remember(profile.profileLayout) { mutableStateOf(profile.profileLayout) }
    var verifiedBadge by remember(profile.verifiedBadge) { mutableStateOf(profile.verifiedBadge) }
    var pendingCoverPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                avatarPreset = copyPickedImageToAppStorage(context, uri) ?: uri.toString().take(300)
            }
        }
    }
    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                coverBannerPreset = copyPickedImageToAppStorage(context, uri) ?: uri.toString().take(300)
                coverOffsetY = 0.5f
            }
        }
    }
    val coverCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCoverPhotoUri
        if (success && uri != null) {
            scope.launch {
                coverBannerPreset = copyPickedImageToAppStorage(context, uri) ?: uri.toString().take(300)
                coverOffsetY = 0.5f
            }
        }
    }
    val launchCoverCamera: () -> Unit = {
        val dir = File(context.filesDir, "camera").apply { mkdirs() }
        val file = File(dir, "cover_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCoverPhotoUri = uri
        coverCameraLauncher.launch(uri)
    }
    val coverCameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCoverCamera()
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
                        val effectiveFrameId = remember(
                            profile.equippedProfileFrameId,
                            profile.subscriptionTier,
                            profile.isPremium,
                            profile.premiumSubscriptionStatus,
                            profile.premiumExpiresAtEpochMs
                        ) {
                            com.example.ui.frames.ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(profile)
                        }
                        com.example.ui.frames.AnimatedProfileAvatar(
                            initials = displayName.take(2),
                            mediaKey = avatarPreset,
                            size = 86.dp,
                            frameId = effectiveFrameId,
                            customTintHex = profile.profileFrameColor,
                            animationSpeed = profile.profileFrameAnimationSpeed,
                            animationIntensity = profile.profileFrameAnimationIntensity,
                            renderMode = com.example.ui.frames.FrameRenderMode.FULL
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Choose Photo")
                            }
                            OutlinedButton(
                                onClick = onOpenFrameStudio,
                                modifier = Modifier.testTag("edit_profile_open_frame_studio")
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Profile Frames")
                            }
                        }
                        com.example.ui.components.InteractiveAvatarPickerBox(
                            selectedAvatarKey = avatarPreset,
                            onSelectAvatar = { avatarPreset = it },
                            onPickCustomPhoto = {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            gridHeight = 250.dp
                        )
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
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Change Cover Photo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        // Live Cover Photo Preview with vertical reposition framing
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(124.dp)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            if (coverBannerPreset.isNotBlank()) {
                                MediaArtwork(
                                    mediaKey = coverBannerPreset,
                                    contentDescription = "Cover photo preview",
                                    alignment = androidx.compose.ui.BiasAlignment(0f, ((coverOffsetY * 2f) - 1f).coerceIn(-1f, 1f)),
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(profileThemeGradient(profileTheme))
                                )
                            }
                            Surface(
                                color = Color(0x88000000),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = if (coverBannerPreset.isBlank()) "Default Gradient" else "Vertical Crop ${(coverOffsetY * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f).testTag("edit_cover_gallery_btn")
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gallery")
                            }
                            OutlinedButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                    if (granted) launchCoverCamera() else coverCameraPermLauncher.launch(Manifest.permission.CAMERA)
                                },
                                modifier = Modifier.weight(1f).testTag("edit_cover_camera_btn")
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Camera")
                            }
                        }

                        if (coverBannerPreset.isNotBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Reposition Cover Vertically (${(coverOffsetY * 100).toInt()}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                androidx.compose.material3.Slider(
                                    value = coverOffsetY,
                                    onValueChange = { coverOffsetY = it },
                                    valueRange = 0f..1f,
                                    modifier = Modifier.testTag("edit_cover_offset_slider")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        coverBannerPreset = ""
                                        coverOffsetY = 0.5f
                                    },
                                    modifier = Modifier.testTag("edit_cover_remove_btn")
                                ) {
                                    Text("Remove Cover")
                                }
                                OutlinedButton(
                                    onClick = {
                                        coverBannerPreset = "sunset_rooftop"
                                        coverOffsetY = 0.5f
                                    },
                                    modifier = Modifier.testTag("edit_cover_restore_default_btn")
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Restore Default")
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    coverBannerPreset = "sunset_rooftop"
                                    coverOffsetY = 0.5f
                                },
                                modifier = Modifier.testTag("edit_cover_restore_default_btn")
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore Default Editorial Cover")
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MediaLibraryCatalog.ASSETS.take(12), key = { "cover_${it.key}" }) { preset ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 76.dp, height = 46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (coverBannerPreset == preset.key) 2.5.dp else 1.dp,
                                            color = if (coverBannerPreset == preset.key) BrandAmber else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            coverBannerPreset = preset.key
                                            coverOffsetY = 0.5f
                                        }
                                ) {
                                    MediaArtwork(preset.key, preset.title, Modifier.fillMaxSize())
                                }
                            }
                        }
                        Text("Profile Theme Gradient", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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

                item(key = "verified_badge_status") {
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
                                Text(
                                    text = if (profile.verifiedBadge) "Blue Tick Verified" else "Blue Tick Verification",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (profile.verifiedBadge) {
                                        "Approved by FameGram review. Visible on your public profile."
                                    } else {
                                        "Verification is granted by application review only. Apply in Settings → Verification Center."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = if (profile.verifiedBadge) Color(0xFF3897F0) else MaterialTheme.colorScheme.onSurfaceVariant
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
                                verifiedBadge,
                                coverBannerPreset,
                                coverOffsetY.toDouble()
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
                                    .height(104.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (coverBannerPreset.isNotBlank()) {
                                    MediaArtwork(
                                        mediaKey = coverBannerPreset,
                                        contentDescription = "Public preview cover",
                                        alignment = androidx.compose.ui.BiasAlignment(0f, ((coverOffsetY * 2f) - 1f).coerceIn(-1f, 1f)),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(profileThemeGradient(profileTheme))
                                    )
                                }
                                Text(
                                    text = "PUBLIC PROFILE PREVIEW",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .background(Color(0x66000000), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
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
