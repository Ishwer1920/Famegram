package com.example

import com.example.data.GuestMigrationDecision
import com.example.data.GuestMigrationPlanner
import com.example.data.GuestSessionData
import com.example.engine.AdminSecurityEngine
import com.example.engine.AdminVerificationOutcome
import com.example.engine.LiveAudienceSimulationEngine
import com.example.engine.LiveGrowthConfig
import com.example.engine.LiveGrowthPhase
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.SubscriptionTier
import com.example.model.AdminAccessAttemptState
import com.example.model.AdminSession
import com.example.model.AppFeatureKey
import com.example.model.FeatureAvailabilityState
import com.example.model.GlobalAdminConfig
import com.example.model.PlayerProfile
import com.example.ui.auth.AuthErrorMapper
import com.google.android.gms.common.ConnectionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprehensive verification suite for Phases 1-7:
 * - Phase 1: AuthErrorMapper diagnostics & Play Services check
 * - Phase 2: Guest Mode local profile & safe non-destructive Google linking/conflict planner
 * - Phase 3: Zero-trust AdminSecurityEngine (salted SHA-256, non-admin denial, lockout, session TTL, feature flags & rollout, ordering)
 * - Phase 4 & 5: Multi-profile tier limits (Free=1, Basic=2, Pro=3, Max=6) & downgrade preservation
 * - Phase 6 & 7: Realistic LiveAudienceSimulationEngine (strict 0 start, non-linear growth, 1B curve calibration, tier discovery multipliers, 100M cap)
 */
class ProductionUpgradeV6Test {

    // --- PHASE 1: AUTH ERROR MAPPING & PLAY SERVICES ---

    @Test
    fun authErrorMapperHandlesCommonExceptionsAndPlayServicesStatus() {
        assertTrue(AuthErrorMapper.isPlayServicesStatusUsable(ConnectionResult.SUCCESS))
        assertFalse(AuthErrorMapper.isPlayServicesStatusUsable(ConnectionResult.SERVICE_MISSING))
        assertFalse(AuthErrorMapper.isPlayServicesStatusUsable(ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED))

        val genericErr = AuthErrorMapper.mapException(IllegalStateException("Network connection timeout"))
        assertFalse(genericErr.isCancellation)
        assertTrue(genericErr.userMessage.isNotBlank())
        assertTrue(genericErr.diagnosticCode.isNotBlank())
    }

    // --- PHASE 2: GUEST MODE & NON-DESTRUCTIVE MIGRATION ---

    @Test
    fun guestMigrationPlannerProtectsExistingCloudDataAndMergesSafely() {
        val guest = GuestSessionData(
            active = true,
            guestId = "guest_abc123",
            displayName = "Aria Guest",
            username = "aria.guest",
            bio = "Testing FameGram without Gmail",
            interests = listOf("Music", "Travel"),
            contentPreferences = listOf("Reels"),
            onboardingCompleted = true,
            onboardingStep = 4L
        )
        val existingCloud = PlayerProfile(
            id = "uid_google_1",
            userId = "uid_google_1",
            username = "aria.official",
            displayName = "Aria Official",
            interests = listOf("Fashion"),
            onboardingCompleted = true,
            onboardingStep = 4L
        )

        // Keeping existing cloud account produces empty mutation map (zero overwrite!)
        val keepMap = GuestMigrationPlanner.buildMigrationFields(
            guest = guest,
            existingCloudProfile = existingCloud,
            decision = GuestMigrationDecision.KEEP_EXISTING_CLOUD_ACCOUNT
        )
        assertTrue(keepMap.isEmpty())

        // Merging combines interests without losing existing cloud interests
        val mergeMap = GuestMigrationPlanner.buildMigrationFields(
            guest = guest,
            existingCloudProfile = existingCloud,
            decision = GuestMigrationDecision.MERGE_GUEST_PROFILE_INTO_CLOUD
        )
        @Suppress("UNCHECKED_CAST")
        val mergedInterests = mergeMap["interests"] as List<String>
        assertTrue("Fashion" in mergedInterests)
        assertTrue("Music" in mergedInterests)
        assertTrue("Travel" in mergedInterests)
        assertEquals(true, mergeMap["onboardingCompleted"])
    }

    // --- PHASE 3: ZERO-TRUST ADMIN SECURITY & FEATURE FLAGS ---

    @Test
    fun adminSecurityEngineEnforcesAllowlistSaltedHashRateLimitAndSessionTtl() {
        val now = 1_800_000_000_000L
        val cleanState = AdminAccessAttemptState(uid = "uid_1", failedAttempts = 0L, lockedUntilEpochMs = 0L)

        // Non-allowlisted email is ALWAYS denied even with valid digest match
        val strangerDigest = AdminSecurityEngine.computeSaltedDigest("secret_test_pass")
        val nonAdminResult = AdminSecurityEngine.evaluateAttempt(
            email = "notadmin@gmail.com",
            rawPasscode = "secret_test_pass",
            attemptState = cleanState,
            expectedDigest = strangerDigest,
            nowMs = now
        )
        assertTrue(nonAdminResult is AdminVerificationOutcome.Denied)

        // Allowlisted admin with wrong credential is denied and increments rate-limit state
        val wrongResult = AdminSecurityEngine.evaluateAttempt(
            email = "ishwer1920@gmail.com",
            rawPasscode = "wrong_guess",
            attemptState = cleanState,
            expectedDigest = AdminSecurityEngine.FALLBACK_VERIFIER_DIGEST,
            nowMs = now
        )
        assertTrue(wrongResult is AdminVerificationOutcome.Denied)

        // 5th failed attempt triggers 15-minute lockout
        val nearLockState = AdminAccessAttemptState(uid = "uid_admin", failedAttempts = 4L, lockedUntilEpochMs = 0L)
        val lockoutResult = AdminSecurityEngine.evaluateAttempt(
            email = "ishwer1920@gmail.com",
            rawPasscode = "wrong_5th",
            attemptState = nearLockState,
            expectedDigest = AdminSecurityEngine.FALLBACK_VERIFIER_DIGEST,
            nowMs = now
        )
        assertTrue(lockoutResult is AdminVerificationOutcome.RateLimited)

        // Active lockout rejects even a valid credential until timer expires
        val lockedState = AdminAccessAttemptState(
            uid = "uid_admin",
            failedAttempts = 5L,
            lockedUntilEpochMs = now + 120_000L
        )
        val blockedDuringLock = AdminSecurityEngine.evaluateAttempt(
            email = "ishwer1920@gmail.com",
            rawPasscode = "secret_test_pass",
            attemptState = lockedState,
            expectedDigest = strangerDigest,
            nowMs = now
        )
        assertTrue(blockedDuringLock is AdminVerificationOutcome.RateLimited)

        // Allowlisted admin with matching salted SHA-256 digest succeeds with 30-min TTL
        val approved = AdminSecurityEngine.evaluateAttempt(
            email = "ishwer1920@gmail.com",
            rawPasscode = "secret_test_pass",
            attemptState = cleanState,
            expectedDigest = strangerDigest,
            nowMs = now
        )
        assertTrue(approved is AdminVerificationOutcome.Approved)
        val expiresAt = (approved as AdminVerificationOutcome.Approved).sessionExpiresAtEpochMs
        assertEquals(now + AdminSecurityEngine.SESSION_TTL_MS, expiresAt)

        // Session TTL validation
        val activeSession = AdminSession(
            uid = "uid_admin",
            adminEmail = "ishwer1920@gmail.com",
            active = true,
            issuedAtEpochMs = now,
            expiresAtEpochMs = expiresAt
        )
        assertTrue(AdminSecurityEngine.isSessionActive(activeSession, now + 60_000L))
        assertFalse(AdminSecurityEngine.isSessionActive(activeSession, expiresAt + 1L))
    }

    @Test
    fun adminFeatureFlagsRolloutsAndReorderingWorkAccurately() {
        val config = GlobalAdminConfig(
            featureStates = mapOf(
                AppFeatureKey.LIVE_STREAMING.id to FeatureAvailabilityState.UNDER_CONSTRUCTION.id,
                AppFeatureKey.REELS.id to FeatureAvailabilityState.ENABLED.id,
                AppFeatureKey.AI_CHAT.id to FeatureAvailabilityState.MAINTENANCE.id
            ),
            featureMessages = mapOf(
                AppFeatureKey.LIVE_STREAMING.id to "Upgrading live studio servers."
            ),
            featureRollouts = mapOf(
                AppFeatureKey.REELS.id to 0 // 0% rollout blocks access even if ENABLED
            )
        )

        val liveRes = AdminSecurityEngine.resolveFeatureAccess(config, AppFeatureKey.LIVE_STREAMING, "uid_any")
        assertFalse(liveRes.isAllowed)
        assertEquals(FeatureAvailabilityState.UNDER_CONSTRUCTION, liveRes.effectiveState)
        assertEquals("Upgrading live studio servers.", liveRes.bannerMessage)

        val reelsRes = AdminSecurityEngine.resolveFeatureAccess(config, AppFeatureKey.REELS, "uid_any")
        assertFalse(reelsRes.isAllowed)

        val reordered = AdminSecurityEngine.reorderList(listOf("a", "b", "c", "d"), 0, 2)
        assertEquals(listOf("b", "c", "a", "d"), reordered)
    }

    // --- PHASE 5: MULTI-PROFILE TIER LIMITS & DOWNGRADE PRESERVATION ---

    @Test
    fun multiProfileLimitsMatchPlanTiersAndPreserveProfilesOnDowngrade() {
        assertEquals(1, QuotaAndLoyaltyEngine.maxProfilesForTier(SubscriptionTier.FREE))
        assertEquals(2, QuotaAndLoyaltyEngine.maxProfilesForTier(SubscriptionTier.BASIC))
        assertEquals(3, QuotaAndLoyaltyEngine.maxProfilesForTier(SubscriptionTier.PRO))
        assertEquals(6, QuotaAndLoyaltyEngine.maxProfilesForTier(SubscriptionTier.MAX))

        val now = 1_800_000_000_000L
        val maxActive = PlayerProfile(
            isPremium = true,
            subscriptionTier = "MAX",
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = now + 10_000_000L
        )
        val maxTier = QuotaAndLoyaltyEngine.resolveActiveTier(maxActive, now)
        assertTrue(QuotaAndLoyaltyEngine.canCreateAdditionalProfile(existingProfileCount = 5, tier = maxTier))
        assertFalse(QuotaAndLoyaltyEngine.canCreateAdditionalProfile(existingProfileCount = 6, tier = maxTier))

        // Downgraded to FREE while holding 4 existing profiles: locks NEW creation, never forces deletion
        val downgradedFree = PlayerProfile(
            isPremium = false,
            subscriptionTier = "FREE",
            premiumSubscriptionStatus = "EXPIRED"
        )
        val downgradedTier = QuotaAndLoyaltyEngine.resolveActiveTier(downgradedFree, now)
        assertEquals(1, QuotaAndLoyaltyEngine.maxProfilesForProfile(downgradedFree, now))
        assertFalse(QuotaAndLoyaltyEngine.canCreateAdditionalProfile(existingProfileCount = 4, tier = downgradedTier))
    }

    // --- PHASES 6 & 7: REALISTIC LIVE AUDIENCE SIMULATION ENGINE ---

    @Test
    fun liveStreamStartsStrictlyAtZeroAndScalesRealisticallyForOneBillionFollowers() {
        val config = LiveGrowthConfig(
            followerCount = 1_000_000_000L,
            reputation = 95L,
            category = "Music",
            subscriptionTier = SubscriptionTier.FREE,
            configuredGlobalCap = 100_000_000L,
            seed = 20261129L
        )

        var state = LiveAudienceSimulationEngine.createInitialState(config)
        // Strict requirement: ALWAYS starts at 0 concurrent viewers at 0s
        assertEquals(0L, state.currentSimulatedViewers)
        assertEquals(0L, state.elapsedSeconds)
        assertEquals(LiveGrowthPhase.STARTING, state.phase)

        val snapshots = mutableMapOf<Long, Long>()
        for (sec in 1L..600L) {
            state = LiveAudienceSimulationEngine.advanceOneSecond(state, config)
            assertTrue("Viewer count must never be negative", state.currentSimulatedViewers >= 0L)
            assertTrue("Viewer count must never exceed cap", state.currentSimulatedViewers <= config.configuredGlobalCap)
            if (sec in setOf(30L, 60L, 120L, 180L, 300L, 600L)) {
                snapshots[sec] = state.currentSimulatedViewers
            }
        }

        // Verify organic progression at illustrative checkpoints (never instant spike to millions at 30s)
        val at30s = snapshots[30L]!!
        val at1m = snapshots[60L]!!
        val at2m = snapshots[120L]!!
        val at5m = snapshots[300L]!!
        val at10m = snapshots[600L]!!

        assertTrue("30s viewers ($at30s) should be gradual organic entry (< 3,000)", at30s in 150L..3_000L)
        assertTrue("1m viewers ($at1m) should grow above 30s ($at30s)", at1m > at30s)
        assertTrue("2m viewers ($at2m) should grow above 1m ($at1m)", at2m > at1m)
        assertTrue("5m viewers ($at5m) should grow above 2m ($at2m)", at5m > at2m)
        assertTrue("10m viewers ($at10m) should grow substantially above 5m ($at5m)", at10m > at5m)
    }

    @Test
    fun liveAudienceScalesWithFollowerPopularityAndPremiumDiscoveryBoostWithoutFixedBursts() {
        val smallCfg = LiveGrowthConfig(
            followerCount = 1_000L,
            reputation = 20L,
            category = "Lifestyle",
            subscriptionTier = SubscriptionTier.FREE,
            seed = 777L
        )
        val mediumCfg = LiveGrowthConfig(
            followerCount = 1_000_000L,
            reputation = 65L,
            category = "Lifestyle",
            subscriptionTier = SubscriptionTier.FREE,
            seed = 777L
        )
        val maxBoostCfg = LiveGrowthConfig(
            followerCount = 1_000_000L,
            reputation = 65L,
            category = "Lifestyle",
            subscriptionTier = SubscriptionTier.MAX,
            seed = 777L
        )

        var smallState = LiveAudienceSimulationEngine.createInitialState(smallCfg)
        var medState = LiveAudienceSimulationEngine.createInitialState(mediumCfg)
        var maxState = LiveAudienceSimulationEngine.createInitialState(maxBoostCfg)

        // All tiers start strictly at 0 (no instant fixed viewer injection!)
        assertEquals(0L, smallState.currentSimulatedViewers)
        assertEquals(0L, medState.currentSimulatedViewers)
        assertEquals(0L, maxState.currentSimulatedViewers)
        assertEquals(1.0, smallState.discoveryBoosterMultiplier, 0.001)
        assertEquals(1.65, maxState.discoveryBoosterMultiplier, 0.001)

        repeat(300) {
            smallState = LiveAudienceSimulationEngine.advanceOneSecond(smallState, smallCfg)
            medState = LiveAudienceSimulationEngine.advanceOneSecond(medState, mediumCfg)
            maxState = LiveAudienceSimulationEngine.advanceOneSecond(maxState, maxBoostCfg)
        }

        assertTrue("1M creator (${medState.currentSimulatedViewers}) should outgrow 1K creator (${smallState.currentSimulatedViewers})",
            medState.currentSimulatedViewers > smallState.currentSimulatedViewers * 4L)
        assertTrue("MAX discovery boost (${maxState.currentSimulatedViewers}) should meaningfully improve discovery over FREE (${medState.currentSimulatedViewers})",
            maxState.currentSimulatedViewers > medState.currentSimulatedViewers)
    }

    @Test
    fun liveAudienceExhibitsNonLinearVariabilityAcrossDifferentSeedsAndRespectsHardCap() {
        val cap = 5_000L
        val cfgA = LiveGrowthConfig(
            followerCount = 50_000_000L,
            reputation = 80L,
            category = "Gaming",
            configuredGlobalCap = cap,
            seed = 1001L
        )
        val cfgB = LiveGrowthConfig(
            followerCount = 50_000_000L,
            reputation = 80L,
            category = "Gaming",
            configuredGlobalCap = cap,
            seed = 2002L
        )

        var stateA = LiveAudienceSimulationEngine.createInitialState(cfgA)
        var stateB = LiveAudienceSimulationEngine.createInitialState(cfgB)

        val deltas = mutableListOf<Long>()
        repeat(180) {
            val prev = stateA.currentSimulatedViewers
            stateA = LiveAudienceSimulationEngine.advanceOneSecond(stateA, cfgA)
            stateB = LiveAudienceSimulationEngine.advanceOneSecond(stateB, cfgB)
            assertTrue(stateA.currentSimulatedViewers <= cap)
            assertTrue(stateB.currentSimulatedViewers <= cap)
            deltas.add(stateA.currentSimulatedViewers - prev)
        }

        // Different seeds produce genuinely different non-identical curves
        assertNotEquals(stateA.currentSimulatedViewers, stateB.currentSimulatedViewers)
        // Deltas are NOT constant linear increments
        assertTrue("Growth deltas should vary organically over time", deltas.distinct().size > 10)
    }
}
