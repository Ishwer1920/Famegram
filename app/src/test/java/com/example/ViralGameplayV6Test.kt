package com.example

import com.example.engine.ViralGameplayEngine
import com.example.model.BrandSponsorship
import com.example.model.PlayerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViralGameplayV6Test {

    @Test
    fun `trend radar boosts peak and rising trends and penalizes fading`() {
        val trends = ViralGameplayEngine.getActiveTrends(0L)
        assertTrue(trends.isNotEmpty())
        val peak = trends.first { it.status == ViralGameplayEngine.TrendStatus.PEAK }
        val fading = trends.first { it.status == ViralGameplayEngine.TrendStatus.FADING }

        assertTrue(ViralGameplayEngine.computeTrendReachMultiplier("Check out ${peak.hashtag}", 0L) > 1.5)
        assertTrue(ViralGameplayEngine.computeTrendReachMultiplier("Old ${fading.hashtag}", 0L) < 1.0)
        assertEquals(1.0, ViralGameplayEngine.computeTrendReachMultiplier("Normal caption", 0L), 0.001)
    }

    @Test
    fun `clout wars generates and resolves all three tactical choices`() {
        val profile = PlayerProfile(username = "v6_star", category = "Tech", followerCount = 50_000L)
        val event = ViralGameplayEngine.generateCloutWarEvent(profile, seed = 42L)
        assertTrue(event.prompt.contains("v6_star") || event.rivalHandle.isNotBlank())

        val collab = ViralGameplayEngine.resolveCloutWarChoice(event, ViralGameplayEngine.CloutWarChoice.COLLAB, 50_000L)
        val clap = ViralGameplayEngine.resolveCloutWarChoice(event, ViralGameplayEngine.CloutWarChoice.CLAP_BACK, 50_000L)
        val unbothered = ViralGameplayEngine.resolveCloutWarChoice(event, ViralGameplayEngine.CloutWarChoice.UNBOTHERED, 50_000L)

        assertTrue(clap.followerDelta > unbothered.followerDelta)
        assertTrue(unbothered.coinsDelta > clap.coinsDelta)
        assertTrue(collab.communityJoinBoost > 0L)
    }

    @Test
    fun `live hype combo scales 1x to 5x and rolls super gifts`() {
        var state = ViralGameplayEngine.LiveHypeState()
        repeat(20) {
            state = ViralGameplayEngine.applyLiveInteraction(state, 1)
        }
        assertEquals(5, state.hypeMultiplier)
        assertTrue(state.viralSurgeActive)

        val gift = ViralGameplayEngine.rollSuperGift(activeViewers = 150_000L, hypeMultiplier = 5, roll = 0.05)
        assertEquals(750L, gift)
    }

    @Test
    fun `sponsorship deal negotiation boosts payout by 25 percent when accepted`() {
        val deal = BrandSponsorship(id = "d1", brandName = "NeonAudio", rewardCoins = 400L, status = "OFFERED")
        val accepted = ViralGameplayEngine.negotiateSponsorshipDeal(deal, engagementRatePct = 8.0, roll = 0.1)
        assertTrue(accepted.accepted)
        assertEquals(500L, accepted.newRewardCoins)

        val rejected = ViralGameplayEngine.negotiateSponsorshipDeal(deal, engagementRatePct = 2.0, roll = 0.99)
        assertFalse(rejected.accepted)
        assertEquals(400L, rejected.newRewardCoins)
    }

    @Test
    fun `milestone plaques and daily streak multiplier unlock accurately up to 1B`() {
        assertEquals(0, ViralGameplayEngine.unlockedPlaquesFor(999L).size)
        assertEquals(1, ViralGameplayEngine.unlockedPlaquesFor(1_000L).size)
        assertEquals(2, ViralGameplayEngine.unlockedPlaquesFor(10_000L).size)
        assertEquals(4, ViralGameplayEngine.unlockedPlaquesFor(1_500_000L).size)
        assertEquals(6, ViralGameplayEngine.unlockedPlaquesFor(1_000_000_000L).size)

        assertTrue(ViralGameplayEngine.streakReachMultiplier(10L) > 1.25)
    }
}
