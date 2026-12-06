package com.example.engine

import com.example.model.PlayerProfile
import java.util.Calendar
import java.util.Locale

/**
 * FameGram 5.5 — Authoritative Sandbox Entitlement, Unlimited Simulated Coins & Tier Quota Engine.
 *
 * Design & Integrity Guarantees:
 * - Sandbox access (₹99/mo or backend-verified redeem code) is strictly separate from Basic/Pro/Max.
 * - Activating Sandbox grants ZERO automatic followers.
 * - Active Sandbox grants UNLIMITED SIMULATED COINS via entitlement flag (`hasUnlimitedSimulatedCoins`);
 *   it NEVER stores Infinity/Long.MAX_VALUE and NEVER mutates or corrupts normal-mode wallet balance.
 * - Follower Generator daily quotas reset automatically at local midnight (`yyyy-MM-dd`):
 *   - FREE/BASIC (with active Sandbox): max 20,000 per use, 5 attempts/day, 100,000 followers/day.
 *   - PRO (with active Sandbox):        max 60,000 per use, 10 attempts/day, 600,000 followers/day.
 *   - MAX (with active Sandbox):        unlimited gameplay attempts & followers (bounded only by
 *                                       safe technical numeric ceilings to prevent overflow).
 * - Plan switching or app restarts do NOT reset same-day usage.
 * - Invalid/failed generation attempts do NOT consume quota.
 */
object SandboxQuotaEngine {

    const val SANDBOX_PRICE_DISPLAY = "₹99/month"
    const val BASIC_MAX_PER_USE = 20_000L
    const val BASIC_MAX_USES_PER_DAY = 5
    const val BASIC_MAX_PER_DAY = 100_000L

    const val PRO_MAX_PER_USE = 60_000L
    const val PRO_MAX_USES_PER_DAY = 10
    const val PRO_MAX_PER_DAY = 600_000L

    /** Safe technical numeric ceiling for Max unlimited gameplay mode (prevents overflow / UI glitches). */
    const val MAX_SAFE_SINGLE_GENERATION = 50_000_000L
    const val MAX_SAFE_TOTAL_FOLLOWERS = 1_000_000_000L
    const val HUGE_GENERATION_CONFIRM_THRESHOLD = 100_000L

    data class SandboxTierQuota(
        val tier: SubscriptionTier,
        val maxPerUse: Long,
        val maxUsesPerDay: Int, // -1 means unlimited gameplay uses
        val maxFollowersPerDay: Long, // -1L means unlimited gameplay daily followers
        val isUnlimitedGameplay: Boolean
    )

    data class SandboxQuotaSnapshot(
        val sandboxActive: Boolean,
        val unlimitedCoinsActive: Boolean,
        val tier: SubscriptionTier,
        val quota: SandboxTierQuota,
        val currentDayKey: String,
        val attemptsUsedToday: Int,
        val followersGeneratedToday: Long,
        val totalSandboxFollowers: Long,
        val remainingAttemptsToday: Int, // -1 means unlimited
        val remainingFollowersToday: Long, // -1L means unlimited
        val nextMidnightResetMs: Long
    )

    sealed class ValidationResult {
        data class Valid(
            val amount: Long,
            val requiresConfirmation: Boolean,
            val nextDayKey: String,
            val nextAttemptsUsedToday: Int,
            val nextFollowersTodayCount: Long,
            val nextTotalSandboxFollowers: Long
        ) : ValidationResult()

        data class Invalid(val message: String) : ValidationResult()
    }

    fun dayKeyForEpochMs(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun nextMidnightEpochMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun formatTimeUntilMidnight(nowMs: Long = System.currentTimeMillis()): String {
        val diffMs = (nextMidnightEpochMs(nowMs) - nowMs).coerceAtLeast(0L)
        val hours = diffMs / 3_600_000L
        val mins = (diffMs % 3_600_000L) / 60_000L
        return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
    }

    /**
     * Authoritative flag for Unlimited Simulated Coins while Sandbox is active.
     * Normal-mode wallet balance (`profile.coins`) is NEVER overwritten with Infinity.
     */
    fun hasUnlimitedSimulatedCoins(profile: PlayerProfile, nowMs: Long = System.currentTimeMillis()): Boolean =
        QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(profile, nowMs)

    fun quotaForTier(tier: SubscriptionTier): SandboxTierQuota = when (tier) {
        SubscriptionTier.FREE, SubscriptionTier.BASIC -> SandboxTierQuota(
            tier = tier,
            maxPerUse = BASIC_MAX_PER_USE,
            maxUsesPerDay = BASIC_MAX_USES_PER_DAY,
            maxFollowersPerDay = BASIC_MAX_PER_DAY,
            isUnlimitedGameplay = false
        )
        SubscriptionTier.PRO -> SandboxTierQuota(
            tier = tier,
            maxPerUse = PRO_MAX_PER_USE,
            maxUsesPerDay = PRO_MAX_USES_PER_DAY,
            maxFollowersPerDay = PRO_MAX_PER_DAY,
            isUnlimitedGameplay = false
        )
        SubscriptionTier.MAX -> SandboxTierQuota(
            tier = tier,
            maxPerUse = MAX_SAFE_SINGLE_GENERATION,
            maxUsesPerDay = -1,
            maxFollowersPerDay = -1L,
            isUnlimitedGameplay = true
        )
    }

    fun resolveSnapshot(profile: PlayerProfile, nowMs: Long = System.currentTimeMillis()): SandboxQuotaSnapshot {
        val sandboxActive = QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(profile, nowMs)
        val tier = QuotaAndLoyaltyEngine.resolveActiveTier(profile, nowMs)
        val quota = quotaForTier(tier)
        val todayKey = dayKeyForEpochMs(nowMs)
        val isSameDay = profile.sandboxQuotaDayKey == todayKey
        val usedAttempts = if (isSameDay) profile.sandboxAttemptsUsedToday.coerceAtLeast(0) else 0
        val usedFollowers = if (isSameDay) profile.sandboxFollowersTodayCount.coerceAtLeast(0L) else 0L

        val remainingAttempts = if (quota.isUnlimitedGameplay) -1 else (quota.maxUsesPerDay - usedAttempts).coerceAtLeast(0)
        val remainingFollowers = if (quota.isUnlimitedGameplay) -1L else (quota.maxFollowersPerDay - usedFollowers).coerceAtLeast(0L)

        return SandboxQuotaSnapshot(
            sandboxActive = sandboxActive,
            unlimitedCoinsActive = sandboxActive,
            tier = tier,
            quota = quota,
            currentDayKey = todayKey,
            attemptsUsedToday = usedAttempts,
            followersGeneratedToday = usedFollowers,
            totalSandboxFollowers = profile.sandboxGeneratedFollowersTotal.coerceAtLeast(0L),
            remainingAttemptsToday = remainingAttempts,
            remainingFollowersToday = remainingFollowers,
            nextMidnightResetMs = nextMidnightEpochMs(nowMs)
        )
    }

    /**
     * Strictly parses user text input for the Sandbox Follower Generator.
     * Rejects empty strings, decimals, negative numbers, zero, non-digits, and overflow values.
     */
    fun parseStrictFollowerInput(rawInput: String): Long? {
        val cleaned = rawInput.trim().replace(",", "").replace("_", "")
        if (cleaned.isEmpty()) return null
        if (!cleaned.all { it.isDigit() }) return null
        val parsed = cleaned.toLongOrNull() ?: return null
        return if (parsed > 0L) parsed else null
    }

    /**
     * Validates a Sandbox follower generation request against entitlement, tier quota,
     * daily midnight budget, and safe numeric ceilings. Invalid requests NEVER consume quota.
     */
    fun validateGenerationRequest(
        profile: PlayerProfile,
        requestedAmount: Long?,
        nowMs: Long = System.currentTimeMillis()
    ): ValidationResult {
        val snap = resolveSnapshot(profile, nowMs)
        if (!snap.sandboxActive) {
            return ValidationResult.Invalid("Sandbox Mode is locked. Activate Sandbox ($SANDBOX_PRICE_DISPLAY or redeem code) first.")
        }
        if (requestedAmount == null || requestedAmount <= 0L) {
            return ValidationResult.Invalid("Enter a whole positive number of followers.")
        }
        if (requestedAmount > snap.quota.maxPerUse) {
            val limitText = if (snap.quota.isUnlimitedGameplay) {
                "%,d (safe single-action ceiling)".format(Locale.US, MAX_SAFE_SINGLE_GENERATION)
            } else {
                "%,d per attempt on ${snap.tier.displayName} plan".format(Locale.US, snap.quota.maxPerUse)
            }
            return ValidationResult.Invalid("Amount exceeds max $limitText.")
        }
        if (!snap.quota.isUnlimitedGameplay) {
            if (snap.remainingAttemptsToday <= 0) {
                return ValidationResult.Invalid("Daily attempt limit (${snap.quota.maxUsesPerDay}/day) reached. Resets at midnight.")
            }
            if (requestedAmount > snap.remainingFollowersToday) {
                return ValidationResult.Invalid(
                    "Only %,d followers remain in today's %,d daily quota (resets at midnight)."
                        .format(Locale.US, snap.remainingFollowersToday, snap.quota.maxFollowersPerDay)
                )
            }
        }
        if (profile.followerCount >= MAX_SAFE_TOTAL_FOLLOWERS ||
            profile.followerCount + requestedAmount > MAX_SAFE_TOTAL_FOLLOWERS
        ) {
            return ValidationResult.Invalid("Follower count reached the safe simulation ceiling (1B).")
        }
        return ValidationResult.Valid(
            amount = requestedAmount,
            requiresConfirmation = requestedAmount >= HUGE_GENERATION_CONFIRM_THRESHOLD,
            nextDayKey = snap.currentDayKey,
            nextAttemptsUsedToday = snap.attemptsUsedToday + 1,
            nextFollowersTodayCount = snap.followersGeneratedToday + requestedAmount,
            nextTotalSandboxFollowers = snap.totalSandboxFollowers + requestedAmount
        )
    }

    fun presetsForTier(tier: SubscriptionTier): List<Long> = when (tier) {
        SubscriptionTier.FREE, SubscriptionTier.BASIC -> listOf(1_000L, 5_000L, 10_000L, 20_000L)
        SubscriptionTier.PRO -> listOf(5_000L, 15_000L, 30_000L, 60_000L)
        SubscriptionTier.MAX -> listOf(25_000L, 100_000L, 500_000L, 2_000_000L)
    }
}
