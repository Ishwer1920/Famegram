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
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdminAuditLogEntry
import com.example.model.AdminSession
import com.example.model.FounderSecurityStatus
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FounderSecurityCenterSection(
    session: AdminSession?,
    status: FounderSecurityStatus?,
    issuedRecoveryCodes: List<String>,
    recoveryCodesWarning: String,
    auditLogs: List<AdminAuditLogEntry>,
    onRefreshStatus: () -> Unit,
    onConfigureBackupOwner: (email: String, clearBackup: Boolean) -> Unit,
    onGenerateRecoveryCodes: () -> Unit,
    onClearDisplayedRecoveryCodes: () -> Unit,
    onRevokeRecoveryCodes: () -> Unit,
    onRevokeAllOtherAdminSessions: () -> Unit
) {
    if (session?.isFounderCeo != true) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Founder Security Center is restricted exclusively to the verified Founder CEO.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    var backupOwnerEmail by remember(status?.backupOwnerEmail) {
        mutableStateOf(status?.backupOwnerEmail.orEmpty())
    }
    var confirmRevokeCodes by remember { mutableStateOf(false) }
    var confirmRevokeSessions by remember { mutableStateOf(false) }

    val founderAuditLogs = remember(auditLogs) {
        auditLogs.filter { it.action.startsWith("FOUNDER_") }.take(12)
    }

    LaunchedEffect(Unit) {
        onRefreshStatus()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = BrandEmerald)
                            Text("Founder Security Center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onRefreshStatus, modifier = Modifier.testTag("founder_sec_refresh_btn")) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync")
                        }
                    }
                    Text(
                        text = "Zero-trust Founder continuity: UID-bound ownership, verified Backup Owner, scrypt-hashed one-time recovery codes, and session kill-switch. No hardcoded master password exists anywhere.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Primary Founder: ${status?.primaryFounderEmail?.ifBlank { session.adminEmail } ?: session.adminEmail}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Bound UID: ${status?.primaryFounderUid?.ifBlank { session.uid } ?: session.uid}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Verified Backup Owner configuration
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Verified Backup Owner", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = if (status == null || status.backupOwnerEmail.isBlank()) {
                            "No Backup Owner configured. Assign a second verified Google account you control to recover access if your primary account is unavailable."
                        } else {
                            "Active Backup Owner: ${status.backupOwnerEmail} (UID: ${status.backupOwnerUid.take(12)}...)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = backupOwnerEmail,
                        onValueChange = { backupOwnerEmail = it },
                        label = { Text("Backup Owner Google Email") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("founder_backup_email_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onConfigureBackupOwner(backupOwnerEmail.trim(), false) },
                            enabled = backupOwnerEmail.trim().contains("@"),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("founder_save_backup_btn")
                        ) {
                            Text("Save Backup Owner")
                        }
                        if (!status?.backupOwnerEmail.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    backupOwnerEmail = ""
                                    onConfigureBackupOwner("", true)
                                },
                                modifier = Modifier.testTag("founder_clear_backup_btn")
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }

        // One-time Emergency Recovery Codes
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = BrandAmber)
                        Text("One-Time Recovery Codes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    val activeCount = status?.activeRecoveryCodesCount ?: 0
                    val usedCount = status?.usedRecoveryCodesCount ?: 0
                    val revokedCount = status?.revokedRecoveryCodesCount ?: 0
                    Text(
                        text = "Active: $activeCount • Used: $usedCount • Revoked: $revokedCount",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activeCount > 0) BrandEmerald else BrandAmber
                    )
                    if (status?.isLockedOut == true) {
                        Text(
                            text = "Recovery attempts are temporarily rate-limited due to failed attempts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandCoral
                        )
                    }
                    Text(
                        text = "Codes are generated with high-entropy server randomness, salted & hashed via scrypt, and shown only once. Regenerating automatically invalidates prior unused codes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onGenerateRecoveryCodes,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("founder_generate_codes_btn")
                        ) {
                            Text(if (activeCount > 0) "Regenerate Codes" else "Generate 8 Codes")
                        }
                        if (activeCount > 0) {
                            OutlinedButton(
                                onClick = { confirmRevokeCodes = true },
                                modifier = Modifier.testTag("founder_revoke_codes_btn")
                            ) {
                                Text("Revoke All", color = BrandCoral)
                            }
                        }
                    }
                }
            }
        }

        // Session Kill-Switch & Break-Glass Instructions
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LockReset, contentDescription = null, tint = BrandCoral)
                        Text("Incident Response & Break-Glass", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { confirmRevokeSessions = true },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("founder_revoke_all_sessions_btn")
                    ) {
                        Text("Revoke All Other Admin Sessions")
                    }
                    HorizontalDivider()
                    Text(
                        text = "Firebase Project-Owner Break-Glass Recovery",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "If both Primary Founder and Backup Owner Google accounts are permanently inaccessible, sign into Google Cloud / Firebase Console as the Firebase Project Owner, update Firestore document `founderSecurity/primary` (`primaryFounderUid`, `primaryFounderEmail`), and immediately revoke compromised `adminSessions` documents.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (founderAuditLogs.isNotEmpty()) {
            item {
                Text("Founder Security Audit Log", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(founderAuditLogs, key = { it.id }) { log ->
                val ts = remember(log.timestampEpochMs) {
                    SimpleDateFormat("MMM d, hh:mm a", Locale.US).format(Date(log.timestampEpochMs))
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${log.action} • $ts", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(log.summary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    // One-time recovery codes reveal dialog (shown ONCE, never stored in plaintext)
    if (issuedRecoveryCodes.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = onClearDisplayedRecoveryCodes,
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = BrandAmber) },
            title = { Text("Save Recovery Codes Now", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = recoveryCodesWarning.ifBlank { "Store these one-time codes offline. They will never be displayed again." },
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandCoral
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    issuedRecoveryCodes.forEachIndexed { idx, code ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${idx + 1}. $code",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = onClearDisplayedRecoveryCodes) {
                    Text("I Saved These Codes")
                }
            }
        )
    }

    if (confirmRevokeCodes) {
        AlertDialog(
            onDismissRequest = { confirmRevokeCodes = false },
            title = { Text("Revoke All Recovery Codes?", fontWeight = FontWeight.Bold) },
            text = { Text("All active unused Founder recovery codes will be permanently invalidated. You can generate a fresh set afterward.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                    onClick = {
                        confirmRevokeCodes = false
                        onRevokeRecoveryCodes()
                    }
                ) { Text("Revoke All") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRevokeCodes = false }) { Text("Cancel") }
            }
        )
    }

    if (confirmRevokeSessions) {
        AlertDialog(
            onDismissRequest = { confirmRevokeSessions = false },
            title = { Text("Revoke All Other Admin Sessions?", fontWeight = FontWeight.Bold) },
            text = { Text("Every other active administrator session will be terminated immediately and must re-verify.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                    onClick = {
                        confirmRevokeSessions = false
                        onRevokeAllOtherAdminSessions()
                    }
                ) { Text("Revoke Sessions") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRevokeSessions = false }) { Text("Cancel") }
            }
        )
    }
}
