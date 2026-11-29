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
    val role: String = "SUPER_ADMIN",
    val active: Boolean = false,
    val issuedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isValidAt(nowMs: Long = System.currentTimeMillis()): Boolean =
        active && expiresAtEpochMs > nowMs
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
    val username: String = "",
    val displayName: String = "",
    val subscriptionTier: String = "FREE",
    val isPremium: Boolean = false,
    val sandboxUnlimited: Boolean = false,
    val followerCount: Long = 0L,
    val reportedCount: Int = 0,
    val suspended: Boolean = false,
    val suspensionReason: String = "",
    val activeProfileId: String = "primary"
)
