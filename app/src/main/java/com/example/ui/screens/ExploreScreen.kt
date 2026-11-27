package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCount
import com.example.engine.CelebrityCatalog
import com.example.model.ContactRole
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.MediaArtwork
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandMagenta

@Composable
fun ExploreScreen(
    profile: PlayerProfile,
    onOpenPersonaProfile: (DirectoryPersona) -> Unit,
    onToggleFollowPersona: (DirectoryPersona) -> Unit,
    onMessagePersona: (DirectoryPersona) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "International", "India", "Influencers", "Brands & Fans")

    val filteredDirectory = remember(query, selectedFilter) {
        CelebrityCatalog.DIRECTORY.filter { p ->
            val matchesFilter = when (selectedFilter) {
                "International" -> p.region == "International"
                "India" -> p.region == "India"
                "Influencers" -> p.role == ContactRole.INFLUENCER || p.role == ContactRole.FRIEND
                "Brands & Fans" -> p.role == ContactRole.BRAND || p.role == ContactRole.FAN
                else -> true
            }
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.handle.lowercase().contains(q) ||
                p.niche.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "explore_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Explore & Celebrity Directory",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                FictionalSimulationBadge(
                    text = "All celebrity accounts are fictional AI simulations for gameplay"
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search @cristiano, @virat.kohli, niches...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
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

        // Explore Trending Visual Grid Preview
        if (query.isBlank() && selectedFilter == "All") {
            item(key = "explore_visual_grid") {
                val highlights = CelebrityCatalog.DIRECTORY.take(6)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Trending Visuals",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        highlights.take(3).forEach { persona ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenPersonaProfile(persona) }
                            ) {
                                MediaArtwork(
                                    mediaKey = persona.samplePostMediaKey,
                                    contentDescription = persona.name,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = Color(0xAA000000),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "@${persona.handle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "directory_count") {
            Text(
                text = "Directory (${filteredDirectory.size} accounts)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(filteredDirectory, key = { it.id }) { persona ->
            val isFollowing = persona.id in profile.followingIds
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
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
                            text = "@${persona.handle} • ${formatCompactCount(persona.simulatedFollowers)} sim followers",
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
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("follow_btn_${persona.id}")
                            ) {
                                Text("Following", style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            Button(
                                onClick = { onToggleFollowPersona(persona) },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("follow_btn_${persona.id}")
                            ) {
                                Text("Follow", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        IconButton(
                            onClick = { onMessagePersona(persona) },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("dm_btn_${persona.id}")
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
