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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.billing.BillingUiState
import com.example.engine.QuotaAction
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.QuotaStatus
import com.example.engine.SubscriptionTier
import com.example.model.PlayerProfile
import com.example.ui.motion.premiumCardShimmer
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCopperDark
import com.example.ui.theme.BrandCopperGlow
import com.example.ui.theme.BrandCopperSoft
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkOnSurface
import com.example.ui.theme.DarkOnSurfaceMuted
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.PremiumGoldGradient
import com.example.ui.theme.PremiumLuxuryGradient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Phases 4, 5 & 7: FameGram 3-Tier 1-Month Premium Membership Screen.
 * - Basic (₹599/month) — `famegram_basic_monthly`
 * - Pro (₹999/month) — `famegram_pro_monthly`
 * - Max (₹1,999/month) — `famegram_max_monthly`
 * Strictly 1-Month subscriptions only (no yearly plans).
 * Strictly NEVER lists Sandbox (Sandbox lives exclusively under Settings -> Sandbox at ₹99/month).
 * Includes independent "Have an access code?" entry available from every tier card.
 */
@Composable
fun PremiumMembershipScreen(
    profile: PlayerProfile,
    billingState: BillingUiState,
    onBack: () -> Unit,
    onLaunchTierSubscription: (SubscriptionTier) -> Unit,
    onRestoreSubscription: () -> Unit,
    onRedeemAccessCode: (code: String, onError: (String) -> Unit) -> Unit,
    onOpenFrameStudio: () -> Unit = {}
) {
    var showTermsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAccessCodeDialog by remember { mutableStateOf(false) }
    var accessCodeDraft by remember { mutableStateOf("") }
    var accessCodeError by remember { mutableStateOf<String?>(null) }

    val haptics = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    val activeTier = remember(
        profile.isPremium,
        profile.subscriptionTier,
        profile.premiumSubscriptionStatus,
        profile.premiumExpiresAtEpochMs
    ) {
        QuotaAndLoyaltyEngine.resolveActiveTier(profile)
    }
    val isPendingUpi = billingState is BillingUiState.PurchasePendingPayment
    val isPendingVerification = !isPendingUpi && (
        profile.premiumPurchaseState == "PENDING_VERIFICATION" ||
            profile.premiumSubscriptionStatus == "PENDING_VERIFICATION" ||
            billingState is BillingUiState.PendingBackendVerification
        )

    val expiryLabel = remember(profile.premiumExpiresAtEpochMs) {
        if (profile.premiumExpiresAtEpochMs > 0L) {
            SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(profile.premiumExpiresAtEpochMs))
        } else {
            null
        }
    }

    val communityLimitLabel = remember(activeTier) {
        when (activeTier) {
            SubscriptionTier.FREE -> "1 community"
            SubscriptionTier.BASIC -> "Up to 2 communities"
            SubscriptionTier.PRO, SubscriptionTier.MAX -> "Unlimited communities"
        }
    }

    val liveStatusLabel = remember(activeTier, profile.premiumSubscriptionStatus, isPendingUpi, isPendingVerification) {
        when {
            isPendingUpi -> "PENDING UPI APPROVAL"
            isPendingVerification -> "VERIFYING"
            activeTier != SubscriptionTier.FREE -> when (profile.premiumSubscriptionStatus.uppercase()) {
                "GRACE_PERIOD" -> "GRACE PERIOD"
                "CANCELLED" -> "CANCELLED (ACTIVE)"
                else -> "ACTIVE"
            }
            profile.premiumSubscriptionStatus.equals("ON_HOLD", ignoreCase = true) -> "ON HOLD"
            profile.premiumSubscriptionStatus.equals("EXPIRED", ignoreCase = true) -> "EXPIRED"
            else -> "FREE PLAN"
        }
    }

    val basicPrice = billingState.tierPriceLabels[SubscriptionTier.BASIC] ?: SubscriptionTier.BASIC.priceDisplay
    val proPrice = billingState.tierPriceLabels[SubscriptionTier.PRO] ?: SubscriptionTier.PRO.priceDisplay
    val maxPrice = billingState.tierPriceLabels[SubscriptionTier.MAX] ?: SubscriptionTier.MAX.priceDisplay

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("premium_membership_screen"),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("premium_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = cs.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FameGram Plans",
                        color = cs.onBackground,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp
                    )
                    Text(
                        text = "Monthly Creator Subscriptions • UPI & Google Play",
                        color = cs.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (activeTier != SubscriptionTier.FREE) BrandEmerald.copy(alpha = 0.16f) else cs.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (activeTier != SubscriptionTier.FREE) BrandEmerald.copy(alpha = 0.55f) else cs.outlineVariant
                    )
                ) {
                    Text(
                        text = if (activeTier != SubscriptionTier.FREE) "${activeTier.displayName.uppercase()} ACTIVE" else "FREE",
                        color = if (activeTier != SubscriptionTier.FREE) BrandEmerald else cs.onSurfaceVariant,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Dedicated Non-Error UPI Pending Approval Card
        if (isPendingUpi) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("upi_pending_approval_banner"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = BrandAmber.copy(alpha = 0.14f)),
                    border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = "Payment pending UPI approval",
                                tint = BrandAmber
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Awaiting UPI Mandate Confirmation",
                                color = cs.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        val pendingMessage = when (billingState) {
                            is BillingUiState.PurchasePendingPayment -> billingState.message
                            else -> com.example.billing.PENDING_UPI_APPROVAL_MESSAGE
                        }
                        Text(
                            text = pendingMessage,
                            color = cs.onSurface,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                        OutlinedButton(
                            onClick = onRestoreSubscription,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, BrandAmber),
                            modifier = Modifier.testTag("check_upi_status_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Check payment status",
                                tint = BrandAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Check Approval Status",
                                color = cs.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Live Active Subscription Status Card (Always visible & synced via Firestore snapshot listener)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("active_subscription_status_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                border = BorderStroke(
                    1.dp,
                    when {
                        activeTier != SubscriptionTier.FREE -> BrandEmerald.copy(alpha = 0.65f)
                        isPendingVerification -> BrandAmber.copy(alpha = 0.65f)
                        else -> cs.outlineVariant
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (activeTier != SubscriptionTier.FREE) Icons.Filled.Verified else Icons.Filled.AutoAwesome,
                                contentDescription = "Current plan status",
                                tint = if (activeTier != SubscriptionTier.FREE) BrandEmerald else cs.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Current Plan: FameGram ${activeTier.displayName}",
                                color = cs.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (activeTier != SubscriptionTier.FREE) BrandEmerald.copy(alpha = 0.14f) else cs.surfaceVariant
                        ) {
                            Text(
                                text = liveStatusLabel,
                                color = if (activeTier != SubscriptionTier.FREE) BrandEmerald else cs.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    val statusDetail = when {
                        isPendingVerification ->
                            "Your Google Play purchase is being verified with our server. Entitlements unlock automatically."
                        activeTier != SubscriptionTier.FREE -> buildString {
                            append("Communities: $communityLimitLabel")
                            if (expiryLabel != null) {
                                val verb = if (profile.premiumAutoRenewing) "Renews" else "Active until"
                                append(" • $verb $expiryLabel")
                            }
                            if (profile.premiumSubscriptionStatus.equals("GRACE_PERIOD", ignoreCase = true)) {
                                append(" • Update payment method in Google Play")
                            }
                        }
                        profile.premiumSubscriptionStatus.equals("ON_HOLD", ignoreCase = true) ->
                            "Payment on hold in Google Play. Fix your payment method to restore your paid perks (your communities & profiles are safe)."
                        else ->
                            "Communities: $communityLimitLabel • Upgrade to Basic (2 communities) or Pro/Max (Unlimited communities)."
                    }
                    Text(
                        text = statusDetail,
                        color = cs.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        // Animated Profile Frames Preview Showcase (Pro = 3 frames, Max = all 12 + custom controls)
        item(key = "animated_frames_perk_banner") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("premium_frames_studio_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.frames.AnimatedProfileAvatar(
                        initials = profile.displayName.take(2).ifBlank { "FG" },
                        mediaKey = profile.avatarPreset.ifBlank { "preset_studio" },
                        size = 52.dp,
                        frameId = "royal_gold",
                        renderMode = com.example.ui.frames.FrameRenderMode.FULL
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Animated Profile Frames",
                            color = cs.onSurface,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Pro unlocks 3 signature frames • Max unlocks all 12 frames + custom accent, speed & intensity.",
                            color = cs.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenFrameStudio,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("premium_open_frame_studio_btn")
                    ) {
                        Text("Preview", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3 Distinct Monthly Plan Cards: Basic (₹599), Pro (₹999), Max (₹1,999)
        val paidTiers = listOf(SubscriptionTier.BASIC, SubscriptionTier.PRO, SubscriptionTier.MAX)
        items(paidTiers.size) { idx ->
            val tier = paidTiers[idx]
            val ent = QuotaAndLoyaltyEngine.entitlementsFor(tier)
            val isCurrent = activeTier == tier
            val isRecommended = tier == SubscriptionTier.PRO
            val priceLabel = billingState.tierPriceLabels[tier] ?: tier.priceDisplay

            val cardBorder = when {
                isCurrent -> BorderStroke(2.dp, BrandEmerald)
                tier == SubscriptionTier.MAX -> BorderStroke(1.5.dp, PremiumGoldGradient)
                isRecommended -> BorderStroke(1.5.dp, cs.primary)
                else -> BorderStroke(1.dp, cs.outlineVariant)
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .then(
                        if (tier == SubscriptionTier.PRO || tier == SubscriptionTier.MAX) {
                            Modifier.premiumCardShimmer(
                                shimmerColor = if (tier == SubscriptionTier.MAX) Color(0xFFF5D08A) else cs.primary
                            )
                        } else {
                            Modifier
                        }
                    )
                    .testTag("tier_card_${tier.name.lowercase()}"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = cardBorder
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "FameGram ${tier.displayName}",
                                    color = cs.onSurface,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (isRecommended) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = cs.primary.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "MOST POPULAR",
                                            color = cs.primary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (tier == SubscriptionTier.MAX) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = BrandGold.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "ULTIMATE",
                                            color = BrandGold,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = when (tier) {
                                    SubscriptionTier.BASIC -> "Up to 2 communities & higher daily creator quotas"
                                    SubscriptionTier.PRO -> "Unlimited communities, priority AI & pro analytics"
                                    SubscriptionTier.MAX -> "Unlimited communities, maximum limits & VIP perks"
                                    SubscriptionTier.FREE -> ""
                                },
                                color = cs.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = priceLabel,
                                color = if (tier == SubscriptionTier.MAX) BrandGold else cs.primary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "monthly • cancel anytime",
                                color = cs.onSurfaceVariant,
                                fontSize = 10.sp
                            )
                        }
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))

                    val highlights = when (tier) {
                        SubscriptionTier.BASIC -> listOf(
                            "Create up to 2 Communities (vs 1 on Free)",
                            "${ent.dailyDmLimit} AI Direct Messages / 24h (up from 20)",
                            "${ent.dailyPostsLimit} Posts & ${ent.dailyStoriesLimit} Stories / 24h",
                            "${ent.dailyLikesLimit} Likes & ${ent.dailyCommentsLimit} Comments / 24h",
                            "Standard Creator Analytics + Verified Style Badge"
                        )
                        SubscriptionTier.PRO -> listOf(
                            "Unlimited Communities — build as many hubs as you want",
                            "${ent.dailyDmLimit} AI Direct Messages / 24h",
                            "${ent.dailyPostsLimit} Posts & ${ent.dailyStoriesLimit} Stories / 24h",
                            "Advanced Creator Analytics + Full Discovery Controls",
                            "Priority Gemini AI Responses + Pro Creator Badge"
                        )
                        SubscriptionTier.MAX -> listOf(
                            "Unlimited Communities with maximum creator priority",
                            "${ent.dailyDmLimit} AI Direct Messages / 24h (Highest Capacity)",
                            "${ent.dailyPostsLimit} Posts & ${ent.dailyStoriesLimit} Stories / 24h",
                            "Full Analytics + Top Discovery Boosts & VIP Collabs",
                            "Fastest VIP Gemini AI Priority + Exclusive Gold Max Badge"
                        )
                        SubscriptionTier.FREE -> emptyList()
                    }

                    highlights.forEach { perk ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (tier == SubscriptionTier.MAX) BrandGold else BrandEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = perk,
                                color = cs.onSurface,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLaunchTierSubscription(tier)
                        },
                        enabled = !isCurrent && !billingState.isPurchaseInFlight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("subscribe_tier_${tier.name.lowercase()}"),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                isCurrent -> BrandEmerald
                                tier == SubscriptionTier.MAX -> BrandGold
                                else -> cs.primary
                            },
                            contentColor = if (tier == SubscriptionTier.MAX && !isCurrent) Color(0xFF1A1002) else Color.White
                        )
                    ) {
                        if (billingState.isPurchaseInFlight && !isCurrent) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                                color = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isCurrent) {
                                "Active Plan"
                            } else {
                                "Subscribe to ${tier.displayName} • $priceLabel"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }

                    TextButton(
                        onClick = { showAccessCodeDialog = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("tier_access_code_${tier.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Have an access code?",
                            color = cs.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Restore Purchases & Live Billing Status Feedback
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val statusMsg = billingState.statusMessage
                if (!statusMsg.isNullOrBlank() && !isPendingUpi) {
                    Text(
                        text = statusMsg,
                        color = when (billingState) {
                            is BillingUiState.Verified -> BrandEmerald
                            is BillingUiState.Error -> BrandCoral
                            else -> cs.onSurfaceVariant
                        },
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
                OutlinedButton(
                    onClick = onRestoreSubscription,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("restore_purchase_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Restore Purchases",
                        tint = cs.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Restore Purchases",
                        color = cs.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Full Free | Basic | Pro | Max Entitlement Comparison Table (with live localized prices & Community limits)
        item {
            val freeE = QuotaAndLoyaltyEngine.entitlementsFor(SubscriptionTier.FREE)
            val basicE = QuotaAndLoyaltyEngine.entitlementsFor(SubscriptionTier.BASIC)
            val proE = QuotaAndLoyaltyEngine.entitlementsFor(SubscriptionTier.PRO)
            val maxE = QuotaAndLoyaltyEngine.entitlementsFor(SubscriptionTier.MAX)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface),
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Compare Monthly Plans",
                        color = cs.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    ComparisonRow(
                        label = "Feature",
                        c1 = "Free",
                        c2 = "Basic",
                        c3 = "Pro",
                        c4 = "Max",
                        isHeader = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = cs.outlineVariant.copy(alpha = 0.6f))
                    ComparisonRow(
                        "Price / mo",
                        "₹0",
                        basicPrice.substringBefore("/").trim(),
                        proPrice.substringBefore("/").trim(),
                        maxPrice.substringBefore("/").trim()
                    )
                    ComparisonRow("Communities", "1", "2", "Unlimited", "Unlimited")
                    ComparisonRow("AI Chats/24h", "${freeE.dailyDmLimit}", "${basicE.dailyDmLimit}", "${proE.dailyDmLimit}", "${maxE.dailyDmLimit}")
                    ComparisonRow("Posts/24h", "${freeE.dailyPostsLimit}", "${basicE.dailyPostsLimit}", "${proE.dailyPostsLimit}", "${maxE.dailyPostsLimit}")
                    ComparisonRow("Stories/24h", "${freeE.dailyStoriesLimit}", "${basicE.dailyStoriesLimit}", "${proE.dailyStoriesLimit}", "${maxE.dailyStoriesLimit}")
                    ComparisonRow("Likes/24h", "${freeE.dailyLikesLimit}", "${basicE.dailyLikesLimit}", "${proE.dailyLikesLimit}", "${maxE.dailyLikesLimit}")
                    ComparisonRow("Comments/24h", "${freeE.dailyCommentsLimit}", "${basicE.dailyCommentsLimit}", "${proE.dailyCommentsLimit}", "${maxE.dailyCommentsLimit}")
                    ComparisonRow("Analytics", "Core", "Basic+", "Pro", "Max")
                    ComparisonRow("AI Priority", "Std", "Std+", "Fast", "VIP")
                }
            }
        }

        // Subscription Transparency Notice (strictly noting Sandbox is separate & UPI AutoPay support)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Subscription security",
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Google Play Billing & UPI Transparency",
                            color = cs.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Basic ($basicPrice), Pro ($proPrice), and Max ($maxPrice) are monthly Google Play subscriptions verified server-side. UPI AutoPay and prepaid approvals unlock automatically once confirmed. Cancel anytime in Google Play Store > Subscriptions. Sandbox Mode is a separate add-on in Settings.",
                            color = cs.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // Terms & Privacy Links
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = { showTermsDialog = true }) {
                    Text("Terms of Service", color = cs.onSurfaceVariant, fontSize = 12.sp)
                }
                Text("•", color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
                TextButton(onClick = { showPrivacyDialog = true }) {
                    Text("Privacy Policy", color = cs.onSurfaceVariant, fontSize = 12.sp)
                }
            }
        }
    }

    if (showAccessCodeDialog) {
        AlertDialog(
            onDismissRequest = { showAccessCodeDialog = false },
            containerColor = DarkSurface,
            titleContentColor = DarkOnSurface,
            textContentColor = DarkOnSurfaceMuted,
            title = { Text("Have an access code?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (BuildConfig.DEBUG) {
                            "Enter an authorized plan access code to unlock Basic, Pro, or Max on this account."
                        } else {
                            "Enter your promotional or partner access code. Production codes are verified securely via our backend."
                        },
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = accessCodeDraft,
                        onValueChange = {
                            accessCodeDraft = it.take(36)
                            accessCodeError = null
                        },
                        placeholder = { Text("Enter access code...") },
                        singleLine = true,
                        isError = accessCodeError != null,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = DarkOnSurface,
                            unfocusedTextColor = DarkOnSurface,
                            focusedBorderColor = BrandCopper
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("premium_access_code_input")
                    )
                    if (accessCodeError != null) {
                        Text(
                            text = accessCodeError!!,
                            color = BrandCoral,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRedeemAccessCode(accessCodeDraft) { err ->
                            accessCodeError = err
                        }
                        if (accessCodeError == null && accessCodeDraft.isNotBlank()) {
                            accessCodeDraft = ""
                            showAccessCodeDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCopper),
                    modifier = Modifier.testTag("premium_access_code_submit")
                ) {
                    Text("Redeem", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccessCodeDialog = false }) {
                    Text("Cancel", color = DarkOnSurfaceMuted)
                }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("FameGram Terms of Service") },
            text = {
                Text(
                    "FameGram is a fictional social media simulation experience. Simulated audiences, AI personalities, and creator milestones are for entertainment. Monthly memberships (Basic ₹599/mo, Pro ₹999/mo, Max ₹1,999/mo) are processed via Google Play Billing and verified server-side. Cancel anytime via Google Play Store > Subscriptions."
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("FameGram Privacy Policy") },
            text = {
                Text(
                    "FameGram stores your creator profile, onboarding preferences, posts, stories, and chat history securely in your private Firebase Firestore workspace tied to your authenticated account. You can permanently delete your account and cloud data anytime in Settings."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ComparisonRow(
    label: String,
    c1: String,
    c2: String,
    c3: String,
    c4: String,
    isHeader: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (isHeader) cs.onSurfaceVariant else cs.onSurface,
            fontSize = 11.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1.35f)
        )
        Text(
            text = c1,
            color = cs.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.65f)
        )
        Text(
            text = c2,
            color = if (isHeader) cs.primary else cs.onSurface,
            fontSize = 11.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.7f)
        )
        Text(
            text = c3,
            color = cs.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.7f)
        )
        Text(
            text = c4,
            color = BrandGold,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.75f)
        )
    }
}

/**
 * Friendly modal shown whenever a user hits their tier's rolling 24-hour quota.
 */
@Composable
fun QuotaLimitDialog(
    status: QuotaStatus,
    onDismiss: () -> Unit,
    onUpgrade: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        titleContentColor = DarkOnSurface,
        textContentColor = DarkOnSurfaceMuted,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(PremiumLuxuryGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Daily limit reached",
                    tint = Color.White
                )
            }
        },
        title = {
            Text(
                text = "Daily ${status.action.displayName} Limit Reached",
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "You've reached your ${status.activeTier.displayName} plan's 24-hour limit. Upgrade your monthly plan for higher limits or wait for your rolling window to reset.",
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DarkSurfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = BrandGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${status.used}/${status.limit} used • Resets in ${QuotaAndLoyaltyEngine.formatResetCountdown(status.resetInMillis)}",
                            color = BrandGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onUpgrade()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandCopper,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.testTag("quota_dialog_upgrade_button")
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Explore Plans", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Wait for Reset", color = DarkOnSurfaceMuted)
            }
        }
    )
}

/**
 * Compact rolling 24h Quota Tracker card used in Settings & Create screens.
 */
@Composable
fun DailyQuotaOverviewCard(
    profile: PlayerProfile,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTier = remember(
        profile.isPremium,
        profile.subscriptionTier,
        profile.premiumSubscriptionStatus,
        profile.premiumExpiresAtEpochMs
    ) {
        QuotaAndLoyaltyEngine.resolveActiveTier(profile)
    }

    val statuses = remember(
        activeTier,
        profile.quotaDmTimestamps,
        profile.quotaPostTimestamps,
        profile.quotaStoryTimestamps,
        profile.quotaLikeTimestamps,
        profile.quotaCommentTimestamps
    ) {
        listOf(
            QuotaAndLoyaltyEngine.evaluateForProfile(QuotaAction.DIRECT_MESSAGE, profile.quotaDmTimestamps, profile),
            QuotaAndLoyaltyEngine.evaluateForProfile(QuotaAction.POST, profile.quotaPostTimestamps, profile),
            QuotaAndLoyaltyEngine.evaluateForProfile(QuotaAction.STORY, profile.quotaStoryTimestamps, profile),
            QuotaAndLoyaltyEngine.evaluateForProfile(QuotaAction.LIKE, profile.quotaLikeTimestamps, profile),
            QuotaAndLoyaltyEngine.evaluateForProfile(QuotaAction.COMMENT, profile.quotaCommentTimestamps, profile)
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${activeTier.displayName} Plan Rolling 24h Quotas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Each action resets automatically 24 hours after use",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (activeTier != SubscriptionTier.MAX) {
                    Button(
                        onClick = onUpgradeClick,
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandCopper,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Upgrade", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            statuses.forEach { st ->
                val progress = if (st.isUnlimited || st.limit == 0) 0f else (st.used.toFloat() / st.limit.toFloat()).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = st.action.displayName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(120.dp)
                    )
                    if (st.isUnlimited) {
                        Text(
                            text = "Unlimited ∞",
                            color = BrandGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (st.remaining == 0) BrandCoral else BrandCopper,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${st.used}/${st.limit}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (st.remaining == 0) BrandCoral else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
