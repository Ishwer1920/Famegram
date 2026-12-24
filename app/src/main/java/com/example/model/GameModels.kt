package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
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
    val coverBannerPreset: String = "preset_travel",
    val profileTheme: String = "SUNSET",
    val profileLayout: String = "GRID",
    val darkMode: Boolean = true,
    val privateAccount: Boolean = false,
    val followerCount: Long = 0L,
    val purchasedFollowers: Long = 0L,
    val followingCount: Long = 0L,
    val coins: Long = 0L,
    val reputation: Long = 10L,
    // Sandbox Monthly Membership (₹99 INR / month — strictly separate from Basic/Pro/Max)
    val sandboxUnlimited: Boolean = false,
    val sandboxPurchaseState: String = "NONE", // NONE, PENDING_VERIFICATION, VERIFIED, ERROR
    val sandboxSubscriptionStatus: String = "NONE", // NONE, PENDING_VERIFICATION, ACTIVE, GRACE_PERIOD, CANCELLED, EXPIRED
    val sandboxSource: String = "NONE", // NONE, PLAY_SUBSCRIPTION, ACCESS_CODE
    val sandboxExpiresAtEpochMs: Long = 0L, // 0 = dev lifetime override when sandboxUnlimited == true
    val sandboxAutoRenewing: Boolean = false,
    val sandboxPurchaseToken: String = "",
    // FameGram Premium Monthly Membership (Basic ₹599 / Pro ₹999 / Max ₹1,999 — 1 month ONLY)
    val subscriptionTier: String = "FREE", // FREE, BASIC, PRO, MAX
    @field:PropertyName("isPremium") @get:PropertyName("isPremium") val isPremium: Boolean = false,
    val premiumPurchaseState: String = "NONE", // NONE, PENDING_VERIFICATION, VERIFIED, ERROR
    val premiumSubscriptionStatus: String = "NONE", // NONE, PENDING_VERIFICATION, ACTIVE, GRACE_PERIOD, CANCELLED, EXPIRED
    val premiumSource: String = "NONE", // NONE, PLAY_SUBSCRIPTION, ACCESS_CODE
    val premiumExpiresAtEpochMs: Long = 0L, // 0 = dev lifetime override when isPremium == true
    val premiumAutoRenewing: Boolean = false,
    val premiumPurchaseToken: String = "",
    // Multi-Step Onboarding & Voluntary Profile Metadata (Phases 2, 3, 11)
    val onboardingCompleted: Boolean = false,
    val onboardingStep: Long = 0L, // 0..5 persisted so interrupted onboarding resumes cleanly
    val dateOfBirth: String = "", // YYYY-MM-DD (voluntary age eligibility check)
    val genderOptional: String = "", // Optional voluntary profile field
    val countryRegion: String = "India",
    val interests: List<String> = emptyList(),
    val contentPreferences: List<String> = emptyList(),
    // Transparent User-Controlled Discovery Preferences (Phase 11)
    val discoveryCreatorPreference: String = "ALL", // ALL, WOMEN, MEN
    val discoveryPriorityTags: List<String> = emptyList(),
    val prioritizeCelebrities: Boolean = false,
    val prioritizeNewCreators: Boolean = false,
    // Premium Promo Frequency Cap (Phase 3)
    val premiumPromoDismissedCount: Long = 0L,
    val premiumPromoLastShownEpochMs: Long = 0L,
    // Configurable Live & Story Analytics Caps (Phases 13 & 16)
    val liveViewerCap: Long = 100_000_000L,
    val storyTopViewersCount: Int = 35,
    // Real-World Persistent Timeline State
    val lastWorldSyncEpochMs: Long = 0L,
    val worldSpeedMultiplier: Long = 1L,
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
    val quotaDmTimestamps: List<Long> = emptyList(),
    val quotaPostTimestamps: List<Long> = emptyList(),
    val quotaStoryTimestamps: List<Long> = emptyList(),
    val quotaLikeTimestamps: List<Long> = emptyList(),
    val quotaCommentTimestamps: List<Long> = emptyList(),
    val savedDirectoryPostIds: List<String> = emptyList(),
    val blockedAccountIds: List<String> = emptyList(),
    val restrictedAccountIds: List<String> = emptyList(),
    val reportedContentIds: List<String> = emptyList(),
    // Multi-Profile, Cover Photo, Wallet & Discovery State (Phases 1-9)
    val activeProfileId: String = "primary",
    val accountSuspended: Boolean = false,
    val suspensionReason: String = "",
    val coverOffsetY: Float = 0f,
    val purchasedCoins: Long = 0L,
    val totalCoinsEarned: Long = 0L,
    val totalCoinsSpent: Long = 0L,
    val notInterestedIds: List<String> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val joinedCommunityIds: List<String> = emptyList(),
    val closeFriendsIds: List<String> = emptyList(),
    val bioCommunityId: String = "",
    val bioCommunityName: String = "",
    // FameGram 4.0 Animated Profile Frame identity (Pro = 3 frames, Max = 12 frames + custom controls)
    val equippedProfileFrameId: String = "",
    val preferredProfileFrameId: String = "",
    val profileFrameColor: String = "",
    val profileFrameAnimationSpeed: Float = 1.0f,
    val profileFrameAnimationIntensity: Float = 1.0f,
    val profileFrameUpdatedAt: Long = 0L,
    // FameGram 5.5 Authoritative Sandbox Daily Quota Tracking (resets at local midnight)
    val sandboxQuotaDayKey: String = "",
    val sandboxAttemptsUsedToday: Int = 0,
    val sandboxFollowersTodayCount: Long = 0L,
    val sandboxGeneratedFollowersTotal: Long = 0L,
    // Celebrity Star Mode identity & Basic 48h one-time trial tracking
    val isCelebrityProfile: Boolean = false,
    val celebrityPersonaId: String = "",
    val celebrityTrialStartedAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Independent creator profile slot stored under `/users/{uid}/profiles/{profileId}` (Phase 5).
 * Multiple profiles share one authenticated Google account UID while preserving separate
 * identity, handle, avatar, bio, interests, stats, and preferences.
 */
@Keep
@IgnoreExtraProperties
data class CreatorProfileSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "new_creator",
    val displayName: String = "New Creator",
    val bio: String = "Starting my creator journey from 0 followers.",
    val website: String = "",
    val category: String = "Digital Creator",
    val avatarPreset: String = "preset_studio",
    val coverBannerPreset: String = "preset_travel",
    val profileTheme: String = "SUNSET",
    val profileLayout: String = "GRID",
    val privateAccount: Boolean = false,
    val interests: List<String> = emptyList(),
    val contentPreferences: List<String> = emptyList(),
    val followerCount: Long = 0L,
    val followingCount: Long = 0L,
    val coins: Long = 0L,
    val reputation: Long = 10L,
    val totalLikes: Long = 0L,
    val totalComments: Long = 0L,
    val totalShares: Long = 0L,
    val totalReach: Long = 0L,
    val verifiedBadge: Boolean = false,
    val creatorBadgeTier: String = "NONE",
    val isPrimary: Boolean = false,
    // Strictly isolated per-profile social & analytics state (Priority 1 Multi-Account Isolation)
    val purchasedFollowers: Long = 0L,
    val totalReelViews: Long = 0L,
    val totalStoryViews: Long = 0L,
    val totalCoinsEarned: Long = 0L,
    val totalCoinsSpent: Long = 0L,
    val dailyLoginStreak: Long = 0L,
    val lastLoginDayKey: String = "",
    val followingIds: List<String> = emptyList(),
    val closeFriendsIds: List<String> = emptyList(),
    val savedDirectoryPostIds: List<String> = emptyList(),
    val blockedAccountIds: List<String> = emptyList(),
    val restrictedAccountIds: List<String> = emptyList(),
    val reportedContentIds: List<String> = emptyList(),
    val notInterestedIds: List<String> = emptyList(),
    val completedTaskIds: List<String> = emptyList(),
    val unlockedMilestoneIds: List<String> = emptyList(),
    val highlights: List<String> = emptyList(),
    val growthHistory: List<Long> = listOf(0L),
    val joinedCommunityIds: List<String> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val bioCommunityId: String = "",
    val bioCommunityName: String = "",
    val equippedProfileFrameId: String = "",
    val preferredProfileFrameId: String = "",
    val profileFrameColor: String = "",
    val profileFrameAnimationSpeed: Float = 1.0f,
    val profileFrameAnimationIntensity: Float = 1.0f,
    val profileFrameUpdatedAt: Long = 0L,
    val isCelebrityProfile: Boolean = false,
    val celebrityPersonaId: String = "",
    val celebrityTrialStartedAtEpochMs: Long = 0L,
    val createdAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Public-safe global discovery record stored at `/public_profiles/{profileId}`.
 * Never stores email, UID, private settings, coins, or billing details.
 */
@Keep
@IgnoreExtraProperties
data class PublicProfileRecord(
    @DocumentId val profileId: String = "",
    val ownerUserId: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val displayName: String = "",
    val displayNameLower: String = "",
    val bio: String = "",
    val category: String = "Digital Creator",
    val avatarPreset: String = "preset_studio",
    val coverBannerPreset: String = "preset_travel",
    val followerCount: Long = 0L,
    val followingCount: Long = 0L,
    val verifiedBadge: Boolean = false,
    val creatorBadgeTier: String = "NONE",
    val privateAccount: Boolean = false,
    val bioCommunityId: String = "",
    val bioCommunityName: String = "",
    val equippedProfileFrameId: String = "",
    val profileFrameColor: String = "",
    val profileFrameAnimationSpeed: Float = 1.0f,
    val profileFrameAnimationIntensity: Float = 1.0f,
    val isCelebrityProfile: Boolean = false,
    val celebrityPersonaId: String = "",
    val updatedAtEpochMs: Long = 0L
)

/**
 * Creator verification (Blue Tick) application stored at `/verificationApplications/{id}`.
 */
@Keep
@IgnoreExtraProperties
data class VerificationApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val username: String = "",
    val displayName: String = "",
    val category: String = "",
    val followerCountAtApply: Long = 0L,
    val tierLabel: String = "",
    val approvalChancePercent: Int = 0,
    val knownAsNote: String = "",
    val proofLink: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED, GIFTED
    val statusReason: String = "",
    val isGiftGrant: Boolean = false,
    val appliedAtEpochMs: Long = 0L,
    val reviewedAtEpochMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class CreatorPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val mediaType: String = "PHOTO", // PHOTO, VIDEO, or REEL
    val mediaKey: String = "preset_lifestyle",
    val mediaKeys: List<String> = emptyList(), // Multi-image carousel support
    val videoUrl: String = "",
    val caption: String = "",
    val altText: String = "",
    val audience: String = "PUBLIC", // PUBLIC, FOLLOWERS, CLOSE_FRIENDS
    val filterPreset: String = "ORIGINAL", // ORIGINAL, NOIR, WARM, CINEMA, FADE
    val brightnessAdj: Double = 0.0,
    val contrastAdj: Double = 1.0,
    val saturationAdj: Double = 1.0,
    val trimStartSec: Long = 0L,
    val trimEndSec: Long = 30L,
    val scheduledForEpochMs: Long = 0L,
    val status: String = "PUBLISHED", // PUBLISHED, SCHEDULED
    val hashtags: List<String> = emptyList(),
    val location: String = "",
    val taggedUsers: List<String> = emptyList(),
    val audioTrack: String = "",
    val qualityScore: Long = 75L,
    val viralBoost: Boolean = false,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val savesCount: Long = 0L,
    val viewsCount: Long = 0L,
    val avgWatchSeconds: Long = 0L,
    val completionRatePct: Long = 0L,
    val likedByPlayer: Boolean = false,
    val savedByPlayer: Boolean = false,
    val commentsHidden: Boolean = false,
    val sponsoredBrand: String = "",
    val sampleComments: List<String> = emptyList(),
    // Persistent Multi-Day Gradual Engagement Targets (WorldClockEngine)
    val targetLikes: Long = 0L,
    val targetComments: Long = 0L,
    val targetShares: Long = 0L,
    val targetViews: Long = 0L,
    val targetFollowers: Long = 0L,
    val publishedEpochMs: Long = 0L,
    val lastSimulatedEpochMs: Long = 0L,
    // Paid Collaborator System & Collab ID Cross-Profile Attribution + Audio Preservation
    val authorHandle: String = "",
    val authorDisplayName: String = "",
    val collaboratorProfileId: String = "",
    val collaboratorHandle: String = "",
    val collaboratorDisplayName: String = "",
    val collaboratorAvatarHex: String = "#DF2C83",
    val collaboratorStatus: String = "NONE", // NONE, PENDING, ACCEPTED, REJECTED
    val keepOriginalAudio: Boolean = true,
    val promotedCommunityId: String = "",
    val promotedCommunityName: String = "",
    val promotedProfileId: String = "",
    val promotedProfileHandle: String = "",
    val promotedProfileDisplayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorStory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val mediaType: String = "PHOTO", // PHOTO or VIDEO
    val mediaKey: String = "preset_lifestyle",
    val videoUrl: String = "",
    val overlayText: String = "",
    val sticker: String = "",
    val musicTrack: String = "",
    val mentions: List<String> = emptyList(),
    val location: String = "",
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val pollVotes: List<Long> = emptyList(),
    val pollVoterHandles: List<String> = emptyList(),
    val questionPrompt: String = "",
    val countdownTitle: String = "",
    val countdownEpochMs: Long = 0L,
    val countdownTimezone: String = "",
    val linkUrl: String = "",
    val audience: String = "PUBLIC",
    val archived: Boolean = false,
    val keepOriginalAudio: Boolean = true,
    val collaboratorProfileId: String = "",
    val collaboratorHandle: String = "",
    val collaboratorDisplayName: String = "",
    val collaboratorStatus: String = "NONE",
    val promotedCommunityId: String = "",
    val promotedCommunityName: String = "",
    val promotedProfileId: String = "",
    val promotedProfileHandle: String = "",
    val promotedProfileDisplayName: String = "",
    val canvasElementsJson: String = "",
    val viewsCount: Long = 0L,
    val reactionsCount: Long = 0L,
    val viewers: List<String> = emptyList(),
    val replies: List<String> = emptyList(),
    val highlightTitle: String = "",
    val expiresAtEpochMs: Long = 0L,
    // Persistent Gradual Story Targets (24h lifecycle)
    val targetViews: Long = 0L,
    val targetReactions: Long = 0L,
    val targetFollowers: Long = 0L,
    val publishedEpochMs: Long = 0L,
    val lastSimulatedEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveStreamSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val hostUsername: String = "",
    val hostDisplayName: String = "",
    val hostAvatarKey: String = "preset_studio",
    val title: String = "",
    val category: String = "Just Chatting",
    val audience: String = "PUBLIC",
    val coverMediaKey: String = "preset_studio",
    val status: String = "LIVE", // SETUP, LIVE, ENDED
    val cameraEnabled: Boolean = true,
    val micEnabled: Boolean = true,
    val usingFrontCamera: Boolean = true,
    val viewerCount: Long = 0L,
    val simulatedViewerCount: Long = 0L,
    val likeCount: Long = 0L,
    val guestRequestCount: Long = 0L,
    val guestHandles: List<String> = emptyList(),
    val mutedHandles: List<String> = emptyList(),
    val slowChatEnabled: Boolean = false,
    val transportMode: String = "CAMERA_AND_SIGNALING_READY",
    val signalingOffer: String = "",
    val startedAtEpochMs: Long = 0L,
    val endedAtEpochMs: Long = 0L,
    // FameGram 5.0 Live Experience 3.0 summary & idempotent settlement fields
    val durationSeconds: Long = 0L,
    val uniqueViewers: Long = 0L,
    val peakConcurrentViewers: Long = 0L,
    val avgConcurrentViewers: Long = 0L,
    val totalComments: Long = 0L,
    val newFollowersGained: Long = 0L,
    val newCommunityMembersGained: Long = 0L,
    val simulatedGiftsCount: Long = 0L,
    val simulatedGiftCoins: Long = 0L,
    val confirmedRevenueCoins: Long = 0L,
    val retentionPct: Int = 0,
    val linkedCommunityId: String = "",
    val linkedCommunityName: String = "",
    val revenueSettled: Boolean = false,
    val settlementKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderHandle: String = "",
    val senderName: String = "",
    val avatarColorHex: String = "#F5C97B",
    val text: String = "",
    val messageType: String = "CHAT", // CHAT, JOIN, REACTION, GIFT, SYSTEM
    val isSimulatedAccount: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val peerId: String = "",
    val peerName: String = "",
    val peerHandle: String = "",
    val peerAvatarHex: String = "#8B5CF6",
    val callType: String = "VIDEO", // VOICE, VIDEO
    val direction: String = "OUTGOING", // OUTGOING, INCOMING
    val status: String = "RINGING", // RINGING, CONNECTING, CONNECTED, RECONNECTING, ENDED, MISSED, DECLINED
    val durationSeconds: Long = 0L,
    val sdpOffer: String = "",
    val sdpAnswer: String = "",
    val transportMode: String = "CAMERA_AND_SIGNALING_READY",
    val isSimulatedPeer: Boolean = true,
    val startedAtEpochMs: Long = 0L,
    val endedAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupChatThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val name: String = "",
    val avatarColorHex: String = "#8B5CF6",
    val adminUserId: String = "",
    val memberIds: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val lastMessage: String = "",
    val unreadCount: Long = 0L,
    val notificationsMuted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SimulatedFollower(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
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
    val profileId: String = "",
    val contactId: String = "",
    val contactName: String = "",
    val contactHandle: String = "",
    val contactRole: String = "FAN", // STRANGER, REGULAR_FOLLOWER, FAN, FRIEND, BEST_FRIEND, INFLUENCER, RIVAL, BRAND, CELEBRITY, VIP, ADMIN
    val relationshipLevel: Long = 10L,
    val lastMessage: String = "",
    val unreadCount: Long = 0L,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    @field:PropertyName("isRequest") @get:PropertyName("isRequest") val isRequest: Boolean = false,
    val memorySummary: String = "",
    // Per-Conversation Moderation State (Phase 9 — strictly isolated per thread)
    val warningCount: Long = 0L,
    val moderationBlocked: Boolean = false,
    val moderationBlockedReason: String = "",
    val appealStatus: String = "NONE", // NONE, SUBMITTED, APPROVED, REJECTED
    val appealMessage: String = "",
    val lastViolationEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationAppeal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val contactId: String = "",
    val contactName: String = "",
    val warningCountAtBlock: Long = 3L,
    val blockReason: String = "",
    val userExplanation: String = "",
    val status: String = "SUBMITTED", // SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED
    val reviewNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "PLAYER", // PLAYER or AI
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "TEXT", // TEXT, IMAGE, VIDEO, VOICE, SHARED_POST, SHARED_REEL, SHARED_PROFILE, STORY_REPLY, LIVE_INVITE, CALL_INVITE
    val mediaUri: String = "",
    val voiceDurationSec: Long = 0L,
    val replyToText: String = "",
    val reaction: String = "",
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val readReceipt: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BrandSponsorship(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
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
data class CollaborationInvite(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val partnerId: String = "",
    val partnerName: String = "",
    val partnerHandle: String = "",
    val partnerRole: String = "INFLUENCER",
    val collabType: String = "JOINT_REEL", // JOINT_POST, JOINT_REEL, VIP_EVENT, AWARD_CEREMONY, BRAND_LAUNCH
    val title: String = "",
    val description: String = "",
    val rewardCoins: Long = 250L,
    val followerBoost: Long = 1_500L,
    val reputationBoost: Long = 12L,
    val minFollowers: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val status: String = "INVITED", // INVITED, NEGOTIATING, ACCEPTED, COMPLETED, REJECTED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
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
    val eventId: String = "",
    val type: String = "LIKE", // LIKE, COMMENT, FOLLOW, REEL, STORY, DM, CALL, LIVE, COLLAB, MILESTONE, BRAND, CELEB, VIRAL, SYSTEM
    val title: String = "",
    val actorHandle: String = "",
    val senderId: String = "",
    val message: String = "",
    val relatedPostId: String = "",
    val relatedConversationId: String = "",
    val relatedProfileId: String = "",
    val deepLinkDestination: String = "", // notifications, home, reels, chat:<id>, profile:<id>, story:<id>, live:<id>, call:<id>, collaborations, dashboard, premium, wallet, communities
    val deliveryStatus: String = "BACKEND_CREATED", // BACKEND_CREATED, PENDING, FCM_ACCEPTED, FCM_FAILED, DISPLAYED, OPENED, DELIVERED, SUPPRESSED
    val priority: String = "NORMAL", // NORMAL, IMPORTANT, URGENT
    val expiresAtEpochMs: Long = 0L,
    val fcmErrorSummary: String = "",
    val recipientProfileId: String = "",
    val groupedCount: Long = 1L,
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationPreferences(
    @DocumentId val id: String = "notifications",
    val userId: String = "",
    val pushMasterEnabled: Boolean = true,
    val inAppBannersEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartHour: Int = 23,
    val quietHoursEndHour: Int = 7,
    val timezoneId: String = "",
    val hideLockScreenPreview: Boolean = false,
    val groupNotifications: Boolean = true,
    val permissionOnboardingSeen: Boolean = false,
    // Granular category toggles (18 categories matching Phase 12.10)
    val newFollowers: Boolean = true,
    val postLikes: Boolean = true,
    val comments: Boolean = true,
    val postShares: Boolean = true,
    val postSaves: Boolean = false,
    val reelEngagement: Boolean = true,
    val storyActivity: Boolean = true,
    val directMessages: Boolean = true,
    val aiMessages: Boolean = true,
    val callsEnabled: Boolean = true,
    val liveStreamsEnabled: Boolean = true,
    val collaborations: Boolean = true,
    val brandOpportunities: Boolean = true,
    val creatorMilestones: Boolean = true,
    val dailyRewards: Boolean = true,
    val events: Boolean = true,
    val adminAnnouncements: Boolean = true,
    val importantAccountUpdates: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Static & UI Domain Models

enum class ContactRole(val label: String) {
    STRANGER("New Creator"),
    REGULAR_FOLLOWER("Follower"),
    FAN("Loyal Fan"),
    FRIEND("Friend"),
    BEST_FRIEND("Best Friend"),
    INFLUENCER("Influencer"),
    RIVAL("Rival Creator"),
    BRAND("Brand Manager"),
    CELEBRITY("Celebrity (Fictional AI)"),
    VIP("VIP Personality"),
    ADMIN("FameGram Admin AI")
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
    val openerMessage: String,
    val sampleVideoUrl: String = "",
    val interests: List<String> = listOf(niche, "Creator Culture", "Trending Reels"),
    val communicationStyle: String = "Expressive, engaging, and natural ${role.label.lowercase()} tone",
    val category: String = niche,
    val country: String = if (region == "India") "India" else "Global",
    val creatorGender: String = "UNSPECIFIED", // Voluntary simulated metadata: WOMEN, MEN, UNSPECIFIED
    val imageSource: String = "FameGram Original Vector Monogram & Studio Preset",
    val imageLicense: String = "Original In-App Asset (FameGram Simulation)",
    val publicProfileLink: String = "",
    val lastVerifiedDate: String = "2026-11"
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
