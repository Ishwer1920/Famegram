package com.example

import com.example.core.NumberDisplayFormatter
import com.example.core.NumberDisplayMode
import com.example.core.formatAnalogNumber
import com.example.core.formatDigitalNumber
import com.example.data.CreatorExpansionWave3Engine
import com.example.data.deriveUsernameShortForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayModeAndWave3Test {

    @Test
    fun analogModeFormatsExactDigitsWithCommas() {
        assertEquals("0", formatAnalogNumber(0L))
        assertEquals("999", formatAnalogNumber(999L))
        assertEquals("100,000", formatAnalogNumber(100_000L))
        assertEquals("1,000,000", formatAnalogNumber(1_000_000L))
        assertEquals("1,500,000,000", formatAnalogNumber(1_500_000_000L))
        assertEquals("-12,345", formatAnalogNumber(-12_345L))
    }

    @Test
    fun digitalModeFormatsCompactAbbreviations() {
        assertEquals("0", formatDigitalNumber(0L))
        assertEquals("999", formatDigitalNumber(999L))
        assertEquals("1K", formatDigitalNumber(1_000L))
        assertEquals("1.2K", formatDigitalNumber(1_200L))
        assertEquals("100K", formatDigitalNumber(100_000L))
        assertEquals("1M", formatDigitalNumber(999_990L))
        assertEquals("1M", formatDigitalNumber(1_000_000L))
        assertEquals("1.5M", formatDigitalNumber(1_500_000L))
        assertEquals("1B", formatDigitalNumber(1_000_000_000L))
        assertEquals("2.5B", formatDigitalNumber(2_500_000_000L))
        assertEquals("-1.5K", formatDigitalNumber(-1_500L))
    }

    @Test
    fun formatterSwitchesModesCleanly() {
        assertEquals("1,000,000", NumberDisplayFormatter.format(1_000_000L, NumberDisplayMode.ANALOG))
        assertEquals("1M", NumberDisplayFormatter.format(1_000_000L, NumberDisplayMode.DIGITAL))
        assertEquals(NumberDisplayMode.ANALOG, NumberDisplayMode.fromId("unknown"))
        assertEquals(NumberDisplayMode.DIGITAL, NumberDisplayMode.fromId("digital"))
    }

    @Test
    fun usernameShortFormDerivesExpectedMonograms() {
        assertEquals("IE", deriveUsernameShortForm("ishwer.exe", "Ishwer"))
        assertEquals("FG", deriveUsernameShortForm("fame_gram", "FameGram"))
        assertEquals("CRE", deriveUsernameShortForm("creator", "Creator"))
        assertEquals("FG", deriveUsernameShortForm("", ""))
    }

    @Test
    fun wave3MilestoneAndRevenueSplitWork() {
        val m1 = CreatorExpansionWave3Engine.computeMilestone(500L)
        assertEquals("1K", m1.currentLabel)
        assertEquals(500L, m1.remaining)
        assertTrue(m1.progressFraction > 0.4f && m1.progressFraction < 0.5f)

        val mMax = CreatorExpansionWave3Engine.computeMilestone(2_000_000_000L)
        assertEquals("1B+", mMax.currentLabel)
        assertEquals(1f, mMax.progressFraction)

        val split = CreatorExpansionWave3Engine.calculateRevenueSplit(10_000L, 15, 15, 20)
        assertEquals(50, split.creatorPct)
        assertEquals(5_000L, split.creatorAmount)

        val (nh, nr) = CreatorExpansionWave3Engine.applyHealthCleanse(70, 20)
        assertEquals(80, nh)
        assertEquals(12, nr)

        val bio = CreatorExpansionWave3Engine.generateBio("luxury", "Ishwer")
        assertTrue(bio.contains("Ishwer"))
        assertTrue(CreatorExpansionWave3Engine.simulateMonthlyConnections(2, 5_000L, 90, true) > 0L)
    }
}
