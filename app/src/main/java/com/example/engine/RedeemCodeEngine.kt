package com.example.engine

/**
 * FameGram 7.1 — Server-Managed Redeem Code Engine (Models & Deterministic Evaluator).
 *
 * Production access codes are NEVER hardcoded in Android source code. All redemptions
 * execute atomically inside the `redeemAccessCode` Cloud Function against Firestore
 * `redeemCodes/{normalizedCode}` and `redeemCodes/{normalizedCode}/redemptions/{uid}`.
 */
object RedeemCodeEngine {

    enum class GrantType(val id: String) {
        SUBSCRIPTION_TIER("SUBSCRIPTION_TIER"),
        SANDBOX("SANDBOX"),
        BUNDLE("BUNDLE");

        companion object {
            fun fromId(raw: String?): GrantType =
                entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: SUBSCRIPTION_TIER
        }
    }

    data class RedeemCodeSpec(
        val code: String,
        val grantType: GrantType = GrantType.SUBSCRIPTION_TIER,
        val subscriptionTier: SubscriptionTier? = null,
        val grantsSandbox: Boolean = false,
        val durationDays: Int = 30,
        val activeFromEpochMs: Long = 0L,
        val expiresAtEpochMs: Long = 0L,
        val maxRedemptions: Int = 100,
        val usedCount: Int = 0,
        val perUserLimit: Int = 1,
        val active: Boolean = true,
        val label: String = ""
    )

    sealed class RedemptionDecision {
        data class Approved(
            val normalizedCode: String,
            val grantedTier: SubscriptionTier?,
            val grantsSandbox: Boolean,
            val tierExpiresAtEpochMs: Long,
            val sandboxExpiresAtEpochMs: Long,
            val nextUsedCount: Int
        ) : RedemptionDecision()

        data class Rejected(val code: String, val message: String) : RedemptionDecision()
    }

    data class BackendRedemptionResult(
        val success: Boolean,
        val grantLabel: String = "",
        val grantedTier: String = "",
        val grantsSandbox: Boolean = false,
        val expiresAtEpochMs: Long = 0L,
        val message: String = "",
        val alreadyApplied: Boolean = false
    )

    private val CODE_REGEX = Regex("^[A-Z0-9_-]{4,40}$")

    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace(" ", "")

    fun validateFormat(raw: String): String? {
        val clean = normalizeCode(raw)
        if (clean.isEmpty()) return "Please enter a redeem code."
        if (!CODE_REGEX.matches(clean)) {
            return "Redeem codes must be 4–40 letters, numbers, hyphens, or underscores."
        }
        return null
    }

    /**
     * Pure deterministic evaluator mirroring the atomic Cloud Function transaction rules:
     * - Checks active/disabled, activation window, expiration, global redemption cap, per-user cap.
     * - Preserves existing higher subscription tiers and never shortens longer existing expirations.
     */
    fun evaluateRedemption(
        spec: RedeemCodeSpec?,
        userRedemptionCount: Int,
        existingTier: SubscriptionTier,
        existingPremiumExpiresAtMs: Long,
        existingSandboxActive: Boolean,
        existingSandboxExpiresAtMs: Long,
        nowMs: Long
    ): RedemptionDecision {
        if (spec == null) {
            return RedemptionDecision.Rejected("NOT_FOUND", "Invalid or unrecognized redeem code.")
        }
        if (!spec.active) {
            return RedemptionDecision.Rejected("DISABLED", "This redeem code is currently disabled.")
        }
        if (spec.activeFromEpochMs > 0L && nowMs < spec.activeFromEpochMs) {
            return RedemptionDecision.Rejected("NOT_YET_ACTIVE", "This redeem code is not active yet.")
        }
        if (spec.expiresAtEpochMs > 0L && nowMs > spec.expiresAtEpochMs) {
            return RedemptionDecision.Rejected("EXPIRED", "This redeem code has expired.")
        }
        if (spec.maxRedemptions > 0 && spec.usedCount >= spec.maxRedemptions) {
            return RedemptionDecision.Rejected("LIMIT_REACHED", "This redeem code has reached its redemption limit.")
        }
        if (spec.perUserLimit > 0 && userRedemptionCount >= spec.perUserLimit) {
            return RedemptionDecision.Rejected("ALREADY_REDEEMED", "You have already redeemed this code on your account.")
        }

        val durationMs = spec.durationDays.coerceAtLeast(0).toLong() * 86_400_000L
        val computedExpiry = if (spec.durationDays <= 0) 0L else nowMs + durationMs

        // Preserve higher existing tier & longer expiry
        val requestedTier = if (spec.grantType == GrantType.SUBSCRIPTION_TIER || spec.grantType == GrantType.BUNDLE) {
            spec.subscriptionTier
        } else {
            null
        }
        val effectiveTier = when {
            requestedTier == null -> null
            tierRank(existingTier) > tierRank(requestedTier) &&
                (existingPremiumExpiresAtMs == 0L || existingPremiumExpiresAtMs > nowMs) -> existingTier
            else -> requestedTier
        }
        val effectiveTierExpiry = if (effectiveTier != null) {
            mergeExpiry(existingPremiumExpiresAtMs, computedExpiry, nowMs)
        } else {
            existingPremiumExpiresAtMs
        }

        val grantsSandbox = spec.grantsSandbox || spec.grantType == GrantType.SANDBOX || spec.grantType == GrantType.BUNDLE
        val effectiveSandboxExpiry = if (grantsSandbox) {
            if (existingSandboxActive) {
                mergeExpiry(existingSandboxExpiresAtMs, computedExpiry, nowMs)
            } else {
                computedExpiry
            }
        } else {
            existingSandboxExpiresAtMs
        }

        return RedemptionDecision.Approved(
            normalizedCode = normalizeCode(spec.code),
            grantedTier = effectiveTier,
            grantsSandbox = grantsSandbox,
            tierExpiresAtEpochMs = effectiveTierExpiry,
            sandboxExpiresAtEpochMs = effectiveSandboxExpiry,
            nextUsedCount = spec.usedCount + 1
        )
    }

    private fun tierRank(tier: SubscriptionTier): Int = when (tier) {
        SubscriptionTier.FREE -> 0
        SubscriptionTier.BASIC -> 1
        SubscriptionTier.PRO -> 2
        SubscriptionTier.MAX -> 3
    }

    private fun mergeExpiry(existingExpiry: Long, newExpiry: Long, nowMs: Long): Long {
        if (newExpiry == 0L) return 0L // Lifetime grant
        if (existingExpiry == 0L) return newExpiry
        return maxOf(existingExpiry, newExpiry).coerceAtLeast(nowMs)
    }
}
