package com.example

import com.example.engine.AccessCodeGrant
import com.example.engine.AccessCodeValidationResult
import com.example.engine.CelebrityCatalog
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.WorldClockEngine
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.NotificationPreferences
import com.example.model.PlayerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldClockAndNotificationsTest {

    @Test
    fun postCumulativeFraction_isMonotonicMultiDayAndNeverDumpsInstantly() {
        val f0 = WorldClockEngine.postCumulativeFraction(0L)
        val f30s = WorldClockEngine.postCumulativeFraction(30_000L)
        val f10m = WorldClockEngine.postCumulativeFraction(10L * WorldClockEngine.ONE_MINUTE_MS)
        val f1h = WorldClockEngine.postCumulativeFraction(WorldClockEngine.ONE_HOUR_MS)
        val f6h = WorldClockEngine.postCumulativeFraction(6L * WorldClockEngine.ONE_HOUR_MS)
        val f24h = WorldClockEngine.postCumulativeFraction(WorldClockEngine.ONE_DAY_MS)
        val f3d = WorldClockEngine.postCumulativeFraction(3L * WorldClockEngine.ONE_DAY_MS)
        val f7d = WorldClockEngine.postCumulativeFraction(WorldClockEngine.SEVEN_DAYS_MS)
        val f30d = WorldClockEngine.postCumulativeFraction(30L * WorldClockEngine.ONE_DAY_MS)

        assertEquals(0.0, f0, 0.0001)
        // Must NOT dump instantly in the first 30 seconds
        assertTrue("30s fraction should be tiny (< 1%)", f30s < 0.01)
        assertEquals(0.03, f10m, 0.001)
        assertEquals(0.12, f1h, 0.001)
        assertEquals(0.36, f6h, 0.001)
        assertEquals(0.72, f24h, 0.001)
        assertEquals(0.89, f3d, 0.001)
        assertEquals(0.97, f7d, 0.001)
        assertTrue("30d fraction should exceed 7d and cap <= 1.0", f30d > f7d && f30d <= 1.0)
    }

    @Test
    fun storyCumulativeFraction_spans24HoursAndClampsAtExpiry() {
        val f0 = WorldClockEngine.storyCumulativeFraction(0L)
        val f15m = WorldClockEngine.storyCumulativeFraction(15L * WorldClockEngine.ONE_MINUTE_MS)
        val f1h = WorldClockEngine.storyCumulativeFraction(WorldClockEngine.ONE_HOUR_MS)
        val f6h = WorldClockEngine.storyCumulativeFraction(6L * WorldClockEngine.ONE_HOUR_MS)
        val f24h = WorldClockEngine.storyCumulativeFraction(WorldClockEngine.ONE_DAY_MS)
        val f48h = WorldClockEngine.storyCumulativeFraction(2L * WorldClockEngine.ONE_DAY_MS)

        assertEquals(0.0, f0, 0.0001)
        assertEquals(0.06, f15m, 0.001)
        assertEquals(0.24, f1h, 0.001)
        assertEquals(0.62, f6h, 0.001)
        assertEquals(1.0, f24h, 0.001)
        assertEquals(1.0, f48h, 0.001)
    }

    @Test
    fun computePostProgressDelta_isGradualAndPreventsDuplicateReplay() {
        val t0 = 1_750_000_000_000L
        val post = CreatorPost(
            id = "post_gradual_1",
            caption = "Cinematic golden hour reel",
            mediaType = "REEL",
            qualityScore = 88L,
            publishedEpochMs = t0,
            lastSimulatedEpochMs = t0,
            targetViews = 10_000L,
            targetLikes = 1_000L,
            targetComments = 100L,
            targetShares = 80L,
            targetFollowers = 200L
        )

        val deltaAfter1h = WorldClockEngine.computePostProgressDelta(
            post = post,
            effectiveNowMs = t0 + WorldClockEngine.ONE_HOUR_MS,
            knownFollowerHandles = listOf("its_riya", "maya.vibes")
        )
        assertTrue(deltaAfter1h.hasAnyChange)
        assertEquals(1_200L, deltaAfter1h.viewsDelta)
        assertEquals(120L, deltaAfter1h.likesDelta)
        assertEquals(12L, deltaAfter1h.commentsDelta)
        assertEquals(24L, deltaAfter1h.followersDelta)

        // Apply delta and re-run at the exact same timestamp: MUST yield zero delta (no duplication)
        val updatedPost = post.copy(
            viewsCount = post.viewsCount + deltaAfter1h.viewsDelta,
            likesCount = post.likesCount + deltaAfter1h.likesDelta,
            commentsCount = post.commentsCount + deltaAfter1h.commentsDelta,
            sharesCount = post.sharesCount + deltaAfter1h.sharesDelta,
            lastSimulatedEpochMs = deltaAfter1h.newLastSimulatedEpochMs
        )
        val duplicateCheck = WorldClockEngine.computePostProgressDelta(
            post = updatedPost,
            effectiveNowMs = t0 + WorldClockEngine.ONE_HOUR_MS,
            knownFollowerHandles = listOf("its_riya")
        )
        assertFalse(duplicateCheck.hasAnyChange)
        assertEquals(0L, duplicateCheck.viewsDelta)
        assertEquals(0L, duplicateCheck.likesDelta)
    }

    @Test
    fun computeOfflineCatchUp_advancesPostsStoriesAndTriggersOfflineEvents() {
        val t0 = 1_750_000_000_000L
        val post = CreatorPost(
            id = "p_offline",
            mediaType = "REEL",
            publishedEpochMs = t0,
            lastSimulatedEpochMs = t0,
            targetViews = 5_000L,
            targetLikes = 500L,
            targetComments = 40L,
            targetShares = 30L,
            targetFollowers = 100L
        )
        val story = CreatorStory(
            id = "s_offline",
            publishedEpochMs = t0,
            expiresAtEpochMs = t0 + WorldClockEngine.ONE_DAY_MS,
            lastSimulatedEpochMs = t0,
            targetViews = 400L,
            targetReactions = 60L,
            targetFollowers = 15L
        )

        val summary = WorldClockEngine.computeOfflineCatchUp(
            lastSyncEpochMs = t0,
            realNowMs = t0 + 6L * WorldClockEngine.ONE_HOUR_MS,
            speedMultiplier = 1L,
            posts = listOf(post),
            stories = listOf(story),
            currentFollowers = 10_000L,
            knownFollowerHandles = listOf("maya.vibes", "arjun.creates")
        )

        assertTrue(summary.hasMeaningfulEvents)
        assertTrue(summary.totalNewLikes > 0L)
        assertTrue(summary.totalNewReelViews > 0L)
        assertTrue(summary.totalNewStoryViews > 0L)
        assertTrue(summary.returningFollowers > 0L)
        assertNotNull(summary.triggerOfflineAiPersonaId)
        assertTrue(summary.triggerCollabInvite)

        // Short 10-minute absence must not trigger offline AI DM or collab invite
        val shortSummary = WorldClockEngine.computeOfflineCatchUp(
            lastSyncEpochMs = t0,
            realNowMs = t0 + 10L * WorldClockEngine.ONE_MINUTE_MS,
            speedMultiplier = 1L,
            posts = listOf(post),
            stories = listOf(story),
            currentFollowers = 10_000L,
            knownFollowerHandles = emptyList()
        )
        assertNull(shortSummary.triggerOfflineAiPersonaId)
        assertFalse(shortSummary.triggerCollabInvite)
    }

    @Test
    fun quietHoursAndNotificationCategories_evaluateAccurately() {
        val overnight = NotificationPreferences(
            quietHoursEnabled = true,
            quietHoursStartHour = 23,
            quietHoursEndHour = 7
        )
        assertTrue(WorldClockEngine.isInQuietHours(overnight, 23))
        assertTrue(WorldClockEngine.isInQuietHours(overnight, 2))
        assertFalse(WorldClockEngine.isInQuietHours(overnight, 7))
        assertFalse(WorldClockEngine.isInQuietHours(overnight, 14))

        val daytime = NotificationPreferences(
            quietHoursEnabled = true,
            quietHoursStartHour = 13,
            quietHoursEndHour = 15
        )
        assertTrue(WorldClockEngine.isInQuietHours(daytime, 14))
        assertFalse(WorldClockEngine.isInQuietHours(daytime, 16))

        val disabled = overnight.copy(quietHoursEnabled = false)
        assertFalse(WorldClockEngine.isInQuietHours(disabled, 1))

        val selectivePrefs = NotificationPreferences(
            newFollowers = false,
            postLikes = true,
            comments = false,
            reelEngagement = true,
            storyActivity = false,
            directMessages = true,
            aiMessages = false,
            collaborations = true,
            brandOpportunities = false,
            creatorMilestones = true,
            dailyRewards = false,
            events = true
        )
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "FOLLOW"))
        assertTrue(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "LIKE"))
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "COMMENT"))
        assertTrue(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "REEL"))
        assertTrue(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "VIRAL"))
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "STORY"))
        assertTrue(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "DM"))
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "AI_DM"))
        assertTrue(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "COLLAB"))
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "BRAND"))
        assertTrue(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "MILESTONE"))
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "DAILY"))
        assertTrue(WorldClockEngine.isNotificationTypeEnabled(selectivePrefs, "EVENT"))
    }

    @Test
    fun accessCodes_validateAllThreeCodesAndGateReleaseBuilds() {
        val wastedRes = QuotaAndLoyaltyEngine.validateAccessCode("wasted", isDebugBuild = true)
        assertTrue(wastedRes is AccessCodeValidationResult.UnlockedDev)
        val wastedGrant = (wastedRes as AccessCodeValidationResult.UnlockedDev).grant
        assertEquals(AccessCodeGrant.LIFETIME_ALL, wastedGrant)
        assertTrue(wastedGrant.grantsPremium && wastedGrant.premiumLifetime)
        assertTrue(wastedGrant.grantsSandbox && wastedGrant.sandboxLifetime)

        val sandboxRes = QuotaAndLoyaltyEngine.validateAccessCode("12345", isDebugBuild = true)
        assertTrue(sandboxRes is AccessCodeValidationResult.UnlockedDev)
        val sandboxGrant = (sandboxRes as AccessCodeValidationResult.UnlockedDev).grant
        assertEquals(AccessCodeGrant.SANDBOX_ONE_YEAR, sandboxGrant)
        assertFalse(sandboxGrant.grantsPremium)
        assertTrue(sandboxGrant.grantsSandbox && !sandboxGrant.sandboxLifetime)
        assertEquals(QuotaAndLoyaltyEngine.SANDBOX_ONE_YEAR_DURATION_MS, sandboxGrant.sandboxDurationMs)

        val premiumRes = QuotaAndLoyaltyEngine.validateAccessCode("1234", isDebugBuild = true)
        assertTrue(premiumRes is AccessCodeValidationResult.UnlockedDev)
        val premiumGrant = (premiumRes as AccessCodeValidationResult.UnlockedDev).grant
        assertEquals(AccessCodeGrant.PREMIUM_ONE_MONTH, premiumGrant)
        assertTrue(premiumGrant.grantsPremium && !premiumGrant.premiumLifetime)
        assertFalse(premiumGrant.grantsSandbox)
        assertEquals(QuotaAndLoyaltyEngine.PREMIUM_SUBSCRIPTION_DURATION_MS, premiumGrant.premiumDurationMs)

        val invalidRes = QuotaAndLoyaltyEngine.validateAccessCode("not-a-code", isDebugBuild = true)
        assertTrue(invalidRes is AccessCodeValidationResult.Invalid)

        val releaseRes = QuotaAndLoyaltyEngine.validateAccessCode("wasted", isDebugBuild = false)
        assertEquals(AccessCodeValidationResult.RequiresBackendValidation, releaseRes)
    }

    @Test
    fun premiumAndSandboxEntitlements_remainStrictlySeparateAndHonorExpiry() {
        val now = 1_750_000_000_000L

        // Premium active does NOT unlock Sandbox
        val premiumOnly = PlayerProfile(
            isPremium = true,
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = now + 86_400_000L,
            sandboxUnlimited = false
        )
        assertTrue(QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(premiumOnly, now))
        assertFalse(QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(premiumOnly, now))

        // Sandbox lifetime does NOT unlock Premium
        val sandboxLifetime = PlayerProfile(
            isPremium = false,
            sandboxUnlimited = true,
            sandboxExpiresAtEpochMs = 0L
        )
        assertFalse(QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(sandboxLifetime, now))
        assertTrue(QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(sandboxLifetime, now))

        // Expired 1-year Sandbox is denied
        val sandboxExpired = PlayerProfile(
            sandboxUnlimited = true,
            sandboxExpiresAtEpochMs = now - 1_000L
        )
        assertFalse(QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(sandboxExpired, now))

        // Active 1-year Sandbox is granted
        val sandboxActive = PlayerProfile(
            sandboxUnlimited = true,
            sandboxExpiresAtEpochMs = now + 10_000L
        )
        assertTrue(QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(sandboxActive, now))
    }

    @Test
    fun celebrityDirectory_coversAll12RequestedCategories() {
        val categories = CelebrityCatalog.DIRECTORY_CATEGORIES.filter { it != "All" }
        assertEquals(12, categories.size)
        categories.forEach { cat ->
            val matched = CelebrityCatalog.DIRECTORY.filter { CelebrityCatalog.matchesCategory(it, cat) }
            assertTrue("Expected at least one persona in category '$cat'", matched.isNotEmpty())
        }
    }
}
