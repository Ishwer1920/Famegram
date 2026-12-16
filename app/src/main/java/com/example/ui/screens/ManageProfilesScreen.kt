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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.engine.AvatarCatalog
import com.example.engine.CelebrityCatalog
import com.example.engine.CelebrityStarModeEngine
import com.example.engine.IdentityDeletionCoordinator
import com.example.model.ContactRole
import com.example.model.DirectoryPersona
import com.example.ui.frames.AnimatedProfileAvatar
import com.example.ui.frames.FrameRenderMode
import com.example.ui.theme.BrandStarGold
import com.example.ui.theme.BrandSunsetCoral

import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.Switch
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.engine.EntitlementResolver
import com.example.engine.PromotionAndWalletEngine
import com.example.model.GlobalAdminConfig
import com.example.model.PromotionPlan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageProfilesScreen(
    activeProfile: PlayerProfile,
    profiles: List<CreatorProfileSlot>,
    onBack: () -> Unit,
    onCreateProfile: (displayName: String, username: String, bio: String, category: String, switchImmediately: Boolean) -> Unit,
    onSwitchProfile: (profileId: String) -> Unit,
    onDeleteProfile: (profileId: String, confirmUsername: String) -> Unit,
    onOpenUpgrade: () -> Unit,
    locallyHiddenIds: Set<String> = emptySet(),
    deletionState: IdentityDeletionCoordinator.IdentityDeletionUiState = IdentityDeletionCoordinator.IdentityDeletionUiState(),
    onHideIdentityLocally: (String) -> Unit = {},
    onRestoreHiddenIdentity: (String) -> Unit = {},
    onClearDeletionError: () -> Unit = {},
    onCreateCelebrityProfile: (DirectoryPersona) -> Unit = {},
    globalConfig: GlobalAdminConfig = GlobalAdminConfig(),
    onPromoteProfile: (CreatorProfileSlot, PromotionPlan, Long, (Boolean, String) -> Unit) -> Unit = { _, _, _, _ -> }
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
                    isPrimary = true,
                    verifiedBadge = activeProfile.verifiedBadge,
                    creatorBadgeTier = activeProfile.creatorBadgeTier,
                    isCelebrityProfile = activeProfile.isCelebrityProfile,
                    celebrityPersonaId = activeProfile.celebrityPersonaId,
                    celebrityTrialStartedAtEpochMs = activeProfile.celebrityTrialStartedAtEpochMs
                )
            )
        } else {
            profiles
        }
    }
    val canCreateMore = QuotaAndLoyaltyEngine.canCreateAdditionalProfile(effectiveList.size, activeTier)
    val overLimitDueToDowngrade = effectiveList.size > maxProfiles
    val starEligibility = remember(activeProfile, effectiveList) {
        CelebrityStarModeEngine.evaluate(activeProfile, effectiveList)
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showCelebrityPickerDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<CreatorProfileSlot?>(null) }
    var promoteTargetSlot by remember { mutableStateOf<CreatorProfileSlot?>(null) }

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

            item(key = "celebrity_star_mode_card") {
                val starReady = starEligibility.allowed && canCreateMore
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = BrandGold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, if (starReady) BrandGold else BrandAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BrandGold, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Celebrity Star Mode",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (starReady) BrandGold else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = when (starEligibility.tier) {
                                        SubscriptionTier.FREE -> "LOCKED"
                                        SubscriptionTier.BASIC -> if (starEligibility.isBasicTrialActive) "48H TRIAL" else if (starEligibility.isBasicTrialExpired) "TRIAL USED" else "48H TRIAL"
                                        SubscriptionTier.PRO -> "${starEligibility.activeCelebritySlots}/1 STAR"
                                        SubscriptionTier.MAX -> "${starEligibility.activeCelebritySlots}/3 STARS"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (starReady) Color(0xFF1A1002) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = starEligibility.statusSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Play as Cristiano, Messi, Lady Gaga, Marvel & DC icons with full fanbases. Basic = 1x 48h trial • Pro = 1 Star • Max = 3 Stars.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (starReady) {
                            Button(
                                onClick = { showCelebrityPickerDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("play_as_celebrity_star_btn")
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFF1A1002))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (starEligibility.tier == SubscriptionTier.BASIC) "Start 48h Celebrity Star Trial" else "Play as Celebrity Star",
                                    color = Color(0xFF1A1002),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        } else if (starEligibility.allowed && !canCreateMore) {
                            OutlinedButton(
                                onClick = onOpenUpgrade,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Profile Slot Limit Reached ($maxProfiles) • Upgrade or Free a Slot", fontWeight = FontWeight.Bold)
                            }
                        } else if (starEligibility.tier == SubscriptionTier.FREE || starEligibility.isBasicTrialExpired || starEligibility.tier == SubscriptionTier.PRO) {
                            OutlinedButton(
                                onClick = onOpenUpgrade,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("celebrity_star_upgrade_btn")
                            ) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = BrandGold)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (starEligibility.tier == SubscriptionTier.PRO) "Upgrade to Max for 3 Celebrity Stars" else "Unlock Celebrity Star Mode",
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
                val isSlotUsable = CelebrityStarModeEngine.isCelebritySlotUsable(activeProfile, slot)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = when {
                        isActive -> BorderStroke(1.5.dp, BrandEmerald)
                        slot.isCelebrityProfile -> BorderStroke(1.dp, BrandGold.copy(alpha = 0.55f))
                        else -> null
                    },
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
                                    Text(
                                        text = slot.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isActive) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = BrandEmerald, modifier = Modifier.size(16.dp))
                                    }
                                    if (slot.isCelebrityProfile) {
                                        Surface(shape = RoundedCornerShape(50), color = BrandGold.copy(alpha = 0.22f)) {
                                            Text(
                                                text = "STAR",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrandGold,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append("${formatCompactCount(slot.followerCount)} followers • ${formatCompactCount(slot.coins)} coins")
                                        if (slot.isCelebrityProfile && activeTier == SubscriptionTier.BASIC && slot.celebrityTrialStartedAtEpochMs > 0L) {
                                            append(" • ")
                                            append(CelebrityStarModeEngine.remainingTrialLabel(slot.celebrityTrialStartedAtEpochMs))
                                        }
                                    },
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
                            } else if (!isSlotUsable) {
                                OutlinedButton(
                                    onClick = onOpenUpgrade,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).testTag("locked_celeb_profile_${slot.id}")
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = BrandGold, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Upgrade to Unlock", color = BrandGold, fontWeight = FontWeight.Bold)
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
                                    onClick = { promoteTargetSlot = slot },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.65f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.testTag("promote_profile_${slot.id}")
                                ) {
                                    Icon(Icons.Default.Campaign, contentDescription = "Promote @${slot.username}", tint = BrandAmber, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Promote", color = BrandAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
        var switchImmediately by remember { mutableStateOf(true) }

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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Switch to this profile right away",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = switchImmediately,
                            onCheckedChange = { switchImmediately = it },
                            modifier = Modifier.testTag("create_profile_switch_toggle")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateProfile(
                            name.ifBlank { "Creator Persona" },
                            handle.ifBlank { "creator_${System.currentTimeMillis() % 10000}" },
                            bio.ifBlank { "New creator identity on FameGram." },
                            category.ifBlank { "Digital Creator" },
                            switchImmediately
                        )
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_profile_btn")
                ) {
                    Text(if (switchImmediately) "Create & Switch" else "Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    promoteTargetSlot?.let { targetSlot ->
        var selectedPlan by remember(targetSlot.id) { mutableStateOf(PromotionPlan.SMALL) }
        var isSubmitting by remember(targetSlot.id) { mutableStateOf(false) }
        val hasSandbox = remember(activeProfile) { EntitlementResolver.hasActiveSandbox(activeProfile) }
        val preview = remember(targetSlot.id, selectedPlan, activeProfile.followerCount, globalConfig) {
            PromotionAndWalletEngine.buildProfilePromotionPreview(
                targetSlot = targetSlot,
                plan = selectedPlan,
                activeProfile = activeProfile,
                adminConfig = globalConfig
            )
        }
        val canAfford = EntitlementResolver.canAffordVirtualSpend(activeProfile, preview.coinCost)
        ModalBottomSheet(onDismissRequest = { if (!isSubmitting) promoteTargetSlot = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("promote_sibling_profile_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Cross-Promote @${targetSlot.username}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (hasSandbox) {
                        "Use your @${activeProfile.username} Sandbox Coins to boost @${targetSlot.username}'s followers & profile visits."
                    } else {
                        "Spend coins from @${activeProfile.username} (Bal: ${formatCompactCount(activeProfile.coins)}) to grow @${targetSlot.username} organically."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PromotionPlan.entries.forEach { plan ->
                    val planPreview = PromotionAndWalletEngine.buildProfilePromotionPreview(
                        targetSlot = targetSlot,
                        plan = plan,
                        activeProfile = activeProfile,
                        adminConfig = globalConfig
                    )
                    val isSelected = selectedPlan == plan
                    Surface(
                        onClick = { selectedPlan = plan },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) BrandAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (isSelected) BrandAmber else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth().testTag("profile_promo_plan_${plan.id.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.label, fontWeight = FontWeight.Bold)
                                Text(
                                    "${plan.durationHours}h • Est. ${formatCompactCount(planPreview.estimatedReachMin)}–${formatCompactCount(planPreview.estimatedReachMax)} reach",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (hasSandbox) "FREE (Sandbox)" else "${planPreview.coinCost} Coins",
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandGold
                            )
                        }
                    }
                }
                Text(
                    text = preview.disclaimer,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        isSubmitting = true
                        onPromoteProfile(targetSlot, selectedPlan, preview.coinCost) { _, _ ->
                            isSubmitting = false
                            promoteTargetSlot = null
                        }
                    },
                    enabled = canAfford && !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandAmber, contentColor = Color.Black),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_promote_sibling_btn")
                ) {
                    Text(
                        text = if (isSubmitting) "Launching..." else if (hasSandbox) "Start ${selectedPlan.label} (Sandbox)" else "Promote @${targetSlot.username} • ${preview.coinCost} Coins",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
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

    if (showCelebrityPickerDialog) {
        var searchQuery by remember { mutableStateOf("") }
        var selectedFilter by remember { mutableStateOf("All") }
        val existingCelebIds = remember(effectiveList) {
            effectiveList.mapNotNull { it.celebrityPersonaId.takeIf(String::isNotBlank) }.toSet()
        }
        val celebrityPool = remember(searchQuery, selectedFilter) {
            val allCelebs = CelebrityCatalog.DIRECTORY.filter { it.role == ContactRole.CELEBRITY }
            val filteredCat = when (selectedFilter) {
                "Marvel & DC" -> allCelebs.filter { CelebrityCatalog.matchesCategory(it, "Marvel & DC") }
                "Music" -> allCelebs.filter { it.niche.contains("Music", ignoreCase = true) }
                "Sports" -> allCelebs.filter { it.niche.contains("Sport", ignoreCase = true) || it.niche.contains("Fitness", ignoreCase = true) }
                else -> allCelebs
            }
            val q = searchQuery.trim().lowercase().removePrefix("@")
            if (q.isEmpty()) filteredCat
            else filteredCat.filter {
                it.name.lowercase().contains(q) || it.handle.lowercase().contains(q) || it.niche.lowercase().contains(q)
            }
        }

        AlertDialog(
            onDismissRequest = { showCelebrityPickerDialog = false },
            title = {
                Text(
                    text = if (starEligibility.tier == SubscriptionTier.BASIC) {
                        "Pick Celebrity (48h Trial)"
                    } else {
                        "Choose Celebrity Star"
                    },
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(40) },
                        placeholder = { Text("Search Ronaldo, Gaga, Iron Man...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("celebrity_picker_search")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("All", "Marvel & DC", "Music", "Sports").forEach { cat ->
                            FilterChip(
                                selected = selectedFilter == cat,
                                onClick = { selectedFilter = cat },
                                label = { Text(cat, fontSize = 11.sp) }
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(celebrityPool, key = { it.id }) { persona ->
                            val alreadyCreated = persona.id in existingCelebIds
                            Surface(
                                onClick = {
                                    if (!alreadyCreated) {
                                        showCelebrityPickerDialog = false
                                        onCreateCelebrityProfile(persona)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (alreadyCreated) BrandEmerald.copy(alpha = 0.5f) else BrandGold.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("celebrity_star_pick_${persona.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CreatorAvatar(
                                        initials = persona.initials,
                                        mediaKey = AvatarCatalog.avatarKeyForPersona(persona),
                                        colorHex = persona.avatarColorHex,
                                        size = 44.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = persona.name,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                                        }
                                        Text(
                                            text = "@${persona.handle} • ${formatCompactCount(persona.simulatedFollowers)} followers",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandAmber
                                        )
                                        Text(
                                            text = persona.niche,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (alreadyCreated) {
                                        Text("Active", style = MaterialTheme.typography.labelSmall, color = BrandEmerald, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCelebrityPickerDialog = false }) { Text("Close") }
            }
        )
    }
}
