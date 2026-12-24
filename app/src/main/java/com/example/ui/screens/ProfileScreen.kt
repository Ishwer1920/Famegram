package com.example.ui.screens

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.SwitchAccount
import com.example.core.formatCompactCount
import com.example.core.formatRelativeTime
import com.example.engine.CelebrityCatalog
import com.example.engine.CollaboratorAccessEngine
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.SubscriptionTier
import com.example.engine.ViralGameplayEngine
import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.CreatorStory
import com.example.data.FlashHighlightItem
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.FlashHighlightEditorDialog
import com.example.ui.components.MediaArtwork
import com.example.ui.components.NewHighlightSquircleTile
import com.example.ui.components.SquircleHighlightTile
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.frames.AnimatedProfileAvatar
import com.example.ui.frames.FrameRenderMode
import com.example.ui.frames.ProfileFrameEntitlementManager
import com.example.ui.motion.AnimatedVerificationBadge
import com.example.ui.motion.LiveRollingNumberCounter
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandApertureMagenta
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandRoyalPurple
import com.example.ui.theme.BrandStarGold
import com.example.ui.theme.BrandSunsetCoral
import com.example.ui.theme.profileThemeGradient

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: PlayerProfile,
    posts: List<CreatorPost>,
    stories: List<CreatorStory>,
    savedDirectoryPostIds: Set<String> = emptySet(),
    communities: List<Community> = emptyList(),
    onOpenFollowers: (initialTab: Int) -> Unit,
    onOpenEditProfile: (startPreview: Boolean) -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPremium: () -> Unit = {},
    onOpenStory: (CreatorStory) -> Unit,
    onOpenPersonaProfile: (DirectoryPersona) -> Unit = {},
    onDeletePost: (CreatorPost) -> Unit = {},
    onOpenGoLive: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
    onOpenVerification: () -> Unit = {},
    onOpenCommunity: (String) -> Unit = {},
    onOpenCategoryTag: (String) -> Unit = {},
    onFlexMilestone: (String) -> Unit = {},
    onPromotePost: (CreatorPost) -> Unit = {},
    creatorProfiles: List<CreatorProfileSlot> = emptyList(),
    onSwitchProfile: (String) -> Unit = {},
    onOpenManageProfiles: () -> Unit = {},
    onSwitchGoogleAccount: () -> Unit = {},
    onOpenFrameStudio: () -> Unit = {},
    onOpenCreateTab: (Int) -> Unit = {},
    onOpenBusiness: () -> Unit = {},
    onOpenCreatorHub: () -> Unit = {},
    creatorLevel: Int = 1,
    auraScore: Int = 55,
    energy: Int = 100,
    isHubVerified: Boolean = false,
    highlights: List<FlashHighlightItem> = emptyList(),
    onSaveHighlight: (FlashHighlightItem) -> Unit = {},
    onDeleteHighlight: (FlashHighlightItem) -> Unit = {},
    onOpenHighlight: (FlashHighlightItem) -> Unit = {}
) {
    var selectedGridTab by remember { mutableIntStateOf(0) } // 0=Moments, 1=Motion, 2=Flashes, 3=Vault
    var detailPost by remember { mutableStateOf<CreatorPost?>(null) }
    var showAccountSwitcherSheet by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showHighlightEditor by remember { mutableStateOf(false) }
    var editingHighlight by remember { mutableStateOf<FlashHighlightItem?>(null) }
    var preselectedFlash by remember { mutableStateOf<CreatorStory?>(null) }

    val displayedPosts = remember(posts, selectedGridTab) {
        when (selectedGridTab) {
            1 -> posts.filter { it.mediaType == "REEL" || it.mediaType == "VIDEO" }
            3 -> posts.filter { it.savedByPlayer }
            else -> posts
        }
    }

    val myCommunities = remember(communities, profile.userId, profile.joinedCommunityIds) {
        communities.filter { it.ownerUserId == profile.userId || it.id in profile.joinedCommunityIds }
    }

    val categoryTags = remember(profile.category, profile.interests) {
        buildList {
            if (profile.category.isNotBlank()) add(profile.category)
            addAll(profile.interests.take(3))
            if (size < 3) {
                listOf("GAMING", "LIFESTYLE", "COLLABORATION").forEach { fallback ->
                    if (none { it.equals(fallback, ignoreCase = true) }) add(fallback)
                }
            }
        }.map { it.trim().uppercase() }.distinct().take(5)
    }

    val allSavedDirectoryIds = remember(profile.savedDirectoryPostIds, savedDirectoryPostIds) {
        (profile.savedDirectoryPostIds + savedDirectoryPostIds).distinct()
    }
    val savedPersonas = remember(allSavedDirectoryIds) {
        allSavedDirectoryIds.mapNotNull { CelebrityCatalog.findById(it) }
    }

    val highlightedStories = remember(stories) {
        stories.filter { it.highlightTitle.isNotBlank() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        // Approved Black Liquid Glass Persona Header (symmetrical 3-column layout on pure #000000)
        item(key = "profile_cover_header") {
            val hasActiveStory = stories.any { it.expiresAtEpochMs > System.currentTimeMillis() }
            val effectiveFrameId = remember(
                profile.equippedProfileFrameId,
                profile.subscriptionTier,
                profile.isPremium,
                profile.premiumSubscriptionStatus,
                profile.premiumExpiresAtEpochMs
            ) {
                ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(profile)
            }
            val profileInitials = remember(profile.displayName, profile.username) {
                profile.displayName
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }
                    .ifBlank { profile.username.take(2).uppercase() }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Bar: FameGram wordmark left | Business Hub (Persona-only!) + Settings right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "FameGram",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.8).sp,
                        modifier = Modifier.testTag("profile_username_label")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Creator Hub icon — sleek top-right gateway right beside Business Hub
                        IconButton(
                            onClick = onOpenCreatorHub,
                            modifier = Modifier.testTag("profile_creator_hub_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Creator Hub (Lv $creatorLevel)",
                                tint = BrandGold,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        // Business Hub icon — top-right of Persona screen ONLY
                        IconButton(
                            onClick = onOpenBusiness,
                            modifier = Modifier.testTag("profile_business_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkOutline,
                                contentDescription = "Business Hub & Empire",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("profile_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                }

                // Symmetrical 3-Column Hero Row (no glass cards behind stats or header)
                // LEFT: Connections | CENTER: Circular Persona photo + frame | RIGHT: Moments
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        InstagramStatColumn(
                            count = profile.followerCount,
                            label = "Connections",
                            tag = "profile_followers_stat",
                            showGrowthDelta = true,
                            onClick = { onOpenFollowers(0) }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clickable {
                                val activeStory = stories.firstOrNull { it.expiresAtEpochMs > System.currentTimeMillis() }
                                if (activeStory != null) onOpenStory(activeStory)
                                else onOpenFrameStudio()
                            }
                            .testTag("profile_avatar_tile"),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedProfileAvatar(
                            initials = profileInitials,
                            mediaKey = profile.avatarPreset.ifBlank { com.example.engine.AvatarCatalog.DEFAULT_AVATAR_KEY },
                            size = 104.dp,
                            frameId = effectiveFrameId,
                            customTintHex = profile.profileFrameColor,
                            animationSpeed = profile.profileFrameAnimationSpeed,
                            animationIntensity = profile.profileFrameAnimationIntensity,
                            renderMode = FrameRenderMode.FULL,
                            hasUnreadStory = hasActiveStory,
                            modifier = Modifier.testTag("profile_circular_animated_avatar")
                        )
                        if (profile.isPremium) {
                            Surface(
                                shape = CircleShape,
                                color = BrandGold,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = (-4).dp, y = (-4).dp)
                                    .size(22.dp)
                                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = "Pro Member",
                                        tint = Color(0xFF1A1002),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        InstagramStatColumn(
                            count = posts.size.toLong(),
                            label = "Moments",
                            tag = "profile_posts_stat",
                            onClick = { selectedGridTab = 0 }
                        )
                    }
                }

                // Persona Identity Block (left-aligned cleanly matching approved reference)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = profile.username.ifBlank { profile.displayName },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (profile.verifiedBadge || isHubVerified) {
                            AnimatedVerificationBadge(size = 17.dp)
                        }
                    }
                    if (profile.displayName.isNotBlank() && !profile.displayName.equals(profile.username, ignoreCase = true)) {
                        Text(
                            text = "${profile.displayName}  •  ${profile.category.ifBlank { "Creator" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                            fontWeight = FontWeight.Medium
                        )
                    } else if (profile.category.isNotBlank()) {
                        Text(
                            text = profile.category,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (profile.bio.isNotBlank()) {
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (profile.userId.isNotBlank()) {
                        val shortId = remember(profile.userId) {
                            val digits = kotlin.math.abs(profile.userId.hashCode()) % 900_000 + 100_000
                            "FG-$digits"
                        }
                        Text(
                            text = "ID $shortId  •  Tap avatar for Frames",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .clickable { onOpenFrameStudio() }
                                .testTag("profile_creator_id_text")
                        )
                    }
                    if (profile.website.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = profile.website,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Two Principal Dark Liquid Glass Buttons: Edit Persona | Insights
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.ui.theme.GlassButton(
                        text = "Edit Persona",
                        leadingIcon = Icons.Default.Edit,
                        onClick = { onOpenEditProfile(false) },
                        modifier = Modifier.weight(1f),
                        testTag = "profile_edit_button"
                    )
                    com.example.ui.theme.GlassButton(
                        text = "Insights",
                        leadingIcon = Icons.Rounded.Insights,
                        onClick = onOpenDashboard,
                        modifier = Modifier.weight(1f),
                        testTag = "profile_analytics_button"
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                // Linked Community Pill (compact Instagram link banner style)
                if (profile.bioCommunityId.isNotBlank()) {
                    val linkedComm = remember(communities, profile.bioCommunityId) {
                        communities.firstOrNull { it.id == profile.bioCommunityId }
                    }
                    val bioCommName = linkedComm?.name?.ifBlank { profile.bioCommunityName }
                        ?: profile.bioCommunityName.ifBlank { "Creator Community" }
                    val bioMembersLabel = linkedComm?.let {
                        "${formatCompactCount(it.reconciledMemberCount)} members • ${it.category}"
                    } ?: "Tap to view community"

                    Surface(
                        onClick = { onOpenCommunity(profile.bioCommunityId) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_join_community_cta")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (linkedComm != null && linkedComm.coverPreset.isNotBlank()) {
                                    MediaArtwork(
                                        mediaKey = linkedComm.coverPreset,
                                        contentDescription = bioCommName,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bioCommName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = bioMembersLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "View",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Squircle Flash Highlights Row — always displayed directly ABOVE the Moments / Motion / Flashes / Vault tab bar
        item(key = "profile_highlights") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "add_new_highlight") {
                    NewHighlightSquircleTile(
                        size = 64.dp,
                        onClick = {
                            editingHighlight = null
                            preselectedFlash = stories.firstOrNull()
                            showHighlightEditor = true
                        }
                    )
                }
                items(highlights, key = { it.id }) { hl ->
                    SquircleHighlightTile(
                        title = hl.title,
                        coverType = hl.coverType,
                        mediaKey = hl.mediaKey,
                        monogramText = hl.monogramText,
                        gradientIndex = hl.gradientIndex,
                        size = 64.dp,
                        testTag = "profile_highlight_${hl.id}",
                        onClick = {
                            val linked = stories.firstOrNull { it.id == hl.linkedStoryId }
                            if (linked != null) {
                                onOpenHighlight(hl)
                                onOpenStory(linked)
                            } else {
                                editingHighlight = hl
                                preselectedFlash = null
                                showHighlightEditor = true
                            }
                        }
                    )
                }
                // Include legacy pinned story highlights that haven't been saved into custom FlashHighlightItem yet
                val linkedIds = highlights.mapNotNull { it.linkedStoryId.takeIf { s -> s.isNotBlank() } }.toSet()
                val unmigrated = highlightedStories.filter { it.id !in linkedIds }
                items(unmigrated, key = { "legacy_${it.id}" }) { story ->
                    SquircleHighlightTile(
                        title = story.highlightTitle,
                        coverType = if (story.mediaKey.isNotBlank()) "IMAGE" else "MONOGRAM",
                        mediaKey = story.mediaKey,
                        monogramText = story.highlightTitle.take(3),
                        gradientIndex = kotlin.math.abs(story.id.hashCode()) % 6,
                        size = 64.dp,
                        onClick = { onOpenStory(story) }
                    )
                }
            }
        }

        // Icon-Based Media Tabs: Moments | Motion | Flashes | Vault
        item(key = "profile_tabs") {
            TabRow(
                selectedTabIndex = selectedGridTab,
                containerColor = Color.Transparent,
                divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) },
                indicator = { tabPositions ->
                    if (selectedGridTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedGridTab]),
                            height = 2.dp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            ) {
                val tabItems = listOf(
                    Triple("posts", "Moments", Icons.Default.GridView),
                    Triple("reels", "Motion", Icons.Default.Movie),
                    Triple("flashes", "Flashes", Icons.Default.AutoAwesome),
                    Triple("saved", "Vault", Icons.Default.Bookmark)
                )
                tabItems.forEachIndexed { idx, (tagKey, desc, icon) ->
                    val isSelected = selectedGridTab == idx
                    Tab(
                        selected = isSelected,
                        onClick = { selectedGridTab = idx },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = desc,
                                tint = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        modifier = Modifier.testTag("profile_tab_$tagKey")
                    )
                }
            }
        }

        // Flashes Tab (save any Flash into a squircle Highlight with Image or Blur Word cover)
        if (selectedGridTab == 2) {
            if (highlights.isNotEmpty()) {
                item(key = "flashes_highlights_manage_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Saved Highlights (${highlights.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Tap Edit to customize",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(highlights, key = { "hl_manage_${it.id}" }) { hl ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SquircleHighlightTile(
                                title = "",
                                coverType = hl.coverType,
                                mediaKey = hl.mediaKey,
                                monogramText = hl.monogramText,
                                gradientIndex = hl.gradientIndex,
                                size = 46.dp,
                                onClick = {
                                    editingHighlight = hl
                                    preselectedFlash = null
                                    showHighlightEditor = true
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(hl.title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = if (hl.coverType == "IMAGE") "Image cover" else "Blur word • ${hl.monogramText}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    editingHighlight = hl
                                    preselectedFlash = null
                                    showHighlightEditor = true
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("edit_highlight_${hl.id}")
                            ) {
                                Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            if (stories.isEmpty()) {
                item(key = "empty_flashes") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No Flashes Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            text = "Share a Flash and save it here as a squircle Highlight with a photo or blurred word cover.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { onOpenCreateTab(2) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp).testTag("flashes_create_button")
                        ) {
                            Text("Create a Flash", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                item(key = "flashes_list_header") {
                    Text(
                        text = "Your Flashes (${stories.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(stories, key = { "flash_item_${it.id}" }) { story ->
                    Surface(
                        onClick = { onOpenStory(story) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            ) {
                                MediaArtwork(
                                    mediaKey = story.mediaKey,
                                    contentDescription = story.overlayText.ifBlank { "Flash" },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = story.overlayText.ifBlank { story.highlightTitle.ifBlank { "Flash Moment" } },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${formatCompactCount(story.viewsCount)} views • ${formatRelativeTime(story.publishedEpochMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    editingHighlight = null
                                    preselectedFlash = story
                                    showHighlightEditor = true
                                },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("save_flash_highlight_${story.id}")
                            ) {
                                Text("Highlight", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            // Saved Tab: also include bookmarked celebrity/creator posts
            if (selectedGridTab == 3 && savedPersonas.isNotEmpty()) {
                item(key = "saved_directory_section") {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Saved From Community (${savedPersonas.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(savedPersonas, key = { it.id }) { p ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 130.dp, height = 165.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenPersonaProfile(p) }
                                ) {
                                    MediaArtwork(
                                        mediaKey = p.samplePostMediaKey,
                                        contentDescription = p.samplePostCaption,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    0.4f to Color.Transparent,
                                                    1f to Color(0xCC000000)
                                                )
                                            )
                                    )
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = "@${p.handle}",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = p.samplePostCaption,
                                            color = Color(0xFFDCD8E6),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Crisp 3-Column Editorial Media Grid
            if (displayedPosts.isEmpty() && !(selectedGridTab == 3 && savedPersonas.isNotEmpty())) {
                item(key = "empty_grid") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when (selectedGridTab) {
                                1 -> "No Motion Videos Yet"
                                3 -> "Your Vault Is Empty"
                                else -> "Share Your First Moment"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap the + button below to publish Moments, Motion videos, Flashes, or go On Air.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (displayedPosts.isNotEmpty()) {
                val columns = 3
                val rows = displayedPosts.chunked(columns)
                items(rows.size, key = { "grid_row_$it" }) { rowIndex ->
                    val rowPosts = rows[rowIndex]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 1.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        rowPosts.forEach { post ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.92f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { detailPost = post }
                                    .testTag("profile_post_tile_${post.id}")
                            ) {
                                MediaArtwork(
                                    mediaKey = post.mediaKey,
                                    contentDescription = post.caption,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (post.mediaType == "REEL" || post.mediaType == "VIDEO") {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x99000000)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "Reel",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Surface(
                                    color = Color(0x99000000),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(5.dp)
                                ) {
                                    Text(
                                        text = if (post.mediaType == "REEL") "▶ ${formatCompactCount(post.viewsCount)}" else "⚡ ${formatCompactCount(post.likesCount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        repeat(columns - rowPosts.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    // Tappable Post Detail Modal
    detailPost?.let { post ->
        ModalBottomSheet(onDismissRequest = { detailPost = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (post.mediaType == "REEL") "Published Reel" else "Published Post",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${formatRelativeTime(post.createdAt)} • Quality ${post.qualityScore}/100",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            onDeletePost(post)
                            detailPost = null
                        }
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete post", tint = BrandCoral)
                    }
                }
                MediaArtwork(
                    mediaKey = post.mediaKey,
                    contentDescription = post.caption,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
                Text(post.caption, style = MaterialTheme.typography.bodyMedium)
                if (post.hashtags.isNotEmpty()) {
                    Text(
                        text = post.hashtags.joinToString(" "),
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandAmber
                    )
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    PostMiniMetric("Likes", formatCompactCount(post.likesCount))
                    PostMiniMetric("Comments", formatCompactCount(post.commentsCount))
                    PostMiniMetric("Shares", formatCompactCount(post.sharesCount))
                    PostMiniMetric("Saves", formatCompactCount(post.savesCount))
                    PostMiniMetric("Views", formatCompactCount(post.viewsCount))
                }
                if (post.promotedProfileHandle.isNotBlank() && post.promotedProfileId.isNotBlank()) {
                    Surface(
                        onClick = {
                            detailPost = null
                            onSwitchProfile(post.promotedProfileId)
                        },
                        color = BrandApertureMagenta.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BrandApertureMagenta.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_detail_promoted_profile_btn")
                    ) {
                        Text(
                            text = "Promoting Profile: @${post.promotedProfileHandle} • Tap to Switch",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrandApertureMagenta,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                if (post.userId.isBlank() || post.userId == profile.userId) {
                    Button(
                        onClick = {
                            detailPost = null
                            onPromotePost(post)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandAmber),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_promote_post_btn")
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = Color(0xFF1A1002), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (post.mediaType == "REEL") "Promote Reel (Boost Discovery)" else "Promote Post (Boost Discovery)",
                            color = Color(0xFF1A1002),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    // Instagram-Style Quick Account & Multi-Profile Switcher Bottom Sheet (Phase 3)
    if (showAccountSwitcherSheet) {
        val activeTier = remember(profile) { QuotaAndLoyaltyEngine.resolveActiveTier(profile) }
        val maxProfiles = remember(activeTier) { QuotaAndLoyaltyEngine.maxProfilesForTier(activeTier) }
        val effectiveSlots = remember(creatorProfiles, profile) {
            if (creatorProfiles.isEmpty()) {
                listOf(
                    CreatorProfileSlot(
                        id = profile.activeProfileId.ifBlank { "primary" },
                        userId = profile.userId,
                        username = profile.username,
                        displayName = profile.displayName,
                        bio = profile.bio,
                        category = profile.category,
                        avatarPreset = profile.avatarPreset,
                        followerCount = profile.followerCount,
                        coins = profile.coins,
                        isPrimary = true,
                        isCelebrityProfile = profile.isCelebrityProfile,
                        celebrityPersonaId = profile.celebrityPersonaId,
                        celebrityTrialStartedAtEpochMs = profile.celebrityTrialStartedAtEpochMs
                    )
                )
            } else {
                creatorProfiles
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showAccountSwitcherSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .testTag("profile_quick_switcher_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Switch Creator Profile",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${effectiveSlots.size} of $maxProfiles profiles • ${activeTier.displayName} Plan",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BrandApertureMagenta.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = activeTier.badgeLabel,
                            color = BrandStarGold,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                effectiveSlots.forEach { slot ->
                    val isActive = slot.id == profile.activeProfileId.ifBlank { "primary" }
                    val collabId = remember(slot.id) { CollaboratorAccessEngine.collabIdFor(slot.id) }
                    Surface(
                        onClick = {
                            showAccountSwitcherSheet = false
                            if (!isActive) {
                                onSwitchProfile(slot.id)
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isActive) BrandApertureMagenta.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) BrandSunsetCoral else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_switch_slot_${slot.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            com.example.ui.frames.AnimatedProfileAvatar(
                                initials = slot.displayName.take(2).ifBlank { "FG" },
                                mediaKey = slot.avatarPreset.ifBlank { "preset_studio" },
                                frameId = slot.equippedProfileFrameId.takeIf { it.isNotBlank() },
                                size = 46.dp,
                                renderMode = com.example.ui.frames.FrameRenderMode.STATIC
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slot.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${slot.username} • ${formatCompactCount(slot.followerCount)} followers • $collabId",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Active Profile",
                                    tint = BrandEmerald,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = "Switch",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BrandSunsetCoral,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            showAccountSwitcherSheet = false
                            onOpenManageProfiles()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandSunsetCoral),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_switcher_manage_profiles_btn")
                    ) {
                        Icon(
                            imageVector = if (effectiveSlots.size < maxProfiles) Icons.Default.Add else Icons.Default.ManageAccounts,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (effectiveSlots.size < maxProfiles) "Add / Manage" else "Manage Profiles",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            showAccountSwitcherSheet = false
                            onSwitchGoogleAccount()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_switcher_google_account_btn")
                    ) {
                        Icon(Icons.Default.SwitchAccount, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Switch Gmail", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Create",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                val createRows = listOf(
                    Triple("Reel", Icons.Default.Movie, "reel") to { onOpenCreateTab(1) },
                    Triple("Post", Icons.Default.GridView, "post") to { onOpenCreateTab(0) },
                    Triple("Story", Icons.Default.AutoAwesome, "story") to { onOpenCreateTab(2) },
                    Triple("Live", Icons.Default.LiveTv, "live") to { onOpenGoLive() }
                )
                createRows.forEach { (meta, action) ->
                    val (label, icon, tag) = meta
                    val isLive = tag == "live"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showCreateSheet = false
                                action()
                            }
                            .padding(vertical = 14.dp, horizontal = 4.dp)
                            .testTag("profile_create_sheet_$tag"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (isLive) com.example.ui.theme.BrandLiveRed else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isLive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isLive) com.example.ui.theme.BrandLiveRed else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (!isLive) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showHighlightEditor) {
        FlashHighlightEditorDialog(
            username = profile.username,
            displayName = profile.displayName,
            availableStories = stories,
            existingHighlight = editingHighlight,
            preselectedStory = preselectedFlash,
            onDismiss = {
                showHighlightEditor = false
                editingHighlight = null
                preselectedFlash = null
            },
            onSave = { item ->
                onSaveHighlight(item)
                showHighlightEditor = false
                editingHighlight = null
                preselectedFlash = null
            },
            onDelete = { item ->
                onDeleteHighlight(item)
                showHighlightEditor = false
                editingHighlight = null
                preselectedFlash = null
            }
        )
    }
}

@Composable
private fun CoverIconCircle(
    onClick: () -> Unit,
    tag: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color(0x88141218),
        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun PostMiniMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InlineProfileCount(
    count: Long,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(tag)
    ) {
        LiveRollingNumberCounter(
            value = count,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InstagramStatColumn(
    count: Long,
    label: String,
    tag: String,
    showGrowthDelta: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag)
    ) {
        LiveRollingNumberCounter(
            value = count,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.ExtraBold,
            showGrowthDelta = showGrowthDelta
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

