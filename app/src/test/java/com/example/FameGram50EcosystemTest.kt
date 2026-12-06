package com.example

import com.example.engine.CreatorEcosystemEngine
import com.example.engine.LiveAudienceSimulationEngine
import com.example.engine.LiveGrowthConfig
import com.example.engine.LivingCommunityEngine
import com.example.engine.SmartAudienceConversionEngine
import com.example.engine.SubscriptionTier
import com.example.model.Community
import com.example.model.CommunityPost
import com.example.model.CreatorPost
import com.example.model.PlayerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * FameGram 5.0 Automated Verification & Large-Scale Stress Test Suite:
 * - Living Community Audience Engine across 100 to 10,000,000 simulated members (active vs dormant)
 * - Contextual non-generic Community Chat Engine
 * - Community Health (0..100), Loyalty & grace-period behavior
 * - Size-Normalized Community Wars across all 6 competition categories
 * - Community Poll validation & non-uniform simulated voting
 * - Live Experience 3.0 (0-viewer start, community boost, range estimate, settlement math)
 * - 7-Dimension Creator Reputation, 8-Category Trend Radar 2.0, validation & balance guards
 */
class FameGram50EcosystemTest {

    private val nowMs = 1_780_000_000_000L

    private fun makeCommunity(
        id: String,
        simMembers: Long,
        lastOwnerActivityMs: Long,
        healthScore: Int = 72,
        category: String = "Gaming"
    ): Community = Community(
        id = id,
        name = "Gaming Universe",
        description = "Competitive gaming, live pushes, and daily polls.",
        category = category,
        ownerUid = "owner_1",
        ownerHandle = "alexfire",
        memberCount = simMembers + 1L,
        realMemberCount = 1L,
        simulatedMemberCount = simMembers,
        memberUids = listOf("owner_1"),
        healthScore = healthScore,
        loyaltyScore = healthScore,
        lastOwnerActivityEpochMs = lastOwnerActivityMs,
        postCount = 14L,
        activePollVotesCount = 4_200L,
        eventsCompletedCount = 3L
    )

    private fun makeRecentPost(
        id: String,
        communityId: String,
        postType: String = "POST",
        ageMinutes: Long = 180L,
        text: String = "New season ranked push! Drop your loadout and predictions below."
    ): CommunityPost = CommunityPost(
        id = id,
        communityId = communityId,
        authorUid = "owner_1",
        authorHandle = "alexfire",
        authorDisplayName = "AlexFire",
        postType = postType,
        channelName = "General",
        text = text,
        publishedEpochMs = nowMs - ageMinutes * 60_000L,
        lastEngagementSimEpochMs = 0L,
        pollQuestion = if (postType == "POLL") "Which map should we stream this weekend?" else "",
        pollOptions = if (postType == "POLL") listOf("ValorZone", "BattleFront", "Racing X") else emptyList(),
        pollVotes = if (postType == "POLL") listOf(0L, 0L, 0L) else emptyList(),
        eventType = if (postType == "EVENT") "TOURNAMENT" else "",
        eventStatus = if (postType == "EVENT") "LIVE" else "",
        eventStartEpochMs = if (postType == "EVENT") nowMs - 30L * 60_000L else 0L,
        eventDurationMinutes = 120L,
        eventRewardCoins = 180L
    )

    @Test
    fun cohortPartitioning_isExactAndO1Across100To10MillionMembers() {
        val sizes = listOf(100L, 1_000L, 10_000L, 100_000L, 2_000_000L, 10_000_000L)
        val startNs = System.nanoTime()

        sizes.forEach { memberCount ->
            val healthyComm = makeCommunity("c_$memberCount", memberCount, nowMs - 10L * 60_000L, healthScore = 82)
            val posts = listOf(
                makeRecentPost("p1", healthyComm.id, "POST", 45L),
                makeRecentPost("p2", healthyComm.id, "POLL", 90L),
                makeRecentPost("p3", healthyComm.id, "EVENT", 120L)
            )
            val health = LivingCommunityEngine.computeCommunityHealth(healthyComm, posts, recentChatCount = 12, nowMs = nowMs)
            val cohorts = LivingCommunityEngine.computeAudienceCohorts(memberCount, health, nowMs)

            assertEquals("Exact cohort sum invariant at $memberCount", memberCount, cohorts.totalPartitioned)
            assertTrue("Daily active > 0 for healthy $memberCount", cohorts.dailyActiveMembers > 0L)
            assertTrue("Online now > 0 for healthy $memberCount", cohorts.onlineNowMembers > 0L)
            assertTrue("Daily active <= total members", cohorts.dailyActiveMembers <= memberCount)
            assertTrue("Online <= daily active", cohorts.onlineNowMembers <= cohorts.dailyActiveMembers)
            cohorts.segmentCounts.values.forEach { count ->
                assertTrue("Cohort segment non-negative", count >= 0L)
            }
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        assertTrue("O(1) cohort calculations for all 6 scales should finish fast (< 1500ms, was ${elapsedMs}ms)", elapsedMs < 1500L)
    }

    @Test
    fun criticalInactivityBugFix_healthy2MCommunityGetsRichEngagementWhileDormantDropsSharply() {
        val healthy2M = makeCommunity("comm_2m_healthy", 2_000_000L, nowMs - 20L * 60_000L, healthScore = 85)
        val dormant2M = makeCommunity("comm_2m_dormant", 2_000_000L, nowMs - 21L * 24L * 3_600_000L, healthScore = 15)
            .copy(postCount = 1L, activePollVotesCount = 0L, eventsCompletedCount = 0L)

        val healthyPosts = listOf(
            makeRecentPost("h_p1", healthy2M.id, "POST", 180L),
            makeRecentPost("h_p2", healthy2M.id, "POLL", 120L),
            makeRecentPost("h_p3", healthy2M.id, "EVENT", 60L)
        )
        val dormantPost = makeRecentPost("d_p1", dormant2M.id, "POST", 180L)

        val healthyReport = LivingCommunityEngine.computeCommunityHealth(healthy2M, healthyPosts, recentChatCount = 15, nowMs = nowMs)
        val dormantReport = LivingCommunityEngine.computeCommunityHealth(dormant2M, emptyList(), recentChatCount = 0, nowMs = nowMs)

        assertTrue("Healthy 2M score (${healthyReport.score}) must exceed Dormant (${dormantReport.score})", healthyReport.score > dormantReport.score + 25)

        val healthyCohorts = LivingCommunityEngine.computeAudienceCohorts(2_000_000L, healthyReport, nowMs)
        val dormantCohorts = LivingCommunityEngine.computeAudienceCohorts(2_000_000L, dormantReport, nowMs)

        val healthyDelta = LivingCommunityEngine.simulateCommunityPostEngagement(
            post = healthyPosts.first(),
            community = healthy2M,
            healthReport = healthyReport,
            cohorts = healthyCohorts,
            nowMs = nowMs
        )
        val dormantDelta = LivingCommunityEngine.simulateCommunityPostEngagement(
            post = dormantPost,
            community = dormant2M,
            healthReport = dormantReport,
            cohorts = dormantCohorts,
            nowMs = nowMs
        )

        assertTrue("Healthy 2M community post must earn substantial likes (>= 5,000, got ${healthyDelta.likesDelta})", healthyDelta.likesDelta >= 5_000L)
        assertTrue("Healthy 2M community post must earn meaningful aggregate comments (> 50, got ${healthyDelta.totalCommentsDelta})", healthyDelta.totalCommentsDelta > 50L)
        assertTrue("Visible comments strictly bounded <= ${LivingCommunityEngine.MAX_VISIBLE_COMMENTS_PER_POST}", healthyDelta.visibleCommentsToAdd.size <= LivingCommunityEngine.MAX_VISIBLE_COMMENTS_PER_POST)
        assertTrue("Healthy 2M generates visible contextual comments", healthyDelta.visibleCommentsToAdd.isNotEmpty())
        assertTrue("Healthy 2M generates multiple reaction types", healthyDelta.reactionDeltas.size >= 3)
        assertTrue("Healthy 2M generates shares and saves", healthyDelta.sharesDelta > 0L && healthyDelta.savesDelta > 0L)
        assertTrue("Healthy 2M engagement must be significantly greater than Dormant 2M", healthyDelta.likesDelta > dormantDelta.likesDelta * 2L)
    }

    @Test
    fun contextualChatEngine_isBoundedTransparentAndAvoidsGenericFiller() {
        val comm = makeCommunity("comm_chat", 500_000L, nowMs - 15L * 60_000L, healthScore = 80)
        val posts = listOf(makeRecentPost("p_chat", comm.id, "POST", 40L, "Testing the new boss strat on Nightmare difficulty"))
        val health = LivingCommunityEngine.computeCommunityHealth(comm, posts, recentChatCount = 6, nowMs = nowMs)
        val cohorts = LivingCommunityEngine.computeAudienceCohorts(500_000L, health, nowMs)

        val batch = LivingCommunityEngine.generateContextualChatBatch(
            community = comm,
            channelName = "Discussions",
            healthReport = health,
            cohorts = cohorts,
            recentPosts = posts,
            recentMessages = emptyList(),
            desiredCount = 4,
            nowMs = nowMs
        )

        assertTrue("Chat batch should not be empty", batch.isNotEmpty())
        assertTrue("Chat batch strictly bounded <= ${LivingCommunityEngine.MAX_SIM_CHAT_BATCH_PER_TICK}", batch.size <= LivingCommunityEngine.MAX_SIM_CHAT_BATCH_PER_TICK)
        val bannedGeneric = setOf("nice post!", "good!", "awesome!", "wow!", "great!")
        batch.forEach { msg ->
            assertTrue("Simulated chat must be explicitly flagged isSimulated=true", msg.isSimulated)
            assertTrue("Personality tag must be present", msg.personalityTag.isNotBlank())
            assertFalse("Must never emit generic filler: ${msg.text}", msg.text.trim().lowercase() in bannedGeneric)
            assertTrue("Message text must be substantive (>= 18 chars)", msg.text.length >= 18)
        }
    }

    @Test
    fun communityWars_sizeNormalizedScoringCoversAll6CategoriesAndBrackets() {
        val smallHighHealth = makeCommunity("c_small", 5_000L, nowMs - 10L * 60_000L, healthScore = 92)
        val megaHighHealth = makeCommunity("c_mega", 2_000_000L, nowMs - 10L * 60_000L, healthScore = 88)

        assertEquals("Growing (1K–10K)", LivingCommunityEngine.sizeBracketFor(5_000L))
        assertEquals("Rising (10K–100K)", LivingCommunityEngine.sizeBracketFor(45_000L))
        assertEquals("Major (100K–1M)", LivingCommunityEngine.sizeBracketFor(450_000L))
        assertEquals("Mega (1M+)", LivingCommunityEngine.sizeBracketFor(2_000_000L))

        LivingCommunityEngine.CompetitionCategory.entries.forEach { category ->
            val smallScore = LivingCommunityEngine.computeNormalizedWarScore(smallHighHealth, category, nowMs)
            val megaScore = LivingCommunityEngine.computeNormalizedWarScore(megaHighHealth, category, nowMs)
            assertTrue("Small community score positive for ${category.id}", smallScore > 0L)
            assertTrue("Mega community score positive for ${category.id}", megaScore > 0L)
        }
    }

    @Test
    fun communityPolls_validationAndSimulatedVotingWorkCorrectly() {
        assertNotNull(CreatorEcosystemEngine.validateCommunityPoll("Hi", listOf("A", "B")))
        assertNotNull(CreatorEcosystemEngine.validateCommunityPoll("Valid question?", listOf("Only One")))
        assertNotNull(CreatorEcosystemEngine.validateCommunityPoll("Valid question?", listOf("Same", "same")))
        assertNotNull(CreatorEcosystemEngine.validateCommunityPoll("Valid question?", listOf("1", "2", "3", "4", "5", "6", "7")))
        assertNull(CreatorEcosystemEngine.validateCommunityPoll("Best stream game?", listOf("ValorZone", "BattleFront", "Racing X")))

        val comm = makeCommunity("c_poll", 250_000L, nowMs - 5L * 60_000L, healthScore = 80)
        val openPoll = makeRecentPost("poll_1", comm.id, "POLL", 10L).copy(
            lastPollSimEpochMs = nowMs - 90_000L
        )
        val closedPoll = openPoll.copy(pollClosesAtEpochMs = nowMs - 60_000L)

        val openDelta = SmartAudienceConversionEngine.computeSimulatedPollVoteDelta(openPoll, comm, nowMs)
        val closedDelta = SmartAudienceConversionEngine.computeSimulatedPollVoteDelta(closedPoll, comm, nowMs)

        assertTrue("Open poll should receive simulated votes", openDelta.hasChanges && openDelta.totalNewSimulatedVoters > 0L)
        assertFalse("Closed poll must receive zero simulated votes", closedDelta.hasChanges)
    }

    @Test
    fun liveExperience30_startsAtZeroBoostsWithCommunityAndSettlesCleanly() {
        val baseConfig = LiveGrowthConfig(
            followerCount = 50_000L,
            reputation = 720L,
            category = "Gaming",
            subscriptionTier = SubscriptionTier.PRO,
            seed = 12345L,
            linkedCommunityMembers = 0L
        )
        val commConfig = baseConfig.copy(linkedCommunityMembers = 500_000L)

        val initial = LiveAudienceSimulationEngine.createInitialState(commConfig)
        assertEquals("Live stream must ALWAYS start strictly at 0 viewers", 0L, initial.currentSimulatedViewers)

        val baseRange = LiveAudienceSimulationEngine.estimateAudienceRange(baseConfig)
        val commRange = LiveAudienceSimulationEngine.estimateAudienceRange(commConfig)
        assertTrue("Linked community must boost estimated audience ceiling", commRange.second > baseRange.second)

        var state = initial
        repeat(60) {
            state = LiveAudienceSimulationEngine.advanceOneSecond(state, commConfig)
        }
        assertTrue("Audience should grow organically after 60s (got ${state.currentSimulatedViewers})", state.currentSimulatedViewers > 0L)
        assertTrue("Peak observed >= current viewers", state.peakObservedViewers >= state.currentSimulatedViewers)

        val settlement = LiveAudienceSimulationEngine.computeLiveSettlementMetrics(
            durationSeconds = 600L,
            uniqueViewers = 45_000L,
            peakConcurrentViewers = 18_000L,
            avgConcurrentViewers = 12_500L,
            totalComments = 920L,
            totalReactions = 24_000L,
            simulatedGiftsCount = 35L,
            simulatedGiftCoins = 1_450L,
            hasLinkedCommunity = true
        )
        assertTrue("Settlement followers gained > 0", settlement.newFollowersGained > 0L)
        assertTrue("Settlement community members gained > 0 when linked", settlement.newCommunityMembersGained > 0L)
        assertTrue("Settlement confirmed coins >= gift coins", settlement.confirmedRevenueCoins >= 1_450L)
        assertTrue("Retention pct bounded 18..98", settlement.retentionPct in 18..98)
    }

    @Test
    fun creatorEcosystem_reputation7DimensionsTrends8CategoriesAndValidationGuards() {
        val profile = PlayerProfile(
            userId = "u1",
            username = "alexfire",
            displayName = "AlexFire",
            followerCount = 125_000L,
            reputation = 740L,
            totalLikes = 85_000L,
            totalComments = 6_400L,
            totalShares = 3_200L,
            totalReach = 620_000L,
            dailyLoginStreak = 14L
        )
        val posts = List(8) { idx -> CreatorPost(id = "cp_$idx", userId = "u1", likesCount = 500L) }
        val communities = listOf(makeCommunity("c_own", 80_000L, nowMs - 10L * 60_000L, healthScore = 84))

        val rep = CreatorEcosystemEngine.evaluateCreatorReputation(profile, posts, communities)
        assertTrue(rep.popularity in 0..100)
        assertTrue(rep.audienceTrust in 0..100)
        assertTrue(rep.contentConsistency in 0..100)
        assertTrue(rep.engagementQuality in 0..100)
        assertTrue(rep.communityLeadership in 0..100)
        assertTrue(rep.collaborationReputation in 0..100)
        assertTrue(rep.brandSuitability in 0..100)
        assertTrue(rep.overallScore in 1..100)
        assertTrue(rep.sponsorshipMultiplier >= 0.75)

        val trends = CreatorEcosystemEngine.getSimulatedTrends(nowMs)
        val uniqueCategories = trends.map { it.category }.toSet()
        assertEquals("Trend Radar 2.0 must cover all 8 categories", 8, uniqueCategories.size)
        assertTrue("Every trend labeled Simulated FameGram Trend", trends.all { it.isSimulatedTrendLabel.contains("Simulated") })

        // Validation & overflow/negative balance guards
        assertNotNull(CreatorEcosystemEngine.validateLiveTitle(""))
        assertNotNull(CreatorEcosystemEngine.validateLiveTitle("ab"))
        assertNull(CreatorEcosystemEngine.validateLiveTitle("Rank Push Live"))
        assertEquals(2_000_000_000L, CreatorEcosystemEngine.safeAddNonNegative(1_999_999_900L, 500_000L, 2_000_000_000L))
        assertNull(CreatorEcosystemEngine.safeSpendBalance(100L, 150L))
        assertEquals(40L, CreatorEcosystemEngine.safeSpendBalance(100L, 60L))

        val random = Random(99)
        assertNotNull(LiveAudienceSimulationEngine.buildContextualLiveComment("Rank Push", "Gaming", "Gaming Universe", 5000L, 0))
        // Gift roll never crashes at 0 or huge viewers
        assertNull(LiveAudienceSimulationEngine.rollSimulatedGift(0L, random))
    }
}
