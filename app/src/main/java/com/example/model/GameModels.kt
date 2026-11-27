package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "new_creator",
    val displayName: String = "New Creator",
    val bio: String = "Starting my creator journey from 0 followers.",
    val website: String = "",
    val category: String = "Digital Creator",
    val avatarPreset: String = "preset_studio",
    val profileTheme: String = "SUNSET",
    val profileLayout: String = "GRID",
    val darkMode: Boolean = true,
    val followerCount: Long = 0L,
    val purchasedFollowers: Long = 0L,
    val followingCount: Long = 0L,
    val coins: Long = 0L,
    val reputation: Long = 10L,
    val sandboxUnlimited: Boolean = false,
    val verifiedBadge: Boolean = false,
    val creatorBadgeTier: String = "NONE",
    val totalLikes: Long = 0L,
    val totalComments: Long = 0L,
    val totalShares: Long = 0L,
    val totalReach: Long = 0L,
    val totalReelViews: Long = 0L,
    val totalStoryViews: Long = 0L,
    val dailyLoginStreak: Long = 0L,
    val lastLoginDayKey: String = "",
    val followingIds: List<String> = emptyList(),
    val completedTaskIds: List<String> = emptyList(),
    val unlockedMilestoneIds: List<String> = emptyList(),
    val highlights: List<String> = emptyList(),
    val growthHistory: List<Long> = listOf(0L),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaType: String = "PHOTO", // PHOTO or REEL
    val mediaKey: String = "preset_lifestyle",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val location: String = "",
    val taggedUsers: List<String> = emptyList(),
    val audioTrack: String = "",
    val qualityScore: Long = 75L,
    val viralBoost: Boolean = false,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val viewsCount: Long = 0L,
    val avgWatchSeconds: Long = 0L,
    val likedByPlayer: Boolean = false,
    val savedByPlayer: Boolean = false,
    val sponsoredBrand: String = "",
    val sampleComments: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorStory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaType: String = "PHOTO", // PHOTO or VIDEO
    val mediaKey: String = "preset_lifestyle",
    val overlayText: String = "",
    val sticker: String = "",
    val musicTrack: String = "",
    val viewsCount: Long = 0L,
    val reactionsCount: Long = 0L,
    val replies: List<String> = emptyList(),
    val highlightTitle: String = "",
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SimulatedFollower(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarColorHex: String = "#E1306C",
    val avatarInitials: String = "CR",
    val followerCount: Long = 0L,
    val followingCount: Long = 0L,
    val interests: List<String> = emptyList(),
    val personality: String = "Engaged Fan",
    val activityStatus: String = "ACTIVE", // ACTIVE, OCCASIONAL, NIGHT_OWL, POWER_FAN
    val engagementRatePct: Long = 20L,
    val source: String = "ORGANIC", // ORGANIC, SANDBOX
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contactId: String = "",
    val contactName: String = "",
    val contactHandle: String = "",
    val contactRole: String = "FAN", // FAN, FRIEND, INFLUENCER, CELEBRITY, BRAND
    val relationshipLevel: Long = 10L,
    val lastMessage: String = "",
    val unreadCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "PLAYER", // PLAYER or AI
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BrandSponsorship(
    @DocumentId val id: String = "",
    val userId: String = "",
    val brandName: String = "",
    val category: String = "",
    val campaignTitle: String = "",
    val description: String = "",
    val deliverableType: String = "REEL", // PHOTO, REEL, STORY
    val requiredPosts: Long = 1L,
    val completedPosts: Long = 0L,
    val rewardCoins: Long = 0L,
    val reputationBoost: Long = 10L,
    val minFollowers: Long = 0L,
    val minReputation: Long = 0L,
    val deadlineDays: Long = 7L,
    val status: String = "OFFERED", // OFFERED, ACTIVE, COMPLETED, DECLINED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "REWARD", // REWARD, TASK, SPONSORSHIP, MILESTONE, SANDBOX, DAILY
    val amount: Long = 0L,
    val balanceAfter: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "LIKE", // LIKE, COMMENT, FOLLOW, MILESTONE, BRAND, CELEB, VIRAL
    val actorHandle: String = "",
    val message: String = "",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

// Static & UI Domain Models

enum class ContactRole(val label: String) {
    CELEBRITY("Celebrity (Fictional AI)"),
    INFLUENCER("Influencer"),
    BRAND("Brand Rep"),
    FRIEND("Friend"),
    FAN("Fan")
}

data class DirectoryPersona(
    val id: String,
    val name: String,
    val handle: String,
    val role: ContactRole,
    val region: String, // "International", "India", "Community"
    val niche: String,
    val bio: String,
    val simulatedFollowers: Long,
    val simulatedFollowing: Long,
    val avatarColorHex: String,
    val accentColorHex: String,
    val initials: String,
    val personalityPrompt: String,
    val collabMinFollowers: Long,
    val verifiedSimulated: Boolean,
    val samplePostCaption: String,
    val samplePostMediaKey: String,
    val samplePostLikes: Long,
    val sampleStoryText: String,
    val openerMessage: String
)

data class MilestoneDefinition(
    val id: String,
    val requiredFollowers: Long,
    val title: String,
    val badgeTier: String,
    val rewardCoins: Long,
    val unlocks: List<String>
)

data class ChallengeDefinition(
    val id: String,
    val title: String,
    val subtitle: String,
    val rewardCoins: Long,
    val type: String, // "DAILY", "WEEKLY", "SPECIAL", "EVENT"
    val targetValue: Long
)

data class SponsorshipTemplate(
    val id: String,
    val brandName: String,
    val category: String,
    val campaignTitle: String,
    val description: String,
    val deliverableType: String,
    val requiredPosts: Long,
    val rewardCoins: Long,
    val reputationBoost: Long,
    val minFollowers: Long,
    val minReputation: Long,
    val deadlineDays: Long
)

data class TrendingAudio(
    val id: String,
    val title: String,
    val artist: String,
    val viralBonusPct: Int,
    val tag: String
)

data class FollowerPurchaseQuote(
    val currentFollowers: Long,
    val requestedFollowers: Long,
    val pricePerFollower: Long,
    val totalCost: Long,
    val remainingCoins: Long,
    val canAfford: Boolean,
    val unlimitedMode: Boolean
)
