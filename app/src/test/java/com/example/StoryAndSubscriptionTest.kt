package com.example

import com.example.engine.CelebrityCatalog
import com.example.engine.PremiumAccessCodeResult
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.QuotaConfig
import com.example.engine.StoryDeckNavigator
import com.example.engine.StoryDeckPosition
import com.example.engine.StoryViewerEntry
import com.example.model.ContactRole
import com.example.model.PlayerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryAndSubscriptionTest {

    @Test
    fun centralizedQuotaConfigMatchesRequirements() {
        assertEquals(20, QuotaConfig.DM_LIMIT_PER_24H)
        assertEquals(3, QuotaConfig.POST_LIMIT_PER_24H)
        assertEquals(5, QuotaConfig.STORY_LIMIT_PER_24H)
        assertEquals(100, QuotaConfig.LIKE_LIMIT_PER_24H)
        assertEquals(30, QuotaConfig.COMMENT_LIMIT_PER_24H)
        assertEquals(24L * 60L * 60L * 1000L, QuotaConfig.ROLLING_WINDOW_MS)
    }

    @Test
    fun accessCodeValidatesFormatAndRequiresBackendValidation() {
        assertEquals(
            PremiumAccessCodeResult.RequiresBackendValidation,
            QuotaAndLoyaltyEngine.validatePremiumAccessCode("1234", isDebugBuild = true)
        )
        assertEquals(
            PremiumAccessCodeResult.RequiresBackendValidation,
            QuotaAndLoyaltyEngine.validatePremiumAccessCode("  dev_pro  ", isDebugBuild = true)
        )
        assertTrue(
            QuotaAndLoyaltyEngine.validatePremiumAccessCode("ab", isDebugBuild = true)
                is PremiumAccessCodeResult.Invalid
        )
        assertTrue(
            QuotaAndLoyaltyEngine.validatePremiumAccessCode("", isDebugBuild = true)
                is PremiumAccessCodeResult.Invalid
        )
        assertEquals(
            PremiumAccessCodeResult.RequiresBackendValidation,
            QuotaAndLoyaltyEngine.validatePremiumAccessCode("1234", isDebugBuild = false)
        )
    }

    @Test
    fun monthlyPremiumEntitlementRespectsStatusAndExpiration() {
        val now = 1_800_000_000_000L
        val activeProfile = PlayerProfile(
            isPremium = true,
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = now + 10_000_000L
        )
        assertTrue(QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(activeProfile, now))

        val expiredProfile = PlayerProfile(
            isPremium = true,
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = now - 1_000L
        )
        assertFalse(QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(expiredProfile, now))

        val cancelledButNotExpired = PlayerProfile(
            isPremium = true,
            premiumSubscriptionStatus = "CANCELLED",
            premiumExpiresAtEpochMs = now + 86_400_000L
        )
        assertTrue(QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(cancelledButNotExpired, now))

        val freeProfile = PlayerProfile(
            isPremium = false,
            premiumSubscriptionStatus = "NONE",
            premiumExpiresAtEpochMs = 0L
        )
        assertFalse(QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(freeProfile, now))
    }

    @Test
    fun allElevenAiPersonalityRolesAreRepresentedInDirectory() {
        assertEquals(11, ContactRole.entries.size)
        val populatedRoles = CelebrityCatalog.DIRECTORY.map { it.role }.toSet()
        ContactRole.entries.forEach { role ->
            assertTrue(
                "CelebrityCatalog.DIRECTORY must include at least one persona with role $role",
                role in populatedRoles
            )
        }
        CelebrityCatalog.DIRECTORY.forEach { persona ->
            assertTrue("Persona ${persona.id} should have interests", persona.interests.isNotEmpty())
            assertTrue("Persona ${persona.id} should have communicationStyle", persona.communicationStyle.isNotBlank())
        }
    }

    @Test
    fun storyViewerEntryCodecHandlesStructuredAndLegacyStrings() {
        val original = StoryViewerEntry(
            handle = "maya.vibes",
            displayName = "Maya Kapoor",
            reactionEmoji = "😍",
            liked = true,
            viewedAtEpochMs = 1_750_000_123_000L,
            avatarColorHex = "#FB7185",
            isOnline = true
        )
        val encoded = QuotaAndLoyaltyEngine.encodeStoryViewer(original)
        val decoded = QuotaAndLoyaltyEngine.parseStoryViewer(encoded)
        assertEquals(original, decoded)

        val legacy = QuotaAndLoyaltyEngine.parseStoryViewer("rohan.vlogs")
        assertEquals("rohan.vlogs", legacy.handle)
        assertFalse(legacy.liked)
        assertEquals("", legacy.reactionEmoji)
    }

    @Test
    fun storyDeckNavigatorHandlesSegmentAndAccountTransitions() {
        val counts = listOf(2, 1, 3)

        // Advance within account 0
        val step1 = StoryDeckNavigator.nextSegmentOrAccount(counts, 0, 0)
        assertEquals(StoryDeckPosition(0, 1, shouldClose = false), step1)

        // Advance from last segment of account 0 to account 1
        val step2 = StoryDeckNavigator.nextSegmentOrAccount(counts, 0, 1)
        assertEquals(StoryDeckPosition(1, 0, shouldClose = false), step2)

        // Rewind from account 1 segment 0 back to account 0 last segment
        val prev = StoryDeckNavigator.previousSegmentOrAccount(counts, 1, 0)
        assertEquals(StoryDeckPosition(0, 1, shouldClose = false), prev)

        // Rewind from very beginning stays at (0, 0)
        val start = StoryDeckNavigator.previousSegmentOrAccount(counts, 0, 0)
        assertEquals(StoryDeckPosition(0, 0, shouldClose = false), start)

        // Swipe left/right between accounts
        assertEquals(StoryDeckPosition(2, 0, shouldClose = false), StoryDeckNavigator.nextAccount(counts.size, 1))
        assertEquals(StoryDeckPosition(0, 0, shouldClose = false), StoryDeckNavigator.previousAccount(counts.size, 1))
        assertEquals(StoryDeckPosition(0, 0, shouldClose = false), StoryDeckNavigator.previousAccount(counts.size, 0))

        // Advancing past the very last segment signals viewer close
        assertTrue(StoryDeckNavigator.nextSegmentOrAccount(counts, 2, 2).shouldClose)
        assertTrue(StoryDeckNavigator.nextAccount(counts.size, 2).shouldClose)
    }
}
