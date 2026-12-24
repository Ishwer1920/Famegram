package com.example

import com.example.data.BrandProduct
import com.example.data.BusinessAutoSimEngine
import com.example.data.ProductCategory
import com.example.data.Wave2State
import com.example.engine.CreatorExpansionWave2Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Wave2AndBusinessAutoSimTest {

    @Test
    fun showcasePhaseBuildsViewsAndHypeWithoutSelling() {
        val prod = BrandProduct(
            id = "p1",
            name = "Obsidian Drop",
            category = ProductCategory.SHOES,
            retailPrice = 100L,
            inventory = 1_000L,
            unitsSold = 0L,
            totalRevenue = 0L,
            views = 0L,
            promoted = true,
            createdAtMs = 0L,
            isPreLaunch = true,
            statusTag = "SHOWCASE",
            unlimitedStock = false,
            hypeScore = 0,
            autoSaleActive = false
        )
        val (updated, earned, sold) = BusinessAutoSimEngine.stepProductTick(
            item = prod,
            followerCount = 1_000_000L,
            isPro = true,
            roll = 0.5
        )
        assertTrue(updated.views > 0L)
        assertTrue(updated.hypeScore > 0)
        assertEquals(0L, earned)
        assertEquals(0L, sold)
        assertEquals(1_000L, updated.inventory)
    }

    @Test
    fun liveAutoSaleWithUnlimitedStockNeverRunsOut() {
        val prod = BrandProduct(
            id = "p2",
            name = "Infinite Runner",
            category = ProductCategory.SHOES,
            retailPrice = 120L,
            inventory = 0L,
            unitsSold = 0L,
            totalRevenue = 0L,
            views = 10_000L,
            promoted = true,
            createdAtMs = 0L,
            isPreLaunch = false,
            statusTag = "LIVE",
            unlimitedStock = true,
            hypeScore = 90,
            autoSaleActive = true
        )
        val (updated, earned, sold) = BusinessAutoSimEngine.stepProductTick(
            item = prod,
            followerCount = 1_000_000_000L,
            isPro = true,
            roll = 0.9
        )
        assertTrue(sold > 1_000L)
        assertTrue(earned > 0L)
        assertTrue(updated.autoSaleActive)
        assertTrue(updated.unlimitedStock)
        assertEquals("VIRAL", updated.statusTag)
    }

    @Test
    fun finiteStockStopsAtZeroAndMarksSoldOut() {
        val prod = BrandProduct(
            id = "p3",
            name = "Capsule Shorts",
            category = ProductCategory.SHORTS,
            retailPrice = 50L,
            inventory = 5L,
            unitsSold = 0L,
            totalRevenue = 0L,
            views = 0L,
            promoted = false,
            createdAtMs = 0L,
            isPreLaunch = false,
            statusTag = "LIVE",
            unlimitedStock = false,
            hypeScore = 50,
            autoSaleActive = true
        )
        val (updated, earned, sold) = BusinessAutoSimEngine.stepProductTick(
            item = prod,
            followerCount = 50_000L,
            isPro = false,
            roll = 0.4
        )
        assertEquals(5L, sold)
        assertEquals(0L, updated.inventory)
        assertEquals("SOLD OUT", updated.statusTag)
        assertFalse(updated.autoSaleActive)
        assertTrue(earned > 0L)
    }

    @Test
    fun wave2ThumbnailScoringAndSupplyBoostsWork() {
        val (a, b) = CreatorExpansionWave2Engine.scoreThumbnailAB(
            "hi",
            "24 Hours Building A Billion Dollar Viral Studio!"
        )
        assertTrue(b > a)

        val base = Wave2State()
        val boosted = base.copy(
            warehouses = base.warehouses.map { it.copy(unlocked = true) },
            shippingSpeedTier = "Same-Day Air"
        )
        assertTrue(
            CreatorExpansionWave2Engine.computeSupplyBoostMultiplier(boosted) >
                CreatorExpansionWave2Engine.computeSupplyBoostMultiplier(base)
        )
    }

    @Test
    fun wave2MarketRentalsAndValuationScaleCorrectly() {
        val s = Wave2State().let {
            it.copy(
                trademarkFiled = true,
                franchiseLicensesSold = 2,
                rentalProperties = it.rentalProperties.mapIndexed { idx, rp -> if (idx == 0) rp.copy(owned = true) else rp },
                popups = it.popups.mapIndexed { idx, p -> if (idx == 0) p.copy(open = true) else p },
                tokens = it.tokens.map { tok -> tok.copy(held = 2.0) }
            )
        }
        val (next, passive) = CreatorExpansionWave2Engine.stepMarketAndRentals(s, roll = 0.7)
        assertEquals(20L, passive) // 8 rental + 12 pop-up
        assertTrue(next.tokens.first().priceCoins > s.tokens.first().priceCoins)

        val valCoins = CreatorExpansionWave2Engine.computeEmpireValuation(
            coins = 50_000L,
            followerCount = 500_000L,
            businessLifetimeRev = 100_000L,
            state = next
        )
        assertTrue(valCoins > 1_000_000L)
        assertTrue(CreatorExpansionWave2Engine.computeIpoReadinessPct(valCoins, next) >= 50)
        assertEquals("Rising Billionaire Watch", CreatorExpansionWave2Engine.computeForbesRankLabel(valCoins))
    }
}
