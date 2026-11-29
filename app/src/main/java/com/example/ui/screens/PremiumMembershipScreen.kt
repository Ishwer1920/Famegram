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
    onRedeemAccessCode: (code: String, onError: (String) -> Unit) -> Unit
) {
    var showTermsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAccessCodeDialog by remember { mutableStateOf(false) }
    var accessCodeDraft by remember { mutableStateOf("") }
    var accessCodeError by remember { mutableStateOf<String?>(null) }

    val haptics = LocalHapticFeedback.current
    val activeTier = remember(
        profile.isPremium,
        profile.subscriptionTier,
        profile.premiumSubscriptionStatus,
        profile.premiumExpiresAtEpochMs
    ) {
        QuotaAndLoyaltyEngine.resolveActiveTier(profile)
    }
    val isPendingVerification = profile.premiumPurchaseState == "PENDING_VERIFICATION" ||
        profile.premiumSubscriptionStatus == "PENDING_VERIFICATION" ||
        billingState.hasPendingPurchase

    val expiryLabel = remember(profile.premiumExpiresAtEpochMs) {
        if (profile.premiumExpiresAtEpochMs > 0L) {
            SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(profile.premiumExpiresAtEpochMs))
        } else {
            null
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A120F),
                        DarkBackground,
                        Color(0xFF100E12)
                    )
                )
            )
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
                        tint = DarkOnSurface
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FameGram Premium",
                        color = DarkOnSurface,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "1-Month Subscriptions • Basic, Pro & Max",
                        color = DarkOnSurfaceMuted,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (activeTier != SubscriptionTier.FREE) BrandEmerald.copy(alpha = 0.18f) else BrandCopper.copy(alpha = 0.18f),
                    border = BorderStroke(
                        1.dp,
                        if (activeTier != SubscriptionTier.FREE) BrandEmerald.copy(alpha = 0.6f) else BrandCopper.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = if (activeTier != SubscriptionTier.FREE) "${activeTier.displayName.uppercase()} ACTIVE" else "1-MONTH PLANS",
                        color = if (activeTier != SubscriptionTier.FREE) BrandEmerald else BrandCopperGlow,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Current Active Membership Banner / Pending Verification
        if (activeTier != SubscriptionTier.FREE || isPendingVerification) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                    border = BorderStroke(
                        1.dp,
                        if (activeTier != SubscriptionTier.FREE) BrandEmerald else BrandAmber
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (activeTier != SubscriptionTier.FREE) Icons.Filled.Verified else Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = if (activeTier != SubscriptionTier.FREE) BrandEmerald else BrandAmber
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (activeTier != SubscriptionTier.FREE) {
                                    "Current Plan: FameGram ${activeTier.displayName} (${activeTier.priceDisplay})"
                                } else {
                                    "Subscription Pending Server Verification"
                                },
                                color = DarkOnSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        val statusDetail = if (activeTier != SubscriptionTier.FREE) {
                            buildString {
                                append("Status: ${profile.premiumSubscriptionStatus}")
                                if (profile.premiumSource.isNotBlank() && profile.premiumSource != "NONE") {
                                    append(" • Source: ${profile.premiumSource}")
                                }
                                if (expiryLabel != null) {
                                    append(" • Valid until $expiryLabel")
                                }
                            }
                        } else {
                            "Your Google Play monthly purchase token has been submitted securely. Entitlement unlocks once verified by the backend."
                        }
                        Text(
                            text = statusDetail,
                            color = DarkOnSurfaceMuted,
                            fontSize = 12.sp
                        )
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
                isRecommended -> BorderStroke(1.5.dp, BrandCopper)
                else -> BorderStroke(1.dp, Color(0xFF342E38))
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("tier_card_${tier.name.lowercase()}"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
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
                                    color = DarkOnSurface,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (isRecommended) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = BrandCopper.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = "POPULAR",
                                            color = BrandCopperGlow,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (tier == SubscriptionTier.MAX) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = BrandGold.copy(alpha = 0.2f)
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
                                    SubscriptionTier.BASIC -> "Essential upgrade for active creators"
                                    SubscriptionTier.PRO -> "Priority AI, deeper analytics & discovery controls"
                                    SubscriptionTier.MAX -> "Maximum creator power, highest limits & VIP perks"
                                    SubscriptionTier.FREE -> ""
                                },
                                color = DarkOnSurfaceMuted,
                                fontSize = 12.sp
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = priceLabel,
                                color = if (tier == SubscriptionTier.MAX) BrandGold else BrandCopperSoft,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "1 month only",
                                color = DarkOnSurfaceMuted,
                                fontSize = 10.sp
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFF26222B))

                    val highlights = when (tier) {
                        SubscriptionTier.BASIC -> listOf(
                            "${ent.dailyDmLimit} AI Direct Messages / 24h (up from 20)",
                            "${ent.dailyPostsLimit} Posts & ${ent.dailyStoriesLimit} Stories / 24h",
                            "${ent.dailyLikesLimit} Likes & ${ent.dailyCommentsLimit} Comments / 24h",
                            "Basic Creator Analytics + Verified Style Badge",
                            "Standard AI priority & basic discovery controls"
                        )
                        SubscriptionTier.PRO -> listOf(
                            "${ent.dailyDmLimit} AI Direct Messages / 24h",
                            "${ent.dailyPostsLimit} Posts & ${ent.dailyStoriesLimit} Stories / 24h",
                            "Advanced Creator Analytics + Discovery Preferences",
                            "Priority Gemini AI Responses + Pro Badge",
                            "Full celebrity & creator persona access"
                        )
                        SubscriptionTier.MAX -> listOf(
                            "${ent.dailyDmLimit} AI Direct Messages / 24h (Highest Capacity)",
                            "${ent.dailyPostsLimit} Posts & ${ent.dailyStoriesLimit} Stories / 24h",
                            "Full Pro Analytics + Top Discovery Controls & Boosts",
                            "Fastest VIP Gemini AI Priority + Exclusive Gold Max Badge",
                            "Priority live creator controls & maximum customization"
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
                                tint = if (tier == SubscriptionTier.MAX) BrandGold else BrandCopperSoft,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = perk,
                                color = DarkOnSurface,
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
                                else -> BrandCopper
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

                    // Phase 5: Access code option accessible from every plan card
                    TextButton(
                        onClick = { showAccessCodeDialog = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("tier_access_code_${tier.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = DarkOnSurfaceMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Have an access code?",
                            color = DarkOnSurfaceMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Restore Purchases & Billing Status
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val statusMsg = billingState.statusMessage
                if (!statusMsg.isNullOrBlank()) {
                    Text(
                        text = statusMsg,
                        color = BrandCopperGlow,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
                OutlinedButton(
                    onClick = onRestoreSubscription,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, Color(0xFF3E3845)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restore_purchase_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Restore purchases",
                        tint = DarkOnSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Restore & Resync Purchases",
                        color = DarkOnSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Phase 7: Full Free | Basic | Pro | Max Entitlement Comparison Table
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
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, Color(0xFF2B2730))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Compare Monthly Plans",
                        color = DarkOnSurface,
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
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF28242D))
                    ComparisonRow("Price / mo", "₹0", "₹599", "₹999", "₹1,999")
                    ComparisonRow("AI Chats/24h", "${freeE.dailyDmLimit}", "${basicE.dailyDmLimit}", "${proE.dailyDmLimit}", "${maxE.dailyDmLimit}")
                    ComparisonRow("Posts/24h", "${freeE.dailyPostsLimit}", "${basicE.dailyPostsLimit}", "${proE.dailyPostsLimit}", "${maxE.dailyPostsLimit}")
                    ComparisonRow("Stories/24h", "${freeE.dailyStoriesLimit}", "${basicE.dailyStoriesLimit}", "${proE.dailyStoriesLimit}", "${maxE.dailyStoriesLimit}")
                    ComparisonRow("Likes/24h", "${freeE.dailyLikesLimit}", "${basicE.dailyLikesLimit}", "${proE.dailyLikesLimit}", "${maxE.dailyLikesLimit}")
                    ComparisonRow("Comments/24h", "${freeE.dailyCommentsLimit}", "${basicE.dailyCommentsLimit}", "${proE.dailyCommentsLimit}", "${maxE.dailyCommentsLimit}")
                    ComparisonRow("Analytics", "Core", "Basic+", "Pro", "Max")
                    ComparisonRow("Discovery", "Basic", "Basic", "Full", "Full+")
                    ComparisonRow("AI Priority", "Std", "Std+", "Fast", "VIP")
                }
            }
        }

        // Subscription Transparency Notice (strictly noting Sandbox is separate)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                border = BorderStroke(1.dp, Color(0xFF2D2933))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Subscription security",
                        tint = BrandCopperSoft,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Monthly Billing & Fair-Play Transparency",
                            color = DarkOnSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Basic (₹599/month), Pro (₹999/month), and Max (₹1,999/month) are 1-month recurring Google Play subscriptions verified server-side. Cancel anytime via Google Play Store > Subscriptions. Sandbox Mode is a separate add-on managed only inside Settings.",
                            color = DarkOnSurfaceMuted,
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
                    Text("Terms of Service", color = DarkOnSurfaceMuted, fontSize = 12.sp)
                }
                Text("•", color = DarkOnSurfaceMuted, modifier = Modifier.padding(top = 12.dp))
                TextButton(onClick = { showPrivacyDialog = true }) {
                    Text("Privacy Policy", color = DarkOnSurfaceMuted, fontSize = 12.sp)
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (isHeader) DarkOnSurfaceMuted else DarkOnSurface,
            fontSize = 11.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1.35f)
        )
        Text(
            text = c1,
            color = DarkOnSurfaceMuted,
            fontSize = 11.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.65f)
        )
        Text(
            text = c2,
            color = if (isHeader) BrandCopperSoft else DarkOnSurface,
            fontSize = 11.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.7f)
        )
        Text(
            text = c3,
            color = if (isHeader) BrandCopper else BrandCopperSoft,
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
