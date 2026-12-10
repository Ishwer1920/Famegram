package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FeatureAvailabilityState(
    val id: String,
    val label: String,
    val badgeColorHex: String,
    val blocksUsage: Boolean
) {
    ENABLED("ENABLED", "Enabled", "#10B981", false),
    BETA("BETA", "Beta", "#38BDF8", false),
    UNDER_CONSTRUCTION("UNDER_CONSTRUCTION", "Under Construction", "#F59E0B", true),
    COMING_SOON("COMING_SOON", "Coming Soon", "#8B5CF6", true),
    MAINTENANCE("MAINTENANCE", "Maintenance Mode", "#EF4444", true),
    DISABLED("DISABLED", "Disabled", "#6B7280", true);

    companion object {
        fun fromId(raw: String?): FeatureAvailabilityState =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: ENABLED
    }
}

enum class AppFeatureKey(
    val id: String,
    val displayName: String,
    val description: String,
    val defaultOrder: Int
) {
    LIVE_STREAMING("live_streaming", "Live Streaming", "Go Live studio, camera broadcast & simulated audience", 0),
    VIDEO_CALLING("video_calling", "Video Calling", "1:1 video calls with AI creators & call history", 1),
    VOICE_CALLING("voice_calling", "Voice Calling", "1:1 voice calls & audio call stage", 2),
    REELS("reels", "Reels", "Short-form vertical video feed & reel analytics", 3),
    STORIES("stories", "Stories", "24-hour interactive stories, polls & highlights", 4),
    AI_CHAT("ai_chat", "AI Chat", "Gemini-powered celebrity & creator direct messages", 5),
    GROUPS("groups", "Groups", "Multi-creator group chats & squad rooms", 6),
    CREATOR_ANALYTICS("creator_analytics", "Creator Analytics", "Creator dashboard, demographics & sponsorships", 7),
    PREMIUM_DISCOVERY("premium_discovery", "Premium Discovery", "Priority discovery controls & audience filters", 8);

    companion object {
        fun fromId(raw: String?): AppFeatureKey? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class AdminPermissionCategory(val label: String) {
    DASHBOARD("Dashboard"),
    USERS("Users"),
    CONTENT("Content"),
    COMMUNITIES("Communities"),
    SUBSCRIPTIONS("Subscriptions"),
    AI_MANAGEMENT("AI Management"),
    TEAM_MANAGEMENT("Team Management"),
    SYSTEM("System")
}

enum class AdminPermission(
    val key: String,
    val label: String,
    val category: AdminPermissionCategory
) {
    // Dashboard
    DASHBOARD_VIEW("DASHBOARD_VIEW", "View dashboard", AdminPermissionCategory.DASHBOARD),
    ANALYTICS_VIEW("ANALYTICS_VIEW", "View analytics", AdminPermissionCategory.DASHBOARD),

    // Users
    USERS_VIEW("USERS_VIEW", "View registered users", AdminPermissionCategory.USERS),
    USERS_SEARCH("USERS_SEARCH", "Search users", AdminPermissionCategory.USERS),
    USERS_SUSPEND("USERS_SUSPEND", "Suspend users", AdminPermissionCategory.USERS),
    USERS_RESTORE("USERS_RESTORE", "Restore users", AdminPermissionCategory.USERS),
    USERS_REPORTS("USERS_REPORTS", "Manage user reports", AdminPermissionCategory.USERS),

    // Content
    CONTENT_VIEW("CONTENT_VIEW", "View posts", AdminPermissionCategory.CONTENT),
    CONTENT_MODERATE("CONTENT_MODERATE", "Moderate posts", AdminPermissionCategory.CONTENT),
    CONTENT_REMOVE("CONTENT_REMOVE", "Remove violating content", AdminPermissionCategory.CONTENT),
    CONTENT_STORIES_REELS("CONTENT_STORIES_REELS", "Manage Stories and Reels", AdminPermissionCategory.CONTENT),

    // Communities
    COMMUNITIES_VIEW("COMMUNITIES_VIEW", "View communities", AdminPermissionCategory.COMMUNITIES),
    COMMUNITIES_MODERATE("COMMUNITIES_MODERATE", "Moderate communities", AdminPermissionCategory.COMMUNITIES),
    COMMUNITIES_REPORTS("COMMUNITIES_REPORTS", "Manage community reports", AdminPermissionCategory.COMMUNITIES),

    // Subscriptions
    SUBSCRIPTIONS_VIEW("SUBSCRIPTIONS_VIEW", "View subscription status", AdminPermissionCategory.SUBSCRIPTIONS),
    SUBSCRIPTIONS_TRANSACTIONS("SUBSCRIPTIONS_TRANSACTIONS", "View transaction information", AdminPermissionCategory.SUBSCRIPTIONS),
    SUBSCRIPTIONS_SUPPORT("SUBSCRIPTIONS_SUPPORT", "Manage support cases", AdminPermissionCategory.SUBSCRIPTIONS),
    REDEEM_CODES_MANAGE("REDEEM_CODES_MANAGE", "Manage redeem codes", AdminPermissionCategory.SUBSCRIPTIONS),

    // AI Management
    AI_VIEW("AI_VIEW", "View AI creator activity", AdminPermissionCategory.AI_MANAGEMENT),
    AI_SETTINGS("AI_SETTINGS", "Manage AI simulation settings", AdminPermissionCategory.AI_MANAGEMENT),
    AI_METRICS("AI_METRICS", "View AI usage metrics", AdminPermissionCategory.AI_MANAGEMENT),

    // Team Management
    TEAM_VIEW("TEAM_VIEW", "View team members", AdminPermissionCategory.TEAM_MANAGEMENT),
    TEAM_INVITE("TEAM_INVITE", "Invite teammates", AdminPermissionCategory.TEAM_MANAGEMENT),
    TEAM_EDIT_ROLES("TEAM_EDIT_ROLES", "Edit teammate roles", AdminPermissionCategory.TEAM_MANAGEMENT),
    TEAM_ASSIGN_PERMS("TEAM_ASSIGN_PERMS", "Assign permissions", AdminPermissionCategory.TEAM_MANAGEMENT),
    TEAM_REVOKE("TEAM_REVOKE", "Revoke or suspend teammates", AdminPermissionCategory.TEAM_MANAGEMENT),

    // System
    SYSTEM_HEALTH("SYSTEM_HEALTH", "View backend health", AdminPermissionCategory.SYSTEM),
    AUDIT_LOGS("AUDIT_LOGS", "View audit logs", AdminPermissionCategory.SYSTEM),
    SYSTEM_SETTINGS("SYSTEM_SETTINGS", "Manage system settings", AdminPermissionCategory.SYSTEM),
    ANNOUNCEMENTS_SEND("ANNOUNCEMENTS_SEND", "Send announcements", AdminPermissionCategory.SYSTEM),
    FOUNDER_RECOVERY_MANAGE("FOUNDER_RECOVERY_MANAGE", "Founder recovery center", AdminPermissionCategory.SYSTEM);

    companion object {
        val ALL_KEYS: Set<String> = entries.map { it.key }.toSet()

        fun byCategory(): Map<AdminPermissionCategory, List<AdminPermission>> =
            entries.groupBy { it.category }

        /**
         * Maps legacy permission tags to canonical granular permissions (FameGram 7.1).
         * - TEAM_ASSIGN_PERMS <-> TEAM_EDIT_ROLES unify cleanly for role/permission editing.
         * - TEAM_INVITE is NEVER expanded into TEAM_EDIT_ROLES or TEAM_ASSIGN_PERMS so
         *   invite-only admins cannot escalate privileges.
         */
        fun expandLegacyPermissions(rawPermissions: Collection<String>): Set<String> {
            val out = mutableSetOf<String>()
            rawPermissions.forEach { raw ->
                val norm = raw.trim().uppercase()
                when (norm) {
                    "ALL" -> out.addAll(ALL_KEYS)
                    "ANALYTICS" -> out.addAll(listOf(DASHBOARD_VIEW.key, ANALYTICS_VIEW.key, AI_METRICS.key))
                    "USERS" -> out.addAll(listOf(USERS_VIEW.key, USERS_SEARCH.key, USERS_SUSPEND.key, USERS_RESTORE.key, USERS_REPORTS.key))
                    "FEATURES" -> out.addAll(listOf(SYSTEM_SETTINGS.key, CONTENT_VIEW.key, CONTENT_MODERATE.key))
                    "PRICING", "PROMOTIONS" -> out.addAll(listOf(SUBSCRIPTIONS_VIEW.key, SYSTEM_SETTINGS.key))
                    "COMMUNITIES" -> out.addAll(listOf(COMMUNITIES_VIEW.key, COMMUNITIES_MODERATE.key, COMMUNITIES_REPORTS.key))
                    "ANNOUNCEMENTS" -> out.addAll(listOf(CONTENT_VIEW.key, ANNOUNCEMENTS_SEND.key))
                    "SUPPORT" -> out.addAll(listOf(USERS_VIEW.key, USERS_SEARCH.key, SUBSCRIPTIONS_VIEW.key, SUBSCRIPTIONS_SUPPORT.key))
                    "SYSTEM_CONFIG" -> out.add(SYSTEM_SETTINGS.key)
                    "AUDIT_VIEW" -> out.add(AUDIT_LOGS.key)
                    "MODERATION_MANAGE" -> out.addAll(listOf(CONTENT_MODERATE.key, CONTENT_REMOVE.key, COMMUNITIES_MODERATE.key, USERS_REPORTS.key))
                    "TEAM_MANAGE" -> out.addAll(listOf(TEAM_VIEW.key, TEAM_INVITE.key, TEAM_EDIT_ROLES.key, TEAM_ASSIGN_PERMS.key, TEAM_REVOKE.key))
                    "TEAM_ASSIGN_PERMS", "TEAM_EDIT_ROLES" -> out.addAll(listOf(TEAM_EDIT_ROLES.key, TEAM_ASSIGN_PERMS.key))
                    else -> if (norm in ALL_KEYS) out.add(norm)
                }
            }
            return out
        }
    }
}

@Keep
@IgnoreExtraProperties
data class RegisteredUserLookup(
    val uid: String = "",
    val email: String = "",
    val username: String = "",
    val displayName: String = "",
    val activeProfileId: String = "primary",
    val subscriptionTier: String = "FREE",
    val suspended: Boolean = false
)

enum class AccountDeletionStatus(val label: String) {
    IDLE("Idle"),
    REQUESTED("Deletion Requested"),
    BACKUP_PENDING("Creating Backup"),
    DELETION_PENDING("Deletion Pending"),
    CLEANING_DATA("Cleaning Account Data"),
    CLEANING_MEDIA("Cleaning Local & Cloud Media"),
    AUTHENTICATION_REMOVAL("Finalizing Account Removal"),
    COMPLETED("Account Deleted"),
    FAILED_REQUIRES_RETRY("Deletion Interrupted — Tap Retry");

    companion object {
        fun fromId(raw: String?): AccountDeletionStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: IDLE
    }
}

data class AccountDeletionUiState(
    val status: AccountDeletionStatus = AccountDeletionStatus.IDLE,
    val progressFraction: Float = 0f,
    val statusMessage: String = "",
    val backupFilePath: String? = null,
    val backupRequested: Boolean = false,
    val activeSubscriptionNotice: String? = null,
    val canRetry: Boolean = false,
    val lastError: String? = null
) {
    val isInProgress: Boolean
        get() = status in setOf(
            AccountDeletionStatus.REQUESTED,
            AccountDeletionStatus.BACKUP_PENDING,
            AccountDeletionStatus.DELETION_PENDING,
            AccountDeletionStatus.CLEANING_DATA,
            AccountDeletionStatus.CLEANING_MEDIA,
            AccountDeletionStatus.AUTHENTICATION_REMOVAL
        )
}

@Keep
@IgnoreExtraProperties
data class FeatureFlagConfig(
    val featureId: String = "",
    val state: String = FeatureAvailabilityState.ENABLED.id,
    val customMessage: String = "",
    val rolloutPercentage: Int = 100,
    val orderIndex: Int = 0
) {
    fun availabilityState(): FeatureAvailabilityState = FeatureAvailabilityState.fromId(state)
}

@Keep
@IgnoreExtraProperties
data class GlobalAdminConfig(
    @DocumentId val id: String = "global",
    val featureStates: Map<String, String> = AppFeatureKey.entries.associate { it.id to FeatureAvailabilityState.ENABLED.id },
    val featureMessages: Map<String, String> = emptyMap(),
    val featureRollouts: Map<String, Int> = AppFeatureKey.entries.associate { it.id to 100 },
    val featureOrder: List<String> = AppFeatureKey.entries.map { it.id },
    val settingsSectionOrder: List<String> = listOf(
        "premium_banner",
        "account_profiles",
        "quota_overview",
        "appearance_and_notifs_section",
        "sandbox_mode_card",
        "creator_simulation_and_moderation_prefs",
        "follower_generator_card",
        "safety_and_policies",
        "account_section"
    ),
    val defaultLiveViewerCap: Long = 100_000_000L,
    val liveGrowthScaleFactor: Double = 1.0,
    val defaultDarkTheme: Boolean = true,
    val maintenanceAnnouncement: String = "",
    // Phase 11: CEO Economy, Promotion Pricing & Navigation Configuration
    val promoSmallCoins: Long = 150L,
    val promoMediumCoins: Long = 200L,
    val promoLargeCoins: Long = 250L,
    val dailyLoginRewardCoins: Long = 25L,
    val firstPostRewardCoins: Long = 50L,
    val profileCompletionRewardCoins: Long = 40L,
    val notificationsEnabledGlobally: Boolean = true,
    val navigationTabOrder: List<String> = listOf("HOME", "EXPLORE", "CREATE", "REELS", "MESSAGES", "PROFILE"),
    val hiddenUiSections: List<String> = emptyList(),
    val updatedByEmail: String = "",
    val updatedAtEpochMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun configFor(key: AppFeatureKey): FeatureFlagConfig {
        val idx = featureOrder.indexOf(key.id).takeIf { it >= 0 } ?: key.defaultOrder
        return FeatureFlagConfig(
            featureId = key.id,
            state = featureStates[key.id] ?: FeatureAvailabilityState.ENABLED.id,
            customMessage = featureMessages[key.id].orEmpty(),
            rolloutPercentage = (featureRollouts[key.id] ?: 100).coerceIn(0, 100),
            orderIndex = idx
        )
    }

    fun orderedFeatures(): List<AppFeatureKey> {
        val orderLookup = featureOrder.withIndex().associate { it.value to it.index }
        return AppFeatureKey.entries.sortedBy { orderLookup[it.id] ?: (100 + it.defaultOrder) }
    }
}

@Keep
@IgnoreExtraProperties
data class AdminSession(
    @DocumentId val id: String = "",
    val uid: String = "",
    val adminEmail: String = "",
    val role: String = "ADMIN",
    val permissions: List<String> = emptyList(),
    val isFounderCeo: Boolean = false,
    val active: Boolean = false,
    val issuedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isValidAt(nowMs: Long = System.currentTimeMillis()): Boolean =
        active && expiresAtEpochMs > nowMs

    fun effectivePermissions(): Set<String> {
        if (isFounderCeo || role.equals("CEO", ignoreCase = true)) {
            return AdminPermission.ALL_KEYS
        }
        return AdminPermission.expandLegacyPermissions(permissions)
    }

    fun hasPermission(permission: AdminPermission): Boolean =
        isFounderCeo || role.equals("CEO", ignoreCase = true) || permission.key in effectivePermissions()
}

@Keep
@IgnoreExtraProperties
data class AdminAccessAttemptState(
    @DocumentId val id: String = "",
    val uid: String = "",
    val failedAttempts: Long = 0L,
    val lockedUntilEpochMs: Long = 0L,
    val lastAttemptEpochMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLogEntry(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetId: String = "",
    val summary: String = "",
    val timestampEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminUserSummary(
    val uid: String = "",
    val email: String = "",
    val username: String = "",
    val displayName: String = "",
    val subscriptionTier: String = "FREE",
    val isPremium: Boolean = false,
    val sandboxUnlimited: Boolean = false,
    val followerCount: Long = 0L,
    val reportedCount: Int = 0,
    val suspended: Boolean = false,
    val suspensionReason: String = "",
    val suspensionExpiresAtEpochMs: Long = 0L,
    val activeProfileId: String = "primary",
    val accountDeletionStatus: String = ""
)

enum class AdminStatsTimeWindow(val id: String, val label: String) {
    TODAY("TODAY", "Today"),
    LAST_7_DAYS("LAST_7_DAYS", "7 Days"),
    LAST_30_DAYS("LAST_30_DAYS", "30 Days"),
    ALL_TIME("ALL_TIME", "All Time")
}

data class AdminSystemStatistics(
    val window: AdminStatsTimeWindow = AdminStatsTimeWindow.ALL_TIME,
    val lastSyncedAtEpochMs: Long = 0L,
    // Creator metrics (real registered accounts only — excludes simulated personas)
    val totalRegisteredUsers: Long = 0L,
    val activeUsersInWindow: Long = 0L,
    val newRegistrationsInWindow: Long = 0L,
    val totalCreatorProfiles: Long = 0L,
    val suspendedUsersCount: Long = 0L,
    val pendingDeletionsCount: Long = 0L,
    // Subscription metrics
    val freeUsersCount: Long = 0L,
    val basicSubscribersCount: Long = 0L,
    val proSubscribersCount: Long = 0L,
    val maxSubscribersCount: Long = 0L,
    val activeSandboxCount: Long = 0L,
    val activeRedeemCodesCount: Long = 0L,
    // Team metrics
    val activeAdminTeamCount: Long = 0L,
    val pendingInvitationsCount: Long = 0L,
    val suspendedAdminTeamCount: Long = 0L,
    // Platform metrics
    val totalCommunitiesCount: Long = 0L,
    val openModerationReportsCount: Long = 0L,
    val auditEventsInWindowCount: Long = 0L,
    val notificationFailuresInWindowCount: Long = 0L,
    val sourceLabel: String = "Backend Aggregation"
)

data class FounderSecurityStatus(
    val configured: Boolean = false,
    val primaryFounderUid: String = "",
    val primaryFounderEmail: String = "",
    val backupOwnerUid: String = "",
    val backupOwnerEmail: String = "",
    val activeRecoveryCodesCount: Int = 0,
    val usedRecoveryCodesCount: Int = 0,
    val revokedRecoveryCodesCount: Int = 0,
    val lastCodeGeneratedAtEpochMs: Long = 0L,
    val lastRecoveryUsedAtEpochMs: Long = 0L,
    val isLockedOut: Boolean = false,
    val lockedUntilEpochMs: Long = 0L
)

data class TeamInviteOutcome(
    val uid: String,
    val email: String,
    val status: String,
    val emailDeliveryStatus: String, // SENT | NOT_CONFIGURED | FAILED
    val emailDeliveryNote: String,
    val oneTimeActivationCode: String = "",
    val message: String
)
