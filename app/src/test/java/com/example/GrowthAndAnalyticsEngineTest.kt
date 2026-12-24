package com.example

import com.example.engine.AnalyticsMetricChannel
import com.example.engine.AnalyticsTimeframe
import com.example.engine.CreatorDifficultyEngine
import com.example.engine.DifficultyMode
import com.example.engine.EngagementRatioEngine
import com.example.engine.MetricSnapshot
import com.example.engine.PerformanceAnalyticsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GrowthAndAnalyticsEngineTest {

    @Test
    fun newCreatorWithZeroFollowersStartsAtZeroEngagement() {
        val post = EngagementRatioEngine.computePostEngagement(followerCount = 0L, random = Random(1))
        assertEquals(0L, post.likes)
        assertEquals(0L, post.comments)
        assertEquals(0L, post.shares)
        assertEquals(0L, post.views)

        val story = EngagementRatioEngine.computeStoryEngagement(followerCount = 0L, random = Random(1))
        assertEquals(0L, story.views)
        assertEquals(0L, story.likes)
        assertTrue(story.viewerHandles.isEmpty())

        val impact = CreatorDifficultyEngine.evaluatePostOutcome(
            contentTypeLabel = "Post",
            currentFollowers = 0L,
            currentMomentum = 65,
            currentStreakDays = 0,
            lastPostEpochMs = 0L,
            nowEpochMs = 100_000L,
            difficulty = DifficultyMode.NORMAL,
            recentPostsCount24h = 0,
            random = Random(2)
        )
        assertEquals(0L, impact.delta)
        assertTrue(impact.comments.isEmpty())
    }

    @Test
    fun organicTargetsForZeroFollowersAreGentleAndFatigueDampens() {
        val fresh = EngagementRatioEngine.computeOrganicGrowthTargets(
            followerCount = 200L,
            recentPostsCount24h = 0,
            random = Random(11)
        )
        val overposted = EngagementRatioEngine.computeOrganicGrowthTargets(
            followerCount = 200L,
            recentPostsCount24h = 5,
            random = Random(11)
        )
        assertTrue(fresh.targetViews > overposted.targetViews)
        assertTrue(CreatorDifficultyEngine.fatiguePenaltyChance(4) > CreatorDifficultyEngine.fatiguePenaltyChance(1))
        assertEquals("Over-posting", CreatorDifficultyEngine.fatigueRiskLabel(4))
    }

    @Test
    fun performanceAnalyticsEngineSlicesTimeframesAccurately() {
        val dayMs = 86_400_000L
        val now = 400L * dayMs
        val snapshots = listOf(
            MetricSnapshot(now - 2L * 3_600_000L, connectionsDelta = 15L, sparksDelta = 40L, echoesDelta = 8L, amplifyDelta = 5L, reachDelta = 120L),
            MetricSnapshot(now - 3L * 3_600_000L, connectionsDelta = -3L, isNegative = true),
            MetricSnapshot(now - 4L * dayMs, connectionsDelta = 50L, sparksDelta = 120L, reachDelta = 400L),
            MetricSnapshot(now - 20L * dayMs, connectionsDelta = 100L, reachDelta = 900L),
            MetricSnapshot(now - 200L * dayMs, connectionsDelta = 300L, reachDelta = 2500L)
        )

        val encoded = MetricSnapshot.encodeList(snapshots)
        val decoded = MetricSnapshot.decodeList(encoded)
        assertEquals(snapshots.size, decoded.size)

        val s24h = PerformanceAnalyticsEngine.summarize(decoded, AnalyticsTimeframe.DAY_24H, AnalyticsMetricChannel.CONNECTIONS, now)
        assertEquals(15L, s24h.connectionsGained)
        assertEquals(3L, s24h.connectionsLost)
        assertEquals(12L, s24h.connectionsNet)
        assertEquals(40L, s24h.sparksGained)
        assertEquals(8L, s24h.echoesGained)
        assertEquals(5L, s24h.amplifyGained)
        assertEquals(120L, s24h.reachGained)
        assertEquals(1, s24h.negativeEventsCount)

        val s7d = PerformanceAnalyticsEngine.summarize(decoded, AnalyticsTimeframe.WEEK_7D, AnalyticsMetricChannel.CONNECTIONS, now)
        assertEquals(62L, s7d.connectionsNet)

        val s30d = PerformanceAnalyticsEngine.summarize(decoded, AnalyticsTimeframe.MONTH_30D, AnalyticsMetricChannel.CONNECTIONS, now)
        assertEquals(162L, s30d.connectionsNet)

        val s1y = PerformanceAnalyticsEngine.summarize(decoded, AnalyticsTimeframe.YEAR_1Y, AnalyticsMetricChannel.CONNECTIONS, now)
        assertEquals(462L, s1y.connectionsNet)
    }
}
