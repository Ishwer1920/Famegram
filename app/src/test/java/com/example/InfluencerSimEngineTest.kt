package com.example

import com.example.engine.CelebrityCatalog
import com.example.engine.FollowerSimulationEngine
import com.example.engine.MilestoneAndTaskCatalog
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
    fun `sandbox secret code validates wasted accurately and rejects invalid codes`() {
        assertTrue(FollowerSimulationEngine.validateSandboxCode("wasted"))
        assertTrue(FollowerSimulationEngine.validateSandboxCode("  WASTED "))
        assertFalse(FollowerSimulationEngine.validateSandboxCode("cheat"))
        assertFalse(FollowerSimulationEngine.validateSandboxCode(""))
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
        assertEquals(12, MilestoneAndTaskCatalog.MILESTONES.size)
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
}
