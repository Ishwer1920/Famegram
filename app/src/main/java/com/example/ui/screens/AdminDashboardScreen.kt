package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.PerformanceMonitor
import com.example.core.formatCompactCount
import com.example.model.AdminAnnouncementRecord
import com.example.model.AdminAuditLogEntry
import com.example.model.AdminPermission
import com.example.model.AdminRolePreset
import com.example.model.AdminSession
import com.example.model.AdminStatsTimeWindow
import com.example.model.AdminSystemStatistics
import com.example.model.AdminTeamMember
import com.example.model.AdminUserSummary
import com.example.model.AnnouncementAudienceTarget
import com.example.model.AppFeatureKey
import com.example.model.FcmDeviceTokenRecord
import com.example.model.FeatureAvailabilityState
import com.example.model.FounderSecurityStatus
import com.example.model.GlobalAdminConfig
import com.example.model.NotificationDeliveryDiagnostic
import com.example.model.NotificationPriorityLevel
import com.example.model.RegisteredUserLookup
import com.example.model.TeamInviteOutcome
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class AdminModuleTab(val label: String) {
    DASHBOARD("Dashboard"),
    USERS("Users"),
    TEAM("Admin Team"),
    CONTENT("Content"),
    AI_CONTROLS("AI & Economy"),
    SUBSCRIPTIONS("Subscriptions"),
    SYSTEM_HEALTH("System Health"),
    FOUNDER_SECURITY("Founder Security")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    config: GlobalAdminConfig,
    session: AdminSession?,
    users: List<AdminUserSummary>,
    auditLogs: List<AdminAuditLogEntry>,
    teamMembers: List<AdminTeamMember> = emptyList(),
    announcements: List<AdminAnnouncementRecord> = emptyList(),
    notificationDiagnostics: List<NotificationDeliveryDiagnostic> = emptyList(),
    activeUserTokens: List<FcmDeviceTokenRecord> = emptyList(),
    registeredUserResults: List<RegisteredUserLookup> = emptyList(),
    isSearchingRegisteredUsers: Boolean = false,
    isBusy: Boolean,
    systemStats: AdminSystemStatistics? = null,
    selectedStatsWindow: AdminStatsTimeWindow = AdminStatsTimeWindow.ALL_TIME,
    isLoadingStats: Boolean = false,
    statsError: String? = null,
    lastTeamInviteOutcome: TeamInviteOutcome? = null,
    founderSecurityStatus: FounderSecurityStatus? = null,
    issuedRecoveryCodes: List<String> = emptyList(),
    recoveryCodesWarning: String = "",
    onBack: () -> Unit,
    onLockSession: () -> Unit,
    onRefreshUsers: () -> Unit,
    onSelectStatsWindow: (AdminStatsTimeWindow) -> Unit = {},
    onClearTeamInviteOutcome: () -> Unit = {},
    onSearchRegisteredUsers: (String) -> Unit = {},
    onClearRegisteredUserSearch: () -> Unit = {},
    onUpdateFeatureFlag: (AppFeatureKey, FeatureAvailabilityState, String, Int) -> Unit,
    onMoveFeatureOrder: (Int, Int) -> Unit = { _, _ -> },
    onMoveSettingsOrder: (Int, Int) -> Unit = { _, _ -> },
    onUpdateSystemConfig: (Long, Double, Boolean, String) -> Unit,
    onUpdateEconomyConfig: (Long, Long, Long, Long, Long, Long, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onInviteTeamMember: (String, String, String, String, AdminRolePreset, String, List<String>, Boolean, AdminRolePreset?) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onSuspendTeamMember: (String, String) -> Unit = { _, _ -> },
    onRevokeTeamMember: (String, String) -> Unit = { _, _ -> },
    onReactivateTeamMember: (String, String) -> Unit = { _, _ -> },
    onRevokeTeamMemberSessions: (String, String) -> Unit = { _, _ -> },
    onSendAnnouncement: (String, String, String, NotificationPriorityLevel, AnnouncementAudienceTarget, String, String, Long) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onToggleSuspendUser: (String, Boolean, String, Long) -> Unit,
    onOverrideSubscription: (String, String, Boolean, String) -> Unit,
    onLoadFounderSecurityStatus: () -> Unit = {},
    onConfigureBackupOwner: (String, Boolean) -> Unit = { _, _ -> },
    onGenerateFounderRecoveryCodes: () -> Unit = {},
    onClearIssuedRecoveryCodes: () -> Unit = {},
    onRevokeFounderRecoveryCodes: () -> Unit = {},
    onRevokeAllOtherAdminSessions: () -> Unit = {}
) {
    val visibleTabs = remember(session) {
        buildList {
            if (session == null) return@buildList
            if (session.hasPermission(AdminPermission.DASHBOARD_VIEW) || session.hasPermission(AdminPermission.ANALYTICS_VIEW)) {
                add(AdminModuleTab.DASHBOARD)
            }
            if (session.hasPermission(AdminPermission.USERS_VIEW)) add(AdminModuleTab.USERS)
            if (session.hasPermission(AdminPermission.TEAM_VIEW)) add(AdminModuleTab.TEAM)
            if (session.hasPermission(AdminPermission.CONTENT_VIEW) || session.hasPermission(AdminPermission.SYSTEM_SETTINGS)) {
                add(AdminModuleTab.CONTENT)
            }
            if (session.hasPermission(AdminPermission.AI_VIEW) || session.hasPermission(AdminPermission.AI_SETTINGS) || session.hasPermission(AdminPermission.SYSTEM_SETTINGS)) {
                add(AdminModuleTab.AI_CONTROLS)
            }
            if (session.hasPermission(AdminPermission.SUBSCRIPTIONS_VIEW)) add(AdminModuleTab.SUBSCRIPTIONS)
            if (session.hasPermission(AdminPermission.SYSTEM_HEALTH) || session.hasPermission(AdminPermission.AUDIT_LOGS)) {
                add(AdminModuleTab.SYSTEM_HEALTH)
            }
            if (session.isFounderCeo) {
                add(AdminModuleTab.FOUNDER_SECURITY)
            }
            if (isEmpty()) add(AdminModuleTab.DASHBOARD)
        }
    }

    var selectedTabIndex by remember(visibleTabs) { mutableIntStateOf(0) }
    val activeTab = visibleTabs.getOrElse(selectedTabIndex) { AdminModuleTab.DASHBOARD }

    var userSearchQuery by remember { mutableStateOf("") }
    var editingFeature by remember { mutableStateOf<AppFeatureKey?>(null) }
    var overrideUser by remember { mutableStateOf<AdminUserSummary?>(null) }
    var suspendTargetUser by remember { mutableStateOf<AdminUserSummary?>(null) }

    LaunchedEffect(Unit) {
        onRefreshUsers()
        onSelectStatsWindow(selectedStatsWindow)
    }

    val sessionExpiryText = remember(session?.expiresAtEpochMs) {
        val exp = session?.expiresAtEpochMs ?: 0L
        if (exp > 0L) SimpleDateFormat("hh:mm a", Locale.US).format(Date(exp)) else "Expired"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "FameGram Admin",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${session?.role ?: "ADMIN"} • Session until $sessionExpiryText",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandEmerald
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = onRefreshUsers, modifier = Modifier.testTag("admin_refresh_btn")) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
                TextButton(onClick = onLockSession, modifier = Modifier.testTag("admin_lock_session_btn")) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Lock", color = BrandCoral, fontWeight = FontWeight.Bold)
                }
            }
        )

        ScrollableTabRow(
            selectedTabIndex = selectedTabIndex.coerceIn(0, (visibleTabs.size - 1).coerceAtLeast(0)),
            edgePadding = 12.dp
        ) {
            visibleTabs.forEachIndexed { idx, tab ->
                Tab(
                    selected = selectedTabIndex == idx,
                    onClick = { selectedTabIndex = idx },
                    text = {
                        Text(
                            text = tab.label,
                            fontWeight = if (selectedTabIndex == idx) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                )
            }
        }

        if (isBusy) {
            Box(modifier = Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        }

        when (activeTab) {
            AdminModuleTab.DASHBOARD -> AdminOverviewTab(
                config = config,
                session = session,
                stats = systemStats,
                selectedWindow = selectedStatsWindow,
                isLoadingStats = isLoadingStats,
                statsError = statsError,
                onSelectWindow = onSelectStatsWindow
            )

            AdminModuleTab.USERS -> AdminUsersTab(
                session = session,
                users = users,
                searchQuery = userSearchQuery,
                onSearchChange = { userSearchQuery = it },
                onRequestSuspendOrRestore = { suspendTargetUser = it },
                onOpenSubscriptionOverride = { overrideUser = it }
            )

            AdminModuleTab.TEAM -> AdminTeamManagementSection(
                session = session,
                teamMembers = teamMembers,
                auditLogs = auditLogs,
                registeredUsers = registeredUserResults,
                isSearchingUsers = isSearchingRegisteredUsers,
                lastTeamInviteOutcome = lastTeamInviteOutcome,
                onClearTeamInviteOutcome = onClearTeamInviteOutcome,
                onSearchRegisteredUsers = onSearchRegisteredUsers,
                onClearRegisteredSearch = onClearRegisteredUserSearch,
                onInviteOrUpdateTeamMember = onInviteTeamMember,
                onSuspendTeamMember = onSuspendTeamMember,
                onRevokeTeamMember = onRevokeTeamMember,
                onReactivateTeamMember = onReactivateTeamMember,
                onRevokeTeamMemberSessions = onRevokeTeamMemberSessions
            )

            AdminModuleTab.CONTENT -> AdminContentAndAnnouncementsTab(
                session = session,
                config = config,
                announcements = announcements,
                onEditFeature = { editingFeature = it },
                onSendAnnouncement = onSendAnnouncement
            )

            AdminModuleTab.AI_CONTROLS -> AdminAiAndEconomyTab(
                session = session,
                config = config,
                onUpdateSystemConfig = onUpdateSystemConfig,
                onUpdateEconomyConfig = onUpdateEconomyConfig
            )

            AdminModuleTab.SUBSCRIPTIONS -> AdminSubscriptionsTab(
                session = session,
                users = users,
                onOpenOverride = { overrideUser = it }
            )

            AdminModuleTab.SYSTEM_HEALTH -> AdminSystemHealthTab(
                auditLogs = auditLogs,
                diagnostics = notificationDiagnostics,
                activeTokens = activeUserTokens
            )

            AdminModuleTab.FOUNDER_SECURITY -> FounderSecurityCenterSection(
                session = session,
                status = founderSecurityStatus,
                issuedRecoveryCodes = issuedRecoveryCodes,
                recoveryCodesWarning = recoveryCodesWarning,
                auditLogs = auditLogs,
                onRefreshStatus = onLoadFounderSecurityStatus,
                onConfigureBackupOwner = onConfigureBackupOwner,
                onGenerateRecoveryCodes = onGenerateFounderRecoveryCodes,
                onClearDisplayedRecoveryCodes = onClearIssuedRecoveryCodes,
                onRevokeRecoveryCodes = onRevokeFounderRecoveryCodes,
                onRevokeAllOtherAdminSessions = onRevokeAllOtherAdminSessions
            )
        }
    }

    // Feature flag edit dialog
    editingFeature?.let { featureKey ->
        val existing = config.configFor(featureKey)
        var chosenState by remember(featureKey) { mutableStateOf(existing.availabilityState()) }
        var message by remember(featureKey) { mutableStateOf(existing.customMessage) }
        var rollout by remember(featureKey) { mutableFloatStateOf(existing.rolloutPercentage.toFloat()) }

        AlertDialog(
            onDismissRequest = { editingFeature = null },
            title = { Text("Configure ${featureKey.displayName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FeatureAvailabilityState.entries.forEach { state ->
                            FilterChip(
                                selected = chosenState == state,
                                onClick = { chosenState = state },
                                label = { Text(state.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Status banner message (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Rollout: ${rollout.roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = rollout, onValueChange = { rollout = it }, valueRange = 0f..100f)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateFeatureFlag(featureKey, chosenState, message.trim(), rollout.roundToInt())
                    editingFeature = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingFeature = null }) { Text("Cancel") }
            }
        )
    }

    // Subscription override dialog
    overrideUser?.let { target ->
        var tier by remember(target.uid) { mutableStateOf(target.subscriptionTier.ifBlank { "FREE" }) }
        var sandbox by remember(target.uid) { mutableStateOf(target.sandboxUnlimited) }
        var reason by remember(target.uid) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { overrideUser = null },
            title = { Text("Override Subscription • @${target.username}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("FREE", "BASIC", "PRO", "MAX").forEach { option ->
                            FilterChip(
                                selected = tier == option,
                                onClick = { tier = option },
                                label = { Text(option) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sandbox Unlimited")
                        Switch(checked = sandbox, onCheckedChange = { sandbox = it })
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Audit reason (required)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = reason.trim().length >= 3,
                    onClick = {
                        onOverrideSubscription(target.uid, tier, sandbox, reason.trim())
                        overrideUser = null
                    }
                ) { Text("Apply Override") }
            },
            dismissButton = {
                TextButton(onClick = { overrideUser = null }) { Text("Cancel") }
            }
        )
    }
    // Authoritative User Suspension / Restoration Dialog
    suspendTargetUser?.let { target ->
        val isRestoring = target.suspended
        var reason by remember(target.uid) { mutableStateOf("") }
        var durationHours by remember(target.uid) { mutableStateOf(0L) } // 0 = permanent
        val durationOptions = remember {
            listOf(
                24L to "24 Hours",
                72L to "72 Hours",
                168L to "7 Days",
                720L to "30 Days",
                0L to "Permanent"
            )
        }

        AlertDialog(
            onDismissRequest = { suspendTargetUser = null },
            title = {
                Text(
                    text = if (isRestoring) "Restore @${target.username}" else "Suspend @${target.username}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isRestoring) {
                            "This will re-enable Firebase Authentication, clear the enforcement ban, and restore normal access."
                        } else {
                            "Authoritative enforcement: disables Firebase Authentication, revokes active sessions, blocks Firestore writes, and prevents self-deletion/re-registration bypass."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!isRestoring) {
                        Text("Duration", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            durationOptions.forEach { (hrs, label) ->
                                FilterChip(
                                    selected = durationHours == hrs,
                                    onClick = { durationHours = hrs },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(if (isRestoring) "Restoration note (optional)" else "Suspension reason (required)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = isRestoring || reason.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRestoring) BrandEmerald else BrandCoral
                    ),
                    onClick = {
                        onToggleSuspendUser(
                            target.uid,
                            !isRestoring,
                            reason.trim().ifBlank { if (isRestoring) "Reinstated by administrator" else "Policy enforcement" },
                            if (isRestoring) 0L else durationHours
                        )
                        suspendTargetUser = null
                    }
                ) {
                    Text(if (isRestoring) "Restore Account" else "Confirm Suspension")
                }
            },
            dismissButton = {
                TextButton(onClick = { suspendTargetUser = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOverviewTab(
    config: GlobalAdminConfig,
    session: AdminSession?,
    stats: AdminSystemStatistics?,
    selectedWindow: AdminStatsTimeWindow,
    isLoadingStats: Boolean,
    statsError: String?,
    onSelectWindow: (AdminStatsTimeWindow) -> Unit
) {
    val perf = remember { PerformanceMonitor.snapshot() }
    val activeFlags = AppFeatureKey.entries.count { !config.configFor(it).availabilityState().blocksUsage }
    val syncedLabel = remember(stats?.lastSyncedAtEpochMs) {
        val ts = stats?.lastSyncedAtEpochMs ?: 0L
        if (ts > 0L) SimpleDateFormat("MMM d, hh:mm:ss a", Locale.US).format(Date(ts)) else "Not synced yet"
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
                border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = BrandEmerald)
                        Text("Real System Statistics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "${session?.adminEmail.orEmpty()} • Role: ${session?.role.orEmpty()} • ${session?.effectivePermissions()?.size ?: 0} permissions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Last synced: $syncedLabel • ${stats?.sourceLabel ?: "Firestore Server Aggregation"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AdminStatsTimeWindow.entries.forEach { window ->
                    FilterChip(
                        selected = selectedWindow == window,
                        onClick = { onSelectWindow(window) },
                        label = { Text(window.label) },
                        modifier = Modifier.testTag("admin_stats_window_${window.id.lowercase()}")
                    )
                }
            }
        }

        if (isLoadingStats) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Aggregating real backend metrics...", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (statsError != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandCoral.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(statsError, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onSelectWindow(selectedWindow) }) { Text("Retry") }
                    }
                }
            }
        }

        if (stats != null) {
            item {
                Text(
                    text = "Real Registered Users (Excludes Simulated Personas)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile("Registered Users", formatCompactCount(stats.totalRegisteredUsers), Modifier.weight(1f))
                    AdminMetricTile("Active (${selectedWindow.label})", formatCompactCount(stats.activeUsersInWindow), Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile("New Signups", formatCompactCount(stats.newRegistrationsInWindow), Modifier.weight(1f))
                    AdminMetricTile("Creator Profiles", formatCompactCount(stats.totalCreatorProfiles), Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile("Suspended", stats.suspendedUsersCount.toString(), Modifier.weight(1f))
                    AdminMetricTile("Pending Deletions", stats.pendingDeletionsCount.toString(), Modifier.weight(1f))
                }
            }

            item {
                Text("Subscriptions & Redeem Codes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile("Free", formatCompactCount(stats.freeUsersCount), Modifier.weight(1f))
                    AdminMetricTile("Basic / Pro / Max", "${stats.basicSubscribersCount}/${stats.proSubscribersCount}/${stats.maxSubscribersCount}", Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile("Active Sandbox", stats.activeSandboxCount.toString(), Modifier.weight(1f))
                    AdminMetricTile("Active Redeem Codes", stats.activeRedeemCodesCount.toString(), Modifier.weight(1f))
                }
            }

            item {
                Text("Administration & Platform Health", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile("Active Admins", stats.activeAdminTeamCount.toString(), Modifier.weight(1f))
                    AdminMetricTile("Pending Invites", stats.pendingInvitationsCount.toString(), Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile("Communities", formatCompactCount(stats.totalCommunitiesCount), Modifier.weight(1f))
                    AdminMetricTile("Open Reports", stats.openModerationReportsCount.toString(), Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile("Audit Events", stats.auditEventsInWindowCount.toString(), Modifier.weight(1f))
                    AdminMetricTile("Push Failures", stats.notificationFailuresInWindowCount.toString(), Modifier.weight(1f))
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Client Runtime Snapshot", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Active Features: $activeFlags / ${AppFeatureKey.entries.size}", style = MaterialTheme.typography.bodySmall)
                    Text("Active Listeners: ${perf.activeListenersCount} • Firestore Reads: ${perf.firestoreReadsCount} • Writes: ${perf.firestoreWritesCount}", style = MaterialTheme.typography.bodySmall)
                    Text("Cold Start: ${perf.coldStartMs} ms • Avg Video Start: ${perf.avgVideoStartupMs} ms", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun AdminMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminUsersTab(
    session: AdminSession?,
    users: List<AdminUserSummary>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onRequestSuspendOrRestore: (AdminUserSummary) -> Unit,
    onOpenSubscriptionOverride: (AdminUserSummary) -> Unit
) {
    val canSuspend = session?.hasPermission(AdminPermission.USERS_SUSPEND) == true ||
        session?.hasPermission(AdminPermission.USERS_RESTORE) == true
    val canOverride = session?.hasPermission(AdminPermission.SUBSCRIPTIONS_SUPPORT) == true
    val filtered = remember(users, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) users
        else users.filter {
            it.username.lowercase().contains(q) ||
                it.displayName.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.uid.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                label = { Text("Search users by username, email, or UID") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_users_search_input")
            )
        }
        items(filtered, key = { it.uid }) { user ->
            val expiryLabel = remember(user.suspensionExpiresAtEpochMs) {
                if (user.suspensionExpiresAtEpochMs > 0L) {
                    "Until " + SimpleDateFormat("MMM d, hh:mm a", Locale.US).format(Date(user.suspensionExpiresAtEpochMs))
                } else {
                    "Permanent"
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${user.displayName} (@${user.username})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatCompactCount(user.followerCount)} followers • ${user.subscriptionTier}${if (user.sandboxUnlimited) " + SANDBOX" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (user.email.isNotBlank()) {
                                Text(user.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (user.suspended) {
                                Text(
                                    text = "Suspended ($expiryLabel)${if (user.suspensionReason.isNotBlank()) " • ${user.suspensionReason}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandCoral
                                )
                            }
                        }
                        if (user.suspended) {
                            Surface(shape = RoundedCornerShape(8.dp), color = BrandCoral.copy(alpha = 0.15f)) {
                                Text("SUSPENDED", style = MaterialTheme.typography.labelSmall, color = BrandCoral, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }

                    if (canSuspend || canOverride) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (canSuspend) {
                                OutlinedButton(
                                    onClick = { onRequestSuspendOrRestore(user) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (user.suspended) Icons.Default.CheckCircle else Icons.Default.Block,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (user.suspended) "Restore" else "Suspend")
                                }
                            }
                            if (canOverride) {
                                Button(
                                    onClick = { onOpenSubscriptionOverride(user) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Plan")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminContentAndAnnouncementsTab(
    session: AdminSession?,
    config: GlobalAdminConfig,
    announcements: List<AdminAnnouncementRecord>,
    onEditFeature: (AppFeatureKey) -> Unit,
    onSendAnnouncement: (String, String, String, NotificationPriorityLevel, AnnouncementAudienceTarget, String, String, Long) -> Unit
) {
    val canEditConfig = session?.hasPermission(AdminPermission.SYSTEM_SETTINGS) == true
    val canAnnounce = session?.hasPermission(AdminPermission.SYSTEM_SETTINGS) == true
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf(AnnouncementAudienceTarget.ALL_USERS) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (canAnnounce) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Broadcast Announcement", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Headline") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Message body") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                AnnouncementAudienceTarget.ALL_USERS,
                                AnnouncementAudienceTarget.ACTIVE_USERS,
                                AnnouncementAudienceTarget.BASIC_SUBSCRIBERS,
                                AnnouncementAudienceTarget.PRO_SUBSCRIBERS,
                                AnnouncementAudienceTarget.MAX_SUBSCRIBERS
                            ).forEach { target ->
                                FilterChip(
                                    selected = audience == target,
                                    onClick = { audience = target },
                                    label = { Text(target.label) }
                                )
                            }
                        }
                        Button(
                            enabled = title.isNotBlank() && body.isNotBlank(),
                            onClick = {
                                onSendAnnouncement(
                                    title.trim(),
                                    body.trim(),
                                    "ADMIN_ANNOUNCEMENT",
                                    NotificationPriorityLevel.IMPORTANT,
                                    audience,
                                    "",
                                    "notifications",
                                    48L
                                )
                                title = ""
                                body = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Send Announcement")
                        }
                    }
                }
            }
        }

        item {
            Text("Feature Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(AppFeatureKey.entries, key = { it.id }) { feature ->
            val flag = config.configFor(feature)
            val state = flag.availabilityState()
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(feature.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("${state.label} • Rollout ${flag.rolloutPercentage}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (canEditConfig) {
                        OutlinedButton(onClick = { onEditFeature(feature) }) {
                            Text("Edit")
                        }
                    }
                }
            }
        }

        if (announcements.isNotEmpty()) {
            item {
                Text("Recent Announcements", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(announcements.take(6), key = { it.id }) { ann ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(ann.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text(ann.message, style = MaterialTheme.typography.bodySmall)
                        Text("${ann.targetAudience} • ${ann.deliveryStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAiAndEconomyTab(
    session: AdminSession?,
    config: GlobalAdminConfig,
    onUpdateSystemConfig: (Long, Double, Boolean, String) -> Unit,
    onUpdateEconomyConfig: (Long, Long, Long, Long, Long, Long, Boolean) -> Unit
) {
    val canEdit = session?.hasPermission(AdminPermission.AI_SETTINGS) == true ||
        session?.hasPermission(AdminPermission.SYSTEM_SETTINGS) == true

    var growthScale by remember(config.liveGrowthScaleFactor) { mutableFloatStateOf(config.liveGrowthScaleFactor.toFloat()) }
    var banner by remember(config.maintenanceAnnouncement) { mutableStateOf(config.maintenanceAnnouncement) }
    var globalPush by remember(config.notificationsEnabledGlobally) { mutableStateOf(config.notificationsEnabledGlobally) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI Simulation & Platform Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("AI Growth Scale: ${"%.2f".format(growthScale)}x", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = growthScale,
                        onValueChange = { growthScale = it },
                        valueRange = 0.25f..3.0f,
                        enabled = canEdit
                    )
                    OutlinedTextField(
                        value = banner,
                        onValueChange = { banner = it },
                        label = { Text("Global Status Banner (leave blank to hide)") },
                        enabled = canEdit,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Global Push Notifications")
                        Switch(checked = globalPush, onCheckedChange = { globalPush = it }, enabled = canEdit)
                    }
                    if (canEdit) {
                        Button(
                            onClick = {
                                onUpdateSystemConfig(config.defaultLiveViewerCap, growthScale.toDouble(), config.defaultDarkTheme, banner.trim())
                                onUpdateEconomyConfig(
                                    config.promoSmallCoins,
                                    config.promoMediumCoins,
                                    config.promoLargeCoins,
                                    config.dailyLoginRewardCoins,
                                    config.firstPostRewardCoins,
                                    config.profileCompletionRewardCoins,
                                    globalPush
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save AI & Platform Controls")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSubscriptionsTab(
    session: AdminSession?,
    users: List<AdminUserSummary>,
    onOpenOverride: (AdminUserSummary) -> Unit
) {
    val canOverride = session?.hasPermission(AdminPermission.SUBSCRIPTIONS_SUPPORT) == true
    val paidUsers = remember(users) { users.filter { it.isPremium || it.sandboxUnlimited } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Configured Play Billing SKUs (Read-Only)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("• famegram_basic_monthly — ₹599/mo", style = MaterialTheme.typography.bodySmall)
                    Text("• famegram_pro_monthly — ₹999/mo", style = MaterialTheme.typography.bodySmall)
                    Text("• famegram_max_monthly — ₹1,999/mo", style = MaterialTheme.typography.bodySmall)
                    Text("• famegram_sandbox_monthly — ₹99/mo", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Text("Active Subscribers (${paidUsers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(paidUsers, key = { it.uid }) { user ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("@${user.username}", fontWeight = FontWeight.Bold)
                        Text(
                            text = "${user.subscriptionTier}${if (user.sandboxUnlimited) " + SANDBOX" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandEmerald
                        )
                    }
                    if (canOverride) {
                        OutlinedButton(onClick = { onOpenOverride(user) }) {
                            Text("Manage")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSystemHealthTab(
    auditLogs: List<AdminAuditLogEntry>,
    diagnostics: List<NotificationDeliveryDiagnostic>,
    activeTokens: List<FcmDeviceTokenRecord>
) {
    val perf = remember { PerformanceMonitor.snapshot() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Performance & Telemetry (Zero PII)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Cold start: ${perf.coldStartMs} ms", style = MaterialTheme.typography.bodySmall)
                    Text("Active listeners: ${perf.activeListenersCount}", style = MaterialTheme.typography.bodySmall)
                    Text("Firestore reads: ${perf.firestoreReadsCount} • writes: ${perf.firestoreWritesCount}", style = MaterialTheme.typography.bodySmall)
                    Text("Video startup avg: ${perf.avgVideoStartupMs} ms", style = MaterialTheme.typography.bodySmall)
                    Text("Slow operation warnings: ${perf.slowOperationsCount} • Active FCM tokens: ${activeTokens.size}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (diagnostics.isNotEmpty()) {
            item {
                Text("Push Delivery Diagnostics (${diagnostics.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(diagnostics.take(8), key = { it.id }) { diag ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${diag.notificationType} • ${diag.stage}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        if (diag.errorSummary.isNotBlank()) {
                            Text(diag.errorSummary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(6.dp))
            Text("Immutable Admin Audit Log (${auditLogs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(auditLogs.take(25), key = { it.id }) { entry ->
            val ts = remember(entry.timestampEpochMs) {
                SimpleDateFormat("MMM d, hh:mm a", Locale.US).format(Date(entry.timestampEpochMs))
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${entry.action} • $ts", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = BrandAmber)
                    Text(entry.summary, style = MaterialTheme.typography.bodySmall)
                    Text("Actor: ${entry.adminEmail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureUnavailableGateScreen(
    featureTitle: String,
    stateLabel: String,
    message: String,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(featureTitle, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("feature_gate_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stateLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = BrandAmber
                    )
                    Text(
                        text = "$featureTitle is currently unavailable",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = message.ifBlank { "This feature is temporarily paused while updates are rolled out." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(onClick = onBack) {
                        Text("Go Back")
                    }
                }
            }
        }
    }
}
