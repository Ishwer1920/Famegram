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
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInFull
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.model.LiveStreamSession
import com.example.ui.components.LiveBadgePill
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandLiveRed
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.engine.AiCreatorPublishingEngine
import com.example.engine.AvatarCatalog
import com.example.engine.CelebrityCatalog
import com.example.engine.CommunityDiscoveryEngine
import com.example.engine.ContentDiscoveryEngine
import com.example.engine.CreatorRecommendationEngine
import com.example.engine.FeedSectionPage
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.MixedMediaCarouselHelper
import com.example.engine.StorySequenceEngine
import com.example.model.AiCharacter
import com.example.model.BrandSponsorship
import com.example.model.ChatThread
import com.example.model.CollaborationInvite
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.GroupChatThread
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.ExoReelPlayer
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.MediaArtwork
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandApertureMagenta
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandRoyalPurple
import com.example.ui.theme.BrandStarGold
import com.example.ui.theme.BrandSunsetCoral
import com.example.ui.navigation.DmInboxPreservedState
import com.example.ui.navigation.HomeFeedPreservedState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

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
    onEngageComment: (CreatorPost, String) -> Unit = { _, _ -> },
    aiCharacters: List<AiCharacter> = emptyList(),
    followedAiIds: Set<String> = emptySet(),
    chatThreads: List<ChatThread> = emptyList(),
    groupChats: List<GroupChatThread> = emptyList(),
    onOpenChat: (DirectoryPersona) -> Unit = {},
    onOpenGroupChat: (GroupChatThread) -> Unit = {},
    onCreateGroupChat: (String, List<DirectoryPersona>) -> Unit = { _, _ -> },
    onOpenCallHistory: () -> Unit = {},
    onTogglePinThread: (String, Boolean) -> Unit = { _, _ -> },
    onToggleArchiveThread: (String, Boolean) -> Unit = { _, _ -> },
    pendingCollabs: List<CollaborationInvite> = emptyList(),
    pendingSponsorships: List<BrandSponsorship> = emptyList(),
    onAcceptCollab: (CollaborationInvite) -> Unit = {},
    onAcceptSponsorship: (BrandSponsorship) -> Unit = {},
    onNegotiateSponsorship: (BrandSponsorship) -> Unit = {},
    preservedState: HomeFeedPreservedState = HomeFeedPreservedState(),
    onPreservedStateChanged: (HomeFeedPreservedState) -> Unit = {},
    dmPreservedState: DmInboxPreservedState = DmInboxPreservedState(),
    onDmPreservedStateChanged: (DmInboxPreservedState) -> Unit = {},
    onAcceptRequest: (DirectoryPersona) -> Unit = {},
    onDeclineRequest: (String) -> Unit = {},
    onOpenPromotedProfile: (String) -> Unit = {}
) {
    val initialPageIndex = preservedState.selectedSegment.coerceIn(0, FeedSectionPage.PAGE_COUNT - 1)
    var feedSegment by remember { mutableIntStateOf(initialPageIndex) } // 0=For You, 1=Following, 2=Messages & Communities Hub
    var selectedContentFilter by remember { mutableStateOf("all") } // all | clips | pics | notes
    var hubSubTab by remember { mutableIntStateOf(0) } // 0=Messages, 1=Communities
    var hubCommunityQuery by remember { mutableStateOf("") }
    var manualActiveVideoKey by remember { mutableStateOf<String?>(null) }
    val pagerState = rememberPagerState(
        initialPage = initialPageIndex,
        pageCount = { FeedSectionPage.PAGE_COUNT }
    )
    LaunchedEffect(pagerState.currentPage) {
        feedSegment = pagerState.currentPage
        manualActiveVideoKey = null
        onPreservedStateChanged(preservedState.copy(selectedSegment = pagerState.currentPage))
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

    var isFeedVideoMuted by remember { mutableStateOf(false) }
    var seenAiPostIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val activeStories = remember(stories) {
        StorySequenceEngine.eligibleActiveOwnStories(stories)
    }

    val unblockedDirectory = remember(profile.blockedAccountIds) {
        CelebrityCatalog.DIRECTORY.filter { it.id !in profile.blockedAccountIds }
    }

    // Phase 7 & 8: Story tray strictly shows ONLY own Story + followed creators (never random unfollowed accounts)
    val storyDirectory = remember(profile, unblockedDirectory, aiCharacters, followedAiIds) {
        StorySequenceEngine.followedStoryPersonas(
            profile = profile,
            allPersonas = unblockedDirectory,
            aiCharacters = aiCharacters,
            followedAiIds = followedAiIds
        )
    }

    val recommendedCreators = remember(profile, unblockedDirectory, aiCharacters) {
        CreatorRecommendationEngine.rankRecommendedCreators(
            profile = profile,
            personas = unblockedDirectory,
            aiCharacters = aiCharacters,
            excludeFollowed = false,
            limit = 10
        )
    }

    val scheduledAiPosts = remember(unblockedDirectory, aiCharacters, profile, refreshSeed) {
        AiCreatorPublishingEngine.generateScheduledAiPosts(
            personas = unblockedDirectory,
            aiCharacters = aiCharacters,
            profile = profile,
            refreshSeed = refreshSeed,
            maxPosts = 24
        )
    }

    val forYouAiPosts = remember(scheduledAiPosts, profile, seenAiPostIds, refreshSeed) {
        AiCreatorPublishingEngine.rankForYouAiPosts(
            posts = scheduledAiPosts,
            profile = profile,
            seenPostIds = seenAiPostIds,
            refreshSeed = refreshSeed,
            followingOnly = false
        )
    }

    val followingAiPosts = remember(scheduledAiPosts, profile, seenAiPostIds, refreshSeed) {
        AiCreatorPublishingEngine.rankForYouAiPosts(
            posts = scheduledAiPosts,
            profile = profile,
            seenPostIds = seenAiPostIds,
            refreshSeed = refreshSeed,
            followingOnly = true
        )
    }

    val forYouDirectory = remember(
        unblockedDirectory,
        profile.followingIds,
        profile.interests,
        profile.notInterestedIds,
        visibleDirectoryLimit,
        refreshSeed
    ) {
        ContentDiscoveryEngine.rankDirectoryFeed(
            personas = unblockedDirectory,
            profile = profile,
            seenIds = seenPersonaIds,
            refreshSeed = refreshSeed
        ).take(visibleDirectoryLimit)
    }

    val followingDirectory = remember(
        unblockedDirectory,
        profile.followingIds,
        profile.notInterestedIds,
        refreshSeed
    ) {
        ContentDiscoveryEngine.rankDirectoryFeed(
            personas = unblockedDirectory,
            profile = profile,
            seenIds = seenPersonaIds,
            refreshSeed = refreshSeed
        ).filter { it.id in profile.followingIds }
    }

    val followedHandles = remember(profile.followingIds, unblockedDirectory) {
        unblockedDirectory.filter { it.id in profile.followingIds }.map { it.handle }.toSet()
    }

    val pagerMotionPosition = remember {
        derivedStateOf {
            (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, (FeedSectionPage.PAGE_COUNT - 1).toFloat())
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Clean Instagram-Style Top Header:
        // Left: Top-left motion indicator + ONLY "For You" and "Following" tabs
        // Right: Notification Bell + Messages Icon (tapping or swiping right-to-left opens Combined Messages & Communities Hub)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Smooth animated top-left page-position motion indicator synced to HorizontalPager
                    AnimatedTopLeftPageIndicator(
                        position = pagerMotionPosition.value,
                        pageCount = FeedSectionPage.PAGE_COUNT,
                        modifier = Modifier.testTag("feed_top_left_motion_indicator")
                    )
                    val topFeedTabs = remember {
                        listOf(FeedSectionPage.FOR_YOU, FeedSectionPage.FOLLOWING)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        topFeedTabs.forEach { section ->
                            FeedTopTab(
                                label = section.label,
                                selected = feedSegment == section.index,
                                testTagName = "feed_tab_${section.name.lowercase()}"
                            ) {
                                feedSegment = section.index
                                scope.launch { pagerState.animateScrollToPage(section.index) }
                            }
                        }
                    }
                }

                // Top-Right Action Icons: Notifications Bell + Instagram-style Messages Hub shortcut
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("home_notifications_button")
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
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }

                    val hubSelected = feedSegment == FeedSectionPage.MESSAGES_HUB.index
                    Surface(
                        shape = CircleShape,
                        color = if (hubSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (hubSelected) {
                                    scope.launch { pagerState.animateScrollToPage(FeedSectionPage.FOR_YOU.index) }
                                } else {
                                    scope.launch { pagerState.animateScrollToPage(FeedSectionPage.MESSAGES_HUB.index) }
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("home_dm_button")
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
                                    contentDescription = "Messages and Communities",
                                    tint = if (hubSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Movie Life Sim Compact Career HUD + Dark-Glass Feed Type Pills (all | clips | pics | notes)
            if (feedSegment != FeedSectionPage.MESSAGES_HUB.index) {
                val nextGoal = remember(profile.followerCount) {
                    MilestoneAndTaskCatalog.MILESTONES
                        .firstOrNull { it.requiredFollowers > profile.followerCount }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val filterItems = listOf("all", "clips", "pics", "notes")
                        items(filterItems, key = { it }) { filterKey ->
                            val selected = selectedContentFilter == filterKey
                            Surface(
                                onClick = { selectedContentFilter = filterKey },
                                shape = RoundedCornerShape(50),
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color.White else Color.White.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("feed_type_pill_$filterKey")
                            ) {
                                Text(
                                    text = filterKey,
                                    color = if (selected) Color(0xFF0A0A10) else Color(0xFFD6D3E3),
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onOpenCoinWallet,
                        shape = RoundedCornerShape(50),
                        color = Color(0xCC161824),
                        border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .testTag("home_career_hud_pill")
                    ) {
                        Text(
                            text = buildString {
                                append(formatCompactCount(profile.followerCount))
                                append(" • ")
                                append(formatCompactCount(profile.coins))
                                append("c")
                                if (nextGoal != null) {
                                    append(" → ")
                                    append(formatCompactCount(nextGoal.requiredFollowers))
                                }
                            },
                            color = BrandGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Live Official EVOKIN STUDIOS / Admin Announcement Broadcast Banner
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
                    .padding(horizontal = 14.dp, vertical = 4.dp)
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
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
        }

        // 3-Page Swipeable Feed Pager: For You (0) | Following (1) | Combined Messages & Communities Hub (2)
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("home_feed_horizontal_pager")
        ) { page ->
            when (FeedSectionPage.fromIndex(page)) {
                FeedSectionPage.MESSAGES_HUB -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("home_messages_communities_hub")
                    ) {
                        // Instagram-style Messages | Communities segmented switcher inside combined hub
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val tabs = listOf(
                                    0 to if (unreadDms > 0) "Messages ($unreadDms)" else "Messages",
                                    1 to "Communities (${communities.size})"
                                )
                                tabs.forEach { (idx, label) ->
                                    val selected = hubSubTab == idx
                                    Surface(
                                        onClick = { hubSubTab = idx },
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag(if (idx == 0) "messages_hub_toggle_messages" else "messages_hub_toggle_communities")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (idx == 0) Icons.Default.ChatBubble else Icons.Default.Groups,
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = label,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (hubSubTab == 0) {
                            DirectMessagesInboxScreen(
                                profile = profile,
                                threads = chatThreads,
                                groupChats = groupChats,
                                onBack = {
                                    scope.launch { pagerState.animateScrollToPage(FeedSectionPage.FOLLOWING.index) }
                                },
                                onOpenChat = onOpenChat,
                                onOpenGroupChat = onOpenGroupChat,
                                onCreateGroupChat = onCreateGroupChat,
                                onOpenCallHistory = onOpenCallHistory,
                                onTogglePin = onTogglePinThread,
                                onToggleArchive = onToggleArchiveThread,
                                onOpenPremium = onOpenPremium,
                                pendingCollabs = pendingCollabs,
                                pendingSponsorships = pendingSponsorships,
                                onAcceptCollab = onAcceptCollab,
                                onAcceptSponsorship = onAcceptSponsorship,
                                onNegotiateSponsorship = onNegotiateSponsorship,
                                onAcceptRequest = onAcceptRequest,
                                onDeclineRequest = onDeclineRequest,
                                onBlockContact = onBlockAccount,
                                embeddedInFeed = true,
                                preservedState = dmPreservedState,
                                onPreservedStateChanged = onDmPreservedStateChanged
                            )
                        } else {
                            val rankedCommunities = remember(communities, profile, followedHandles, hubCommunityQuery) {
                                val base = CommunityDiscoveryEngine.rankCommunities(
                                    communities = communities,
                                    profile = profile,
                                    followedHandles = followedHandles
                                )
                                val q = hubCommunityQuery.trim().lowercase()
                                if (q.isBlank()) base else base.filter {
                                    it.community.name.lowercase().contains(q) ||
                                        it.community.category.lowercase().contains(q) ||
                                        it.community.description.lowercase().contains(q)
                                }
                            }
                            val createdCommunities = remember(rankedCommunities) {
                                rankedCommunities.filter { it.isOwner }
                            }
                            val joinedCommunities = remember(rankedCommunities) {
                                rankedCommunities.filter { it.isJoined && !it.isOwner }
                            }
                            val discoverCommunities = remember(rankedCommunities) {
                                rankedCommunities.filter { !it.isJoined && !it.isOwner }
                            }
                            val communitiesListState = rememberLazyListState()
                            LazyColumn(
                                state = communitiesListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("home_communities_page"),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(key = "comm_tab_search") {
                                    OutlinedTextField(
                                        value = hubCommunityQuery,
                                        onValueChange = { hubCommunityQuery = it },
                                        placeholder = { Text("Search communities, niches, hosts...") },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search communities") },
                                        trailingIcon = {
                                            if (hubCommunityQuery.isNotEmpty()) {
                                                IconButton(onClick = { hubCommunityQuery = "" }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(50),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("home_communities_search_input")
                                    )
                                }
                                item(key = "comm_tab_header") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Creator Communities",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "Curated by your niche & interests for @${profile.username}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = onOpenCommunities,
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier.testTag("home_communities_open_hub")
                                        ) {
                                            Text("Open Hub", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                if (createdCommunities.isNotEmpty()) {
                                    item(key = "comm_created_header") {
                                        Text("Created by You (${createdCommunities.size})", fontWeight = FontWeight.Bold, color = BrandAmber)
                                    }
                                    items(createdCommunities, key = { "home_created_${it.community.id}" }) { item ->
                                        HomeCommunityCard(
                                            community = item.community,
                                            relevanceReason = item.reason,
                                            isJoined = true,
                                            isOwner = true,
                                            onOpen = { onOpenCommunity(item.community.id) },
                                            onToggleJoin = { onToggleJoinCommunity(item.community) }
                                        )
                                    }
                                }
                                if (joinedCommunities.isNotEmpty()) {
                                    item(key = "comm_joined_header") {
                                        Text("Joined (${joinedCommunities.size})", fontWeight = FontWeight.Bold, color = BrandEmerald)
                                    }
                                    items(joinedCommunities, key = { "home_joined_${it.community.id}" }) { item ->
                                        HomeCommunityCard(
                                            community = item.community,
                                            relevanceReason = item.reason,
                                            isJoined = true,
                                            isOwner = false,
                                            onOpen = { onOpenCommunity(item.community.id) },
                                            onToggleJoin = { onToggleJoinCommunity(item.community) }
                                        )
                                    }
                                }
                                item(key = "comm_discover_header") {
                                    Text("Recommended Communities (${discoverCommunities.size})", fontWeight = FontWeight.Bold)
                                }
                                items(discoverCommunities, key = { "home_disc_${it.community.id}" }) { item ->
                                    HomeCommunityCard(
                                        community = item.community,
                                        relevanceReason = item.reason,
                                        isJoined = false,
                                        isOwner = false,
                                        onOpen = { onOpenCommunity(item.community.id) },
                                        onToggleJoin = { onToggleJoinCommunity(item.community) }
                                    )
                                }
                            }
                        }
                    }
                }

                FeedSectionPage.FOR_YOU,
                FeedSectionPage.FOLLOWING -> {
                    val isForYou = page == FeedSectionPage.FOR_YOU.index
                    val pageListState = rememberLazyListState()
                    val baseAiPosts = if (isForYou) forYouAiPosts else followingAiPosts
                    val baseDirectory = if (isForYou) forYouDirectory else followingDirectory

                    val filteredOwnPosts = remember(posts, selectedContentFilter) {
                        when (selectedContentFilter) {
                            "clips" -> posts.filter { p ->
                                p.mediaType == "REEL" || p.mediaType == "VIDEO" ||
                                    MixedMediaCarouselHelper.parseSlides(p).any { it.isVideo }
                            }
                            "pics" -> posts.filter { p ->
                                p.mediaType == "PHOTO" && MixedMediaCarouselHelper.parseSlides(p).any { !it.isVideo }
                            }
                            "notes" -> posts.filter { p -> p.caption.length >= 60 || p.hashtags.isNotEmpty() }
                            else -> posts
                        }
                    }
                    val pageAiPosts = remember(baseAiPosts, selectedContentFilter) {
                        when (selectedContentFilter) {
                            "clips" -> baseAiPosts.filter { it.format == AiCreatorPublishingEngine.AiPostFormat.REEL }
                            "pics" -> baseAiPosts.filter { it.format == AiCreatorPublishingEngine.AiPostFormat.PHOTO }
                            "notes" -> baseAiPosts.filter { it.format == AiCreatorPublishingEngine.AiPostFormat.TEXT }
                            else -> baseAiPosts
                        }
                    }
                    val pageDirectory = remember(baseDirectory, selectedContentFilter) {
                        when (selectedContentFilter) {
                            "clips", "notes" -> emptyList()
                            else -> baseDirectory
                        }
                    }

                    val playableVideoKeys = remember(filteredOwnPosts, pageAiPosts) {
                        buildSet {
                            filteredOwnPosts.forEach { p ->
                                val hasVideoSlide = (p.mediaType == "REEL" || p.mediaType == "VIDEO") && p.videoUrl.isNotBlank() ||
                                    MixedMediaCarouselHelper.parseSlides(p).any { it.isVideo && it.videoUrl.isNotBlank() }
                                if (hasVideoSlide) {
                                    add("own_${p.id}")
                                }
                            }
                            pageAiPosts.forEach { aiPost ->
                                if (aiPost.format == AiCreatorPublishingEngine.AiPostFormat.REEL && aiPost.videoUrl.isNotBlank()) {
                                    add("ai_${aiPost.id}")
                                }
                            }
                        }
                    }

                    LaunchedEffect(pageListState.isScrollInProgress) {
                        if (pageListState.isScrollInProgress) {
                            manualActiveVideoKey = null
                        }
                    }

                    // Single active visible video lock: honors tapped visible reel OR centers closest visible Reel/Video, and pauses on swipe away!
                    val activeVideoItemKey by remember(pageListState, playableVideoKeys, page, manualActiveVideoKey) {
                        derivedStateOf {
                            if (pagerState.currentPage != page) return@derivedStateOf null
                            val layout = pageListState.layoutInfo
                            val manual = manualActiveVideoKey
                            if (manual != null && manual in playableVideoKeys && layout.visibleItemsInfo.any { it.key == manual }) {
                                return@derivedStateOf manual
                            }
                            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
                            layout.visibleItemsInfo
                                .filter { it.key in playableVideoKeys }
                                .minByOrNull { info ->
                                    val itemCenter = info.offset + info.size / 2
                                    abs(itemCenter - viewportCenter)
                                }
                                ?.key as? String
                        }
                    }

                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            scope.launch {
                                isRefreshing = true
                                delay(480)
                                seenPersonaIds = (seenPersonaIds.toList() + pageDirectory.take(4).map { it.id }).takeLast(24).toSet()
                                seenAiPostIds = (seenAiPostIds.toList() + pageAiPosts.take(6).map { it.id }).takeLast(32).toSet()
                                refreshSeed += 1
                                visibleDirectoryLimit = (visibleDirectoryLimit + 4).coerceAtMost(unblockedDirectory.size)
                                isRefreshing = false
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            state = pageListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag(if (isForYou) "home_for_you_list" else "home_following_list"),
                            contentPadding = PaddingValues(bottom = 108.dp)
                        ) {
                            // Followed-Only Story Tray (Your Story + followed creators ONLY — never random unfollowed accounts)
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
                                                        .background(MaterialTheme.colorScheme.primary)
                                                        .clickable(onClick = onOpenCreateStory),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = "Add story",
                                                        tint = MaterialTheme.colorScheme.onPrimary,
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
                                                .width(72.dp)
                                                .clickable { onOpenPersonaStory(persona) }
                                                .testTag("story_${persona.id}")
                                        ) {
                                            CreatorAvatar(
                                                initials = persona.initials,
                                                colorHex = persona.avatarColorHex,
                                                accentHex = persona.accentColorHex,
                                                mediaKey = AvatarCatalog.avatarKeyForPersona(persona.id, persona.name, persona.niche),
                                                size = 62.dp,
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

                                    if (storyDirectory.isEmpty()) {
                                        item(key = "follow_for_stories_hint") {
                                            Surface(
                                                onClick = onOpenExplore,
                                                shape = RoundedCornerShape(18.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .height(62.dp)
                                                    .testTag("follow_for_stories_hint")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.AutoAwesome,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Column {
                                                        Text(
                                                            text = "Follow creators",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = "Their active stories appear here",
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

                            // Starter Creator Banner if player has 0 posts (For You only)
                            if (isForYou && posts.isEmpty()) {
                                item(key = "first_post_banner") {
                                    Card(
                                        shape = RoundedCornerShape(24.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Start Your Creator Journey",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "You're at ${formatCompactCount(profile.followerCount)} followers. Publish your first Photo, Reel, or 24h Story to reach the For You feed.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Button(
                                                onClick = onOpenCreatePost,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                modifier = Modifier.testTag("home_create_first_post_button")
                                            ) {
                                                Text("Create First Post", fontWeight = FontWeight.ExtraBold)
                                            }
                                        }
                                    }
                                }
                            }

                            // Active Live Streams Strip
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

                            // Player's Own Posts & Playable Reels
                            items(filteredOwnPosts, key = { "own_${it.id}" }) { post ->
                                val itemKey = "own_${post.id}"
                                EditorialOwnPostCard(
                                    profile = profile,
                                    post = post,
                                    isPromoted = post.id in activePromotedPostIds,
                                    isVideoActive = activeVideoItemKey == itemKey,
                                    isVideoMuted = isFeedVideoMuted,
                                    onActivateVideo = { manualActiveVideoKey = itemKey },
                                    onOpenReels = onOpenReels,
                                    onToggleVideoMute = { isFeedVideoMuted = !isFeedVideoMuted },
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
                                    onOpenPromotedProfile = onOpenPromotedProfile,
                                    onOpenHashtag = onOpenHashtag
                                )
                            }

                            // Active AI Creator Posts (Image, Text, and Playable Reels — Phase 12)
                            items(pageAiPosts, key = { "ai_${it.id}" }) { aiPost ->
                                val itemKey = "ai_${aiPost.id}"
                                val isLiked = aiPost.id in likedDirectoryPosts
                                val isSaved = aiPost.id in savedDirectoryPosts
                                val isFollowing = aiPost.persona.id in profile.followingIds
                                EditorialAiPublishedPostCard(
                                    post = aiPost,
                                    isLiked = isLiked,
                                    isSaved = isSaved,
                                    isFollowing = isFollowing,
                                    isVideoActive = activeVideoItemKey == itemKey,
                                    isVideoMuted = isFeedVideoMuted,
                                    onActivateVideo = { manualActiveVideoKey = itemKey },
                                    onOpenReels = onOpenReels,
                                    onToggleVideoMute = { isFeedVideoMuted = !isFeedVideoMuted },
                                    onOpenProfile = { onOpenPersonaProfile(aiPost.persona) },
                                    onToggleFollow = { onToggleFollowPersona(aiPost.persona) },
                                    onToggleLike = { onToggleLikeDirectoryPost(aiPost.id) },
                                    onToggleSave = { onToggleSaveDirectoryPost(aiPost.id) },
                                    onNotInterested = { onNotInterested(aiPost.id) },
                                    onOpenHashtag = onOpenHashtag
                                )
                            }

                            // Separate Recommended Creators Discovery Section (For You only, never in followed Story tray!)
                            if (isForYou && recommendedCreators.isNotEmpty()) {
                                item(key = "recommended_creators_row") {
                                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Recommended Creators",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = "Ranked by niche fit, activity & engagement quality",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            TextButton(onClick = onOpenExplore) {
                                                Text("Explore", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            items(recommendedCreators, key = { "rec_${it.persona.id}" }) { rec ->
                                                val persona = rec.persona
                                                val isFollowing = persona.id in profile.followingIds
                                                Card(
                                                    shape = RoundedCornerShape(20.dp),
                                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier
                                                        .width(168.dp)
                                                        .clickable { onOpenPersonaProfile(persona) }
                                                        .testTag("recommended_creator_${persona.id}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(12.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        CreatorAvatar(
                                                            initials = persona.initials,
                                                            colorHex = persona.avatarColorHex,
                                                            accentHex = persona.accentColorHex,
                                                            mediaKey = AvatarCatalog.avatarKeyForPersona(persona.id, persona.name, persona.niche),
                                                            size = 56.dp,
                                                            showStoryRing = isFollowing
                                                        )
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
                                                            text = "@${persona.handle} • AI",
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = rec.reason,
                                                            fontSize = 10.sp,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(Modifier.height(2.dp))
                                                        Button(
                                                            onClick = { onToggleFollowPersona(persona) },
                                                            shape = RoundedCornerShape(14.dp),
                                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = if (isFollowing) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary,
                                                                contentColor = if (isFollowing) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                                                            ),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(34.dp)
                                                        ) {
                                                            Text(
                                                                text = if (isFollowing) "Following" else "Follow",
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Empty Following state
                            if (!isForYou && pageDirectory.isEmpty() && pageAiPosts.isEmpty()) {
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
                                            Text("Your Following feed is quiet", fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                "Follow creators in Explore or Recommended Creators to see their posts, reels, and stories here.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            Button(onClick = onOpenExplore) { Text("Explore Creators") }
                                        }
                                    }
                                }
                            }

                            // Curated Community & Creator Feed Posts
                            items(pageDirectory, key = { "dir_${it.id}" }) { persona ->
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

                            // Load More Discovery Footer
                            if (isForYou && visibleDirectoryLimit < unblockedDirectory.size) {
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
private fun AnimatedTopLeftPageIndicator(
    position: Float,
    pageCount: Int,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier = modifier
            .width(86.dp)
            .height(5.dp)
    ) {
        val count = pageCount.coerceAtLeast(1)
        val gap = 4.dp.toPx()
        val segW = (size.width - gap * (count - 1)) / count
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        for (i in 0 until count) {
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(i * (segW + gap), 0f),
                size = Size(segW, size.height),
                cornerRadius = radius
            )
        }
        val clamped = position.coerceIn(0f, (count - 1).toFloat())
        val activeX = clamped * (segW + gap)
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(activeX, 0f),
            size = Size(segW, size.height),
            cornerRadius = radius
        )
    }
}

@Composable
private fun FeedTopTab(
    label: String,
    selected: Boolean,
    testTagName: String = "",
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .then(if (testTagName.isNotBlank()) Modifier.testTag(testTagName) else Modifier)
    ) {
        Text(
            text = label,
            fontSize = if (selected) 15.sp else 13.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 18.dp else 0.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
        )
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
    isVideoActive: Boolean = false,
    isVideoMuted: Boolean = false,
    onActivateVideo: () -> Unit = {},
    onOpenReels: () -> Unit = {},
    onToggleVideoMute: () -> Unit = {},
    onLike: () -> Unit,
    onCommentClick: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onEdit: () -> Unit,
    onPromote: () -> Unit,
    onDelete: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenPromotedCommunity: (String) -> Unit = {},
    onOpenPromotedProfile: (String) -> Unit = {},
    onOpenHashtag: (String) -> Unit = {}
) {
    var showHeartOverlay by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var isUserPaused by remember(post.id) { mutableStateOf(false) }
    var replayNonce by remember(post.id) { mutableIntStateOf(0) }
    val carouselSlides = remember(post.id, post.mediaKey, post.mediaKeys, post.mediaType, post.videoUrl) {
        MixedMediaCarouselHelper.parseSlides(post)
    }
    val pagerState = rememberPagerState(pageCount = { carouselSlides.size.coerceAtLeast(1) })
    val activeSlide = carouselSlides.getOrNull(pagerState.currentPage)
    val isPlayableVideo = activeSlide != null && activeSlide.isVideo && activeSlide.videoUrl.isNotBlank()

    LaunchedEffect(isVideoActive) {
        if (!isVideoActive) {
            isUserPaused = false
        }
    }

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
            // Rounded Hero Media with Frosted Author Pill + Inline ExoReelPlayer + Mixed Photo/Video Pager
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (post.mediaType == "REEL") 0.82f else 0.96f)
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .pointerInput(post.id, post.likedByPlayer, isPlayableVideo, isVideoActive) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (!post.likedByPlayer) onLike()
                                showHeartOverlay = true
                            },
                            onTap = {
                                if (isPlayableVideo) {
                                    if (!isVideoActive) {
                                        isUserPaused = false
                                        onActivateVideo()
                                    } else {
                                        isUserPaused = !isUserPaused
                                    }
                                } else {
                                    onOpenDetail()
                                }
                            }
                        )
                    }
            ) {
                if (carouselSlides.size > 1) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { slideIdx ->
                        val slide = carouselSlides[slideIdx]
                        if (slide.isVideo && slide.videoUrl.isNotBlank()) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ExoReelPlayer(
                                    videoUrl = slide.videoUrl,
                                    thumbnailMediaKey = slide.thumbnailKey,
                                    isActive = isVideoActive && pagerState.currentPage == slideIdx,
                                    isUserPaused = isUserPaused,
                                    isMuted = isVideoMuted || !post.keepOriginalAudio,
                                    replayNonce = replayNonce,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("feed_reel_player_${post.id}_$slideIdx")
                                )
                                if (isUserPaused || !(isVideoActive && pagerState.currentPage == slideIdx)) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.56f),
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(54.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Play video",
                                                tint = Color.White,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            MediaArtwork(
                                mediaKey = slide.mediaKey,
                                contentDescription = post.altText.ifBlank { post.caption },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    if (isPlayableVideo) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 12.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    if (!isVideoActive) onActivateVideo()
                                    isUserPaused = false
                                    replayNonce += 1
                                },
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.56f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Replay,
                                        contentDescription = "Replay clip",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = onToggleVideoMute,
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.56f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .testTag("feed_reel_mute_${post.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isVideoMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                        contentDescription = if (isVideoMuted) "Unmute clip" else "Mute clip",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (isPlayableVideo && activeSlide != null) {
                    ExoReelPlayer(
                        videoUrl = activeSlide.videoUrl,
                        thumbnailMediaKey = activeSlide.thumbnailKey,
                        isActive = isVideoActive,
                        isUserPaused = isUserPaused,
                        isMuted = isVideoMuted || !post.keepOriginalAudio,
                        replayNonce = replayNonce,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("feed_reel_player_${post.id}")
                    )
                    if (isUserPaused || !isVideoActive) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play video",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                    // Video Audio Mute/Unmute, Replay & Open Fullscreen Reels controls
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenReels,
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.62f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("feed_open_reels_${post.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInFull,
                                    contentDescription = "Open full Reels",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text("Reels", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            onClick = {
                                if (!isVideoActive) onActivateVideo()
                                isUserPaused = false
                                replayNonce += 1
                            },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Replay,
                                    contentDescription = "Replay reel",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onToggleVideoMute,
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .testTag("feed_reel_mute_${post.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isVideoMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                    contentDescription = if (isVideoMuted) "Unmute reel" else "Mute reel",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else {
                    MediaArtwork(
                        mediaKey = activeSlide?.mediaKey ?: post.mediaKey,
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
                        val postFrameId = remember(
                            profile.equippedProfileFrameId,
                            profile.subscriptionTier,
                            profile.isPremium,
                            profile.premiumSubscriptionStatus,
                            profile.premiumExpiresAtEpochMs
                        ) {
                            com.example.ui.frames.ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(profile)
                        }
                        com.example.ui.frames.AnimatedProfileAvatar(
                            initials = profile.displayName.take(2),
                            mediaKey = profile.avatarPreset,
                            size = 30.dp,
                            frameId = postFrameId,
                            customTintHex = profile.profileFrameColor,
                            animationSpeed = profile.profileFrameAnimationSpeed,
                            animationIntensity = profile.profileFrameAnimationIntensity,
                            renderMode = com.example.ui.frames.FrameRenderMode.SIMPLIFIED
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (post.collaboratorHandle.isNotBlank() && post.collaboratorStatus == "ACCEPTED") {
                                        "${profile.displayName} × @${post.collaboratorHandle}"
                                    } else {
                                        profile.displayName
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (profile.verifiedBadge) {
                                    Spacer(Modifier.width(4.dp))
                                    VerifiedBadgeIcon(tier = profile.creatorBadgeTier, size = 13.dp)
                                }
                            }
                            Text(
                                text = buildString {
                                    append("@${profile.username}")
                                    if (post.collaboratorHandle.isNotBlank() && post.collaboratorStatus != "ACCEPTED") {
                                        append(" × @${post.collaboratorHandle} (pending)")
                                    }
                                    append(" • ")
                                    append(formatRelativeTime(post.createdAt))
                                },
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
                        countValue = post.likesCount,
                        tag = "like_post_${post.id}",
                        onClick = onLike
                    )
                    FloatingPostAction(
                        icon = Icons.Default.ChatBubbleOutline,
                        tint = Color.White,
                        label = formatCompactCount(post.commentsCount),
                        countValue = post.commentsCount,
                        tag = "comment_post_${post.id}",
                        onClick = onCommentClick
                    )
                    FloatingPostAction(
                        icon = Icons.AutoMirrored.Filled.Send,
                        tint = Color.White,
                        label = formatCompactCount(post.sharesCount),
                        countValue = post.sharesCount,
                        tag = "share_post_${post.id}",
                        onClick = onShare
                    )
                    FloatingPostAction(
                        icon = if (post.savedByPlayer) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        tint = if (post.savedByPlayer) BrandGold else Color.White,
                        label = if (post.savedByPlayer) "Saved" else "Save",
                        countValue = null,
                        tag = "save_post_${post.id}",
                        onClick = onSave
                    )
                }

                // Multi-image/video carousel 1/N indicator badge + dots
                if (carouselSlides.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xAA0F172A),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 56.dp, end = 12.dp)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1}/${carouselSlides.size}",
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
                        repeat(carouselSlides.size) { idx ->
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
                    if (post.promotedProfileHandle.isNotBlank() && post.promotedProfileId.isNotBlank()) {
                        Surface(
                            onClick = { onOpenPromotedProfile(post.promotedProfileId) },
                            color = BrandMagenta,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("promo_profile_badge_${post.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "SPOTLIGHT @${post.promotedProfileHandle} ›",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // FameGram 4.0 Double-Tap Heart Burst Overlay (Animation 04)
                com.example.ui.motion.DoubleTapHeartBurstOverlay(
                    triggerNonce = if (showHeartOverlay) 1 else 0,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Caption & Metadata Footer (clean, zero duplicate engagement capsules)
            var captionExpanded by remember(post.id) { mutableStateOf(false) }
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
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
                val resolvedArtworkKey = remember(persona.id, persona.samplePostMediaKey, persona.niche) {
                    if (persona.samplePostMediaKey.startsWith("avatar_")) {
                        persona.samplePostMediaKey
                    } else {
                        AvatarCatalog.sceneKeyForNiche(persona.id, persona.niche)
                    }
                }
                val resolvedAvatarKey = remember(persona.id, persona.name, persona.niche) {
                    AvatarCatalog.avatarKeyForPersona(persona.id, persona.name, persona.niche)
                }
                MediaArtwork(
                    mediaKey = resolvedArtworkKey,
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
                            mediaKey = resolvedAvatarKey,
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
    countValue: Long? = null,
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
            color = Color.Black.copy(alpha = 0.42f),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f))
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
        if (countValue != null) {
            com.example.ui.motion.LiveRollingNumberCounter(
                value = countValue,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        } else {
            Text(
                text = label,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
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
private fun EditorialAiPublishedPostCard(
    post: AiCreatorPublishingEngine.AiPublishedFeedPost,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    isVideoActive: Boolean,
    isVideoMuted: Boolean,
    onActivateVideo: () -> Unit = {},
    onOpenReels: () -> Unit = {},
    onToggleVideoMute: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleFollow: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit,
    onNotInterested: () -> Unit,
    onOpenHashtag: (String) -> Unit
) {
    val persona = post.persona
    var isUserPaused by remember(post.id) { mutableStateOf(false) }
    var replayNonce by remember(post.id) { mutableIntStateOf(0) }
    val isReel = post.format == AiCreatorPublishingEngine.AiPostFormat.REEL && post.videoUrl.isNotBlank()
    val isTextOnly = post.format == AiCreatorPublishingEngine.AiPostFormat.TEXT

    LaunchedEffect(isVideoActive) {
        if (!isVideoActive) isUserPaused = false
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("ai_feed_post_${post.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Author Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenProfile)
                ) {
                    CreatorAvatar(
                        initials = persona.initials,
                        colorHex = persona.avatarColorHex,
                        accentHex = persona.accentColorHex,
                        mediaKey = AvatarCatalog.avatarKeyForPersona(persona.id, persona.name, persona.niche),
                        size = 38.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = persona.name,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (persona.verifiedSimulated) {
                                VerifiedBadgeIcon(size = 14.dp)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "AI Creator",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "@${persona.handle} • ${post.publishedAgeHours}h" +
                                if (post.recommendationReason.isNotBlank()) " • ${post.recommendationReason}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(50),
                        color = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = if (isFollowing) "Following" else "Follow",
                            color = if (isFollowing) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(
                        onClick = onNotInterested,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ThumbDownOffAlt,
                            contentDescription = "Not interested",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Media Area (Playable Reel, Verified Photo, or Editorial Text Card)
            if (isReel) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.84f)
                        .clickable {
                            if (!isVideoActive) {
                                isUserPaused = false
                                onActivateVideo()
                            } else {
                                isUserPaused = !isUserPaused
                            }
                        }
                ) {
                    ExoReelPlayer(
                        videoUrl = post.videoUrl,
                        thumbnailMediaKey = post.mediaKey,
                        isActive = isVideoActive,
                        isUserPaused = isUserPaused,
                        isMuted = isVideoMuted,
                        replayNonce = replayNonce,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("ai_reel_player_${post.id}")
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.56f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "REEL",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    if (isUserPaused || !isVideoActive) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play AI reel",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenReels,
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.62f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ai_open_reels_${post.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInFull,
                                    contentDescription = "Open full Reels",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text("Reels", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            onClick = {
                                if (!isVideoActive) onActivateVideo()
                                isUserPaused = false
                                replayNonce += 1
                            },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Replay, contentDescription = "Replay", tint = Color.White, modifier = Modifier.size(17.dp))
                            }
                        }
                        Surface(
                            onClick = onToggleVideoMute,
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isVideoMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                    contentDescription = if (isVideoMuted) "Unmute" else "Mute",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            } else if (!isTextOnly && post.mediaKey.isNotBlank()) {
                MediaArtwork(
                    mediaKey = post.mediaKey,
                    contentDescription = post.caption,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.05f)
                )
            }

            // Caption, Hashtags & Actions
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = post.caption,
                    style = if (isTextOnly) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isTextOnly) FontWeight.Medium else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (post.hashtags.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(post.hashtags) { tag ->
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onOpenHashtag(tag) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clickable(onClick = onToggleLike)
                                .testTag("like_ai_post_${post.id}")
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Like",
                                tint = if (isLiked) BrandCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = formatCompactCount(post.likesCount + if (isLiked) 1L else 0L),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable(onClick = onOpenProfile)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = "View creator",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = formatCompactCount(post.commentsCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save post",
                            tint = if (isSaved) BrandGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCommunityCard(
    community: com.example.model.Community,
    relevanceReason: String = "",
    isJoined: Boolean,
    isOwner: Boolean,
    onOpen: () -> Unit,
    onToggleJoin: () -> Unit
) {
    val coverKey = remember(community.id, community.coverPreset, community.category) {
        if (community.coverPreset.startsWith("avatar_")) {
            community.coverPreset
        } else {
            AvatarCatalog.sceneKeyForNiche(community.id.ifBlank { community.name }, community.category)
        }
    }
    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
        ) {
            MediaArtwork(
                mediaKey = coverKey,
                contentDescription = community.name,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x5508090F),
                            0.45f to Color(0x8808090F),
                            1f to Color(0xEE08090F)
                        )
                    )
            )
            // Top badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.54f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = community.category.uppercase() + if (community.isPrivate) " • PRIVATE" else "",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (relevanceReason.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BrandEmerald.copy(alpha = 0.24f)
                    ) {
                        Text(
                            text = relevanceReason,
                            color = Color(0xFF9BF2C7),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Bottom content & Join button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = community.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (community.verifiedCommunity || community.memberCount >= 10_000L) {
                            VerifiedBadgeIcon(size = 15.dp)
                        }
                    }
                    Text(
                        text = "${formatCompactCount(community.memberCount)} members" +
                            if (community.description.isNotBlank()) " • ${community.description}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD6D8E4),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = if (isOwner) onOpen else onToggleJoin,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            isOwner -> BrandRoyalPurple
                            isJoined -> Color.White.copy(alpha = 0.18f)
                            else -> Color.White
                        },
                        contentColor = when {
                            isOwner || isJoined -> Color.White
                            else -> Color(0xFF0D0E14)
                        }
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = when {
                            isOwner -> "Manage"
                            isJoined -> "Joined"
                            else -> "Join"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

