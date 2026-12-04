package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRepository
import com.example.engine.AdminSecurityEngine
import com.example.engine.AdminVerificationOutcome
import com.example.model.AdminAnnouncementRecord
import com.example.model.AdminAuditLogEntry
import com.example.model.AdminPermission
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
import com.example.model.RegisteredUserLookup
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val ADMIN_STOP_TIMEOUT_MS = 5_000L

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val repository: AdminRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val globalConfig: StateFlow<GlobalAdminConfig> = repository.observeGlobalConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), GlobalAdminConfig())

    val adminSession: StateFlow<AdminSession?> = repository.observeAdminSession(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), null)

    val ownTeamAssignment: StateFlow<AdminTeamMember?> = repository.observeOwnTeamAssignment(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), null)

    // Lightweight 30-second clock while a session exists so expired admin sessions auto-lock cleanly
    private val sessionExpiryClock = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000L)
        }
    }

    val isAdminSessionActive: StateFlow<Boolean> = combine(
        adminSession,
        ownTeamAssignment,
        sessionExpiryClock
    ) { session, ownMember, nowMs ->
        AdminSecurityEngine.isSessionActive(session = session, nowMs = nowMs, teamMember = ownMember)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), false)

    // PERFORMANCE & SECURITY FIX: Privileged listeners attach ONLY when an active admin session is verified!
    // Regular non-admin users never open unauthorized Firestore snapshot listeners.
    val auditLogs: StateFlow<List<AdminAuditLogEntry>> = isAdminSessionActive
        .flatMapLatest { active ->
            if (active && currentSessionHasPermission(AdminPermission.AUDIT_LOGS)) {
                repository.observeAuditLogs()
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), emptyList())

    val teamMembers: StateFlow<List<AdminTeamMember>> = isAdminSessionActive
        .flatMapLatest { active ->
            if (active && currentSessionHasPermission(AdminPermission.TEAM_VIEW)) {
                repository.observeTeamMembers()
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), emptyList())

    val announcements: StateFlow<List<AdminAnnouncementRecord>> = isAdminSessionActive
        .flatMapLatest { active ->
            if (active) repository.observeAnnouncements() else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), emptyList())

    val notificationDiagnostics: StateFlow<List<NotificationDeliveryDiagnostic>> = isAdminSessionActive
        .flatMapLatest { active ->
            if (active && currentSessionHasPermission(AdminPermission.SYSTEM_HEALTH)) {
                repository.observeNotificationDiagnostics()
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), emptyList())

    private val _users = MutableStateFlow<List<AdminUserSummary>>(emptyList())
    val users: StateFlow<List<AdminUserSummary>> = _users.asStateFlow()

    private val _registeredUserResults = MutableStateFlow<List<RegisteredUserLookup>>(emptyList())
    val registeredUserResults: StateFlow<List<RegisteredUserLookup>> = _registeredUserResults.asStateFlow()

    private val _isSearchingRegisteredUsers = MutableStateFlow(false)
    val isSearchingRegisteredUsers: StateFlow<Boolean> = _isSearchingRegisteredUsers.asStateFlow()

    private val _activeUserTokens = MutableStateFlow<List<FcmDeviceTokenRecord>>(emptyList())
    val activeUserTokens: StateFlow<List<FcmDeviceTokenRecord>> = _activeUserTokens.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun currentSessionHasPermission(permission: AdminPermission): Boolean {
        val sess = adminSession.value ?: return false
        if (!AdminSecurityEngine.isSessionActive(sess, teamMember = ownTeamAssignment.value)) return false
        return sess.hasPermission(permission)
    }

    fun verifyAdminCredential(
        rawCredential: String,
        onApproved: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.verifyAndStartAdminSession(rawCredential)
                res.onSuccess { outcome ->
                    when (outcome) {
                        is AdminVerificationOutcome.Approved -> {
                            refreshUsers()
                            refreshMyDeviceTokens()
                            val msg = if (outcome.acceptedInvitation) {
                                "Invitation accepted! ${outcome.resolvedRole} session active (30 min timeout)."
                            } else {
                                "Verified ${outcome.resolvedRole} session active (30 min timeout)."
                            }
                            _events.tryEmit(msg)
                            onApproved()
                        }
                        is AdminVerificationOutcome.RateLimited -> onError(outcome.message)
                        is AdminVerificationOutcome.Denied -> onError(outcome.message)
                    }
                }.onFailure { err ->
                    onError(err.localizedMessage ?: "You don't have permission to access this section.")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun acceptPendingInvitation() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.acceptOwnInvitation().onSuccess {
                    _events.tryEmit("Admin invitation accepted! Enter your admin access code to open your authorized modules.")
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not accept invitation right now.")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun lockAdminSession(onLocked: () -> Unit = {}) {
        viewModelScope.launch {
            repository.endAdminSession()
            _users.value = emptyList()
            _registeredUserResults.value = emptyList()
            _events.tryEmit("Admin session locked.")
            onLocked()
        }
    }

    fun refreshUsers() {
        if (!currentSessionHasPermission(AdminPermission.USERS_VIEW) &&
            !currentSessionHasPermission(AdminPermission.DASHBOARD_VIEW)
        ) {
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.listUsersForAdmin().onSuccess { list ->
                    _users.value = list
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "You don't have permission to access this section.")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun searchRegisteredUsers(query: String) {
        if (query.trim().length < 2) {
            _registeredUserResults.value = emptyList()
            return
        }
        if (!currentSessionHasPermission(AdminPermission.TEAM_INVITE) &&
            !currentSessionHasPermission(AdminPermission.USERS_SEARCH)
        ) {
            _events.tryEmit("You don't have permission to search registered accounts.")
            return
        }
        viewModelScope.launch {
            _isSearchingRegisteredUsers.value = true
            try {
                repository.searchRegisteredUsers(query).onSuccess { matches ->
                    _registeredUserResults.value = matches
                }.onFailure { err ->
                    _registeredUserResults.value = emptyList()
                    _events.tryEmit(err.localizedMessage ?: "Connection problem. Please try again.")
                }
            } finally {
                _isSearchingRegisteredUsers.value = false
            }
        }
    }

    fun clearRegisteredUserSearch() {
        _registeredUserResults.value = emptyList()
    }

    fun refreshMyDeviceTokens(targetUid: String = currentUserId) {
        viewModelScope.launch {
            repository.listActiveFcmTokensForUser(targetUid).onSuccess { list ->
                _activeUserTokens.value = list
            }
        }
    }

    fun updateFeatureFlag(
        feature: AppFeatureKey,
        state: FeatureAvailabilityState,
        customMessage: String,
        rolloutPercentage: Int
    ) {
        if (!currentSessionHasPermission(AdminPermission.SYSTEM_SETTINGS)) {
            _events.tryEmit("You don't have permission to modify system settings.")
            return
        }
        val current = globalConfig.value
        val updated = current.copy(
            featureStates = current.featureStates + (feature.id to state.id),
            featureMessages = current.featureMessages + (feature.id to customMessage.trim().take(200)),
            featureRollouts = current.featureRollouts + (feature.id to rolloutPercentage.coerceIn(0, 100))
        )
        viewModelScope.launch {
            repository.saveGlobalConfig(
                config = updated,
                auditAction = "FEATURE_FLAG_UPDATE",
                auditSummary = "${feature.displayName} -> ${state.label} (${rolloutPercentage.coerceIn(0, 100)}% rollout)"
            ).onSuccess {
                _events.tryEmit("${feature.displayName} set to ${state.label} (${rolloutPercentage}%).")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "You don't have permission to access this section.")
            }
        }
    }

    fun moveFeatureOrder(fromIndex: Int, toIndex: Int) {
        if (!currentSessionHasPermission(AdminPermission.SYSTEM_SETTINGS)) {
            _events.tryEmit("You don't have permission to modify system settings.")
            return
        }
        val current = globalConfig.value
        val baseOrder = current.orderedFeatures().map { it.id }
        val nextOrder = AdminSecurityEngine.reorderList(baseOrder, fromIndex, toIndex)
        if (nextOrder == baseOrder) return
        viewModelScope.launch {
            repository.saveGlobalConfig(
                config = current.copy(featureOrder = nextOrder),
                auditAction = "FEATURE_ORDER_UPDATE",
                auditSummary = "Reordered feature order ($fromIndex -> $toIndex)."
            ).onSuccess {
                _events.tryEmit("Feature order updated live across all users.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not update feature order.")
            }
        }
    }

    fun moveSettingsSectionOrder(fromIndex: Int, toIndex: Int) {
        if (!currentSessionHasPermission(AdminPermission.SYSTEM_SETTINGS)) {
            _events.tryEmit("You don't have permission to modify system settings.")
            return
        }
        val current = globalConfig.value
        val nextOrder = AdminSecurityEngine.reorderList(current.settingsSectionOrder, fromIndex, toIndex)
        if (nextOrder == current.settingsSectionOrder) return
        viewModelScope.launch {
            repository.saveGlobalConfig(
                config = current.copy(settingsSectionOrder = nextOrder),
                auditAction = "SETTINGS_ORDER_UPDATE",
                auditSummary = "Reordered settings sections ($fromIndex -> $toIndex)."
            ).onSuccess {
                _events.tryEmit("Settings section order saved.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not update settings section order.")
            }
        }
    }

    fun updateSystemConfiguration(
        liveViewerCap: Long,
        growthScaleFactor: Double,
        defaultDarkTheme: Boolean,
        maintenanceAnnouncement: String
    ) {
        if (!currentSessionHasPermission(AdminPermission.SYSTEM_SETTINGS) &&
            !currentSessionHasPermission(AdminPermission.AI_SETTINGS)
        ) {
            _events.tryEmit("You don't have permission to modify system settings.")
            return
        }
        val current = globalConfig.value
        val updated = current.copy(
            defaultLiveViewerCap = liveViewerCap.coerceIn(1_000L, 100_000_000L),
            liveGrowthScaleFactor = growthScaleFactor.coerceIn(0.25, 3.0),
            defaultDarkTheme = defaultDarkTheme,
            maintenanceAnnouncement = maintenanceAnnouncement.trim().take(240)
        )
        viewModelScope.launch {
            repository.saveGlobalConfig(
                config = updated,
                auditAction = "SYSTEM_CONFIG_UPDATE",
                auditSummary = "LiveCap=${updated.defaultLiveViewerCap}, GrowthScale=${"%.2f".format(updated.liveGrowthScaleFactor)}, DarkDefault=$defaultDarkTheme"
            ).onSuccess {
                _events.tryEmit("System configuration published live.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not update system configuration.")
            }
        }
    }

    fun updateEconomyAndPricing(
        promoSmallCoins: Long,
        promoMediumCoins: Long,
        promoLargeCoins: Long,
        dailyLoginRewardCoins: Long,
        firstPostRewardCoins: Long,
        profileCompletionRewardCoins: Long,
        notificationsEnabledGlobally: Boolean
    ) {
        if (!currentSessionHasPermission(AdminPermission.SYSTEM_SETTINGS)) {
            _events.tryEmit("You don't have permission to modify system settings.")
            return
        }
        val current = globalConfig.value
        val updated = current.copy(
            promoSmallCoins = promoSmallCoins.coerceIn(50L, 10_000L),
            promoMediumCoins = promoMediumCoins.coerceIn(50L, 10_000L),
            promoLargeCoins = promoLargeCoins.coerceIn(50L, 10_000L),
            dailyLoginRewardCoins = dailyLoginRewardCoins.coerceIn(5L, 2_000L),
            firstPostRewardCoins = firstPostRewardCoins.coerceIn(10L, 2_000L),
            profileCompletionRewardCoins = profileCompletionRewardCoins.coerceIn(10L, 2_000L),
            notificationsEnabledGlobally = notificationsEnabledGlobally
        )
        viewModelScope.launch {
            repository.saveGlobalConfig(
                config = updated,
                auditAction = "ECONOMY_CONFIG_UPDATE",
                auditSummary = "Promo=${updated.promoSmallCoins}/${updated.promoMediumCoins}/${updated.promoLargeCoins}, Daily=${updated.dailyLoginRewardCoins}, GlobalPush=$notificationsEnabledGlobally"
            ).onSuccess {
                _events.tryEmit("Economy & promotion pricing updated live!")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not save economy configuration.")
            }
        }
    }

    fun inviteOrUpdateTeamMember(
        targetUid: String,
        email: String,
        displayName: String,
        username: String = "",
        rolePreset: AdminRolePreset,
        customRoleName: String,
        permissions: List<String>,
        sendPasswordSetupEmail: Boolean = false
    ) {
        if (!AdminSecurityEngine.canAssignOrModifyRole(adminSession.value, rolePreset)) {
            _events.tryEmit("You don't have permission to assign the ${rolePreset.title} role.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.inviteOrUpdateTeamMember(
                    targetUid = targetUid,
                    email = email,
                    displayName = displayName,
                    username = username,
                    rolePreset = rolePreset,
                    customRoleName = customRoleName,
                    permissions = permissions,
                    actorSession = adminSession.value,
                    sendPasswordSetupEmail = sendPasswordSetupEmail
                ).onSuccess { msg ->
                    _events.tryEmit(msg)
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not save team assignment.")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun suspendTeamMember(memberId: String, email: String) {
        if (!currentSessionHasPermission(AdminPermission.TEAM_REVOKE)) {
            _events.tryEmit("You don't have permission to suspend team members.")
            return
        }
        viewModelScope.launch {
            repository.suspendTeamMember(memberId, email).onSuccess {
                _events.tryEmit("Suspended admin access for $email.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not suspend team member.")
            }
        }
    }

    fun revokeTeamMember(memberId: String, email: String) {
        if (!currentSessionHasPermission(AdminPermission.TEAM_REVOKE)) {
            _events.tryEmit("You don't have permission to revoke team members.")
            return
        }
        viewModelScope.launch {
            repository.revokeTeamMember(memberId, email).onSuccess {
                _events.tryEmit("Revoked access for $email.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not revoke team member.")
            }
        }
    }

    fun reactivateTeamMember(memberId: String, email: String) {
        if (!currentSessionHasPermission(AdminPermission.TEAM_ASSIGN_PERMS)) {
            _events.tryEmit("You don't have permission to restore team access.")
            return
        }
        viewModelScope.launch {
            repository.reactivateTeamMember(memberId, email).onSuccess {
                _events.tryEmit("Restored active access for $email.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not reactivate team member.")
            }
        }
    }

    fun sendAdminAnnouncement(
        title: String,
        body: String,
        category: String,
        priority: NotificationPriorityLevel,
        audienceTarget: AnnouncementAudienceTarget,
        targetValue: String,
        deepLinkDestination: String,
        expiresInHours: Long
    ) {
        if (!currentSessionHasPermission(AdminPermission.SYSTEM_SETTINGS) &&
            !currentSessionHasPermission(AdminPermission.CONTENT_MODERATE)
        ) {
            _events.tryEmit("You don't have permission to send platform announcements.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.publishAdminAnnouncement(
                    title = title,
                    body = body,
                    category = category,
                    priority = priority,
                    audienceTarget = audienceTarget,
                    targetValue = targetValue,
                    deepLinkDestination = deepLinkDestination,
                    expiresInHours = expiresInHours
                ).onSuccess {
                    _events.tryEmit("Announcement queued (${priority.label}) -> ${audienceTarget.label}.")
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to queue announcement.")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun toggleUserSuspension(targetUid: String, suspend: Boolean, reason: String) {
        val needed = if (suspend) AdminPermission.USERS_SUSPEND else AdminPermission.USERS_RESTORE
        if (!currentSessionHasPermission(needed)) {
            _events.tryEmit("You don't have permission to ${if (suspend) "suspend" else "restore"} user accounts.")
            return
        }
        viewModelScope.launch {
            repository.setUserSuspended(targetUid, suspend, reason).onSuccess {
                _events.tryEmit(if (suspend) "User suspended." else "User account restored.")
                refreshUsers()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not update user status.")
            }
        }
    }

    fun overrideUserSubscription(
        targetUid: String,
        tier: String,
        grantSandbox: Boolean,
        reason: String
    ) {
        if (!currentSessionHasPermission(AdminPermission.SUBSCRIPTIONS_SUPPORT)) {
            _events.tryEmit("You don't have permission to manage subscription support cases.")
            return
        }
        viewModelScope.launch {
            repository.applyAuditedSubscriptionOverride(targetUid, tier, grantSandbox, reason).onSuccess {
                _events.tryEmit("Audited subscription override applied ($tier).")
                refreshUsers()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not apply subscription override.")
            }
        }
    }
}
