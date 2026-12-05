package com.example

import com.example.engine.CommunityDiscoveryEngine
import com.example.engine.CommunityLeagueEngine
import com.example.engine.SmartAudienceConversionEngine
import com.example.engine.SmartAudienceConversionEngine.PromoChannel
import com.example.model.Community
import com.example.model.CommunityPost
import com.example.model.PromotionCampaign
import com.google.firebase.Timestamp
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Community20EngineTest {

    private fun sampleCommunity(
        id: String = "comm_tech_1",
        name: String = "Creator Tech Lab",
        category: String = "Technology",
        visibility: String = "PUBLIC",
        realMembers: Long = 1L,
        simMembers: Long = 0L,
        growthBuckets: Map<String, Long> = emptyMap(),
        historyStartedAtEpochMs: Long = 0L,
        ownerUid: String = "uid_player",
        ownerProfileId: String = "primary",
        isSimulatedSeed: Boolean = false
    ): Community = Community(
        id = id,
        name = name,
        description = "Daily creator studio gear, editing breakdowns, and growth strategies.",
        category = category,
        visibility = visibility,
        ownerUid = ownerUid,
        ownerProfileId = ownerProfileId,
        memberCount = realMembers + simMembers,
        realMemberCount = realMembers,
        simulatedMemberCount = simMembers,
        memberUids = if (realMembers > 0L) listOf(ownerUid) else emptyList(),
        postCount = 4L,
        rules = "Be constructive\nNo spam",
        interestTags = listOf("tech", "filmmaking", "editing"),
        growthBuckets = growthBuckets,
        historyStartedAtEpochMs = historyStartedAtEpochMs,
        isSimulatedSeed = isSimulatedSeed
    )

    @Test
    fun `smart audience conversion bands stay within 70-80 percent across all promo channels`() {
        val community = sampleCommunity(simMembers = 0L)
        val cases = listOf(
            Triple(PromoChannel.STORY, null, 70.0..75.0),
            Triple(PromoChannel.POST, null, 70.0..75.0),
            Triple(PromoChannel.REEL, null, 72.0..78.0),
            Triple(PromoChannel.AD, "SMALL", 70.0..74.0),
            Triple(PromoChannel.AD, "MEDIUM", 74.0..77.0),
            Triple(PromoChannel.AD, "LARGE", 77.0..80.0)
        )

        cases.forEach { (channel, planId, expectedRange) ->
            val delta = SmartAudienceConversionEngine.computeConversionTickV2(
                uniqueReachDelta = 1_000L,
                totalEligibleSoFar = 0L,
                totalJoinedSoFar = 0L,
                creatorCategory = "Technology",
                promoCaption = "Join my tech filmmaking community!",
                community = community,
                channel = channel,
                hasInteractiveCta = true,
                adPlanId = planId,
                forceZeroOverlapForFreshCohort = true
            )
            assertEquals(1_000L, delta.eligibleNonMemberReachDelta)
            assertEquals(0L, delta.existingMembersReachedDelta)
            assertTrue(
                "Channel $channel ($planId) conversion ${delta.conversionRatePct}% outside $expectedRange",
                delta.conversionRatePct in expectedRange
            )
            assertTrue(delta.impressionsDelta >= delta.uniqueReachDelta)
            assertTrue(delta.clicksDelta >= delta.communityVisitsDelta)
            assertTrue(delta.communityVisitsDelta >= delta.joinsDelta)
            assertTrue(delta.joinsDelta <= delta.eligibleNonMemberReachDelta)
        }
    }

    @Test
    fun `fractional carry-over preserves conversions across tiny ticks without rounding loss`() {
        val community = sampleCommunity(simMembers = 0L)
        var carry = 0.0
        var totalEligible = 0L
        var totalJoined = 0L

        // 100 tiny ticks of 1 viewer each should convert ~70-75 members total (not 0!)
        repeat(100) {
            val delta = SmartAudienceConversionEngine.computeConversionTickV2(
                uniqueReachDelta = 1L,
                totalEligibleSoFar = totalEligible,
                totalJoinedSoFar = totalJoined,
                previousCarryOver = carry,
                creatorCategory = "Technology",
                promoCaption = "Join our tech community!",
                community = community,
                channel = PromoChannel.STORY,
                forceZeroOverlapForFreshCohort = true
            )
            totalEligible += delta.eligibleNonMemberReachDelta
            totalJoined += delta.joinsDelta
            carry = delta.nextCarryOver
        }

        assertEquals(100L, totalEligible)
        assertTrue("Expected 70..75 joins across 100 tiny ticks, got $totalJoined", totalJoined in 70L..75L)
    }

    @Test
    fun `private community routes simulated promo viewers to approval requests with zero auto-joins`() {
        val privateComm = sampleCommunity(visibility = "PRIVATE", simMembers = 0L)
        val projection = SmartAudienceConversionEngine.projectCommunityPromo(
            followerCount = 5_000L,
            creatorCategory = "Technology",
            promoCaption = "Apply to join my private club",
            community = privateComm,
            channel = PromoChannel.POST
        )
        assertEquals(0L, projection.projectedJoins)

        val delta = SmartAudienceConversionEngine.computeConversionTickV2(
            uniqueReachDelta = 200L,
            totalEligibleSoFar = 0L,
            totalJoinedSoFar = 0L,
            creatorCategory = "Technology",
            promoCaption = "Apply to join my private club",
            community = privateComm,
            channel = PromoChannel.POST,
            forceZeroOverlapForFreshCohort = true
        )
        assertEquals(0L, delta.joinsDelta)
        assertTrue(delta.pendingApprovalRequestsDelta in 140L..150L)
    }

    @Test
    fun `existing member overlap reduces eligible non-member reach on repeated promos`() {
        val saturatedComm = sampleCommunity(simMembers = 4_000L)
        val delta = SmartAudienceConversionEngine.computeConversionTickV2(
            uniqueReachDelta = 500L,
            totalEligibleSoFar = 0L,
            totalJoinedSoFar = 0L,
            creatorCategory = "Technology",
            promoCaption = "Join again",
            community = saturatedComm,
            channel = PromoChannel.POST,
            recentPromosForSameCommunity = 3,
            forceZeroOverlapForFreshCohort = false
        )
        assertTrue(delta.existingMembersReachedDelta > 0L)
        assertEquals(500L, delta.eligibleNonMemberReachDelta + delta.existingMembersReachedDelta)
        assertTrue(delta.joinsDelta <= delta.eligibleNonMemberReachDelta)
    }

    @Test
    fun `bio link conversion funnel produces joins when linked and stops immediately when unlinked`() {
        val publicComm = sampleCommunity(simMembers = 0L)
        val activeTick = SmartAudienceConversionEngine.computeBioLinkConversionTick(
            profileVisitsDelta = 500L,
            creatorCategory = "Technology",
            bioCommunity = publicComm
        )
        assertTrue(activeTick.bioClicksDelta > 0L)
        assertTrue(activeTick.communityVisitsDelta in 1L..activeTick.bioClicksDelta)
        assertTrue(activeTick.joinsDelta in 1L..activeTick.communityVisitsDelta)

        val unlinkedTick = SmartAudienceConversionEngine.computeBioLinkConversionTick(
            profileVisitsDelta = 500L,
            creatorCategory = "Technology",
            bioCommunity = null
        )
        assertEquals(0L, unlinkedTick.bioClicksDelta)
        assertEquals(0L, unlinkedTick.joinsDelta)

        val privateBioTick = SmartAudienceConversionEngine.computeBioLinkConversionTick(
            profileVisitsDelta = 500L,
            creatorCategory = "Technology",
            bioCommunity = sampleCommunity(visibility = "PRIVATE")
        )
        assertEquals(0L, privateBioTick.joinsDelta)
    }

    @Test
    fun `simulated poll voting is strictly bounded by simulated members and stops when closed`() {
        val nowMs = 1_750_000_000_000L
        val community = sampleCommunity(simMembers = 200L)
        val openPoll = CommunityPost(
            id = "poll_1",
            communityId = community.id,
            postType = "POLL",
            text = "Next deep-dive video?",
            pollOptions = listOf("Camera Rig", "Color Grading", "Audio Setup", "Monetization"),
            pollDurationHours = 24L,
            pollClosesAtEpochMs = nowMs + 12L * 3_600_000L,
            createdAt = Timestamp(Date(nowMs - 6L * 3_600_000L))
        )

        val delta = SmartAudienceConversionEngine.computeSimulatedPollVoteDelta(openPoll, community, nowMs)
        assertTrue(delta.hasChanges)
        assertEquals(4, delta.optionVoteDeltas.size)
        assertEquals(delta.totalNewSimulatedVoters, delta.optionVoteDeltas.sum())
        assertTrue(delta.totalNewSimulatedVoters <= 200L)

        val closedPoll = openPoll.copy(pollClosesAtEpochMs = nowMs - 1_000L)
        val closedDelta = SmartAudienceConversionEngine.computeSimulatedPollVoteDelta(closedPoll, community, nowMs)
        assertFalse(closedDelta.hasChanges)
        assertEquals(0L, closedDelta.totalNewSimulatedVoters)
    }

    @Test
    fun `rolling leaderboard computes accurate multi-window growth and flags pre-migration history honestly`() {
        val nowMs = 1_750_000_000_000L
        val hNow = nowMs / CommunityLeagueEngine.ONE_HOUR_MS
        val dNow = nowMs / CommunityLeagueEngine.ONE_DAY_MS

        var bucketsFast = CommunityLeagueEngine.recordGrowthInBuckets(emptyMap(), joinedDelta = 400L, lostDelta = 20L, nowEpochMs = nowMs)
        bucketsFast = CommunityLeagueEngine.recordGrowthInBuckets(bucketsFast, joinedDelta = 300L, nowEpochMs = nowMs - 30L * CommunityLeagueEngine.ONE_HOUR_MS)

        // Add older 10-day growth for 30d window
        val oldDayKey = "d_${dNow - 10L}"
        val bucketsWithMonth = bucketsFast + (oldDayKey to 1_500L)

        val fastComm = sampleCommunity(
            id = "c_fast",
            name = "Fast Growers",
            simMembers = 2_200L,
            growthBuckets = bucketsWithMonth,
            historyStartedAtEpochMs = nowMs - 15L * CommunityLeagueEngine.ONE_DAY_MS
        )
        val legacyComm = sampleCommunity(
            id = "c_legacy",
            name = "Pre-Migration Giant",
            simMembers = 50_000L,
            growthBuckets = emptyMap(),
            historyStartedAtEpochMs = 0L,
            ownerUid = "other_uid"
        )

        val g24 = CommunityLeagueEngine.computePeriodGrowth(fastComm, CommunityLeagueEngine.LeaderboardPeriod.HOURS_24, nowMs)
        assertTrue(g24.hasSufficientHistory)
        assertEquals(400L, g24.grossJoins)
        assertEquals(20L, g24.departures)
        assertEquals(380L, g24.netNewMembers)

        val g48 = CommunityLeagueEngine.computePeriodGrowth(fastComm, CommunityLeagueEngine.LeaderboardPeriod.HOURS_48, nowMs)
        assertEquals(700L, g48.grossJoins)
        assertEquals(680L, g48.netNewMembers)

        val g30 = CommunityLeagueEngine.computePeriodGrowth(fastComm, CommunityLeagueEngine.LeaderboardPeriod.DAYS_30, nowMs)
        assertEquals(2_200L, g30.grossJoins)
        assertEquals(2_180L, g30.netNewMembers)

        val legacy24 = CommunityLeagueEngine.computePeriodGrowth(legacyComm, CommunityLeagueEngine.LeaderboardPeriod.HOURS_24, nowMs)
        assertFalse(legacy24.hasSufficientHistory)
        assertEquals(0L, legacy24.netNewMembers)

        // Fastest Growing ranks c_fast above c_legacy because c_legacy has insufficient growth history
        val fastestBoard = CommunityLeagueEngine.buildLeaderboard(
            communities = listOf(legacyComm, fastComm),
            period = CommunityLeagueEngine.LeaderboardPeriod.HOURS_24,
            mode = CommunityLeagueEngine.LeaderboardMode.FASTEST_GROWING,
            playerUserId = "uid_player",
            playerProfileId = "primary",
            nowEpochMs = nowMs
        )
        assertEquals("c_fast", fastestBoard.topEntries.first().community.id)
        assertEquals(1, fastestBoard.insufficientHistoryCount)
        assertEquals(1, fastestBoard.playerCommunityEntries.size)

        // Most Members ranks c_legacy #1
        val largestBoard = CommunityLeagueEngine.buildLeaderboard(
            communities = listOf(legacyComm, fastComm),
            period = CommunityLeagueEngine.LeaderboardPeriod.HOURS_24,
            mode = CommunityLeagueEngine.LeaderboardMode.MOST_MEMBERS,
            nowEpochMs = nowMs
        )
        assertEquals("c_legacy", largestBoard.topEntries.first().community.id)
        assertEquals(CommunityLeagueEngine.LeagueTier.DIAMOND, largestBoard.topEntries.first().tier)
        // Verify exact current hour key format
        assertTrue(bucketsFast.containsKey("h_$hNow"))
    }

    @Test
    fun `community milestones, missions, and analytics reconcile across all 7 acquisition sources`() {
        val nowMs = 1_750_000_000_000L
        val buckets = CommunityLeagueEngine.recordGrowthInBuckets(emptyMap(), joinedDelta = 620L, nowEpochMs = nowMs)
        val community = sampleCommunity(
            simMembers = 1_250L,
            growthBuckets = buckets,
            historyStartedAtEpochMs = nowMs
        ).copy(
            acquisitionBySource = mapOf(
                "STORY" to 250L,
                "POST" to 200L,
                "REEL" to 300L,
                "BIO" to 150L,
                "AD" to 300L,
                "ORGANIC" to 40L,
                "DIRECT" to 10L
            ),
            claimedMilestoneIds = listOf("cm_100")
        )
        val pollPost = CommunityPost(
            id = "p_poll",
            communityId = community.id,
            postType = "POLL",
            pollOptions = listOf("A", "B"),
            realPollVotes = listOf(5L, 7L),
            simulatedPollVotes = listOf(60L, 48L)
        )
        val promo = PromotionCampaign(
            id = "promo_1",
            targetCommunityId = community.id,
            eligibleNonMemberReach = 1_000L,
            membersJoined = 750L
        )

        val milestones = CommunityLeagueEngine.evaluateMilestones(community, globalRank = 5, categoryRank = 1)
        assertTrue(milestones.first { it.id == "cm_100" }.claimed)
        assertTrue(milestones.first { it.id == "cm_1k" }.achieved)
        assertFalse(milestones.first { it.id == "cm_1k" }.claimed)
        assertTrue(milestones.first { it.id == "cm_cat1" }.achieved)

        val missions = CommunityLeagueEngine.evaluateMissions(community, listOf(pollPost), listOf(promo), categoryRank = 1, nowEpochMs = nowMs)
        assertTrue(missions.all { it.completed })

        val analytics = CommunityLeagueEngine.buildAnalyticsSummary(community, listOf(pollPost), listOf(promo), globalRank = 5, nowEpochMs = nowMs)
        assertEquals(1_251L, analytics.totalMembers)
        assertEquals(1L, analytics.realMembers)
        assertEquals(1_250L, analytics.simulatedMembers)
        assertEquals(7, analytics.acquisitionBySource.size)
        assertEquals(1_250L, analytics.acquisitionBySource.values.sum())
        assertEquals(7, analytics.last7DaysChart.size)
        assertEquals(120L, analytics.pollVotesTotal)
        assertEquals(75.0, analytics.promoConversionRatePct, 0.01)

        // Discovery ranking prioritizes matching niche & active communities
        val offNiche = sampleCommunity(id = "c_cook", name = "Cooking Club", category = "Food", simMembers = 100L, ownerUid = "other_uid")
        val testProfile = com.example.model.PlayerProfile(
            userId = "uid_player",
            activeProfileId = "primary",
            username = "tech_creator",
            category = "Technology",
            interests = listOf("tech", "filmmaking")
        )
        val ranked = CommunityDiscoveryEngine.rankCommunities(
            communities = listOf(offNiche, community),
            profile = testProfile,
            nowEpochMs = nowMs
        )
        assertEquals(community.id, ranked.first().community.id)
    }
}
