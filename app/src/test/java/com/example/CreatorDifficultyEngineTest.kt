package com.example

import com.example.engine.CreatorDifficultyEngine
import com.example.engine.DifficultyMode
import com.example.engine.FollowerEvent
import com.example.engine.HateWaveResponse
import com.example.engine.MomentumStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CreatorDifficultyEngineTest {

    private val hourMs = 3_600_000L

    @Test
    fun noDecayInsideNormalGraceWindow() {
        val now = 100 * hourMs
        val outcome = CreatorDifficultyEngine.evaluateInactivityDecay(
            currentFollowers = 500L,
            currentMomentum = 70,
            lastPostEpochMs = now - (20 * hourMs),
            lastDecayCheckEpochMs = now - (20 * hourMs),
            nowEpochMs = now,
            difficulty = DifficultyMode.NORMAL,
            random = Random(42)
        )
        assertNull(outcome)
    }

    @Test
    fun hardcoreDecaysAfter12HoursWhileNormalWaits24Hours() {
        val now = 100 * hourMs
        val idle14h = now - (14 * hourMs)

        val normal = CreatorDifficultyEngine.evaluateInactivityDecay(
            currentFollowers = 500L,
            currentMomentum = 70,
            lastPostEpochMs = idle14h,
            lastDecayCheckEpochMs = idle14h,
            nowEpochMs = now,
            difficulty = DifficultyMode.NORMAL,
            random = Random(42)
        )
        val hardcore = CreatorDifficultyEngine.evaluateInactivityDecay(
            currentFollowers = 500L,
            currentMomentum = 70,
            lastPostEpochMs = idle14h,
            lastDecayCheckEpochMs = idle14h,
            nowEpochMs = now,
            difficulty = DifficultyMode.HARDCORE,
            random = Random(42)
        )

        assertNull(normal)
        assertNotNull(hardcore)
        assertTrue(hardcore!!.lostFollowers > 0L)
        assertTrue(hardcore.newFollowerCount < 500L)
    }

    @Test
    fun hardcoreDecayExceedsNormalDecayForSameAbsence() {
        val now = 200 * hourMs
        val idle48h = now - (48 * hourMs)

        val normal = CreatorDifficultyEngine.evaluateInactivityDecay(
            currentFollowers = 1000L,
            currentMomentum = 80,
            lastPostEpochMs = idle48h,
            lastDecayCheckEpochMs = idle48h,
            nowEpochMs = now,
            difficulty = DifficultyMode.NORMAL,
            random = Random(7)
        )!!
        val hardcore = CreatorDifficultyEngine.evaluateInactivityDecay(
            currentFollowers = 1000L,
            currentMomentum = 80,
            lastPostEpochMs = idle48h,
            lastDecayCheckEpochMs = idle48h,
            nowEpochMs = now,
            difficulty = DifficultyMode.HARDCORE,
            random = Random(7)
        )!!

        assertTrue(
            "Expected Hardcore (${hardcore.lostFollowers}) > Normal (${normal.lostFollowers})",
            hardcore.lostFollowers > normal.lostFollowers
        )
        assertTrue(hardcore.newMomentumScore <= normal.newMomentumScore)
    }

    @Test
    fun decayNeverDropsFollowersBelowZero() {
        val now = 500 * hourMs
        val idleLong = now - (300 * hourMs)
        val outcome = CreatorDifficultyEngine.evaluateInactivityDecay(
            currentFollowers = 2L,
            currentMomentum = 15,
            lastPostEpochMs = idleLong,
            lastDecayCheckEpochMs = idleLong,
            nowEpochMs = now,
            difficulty = DifficultyMode.HARDCORE,
            random = Random(12)
        )
        assertNotNull(outcome)
        assertEquals(0L, outcome!!.newFollowerCount)
        assertEquals(2L, outcome.lostFollowers)
    }

    @Test
    fun comebackMultiplierAndHateResponseRecoverFollowers() {
        val calm = CreatorDifficultyEngine.resolveHateWave(
            choice = HateWaveResponse.RESPOND_CALMLY,
            currentFollowers = 300L,
            difficulty = DifficultyMode.HARDCORE
        )
        val comeback = CreatorDifficultyEngine.resolveHateWave(
            choice = HateWaveResponse.POST_COMEBACK,
            currentFollowers = 300L,
            difficulty = DifficultyMode.HARDCORE
        )
        assertTrue(comeback.followerDelta > calm.followerDelta)
        assertTrue(calm.followerDelta > 0L)
        assertEquals(MomentumStatus.HOT_STREAK, CreatorDifficultyEngine.momentumStatus(90))
        assertEquals(MomentumStatus.UNDER_FIRE, CreatorDifficultyEngine.momentumStatus(15))
    }

    @Test
    fun followerEventJsonRoundTrip() {
        val original = listOf(
            FollowerEvent("ev1", 42L, "Viral Reel", com.example.engine.FollowerEventType.GAIN, 123456L),
            FollowerEvent("ev2", -18L, "Inactive 28h", com.example.engine.FollowerEventType.DECAY, 234567L)
        )
        val encoded = FollowerEvent.encodeList(original)
        val decoded = FollowerEvent.decodeList(encoded)
        assertEquals(2, decoded.size)
        assertEquals(42L, decoded[0].delta)
        assertEquals(-18L, decoded[1].delta)
    }
}
