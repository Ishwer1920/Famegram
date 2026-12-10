package com.example

import com.example.engine.CelebrityCatalog
import com.example.engine.CommunityLeagueEngine
import com.example.engine.CompetitiveCareerEngine
import com.example.engine.CreatorEmpireEngine
import com.example.engine.EntitlementResolver
import com.example.engine.LiveAudienceSimulationEngine
import com.example.engine.LiveGrowthConfig
import com.example.engine.LiveQuickReaction
import com.example.engine.LiveStudio40Engine
import com.example.engine.LivingCommunityEngine
import com.example.engine.LivingCreatorUniverseEngine
import com.example.engine.SandboxQuotaEngine
import com.example.engine.SmartActivityEngine
import com.example.engine.SubscriptionTier
import com.example.model.Community
import com.example.model.CommunityPost
import com.example.model.CreatorPost
import com.example.model.LiveStreamSession
import com.example.model.PlayerProfile
import com.example.ui.motion.GraphicsQualityMode
import com.example.ui.motion.MotionSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * FameGram 7.0 — Rise of the Creator Empire
 * Comprehensive Master Acceptance Test Suite covering Phases 1–8.
 */
class FameGram70MasterAcceptanceTest {

    // --- PHASE 1 & 7: ENTITLEMENTS, FRAMES & SANDBOX QUOTAS ---

    @Test
    fun radiumCodeAndPurchasedSubscriptionsGrantIdenticalFrameEntitlements() {
        val now = 1_750_000_000_000L
        val future = now + 86_400_000L * 30L
        val purchasedPro = PlayerProfile(
            userId = "u1",
            subscriptionTier = "PRO",
            premiumSource = "PLAY_BILLING",
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = future
        )
        val radiumPro = PlayerProfile(
            userId = "u2",
            subscriptionTier = "PRO",
            premiumSource = "REDEEM_CODE",
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = future
        )
        val rPurchased = EntitlementResolver.resolve(purchasedPro, now)
        val rRadium = EntitlementResolver.resolve(radiumPro, now)
        assertEquals(SubscriptionTier.PRO, rPurchased.activeTier)
        assertEquals(rPurchased.activeTier, rRadium.activeTier)
        assertEquals(rPurchased.canUseAnimatedProfileFrames, rRadium.canUseAnimatedProfileFrames)
        assertTrue(rRadium.canUseAnimatedProfileFrames)
    }

    @Test
    fun sandboxQuotasRespectTierLimitsAndFailedGenerationNeverConsumesQuota() {
        val now = 1_750_000_000_000L
        val future = now + 86_400_000L * 15L
        val basicSandbox = PlayerProfile(
            userId = "sb1",
            subscriptionTier = "BASIC",
            sandboxUnlimited = true,
            sandboxSubscriptionStatus = "ACTIVE",
            sandboxExpiresAtEpochMs = future,
            followerCount = 500L
        )
        assertEquals("₹99/month", SandboxQuotaEngine.SANDBOX_PRICE_DISPLAY)
        val basicQuota = SandboxQuotaEngine.quotaForTier(SubscriptionTier.BASIC)
        assertEquals(20_000L, basicQuota.maxPerUse)
        assertEquals(5, basicQuota.maxUsesPerDay)
        assertEquals(100_000L, basicQuota.maxFollowersPerDay)

        val proQuota = SandboxQuotaEngine.quotaForTier(SubscriptionTier.PRO)
        assertEquals(60_000L, proQuota.maxPerUse)
        assertEquals(10, proQuota.maxUsesPerDay)
        assertEquals(600_000L, proQuota.maxFollowersPerDay)

        val maxQuota = SandboxQuotaEngine.quotaForTier(SubscriptionTier.MAX)
        assertTrue(maxQuota.isUnlimitedGameplay)

        // Invalid over-limit request must return Invalid and never consume quota
        val invalid = SandboxQuotaEngine.validateGenerationRequest(basicSandbox, 25_000L, now)
        assertTrue(invalid is SandboxQuotaEngine.ValidationResult.Invalid)
        val snapAfterInvalid = SandboxQuotaEngine.resolveSnapshot(basicSandbox, now)
        assertEquals(0, snapAfterInvalid.attemptsUsedToday)
        assertEquals(0L, snapAfterInvalid.followersGeneratedToday)
    }

    // --- PHASE 2: SUPER COMMUNITY 6.0 ---

    @Test
    fun brandNewCommunityPostStartsGraduallyWithoutInstantJumpAndProgressesMonotonically() {
        val publishMs = 1_750_000_000_000L
        val comm = Community(
            id = "comm_2m",
            name = "Gaming Universe",
            category = "Gaming",
            memberCount = 2_000_000L,
            simulatedMemberCount = 2_000_000L,
            healthScore = 88,
            loyaltyScore = 82
        )
        val health = LivingCommunityEngine.CommunityHealthReport(
            score = 88,
            tier = LivingCommunityEngine.HealthTier.THRIVING,
            loyaltyScore = 82,
            engagementFactor = 85,
            retentionFactor = 84,
            ownerActivityFactor = 90,
            contentConsistencyFactor = 86,
            eventFactor = 80,
            recommendations = emptyList()
        )
        val freshPost = CommunityPost(
            id = "post_fresh",
            communityId = comm.id,
            text = "New gaming tournament starts tonight!",
            publishedEpochMs = publishMs,
            lastEngagementSimEpochMs = 0L
        )

        // At t = 0s (brand-new publish), engagement must start at 0 (no immediate jump!)
        val t0Delta = LivingCommunityEngine.simulateCommunityPostEngagement(
            post = freshPost,
            community = comm,
            healthReport = health,
            nowMs = publishMs,
            seed = 42L,
            growthPattern = LivingCommunityEngine.PostGrowthPattern.STEADY_ORGANIC
        )
        assertEquals(0L, t0Delta.likesDelta)

        // At t = 10s, tiny trickle (< 0.8% of target)
        val t10sDelta = LivingCommunityEngine.simulateCommunityPostEngagement(
            post = freshPost,
            community = comm,
            healthReport = health,
            nowMs = publishMs + 10_000L,
            seed = 42L,
            growthPattern = LivingCommunityEngine.PostGrowthPattern.STEADY_ORGANIC
        )
        // At t = 6h, substantial organic engagement far larger than at 10s
        val t6hDelta = LivingCommunityEngine.simulateCommunityPostEngagement(
            post = freshPost.copy(
                reachCount = t10sDelta.reachDelta,
                simulatedLikesCount = t10sDelta.likesDelta,
                lastEngagementSimEpochMs = publishMs + 10_000L
            ),
            community = comm,
            healthReport = health,
            nowMs = publishMs + 6L * 3_600_000L,
            seed = 42L,
            growthPattern = LivingCommunityEngine.PostGrowthPattern.STEADY_ORGANIC
        )
        assertTrue(t6hDelta.likesDelta > t10sDelta.likesDelta * 10L)
    }

    @Test
    fun communityLeagueSupportsAllTimeEightDivisionsSandboxSeparationLevelsAndWars() {
        assertEquals(6, CommunityLeagueEngine.LeaderboardPeriod.entries.size) // 24h, 48h, 7d, 30d, 365d, All-Time
        assertEquals(8, CommunityLeagueEngine.LeagueTier.entries.size)        // Bronze -> Global Champion
        assertEquals(
            CommunityLeagueEngine.LeagueTier.GLOBAL_CHAMPION,
            CommunityLeagueEngine.LeagueTier.forMemberCount(12_000_000L)
        )

        val organic = Community(id = "c_org", name = "Organic Club", category = "Gaming", memberCount = 120_000L, postCount = 40L, healthScore = 84)
        val sandbox = Community(id = "c_sb", name = "Sandbox Boosted", category = "Gaming", memberCount = 9_000_000L, postCount = 5L, healthScore = 60)

        val filtered = CommunityLeagueEngine.buildLeaderboard(
            communities = listOf(organic, sandbox),
            period = CommunityLeagueEngine.LeaderboardPeriod.ALL_TIME,
            mode = CommunityLeagueEngine.LeaderboardMode.OVERALL_PERFORMANCE,
            excludeSandboxAssisted = true,
            sandboxAssistedCommunityIds = setOf("c_sb")
        )
        assertEquals(1, filtered.topEntries.size)
        assertEquals("c_org", filtered.topEntries.first().community.id)

        val levelProgress = CommunityLeagueEngine.computeCommunityXpAndLevel(organic)
        assertTrue(levelProgress.level >= 2)
        val wars = CommunityLeagueEngine.buildCommunityWarMatchups(listOf(organic, sandbox))
        assertEquals(1, wars.size)
        assertTrue(CommunityLeagueEngine.canClaimRewardIdempotently("war_r1", emptySet()))
        assertFalse(CommunityLeagueEngine.canClaimRewardIdempotently("war_r1", setOf("war_r1")))
    }

    // --- PHASE 3: LIVE STUDIO 4.0 ---

    @Test
    fun liveStudio40EnforcesZeroStartBillionScalingUniqueVsConcurrentBoundedReactionsConsentAndNonDuplicatingRaids() {
        val billionConfig = LiveGrowthConfig(
            followerCount = 1_000_000_000L,
            reputation = 950L,
            category = "Gaming",
            hourOfDay = 20,
            subscriptionTier = SubscriptionTier.MAX,
            seed = 12345L
        )
        var state = LiveAudienceSimulationEngine.createInitialState(billionConfig)
        assertEquals(0L, state.currentSimulatedViewers)
        assertEquals(0L, state.uniqueObservedViewers)

        // Advance 300 seconds (5 minutes) and verify scaling + concurrent <= peak <= unique invariant
        repeat(300) {
            state = LiveAudienceSimulationEngine.advanceOneSecond(state, billionConfig)
            assertTrue(state.uniqueObservedViewers >= state.peakObservedViewers)
            assertTrue(state.peakObservedViewers >= state.currentSimulatedViewers)
        }
        assertTrue("1B follower live stream should scale past 15K viewers in 5m", state.peakObservedViewers > 15_000L)

        // Bounded floating reactions (1.8s..3.2s, capped at active limit)
        var particles = emptyList<LiveStudio40Engine.FloatingReactionParticle>()
        val baseMs = 1_750_000_000_000L
        repeat(20) { idx ->
            particles = LiveStudio40Engine.spawnReactionBurst(
                existing = particles,
                reaction = LiveQuickReaction.FIRE,
                burstCount = 6,
                nowMs = baseMs + idx * 50L,
                maxActiveParticles = LiveStudio40Engine.MAX_ACTIVE_PARTICLES_BALANCED,
                rng = Random(idx)
            )
        }
        assertTrue(particles.size <= LiveStudio40Engine.MAX_ACTIVE_PARTICLES_BALANCED)
        assertTrue(particles.all { it.durationMs in LiveStudio40Engine.MIN_REACTION_DURATION_MS..LiveStudio40Engine.MAX_REACTION_DURATION_MS })

        // 4 multi-guest layouts + consent check for real users
        assertEquals(4, LiveStudio40Engine.LiveStageLayout.entries.size)
        val realCandidate = LiveStudio40Engine.LiveGuestCandidate(
            id = "real_1", name = "Real Friend", handle = "realfriend", niche = "Tech",
            isSimulated = false, requiresExplicitConsent = true
        )
        val realInvite = LiveStudio40Engine.requestGuestInvite(realCandidate, currentActiveGuestCount = 1)
        assertEquals(LiveStudio40Engine.GuestInviteStatus.PENDING_CONSENT, realInvite.getOrThrow())

        // Live Raid conserves audience without duplication & enforces idempotency
        val target = CelebrityCatalog.DIRECTORY.first()
        val raid = LiveStudio40Engine.planLiveRaid(
            raidId = "raid_001",
            sourceHostHandle = "host",
            sourceConcurrentViewers = 50_000L,
            target = target,
            executedRaidIds = emptySet()
        ).getOrThrow()
        assertEquals(50_000L, raid.transferredViewers + raid.remainingSourceViewers)
        val duplicateRaid = LiveStudio40Engine.planLiveRaid(
            raidId = "raid_001",
            sourceHostHandle = "host",
            sourceConcurrentViewers = 50_000L,
            target = target,
            executedRaidIds = setOf("raid_001")
        )
        assertTrue(duplicateRaid.isFailure)
    }

    // --- PHASE 4: LIVING CREATOR UNIVERSE ---

    @Test
    fun livingCreatorUniverseTrendsWorldEventsPersonalitiesAndContentQualityWorkDeterministically() {
        val now = 1_750_000_000_000L
        val events = LivingCreatorUniverseEngine.getActiveWorldEvents(now)
        assertTrue(events.isNotEmpty())
        assertTrue(events.all { it.isActive })

        val trendsNow = LivingCreatorUniverseEngine.evaluateGlobalTrends(now, events)
        assertTrue(trendsNow.isNotEmpty())
        val history = LivingCreatorUniverseEngine.recordTrendHistorySnapshot(emptyList(), trendsNow, now)
        assertNotNull(history)

        val creators = LivingCreatorUniverseEngine.getActiveSimulatedCreators(limit = 50, nowEpochMs = now)
        assertTrue(creators.size <= LivingCreatorUniverseEngine.MAX_ACTIVE_SIMULATED_CREATORS)
        assertTrue(creators.all { it.isSimulated })

        val highQuality = LivingCreatorUniverseEngine.assessContentProduction(
            LivingCreatorUniverseEngine.ContentProductionSpec(
                niche = "Gaming",
                topic = "Zero-Hit Boss Breakdown",
                hookStyle = "Curiosity Hook",
                editingQuality = 90,
                publishHour = 20,
                matchingTrendStage = LivingCreatorUniverseEngine.TrendStage.EMERGING,
                recentPostFrequencyToday = 1,
                seed = 77L
            )
        )
        val spammedLow = LivingCreatorUniverseEngine.assessContentProduction(
            LivingCreatorUniverseEngine.ContentProductionSpec(
                niche = "Gaming",
                topic = "hi",
                editingQuality = 30,
                publishHour = 3,
                matchingTrendStage = LivingCreatorUniverseEngine.TrendStage.EXPIRED,
                recentPostFrequencyToday = 10,
                seed = 77L
            )
        )
        assertTrue(highQuality.qualityScore > spammedLow.qualityScore)
        assertTrue(spammedLow.audienceFatiguePenalty > 0.0)
    }

    // --- PHASE 5: CREATOR EMPIRE & ECONOMY 3.0 ---

    @Test
    fun creatorEmpireBusinessesCanLoseMoneyHqAndAgencyScaleAndLedgerIsIdempotentAndOverflowSafe() {
        assertEquals(9, CreatorEmpireEngine.BusinessCategory.entries.size)
        assertEquals(6, CreatorEmpireEngine.HqTier.entries.size)
        assertEquals(8, CreatorEmpireEngine.HqEquipmentType.entries.size)
        assertEquals(7, CreatorEmpireEngine.StaffRole.entries.size)

        // Poorly managed business under weak demand must NOT be automatically profitable
        val struggling = CreatorEmpireEngine.VirtualBusiness(
            id = "b1",
            name = "Struggling Startup",
            category = CreatorEmpireEngine.BusinessCategory.TECH_STARTUP,
            level = 1,
            reputation = 15,
            employeeCount = 8,
            staffSkillAvg = 20,
            activeContracts = 0
        )
        val lossReport = CreatorEmpireEngine.evaluateBusinessCycle(struggling, marketDemandFactor = 0.55)
        assertFalse(lossReport.isProfitable)
        assertTrue(lossReport.netSimulatedProfit < 0L)

        // HQ upgrades meaningfully boost content quality & live retention
        val starterBonuses = CreatorEmpireEngine.computeHqBonuses(CreatorEmpireEngine.HqState())
        val upgradedHq = CreatorEmpireEngine.HqState(
            tier = CreatorEmpireEngine.HqTier.PRODUCTION_HQ,
            equipmentLevels = CreatorEmpireEngine.HqEquipmentType.entries.associateWith { 5 }
        )
        val upgradedBonuses = CreatorEmpireEngine.computeHqBonuses(upgradedHq)
        assertTrue(upgradedBonuses.contentQualityBonusPct > starterBonuses.contentQualityBonusPct)
        assertTrue(upgradedBonuses.liveRetentionBonusPct > starterBonuses.liveRetentionBonusPct)

        // Idempotent & overflow-safe economy ledger
        val ledger0 = CreatorEmpireEngine.EconomyLedgerSummary(0L, 0L, 0L, emptyList(), emptySet())
        val tx = CreatorEmpireEngine.EconomyTransaction("deal_1", "Lumina Gear (Sim)", 5_000L, "SPONSORSHIP")
        val first = CreatorEmpireEngine.recordIdempotentTransaction(10_000L, ledger0, tx)
        assertNotNull(first)
        assertEquals(15_000L, first!!.first)
        val duplicate = CreatorEmpireEngine.recordIdempotentTransaction(first.first, first.second, tx)
        assertNull(duplicate)

        // Overflow safety
        val clamped = CreatorEmpireEngine.safeAddCoins(Long.MAX_VALUE - 5L, 500L)
        assertEquals(CreatorEmpireEngine.MAX_VIRTUAL_COINS, clamped)
    }

    // --- PHASE 6: COMPETITIVE GAMEPLAY & PROGRESSION ---

    @Test
    fun competitiveCareerCoversAwardsSandboxSeparationStoryModeProgressCollabConsentAndReputationRecovery() {
        assertEquals(12, CompetitiveCareerEngine.AwardCategory.entries.size)
        assertEquals(7, CompetitiveCareerEngine.CareerRank.entries.size)

        val veteranOrganic = PlayerProfile(
            userId = "u_vet",
            followerCount = 150_000L,
            totalLikes = 450_000L,
            reputation = 650L,
            verifiedBadge = true,
            sandboxUnlimited = false
        )
        val posts = List(10) { i ->
            CreatorPost(id = "p_$i", mediaType = if (i % 2 == 0) "REEL" else "PHOTO", likesCount = 1_500L)
        }
        val lives = listOf(LiveStreamSession(id = "l_1"), LiveStreamSession(id = "l_2"))
        val comms = listOf(Community(id = "c_1", ownerUid = "u_vet", isSimulatedSeed = false, healthScore = 90))

        // Story Mode automatically recognizes existing progress across 10 chapters
        val chapters = CompetitiveCareerEngine.evaluateCareerStoryChapters(veteranOrganic, posts, comms, lives)
        assertEquals(10, chapters.size)
        assertTrue(chapters.take(6).all { it.completed })

        // Awards separate Sandbox accounts from Organic Hall of Fame
        val rep = CompetitiveCareerEngine.computeSixAxisReputation(veteranOrganic, posts, comms, lives)
        val organicAwards = CompetitiveCareerEngine.evaluateGlobalCreatorAwards(veteranOrganic, posts, comms, lives, rep)
        val sandboxAwards = CompetitiveCareerEngine.evaluateGlobalCreatorAwards(
            veteranOrganic.copy(
                sandboxUnlimited = true,
                sandboxSubscriptionStatus = "ACTIVE",
                sandboxExpiresAtEpochMs = System.currentTimeMillis() + 86_400_000L
            ),
            posts,
            comms,
            lives,
            rep
        )
        assertTrue(organicAwards.all { it.isEligibleForOrganicHallOfFame })
        assertTrue(sandboxAwards.none { it.isEligibleForOrganicHallOfFame })
        assertTrue(sandboxAwards.none { it.isWinner })

        // Reputation recovery improves axes positively
        val recovered = CompetitiveCareerEngine.applyReputationRecoveryAction(
            rep.copy(audienceTrust = 40),
            CompetitiveCareerEngine.ReputationAction.TRANSPARENT_UPDATE
        )
        assertTrue(recovered.audienceTrust > 40)

        // Collaboration consent for real user + duplicate attribution block
        val simPartner = LivingCreatorUniverseEngine.getActiveSimulatedCreators().first()
        val realCollab = CompetitiveCareerEngine.evaluateCollaborationProposal(
            collabId = "col_real",
            playerNiche = "Gaming",
            playerFollowers = 50_000L,
            partner = simPartner,
            format = CompetitiveCareerEngine.CollabFormat.JOINT_REEL,
            isRealUserPartner = true
        )
        assertEquals(CompetitiveCareerEngine.CollabProposalStatus.PENDING_REAL_USER_CONSENT, realCollab.status)

        val dupCollab = CompetitiveCareerEngine.evaluateCollaborationProposal(
            collabId = "col_dup",
            playerNiche = "Gaming",
            playerFollowers = 50_000L,
            partner = simPartner,
            format = CompetitiveCareerEngine.CollabFormat.JOINT_REEL,
            settledCollabIds = setOf("col_dup")
        )
        assertEquals(CompetitiveCareerEngine.CollabProposalStatus.DUPLICATE_BLOCKED, dupCollab.status)
    }

    // --- PHASE 7 & 8: SMART ACTIVITY, MESSAGES 4.0 & GRAPHICS MODES ---

    @Test
    fun smartActivityAggregatesBurstsMessagesFiltersWorkAndThreeGraphicsModesExist() {
        val rawEvents = listOf(
            SmartActivityEngine.RawActivityEvent("e1", SmartActivityEngine.ActivityCategory.ENGAGEMENT, "LIKE", "post_9", "your Reel", "mayasol.creates", count = 1L, timestampMs = 1000L),
            SmartActivityEngine.RawActivityEvent("e2", SmartActivityEngine.ActivityCategory.ENGAGEMENT, "LIKE", "post_9", "your Reel", "kaiblaze.gg", count = 240L, timestampMs = 2000L)
        )
        val aggregated = SmartActivityEngine.aggregateActivityFeed(rawEvents)
        assertEquals(1, aggregated.size)
        assertEquals(241L, aggregated.first().totalCount)
        assertTrue(aggregated.first().headline.contains("240 others"))

        val threads = listOf(
            SmartActivityEngine.MessageThreadSummary("t1", "kaiblaze.gg", "GG!", unreadCount = 2, isPinned = true, updatedAtMs = 100L),
            SmartActivityEngine.MessageThreadSummary("t2", "mayasol.creates", "Collab?", unreadCount = 0, isArchived = true, updatedAtMs = 200L),
            SmartActivityEngine.MessageThreadSummary("t3", "newfan", "Hello", unreadCount = 1, isRequest = true, updatedAtMs = 300L)
        )
        assertEquals(1, SmartActivityEngine.filterInboxThreads(threads, SmartActivityEngine.InboxFilter.PINNED).size)
        assertEquals(1, SmartActivityEngine.filterInboxThreads(threads, SmartActivityEngine.InboxFilter.ARCHIVED).size)
        assertEquals(1, SmartActivityEngine.filterInboxThreads(threads, SmartActivityEngine.InboxFilter.REQUESTS).size)

        val reacted = SmartActivityEngine.toggleMessageReaction(emptyMap(), "🔥", currentlyReactedByUser = false)
        assertEquals(1, reacted["🔥"])
        val unreacted = SmartActivityEngine.toggleMessageReaction(reacted, "🔥", currentlyReactedByUser = true)
        assertFalse("🔥" in unreacted)

        // 3 Graphics performance modes
        assertEquals(3, GraphicsQualityMode.entries.size)
        val saver = MotionSettings.forPreset(GraphicsQualityMode.BATTERY_SAVER)
        assertFalse(saver.allowContinuousFrames)
        val ultra = MotionSettings.forPreset(GraphicsQualityMode.ULTRA_EXPERIENCE)
        assertTrue(ultra.allowContinuousFrames)
    }
}
