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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.billing.BillingUiState
import com.example.core.formatCompactCount
import com.example.core.formatExactNumber
import com.example.engine.CelebrityCatalog
import com.example.engine.FollowerSimulationEngine
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.PlayerProfile
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoinGold
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.PremiumLuxuryGradient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val GENERATOR_PRESETS = listOf(
    100L, 500L, 1_000L, 5_000L, 10_000L, 50_000L, 100_000L, 1_000_000L, 10_000_000L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndSandboxScreen(
    profile: PlayerProfile,
    userEmail: String,
    billingState: BillingUiState = BillingUiState.Idle,
    isDeletingAccount: Boolean = false,
    onBack: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onOpenPremium: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onLaunchSandboxPurchase: () -> Unit = {},
    onRestorePurchases: () -> Unit = {},
    onUnblockAccount: (String, String) -> Unit = { _, _ -> },
    onSubmitSecretCode: (String, onError: (String) -> Unit) -> Unit,
    onConfirmFollowerGenerator: (Long) -> Unit,
    onSetWorldSpeedMultiplier: (Long) -> Unit = {},
    onFastForwardWorldHours: (Long) -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit = {}
) {
    var accessCodeInput by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }

    val hasActivePremium = remember(profile.isPremium, profile.premiumSubscriptionStatus, profile.premiumExpiresAtEpochMs) {
        QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
    }
    val hasActiveSandbox = remember(profile.sandboxUnlimited, profile.sandboxExpiresAtEpochMs) {
        QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(profile)
    }
    val sandboxExpiryLabel = remember(profile.sandboxExpiresAtEpochMs) {
        if (profile.sandboxExpiresAtEpochMs > 0L) {
            SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(profile.sandboxExpiresAtEpochMs))
        } else {
            null
        }
    }

    var showGuidelinesDialog by remember { mutableStateOf(false) }
    var showPrivacyTermsDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmStep1 by remember { mutableStateOf(false) }
    var deleteConfirmTyped by remember { mutableStateOf("") }

    var followerInputText by remember { mutableStateOf("1000") }
    val requestedFollowers = followerInputText.filter { it.isDigit() }.toLongOrNull() ?: 0L

    val quote = remember(profile.followerCount, requestedFollowers, profile.coins, hasActiveSandbox) {
        FollowerSimulationEngine.calculateFollowerPurchase(
            currentFollowers = profile.followerCount,
            requestedFollowers = requestedFollowers,
            currentCoins = profile.coins,
            unlimitedSandbox = hasActiveSandbox
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Settings, Safety & Sandbox", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // FameGram Premium Banner
            item(key = "premium_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(PremiumLuxuryGradient)
                        .border(1.2.dp, BrandGold.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenPremium)
                        .padding(18.dp)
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
                                    text = if (hasActivePremium) "FameGram Premium Active" else "Upgrade to FameGram Premium",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (hasActivePremium) {
                                    "VIP Membership active • Unlimited AI DMs, Posts, Stories, Likes & Comments."
                                } else {
                                    "₹1,999/month subscription • Unlimited AI DMs, Posts, Stories, Analytics Pro & VIP badge."
                                },
                                color = Color(0xFFE7DAFA),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            color = BrandGold,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (hasActivePremium) "MANAGE" else "₹1,999/mo",
                                color = Color(0xFF1A1002),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Rolling 24h Quota Tracker Card
            item(key = "quota_overview") {
                DailyQuotaOverviewCard(
                    profile = profile,
                    onUpgradeClick = onOpenPremium
                )
            }

            // Appearance & Notification Preferences Section
            item(key = "appearance_and_notifs_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenNotificationSettings)
                            .testTag("settings_open_notifications_btn")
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
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = BrandCoral)
                                Column {
                                    Text("Push Notifications & Channels", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Android 13+ permission, Quiet Hours, privacy & 12 alert categories",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text("Manage", color = BrandAmber, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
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
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.DarkMode, contentDescription = null, tint = BrandAmber)
                                Column {
                                    Text("Dark Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (profile.darkMode) "Warm Obsidian Dark" else "Editorial Crisp Light",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = profile.darkMode,
                                onCheckedChange = onToggleDarkMode,
                                modifier = Modifier.testTag("dark_mode_switch")
                            )
                        }
                    }
                }
            }

            // SANDBOX MODE HEADER & UNLOCK SECTION (₹99 Lifetime Play Product + Unified 3-Code Redemption — Strictly Separate from Premium)
            item(key = "sandbox_mode_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.5.dp,
                            color = if (hasActiveSandbox) BrandEmerald else BrandViolet.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(20.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (hasActiveSandbox) Icons.Default.AutoAwesome else Icons.Default.Key,
                                    contentDescription = null,
                                    tint = if (hasActiveSandbox) BrandEmerald else BrandViolet
                                )
                                Text(
                                    text = "SANDBOX",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                color = if (hasActiveSandbox) BrandEmerald.copy(alpha = 0.2f) else BrandAmber.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (hasActiveSandbox) {
                                        if (sandboxExpiryLabel != null) "ACTIVE UNTIL $sandboxExpiryLabel" else "LIFETIME SANDBOX"
                                    } else {
                                        "NORMAL SANDBOX"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasActiveSandbox) BrandEmerald else BrandAmber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (hasActiveSandbox) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.LockOpen, contentDescription = null, tint = BrandEmerald, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (sandboxExpiryLabel != null) {
                                        "Unlimited Sandbox active through $sandboxExpiryLabel. Sandbox is separate from FameGram Premium."
                                    } else {
                                        "Lifetime Unlimited Sandbox active! Unlimited coins & follower generator unlocked."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandEmerald
                                )
                            }
                        } else {
                            Text(
                                text = "Unlock Lifetime Sandbox via Google Play (${billingState.sandboxFormattedPrice.ifBlank { "₹99" }} one-time) — strictly separate from FameGram Premium (₹1,999/month).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onLaunchSandboxPurchase,
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sandbox_play_purchase_btn")
                                ) {
                                    Text(
                                        text = "Unlock Sandbox (${billingState.sandboxFormattedPrice.ifBlank { "₹99" }})",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = onRestorePurchases,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("sandbox_restore_btn")
                                ) {
                                    Text("Restore")
                                }
                            }
                            if (profile.sandboxPurchaseState == "PENDING_VERIFICATION" || billingState.hasPendingSandboxPurchase) {
                                Text(
                                    text = "Sandbox purchase received — awaiting server-side Google Play verification.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandAmber
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Redeem Access Code (Sandbox / Premium)",
                            style = MaterialTheme.typography.labelLarge,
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
                    }
                }
            }

            // DEBUG-ONLY REAL-WORLD TIMELINE SPEED CONTROLS (Hidden in Release Builds)
            if (BuildConfig.DEBUG) {
                item(key = "dev_timeline_controls") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Speed, contentDescription = null, tint = BrandAmber)
                                Text("Developer Timeline Controls (Debug Build Only)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Default clock is 1:1 real-world time. Speed up or fast-forward below to test multi-day engagement curves & offline catch-up.",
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

            // FOLLOWER GENERATOR SECTION
            item(key = "follower_generator_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, tint = BrandCoral)
                            Column {
                                Text(
                                    text = "FOLLOWER GENERATOR",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Generates real simulated accounts with unique handles, bios, interests & natural engagement.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Quick Preset Packages
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(GENERATOR_PRESETS) { preset ->
                                FilterChip(
                                    selected = requestedFollowers == preset,
                                    onClick = { followerInputText = preset.toString() },
                                    label = { Text("+${formatCompactCount(preset)}") },
                                    modifier = Modifier.testTag("generator_preset_$preset")
                                )
                            }
                        }

                        // Custom Follower Input
                        OutlinedTextField(
                            value = followerInputText,
                            onValueChange = { raw ->
                                followerInputText = raw.filter { it.isDigit() }.take(9)
                            },
                            label = { Text("Desired Followers (Custom Number)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("follower_generator_input")
                        )

                        // Live Mathematical Calculator Card (1 follower = 2 coins)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CalculatorRow("Current Followers", formatExactNumber(quote.currentFollowers))
                                CalculatorRow("Requested Followers", "+${formatExactNumber(quote.requestedFollowers)}")
                                CalculatorRow("Price per Follower", "${quote.pricePerFollower} Creator Coins")
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                CalculatorRow(
                                    label = "Total Coin Cost",
                                    value = if (quote.unlimitedMode) {
                                        "${formatExactNumber(quote.totalCost)} (FREE • Unlimited)"
                                    } else {
                                        "${formatExactNumber(quote.totalCost)} coins"
                                    },
                                    valueColor = if (quote.unlimitedMode) BrandEmerald else BrandCoinGold,
                                    bold = true
                                )
                                CalculatorRow(
                                    label = "Remaining Coins",
                                    value = if (quote.unlimitedMode) {
                                        "UNLIMITED"
                                    } else if (quote.canAfford) {
                                        formatExactNumber(quote.remainingCoins)
                                    } else {
                                        "Insufficient (${formatExactNumber(profile.coins)} available)"
                                    },
                                    valueColor = if (quote.canAfford) BrandEmerald else BrandCoral,
                                    bold = true
                                )
                            }
                        }

                        Button(
                            onClick = { onConfirmFollowerGenerator(requestedFollowers) },
                            enabled = quote.canAfford,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (hasActiveSandbox) BrandEmerald else BrandMagenta
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("follower_generator_confirm_button")
                        ) {
                            Text(
                                text = if (hasActiveSandbox) {
                                    "Generate +${formatCompactCount(requestedFollowers)} Followers (Free)"
                                } else {
                                    "Confirm Purchase (${formatCompactCount(quote.totalCost)} Coins)"
                                },
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Safety, Blocked Accounts & Community Policies
            item(key = "safety_and_policies") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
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

                        // Blocked Accounts Manager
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

            // Account, Sign Out & Account Deletion (Play Store Requirement)
            item(key = "account_section") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Cloud Save & Account Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Signed in as $userEmail\nPurchased followers tracked: ${formatExactNumber(profile.purchasedFollowers)} • Reports logged: ${profile.reportedContentIds.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                            onClick = {
                                deleteConfirmTyped = ""
                                showDeleteConfirmStep1 = true
                            },
                            enabled = !isDeletingAccount,
                            border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("delete_account_button")
                        ) {
                            if (isDeletingAccount) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = BrandCoral)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Deleting Account...", color = BrandCoral)
                            } else {
                                Icon(Icons.Default.DeleteForever, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Delete Account & All Data", color = BrandCoral, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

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
                        "FameGram Premium (₹1,999 INR/month subscription) and Sandbox Mode (₹99 INR lifetime one-time purchase) are processed securely through Google Play Billing with server-side verification."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyTermsDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDeleteConfirmStep1) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmStep1 = false },
            title = { Text("Delete Account & All Cloud Data?", color = BrandCoral, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This permanently erases your FameGram profile, posts, reels, stories, AI chat history, followers, sponsorships, and notifications from Firebase. Type DELETE below to confirm."
                    )
                    OutlinedTextField(
                        value = deleteConfirmTyped,
                        onValueChange = { deleteConfirmTyped = it },
                        label = { Text("Type DELETE to confirm") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmStep1 = false
                        onDeleteAccount()
                    },
                    enabled = deleteConfirmTyped.trim().equals("DELETE", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCoral)
                ) {
                    Text("Permanently Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmStep1 = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CalculatorRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}
