package com.example.engine

import com.example.model.CoinTransaction
import com.example.model.CreatorPost
import com.example.model.DirectoryPersona
import com.example.model.GlobalAdminConfig
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import com.example.model.PromotionPlan
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToLong

data class PromotionEstimatePreview(
    val plan: PromotionPlan,
    val coinCost: Long,
    val durationHours: Long,
    val estimatedMinReach: Long,
    val estimatedMaxReach: Long,
    val discoveryMultiplier: Double,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val canAfford: Boolean,
    val disclaimer: String = "Estimated reach is an organic simulation estimate based on audience interest and content quality, never a guaranteed follower or like count."
) {
    val estimatedReachMin: Long get() = estimatedMinReach
    val estimatedReachMax: Long get() = estimatedMaxReach
}

data class PromotionTickDelta(
    val campaignId: String,
    val postId: String,
    val impressionsDelta: Long,
    val reachDelta: Long,
    val playsDelta: Long,
    val likesDelta: Long,
    val commentsDelta: Long,
    val sharesDelta: Long,
    val savesDelta: Long,
    val profileVisitsDelta: Long,
    val attributedFollowsDelta: Long,
    val shouldMarkCompleted: Boolean,
    val newLastUpdatedEpochMs: Long
) {
    val followsDelta: Long get() = attributedFollowsDelta
    val completedNow: Boolean get() = shouldMarkCompleted
    val newLastTickEpochMs: Long get() = newLastUpdatedEpochMs
}

data class WalletSummary(
    val currentBalance: Long = 0L,
    val totalEarned: Long = 0L,
    val totalSpent: Long = 0L,
    val purchasedCoins: Long = 0L,
    val earnedPromotionalCoins: Long = 0L,
    val promotionSpendTotal: Long = 0L,
    val dailyRewardTotal: Long = 0L,
    val milestoneRewardTotal: Long = 0L,
    val hasUnlimitedSandbox: Boolean = false
) {
    val earnedCoins: Long get() = totalEarned
    val spentCoins: Long get() = totalSpent
}

/**
 * Pure deterministic engine for Phase 2 (Post/Reel Promotions) and Phase 3 (Coin Wallet).
 *
 * Strictly enforces:
 * - Exact plan costs: Small = 150, Medium = 200, Large = 250 (or CEO-configured prices).
 * - Owner-only promotion eligibility.
 * - Zero instant fake likes/followers/views on purchase; promotions ONLY boost organic discovery
 *   over the campaign window and stop cleanly upon expiration.
 * - Clear separation between earned promotional coins and Google Play purchased coins.
 */
object PromotionAndWalletEngine {

    const val ONE_HOUR_MS = 60L * 60L * 1000L
    const val PROMO_TYPE_PROFILE = "PROFILE"

    fun buildProfilePromotionPreview(
        targetSlot: com.example.model.CreatorProfileSlot,
        plan: PromotionPlan,
        activeProfile: PlayerProfile,
        adminConfig: GlobalAdminConfig = GlobalAdminConfig(),
        nowMs: Long = System.currentTimeMillis()
    ): PromotionEstimatePreview {
        val cost = coinCostFor(plan, adminConfig)
        val crossShoutoutScale = 1.0 + ln(1.0 + activeProfile.followerCount.coerceAtLeast(0L).toDouble()) * 0.16
        val estMin = (plan.estimatedMinReach * crossShoutoutScale * 0.95).roundToLong().coerceAtLeast(180L)
        val estMax = (plan.estimatedMaxReach * crossShoutoutScale * 1.05).roundToLong().coerceAtLeast(estMin + 320L)
        return PromotionEstimatePreview(
            plan = plan,
            coinCost = cost,
            durationHours = plan.durationHours,
            estimatedMinReach = estMin,
            estimatedMaxReach = estMax,
            discoveryMultiplier = plan.discoveryMultiplier,
            startEpochMs = nowMs,
            endEpochMs = nowMs + plan.durationHours * ONE_HOUR_MS,
            canAfford = EntitlementResolver.canAffordVirtualSpend(activeProfile, cost, nowMs),
            disclaimer = "Cross-promotes @${targetSlot.username} across your audience & Discovery feed. Followers and reach grow organically over ${plan.durationHours}h."
        )
    }

    fun validateProfilePromotionLaunch(
        activeProfileId: String,
        targetSlot: com.example.model.CreatorProfileSlot,
        plan: PromotionPlan,
        costCoins: Long,
        currentCoins: Long,
        existingCampaigns: List<PromotionCampaign>,
        nowMs: Long = System.currentTimeMillis(),
        hasActiveSandbox: Boolean = false
    ): String? {
        if (targetSlot.id.isBlank() || targetSlot.id == activeProfileId) {
            return "Switch to another profile slot to cross-promote this account."
        }
        if (hasActivePromotionForPost(targetSlot.id, existingCampaigns, nowMs)) {
            return "@${targetSlot.username} already has an active cross-promotion running."
        }
        if (hasActiveSandbox) return null
        val effectiveCost = costCoins.coerceAtLeast(1L)
        if (currentCoins < effectiveCost) {
            return "Not enough Creator Coins for ${plan.title}. Need $effectiveCost coins (available: $currentCoins)."
        }
        return null
    }

    fun coinCostFor(plan: PromotionPlan, adminConfig: GlobalAdminConfig = GlobalAdminConfig()): Long {
        return when (plan) {
            PromotionPlan.SMALL -> adminConfig.promoSmallCoins.coerceAtLeast(10L)
            PromotionPlan.MEDIUM -> adminConfig.promoMediumCoins.coerceAtLeast(10L)
            PromotionPlan.LARGE -> adminConfig.promoLargeCoins.coerceAtLeast(10L)
        }
    }

    fun buildPreview(
        plan: PromotionPlan,
        post: CreatorPost,
        profile: PlayerProfile,
        adminConfig: GlobalAdminConfig = GlobalAdminConfig(),
        nowMs: Long = System.currentTimeMillis()
    ): PromotionEstimatePreview {
        val cost = coinCostFor(plan, adminConfig)
        val qualityFactor = (0.75 + (post.qualityScore.coerceIn(1L, 100L) / 140.0))
        val followerScale = (1.0 + kotlin.math.ln1p(profile.followerCount.coerceAtLeast(0L).toDouble()) * 0.14)
        val estMin = (plan.estimatedMinReach * qualityFactor * followerScale).roundToLong().coerceAtLeast(120L)
        val estMax = (plan.estimatedMaxReach * qualityFactor * followerScale).roundToLong().coerceAtLeast(estMin + 250L)
        val canAffordWithSandbox = EntitlementResolver.canAffordVirtualSpend(profile, cost, nowMs)
        return PromotionEstimatePreview(
            plan = plan,
            coinCost = cost,
            durationHours = plan.durationHours,
            estimatedMinReach = estMin,
            estimatedMaxReach = estMax,
            discoveryMultiplier = plan.discoveryMultiplier,
            startEpochMs = nowMs,
            endEpochMs = nowMs + plan.durationHours * ONE_HOUR_MS,
            canAfford = canAffordWithSandbox
        )
    }

    fun buildPreview(
        post: CreatorPost,
        plan: PromotionPlan,
        followerCount: Long,
        customCost: Long? = null,
        currentCoins: Long = 0L,
        hasActiveSandbox: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): PromotionEstimatePreview {
        val cost = customCost?.coerceAtLeast(10L) ?: plan.defaultCoinCost
        val qualityFactor = (0.75 + (post.qualityScore.coerceIn(1L, 100L) / 140.0))
        val followerScale = (1.0 + kotlin.math.ln1p(followerCount.coerceAtLeast(0L).toDouble()) * 0.14)
        val estMin = (plan.estimatedMinReach * qualityFactor * followerScale).roundToLong().coerceAtLeast(120L)
        val estMax = (plan.estimatedMaxReach * qualityFactor * followerScale).roundToLong().coerceAtLeast(estMin + 250L)
        return PromotionEstimatePreview(
            plan = plan,
            coinCost = cost,
            durationHours = plan.durationHours,
            estimatedMinReach = estMin,
            estimatedMaxReach = estMax,
            discoveryMultiplier = plan.discoveryMultiplier,
            startEpochMs = nowMs,
            endEpochMs = nowMs + plan.durationHours * ONE_HOUR_MS,
            canAfford = hasActiveSandbox || currentCoins >= cost
        )
    }

    fun validatePromotionLaunch(
        ownerUserId: String,
        contentOwnerUserId: String,
        contentId: String,
        plan: PromotionPlan,
        costCoins: Long,
        currentCoins: Long,
        existingCampaigns: List<PromotionCampaign>,
        nowMs: Long = System.currentTimeMillis(),
        hasActiveSandbox: Boolean = false
    ): String? {
        if (ownerUserId.isBlank() || contentOwnerUserId != ownerUserId) {
            return "You can only promote your own posts or reels."
        }
        if (contentId.isBlank()) {
            return "Unable to identify the content to promote."
        }
        if (hasActivePromotionForPost(contentId, existingCampaigns, nowMs)) {
            return "This post already has an active promotion running."
        }
        if (hasActiveSandbox) {
            return null
        }
        val effectiveCost = costCoins.coerceAtLeast(1L)
        if (currentCoins < effectiveCost) {
            return "Not enough Creator Coins for ${plan.title}. You need $effectiveCost coins (available: $currentCoins)."
        }
        return null
    }

    fun isOwnerEligibleToPromote(post: CreatorPost, currentUid: String): Boolean {
        return currentUid.isNotBlank() && post.userId == currentUid && post.status != "SCHEDULED"
    }

    fun hasActivePromotionForPost(
        postId: String,
        campaigns: List<PromotionCampaign>,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        return campaigns.any { it.contentId == postId && it.isCurrentlyActive(nowMs) }
    }

    fun buildIdempotencyKey(userId: String, postId: String, plan: PromotionPlan, nowMs: Long): String {
        val minuteBucket = nowMs / 60_000L
        return "promo_${userId.take(10)}_${postId.take(16)}_${plan.id}_$minuteBucket"
    }

    fun generateIdempotencyKey(
        userId: String,
        contentId: String,
        plan: PromotionPlan,
        nowMs: Long
    ): String = buildIdempotencyKey(userId, contentId, plan, nowMs)

    fun computeCampaignTick(
        campaign: PromotionCampaign,
        post: CreatorPost?,
        followerCount: Long,
        nowMs: Long = System.currentTimeMillis()
    ): PromotionTickDelta {
        val base = computeCampaignTick(campaign, post, nowMs)
        if (base != null) return base
        val endMs = campaign.endsAtEpochMs.takeIf { it > 0L } ?: nowMs
        return PromotionTickDelta(
            campaignId = campaign.id,
            postId = campaign.contentId,
            impressionsDelta = 0L,
            reachDelta = 0L,
            playsDelta = 0L,
            likesDelta = 0L,
            commentsDelta = 0L,
            sharesDelta = 0L,
            savesDelta = 0L,
            profileVisitsDelta = 0L,
            attributedFollowsDelta = 0L,
            shouldMarkCompleted = campaign.status == "ACTIVE" && nowMs >= endMs,
            newLastUpdatedEpochMs = campaign.lastTickEpochMs.coerceAtLeast(campaign.startedAtEpochMs)
        )
    }

    /**
     * Computes gradual organic discovery delivery for an active promotion campaign over elapsed time.
     * Never injects instant artificial spikes; stops cleanly when `nowMs >= expiresAtEpochMs`.
     */
    fun computeCampaignTick(
        campaign: PromotionCampaign,
        post: CreatorPost?,
        nowMs: Long = System.currentTimeMillis()
    ): PromotionTickDelta? {
        if (campaign.status != "ACTIVE") return null
        val startMs = campaign.startedAtEpochMs.takeIf { it > 0L } ?: (nowMs - 60_000L)
        val endMs = campaign.expiresAtEpochMs.takeIf { it > startMs } ?: (startMs + campaign.durationHours * ONE_HOUR_MS)
        val prevMs = campaign.lastUpdatedEpochMs.coerceIn(startMs, endMs)
        val effectiveNow = nowMs.coerceAtMost(endMs)
        val shouldComplete = nowMs >= endMs

        if (effectiveNow <= prevMs) {
            return if (shouldComplete) {
                PromotionTickDelta(
                    campaignId = campaign.id,
                    postId = campaign.postId,
                    impressionsDelta = 0L,
                    reachDelta = 0L,
                    playsDelta = 0L,
                    likesDelta = 0L,
                    commentsDelta = 0L,
                    sharesDelta = 0L,
                    savesDelta = 0L,
                    profileVisitsDelta = 0L,
                    attributedFollowsDelta = 0L,
                    shouldMarkCompleted = true,
                    newLastUpdatedEpochMs = endMs
                )
            } else null
        }

        val totalWindow = (endMs - startMs).coerceAtLeast(ONE_HOUR_MS)
        val elapsedFraction = (effectiveNow - prevMs).toDouble() / totalWindow.toDouble()
        val cumulativeFraction = ((effectiveNow - startMs).coerceAtLeast(0L).toDouble() / totalWindow.toDouble()).coerceIn(0.0, 1.0)
        val midEstimate = ((campaign.estimatedMinReach + campaign.estimatedMaxReach) / 2.0).coerceAtLeast(300.0)
        val qualityMod = ((post?.qualityScore ?: 72L).coerceIn(25L, 100L) / 75.0)
        // Deterministic per-step organic variance based on campaign & timestamp bucket
        val hashSeed = kotlin.math.abs((campaign.id.hashCode().toLong() * 31L) + (effectiveNow / 15_000L)) % 100L
        val organicVariance = 0.82 + (hashSeed / 260.0) // ~0.82..1.20

        val stepDelta = (midEstimate * elapsedFraction * qualityMod * organicVariance).roundToLong().coerceAtLeast(0L)
        val expectedCumulativeReach = (midEstimate * cumulativeFraction * qualityMod).roundToLong().coerceAtLeast(0L)
        val catchUpDelta = (expectedCumulativeReach - campaign.reach).coerceAtLeast(0L)
        val rawReachDelta = maxOf(stepDelta, catchUpDelta)
        val reachDelta = if (rawReachDelta == 0L && campaign.reach == 0L && (effectiveNow - startMs) >= 5_000L) {
            1L
        } else {
            rawReachDelta
        }
        val impressionsDelta = (reachDelta * 1.28).roundToLong().coerceAtLeast(reachDelta)
        val isVideoOrReel = campaign.contentType == "REEL" || campaign.contentType == "VIDEO"
        val playsDelta = if (isVideoOrReel) (impressionsDelta * 0.72).roundToLong() else 0L
        val likesDelta = (reachDelta * 0.085 * qualityMod).roundToLong()
        val commentsDelta = (likesDelta * 0.09).roundToLong()
        val sharesDelta = (likesDelta * 0.07).roundToLong()
        val savesDelta = (likesDelta * 0.11).roundToLong()
        val profileVisitsDelta = (reachDelta * 0.065).roundToLong()
        val attributedFollowsDelta = (profileVisitsDelta * 0.18 * qualityMod).roundToLong()

        return PromotionTickDelta(
            campaignId = campaign.id,
            postId = campaign.postId,
            impressionsDelta = impressionsDelta,
            reachDelta = reachDelta,
            playsDelta = playsDelta,
            likesDelta = likesDelta,
            commentsDelta = commentsDelta,
            sharesDelta = sharesDelta,
            savesDelta = savesDelta,
            profileVisitsDelta = profileVisitsDelta,
            attributedFollowsDelta = attributedFollowsDelta,
            shouldMarkCompleted = shouldComplete,
            newLastUpdatedEpochMs = effectiveNow
        )
    }

    fun computeWalletSummary(
        profile: PlayerProfile,
        transactions: List<CoinTransaction>
    ): WalletSummary = summarizeWallet(profile, transactions)

    fun summarizeWallet(
        profile: PlayerProfile,
        transactions: List<CoinTransaction>
    ): WalletSummary {
        val earnedFromTx = transactions.filter { it.amount > 0L }.sumOf { it.amount }
        val spentFromTx = transactions.filter { it.amount < 0L }.sumOf { kotlin.math.abs(it.amount) }
        val promoSpend = transactions
            .filter { it.category.equals("PROMOTION", ignoreCase = true) && it.amount < 0L }
            .sumOf { kotlin.math.abs(it.amount) }
        val dailyTotal = transactions
            .filter { it.category.equals("DAILY", ignoreCase = true) && it.amount > 0L }
            .sumOf { it.amount }
        val milestoneTotal = transactions
            .filter { it.category.equals("MILESTONE", ignoreCase = true) && it.amount > 0L }
            .sumOf { it.amount }
        val purchased = profile.purchasedCoins.coerceAtLeast(0L)
        val earnedPromoBalance = (profile.coins - purchased).coerceAtLeast(0L)
        return WalletSummary(
            currentBalance = profile.coins.coerceAtLeast(0L),
            totalEarned = max(profile.totalCoinsEarned, earnedFromTx),
            totalSpent = max(profile.totalCoinsSpent, spentFromTx),
            purchasedCoins = purchased,
            earnedPromotionalCoins = earnedPromoBalance,
            promotionSpendTotal = promoSpend,
            dailyRewardTotal = dailyTotal,
            milestoneRewardTotal = milestoneTotal,
            hasUnlimitedSandbox = EntitlementResolver.hasActiveSandbox(profile)
        )
    }
}

/**
 * Phase 4: Unified Content Discovery Ranking Engine for Home Feed, Reels, Search & Hashtags.
 *
 * Ranks content using:
 * - User interests & follows
 * - Engagement quality & freshness
 * - Active promotions (organic discovery boost multiplier)
 * - Viewing history (prioritizes unseen content on refresh without harsh random reshuffling)
 * - Explicit negative feedback (`notInterestedIds`)
 */
object ContentDiscoveryEngine {

    fun rankDirectoryFeed(
        personas: List<DirectoryPersona>,
        profile: PlayerProfile,
        seenIds: Set<String>,
        refreshSeed: Int
    ): List<DirectoryPersona> = rankDiscoveryPersonas(
        personas = personas,
        profile = profile,
        seenIds = seenIds,
        refreshGeneration = refreshSeed
    )

    fun rankDiscoveryPersonas(
        personas: List<DirectoryPersona>,
        profile: PlayerProfile,
        seenIds: Set<String>,
        refreshGeneration: Int
    ): List<DirectoryPersona> {
        val blocked = profile.blockedAccountIds.toSet()
        val notInterested = profile.notInterestedIds.toSet()
        val followed = profile.followingIds.toSet()
        val interestsLower = (profile.interests + profile.contentPreferences + profile.discoveryPriorityTags)
            .map { it.lowercase() }

        val eligible = personas.filter { it.id !in blocked && it.id !in notInterested }
        val baseRanked = eligible.sortedByDescending { p ->
            var score = 0.0
            // Unseen content gets top freshness boost on pull-to-refresh
            if (p.id !in seenIds) score += 35.0
            if (p.id in followed) score += 22.0
            val matchesInterest = interestsLower.any { tag ->
                p.niche.lowercase().contains(tag) ||
                    p.category.lowercase().contains(tag) ||
                    p.interests.any { it.lowercase().contains(tag) }
            }
            if (matchesInterest) score += 26.0
            if (profile.discoveryCreatorPreference == "WOMEN" && p.creatorGender == "WOMEN") score += 14.0
            if (profile.discoveryCreatorPreference == "MEN" && p.creatorGender == "MEN") score += 14.0
            if (profile.prioritizeCelebrities && p.verifiedSimulated) score += 10.0
            if (profile.prioritizeNewCreators && p.simulatedFollowers < 500_000L) score += 12.0
            // Realistic staggered AI creator publishing schedule: wave rotation based on refreshGeneration
            val scheduleWave = kotlin.math.abs((p.id.hashCode() + refreshGeneration * 17)) % 19
            score += (scheduleWave * 0.65)
            // Engagement quality signal
            score += kotlin.math.ln1p(p.samplePostLikes.toDouble()) * 0.8
            score
        }
        return baseRanked
    }

    fun rankReelsCatalog(
        reels: List<CuratedVideoReel>,
        profile: PlayerProfile,
        seenReelIds: Set<String>,
        refreshGeneration: Int
    ): List<CuratedVideoReel> {
        val blocked = profile.blockedAccountIds.toSet()
        val notInterested = profile.notInterestedIds.toSet()
        val followed = profile.followingIds.toSet()
        val interestsLower = (profile.interests + profile.contentPreferences).map { it.lowercase() }

        return reels
            .filter { it.personaId !in blocked && it.id !in notInterested && it.personaId !in notInterested }
            .sortedByDescending { r ->
                var score = 0.0
                if (r.id !in seenReelIds) score += 40.0
                if (r.personaId in followed) score += 24.0
                if (interestsLower.any { tag -> r.hashtags.any { it.lowercase().contains(tag) } || r.caption.lowercase().contains(tag) }) {
                    score += 22.0
                }
                score += (r.completionRatePct * 0.3)
                val wave = kotlin.math.abs((r.id.hashCode() + refreshGeneration * 13)) % 17
                score += wave * 0.5
                score
            }
    }

    /**
     * Generates a human-readable scheduled posting cadence label per simulated AI creator
     * so AI accounts never publish simultaneously in artificial bursts.
     */
    fun simulatedPostingScheduleLabel(personaId: String, nowMs: Long = System.currentTimeMillis()): String {
        val bucket = kotlin.math.abs(personaId.hashCode()) % 7
        val hoursAgo = ((nowMs / (60L * 60L * 1000L)) + bucket) % 18 + 1
        return "${hoursAgo}h ago"
    }
}
