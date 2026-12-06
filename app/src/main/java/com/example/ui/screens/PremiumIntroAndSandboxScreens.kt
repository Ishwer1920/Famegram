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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.PlayerProfile
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCopperDark
import com.example.ui.theme.BrandCopperGlow
import com.example.ui.theme.BrandCopperSoft
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.PremiumLuxuryGradient

/**
 * Phase 3: Post-Onboarding Premium Introduction Pop-Up.
 * STRICT REQUIREMENT:
 * - Title: "Make More of Your FameGram Experience"
 * - Subtitle: "Unlock more ways to connect, create, discover and grow."
 * - NO PRICES shown on this first presentation.
 * - Buttons: "Explore Premium" and "Maybe Later".
 */
@Composable
fun PremiumIntroPopup(
    onExplorePremium: () -> Unit,
    onMaybeLater: () -> Unit
) {
    Dialog(
        onDismissRequest = onMaybeLater,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(22.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, BrandCopper.copy(alpha = 0.55f)),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("premium_intro_popup")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(PremiumLuxuryGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Text(
                        text = "Make More of Your FameGram Experience",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Unlock more ways to connect, create, discover and grow.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IntroBenefitRow("Higher daily AI chats, posts, stories & engagement limits")
                            IntroBenefitRow("Priority discovery controls & deeper creator analytics")
                            IntroBenefitRow("Faster AI responses, badge perks & live creator controls")
                            IntroBenefitRow("Flexible 1-month memberships — explore options anytime")
                        }
                    }

                    Button(
                        onClick = onExplorePremium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("premium_intro_explore_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandCopper,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Explore Premium",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    TextButton(
                        onClick = onMaybeLater,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("premium_intro_maybe_later_button")
                    ) {
                        Text(
                            text = "Maybe Later",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroBenefitRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = BrandCopperSoft,
            modifier = Modifier.size(18.dp)
        )
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}

/**
 * Phase 3: Gentle, compact, dismissible repeat Premium promo banner.
 * Shown only when frequency cap allows and NEVER interrupts active chat, call, or live sessions.
 */
@Composable
fun CompactPremiumPromoBanner(
    onExplorePremium: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, BrandCopper.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("compact_premium_promo_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(BrandCopperSoft, BrandCopperDark))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Make More of Your FameGram Experience",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Higher AI chat limits, deeper analytics & discovery controls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = onExplorePremium,
                modifier = Modifier.testTag("promo_banner_explore_button")
            ) {
                Text("Explore", color = BrandCopperSoft, fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("promo_banner_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss promo",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * FameGram 5.5: Strictly Separate Sandbox Monthly Membership Screen (₹99/month).
 * ACCESSED ONLY VIA: Settings -> Sandbox.
 * - Inactive Sandbox -> Locked Access Glass Card (Subscribe ₹99/mo, backend Redeem Code, Restore, Close) with NO working controls exposed.
 * - Active Sandbox -> Liquid Glass Control Center with Unlimited Simulated Coins flag (normal wallet untouched),
 *   exact Basic/Pro/Max daily quotas, midnight reset timer, strict Follower Generator, and huge-count confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandboxMembershipScreen(
    profile: PlayerProfile,
    formattedSandboxPrice: String?,
    isPlayStoreConnected: Boolean,
    isGeneratingFollowers: Boolean = false,
    onNavigateBack: () -> Unit,
    onSubscribeSandbox: () -> Unit,
    onRestorePurchases: () -> Unit,
    onRedeemAccessCode: (String) -> Unit,
    onGenerateSandboxFollowers: (Long) -> Unit
) {
    val snapshot = remember(
        profile.sandboxUnlimited,
        profile.sandboxSubscriptionStatus,
        profile.sandboxExpiresAtEpochMs,
        profile.subscriptionTier,
        profile.isPremium,
        profile.sandboxQuotaDayKey,
        profile.sandboxAttemptsUsedToday,
        profile.sandboxFollowersTodayCount,
        profile.sandboxGeneratedFollowersTotal,
        profile.followerCount
    ) {
        com.example.engine.SandboxQuotaEngine.resolveSnapshot(profile)
    }
    val isSandboxActive = snapshot.sandboxActive
    val displayPrice = formattedSandboxPrice ?: com.example.engine.SandboxQuotaEngine.SANDBOX_PRICE_DISPLAY
    val resetCountdown = remember(snapshot.nextMidnightResetMs) {
        com.example.engine.SandboxQuotaEngine.formatTimeUntilMidnight()
    }
    val presets = remember(snapshot.tier) {
        com.example.engine.SandboxQuotaEngine.presetsForTier(snapshot.tier)
    }

    var showAccessCodeDialog by remember { mutableStateOf(false) }
    var accessCodeInput by remember { mutableStateOf("") }
    var customFollowersInput by remember(snapshot.tier) {
        mutableStateOf(presets.firstOrNull()?.toString() ?: "5000")
    }
    var inlineValidationError by remember { mutableStateOf<String?>(null) }
    var pendingHugeAmount by remember { mutableStateOf<Long?>(null) }

    fun submitGenerationRequest(rawAmount: Long?) {
        val check = com.example.engine.SandboxQuotaEngine.validateGenerationRequest(profile, rawAmount)
        when (check) {
            is com.example.engine.SandboxQuotaEngine.ValidationResult.Invalid -> {
                inlineValidationError = check.message
            }
            is com.example.engine.SandboxQuotaEngine.ValidationResult.Valid -> {
                inlineValidationError = null
                if (check.requiresConfirmation) {
                    pendingHugeAmount = check.amount
                } else {
                    onGenerateSandboxFollowers(check.amount)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sandbox Mode", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("sandbox_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .navigationBarsPadding()
                .testTag("sandbox_membership_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!isSandboxActive) {
                // LOCKED ACCESS GLASS MODAL CARD (Zero functional generator controls exposed!)
                com.example.ui.theme.LiquidGlassCard(
                    variant = com.example.ui.theme.GlassVariant.MODAL,
                    accentColor = BrandCopper,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sandbox_locked_modal_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(BrandCopper.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = null,
                                    tint = BrandCopperSoft,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sandbox Access Locked",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "$displayPrice • Separate Monthly Add-On",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BrandCopperSoft
                                )
                            }
                        }

                        Text(
                            text = "Activate Sandbox Mode to experiment with unlimited simulated coins and the controlled Follower Generator. Activating Sandbox grants 0 automatic followers and keeps your normal wallet intact.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IntroBenefitRow("Unlimited simulated coins while Sandbox is active (normal coins preserved)")
                                IntroBenefitRow("Basic plan quota: up to 20K/use, 5 uses/day, 100K/day")
                                IntroBenefitRow("Pro plan quota: up to 60K/use, 10 uses/day, 600K/day")
                                IntroBenefitRow("Max plan quota: unlimited daily follower generation (midnight reset)")
                                IntroBenefitRow("Zero automatic followers on activation — generate only what you choose")
                            }
                        }

                        Button(
                            onClick = onSubscribeSandbox,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("sandbox_subscribe_button"),
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandCopper,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Subscribe to Sandbox ($displayPrice)",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!isPlayStoreConnected) {
                            Text(
                                text = "Google Play Billing is connecting. Product ID '${QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID}' is verified via Play Billing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showAccessCodeDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sandbox_access_code_button"),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Redeem Code")
                            }
                            OutlinedButton(
                                onClick = onRestorePurchases,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sandbox_restore_button"),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore")
                            }
                        }

                        TextButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("sandbox_locked_close_btn")
                        ) {
                            Text("Close", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                // ACTIVE SANDBOX LIQUID GLASS CONTROL CENTER
                com.example.ui.theme.LiquidGlassCard(
                    variant = com.example.ui.theme.GlassVariant.PREMIUM,
                    accentColor = BrandEmerald,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(BrandEmerald.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = null,
                                    tint = BrandEmerald,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sandbox Control Center",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Active (${profile.sandboxSource}) • Plan Tier: ${snapshot.tier.displayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrandEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Unlimited Simulated Coins Flag Banner (Normal Wallet Intact!)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BrandGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sandbox_unlimited_coins_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Bolt, contentDescription = null, tint = BrandGold)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Unlimited Simulated Coins Active",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BrandGold
                                    )
                                    Text(
                                        text = "Normal wallet balance (${com.example.core.formatCompactCount(profile.coins)} coins) stays safely preserved.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Live Follower Counter & Quota Summary
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Total Followers",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    com.example.ui.motion.LiveRollingNumberCounter(
                                        value = profile.followerCount,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${com.example.core.formatCompactCount(snapshot.totalSandboxFollowers)} from Sandbox",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Daily Reset",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (snapshot.quota.isUnlimitedGameplay) "Unlimited" else "${snapshot.remainingAttemptsToday}/${snapshot.quota.maxUsesPerDay} left",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BrandEmerald
                                    )
                                    Text(
                                        text = if (snapshot.quota.isUnlimitedGameplay) "Max Plan • Midnight sync" else "Resets in $resetCountdown",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (!snapshot.quota.isUnlimitedGameplay) {
                            Text(
                                text = "${snapshot.tier.displayName} Quota: Max ${com.example.core.formatCompactCount(snapshot.quota.maxPerUse)}/use • Remaining today: ${com.example.core.formatCompactCount(snapshot.remainingFollowersToday)} / ${com.example.core.formatCompactCount(snapshot.quota.maxFollowersPerDay)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // FOLLOWER GENERATOR CARD (Strictly inside Settings -> Sandbox)
                com.example.ui.theme.LiquidGlassCard(
                    variant = com.example.ui.theme.GlassVariant.CARD,
                    accentColor = BrandGold,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sandbox_follower_generator_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = BrandGold)
                            Text(
                                text = "Follower Generator",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = "Choose a preset or enter a whole positive count. Failed or invalid attempts never consume your daily quota.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.forEach { amount ->
                                OutlinedButton(
                                    onClick = { submitGenerationRequest(amount) },
                                    enabled = !isGeneratingFollowers,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sandbox_boost_$amount"),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "+${com.example.core.formatCompactCount(amount)}",
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = customFollowersInput,
                                onValueChange = {
                                    customFollowersInput = it.filter(Char::isDigit).take(9)
                                    inlineValidationError = null
                                },
                                label = { Text("Custom Followers") },
                                enabled = !isGeneratingFollowers,
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sandbox_custom_followers_input")
                            )
                            Button(
                                onClick = {
                                    val parsed = com.example.engine.SandboxQuotaEngine.parseStrictFollowerInput(customFollowersInput)
                                    submitGenerationRequest(parsed)
                                },
                                enabled = !isGeneratingFollowers,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandCopper),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("sandbox_generate_btn")
                            ) {
                                Text(if (isGeneratingFollowers) "Adding..." else "Generate", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (!inlineValidationError.isNullOrBlank()) {
                            Text(
                                text = inlineValidationError!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("sandbox_validation_error")
                            )
                        }
                    }
                }

                // Restore & Access Code footer buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRestorePurchases,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sandbox_restore_button"),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                    }
                    OutlinedButton(
                        onClick = { showAccessCodeDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sandbox_access_code_button"),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Redeem Code")
                    }
                }
            }
        }
    }

    if (pendingHugeAmount != null) {
        val confirmCount = pendingHugeAmount!!
        AlertDialog(
            onDismissRequest = { pendingHugeAmount = null },
            title = { Text("Confirm Large Follower Boost", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Generate +${com.example.core.formatCompactCount(confirmCount)} simulated Sandbox followers? This counts as 1 Sandbox attempt and is tracked separately from organic growth."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingHugeAmount = null
                        onGenerateSandboxFollowers(confirmCount)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCopper)
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingHugeAmount = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAccessCodeDialog) {
        AlertDialog(
            onDismissRequest = { showAccessCodeDialog = false },
            title = { Text("Redeem Sandbox Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter a valid Sandbox access code. Codes are verified exclusively on the backend.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = accessCodeInput,
                        onValueChange = { accessCodeInput = it.uppercase().take(40) },
                        label = { Text("Access Code") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sandbox_access_code_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (accessCodeInput.isNotBlank()) {
                            onRedeemAccessCode(accessCodeInput.trim())
                            accessCodeInput = ""
                            showAccessCodeDialog = false
                        }
                    },
                    modifier = Modifier.testTag("sandbox_access_code_submit")
                ) {
                    Text("Redeem")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccessCodeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
