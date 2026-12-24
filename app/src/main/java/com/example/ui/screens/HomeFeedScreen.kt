package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.outlined.Send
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
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.ThumbDownOffAlt
import com.example.ui.components.AmplifyReaction
import com.example.ui.components.EchoReaction
import com.example.ui.components.FlashAvatar
import com.example.ui.components.SparkReaction
import com.example.ui.components.VaultReaction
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
import androidx.compose.material3.HorizontalDivider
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
import com.example.ui.motion.LiveRollingNumberCounter
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandInstagramBlue
import com.example.ui.theme.BrandLiveRed
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.ui.draw.clipToBounds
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
    onOpenPromotedProfile: (String) -> Unit = {},
    pendingIncomingCollabs: List<CreatorPost> = emptyList(),
    onRespondCollabPost: (String, Boolean) -> Unit = { _, _ -> }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Updated Modern Instagram Top App Bar (FameGram ▾ dropdown + Heart + Messenger DM)
        var showFeedSwitcherMenu by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Approved Black Liquid Glass FameGram Wordmark & Feed Switcher (Pulse / Following)
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showFeedSwitcherMenu = true }
                            .padding(vertical = 6.dp, horizontal = 2.dp)
                            .testTag("feed_switcher_dropdown")
                    ) {
                        Text(
                            text = if (feedSegment == FeedSectionPage.FOLLOWING.index) "Following" else "FameGram",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.8).sp,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Switch Pulse feed",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showFeedSwitcherMenu,
                        onDismissRequest = { showFeedSwitcherMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Pulse",
                                    fontWeight = if (feedSegment == FeedSectionPage.FOR_YOU.index) FontWeight.ExtraBold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                showFeedSwitcherMenu = false
                                feedSegment = FeedSectionPage.FOR_YOU.index
                                scope.launch { pagerState.animateScrollToPage(FeedSectionPage.FOR_YOU.index) }
                            },
                            modifier = Modifier.testTag("feed_tab_for_you")
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Following",
                                    fontWeight = if (feedSegment == FeedSectionPage.FOLLOWING.index) FontWeight.ExtraBold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                showFeedSwitcherMenu = false
                                feedSegment = FeedSectionPage.FOLLOWING.index
                                scope.launch { pagerState.animateScrollToPage(FeedSectionPage.FOLLOWING.index) }
                            },
                            modifier = Modifier.testTag("feed_tab_following")
                        )
                    }
                }

                // Top-Right Actions: Notification Bell + Inbox Envelope (matches approved reference)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifications > 0) {
                                    Badge(containerColor = BrandLiveRed) {
                                        Text(
                                            text = unreadNotifications.coerceAtMost(99).toString(),
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (unreadNotifications > 0) Icons.Default.Notifications else Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }

                    val hubSelected = feedSegment == FeedSectionPage.MESSAGES_HUB.index
                    IconButton(
                        onClick = {
                            if (hubSelected) {
                                scope.launch { pagerState.animateScrollToPage(FeedSectionPage.FOR_YOU.index) }
                            } else {
                                scope.launch { pagerState.animateScrollToPage(FeedSectionPage.MESSAGES_HUB.index) }
                            }
                        },
                        modifier = Modifier.testTag("home_dm_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadDms > 0) {
                                    Badge(containerColor = BrandLiveRed) {
                                        Text(
                                            text = unreadDms.coerceAtMost(99).toString(),
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MailOutline,
                                contentDescription = "Inbox and Circles",
                                tint = if (hubSelected) com.example.ui.theme.AmplifyIceBlue else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
            com.example.ui.theme.GlassThinSeparator()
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
                                    0 to if (unreadDms > 0) "Inbox ($unreadDms)" else "Inbox",
                                    1 to "Circles (${communities.size})"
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
                            // Compact Flashes Strip (52dp circular avatars, 7dp spacing, My Flash first)
                            item(key = "story_tray") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.background)
                                ) {
                                    val defaultPreviewFlashes = remember(storyDirectory) {
                                        storyDirectory
                                    }
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        item(key = "your_story") {
                                            val latestActive = activeStories.firstOrNull()
                                            FlashAvatar(
                                                label = "My Flash",
                                                mediaKey = profile.avatarPreset.ifBlank { null },
                                                initials = profile.displayName.take(2).ifBlank { "FG" },
                                                isOwnSlot = true,
                                                hasActiveFlash = latestActive != null,
                                                viewed = false,
                                                size = 52.dp,
                                                onClick = {
                                                    if (latestActive != null) onOpenOwnStory(latestActive) else onOpenCreateStory()
                                                },
                                                onAddClick = onOpenCreateStory,
                                                testTag = "your_story_item"
                                            )
                                        }

                                        items(defaultPreviewFlashes, key = { "story_${it.id}" }) { persona ->
                                            val shortName = persona.name.substringBefore(" ").ifBlank { persona.handle }
                                            FlashAvatar(
                                                label = shortName,
                                                mediaKey = AvatarCatalog.avatarKeyForPersona(persona.id, persona.name, persona.niche),
                                                initials = persona.initials,
                                                avatarColorHex = persona.avatarColorHex,
                                                isOwnSlot = false,
                                                hasActiveFlash = true,
                                                viewed = false,
                                                size = 52.dp,
                                                onClick = { onOpenPersonaStory(persona) },
                                                testTag = "story_${persona.id}"
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    )
                                }
                            }

                            // Compact starter strip when player has 0 Moments
                            if (isForYou && posts.isEmpty()) {
                                item(key = "first_post_banner") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.background)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Share your first Moment",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                                Text(
                                                    text = "Post a Moment, Motion, Flash, or go On Air",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextButton(
                                                    onClick = onOpenGoLive,
                                                    modifier = Modifier.testTag("home_first_go_live_button")
                                                ) {
                                                    Text("On Air", color = BrandLiveRed, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                                }
                                                com.example.ui.theme.GlassButton(
                                                    text = "Create",
                                                    onClick = onOpenCreatePost,
                                                    testTag = "home_create_first_post_button"
                                                )
                                            }
                                        }
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                        )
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

                            // Pending Incoming Collab Invites for Active Profile (Accept / Decline)
                            if (isForYou && pendingIncomingCollabs.isNotEmpty()) {
                                items(pendingIncomingCollabs, key = { "home_pending_collab_${it.id}" }) { collabPost ->
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        border = BorderStroke(1.2.dp, BrandApertureMagenta.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                            .testTag("home_pending_collab_card_${collabPost.id}")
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
                                                        text = collabPost.caption.ifBlank { "${collabPost.mediaType} collaboration request" },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                                        .testTag("home_accept_collab_${collabPost.id}")
                                                ) {
                                                    Text("Accept Collab", color = Color.White, fontWeight = FontWeight.Bold)
                                                }
                                                OutlinedButton(
                                                    onClick = { onRespondCollabPost(collabPost.id, false) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("home_decline_collab_${collabPost.id}")
                                                ) {
                                                    Text("Decline", fontWeight = FontWeight.Bold)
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
                    text = "Quality Score: ${selectedDetail.qualityScore}/100 • Published ${if (selectedDetail.createdAt != null) formatRelativeTime(selectedDetail.createdAt) else formatRelativeTime(selectedDetail.publishedEpochMs)}",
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
            .padding(top = 4.dp)
            .then(if (testTagName.isNotBlank()) Modifier.testTag(testTagName) else Modifier)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 48.dp else 0.dp)
                .height(1.5.dp)
                .background(if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent)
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
    var sparkBurstNonce by remember(post.id) { mutableIntStateOf(0) }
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

    val isOwnerOfPost = com.example.engine.ProfileIsolationEngine.belongsToActiveProfile(
        post.profileId,
        profile.activeProfileId
    )
    val ownerDisplayName = post.authorDisplayName.ifBlank { profile.displayName }
    val ownerHandle = post.authorHandle.ifBlank { profile.username }
    val postFrameId = remember(
        profile.equippedProfileFrameId,
        profile.subscriptionTier,
        profile.isPremium,
        profile.premiumSubscriptionStatus,
        profile.premiumExpiresAtEpochMs
    ) {
        com.example.ui.frames.ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(profile)
    }
    var captionExpanded by remember(post.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Instagram Post Header (Avatar + Handle + Location/Collab + Overflow)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                com.example.ui.frames.AnimatedProfileAvatar(
                    initials = ownerDisplayName.take(2).ifBlank { "FG" },
                    mediaKey = profile.avatarPreset,
                    size = 34.dp,
                    frameId = postFrameId,
                    customTintHex = profile.profileFrameColor,
                    animationSpeed = profile.profileFrameAnimationSpeed,
                    animationIntensity = profile.profileFrameAnimationIntensity,
                    renderMode = com.example.ui.frames.FrameRenderMode.SIMPLIFIED
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when {
                                post.collaboratorHandle.isNotBlank() && post.collaboratorStatus == "ACCEPTED" ->
                                    "$ownerHandle and ${post.collaboratorHandle}"
                                else -> ownerHandle
                            },
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (profile.verifiedBadge && isOwnerOfPost) {
                            Spacer(Modifier.width(4.dp))
                            VerifiedBadgeIcon(tier = profile.creatorBadgeTier, size = 13.dp)
                        }
                    }
                    val subtitle = buildString {
                        if (post.sponsoredBrand.isNotBlank()) {
                            append("Paid partnership with ${post.sponsoredBrand}")
                        } else if (post.collaboratorHandle.isNotBlank() && post.collaboratorStatus != "ACCEPTED") {
                            append("Collab invite sent to @${post.collaboratorHandle}")
                        } else if (post.location.isNotBlank()) {
                            append(post.location)
                        } else if (isPromoted) {
                            append("Sponsored")
                        }
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("delete_post_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Post options",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (isOwnerOfPost) {
                        DropdownMenuItem(
                            text = { Text(if (isPromoted) "Promotion Active" else "Promote with Coins", fontWeight = FontWeight.Bold) },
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
                    }
                    DropdownMenuItem(
                        text = { Text("Post Insights") },
                        onClick = {
                            menuExpanded = false
                            onOpenDetail()
                        }
                    )
                    if (isOwnerOfPost) {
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
            }
        }

        // 2. Full-Bleed Edge-to-Edge Media (Photo / Carousel / Inline Reel)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (post.mediaType == "REEL") 0.8f else 0.96f)
                .clipToBounds()
                .pointerInput(post.id, post.likedByPlayer, isPlayableVideo, isVideoActive) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (!post.likedByPlayer) onLike()
                            sparkBurstNonce += 1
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

            // Multi-image/video carousel 1/N indicator badge
            if (carouselSlides.size > 1) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC121212),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1}/${carouselSlides.size}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Compact Bottom-Left Status Pills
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
                    Surface(color = BrandLiveRed, shape = RoundedCornerShape(50)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                            Text("VIRAL", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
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

            // Double-Tap Heart Burst Overlay
            com.example.ui.motion.DoubleTapHeartBurstOverlay(
                triggerNonce = sparkBurstNonce,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // 3. Exclusive FameGram Optical Liquid Glass Reaction Bar (Spark • Echo • Amplify | Vault)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SparkReaction(
                    active = post.likedByPlayer,
                    count = post.likesCount,
                    onClick = onLike,
                    testTag = "like_post_${post.id}"
                )
                EchoReaction(
                    count = post.commentsCount,
                    onClick = onCommentClick,
                    testTag = "comment_post_${post.id}"
                )
                AmplifyReaction(
                    count = post.sharesCount,
                    onClick = onShare,
                    testTag = "share_post_${post.id}"
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(Color.White.copy(alpha = 0.16f))
                )
                VaultReaction(
                    saved = post.savedByPlayer,
                    onClick = onSave,
                    testTag = "save_post_${post.id}"
                )
            }
        }

        // 4. Minimal Moment Footer: Sparks + Views, Inline Caption, Echoes, Timestamp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiveRollingNumberCounter(
                        value = post.likesCount,
                        compact = post.likesCount >= 10_000L,
                        suffix = if (post.likesCount == 1L) " Spark" else " Sparks",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        showGrowthDelta = true
                    )
                    if (post.viewsCount > 0L) {
                        LiveRollingNumberCounter(
                            value = post.viewsCount,
                            compact = true,
                            prefix = "• ",
                            suffix = " reach",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                if (isOwnerOfPost) {
                    Surface(
                        onClick = onPromote,
                        shape = RoundedCornerShape(50),
                        color = if (isPromoted) BrandAmber.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            1.dp,
                            if (isPromoted) BrandAmber.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.testTag("promote_post_chip_${post.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = "Promote Moment with Coins",
                                tint = if (isPromoted) BrandAmber else Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isPromoted) "Boosted" else "Promote",
                                color = if (isPromoted) BrandAmber else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (post.caption.isNotBlank()) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(ownerHandle)
                            append(" ")
                        }
                        append(post.caption)
                    },
                    maxLines = if (captionExpanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.clickable { captionExpanded = !captionExpanded }
                )
                if (!captionExpanded && post.caption.length > 90) {
                    Text(
                        text = "more",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { captionExpanded = true }
                    )
                }
            }

            if (post.hashtags.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(post.hashtags) { tag ->
                        val cleanTag = if (tag.startsWith("#")) tag else "#$tag"
                        Text(
                            text = cleanTag,
                            color = BrandInstagramBlue,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable { onOpenHashtag(cleanTag) }
                        )
                    }
                }
            }

            if (post.commentsCount > 0L) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable(onClick = onCommentClick)
                        .padding(vertical = 1.dp)
                ) {
                    LiveRollingNumberCounter(
                        value = post.commentsCount,
                        compact = true,
                        prefix = "View all ",
                        suffix = " comments",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            val metaLine = buildList {
                add(if (post.createdAt != null) formatRelativeTime(post.createdAt) else formatRelativeTime(post.publishedEpochMs))
                if (post.taggedUsers.isNotEmpty()) add("With ${post.taggedUsers.joinToString(", ")}")
            }.joinToString(" • ")
            Text(
                text = metaLine,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }

        // 5. Crisp Instagram hairline divider
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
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
    val likes = persona.samplePostLikes + if (isLiked) 1L else 0L
    val commentEstimate = (persona.samplePostLikes / 40L).coerceAtLeast(18L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Instagram Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenProfile)
            ) {
                CreatorAvatar(
                    initials = persona.initials,
                    colorHex = persona.avatarColorHex,
                    accentHex = persona.accentColorHex,
                    mediaKey = resolvedAvatarKey,
                    size = 34.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = persona.handle,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (persona.verifiedSimulated) {
                            Spacer(Modifier.width(4.dp))
                            VerifiedBadgeIcon(size = 13.dp)
                        }
                    }
                    Text(
                        text = "AI Creator • ${persona.niche}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onToggleFollow,
                    modifier = Modifier.testTag("feed_follow_${persona.id}")
                ) {
                    Text(
                        text = if (isFollowing) "Connected" else "Connect",
                        color = if (isFollowing) MaterialTheme.colorScheme.onSurfaceVariant else com.example.ui.theme.AmplifyIceBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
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
        }

        // 2. Edge-to-Edge Media
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.98f)
                .clickable(onClick = onOpenProfile)
        ) {
            MediaArtwork(
                mediaKey = resolvedArtworkKey,
                contentDescription = persona.samplePostCaption,
                modifier = Modifier.fillMaxSize()
            )
            FictionalSimulationBadge(
                text = persona.role.label,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            )
        }

        // 3. Exclusive FameGram Optical Liquid Glass Reaction Bar (Spark • Echo • Amplify | Vault)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SparkReaction(
                    active = isLiked,
                    count = likes,
                    onClick = onToggleLike,
                    testTag = "like_dir_${persona.id}"
                )
                EchoReaction(
                    count = commentEstimate,
                    onClick = onOpenProfile,
                    testTag = "comment_dir_${persona.id}"
                )
                AmplifyReaction(
                    count = (likes / 8L).coerceAtLeast(1L),
                    onClick = onOpenProfile,
                    testTag = "amplify_dir_${persona.id}"
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(Color.White.copy(alpha = 0.16f))
                )
                VaultReaction(
                    saved = isSaved,
                    onClick = onToggleSave,
                    testTag = "save_dir_${persona.id}"
                )
            }
        }

        // 4. Footer: Bold Sparks, Inline Caption, Echoes Link
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            LiveRollingNumberCounter(
                value = likes,
                compact = likes >= 10_000L,
                suffix = " Sparks",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onBackground,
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
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "View all ${formatCompactCount(commentEstimate)} Echoes",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(onClick = onOpenProfile)
            )
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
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

    val totalLikes = post.likesCount + if (isLiked) 1L else 0L
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .testTag("ai_feed_post_${post.id}")
    ) {
        // 1. Instagram Author Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 6.dp),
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
                    size = 34.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = persona.handle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (persona.verifiedSimulated) {
                            VerifiedBadgeIcon(size = 13.dp)
                        }
                    }
                    Text(
                        text = buildString {
                            append("AI Creator • ${post.publishedAgeHours}h")
                            if (post.recommendationReason.isNotBlank()) {
                                append(" • ${post.recommendationReason}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onToggleFollow) {
                    Text(
                        text = if (isFollowing) "Following" else "Follow",
                        color = if (isFollowing) MaterialTheme.colorScheme.onSurfaceVariant else BrandInstagramBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onNotInterested) {
                    Icon(
                        imageVector = Icons.Default.ThumbDownOffAlt,
                        contentDescription = "Not interested",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // 2. Full-Bleed Media Area (Playable Reel or Photo)
        if (isReel) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.82f)
                    .clipToBounds()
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
                        .clipToBounds()
                        .testTag("ai_reel_player_${post.id}")
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Reel",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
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
                    .aspectRatio(1.0f)
            )
        }

        // 3. Exclusive FameGram Optical Liquid Glass Reaction Bar (Spark • Echo • Amplify | Vault)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SparkReaction(
                    active = isLiked,
                    count = totalLikes,
                    onClick = onToggleLike,
                    testTag = "like_ai_post_${post.id}"
                )
                EchoReaction(
                    count = post.commentsCount,
                    onClick = onOpenProfile,
                    testTag = "echo_ai_post_${post.id}"
                )
                AmplifyReaction(
                    count = (totalLikes / 10L).coerceAtLeast(1L),
                    onClick = onOpenProfile,
                    testTag = "amplify_ai_post_${post.id}"
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(Color.White.copy(alpha = 0.16f))
                )
                VaultReaction(
                    saved = isSaved,
                    onClick = onToggleSave,
                    testTag = "vault_ai_post_${post.id}"
                )
            }
        }

        // 4. Footer: Bold Sparks, Inline Caption, Hashtags, Echoes Link
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            LiveRollingNumberCounter(
                value = totalLikes,
                compact = totalLikes >= 10_000L,
                suffix = " Sparks",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(persona.handle)
                        append(" ")
                    }
                    append(post.caption)
                },
                style = if (isTextOnly) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (post.hashtags.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(post.hashtags) { tag ->
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandInstagramBlue,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable { onOpenHashtag(tag) }
                        )
                    }
                }
            }
            if (post.commentsCount > 0L) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onOpenProfile)
                ) {
                    LiveRollingNumberCounter(
                        value = post.commentsCount,
                        compact = true,
                        prefix = "View all ",
                        suffix = " comments",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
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

