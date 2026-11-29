package com.example

import com.example.engine.AccessCodeGrant
import com.example.engine.AccessCodeValidationResult
import com.example.engine.FollowerSimulationEngine
import com.example.engine.QuotaAction
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.ReelsCatalog
import com.example.engine.RelationshipTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuotaAndLoyaltyTest {

    @Test
    fun freeTierEnforcesAllFiveDailyLimitsAccurately() {
        val now = 1_750_000_000_000L

        assertEquals(20, QuotaAction.DIRECT_MESSAGE.freeDailyLimit)
        assertEquals(3, QuotaAction.POST.freeDailyLimit)
        assertEquals(5, QuotaAction.STORY.freeDailyLimit)
        assertEquals(100, QuotaAction.LIKE.freeDailyLimit)
        assertEquals(30, QuotaAction.COMMENT.freeDailyLimit)

        // 20 DMs within 24h blocks the 21st DM
        val dmTimestamps = List(20) { now - (it * 60_000L) }
        val dmBlocked = QuotaAndLoyaltyEngine.evaluate(
            action = QuotaAction.DIRECT_MESSAGE,
            recordedTimestamps = dmTimestamps,
            isPremium = false,
            nowMillis = now
        )
        assertFalse(dmBlocked.allowed)
        assertEquals(20, dmBlocked.used)
        assertEquals(0, dmBlocked.remaining)
        assertTrue(dmBlocked.resetInMillis > 0L)

        // 3 Posts within 24h blocks the 4th post
        val postBlocked = QuotaAndLoyaltyEngine.evaluate(
            action = QuotaAction.POST,
            recordedTimestamps = listOf(now - 3_600_000L, now - 1_800_000L, now - 60_000L),
            isPremium = false,
            nowMillis = now
        )
        assertFalse(postBlocked.allowed)
        assertEquals(3, postBlocked.used)
    }

    @Test
    fun rolling24HourWindowExpiresOldTimestampsAutomatically() {
        val now = 1_750_000_000_000L
        val over24HoursAgo = now - QuotaAndLoyaltyEngine.ROLLING_WINDOW_MS - 1_000L
        val timestamps = listOf(over24HoursAgo, over24HoursAgo, now - 5_000L)

        val status = QuotaAndLoyaltyEngine.evaluate(
            action = QuotaAction.POST,
            recordedTimestamps = timestamps,
            isPremium = false,
            nowMillis = now
        )
        assertTrue(status.allowed)
        assertEquals(1, status.used)
        assertEquals(2, status.remaining)
    }

    @Test
    fun premiumMembershipBypassesAllDailyQuotasAndStaysSeparateFromSandbox() {
        val now = 1_750_000_000_000L
        val heavyUsage = List(150) { now - (it * 1_000L) }

        QuotaAction.entries.forEach { action ->
            val premiumStatus = QuotaAndLoyaltyEngine.evaluate(
                action = action,
                recordedTimestamps = heavyUsage,
                isPremium = true,
                nowMillis = now
            )
            assertTrue(premiumStatus.allowed)
            assertTrue(premiumStatus.isUnlimited)
        }

        // Verify Sandbox pricing and secret code validation remain independent of Premium
        assertEquals("famegram_premium_monthly", QuotaAndLoyaltyEngine.PREMIUM_PRODUCT_ID)
        assertEquals(1999, QuotaAndLoyaltyEngine.PREMIUM_PRICE_INR)
        assertEquals("month", QuotaAndLoyaltyEngine.PREMIUM_BILLING_PERIOD)
        assertFalse(FollowerSimulationEngine.validateSandboxCode("premium"))
        assertFalse(FollowerSimulationEngine.validateSandboxCode("12345"))
        assertEquals(
            AccessCodeValidationResult.UnlockedDev(AccessCodeGrant.SANDBOX_ONE_YEAR),
            QuotaAndLoyaltyEngine.validateAccessCode("12345", isDebugBuild = true)
        )
    }

    @Test
    fun relationshipLoyaltyTiersAndSentimentDeltasWorkAcrossAllSixTiers() {
        assertEquals(RelationshipTier.STRANGER, QuotaAndLoyaltyEngine.tierForScore(0))
        assertEquals(RelationshipTier.ACQUAINTANCE, QuotaAndLoyaltyEngine.tierForScore(20))
        assertEquals(RelationshipTier.FRIEND, QuotaAndLoyaltyEngine.tierForScore(40))
        assertEquals(RelationshipTier.CLOSE_FRIEND, QuotaAndLoyaltyEngine.tierForScore(60))
        assertEquals(RelationshipTier.BEST_FRIEND, QuotaAndLoyaltyEngine.tierForScore(82))
        assertEquals(RelationshipTier.INNER_CIRCLE, QuotaAndLoyaltyEngine.tierForScore(96))

        val positiveDelta = QuotaAndLoyaltyEngine.evaluateMessageRelationshipDelta("Thank you! Love your work, let's collab soon!")
        val negativeDelta = QuotaAndLoyaltyEngine.evaluateMessageRelationshipDelta("That was fake and trash, hate this")
        assertTrue("Positive message should boost loyalty", positiveDelta > 0L)
        assertTrue("Hostile message should reduce loyalty", negativeDelta < 0L)
    }

    @Test
    fun audienceDemographicsSumTo100AndReelsCatalogHasValidStreams() {
        val demo = QuotaAndLoyaltyEngine.computeAudienceDemographics("Fashion", 250_000L)
        assertEquals(100, demo.ageGroups.sumOf { it.second })
        assertEquals(100, demo.topRegions.sumOf { it.second })

        assertTrue(ReelsCatalog.DISCOVERY_REELS.size >= 5)
        ReelsCatalog.DISCOVERY_REELS.forEach { reel ->
            assertTrue("Reel URL must be HTTPS MP4", reel.videoUrl.startsWith("https://"))
            assertTrue(reel.durationSeconds > 0L)
        }
    }
}
