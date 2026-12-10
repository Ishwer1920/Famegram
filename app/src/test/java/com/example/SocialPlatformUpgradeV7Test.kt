package com.example

import com.example.engine.ContentDiscoveryEngine
import com.example.engine.MediaLibraryCatalog
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.PromotionAndWalletEngine
import com.example.engine.WorldClockEngine
import com.example.model.AdminRolePreset
import com.example.model.CoinTransaction
import com.example.model.ContactRole
import com.example.model.CreatorPost
import com.example.model.DirectoryPersona
import com.example.model.NotificationPreferences
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import com.example.model.PromotionPlan
import com.example.notifications.NotificationChannels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SocialPlatformUpgradeV7Test {

    @Test
    fun promotionPlansMatchExact150_200_250PricingAndOwnerOnlyValidation() {
        assertEquals(150L, PromotionPlan.SMALL.defaultCoinCost)
        assertEquals(200L, PromotionPlan.MEDIUM.defaultCoinCost)
        assertEquals(250L, PromotionPlan.LARGE.defaultCoinCost)

        val ownerUid = "creator_owner_1"
        val nowMs = 1_750_000_000_000L

        // Rejects non-owner promotion attempts
        val nonOwnerErr = PromotionAndWalletEngine.validatePromotionLaunch(
            ownerUserId = ownerUid,
            contentOwnerUserId = "other_creator_99",
            contentId = "post_abc",
            plan = PromotionPlan.SMALL,
            costCoins = 150L,
            currentCoins = 500L,
            existingCampaigns = emptyList(),
            nowMs = nowMs
        )
        assertNotNull(nonOwnerErr)
        assertTrue(nonOwnerErr!!.contains("own posts", ignoreCase = true))

        // Rejects insufficient coin balance
        val lowCoinsErr = PromotionAndWalletEngine.validatePromotionLaunch(
            ownerUserId = ownerUid,
            contentOwnerUserId = ownerUid,
            contentId = "post_abc",
            plan = PromotionPlan.MEDIUM,
            costCoins = 200L,
            currentCoins = 150L,
            existingCampaigns = emptyList(),
            nowMs = nowMs
        )
        assertNotNull(lowCoinsErr)
        assertTrue(lowCoinsErr!!.contains("Not enough", ignoreCase = true))

        // Rejects duplicate active campaign on same post
        val activePromo = PromotionCampaign(
            id = "promo_existing",
            userId = ownerUid,
            contentId = "post_abc",
            planId = "SMALL",
            coinsSpent = 150L,
            status = "ACTIVE",
            startedAtEpochMs = nowMs - 60_000L,
            endsAtEpochMs = nowMs + 23L * PromotionAndWalletEngine.ONE_HOUR_MS
        )
        val dupErr = PromotionAndWalletEngine.validatePromotionLaunch(
            ownerUserId = ownerUid,
            contentOwnerUserId = ownerUid,
            contentId = "post_abc",
            plan = PromotionPlan.SMALL,
            costCoins = 150L,
            currentCoins = 500L,
            existingCampaigns = listOf(activePromo),
            nowMs = nowMs
        )
        assertNotNull(dupErr)
        assertTrue(dupErr!!.contains("active promotion", ignoreCase = true))

        // Accepts valid owner promotion
        val validErr = PromotionAndWalletEngine.validatePromotionLaunch(
            ownerUserId = ownerUid,
            contentOwnerUserId = ownerUid,
            contentId = "post_new",
            plan = PromotionPlan.LARGE,
            costCoins = 250L,
            currentCoins = 300L,
            existingCampaigns = listOf(activePromo),
            nowMs = nowMs
        )
        assertNull(validErr)

        // Idempotency key is deterministic within the same minute bucket
        val key1 = PromotionAndWalletEngine.generateIdempotencyKey(ownerUid, "post_new", PromotionPlan.LARGE, nowMs)
        val key2 = PromotionAndWalletEngine.generateIdempotencyKey(ownerUid, "post_new", PromotionPlan.LARGE, nowMs + 10_000L)
        assertEquals(key1, key2)
    }

    @Test
    fun promotionTickDeliversOrganicGradualGrowthAndStopsCleanlyAtExpiration() {
        val startMs = 1_750_000_000_000L
        val endMs = startMs + 24L * PromotionAndWalletEngine.ONE_HOUR_MS
        val post = CreatorPost(
            id = "reel_1",
            userId = "owner_1",
            mediaType = "REEL",
            qualityScore = 84L
        )
        val campaign = PromotionCampaign(
            id = "promo_1",
            userId = "owner_1",
            contentId = "reel_1",
            contentType = "REEL",
            planId = "SMALL",
            coinsSpent = 150L,
            durationHours = 24L,
            estimatedReachMin = 1_200L,
            estimatedReachMax = 3_000L,
            status = "ACTIVE",
            startedAtEpochMs = startMs,
            endsAtEpochMs = endMs,
            lastTickEpochMs = startMs
        )

        // At launch (0 elapsed time), zero instant fake stats are granted
        val zeroTick = PromotionAndWalletEngine.computeCampaignTick(campaign, post, followerCount = 500L, nowMs = startMs)
        assertEquals(0L, zeroTick.impressionsDelta)
        assertEquals(0L, zeroTick.reachDelta)
        assertEquals(0L, zeroTick.likesDelta)
        assertFalse(zeroTick.shouldMarkCompleted)

        // After 2 hours elapsed, gradual organic discovery occurs without completing early
        val midTick = PromotionAndWalletEngine.computeCampaignTick(
            campaign,
            post,
            followerCount = 500L,
            nowMs = startMs + 2L * PromotionAndWalletEngine.ONE_HOUR_MS
        )
        assertTrue(midTick.impressionsDelta > 0L)
        assertTrue(midTick.reachDelta > 0L)
        assertTrue(midTick.impressionsDelta >= midTick.reachDelta)
        assertTrue(midTick.playsDelta > 0L)
        assertFalse(midTick.shouldMarkCompleted)

        // Past expiration, marks completed cleanly and never over-delivers after lastTickEpochMs == endMs
        val expiredCampaign = campaign.copy(lastTickEpochMs = endMs)
        val expiredTick = PromotionAndWalletEngine.computeCampaignTick(
            expiredCampaign,
            post,
            followerCount = 500L,
            nowMs = endMs + PromotionAndWalletEngine.ONE_HOUR_MS
        )
        assertEquals(0L, expiredTick.impressionsDelta)
        assertEquals(0L, expiredTick.reachDelta)
        assertTrue(expiredTick.shouldMarkCompleted)
    }

    @Test
    fun coinWalletSeparatesEarnedSpentAndPurchasedCoinsAccurately() {
        val profile = PlayerProfile(
            userId = "u1",
            coins = 450L,
            purchasedCoins = 100L,
            totalCoinsEarned = 500L,
            totalCoinsSpent = 150L
        )
        val txs = listOf(
            CoinTransaction(userId = "u1", title = "Daily Login", category = "DAILY", amount = 50L, balanceAfter = 50L),
            CoinTransaction(userId = "u1", title = "100 Followers Milestone", category = "MILESTONE", amount = 100L, balanceAfter = 150L),
            CoinTransaction(userId = "u1", title = "Promote Reel (SMALL)", category = "PROMOTION", amount = -150L, balanceAfter = 450L)
        )
        val summary = PromotionAndWalletEngine.summarizeWallet(profile, txs)
        assertEquals(450L, summary.currentBalance)
        assertEquals(100L, summary.purchasedCoins)
        assertEquals(350L, summary.earnedPromotionalCoins)
        assertEquals(500L, summary.totalEarned)
        assertEquals(150L, summary.totalSpent)
        assertEquals(150L, summary.promotionSpendTotal)
        assertEquals(50L, summary.dailyRewardTotal)
        assertEquals(100L, summary.milestoneRewardTotal)
    }

    private fun testPersona(
        id: String,
        name: String,
        handle: String,
        category: String,
        niche: String,
        interests: List<String> = listOf(niche),
        samplePostLikes: Long = 500L
    ) = DirectoryPersona(
        id = id,
        name = name,
        handle = handle,
        role = ContactRole.INFLUENCER,
        region = "Global",
        niche = niche,
        bio = "Creator bio",
        simulatedFollowers = 25_000L,
        simulatedFollowing = 400L,
        avatarColorHex = "#3A5A8C",
        accentColorHex = "#F4A261",
        initials = name.take(2).uppercase(),
        personalityPrompt = "Friendly creator",
        collabMinFollowers = 1_000L,
        verifiedSimulated = true,
        samplePostCaption = "New upload",
        samplePostMediaKey = "preset_studio",
        samplePostLikes = samplePostLikes,
        sampleStoryText = "BTS",
        openerMessage = "Hey!",
        interests = interests,
        category = category
    )

    @Test
    fun contentDiscoveryRanksUnseenInterestedCreatorsHigherAndFiltersNotInterested() {
        val p1 = testPersona(
            id = "p_seen_tech",
            name = "Dev Seen",
            handle = "dev.seen",
            category = "Technology",
            niche = "Tech",
            samplePostLikes = 500L
        )
        val p2 = testPersona(
            id = "p_unseen_photo",
            name = "Maya Unseen",
            handle = "maya.lens",
            category = "Photography",
            niche = "Street Photography",
            interests = listOf("Photography"),
            samplePostLikes = 400L
        )
        val p3 = testPersona(
            id = "p_hidden",
            name = "Hidden Creator",
            handle = "hidden.user",
            category = "Photography",
            niche = "Photography",
            samplePostLikes = 10_000L
        )
        val profile = PlayerProfile(
            userId = "u1",
            interests = listOf("Photography"),
            notInterestedIds = listOf("p_hidden")
        )
        val ranked = ContentDiscoveryEngine.rankDirectoryFeed(
            personas = listOf(p1, p2, p3),
            profile = profile,
            seenIds = setOf("p_seen_tech"),
            refreshSeed = 1
        )
        assertEquals(2, ranked.size)
        assertFalse(ranked.any { it.id == "p_hidden" })
        assertEquals("p_unseen_photo", ranked.first().id)
    }

    @Test
    fun eightNotificationChannelsAndEighteenGranularPreferencesRouteCorrectly() {
        assertEquals(NotificationChannels.CHANNEL_MESSAGES, NotificationChannels.channelForType("DM"))
        assertEquals(NotificationChannels.CHANNEL_CALLS, NotificationChannels.channelForType("CALL"))
        assertEquals(NotificationChannels.CHANNEL_SOCIAL_ACTIVITY, NotificationChannels.channelForType("LIKE"))
        assertEquals(NotificationChannels.CHANNEL_REELS_STORIES, NotificationChannels.channelForType("REEL"))
        assertEquals(NotificationChannels.CHANNEL_CREATOR_OPPORTUNITIES, NotificationChannels.channelForType("BRAND"))
        assertEquals(NotificationChannels.CHANNEL_LIVE_ACTIVITY, NotificationChannels.channelForType("LIVE"))
        assertEquals(NotificationChannels.CHANNEL_ADMIN_ANNOUNCEMENTS, NotificationChannels.channelForType("ANNOUNCEMENT"))
        assertEquals(NotificationChannels.CHANNEL_IMPORTANT_UPDATES, NotificationChannels.channelForType("SECURITY"))

        val mutedLikesPrefs = NotificationPreferences(
            pushMasterEnabled = true,
            postLikes = false,
            postShares = false,
            adminAnnouncements = false,
            importantAccountUpdates = true
        )
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(mutedLikesPrefs, "LIKE"))
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(mutedLikesPrefs, "SHARE"))
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(mutedLikesPrefs, "ANNOUNCEMENT"))
        assertTrue(WorldClockEngine.isNotificationTypeEnabled(mutedLikesPrefs, "SECURITY"))
    }

    @Test
    fun mediaLibraryZeroToStarMilestonesAndAdminRolePresetsAreComplete() {
        // 8 cohesive curated categories + "All" (9 total) and 18+ curated presets
        assertEquals(9, MediaLibraryCatalog.CATEGORIES.size)
        assertTrue(MediaLibraryCatalog.ASSETS.size >= 18)

        // 13 creator progression milestones from 10 followers up to 100M
        assertEquals(13, MilestoneAndTaskCatalog.MILESTONES.size)
        assertEquals(10L, MilestoneAndTaskCatalog.MILESTONES.first().requiredFollowers)
        assertEquals(100_000_000L, MilestoneAndTaskCatalog.MILESTONES.last().requiredFollowers)

        val starterProfile = PlayerProfile(userId = "u1", followerCount = 120L, bio = "Creator", avatarPreset = "preset_studio")
        val zeroToStar = MilestoneAndTaskCatalog.evaluateZeroToStarAchievements(
            profile = starterProfile,
            postsCount = 1,
            hasViralReel = false,
            hasCollab = false,
            hasBrandOffer = false,
            hasCompletedLive = false
        )
        assertTrue(zeroToStar.size >= 6)
        assertTrue(zeroToStar.any { it.achieved })

        // Admin RBAC presets cover CEO, Super Admin, Admin, Developer, Moderator, Support, Analytics Manager, Custom
        assertEquals(8, AdminRolePreset.entries.size)
        assertTrue(AdminRolePreset.CEO.defaultPermissions.contains(com.example.model.AdminPermission.TEAM_INVITE.key))
        assertFalse(AdminRolePreset.SUPPORT.defaultPermissions.contains(com.example.model.AdminPermission.TEAM_INVITE.key))
    }
}
