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
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.AnimatedCompactCounterText
import com.example.ui.components.AnimatedHorizontalMetricBar
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.MediaArtwork
import com.example.ui.components.MiniSparkline
import com.example.ui.components.StatisticsMath
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandApertureMagenta
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandRoyalPurple
import com.example.ui.theme.BrandStarGold
import com.example.ui.theme.BrandSunsetCoral
import com.example.ui.theme.PremiumLuxuryGradient
import com.example.ui.theme.profileThemeGradient

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: PlayerProfile,
    posts: List<CreatorPost>,
    stories: List<CreatorStory>,
    savedDirectoryPostIds: Set<String> = emptySet(),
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
    onFlexMilestone: (String) -> Unit = {},
    onPromotePost: (CreatorPost) -> Unit = {},
    creatorProfiles: List<CreatorProfileSlot> = emptyList(),
    onSwitchProfile: (String) -> Unit = {},
    onOpenManageProfiles: () -> Unit = {},
    onSwitchGoogleAccount: () -> Unit = {}
) {
    var selectedGridTab by remember { mutableIntStateOf(0) } // 0=Posts, 1=Reels, 2=Tagged, 3=Saved
    var detailPost by remember { mutableStateOf<CreatorPost?>(null) }
    var showAccountSwitcherSheet by remember { mutableStateOf(false) }

    val currentMilestone = remember(profile.followerCount) {
        MilestoneAndTaskCatalog.currentMilestoneFor(profile.followerCount)
    }
    val nextMilestone = remember(profile.followerCount) {
        MilestoneAndTaskCatalog.nextMilestoneFor(profile.followerCount)
    }

    val displayedPosts = remember(posts, selectedGridTab) {
        when (selectedGridTab) {
            1 -> posts.filter { it.mediaType == "REEL" || it.mediaType == "VIDEO" }
            2 -> posts.filter { it.taggedUsers.isNotEmpty() }
            3 -> posts.filter { it.savedByPlayer }
            else -> posts
        }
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
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        // Editorial Cover Banner + Overlapping Centered Avatar (matching premium mockup aesthetic)
        item(key = "profile_cover_header") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp)
                ) {
                    // Cover Banner Backdrop
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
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
                        // Dark gradient scrim for crisp legibility
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color(0x660B0A0D),
                                        0.55f to Color(0x220B0A0D),
                                        1f to MaterialTheme.colorScheme.background
                                    )
                                )
                        )

                        // Floating Top Bar Controls on Cover
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CoverIconCircle(
                                    onClick = onOpenGoLive,
                                    tag = "profile_go_live_button"
                                ) {
                                    Icon(
                                        Icons.Default.LiveTv,
                                        contentDescription = "Go Live",
                                        tint = Color(0xFFFF4D5A),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                CoverIconCircle(
                                    onClick = onOpenWallet,
                                    tag = "profile_wallet_button"
                                ) {
                                    Icon(
                                        Icons.Default.AccountBalanceWallet,
                                        contentDescription = "Coin Wallet & Promotions",
                                        tint = BrandGold,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                CoverIconCircle(
                                    onClick = onOpenVerification,
                                    tag = "profile_verification_button"
                                ) {
                                    Icon(
                                        Icons.Default.Verified,
                                        contentDescription = "Blue Tick Verification",
                                        tint = Color(0xFF3897F0),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                CoverIconCircle(
                                    onClick = onOpenTasks,
                                    tag = "profile_tasks_button"
                                ) {
                                    Icon(
                                        Icons.Default.CardGiftcard,
                                        contentDescription = "Tasks and Rewards",
                                        tint = BrandAmber,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                CoverIconCircle(
                                    onClick = onOpenDashboard,
                                    tag = "profile_dashboard_button"
                                ) {
                                    Icon(
                                        Icons.Default.Analytics,
                                        contentDescription = "Creator Dashboard",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                CoverIconCircle(
                                    onClick = onOpenSettings,
                                    tag = "profile_settings_button"
                                ) {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = "Settings and Sandbox",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Centered Overlapping Avatar
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .clickable {
                                val activeStory = stories.firstOrNull { it.expiresAtEpochMs > System.currentTimeMillis() }
                                if (activeStory != null) onOpenStory(activeStory)
                                else onOpenEditProfile(false)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background)
                                .padding(4.dp)
                        ) {
                            CreatorAvatar(
                                initials = profile.displayName.take(2),
                                mediaKey = profile.avatarPreset,
                                size = 90.dp,
                                showStoryRing = stories.any { it.expiresAtEpochMs > System.currentTimeMillis() }
                            )
                        }
                        if (profile.isPremium) {
                            Surface(
                                shape = CircleShape,
                                color = BrandGold,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = (-2).dp, y = (-2).dp)
                                    .size(26.dp)
                                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = "Premium Member",
                                        tint = Color(0xFF1A1002),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Centered Name + Edit Pill + Badges
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenEditProfile(false) }
                            .testTag("profile_edit_button")
                    ) {
                        Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                // Badges / Tier Subtitle
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${profile.category.ifBlank { "Creator" }} • ${currentMilestone?.title ?: "Rising Creator"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (profile.sandboxUnlimited) {
                        Surface(color = BrandEmerald.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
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

                // Bio & Website
                if (profile.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 28.dp)
                    )
                }
                if (profile.website.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(14.dp))
                        Text(
                            text = profile.website,
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (profile.bioCommunityId.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onOpenCommunity(profile.bioCommunityId) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BrandSunsetCoral.copy(alpha = 0.75f)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = BrandSunsetCoral,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (profile.bioCommunityName.isNotBlank()) {
                                "JOIN MY COMMUNITY • ${profile.bioCommunityName}"
                            } else {
                                "JOIN MY COMMUNITY"
                            },
                            color = BrandSunsetCoral,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4-Column Animated Stats Strip (Followers • Following • Posts • Likes)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ProfileStatCell(
                        numericValue = profile.followerCount,
                        label = "Followers",
                        onClick = { onOpenFollowers(0) },
                        tag = "profile_followers_stat"
                    )
                    ProfileStatCell(
                        numericValue = profile.followingCount,
                        label = "Following",
                        onClick = { onOpenFollowers(1) },
                        tag = "profile_following_stat"
                    )
                    ProfileStatCell(
                        numericValue = posts.size.toLong(),
                        label = "Posts",
                        onClick = { selectedGridTab = 0 },
                        tag = "profile_posts_stat"
                    )
                    ProfileStatCell(
                        numericValue = profile.totalLikes,
                        label = "Likes",
                        onClick = onOpenDashboard,
                        tag = "profile_likes_stat"
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // v6.0 2x2 Bento Stat Grid + Daily Streak + Creator Trophy Shelf
                val bentoEngagementText = remember(profile.followerCount, profile.totalLikes, profile.totalComments) {
                    if (profile.followerCount <= 0L) "0.0%"
                    else String.format(
                        "%.1f%%",
                        (((profile.totalLikes + profile.totalComments).toDouble() / profile.followerCount.toDouble()) * 100.0)
                            .coerceIn(0.1, 99.9)
                    )
                }
                val unlockedPlaques = remember(profile.followerCount) {
                    com.example.engine.ViralGameplayEngine.unlockedPlaquesFor(profile.followerCount)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.ui.components.BentoStatTile(
                            label = "Followers",
                            value = formatCompactCount(profile.followerCount),
                            accent = com.example.ui.theme.NeonCyan,
                            subtitle = "${profile.dailyLoginStreak.coerceAtLeast(1)}d streak (${String.format("%.2fx", com.example.engine.ViralGameplayEngine.streakReachMultiplier(profile.dailyLoginStreak))})",
                            modifier = Modifier.weight(1f)
                        )
                        com.example.ui.components.BentoStatTile(
                            label = "Total Reach",
                            value = formatCompactCount(profile.totalReach),
                            accent = com.example.ui.theme.ElectricViolet,
                            subtitle = "${formatCompactCount(profile.totalReelViews)} reel views",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.ui.components.BentoStatTile(
                            label = "Engagement",
                            value = bentoEngagementText,
                            accent = BrandGold,
                            subtitle = "${formatCompactCount(profile.totalLikes)} likes",
                            modifier = Modifier.weight(1f)
                        )
                        com.example.ui.components.BentoStatTile(
                            label = "Communities",
                            value = "${profile.joinedCommunityIds.size}",
                            accent = BrandEmerald,
                            subtitle = if (profile.bioCommunityId.isNotBlank()) "Bio linked ✓" else "Tap Hub to join",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = com.example.ui.theme.BentoCardSurface,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Creator Trophy Shelf (${unlockedPlaques.size}/${com.example.engine.ViralGameplayEngine.PLAQUES.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(com.example.engine.ViralGameplayEngine.PLAQUES) { plaque ->
                                    val unlocked = plaque in unlockedPlaques
                                    Surface(
                                        onClick = { if (unlocked) onFlexMilestone(plaque.title) },
                                        enabled = unlocked,
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (unlocked) Color(0xFF181C2C) else Color(0xFF0D0F18),
                                        border = BorderStroke(
                                            1.dp,
                                            if (unlocked) com.example.ui.theme.NeonCyan else Color.White.copy(alpha = 0.08f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = plaque.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (unlocked) Color.White else Color(0xFF6B7280)
                                            )
                                            Text(
                                                text = if (unlocked) "Tap to Flex" else "Locked",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (unlocked) com.example.ui.theme.NeonCyan else Color(0xFF4B5563)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action Pills Row: Creator Hub • Premium • Preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenDashboard,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("profile_open_dashboard_cta")
                    ) {
                        Icon(Icons.Default.Analytics, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Creator Hub", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(PremiumLuxuryGradient)
                            .clickable(onClick = onOpenPremium)
                            .testTag("profile_premium_cta"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = BrandGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (profile.isPremium) "Premium VIP" else "Go Premium",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { onOpenEditProfile(true) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("profile_preview_button")
                    ) {
                        Icon(
                            Icons.Default.Visibility,
                            contentDescription = "Public Profile Preview",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Quick Interactive Creator Insights Sparkline Card (Phase 4)
                Spacer(modifier = Modifier.height(12.dp))
                val engRate = remember(profile.totalLikes, profile.followerCount, posts) {
                    val interactions = profile.totalLikes + posts.sumOf { it.commentsCount + it.sharesCount }
                    StatisticsMath.computeEngagementRatePct(interactions, profile.followerCount.coerceAtLeast(1L))
                }
                val sparkSamples = remember(profile.followerCount, posts) {
                    val base = profile.followerCount.coerceAtLeast(10L)
                    val fromPosts = posts.takeLast(6).map { (it.likesCount + it.viewsCount / 10L).coerceAtLeast(1L) }
                    if (fromPosts.size >= 3) fromPosts else listOf(base / 4L, base / 3L, base / 2L, (base * 3L) / 4L, base)
                }
                Surface(
                    onClick = onOpenDashboard,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, BrandSunsetCoral.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("profile_quick_insights_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Creator Pulse • Analytics",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrandSunsetCoral,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${"%.1f".format(engRate)}% engagement • ${formatCompactCount(posts.sumOf { it.viewsCount })} views",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        MiniSparkline(
                            points = sparkSamples,
                            lineColor = BrandStarGold,
                            modifier = Modifier
                                .width(78.dp)
                                .height(30.dp)
                        )
                    }
                }

                // Animated Next Milestone Progress Card
                if (nextMilestone != null) {
                    val milestoneRatio = StatisticsMath.computeMilestoneRatio(
                        current = profile.followerCount,
                        target = nextMilestone.requiredFollowers
                    )
                    val remainingFollowers = (nextMilestone.requiredFollowers - profile.followerCount).coerceAtLeast(0L)
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, BrandCopper.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenDashboard)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AnimatedHorizontalMetricBar(
                                label = "Next Milestone: ${nextMilestone.title}",
                                progress = milestoneRatio,
                                valueText = "${(milestoneRatio * 100).toInt()}%",
                                barColor = BrandCopper,
                                secondaryColor = BrandGold,
                                barHeight = 7.dp
                            )
                            Text(
                                text = "${formatCompactCount(profile.followerCount)} / ${formatCompactCount(nextMilestone.requiredFollowers)} followers • ${formatCompactCount(remainingFollowers)} to go (+${formatCompactCount(nextMilestone.rewardCoins)} coins)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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

        // Posts / Reels / Saved Icon Tab Row
        item(key = "profile_tabs") {
            TabRow(
                selectedTabIndex = selectedGridTab,
                containerColor = Color.Transparent,
                indicator = { tabPositions ->
                    if (selectedGridTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedGridTab]),
                            color = BrandAmber
                        )
                    }
                }
            ) {
                Tab(
                    selected = selectedGridTab == 0,
                    onClick = { selectedGridTab = 0 },
                    icon = { Icon(Icons.Default.GridView, contentDescription = "All Posts") }
                )
                Tab(
                    selected = selectedGridTab == 1,
                    onClick = { selectedGridTab = 1 },
                    icon = { Icon(Icons.Default.Movie, contentDescription = "Reels & Videos") }
                )
                Tab(
                    selected = selectedGridTab == 2,
                    onClick = { selectedGridTab = 2 },
                    icon = { Icon(Icons.Default.PersonPin, contentDescription = "Tagged Posts") }
                )
                Tab(
                    selected = selectedGridTab == 3,
                    onClick = { selectedGridTab = 3 },
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = "Saved Posts") }
                )
            }
        }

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
                        color = BrandAmber,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(savedPersonas, key = { it.id }) { p ->
                            Box(
                                modifier = Modifier
                                    .size(width = 130.dp, height = 165.dp)
                                    .clip(RoundedCornerShape(18.dp))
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

        // Own Posts Grid / Editorial Rounded Cards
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
                            2 -> "No Tagged Posts Yet"
                            3 -> "No Saved Posts Yet"
                            else -> "Share Your First Creation"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap the glowing + studio button below to upload photos, real video reels, and 24h stories.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (displayedPosts.isNotEmpty()) {
            val columns = if (profile.profileLayout == "COMPACT") 3 else 2
            val rows = displayedPosts.chunked(columns)
            items(rows.size, key = { "grid_row_$it" }) { rowIndex ->
                val rowPosts = rows[rowIndex]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowPosts.forEach { post ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(if (columns == 2) 0.84f else 0.95f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { detailPost = post }
                                .testTag("profile_post_tile_${post.id}")
                        ) {
                            MediaArtwork(
                                mediaKey = post.mediaKey,
                                contentDescription = post.caption,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (post.mediaType == "REEL") {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x88000000)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = "Reel",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Surface(
                                color = Color(0x99000000),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = if (post.mediaType == "REEL") "▶ ${formatCompactCount(post.viewsCount)}" else "♥ ${formatCompactCount(post.likesCount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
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
private fun ProfileStatCell(
    numericValue: Long,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag)
    ) {
        AnimatedCompactCounterText(
            targetValue = numericValue,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
