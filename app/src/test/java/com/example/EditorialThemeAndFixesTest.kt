package com.example

import com.example.data.PersistentBackupManager
import com.example.engine.PromotionAndWalletEngine
import com.example.engine.SmartAudienceConversionEngine
import com.example.engine.ViralGameplayEngine
import com.example.engine.WorldClockEngine
import com.example.model.Community
import com.example.model.CreatorStory
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EditorialThemeAndFixesTest {

    @Test
    fun fourThemeModes_existWithExpectedDarkFlagsAndFallback() {
        assertEquals(4, ThemeMode.entries.size)
        assertFalse(ThemeMode.EDITORIAL_WHITE.isDark)
        assertTrue(ThemeMode.OBSIDIAN_BLACK.isDark)
        assertTrue(ThemeMode.MIDNIGHT_ROYAL_INDIGO.isDark)
        assertTrue(ThemeMode.EMERALD_CORAL_AURORA.isDark)

        assertEquals(ThemeMode.MIDNIGHT_ROYAL_INDIGO, ThemeMode.fromId("MIDNIGHT_ROYAL_INDIGO"))
        assertEquals(ThemeMode.EMERALD_CORAL_AURORA, ThemeMode.fromId("emerald_coral_aurora"))
        assertEquals(ThemeMode.EDITORIAL_WHITE, ThemeMode.fromId("UNKNOWN_THEME"))
        assertEquals(ThemeMode.EDITORIAL_WHITE, ThemeMode.fromId(null))
    }

    @Test
    fun backupSnapshot_preservesThemeModeAndVerifiesChecksum() {
        val snapshot = PersistentBackupManager.FameGramBackupSnapshot(
            savedAtEpochMs = 1_750_000_000_000L,
            emailHash = PersistentBackupManager.hashEmail("creator@evokin.studio"),
            linkedEmail = "creator@evokin.studio",
            firebaseUid = "uid_test_1",
            activeProfileId = "primary",
            themeMode = ThemeMode.EMERALD_CORAL_AURORA.id,
            primaryProfile = PlayerProfile(
                username = "alex.creates",
                displayName = "Alex Rivera",
                followerCount = 42_500L
            ),
            creatorProfiles = emptyList(),
            posts = emptyList(),
            stories = emptyList(),
            communities = emptyList(),
            promotions = emptyList()
        )

        val rawJson = PersistentBackupManager.serializeSnapshot(snapshot)
        val decoded = PersistentBackupManager.decodeSnapshot(rawJson)
        assertNotNull(decoded)
        assertEquals(ThemeMode.EMERALD_CORAL_AURORA.id, decoded!!.themeMode)
        assertEquals("alex.creates", decoded.primaryProfile.username)
        assertEquals(42_500L, decoded.primaryProfile.followerCount)
    }

    @Test
    fun communityPromotedStory_accruesViewsPollsAndQaRepliesEvenAtZeroFollowers() {
        val nowMs = 1_750_000_000_000L
        val story = CreatorStory(
            id = "story_promo_qa_1",
            promotedCommunityId = "comm_tech_1",
            promotedCommunityName = "Tech Creators",
            targetViews = 0L, // Zero-follower baseline
            viewsCount = 0L,
            pollQuestion = "Which setup next?",
            pollOptions = listOf("Minimal Desk", "RGB Studio"),
            pollVotes = listOf(0L, 0L),
            questionPrompt = "Ask me anything!",
            publishedEpochMs = nowMs - 15_000L,
            lastSimulatedEpochMs = nowMs - 15_000L,
            expiresAtEpochMs = nowMs + WorldClockEngine.ONE_DAY_MS
        )

        val delta = WorldClockEngine.computeStoryProgressDelta(
            story = story,
            effectiveNowMs = nowMs,
            knownFollowerHandles = listOf("maya.lens", "dev.frames")
        )

        assertTrue("Community-promoted story should accrue >= 1 view even at 0 followers", delta.viewsDelta >= 1L)
        assertEquals(2, delta.pollVoteIncrements.size)
        assertTrue("Active story poll should receive live AI votes", delta.pollVoteIncrements.sum() >= 1L)
        assertTrue("Active Q&A sticker should generate live fan reply", delta.newReplies.isNotEmpty())
        assertTrue(delta.hasAnyChange)
    }

    @Test
    fun paidCommunityAdCampaign_accruesReachOnShortTickWithoutStallingAtZero() {
        val startMs = 1_750_000_000_000L
        val campaign = PromotionCampaign(
            id = "camp_comm_ad_1",
            contentId = "comm_1",
            promoType = "COMMUNITY",
            promoChannel = "AD",
            targetCommunityId = "comm_1",
            planId = "SMALL",
            durationHours = 24L,
            estimatedReachMin = 300L,
            estimatedReachMax = 500L,
            reach = 0L,
            status = "ACTIVE",
            startedAtEpochMs = startMs,
            endsAtEpochMs = startMs + 24L * 3_600_000L,
            lastTickEpochMs = startMs
        )

        val tick = PromotionAndWalletEngine.computeCampaignTick(
            campaign = campaign,
            post = null,
            followerCount = 0L,
            nowMs = startMs + 12_000L
        )

        assertTrue("Paid campaign must not stall at 0 reach after 12 seconds", tick.reachDelta >= 1L)
        assertTrue(tick.impressionsDelta >= tick.reachDelta)
    }

    @Test
    fun smartAudienceConversion_scalesSafelyUpToOneBillionFollowers() {
        val community = Community(
            id = "comm_1",
            name = "Design & Tech Hub",
            category = "Tech",
            description = "Weekly creative tech tips, workflows, and live creator Q&A sessions.",
            rules = "Be respectful and share helpful feedback.",
            coverMediaKey = "preset_tech",
            postCount = 3L
        )

        val billionProj = SmartAudienceConversionEngine.projectCommunityPromo(
            followerCount = 1_000_000_000L,
            creatorCategory = "Tech",
            promoCaption = "Join our Tech community!",
            community = community,
            channel = SmartAudienceConversionEngine.PromoChannel.STORY
        )
        assertTrue(billionProj.projectedViews in 1_000L..250_000_000L)
        assertTrue(billionProj.projectedJoins >= 1L)

        val delta = SmartAudienceConversionEngine.computeConversionDelta(
            viewsDelta = 250L,
            totalViewsAfterDelta = 250L,
            totalJoinedSoFar = 0L,
            creatorCategory = "Tech",
            promoCaption = "Join our Tech community!",
            community = community,
            channel = SmartAudienceConversionEngine.PromoChannel.STORY
        )
        assertTrue(delta.clicksDelta >= 1L)
        assertTrue(delta.joinsDelta >= 1L)
    }

    @Test
    fun viralGameplayEngine_supports1KThrough1BMilestonePlaques() {
        assertEquals("plaque_1k", ViralGameplayEngine.PLAQUES.first().id)
        assertEquals(1_000L, ViralGameplayEngine.PLAQUES.first().thresholdFollowers)
        assertEquals("plaque_1b", ViralGameplayEngine.PLAQUES.last().id)
        assertEquals(1_000_000_000L, ViralGameplayEngine.PLAQUES.last().thresholdFollowers)

        assertEquals(0, ViralGameplayEngine.unlockedPlaquesFor(500L).size)
        assertEquals(1, ViralGameplayEngine.unlockedPlaquesFor(1_500L).size)
        assertEquals(ViralGameplayEngine.PLAQUES.size, ViralGameplayEngine.unlockedPlaquesFor(1_000_000_000L).size)
        assertTrue(ViralGameplayEngine.streakReachMultiplier(7L) > 1.0)
    }
}
