package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCount
import com.example.engine.VerificationEngine
import com.example.model.PlayerProfile
import com.example.model.VerificationApplication
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerificationApplicationScreen(
    profile: PlayerProfile,
    applications: List<VerificationApplication>,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSubmitApplication: (knownAsNote: String, proofLink: String) -> Unit
) {
    val policy = remember(profile.followerCount) {
        VerificationEngine.resolveTierPolicy(profile.followerCount)
    }
    var knownAsNote by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var proofLink by remember(profile.website) { mutableStateOf(profile.website) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Blue Tick Verification", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (profile.verifiedBadge) Color(0x1F3897F0) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (profile.verifiedBadge) Color(0xFF3897F0) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = Color(0xFF3897F0),
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = if (profile.verifiedBadge) {
                                    "@${profile.username} is Verified"
                                } else {
                                    "Verification Status: Not Verified"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = "Followers: ${formatCompactCount(profile.followerCount)} • Tier: ${policy.label} • Approval Chance: ${policy.approvalChancePercent}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!policy.eligibleToApply && !profile.verifiedBadge) {
                            Text(
                                text = "Reach 1,000 followers on @${profile.username} to unlock Blue Tick applications.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Follower Eligibility Tiers", fontWeight = FontWeight.Bold)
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
                                    text = if (tier.eligibleToApply) "${tier.approvalChancePercent}% odds" else "Ineligible",
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCurrent) BrandCoral else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (!profile.verifiedBadge) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Submit Verification Application", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = knownAsNote,
                            onValueChange = { knownAsNote = it },
                            label = { Text("Known As / Creator Identity") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = proofLink,
                            onValueChange = { proofLink = it },
                            label = { Text("Portfolio / Press Link (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onSubmitApplication(knownAsNote.trim(), proofLink.trim()) },
                            enabled = policy.eligibleToApply && !isSubmitting && knownAsNote.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3897F0)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSubmitting) "Evaluating Application..." else "Apply for Blue Tick",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (applications.isNotEmpty()) {
                item {
                    Text(
                        text = "Application History (${applications.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(applications, key = { it.id }) { app ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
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
                                            "REJECTED" -> BrandCoral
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
