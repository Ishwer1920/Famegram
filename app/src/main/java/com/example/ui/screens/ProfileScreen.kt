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
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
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
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.ViralGameplayEngine
import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.MediaArtwork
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
    onOpenFrameStudio: () -> Unit = {}
) {
    var selectedGridTab by remember { mutableIntStateOf(0) } // 0=Posts, 1=Reels, 2=Communities, 3=Saved
    var detailPost by remember { mutableStateOf<CreatorPost?>(null) }
    var showAccountSwitcherSheet by remember { mutableStateOf(false) }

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
        // Editorial Cover Banner + Bottom-Left Rounded-Square Avatar + Clean Identity (NO bulky stat cards)
        item(key = "profile_cover_header") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(194.dp)
                ) {
                    // Full-Width Cover Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    ) {
                        if (profile.coverBannerPreset.isNotBlank()) {
                            MediaArtwork(
                                mediaKey = profile.coverBannerPreset,
                                contentDescription = "Profile cover banner",
                                alignment = androidx.compose.ui.BiasAlignment(0f, ((profile.coverOffsetY.toFloat() * 2f) - 1f).coerceIn(-1f, 1f)),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(profileThemeGradient(profile.profileTheme))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color(0x550B0A0D),
                                        0.6f to Color(0x180B0A0D),
                                        1f to MaterialTheme.colorScheme.background
                                    )
                                )
                        )

                        // Floating Top Bar Controls on Cover: @username pill left, Creator's Hub + Settings top-right
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                onClick = { showAccountSwitcherSheet = true },
                                shape = RoundedCornerShape(50),
                                color = Color(0x9912111D),
                                border = BorderStroke(1.dp, Color(0x42FFFFFF)),
                                modifier = Modifier.testTag("profile_account_switcher_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "@${profile.username}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (profile.verifiedBadge) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        VerifiedBadgeIcon(tier = profile.creatorBadgeTier, size = 15.dp)
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Switch Profile or Account",
                                        tint = BrandStarGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    if (creatorProfiles.size > 1) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = BrandApertureMagenta
                                        ) {
                                            Text(
                                                text = "${creatorProfiles.size}",
                                                color = Color.White,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onOpenDashboard,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x99121522))
                                        .testTag("profile_dashboard_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Insights,
                                        contentDescription = "Creator's Hub",
                                        tint = Color.White,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x99121522))
                                        .testTag("profile_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Settings",
                                        tint = Color.White,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Perfectly Circular Overlapping Avatar with Pro/Max Animated Frame Ring (FameGram 4.0)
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
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 12.dp)
                            .clickable {
                                val activeStory = stories.firstOrNull { it.expiresAtEpochMs > System.currentTimeMillis() }
                                if (activeStory != null) onOpenStory(activeStory)
                                else onOpenFrameStudio()
                            }
                            .testTag("profile_avatar_tile")
                    ) {
                        AnimatedProfileAvatar(
                            initials = profileInitials,
                            mediaKey = profile.avatarPreset.ifBlank { "preset_studio" },
                            size = 90.dp,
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
                                    .offset(x = (-2).dp, y = (-2).dp)
                                    .size(24.dp)
                                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = "Premium Member",
                                        tint = Color(0xFF1A1002),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Editorial Left-Aligned Identity Block
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "@${profile.username}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (profile.verifiedBadge) {
                                AnimatedVerificationBadge(size = 20.dp)
                            }
                            if (profile.sandboxUnlimited) {
                                Surface(color = BrandEmerald.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "SANDBOX",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandEmerald,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${profile.category.ifBlank { "Creator" }} • ${profile.countryRegion.ifBlank { "Global" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Colorful Pastel / Tinted Clickable Category Pills
                    val pillPalette = listOf(
                        Color(0xFF10B981),
                        Color(0xFF2563EB),
                        Color(0xFF7C3AED),
                        Color(0xFFF97316),
                        Color(0xFF06B6D4)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categoryTags.indices.toList(), key = { "cat_tag_${categoryTags[it]}" }) { idx ->
                            val tag = categoryTags[idx]
                            val tint = pillPalette[idx % pillPalette.size]
                            Surface(
                                onClick = { onOpenCategoryTag(tag) },
                                shape = RoundedCornerShape(50),
                                color = tint.copy(alpha = 0.13f),
                                border = BorderStroke(1.dp, tint.copy(alpha = 0.32f)),
                                modifier = Modifier.testTag("profile_category_pill_${tag.lowercase()}")
                            ) {
                                Text(
                                    text = tag,
                                    color = tint,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Clean Inline Stats (NO bulky stat cards!)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        InlineProfileCount(
                            count = profile.followingCount,
                            label = "Following",
                            tag = "profile_following_stat",
                            onClick = { onOpenFollowers(1) }
                        )
                        Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        InlineProfileCount(
                            count = profile.followerCount,
                            label = "Followers",
                            tag = "profile_followers_stat",
                            onClick = { onOpenFollowers(0) }
                        )
                        Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        InlineProfileCount(
                            count = posts.size.toLong(),
                            label = "Posts",
                            tag = "profile_posts_stat",
                            onClick = { selectedGridTab = 0 }
                        )
                    }

                    // Compact Horizontal Row of Creator Milestone & Trophy Badges (1K, 10K, 100K, 1M, 1B, 7d Streak)
                    val plaques = remember { ViralGameplayEngine.PLAQUES }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_milestone_badges_row")
                    ) {
                        items(plaques, key = { it.id }) { plaque ->
                            val unlocked = profile.followerCount >= plaque.thresholdFollowers
                            val accent = remember(plaque.accentHex) {
                                runCatching { Color(android.graphics.Color.parseColor(plaque.accentHex)) }
                                    .getOrDefault(BrandAmber)
                            }
                            val shortBadge = when (plaque.thresholdFollowers) {
                                1_000L -> "1K"
                                10_000L -> "10K"
                                100_000L -> "100K"
                                1_000_000L -> "1M"
                                10_000_000L -> "10M"
                                100_000_000L -> "100M"
                                else -> "1B"
                            }
                            Surface(
                                onClick = { if (unlocked) onFlexMilestone(plaque.title) },
                                enabled = unlocked,
                                shape = RoundedCornerShape(12.dp),
                                color = if (unlocked) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (unlocked) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .size(width = 62.dp, height = 52.dp)
                                    .testTag("profile_badge_${plaque.id}")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = shortBadge,
                                        color = if (unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = if (unlocked) "Flex" else "Locked",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        item(key = "streak_badge") {
                            val streakDays = profile.dailyLoginStreak.coerceAtLeast(1L)
                            val streakColor = Color(0xFFF97316)
                            Surface(
                                onClick = { onFlexMilestone("${streakDays}d Creator Streak") },
                                shape = RoundedCornerShape(12.dp),
                                color = streakColor.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, streakColor.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .size(width = 74.dp, height = 52.dp)
                                    .testTag("profile_badge_streak")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${streakDays}d 🔥",
                                        color = streakColor,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "Streak",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Bio & Clickable Link
                    if (profile.bio.isNotBlank()) {
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (profile.website.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Default.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = profile.website,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Full-Width Pill CTA Row: Edit Profile + Public Preview + Join Community
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onOpenEditProfile(false) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onSurface,
                                contentColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("profile_edit_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Profile", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenFrameStudio,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("profile_frame_studio_button")
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = "Profile Frame Studio",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Frames", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onOpenEditProfile(true) },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("profile_preview_button")
                        ) {
                            Icon(
                                Icons.Default.Visibility,
                                contentDescription = "Public Profile Preview",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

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
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_join_community_cta")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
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
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "JOIN MY COMMUNITY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = bioCommName,
                                        style = MaterialTheme.typography.bodyMedium,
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
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "Join Now",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Story Highlights Row
        if (highlightedStories.isNotEmpty()) {
            item(key = "profile_highlights") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(highlightedStories, key = { it.id }) { story ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(68.dp)
                                .clickable { onOpenStory(story) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, BrandAmber.copy(alpha = 0.7f), CircleShape)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                            ) {
                                MediaArtwork(
                                    mediaKey = story.mediaKey,
                                    contentDescription = story.highlightTitle,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = story.highlightTitle,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            item(key = "spacer_no_hl") { Spacer(modifier = Modifier.height(12.dp)) }
        }

        // Clean Editorial Underlined Tabs: Posts | Reels | Communities | Saved
        item(key = "profile_tabs") {
            TabRow(
                selectedTabIndex = selectedGridTab,
                containerColor = Color.Transparent,
                indicator = { tabPositions ->
                    if (selectedGridTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedGridTab]),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            ) {
                listOf("Posts", "Reels", "Communities", "Saved").forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedGridTab == idx,
                        onClick = { selectedGridTab = idx },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selectedGridTab == idx) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("profile_tab_${label.lowercase()}")
                    )
                }
            }
        }

        // Communities Tab
        if (selectedGridTab == 2) {
            if (myCommunities.isEmpty()) {
                item(key = "empty_communities") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("No Communities Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Create or join a community from the + menu or Explore to connect directly with fans.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(myCommunities, key = { "prof_comm_${it.id}" }) { comm ->
                    Surface(
                        onClick = { onOpenCommunity(comm.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(comm.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${formatCompactCount(comm.memberCount)} members • ${comm.category.ifBlank { "Creator Hub" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (comm.ownerUserId == profile.userId) "OWNER" else "MEMBER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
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
                                1 -> "No Reels or Videos Yet"
                                3 -> "No Saved Posts Yet"
                                else -> "Share Your First Creation"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap the + button below to publish photos, reels, stories, or launch a community.",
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
                                        text = if (post.mediaType == "REEL") "▶ ${formatCompactCount(post.viewsCount)}" else "♥ ${formatCompactCount(post.likesCount)}",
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
                        isPrimary = true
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
                    Surface(
                        onClick = {
                            showAccountSwitcherSheet = false
                            if (!isActive) onSwitchProfile(slot.id)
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
                            CreatorAvatar(
                                initials = slot.displayName.take(2).ifBlank { "FG" },
                                mediaKey = slot.avatarPreset.ifBlank { "preset_studio" },
                                size = 46.dp,
                                showStoryRing = isActive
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
                                    text = "@${slot.username} • ${formatCompactCount(slot.followerCount)} followers",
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
