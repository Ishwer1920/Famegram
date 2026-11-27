package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCount
import com.example.engine.MilestoneAndTaskCatalog
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.MediaArtwork
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.profileThemeGradient

@Composable
fun ProfileScreen(
    profile: PlayerProfile,
    posts: List<CreatorPost>,
    stories: List<CreatorStory>,
    onOpenFollowers: (initialTab: Int) -> Unit,
    onOpenEditProfile: (startPreview: Boolean) -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStory: (CreatorStory) -> Unit
) {
    var selectedGridTab by remember { mutableIntStateOf(0) } // 0=Posts, 1=Reels, 2=Saved
    val currentMilestone = remember(profile.followerCount) {
        MilestoneAndTaskCatalog.currentMilestoneFor(profile.followerCount)
    }
    val nextMilestone = remember(profile.followerCount) {
        MilestoneAndTaskCatalog.nextMilestoneFor(profile.followerCount)
    }

    val displayedPosts = remember(posts, selectedGridTab) {
        when (selectedGridTab) {
            1 -> posts.filter { it.mediaType == "REEL" }
            2 -> posts.filter { it.savedByPlayer }
            else -> posts
        }
    }

    val highlightedStories = remember(stories) {
        stories.filter { it.highlightTitle.isNotBlank() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Top Username Bar & Settings / Dashboard Actions
        item(key = "profile_top_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile.username,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (profile.verifiedBadge) {
                        Spacer(modifier = Modifier.width(5.dp))
                        VerifiedBadgeIcon(tier = profile.creatorBadgeTier, size = 18.dp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onOpenTasks,
                        modifier = Modifier.testTag("profile_tasks_button")
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = "Tasks and Rewards", tint = BrandAmber)
                    }
                    IconButton(
                        onClick = onOpenDashboard,
                        modifier = Modifier.testTag("profile_dashboard_button")
                    ) {
                        Icon(Icons.Default.Analytics, contentDescription = "Creator Dashboard")
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("profile_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings and Sandbox")
                    }
                }
            }
        }

        // Themed Creator Banner + Avatar + Core Metrics
        item(key = "profile_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(profileThemeGradient(profile.profileTheme))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = currentMilestone?.title ?: "Rising Account",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (nextMilestone != null) {
                                    "Next: ${nextMilestone.title} (${formatCompactCount(nextMilestone.requiredFollowers)})"
                                } else {
                                    "Global Legend Achieved!"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        if (profile.sandboxUnlimited) {
                            Surface(color = BrandEmerald, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = "UNLIMITED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Avatar & Stats Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CreatorAvatar(
                        initials = profile.displayName.take(2),
                        mediaKey = profile.avatarPreset,
                        size = 80.dp,
                        showStoryRing = stories.any { it.expiresAtEpochMs > System.currentTimeMillis() }
                    )

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStatCell(
                            count = formatCompactCount(posts.size.toLong()),
                            label = "Posts",
                            onClick = { selectedGridTab = 0 },
                            tag = "profile_posts_stat"
                        )
                        ProfileStatCell(
                            count = formatCompactCount(profile.followerCount),
                            label = "Followers",
                            onClick = { onOpenFollowers(0) },
                            tag = "profile_followers_stat"
                        )
                        ProfileStatCell(
                            count = formatCompactCount(profile.followingCount),
                            label = "Following",
                            onClick = { onOpenFollowers(1) },
                            tag = "profile_following_stat"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Name, Category, Bio, Website
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (profile.category.isNotBlank()) {
                        Text(
                            text = "${profile.category} • Reputation ${profile.reputation}/1000",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandCoral,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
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
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(15.dp))
                            Text(
                                text = profile.website,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandAmber,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action Buttons Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenDashboard,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("profile_open_dashboard_cta")
                    ) {
                        Text("Creator Hub", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { onOpenEditProfile(false) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("profile_edit_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { onOpenEditProfile(true) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("profile_preview_button")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = "Public Profile Preview", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Story Highlights Row
        if (highlightedStories.isNotEmpty() || profile.highlights.isNotEmpty()) {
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
                                    .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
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
            item(key = "spacer_no_hl") { Spacer(modifier = Modifier.height(14.dp)) }
        }

        // Posts / Reels / Saved Tabs
        item(key = "profile_tabs") {
            TabRow(selectedTabIndex = selectedGridTab) {
                Tab(
                    selected = selectedGridTab == 0,
                    onClick = { selectedGridTab = 0 },
                    icon = { Icon(Icons.Default.GridView, contentDescription = "All Posts") }
                )
                Tab(
                    selected = selectedGridTab == 1,
                    onClick = { selectedGridTab = 1 },
                    icon = { Icon(Icons.Default.Movie, contentDescription = "Reels") }
                )
                Tab(
                    selected = selectedGridTab == 2,
                    onClick = { selectedGridTab = 2 },
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = "Saved Posts") }
                )
            }
        }

        // Empty State or Posts Grid/Editorial Layout
        if (displayedPosts.isEmpty()) {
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
                            1 -> "No Reels Yet"
                            2 -> "No Saved Posts"
                            else -> "Share Your First Creation"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Use the + studio tab to upload photos, trending reels, and 24h stories.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val columns = when (profile.profileLayout) {
                "EDITORIAL" -> 2
                "COMPACT" -> 3
                else -> 3
            }
            val rows = displayedPosts.chunked(columns)
            items(rows.size, key = { "grid_row_$it" }) { rowIndex ->
                val rowPosts = rows[rowIndex]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    rowPosts.forEach { post ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(if (profile.profileLayout == "EDITORIAL") 0.85f else 1f)
                        ) {
                            MediaArtwork(
                                mediaKey = post.mediaKey,
                                contentDescription = post.caption,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color(0x99000000),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(4.dp)
                            ) {
                                Text(
                                    text = if (post.mediaType == "REEL") "▶ ${formatCompactCount(post.viewsCount)}" else "♥ ${formatCompactCount(post.likesCount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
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

@Composable
private fun ProfileStatCell(
    count: String,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag)
    ) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
