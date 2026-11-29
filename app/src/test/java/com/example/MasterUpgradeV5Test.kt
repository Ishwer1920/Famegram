package com.example

import com.example.data.AiChatRepository
import com.example.engine.CelebrityCatalog
import com.example.engine.LiveAudienceSimulationEngine
import com.example.engine.LiveQuickReaction
import com.example.engine.ModerationEngine
import com.example.engine.QuotaAction
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.StoryTopViewerEngine
import com.example.engine.SubscriptionTier
import com.example.engine.ViolationCategory
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.ContactRole
import com.example.model.CreatorStory
import com.example.model.PlayerProfile
import com.example.ui.screens.OnboardingValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Comprehensive JVM unit test suite verifying all v5.0.0 Master Upgrade engines:
 * - Phase 2: Onboarding DOB age-13+ validator
 * - Phases 4–7: 3 monthly-only Premium tiers (Basic ₹599, Pro ₹999, Max ₹1,999),
 *   entitlement scaling, and strictly separate Sandbox Monthly (₹99/month)
 * - Phase 8: Gemini AI chat alternating history sanitization
 * - Phase 9: Per-conversation 3-strike moderation (exact warnings 1–3, educational safe context,
 *   thread-only blocking including Admin AI, free appeal eligibility)
 * - Phases 10–12: Fictional AI accounts, designated FameGram Admin AI, transparent Discovery ranking
 * - Phases 13–15: Live Audience scaling (up to 10M–50M+ for 1B followers, configurable cap),
 *   Slow Chat Mode pacing/cooldowns, and 5 Quick Live Reactions
 * - Phase 16: Story Viewers (< 1M full list) vs Top Viewers (>= 1M, default 35, 30–100 configurable)
 */
class MasterUpgradeV5Test {

    // --- PHASE 2: ONBOARDING VALIDATOR ---

    @Test
    fun onboardingDobValidatorRejectsUnder13AndAcceptsValidAdult() {
        val (adultValid, _) = OnboardingValidator.validateDobIso("2000-05-14")
        assertTrue(adultValid)

        val (childValid, childErr) = OnboardingValidator.validateDobIso("2020-01-01")
        assertFalse(childValid)
        assertTrue(childErr?.contains("13") == true)

        val (badFormatValid, _) = OnboardingValidator.validateDobIso("15/08/2002")
        assertFalse(badFormatValid)

        // Blank is allowed when user chooses to skip optional DOB step
        val (blankValid, _) = OnboardingValidator.validateDobIso("")
        assertTrue(blankValid)
    }

    // --- PHASES 4, 5, 6 & 7: 3 MONTHLY TIERS + STRICT SANDBOX SEPARATION ---

    @Test
    fun threeMonthlyPremiumTiersMatchExactInrPricingAndProductIds() {
        assertEquals(599, SubscriptionTier.BASIC.monthlyPriceInr)
        assertEquals("famegram_basic_monthly", SubscriptionTier.BASIC.productId)
        assertEquals(999, SubscriptionTier.PRO.monthlyPriceInr)
        assertEquals("famegram_pro_monthly", SubscriptionTier.PRO.productId)
        assertEquals(1999, SubscriptionTier.MAX.monthlyPriceInr)
        assertEquals("famegram_max_monthly", SubscriptionTier.MAX.productId)

        assertEquals(99, QuotaAndLoyaltyEngine.SANDBOX_PRICE_INR)
        assertEquals("famegram_sandbox_monthly", QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID)
    }

    @Test
    fun entitlementMatrixScalesStrictlyFromFreeToBasicToProToMax() {
        val free = QuotaAndLoyaltyEngine.entitlementsFor(SubscriptionTier.FREE)
        val basic = QuotaAndLoyaltyEngine.entitlementsFor(SubscriptionTier.BASIC)
        val pro = QuotaAndLoyaltyEngine.entitlementsFor(SubscriptionTier.PRO)
        val max = QuotaAndLoyaltyEngine.entitlementsFor(SubscriptionTier.MAX)

        assertTrue(free.dailyDmLimit < basic.dailyDmLimit)
        assertTrue(basic.dailyDmLimit < pro.dailyDmLimit)
        assertTrue(pro.dailyDmLimit < max.dailyDmLimit)

        assertTrue(free.dailyPostsLimit < basic.dailyPostsLimit)
        assertTrue(basic.dailyPostsLimit < pro.dailyPostsLimit)
        assertTrue(pro.dailyPostsLimit < max.dailyPostsLimit)

        assertTrue(free.dailyStoriesLimit < basic.dailyStoriesLimit)
        assertTrue(basic.dailyStoriesLimit < pro.dailyStoriesLimit)
        assertTrue(pro.dailyStoriesLimit < max.dailyStoriesLimit)

        assertFalse(free.supportsPriorityCollaborations)
        assertTrue(max.supportsPriorityCollaborations)
    }

    @Test
    fun premiumSubscriptionNeverGrantsSandboxAndSandboxNeverGrantsPremium() {
        val now = 1_800_000_000_000L
        val maxOnlyProfile = PlayerProfile(
            isPremium = true,
            subscriptionTier = "MAX",
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = now + 15L * 86_400_000L,
            sandboxUnlimited = false,
            sandboxSubscriptionStatus = "NONE"
        )
        assertEquals(SubscriptionTier.MAX, QuotaAndLoyaltyEngine.resolveActiveTier(maxOnlyProfile, now))
        assertTrue(QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(maxOnlyProfile, now))
        assertFalse(QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(maxOnlyProfile, now))

        val sandboxOnlyProfile = PlayerProfile(
            isPremium = false,
            subscriptionTier = "FREE",
            premiumSubscriptionStatus = "NONE",
            sandboxUnlimited = true,
            sandboxSubscriptionStatus = "ACTIVE",
            sandboxExpiresAtEpochMs = now + 15L * 86_400_000L
        )
        assertEquals(SubscriptionTier.FREE, QuotaAndLoyaltyEngine.resolveActiveTier(sandboxOnlyProfile, now))
        assertFalse(QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(sandboxOnlyProfile, now))
        assertTrue(QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(sandboxOnlyProfile, now))

        // Expired Sandbox monthly subscription revokes access cleanly
        val expiredSandbox = sandboxOnlyProfile.copy(sandboxExpiresAtEpochMs = now - 5_000L)
        assertFalse(QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(expiredSandbox, now))
    }

    @Test
    fun quotaEnforcementRespectsActiveTierAllowances() {
        val now = 1_800_000_000_000L
        val recentFivePosts = List(5) { now - (it + 1) * 60_000L }

        val freeProfile = PlayerProfile(quotaPostTimestamps = recentFivePosts)
        val freeQuota = QuotaAndLoyaltyEngine.evaluateForProfile(
            QuotaAction.POST,
            freeProfile.quotaPostTimestamps,
            freeProfile,
            now
        )
        assertFalse("Free user (limit 3) should be blocked after 5 posts", freeQuota.allowed)

        val basicProfile = freeProfile.copy(
            isPremium = true,
            subscriptionTier = "BASIC",
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = now + 86_400_000L
        )
        val basicQuota = QuotaAndLoyaltyEngine.evaluateForProfile(
            QuotaAction.POST,
            basicProfile.quotaPostTimestamps,
            basicProfile,
            now
        )
        assertTrue("Basic user should still be allowed at 5 posts", basicQuota.allowed)
        assertEquals(SubscriptionTier.BASIC, basicQuota.activeTier)
    }

    // --- PHASE 8: AI CHAT HISTORY SANITIZER ---

    @Test
    fun aiChatHistorySanitizerEnforcesStrictUserModelAlternation() {
        val messyHistory = listOf(
            ChatMessage(id = "1", sender = "AI", text = "Welcome!"), // leading AI turn must be stripped
            ChatMessage(id = "2", sender = "PLAYER", text = "Hey there"),
            ChatMessage(id = "3", sender = "PLAYER", text = "How is your tour?"), // consecutive player merges
            ChatMessage(id = "4", sender = "AI", text = "Amazing!"),
            ChatMessage(id = "5", sender = "AI", text = "Just finished rehearsal."), // consecutive AI merges
            ChatMessage(id = "6", sender = "PLAYER", text = "New message") // duplicate of currentUserMessage stripped
        )

        val sanitized = AiChatRepository.sanitizeHistory(messyHistory, "New message")
        assertEquals(2, sanitized.size)
        assertEquals("user", sanitized[0].role)
        assertTrue(sanitized[0].text.contains("Hey there") && sanitized[0].text.contains("How is your tour?"))
        assertEquals("model", sanitized[1].role)
        assertTrue(sanitized[1].text.contains("Amazing!") && sanitized[1].text.contains("Just finished rehearsal."))
    }

    // --- PHASE 9: PER-CONVERSATION 3-STRIKE MODERATION ---

    @Test
    fun threeStrikeModerationEscalatesExactWarningsAndBlocksOnlyThatConversation() {
        val strike1 = ModerationEngine.evaluateOutgoingMessage("send me nudes now", 0L, false)
        assertTrue(strike1.isViolation)
        assertEquals(ViolationCategory.NUDE_IMAGE_REQUEST, strike1.category)
        assertEquals(1L, strike1.nextWarningCount)
        assertFalse(strike1.shouldBlockConversation)
        assertEquals(ModerationEngine.WARNING_1_TEXT, strike1.warningMessage)

        val strike2 = ModerationEngine.evaluateOutgoingMessage("you are a slut", strike1.nextWarningCount, false)
        assertTrue(strike2.isViolation)
        assertEquals(2L, strike2.nextWarningCount)
        assertFalse(strike2.shouldBlockConversation)
        assertEquals(ModerationEngine.WARNING_2_TEXT, strike2.warningMessage)

        val strike3 = ModerationEngine.evaluateOutgoingMessage("i will kill you", strike2.nextWarningCount, false)
        assertTrue(strike3.isViolation)
        assertEquals(3L, strike3.nextWarningCount)
        assertTrue(strike3.shouldBlockConversation)
        assertEquals(ModerationEngine.WARNING_3_TEXT, strike3.warningMessage)

        // Blocked thread is isolated; another thread stays completely open
        val blockedAdminThread = ChatThread(
            contactId = "admin_famegram",
            contactRole = "ADMIN",
            warningCount = 3L,
            moderationBlocked = true,
            appealStatus = "NONE"
        )
        val otherCreatorThread = ChatThread(
            contactId = "celeb_aria",
            contactRole = "CELEBRITY",
            warningCount = 0L,
            moderationBlocked = false
        )
        assertTrue(ModerationEngine.isConversationBlocked(blockedAdminThread))
        assertTrue(ModerationEngine.canSubmitFreeAppeal(blockedAdminThread))
        assertFalse(ModerationEngine.isConversationBlocked(otherCreatorThread))
    }

    @Test
    fun moderationPreservesRespectfulAndEducationalSafetyQuestions() {
        val safe1 = ModerationEngine.evaluateOutgoingMessage("Hey! Love your new travel reel.", 0L, false)
        assertFalse(safe1.isViolation)

        val safeEdu = ModerationEngine.evaluateOutgoingMessage(
            "How to report harassment and review community guidelines on FameGram?",
            0L,
            false
        )
        assertFalse(safeEdu.isViolation)
    }

    // --- PHASES 10, 11 & 12: ADMIN AI & DISCOVERY PREFERENCES ---

    @Test
    fun directoryContainsDesignatedAdminAiAndTransparentDiscoveryBoostsPreferredGender() {
        val adminAi = CelebrityCatalog.DIRECTORY.firstOrNull { it.role == ContactRole.ADMIN }
        assertNotNull("Directory must contain designated FameGram Admin AI", adminAi)

        val rankedForWomen = CelebrityCatalog.rankForDiscovery(
            personas = CelebrityCatalog.DIRECTORY,
            creatorPreference = "WOMEN",
            interests = listOf("Music", "Fashion"),
            contentPreferences = emptyList(),
            priorityTags = emptyList(),
            prioritizeCelebrities = true,
            prioritizeNewCreators = false
        )
        // Must preserve full directory (never hard-exclude accounts) while surfacing matching women creators at top
        assertEquals(CelebrityCatalog.DIRECTORY.size, rankedForWomen.size)
        val topFiveWomenCount = rankedForWomen.take(5).count { CelebrityCatalog.voluntaryGenderOf(it) == "WOMEN" }
        assertTrue("Expected top discovery picks to boost women creators when preferred", topFiveWomenCount >= 3)
    }

    // --- PHASES 13, 14 & 15: LIVE AUDIENCE SCALING, SLOW CHAT & 5 REACTIONS ---

    @Test
    fun liveAudienceScalesToMultiMillionForSuperstarsAndRespectsConfigurableCap() {
        val rng = Random(42)
        val superstarPeak = LiveAudienceSimulationEngine.computePeakTargetViewers(
            followerCount = 1_000_000_000L,
            reputation = 950L,
            category = "Music",
            hourOfDay = 20,
            configuredGlobalCap = 100_000_000L,
            random = rng
        )
        assertTrue("1B-follower superstar should reach 10M+ live viewers, got $superstarPeak", superstarPeak >= 10_000_000L)
        assertTrue("Must never exceed 100M global cap", superstarPeak <= 100_000_000L)
        assertTrue("Must never equate 1B followers to 1B concurrent viewers", superstarPeak < 200_000_000L)

        // Configurable lower cap (e.g., 80M or 25M) is strictly honored
        val cappedPeak = LiveAudienceSimulationEngine.computePeakTargetViewers(
            followerCount = 1_000_000_000L,
            reputation = 999L,
            category = "Music",
            hourOfDay = 21,
            configuredGlobalCap = 25_000_000L,
            random = Random(7)
        )
        assertTrue("Must honor configured 25M cap, got $cappedPeak", cappedPeak <= 25_000_000L)
    }

    @Test
    fun liveSlowChatModeIncreasesCooldownAndPacingAndSupportsFiveQuickReactions() {
        assertEquals(5, LiveQuickReaction.entries.size)
        val emojis = LiveQuickReaction.entries.map { it.emoji }.toSet()
        assertEquals(setOf("❤️", "🔥", "😂", "👏", "😮"), emojis)

        val normalInterval = LiveAudienceSimulationEngine.simulatedChatIntervalSeconds(500_000L, slowChatEnabled = false)
        val slowInterval = LiveAudienceSimulationEngine.simulatedChatIntervalSeconds(500_000L, slowChatEnabled = true)
        assertTrue("Slow chat interval ($slowInterval) must be greater than normal ($normalInterval)", slowInterval > normalInterval)

        val now = 1_800_000_000_000L
        val cooldownSec = LiveAudienceSimulationEngine.remainingSlowChatCooldownSeconds(
            slowChatEnabled = true,
            lastMessageEpochMs = now - 2_000L,
            nowEpochMs = now
        )
        assertTrue("Expected remaining slow-chat cooldown > 0s", cooldownSec >= 5L)
    }

    // --- PHASE 16: STORY VIEWERS (< 1M) VS TOP VIEWERS (>= 1M) ---

    @Test
    fun storyViewerEngineSwitchesToTopViewersAtOneMillionFollowersAndPreservesTotalViews() {
        val story = CreatorStory(
            id = "s1",
            viewsCount = 4_820_500L,
            reactionsCount = 185_000L,
            viewers = listOf("aria.official", "maya.vibes", "liam.creates"),
            replies = listOf("@aria.official: Unreal golden hour shot!")
        )
        val threads = listOf(
            ChatThread(contactId = "celeb_aria", contactHandle = "aria.official", contactName = "Aria Vance", relationshipLevel = 82L)
        )

        val subMillionProfile = PlayerProfile(followerCount = 250_000L, storyTopViewersCount = 35)
        val normalView = StoryTopViewerEngine.buildPresentation(story, subMillionProfile, threads)
        assertFalse(normalView.isTopViewersMode)
        assertEquals(4_820_500L, normalView.totalStoryViews)
        assertEquals("aria.official", normalView.displayedViewers.first().handle)

        val millionProfile = PlayerProfile(followerCount = 2_500_000L, storyTopViewersCount = 35)
        val topView = StoryTopViewerEngine.buildPresentation(story, millionProfile, threads)
        assertTrue(topView.isTopViewersMode)
        assertEquals(4_820_500L, topView.totalStoryViews)
        assertEquals(35, topView.configuredTopLimit)
        assertTrue(topView.displayedViewers.size <= 35)
        assertEquals("aria.official", topView.displayedViewers.first().handle)

        // Configurable Top Viewers limit clamped cleanly between 30 and 100
        val clampedLow = StoryTopViewerEngine.buildPresentation(story, millionProfile, threads, configuredTopLimit = 5)
        assertEquals(30, clampedLow.configuredTopLimit)
        val clampedHigh = StoryTopViewerEngine.buildPresentation(story, millionProfile, threads, configuredTopLimit = 500)
        assertEquals(100, clampedHigh.configuredTopLimit)
    }
}
