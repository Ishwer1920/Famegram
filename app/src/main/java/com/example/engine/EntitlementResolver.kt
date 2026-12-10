package com.example.engine

import com.example.model.PlayerProfile

/**
 * Single authoritative Entitlement & Virtual Wallet Spending Resolver for FameGram 7.0 & 7.1.
 *
 * Guarantees:
 * - Purchased Play Billing subscriptions, verified Radium/redeem codes, and Admin grants produce
 *   identical tier & Sandbox benefits for their respective tiers.
 * - Active Unlimited Sandbox allows spending virtual coins across eligible in-game surfaces
 *   (promotions, eligible follower tools, virtual gifts, HQ/equipment, businesses, agency staff)
 *   even when finite wallet `coins == 0L`, WITHOUT overwriting finite wallet balance with
 *   `Long.MAX_VALUE` and WITHOUT erasing the underlying finite balance.
 * - When Sandbox expires or is revoked, finite wallet checks automatically resume with the
 *   player's preserved finite balance intact.
 * - Sandbox NEVER bypasses real-money Play Billing subscriptions or tier feature quotas.
 */
object EntitlementResolver {

    enum class EntitlementSource(val id: String, val label: String) {
        NONE("NONE", "Free"),
        PLAY_BILLING("PLAY_BILLING", "Play Store Subscription"),
        REDEEM_CODE("REDEEM_CODE", "Redeem Code"),
        ADMIN_GRANT("ADMIN_GRANT", "Admin Grant")
    }

    data class ResolvedEntitlements(
        val activeTier: SubscriptionTier,
        val hasActivePremium: Boolean,
        val hasActiveSandbox: Boolean,
        val hasUnlimitedSimulatedCoins: Boolean,
        val isExpiredSandbox: Boolean,
        val canUseAnimatedProfileFrames: Boolean,
        val allowedAnimatedFrameCount: Int,
        val premiumSource: EntitlementSource,
        val sandboxSource: EntitlementSource
    )

    sealed class SpendAuthorization {
        data class Approved(
            val coveredBySandbox: Boolean,
            val costCoins: Long,
            val balanceBefore: Long,
            val balanceAfter: Long
        ) : SpendAuthorization()

        data class InsufficientFunds(
            val requiredCoins: Long,
            val availableCoins: Long,
            val reason: String
        ) : SpendAuthorization()
    }

    private val INACTIVE_STATUSES = setOf("EXPIRED", "ON_HOLD", "PAUSED", "REVOKED", "CANCELLED")

    fun resolveSource(rawSource: String?, isActive: Boolean): EntitlementSource {
        if (!isActive) return EntitlementSource.NONE
        val normalized = rawSource.orEmpty().trim().uppercase()
        return when {
            normalized.contains("REDEEM") || normalized.contains("RADIUM") || normalized.contains("CODE") ->
                EntitlementSource.REDEEM_CODE
            normalized.contains("ADMIN") || normalized.contains("FOUNDER") || normalized.contains("GRANT") ->
                EntitlementSource.ADMIN_GRANT
            normalized.contains("PLAY") || normalized.contains("BILLING") || normalized.contains("PURCHASE") || normalized.isNotBlank() ->
                EntitlementSource.PLAY_BILLING
            else -> EntitlementSource.PLAY_BILLING
        }
    }

    fun hasActiveSandbox(
        profile: PlayerProfile,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!profile.sandboxUnlimited) return false
        val status = profile.sandboxSubscriptionStatus.trim().uppercase()
        if (status in INACTIVE_STATUSES) return false
        return profile.sandboxExpiresAtEpochMs == 0L || profile.sandboxExpiresAtEpochMs > nowMillis
    }

    fun isSandboxExpired(
        profile: PlayerProfile,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val status = profile.sandboxSubscriptionStatus.trim().uppercase()
        if (status in INACTIVE_STATUSES && (profile.sandboxUnlimited || profile.sandboxExpiresAtEpochMs > 0L || profile.sandboxSource.isNotBlank())) {
            return true
        }
        return profile.sandboxUnlimited &&
            profile.sandboxExpiresAtEpochMs > 0L &&
            profile.sandboxExpiresAtEpochMs <= nowMillis
    }

    fun resolve(
        profile: PlayerProfile,
        nowMillis: Long = System.currentTimeMillis()
    ): ResolvedEntitlements {
        val activeTier = QuotaAndLoyaltyEngine.resolveActiveTier(profile, nowMillis)
        val hasActivePremium = activeTier != SubscriptionTier.FREE
        val activeSandbox = hasActiveSandbox(profile, nowMillis)
        val expiredSandbox = !activeSandbox && isSandboxExpired(profile, nowMillis)

        // Basic: Standard circular frame (0 animated). Pro: 3 animated frames. Max: all 12 animated frames.
        val allowedAnimatedFrames = when (activeTier) {
            SubscriptionTier.FREE, SubscriptionTier.BASIC -> 0
            SubscriptionTier.PRO -> 3
            SubscriptionTier.MAX -> 12
        }

        return ResolvedEntitlements(
            activeTier = activeTier,
            hasActivePremium = hasActivePremium,
            hasActiveSandbox = activeSandbox,
            hasUnlimitedSimulatedCoins = activeSandbox,
            isExpiredSandbox = expiredSandbox,
            canUseAnimatedProfileFrames = allowedAnimatedFrames > 0,
            allowedAnimatedFrameCount = allowedAnimatedFrames,
            premiumSource = resolveSource(profile.premiumSource, hasActivePremium),
            sandboxSource = resolveSource(profile.sandboxSource, activeSandbox)
        )
    }

    /**
     * Authoritative check for whether the creator can spend `costCoins` of virtual in-game coins.
     * Active Unlimited Sandbox authorizes eligible virtual coin spending even when `profile.coins == 0L`,
     * without erasing or overflowing the player's finite balance.
     */
    fun canAffordVirtualSpend(
        profile: PlayerProfile,
        costCoins: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val safeCost = costCoins.coerceAtLeast(0L)
        if (safeCost == 0L) return true
        if (hasActiveSandbox(profile, nowMillis)) return true
        return profile.coins.coerceAtLeast(0L) >= safeCost
    }

    /**
     * Authoritative virtual spend evaluation returning exact post-spend finite balance.
     * - Active Sandbox: approved with `balanceAfter == balanceBefore` (preserves finite balance;
     *   never writes `Long.MAX_VALUE`).
     * - Standard/Expired Sandbox: deducts `costCoins` from finite `profile.coins` or rejects.
     */
    fun evaluateVirtualSpend(
        profile: PlayerProfile,
        costCoins: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): SpendAuthorization {
        val safeCost = costCoins.coerceAtLeast(0L)
        val safeBalance = profile.coins.coerceAtLeast(0L)
        if (safeCost == 0L) {
            return SpendAuthorization.Approved(
                coveredBySandbox = false,
                costCoins = 0L,
                balanceBefore = safeBalance,
                balanceAfter = safeBalance
            )
        }
        if (hasActiveSandbox(profile, nowMillis)) {
            return SpendAuthorization.Approved(
                coveredBySandbox = true,
                costCoins = safeCost,
                balanceBefore = safeBalance,
                balanceAfter = safeBalance
            )
        }
        return if (safeBalance >= safeCost) {
            SpendAuthorization.Approved(
                coveredBySandbox = false,
                costCoins = safeCost,
                balanceBefore = safeBalance,
                balanceAfter = (safeBalance - safeCost).coerceAtLeast(0L)
            )
        } else {
            val expiredNote = if (isSandboxExpired(profile, nowMillis)) {
                " Your Unlimited Sandbox pass has expired — standard coin balance now applies."
            } else {
                ""
            }
            SpendAuthorization.InsufficientFunds(
                requiredCoins = safeCost,
                availableCoins = safeBalance,
                reason = "Need $safeCost coins (you have $safeBalance).$expiredNote"
            )
        }
    }

    /**
     * Helper computing the resulting finite wallet balance after an authorized virtual spend.
     * Guaranteed never to return `Long.MAX_VALUE` or negative numbers.
     */
    fun computePostSpendBalance(
        profile: PlayerProfile,
        costCoins: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val safeBalance = profile.coins.coerceAtLeast(0L)
        if (hasActiveSandbox(profile, nowMillis)) return safeBalance
        return (safeBalance - costCoins.coerceAtLeast(0L)).coerceAtLeast(0L)
    }

    /**
     * Safe finite balance display value; never exposes Long.MAX_VALUE sentinel.
     */
    fun formatWalletBalanceLabel(
        profile: PlayerProfile,
        nowMillis: Long = System.currentTimeMillis(),
        compactFormatter: (Long) -> String = { it.toString() }
    ): String {
        return if (hasActiveSandbox(profile, nowMillis)) {
            "Unlimited (Sandbox)"
        } else {
            "${compactFormatter(profile.coins.coerceAtLeast(0L))} coins"
        }
    }
}
