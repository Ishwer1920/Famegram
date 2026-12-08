package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import com.example.core.formatCompactCount
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.SubscriptionTier
import com.example.model.CreatorProfileSlot
import com.example.model.PlayerProfile
import com.example.ui.components.AnimatedHorizontalMetricBar
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.StatisticsMath
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandApertureMagenta
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import com.example.engine.IdentityDeletionCoordinator
import com.example.ui.frames.AnimatedProfileAvatar
import com.example.ui.frames.FrameRenderMode
import com.example.ui.theme.BrandStarGold
import com.example.ui.theme.BrandSunsetCoral

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageProfilesScreen(
    activeProfile: PlayerProfile,
    profiles: List<CreatorProfileSlot>,
    onBack: () -> Unit,
    onCreateProfile: (displayName: String, username: String, bio: String, category: String) -> Unit,
    onSwitchProfile: (profileId: String) -> Unit,
    onDeleteProfile: (profileId: String, confirmUsername: String) -> Unit,
    onOpenUpgrade: () -> Unit,
    locallyHiddenIds: Set<String> = emptySet(),
    deletionState: IdentityDeletionCoordinator.IdentityDeletionUiState = IdentityDeletionCoordinator.IdentityDeletionUiState(),
    onHideIdentityLocally: (String) -> Unit = {},
    onRestoreHiddenIdentity: (String) -> Unit = {},
    onClearDeletionError: () -> Unit = {}
) {
    val activeTier = remember(activeProfile) { QuotaAndLoyaltyEngine.resolveActiveTier(activeProfile) }
    val maxProfiles = remember(activeTier) { QuotaAndLoyaltyEngine.maxProfilesForTier(activeTier) }
    val effectiveList = remember(profiles, activeProfile) {
        if (profiles.isEmpty()) {
            listOf(
                CreatorProfileSlot(
                    id = activeProfile.activeProfileId.ifBlank { "primary" },
                    userId = activeProfile.userId,
                    username = activeProfile.username,
                    displayName = activeProfile.displayName,
                    bio = activeProfile.bio,
                    category = activeProfile.category,
                    followerCount = activeProfile.followerCount,
                    coins = activeProfile.coins,
                    isPrimary = true
                )
            )
        } else {
            profiles
        }
    }
    val canCreateMore = QuotaAndLoyaltyEngine.canCreateAdditionalProfile(effectiveList.size, activeTier)
    val overLimitDueToDowngrade = effectiveList.size > maxProfiles

    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<CreatorProfileSlot?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Manage Profiles", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("manage_profiles_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "plan_limit_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (overLimitDueToDowngrade) BrandAmber else BrandEmerald.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${activeTier.displayName} Plan • ${effectiveList.size} / $maxProfiles Profiles",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = BrandGold.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = activeTier.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandGold,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        AnimatedHorizontalMetricBar(
                            label = "Profile Slot Capacity",
                            progress = StatisticsMath.computeMilestoneRatio(effectiveList.size.toLong(), maxProfiles.toLong()),
                            valueText = "${effectiveList.size} / $maxProfiles used",
                            barColor = BrandApertureMagenta,
                            secondaryColor = BrandStarGold,
                            barHeight = 9.dp
                        )
                        Text(
                            text = "Profile limits by plan: Free = 1 • Basic = 2 • Pro = 3 • Max = 6. All profiles stay securely under your single Google account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (overLimitDueToDowngrade) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BrandAmber.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "Your plan changed to ${activeTier.displayName} (limit $maxProfiles). None of your existing profiles were deleted — you can pick your active profile below or upgrade to add more.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandAmber,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        if (canCreateMore) {
                            Button(
                                onClick = { showCreateDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandCopper),
                                modifier = Modifier.fillMaxWidth().testTag("create_new_profile_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create New Profile", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onOpenUpgrade,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("upgrade_for_profiles_btn")
                            ) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = BrandGold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (activeTier == SubscriptionTier.MAX) {
                                        "Maximum 6 Profiles Reached"
                                    } else {
                                        "Upgrade Plan for More Profiles"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (deletionState.status == IdentityDeletionCoordinator.IdentityActionStatus.SWITCHING_BEFORE_DELETE ||
                deletionState.status == IdentityDeletionCoordinator.IdentityActionStatus.DELETING_CLOUD_DATA
            ) {
                item(key = "deletion_in_progress_banner") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = BrandAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = BrandAmber)
                            Text(
                                text = deletionState.message.ifBlank { "Permanently deleting identity..." },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (deletionState.errorMessage != null) {
                item(key = "deletion_error_banner") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = BrandCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = deletionState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandCoral,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onClearDeletionError) {
                                Text("Dismiss", color = BrandCoral, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            items(effectiveList, key = { it.id }) { slot ->
                val isActive = slot.id == activeProfile.activeProfileId.ifBlank { "primary" }
                val isHiddenLocally = slot.id in locallyHiddenIds && !isActive
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = if (isActive) BorderStroke(1.5.dp, BrandEmerald) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnimatedProfileAvatar(
                                initials = slot.displayName.take(2).ifBlank { "FG" },
                                mediaKey = slot.avatarPreset.ifBlank { "preset_studio" },
                                frameId = slot.equippedProfileFrameId.takeIf { it.isNotBlank() },
                                size = 50.dp,
                                renderMode = FrameRenderMode.STATIC
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(slot.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (isActive) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = BrandEmerald, modifier = Modifier.size(16.dp))
                                    }
                                    if (isHiddenLocally) {
                                        Surface(shape = RoundedCornerShape(50), color = BrandAmber.copy(alpha = 0.16f)) {
                                            Text(
                                                "Hidden",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrandAmber,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "@${slot.username} • ${slot.category}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${formatCompactCount(slot.followerCount)} followers • ${formatCompactCount(slot.coins)} coins",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandAmber
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isActive) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BrandEmerald.copy(alpha = 0.16f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text("Active Identity", color = BrandEmerald, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { onSwitchProfile(slot.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).testTag("switch_profile_${slot.id}")
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Switch")
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (isHiddenLocally) onRestoreHiddenIdentity(slot.id)
                                        else onHideIdentityLocally(slot.id)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("toggle_hide_profile_${slot.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isHiddenLocally) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (isHiddenLocally) "Show in switcher" else "Hide from switcher",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (effectiveList.size > 1) {
                                OutlinedButton(
                                    onClick = { deleteCandidate = slot },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.6f)),
                                    modifier = Modifier.testTag("delete_profile_${slot.id}")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Permanently delete identity", tint = BrandCoral, modifier = Modifier.size(18.dp))
                                }
                            } else {
                                OutlinedButton(onClick = {}, enabled = false, shape = RoundedCornerShape(10.dp)) {
                                    Icon(Icons.Default.Lock, contentDescription = "Only remaining identity", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var handle by remember { mutableStateOf("") }
        var bio by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Digital Creator") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create New Creator Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(50) },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_profile_name_input")
                    )
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it.lowercase().replace(Regex("[^a-z0-9._]"), "").take(30) },
                        label = { Text("Username (@handle)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_profile_handle_input")
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it.take(40) },
                        label = { Text("Niche / Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Digital Creator", "Gaming", "Music", "Fashion", "Travel", "Tech").forEach { niche ->
                            FilterChip(
                                selected = category.equals(niche, ignoreCase = true),
                                onClick = { category = niche },
                                label = { Text(niche, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(200) },
                        label = { Text("Bio") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateProfile(
                            name.ifBlank { "Creator Persona" },
                            handle.ifBlank { "creator_${System.currentTimeMillis() % 10000}" },
                            bio.ifBlank { "New creator identity on FameGram." },
                            category.ifBlank { "Digital Creator" }
                        )
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_profile_btn")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    deleteCandidate?.let { target ->
        var typedConfirmation by remember(target.id) { mutableStateOf("") }
        val isConfirmed = IdentityDeletionCoordinator.isExplicitConfirmationValid(typedConfirmation, target.username)
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Permanently Delete @${target.username}?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This permanently deletes ONLY the @${target.username} creator identity, its profile-scoped posts, stories, chats, and public search listing.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Your Google sign-in account, active subscriptions, redeemed Radium codes, and all other creator identities remain untouched. Shared communities owned by you will preserve member access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = typedConfirmation,
                        onValueChange = { typedConfirmation = it.take(40) },
                        label = { Text("Type @${target.username} to confirm") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_delete_identity_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(target.id, typedConfirmation.trim())
                        deleteCandidate = null
                    },
                    enabled = isConfirmed,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                    modifier = Modifier.testTag("confirm_permanent_delete_identity_btn")
                ) {
                    Text("Permanently Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}
