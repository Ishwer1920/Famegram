package com.example

import com.example.engine.LivingCommunityEngine
import com.example.engine.SandboxQuotaEngine
import com.example.engine.VerificationEngine
import com.example.engine.VerificationEngine.VerificationLifecycleState
import com.example.model.Community
import com.example.model.PlayerProfile
import com.example.model.VerificationApplication
import com.example.ui.frames.ProfileFrameEntitlementManager
import com.example.ui.frames.ProfileFrameRegistry
import com.example.ui.motion.GraphicsQualityMode
import com.example.ui.motion.MotionRuntimeState
import com.example.ui.motion.MotionSettings
import com.example.ui.screens.resolveDistinctCommunityCoverKey
import com.example.ui.theme.GlassRenderTier
import com.example.ui.theme.LiquidGlassTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * FameGram 5.5 — Unit test suite verifying:
 * 1. 12 Animated Profile Frames 2.0 catalog & Pro/Max entitlements.
 * 2. Sandbox Complete Rework (unlimited simulated coins flag, zero auto-followers,
 *    Basic/Pro/Max tier quotas, midnight reset, plan-switch persistence, strict input parsing).
 * 3. Application-only Blue Tick Verification (7 lifecycle states & duplicate-pending prevention).
 * 4. Adaptive Liquid Glass render tier resolution across Graphics & Motion presets.
 * 5. Natural non-repetitive LivingCommunityEngine chat & varied community cover resolution.
 */
class FameGram55UpgradeTest {

    // ─── 1. Profile Frames 2.0 ──────────────────────────────────────────────

    @Test
    fun profileFramesCatalog_hasExactly12FramesAndPreservesLegacyIds() {
        assertEquals(12, ProfileFrameRegistry.allFrames.size)
        assertEquals(3, ProfileFrameRegistry.proFrames.size)
        assertEquals(9, ProfileFrameRegistry.maxExclusiveFrames.size)

        val expectedIds = setOf(
            ProfileFrameRegistry.FRAME_AURORA_FLOW,
            ProfileFrameRegistry.FRAME_SOLAR_PULSE,
            ProfileFrameRegistry.FRAME_OCEAN_FLOW,
            ProfileFrameRegistry.FRAME_ROYAL_GOLD,
            ProfileFrameRegistry.FRAME_GALAXY_ORBIT,
            ProfileFrameRegistry.FRAME_DIAMOND_FROST,
            ProfileFrameRegistry.FRAME_CRIMSON_FLAME,
            ProfileFrameRegistry.FRAME_CYBER_CIRCUIT,
            ProfileFrameRegistry.FRAME_ECLIPSE,
            ProfileFrameRegistry.FRAME_PRISM,
            ProfileFrameRegistry.FRAME_CELESTIAL,
            ProfileFrameRegistry.FRAME_INFINITY_CROWN
        )
        assertEquals(expectedIds, ProfileFrameRegistry.allFrames.map { it.id }.toSet())
        assertTrue(ProfileFrameRegistry.allFrames.all { it.name.isNotBlank() })
    }

    @Test
    fun profileFrameEntitlements_enforceProVsMaxAndFallbackOnDowngrade() {
        val now = System.currentTimeMillis()
        val future = now + 86_400_000L * 30L

        val freeProfile = PlayerProfile(subscriptionTier = "FREE", equippedProfileFrameId = ProfileFrameRegistry.FRAME_AURORA_FLOW)
        val proProfile = PlayerProfile(
            subscriptionTier = "PRO",
            isPremium = true,
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = future,
            equippedProfileFrameId = ProfileFrameRegistry.FRAME_AURORA_FLOW
        )
        val proTryingMax = proProfile.copy(equippedProfileFrameId = ProfileFrameRegistry.FRAME_ROYAL_GOLD)
        val maxProfile = proProfile.copy(
            subscriptionTier = "MAX",
            equippedProfileFrameId = ProfileFrameRegistry.FRAME_ROYAL_GOLD
        )

        assertFalse(ProfileFrameEntitlementManager.canEquipFrame(freeProfile, ProfileFrameRegistry.FRAME_AURORA_FLOW))
        assertNull(ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(freeProfile))

        assertTrue(ProfileFrameEntitlementManager.canEquipFrame(proProfile, ProfileFrameRegistry.FRAME_AURORA_FLOW))
        assertFalse(ProfileFrameEntitlementManager.canEquipFrame(proProfile, ProfileFrameRegistry.FRAME_ROYAL_GOLD))
        assertEquals(ProfileFrameRegistry.FRAME_AURORA_FLOW, ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(proProfile))
        assertNull(ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(proTryingMax))

        assertTrue(ProfileFrameEntitlementManager.canEquipFrame(maxProfile, ProfileFrameRegistry.FRAME_ROYAL_GOLD))
        assertEquals(ProfileFrameRegistry.FRAME_ROYAL_GOLD, ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(maxProfile))
    }

    // ─── 2. Sandbox Complete Rework ─────────────────────────────────────────

    @Test
    fun sandboxActive_grantsUnlimitedSimulatedCoinsWithoutMutatingNormalWallet() {
        val now = System.currentTimeMillis()
        val future = now + 86_400_000L * 30L
        val inactiveProfile = PlayerProfile(coins = 1_250L, sandboxUnlimited = false)
        val activeProfile = PlayerProfile(
            coins = 1_250L,
            sandboxUnlimited = true,
            sandboxExpiresAtEpochMs = future
        )

        assertFalse(SandboxQuotaEngine.hasUnlimitedSimulatedCoins(inactiveProfile, now))
        assertTrue(SandboxQuotaEngine.hasUnlimitedSimulatedCoins(activeProfile, now))
        assertEquals(1_250L, activeProfile.coins)
    }

    @Test
    fun sandboxInactive_blocksFollowerGeneration() {
        val now = System.currentTimeMillis()
        val profile = PlayerProfile(sandboxUnlimited = false, subscriptionTier = "MAX")
        val result = SandboxQuotaEngine.validateGenerationRequest(profile, 1_000L, now)
        assertTrue(result is SandboxQuotaEngine.ValidationResult.Invalid)
    }

    @Test
    fun sandboxQuotas_enforceBasicProAndMaxLimitsStrictly() {
        val now = System.currentTimeMillis()
        val future = now + 86_400_000L * 30L
        val today = SandboxQuotaEngine.dayKeyForEpochMs(now)

        // BASIC: max 20K/use, 5/day, 100K/day
        val basicProfile = PlayerProfile(
            subscriptionTier = "BASIC",
            isPremium = true,
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = future,
            sandboxUnlimited = true,
            sandboxExpiresAtEpochMs = future,
            sandboxQuotaDayKey = today,
            sandboxAttemptsUsedToday = 0,
            sandboxFollowersTodayCount = 0L
        )
        assertTrue(SandboxQuotaEngine.validateGenerationRequest(basicProfile, 20_000L, now) is SandboxQuotaEngine.ValidationResult.Valid)
        assertTrue(SandboxQuotaEngine.validateGenerationRequest(basicProfile, 20_001L, now) is SandboxQuotaEngine.ValidationResult.Invalid)

        val basicExhaustedAttempts = basicProfile.copy(sandboxAttemptsUsedToday = 5)
        assertTrue(SandboxQuotaEngine.validateGenerationRequest(basicExhaustedAttempts, 100L, now) is SandboxQuotaEngine.ValidationResult.Invalid)

        val basicNearDailyCap = basicProfile.copy(sandboxAttemptsUsedToday = 4, sandboxFollowersTodayCount = 95_000L)
        assertTrue(SandboxQuotaEngine.validateGenerationRequest(basicNearDailyCap, 5_000L, now) is SandboxQuotaEngine.ValidationResult.Valid)
        assertTrue(SandboxQuotaEngine.validateGenerationRequest(basicNearDailyCap, 5_001L, now) is SandboxQuotaEngine.ValidationResult.Invalid)

        // PRO: max 60K/use, 10/day, 600K/day
        val proProfile = basicProfile.copy(subscriptionTier = "PRO")
        assertTrue(SandboxQuotaEngine.validateGenerationRequest(proProfile, 60_000L, now) is SandboxQuotaEngine.ValidationResult.Valid)
        assertTrue(SandboxQuotaEngine.validateGenerationRequest(proProfile, 60_001L, now) is SandboxQuotaEngine.ValidationResult.Invalid)
        val proAt10Attempts = proProfile.copy(sandboxAttemptsUsedToday = 10)
        assertTrue(SandboxQuotaEngine.validateGenerationRequest(proAt10Attempts, 100L, now) is SandboxQuotaEngine.ValidationResult.Invalid)

        // MAX: unlimited gameplay attempts & followers, safe technical cap 50M/use
        val maxProfile = basicProfile.copy(
            subscriptionTier = "MAX",
            sandboxAttemptsUsedToday = 42,
            sandboxFollowersTodayCount = 5_000_000L
        )
        val maxValid = SandboxQuotaEngine.validateGenerationRequest(maxProfile, 250_000L, now)
        assertTrue(maxValid is SandboxQuotaEngine.ValidationResult.Valid)
        assertTrue((maxValid as SandboxQuotaEngine.ValidationResult.Valid).requiresConfirmation)
        assertTrue(SandboxQuotaEngine.validateGenerationRequest(maxProfile, 50_000_001L, now) is SandboxQuotaEngine.ValidationResult.Invalid)
    }

    @Test
    fun sandboxQuota_resetsAtMidnightAndPersistsAcrossSameDayPlanSwitch() {
        val day1Cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 6, 23, 55, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val day2Cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 7, 0, 5, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val day1Ms = day1Cal.timeInMillis
        val day2Ms = day2Cal.timeInMillis
        val day1Key = SandboxQuotaEngine.dayKeyForEpochMs(day1Ms)
        val future = day2Ms + 86_400_000L * 30L

        // Same-day switch from Basic (4 attempts used) -> Pro preserves 4 used attempts
        val switchedToProSameDay = PlayerProfile(
            subscriptionTier = "PRO",
            isPremium = true,
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = future,
            sandboxUnlimited = true,
            sandboxExpiresAtEpochMs = future,
            sandboxQuotaDayKey = day1Key,
            sandboxAttemptsUsedToday = 4,
            sandboxFollowersTodayCount = 80_000L
        )
        val sameDaySnap = SandboxQuotaEngine.resolveSnapshot(switchedToProSameDay, day1Ms)
        assertEquals(4, sameDaySnap.attemptsUsedToday)
        assertEquals(6, sameDaySnap.remainingAttemptsToday)
        assertEquals(520_000L, sameDaySnap.remainingFollowersToday)

        // After midnight -> automatic full reset
        val afterMidnightSnap = SandboxQuotaEngine.resolveSnapshot(switchedToProSameDay, day2Ms)
        assertEquals(0, afterMidnightSnap.attemptsUsedToday)
        assertEquals(0L, afterMidnightSnap.followersGeneratedToday)
        assertEquals(10, afterMidnightSnap.remainingAttemptsToday)
        assertEquals(600_000L, afterMidnightSnap.remainingFollowersToday)
    }

    @Test
    fun sandboxInputParser_rejectsInvalidValuesAndAcceptsCleanIntegers() {
        assertNull(SandboxQuotaEngine.parseStrictFollowerInput(""))
        assertNull(SandboxQuotaEngine.parseStrictFollowerInput("   "))
        assertNull(SandboxQuotaEngine.parseStrictFollowerInput("0"))
        assertNull(SandboxQuotaEngine.parseStrictFollowerInput("-500"))
        assertNull(SandboxQuotaEngine.parseStrictFollowerInput("12.5"))
        assertNull(SandboxQuotaEngine.parseStrictFollowerInput("10k"))
        assertNull(SandboxQuotaEngine.parseStrictFollowerInput("abc"))
        assertEquals(15_000L, SandboxQuotaEngine.parseStrictFollowerInput("15,000"))
        assertEquals(20_000L, SandboxQuotaEngine.parseStrictFollowerInput("20000"))
    }

    // ─── 3. Application-Only Verification ───────────────────────────────────

    @Test
    fun verificationEligibility_requiresApplicationAndBlocksDuplicatePending() {
        // Even with 50,000 followers, not verified without APPROVED status
        val eligibleUnapplied = VerificationEngine.evaluateEligibility(
            followerCount = 50_000L,
            verifiedBadge = false,
            displayName = "Aria Creator",
            bio = "Daily fashion reels and studio shoots.",
            publishedPostCount = 3,
            applications = emptyList()
        )
        assertEquals(VerificationLifecycleState.ELIGIBLE, eligibleUnapplied.state)
        assertTrue(eligibleUnapplied.canSubmitApplication)

        // Pending application blocks duplicate submission
        val pendingReport = VerificationEngine.evaluateEligibility(
            followerCount = 50_000L,
            verifiedBadge = false,
            displayName = "Aria Creator",
            bio = "Daily fashion reels and studio shoots.",
            publishedPostCount = 3,
            applications = listOf(VerificationApplication(id = "app_1", status = "PENDING", appliedAtEpochMs = 100L))
        )
        assertEquals(VerificationLifecycleState.PENDING_REVIEW, pendingReport.state)
        assertTrue(pendingReport.hasPendingApplication)
        assertFalse(pendingReport.canSubmitApplication)

        // Revoked state recognized cleanly
        val revokedReport = VerificationEngine.evaluateEligibility(
            followerCount = 50_000L,
            verifiedBadge = false,
            displayName = "Aria Creator",
            bio = "Daily fashion reels and studio shoots.",
            publishedPostCount = 3,
            applications = listOf(VerificationApplication(id = "app_2", status = "REVOKED", appliedAtEpochMs = 200L))
        )
        assertEquals(VerificationLifecycleState.REVOKED, revokedReport.state)

        // Incomplete bio or 0 posts -> NOT_ELIGIBLE
        val missingPostsReport = VerificationEngine.evaluateEligibility(
            followerCount = 5_000L,
            verifiedBadge = false,
            displayName = "Aria",
            bio = "Short",
            publishedPostCount = 0,
            applications = emptyList()
        )
        assertEquals(VerificationLifecycleState.NOT_ELIGIBLE, missingPostsReport.state)
        assertFalse(missingPostsReport.canSubmitApplication)
    }

    // ─── 4. Adaptive Liquid Glass Tiers ─────────────────────────────────────

    @Test
    fun liquidGlassTokens_resolveAdaptiveTierFromMotionRuntime() {
        val ultraRuntime = MotionRuntimeState(settings = MotionSettings.forPreset(GraphicsQualityMode.ULTRA_EXPERIENCE))
        val balancedRuntime = MotionRuntimeState(settings = MotionSettings.forPreset(GraphicsQualityMode.BALANCED))
        val batteryRuntime = MotionRuntimeState(settings = MotionSettings.forPreset(GraphicsQualityMode.BATTERY_SAVER))
        val reducedRuntime = MotionRuntimeState(
            settings = MotionSettings.forPreset(GraphicsQualityMode.ULTRA_EXPERIENCE).copy(reducedMotionEnabled = true)
        )
        val noBlurRuntime = MotionRuntimeState(
            settings = MotionSettings.forPreset(GraphicsQualityMode.ULTRA_EXPERIENCE).copy(glassBlurEnabled = false)
        )

        assertEquals(GlassRenderTier.FULL_LIQUID, LiquidGlassTokens.resolveTier(ultraRuntime))
        assertEquals(GlassRenderTier.ADAPTIVE_FROSTED, LiquidGlassTokens.resolveTier(balancedRuntime))
        assertEquals(GlassRenderTier.SOLID_FALLBACK, LiquidGlassTokens.resolveTier(batteryRuntime))
        assertEquals(GlassRenderTier.SOLID_FALLBACK, LiquidGlassTokens.resolveTier(reducedRuntime))
        assertEquals(GlassRenderTier.SOLID_FALLBACK, LiquidGlassTokens.resolveTier(noBlurRuntime))
    }

    // ─── 5. Community Chat Naturalness & Distinct Covers ────────────────────

    @Test
    fun livingCommunityChat_generatesNaturalVariedMessagesWithoutBoilerplate() {
        val community = Community(
            id = "comm_fashion_01",
            name = "Milan Streetwear Collective",
            category = "Fashion",
            description = "Runway looks and street drops.",
            simulatedMemberCount = 5_000L,
            memberCount = 5_001L
        )
        val health = LivingCommunityEngine.computeCommunityHealth(community, emptyList())
        val messages = LivingCommunityEngine.generateContextualChatBatch(
            community = community,
            channelName = "General",
            recentPosts = emptyList(),
            existingMessages = emptyList(),
            healthReport = health,
            maxMessages = 4,
            seed = 7L
        )
        assertTrue(messages.isNotEmpty())
        assertTrue(messages.all { it.text.isNotBlank() })
        assertTrue(messages.none { it.text.contains("Active energy in", ignoreCase = true) })
        assertEquals(messages.size, messages.map { it.text }.toSet().size)
    }

    @Test
    fun distinctCommunityCoverResolver_variesGenericCoversAcrossCategories() {
        val c1 = Community(id = "c1", name = "Pixel Squad", category = "Gaming", coverMediaKey = "preset_gaming")
        val c2 = Community(id = "c2", name = "Runway Club", category = "Fashion", coverMediaKey = "preset_gaming")
        val c3 = Community(id = "c3", name = "Lens Craft", category = "Photography", coverMediaKey = "")

        val k1 = resolveDistinctCommunityCoverKey(c1)
        val k2 = resolveDistinctCommunityCoverKey(c2)
        val k3 = resolveDistinctCommunityCoverKey(c3)

        assertNotNull(k1)
        assertNotNull(k2)
        assertNotNull(k3)
        assertTrue(k1.isNotBlank() && k2.isNotBlank() && k3.isNotBlank())
        assertNotEquals(k1, k2)
    }
}
