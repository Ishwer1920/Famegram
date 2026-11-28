package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.engine.CelebrityCatalog
import com.example.model.CreatorPost
import com.example.model.DirectoryPersona
import com.example.model.LiveStreamSession
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.LiveBadgePill
import com.example.ui.components.StaggeredEditorialCollage
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandLiveRed
import com.example.ui.theme.BrandMagenta

private val TRENDING_HASHTAGS = listOf(
    "#FameGramLive", "#CreatorStudio", "#BehindTheScenes", "#ReelChallenge", "#GoldenHour", "#CollabDrop"
)

@Composable
fun ExploreScreen(
    profile: PlayerProfile,
    posts: List<CreatorPost> = emptyList(),
    liveSessions: List<LiveStreamSession> = emptyList(),
    onOpenPersonaProfile: (DirectoryPersona) -> Unit,
    onToggleFollowPersona: (DirectoryPersona) -> Unit,
    onMessagePersona: (DirectoryPersona) -> Unit,
    onOpenGoLive: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    val filters = CelebrityCatalog.DIRECTORY_CATEGORIES

    val filteredDirectory = remember(query, selectedFilter, profile.blockedAccountIds) {
        CelebrityCatalog.DIRECTORY.filter { p ->
            if (p.id in profile.blockedAccountIds) return@filter false
            val matchesFilter = CelebrityCatalog.matchesCategory(p, selectedFilter)
            val q = query.trim().lowercase().removePrefix("#")
            val matchesQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.handle.lowercase().contains(q) ||
                p.niche.lowercase().contains(q) ||
                p.category.lowercase().contains(q) ||
                p.country.lowercase().contains(q) ||
                p.samplePostCaption.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    val matchingPosts = remember(query, posts) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else posts.filter { post ->
            post.caption.lowercase().contains(q) ||
                post.hashtags.any { it.lowercase().contains(q) } ||
                post.location.lowercase().contains(q)
        }
    }

    val activeLiveStreams = remember(liveSessions, query) {
        val q = query.trim().lowercase()
        liveSessions.filter { s ->
            s.status == "LIVE" &&
                (q.isEmpty() || s.title.lowercase().contains(q) || s.hostUsername.lowercase().contains(q) || s.category.lowercase().contains(q))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "explore_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Explore",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        onClick = onOpenGoLive,
                        shape = RoundedCornerShape(18.dp),
                        color = BrandLiveRed.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BrandLiveRed.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("explore_go_live_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.LiveTv, contentDescription = null, tint = BrandLiveRed, modifier = Modifier.size(16.dp))
                            Text("Go Live", color = BrandLiveRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                FictionalSimulationBadge(
                    text = "All celebrity & influencer directory accounts are fictional AI simulations"
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search users, posts, #hashtags, reels, live...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filters) { chip ->
                        FilterChip(
                            selected = selectedFilter == chip,
                            onClick = { selectedFilter = chip },
                            label = { Text(chip) },
                            modifier = Modifier.testTag("explore_filter_${chip.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }
        }

        // Trending Hashtags & Challenges strip
        item(key = "trending_hashtags") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TRENDING_HASHTAGS) { tag ->
                    Surface(
                        onClick = { query = tag.removePrefix("#") },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Tag, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(13.dp))
                            Text(tag.removePrefix("#"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Active Live Streams discovery row
        if (activeLiveStreams.isNotEmpty()) {
            item(key = "active_live_streams") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Live Now", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(activeLiveStreams, key = { it.id }) { stream ->
                            Surface(
                                onClick = onOpenGoLive,
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, BrandLiveRed.copy(alpha = 0.55f)),
                                modifier = Modifier.width(210.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        LiveBadgePill(text = "LIVE")
                                        Text(
                                            "${stream.viewerCount + stream.simulatedViewerCount} watching",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandAmber
                                        )
                                    }
                                    Text(stream.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("@${stream.hostUsername} • ${stream.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reference-inspired Staggered Editorial Visual Collage
        if (query.isBlank() && selectedFilter == "All") {
            item(key = "explore_editorial_collage") {
                val collagePersonas = remember(profile.blockedAccountIds) {
                    CelebrityCatalog.DIRECTORY.filter { it.id !in profile.blockedAccountIds }.take(3)
                }
                if (collagePersonas.size >= 3) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Editorial Spotlight",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StaggeredEditorialCollage(
                            items = collagePersonas.map { it.samplePostMediaKey to "@${it.handle}" },
                            onItemClick = { idx -> collagePersonas.getOrNull(idx)?.let(onOpenPersonaProfile) }
                        )
                    }
                }
            }
        }

        // Search Results: Matching User Posts & Reels
        if (matchingPosts.isNotEmpty()) {
            item(key = "matching_posts_header") {
                Text("Matching Posts & Reels (${matchingPosts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(matchingPosts.take(5), key = { "search_post_${it.id}" }) { post ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${post.mediaType} • ${post.hashtags.joinToString(" ")}", style = MaterialTheme.typography.labelSmall, color = BrandAmber)
                        Text(post.caption, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        item(key = "directory_count") {
            Text(
                text = "Creators & Celebrities (${filteredDirectory.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(filteredDirectory, key = { it.id }) { persona ->
            val isFollowing = persona.id in profile.followingIds
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenPersonaProfile(persona) }
                    .testTag("directory_card_${persona.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CreatorAvatar(
                        initials = persona.initials,
                        colorHex = persona.avatarColorHex,
                        accentHex = persona.accentColorHex,
                        size = 52.dp,
                        showStoryRing = true
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = persona.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (persona.verifiedSimulated) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadgeIcon(size = 15.dp)
                            }
                        }
                        Text(
                            text = "@${persona.handle} • ${formatCompactCount(persona.simulatedFollowers)} sim fans",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${persona.role.label} • ${persona.niche}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandCoral
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isFollowing) {
                            OutlinedButton(
                                onClick = { onToggleFollowPersona(persona) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp).testTag("follow_btn_${persona.id}")
                            ) {
                                Text("Following", style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            Button(
                                onClick = { onToggleFollowPersona(persona) },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp).testTag("follow_btn_${persona.id}")
                            ) {
                                Text("Follow", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        IconButton(
                            onClick = { onMessagePersona(persona) },
                            modifier = Modifier.size(34.dp).testTag("dm_btn_${persona.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send fictional DM to ${persona.name}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
