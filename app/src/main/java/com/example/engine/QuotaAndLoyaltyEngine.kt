package com.example.engine

import com.example.model.CreatorProfileSlot
import com.example.model.PlayerProfile

object QuotaConfig {
    const val DM_LIMIT_PER_24H = 20
    const val POST_LIMIT_PER_24H = 3
    const val STORY_LIMIT_PER_24H = 5
    const val LIKE_LIMIT_PER_24H = 100
    const val COMMENT_LIMIT_PER_24H = 30
    const val ROLLING_WINDOW_MS = 24L * 60L * 60L * 1000L
}

enum class QuotaAction(
    val displayName: String,
    val freeDailyLimit: Int,
    val profileFieldKey: String
) {
    DIRECT_MESSAGE("Direct & AI Messages", QuotaConfig.DM_LIMIT_PER_24H, "quotaDmTimestamps"),
    POST("Photo & Video Posts / Reels", QuotaConfig.POST_LIMIT_PER_24H, "quotaPostTimestamps"),
    STORY("24-Hour Stories", QuotaConfig.STORY_LIMIT_PER_24H, "quotaStoryTimestamps"),
    LIKE("Post Likes", QuotaConfig.LIKE_LIMIT_PER_24H, "quotaLikeTimestamps"),
    COMMENT("Post Comments", QuotaConfig.COMMENT_LIMIT_PER_24H, "quotaCommentTimestamps")
}

/**
 * Monthly FameGram Premium tiers (Phases 4 & 7).
 * IMPORTANT: Every Premium plan is valid for ONE MONTH ONLY (no yearly subscriptions).
 * Sandbox (₹99 / month) is NEVER included in Basic, Pro, or Max.
 */
enum class SubscriptionTier(
    val id: String,
    val displayName: String,
    val monthlyPriceInr: Int,
    val priceDisplay: String,
    val productId: String,
    val tagline: String,
    val badgeLabel: String
) {
    FREE(
        id = "FREE",
        displayName = "Free",
        monthlyPriceInr = 0,
        priceDisplay = "₹0 / month",
        productId = "",
        tagline = "Core creator experience with daily allowances",
        badgeLabel = "FREE"
    ),
    BASIC(
        id = "BASIC",
        displayName = "Basic",
        monthlyPriceInr = 599,
        priceDisplay = "₹599 / month",
        productId = "famegram_basic_monthly",
        tagline = "Increased posts, Stories, AI chats & discovery controls",
        badgeLabel = "BASIC"
    ),
    PRO(
        id = "PRO",
        displayName = "Pro",
        monthlyPriceInr = 999,
        priceDisplay = "₹999 / month",
        productId = "famegram_pro_monthly",
        tagline = "Advanced analytics, higher quotas & creator tools",
        badgeLabel = "PRO"
    ),
    MAX(
        id = "MAX",
        displayName = "Max",
        monthlyPriceInr = 1999,
        priceDisplay = "₹1,999 / month",
        productId = "famegram_max_monthly",
        tagline = "Highest allowances, priority collabs & full discovery controls",
        badgeLabel = "MAX"
    );

    companion object {
        fun fromId(raw: String?): SubscriptionTier =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: FREE

        fun fromProductId(productId: String): SubscriptionTier? =
            entries.firstOrNull { it.productId.isNotEmpty() && it.productId == productId }
                ?: if (productId == QuotaAndLoyaltyEngine.PREMIUM_PRODUCT_ID) MAX else null
    }
}

/**
 * Central configurable Entitlement Matrix (Phase 7).
 * All limits are transparent, configurable, and enforced per active tier.
 */
data class TierEntitlements(
    val tier: SubscriptionTier,
    val dailyPostsLimit: Int,
    val dailyReelsLimit: Int,
    val dailyStoriesLimit: Int,
    val dailyDmLimit: Int,
    val dailyAiInteractionsLimit: Int,
    val dailyLikesLimit: Int,
    val dailyCommentsLimit: Int,
    val analyticsLevel: String,
    val discoveryPreferencesLevel: String,
    val profileCustomizationLevel: String,
    val creatorToolsLevel: String,
    val supportsAdvancedDiscovery: Boolean,
    val supportsPriorityCollaborations: Boolean,
    val maxProfiles: Int = 1,
    val discoveryBoostMultiplier: Double = 1.0
)

data class QuotaStatus(
    val action: QuotaAction,
    val used: Int,
    val limit: Int,
    val remaining: Int,
    val resetInMillis: Long,
    val allowed: Boolean,
    val isUnlimited: Boolean,
    val activeTier: SubscriptionTier = SubscriptionTier.FREE
)

enum class RelationshipTier(
    val title: String,
    val minScore: Long,
    val badgeHex: String,
    val description: String
) {
    STRANGER("Stranger", 0L, "#9CA3AF", "Polite first impressions & casual creator replies."),
    ACQUAINTANCE("Acquaintance", 15L, "#38BDF8", "Remembers your handle & reacts warmly."),
    FRIEND("Friend", 35L, "#34D399", "Shares candid advice & hypes your new drops."),
    CLOSE_FRIEND("Close Friend", 55L, "#F59E0B", "Frequent check-ins & authentic creator banter."),
    BEST_FRIEND("Best Friend", 75L, "#D9733F", "Deep trust, co-planning reels & strong support."),
    INNER_CIRCLE("Inner Circle", 90L, "#F43F5E", "VIP priority collabs, shoutouts & loyalty.")
}

data class AudienceDemographics(
    val ageGroups: List<Pair<String, Int>>,
    val topRegions: List<Pair<String, Int>>,
    val peakActiveHourLabel: String = "8:00 PM – 10:00 PM"
)

data class StoryViewerEntry(
    val handle: String,
    val displayName: String,
    val reactionEmoji: String = "",
    val liked: Boolean = false,
    val viewedAtEpochMs: Long = 0L,
    val avatarColorHex: String = "#D9733F",
    val isOnline: Boolean = false
)

data class StoryDeckPosition(
    val accountIndex: Int,
    val segmentIndex: Int,
    val shouldClose: Boolean
)

object StoryDeckNavigator {
    fun nextSegmentOrAccount(
        segmentCountsPerAccount: List<Int>,
        currentAccount: Int,
        currentSegment: Int
    ): StoryDeckPosition {
        if (segmentCountsPerAccount.isEmpty() || currentAccount !in segmentCountsPerAccount.indices) {
            return StoryDeckPosition(0, 0, shouldClose = true)
        }
        val countInCurrent = segmentCountsPerAccount[currentAccount].coerceAtLeast(1)
        if (currentSegment + 1 < countInCurrent) {
            return StoryDeckPosition(currentAccount, currentSegment + 1, shouldClose = false)
        }
        if (currentAccount + 1 < segmentCountsPerAccount.size) {
            return StoryDeckPosition(currentAccount + 1, 0, shouldClose = false)
        }
        return StoryDeckPosition(currentAccount, currentSegment, shouldClose = true)
    }

    fun previousSegmentOrAccount(
        segmentCountsPerAccount: List<Int>,
        currentAccount: Int,
        currentSegment: Int
    ): StoryDeckPosition {
        if (segmentCountsPerAccount.isEmpty() || currentAccount !in segmentCountsPerAccount.indices) {
            return StoryDeckPosition(0, 0, shouldClose = true)
        }
        if (currentSegment > 0) {
            return StoryDeckPosition(currentAccount, currentSegment - 1, shouldClose = false)
        }
        if (currentAccount > 0) {
            val prevCount = segmentCountsPerAccount[currentAccount - 1].coerceAtLeast(1)
            return StoryDeckPosition(currentAccount - 1, prevCount - 1, shouldClose = false)
        }
        return StoryDeckPosition(0, 0, shouldClose = false)
    }

    fun nextAccount(totalAccounts: Int, currentAccount: Int): StoryDeckPosition {
        if (currentAccount + 1 < totalAccounts) {
            return StoryDeckPosition(currentAccount + 1, 0, shouldClose = false)
        }
        return StoryDeckPosition(currentAccount.coerceAtLeast(0), 0, shouldClose = true)
    }

    fun previousAccount(totalAccounts: Int, currentAccount: Int): StoryDeckPosition {
        if (totalAccounts <= 0) return StoryDeckPosition(0, 0, shouldClose = true)
        return StoryDeckPosition((currentAccount - 1).coerceAtLeast(0), 0, shouldClose = false)
    }
}

enum class AccessCodeGrant(
    val label: String,
    val grantedTier: SubscriptionTier?,
    val grantsSandbox: Boolean,
    val durationDays: Long
) {
    LIFETIME_ALL("Developer QA Override (Max + Sandbox)", SubscriptionTier.MAX, true, 0L),
    BASIC_ONE_MONTH("FameGram Basic (1 Month)", SubscriptionTier.BASIC, false, 30L),
    PRO_ONE_MONTH("FameGram Pro (1 Month)", SubscriptionTier.PRO, false, 30L),
    MAX_ONE_MONTH("FameGram Max (1 Month)", SubscriptionTier.MAX, false, 30L),
    PREMIUM_ONE_MONTH("FameGram Max (1 Month)", SubscriptionTier.MAX, false, 30L),
    SANDBOX_ONE_MONTH("FameGram Sandbox (1 Month)", null, true, 30L),
    SANDBOX_ONE_YEAR("FameGram Sandbox (1 Year)", null, true, 365L)
}

sealed interface AccessCodeValidationResult {
    data class UnlockedDev(val grant: AccessCodeGrant) : AccessCodeValidationResult
    data object RequiresBackendValidation : AccessCodeValidationResult
    data class Invalid(val message: String) : AccessCodeValidationResult
}

sealed interface PremiumAccessCodeResult {
    data object UnlockedDev : PremiumAccessCodeResult
    data object RequiresBackendValidation : PremiumAccessCodeResult
    data class Invalid(val message: String) : PremiumAccessCodeResult
}

object QuotaAndLoyaltyEngine {

    const val ROLLING_WINDOW_MS = QuotaConfig.ROLLING_WINDOW_MS
    const val PREMIUM_SUBSCRIPTION_DURATION_MS = 30L * 24L * 60L * 60L * 1000L
    const val SANDBOX_ONE_MONTH_DURATION_MS = 30L * 24L * 60L * 60L * 1000L
    const val SANDBOX_ONE_YEAR_DURATION_MS = 365L * 24L * 60L * 60L * 1000L

    // 3 Monthly Premium Plan Product IDs (1 MONTH ONLY)
    const val BASIC_MONTHLY_PRODUCT_ID = "famegram_basic_monthly"
    const val PRO_MONTHLY_PRODUCT_ID = "famegram_pro_monthly"
    const val MAX_MONTHLY_PRODUCT_ID = "famegram_max_monthly"

    // Legacy constants retained for backward compatibility with existing tests/screens
    const val PREMIUM_PRODUCT_ID = "famegram_premium_monthly"
    const val PREMIUM_PRICE_INR = 1999
    const val PREMIUM_BILLING_PERIOD = "month"

    // Strictly Separate Sandbox Monthly Membership (₹99 / month, Settings -> Sandbox ONLY)
    const val SANDBOX_MONTHLY_PRODUCT_ID = "famegram_sandbox_monthly"
    const val SANDBOX_PRODUCT_ID = SANDBOX_MONTHLY_PRODUCT_ID
    const val SANDBOX_PRICE_INR = 99
    const val SANDBOX_PRICE_DISPLAY = "₹99 / month"

    val ENTITLEMENT_MATRIX: Map<SubscriptionTier, TierEntitlements> = mapOf(
        SubscriptionTier.FREE to TierEntitlements(
            tier = SubscriptionTier.FREE,
            dailyPostsLimit = QuotaConfig.POST_LIMIT_PER_24H,
            dailyReelsLimit = QuotaConfig.POST_LIMIT_PER_24H,
            dailyStoriesLimit = QuotaConfig.STORY_LIMIT_PER_24H,
            dailyDmLimit = QuotaConfig.DM_LIMIT_PER_24H,
            dailyAiInteractionsLimit = QuotaConfig.DM_LIMIT_PER_24H,
            dailyLikesLimit = QuotaConfig.LIKE_LIMIT_PER_24H,
            dailyCommentsLimit = QuotaConfig.COMMENT_LIMIT_PER_24H,
            analyticsLevel = "Basic",
            discoveryPreferencesLevel = "Basic",
            profileCustomizationLevel = "Basic",
            creatorToolsLevel = "Basic",
            supportsAdvancedDiscovery = false,
            supportsPriorityCollaborations = false,
            maxProfiles = 1,
            discoveryBoostMultiplier = 1.0
        ),
        SubscriptionTier.BASIC to TierEntitlements(
            tier = SubscriptionTier.BASIC,
            dailyPostsLimit = 12,
            dailyReelsLimit = 10,
            dailyStoriesLimit = 15,
            dailyDmLimit = 75,
            dailyAiInteractionsLimit = 75,
            dailyLikesLimit = 250,
            dailyCommentsLimit = 90,
            analyticsLevel = "Standard",
            discoveryPreferencesLevel = "More options",
            profileCustomizationLevel = "More",
            creatorToolsLevel = "Standard",
            supportsAdvancedDiscovery = true,
            supportsPriorityCollaborations = false,
            maxProfiles = 2,
            discoveryBoostMultiplier = 1.15
        ),
        SubscriptionTier.PRO to TierEntitlements(
            tier = SubscriptionTier.PRO,
            dailyPostsLimit = 30,
            dailyReelsLimit = 25,
            dailyStoriesLimit = 35,
            dailyDmLimit = 200,
            dailyAiInteractionsLimit = 200,
            dailyLikesLimit = 600,
            dailyCommentsLimit = 200,
            analyticsLevel = "Advanced",
            discoveryPreferencesLevel = "Advanced",
            profileCustomizationLevel = "Advanced",
            creatorToolsLevel = "Advanced",
            supportsAdvancedDiscovery = true,
            supportsPriorityCollaborations = true,
            maxProfiles = 3,
            discoveryBoostMultiplier = 1.38
        ),
        SubscriptionTier.MAX to TierEntitlements(
            tier = SubscriptionTier.MAX,
            dailyPostsLimit = 100,
            dailyReelsLimit = 80,
            dailyStoriesLimit = 100,
            dailyDmLimit = 600,
            dailyAiInteractionsLimit = 600,
            dailyLikesLimit = 1500,
            dailyCommentsLimit = 500,
            analyticsLevel = "Full",
            discoveryPreferencesLevel = "Maximum",
            profileCustomizationLevel = "Maximum",
            creatorToolsLevel = "Full",
            supportsAdvancedDiscovery = true,
            supportsPriorityCollaborations = true,
            maxProfiles = 6,
            discoveryBoostMultiplier = 1.65
        )
    )

    fun maxProfilesForTier(tier: SubscriptionTier): Int = entitlementsFor(tier).maxProfiles

    fun maxProfilesForProfile(profile: PlayerProfile, nowMillis: Long = System.currentTimeMillis()): Int =
        maxProfilesForTier(resolveActiveTier(profile, nowMillis))

    fun canCreateAdditionalProfile(existingProfileCount: Int, tier: SubscriptionTier): Boolean =
        existingProfileCount < maxProfilesForTier(tier)

    fun maxCommunitiesForTier(tier: SubscriptionTier): Int = when (tier) {
        SubscriptionTier.FREE -> 1
        SubscriptionTier.BASIC -> 2
        SubscriptionTier.PRO, SubscriptionTier.MAX -> Int.MAX_VALUE
    }

    fun canCreateAdditionalCommunity(existingOwnedCount: Int, tier: SubscriptionTier): Boolean =
        existingOwnedCount < maxCommunitiesForTier(tier)

    fun discoveryBoostForProfile(profile: PlayerProfile, nowMillis: Long = System.currentTimeMillis()): Double =
        entitlementsFor(resolveActiveTier(profile, nowMillis)).discoveryBoostMultiplier

    fun entitlementsFor(tier: SubscriptionTier): TierEntitlements =
        ENTITLEMENT_MATRIX[tier] ?: ENTITLEMENT_MATRIX.getValue(SubscriptionTier.FREE)

    fun entitlementsFor(profile: PlayerProfile, nowMillis: Long = System.currentTimeMillis()): TierEntitlements =
        entitlementsFor(resolveActiveTier(profile, nowMillis))

    fun resolveActiveTier(profile: PlayerProfile, nowMillis: Long = System.currentTimeMillis()): SubscriptionTier {
        if (!hasActivePremiumEntitlement(profile, nowMillis)) return SubscriptionTier.FREE
        val explicit = SubscriptionTier.fromId(profile.subscriptionTier)
        return if (explicit != SubscriptionTier.FREE) explicit else SubscriptionTier.MAX
    }

    fun hasActivePremiumEntitlement(
        profile: PlayerProfile,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val hasPaidFlag = profile.isPremium || SubscriptionTier.fromId(profile.subscriptionTier) != SubscriptionTier.FREE
        if (!hasPaidFlag) return false
        val status = profile.premiumSubscriptionStatus.trim().uppercase()
        if (status in setOf("EXPIRED", "ON_HOLD", "PAUSED", "REVOKED")) return false
        return profile.premiumExpiresAtEpochMs == 0L || profile.premiumExpiresAtEpochMs > nowMillis
    }

    fun hasActiveSandboxEntitlement(
        profile: PlayerProfile,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!profile.sandboxUnlimited) return false
        val status = profile.sandboxSubscriptionStatus.trim().uppercase()
        if (status in setOf("EXPIRED", "ON_HOLD", "PAUSED", "REVOKED")) {
            return false
        }
        return profile.sandboxExpiresAtEpochMs == 0L || profile.sandboxExpiresAtEpochMs > nowMillis
    }

    fun dailyLimitFor(action: QuotaAction, tier: SubscriptionTier): Int {
        val ent = entitlementsFor(tier)
        return when (action) {
            QuotaAction.DIRECT_MESSAGE -> ent.dailyDmLimit
            QuotaAction.POST -> ent.dailyPostsLimit
            QuotaAction.STORY -> ent.dailyStoriesLimit
            QuotaAction.LIKE -> ent.dailyLikesLimit
            QuotaAction.COMMENT -> ent.dailyCommentsLimit
        }
    }

    fun evaluateForProfile(
        action: QuotaAction,
        recordedTimestamps: List<Long>,
        profile: PlayerProfile,
        nowMillis: Long = System.currentTimeMillis()
    ): QuotaStatus {
        val activeTier = resolveActiveTier(profile, nowMillis)
        val limit = dailyLimitFor(action, activeTier)
        val cutoff = nowMillis - ROLLING_WINDOW_MS
        val active = recordedTimestamps.filter { it > cutoff }.sorted()
        val used = active.size
        val remaining = (limit - used).coerceAtLeast(0)
        val resetIn = if (used >= limit && active.isNotEmpty()) {
            (active.first() + ROLLING_WINDOW_MS - nowMillis).coerceAtLeast(0L)
        } else {
            0L
        }
        return QuotaStatus(
            action = action,
            used = used,
            limit = limit,
            remaining = remaining,
            resetInMillis = resetIn,
            allowed = used < limit,
            isUnlimited = activeTier == SubscriptionTier.MAX && used < limit,
            activeTier = activeTier
        )
    }

    /**
     * Backward-compatible evaluation helper preserved for existing screens & tests.
     */
    fun evaluate(
        action: QuotaAction,
        recordedTimestamps: List<Long>,
        isPremium: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): QuotaStatus {
        val cutoff = nowMillis - ROLLING_WINDOW_MS
        val active = recordedTimestamps.filter { it > cutoff }.sorted()
        if (isPremium) {
            return QuotaStatus(
                action = action,
                used = active.size,
                limit = Int.MAX_VALUE,
                remaining = Int.MAX_VALUE,
                resetInMillis = 0L,
                allowed = true,
                isUnlimited = true,
                activeTier = SubscriptionTier.MAX
            )
        }
        val limit = action.freeDailyLimit
        val used = active.size
        val remaining = (limit - used).coerceAtLeast(0)
        val resetIn = if (used >= limit && active.isNotEmpty()) {
            (active.first() + ROLLING_WINDOW_MS - nowMillis).coerceAtLeast(0L)
        } else {
            0L
        }
        return QuotaStatus(
            action = action,
            used = used,
            limit = limit,
            remaining = remaining,
            resetInMillis = resetIn,
            allowed = used < limit,
            isUnlimited = false,
            activeTier = SubscriptionTier.FREE
        )
    }

    fun recordUsage(
        recordedTimestamps: List<Long>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<Long> {
        val cutoff = nowMillis - ROLLING_WINDOW_MS
        return (recordedTimestamps.filter { it > cutoff } + nowMillis).takeLast(600)
    }

    fun formatResetCountdown(millis: Long): String {
        if (millis <= 0L) return "now"
        val totalMinutes = (millis / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
    }

    /**
     * Unified access code validation (FameGram 7.1).
     * Hardcoded client-side production/dev access codes have been removed.
     * Every syntactically valid code returns [AccessCodeValidationResult.RequiresBackendValidation]
     * so it is verified atomically by the server-managed `redeemAccessCode` Cloud Function.
     */
    fun validateAccessCode(rawCode: String, @Suppress("UNUSED_PARAMETER") isDebugBuild: Boolean): AccessCodeValidationResult {
        val formatError = RedeemCodeEngine.validateFormat(rawCode)
        if (formatError != null) {
            return AccessCodeValidationResult.Invalid(formatError)
        }
        return AccessCodeValidationResult.RequiresBackendValidation
    }

    fun validatePremiumAccessCode(rawCode: String, isDebugBuild: Boolean): PremiumAccessCodeResult {
        return when (val res = validateAccessCode(rawCode, isDebugBuild)) {
            is AccessCodeValidationResult.UnlockedDev -> PremiumAccessCodeResult.UnlockedDev
            AccessCodeValidationResult.RequiresBackendValidation -> PremiumAccessCodeResult.RequiresBackendValidation
            is AccessCodeValidationResult.Invalid -> PremiumAccessCodeResult.Invalid(res.message)
        }
    }

    fun tierForScore(score: Long): RelationshipTier {
        return RelationshipTier.entries.lastOrNull { score >= it.minScore } ?: RelationshipTier.STRANGER
    }

    fun evaluateMessageRelationshipDelta(text: String): Long {
        val lower = text.lowercase()
        val hostileWords = listOf("hate", "fake", "trash", "stupid", "worst", "boring", "ugly", "loser")
        if (hostileWords.any { lower.contains(it) }) return -3L
        val positiveWords = listOf("love", "thank", "awesome", "great", "collab", "amazing", "respect", "fire", "excited")
        val bonus = if (positiveWords.any { lower.contains(it) }) 3L else 1L
        val depthBonus = if (text.trim().length >= 35) 1L else 0L
        return (bonus + depthBonus).coerceIn(1L, 5L)
    }

    fun computeAudienceDemographics(category: String, followerCount: Long): AudienceDemographics {
        val cat = category.lowercase()
        val ageGroups = when {
            cat.contains("gaming") || cat.contains("music") ->
                listOf("13-17" to 22, "18-24" to 44, "25-34" to 24, "35-44" to 7, "45+" to 3)
            cat.contains("business") || cat.contains("tech") || cat.contains("finance") ->
                listOf("13-17" to 6, "18-24" to 32, "25-34" to 38, "35-44" to 16, "45+" to 8)
            else ->
                listOf("13-17" to 14, "18-24" to 40, "25-34" to 29, "35-44" to 12, "45+" to 5)
        }
        val regions = if (followerCount >= 1_000_000L) {
            listOf("India" to 38, "United States" to 24, "United Kingdom" to 14, "UAE" to 12, "Global" to 12)
        } else {
            listOf("India" to 52, "United States" to 18, "United Kingdom" to 11, "Canada" to 10, "Other" to 9)
        }
        return AudienceDemographics(ageGroups = ageGroups, topRegions = regions)
    }

    fun encodeStoryViewer(entry: StoryViewerEntry): String {
        val safeHandle = entry.handle.replace("|", "")
        val safeName = entry.displayName.replace("|", "")
        val safeEmoji = entry.reactionEmoji.replace("|", "")
        val safeColor = entry.avatarColorHex.replace("|", "")
        return listOf(
            safeHandle,
            safeName,
            safeEmoji,
            if (entry.liked) "1" else "0",
            entry.viewedAtEpochMs.toString(),
            safeColor,
            if (entry.isOnline) "1" else "0"
        ).joinToString("|")
    }

    fun parseStoryViewer(raw: String): StoryViewerEntry {
        val parts = raw.split("|")
        if (parts.size >= 7) {
            return StoryViewerEntry(
                handle = parts[0],
                displayName = parts[1].ifBlank { parts[0] },
                reactionEmoji = parts[2],
                liked = parts[3] == "1",
                viewedAtEpochMs = parts[4].toLongOrNull() ?: 0L,
                avatarColorHex = parts[5].ifBlank { "#D9733F" },
                isOnline = parts[6] == "1"
            )
        }
        val clean = raw.trim().removePrefix("@")
        return StoryViewerEntry(
            handle = clean,
            displayName = clean.replace('.', ' ').replace('_', ' ')
                .split(" ")
                .filter { it.isNotBlank() }
                .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                .ifBlank { "Creator Fan" }
        )
    }
}

/**
 * Authoritative Celebrity Star Mode gatekeeping & 48-hour Basic trial evaluator.
 * - FREE: Locked (0 slots, no trial)
 * - BASIC: 1x one-time 48-hour free trial ONLY (cannot restart once used or expired)
 * - PRO: Up to 1 permanent Celebrity Star profile slot
 * - MAX: Up to 3 permanent Celebrity Star profile slots
 */
object CelebrityStarModeEngine {
    const val BASIC_TRIAL_DURATION_MS: Long = 48L * 60L * 60L * 1000L // 48 hours

    data class StarModeEligibility(
        val allowed: Boolean,
        val tier: SubscriptionTier,
        val maxCelebritySlots: Int,
        val activeCelebritySlots: Int,
        val isBasicTrialEligible: Boolean,
        val isBasicTrialActive: Boolean,
        val isBasicTrialExpired: Boolean,
        val trialRemainingMs: Long,
        val statusSummary: String
    )

    fun maxSlotsForTier(tier: SubscriptionTier): Int = when (tier) {
        SubscriptionTier.FREE -> 0
        SubscriptionTier.BASIC -> 1
        SubscriptionTier.PRO -> 1
        SubscriptionTier.MAX -> 3
    }

    fun isCelebrityTrialActive(trialStartedAtEpochMs: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (trialStartedAtEpochMs <= 0L) return false
        return nowMillis < (trialStartedAtEpochMs + BASIC_TRIAL_DURATION_MS)
    }

    fun trialRemainingMs(trialStartedAtEpochMs: Long, nowMillis: Long = System.currentTimeMillis()): Long {
        if (trialStartedAtEpochMs <= 0L) return 0L
        return (trialStartedAtEpochMs + BASIC_TRIAL_DURATION_MS - nowMillis).coerceAtLeast(0L)
    }

    fun remainingTrialLabel(trialStartedAtEpochMs: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val rem = trialRemainingMs(trialStartedAtEpochMs, nowMillis)
        if (rem <= 0L) return "Trial Expired"
        val totalMinutes = (rem / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${mins}m left" else "${mins}m left"
    }

    fun evaluate(
        profile: PlayerProfile,
        existingSlots: List<CreatorProfileSlot>,
        nowMillis: Long = System.currentTimeMillis()
    ): StarModeEligibility {
        val tier = QuotaAndLoyaltyEngine.resolveActiveTier(profile, nowMillis)
        val activeCelebSlots = existingSlots.count { it.isCelebrityProfile }
        val recordedTrialStart = maxOf(
            profile.celebrityTrialStartedAtEpochMs,
            existingSlots.maxOfOrNull { it.celebrityTrialStartedAtEpochMs } ?: 0L
        )
        val trialActive = tier == SubscriptionTier.BASIC && isCelebrityTrialActive(recordedTrialStart, nowMillis)
        val trialExpired = tier == SubscriptionTier.BASIC && recordedTrialStart > 0L && !trialActive
        val basicCanStartTrial = tier == SubscriptionTier.BASIC && recordedTrialStart <= 0L && activeCelebSlots == 0

        val maxSlots = maxSlotsForTier(tier)
        val allowed = when (tier) {
            SubscriptionTier.FREE -> false
            SubscriptionTier.BASIC -> basicCanStartTrial
            SubscriptionTier.PRO, SubscriptionTier.MAX -> activeCelebSlots < maxSlots
        }

        val summary = when (tier) {
            SubscriptionTier.FREE -> "Upgrade to Basic (48h trial), Pro (1 Star), or Max (3 Stars)"
            SubscriptionTier.BASIC -> when {
                trialActive -> "48h Basic Trial Active (${remainingTrialLabel(recordedTrialStart, nowMillis)})"
                trialExpired -> "48h Basic Trial Used • Upgrade to Pro/Max to keep playing Celebrity Star Mode"
                else -> "Basic includes a 1-time 48h Celebrity Star trial"
            }
            SubscriptionTier.PRO -> "Pro Tier • $activeCelebSlots / $maxSlots Celebrity Star slot"
            SubscriptionTier.MAX -> "Max VIP Tier • $activeCelebSlots / $maxSlots Celebrity Star slots"
        }

        return StarModeEligibility(
            allowed = allowed,
            tier = tier,
            maxCelebritySlots = maxSlots,
            activeCelebritySlots = activeCelebSlots,
            isBasicTrialEligible = basicCanStartTrial,
            isBasicTrialActive = trialActive,
            isBasicTrialExpired = trialExpired,
            trialRemainingMs = if (trialActive) trialRemainingMs(recordedTrialStart, nowMillis) else 0L,
            statusSummary = summary
        )
    }

    fun isCelebritySlotUsable(
        profile: PlayerProfile,
        slot: CreatorProfileSlot,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!slot.isCelebrityProfile) return true
        val tier = QuotaAndLoyaltyEngine.resolveActiveTier(profile, nowMillis)
        return when (tier) {
            SubscriptionTier.PRO, SubscriptionTier.MAX -> true
            SubscriptionTier.BASIC -> {
                val start = maxOf(slot.celebrityTrialStartedAtEpochMs, profile.celebrityTrialStartedAtEpochMs)
                start <= 0L || isCelebrityTrialActive(start, nowMillis)
            }
            SubscriptionTier.FREE -> false
        }
    }
}

