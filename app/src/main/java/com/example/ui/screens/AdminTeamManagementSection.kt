package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AdminSecurityEngine
import com.example.model.AdminAuditLogEntry
import com.example.model.AdminPermission
import com.example.model.AdminPermissionCategory
import com.example.model.AdminRolePreset
import com.example.model.AdminSession
import com.example.model.AdminTeamMember
import com.example.model.RegisteredUserLookup
import com.example.model.TeamInviteOutcome
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminTeamManagementSection(
    session: AdminSession?,
    teamMembers: List<AdminTeamMember>,
    auditLogs: List<AdminAuditLogEntry>,
    registeredUsers: List<RegisteredUserLookup>,
    isSearchingUsers: Boolean,
    lastTeamInviteOutcome: TeamInviteOutcome? = null,
    onClearTeamInviteOutcome: () -> Unit = {},
    onSearchRegisteredUsers: (String) -> Unit,
    onClearRegisteredSearch: () -> Unit,
    onInviteOrUpdateTeamMember: (
        targetUid: String,
        email: String,
        displayName: String,
        username: String,
        rolePreset: AdminRolePreset,
        customRoleName: String,
        permissions: List<String>,
        sendPasswordSetupEmail: Boolean,
        existingTargetRole: AdminRolePreset?
    ) -> Unit,
    onSuspendTeamMember: (memberId: String, email: String) -> Unit,
    onRevokeTeamMember: (memberId: String, email: String) -> Unit,
    onReactivateTeamMember: (memberId: String, email: String) -> Unit,
    onRevokeTeamMemberSessions: (memberId: String, email: String) -> Unit = { _, _ -> }
) {
    val canInvite = session?.hasPermission(AdminPermission.TEAM_INVITE) == true
    val canEdit = session?.hasPermission(AdminPermission.TEAM_EDIT_ROLES) == true ||
        session?.hasPermission(AdminPermission.TEAM_ASSIGN_PERMS) == true
    val canRevoke = session?.hasPermission(AdminPermission.TEAM_REVOKE) == true
    val isFounder = session?.isFounderCeo == true

    var searchQuery by remember { mutableStateOf("") }
    var directInviteEmail by remember { mutableStateOf("") }
    var directInviteName by remember { mutableStateOf("") }
    var selectedUser by remember { mutableStateOf<RegisteredUserLookup?>(null) }
    var selectedRole by remember { mutableStateOf(AdminRolePreset.MODERATOR) }
    var customRoleName by remember { mutableStateOf("") }
    var selectedPermissions by remember { mutableStateOf(AdminRolePreset.MODERATOR.defaultPermissions.toSet()) }
    var sendPasswordSetupEmail by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<AdminTeamMember?>(null) }

    val availableRoles = remember(session, isFounder) {
        AdminRolePreset.entries.filter { preset ->
            AdminSecurityEngine.canAssignOrModifyRole(session, preset, existingTargetRole = null)
        }
    }

    val teamAuditLogs = remember(auditLogs) {
        auditLogs.filter {
            it.action.startsWith("TEAM_") || it.action.startsWith("ADMIN_SESSION") || it.action.startsWith("ADMIN_DEDICATED")
        }.take(12)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Security header
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = BrandEmerald,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Zero-Trust Admin Access Control",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Only registered FameGram users verified by UID can hold admin roles. No plaintext or default passwords are ever generated.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Registered user selector & role assignment card
        if (canInvite) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                            Icon(Icons.Default.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Assign Admin Role to Registered User",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Search registered user by Gmail or @username") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_team_user_search_input")
                            )
                            Button(
                                onClick = { onSearchRegisteredUsers(searchQuery) },
                                modifier = Modifier.testTag("admin_team_search_btn")
                            ) {
                                Text("Find")
                            }
                        }

                        if (selectedUser == null) {
                            OutlinedTextField(
                                value = directInviteEmail,
                                onValueChange = { directInviteEmail = it },
                                label = { Text("Or invite by Google email (no creator profile needed)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_team_direct_email_input")
                            )
                            if (directInviteEmail.trim().contains("@")) {
                                OutlinedTextField(
                                    value = directInviteName,
                                    onValueChange = { directInviteName = it },
                                    label = { Text("Teammate name (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val clean = directInviteEmail.trim().lowercase()
                                        selectedUser = RegisteredUserLookup(
                                            uid = "",
                                            email = clean,
                                            displayName = directInviteName.trim().ifBlank { clean.substringBefore("@") },
                                            username = ""
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_team_use_direct_email_btn")
                                ) {
                                    Text("Use $directInviteEmail for Dedicated Admin Invite")
                                }
                            }
                        }

                        if (isSearchingUsers) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Searching registered accounts...", style = MaterialTheme.typography.bodySmall)
                            }
                        } else if (registeredUsers.isNotEmpty() && selectedUser == null) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Select a registered account (${registeredUsers.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                registeredUsers.take(6).forEach { candidate ->
                                    Surface(
                                        onClick = {
                                            selectedUser = candidate
                                            onClearRegisteredSearch()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_candidate_${candidate.uid}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${candidate.displayName} (@${candidate.username.ifBlank { "user" }})",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = candidate.email.ifBlank { "UID: ${candidate.uid.take(12)}..." },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (candidate.subscriptionTier.isNotBlank() && candidate.subscriptionTier != "FREE") {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = BrandAmber.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = candidate.subscriptionTier,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = BrandAmber,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Identity confirmation card for selected user
                        selectedUser?.let { chosen ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = BrandEmerald.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = BrandEmerald, modifier = Modifier.size(18.dp))
                                            Text("Verified Registered Account", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = BrandEmerald)
                                        }
                                        TextButton(onClick = { selectedUser = null }) {
                                            Text("Change")
                                        }
                                    }
                                    Text("${chosen.displayName} • @${chosen.username.ifBlank { "creator" }}", fontWeight = FontWeight.SemiBold)
                                    Text("Email: ${chosen.email.ifBlank { "No email on profile" }}", style = MaterialTheme.typography.bodySmall)
                                    Text("UID: ${chosen.uid}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Text("Select Role", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableRoles.forEach { preset ->
                                    FilterChip(
                                        selected = selectedRole == preset,
                                        onClick = {
                                            selectedRole = preset
                                            if (preset != AdminRolePreset.CUSTOM) {
                                                selectedPermissions = preset.defaultPermissions.toSet()
                                            }
                                        },
                                        label = { Text(preset.title) },
                                        modifier = Modifier.testTag("admin_role_chip_${preset.id}")
                                    )
                                }
                            }
                            Text(
                                text = selectedRole.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (selectedRole == AdminRolePreset.CUSTOM) {
                                OutlinedTextField(
                                    value = customRoleName,
                                    onValueChange = { customRoleName = it },
                                    label = { Text("Custom Role Title (e.g. Trust & Safety Lead)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            HorizontalDivider()
                            if (canEdit) {
                                Text(
                                    text = "Granular Permissions (${selectedPermissions.size} selected)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                PermissionMatrixSelector(
                                    selectedPermissions = selectedPermissions,
                                    enabled = selectedRole != AdminRolePreset.CEO,
                                    onTogglePermission = { key ->
                                        selectedPermissions = if (key in selectedPermissions) {
                                            selectedPermissions - key
                                        } else {
                                            selectedPermissions + key
                                        }
                                    }
                                )
                            } else {
                                Text(
                                    text = "Preset permissions (${selectedRole.defaultPermissions.size}) will be assigned. Custom permission editing requires TEAM_EDIT_ROLES.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Include Password-Setup Link (if configured)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        "Teammates sign in via Team / Admin Login with Google + one-time activation code.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = sendPasswordSetupEmail,
                                    onCheckedChange = { sendPasswordSetupEmail = it }
                                )
                            }

                            Button(
                                onClick = {
                                    val permsToSend = if (canEdit) {
                                        selectedPermissions.toList()
                                    } else {
                                        selectedRole.defaultPermissions.toList()
                                    }
                                    onInviteOrUpdateTeamMember(
                                        chosen.uid,
                                        chosen.email,
                                        chosen.displayName,
                                        chosen.username,
                                        selectedRole,
                                        if (canEdit) customRoleName.trim() else "",
                                        permsToSend,
                                        sendPasswordSetupEmail,
                                        null
                                    )
                                    selectedUser = null
                                    searchQuery = ""
                                    directInviteEmail = ""
                                    directInviteName = ""
                                    customRoleName = ""
                                    sendPasswordSetupEmail = false
                                },
                                enabled = chosen.email.isNotBlank() && (selectedRole == AdminRolePreset.CEO || selectedPermissions.isNotEmpty()),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_team_invite_submit_btn")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Assign ${selectedRole.title} Access")
                            }
                        }
                    }
                }
            }
        }

        // Team directory header
        item {
            Text(
                text = "Admin Team Directory (${teamMembers.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (teamMembers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Only the Founder CEO currently holds admin privileges. Use the search above to assign roles to registered teammates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(teamMembers, key = { it.id }) { member ->
                val isProtectedCeo = member.rolePreset.equals("CEO", ignoreCase = true) && !isFounder
                val statusColor = when (member.status.uppercase()) {
                    "ACTIVE" -> BrandEmerald
                    "INVITED" -> BrandAmber
                    else -> BrandCoral
                }
                val lastLoginLabel = remember(member.lastLoginEpochMs) {
                    if (member.lastLoginEpochMs > 0L) {
                        SimpleDateFormat("MMM d, hh:mm a", Locale.US).format(Date(member.lastLoginEpochMs))
                    } else "Never"
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_member_card_${member.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.displayName.ifBlank { member.email },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = member.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = statusColor.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = member.status.ifBlank { if (member.active) "ACTIVE" else "REVOKED" },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "${member.customRoleName.ifBlank { AdminRolePreset.fromId(member.rolePreset.ifBlank { member.roleId }).title }} • ${member.permissions.size} permissions • Last login: $lastLoginLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (member.emailDeliveryStatus.isNotBlank()) {
                            Text(
                                text = "Invite email status: ${member.emailDeliveryStatus}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (member.emailDeliveryStatus == "SENT") BrandEmerald else BrandAmber
                            )
                        }

                        val memberRole = AdminRolePreset.fromId(member.rolePreset.ifBlank { member.roleId })
                        val canModifyThisMember = AdminSecurityEngine.canSuspendOrRevokeTarget(
                            actorSession = session,
                            targetEmail = member.email,
                            targetRole = memberRole
                        )

                        if (!isProtectedCeo && canModifyThisMember && (canEdit || canRevoke)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (canEdit) {
                                    OutlinedButton(
                                        onClick = { editingMember = member },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                }
                                if (canRevoke) {
                                    if (member.active) {
                                        OutlinedButton(
                                            onClick = { onSuspendTeamMember(member.id, member.email) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.PauseCircle, contentDescription = null, modifier = Modifier.size(15.dp), tint = BrandAmber)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Suspend")
                                        }
                                        Button(
                                            onClick = { onRevokeTeamMember(member.id, member.email) },
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.PersonRemove, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Revoke")
                                        }
                                    } else {
                                        Button(
                                            onClick = { onReactivateTeamMember(member.id, member.email) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Reactivate")
                                        }
                                    }
                                }
                            }
                            if (canRevoke && member.active) {
                                TextButton(
                                    onClick = { onRevokeTeamMemberSessions(member.uid.ifBlank { member.id }, member.email) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Revoke Active Sessions", color = BrandAmber, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Team audit history
        if (teamAuditLogs.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Team & Access Audit History",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(teamAuditLogs, key = { it.id }) { log ->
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
                        Text("By ${log.adminEmail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    // Edit team member dialog
    editingMember?.let { member ->
        var editPreset by remember(member.id) {
            mutableStateOf(AdminRolePreset.fromId(member.rolePreset.ifBlank { member.roleId }))
        }
        var editCustomName by remember(member.id) { mutableStateOf(member.customRoleName) }
        var editPermissions by remember(member.id) {
            mutableStateOf(AdminPermission.expandLegacyPermissions(member.permissions))
        }

        AlertDialog(
            onDismissRequest = { editingMember = null },
            title = { Text("Edit Role & Permissions", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(member.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            availableRoles.forEach { preset ->
                                FilterChip(
                                    selected = editPreset == preset,
                                    onClick = {
                                        editPreset = preset
                                        if (preset != AdminRolePreset.CUSTOM) {
                                            editPermissions = preset.defaultPermissions.toSet()
                                        }
                                    },
                                    label = { Text(preset.title) }
                                )
                            }
                        }
                        if (editPreset == AdminRolePreset.CUSTOM) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = editCustomName,
                                onValueChange = { editCustomName = it },
                                label = { Text("Custom Role Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    item {
                        PermissionMatrixSelector(
                            selectedPermissions = editPermissions,
                            enabled = editPreset != AdminRolePreset.CEO,
                            onTogglePermission = { key ->
                                editPermissions = if (key in editPermissions) {
                                    editPermissions - key
                                } else {
                                    editPermissions + key
                                }
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onInviteOrUpdateTeamMember(
                            member.uid.ifBlank { member.id },
                            member.email,
                            member.displayName,
                            member.username,
                            editPreset,
                            editCustomName.trim(),
                            editPermissions.toList(),
                            false,
                            AdminRolePreset.fromId(member.rolePreset.ifBlank { member.roleId })
                        )
                        editingMember = null
                    }
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMember = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Honest invitation outcome & one-time activation code modal
    lastTeamInviteOutcome?.let { outcome ->
        AlertDialog(
            onDismissRequest = onClearTeamInviteOutcome,
            title = { Text("Team Invitation Saved", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(outcome.message, style = MaterialTheme.typography.bodySmall)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (outcome.emailDeliveryStatus == "SENT") {
                            BrandEmerald.copy(alpha = 0.14f)
                        } else {
                            BrandAmber.copy(alpha = 0.14f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Email Delivery: ${outcome.emailDeliveryStatus}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (outcome.emailDeliveryNote.isNotBlank()) {
                                Text(outcome.emailDeliveryNote, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (outcome.oneTimeActivationCode.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("One-Time Email-Bound Activation Code (72h):", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = outcome.oneTimeActivationCode,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Share securely with ${outcome.email}. They can activate access from Sign-In → Team / Admin Login.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = onClearTeamInviteOutcome) { Text("Done") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PermissionMatrixSelector(
    selectedPermissions: Set<String>,
    enabled: Boolean,
    onTogglePermission: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminPermissionCategory.entries.forEach { category ->
            val perms = remember(category) { AdminPermission.entries.filter { it.category == category } }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    perms.forEach { perm ->
                        val checked = !enabled || perm.key in selectedPermissions
                        FilterChip(
                            selected = checked,
                            enabled = enabled,
                            onClick = { onTogglePermission(perm.key) },
                            label = { Text(perm.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }
    }
}
