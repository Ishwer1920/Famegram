package com.example.engine

import com.example.model.PlayerProfile
import kotlin.math.abs

/**
 * Centralized rolling 24-hour quota configuration for Free vs. FameGram Premium tiers.
 * Mirrors the server-side validation contract documented in PLAY_STORE_RELEASE_GUIDE.md.
 */
object QuotaConfig {
    const val ROLLING_WINDOW_MS: Long = 24L * 60L * 60L * 1_000L
    const val DM_LIMIT_PER_24H: Int = 20
    const val POST_LIMIT_PER_24H: Int = 3
    const val STORY_LIMIT_PER_24H: Int = 5
    const val LIKE_LIMIT_PER_24H: Int = 100
    const val COMMENT_LIMIT_PER_24H: Int = 30
}

enum class QuotaFeature(
    val displayName: String,
    val freeLimitPer24h: Int
) {
    DIRECT_MESSAGE("Direct Messages", QuotaConfig.DM_LIMIT_PER_24H),
    POST("Posts & Reels", QuotaConfig.POST_LIMIT_PER_24H),
    STORY("24h Stories", QuotaConfig.STORY_LIMIT_PER_24H),
    LIKE("Likes", QuotaConfig.LIKE_LIMIT_PER_24H),
    COMMENT("Comments", QuotaConfig.COMMENT_LIMIT_PER_24H);

    val label: String get() = displayName
    val freeDailyLimit: Int get() = freeLimitPer24h
}

typealias QuotaAction = QuotaFeature

data class QuotaStatus(
    val feature: QuotaFeature,
    val isPremium: Boolean,
    val usedInWindow: Int,
    val limit: Int,
    val remaining: Int,
    val resetInMs: Long
) {
    val isAllowed: Boolean get() = isPremium || remaining > 0
    val allowed: Boolean get() = isAllowed
    val action: QuotaFeature get() = feature
    val isUnlimited: Boolean get() = isPremium
    val used: Int get() = usedInWindow
    val resetInMillis: Long get() = resetInMs
}

enum class RelationshipTier(
    val label: String,
    val minScore: Long,
    val maxScore: Long,
    val badgeColorHex: String,
    val unlockedPerks: List<String>
) {
    STRANGER(
        label = "Stranger",
        minScore = 0L,
        maxScore = 19L,
        badgeColorHex = "#8E8E9E",
        unlockedPerks = listOf("Public DMs open")
    ),
    ACQUAINTANCE(
        label = "Acquaintance",
        minScore = 20L,
        maxScore = 39L,
        badgeColorHex = "#60A5FA",
        unlockedPerks = listOf("Warm replies", "Occasional story views")
    ),
    FRIEND(
        label = "Friend",
        minScore = 40L,
        maxScore = 59L,
        badgeColorHex = "#34D399",
        unlockedPerks = listOf("Priority story replies", "Post shoutouts")
    ),
    CLOSE_FRIEND(
        label = "Close Friend",
        minScore = 60L,
        maxScore = 79L,
        badgeColorHex = "#FBBF24",
        unlockedPerks = listOf("Exclusive conversations", "Collab invitations")
    ),
    BEST_FRIEND(
        label = "Best Friend",
        minScore = 80L,
        maxScore = 94L,
        badgeColorHex = "#FB7185",
        unlockedPerks = listOf("Private creator events", "Viral co-post boosts")
    ),
    INNER_CIRCLE(
        label = "Inner Circle",
        minScore = 95L,
        maxScore = 100L,
        badgeColorHex = "#C084FC",
        unlockedPerks = listOf("VIP brand introductions", "Inner Circle exclusives", "Max friendship trophy")
    );

    val title: String get() = label
    val perkSummary: String get() = unlockedPerks.joinToString(" • ")
    val perkDescription: String get() = perkSummary
}

data class AudienceDemographics(
    val ageGroups: List<Pair<String, Int>>,
    val topRegions: List<Pair<String, Int>>,
    val bestPostingWindow: String,
    val peakDay: String
)

sealed interface PremiumAccessCodeResult {
    data object UnlockedDev : PremiumAccessCodeResult
    data object RequiresBackendValidation : PremiumAccessCodeResult
    data class Invalid(val message: String) : PremiumAccessCodeResult
}

enum class AccessCodeGrant(
    val title: String,
    val grantsPremium: Boolean,
    val premiumLifetime: Boolean,
    val premiumDurationMs: Long,
    val grantsSandbox: Boolean,
    val sandboxLifetime: Boolean,
    val sandboxDurationMs: Long
) {
    LIFETIME_ALL(
        title = "Lifetime Premium + Lifetime Sandbox",
        grantsPremium = true,
        premiumLifetime = true,
        premiumDurationMs = 0L,
        grantsSandbox = true,
        sandboxLifetime = true,
        sandboxDurationMs = 0L
    ),
    SANDBOX_ONE_YEAR(
        title = "Sandbox Membership (1 Year)",
        grantsPremium = false,
        premiumLifetime = false,
        premiumDurationMs = 0L,
        grantsSandbox = true,
        sandboxLifetime = false,
        sandboxDurationMs = 365L * 24L * 60L * 60L * 1_000L
    ),
    PREMIUM_ONE_MONTH(
        title = "FameGram Premium (1 Month)",
        grantsPremium = true,
        premiumLifetime = false,
        premiumDurationMs = 30L * 24L * 60L * 60L * 1_000L,
        grantsSandbox = false,
        sandboxLifetime = false,
        sandboxDurationMs = 0L
    )
}

sealed interface AccessCodeValidationResult {
    data class UnlockedDev(val grant: AccessCodeGrant) : AccessCodeValidationResult
    data object RequiresBackendValidation : AccessCodeValidationResult
    data class Invalid(val message: String) : AccessCodeValidationResult
}

/**
 * Structured representation of a viewer entry on the player's own story.
 * Serialized compactly as `"handle|displayName|reaction|liked|timestampMs|avatarHex|isOnline"`
 * while preserving backward compatibility with legacy plain-handle entries.
 */
data class StoryViewerEntry(
    val handle: String,
    val displayName: String,
    val reactionEmoji: String = "",
    val liked: Boolean = false,
    val viewedAtEpochMs: Long = 0L,
    val avatarColorHex: String = "#E8A23B",
    val isOnline: Boolean = false
)

data class StoryDeckPosition(
    val accountIndex: Int,
    val segmentIndex: Int,
    val shouldClose: Boolean = false
)

/**
 * Pure navigation state machine for multi-account, multi-segment Story Viewer gestures.
 */
object StoryDeckNavigator {

    fun nextSegmentOrAccount(
        accountSegmentCounts: List<Int>,
        accountIndex: Int,
        segmentIndex: Int
    ): StoryDeckPosition {
        if (accountSegmentCounts.isEmpty()) return StoryDeckPosition(0, 0, shouldClose = true)
        val safeAcc = accountIndex.coerceIn(0, accountSegmentCounts.lastIndex)
        val segCount = accountSegmentCounts[safeAcc].coerceAtLeast(1)
        return when {
            segmentIndex + 1 < segCount -> StoryDeckPosition(safeAcc, segmentIndex + 1)
            safeAcc + 1 < accountSegmentCounts.size -> StoryDeckPosition(safeAcc + 1, 0)
            else -> StoryDeckPosition(safeAcc, segCount - 1, shouldClose = true)
        }
    }

    fun previousSegmentOrAccount(
        accountSegmentCounts: List<Int>,
        accountIndex: Int,
        segmentIndex: Int
    ): StoryDeckPosition {
        if (accountSegmentCounts.isEmpty()) return StoryDeckPosition(0, 0, shouldClose = true)
        val safeAcc = accountIndex.coerceIn(0, accountSegmentCounts.lastIndex)
        return when {
            segmentIndex > 0 -> StoryDeckPosition(safeAcc, segmentIndex - 1)
            safeAcc > 0 -> {
                val prevSegments = accountSegmentCounts[safeAcc - 1].coerceAtLeast(1)
                StoryDeckPosition(safeAcc - 1, prevSegments - 1)
            }
            else -> StoryDeckPosition(0, 0, shouldClose = false)
        }
    }

    fun nextAccount(accountCount: Int, accountIndex: Int): StoryDeckPosition {
        if (accountCount <= 0) return StoryDeckPosition(0, 0, shouldClose = true)
        return if (accountIndex + 1 < accountCount) {
            StoryDeckPosition(accountIndex + 1, 0)
        } else {
            StoryDeckPosition(accountCount - 1, 0, shouldClose = true)
        }
    }

    fun previousAccount(accountCount: Int, accountIndex: Int): StoryDeckPosition {
        if (accountCount <= 0) return StoryDeckPosition(0, 0, shouldClose = true)
        return if (accountIndex > 0) {
            StoryDeckPosition(accountIndex - 1, 0)
        } else {
            StoryDeckPosition(0, 0, shouldClose = false)
        }
    }
}

object QuotaAndLoyaltyEngine {

    const val ROLLING_WINDOW_MS: Long = QuotaConfig.ROLLING_WINDOW_MS
    const val PREMIUM_PRODUCT_ID: String = "famegram_premium_monthly"
    const val PREMIUM_PRICE_INR: Int = 1999
    const val PREMIUM_BILLING_PERIOD: String = "month"
    const val PREMIUM_SUBSCRIPTION_DURATION_MS: Long = 30L * 24L * 60L * 60L * 1_000L

    const val SANDBOX_PRODUCT_ID: String = "famegram_sandbox_lifetime"
    const val SANDBOX_PRICE_INR: Int = 99
    const val SANDBOX_ONE_YEAR_DURATION_MS: Long = 365L * 24L * 60L * 60L * 1_000L

    private const val CODE_LIFETIME_ALL: String = "wasted"
    private const val CODE_SANDBOX_YEAR: String = "12345"
    private const val CODE_PREMIUM_MONTH: String = "1234"

    /**
     * Validates all three FameGram access codes:
     * - `wasted` -> Lifetime Premium + Lifetime Sandbox
     * - `12345`  -> Sandbox for 1 year
     * - `1234`   -> Premium for 1 month
     *
     * Development builds (`isDebugBuild = true`) activate via Firestore immediately for testing;
     * Release/Production builds (`isDebugBuild = false`) NEVER unlock locally and route to backend validation.
     */
    fun validateAccessCode(code: String, isDebugBuild: Boolean): AccessCodeValidationResult {
        val clean = code.trim()
        if (clean.isEmpty()) {
            return AccessCodeValidationResult.Invalid("Enter an access code to continue.")
        }
        if (!isDebugBuild) {
            return AccessCodeValidationResult.RequiresBackendValidation
        }
        return when {
            clean.equals(CODE_LIFETIME_ALL, ignoreCase = true) ->
                AccessCodeValidationResult.UnlockedDev(AccessCodeGrant.LIFETIME_ALL)
            clean == CODE_SANDBOX_YEAR ->
                AccessCodeValidationResult.UnlockedDev(AccessCodeGrant.SANDBOX_ONE_YEAR)
            clean == CODE_PREMIUM_MONTH ->
                AccessCodeValidationResult.UnlockedDev(AccessCodeGrant.PREMIUM_ONE_MONTH)
            else ->
                AccessCodeValidationResult.Invalid("Invalid access code. Please check and try again.")
        }
    }

    /**
     * Backward-compatible wrapper for Premium access code validation.
     */
    fun validatePremiumAccessCode(code: String, isDebugBuild: Boolean): PremiumAccessCodeResult {
        return when (val res = validateAccessCode(code, isDebugBuild)) {
            is AccessCodeValidationResult.UnlockedDev -> {
                if (res.grant.grantsPremium) PremiumAccessCodeResult.UnlockedDev
                else PremiumAccessCodeResult.Invalid("This code unlocks Sandbox only. Redeem it in Settings -> Sandbox.")
            }
            AccessCodeValidationResult.RequiresBackendValidation -> PremiumAccessCodeResult.RequiresBackendValidation
            is AccessCodeValidationResult.Invalid -> PremiumAccessCodeResult.Invalid(res.message)
        }
    }

    fun hasActivePremiumEntitlement(
        profile: PlayerProfile,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!profile.isPremium) return false
        val status = profile.premiumSubscriptionStatus
        if (status == "EXPIRED") return false
        if (profile.premiumExpiresAtEpochMs > 0L && nowMs > profile.premiumExpiresAtEpochMs) {
            return false
        }
        return true
    }

    /**
     * Strictly separate Sandbox entitlement evaluation:
     * Premium NEVER automatically unlocks Sandbox, and Sandbox NEVER automatically unlocks Premium.
     */
    fun hasActiveSandboxEntitlement(
        profile: PlayerProfile,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!profile.sandboxUnlimited) return false
        if (profile.sandboxExpiresAtEpochMs > 0L && nowMs > profile.sandboxExpiresAtEpochMs) {
            return false
        }
        return true
    }

    fun encodeStoryViewer(entry: StoryViewerEntry): String {
        val safeHandle = entry.handle.replace("|", "").trim().ifBlank { "fan" }
        val safeName = entry.displayName.replace("|", "").trim().ifBlank { safeHandle }
        val safeEmoji = entry.reactionEmoji.replace("|", "").trim()
        val safeHex = entry.avatarColorHex.replace("|", "").trim().ifBlank { "#E8A23B" }
        return listOf(
            safeHandle,
            safeName,
            safeEmoji,
            if (entry.liked) "1" else "0",
            entry.viewedAtEpochMs.toString(),
            safeHex,
            if (entry.isOnline) "1" else "0"
        ).joinToString("|")
    }

    fun parseStoryViewer(raw: String): StoryViewerEntry {
        val parts = raw.split("|")
        if (parts.size < 4) {
            val clean = raw.trim().ifBlank { "fan" }
            val persona = CelebrityCatalog.DIRECTORY.firstOrNull { it.handle.equals(clean, ignoreCase = true) }
            return StoryViewerEntry(
                handle = clean,
                displayName = persona?.name ?: clean.replace(".", " ").replace("_", " ")
                    .split(" ")
                    .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } },
                avatarColorHex = persona?.avatarColorHex ?: "#E8A23B",
                isOnline = true
            )
        }
        return StoryViewerEntry(
            handle = parts[0].ifBlank { "fan" },
            displayName = parts.getOrNull(1)?.ifBlank { parts[0] } ?: parts[0],
            reactionEmoji = parts.getOrNull(2).orEmpty(),
            liked = parts.getOrNull(3) == "1",
            viewedAtEpochMs = parts.getOrNull(4)?.toLongOrNull() ?: 0L,
            avatarColorHex = parts.getOrNull(5)?.ifBlank { "#E8A23B" } ?: "#E8A23B",
            isOnline = parts.getOrNull(6) == "1"
        )
    }

    fun pruneRollingWindow(timestamps: List<Long>, nowMs: Long): List<Long> {
        val cutoff = nowMs - ROLLING_WINDOW_MS
        return timestamps.filter { it > cutoff && it <= nowMs + 60_000L }.sorted()
    }

    fun evaluate(
        action: QuotaFeature,
        recordedTimestamps: List<Long>,
        isPremium: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): QuotaStatus = checkQuota(
        feature = action,
        timestamps = recordedTimestamps,
        isPremium = isPremium,
        nowMs = nowMillis
    )

    fun checkQuota(
        feature: QuotaFeature,
        timestamps: List<Long>,
        isPremium: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): QuotaStatus {
        val active = pruneRollingWindow(timestamps, nowMs)
        val used = active.size
        val limit = feature.freeLimitPer24h
        val remaining = if (isPremium) Int.MAX_VALUE else (limit - used).coerceAtLeast(0)
        val resetInMs = if (!isPremium && active.isNotEmpty()) {
            ((active.first() + ROLLING_WINDOW_MS) - nowMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return QuotaStatus(
            feature = feature,
            isPremium = isPremium,
            usedInWindow = used,
            limit = limit,
            remaining = remaining,
            resetInMs = resetInMs
        )
    }

    fun checkProfileQuota(
        profile: PlayerProfile,
        feature: QuotaFeature,
        nowMs: Long = System.currentTimeMillis()
    ): QuotaStatus {
        val raw = when (feature) {
            QuotaFeature.DIRECT_MESSAGE -> profile.quotaDmTimestamps
            QuotaFeature.POST -> profile.quotaPostTimestamps
            QuotaFeature.STORY -> profile.quotaStoryTimestamps
            QuotaFeature.LIKE -> profile.quotaLikeTimestamps
            QuotaFeature.COMMENT -> profile.quotaCommentTimestamps
        }
        return checkQuota(feature, raw, hasActivePremiumEntitlement(profile, nowMs), nowMs)
    }

    fun recordUsage(
        timestamps: List<Long>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<Long> {
        val active = pruneRollingWindow(timestamps, nowMillis)
        return active + nowMillis
    }

    fun recordQuotaEvent(
        timestamps: List<Long>,
        feature: QuotaFeature,
        nowMs: Long = System.currentTimeMillis()
    ): List<Long> {
        val active = pruneRollingWindow(timestamps, nowMs)
        return (active + nowMs).takeLast(feature.freeLimitPer24h.coerceAtLeast(100))
    }

    fun allQuotaStatuses(
        profile: PlayerProfile,
        nowMs: Long = System.currentTimeMillis()
    ): List<QuotaStatus> = QuotaFeature.entries.map { checkProfileQuota(profile, it, nowMs) }

    fun formatResetCountdown(resetInMs: Long): String {
        if (resetInMs <= 0L) return "Ready now"
        val totalMins = (resetInMs / 60_000L).coerceAtLeast(1L)
        val hours = totalMins / 60L
        val mins = totalMins % 60L
        return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
    }

    // --- 6-TIER RELATIONSHIP & LOYALTY ENGINE ---

    fun tierForScore(score: Long): RelationshipTier = relationshipTierFor(score)

    fun relationshipTierFor(score: Long): RelationshipTier {
        val clamped = score.coerceIn(0L, 100L)
        return RelationshipTier.entries.firstOrNull { clamped in it.minScore..it.maxScore }
            ?: RelationshipTier.STRANGER
    }

    fun applyRelationshipDelta(
        currentScore: Long,
        delta: Long
    ): Long = (currentScore + delta).coerceIn(0L, 100L)

    fun evaluateMessageRelationshipDelta(messageText: String): Long {
        val lower = messageText.lowercase()
        val negativeSignals = listOf("hate", "boring", "fake", "unfollow", "shut up", "worst", "trash", "spam")
        val positiveSignals = listOf("collab", "love", "awesome", "thank", "inspire", "tips", "amazing", "fire", "respect", "support")
        return when {
            negativeSignals.any { it in lower } -> -5L
            positiveSignals.any { it in lower } -> 6L
            messageText.length >= 28 -> 4L
            else -> 3L
        }
    }

    // --- SIMULATED AUDIENCE DEMOGRAPHICS ---

    fun computeAudienceDemographics(profile: PlayerProfile): AudienceDemographics =
        computeAudienceDemographics(profile.category, profile.followerCount)

    fun computeAudienceDemographics(category: String, followerCount: Long): AudienceDemographics {
        val seed = abs(category.hashCode() + (followerCount % 997L).toInt())
        val genZ = 38 + (seed % 12)
        val youngAdult = 32 - (seed % 6)
        val mill = 18 - (seed % 4)
        val mature = (100 - genZ - youngAdult - mill).coerceAtLeast(2)

        val rIndia = 34 + (seed % 10)
        val rUs = 22 + (seed % 6)
        val rUk = 13 + (seed % 4)
        val rEu = 14 - (seed % 4)
        val rGlobal = (100 - rIndia - rUs - rUk - rEu).coerceAtLeast(4)

        val regions = listOf(
            "India" to rIndia,
            "United States" to rUs,
            "United Kingdom" to rUk,
            "UAE & Europe" to rEu,
            "Global" to rGlobal
        )

        val bestWindows = listOf(
            "6:30 PM – 9:00 PM IST",
            "7:00 PM – 10:00 PM Local",
            "12:30 PM – 2:30 PM Local",
            "8:00 PM – 11:00 PM Local"
        )
        val peakDays = listOf("Friday & Sunday", "Saturday & Wednesday", "Thursday & Sunday")

        return AudienceDemographics(
            ageGroups = listOf(
                "18–24" to genZ,
                "25–34" to youngAdult,
                "35–44" to mill,
                "45+" to mature
            ),
            topRegions = regions,
            bestPostingWindow = bestWindows[seed % bestWindows.size],
            peakDay = peakDays[seed % peakDays.size]
        )
    }
}
