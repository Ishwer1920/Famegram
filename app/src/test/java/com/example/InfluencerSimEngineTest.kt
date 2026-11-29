package com.example

import com.example.engine.AccessCodeGrant
import com.example.engine.AccessCodeValidationResult
import com.example.engine.CelebrityCatalog
import com.example.engine.FollowerSimulationEngine
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.QuotaAndLoyaltyEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class InfluencerSimEngineTest {

    @Test
    fun `sandbox follower calculator matches exact 2 coins per follower formula across all tiers`() {
        val tiers = mapOf(
            100L to 200L,
            500L to 1_000L,
            1_000L to 2_000L,
            5_000L to 10_000L,
            10_000L to 20_000L,
            50_000L to 100_000L,
            100_000L to 200_000L,
            1_000_000L to 2_000_000L,
            10_000_000L to 20_000_000L
        )

        tiers.forEach { (followers, expectedCoins) ->
            val quote = FollowerSimulationEngine.calculateFollowerPurchase(
                currentFollowers = 500L,
                requestedFollowers = followers,
                currentCoins = expectedCoins + 100L,
                unlimitedSandbox = false
            )
            assertEquals(expectedCoins, quote.totalCost)
            assertEquals(100L, quote.remainingCoins)
            assertTrue(quote.canAfford)
        }
    }

    @Test
    fun `normal sandbox blocks purchase when coins are insufficient and unlimited sandbox bypasses deduction`() {
        val normalInsufficient = FollowerSimulationEngine.calculateFollowerPurchase(
            currentFollowers = 0L,
            requestedFollowers = 100_000L,
            currentCoins = 500L,
            unlimitedSandbox = false
        )
        assertEquals(200_000L, normalInsufficient.totalCost)
        assertFalse(normalInsufficient.canAfford)

        val unlimitedQuote = FollowerSimulationEngine.calculateFollowerPurchase(
            currentFollowers = 0L,
            requestedFollowers = 10_000_000L,
            currentCoins = 0L,
            unlimitedSandbox = true
        )
        assertEquals(20_000_000L, unlimitedQuote.totalCost)
        assertTrue(unlimitedQuote.canAfford)
        assertEquals(0L, unlimitedQuote.remainingCoins)
    }

    @Test
    fun `sandbox secret code removes raw client bypass and validates scoped debug codes only`() {
        assertFalse(FollowerSimulationEngine.validateSandboxCode("12345"))
        assertFalse(FollowerSimulationEngine.validateSandboxCode("cheat"))
        assertFalse(FollowerSimulationEngine.validateSandboxCode(""))
        assertEquals(
            AccessCodeValidationResult.UnlockedDev(AccessCodeGrant.SANDBOX_ONE_MONTH),
            QuotaAndLoyaltyEngine.validateAccessCode("  sandbox30 ", isDebugBuild = true)
        )
        assertEquals(
            AccessCodeValidationResult.RequiresBackendValidation,
            QuotaAndLoyaltyEngine.validateAccessCode("sandbox30", isDebugBuild = false)
        )
    }

    @Test
    fun `generated followers have realistic human usernames and never bot patterns`() {
        val generated = FollowerSimulationEngine.generateSimulatedFollowers(
            ownerUserId = "test_uid",
            count = 50,
            source = "SANDBOX",
            seedOffset = 42L
        )
        assertEquals(50, generated.size)
        val botRegex = Regex("^(user|bot)\\d+$", RegexOption.IGNORE_CASE)
        generated.forEach { follower ->
            assertFalse("Handle should not look like bot: ${follower.username}", botRegex.matches(follower.username))
            assertTrue(follower.username.length >= 4)
            assertTrue(follower.bio.isNotBlank())
            assertTrue(follower.interests.isNotEmpty())
            assertTrue(follower.engagementRatePct in 1L..100L)
        }
    }

    @Test
    fun `engagement simulation uses natural probabilities rather than 100 percent follower likes`() {
        val photoSim = FollowerSimulationEngine.simulatePostEngagement(
            currentFollowers = 100_000L,
            reputation = 50L,
            existingPostsCount = 5,
            caption = "Golden hour rooftop studio shot!",
            hashtags = listOf("#lifestyle", "#creator"),
            location = "Mumbai",
            taggedUsers = listOf("@its_riya"),
            audioTrack = "",
            isReel = false,
            knownFollowerHandles = listOf("arjun.creates", "its_riya"),
            random = Random(42L)
        )
        assertTrue(photoSim.likesCount > 0L)
        assertTrue("Standard photo likes should be a realistic fraction of followers", photoSim.likesCount < 45_000L)
        assertTrue(photoSim.sampleComments.isNotEmpty())

        val reelSim = FollowerSimulationEngine.simulatePostEngagement(
            currentFollowers = 100_000L,
            reputation = 50L,
            existingPostsCount = 5,
            caption = "Golden hour rooftop studio vlog!",
            hashtags = listOf("#lifestyle", "#reels", "#creator"),
            location = "Mumbai",
            taggedUsers = listOf("@its_riya"),
            audioTrack = "Midnight Neon Pulse",
            isReel = true,
            knownFollowerHandles = listOf("arjun.creates", "its_riya"),
            random = Random(1234L)
        )
        assertTrue(reelSim.likesCount > 0L)
        assertTrue(reelSim.viewsCount >= reelSim.likesCount)
        assertTrue("Likes should remain a natural fraction of views", reelSim.likesCount <= (reelSim.viewsCount * 0.40).toLong())
        assertTrue(reelSim.avgWatchSeconds in 8L..60L)
        assertTrue(reelSim.sampleComments.isNotEmpty())
    }

    @Test
    fun `milestone ladder and celebrity directory contain all required tiers and handles`() {
        assertEquals(13, MilestoneAndTaskCatalog.MILESTONES.size)
        assertEquals("First 10 Followers", MilestoneAndTaskCatalog.currentMilestoneFor(10L)?.title)
        assertEquals("New Creator", MilestoneAndTaskCatalog.currentMilestoneFor(100L)?.title)
        assertEquals("Verified-Style Influencer", MilestoneAndTaskCatalog.currentMilestoneFor(10_000L)?.title)
        assertEquals("Social Media Star", MilestoneAndTaskCatalog.currentMilestoneFor(1_000_000L)?.title)
        assertEquals("Global Legend", MilestoneAndTaskCatalog.currentMilestoneFor(100_000_000L)?.title)

        val handles = CelebrityCatalog.DIRECTORY.map { it.handle }.toSet()
        listOf(
            "cristiano", "leomessi", "virat.kohli", "selenagomez", "kyliejenner",
            "therock", "arianagrande", "taylorswift", "mrbeast", "khaby00",
            "aliaabhatt", "iamsrk", "ranveersingh", "shraddhakapoor",
            "hardikpandya93", "mahi7781", "carryminati", "technicalguruji"
        ).forEach { expectedHandle ->
            assertTrue("Missing celebrity handle @$expectedHandle", expectedHandle in handles)
        }
    }

    @Test
    fun `progressive engagement waves start gently from zero and sum accurately to target`() {
        val zeroWaves = FollowerSimulationEngine.buildProgressiveWaves(0L, steps = 12)
        assertEquals(12, zeroWaves.size)
        assertEquals(0L, zeroWaves.sum())

        listOf(1L, 7L, 45L, 1_250L, 185_000L).forEach { target ->
            val waves = FollowerSimulationEngine.buildProgressiveWaves(target, steps = 12)
            assertEquals(12, waves.size)
            assertEquals("Waves must sum exactly to target $target", target, waves.sum())
            assertTrue("All wave increments must be non-negative", waves.all { it >= 0L })
        }

        val largeTarget = 10_000L
        val largeWaves = FollowerSimulationEngine.buildProgressiveWaves(largeTarget, steps = 12)
        assertTrue("First wave should start gently (<10% of target)", largeWaves.first() in 1L until 1_000L)
        assertTrue("Mid rollout wave should peak above the opening wave", largeWaves[5] > largeWaves.first())
    }

    @Test
    fun `long tail engagement ticks continue growing posts and stories after initial target`() {
        val postRng = Random(99L)
        var totalPostViews = 0L
        var totalPostLikes = 0L
        var totalPostComments = 0L
        var totalPostShares = 0L

        repeat(20) {
            val tick = FollowerSimulationEngine.simulateLongTailPostTick(
                currentFollowers = 25_000L,
                qualityScore = 86L,
                isReel = true,
                viralBoost = true,
                knownFollowerHandles = listOf("arjun.creates", "its_riya"),
                random = postRng
            )
            assertTrue(tick.viewsDelta > 0L)
            assertTrue(tick.likesDelta >= 0L)
            assertTrue(tick.commentsDelta >= 0L)
            assertTrue(tick.sharesDelta >= 0L)
            totalPostViews += tick.viewsDelta
            totalPostLikes += tick.likesDelta
            totalPostComments += tick.commentsDelta
            totalPostShares += tick.sharesDelta
        }
        assertTrue("Post views should keep increasing", totalPostViews > 0L)
        assertTrue("Post likes should keep increasing", totalPostLikes > 0L)
        assertTrue("Post comments should keep increasing", totalPostComments > 0L)
        assertTrue("Post shares should keep increasing", totalPostShares > 0L)

        val storyRng = Random(77L)
        var totalStoryViews = 0L
        var totalStoryReactions = 0L
        repeat(20) {
            val tick = FollowerSimulationEngine.simulateLongTailStoryTick(
                currentFollowers = 25_000L,
                knownFollowerHandles = listOf("arjun.creates", "its_riya"),
                random = storyRng
            )
            assertTrue(tick.viewsDelta > 0L)
            assertTrue(tick.reactionsDelta >= 0L)
            totalStoryViews += tick.viewsDelta
            totalStoryReactions += tick.reactionsDelta
        }
        assertTrue("Story views should keep increasing", totalStoryViews > 0L)
        assertTrue("Story reactions should keep increasing", totalStoryReactions > 0L)
    }
}
