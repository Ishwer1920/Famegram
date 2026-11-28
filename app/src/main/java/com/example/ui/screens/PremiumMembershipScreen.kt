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
import com.example.model.PlayerProfile
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandRoyalPurple
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.PremiumGoldGradient
import com.example.ui.theme.PremiumLuxuryGradient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Luxury dark + purple & gold FameGram Premium Membership page.
 * Price: ₹1,999 INR / month — Monthly Recurring Google Play Subscription (`famegram_premium_monthly`).
 * Supports:
 * - Option A: Access Code redemption (`wasted` unlocks Premium in development builds; server-validated in release).
 * - Option B: Google Play Monthly Subscription (`ProductType.SUBS`, zero-trust backend verification).
 */
@Composable
fun PremiumMembershipScreen(
    profile: PlayerProfile,
    billingState: BillingUiState,
    onBack: () -> Unit,
    onLaunchSubscription: () -> Unit,
    onRestoreSubscription: () -> Unit,
    onRedeemAccessCode: (code: String, onError: (String) -> Unit) -> Unit
) {
    var showTermsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var accessCodeDraft by remember { mutableStateOf("") }
    var accessCodeError by remember { mutableStateOf<String?>(null) }

    val haptics = LocalHapticFeedback.current
    val isActivePremium = remember(
        profile.isPremium,
        profile.premiumSubscriptionStatus,
        profile.premiumExpiresAtEpochMs
    ) {
        QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
    }

    val displayPrice = billingState.formattedPrice.ifBlank { "₹1,999/month" }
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
                        Color(0xFF130824),
                        Color(0xFF0B0A0D),
                        Color(0xFF0E0916)
                    )
                )
            ),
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
                        tint = Color.White
                    )
                }
                Text(
                    text = "FameGram Premium",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (isActivePremium) "VIP ACTIVE" else "MONTHLY",
                        color = BrandGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Luxury Hero Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF19102A)),
                border = BorderStroke(1.5.dp, PremiumGoldGradient)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    BrandRoyalPurple.copy(alpha = 0.44f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(PremiumLuxuryGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Premium Crown",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "FameGram Premium",
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Unlimited AI DMs, unlimited posts & stories, VIP creator badges, and advanced analytics.",
                            color = Color(0xFFC8BEDE),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))

                        // Pricing Pill
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF261842),
                            border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.55f))
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = displayPrice,
                                    color = BrandGold,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Monthly Recurring Subscription • Cancel Anytime",
                                    color = Color(0xFFE7D9FF),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        // Entitlement / Subscription Status or Subscribe CTA
                        when {
                            isActivePremium -> {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = BrandEmerald.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, BrandEmerald),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.Verified,
                                                contentDescription = "Premium Active",
                                                tint = BrandEmerald
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = when (profile.premiumSubscriptionStatus) {
                                                    "GRACE_PERIOD" -> "PREMIUM ACTIVE (GRACE PERIOD)"
                                                    "CANCELLED" -> "PREMIUM ACTIVE (CANCELS AT END)"
                                                    else -> "FAMEGRAM PREMIUM ACTIVE"
                                                },
                                                color = BrandEmerald,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp
                                            )
                                        }
                                        val detailText = buildString {
                                            append(
                                                if (profile.premiumSource == "ACCESS_CODE") {
                                                    "Activated via Access Code"
                                                } else if (profile.premiumAutoRenewing) {
                                                    "Google Play Monthly • Auto-renewing"
                                                } else {
                                                    "Google Play Monthly Subscription"
                                                }
                                            )
                                            if (expiryLabel != null) {
                                                append(" • Valid until $expiryLabel")
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = detailText,
                                            color = Color(0xFFD7F7E8),
                                            fontSize = 11.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            isPendingVerification -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = BrandAmber.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Subscription Pending Server Verification",
                                            color = BrandAmber,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Your Google Play monthly subscription receipt has been submitted securely. Premium activates automatically once verified via Google Play Developer API.",
                                            color = Color(0xFFE4DCEB),
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            else -> {
                                Button(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLaunchSubscription()
                                    },
                                    enabled = !billingState.isPurchaseInFlight,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("unlock_famegram_premium_button"),
                                    shape = RoundedCornerShape(28.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BrandGold,
                                        contentColor = Color(0xFF1A1002)
                                    )
                                ) {
                                    if (billingState.isPurchaseInFlight) {
                                        CircularProgressIndicator(
                                            color = Color(0xFF1A1002),
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Text(
                                        text = "SUBSCRIBE • ₹1,999 / MONTH",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        }

                        val statusMsg = billingState.statusMessage
                        if (!statusMsg.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = statusMsg,
                                color = Color(0xFFBEB2D6),
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRestoreSubscription,
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, Color(0xFF473766)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_purchase_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Restore subscription",
                                tint = Color(0xFFD7C8F5),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Restore & Resync Subscription",
                                color = Color(0xFFD7C8F5),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Option A: Access Code Redemption Card (Separate from Sandbox Mode)
        if (!isActivePremium) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF171124)),
                    border = BorderStroke(1.dp, BrandViolet.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = "Premium access code",
                                tint = BrandGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Have a Premium Access Code?",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Text(
                            text = if (BuildConfig.DEBUG) {
                                "Development build active: enter an authorized Premium access code below to unlock and sync FameGram Premium on your account."
                            } else {
                                "Enter a valid promotional or creator partner code. Production codes are verified securely via our backend."
                            },
                            color = Color(0xFFB5A9CE),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                        OutlinedTextField(
                            value = accessCodeDraft,
                            onValueChange = {
                                accessCodeDraft = it.take(32)
                                accessCodeError = null
                            },
                            placeholder = { Text("Enter access code...", color = Color(0xFF7D7296)) },
                            singleLine = true,
                            isError = accessCodeError != null,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = BrandGold,
                                unfocusedBorderColor = Color(0xFF3E3259),
                                focusedContainerColor = Color(0xFF1F1633),
                                unfocusedContainerColor = Color(0xFF1F1633)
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
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRedeemAccessCode(accessCodeDraft) { err ->
                                    accessCodeError = err
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandViolet,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("premium_access_code_submit")
                        ) {
                            Text("Redeem Access Code", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // Free vs Premium Comparison Matrix
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF15121D)),
                border = BorderStroke(1.dp, Color(0xFF2B243A))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Free vs. FameGram Premium",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Feature",
                            color = Color(0xFF9F96B5),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1.4f)
                        )
                        Text(
                            text = "Free (24h)",
                            color = Color(0xFF9F96B5),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.8f)
                        )
                        Text(
                            text = "Premium",
                            color = BrandGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = Color(0xFF282236)
                    )
                    val rows = listOf(
                        Triple("AI Direct Messages", "20 / 24h", "Unlimited"),
                        Triple("Photo & Reel Posts", "3 / 24h", "Unlimited"),
                        Triple("24h Stories", "5 / 24h", "Unlimited"),
                        Triple("Likes", "100 / 24h", "Unlimited"),
                        Triple("Comments", "30 / 24h", "Unlimited"),
                        Triple("AI Chat Priority & Memory", "Standard", "Priority VIP"),
                        Triple("All 10 AI Personality Types", "Standard", "VIP Access"),
                        Triple("Creator Analytics Suite", "Core", "Advanced Pro"),
                        Triple("Profile Themes & Badge", "5 Themes", "Exclusive Gold")
                    )
                    rows.forEachIndexed { idx, (label, freeVal, premVal) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                color = Color.White,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1.4f)
                            )
                            Text(
                                text = freeVal,
                                color = Color(0xFFA79EB8),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.8f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.weight(0.9f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = BrandGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = premVal,
                                    color = BrandGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (idx < rows.lastIndex) {
                            HorizontalDivider(color = Color(0xFF211C2E))
                        }
                    }
                }
            }
        }

        // Fair-Play & Subscription Transparency Notice
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF15121D)),
                border = BorderStroke(1.dp, Color(0xFF2A2438))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Subscription security",
                        tint = BrandViolet,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Google Play Monthly Subscription & Fair Play",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Billed via Google Play as a monthly recurring subscription (${QuotaAndLoyaltyEngine.PREMIUM_PRODUCT_ID}) at ₹1,999 INR/month. Renews automatically unless cancelled at least 24 hours before the end of the current period in Google Play Subscriptions. Sandbox Mode remains strictly separate.",
                            color = Color(0xFFA79EB8),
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
                    Text("Terms of Service", color = Color(0xFFBBAAD9), fontSize = 12.sp)
                }
                Text("•", color = Color(0xFF6B6082), modifier = Modifier.padding(top = 12.dp))
                TextButton(onClick = { showPrivacyDialog = true }) {
                    Text("Privacy Policy", color = Color(0xFFBBAAD9), fontSize = 12.sp)
                }
            }
        }
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("FameGram Terms of Service") },
            text = {
                Text(
                    "FameGram is a fictional social media simulation game. All follower counts, simulated fans, brand campaigns, and AI persona chats are simulated for entertainment. FameGram Premium (₹1,999 INR / month recurring subscription) is processed via Google Play Billing and verified server-side. Cancel anytime via Google Play Store > Subscriptions."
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
                    "FameGram stores your game profile, posts, stories, and chat history securely in your private Firebase Firestore workspace tied to your Google Sign-In UID. Uploaded photos and videos remain stored in app-private storage. You may permanently delete your account and all cloud data at any time in Settings > Account & Safety."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }
}

/**
 * Friendly modal shown whenever a Free-tier player hits any rolling 24-hour quota.
 */
@Composable
fun QuotaLimitDialog(
    status: QuotaStatus,
    onDismiss: () -> Unit,
    onUpgrade: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF171224),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFDCD4EC),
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
                text = "Daily ${status.action.label} Limit Reached",
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "You've reached today's creator limit. Upgrade to FameGram Premium for unlimited access or wait for your rolling 24-hour window to reset.",
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF231A38)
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
                    containerColor = BrandGold,
                    contentColor = Color(0xFF1A1002)
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.testTag("quota_dialog_upgrade_button")
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Go Premium • ₹1,999/mo", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Wait for Reset", color = Color(0xFFB5A8CC))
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
    val isActivePremium = remember(
        profile.isPremium,
        profile.premiumSubscriptionStatus,
        profile.premiumExpiresAtEpochMs
    ) {
        QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
    }

    val statuses = remember(
        isActivePremium,
        profile.quotaDmTimestamps,
        profile.quotaPostTimestamps,
        profile.quotaStoryTimestamps,
        profile.quotaLikeTimestamps,
        profile.quotaCommentTimestamps
    ) {
        listOf(
            QuotaAndLoyaltyEngine.evaluate(QuotaAction.DIRECT_MESSAGE, profile.quotaDmTimestamps, isActivePremium),
            QuotaAndLoyaltyEngine.evaluate(QuotaAction.POST, profile.quotaPostTimestamps, isActivePremium),
            QuotaAndLoyaltyEngine.evaluate(QuotaAction.STORY, profile.quotaStoryTimestamps, isActivePremium),
            QuotaAndLoyaltyEngine.evaluate(QuotaAction.LIKE, profile.quotaLikeTimestamps, isActivePremium),
            QuotaAndLoyaltyEngine.evaluate(QuotaAction.COMMENT, profile.quotaCommentTimestamps, isActivePremium)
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
                        text = if (isActivePremium) "FameGram Premium Quotas" else "Rolling 24h Free Quotas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isActivePremium) "Unlimited access unlocked across all creator tools"
                        else "Each action resets automatically 24 hours after use",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isActivePremium) {
                    Button(
                        onClick = onUpgradeClick,
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandGold,
                            contentColor = Color(0xFF1A1002)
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
                        text = st.action.label,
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
                            color = if (st.remaining == 0) BrandCoral else BrandAmber,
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
