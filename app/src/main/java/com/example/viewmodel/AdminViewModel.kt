package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRepository
import com.example.engine.AdminSecurityEngine
import com.example.engine.AdminVerificationOutcome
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val ADMIN_STOP_TIMEOUT_MS = 5_000L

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

    val isAdminSessionActive: StateFlow<Boolean> = adminSession
        .map { session -> AdminSecurityEngine.isSessionActive(session) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), false)

    val auditLogs: StateFlow<List<AdminAuditLogEntry>> = repository.observeAuditLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), emptyList())

    val teamMembers: StateFlow<List<AdminTeamMember>> = repository.observeTeamMembers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), emptyList())

    val announcements: StateFlow<List<AdminAnnouncementRecord>> = repository.observeAnnouncements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), emptyList())

    val notificationDiagnostics: StateFlow<List<NotificationDeliveryDiagnostic>> =
        repository.observeNotificationDiagnostics()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ADMIN_STOP_TIMEOUT_MS), emptyList())

    private val _users = MutableStateFlow<List<AdminUserSummary>>(emptyList())
    val users: StateFlow<List<AdminUserSummary>> = _users.asStateFlow()

    private val _activeUserTokens = MutableStateFlow<List<FcmDeviceTokenRecord>>(emptyList())
    val activeUserTokens: StateFlow<List<FcmDeviceTokenRecord>> = _activeUserTokens.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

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
                            _events.tryEmit("Verified CEO Admin Session Active (30 min timeout).")
                            onApproved()
                        }
                        is AdminVerificationOutcome.RateLimited -> onError(outcome.message)
                        is AdminVerificationOutcome.Denied -> onError(outcome.message)
                    }
                }.onFailure { err ->
                    onError(err.localizedMessage ?: "Admin verification rejected by server security rules.")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun lockAdminSession(onLocked: () -> Unit = {}) {
        viewModelScope.launch {
            repository.endAdminSession()
            _events.tryEmit("Admin session locked.")
            onLocked()
        }
    }

    fun refreshUsers() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.listUsersForAdmin().onSuccess { list ->
                    _users.value = list
                }.onFailure {
                    _events.tryEmit("Could not load user directory (admin permission required).")
                }
            } finally {
                _isBusy.value = false
            }
        }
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
            }.onFailure {
                _events.tryEmit("Failed to update feature flag: admin session required.")
            }
        }
    }

    fun moveFeatureOrder(fromIndex: Int, toIndex: Int) {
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
            }.onFailure {
                _events.tryEmit("Could not update feature order.")
            }
        }
    }

    fun moveSettingsSectionOrder(fromIndex: Int, toIndex: Int) {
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
            }.onFailure {
                _events.tryEmit("Could not update settings section order.")
            }
        }
    }

    fun updateSystemConfiguration(
        liveViewerCap: Long,
        growthScaleFactor: Double,
        defaultDarkTheme: Boolean,
        maintenanceAnnouncement: String
    ) {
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
            }.onFailure {
                _events.tryEmit("Could not update system configuration.")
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
            }.onFailure {
                _events.tryEmit("Could not save economy configuration.")
            }
        }
    }

    fun inviteOrUpdateTeamMember(
        email: String,
        displayName: String,
        rolePreset: AdminRolePreset,
        customRoleName: String,
        permissions: List<String>
    ) {
        viewModelScope.launch {
            repository.inviteOrUpdateTeamMember(
                email = email,
                displayName = displayName,
                rolePreset = rolePreset,
                customRoleName = customRoleName,
                permissions = permissions
            ).onSuccess {
                _events.tryEmit("Team member ${email.trim().lowercase()} saved with ${permissions.size} permissions.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not save team member.")
            }
        }
    }

    fun revokeTeamMember(memberId: String, email: String) {
        viewModelScope.launch {
            repository.revokeTeamMember(memberId, email).onSuccess {
                _events.tryEmit("Revoked access for $email.")
            }.onFailure {
                _events.tryEmit("Could not revoke team member.")
            }
        }
    }

    fun reactivateTeamMember(memberId: String, email: String) {
        viewModelScope.launch {
            repository.reactivateTeamMember(memberId, email).onSuccess {
                _events.tryEmit("Restored active access for $email.")
            }.onFailure {
                _events.tryEmit("Could not reactivate team member.")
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
        viewModelScope.launch {
            repository.setUserSuspended(targetUid, suspend, reason).onSuccess {
                _events.tryEmit(if (suspend) "User suspended." else "User account restored.")
                refreshUsers()
            }.onFailure {
                _events.tryEmit("Could not update user status.")
            }
        }
    }

    fun overrideUserSubscription(
        targetUid: String,
        tier: String,
        grantSandbox: Boolean,
        reason: String
    ) {
        viewModelScope.launch {
            repository.applyAuditedSubscriptionOverride(targetUid, tier, grantSandbox, reason).onSuccess {
                _events.tryEmit("Audited subscription override applied ($tier).")
                refreshUsers()
            }.onFailure {
                _events.tryEmit("Could not apply subscription override.")
            }
        }
    }
}
