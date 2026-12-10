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
    // Community 2.0 detailed funnel & idempotent sync fields (all default-initialized for backward compatibility)
    val uniqueReach: Long = 0L,
    val eligibleNonMemberReach: Long = 0L,
    val existingMembersReached: Long = 0L,
    val communityVisits: Long = 0L,
    val followersGained: Long = 0L,
    val conversionCarryOver: Double = 0.0,
    val pendingMembersToSync: Long = 0L,
    val syncedMembersJoined: Long = 0L,
    val cohortOffset: Long = 0L,
    val lastAppliedTickId: String = "",
    val completedNotificationSent: Boolean = false,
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

// --- PHASE 9 + COMMUNITY 2.0: COMMUNITIES ---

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
    // Community 2.0 separated counts, rolling time buckets, acquisition sources, missions & private approvals
    val realMemberCount: Long = 0L,
    val simulatedMemberCount: Long = 0L,
    val simulatedMembersJoinedTotal: Long = 0L,
    val simulatedMembersLostTotal: Long = 0L,
    val pendingJoinRequestUids: List<String> = emptyList(),
    val verifiedCommunity: Boolean = false,
    val growthBuckets: Map<String, Long> = emptyMap(),
    val acquisitionBySource: Map<String, Long> = emptyMap(),
    val appliedSyncKeys: List<String> = emptyList(),
    val audienceCohortSeed: Long = 0L,
    val historyStartedAtEpochMs: Long = 0L,
    val lastSimulatedGrowthEpochMs: Long = 0L,
    val claimedMilestoneIds: List<String> = emptyList(),
    val claimedMissionIds: List<String> = emptyList(),
    val activePollVotesCount: Long = 0L,
    val activePromotionsCount: Long = 0L,
    val previousRank24h: Int = 0,
    // FameGram 5.0 Living Community Ecosystem fields (strictly additive & backward-compatible)
    val healthScore: Int = 65, // 0..100
    val loyaltyScore: Int = 55, // 0..100
    val onlineSimulatedCount: Long = 0L,
    val dailyActiveSimulatedCount: Long = 0L,
    val channels: List<String> = DEFAULT_COMMUNITY_CHANNELS,
    val lastOwnerActivityEpochMs: Long = 0L,
    val lastEngagementTickEpochMs: Long = 0L,
    val totalSimulatedLikes: Long = 0L,
    val totalSimulatedComments: Long = 0L,
    val totalSimulatedChatMessages: Long = 0L,
    val communityWarScore: Long = 0L,
    val eventsCompletedCount: Long = 0L,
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

    @get:Exclude val effectiveChannels: List<String>
        get() = channels.map { it.trim() }.filter { it.isNotBlank() }.distinct().ifEmpty { DEFAULT_COMMUNITY_CHANNELS }

    /**
     * Reconciled authenticated member count, preserving backward compatibility with pre-2.0 communities.
     */
    @get:Exclude val effectiveRealMemberCount: Long
        get() = when {
            realMemberCount > 0L -> realMemberCount
            simulatedMemberCount > 0L -> memberUids.size.toLong()
            isSimulatedSeed -> memberUids.size.toLong()
            else -> memberUids.size.toLong().coerceAtLeast(1L)
        }

    /**
     * Reconciled simulated audience member count, strictly separate from authenticated users.
     */
    @get:Exclude val effectiveSimulatedMemberCount: Long
        get() = when {
            simulatedMemberCount > 0L -> simulatedMemberCount
            else -> (memberCount - effectiveRealMemberCount).coerceAtLeast(0L)
        }

    /**
     * Authoritative total displayed member count = real + simulated.
     */
    @get:Exclude val reconciledMemberCount: Long
        get() = (effectiveRealMemberCount + effectiveSimulatedMemberCount).coerceAtLeast(memberCount)

    fun roleFor(uid: String): CommunityRole? = when {
        uid.isBlank() -> null
        ownerUid == uid -> CommunityRole.OWNER
        uid in adminUids -> CommunityRole.ADMIN
        uid in moderatorUids -> CommunityRole.MODERATOR
        uid in memberUids -> CommunityRole.MEMBER
        else -> null
    }

    companion object {
        val DEFAULT_COMMUNITY_CHANNELS: List<String> = listOf(
            "Announcements",
            "General",
            "Introductions",
            "Media",
            "Discussions",
            "Events"
        )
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
    // Community 2.0 atomic poll & bounded simulated voting fields
    val pollDurationHours: Long = 0L,
    val pollClosesAtEpochMs: Long = 0L,
    val realPollVotes: List<Long> = emptyList(),
    val simulatedPollVotes: List<Long> = emptyList(),
    val userVoteChoices: Map<String, Int> = emptyMap(),
    val simulatedVotersApplied: Long = 0L,
    val lastPollSimEpochMs: Long = 0L,
    val eventTimeLabel: String = "",
    val likesCount: Long = 0L,
    val likedByUids: List<String> = emptyList(),
    val comments: List<String> = emptyList(),
    val reportCount: Long = 0L,
    val hiddenByModeration: Boolean = false,
    // FameGram 5.0 Living Engagement, Events & Multi-Choice Poll fields (backward-compatible)
    val channelName: String = "General",
    val simulatedLikesCount: Long = 0L,
    val reactionCounts: Map<String, Long> = emptyMap(),
    val totalCommentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val savesCount: Long = 0L,
    val reachCount: Long = 0L,
    val publishedEpochMs: Long = 0L,
    val lastEngagementSimEpochMs: Long = 0L,
    val eventType: String = "", // Q_AND_A, LIVE_DISCUSSION, POLL_CHALLENGE, CREATOR_COMPETITION, CONTENT_CHALLENGE, CELEBRATION, MILESTONE, SCHEDULED_LIVE
    val eventStatus: String = "UPCOMING", // UPCOMING, LIVE, COMPLETED, CANCELLED
    val eventStartEpochMs: Long = 0L,
    val eventDurationMinutes: Long = 60L,
    val eventParticipantCount: Long = 0L,
    val eventRewardCoins: Long = 100L,
    val eventRewardClaimed: Boolean = false,
    val eventRules: String = "",
    val allowMultipleChoice: Boolean = false,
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
    @get:Exclude val effectiveLikesCount: Long
        get() = maxOf(likesCount, likedByUids.size.toLong() + simulatedLikesCount)
    @get:Exclude val effectiveTotalCommentsCount: Long
        get() = maxOf(totalCommentsCount, comments.size.toLong())
    @get:Exclude val eventTitle: String
        get() = if (postType == "EVENT") text.lines().firstOrNull().orEmpty().ifBlank { "Community Event" } else ""
    @get:Exclude val eventDateLabel: String get() = eventTimeLabel

    fun isPollClosed(nowMs: Long = System.currentTimeMillis()): Boolean =
        pollClosesAtEpochMs > 0L && nowMs >= pollClosesAtEpochMs

    /**
     * Returns reconciled vote counts per poll option (real + simulated, falling back cleanly to legacy pollVotes).
     */
    fun effectivePollVotes(): List<Long> {
        val count = pollOptions.size
        if (count == 0) return emptyList()
        if (realPollVotes.isNotEmpty() || simulatedPollVotes.isNotEmpty()) {
            return List(count) { idx ->
                val r = realPollVotes.getOrElse(idx) { 0L }.coerceAtLeast(0L)
                val s = simulatedPollVotes.getOrElse(idx) { 0L }.coerceAtLeast(0L)
                r + s
            }
        }
        return List(count) { idx -> pollVotes.getOrElse(idx) { 0L }.coerceAtLeast(0L) }
    }
}

@Keep
@IgnoreExtraProperties
data class CommunityChatMessage(
    @DocumentId val id: String = "",
    val communityId: String = "",
    val channelName: String = "General",
    val senderUid: String = "",
    val senderHandle: String = "",
    val senderDisplayName: String = "",
    val senderRole: String = "MEMBER", // OWNER, ADMIN, MODERATOR, MEMBER
    val personalityTag: String = "Member",
    val isSimulated: Boolean = false,
    val text: String = "",
    val replyToHandle: String = "",
    val replyToSnippet: String = "",
    val mentionedHandles: List<String> = emptyList(),
    val reactionCounts: Map<String, Long> = emptyMap(),
    val pinned: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- PHASE 5: CEO & ADMIN TEAM RBAC ---

enum class AdminRolePreset(
    val id: String,
    val title: String,
    val summary: String,
    val defaultPermissions: Set<String>,
    val privilegeRank: Int
) {
    CEO(
        id = "CEO",
        title = "Founder CEO",
        summary = "Full administrative access across every module, team governance, and Founder Security Center",
        defaultPermissions = AdminPermission.ALL_KEYS,
        privilegeRank = 100
    ),
    SUPER_ADMIN(
        id = "SUPER_ADMIN",
        title = "Super Admin",
        summary = "Broad administrative access according to assigned permissions (cannot promote to CEO)",
        defaultPermissions = setOf(
            AdminPermission.DASHBOARD_VIEW.key,
            AdminPermission.ANALYTICS_VIEW.key,
            AdminPermission.USERS_VIEW.key,
            AdminPermission.USERS_SEARCH.key,
            AdminPermission.USERS_SUSPEND.key,
            AdminPermission.USERS_RESTORE.key,
            AdminPermission.USERS_REPORTS.key,
            AdminPermission.CONTENT_VIEW.key,
            AdminPermission.CONTENT_MODERATE.key,
            AdminPermission.CONTENT_REMOVE.key,
            AdminPermission.CONTENT_STORIES_REELS.key,
            AdminPermission.COMMUNITIES_VIEW.key,
            AdminPermission.COMMUNITIES_MODERATE.key,
            AdminPermission.COMMUNITIES_REPORTS.key,
            AdminPermission.SUBSCRIPTIONS_VIEW.key,
            AdminPermission.SUBSCRIPTIONS_TRANSACTIONS.key,
            AdminPermission.SUBSCRIPTIONS_SUPPORT.key,
            AdminPermission.REDEEM_CODES_MANAGE.key,
            AdminPermission.AI_VIEW.key,
            AdminPermission.AI_SETTINGS.key,
            AdminPermission.AI_METRICS.key,
            AdminPermission.TEAM_VIEW.key,
            AdminPermission.TEAM_INVITE.key,
            AdminPermission.TEAM_EDIT_ROLES.key,
            AdminPermission.TEAM_ASSIGN_PERMS.key,
            AdminPermission.TEAM_REVOKE.key,
            AdminPermission.SYSTEM_HEALTH.key,
            AdminPermission.AUDIT_LOGS.key,
            AdminPermission.ANNOUNCEMENTS_SEND.key
        ),
        privilegeRank = 80
    ),
    ADMIN(
        id = "ADMIN",
        title = "Admin",
        summary = "Access strictly limited to assigned operational modules",
        defaultPermissions = setOf(
            AdminPermission.DASHBOARD_VIEW.key,
            AdminPermission.ANALYTICS_VIEW.key,
            AdminPermission.USERS_VIEW.key,
            AdminPermission.USERS_SEARCH.key,
            AdminPermission.CONTENT_VIEW.key,
            AdminPermission.CONTENT_MODERATE.key,
            AdminPermission.COMMUNITIES_VIEW.key,
            AdminPermission.AI_VIEW.key,
            AdminPermission.AI_METRICS.key
        ),
        privilegeRank = 60
    ),
    DEVELOPER(
        id = "DEVELOPER",
        title = "Developer",
        summary = "Backend health diagnostics, feature rollouts, AI simulation parameters, and audit logs",
        defaultPermissions = setOf(
            AdminPermission.DASHBOARD_VIEW.key,
            AdminPermission.ANALYTICS_VIEW.key,
            AdminPermission.AI_VIEW.key,
            AdminPermission.AI_SETTINGS.key,
            AdminPermission.AI_METRICS.key,
            AdminPermission.SYSTEM_HEALTH.key,
            AdminPermission.AUDIT_LOGS.key,
            AdminPermission.SYSTEM_SETTINGS.key
        ),
        privilegeRank = 50
    ),
    MODERATOR(
        id = "MODERATOR",
        title = "Moderator",
        summary = "Content moderation, user reports, and assigned community safety controls",
        defaultPermissions = setOf(
            AdminPermission.DASHBOARD_VIEW.key,
            AdminPermission.USERS_VIEW.key,
            AdminPermission.USERS_SEARCH.key,
            AdminPermission.USERS_REPORTS.key,
            AdminPermission.CONTENT_VIEW.key,
            AdminPermission.CONTENT_MODERATE.key,
            AdminPermission.CONTENT_REMOVE.key,
            AdminPermission.CONTENT_STORIES_REELS.key,
            AdminPermission.COMMUNITIES_VIEW.key,
            AdminPermission.COMMUNITIES_MODERATE.key,
            AdminPermission.COMMUNITIES_REPORTS.key
        ),
        privilegeRank = 40
    ),
    SUPPORT(
        id = "SUPPORT",
        title = "Support Manager",
        summary = "Customer support tools, user lookups, and subscription support cases only",
        defaultPermissions = setOf(
            AdminPermission.DASHBOARD_VIEW.key,
            AdminPermission.USERS_VIEW.key,
            AdminPermission.USERS_SEARCH.key,
            AdminPermission.USERS_REPORTS.key,
            AdminPermission.SUBSCRIPTIONS_VIEW.key,
            AdminPermission.SUBSCRIPTIONS_SUPPORT.key
        ),
        privilegeRank = 35
    ),
    ANALYTICS_MANAGER(
        id = "ANALYTICS_MANAGER",
        title = "Analytics Manager",
        summary = "Read-only platform statistics, creator analytics, AI metrics, and subscription summaries",
        defaultPermissions = setOf(
            AdminPermission.DASHBOARD_VIEW.key,
            AdminPermission.ANALYTICS_VIEW.key,
            AdminPermission.AI_METRICS.key,
            AdminPermission.SUBSCRIPTIONS_VIEW.key,
            AdminPermission.SYSTEM_HEALTH.key
        ),
        privilegeRank = 35
    ),
    CUSTOM(
        id = "CUSTOM",
        title = "Custom Role",
        summary = "Individually selected granular permissions per category",
        defaultPermissions = setOf(AdminPermission.DASHBOARD_VIEW.key),
        privilegeRank = 20
    );

    companion object {
        val ALL_PERMISSIONS: List<Pair<String, String>> =
            AdminPermission.entries.map { it.key to it.label }

        fun fromId(raw: String?): AdminRolePreset {
            val norm = raw?.trim()?.uppercase().orEmpty()
            return when (norm) {
                "CEO", "FOUNDER_CEO" -> CEO
                "SUPER_ADMIN", "CTO" -> SUPER_ADMIN
                "ADMIN", "TEAM_ADMIN", "CONTENT_MANAGER", "MARKETING_MANAGER" -> ADMIN
                "DEVELOPER", "ENGINEER" -> DEVELOPER
                "MODERATOR", "COMMUNITY_MANAGER" -> MODERATOR
                "SUPPORT", "SUPPORT_MANAGER" -> SUPPORT
                "ANALYTICS_MANAGER", "ANALYST" -> ANALYTICS_MANAGER
                "CUSTOM" -> CUSTOM
                else -> CUSTOM
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AdminTeamMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val username: String = "",
    val rolePreset: String = "ADMIN",
    val roleId: String = "ADMIN",
    val roleTitle: String = "Admin",
    val customRole: Boolean = false,
    val customRoleName: String = "",
    val permissions: List<String> = emptyList(),
    val active: Boolean = true,
    val status: String = "INVITED", // INVITED, ACTIVE, SUSPENDED, REVOKED
    val invitedByUid: String = "",
    val invitedByEmail: String = "",
    val invitedAtEpochMs: Long = 0L,
    val acceptedAtEpochMs: Long = 0L,
    val lastLoginEpochMs: Long = 0L,
    val revokedAtEpochMs: Long = 0L,
    val revokedByEmail: String = "",
    val emailDeliveryStatus: String = "",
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
