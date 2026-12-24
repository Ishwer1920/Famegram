package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.DemoCommunityAccount
import com.example.engine.DemoCommunityAccounts
import com.example.engine.MediaLibraryCatalog
import com.example.engine.StoryCanvasLayout
import com.example.engine.StoryCountdownEngine
import com.example.engine.StoryPollEngine
import com.example.engine.StoryTextOverlayItem
import com.example.model.CuratedMediaAsset
import com.example.model.SimulatedFollower
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandViolet
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Curated Visual Preset Picker with all 8 categories and a full-bleed Preview-before-Apply modal (Phase 3).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CuratedMediaPickerSheet(
    currentMediaKey: String,
    onSelectAsset: (CuratedMediaAsset) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var previewAsset by remember { mutableStateOf<CuratedMediaAsset?>(null) }

    val filteredAssets = remember(selectedCategory) {
        MediaLibraryCatalog.byCategory(selectedCategory)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Curated Visual Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Tap any curated visual to preview in full detail before applying",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close presets")
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MediaLibraryCatalog.CATEGORIES) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, fontSize = 12.sp) },
                        modifier = Modifier.testTag("preset_cat_$cat")
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
            ) {
                items(filteredAssets, key = { it.key }) { asset ->
                    val isApplied = asset.key == currentMediaKey
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (isApplied) 2.5.dp else 1.dp,
                            color = if (isApplied) BrandMagenta else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.88f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { previewAsset = asset }
                            .testTag("preset_tile_${asset.key}")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            MediaArtwork(
                                mediaKey = asset.key,
                                contentDescription = asset.title,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.45f to Color.Transparent,
                                            1f to Color(0xDD0B0A10)
                                        )
                                    )
                            )
                            if (isApplied) {
                                Surface(
                                    color = BrandMagenta,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = asset.category.uppercase(),
                                    color = BrandAmber,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = asset.title,
                                    color = Color.White,
                                    fontSize = 13.sp,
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
    }

    // Full Preview before applying
    previewAsset?.let { asset ->
        Dialog(
            onDismissRequest = { previewAsset = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = asset.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandMagenta,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = asset.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        IconButton(onClick = { previewAsset = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close preview")
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.85f)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        MediaArtwork(
                            mediaKey = asset.key,
                            contentDescription = asset.title,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { previewAsset = null },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Back")
                        }
                        Button(
                            onClick = {
                                onSelectAsset(asset)
                                previewAsset = null
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("apply_preset_preview_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Apply Visual", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Close Friends list manager (Phase 6).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloseFriendsManagerSheet(
    currentCloseFriends: List<String>,
    followers: List<SimulatedFollower>,
    onSaveCloseFriends: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedHandles by remember(currentCloseFriends) {
        mutableStateOf(currentCloseFriends.map { it.lowercase() }.toSet())
    }

    val candidates = remember(followers, searchQuery) {
        val followerItems = followers
            .filter { !DemoCommunityAccounts.isBlockedCelebrityIdentity(it.username, it.displayName) }
            .map {
                DemoCommunityAccount(
                    id = "flw_${it.username}",
                    displayName = it.displayName.ifBlank { it.username },
                    handle = it.username,
                    bio = "Follower",
                    avatarColorHex = it.avatarColorHex.ifBlank { "#DF2C83" },
                    initials = it.displayName.ifBlank { it.username }.take(2).uppercase(),
                    isDemoAccount = false
                )
            }
        val merged = (followerItems + DemoCommunityAccounts.ACCOUNTS)
            .distinctBy { it.handle.lowercase() }
        val q = searchQuery.trim().lowercase().removePrefix("@")
        if (q.isEmpty()) merged
        else merged.filter {
            it.handle.lowercase().contains(q) || it.displayName.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manage Close Friends",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${selectedHandles.size} selected • Only these people see Close Friends posts & stories",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(40) },
                placeholder = { Text("Search accounts...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("close_friends_search_input")
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(candidates, key = { it.handle }) { account ->
                    val key = account.handle.lowercase()
                    val isSelected = key in selectedHandles
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) BrandEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) BrandEmerald else Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedHandles = if (isSelected) selectedHandles - key else selectedHandles + key
                            }
                            .testTag("close_friend_row_${account.handle}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CreatorAvatar(
                                initials = account.initials,
                                colorHex = account.avatarColorHex,
                                size = 40.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = account.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (account.isDemoAccount) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = "Demo",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "@${account.handle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.GroupAdd,
                                contentDescription = if (isSelected) "Remove close friend" else "Add close friend",
                                tint = if (isSelected) BrandEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSaveCloseFriends(selectedHandles.toList())
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_close_friends_button")
            ) {
                Text(
                    text = "Save Close Friends (${selectedHandles.size})",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Reusable realistic account search picker for Standard Tagging (multi-select) or Pro/Max Collaborator Invite (single-select).
 * Strictly filters out real-world celebrities.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSearchPickerSheet(
    title: String,
    subtitle: String,
    followers: List<SimulatedFollower>,
    selectedHandles: Set<String>,
    singleSelect: Boolean,
    onSelectAccount: (DemoCommunityAccount) -> Unit,
    onDismiss: () -> Unit,
    extraAccounts: List<DemoCommunityAccount> = emptyList(),
    allowManualCollabId: Boolean = false,
    activeCollabId: String = "",
    activeProfileId: String = "primary",
    ownedProfiles: List<com.example.model.CreatorProfileSlot> = emptyList()
) {
    var query by remember { mutableStateOf("") }
    val matchedSiblingByCollabId = remember(query, ownedProfiles, activeProfileId) {
        if (!allowManualCollabId) null
        else com.example.engine.CollaboratorAccessEngine.resolveSiblingTarget(
            queryOrCollabId = query,
            activeProfileId = activeProfileId,
            ownedSlots = ownedProfiles
        )
    }
    val results = remember(followers, extraAccounts, query, matchedSiblingByCollabId) {
        val followerItems = followers
            .filter { !DemoCommunityAccounts.isBlockedCelebrityIdentity(it.username, it.displayName) }
            .map {
                DemoCommunityAccount(
                    id = "flw_${it.username}",
                    displayName = it.displayName.ifBlank { it.username },
                    handle = it.username,
                    bio = "Follower",
                    avatarColorHex = it.avatarColorHex.ifBlank { "#DF2C83" },
                    initials = it.displayName.ifBlank { it.username }.take(2).uppercase(),
                    isDemoAccount = false
                )
            }
        val combined = (extraAccounts + followerItems + DemoCommunityAccounts.ACCOUNTS)
            .distinctBy { it.handle.lowercase() }
        val q = query.trim().lowercase().removePrefix("@")
        if (q.isEmpty()) combined
        else combined.filter { acct ->
            acct.handle.lowercase().contains(q) ||
                acct.displayName.lowercase().contains(q) ||
                (matchedSiblingByCollabId != null && acct.handle.equals(matchedSiblingByCollabId.username, ignoreCase = true))
        }
    }

    val cleanManualQuery = query.trim().removePrefix("@")
    val isBlockedCelebrityQuery = allowManualCollabId &&
        cleanManualQuery.length >= 2 &&
        matchedSiblingByCollabId == null &&
        DemoCommunityAccounts.isBlockedCelebrityIdentity(cleanManualQuery)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            if (allowManualCollabId && activeCollabId.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandMagenta.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, BrandMagenta.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Your Collab ID: $activeCollabId",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandMagenta
                        )
                        Text(
                            text = "Share to receive invites",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(40) },
                placeholder = {
                    Text(
                        if (allowManualCollabId) "Enter Collab ID (FG-...) or @handle..."
                        else "Search by name or @handle..."
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_picker_search_input")
            )

            if (isBlockedCelebrityQuery) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandCoral.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("blocked_celebrity_collab_warning")
                ) {
                    Text(
                        text = "Unowned celebrity accounts cannot be added as collaborators. Enter a valid Collab ID (FG-...) or invite one of your creator profiles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandCoral,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else if (allowManualCollabId && cleanManualQuery.length >= 3 && matchedSiblingByCollabId == null &&
                results.none { it.handle.equals(cleanManualQuery, ignoreCase = true) }
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val handleClean = cleanManualQuery.lowercase().replace(" ", "_")
                            onSelectAccount(
                                DemoCommunityAccount(
                                    id = "collab_id_$handleClean",
                                    displayName = cleanManualQuery.uppercase().takeIf { cleanManualQuery.uppercase().startsWith("FG-") } ?: "@$handleClean",
                                    handle = handleClean,
                                    bio = "Collab ID Invite",
                                    avatarColorHex = "#10B981",
                                    initials = cleanManualQuery.take(2).uppercase(),
                                    isDemoAccount = false
                                )
                            )
                            if (singleSelect) onDismiss()
                        }
                        .testTag("invite_manual_collab_id_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.GroupAdd, contentDescription = null, tint = BrandEmerald)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Send Collab Request to $cleanManualQuery",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap to invite using this Collab ID or @handle",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { it.handle }) { account ->
                    val isSelected = account.handle.lowercase() in selectedHandles.map { it.lowercase() }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) BrandMagenta.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (isSelected) BrandMagenta else Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectAccount(account)
                                if (singleSelect) onDismiss()
                            }
                            .testTag("account_picker_row_${account.handle}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CreatorAvatar(
                                initials = account.initials,
                                colorHex = account.avatarColorHex,
                                size = 40.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(account.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (account.isDemoAccount) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = "Demo Account",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "@${account.handle} • ${account.bio}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = BrandMagenta)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Attractive Upgrade Dialog when Free/Basic users tap Invite Collaborator (Phase 8).
 */
@Composable
fun CollaboratorUpgradeDialog(
    onUpgradeClick: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = CircleShape,
                color = BrandMagenta.copy(alpha = 0.14f),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = BrandMagenta,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "Collaborator Posts — Pro & Max",
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Co-author posts with other creators! Once accepted, your post displays both profiles (@you × @collaborator) with dual avatars and shared reach.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = BrandGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Standard @tagging is included on Free & Basic. Upgrade to Pro or Max to send Collaborator invites.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onUpgradeClick()
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                modifier = Modifier.testTag("collaborator_upgrade_cta")
            ) {
                Text("Upgrade to Pro / Max", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not Now")
            }
        }
    )
}

/**
 * Shared Story Canvas Element Renderer used in both Story Final Preview (Phase 10) and Interactive Story Viewer (Phase 9).
 * Renders saved positioned text overlays, optional badge sticker, optional location tag, live interactive poll,
 * and live ticking timezone-aware countdown with non-negative completion state.
 */
@Composable
fun StoryCanvasReadOnlyOverlayLayer(
    layout: StoryCanvasLayout,
    fallbackOverlayText: String,
    sticker: String,
    location: String,
    pollQuestion: String,
    pollOptions: List<String>,
    pollVotes: List<Long>,
    pollVoterHandles: List<String>,
    currentViewerHandle: String,
    countdownTitle: String,
    countdownEpochMs: Long,
    countdownTimezone: String,
    interactivePoll: Boolean,
    onVotePoll: (optionIndex: Int) -> Unit = {},
    onCountdownExpired: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cleanViewer = currentViewerHandle.trim().removePrefix("@").lowercase()
    val hasVoted = remember(pollVoterHandles, cleanViewer) {
        cleanViewer.isNotBlank() && pollVoterHandles.any { it.equals(cleanViewer, ignoreCase = true) }
    }
    val percentages = remember(pollVotes, pollOptions) {
        val aligned = List(pollOptions.size) { idx -> pollVotes.getOrElse(idx) { 0L } }
        StoryPollEngine.computePercentages(aligned)
    }
    val totalPollVotes = remember(pollVotes) { pollVotes.sum() }

    // Live countdown ticker (1 second granularity, never negative)
    var nowMs by remember(countdownEpochMs) { mutableLongStateOf(System.currentTimeMillis()) }
    var expiredNotified by remember(countdownEpochMs, countdownTitle) { mutableStateOf(false) }

    LaunchedEffect(countdownEpochMs) {
        if (countdownEpochMs > 0L) {
            while (true) {
                nowMs = System.currentTimeMillis()
                if (nowMs >= countdownEpochMs) {
                    if (!expiredNotified) {
                        expiredNotified = true
                        onCountdownExpired()
                    }
                    break
                }
                delay(1_000L)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // 1. Optional Location Sticker
        if (location.isNotBlank()) {
            val t = layout.locationTransform
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            x = ((t.xFrac - 0.5f) * widthPx).roundToInt(),
                            y = (t.yFrac * heightPx).roundToInt()
                        )
                    }
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xCC12111A),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .scale(t.scale)
                        .rotate(t.rotationDeg)
                        .testTag("story_location_sticker")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = "Location",
                            tint = BrandCoral,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = location,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Optional Badge Sticker
        if (sticker.isNotBlank()) {
            val t = layout.stickerTransform
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            x = ((t.xFrac - 0.5f) * widthPx).roundToInt(),
                            y = (t.yFrac * heightPx).roundToInt()
                        )
                    }
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = BrandCoral,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .scale(t.scale)
                        .rotate(t.rotationDeg)
                        .testTag("story_badge_sticker")
                ) {
                    Text(
                        text = sticker,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 3. Positioned Text Overlays (or legacy fallback overlayText)
        val textsToRender = if (layout.textItems.isNotEmpty()) {
            layout.textItems
        } else if (fallbackOverlayText.isNotBlank()) {
            listOf(StoryTextOverlayItem(id = "legacy", text = fallbackOverlayText, xFrac = 0.5f, yFrac = 0.40f))
        } else {
            emptyList()
        }

        textsToRender.forEach { item ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            x = ((item.xFrac - 0.5f) * widthPx).roundToInt(),
                            y = (item.yFrac * heightPx).roundToInt()
                        )
                    }
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                StoryTextOverlayChip(item = item)
            }
        }

        // 4. Optional Live Countdown Card
        if (countdownEpochMs > 0L) {
            val state = remember(countdownEpochMs, nowMs, countdownTimezone) {
                StoryCountdownEngine.evaluate(
                    targetEpochMs = countdownEpochMs,
                    nowEpochMs = nowMs,
                    timezoneId = countdownTimezone
                )
            }
            val t = layout.countdownTransform
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            x = ((t.xFrac - 0.5f) * widthPx).roundToInt(),
                            y = (t.yFrac * heightPx).roundToInt()
                        )
                    }
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xDD151324),
                    border = BorderStroke(
                        1.5.dp,
                        if (state.isExpired) BrandEmerald else BrandAmber
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(t.scale)
                        .rotate(t.rotationDeg)
                        .testTag("story_countdown_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Timer,
                                contentDescription = "Countdown",
                                tint = if (state.isExpired) BrandEmerald else BrandAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = countdownTitle.ifBlank { "COUNTDOWN" }.uppercase(),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (state.isExpired) "Completed" else state.formattedRemaining,
                            color = if (state.isExpired) BrandEmerald else BrandGold,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                        if (state.targetDateLabel.isNotBlank()) {
                            Text(
                                text = state.targetDateLabel,
                                color = Color(0xCCFFFFFF),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        // 5. Optional Interactive Poll Card
        if (pollQuestion.isNotBlank() && pollOptions.size >= 2) {
            val t = layout.pollTransform
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            x = ((t.xFrac - 0.5f) * widthPx).roundToInt(),
                            y = (t.yFrac * heightPx).roundToInt()
                        )
                    }
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xE8161422),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(t.scale)
                        .rotate(t.rotationDeg)
                        .testTag("story_poll_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Poll, contentDescription = null, tint = BrandMagenta, modifier = Modifier.size(16.dp))
                            Text(
                                text = pollQuestion,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        pollOptions.forEachIndexed { idx, optLabel ->
                            val pct = percentages.getOrElse(idx) { 0 }
                            val animatedFill by animateFloatAsState(
                                targetValue = if (hasVoted || totalPollVotes > 0L) pct / 100f else 0f,
                                animationSpec = tween(420),
                                label = "pollFill_$idx"
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = interactivePoll && !hasVoted) {
                                        onVotePoll(idx)
                                    }
                                    .testTag("story_poll_option_$idx")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if (animatedFill > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(animatedFill)
                                                .background(BrandMagenta.copy(alpha = 0.55f))
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = optLabel,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (hasVoted || totalPollVotes > 0L) {
                                            Text(
                                                text = "$pct%",
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when {
                                    !interactivePoll -> "Interactive poll preview"
                                    hasVoted -> "You voted • Live results"
                                    else -> "Tap an option to vote"
                                },
                                color = Color(0xBBFFFFFF),
                                fontSize = 11.sp
                            )
                            Text(
                                text = "$totalPollVotes ${if (totalPollVotes == 1L) "vote" else "votes"}",
                                color = BrandAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StoryTextOverlayChip(
    item: StoryTextOverlayItem,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val textColor = remember(item.colorHex) {
        runCatching { Color(android.graphics.Color.parseColor(item.colorHex)) }.getOrDefault(Color.White)
    }
    val bgColor = when (item.bgStyle.uppercase()) {
        "NONE" -> Color.Transparent
        "SOLID" -> Color(0xEE111118)
        "ACCENT" -> BrandMagenta.copy(alpha = 0.88f)
        else -> Color(0x99101018)
    }
    val fontFamily = when (item.fontStyle.uppercase()) {
        "SERIF" -> FontFamily.Serif
        "MONO" -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }
    val fontWeight = when (item.fontStyle.uppercase()) {
        "BOLD" -> FontWeight.Black
        "SERIF" -> FontWeight.SemiBold
        else -> FontWeight.Bold
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        border = if (isSelected) BorderStroke(2.dp, BrandGold) else null,
        modifier = modifier
            .scale(item.scale)
            .rotate(item.rotationDeg)
    ) {
        Text(
            text = item.text,
            color = textColor,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontSize = item.fontSizeSp.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}
