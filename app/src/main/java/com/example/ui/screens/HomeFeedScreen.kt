package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.ThumbDownOffAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.model.LiveStreamSession
import com.example.ui.components.LiveBadgePill
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandLiveRed
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.core.formatRelativeTime
import com.example.engine.CelebrityCatalog
import com.example.engine.ContentDiscoveryEngine
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.CoinBalancePill
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.MediaArtwork
import com.example.ui.components.VerifiedBadgeIcon
import androidx.compose.foundation.Image
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandApertureMagenta
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandObsidianInk
import com.example.ui.theme.BrandRoyalPurple
import com.example.ui.theme.BrandStarGold
import com.example.ui.theme.BrandSunsetCoral
import com.example.ui.theme.FameLogoGradient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class OfficialAnnouncementBannerItem(
    val id: String,
    val title: String,
    val message: String,
    val category: String = "ADMIN_ANNOUNCEMENT",
    val priority: String = "NORMAL", // NORMAL, IMPORTANT, URGENT
    val deepLinkDestination: String = "notifications",
    val timestampEpochMs: Long = 0L
)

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
    onToggleFollowPersona: (DirectoryPersona) -> Unit,
    onOpenExplore: () -> Unit = {},
    onOpenReels: () -> Unit = {},
    onOpenPremium: () -> Unit = {},
    onReportContent: (String, String) -> Unit = { _, _ -> },
    onBlockAccount: (String, String) -> Unit = { _, _ -> },
    liveSessions: List<LiveStreamSession> = emptyList(),
    onOpenGoLive: () -> Unit = {},
    showPremiumPromoBanner: Boolean = false,
    onDismissPremiumPromoBanner: () -> Unit = {},
    onEditOwnPost: (postId: String, caption: String, location: String, altText: String, audience: String, commentsHidden: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    activePromotedPostIds: Set<String> = emptySet(),
    onPromoteOwnPost: (CreatorPost) -> Unit = {},
    onNotInterested: (String) -> Unit = {},
    onOpenCoinWallet: () -> Unit = {},
    onOpenCommunities: () -> Unit = {},
    communities: List<com.example.model.Community> = emptyList(),
    onOpenCommunity: (String) -> Unit = {},
    onToggleJoinCommunity: (com.example.model.Community) -> Unit = {},
    activeCloutWar: com.example.engine.ViralGameplayEngine.CloutWarEvent? = null,
    onResolveCloutWar: (com.example.engine.ViralGameplayEngine.CloutWarChoice) -> Unit = {},
    onTriggerCloutWar: () -> Unit = {},
    globalAnnouncementText: String = "",
    officialAnnouncements: List<OfficialAnnouncementBannerItem> = emptyList(),
    onOpenAnnouncementDeepLink: (String) -> Unit = {},
    onOpenHashtag: (String) -> Unit = { onOpenExplore() },
    onEngageComment: (CreatorPost, String) -> Unit = { _, _ -> }
) {
    var feedSegment by remember { mutableIntStateOf(0) } // 0 = For You, 1 = Following, 2 = Communities
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
        feedSegment = pagerState.currentPage
    }
    var commentTargetPost by remember { mutableStateOf<CreatorPost?>(null) }
    var commentDraft by remember { mutableStateOf("") }
    var detailPost by remember { mutableStateOf<CreatorPost?>(null) }
    var editTargetPost by remember { mutableStateOf<CreatorPost?>(null) }
    var editCaptionDraft by remember { mutableStateOf("") }
    var editLocationDraft by remember { mutableStateOf("") }
    var isRefreshing by remember { mutableStateOf(false) }
    var refreshSeed by remember { mutableIntStateOf(0) }
    var seenPersonaIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var visibleDirectoryLimit by remember { mutableIntStateOf(8) }
    var dismissedAnnouncementKey by remember { mutableStateOf<String?>(null) }
    var showAnnouncementsSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val combinedAnnouncements = remember(globalAnnouncementText, officialAnnouncements) {
        buildList {
            if (globalAnnouncementText.isNotBlank()) {
                add(
                    OfficialAnnouncementBannerItem(
                        id = "global_notice",
                        title = "EVOKIN STUDIOS Broadcast",
                        message = globalAnnouncementText.trim(),
                        category = "OFFICIAL_BROADCAST",
                        priority = "IMPORTANT",
                        deepLinkDestination = "notifications",
                        timestampEpochMs = System.currentTimeMillis()
                    )
                )
            }
            addAll(officialAnnouncements)
        }.distinctBy { it.id }
    }
    val topAnnouncement = combinedAnnouncements.firstOrNull()
    val topAnnouncementKey = topAnnouncement?.let { "${it.id}:${it.message}" }

    val activeStories = remember(stories) {
        val now = System.currentTimeMillis()
        stories.filter { it.expiresAtEpochMs > now }
    }

    val unblockedDirectory = remember(profile.blockedAccountIds) {
        CelebrityCatalog.DIRECTORY.filter { it.id !in profile.blockedAccountIds }
    }

    val storyDirectory = remember(unblockedDirectory) {
        val priority = listOf("bestfriend_maya", "friend_riya", "rival_dev", "inf_arjun", "celeb_virat", "celeb_cristiano", "celeb_alia", "celeb_mrbeast", "brand_nova")
        priority.mapNotNull { id -> unblockedDirectory.firstOrNull { it.id == id } }
    }

    val feedDirectory = remember(
        unblockedDirectory,
        feedSegment,
        profile.followingIds,
        profile.interests,
        profile.notInterestedIds,
        visibleDirectoryLimit,
        refreshSeed
    ) {
        val ranked = ContentDiscoveryEngine.rankDirectoryFeed(
            personas = unblockedDirectory,
            profile = profile,
            seenIds = seenPersonaIds,
            refreshSeed = refreshSeed
        )
        val base = when (feedSegment) {
            1 -> ranked.filter { it.id in profile.followingIds }
            2 -> ranked.filter { it.category.contains("Creator", true) || it.category.contains("Gaming", true) || it.category.contains("Music", true) || it.category.contains("Travel", true) || it.category.contains("Brand", true) }
            else -> ranked
        }
        base.take(visibleDirectoryLimit)
    }

    val suggestedAccounts = remember(unblockedDirectory, profile.followingIds) {
        unblockedDirectory.filter { it.id !in profile.followingIds }.take(8)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Final UI Direction Top Header: For You • Following • Communities + action buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeedTopTab("For You", selected = feedSegment == 0) {
                    feedSegment = 0
                    scope.launch { pagerState.animateScrollToPage(0) }
                }
                FeedTopTab("Following", selected = feedSegment == 1) {
                    feedSegment = 1
                    scope.launch { pagerState.animateScrollToPage(1) }
                }
                FeedTopTab("Communities", selected = feedSegment == 2) {
                    feedSegment = 2
                    scope.launch { pagerState.animateScrollToPage(2) }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(36.dp)
                ) {
                    IconButton(onClick = onOpenExplore, modifier = Modifier.testTag("home_search_button")) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search & Explore",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(36.dp)
                ) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifications > 0) {
                                    Badge(containerColor = BrandCoral) {
                                        Text(unreadNotifications.coerceAtMost(99).toString(), fontSize = 9.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(36.dp)
                ) {
                    IconButton(
                        onClick = onOpenDms,
                        modifier = Modifier.testTag("home_dm_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadDms > 0) {
                                    Badge(containerColor = BrandCoral) {
                                        Text(unreadDms.coerceAtMost(99).toString(), fontSize = 9.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Direct Messages",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Secondary compact bar: FameGram Brand + Coins + Premium Crown
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(BrandObsidianInk)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_launcher_mark),
                        contentDescription = "FameGram Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Fame",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Gram",
                        style = MaterialTheme.typography.titleLarge.copy(brush = FameLogoGradient),
                        fontWeight = FontWeight.Black
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CoinBalancePill(
                    coins = profile.coins,
                    unlimited = profile.sandboxUnlimited,
                    onClick = onOpenCoinWallet
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (profile.isPremium) BrandGold.copy(alpha = 0.2f) else BrandRoyalPurple.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, if (profile.isPremium) BrandGold else BrandAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenPremium)
                        .testTag("home_premium_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "FameGram Premium",
                            tint = BrandGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (profile.isPremium) "VIP" else "PRO",
                            color = BrandGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Live Official EVOKIN STUDIOS / Admin Announcement Broadcast Banner (Phase 6)
        if (topAnnouncement != null && dismissedAnnouncementKey != topAnnouncementKey) {
            val priorityAccent = when (topAnnouncement.priority.uppercase()) {
                "URGENT" -> BrandLiveRed
                "IMPORTANT" -> BrandStarGold
                else -> BrandApertureMagenta
            }
            Surface(
                onClick = { showAnnouncementsSheet = true },
                shape = RoundedCornerShape(16.dp),
                color = priorityAccent.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, priorityAccent.copy(alpha = 0.48f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("home_official_announcement_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = priorityAccent.copy(alpha = 0.22f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = "Official Announcement",
                                tint = priorityAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = topAnnouncement.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = priorityAccent.copy(alpha = 0.24f)
                            ) {
                                Text(
                                    text = if (combinedAnnouncements.size > 1) "${combinedAnnouncements.size} UPDATES" else topAnnouncement.priority.uppercase(),
                                    color = priorityAccent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = topAnnouncement.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { dismissedAnnouncementKey = topAnnouncementKey },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss Announcement",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (showPremiumPromoBanner) {
            CompactPremiumPromoBanner(
                onExplorePremium = onOpenPremium,
                onDismiss = onDismissPremiumPromoBanner,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        // 3-Tab Swipeable Feed Pager (For You | Following | Communities)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            if (page == 2) {
                val activePid = profile.activeProfileId.ifBlank { "primary" }
                val createdCommunities = remember(communities, profile.userId, activePid) {
                    communities.filter {
                        it.ownerUserId == profile.userId &&
                            (it.ownerProfileId.isBlank() || it.ownerProfileId == activePid)
                    }
                }
                val createdIds = remember(createdCommunities) { createdCommunities.map { it.id }.toSet() }
                val joinedCommunities = remember(communities, profile.joinedCommunityIds, createdIds) {
                    communities.filter { it.id in profile.joinedCommunityIds && it.id !in createdIds }
                }
                val discoverCommunities = remember(communities, profile.joinedCommunityIds, createdIds) {
                    communities.filter { it.id !in createdIds && it.id !in profile.joinedCommunityIds }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "comm_tab_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Creator Communities",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Discover, join, and manage communities for @${profile.username}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = onOpenCommunities,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandSunsetCoral),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Hub", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (createdCommunities.isNotEmpty()) {
                        item(key = "comm_created_header") {
                            Text("Created by You (${createdCommunities.size})", fontWeight = FontWeight.Bold, color = BrandAmber)
                        }
                        items(createdCommunities, key = { "home_created_${it.id}" }) { comm ->
                            HomeCommunityCard(
                                community = comm,
                                isJoined = true,
                                isOwner = true,
                                onOpen = { onOpenCommunity(comm.id) },
                                onToggleJoin = { onToggleJoinCommunity(comm) }
                            )
                        }
                    }
                    if (joinedCommunities.isNotEmpty()) {
                        item(key = "comm_joined_header") {
                            Text("Joined (${joinedCommunities.size})", fontWeight = FontWeight.Bold, color = BrandEmerald)
                        }
                        items(joinedCommunities, key = { "home_joined_${it.id}" }) { comm ->
                            HomeCommunityCard(
                                community = comm,
                                isJoined = true,
                                isOwner = false,
                                onOpen = { onOpenCommunity(comm.id) },
                                onToggleJoin = { onToggleJoinCommunity(comm) }
                            )
                        }
                    }
                    item(key = "comm_discover_header") {
                        Text("Discover Communities (${discoverCommunities.size})", fontWeight = FontWeight.Bold)
                    }
                    items(discoverCommunities, key = { "home_disc_${it.id}" }) { comm ->
                        HomeCommunityCard(
                            community = comm,
                            isJoined = false,
                            isOwner = false,
                            onOpen = { onOpenCommunity(comm.id) },
                            onToggleJoin = { onToggleJoinCommunity(comm) }
                        )
                    }
                }
            } else {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        scope.launch {
                            isRefreshing = true
                            delay(550)
                            seenPersonaIds = (seenPersonaIds.toList() + feedDirectory.take(4).map { it.id }).takeLast(24).toSet()
                            refreshSeed += 1
                            visibleDirectoryLimit = (visibleDirectoryLimit + 4).coerceAtMost(unblockedDirectory.size)
                            isRefreshing = false
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 104.dp)
            ) {
                // Story Tray
                item(key = "story_tray") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "your_story") {
                            val latestActive = activeStories.firstOrNull()
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(70.dp)
                                    .clickable {
                                        if (latestActive != null) onOpenOwnStory(latestActive) else onOpenCreateStory()
                                    }
                                    .testTag("your_story_item")
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    CreatorAvatar(
                                        initials = profile.displayName.take(2),
                                        mediaKey = profile.avatarPreset,
                                        size = 60.dp,
                                        showStoryRing = latestActive != null
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(BrandAmber)
                                            .clickable(onClick = onOpenCreateStory),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Add story",
                                            tint = Color(0xFF1A1002),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = if (latestActive != null) "Your story" else "Add Story",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        items(storyDirectory, key = { "story_${it.id}" }) { persona ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(70.dp)
                                    .clickable { onOpenPersonaStory(persona) }
                                    .testTag("story_${persona.id}")
                            ) {
                                CreatorAvatar(
                                    initials = persona.initials,
                                    colorHex = persona.avatarColorHex,
                                    accentHex = persona.accentColorHex,
                                    size = 60.dp,
                                    showStoryRing = true
                                )
                                Spacer(modifier = Modifier.height(5.dp))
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
                }

                // Starter Creator Banner if player has 0 posts
                if (posts.isEmpty()) {
                    item(key = "first_post_banner") {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Start Your Influencer Journey",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "You're at ${formatCompactCount(profile.followerCount)} followers. Publish your first Photo, Reel, or 24h Story to trigger live organic discovery and earn Creator Coins!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onOpenCreatePost,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandAmber, contentColor = Color(0xFF1A1002)),
                                    modifier = Modifier.testTag("home_create_first_post_button")
                                ) {
                                    Text("Create First Post", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                // Active Live Streams Strip if any live stream is broadcasting
                val activeLives = liveSessions.filter { it.status == "LIVE" }
                if (activeLives.isNotEmpty()) {
                    item(key = "home_active_lives") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(activeLives, key = { "live_${it.id}" }) { session ->
                                Surface(
                                    onClick = onOpenGoLive,
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, BrandLiveRed.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        LiveBadgePill(text = "LIVE")
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (feedSegment == 2) {
                    item(key = "communities_hub_shortcut") {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .clickable(onClick = onOpenCommunities)
                                .testTag("home_open_communities_hub")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(28.dp))
                                    Column {
                                        Text("Explore All Creator Communities", fontWeight = FontWeight.Bold)
                                        Text(
                                            "Join clubs, vote in polls, RSVP to events, or launch your own community.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Button(
                                    onClick = onOpenCommunities,
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandAmber, contentColor = Color(0xFF1A1002))
                                ) { Text("Open", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }

                // v6.0 Trend Radar & Clout Wars Strip (For You Feed)
                if (page == 0) {
                    item(key = "v6_trend_radar_row") {
                        val trends = remember { com.example.engine.ViralGameplayEngine.getActiveTrends() }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Trend Radar",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = com.example.ui.theme.NeonCyan
                                )
                                TextButton(
                                    onClick = onTriggerCloutWar,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Clout Wars ⚡", color = com.example.ui.theme.ElectricViolet, fontWeight = FontWeight.Bold)
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(trends, key = { it.id }) { trend ->
                                    val badgeColor = when (trend.status) {
                                        com.example.engine.ViralGameplayEngine.TrendStatus.PEAK -> com.example.ui.theme.NeonCyan
                                        com.example.engine.ViralGameplayEngine.TrendStatus.RISING -> com.example.ui.theme.ElectricViolet
                                        com.example.engine.ViralGameplayEngine.TrendStatus.FADING -> Color(0xFF9CA3AF)
                                    }
                                    Surface(
                                        onClick = onOpenCreatePost,
                                        shape = RoundedCornerShape(14.dp),
                                        color = com.example.ui.theme.BentoCardSurface,
                                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "${trend.hashtag} • ${trend.status.label}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor
                                            )
                                            Text(
                                                text = "${trend.audioHook} (${trend.formatHint})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFA6A3BD)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (activeCloutWar != null) {
                        item(key = "v6_clout_war_card") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = com.example.ui.theme.BentoCardSurface,
                                border = BorderStroke(1.2.dp, com.example.ui.theme.VioletCyanGradient),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "CLOUT WARS EVENT",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = com.example.ui.theme.NeonCyan
                                    )
                                    Text(
                                        text = activeCloutWar.prompt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        com.example.engine.ViralGameplayEngine.CloutWarChoice.entries.forEach { choice ->
                                            OutlinedButton(
                                                onClick = { onResolveCloutWar(choice) },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = choice.label.substringBefore(" "),
                                                    fontSize = 11.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Player's Own Posts (Editorial Rounded Cards)
                items(posts, key = { "own_${it.id}" }) { post ->
                    EditorialOwnPostCard(
                        profile = profile,
                        post = post,
                        isPromoted = post.id in activePromotedPostIds,
                        onLike = { onLikeOwnPost(post) },
                        onCommentClick = {
                            commentTargetPost = post
                            commentDraft = ""
                        },
                        onShare = { onShareOwnPost(post) },
                        onSave = { onSaveOwnPost(post) },
                        onEdit = {
                            editTargetPost = post
                            editCaptionDraft = post.caption
                            editLocationDraft = post.location
                        },
                        onPromote = { onPromoteOwnPost(post) },
                        onDelete = { onDeleteOwnPost(post) },
                        onOpenDetail = { detailPost = post },
                        onOpenPromotedCommunity = onOpenCommunity,
                        onOpenHashtag = onOpenHashtag
                    )
                }

                // Suggested Accounts Carousel
                if (suggestedAccounts.isNotEmpty() && feedSegment == 0) {
                    item(key = "suggested_accounts_row") {
                        Column(modifier = Modifier.padding(vertical = 10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Suggested Creators",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = onOpenExplore) {
                                    Text("See All", color = BrandAmber, fontWeight = FontWeight.Bold)
                                }
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(suggestedAccounts, key = { "sug_${it.id}" }) { persona ->
                                    Card(
                                        shape = RoundedCornerShape(20.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .width(152.dp)
                                            .clickable { onOpenPersonaProfile(persona) }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            CreatorAvatar(
                                                initials = persona.initials,
                                                colorHex = persona.avatarColorHex,
                                                accentHex = persona.accentColorHex,
                                                size = 54.dp,
                                                showStoryRing = true
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = persona.name,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (persona.verifiedSimulated) {
                                                    Spacer(Modifier.width(3.dp))
                                                    VerifiedBadgeIcon(size = 13.dp)
                                                }
                                            }
                                            Text(
                                                text = "${formatCompactCount(persona.simulatedFollowers)} fans",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Button(
                                                onClick = { onToggleFollowPersona(persona) },
                                                shape = RoundedCornerShape(14.dp),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(34.dp)
                                            ) {
                                                Text("Follow", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Empty Following state
                if (feedSegment == 1 && feedDirectory.isEmpty()) {
                    item(key = "empty_following") {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("You're not following any creators yet", fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Follow celebrities, influencers, and rivals in Explore to build your personalized Following feed.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(onClick = onOpenExplore) { Text("Explore Creators") }
                            }
                        }
                    }
                }

                // Curated Community & Celebrity Feed Posts
                items(feedDirectory, key = { "dir_${it.id}" }) { persona ->
                    val isLiked = persona.id in likedDirectoryPosts
                    val isSaved = persona.id in savedDirectoryPosts || persona.id in profile.savedDirectoryPostIds
                    val isFollowing = persona.id in profile.followingIds
                    EditorialDirectoryPostCard(
                        persona = persona,
                        isLiked = isLiked,
                        isSaved = isSaved,
                        isFollowing = isFollowing,
                        onOpenProfile = { onOpenPersonaProfile(persona) },
                        onToggleFollow = { onToggleFollowPersona(persona) },
                        onToggleLike = { onToggleLikeDirectoryPost(persona.id) },
                        onToggleSave = { onToggleSaveDirectoryPost(persona.id) },
                        onNotInterested = { onNotInterested(persona.id) },
                        onReport = { onReportContent("post_${persona.id}", "Reported Post") },
                        onBlock = { onBlockAccount(persona.id, persona.handle) }
                    )
                }

                // Infinite Scroll / Load More Discovery Footer
                if (page == 0 && visibleDirectoryLimit < unblockedDirectory.size) {
                    item(key = "load_more_feed") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedButton(
                                onClick = { visibleDirectoryLimit = (visibleDirectoryLimit + 6).coerceAtMost(unblockedDirectory.size) },
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text("Load More Discovery Posts")
                            }
                        }
                    }
                }
            }
        }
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
                var pinnedComment by remember(activePost.id) { mutableStateOf<String?>(null) }
                var likedComments by remember(activePost.id) { mutableStateOf<Set<String>>(emptySet()) }
                val orderedComments = remember(activePost.sampleComments, pinnedComment) {
                    val pin = pinnedComment
                    if (pin != null && pin in activePost.sampleComments) {
                        listOf(pin) + activePost.sampleComments.filterNot { it == pin }
                    } else activePost.sampleComments
                }
                orderedComments.forEach { entry ->
                    val parts = entry.split("|", limit = 2)
                    val author = parts.getOrNull(0) ?: "fan"
                    val text = parts.getOrNull(1) ?: entry
                    val isPinned = pinnedComment == entry
                    val isLiked = entry in likedComments
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        CreatorAvatar(initials = author.take(2), size = 32.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "@$author",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isPinned) {
                                    Text(
                                        text = "PINNED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = com.example.ui.theme.ElectricBlue,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (isLiked) "Liked ♥" else "Like",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLiked) BrandCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable {
                                        likedComments = if (isLiked) likedComments - entry else likedComments + entry
                                        if (!isLiked) onEngageComment(activePost, "LIKE")
                                    }
                                )
                                Text(
                                    text = if (isPinned) "Unpin" else "Pin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = com.example.ui.theme.ElectricBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable {
                                        pinnedComment = if (isPinned) null else entry
                                        if (!isPinned) onEngageComment(activePost, "PIN")
                                    }
                                )
                                Text(
                                    text = "Reply",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable {
                                        commentDraft = "@$author "
                                    }
                                )
                            }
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

    // Individual Post Details Modal
    val selectedDetail = detailPost?.let { target -> posts.firstOrNull { it.id == target.id } ?: target }
    if (selectedDetail != null) {
        ModalBottomSheet(
            onDismissRequest = { detailPost = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Post Insights & Details", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(selectedDetail.caption, style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PostStatPill("Views", formatCompactCount(selectedDetail.viewsCount))
                    PostStatPill("Likes", formatCompactCount(selectedDetail.likesCount))
                    PostStatPill("Comments", formatCompactCount(selectedDetail.commentsCount))
                    PostStatPill("Saves", formatCompactCount(selectedDetail.savesCount))
                }
                Text(
                    text = "Quality Score: ${selectedDetail.qualityScore}/100 • Published ${formatRelativeTime(selectedDetail.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // Edit Own Post Modal
    val editPost = editTargetPost
    if (editPost != null) {
        AlertDialog(
            onDismissRequest = { editTargetPost = null },
            title = { Text("Edit Post", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editCaptionDraft,
                        onValueChange = { editCaptionDraft = it.take(500) },
                        label = { Text("Caption") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editLocationDraft,
                        onValueChange = { editLocationDraft = it.take(80) },
                        label = { Text("Location") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEditOwnPost(
                        editPost.id,
                        editCaptionDraft,
                        editLocationDraft,
                        editPost.altText,
                        editPost.audience,
                        editPost.commentsHidden
                    )
                    editTargetPost = null
                }) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editTargetPost = null }) { Text("Cancel") }
            }
        )
    }

    if (showAnnouncementsSheet && combinedAnnouncements.isNotEmpty()) {
        OfficialAnnouncementsFeedSheet(
            announcements = combinedAnnouncements,
            onDismiss = { showAnnouncementsSheet = false },
            onOpenDeepLink = onOpenAnnouncementDeepLink
        )
    }
}

@Composable
private fun FeedTopTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = if (selected) 16.sp else 14.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(3.dp))
        if (selected) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(BrandAmber)
            )
        } else {
            Spacer(Modifier.height(5.dp))
        }
    }
}

@Composable
private fun PostStatPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EditorialOwnPostCard(
    profile: PlayerProfile,
    post: CreatorPost,
    isPromoted: Boolean = false,
    onLike: () -> Unit,
    onCommentClick: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onEdit: () -> Unit,
    onPromote: () -> Unit,
    onDelete: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenPromotedCommunity: (String) -> Unit = {},
    onOpenHashtag: (String) -> Unit = {}
) {
    var showHeartOverlay by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    val carouselImages = remember(post.mediaKey, post.mediaKeys) {
        if (post.mediaKeys.size > 1) post.mediaKeys else listOf(post.mediaKey)
    }
    val pagerState = rememberPagerState(pageCount = { carouselImages.size })

    LaunchedEffect(showHeartOverlay) {
        if (showHeartOverlay) {
            delay(650)
            showHeartOverlay = false
        }
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column {
            // Rounded Hero Media with Frosted Author Pill + Multi-Image Pager + Right Engagement Rail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (post.mediaType == "REEL") 0.88f else 0.96f)
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .pointerInput(post.id, post.likedByPlayer) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (!post.likedByPlayer) onLike()
                                showHeartOverlay = true
                            },
                            onTap = { onOpenDetail() }
                        )
                    }
            ) {
                if (carouselImages.size > 1) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        MediaArtwork(
                            mediaKey = carouselImages[page],
                            contentDescription = post.altText.ifBlank { post.caption },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    MediaArtwork(
                        mediaKey = post.mediaKey,
                        contentDescription = post.altText.ifBlank { post.caption },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Saved color filter tint overlay
                val filterOverlay = when (post.filterPreset) {
                    "NOIR" -> Color(0x55121218)
                    "WARM" -> Color(0x28F59E0B)
                    "CINEMA" -> Color(0x281E3A5F)
                    "FADE" -> Color(0x28D6D3D1)
                    else -> Color.Transparent
                }
                if (filterOverlay != Color.Transparent) {
                    Box(modifier = Modifier.fillMaxSize().background(filterOverlay))
                }

                // Top & bottom editorial gradient scrims
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x66000000),
                                0.35f to Color.Transparent,
                                0.7f to Color.Transparent,
                                1f to Color(0xCC000000)
                            )
                        )
                )

                // Frosted Author Pill (top-left)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.48f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CreatorAvatar(
                            initials = profile.displayName.take(2),
                            mediaKey = profile.avatarPreset,
                            size = 30.dp,
                            showStoryRing = false
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile.displayName,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                if (profile.verifiedBadge) {
                                    Spacer(Modifier.width(4.dp))
                                    VerifiedBadgeIcon(tier = profile.creatorBadgeTier, size = 13.dp)
                                }
                            }
                            Text(
                                text = "@${profile.username} • ${formatRelativeTime(post.createdAt)}",
                                color = Color(0xFFD5D2E0),
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // Overflow Menu (top-right)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.42f)) {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("delete_post_${post.id}")
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Post options", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(if (isPromoted) "Promotion Active" else "Promote Post (150–250 Coins)", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.Campaign, contentDescription = null, tint = BrandAmber) },
                            onClick = {
                                menuExpanded = false
                                onPromote()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Caption & Location") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Post Insights") },
                            onClick = {
                                menuExpanded = false
                                onOpenDetail()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Post", color = BrandCoral) },
                            leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = BrandCoral) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }

                // Right-side Floating Engagement Rail (like mockup)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FloatingPostAction(
                        icon = if (post.likedByPlayer) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        tint = if (post.likedByPlayer) BrandCoral else Color.White,
                        label = formatCompactCount(post.likesCount),
                        tag = "like_post_${post.id}",
                        onClick = onLike
                    )
                    FloatingPostAction(
                        icon = Icons.Default.ChatBubbleOutline,
                        tint = Color.White,
                        label = formatCompactCount(post.commentsCount),
                        tag = "comment_post_${post.id}",
                        onClick = onCommentClick
                    )
                    FloatingPostAction(
                        icon = Icons.AutoMirrored.Filled.Send,
                        tint = Color.White,
                        label = formatCompactCount(post.sharesCount),
                        tag = "share_post_${post.id}",
                        onClick = onShare
                    )
                    FloatingPostAction(
                        icon = if (post.savedByPlayer) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        tint = if (post.savedByPlayer) BrandGold else Color.White,
                        label = if (post.savedByPlayer) "Saved" else "Save",
                        tag = "save_post_${post.id}",
                        onClick = onSave
                    )
                }

                // Multi-image carousel 1/N indicator badge + dots
                if (carouselImages.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xAA0F172A),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 56.dp, end = 12.dp)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1}/${carouselImages.size}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        repeat(carouselImages.size) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (pagerState.currentPage == idx) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (pagerState.currentPage == idx) BrandAmber else Color(0x88FFFFFF))
                            )
                        }
                    }
                }

                // Badges on Bottom-Left of Photo
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isPromoted) {
                        Surface(color = BrandAmber, shape = RoundedCornerShape(50)) {
                            Text(
                                "PROMOTED",
                                color = Color(0xFF1A1002),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (post.status == "SCHEDULED") {
                        Surface(color = Color(0xCC1E1E28), shape = RoundedCornerShape(50)) {
                            Text(
                                "SCHEDULED",
                                color = BrandAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (post.viralBoost) {
                        Surface(color = BrandCoral, shape = RoundedCornerShape(50)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                Text("VIRAL", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    if (post.mediaType == "REEL") {
                        Surface(color = Color.Black.copy(alpha = 0.65f), shape = RoundedCornerShape(50)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.PlayCircleFilled, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(13.dp))
                                Text("${formatCompactCount(post.viewsCount)} views", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (post.sponsoredBrand.isNotBlank()) {
                        Surface(color = BrandAmber.copy(alpha = 0.9f), shape = RoundedCornerShape(50)) {
                            Text(
                                text = "Paid • ${post.sponsoredBrand}",
                                color = Color(0xFF1A1002),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (post.promotedCommunityId.isNotBlank()) {
                        Surface(
                            onClick = { onOpenPromotedCommunity(post.promotedCommunityId) },
                            color = BrandSunsetCoral,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                Text(
                                    text = if (post.promotedCommunityName.isNotBlank()) "JOIN ${post.promotedCommunityName}" else "JOIN COMMUNITY",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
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
                        tint = BrandCoral.copy(alpha = 0.92f),
                        modifier = Modifier.size(92.dp)
                    )
                }
            }

            // Caption & Metadata Footer
            var captionExpanded by remember(post.id) { mutableStateOf(false) }
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(profile.username)
                            append(" ")
                        }
                        append(post.caption)
                    },
                    maxLines = if (captionExpanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.clickable { captionExpanded = !captionExpanded }
                )
                if (!captionExpanded && post.caption.length > 90) {
                    Text(
                        text = "More",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { captionExpanded = true }
                    )
                }
                if (post.hashtags.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(post.hashtags) { tag ->
                            val cleanTag = if (tag.startsWith("#")) tag else "#$tag"
                            Text(
                                text = cleanTag,
                                color = com.example.ui.theme.ElectricBlue,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { onOpenHashtag(cleanTag) }
                            )
                        }
                    }
                }
                if (post.location.isNotBlank() || post.taggedUsers.isNotEmpty()) {
                    val meta = buildList {
                        if (post.location.isNotBlank()) add(post.location)
                        if (post.taggedUsers.isNotEmpty()) add("With ${post.taggedUsers.joinToString(", ")}")
                    }.joinToString(" • ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (post.commentsCount > 0L) {
                    Text(
                        text = "View all ${formatCompactCount(post.commentsCount)} comments",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onCommentClick)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialDirectoryPostCard(
    persona: DirectoryPersona,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    onOpenProfile: () -> Unit,
    onToggleFollow: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit,
    onNotInterested: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.02f)
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            ) {
                MediaArtwork(
                    mediaKey = persona.samplePostMediaKey,
                    contentDescription = persona.samplePostCaption,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x66000000),
                                0.35f to Color.Transparent,
                                1f to Color(0xBB000000)
                            )
                        )
                )

                // Frosted Author Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.5f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clickable(onClick = onOpenProfile)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CreatorAvatar(
                            initials = persona.initials,
                            colorHex = persona.avatarColorHex,
                            accentHex = persona.accentColorHex,
                            size = 30.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(persona.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (persona.verifiedSimulated) {
                                    Spacer(Modifier.width(4.dp))
                                    VerifiedBadgeIcon(size = 13.dp)
                                }
                            }
                            Text("@${persona.handle} • ${persona.niche}", color = Color(0xFFD5D2E0), fontSize = 10.sp)
                        }
                    }
                }

                // Follow + More Menu Top-Right
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isFollowing) Color.Black.copy(alpha = 0.55f) else BrandCoral,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleFollow)
                            .testTag("feed_follow_${persona.id}")
                    ) {
                        Text(
                            text = if (isFollowing) "Following" else "Follow",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Box {
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.45f)) {
                            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Not Interested") },
                                leadingIcon = { Icon(Icons.Default.ThumbDownOffAlt, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onNotInterested()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Report Post") },
                                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onReport()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Block @${persona.handle}", color = BrandCoral) },
                                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = BrandCoral) },
                                onClick = {
                                    menuExpanded = false
                                    onBlock()
                                }
                            )
                        }
                    }
                }

                // Floating Right Actions
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val likes = persona.samplePostLikes + if (isLiked) 1L else 0L
                    FloatingPostAction(
                        icon = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        tint = if (isLiked) BrandCoral else Color.White,
                        label = formatCompactCount(likes),
                        tag = "like_dir_${persona.id}",
                        onClick = onToggleLike
                    )
                    FloatingPostAction(
                        icon = Icons.Default.ChatBubbleOutline,
                        tint = Color.White,
                        label = formatCompactCount((persona.samplePostLikes / 40L).coerceAtLeast(18L)),
                        tag = "comment_dir_${persona.id}",
                        onClick = onOpenProfile
                    )
                    FloatingPostAction(
                        icon = if (isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        tint = if (isSaved) BrandGold else Color.White,
                        label = if (isSaved) "Saved" else "Save",
                        tag = "save_dir_${persona.id}",
                        onClick = onToggleSave
                    )
                }

                FictionalSimulationBadge(
                    text = persona.role.label,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(persona.handle)
                            append(" ")
                        }
                        append(persona.samplePostCaption)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun FloatingPostAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.42f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier
                    .padding(7.dp)
                    .size(20.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OfficialAnnouncementsFeedSheet(
    announcements: List<OfficialAnnouncementBannerItem>,
    onDismiss: () -> Unit,
    onOpenDeepLink: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("home_announcements_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = BrandApertureMagenta.copy(alpha = 0.16f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = BrandSunsetCoral,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Official Announcements",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Broadcasts from EVOKIN STUDIOS & FameGram Team",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            announcements.take(8).forEach { ann ->
                val accent = when (ann.priority.uppercase()) {
                    "URGENT" -> BrandLiveRed
                    "IMPORTANT" -> BrandStarGold
                    else -> BrandApertureMagenta
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "${ann.priority.uppercase()} • ${ann.category.replace('_', ' ')}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (ann.timestampEpochMs > 0L) {
                                Text(
                                    text = formatRelativeTime(com.google.firebase.Timestamp(java.util.Date(ann.timestampEpochMs))),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = ann.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = ann.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ann.deepLinkDestination.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onOpenDeepLink(ann.deepLinkDestination)
                                },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = "Open Related Section →",
                                    color = BrandSunsetCoral,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HomeCommunityCard(
    community: com.example.model.Community,
    isJoined: Boolean,
    isOwner: Boolean,
    onOpen: () -> Unit,
    onToggleJoin: () -> Unit
) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MediaArtwork(
                mediaKey = community.coverPreset.ifBlank { "preset_lifestyle" },
                contentDescription = community.name,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = community.name,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${community.category} • ${formatCompactCount(community.memberCount)} members" +
                        if (community.isPrivate) " • Private" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandAmber
                )
                if (community.description.isNotBlank()) {
                    Text(
                        text = community.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = if (isOwner) onOpen else onToggleJoin,
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isOwner -> BrandRoyalPurple
                        isJoined -> MaterialTheme.colorScheme.surface
                        else -> BrandSunsetCoral
                    }
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = when {
                        isOwner -> "Manage"
                        isJoined -> "Joined"
                        else -> "Join"
                    },
                    color = if (!isOwner && isJoined) MaterialTheme.colorScheme.onSurface else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}
