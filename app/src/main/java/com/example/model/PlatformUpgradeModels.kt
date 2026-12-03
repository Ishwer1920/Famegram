package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// --- PHASE 2: CONTENT PROMOTION PLANS & CAMPAIGNS ---

enum class PromotionPlan(
    val id: String,
    val title: String,
    val defaultCoinCost: Long,
    val durationHours: Long,
    val discoveryMultiplier: Double,
    val estimatedMinReach: Long,
    val estimatedMaxReach: Long,
    val subtitle: String
) {
    SMALL(
        id = "SMALL",
        title = "Small Audience",
        defaultCoinCost = 150L,
        durationHours = 6L,
        discoveryMultiplier = 1.30,
        estimatedMinReach = 450L,
        estimatedMaxReach = 1_800L,
        subtitle = "Small discovery boost • Short 6h campaign • Ideal for new creators"
    ),
    MEDIUM(
        id = "MEDIUM",
        title = "Medium Audience",
        defaultCoinCost = 200L,
        durationHours = 18L,
        discoveryMultiplier = 1.60,
        estimatedMinReach = 1_800L,
        estimatedMaxReach = 7_500L,
        subtitle = "Moderate discovery boost • 18h campaign • Broader interest reach"
    ),
    LARGE(
        id = "LARGE",
        title = "Large Audience",
        defaultCoinCost = 250L,
        durationHours = 48L,
        discoveryMultiplier = 2.00,
        estimatedMinReach = 5_000L,
        estimatedMaxReach = 24_000L,
        subtitle = "Highest discovery boost • 48h campaign • Maximum potential reach"
    );

    val label: String get() = title
    val description: String get() = subtitle
    val defaultCoins: Long get() = defaultCoinCost

    companion object {
        fun fromId(raw: String?): PromotionPlan =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: SMALL
    }
}

@Keep
@IgnoreExtraProperties
data class PromotionCampaign(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val contentId: String = "",
    val contentType: String = "POST", // POST, REEL, VIDEO, STORY, COMMUNITY
    val promoType: String = "CONTENT", // CONTENT, COMMUNITY
    val promoChannel: String = "AD", // STORY, POST, REEL, AD
    val targetCommunityId: String = "",
    val targetCommunityName: String = "",
    val contentCaption: String = "",
    val contentMediaKey: String = "preset_lifestyle",
    val planId: String = "SMALL", // SMALL, MEDIUM, LARGE
    val planName: String = "Small Audience",
    val coinsSpent: Long = 150L,
    val discoveryMultiplier: Double = 1.30,
    val estimatedReachMin: Long = 450L,
    val estimatedReachMax: Long = 1_800L,
    val durationHours: Long = 6L,
    val startedAtEpochMs: Long = 0L,
    val endsAtEpochMs: Long = 0L,
    val status: String = "ACTIVE", // ACTIVE, COMPLETED, CANCELLED
    val idempotencyKey: String = "",
    // Tracked campaign performance metrics (attributed organically over time)
    val impressions: Long = 0L,
    val reach: Long = 0L,
    val plays: Long = 0L,
    val likes: Long = 0L,
    val comments: Long = 0L,
    val shares: Long = 0L,
    val saves: Long = 0L,
    val profileVisits: Long = 0L,
    val followsAttributed: Long = 0L,
    val ctaClicks: Long = 0L,
    val membersJoined: Long = 0L,
    val conversionRatePct: Double = 0.0,
    val lastTickEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val postId: String get() = contentId
    @get:Exclude val estimatedMinReach: Long get() = estimatedReachMin
    @get:Exclude val estimatedMaxReach: Long get() = estimatedReachMax
    @get:Exclude val expiresAtEpochMs: Long get() = endsAtEpochMs
    @get:Exclude val attributedFollows: Long get() = followsAttributed
    @get:Exclude val lastUpdatedEpochMs: Long get() = lastTickEpochMs

    fun isCurrentlyActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        status == "ACTIVE" && endsAtEpochMs > nowMs
}

// --- PHASE 9: COMMUNITIES ---

enum class CommunityRole(val id: String, val label: String) {
    OWNER("OWNER", "Owner"),
    ADMIN("ADMIN", "Administrator"),
    MODERATOR("MODERATOR", "Moderator"),
    MEMBER("MEMBER", "Member");

    companion object {
        fun fromId(raw: String?): CommunityRole =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: MEMBER
    }
}

@Keep
@IgnoreExtraProperties
data class Community(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Creators",
    val coverMediaKey: String = "preset_studio",
    val visibility: String = "PUBLIC", // PUBLIC, PRIVATE
    val rules: String = "Be respectful, share original creator work, and keep discussions constructive.",
    val ownerUid: String = "",
    val ownerProfileId: String = "",
    val ownerHandle: String = "",
    val memberCount: Long = 1L,
    val postCount: Long = 0L,
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val moderatorUids: List<String> = emptyList(),
    val bannedUids: List<String> = emptyList(),
    val interestTags: List<String> = emptyList(),
    val pinnedAnnouncement: String = "",
    val nextEventTitle: String = "",
    val nextEventTimeLabel: String = "",
    val isFeaturedTrending: Boolean = false,
    val isSimulatedSeed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val coverPreset: String get() = coverMediaKey
    @get:Exclude val isPrivate: Boolean get() = visibility.equals("PRIVATE", ignoreCase = true)
    @get:Exclude val ownerUserId: String get() = ownerUid
    @get:Exclude val ownerName: String get() = ownerHandle.ifBlank { "FameGram Host" }
    @get:Exclude val memberIds: List<String> get() = memberUids
    @get:Exclude val adminIds: List<String> get() = adminUids
    @get:Exclude val moderatorIds: List<String> get() = moderatorUids
    @get:Exclude val isTrending: Boolean get() = isFeaturedTrending
    @get:Exclude val rulesList: List<String>
        get() = rules.lines().map { it.trim() }.filter { it.isNotEmpty() }

    fun roleFor(uid: String): CommunityRole? = when {
        uid.isBlank() -> null
        ownerUid == uid -> CommunityRole.OWNER
        uid in adminUids -> CommunityRole.ADMIN
        uid in moderatorUids -> CommunityRole.MODERATOR
        uid in memberUids -> CommunityRole.MEMBER
        else -> null
    }
}

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val communityId: String = "",
    val authorUid: String = "",
    val authorHandle: String = "",
    val authorDisplayName: String = "",
    val authorRole: String = "MEMBER",
    val isSimulatedAiAuthor: Boolean = false,
    val postType: String = "POST", // POST, POLL, ANNOUNCEMENT, EVENT
    val text: String = "",
    val mediaKey: String = "",
    val mediaType: String = "NONE", // NONE, PHOTO, VIDEO
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val pollVotes: List<Long> = emptyList(),
    val votedUids: List<String> = emptyList(),
    val eventTimeLabel: String = "",
    val likesCount: Long = 0L,
    val likedByUids: List<String> = emptyList(),
    val comments: List<String> = emptyList(),
    val reportCount: Long = 0L,
    val hiddenByModeration: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val isHidden: Boolean get() = hiddenByModeration
    @get:Exclude val authorAvatar: String get() = if (isSimulatedAiAuthor) "preset_studio" else "preset_lifestyle"
    @get:Exclude val authorName: String get() = authorDisplayName.ifBlank { authorHandle.ifBlank { "Creator" } }
    @get:Exclude val isAiSimulated: Boolean get() = isSimulatedAiAuthor
    @get:Exclude val likedByUserIds: List<String> get() = likedByUids
    @get:Exclude val votedUserIds: List<String> get() = votedUids
    @get:Exclude val commentsCount: Int get() = comments.size
    @get:Exclude val eventTitle: String
        get() = if (postType == "EVENT") text.lines().firstOrNull().orEmpty().ifBlank { "Community Event" } else ""
    @get:Exclude val eventDateLabel: String get() = eventTimeLabel
}

// --- PHASE 11: CEO & ADMIN TEAM RBAC ---

enum class AdminRolePreset(
    val id: String,
    val title: String,
    val summary: String,
    val defaultPermissions: Set<String>
) {
    CEO(
        id = "CEO",
        title = "CEO",
        summary = "Full administrative authority, team invites, role creation & platform governance",
        defaultPermissions = setOf(
            "ALL", "ANALYTICS", "FEATURES", "PRICING", "USERS", "COMMUNITIES",
            "PROMOTIONS", "ANNOUNCEMENTS", "SUPPORT", "TEAM_MANAGE", "SYSTEM_HEALTH", "AUDIT_LOGS"
        )
    ),
    CTO(
        id = "CTO",
        title = "CTO",
        summary = "Backend configuration, feature flags, system health & notification diagnostics",
        defaultPermissions = setOf("ANALYTICS", "FEATURES", "SYSTEM_HEALTH", "AUDIT_LOGS", "ANNOUNCEMENTS")
    ),
    CONTENT_MANAGER(
        id = "CONTENT_MANAGER",
        title = "Content Manager",
        summary = "Featured creators, content categories & platform announcements",
        defaultPermissions = setOf("ANALYTICS", "ANNOUNCEMENTS", "FEATURES")
    ),
    COMMUNITY_MANAGER(
        id = "COMMUNITY_MANAGER",
        title = "Community Manager",
        summary = "Community moderation, safety reports & member governance",
        defaultPermissions = setOf("COMMUNITIES", "USERS", "AUDIT_LOGS")
    ),
    MARKETING_MANAGER(
        id = "MARKETING_MANAGER",
        title = "Marketing Manager",
        summary = "Promotions, coin campaigns, creator discovery & targeted announcements",
        defaultPermissions = setOf("ANALYTICS", "PROMOTIONS", "PRICING", "ANNOUNCEMENTS")
    ),
    SUPPORT_MANAGER(
        id = "SUPPORT_MANAGER",
        title = "Support Manager",
        summary = "User assistance, appeal review & account support tools",
        defaultPermissions = setOf("USERS", "SUPPORT")
    ),
    ANALYST(
        id = "ANALYST",
        title = "Analyst",
        summary = "Read-only platform, promotion, coin economy & notification analytics",
        defaultPermissions = setOf("ANALYTICS", "AUDIT_LOGS")
    );

    companion object {
        val ALL_PERMISSIONS = listOf(
            "ANALYTICS" to "View Analytics & Economy",
            "FEATURES" to "Manage Feature Flags & Maintenance",
            "PRICING" to "Configure Promotion Prices & Rewards",
            "USERS" to "Manage Users & Suspensions",
            "COMMUNITIES" to "Moderate Communities & Reports",
            "PROMOTIONS" to "View & Manage Promotions",
            "ANNOUNCEMENTS" to "Send Targeted Announcements",
            "SUPPORT" to "Handle User Support & Appeals",
            "TEAM_MANAGE" to "Invite & Revoke Team Members",
            "SYSTEM_HEALTH" to "System Health & FCM Diagnostics",
            "AUDIT_LOGS" to "View Audit & Technical Logs"
        )

        fun fromId(raw: String?): AdminRolePreset =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: ANALYST
    }
}

@Keep
@IgnoreExtraProperties
data class AdminTeamMember(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val roleId: String = "ANALYST",
    val roleTitle: String = "Analyst",
    val customRole: Boolean = false,
    val permissions: List<String> = emptyList(),
    val status: String = "ACTIVE", // INVITED, ACTIVE, REVOKED
    val invitedByEmail: String = "",
    val invitedAtEpochMs: Long = 0L,
    val revokedAtEpochMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- PHASE 12: ADMIN ANNOUNCEMENTS & NOTIFICATION DIAGNOSTICS ---

enum class NotificationPriorityLevel(val id: String, val label: String, val description: String) {
    NORMAL("NORMAL", "Normal", "Standard platform announcement on normal notification channel."),
    IMPORTANT("IMPORTANT", "Important", "High-importance channel & high-priority FCM delivery (respects user DND/settings)."),
    URGENT("URGENT", "Urgent", "Reserved for critical account, security, or service incidents (respects Android system DND).")
}

enum class AnnouncementAudienceTarget(val id: String, val label: String) {
    ALL_USERS("ALL_USERS", "All Users"),
    ACTIVE_USERS("ACTIVE_USERS", "Active Users (Last 7 Days)"),
    BASIC_SUBSCRIBERS("BASIC_SUBSCRIBERS", "Basic Subscribers"),
    PRO_SUBSCRIBERS("PRO_SUBSCRIBERS", "Pro Subscribers"),
    MAX_SUBSCRIBERS("MAX_SUBSCRIBERS", "Max Subscribers"),
    SELECTED_COMMUNITY("SELECTED_COMMUNITY", "Selected Community"),
    SPECIFIC_USER("SPECIFIC_USER", "Specific User UID")
}

@Keep
@IgnoreExtraProperties
data class AdminAnnouncementRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "ADMIN_ANNOUNCEMENT", // ADMIN_ANNOUNCEMENT, NEW_FEATURE, MAINTENANCE, ACCOUNT_UPDATE, BILLING, COMMUNITY_GUIDELINE, SECURITY
    val targetAudience: String = "ALL_USERS",
    val targetSubscriptionPlan: String = "ALL",
    val targetCommunityId: String = "",
    val targetUserId: String = "",
    val priority: String = "NORMAL", // NORMAL, IMPORTANT, URGENT
    val deepLinkDestination: String = "notifications",
    val showInAppCenter: Boolean = true,
    val sendPushNotification: Boolean = true,
    val startAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val createdByUid: String = "",
    val createdByEmail: String = "",
    val deliveryStatus: String = "BACKEND_CREATED", // BACKEND_CREATED, DISPATCHING, FCM_ACCEPTED, FCM_PARTIAL_FAILURE, FCM_FAILED
    val recipientCount: Long = 0L,
    val fcmAcceptedCount: Long = 0L,
    val fcmFailedCount: Long = 0L,
    val lastErrorSummary: String = "",
    val createdAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FcmDeviceTokenRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "primary",
    val token: String = "",
    val platform: String = "ANDROID",
    val deviceModel: String = "",
    val appVersion: String = "",
    val osVersion: String = "",
    val active: Boolean = true,
    val lastRefreshedEpochMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationDeliveryDiagnostic(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventId: String = "",
    val notificationType: String = "SYSTEM",
    val channelId: String = "",
    val priority: String = "NORMAL",
    val stage: String = "BACKEND_CREATED", // BACKEND_CREATED, FCM_ACCEPTED, FCM_FAILED, DISPLAYED, OPENED
    val fcmSuccessCount: Long = 0L,
    val fcmFailureCount: Long = 0L,
    val invalidTokenCount: Long = 0L,
    val errorSummary: String = "",
    val timestampEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- PHASE 5: CURATED LICENSED MEDIA LIBRARY ---

data class CuratedMediaAsset(
    val key: String,
    val title: String,
    val category: String, // Nature, Architecture, Travel, Fashion, Street Photography, Food, Technology, Fitness, Lifestyle, Art
    val photographerCredit: String,
    val licenseNote: String,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val drawableRes: Int? = null
)
