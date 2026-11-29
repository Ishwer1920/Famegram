package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
 * Phase 6: Strictly Separate Sandbox Monthly Membership Screen (₹99/month).
 * ACCESSED ONLY VIA: Settings -> Sandbox.
 * NEVER bundled in Basic/Pro/Max and NEVER auto-granted by Premium tiers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandboxMembershipScreen(
    profile: PlayerProfile,
    formattedSandboxPrice: String?,
    isPlayStoreConnected: Boolean,
    onNavigateBack: () -> Unit,
    onSubscribeSandbox: () -> Unit,
    onRestorePurchases: () -> Unit,
    onRedeemAccessCode: (String) -> Unit,
    onGenerateSandboxFollowers: (Long) -> Unit
) {
    val isSandboxActive = QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(profile)
    val displayPrice = formattedSandboxPrice ?: QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY
    var showAccessCodeDialog by remember { mutableStateOf(false) }
    var accessCodeInput by remember { mutableStateOf("") }
    var customFollowersInput by remember { mutableStateOf("250000") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sandbox Mode", fontWeight = FontWeight.Bold) },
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
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .navigationBarsPadding()
                .testTag("sandbox_membership_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Sandbox Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    1.5.dp,
                    if (isSandboxActive) BrandEmerald else BrandCopper.copy(alpha = 0.6f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSandboxActive) BrandEmerald.copy(alpha = 0.2f)
                                    else BrandCopper.copy(alpha = 0.2f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Science,
                                contentDescription = null,
                                tint = if (isSandboxActive) BrandEmerald else BrandCopperSoft,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "FameGram Sandbox",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isSandboxActive) "Active Sandbox Membership" else "Standalone Monthly Add-On",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSandboxActive) BrandEmerald else BrandCopperSoft
                            )
                        }
                    }

                    Text(
                        text = "Experiment freely with massive simulated audiences, follower boosts up to 1B+, and sandbox creator simulations. Strictly separate from Basic, Pro, and Max memberships.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = displayPrice,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandGold
                        )
                        Text(
                            text = "• 1-Month Subscription",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IntroBenefitRow("Instant simulated follower generator (1K to 1B scale)")
                            IntroBenefitRow("Test superstar live streams with multi-million simulated viewers")
                            IntroBenefitRow("Independent of Basic, Pro, and Max plans")
                            IntroBenefitRow("Billed monthly via Google Play (or verified access code)")
                        }
                    }

                    if (!isSandboxActive) {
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
                                text = "Google Play Billing is connecting. Ensure the Play Store product ID '${QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID}' is active in Play Console.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BrandEmerald.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BrandEmerald)
                                Text(
                                    text = "Sandbox unlocked (${profile.sandboxSource}). Status: ${profile.sandboxSubscriptionStatus}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandEmerald,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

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
                            Text("Access Code")
                        }
                    }
                }
            }

            // Sandbox Creator Simulation Tools (Active when Sandbox entitlement is verified)
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = BrandGold)
                        Text(
                            text = "Sandbox Audience Simulator",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (isSandboxActive) {
                            "Boost simulated followers instantly to test superstar live streams, Top Viewers (≥ 1M), and viral engagement."
                        } else {
                            "Subscribe to Sandbox ($displayPrice) or redeem a Sandbox access code to enable instant simulated audience scaling."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            10_000L to "+10K",
                            1_000_000L to "+1M",
                            50_000_000L to "+50M",
                            250_000_000L to "+250M"
                        ).forEach { (amount, label) ->
                            OutlinedButton(
                                onClick = { onGenerateSandboxFollowers(amount) },
                                enabled = isSandboxActive,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sandbox_boost_$amount"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall)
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
                            onValueChange = { customFollowersInput = it.filter(Char::isDigit).take(10) },
                            label = { Text("Custom Followers") },
                            enabled = isSandboxActive,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val parsed = customFollowersInput.toLongOrNull() ?: 0L
                                if (parsed > 0L) onGenerateSandboxFollowers(parsed)
                            },
                            enabled = isSandboxActive,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandCopper)
                        ) {
                            Text("Add")
                        }
                    }
                }
            }
        }
    }

    if (showAccessCodeDialog) {
        AlertDialog(
            onDismissRequest = { showAccessCodeDialog = false },
            title = { Text("Have an access code?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter a valid Sandbox access code. Codes are verified on the backend and grant only the Sandbox entitlement.",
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
