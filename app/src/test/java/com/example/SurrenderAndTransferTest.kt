package com.example

import com.example.data.SubscriptionEntitlementSnapshot
import com.example.data.SubscriptionTransferLogic
import com.example.model.PlayerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for Surrender & Same-Gmail Subscription Transfer logic:
 * - Gmail normalization and invalid email rejection
 * - Active Premium (Basic/Pro/Max) + Sandbox preservation before surrender
 * - Expired subscription exclusion (never transfers stale expired plans)
 * - Exact 15-field entitlement parity map matching firestore.rules
 */
class SurrenderAndTransferTest {

    @Test
    fun normalizeEmailKeyNormalizesCaseAndRejectsInvalidPaths() {
        assertEquals("ishwer1920@gmail.com", SubscriptionTransferLogic.normalizeEmailKey("  Ishwer1920@Gmail.COM "))
        assertNull(SubscriptionTransferLogic.normalizeEmailKey(""))
        assertNull(SubscriptionTransferLogic.normalizeEmailKey("not-an-email"))
        assertNull(SubscriptionTransferLogic.normalizeEmailKey("evil/path@gmail.com"))
    }

    @Test
    fun activeProAndSandboxSubscriptionsAreTransferableAndLabeledClearly() {
        val now = 1_800_000_000_000L
        val profile = PlayerProfile(
            isPremium = true,
            subscriptionTier = "PRO",
            premiumPurchaseState = "VERIFIED",
            premiumSubscriptionStatus = "ACTIVE",
            premiumSource = "PLAY_SUBSCRIPTION",
            premiumExpiresAtEpochMs = now + 20L * 86_400_000L,
            premiumAutoRenewing = true,
            premiumPurchaseToken = "PRO|token_xyz",
            sandboxUnlimited = true,
            sandboxPurchaseState = "VERIFIED",
            sandboxSubscriptionStatus = "ACTIVE",
            sandboxSource = "PLAY_SUBSCRIPTION",
            sandboxExpiresAtEpochMs = now + 20L * 86_400_000L,
            sandboxAutoRenewing = true,
            sandboxPurchaseToken = "sbx_token_123"
        )
        val snapshot = SubscriptionTransferLogic.extractSnapshot(profile)
        assertTrue(SubscriptionTransferLogic.hasTransferableSubscription(snapshot, now))
        assertEquals("Pro Plan + Sandbox Membership", SubscriptionTransferLogic.activeSubscriptionLabel(snapshot, now))

        val fieldMap = SubscriptionTransferLogic.entitlementFieldMap(snapshot)
        assertEquals(15, fieldMap.size)
        assertEquals("PRO", fieldMap["subscriptionTier"])
        assertEquals(true, fieldMap["isPremium"])
        assertEquals(true, fieldMap["sandboxUnlimited"])

        // Round-trip from raw Firestore map preserves every entitlement field identically
        val roundTripped = SubscriptionTransferLogic.extractSnapshotFromMap(fieldMap)
        assertEquals(snapshot, roundTripped)
    }

    @Test
    fun expiredOrFreeSubscriptionsAreNotTransferred() {
        val now = 1_800_000_000_000L
        val freeSnap = SubscriptionEntitlementSnapshot()
        assertFalse(SubscriptionTransferLogic.hasTransferableSubscription(freeSnap, now))
        assertNull(SubscriptionTransferLogic.activeSubscriptionLabel(freeSnap, now))

        val expiredSnap = SubscriptionEntitlementSnapshot(
            isPremium = true,
            subscriptionTier = "MAX",
            premiumPurchaseState = "VERIFIED",
            premiumSubscriptionStatus = "ACTIVE",
            premiumSource = "PLAY_SUBSCRIPTION",
            premiumExpiresAtEpochMs = now - 5_000L,
            sandboxUnlimited = true,
            sandboxPurchaseState = "VERIFIED",
            sandboxSubscriptionStatus = "ACTIVE",
            sandboxSource = "PLAY_SUBSCRIPTION",
            sandboxExpiresAtEpochMs = now - 5_000L
        )
        assertFalse(SubscriptionTransferLogic.hasTransferableSubscription(expiredSnap, now))
        assertNull(SubscriptionTransferLogic.activeSubscriptionLabel(expiredSnap, now))
    }

    @Test
    fun pendingPlayBillingVerificationTokenIsAlsoPreservedAcrossSurrender() {
        val now = 1_800_000_000_000L
        val pendingSnap = SubscriptionEntitlementSnapshot(
            isPremium = false,
            subscriptionTier = "FREE",
            premiumPurchaseState = "PENDING_VERIFICATION",
            premiumSubscriptionStatus = "PENDING_VERIFICATION",
            premiumSource = "PLAY_SUBSCRIPTION",
            premiumPurchaseToken = "BASIC|pending_tok_999"
        )
        assertTrue(SubscriptionTransferLogic.hasTransferableSubscription(pendingSnap, now))
        assertEquals("Premium Subscription", SubscriptionTransferLogic.activeSubscriptionLabel(pendingSnap, now))
    }
}
