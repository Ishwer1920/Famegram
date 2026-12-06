package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.billing.BillingUiState
import com.example.core.formatExactNumber
import com.example.engine.CelebrityCatalog
import com.example.engine.ModerationEngine
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.AccountDeletionStatus
import com.example.model.AccountDeletionUiState
import com.example.model.AdminTeamMember
import com.example.model.ChatThread
import com.example.model.ModerationAppeal
import com.example.model.PlayerProfile
import com.example.ui.motion.GraphicsQualityMode
import com.example.ui.motion.MotionSettings
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandApertureMagenta
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandObsidianInk
import com.example.ui.theme.BrandStarGold
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.LiquidGlassSectionHeader
import com.example.ui.theme.PremiumLuxuryGradient
import com.example.ui.theme.StoryRingGradient
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemeModeSelectorGrid
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsSubpage(val title: String) {
    HUB("Settings"),
    ACCOUNT("Account"),
    APPEARANCE("App Appearance"),
    GRAPHICS_MOTION("Graphics & Motion"),
    LIVE_STORY("Live & Story Settings"),
    PRIVACY_SAFETY("Privacy & Security"),
    SUBSCRIPTIONS("Subscription Management"),
    HELP_SUPPORT("Help & Support"),
    ABOUT("About FameGram")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndSandboxScreen(
    profile: PlayerProfile,
    userEmail: String,
    billingState: BillingUiState = BillingUiState.Idle,
    isDeletingAccount: Boolean = false,
    chatThreads: List<ChatThread> = emptyList(),
    moderationAppeals: List<ModerationAppeal> = emptyList(),
    profileSlotCount: Int = 1,
    isAdminSessionActive: Boolean = false,
    isAdminBusy: Boolean = false,
    settingsSectionOrder: List<String> = emptyList(),
    onBack: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    selectedThemeMode: ThemeMode = if (profile.darkMode) ThemeMode.OBSIDIAN_BLACK else ThemeMode.EDITORIAL_WHITE,
    onSelectThemeMode: (ThemeMode) -> Unit = { mode -> onToggleDarkMode(mode.isDark) },
    onOpenPremium: () -> Unit = {},
    onOpenSandbox: () -> Unit = {},
    onOpenManageProfiles: () -> Unit = {},
    onOpenAdminDashboard: () -> Unit = {},
    onVerifyAdminAccess: (credential: String, onApproved: () -> Unit, onError: (String) -> Unit) -> Unit = { _, _, onErr ->
        onErr("Admin verification unavailable.")
    },
    onOpenNotificationSettings: () -> Unit = {},
    onLaunchSandboxPurchase: () -> Unit = {},
    onRestorePurchases: () -> Unit = {},
    onUnblockAccount: (String, String) -> Unit = { _, _ -> },
    onSubmitSecretCode: (String, onError: (String) -> Unit) -> Unit,
    onConfirmFollowerGenerator: (Long) -> Unit,
    onSetWorldSpeedMultiplier: (Long) -> Unit = {},
    onFastForwardWorldHours: (Long) -> Unit = {},
    onUpdateLiveAndStorySettings: (liveViewerCap: Long, storyTopViewersCount: Int) -> Unit = { _, _ -> },
    onSwitchGoogleAccount: () -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteActiveProfileOnly: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    accountDeletionState: AccountDeletionUiState = AccountDeletionUiState(),
    onCreatePreDeletionBackup: (onResult: (Boolean) -> Unit) -> Unit = { it(false) },
    onConfirmAccountDeletion: (backupCreated: Boolean) -> Unit = { onDeleteAccount() },
    onDismissAccountDeletionError: () -> Unit = {},
    pendingAdminInvitation: AdminTeamMember? = null,
    onAcceptAdminInvitation: () -> Unit = {},
    lastBackupEpochMs: Long = 0L,
    onBackupNow: () -> Unit = {},
    onImportBackupFile: () -> Unit = {},
    onSelectBackupFolder: () -> Unit = {},
    onOpenVerification: () -> Unit = {},
    motionSettings: MotionSettings = MotionSettings(),
    onUpdateMotionSettings: (MotionSettings) -> Unit = {},
    onOpenFrameStudio: () -> Unit = {}
) {
    var activeSubpage by remember { mutableStateOf(SettingsSubpage.HUB) }
    var accessCodeInput by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }

    val hasActivePremium = remember(profile.isPremium, profile.premiumSubscriptionStatus, profile.premiumExpiresAtEpochMs) {
        QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
    }
    val activeTier = remember(profile) { QuotaAndLoyaltyEngine.resolveActiveTier(profile) }
    val hasActiveSandbox = remember(profile.sandboxUnlimited, profile.sandboxExpiresAtEpochMs) {
        QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(profile)
    }
    val maxProfilesAllowed = remember(profile) { QuotaAndLoyaltyEngine.maxProfilesForProfile(profile) }
    val sandboxExpiryLabel = remember(profile.sandboxExpiresAtEpochMs) {
        if (profile.sandboxExpiresAtEpochMs > 0L) {
            SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(profile.sandboxExpiresAtEpochMs))
        } else {
            null
        }
    }

    var showGuidelinesDialog by remember { mutableStateOf(false) }
    var showPrivacyTermsDialog by remember { mutableStateOf(false) }
    var showSurrenderWarningStep1 by remember { mutableStateOf(false) }
    var showBackupChoiceStep2 by remember { mutableStateOf(false) }
    var showSurrenderConfirmStep3 by remember { mutableStateOf(false) }
    var preDeletionBackupCompleted by remember { mutableStateOf(false) }
    var isCreatingPreDeletionBackup by remember { mutableStateOf(false) }
    var showAdminAccessDialog by remember { mutableStateOf(false) }
    var adminCredentialInput by remember { mutableStateOf("") }
    var adminError by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = activeSubpage != SettingsSubpage.HUB) {
        activeSubpage = SettingsSubpage.HUB
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = activeSubpage.title,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        if (activeSubpage != SettingsSubpage.HUB) {
                            activeSubpage = SettingsSubpage.HUB
                        } else {
                            onBack()
                        }
                    },
                    modifier = Modifier.testTag("settings_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_list_${activeSubpage.name.lowercase()}"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeSubpage) {
                SettingsSubpage.HUB -> {
                    if (pendingAdminInvitation != null) {
                        item(key = "pending_admin_invitation") {
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pending_admin_invitation_banner"),
                                variant = GlassVariant.PREMIUM,
                                accentColor = BrandEmerald
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = BrandEmerald)
                                        Text(
                                            text = "Admin Invitation Pending",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Invited as ${pendingAdminInvitation.customRoleName.ifBlank { pendingAdminInvitation.rolePreset }} by ${pendingAdminInvitation.invitedByEmail.ifBlank { "FameGram Admin" }}.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Button(
                                        onClick = onAcceptAdminInvitation,
                                        enabled = !isAdminBusy,
                                        modifier = Modifier.testTag("accept_admin_invitation_btn")
                                    ) {
                                        Text("Accept Admin Role")
                                    }
                                }
                            }
                        }
                    }

                    // Compact Profile & Plan Summary Banner
                    item(key = "settings_hub_banner") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(PremiumLuxuryGradient)
                                .border(1.2.dp, BrandGold.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                                .clickable(onClick = onOpenPremium)
                                .padding(16.dp)
                                .testTag("settings_premium_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BrandGold, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (hasActivePremium) "FameGram ${activeTier.displayName}" else "FameGram Monthly Plans",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "@${profile.username} • ${if (hasActivePremium) activeTier.priceDisplay else "Basic ₹599 • Pro ₹999 • Max ₹1,999"}",
                                        color = Color(0xFFFFE7D4),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Surface(color = BrandGold, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = if (hasActivePremium) "MANAGE" else "PLANS",
                                        color = Color(0xFF1A1002),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 1. Account & Identity
                    item(key = "cat_header_account") {
                        LiquidGlassSectionHeader(title = "Account & Verification")
                    }
                    item(key = "hub_account") {
                        SettingsHubCategoryRow(
                            icon = Icons.Default.ManageAccounts,
                            iconTint = BrandAmber,
                            title = "Account",
                            subtitle = "Profiles ($profileSlotCount/$maxProfilesAllowed), backup, switch account & deletion",
                            testTag = "settings_cat_account",
                            onClick = { activeSubpage = SettingsSubpage.ACCOUNT }
                        )
                    }
                    item(key = "hub_verification") {
                        SettingsHubCategoryRow(
                            icon = Icons.Default.Verified,
                            iconTint = Color(0xFF3897F0),
                            title = "Verification Center",
                            subtitle = if (profile.verifiedBadge) "@${profile.username} is Verified" else "Application-only Blue Tick eligibility & status",
                            badge = if (profile.verifiedBadge) "VERIFIED" else null,
                            badgeColor = Color(0xFF3897F0),
                            testTag = "settings_verification_card",
                            onClick = onOpenVerification
                        )
                    }

                    // 2. Experience & Personalization
                    item(key = "cat_header_experience") {
                        LiquidGlassSectionHeader(title = "Appearance & Performance")
                    }
                    item(key = "hub_appearance") {
                        SettingsHubCategoryRow(
                            icon = Icons.Default.DarkMode,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = "App Appearance",
                            subtitle = "${selectedThemeMode.displayName} • Theme presets & Profile Frame Studio",
                            testTag = "settings_cat_appearance",
                            onClick = { activeSubpage = SettingsSubpage.APPEARANCE }
                        )
                    }
                    item(key = "hub_graphics") {
                        SettingsHubCategoryRow(
                            icon = Icons.Default.Speed,
                            iconTint = BrandViolet,
                            title = "Graphics & Motion",
                            subtitle = "${motionSettings.qualityMode.displayName} • Liquid Glass, frames & haptics",
                            testTag = "settings_motion_graphics_card",
                            onClick = { activeSubpage = SettingsSubpage.GRAPHICS_MOTION }
                        )
                    }

                    // 3. Creator Tools & Add-ons
                    item(key = "cat_header_creator") {
                        LiquidGlassSectionHeader(title = "Creator Tools & Membership")
                    }
                    item(key = "hub_sandbox") {
                        SettingsHubCategoryRow(
                            icon = if (hasActiveSandbox) Icons.Default.AutoAwesome else Icons.Default.Key,
                            iconTint = if (hasActiveSandbox) BrandEmerald else BrandCopper,
                            title = "Sandbox",
                            subtitle = if (hasActiveSandbox) {
                                "Active • Unlimited simulated coins & Follower Generator"
                            } else {
                                "Separate ₹99/mo add-on • Locked until subscribed"
                            },
                            badge = if (hasActiveSandbox) "ACTIVE" else billingState.sandboxFormattedPrice.ifBlank { "₹99/mo" },
                            badgeColor = if (hasActiveSandbox) BrandEmerald else BrandCopper,
                            testTag = "settings_open_sandbox_card",
                            onClick = onOpenSandbox
                        )
                    }
                    item(key = "hub_live_story") {
                        SettingsHubCategoryRow(
                            icon = Icons.Default.LiveTv,
                            iconTint = BrandCoral,
                            title = "Live & Story Settings",
                            subtitle = "Viewer cap (${profile.liveViewerCap / 1_000_000L}M) & Story top viewers (Top ${profile.storyTopViewersCount})",
                            testTag = "settings_cat_live_story",
                            onClick = { activeSubpage = SettingsSubpage.LIVE_STORY }
                        )
                    }
                    item(key = "hub_subscriptions") {
                        SettingsHubCategoryRow(
                            icon = Icons.Default.WorkspacePremium,
                            iconTint = BrandGold,
                            title = "Subscription Management",
                            subtitle = "${activeTier.displayName} plan, rolling 24h quotas & access codes",
                            testTag = "settings_cat_subscriptions",
                            onClick = { activeSubpage = SettingsSubpage.SUBSCRIPTIONS }
                        )
                    }

                    // 4. Alerts, Safety & Info
                    item(key = "cat_header_safety") {
                        LiquidGlassSectionHeader(title = "Alerts, Privacy & Info")
                    }
                    item(key = "hub_notifications") {
                        SettingsHubCategoryRow(
                            icon = Icons.Default.Notifications,
                            iconTint = BrandCoral,
                            title = "Notifications",
                            subtitle = "Push channels, Quiet Hours & alert categories",
                            testTag = "settings_open_notifications_btn",
                            onClick = onOpenNotificationSettings
                        )
                    }
                    item(key = "hub_privacy") {
                        SettingsHubCategoryRow(
                            icon = Icons.Default.Shield,
                            iconTint = BrandAmber,
                            title = "Privacy & Security",
                            subtitle = "Blocked accounts (${profile.blockedAccountIds.size}), appeals & policies",
                            testTag = "settings_cat_privacy",
                            onClick = { activeSubpage = SettingsSubpage.PRIVACY_SAFETY }
                        )
                    }
                    item(key = "hub_help") {
                        SettingsHubCategoryRow(
                            icon = Icons.AutoMirrored.Filled.HelpOutline,
                            iconTint = BrandEmerald,
                            title = "Help & Support",
                            subtitle = "Creator guides, Verification & Sandbox FAQs",
                            testTag = "settings_cat_help",
                            onClick = { activeSubpage = SettingsSubpage.HELP_SUPPORT }
                        )
                    }
                    item(key = "hub_about") {
                        SettingsHubCategoryRow(
                            icon = Icons.Default.Info,
                            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            title = "About FameGram",
                            subtitle = "v${BuildConfig.VERSION_NAME} • EVOKIN STUDIOS",
                            testTag = "settings_cat_about",
                            onClick = { activeSubpage = SettingsSubpage.ABOUT }
                        )
                    }

                    // Administrator Console & Developer Timeline Controls: ONLY visible to verified administrators
                    if (isAdminSessionActive) {
                        item(key = "hub_admin_verified_row") {
                            SettingsHubCategoryRow(
                                icon = Icons.Default.AdminPanelSettings,
                                iconTint = BrandEmerald,
                                title = "Admin Dashboard (Verified)",
                                subtitle = "Feature flags, user overrides, audit logs & timeline controls",
                                badge = "ADMIN",
                                badgeColor = BrandEmerald,
                                testTag = "settings_admin_access_card",
                                onClick = onOpenAdminDashboard
                            )
                        }
                    }
                }

                SettingsSubpage.ACCOUNT -> {
                    item(key = "manage_profiles_section") {
                        SettingsHubCategoryRow(
                            icon = Icons.Default.ManageAccounts,
                            iconTint = BrandAmber,
                            title = "Manage Profiles ($profileSlotCount / $maxProfilesAllowed)",
                            subtitle = "Switch creator personas • Free: 1 • Basic: 2 • Pro: 3 • Max: 6",
                            testTag = "settings_manage_profiles_card",
                            onClick = onOpenManageProfiles
                        )
                    }

                    item(key = "backup_device_storage_section") {
                        val lastBackupLabel = remember(lastBackupEpochMs) {
                            if (lastBackupEpochMs > 0L) {
                                SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US).format(Date(lastBackupEpochMs))
                            } else {
                                "Not backed up yet"
                            }
                        }
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), variant = GlassVariant.SETTINGS, contentPadding = PaddingValues(0.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Backup & Device Storage", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Saved to Documents/FameGram/ (.fgbackup) & Cloud Archive • Last backup: $lastBackupLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onBackupNow,
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandAmber),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Backup Now", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = onImportBackupFile,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Restore File")
                                    }
                                }
                                TextButton(
                                    onClick = onSelectBackupFolder,
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Grant Backup Folder Access (SAF)", color = BrandAmber)
                                }
                            }
                        }
                    }

                    item(key = "account_section") {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), variant = GlassVariant.SETTINGS, contentPadding = PaddingValues(0.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Cloud Save & Account Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Signed in as $userEmail\nSandbox-generated followers tracked: ${formatExactNumber(profile.sandboxGeneratedFollowersTotal.coerceAtLeast(profile.purchasedFollowers))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = onRestorePurchases,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_restore_purchases_button")
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Restore Google Play Purchases")
                                }
                                OutlinedButton(
                                    onClick = onSwitchGoogleAccount,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("switch_google_account_button")
                                ) {
                                    Icon(Icons.Default.SwitchAccount, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Switch Google Account")
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sign Out")
                                }
                                OutlinedButton(
                                    onClick = { showSurrenderWarningStep1 = true },
                                    enabled = !isDeletingAccount,
                                    border = BorderStroke(1.2.dp, BrandCoral.copy(alpha = 0.75f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("delete_account_button")
                                ) {
                                    if (isDeletingAccount) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = BrandCoral)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Deleting Account & Restarting...", color = BrandCoral, fontWeight = FontWeight.SemiBold)
                                    } else {
                                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Delete My Account / Surrender", color = BrandCoral, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSubpage.APPEARANCE -> {
                    item(key = "theme_selector_card") {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), variant = GlassVariant.SETTINGS, contentPadding = PaddingValues(0.dp)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("App Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${selectedThemeMode.displayName} • Instant live switch",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                ThemeModeSelectorGrid(
                                    selectedMode = selectedThemeMode,
                                    onSelectMode = { mode ->
                                        onSelectThemeMode(mode)
                                        onToggleDarkMode(mode.isDark)
                                    }
                                )
                            }
                        }
                    }

                    item(key = "appearance_frame_studio") {
                        SettingsHubCategoryRow(
                            icon = Icons.Default.AutoAwesome,
                            iconTint = BrandGold,
                            title = "Profile Frame Studio",
                            subtitle = "Customize 12 animated character, animal & royal frames",
                            testTag = "settings_open_frame_studio_btn",
                            onClick = onOpenFrameStudio
                        )
                    }
                }

                SettingsSubpage.GRAPHICS_MOTION -> {
                    item(key = "graphics_motion_controls") {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), variant = GlassVariant.SETTINGS, contentPadding = PaddingValues(0.dp)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Default.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Graphics & Liquid Glass Quality", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${motionSettings.qualityMode.displayName} • ${motionSettings.qualityMode.subtitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GraphicsQualityMode.entries.forEach { preset ->
                                        val selected = motionSettings.qualityMode == preset
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onUpdateMotionSettings(MotionSettings.forPreset(preset, motionSettings)) },
                                            label = {
                                                Text(
                                                    text = when (preset) {
                                                        GraphicsQualityMode.BATTERY_SAVER -> "Battery"
                                                        GraphicsQualityMode.BALANCED -> "Balanced"
                                                        GraphicsQualityMode.ULTRA_EXPERIENCE -> "Ultra"
                                                    },
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("graphics_preset_${preset.name.lowercase()}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                MotionToggleRow(
                                    title = "Liquid Glass Effects",
                                    subtitle = "Translucent layered glass surfaces & floating navigation lens",
                                    checked = motionSettings.glassBlurEnabled,
                                    testTag = "toggle_glass_blur",
                                    onCheckedChange = { onUpdateMotionSettings(motionSettings.copy(glassBlurEnabled = it)) }
                                )
                                MotionToggleRow(
                                    title = "Animated Profile Frames",
                                    subtitle = "Animate equipped Pro & Max profile avatar rings",
                                    checked = motionSettings.animatedProfileFramesEnabled,
                                    testTag = "toggle_animated_frames",
                                    onCheckedChange = { onUpdateMotionSettings(motionSettings.copy(animatedProfileFramesEnabled = it)) }
                                )
                                MotionToggleRow(
                                    title = "Celebration Particles",
                                    subtitle = "Achievement medal sparkles, heart bursts & confetti",
                                    checked = motionSettings.celebrationParticlesEnabled,
                                    testTag = "toggle_celebration_particles",
                                    onCheckedChange = { onUpdateMotionSettings(motionSettings.copy(celebrationParticlesEnabled = it)) }
                                )
                                MotionToggleRow(
                                    title = "Haptic Feedback",
                                    subtitle = "Tactile confirmation on likes, saves & frame equips",
                                    checked = motionSettings.hapticFeedbackEnabled,
                                    testTag = "toggle_haptic_feedback",
                                    onCheckedChange = { onUpdateMotionSettings(motionSettings.copy(hapticFeedbackEnabled = it)) }
                                )
                                MotionToggleRow(
                                    title = "Reduced Motion",
                                    subtitle = "Disable continuous animations & use solid glass fallback",
                                    checked = motionSettings.reducedMotionEnabled,
                                    testTag = "toggle_reduced_motion",
                                    onCheckedChange = { onUpdateMotionSettings(motionSettings.copy(reducedMotionEnabled = it)) }
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Animation Intensity", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "${(motionSettings.animationIntensity * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Slider(
                                        value = motionSettings.animationIntensity,
                                        onValueChange = { onUpdateMotionSettings(motionSettings.copy(animationIntensity = it.coerceIn(0.5f, 1.5f))) },
                                        valueRange = 0.5f..1.5f,
                                        enabled = !motionSettings.reducedMotionEnabled,
                                        modifier = Modifier.testTag("slider_animation_intensity")
                                    )
                                }
                            }
                        }
                    }
                }

                SettingsSubpage.LIVE_STORY -> {
                    item(key = "creator_simulation_and_moderation_prefs") {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), variant = GlassVariant.SETTINGS, contentPadding = PaddingValues(0.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Live & Story Creator Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Live Concurrent Viewer Cap (up to 100M)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        10_000_000L to "10M",
                                        50_000_000L to "50M",
                                        80_000_000L to "80M",
                                        100_000_000L to "100M"
                                    ).forEach { (cap, label) ->
                                        FilterChip(
                                            selected = profile.liveViewerCap == cap,
                                            onClick = { onUpdateLiveAndStorySettings(cap, profile.storyTopViewersCount) },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Text(
                                    text = "Story Top Viewers Limit (for 1M+ follower accounts)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(35, 50, 75, 100).forEach { count ->
                                        FilterChip(
                                            selected = profile.storyTopViewersCount == count,
                                            onClick = { onUpdateLiveAndStorySettings(profile.liveViewerCap, count) },
                                            label = { Text("Top $count") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSubpage.PRIVACY_SAFETY -> {
                    item(key = "safety_and_policies") {
                        val blockedThreads = remember(chatThreads) {
                            chatThreads.filter { ModerationEngine.isConversationBlocked(it) }
                        }
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), variant = GlassVariant.SETTINGS, contentPadding = PaddingValues(0.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Shield, contentDescription = null, tint = BrandAmber)
                                    Text("Safety, Moderation & Policies", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }

                                if (profile.blockedAccountIds.isNotEmpty()) {
                                    Text(
                                        text = "Blocked Accounts (${profile.blockedAccountIds.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BrandCoral,
                                        fontWeight = FontWeight.Bold
                                    )
                                    profile.blockedAccountIds.forEach { accId ->
                                        val persona = CelebrityCatalog.findById(accId)
                                        val handle = persona?.handle ?: accId
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Icon(Icons.Default.Block, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(16.dp))
                                                Text("@$handle", style = MaterialTheme.typography.bodyMedium)
                                            }
                                            TextButton(onClick = { onUnblockAccount(accId, handle) }) {
                                                Text("Unblock")
                                            }
                                        }
                                    }
                                    HorizontalDivider()
                                } else {
                                    Text(
                                        text = "No blocked accounts. You can block or report any simulated account from its profile or feed menu.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (blockedThreads.isNotEmpty() || moderationAppeals.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text(
                                        text = "Blocked AI Conversations & Appeals (${blockedThreads.size} blocked • ${moderationAppeals.size} appeals)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    blockedThreads.forEach { t ->
                                        Text(
                                            text = "• ${t.contactName} (@${t.contactHandle}) — Appeal: ${t.appealStatus.ifBlank { "NOT SUBMITTED" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showGuidelinesDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Guidelines", style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = { showPrivacyTermsDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Privacy & Terms", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSubpage.SUBSCRIPTIONS -> {
                    item(key = "quota_overview") {
                        DailyQuotaOverviewCard(
                            profile = profile,
                            onUpgradeClick = onOpenPremium
                        )
                    }

                    item(key = "sandbox_addon_summary") {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            variant = GlassVariant.PREMIUM,
                            accentColor = if (hasActiveSandbox) BrandEmerald else BrandCopper
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Sandbox Monthly Add-on", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    LiquidGlassPill(accentColor = if (hasActiveSandbox) BrandEmerald else BrandCopper) {
                                        Text(
                                            text = if (hasActiveSandbox) {
                                                if (sandboxExpiryLabel != null) "ACTIVE UNTIL $sandboxExpiryLabel" else "ACTIVE"
                                            } else {
                                                billingState.sandboxFormattedPrice.ifBlank { "₹99/mo" }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (hasActiveSandbox) BrandEmerald else BrandCopper,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Separate ₹99/month subscription unlocking Unlimited Simulated Coins and the tier-based Follower Generator inside Settings → Sandbox.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onOpenSandbox,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (hasActiveSandbox) BrandEmerald else BrandCopper
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_sandbox_open_btn")
                                ) {
                                    Text(
                                        text = if (hasActiveSandbox) "Open Sandbox Control Center" else "View Sandbox Membership",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    item(key = "redeem_access_code_card") {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), variant = GlassVariant.SETTINGS, contentPadding = PaddingValues(0.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Redeem Access Code (Basic / Pro / Max / Sandbox)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = accessCodeInput,
                                        onValueChange = {
                                            accessCodeInput = it
                                            codeError = null
                                        },
                                        label = { Text("Enter Access Code") },
                                        singleLine = true,
                                        isError = codeError != null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("sandbox_secret_code_input")
                                    )
                                    Button(
                                        onClick = {
                                            onSubmitSecretCode(accessCodeInput) { err ->
                                                codeError = err
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandViolet),
                                        modifier = Modifier
                                            .height(54.dp)
                                            .testTag("sandbox_secret_code_confirm")
                                    ) {
                                        Text("Redeem", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (codeError != null) {
                                    Text(
                                        text = codeError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.testTag("sandbox_secret_code_error")
                                    )
                                }
                                OutlinedButton(
                                    onClick = onRestorePurchases,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Restore Google Play Purchases")
                                }
                            }
                        }
                    }
                }

                SettingsSubpage.HELP_SUPPORT -> {
                    item(key = "help_faq_card") {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), variant = GlassVariant.SETTINGS, contentPadding = PaddingValues(0.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Creator Help & Guides", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                HelpGuideItem(
                                    title = "Blue Tick Verification",
                                    body = "Blue Ticks are strictly application-based. Reach 1,000+ followers, complete your bio, publish at least 1 post, and submit an application in Settings → Verification Center."
                                )
                                HelpGuideItem(
                                    title = "Sandbox Mode & Follower Generator",
                                    body = "Sandbox is a standalone ₹99/month add-on providing unlimited simulated coins and tier-based Follower Generator quotas (resets daily at midnight). Your earned coin wallet stays untouched."
                                )
                                HelpGuideItem(
                                    title = "Profile Frames & Flex Trophies",
                                    body = "Equip animated profile frames in Profile Frame Studio (Pro unlocks 3 frames, Max unlocks all 12). Flex Milestone plaques and streak trophies live inside Creator Center."
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showGuidelinesDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Guidelines")
                                    }
                                    OutlinedButton(
                                        onClick = { showPrivacyTermsDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Privacy & Terms")
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSubpage.ABOUT -> {
                    item(key = "evokin_studios_brand_card") {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_evokin_studios_card"),
                            variant = GlassVariant.PREMIUM,
                            accentColor = BrandStarGold
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(StoryRingGradient)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(BrandObsidianInk)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_launcher_mark),
                                        contentDescription = "FameGram Logo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "FameGram • EVOKIN STUDIOS",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Liquid Glass Creator Social Simulation crafted by EVOKIN STUDIOS.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Administrator Verification Entry
                    item(key = "admin_access_section") {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isAdminSessionActive) {
                                        onOpenAdminDashboard()
                                    } else {
                                        adminCredentialInput = ""
                                        adminError = null
                                        showAdminAccessDialog = true
                                    }
                                }
                                .testTag("settings_admin_access_card"),
                            variant = GlassVariant.SETTINGS,
                            accentColor = if (isAdminSessionActive) BrandEmerald else BrandViolet
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = if (isAdminSessionActive) BrandEmerald else BrandViolet
                                    )
                                    Column {
                                        Text(
                                            text = if (isAdminSessionActive) "Admin Dashboard (Active)" else "Administrator Sign-In",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isAdminSessionActive) {
                                                "Verified administrator session active"
                                            } else {
                                                "Authorized FameGram administrators only (server-verified)"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = if (isAdminSessionActive) "Open" else "Verify",
                                    color = if (isAdminSessionActive) BrandEmerald else BrandViolet,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // STRICTLY ADMIN-ONLY DEVELOPER TIMELINE CONTROLS (NEVER SHOWN TO REGULAR USERS)
                    if (isAdminSessionActive) {
                        item(key = "dev_timeline_controls") {
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_dev_timeline_controls"),
                                variant = GlassVariant.PREMIUM,
                                accentColor = BrandAmber
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Speed, contentDescription = null, tint = BrandAmber)
                                        Text(
                                            "Admin Timeline Controls",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Restricted to verified administrators. Adjust simulation clock speed or fast-forward world time for diagnostics.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(1L, 10L, 60L).forEach { mult ->
                                            FilterChip(
                                                selected = profile.worldSpeedMultiplier == mult,
                                                onClick = { onSetWorldSpeedMultiplier(mult) },
                                                label = { Text("${mult}x Speed") },
                                                modifier = Modifier.testTag("dev_speed_${mult}x")
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(1L to "+1h", 6L to "+6h", 24L to "+24h").forEach { (hrs, lbl) ->
                                            OutlinedButton(
                                                onClick = { onFastForwardWorldHours(hrs) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("dev_ff_${hrs}h")
                                            ) {
                                                Text("Jump $lbl")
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
    }

    // ─── Dialogs ─────────────────────────────────────────────────────────────

    if (showGuidelinesDialog) {
        AlertDialog(
            onDismissRequest = { showGuidelinesDialog = false },
            title = { Text("Community Guidelines & AI Disclosure") },
            text = {
                Text(
                    "1. Fictional Simulation: All followers, brand deals, likes, and celebrity/influencer/rival chats inside FameGram are AI-simulated for gameplay and entertainment.\n\n" +
                        "2. Respectful Content: Keep captions, comments, and chats respectful and free from hate speech, harassment, or illegal content.\n\n" +
                        "3. Safety Controls: You can report any post or block any simulated persona at any time from the content menu."
                )
            },
            confirmButton = {
                TextButton(onClick = { showGuidelinesDialog = false }) { Text("Understood") }
            }
        )
    }

    if (showPrivacyTermsDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyTermsDialog = false },
            title = { Text("Privacy Policy & Terms") },
            text = {
                Text(
                    "Your FameGram career profile, posts, stories, and DM history are stored privately in Firebase Firestore scoped exclusively to your signed-in Google UID.\n\n" +
                        "Media picked from your gallery via Android Photo Picker is stored locally in app-private files. No broad gallery permissions are requested.\n\n" +
                        "FameGram monthly plans (Basic ₹599, Pro ₹999, Max ₹1,999) and the separate Sandbox Monthly Membership (₹99/month) are processed securely through Google Play Billing with server-side verification."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyTermsDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAdminAccessDialog) {
        AlertDialog(
            onDismissRequest = { if (!isAdminBusy) showAdminAccessDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = BrandViolet,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = { Text("Administrator Verification", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your administrator passphrase. Access is strictly verified against the server admin allowlist and rate-limited against repeated failed attempts.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = adminCredentialInput,
                        onValueChange = {
                            adminCredentialInput = it
                            adminError = null
                        },
                        label = { Text("Admin Passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = adminError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_credential_input")
                    )
                    if (adminError != null) {
                        Text(
                            text = adminError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("admin_credential_error")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVerifyAdminAccess(
                            adminCredentialInput,
                            {
                                adminCredentialInput = ""
                                showAdminAccessDialog = false
                                onOpenAdminDashboard()
                            },
                            { err -> adminError = err }
                        )
                    },
                    enabled = !isAdminBusy && adminCredentialInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandViolet),
                    modifier = Modifier.testTag("admin_credential_submit")
                ) {
                    if (isAdminBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Text("Verify & Enter", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAdminAccessDialog = false },
                    enabled = !isAdminBusy
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showSurrenderWarningStep1) {
        val activePlanNote = if (hasActivePremium || hasActiveSandbox) {
            "Google Play Subscription Notice: Deleting your FameGram account does NOT automatically cancel Google Play Billing subscriptions. Cancel auto-renewal inside Google Play Store → Payments & Subscriptions if you no longer wish to be billed. If you keep an active Google Play subscription and recreate an account on the same Google Play account, tap 'Restore Google Play Purchases' to restore it via verified purchase-token ownership."
        } else {
            "Google Play Subscription Notice: Deleting your FameGram account and managing Google Play subscriptions are separate actions. Any active Google Play subscription can be restored only through verified Google Play 'Restore Purchases' (never email-only matching)."
        }
        AlertDialog(
            onDismissRequest = { showSurrenderWarningStep1 = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = BrandCoral,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Delete Account or Profile?",
                    color = BrandCoral,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Deleting your entire FameGram account permanently erases your cloud profile, secondary profiles, posts, reels, stories, AI chats, sponsorships, coins, and notifications, and restarts from 0."
                    )
                    if (profileSlotCount > 1) {
                        OutlinedButton(
                            onClick = {
                                showSurrenderWarningStep1 = false
                                onDeleteActiveProfileOnly()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("delete_this_profile_only_button")
                        ) {
                            Text("Delete This Profile Only (Keep Account & Plan)")
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BrandEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = activePlanNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSurrenderWarningStep1 = false
                        preDeletionBackupCompleted = false
                        showBackupChoiceStep2 = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                    modifier = Modifier.testTag("surrender_step1_continue")
                ) {
                    Text("Continue", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSurrenderWarningStep1 = false },
                    modifier = Modifier.testTag("surrender_step1_cancel")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBackupChoiceStep2) {
        AlertDialog(
            onDismissRequest = { if (!isCreatingPreDeletionBackup) showBackupChoiceStep2 = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = BrandAmber,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = { Text("Back Up Your Data First?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Before permanently deleting your account, you can save an offline backup copy of your profiles, posts, stories, and communities to your device.")
                    if (isCreatingPreDeletionBackup) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Creating your backup...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (preDeletionBackupCompleted) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BrandEmerald.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Backup saved safely (${accountDeletionState.backupFilePath.orEmpty().ifBlank { "Documents/FameGram" }}). You can now proceed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandEmerald,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            isCreatingPreDeletionBackup = true
                            onCreatePreDeletionBackup { ok ->
                                isCreatingPreDeletionBackup = false
                                preDeletionBackupCompleted = ok
                                if (ok) {
                                    showBackupChoiceStep2 = false
                                    showSurrenderConfirmStep3 = true
                                }
                            }
                        },
                        enabled = !isCreatingPreDeletionBackup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_backup_first_btn")
                    ) {
                        Text("Create a backup first", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            preDeletionBackupCompleted = false
                            showBackupChoiceStep2 = false
                            showSurrenderConfirmStep3 = true
                        },
                        enabled = !isCreatingPreDeletionBackup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_continue_without_backup_btn")
                    ) {
                        Text("Continue without backup")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showBackupChoiceStep2 = false },
                    enabled = !isCreatingPreDeletionBackup
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showSurrenderConfirmStep3) {
        AlertDialog(
            onDismissRequest = { showSurrenderConfirmStep3 = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    tint = BrandCoral,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Are you sure you want to permanently delete this account?",
                    color = BrandCoral,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This action permanently erases your FameGram profiles, posts, reels, stories, messages, and notifications. Google Play subscriptions must be cancelled separately in Google Play Store.")
                    if (preDeletionBackupCompleted) {
                        Text(
                            text = "Backup created: ${accountDeletionState.backupFilePath.orEmpty().ifBlank { "Documents/FameGram" }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandEmerald
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSurrenderConfirmStep3 = false
                        onConfirmAccountDeletion(preDeletionBackupCompleted)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                    modifier = Modifier.testTag("surrender_step2_confirm")
                ) {
                    Text("Yes, Delete Account", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSurrenderConfirmStep3 = false },
                    modifier = Modifier.testTag("surrender_step2_cancel")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (accountDeletionState.isInProgress || accountDeletionState.status == AccountDeletionStatus.FAILED_REQUIRES_RETRY) {
        AlertDialog(
            onDismissRequest = {
                if (accountDeletionState.status == AccountDeletionStatus.FAILED_REQUIRES_RETRY) {
                    onDismissAccountDeletionError()
                }
            },
            title = {
                Text(
                    text = if (accountDeletionState.status == AccountDeletionStatus.FAILED_REQUIRES_RETRY) {
                        "Deletion Needs Retry"
                    } else {
                        "Deleting Account"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (accountDeletionState.isInProgress) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = accountDeletionState.statusMessage.ifBlank {
                                    "Your account deletion is being processed."
                                }
                            )
                        }
                    } else {
                        Text(
                            text = accountDeletionState.lastError.orEmpty().ifBlank {
                                "Connection problem. Please try again."
                            },
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                if (accountDeletionState.status == AccountDeletionStatus.FAILED_REQUIRES_RETRY) {
                    Button(
                        onClick = { onConfirmAccountDeletion(accountDeletionState.backupRequested) },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                        modifier = Modifier.testTag("account_deletion_retry_btn")
                    ) {
                        Text("Retry Deletion", color = Color.White)
                    }
                }
            },
            dismissButton = {
                if (accountDeletionState.status == AccountDeletionStatus.FAILED_REQUIRES_RETRY) {
                    TextButton(onClick = onDismissAccountDeletionError) {
                        Text("Close")
                    }
                }
            }
        )
    }
}

@Composable
private fun SettingsHubCategoryRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badge: String? = null,
    badgeColor: Color = BrandEmerald,
    testTag: String,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        variant = GlassVariant.SETTINGS,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            if (badge != null) {
                LiquidGlassPill(accentColor = badgeColor) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HelpGuideItem(
    title: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MotionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
