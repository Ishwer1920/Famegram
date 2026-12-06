package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.example.core.formatCompactCount
import com.example.engine.VerificationEngine
import com.example.engine.VerificationEngine.VerificationLifecycleState
import com.example.model.PlayerProfile
import com.example.model.VerificationApplication
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerificationApplicationScreen(
    profile: PlayerProfile,
    applications: List<VerificationApplication>,
    isSubmitting: Boolean,
    publishedPostCount: Int = 1,
    onBack: () -> Unit,
    onSubmitApplication: (knownAsNote: String, proofLink: String) -> Unit
) {
    val policy = remember(profile.followerCount) {
        VerificationEngine.resolveTierPolicy(profile.followerCount)
    }
    val report = remember(
        profile.followerCount,
        profile.verifiedBadge,
        profile.displayName,
        profile.bio,
        publishedPostCount,
        applications
    ) {
        VerificationEngine.evaluateEligibility(
            followerCount = profile.followerCount,
            verifiedBadge = profile.verifiedBadge,
            displayName = profile.displayName,
            bio = profile.bio,
            publishedPostCount = publishedPostCount,
            applications = applications
        )
    }
    var knownAsNote by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var proofLink by remember(profile.website) { mutableStateOf(profile.website) }

    val statusAccent = when (report.state) {
        VerificationLifecycleState.APPROVED -> Color(0xFF3897F0)
        VerificationLifecycleState.PENDING_REVIEW -> BrandAmber
        VerificationLifecycleState.REJECTED, VerificationLifecycleState.REVOKED -> BrandCoral
        VerificationLifecycleState.ELIGIBLE -> BrandEmerald
        VerificationLifecycleState.NOT_ELIGIBLE, VerificationLifecycleState.NOT_APPLIED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Verification Center", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("verification_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("verification_center_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "verification_status_hero") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = GlassVariant.PREMIUM,
                    cornerRadius = 22.dp,
                    accentColor = statusAccent,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = when (report.state) {
                                        VerificationLifecycleState.PENDING_REVIEW -> Icons.Filled.HourglassTop
                                        VerificationLifecycleState.REVOKED -> Icons.Filled.ReportProblem
                                        else -> Icons.Filled.Verified
                                    },
                                    contentDescription = null,
                                    tint = statusAccent,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = if (profile.verifiedBadge) {
                                        "@${profile.username} is Verified"
                                    } else {
                                        "Blue Tick Verification"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            LiquidGlassPill(accentColor = statusAccent) {
                                Text(
                                    text = report.state.displayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Application-Only Policy: Blue Tick badges are never automatically granted at follower milestones. Eligible creators must apply and pass review.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = "Followers: ${formatCompactCount(profile.followerCount)} • Review Tier: ${policy.label} • Review Odds: ${policy.approvalChancePercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Configurable Eligibility Checklist
            item(key = "verification_checklist") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = GlassVariant.CARD,
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Eligibility Requirements",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        EligibilityCheckRow(
                            label = "At least ${formatCompactCount(report.config.minFollowers)} followers",
                            detail = "Current: ${formatCompactCount(profile.followerCount)}",
                            passed = report.followersMet
                        )
                        EligibilityCheckRow(
                            label = "Complete creator profile (display name & bio)",
                            detail = if (report.profileCompleteMet) "Profile details complete" else "Add a display name and bio (6+ chars)",
                            passed = report.profileCompleteMet
                        )
                        EligibilityCheckRow(
                            label = "Active creator standing (${report.config.minPublishedPosts}+ published post)",
                            detail = "Published posts: $publishedPostCount",
                            passed = report.activityStandingMet
                        )
                        if (report.hasPendingApplication) {
                            Text(
                                text = "You already have a verification application under review. Duplicate pending submissions are blocked until review completes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandAmber,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("verification_pending_notice")
                            )
                        }
                    }
                }
            }

            item(key = "verification_tier_odds") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = GlassVariant.SETTINGS,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Review Tier Guide", fontWeight = FontWeight.Bold)
                        VerificationEngine.TIER_POLICIES.forEach { tier ->
                            val isCurrent = tier.tierCode == policy.tierCode
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tier.label,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) BrandCoral else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (tier.eligibleToApply) "${tier.approvalChancePercent}% review odds" else "Not eligible",
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCurrent) BrandCoral else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (!profile.verifiedBadge) {
                item(key = "verification_submit_form") {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = GlassVariant.CARD,
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Submit Verification Application", fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = knownAsNote,
                                onValueChange = { knownAsNote = it },
                                label = { Text("Known As / Creator Identity") },
                                singleLine = true,
                                enabled = !report.hasPendingApplication && !isSubmitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verification_known_as_input")
                            )
                            OutlinedTextField(
                                value = proofLink,
                                onValueChange = { proofLink = it },
                                label = { Text("Portfolio / Press Link (optional)") },
                                singleLine = true,
                                enabled = !report.hasPendingApplication && !isSubmitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verification_proof_link_input")
                            )
                            Button(
                                onClick = { onSubmitApplication(knownAsNote.trim(), proofLink.trim()) },
                                enabled = report.canSubmitApplication && !isSubmitting && knownAsNote.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3897F0)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verification_submit_button")
                            ) {
                                Icon(Icons.Filled.Verified, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isSubmitting -> "Submitting Application..."
                                        report.hasPendingApplication -> "Application Pending Review"
                                        !report.canSubmitApplication -> "Complete Requirements Above"
                                        else -> "Apply for Blue Tick"
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (applications.isNotEmpty()) {
                item(key = "verification_history_header") {
                    Text(
                        text = "Application History (${applications.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(applications, key = { it.id }) { app ->
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = GlassVariant.SETTINGS,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${app.tierLabel} • ${formatCompactCount(app.followerCountAtApply)} followers",
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (app.isGiftGrant) {
                                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(16.dp))
                                    } else if (app.status == "APPROVED") {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BrandEmerald, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = app.status,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = when (app.status) {
                                            "APPROVED", "GIFTED" -> BrandEmerald
                                            "REJECTED", "REVOKED" -> BrandCoral
                                            else -> BrandAmber
                                        }
                                    )
                                }
                            }
                            if (app.statusReason.isNotBlank()) {
                                Text(
                                    text = app.statusReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EligibilityCheckRow(
    label: String,
    detail: String,
    passed: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (passed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (passed) BrandEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
