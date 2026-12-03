package com.example.engine

import kotlin.random.Random

/**
 * Blue Tick Verification eligibility tiers, approval probabilities, and rare Verification Gift policy.
 */
object VerificationEngine {

    data class VerificationTierPolicy(
        val tierCode: String,
        val label: String,
        val minFollowers: Long,
        val maxFollowersInclusive: Long?,
        val eligibleToApply: Boolean,
        val approvalChancePercent: Int,
        val giftChancePercent: Double
    )

    val TIER_POLICIES: List<VerificationTierPolicy> = listOf(
        VerificationTierPolicy(
            tierCode = "BELOW_1K",
            label = "Under 1K Followers",
            minFollowers = 0L,
            maxFollowersInclusive = 999L,
            eligibleToApply = false,
            approvalChancePercent = 0,
            giftChancePercent = 0.0
        ),
        VerificationTierPolicy(
            tierCode = "TIER_1K_2999",
            label = "1K – 2,999 Followers",
            minFollowers = 1_000L,
            maxFollowersInclusive = 2_999L,
            eligibleToApply = true,
            approvalChancePercent = 2,
            giftChancePercent = 0.25
        ),
        VerificationTierPolicy(
            tierCode = "TIER_3K_99K",
            label = "3K – 99,999 Followers",
            minFollowers = 3_000L,
            maxFollowersInclusive = 99_999L,
            eligibleToApply = true,
            approvalChancePercent = 5,
            giftChancePercent = 0.5
        ),
        VerificationTierPolicy(
            tierCode = "TIER_100K_999K",
            label = "100K – 999,999 Followers",
            minFollowers = 100_000L,
            maxFollowersInclusive = 999_999L,
            eligibleToApply = true,
            approvalChancePercent = 20,
            giftChancePercent = 1.0
        ),
        VerificationTierPolicy(
            tierCode = "TIER_1M_PLUS",
            label = "1M+ Followers",
            minFollowers = 1_000_000L,
            maxFollowersInclusive = null,
            eligibleToApply = true,
            approvalChancePercent = 50,
            giftChancePercent = 2.0
        )
    )

    fun resolveTierPolicy(followerCount: Long): VerificationTierPolicy {
        val safeFollowers = followerCount.coerceAtLeast(0L)
        return TIER_POLICIES.firstOrNull { policy ->
            safeFollowers >= policy.minFollowers &&
                (policy.maxFollowersInclusive == null || safeFollowers <= policy.maxFollowersInclusive)
        } ?: TIER_POLICIES.first()
    }

    data class VerificationEvaluation(
        val status: String, // APPROVED, REJECTED, GIFTED
        val isVerified: Boolean,
        val isGiftGrant: Boolean,
        val reason: String,
        val tierPolicy: VerificationTierPolicy
    )

    /**
     * Evaluates an application using [rollPercent] in [0.0, 100.0).
     * Rare Verification Gift is strictly capped and never granted below 1,000 followers.
     */
    fun evaluateApplication(
        followerCount: Long,
        rollPercent: Double = Random.nextDouble(0.0, 100.0),
        giftRollPercent: Double = Random.nextDouble(0.0, 100.0)
    ): VerificationEvaluation {
        val policy = resolveTierPolicy(followerCount)
        if (!policy.eligibleToApply) {
            return VerificationEvaluation(
                status = "REJECTED",
                isVerified = false,
                isGiftGrant = false,
                reason = "Requires at least 1,000 followers to apply for Blue Tick verification.",
                tierPolicy = policy
            )
        }
        if (giftRollPercent < policy.giftChancePercent) {
            return VerificationEvaluation(
                status = "GIFTED",
                isVerified = true,
                isGiftGrant = true,
                reason = "Rare Verification Gift unlocked! FameGram Editorial awarded your profile a Blue Tick.",
                tierPolicy = policy
            )
        }
        val approved = rollPercent < policy.approvalChancePercent.toDouble()
        return if (approved) {
            VerificationEvaluation(
                status = "APPROVED",
                isVerified = true,
                isGiftGrant = false,
                reason = "Approved under ${policy.label} (${policy.approvalChancePercent}% review tier).",
                tierPolicy = policy
            )
        } else {
            VerificationEvaluation(
                status = "REJECTED",
                isVerified = false,
                isGiftGrant = false,
                reason = "Not approved in this review cycle (${policy.label}: ${policy.approvalChancePercent}% approval odds). Keep growing and reapply.",
                tierPolicy = policy
            )
        }
    }
}
