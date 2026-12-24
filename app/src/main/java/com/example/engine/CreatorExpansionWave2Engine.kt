package com.example.engine

import com.example.data.Wave2State
import kotlin.math.roundToLong
import kotlin.random.Random

object CreatorExpansionWave2Engine {

    val colorGrades = listOf("Obsidian Cinema", "Neon Tokyo", "Golden Editorial", "Film Noir", "Prism Daylight")
    val uploadHours = listOf("9:00 AM Commute", "1:00 PM Lunch", "7:00 PM Peak", "10:00 PM Night")
    val shippingTiers = listOf("Standard", "Express 2-Day", "Same-Day Air")
    val soundFxPack = listOf("Pop Whoosh", "Bass Drop", "Vinyl Scratch", "Crowd Roar", "Camera Shutter", "Cash Chime")
    val captionIdeaBank = listOf(
        "Built from 0 Connections to global brand — drop starts tonight.",
        "Behind the lens: every detail crafted for the day-ones.",
        "Unpopular opinion: consistency beats chasing algorithms.",
        "Showcasing our boldest release yet. Drop your vote in Echoes!",
        "Real talk: how I balanced studio shoots and product launches."
    )

    fun scoreThumbnailAB(titleA: String, titleB: String): Pair<Int, Int> {
        fun score(s: String): Int {
            val clean = s.trim()
            if (clean.isEmpty()) return 10
            var pts = 42
            if (clean.length in 18..52) pts += 18
            if (clean.any { it.isDigit() }) pts += 14
            if (clean.contains("?") || clean.contains("!")) pts += 10
            val hooks = listOf("viral", "24", "secret", "billion", "challenge", "drop", "studio", "first", "live")
            pts += hooks.count { clean.lowercase().contains(it) } * 6
            return pts.coerceIn(10, 99)
        }
        return score(titleA) to score(titleB)
    }

    fun computeSupplyBoostMultiplier(state: Wave2State): Double {
        val whBonus = state.warehouses.filter { it.unlocked }.sumOf { it.stockBoostPct } / 100.0
        val shipBonus = when (state.shippingSpeedTier) {
            "Express 2-Day" -> 0.15
            "Same-Day Air" -> 0.30
            else -> 0.0
        }
        val supBonus = state.suppliers.filter { it.active }.maxOfOrNull { it.unitCostDiscountPct }?.div(200.0) ?: 0.0
        return (1.0 + whBonus + shipBonus + supBonus).coerceIn(1.0, 3.0)
    }

    fun computeCpmMultiplier(state: Wave2State): Double =
        1.0 + ((state.cpmTierLevel - 1).coerceAtLeast(0) * 0.22)

    fun computeRentalIncomePerTick(state: Wave2State): Long =
        state.rentalProperties.filter { it.owned }.sumOf { it.incomePerTick }

    fun computePortfolioValue(state: Wave2State): Long {
        val tokenVal = state.tokens.sumOf { (it.priceCoins * it.held).roundToLong() }
        val angelVal = state.angelStartups.sumOf { ((it.investedCoins * it.multiplePct) / 100.0).roundToLong() }
        val rentalVal = state.rentalProperties.filter { it.owned }.sumOf { it.cost }
        val whVal = state.warehouses.filter { it.unlocked }.sumOf { it.cost }
        val popupVal = state.popups.filter { it.open }.sumOf { it.cost }
        return tokenVal + angelVal + rentalVal + whVal + popupVal
    }

    fun computeEmpireValuation(coins: Long, followerCount: Long, businessLifetimeRev: Long, state: Wave2State): Long {
        val audienceVal = followerCount * 2L
        val brandBonus = if (state.trademarkFiled) 25_000L else 0L
        val franchiseVal = state.franchiseLicensesSold * 4_500L
        val legacyVal = (if (state.walkOfFameUnlocked) 15_000L else 0L) + (if (state.hallOfFameInducted) 40_000L else 0L)
        return coins + businessLifetimeRev * 2L + audienceVal + computePortfolioValue(state) + brandBonus + franchiseVal + legacyVal
    }

    fun computeIpoReadinessPct(valuation: Long, state: Wave2State): Int {
        var score = ((valuation / 1_000_000.0) * 40.0).roundToLong().toInt().coerceIn(0, 40)
        if (state.trademarkFiled) score += 15
        if (state.warehouses.any { it.unlocked }) score += 15
        if (state.taxShieldActive) score += 10
        if (state.popups.any { it.open }) score += 10
        if (state.b2bContracts.any { it.status == "COMPLETED" }) score += 10
        return score.coerceIn(0, 100)
    }

    fun computeForbesRankLabel(valuation: Long): String = when {
        valuation >= 100_000_000L -> "#1 Global Icon"
        valuation >= 25_000_000L -> "Top 10 Mogul"
        valuation >= 5_000_000L -> "Top 100 Creator"
        valuation >= 500_000L -> "Rising Billionaire Watch"
        valuation >= 50_000L -> "Emerging Founder"
        else -> "Unranked"
    }

    fun stepMarketAndRentals(state: Wave2State, roll: Double = Random.nextDouble()): Pair<Wave2State, Long> {
        val nextTokens = state.tokens.map { tok ->
            val drift = ((roll - 0.48) * 0.14)
            val nextPrice = (tok.priceCoins * (1.0 + drift)).coerceIn(4.0, 2_500.0)
            tok.copy(priceCoins = nextPrice)
        }
        val nextStartups = state.angelStartups.map { st ->
            if (st.investedCoins <= 0L) st
            else {
                val bump = if (roll > 0.55) 6 else -2
                st.copy(multiplePct = (st.multiplePct + bump).coerceIn(40, 800))
            }
        }
        val rentalEarned = computeRentalIncomePerTick(state)
        val nextPopupList = state.popups.map { p ->
            if (!p.open) p else p.copy(revenueGenerated = p.revenueGenerated + 12L)
        }
        val popupCoins = nextPopupList.count { it.open } * 12L
        return state.copy(
            tokens = nextTokens,
            angelStartups = nextStartups,
            popups = nextPopupList
        ) to (rentalEarned + popupCoins)
    }
}
