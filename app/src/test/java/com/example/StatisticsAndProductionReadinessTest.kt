package com.example

import com.example.ui.components.StatisticsMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatisticsAndProductionReadinessTest {

    @Test
    fun normalizeSeries_handlesEmptySingleFlatAndSuperstarScale() {
        val empty = StatisticsMath.normalizeSeries(emptyList())
        assertEquals(2, empty.size)
        assertTrue(empty.all { it in 0f..1f })

        val single = StatisticsMath.normalizeSeries(listOf(500L))
        assertEquals(2, single.size)
        assertTrue(single.all { it in 0f..1f })

        val flat = StatisticsMath.normalizeSeries(listOf(1_000L, 1_000L, 1_000L))
        assertEquals(3, flat.size)
        assertTrue(flat.all { it == 0.5f })

        val superstar = StatisticsMath.normalizeSeries(listOf(0L, 500_000_000L, 1_000_000_000L))
        assertEquals(0f, superstar[0], 0.001f)
        assertEquals(0.5f, superstar[1], 0.001f)
        assertEquals(1f, superstar[2], 0.001f)
    }

    @Test
    fun percentDelta_clampsSafelyWithoutNaNOrInfinity() {
        assertEquals(0.0, StatisticsMath.computePercentDelta(0L, 0L), 0.001)
        assertEquals(100.0, StatisticsMath.computePercentDelta(0L, 250L), 0.001)
        assertEquals(50.0, StatisticsMath.computePercentDelta(100L, 150L), 0.001)
        assertEquals(-25.0, StatisticsMath.computePercentDelta(200L, 150L), 0.001)

        assertEquals("0.0%", StatisticsMath.formatPercentDelta(Double.NaN))
        assertEquals("0.0%", StatisticsMath.formatPercentDelta(Double.POSITIVE_INFINITY))
        assertEquals("+42.5%", StatisticsMath.formatPercentDelta(42.5))
        assertEquals("-12.3%", StatisticsMath.formatPercentDelta(-12.3))
    }

    @Test
    fun donutFractions_sumToOneAndHandleZeroGracefully() {
        val zeroFractions = StatisticsMath.computeDonutFractions(listOf(0L, 0L, 0L))
        assertTrue(zeroFractions.all { it == 0f })

        val fractions = StatisticsMath.computeDonutFractions(listOf(250L, 500L, 250L))
        assertEquals(0.25f, fractions[0], 0.001f)
        assertEquals(0.50f, fractions[1], 0.001f)
        assertEquals(0.25f, fractions[2], 0.001f)
        assertEquals(1.0f, fractions.sum(), 0.001f)
    }

    @Test
    fun touchScrubberAndMilestoneRatios_stayWithinBounds() {
        assertEquals(0, StatisticsMath.sampleIndexForTouchX(-50f, 300f, 7))
        assertEquals(6, StatisticsMath.sampleIndexForTouchX(999f, 300f, 7))
        assertEquals(3, StatisticsMath.sampleIndexForTouchX(150f, 300f, 7))
        assertEquals(0, StatisticsMath.sampleIndexForTouchX(100f, 0f, 7))

        assertEquals(0f, StatisticsMath.computeMilestoneRatio(-10L, 1_000L), 0.001f)
        assertEquals(0.5f, StatisticsMath.computeMilestoneRatio(500L, 1_000L), 0.001f)
        assertEquals(1f, StatisticsMath.computeMilestoneRatio(5_000L, 1_000L), 0.001f)
        assertEquals(1f, StatisticsMath.computeMilestoneRatio(100L, 0L), 0.001f)
    }

    @Test
    fun engagementAndDeliveryRates_neverDivideByZero() {
        assertEquals(0.0, StatisticsMath.computeEngagementRatePct(0L, 0L), 0.001)
        assertEquals(10.0, StatisticsMath.computeEngagementRatePct(100L, 1_000L), 0.001)
        assertEquals(99.9, StatisticsMath.computeEngagementRatePct(50_000L, 100L), 0.001)

        assertEquals(1f, StatisticsMath.computeDeliverySuccessRatePct(0, 0), 0.001f)
        assertEquals(0.75f, StatisticsMath.computeDeliverySuccessRatePct(3, 4), 0.001f)
    }
}
