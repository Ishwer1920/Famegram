package com.example

import com.example.engine.ProfileIsolationEngine
import com.example.engine.SubscriptionTier
import com.example.model.PlayerProfile
import com.example.ui.frames.ProfileFrameEntitlementManager
import com.example.ui.frames.ProfileFrameRegistry
import com.example.ui.frames.ProfileFrameTier
import com.example.ui.motion.ActivityCapsuleCategory
import com.example.ui.motion.ActivityCapsuleEvent
import com.example.ui.motion.GraphicsQualityMode
import com.example.ui.motion.MotionEventDispatcher
import com.example.ui.motion.MotionSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for FameGram 4.0:
 * - Animated Profile Frame Catalog & Strict Free/Basic/Pro/Max Entitlements
 * - Downgrade safety & preferredProfileFrameId preservation
 * - Multi-profile snapshot isolation for profile frames
 * - Graphics quality presets (Battery Saver / Balanced / Ultra Experience)
 * - MotionEventDispatcher batching & priority rules
 */
class CinematicMotion40Test {

    @Test
    fun profileFrameRegistry_hasExactProAndMaxDistribution() {
        assertEquals(3, ProfileFrameRegistry.proFrames.size)
        assertEquals(9, ProfileFrameRegistry.maxExclusiveFrames.size)
        assertEquals(12, ProfileFrameRegistry.allFrames.size)

        val uniqueIds = ProfileFrameRegistry.allFrames.map { it.id }.toSet()
        assertEquals(12, uniqueIds.size)

        assertEquals(
            setOf("aurora_flow", "solar_pulse", "ocean_flow"),
            ProfileFrameRegistry.proFrames.map { it.id }.toSet()
        )
        assertTrue(ProfileFrameRegistry.proFrames.all { it.requiredTier == ProfileFrameTier.PRO })
        assertTrue(ProfileFrameRegistry.maxExclusiveFrames.all { it.requiredTier == ProfileFrameTier.MAX })
    }

    @Test
    fun freeAndBasicPlans_cannotEquipAnyAnimatedFrame_andCannotCustomize() {
        val freeProfile = PlayerProfile(
            subscriptionTier = "FREE",
            isPremium = false,
            equippedProfileFrameId = "aurora_flow"
        )
        val basicProfile = PlayerProfile(
            subscriptionTier = "BASIC",
            isPremium = true,
            premiumSubscriptionStatus = "ACTIVE",
            equippedProfileFrameId = "solar_pulse"
        )

        ProfileFrameRegistry.allFrames.forEach { spec ->
            assertFalse("Free must not equip ${spec.id}", ProfileFrameEntitlementManager.canEquipFrame(freeProfile, spec.id))
            assertFalse("Basic must not equip ${spec.id}", ProfileFrameEntitlementManager.canEquipFrame(basicProfile, spec.id))
        }
        assertFalse(ProfileFrameEntitlementManager.canUseMaxCustomizations(freeProfile))
        assertFalse(ProfileFrameEntitlementManager.canUseMaxCustomizations(basicProfile))
        assertNull(ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(freeProfile))
        assertNull(ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(basicProfile))
        assertTrue(ProfileFrameEntitlementManager.unlockedFramesForTier(SubscriptionTier.FREE).isEmpty())
        assertTrue(ProfileFrameEntitlementManager.unlockedFramesForTier(SubscriptionTier.BASIC).isEmpty())
    }

    @Test
    fun proPlan_unlocksExactlyThreeFrames_andDeniesMaxFramesAndCustomization() {
        val proProfile = PlayerProfile(
            subscriptionTier = "PRO",
            isPremium = true,
            premiumSubscriptionStatus = "ACTIVE",
            equippedProfileFrameId = "ocean_flow"
        )

        assertEquals(3, ProfileFrameEntitlementManager.unlockedFramesForTier(SubscriptionTier.PRO).size)
        ProfileFrameRegistry.proFrames.forEach { spec ->
            assertTrue("Pro must equip ${spec.id}", ProfileFrameEntitlementManager.canEquipFrame(proProfile, spec.id))
        }
        ProfileFrameRegistry.maxExclusiveFrames.forEach { spec ->
            assertFalse("Pro must not equip Max frame ${spec.id}", ProfileFrameEntitlementManager.canEquipFrame(proProfile, spec.id))
        }
        assertFalse(ProfileFrameEntitlementManager.canUseMaxCustomizations(proProfile))
        assertEquals("ocean_flow", ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(proProfile))
    }

    @Test
    fun maxPlan_unlocksAllTwelveFrames_andCustomControls() {
        val maxProfile = PlayerProfile(
            subscriptionTier = "MAX",
            isPremium = true,
            premiumSubscriptionStatus = "ACTIVE",
            equippedProfileFrameId = "infinity_crown",
            preferredProfileFrameId = "infinity_crown"
        )

        assertEquals(12, ProfileFrameEntitlementManager.unlockedFramesForTier(SubscriptionTier.MAX).size)
        ProfileFrameRegistry.allFrames.forEach { spec ->
            assertTrue("Max must equip ${spec.id}", ProfileFrameEntitlementManager.canEquipFrame(maxProfile, spec.id))
        }
        assertTrue(ProfileFrameEntitlementManager.canUseMaxCustomizations(maxProfile))
        assertEquals("infinity_crown", ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(maxProfile))
    }

    @Test
    fun subscriptionDowngrade_safelyDisablesLockedFrame_whilePreservingPreference() {
        val downgradedToPro = PlayerProfile(
            subscriptionTier = "PRO",
            isPremium = true,
            premiumSubscriptionStatus = "ACTIVE",
            equippedProfileFrameId = "royal_gold",
            preferredProfileFrameId = "royal_gold"
        )
        assertNull(ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(downgradedToPro))
        assertEquals("royal_gold", downgradedToPro.preferredProfileFrameId)

        val restoredToMax = downgradedToPro.copy(subscriptionTier = "MAX")
        assertTrue(ProfileFrameEntitlementManager.canEquipFrame(restoredToMax, restoredToMax.preferredProfileFrameId))
        assertEquals("royal_gold", ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(restoredToMax))
    }

    @Test
    fun profileIsolationSnapshot_preservesProfileFrameFields() {
        val profile = PlayerProfile(
            username = "cinematic_creator",
            displayName = "Cinematic Creator",
            equippedProfileFrameId = "celestial",
            preferredProfileFrameId = "celestial",
            profileFrameColor = "#F5D08A",
            profileFrameAnimationSpeed = 1.2f,
            profileFrameAnimationIntensity = 1.1f,
            profileFrameUpdatedAt = 1700000000000L
        )
        val slot = ProfileIsolationEngine.snapshotToSlot(profile, "uid_1", "primary", true)
        assertEquals("celestial", slot.equippedProfileFrameId)
        assertEquals("celestial", slot.preferredProfileFrameId)
        assertEquals("#F5D08A", slot.profileFrameColor)
        assertEquals(1.2f, slot.profileFrameAnimationSpeed, 0.001f)
        assertEquals(1.1f, slot.profileFrameAnimationIntensity, 0.001f)
        assertEquals(1700000000000L, slot.profileFrameUpdatedAt)
    }

    @Test
    fun motionSettingsPresets_configureBatteryBalancedAndUltraCleanly() {
        val battery = MotionSettings.forPreset(GraphicsQualityMode.BATTERY_SAVER)
        assertFalse(battery.glassBlurEnabled)
        assertFalse(battery.animatedProfileFramesEnabled)
        assertFalse(battery.celebrationParticlesEnabled)
        assertEquals(0.75f, battery.animationIntensity, 0.01f)

        val balanced = MotionSettings.forPreset(GraphicsQualityMode.BALANCED)
        assertTrue(balanced.glassBlurEnabled)
        assertTrue(balanced.animatedProfileFramesEnabled)
        assertTrue(balanced.celebrationParticlesEnabled)
        assertEquals(1.0f, balanced.animationIntensity, 0.01f)

        val ultra = MotionSettings.forPreset(GraphicsQualityMode.ULTRA_EXPERIENCE)
        assertTrue(ultra.glassBlurEnabled)
        assertTrue(ultra.animatedProfileFramesEnabled)
        assertTrue(ultra.celebrationParticlesEnabled)
        assertEquals(1.25f, ultra.animationIntensity, 0.01f)
    }

    @Test
    fun motionEventDispatcher_batchesRapidSameCategoryEvents_andRespectsPriority() {
        val dispatcher = MotionEventDispatcher()
        dispatcher.emitCapsule(
            ActivityCapsuleEvent(
                id = "ev_1",
                category = ActivityCapsuleCategory.FOLLOWERS,
                title = "New followers",
                deltaValue = 10L,
                timestampMs = 1_000L
            )
        )
        assertNotNull(dispatcher.activeCapsule.value)
        assertEquals(10L, dispatcher.activeCapsule.value?.deltaValue)

        // Rapid event of same category within 4.5s window batches deltas cleanly instead of stacking
        dispatcher.emitCapsule(
            ActivityCapsuleEvent(
                id = "ev_2",
                category = ActivityCapsuleCategory.FOLLOWERS,
                title = "New followers",
                deltaValue = 25L,
                timestampMs = 2_000L
            )
        )
        assertEquals(35L, dispatcher.activeCapsule.value?.deltaValue)

        // Higher-priority ACHIEVEMENT replaces lower-priority FOLLOWERS capsule
        dispatcher.emitCapsule(
            ActivityCapsuleEvent(
                id = "ev_3",
                category = ActivityCapsuleCategory.ACHIEVEMENT,
                title = "10K Milestone Reached",
                detail = "+500 Creator Coins",
                timestampMs = 2_500L
            )
        )
        assertEquals(ActivityCapsuleCategory.ACHIEVEMENT, dispatcher.activeCapsule.value?.category)

        // Lower-priority event does not interrupt higher-priority active capsule
        dispatcher.emitCapsule(
            ActivityCapsuleEvent(
                id = "ev_4",
                category = ActivityCapsuleCategory.FOLLOWERS,
                title = "+5 followers",
                deltaValue = 5L,
                timestampMs = 3_000L
            )
        )
        assertEquals(ActivityCapsuleCategory.ACHIEVEMENT, dispatcher.activeCapsule.value?.category)

        dispatcher.dismissCapsule()
        assertNull(dispatcher.activeCapsule.value)
    }
}
