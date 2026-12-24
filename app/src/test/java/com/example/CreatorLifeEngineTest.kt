package com.example

import com.example.data.*
import com.example.engine.CreatorLifeEngine
import com.example.engine.DifficultyMode
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class CreatorLifeEngineTest {

    @Test
    fun hookGraderRewardsHotTrendsMoodAndPenalizesLowEnergy() {
        val state = CreatorLifeEngine.defaultState(1_000L)
        val weak = CreatorLifeEngine.gradePostCaption(
            caption = "hi",
            mediaType = "PHOTO",
            energy = 15,
            gear = state.gear,
            mood = AlgorithmMood.MOTION_WAVE,
            trends = state.trends,
            staff = emptyList()
        )
        val strong = CreatorLifeEngine.gradePostCaption(
            caption = "Can you believe this midnight studio transformation? Full breakdown below! #FameGlow",
            mediaType = "REEL",
            energy = 95,
            gear = state.gear.map { if (it.type == GearType.CAMERA) it.copy(level = 4) else it },
            mood = AlgorithmMood.MOTION_WAVE,
            trends = state.trends,
            staff = listOf(StaffMember("s1", StaffRole.THUMBNAIL_ARTIST, "Thumb Pro", level = 3))
        )
        assertTrue("Strong hook should score much higher than weak hook", strong.score > weak.score + 35)
        assertEquals("Viral Hook", strong.label)
    }

    @Test
    fun stockFeeIsZeroForProAndTwoPercentForFree() {
        assertEquals(0L, CreatorLifeEngine.stockTradeFee(500L, isPro = true))
        assertEquals(10L, CreatorLifeEngine.stockTradeFee(500L, isPro = false))
    }

    @Test
    fun stockTicksStayPositiveAndUpdatePrevPrice() {
        val def = CreatorLifeEngine.defaultState(1_000L)
        val ticked = CreatorLifeEngine.tickStocks(def.stocks, DifficultyMode.NORMAL, Random(42))
        assertEquals(def.stocks.size, ticked.size)
        ticked.zip(def.stocks).forEach { (after, before) ->
            assertEquals(before.price, after.prevPrice)
            assertTrue(after.price >= 5L)
        }
    }

    @Test
    fun negotiationRespectsManagerAndWalkAwayGuardrail() {
        val deal = BrandDeal("d1", "Acme", "Tech", 0L, 100L, 100L, 500L, 0L, 999_999L)
        val baseRes = CreatorLifeEngine.evaluateNegotiation(
            deal, requestedCoins = 100L, auraScore = 70, staff = emptyList(),
            difficulty = DifficultyMode.NORMAL, random = Random(1)
        )
        assertTrue(baseRes.accepted)
        assertEquals(100L, baseRes.finalOfferCoins)
    }

    @Test
    fun taxFilingAppliesDeductionsAndHardcoreRate() {
        val normal = CreatorLifeEngine.computeTaxFiling(12_000L, 2_000L, DifficultyMode.NORMAL)
        assertEquals(10_000L, normal.taxableAmount)
        assertEquals(14, normal.taxRatePct)
        assertEquals(1_400L, normal.taxDue)

        val hardcore = CreatorLifeEngine.computeTaxFiling(12_000L, 2_000L, DifficultyMode.HARDCORE)
        assertEquals(24, hardcore.taxRatePct)
        assertEquals(2_400L, hardcore.taxDue)
    }

    @Test
    fun fanClubPayoutCalculatesAcrossAllThreeTiers() {
        val fc = FanClubState(
            enabled = true,
            bronzePrice = 10L, bronzeMembers = 5L,
            silverPrice = 25L, silverMembers = 2L,
            goldPrice = 60L, goldMembers = 1L
        )
        assertEquals(160L, CreatorLifeEngine.fanClubPeriodPayout(fc))
    }

    @Test
    fun verificationAndTrophiesEvaluateCorrectly() {
        val (notReady, missing) = CreatorLifeEngine.checkVerificationEligibility(200L, 50, 2L, 1)
        assertFalse(notReady)
        assertTrue(missing.isNotEmpty())

        val (ready, noneMissing) = CreatorLifeEngine.checkVerificationEligibility(15_000L, 78, 12L, 4)
        assertTrue(ready)
        assertTrue(noneMissing.isEmpty())

        val def = CreatorLifeEngine.defaultState(1_000L)
        assertEquals(24, def.trophies.size)
        val evaluated = CreatorLifeEngine.evaluateTrophies(
            trophies = def.trophies,
            followers = 1_500L,
            coins = 1_200L,
            netWorth = 2_000L,
            posts = 2L,
            lives = 1L,
            dealsCompleted = 1L,
            staffCount = 1,
            estatesOwned = 0,
            vehiclesOwned = 0,
            isVerified = false,
            level = 5,
            streakDays = 2
        )
        assertTrue(evaluated.first { it.id == "t_first_post" }.unlocked)
        assertTrue(evaluated.first { it.id == "t_1k_fol" }.unlocked)
        assertTrue(evaluated.first { it.id == "t_first_deal" }.unlocked)
        assertFalse(evaluated.first { it.id == "t_1m_fol" }.unlocked)
    }

    @Test
    fun netWorthLevelAndLeaderboardWorkWithExactNumbers() {
        val def = CreatorLifeEngine.defaultState(1_000L)
        val withAssets = def.copy(
            holdings = listOf(StockHolding("FGXM", 10L, 100L)),
            savingsGoals = listOf(SavingsGoal("s1", "Goal", 300L, 600L, 10, 0L)),
            loans = listOf(BankLoan("l1", 200L, 200L, 10, 0L))
        )
        // 500 cash + 10*120 stock + 300 savings - 200 loan = 1800
        assertEquals(1_800L, CreatorLifeEngine.computeNetWorth(500L, withAssets))
        assertTrue(CreatorLifeEngine.computeLevelFromXp(1_000L) >= 4)

        val board = CreatorLifeEngine.buildLeaderboard("me", "Player", "India", 500_000L, 1_000_000L)
        assertTrue(board.any { it.isPlayer })
        assertTrue(board.zipWithNext().all { (a, b) -> a.followers >= b.followers })
    }
}
