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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.billing.BillingUiState
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.SubscriptionTier
import com.example.model.PlayerProfile
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.DarkLiquidGlassSurface
import com.example.ui.theme.GlassButton
import com.example.ui.theme.GlassIconButton
import com.example.ui.theme.GlassThinSeparator
import com.example.ui.theme.LiquidIceBlue
import com.example.ui.theme.LiquidSilver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * FameGram Pro Access Screen — Dark Liquid Glass redesign.
 * Paid subscriptions and pricing plans are disabled; Pro unlocks exclusively via Redeem Code
 * (`famegramlife` or owner-created promo codes from the Promo Code Admin Panel).
 */
@Composable
fun PremiumMembershipScreen(
    profile: PlayerProfile,
    @Suppress("UNUSED_PARAMETER") billingState: BillingUiState = BillingUiState.Idle,
    onBack: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onLaunchTierSubscription: (SubscriptionTier) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onRestoreSubscription: () -> Unit = {},
    onRedeemAccessCode: (code: String, onError: (String) -> Unit) -> Unit,
    onOpenFrameStudio: () -> Unit = {},
    onOpenPromoAdmin: () -> Unit = {}
) {
    var codeInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }
    val cs = MaterialTheme.colorScheme

    val activeTier = remember(
        profile.isPremium,
        profile.subscriptionTier,
        profile.premiumSubscriptionStatus,
        profile.premiumExpiresAtEpochMs
    ) {
        QuotaAndLoyaltyEngine.resolveActiveTier(profile)
    }
    val isProActive = remember(
        profile.isPremium,
        profile.subscriptionTier,
        profile.premiumSubscriptionStatus,
        profile.premiumExpiresAtEpochMs
    ) {
        QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
    }

    val expiryLabel = remember(isProActive, activeTier, profile.premiumExpiresAtEpochMs) {
        if (!isProActive) null
        else if (profile.premiumExpiresAtEpochMs <= 0L) "Lifetime ${activeTier.displayName} Access"
        else "Active until ${SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(profile.premiumExpiresAtEpochMs))}"
    }

    val includedPerks = remember {
        listOf(
            "All 12 animated profile frames & full Frame Studio customization",
            "Unlimited product drops & Feed Promotion boosts in Business Hub",
            "1.7× revenue multiplier on websites, apps & digital ventures",
            "Pro creator badge & elevated daily momentum perks"
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("premium_membership_screen"),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    testTag = "premium_back_button"
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Pro Redeem",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isProActive) BrandEmerald.copy(alpha = 0.14f) else cs.surfaceVariant,
                    border = BorderStroke(
                        0.8.dp,
                        if (isProActive) BrandEmerald.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.16f)
                    )
                ) {
                    Text(
                        text = if (isProActive) "PRO ACTIVE" else "REDEEM ONLY",
                        color = if (isProActive) BrandEmerald else cs.onSurfaceVariant,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
            }
        }

        item { GlassThinSeparator() }

        // Status Card
        item {
            DarkLiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                emphasizedEdge = isProActive,
                enableShimmer = isProActive,
                tintAlpha = 0.82f,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isProActive) BrandEmerald.copy(alpha = 0.16f) else LiquidIceBlue.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            (if (isProActive) BrandEmerald else LiquidIceBlue).copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isProActive) Icons.Default.Verified else Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = if (isProActive) BrandEmerald else LiquidIceBlue,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (isProActive) "FameGram Pro Unlocked" else "Unlock Pro with a Code",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onSurface
                        )
                        Text(
                            text = expiryLabel ?: "No subscriptions or payments. Enter a valid redeem code below to activate Pro.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isProActive) BrandEmerald else cs.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Redeem Access Code Card (Primary Feature)
        item {
            DarkLiquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                emphasizedEdge = true,
                tintAlpha = 0.84f,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = LiquidIceBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Enter Redeem Code",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onSurface
                        )
                    }

                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = {
                            codeInput = it
                            errorMsg = null
                            successMsg = null
                        },
                        label = { Text("Redeem code") },
                        placeholder = { Text("e.g. famegramlife") },
                        singleLine = true,
                        isError = errorMsg != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("redeem_code_input")
                    )

                    errorMsg?.let { err ->
                        Text(
                            text = err,
                            color = cs.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("redeem_code_error")
                        )
                    }

                    successMsg?.let { ok ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("redeem_code_success")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = BrandEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = ok,
                                color = BrandEmerald,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    GlassButton(
                        text = "Activate Pro Code",
                        emphasized = true,
                        accentColor = LiquidIceBlue,
                        onClick = {
                            val trimmed = codeInput.trim()
                            if (trimmed.isEmpty()) {
                                errorMsg = "Please enter a redeem code."
                                return@GlassButton
                            }
                            errorMsg = null
                            successMsg = null
                            var hadError = false
                            onRedeemAccessCode(trimmed) { err ->
                                hadError = true
                                errorMsg = err
                            }
                            if (!hadError) {
                                codeInput = ""
                                successMsg = "Code activated!"
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "redeem_code_submit_button"
                    )
                }
            }
        }

        // Included Pro Perks Card
        item {
            DarkLiquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tintAlpha = 0.78f,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Included With Pro Access",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface
                    )
                    includedPerks.forEach { perk ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = BrandGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = perk,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    GlassButton(
                        text = "Open Profile Frame Studio",
                        leadingIcon = Icons.Default.AutoAwesome,
                        onClick = onOpenFrameStudio,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "open_frame_studio_from_pro"
                    )
                }
            }
        }

        // Promo Code Admin shortcut ONLY
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                TextButton(
                    onClick = onOpenPromoAdmin,
                    modifier = Modifier.testTag("open_promo_admin_from_pro")
                ) {
                    Text(
                        text = "Promo Code Admin Panel",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun QuotaLimitDialog(
    status: com.example.engine.QuotaStatus,
    onDismiss: () -> Unit,
    onUpgrade: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Limit Reached", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                text = "You've reached your daily limit of ${status.limit} for ${status.action.name.lowercase().replace('_', ' ')}. Redeem a Pro access code to unlock unlimited access."
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onUpgrade()
                },
                colors = ButtonDefaults.buttonColors(containerColor = LiquidIceBlue, contentColor = Color(0xFF050507))
            ) {
                Text("Redeem Code", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun DailyQuotaOverviewCard(
    profile: PlayerProfile,
    onUpgradeClick: () -> Unit
) {
    val activeTier = QuotaAndLoyaltyEngine.resolveActiveTier(profile)
    val isProActive = QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
    val cs = MaterialTheme.colorScheme
    DarkLiquidGlassSurface(
        shape = RoundedCornerShape(18.dp),
        tintAlpha = 0.80f,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isProActive) "FameGram ${activeTier.displayName} Active" else "Standard Creator Access",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )
            Text(
                text = if (isProActive) {
                    "Animated frames, Business boosts, and Pro perks are active."
                } else {
                    "Enter a valid redeem code to unlock Pro perks and animated frames."
                },
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            if (!isProActive) {
                GlassButton(
                    text = "Redeem Access Code",
                    emphasized = true,
                    accentColor = LiquidIceBlue,
                    onClick = onUpgradeClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
