package com.example

import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.SubscriptionTier
import com.example.engine.WorldClockEngine
import com.example.model.NotificationPreferences
import com.example.model.PlayerProfile
import com.example.notifications.FcmTokenManager
import com.example.notifications.NotificationChannels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM verification tests for the FameGram v5.1.0 Master Audit & Stability Repair.
 */
class MasterAuditRepairTest {

    @Test
    fun fcmTokenDocId_handlesIntMinValueSafelyWithoutNegativeSign() {
        // In Java/Kotlin, "polygenelubricants".hashCode() == Int.MIN_VALUE (-2147483648),
        // where kotlin.math.abs(Int.MIN_VALUE) overflows and stays negative.
        assertEquals(Int.MIN_VALUE, "polygenelubricants".hashCode())

        val docId = FcmTokenManager.tokenDocIdFor("polygenelubricants")
        assertTrue("Expected tok_ prefix, got $docId", docId.startsWith("tok_"))
        assertFalse("Doc ID must never contain a minus sign", docId.contains("-"))
        assertTrue(
            "Doc ID must match Firestore isValidId regex",
            Regex("^[a-zA-Z0-9_\\-]+$").matches(docId)
        )
        assertEquals("tok_80000000", docId)
    }

    @Test
    fun notificationDeduplicationCache_preventsDuplicatesWithinTtlAndAllowsAfterExpiry() {
        NotificationChannels.clearDeduplicationCacheForTest()
        val t0 = 1_700_000_000_000L

        assertFalse(NotificationChannels.checkAndRecordDuplicate("bg_1001", nowMs = t0))
        assertTrue(NotificationChannels.checkAndRecordDuplicate("bg_1001", nowMs = t0 + 60_000L))
        assertFalse(NotificationChannels.checkAndRecordDuplicate("bg_1002", nowMs = t0 + 60_000L))
        // After 5-minute TTL expires, event key may be accepted again
        assertFalse(NotificationChannels.checkAndRecordDuplicate("bg_1001", nowMs = t0 + 6 * 60_000L))
    }

    @Test
    fun notificationChannelMapping_coversAllEightChannelsAndCriticalPriority() {
        assertEquals(NotificationChannels.CHANNEL_MESSAGES, NotificationChannels.channelForType("DM"))
        assertEquals(NotificationChannels.CHANNEL_MESSAGES, NotificationChannels.channelForType("GROUP_DM"))
        assertEquals(NotificationChannels.CHANNEL_CALLS, NotificationChannels.channelForType("CALL"))
        assertEquals(NotificationChannels.CHANNEL_CALLS, NotificationChannels.channelForType("MISSED_CALL"))
        assertEquals(NotificationChannels.CHANNEL_SOCIAL_ACTIVITY, NotificationChannels.channelForType("MENTION"))
        assertEquals(NotificationChannels.CHANNEL_REELS_STORIES, NotificationChannels.channelForType("REEL"))
        assertEquals(NotificationChannels.CHANNEL_CREATOR_OPPORTUNITIES, NotificationChannels.channelForType("BRAND"))
        assertEquals(NotificationChannels.CHANNEL_LIVE_ACTIVITY, NotificationChannels.channelForType("LIVE_INVITE"))
        assertEquals(NotificationChannels.CHANNEL_ADMIN_ANNOUNCEMENTS, NotificationChannels.channelForType("ANNOUNCEMENT"))
        assertEquals(NotificationChannels.CHANNEL_IMPORTANT_UPDATES, NotificationChannels.channelForType("SECURITY"))
        assertEquals(NotificationChannels.CHANNEL_IMPORTANT_UPDATES, NotificationChannels.channelForType("SUBSCRIPTION"))
        assertEquals(NotificationChannels.CHANNEL_IMPORTANT_UPDATES, NotificationChannels.channelForType("LIKE", "CRITICAL"))
    }

    @Test
    fun worldClockNotificationTypesAndTimezoneQuietHours_matchAcrossTimezones() {
        val prefs = NotificationPreferences(
            quietHoursEnabled = true,
            quietHoursStartHour = 23,
            quietHoursEndHour = 7,
            timezoneId = "Asia/Kolkata",
            adminAnnouncements = false,
            importantAccountUpdates = false
        )
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(prefs, "ANNOUNCEMENT"))
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(prefs, "ADMIN"))
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(prefs, "SUBSCRIPTION"))
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(prefs, "ACCOUNT_STATUS"))

        // 18:00 UTC == 23:30 Asia/Kolkata (inside 23:00-07:00 IST quiet window, outside UTC quiet window)
        val utc1800EpochMs = 1_700_071_200_000L // 2023-11-15T18:00:00Z
        assertTrue(WorldClockEngine.isInQuietHoursForTimezone(prefs, utc1800EpochMs))
        val utcPrefs = prefs.copy(timezoneId = "UTC")
        assertFalse(WorldClockEngine.isInQuietHoursForTimezone(utcPrefs, utc1800EpochMs))
    }

    @Test
    fun subscriptions_enforceExpiryAndStrictSandboxSeparation() {
        val now = 1_800_000_000_000L
        val activeMax = PlayerProfile(
            isPremium = true,
            subscriptionTier = "MAX",
            premiumExpiresAtEpochMs = now + 86_400_000L,
            sandboxUnlimited = false
        )
        assertTrue(QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(activeMax, now))
        assertEquals(SubscriptionTier.MAX, QuotaAndLoyaltyEngine.resolveActiveTier(activeMax, now))
        assertFalse("Premium must never grant Sandbox", QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(activeMax, now))

        val expiredPro = activeMax.copy(
            subscriptionTier = "PRO",
            premiumExpiresAtEpochMs = now - 1_000L
        )
        assertFalse("Expired Premium must not be active", QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(expiredPro, now))
        assertEquals(SubscriptionTier.FREE, QuotaAndLoyaltyEngine.resolveActiveTier(expiredPro, now))

        val activeSandboxOnly = PlayerProfile(
            isPremium = false,
            subscriptionTier = "FREE",
            sandboxUnlimited = true,
            sandboxExpiresAtEpochMs = now + 86_400_000L
        )
        assertTrue(QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(activeSandboxOnly, now))
        assertFalse("Sandbox must never grant Premium", QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(activeSandboxOnly, now))
    }
}
