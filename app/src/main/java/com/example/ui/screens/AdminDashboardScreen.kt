package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import com.example.core.formatCompactCount
import com.example.model.AdminAnnouncementRecord
import com.example.model.AdminAuditLogEntry
import com.example.model.AdminRolePreset
import com.example.model.AdminSession
import com.example.model.AdminTeamMember
import com.example.model.AdminUserSummary
import com.example.model.AnnouncementAudienceTarget
import com.example.model.AppFeatureKey
import com.example.model.FcmDeviceTokenRecord
import com.example.model.FeatureAvailabilityState
import com.example.model.GlobalAdminConfig
import com.example.model.NotificationDeliveryDiagnostic
import com.example.model.NotificationPriorityLevel
import com.example.ui.components.AnimatedHorizontalMetricBar
import com.example.ui.components.AnimatedStackedDonutChart
import com.example.ui.components.AnimatedStatKpiCard
import com.example.ui.components.DonutChartSegment
import com.example.ui.components.StatisticsMath
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val ADMIN_TABS = listOf(
    "Overview", "Users", "Features", "Ordering", "Billing",
    "Economy", "Team RBAC", "Announcements", "System & Audit"
)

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
    isBusy: Boolean,
    onBack: () -> Unit,
    onLockSession: () -> Unit,
    onRefreshUsers: () -> Unit,
    onUpdateFeatureFlag: (AppFeatureKey, FeatureAvailabilityState, String, Int) -> Unit,
    onMoveFeatureOrder: (Int, Int) -> Unit,
    onMoveSettingsOrder: (Int, Int) -> Unit,
    onUpdateSystemConfig: (Long, Double, Boolean, String) -> Unit,
    onUpdateEconomyConfig: (Long, Long, Long, Long, Long, Long, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onInviteTeamMember: (String, String, AdminRolePreset, String, List<String>) -> Unit = { _, _, _, _, _ -> },
    onRevokeTeamMember: (String, String) -> Unit = { _, _ -> },
    onReactivateTeamMember: (String, String) -> Unit = { _, _ -> },
    onSendAnnouncement: (String, String, String, NotificationPriorityLevel, AnnouncementAudienceTarget, String, String, Long) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onToggleSuspendUser: (String, Boolean, String) -> Unit,
    onOverrideSubscription: (String, String, Boolean, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var userSearchQuery by remember { mutableStateOf("") }
    var editingFeature by remember { mutableStateOf<AppFeatureKey?>(null) }
    var overrideUser by remember { mutableStateOf<AdminUserSummary?>(null) }
    var editingTeamMember by remember { mutableStateOf<AdminTeamMember?>(null) }

    LaunchedEffect(Unit) {
        onRefreshUsers()
    }

    val sessionExpiryText = remember(session?.expiresAtEpochMs) {
        val exp = session?.expiresAtEpochMs ?: 0L
        if (exp > 0L) SimpleDateFormat("hh:mm a", Locale.US).format(Date(exp)) else "Expired"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.img_launcher_mark),
                            contentDescription = "FameGram Admin",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(24.dp)
                                .background(com.example.ui.theme.BrandObsidianInk, androidx.compose.foundation.shape.CircleShape)
                        )
                        Text("EVOKIN • Admin", fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        text = "CEO Command Center • Expires $sessionExpiryText",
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
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp
        ) {
            ADMIN_TABS.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.testTag("admin_tab_$idx")
                )
            }
        }

        if (isBusy) {
            Box(modifier = Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = BrandAmber)
            }
        }

        when (selectedTab) {
            // 1. OVERVIEW
            0 -> {
                val paidCount = users.count { it.isPremium }
                val suspendedCount = users.count { it.suspended }
                val disabledFeatures = AppFeatureKey.entries.count {
                    config.configFor(it).availabilityState().blocksUsage
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = BrandEmerald)
                                    Text("System Health: Operational", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "Admin: ${session?.adminEmail.orEmpty().ifBlank { "Verified" }} • Role: ${session?.role ?: "SUPER_ADMIN"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (config.maintenanceAnnouncement.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = BrandAmber.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "Active Banner: ${config.maintenanceAnnouncement}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BrandAmber,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedStatKpiCard(
                                label = "Tracked Users",
                                numericValue = users.size.toLong(),
                                icon = Icons.Default.Groups,
                                accentColor = BrandAmber,
                                modifier = Modifier.weight(1f)
                            )
                            AnimatedStatKpiCard(
                                label = "Paid Plans",
                                numericValue = paidCount.toLong(),
                                icon = Icons.Default.MonetizationOn,
                                accentColor = BrandEmerald,
                                deltaBadge = if (users.isNotEmpty()) "${((paidCount * 100) / users.size)}%" else "0%",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedStatKpiCard(
                                label = "Gated Features",
                                valueText = "$disabledFeatures / ${AppFeatureKey.entries.size}",
                                icon = Icons.Default.Construction,
                                accentColor = BrandViolet,
                                modifier = Modifier.weight(1f)
                            )
                            AnimatedStatKpiCard(
                                label = "Suspended",
                                numericValue = suspendedCount.toLong(),
                                icon = Icons.Default.Block,
                                accentColor = BrandCoral,
                                deltaPositive = suspendedCount == 0,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedStatKpiCard(
                                label = "Live Viewer Cap",
                                numericValue = config.defaultLiveViewerCap,
                                icon = Icons.Default.Campaign,
                                accentColor = BrandCopper,
                                modifier = Modifier.weight(1f)
                            )
                            AnimatedStatKpiCard(
                                label = "Audit Logs",
                                numericValue = auditLogs.size.toLong(),
                                icon = Icons.Default.NotificationsActive,
                                accentColor = BrandEmerald,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        val freeActiveCount = users.count { !it.isPremium && !it.suspended }.toLong()
                        val premiumActiveCount = users.count { it.isPremium && !it.suspended }.toLong()
                        val suspendedUsersCount = suspendedCount.toLong()
                        val accountSegments = remember(freeActiveCount, premiumActiveCount, suspendedUsersCount) {
                            listOf(
                                DonutChartSegment("Free Active", freeActiveCount, BrandCopper),
                                DonutChartSegment("Premium Active", premiumActiveCount, BrandEmerald),
                                DonutChartSegment("Suspended", suspendedUsersCount, BrandCoral)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Account & Subscription Distribution",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                AnimatedStackedDonutChart(
                                    segments = accountSegments,
                                    centerValueText = users.size.toString(),
                                    centerLabel = "Users",
                                    ringSize = 132.dp,
                                    strokeWidth = 15.dp
                                )
                            }
                        }
                    }
                    item {
                        val totalFeatures = AppFeatureKey.entries.size.coerceAtLeast(1)
                        val enabledFeatures = (totalFeatures - disabledFeatures).coerceAtLeast(0)
                        val featureHealthRatio = enabledFeatures.toFloat() / totalFeatures.toFloat()
                        val sentDiagnostics = notificationDiagnostics.count {
                            it.stage.equals("FCM_ACCEPTED", ignoreCase = true) ||
                                it.stage.equals("DISPLAYED", ignoreCase = true) ||
                                it.stage.equals("OPENED", ignoreCase = true) ||
                                it.fcmSuccessCount > 0L
                        }
                        val deliveryRate = StatisticsMath.computeDeliverySuccessRatePct(
                            sentCount = sentDiagnostics,
                            totalCount = notificationDiagnostics.size
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Platform Operations & Delivery Health",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                AnimatedHorizontalMetricBar(
                                    label = "Active Features ($enabledFeatures/$totalFeatures)",
                                    progress = featureHealthRatio,
                                    valueText = "${(featureHealthRatio * 100).toInt()}%",
                                    barColor = BrandEmerald,
                                    secondaryColor = BrandGold
                                )
                                AnimatedHorizontalMetricBar(
                                    label = if (notificationDiagnostics.isEmpty()) "Notification Delivery (No samples yet)" else "Notification Delivery ($sentDiagnostics/${notificationDiagnostics.size})",
                                    progress = deliveryRate,
                                    valueText = "${(deliveryRate * 100).toInt()}%",
                                    barColor = BrandCopper,
                                    secondaryColor = BrandAmber
                                )
                            }
                        }
                    }
                }
            }

            // 2. USER MANAGEMENT
            1 -> {
                val filteredUsers = remember(users, userSearchQuery) {
                    val q = userSearchQuery.trim().lowercase()
                    if (q.isBlank()) users
                    else users.filter {
                        it.username.lowercase().contains(q) ||
                            it.displayName.lowercase().contains(q) ||
                            it.uid.lowercase().contains(q)
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = userSearchQuery,
                            onValueChange = { userSearchQuery = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            label = { Text("Search users by handle, name, or UID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_user_search")
                        )
                    }
                    if (filteredUsers.isEmpty()) {
                        item {
                            Text(
                                text = "No matching user records found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(filteredUsers, key = { it.uid }) { user ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = if (user.suspended) BorderStroke(1.dp, BrandCoral) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${user.displayName.ifBlank { "Creator" }} (@${user.username.ifBlank { "unknown" }})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "UID: ${user.uid.take(14)}... • ${formatCompactCount(user.followerCount)} followers • Reports: ${user.reportedCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (user.suspended) BrandCoral.copy(alpha = 0.2f) else BrandEmerald.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = if (user.suspended) "SUSPENDED" else user.subscriptionTier,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (user.suspended) BrandCoral else BrandEmerald,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            onToggleSuspendUser(
                                                user.uid,
                                                !user.suspended,
                                                if (!user.suspended) "Suspended by Admin moderation review" else ""
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (user.suspended) Icons.Default.CheckCircle else Icons.Default.Block,
                                            contentDescription = null,
                                            tint = if (user.suspended) BrandEmerald else BrandCoral,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (user.suspended) "Restore" else "Suspend")
                                    }
                                    OutlinedButton(
                                        onClick = { overrideUser = user },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Plan Override")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. FEATURE MANAGEMENT & UNDER CONSTRUCTION
            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "Remote Feature Flags propagate live to all users via Firestore without rebuilding the APK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(config.orderedFeatures(), key = { it.id }) { feature ->
                        val flag = config.configFor(feature)
                        val state = flag.availabilityState()
                        val badgeColor = parseHexSafe(state.badgeColorHex)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(feature.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(feature.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = badgeColor.copy(alpha = 0.2f)) {
                                        Text(
                                            text = "${state.label} • ${flag.rolloutPercentage}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FeatureAvailabilityState.entries.forEach { st ->
                                        FilterChip(
                                            selected = state == st,
                                            onClick = {
                                                onUpdateFeatureFlag(feature, st, flag.customMessage, flag.rolloutPercentage)
                                            },
                                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { editingFeature = feature },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Construction, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit Construction Message & Rollout %")
                                }
                            }
                        }
                    }
                }
            }

            // 4. FEATURE & SECTION ORDERING
            3 -> {
                val ordered = config.orderedFeatures()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("Feature Display Priority", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Reorder features remotely without rebuilding the app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    itemsIndexed(ordered, key = { _, item -> "ord_${item.id}" }) { idx, feature ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${idx + 1}. ${feature.displayName}", fontWeight = FontWeight.SemiBold)
                                Row {
                                    IconButton(
                                        onClick = { onMoveFeatureOrder(idx, idx - 1) },
                                        enabled = idx > 0
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move up")
                                    }
                                    IconButton(
                                        onClick = { onMoveFeatureOrder(idx, idx + 1) },
                                        enabled = idx < ordered.lastIndex
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move down")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text("Settings Section Order", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    itemsIndexed(config.settingsSectionOrder, key = { _, key -> "sec_$key" }) { idx, key ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${idx + 1}. ${key.replace('_', ' ').replaceFirstChar { it.uppercase() }}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Row {
                                    IconButton(
                                        onClick = { onMoveSettingsOrder(idx, idx - 1) },
                                        enabled = idx > 0
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move section up")
                                    }
                                    IconButton(
                                        onClick = { onMoveSettingsOrder(idx, idx + 1) },
                                        enabled = idx < config.settingsSectionOrder.lastIndex
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move section down")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. SUBSCRIPTION MANAGEMENT (View-Only Play Billing + Audited Overrides)
            4 -> {
                val paidUsers = users.filter { it.isPremium || it.sandboxUnlimited }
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
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Google Play Billing Integrity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Google Play subscription billing records are read-only here. Manual support overrides require a documented reason and are permanently recorded in the Admin Audit Log.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (paidUsers.isEmpty()) {
                        item {
                            Text("No active paid or sandbox entitlements loaded yet.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    items(paidUsers, key = { "bill_${it.uid}" }) { user ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("@${user.username}", fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Plan: ${user.subscriptionTier} • Sandbox: ${if (user.sandboxUnlimited) "Active" else "Off"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = { overrideUser = user }) {
                                    Text("Audit Override")
                                }
                            }
                        }
                    }
                }
            }

            // 6. ECONOMY & PROMOTION PRICING
            5 -> {
                var smallPrice by remember(config.promoSmallCoins) { mutableStateOf(config.promoSmallCoins.toString()) }
                var mediumPrice by remember(config.promoMediumCoins) { mutableStateOf(config.promoMediumCoins.toString()) }
                var largePrice by remember(config.promoLargeCoins) { mutableStateOf(config.promoLargeCoins.toString()) }
                var dailyReward by remember(config.dailyLoginRewardCoins) { mutableStateOf(config.dailyLoginRewardCoins.toString()) }
                var firstPostReward by remember(config.firstPostRewardCoins) { mutableStateOf(config.firstPostRewardCoins.toString()) }
                var profileReward by remember(config.profileCompletionRewardCoins) { mutableStateOf(config.profileCompletionRewardCoins.toString()) }
                var globalPush by remember(config.notificationsEnabledGlobally) { mutableStateOf(config.notificationsEnabledGlobally) }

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
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = BrandAmber)
                                    Text("Promotion Tiers & Coin Economy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "Changes sync live to all clients via Firestore Global Config. Defaults: Small 150 / Medium 200 / Large 250 coins.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = smallPrice,
                                        onValueChange = { smallPrice = it.filter(Char::isDigit).take(5) },
                                        label = { Text("Small") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = mediumPrice,
                                        onValueChange = { mediumPrice = it.filter(Char::isDigit).take(5) },
                                        label = { Text("Medium") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = largePrice,
                                        onValueChange = { largePrice = it.filter(Char::isDigit).take(5) },
                                        label = { Text("Large") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = dailyReward,
                                        onValueChange = { dailyReward = it.filter(Char::isDigit).take(4) },
                                        label = { Text("Daily Login") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = firstPostReward,
                                        onValueChange = { firstPostReward = it.filter(Char::isDigit).take(4) },
                                        label = { Text("First Post") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = profileReward,
                                        onValueChange = { profileReward = it.filter(Char::isDigit).take(4) },
                                        label = { Text("Profile Bonus") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Global Push Notifications Enabled")
                                    Switch(checked = globalPush, onCheckedChange = { globalPush = it })
                                }
                                Button(
                                    onClick = {
                                        onUpdateEconomyConfig(
                                            smallPrice.toLongOrNull() ?: 150L,
                                            mediumPrice.toLongOrNull() ?: 200L,
                                            largePrice.toLongOrNull() ?: 250L,
                                            dailyReward.toLongOrNull() ?: 25L,
                                            firstPostReward.toLongOrNull() ?: 50L,
                                            profileReward.toLongOrNull() ?: 100L,
                                            globalPush
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("admin_save_economy_btn")
                                ) {
                                    Text("Publish Economy & Pricing Live", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 7. TEAM RBAC (CEO / CTO / Managers / Custom Roles)
            6 -> {
                var emailInput by remember { mutableStateOf("") }
                var nameInput by remember { mutableStateOf("") }
                var selectedPreset by remember { mutableStateOf(AdminRolePreset.CONTENT_MANAGER) }
                var customRoleName by remember { mutableStateOf("") }
                var selectedPerms by remember(selectedPreset) { mutableStateOf(selectedPreset.defaultPermissions) }
                var teamFilter by remember { mutableStateOf("ALL") } // ALL, ACTIVE, REVOKED

                val activeStaffCount = remember(teamMembers) { teamMembers.count { it.status != "REVOKED" } }
                val revokedStaffCount = remember(teamMembers) { teamMembers.count { it.status == "REVOKED" } }
                val filteredTeam = remember(teamMembers, teamFilter) {
                    when (teamFilter) {
                        "ACTIVE" -> teamMembers.filter { it.status != "REVOKED" }
                        "REVOKED" -> teamMembers.filter { it.status == "REVOKED" }
                        else -> teamMembers
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Team RBAC Summary KPI Row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminStatTile("Total Staff", "${teamMembers.size}", BrandGold, Modifier.weight(1f))
                            AdminStatTile("Active", "$activeStaffCount", BrandEmerald, Modifier.weight(1f))
                            AdminStatTile("Revoked", "$revokedStaffCount", BrandCoral, Modifier.weight(1f))
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = BrandAmber)
                                    Text("Invite & Assign Admin Team (RBAC)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = selectedPreset.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it.take(120) },
                                    label = { Text("Team Member Google Email") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("admin_rbac_email_input")
                                )
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it.take(60) },
                                    label = { Text("Display Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("Role Preset", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AdminRolePreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = selectedPreset == preset,
                                            onClick = {
                                                selectedPreset = preset
                                                selectedPerms = preset.defaultPermissions
                                            },
                                            label = { Text(preset.title, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = customRoleName,
                                    onValueChange = { customRoleName = it.take(40) },
                                    label = { Text("Optional Custom Role Title (e.g. Growth Lead)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("Granular Permissions (${selectedPerms.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AdminRolePreset.ALL_PERMISSIONS.forEach { (permKey, permLabel) ->
                                        val enabled = permKey in selectedPerms
                                        FilterChip(
                                            selected = enabled,
                                            onClick = {
                                                selectedPerms = if (enabled) selectedPerms - permKey else selectedPerms + permKey
                                            },
                                            label = { Text(permLabel, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (emailInput.contains("@")) {
                                            onInviteTeamMember(
                                                emailInput,
                                                nameInput.ifBlank { emailInput.substringBefore("@") },
                                                selectedPreset,
                                                customRoleName,
                                                selectedPerms.toList()
                                            )
                                            emailInput = ""
                                            nameInput = ""
                                            customRoleName = ""
                                        }
                                    },
                                    enabled = emailInput.contains("@"),
                                    modifier = Modifier.fillMaxWidth().testTag("admin_rbac_invite_btn")
                                ) {
                                    Text("Grant / Update Team Access", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = BrandEmerald)
                                Text("Team Directory (${filteredTeam.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("ALL", "ACTIVE", "REVOKED").forEach { statusOpt ->
                                    FilterChip(
                                        selected = teamFilter == statusOpt,
                                        onClick = { teamFilter = statusOpt },
                                        label = { Text(statusOpt, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }

                    items(filteredTeam, key = { it.id.ifBlank { it.email } }) { member ->
                        val isRevoked = member.status == "REVOKED"
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isRevoked) BrandCoral.copy(alpha = 0.5f) else BrandEmerald.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${member.displayName} • ${member.roleTitle}", fontWeight = FontWeight.Bold)
                                        Text(member.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            "${member.status} • ${member.permissions.size} permissions",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (!isRevoked) BrandEmerald else BrandCoral,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { editingTeamMember = member },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Edit")
                                        }
                                        if (!isRevoked) {
                                            OutlinedButton(
                                                onClick = { onRevokeTeamMember(member.id, member.email) },
                                                border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.6f)),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text("Revoke", color = BrandCoral)
                                            }
                                        } else {
                                            Button(
                                                onClick = { onReactivateTeamMember(member.id, member.email) },
                                                colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text("Restore", color = Color.White)
                                            }
                                        }
                                    }
                                }
                                if (member.permissions.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        member.permissions.take(6).forEach { perm ->
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = BrandViolet.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = perm,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BrandViolet,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (member.permissions.size > 6) {
                                            Text(
                                                text = "+${member.permissions.size - 6} more",
                                                style = MaterialTheme.typography.labelSmall,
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

            // 8. TARGETED ANNOUNCEMENTS & PUSH DIAGNOSTICS
            7 -> {
                var titleInput by remember { mutableStateOf("") }
                var bodyInput by remember { mutableStateOf("") }
                var selectedCategory by remember { mutableStateOf("ADMIN_ANNOUNCEMENT") }
                var selectedPriority by remember { mutableStateOf(NotificationPriorityLevel.NORMAL) }
                var selectedAudience by remember { mutableStateOf(AnnouncementAudienceTarget.ALL_USERS) }
                var targetValue by remember { mutableStateOf("") }
                var deepLink by remember { mutableStateOf("notifications") }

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
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Campaign, contentDescription = null, tint = BrandAmber)
                                    Text("Targeted Announcement Composer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "Important & Urgent announcements use high-priority FCM delivery & high-importance Android channels. Android system Do Not Disturb and user notification settings are always respected.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("Quick Broadcast Templates", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            titleInput = "New Creator Studio Drop"
                                            bodyInput = "EVOKIN STUDIOS just shipped upgraded analytics, quick profile switching, and fresh visual polish!"
                                            selectedCategory = "NEW_FEATURE"
                                            selectedPriority = NotificationPriorityLevel.IMPORTANT
                                            deepLink = "dashboard"
                                        },
                                        label = { Text("Feature Drop", style = MaterialTheme.typography.labelSmall) }
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            titleInput = "Creator Spotlight Weekend"
                                            bodyInput = "Double coin rewards on Reels & Live streams this weekend across all FameGram communities!"
                                            selectedCategory = "ADMIN_ANNOUNCEMENT"
                                            selectedPriority = NotificationPriorityLevel.NORMAL
                                            deepLink = "communities"
                                        },
                                        label = { Text("Creator Event", style = MaterialTheme.typography.labelSmall) }
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            titleInput = "Scheduled Maintenance Notice"
                                            bodyInput = "Brief cloud optimization underway. Your creator profile and coins remain 100% safe."
                                            selectedCategory = "MAINTENANCE"
                                            selectedPriority = NotificationPriorityLevel.URGENT
                                            deepLink = "notifications"
                                        },
                                        label = { Text("Maintenance", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                                OutlinedTextField(
                                    value = titleInput,
                                    onValueChange = { titleInput = it.take(100) },
                                    label = { Text("Announcement Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("admin_ann_title_input")
                                )
                                OutlinedTextField(
                                    value = bodyInput,
                                    onValueChange = { bodyInput = it.take(240) },
                                    label = { Text("Message Body") },
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth().testTag("admin_ann_body_input")
                                )
                                if (titleInput.isNotBlank() || bodyInput.isNotBlank()) {
                                    val previewAccent = when (selectedPriority) {
                                        NotificationPriorityLevel.URGENT -> BrandCoral
                                        NotificationPriorityLevel.IMPORTANT -> BrandGold
                                        NotificationPriorityLevel.NORMAL -> BrandViolet
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = previewAccent.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, previewAccent.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                text = "LIVE IN-APP BANNER PREVIEW • ${selectedPriority.label.uppercase()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = previewAccent,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = titleInput.ifBlank { "Announcement Title" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = bodyInput.ifBlank { "Your announcement message preview appears here." },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Text("Priority Level", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NotificationPriorityLevel.entries.forEach { lvl ->
                                        FilterChip(
                                            selected = selectedPriority == lvl,
                                            onClick = { selectedPriority = lvl },
                                            label = { Text(lvl.label) }
                                        )
                                    }
                                }
                                Text("Target Audience", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AnnouncementAudienceTarget.entries.forEach { aud ->
                                        FilterChip(
                                            selected = selectedAudience == aud,
                                            onClick = { selectedAudience = aud },
                                            label = { Text(aud.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                if (selectedAudience == AnnouncementAudienceTarget.SELECTED_COMMUNITY ||
                                    selectedAudience == AnnouncementAudienceTarget.SPECIFIC_USER
                                ) {
                                    OutlinedTextField(
                                        value = targetValue,
                                        onValueChange = { targetValue = it.take(120) },
                                        label = {
                                            Text(if (selectedAudience == AnnouncementAudienceTarget.SPECIFIC_USER) "Target User UID" else "Target Community ID")
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("ADMIN_ANNOUNCEMENT", "NEW_FEATURE", "MAINTENANCE", "ACCOUNT_UPDATE", "SECURITY").forEach { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(cat.replace('_', ' '), style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = deepLink,
                                    onValueChange = { deepLink = it.take(80) },
                                    label = { Text("Deep Link (e.g. notifications, wallet, communities, reels)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (titleInput.isNotBlank() && bodyInput.isNotBlank()) {
                                            onSendAnnouncement(
                                                titleInput,
                                                bodyInput,
                                                selectedCategory,
                                                selectedPriority,
                                                selectedAudience,
                                                targetValue,
                                                deepLink.ifBlank { "notifications" },
                                                72L
                                            )
                                            titleInput = ""
                                            bodyInput = ""
                                        }
                                    },
                                    enabled = titleInput.isNotBlank() && bodyInput.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth().testTag("admin_send_announcement_btn")
                                ) {
                                    Text("Queue & Dispatch Announcement", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = BrandEmerald)
                                    Text("Device FCM Token Diagnostics (${activeUserTokens.size} active)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                if (activeUserTokens.isEmpty()) {
                                    Text(
                                        "No active FCM device tokens found for this admin UID yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    activeUserTokens.forEach { tok ->
                                        Text(
                                            "• ${tok.deviceModel.ifBlank { "Android" }} (${tok.osVersion}) • v${tok.appVersion} • ${if (tok.active) "ACTIVE" else "INACTIVE"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (tok.active) BrandEmerald else BrandCoral
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Announcement Dispatch History (${announcements.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(announcements, key = { it.id.ifBlank { "${it.createdAtEpochMs}_${it.title}" } }) { ann ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(ann.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text(
                                        ann.deliveryStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when (ann.deliveryStatus) {
                                            "FCM_ACCEPTED" -> BrandEmerald
                                            "FCM_FAILED" -> BrandCoral
                                            else -> BrandAmber
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(ann.message, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "${ann.priority} • ${ann.targetAudience} • Recipients: ${ann.recipientCount} • FCM Accepted: ${ann.fcmAcceptedCount} • Failed: ${ann.fcmFailedCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (ann.lastErrorSummary.isNotBlank()) {
                                    Text("Error: ${ann.lastErrorSummary}", style = MaterialTheme.typography.labelSmall, color = BrandCoral)
                                }
                            }
                        }
                    }

                    if (notificationDiagnostics.isNotEmpty()) {
                        item {
                            Text("Notification Pipeline Diagnostics (${notificationDiagnostics.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        items(notificationDiagnostics.take(20), key = { it.id.ifBlank { "${it.timestampEpochMs}_${it.eventId}" } }) { diag ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${diag.notificationType} • ${diag.priority}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Text(diag.stage, style = MaterialTheme.typography.labelSmall, color = BrandAmber, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "Channel: ${diag.channelId} • Accepted: ${diag.fcmSuccessCount} • Failed: ${diag.fcmFailureCount} • Invalid Tokens: ${diag.invalidTokenCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (diag.errorSummary.isNotBlank()) {
                                        Text(diag.errorSummary, style = MaterialTheme.typography.labelSmall, color = BrandCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 9. SYSTEM CONFIG & AUDIT LOG
            8 -> {
                var capInput by remember(config.defaultLiveViewerCap) { mutableStateOf(config.defaultLiveViewerCap.toString()) }
                var growthScale by remember(config.liveGrowthScaleFactor) { mutableFloatStateOf(config.liveGrowthScaleFactor.toFloat()) }
                var darkDefault by remember(config.defaultDarkTheme) { mutableStateOf(config.defaultDarkTheme) }
                var bannerInput by remember(config.maintenanceAnnouncement) { mutableStateOf(config.maintenanceAnnouncement) }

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
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Settings, contentDescription = null, tint = BrandAmber)
                                    Text("System Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                OutlinedTextField(
                                    value = capInput,
                                    onValueChange = { capInput = it.filter { ch -> ch.isDigit() }.take(9) },
                                    label = { Text("Global Live Viewer Cap (1,000 – 100,000,000)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Live Growth Simulation Multiplier: ${"%.2f".format(growthScale)}x",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Slider(
                                    value = growthScale,
                                    onValueChange = { growthScale = it },
                                    valueRange = 0.25f..2.5f
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Default Theme: Dark Mode")
                                    Switch(checked = darkDefault, onCheckedChange = { darkDefault = it })
                                }
                                OutlinedTextField(
                                    value = bannerInput,
                                    onValueChange = { bannerInput = it.take(240) },
                                    label = { Text("Global Maintenance / Notice Banner (optional)") },
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val parsedCap = (capInput.toLongOrNull() ?: 100_000_000L).coerceIn(1_000L, 100_000_000L)
                                        onUpdateSystemConfig(parsedCap, growthScale.toDouble(), darkDefault, bannerInput)
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("admin_save_system_config")
                                ) {
                                    Text("Publish System Config Live", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Text("Immutable Admin Audit Log (${auditLogs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(auditLogs, key = { it.id.ifBlank { "${it.timestampEpochMs}_${it.action}" } }) { log ->
                        val tsLabel = SimpleDateFormat("MMM d, hh:mm a", Locale.US).format(Date(log.timestampEpochMs))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.action, style = MaterialTheme.typography.labelMedium, color = BrandAmber, fontWeight = FontWeight.Bold)
                                    Text(tsLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                Text("By ${log.adminEmail} • Target: ${log.targetId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Construction Message & Rollout Dialog
    editingFeature?.let { feature ->
        val flag = config.configFor(feature)
        var msg by remember(feature) { mutableStateOf(flag.customMessage) }
        var rollout by remember(feature) { mutableFloatStateOf(flag.rolloutPercentage.toFloat()) }
        var pickedState by remember(feature) { mutableStateOf(flag.availabilityState()) }

        AlertDialog(
            onDismissRequest = { editingFeature = null },
            title = { Text("Configure ${feature.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = msg,
                        onValueChange = { msg = it.take(200) },
                        label = { Text("Custom User Notice / Under Construction Message") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Rollout Percentage: ${rollout.roundToInt()}%")
                    Slider(value = rollout, onValueChange = { rollout = it }, valueRange = 0f..100f)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateFeatureFlag(feature, pickedState, msg, rollout.roundToInt())
                    editingFeature = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingFeature = null }) { Text("Cancel") }
            }
        )
    }

    // Audited Subscription Override Dialog
    overrideUser?.let { target ->
        var selectedTier by remember(target.uid) { mutableStateOf(target.subscriptionTier) }
        var grantSandbox by remember(target.uid) { mutableStateOf(target.sandboxUnlimited) }
        var reason by remember(target.uid) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { overrideUser = null },
            title = { Text("Audited Plan Override (@${target.username})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("FREE", "BASIC", "PRO", "MAX").forEach { tier ->
                            FilterChip(
                                selected = selectedTier == tier,
                                onClick = { selectedTier = tier },
                                label = { Text(tier) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Grant Sandbox Membership")
                        Switch(checked = grantSandbox, onCheckedChange = { grantSandbox = it })
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(160) },
                        label = { Text("Audit Reason (required)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onOverrideSubscription(target.uid, selectedTier, grantSandbox, reason.ifBlank { "Manual support review" })
                        overrideUser = null
                    }
                ) {
                    Text("Apply & Log")
                }
            },
            dismissButton = {
                TextButton(onClick = { overrideUser = null }) { Text("Cancel") }
            }
        )
    }

    // Edit Existing Team Member Role & Granular Permissions Dialog (Phase 5)
    editingTeamMember?.let { member ->
        var editPreset by remember(member.id) { mutableStateOf(AdminRolePreset.fromId(member.roleId)) }
        var editCustomRole by remember(member.id) {
            mutableStateOf(if (member.customRole) member.roleTitle else "")
        }
        var editPerms by remember(member.id) {
            mutableStateOf(member.permissions.toSet().ifEmpty { editPreset.defaultPermissions })
        }

        AlertDialog(
            onDismissRequest = { editingTeamMember = null },
            title = { Text("Edit Role • ${member.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(member.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminRolePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = editPreset == preset,
                                onClick = {
                                    editPreset = preset
                                    editPerms = preset.defaultPermissions
                                },
                                label = { Text(preset.title, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = editCustomRole,
                        onValueChange = { editCustomRole = it.take(40) },
                        label = { Text("Custom Role Title (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Permissions (${editPerms.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        AdminRolePreset.ALL_PERMISSIONS.forEach { (permKey, permLabel) ->
                            val enabled = permKey in editPerms
                            FilterChip(
                                selected = enabled,
                                onClick = {
                                    editPerms = if (enabled) editPerms - permKey else editPerms + permKey
                                },
                                label = { Text(permLabel, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onInviteTeamMember(
                            member.email,
                            member.displayName,
                            editPreset,
                            editCustomRole,
                            editPerms.toList()
                        )
                        editingTeamMember = null
                    }
                ) {
                    Text("Save Role")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTeamMember = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent, fontWeight = FontWeight.ExtraBold)
        }
    }
}

private fun parseHexSafe(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    BrandAmber
}

/**
 * Reusable gate screen shown whenever an admin places a feature in DISABLED, UNDER_CONSTRUCTION,
 * COMING_SOON, or MAINTENANCE mode (Phase 3.3).
 */
@Composable
fun FeatureUnavailableGateScreen(
    featureTitle: String,
    stateLabel: String,
    message: String,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Construction,
                    contentDescription = null,
                    tint = BrandAmber,
                    modifier = Modifier.size(44.dp)
                )
                Surface(shape = RoundedCornerShape(50), color = BrandAmber.copy(alpha = 0.18f)) {
                    Text(
                        text = stateLabel.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandAmber,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = featureTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                    Text("Go Back")
                }
            }
        }
    }
}
