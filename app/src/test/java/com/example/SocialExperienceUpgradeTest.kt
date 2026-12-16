package com.example

import com.example.engine.AiCreatorPublishingEngine
import com.example.engine.AvatarCatalog
import com.example.engine.CelebrityCatalog
import com.example.engine.CelebrityStarModeEngine
import com.example.engine.CommunityDiscoveryEngine
import com.example.engine.CreatorRecommendationEngine
import com.example.engine.FeedSectionPage
import com.example.engine.MediaValidationEngine
import com.example.engine.ProfileIsolationEngine
import com.example.engine.StoryDeckNavigator
import com.example.engine.StoryDeckPosition
import com.example.engine.StorySequenceEngine
import com.example.engine.SubscriptionTier
import com.example.model.AiCharacter
import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.CreatorStory
import com.example.model.PlayerProfile
import com.example.ui.components.SEARCH_LONG_PRESS_DURATION_MS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression test suite for the FameGram Editorial UI & Social Experience Upgrade:
 * 1. 4-page HorizontalPager feed navigation (For You -> Following -> Communities -> Messages)
 * 2. Photo / Video / Reel media validation & durable URI enforcement
 * 3. Followed-only Story tray & smooth own -> followed viewer progression
 * 4. Multi-signal Recommended Creators discovery (separate from Stories)
 * 5. Search 4-second continuous hold constant
 * 6. Community profile isolation, ownership limits, and relevance-ranked discovery
 * 7. Active AI Creator publishing (PHOTO, TEXT, REEL) & balanced For You ranking
 */
class SocialExperienceUpgradeTest {

    // ── 1. Feed Navigation (3-page HorizontalPager + Messages/Communities Hub) ─

    @Test
    fun feedSectionOrderStartsAtForYouAndClampsSwipes() {
        assertEquals(FeedSectionPage.FOR_YOU, FeedSectionPage.INITIAL_PAGE)
        assertEquals(3, FeedSectionPage.PAGE_COUNT)
        assertEquals(0, FeedSectionPage.FOR_YOU.index)
        assertEquals(1, FeedSectionPage.FOLLOWING.index)
        assertEquals(2, FeedSectionPage.MESSAGES_HUB.index)

        // Forward swipe progression: For You -> Following -> Messages Hub (clamped)
        var page = FeedSectionPage.INITIAL_PAGE.index
        page = FeedSectionPage.swipeLeftNext(page)
        assertEquals(FeedSectionPage.FOLLOWING.index, page)
        page = FeedSectionPage.swipeLeftNext(page)
        assertEquals(FeedSectionPage.MESSAGES_HUB.index, page)
        page = FeedSectionPage.swipeLeftNext(page)
        assertEquals(FeedSectionPage.MESSAGES_HUB.index, page)

        // Reverse swipe progression: Messages Hub -> Following -> For You (clamped)
        page = FeedSectionPage.swipeRightPrevious(page)
        assertEquals(FeedSectionPage.FOLLOWING.index, page)
        page = FeedSectionPage.swipeRightPrevious(page)
        assertEquals(FeedSectionPage.FOR_YOU.index, page)
        page = FeedSectionPage.swipeRightPrevious(page)
        assertEquals(FeedSectionPage.FOR_YOU.index, page)
    }

    // ── 2. Photo & Reel Media Validation ─────────────────────────────────────

    @Test
    fun mediaValidationNormalizesImageToPhotoAndRejectsTemporaryContentUris() {
        assertEquals("PHOTO", MediaValidationEngine.normalizeMediaType("IMAGE"))
        assertEquals("PHOTO", MediaValidationEngine.normalizeMediaType("image"))
        assertEquals("PHOTO", MediaValidationEngine.normalizeMediaType("CAROUSEL"))
        assertEquals("VIDEO", MediaValidationEngine.normalizeMediaType("video"))
        assertEquals("REEL", MediaValidationEngine.normalizeMediaType("reel"))

        // Durable app-private file path succeeds with normalized PHOTO type
        val validPhoto = MediaValidationEngine.validatePostPublish(
            rawMediaType = "IMAGE",
            mediaKey = "file:///data/user/0/com.aistudio.famegram.vkqmxz/files/creator_media/photo_1.jpg",
            mediaKeys = listOf("file:///data/user/0/com.aistudio.famegram.vkqmxz/files/creator_media/photo_1.jpg"),
            videoUrl = "",
            isAuthenticated = true,
            isNetworkAvailable = true,
            mediaFileBytes = 1_500_000L
        )
        assertTrue(validPhoto is MediaValidationEngine.ValidationResult.Valid)
        val ok = validPhoto as MediaValidationEngine.ValidationResult.Valid
        assertEquals("PHOTO", ok.normalizedMediaType)
        assertEquals("", ok.videoUrl)

        // Temporary picker content:// URI is rejected instead of failing silently later
        val tempUriResult = MediaValidationEngine.validatePostPublish(
            rawMediaType = "PHOTO",
            mediaKey = "content://media/picker/0/photopicker/media/42",
            mediaKeys = listOf("content://media/picker/0/photopicker/media/42"),
            videoUrl = "",
            isAuthenticated = true,
            isNetworkAvailable = true
        )
        assertTrue(tempUriResult is MediaValidationEngine.ValidationResult.Invalid)
        assertEquals(
            "STORAGE_COPY_FAILED",
            (tempUriResult as MediaValidationEngine.ValidationResult.Invalid).errorCode
        )
    }

    @Test
    fun mediaValidationEnforcesLimitsAuthNetworkAndHumanReadableErrors() {
        val oversizedPhoto = MediaValidationEngine.validatePostPublish(
            rawMediaType = "PHOTO",
            mediaKey = "curated_street_rain",
            mediaKeys = listOf("curated_street_rain"),
            videoUrl = "",
            mediaFileBytes = MediaValidationEngine.MAX_PHOTO_BYTES + 1L
        )
        assertEquals("FILE_TOO_LARGE", (oversizedPhoto as MediaValidationEngine.ValidationResult.Invalid).errorCode)

        val oversizedVideo = MediaValidationEngine.validatePostPublish(
            rawMediaType = "REEL",
            mediaKey = "curated_street_rain",
            mediaKeys = listOf("curated_street_rain"),
            videoUrl = "https://example.com/reel.mp4",
            mediaFileBytes = MediaValidationEngine.MAX_VIDEO_BYTES + 1L
        )
        assertEquals("FILE_TOO_LARGE", (oversizedVideo as MediaValidationEngine.ValidationResult.Invalid).errorCode)

        val emptyFile = MediaValidationEngine.validatePostPublish(
            rawMediaType = "PHOTO",
            mediaKey = "curated_street_rain",
            mediaKeys = listOf("curated_street_rain"),
            videoUrl = "",
            mediaFileBytes = 0L
        )
        assertEquals("UNSUPPORTED_MEDIA", (emptyFile as MediaValidationEngine.ValidationResult.Invalid).errorCode)

        val unauth = MediaValidationEngine.validatePostPublish(
            rawMediaType = "PHOTO",
            mediaKey = "curated_street_rain",
            mediaKeys = listOf("curated_street_rain"),
            videoUrl = "",
            isAuthenticated = false
        )
        assertEquals("AUTH_REQUIRED", (unauth as MediaValidationEngine.ValidationResult.Invalid).errorCode)

        val offline = MediaValidationEngine.validatePostPublish(
            rawMediaType = "PHOTO",
            mediaKey = "curated_street_rain",
            mediaKeys = listOf("curated_street_rain"),
            videoUrl = "",
            isNetworkAvailable = false
        )
        assertEquals("NETWORK_UNAVAILABLE", (offline as MediaValidationEngine.ValidationResult.Invalid).errorCode)

        assertTrue(
            MediaValidationEngine.humanReadablePublishError(RuntimeException("PERMISSION_DENIED: missing rules"))
                .contains("permission", ignoreCase = true)
        )
        assertTrue(
            MediaValidationEngine.humanReadablePublishError(RuntimeException("UNAVAILABLE: Unable to resolve host"))
                .contains("Network", ignoreCase = true)
        )
    }

    // ── 3. Followed-Only Story Tray & Own -> Followed Progression ────────────

    @Test
    fun storyTrayIncludesOnlyFollowedNonBlockedCreatorsAndAdvancesSmoothly() {
        val allPersonas = CelebrityCatalog.DIRECTORY
        val followedA = allPersonas[0]
        val followedB = allPersonas[1]
        val blockedC = allPersonas[2]
        val unfollowedD = allPersonas[3]

        val now = 1_800_000_000_000L
        val profile = PlayerProfile(
            userId = "user_1",
            activeProfileId = "primary",
            username = "ishwer",
            displayName = "Ishwer",
            followingIds = listOf(followedA.id, followedB.id, blockedC.id),
            blockedAccountIds = listOf(blockedC.id)
        )

        val stories = listOf(
            CreatorStory(id = "s_active", archived = false, expiresAtEpochMs = now + 3_600_000L),
            CreatorStory(id = "s_archived", archived = true, expiresAtEpochMs = now + 3_600_000L),
            CreatorStory(id = "s_expired", archived = false, expiresAtEpochMs = now - 60_000L)
        )

        val activeOwn = StorySequenceEngine.eligibleActiveOwnStories(stories, nowEpochMs = now)
        assertEquals(listOf("s_active"), activeOwn.map { it.id })

        val trayFollowed = StorySequenceEngine.followedStoryPersonas(profile, allPersonas)
        assertEquals(listOf(followedA.id, followedB.id), trayFollowed.map { it.id })
        assertFalse("Unfollowed random accounts must never appear in Story tray", trayFollowed.any { it.id == unfollowedD.id })
        assertFalse("Blocked accounts must never appear in Story tray", trayFollowed.any { it.id == blockedC.id })

        // Viewer sequence starts with own Story, followed by followedA, followedB
        val sequence = StorySequenceEngine.buildViewerSequence(
            profile = profile,
            activeOwnStories = activeOwn,
            allPersonas = allPersonas
        )
        assertEquals(3, sequence.size)
        assertTrue(sequence[0].isOwner)
        assertEquals(followedA.id, sequence[1].accountKey)
        assertEquals(followedB.id, sequence[2].accountKey)

        // Advancing from own Story (account 0, segment 0) transitions cleanly to followedA (account 1, segment 0)
        val counts = listOf(1, 2, 1)
        val nextAfterOwn = StoryDeckNavigator.nextSegmentOrAccount(counts, 0, 0)
        assertEquals(StoryDeckPosition(accountIndex = 1, segmentIndex = 0, shouldClose = false), nextAfterOwn)

        // Rewinding from followedA returns cleanly to own Story
        val prevBackToOwn = StoryDeckNavigator.previousSegmentOrAccount(counts, 1, 0)
        assertEquals(StoryDeckPosition(accountIndex = 0, segmentIndex = 0, shouldClose = false), prevBackToOwn)

        // Advancing past last followed Story closes viewer cleanly
        val afterLast = StoryDeckNavigator.nextSegmentOrAccount(counts, 2, 0)
        assertTrue(afterLast.shouldClose)
    }

    // ── 4. Multi-Signal Recommended Creators Discovery ───────────────────────

    @Test
    fun recommendedCreatorsPrioritizeNicheOverlapAndExcludeFollowedAndBlocked() {
        val allPersonas = CelebrityCatalog.DIRECTORY
        val alreadyFollowed = allPersonas.first()
        val blocked = allPersonas[1]
        val notInterested = allPersonas[2]

        val profile = PlayerProfile(
            userId = "user_1",
            category = "Music",
            interests = listOf("Music", "Production"),
            followingIds = listOf(alreadyFollowed.id),
            blockedAccountIds = listOf(blocked.id),
            notInterestedIds = listOf(notInterested.id)
        )

        val recommendations = CreatorRecommendationEngine.rankRecommendedCreators(
            profile = profile,
            personas = allPersonas,
            excludeFollowed = true,
            limit = 8
        )

        assertTrue(recommendations.isNotEmpty())
        assertFalse(recommendations.any { it.persona.id == alreadyFollowed.id })
        assertFalse(recommendations.any { it.persona.id == blocked.id })
        assertFalse(recommendations.any { it.persona.id == notInterested.id })
        // Top pick should have positive score and non-blank reason
        assertTrue(recommendations.first().score > 0.0)
        assertTrue(recommendations.first().reason.isNotBlank())
    }

    // ── 5. Search 4-Second Hold Gesture Constant ─────────────────────────────

    @Test
    fun searchLongPressThresholdIsExactlyFourSeconds() {
        assertEquals(4_000L, SEARCH_LONG_PRESS_DURATION_MS)
    }

    // ── 6. Communities Isolation, Plan Limits & Discovery Ranking ────────────

    @Test
    fun communityMembershipAndOwnershipAreStrictlyIsolatedPerProfile() {
        val primaryKey = CommunityDiscoveryEngine.membershipKey("uid_42", "primary")
        val secondKey = CommunityDiscoveryEngine.membershipKey("uid_42", "slot_2")
        assertNotEquals(primaryKey, secondKey)
        assertEquals("uid_42__primary", primaryKey)
        assertEquals("uid_42__slot_2", secondKey)

        val primaryProfile = PlayerProfile(
            userId = "uid_42",
            activeProfileId = "primary",
            username = "alpha",
            category = "Tech",
            interests = listOf("Tech", "AI")
        )
        val secondProfile = PlayerProfile(
            userId = "uid_42",
            activeProfileId = "slot_2",
            username = "beta",
            category = "Photography",
            interests = listOf("Photography")
        )

        val ownedByPrimary = Community(
            id = "comm_primary_1",
            name = "AI Builders Lab",
            category = "Tech",
            interestTags = listOf("Tech", "AI"),
            ownerUid = "uid_42",
            ownerProfileId = "primary",
            memberUids = listOf(primaryKey),
            memberCount = 1L,
            isSimulatedSeed = false
        )
        val starterSeed = Community(
            id = "comm_seed_1",
            name = "Starter Global Club",
            category = "Lifestyle",
            ownerUid = "uid_42",
            ownerProfileId = "primary",
            memberCount = 4_200L,
            isSimulatedSeed = true
        )
        val photoHub = Community(
            id = "comm_photo_1",
            name = "Golden Hour Lens",
            category = "Photography",
            interestTags = listOf("Photography", "Cinema"),
            ownerUid = "other_user",
            ownerProfileId = "primary",
            memberCount = 920L,
            isSimulatedSeed = false
        )

        val all = listOf(ownedByPrimary, starterSeed, photoHub)

        // Starter simulated seed communities do NOT count against user plan creation limits
        assertEquals(1, CommunityDiscoveryEngine.countOwnedByActiveProfile(all, primaryProfile))
        assertEquals(0, CommunityDiscoveryEngine.countOwnedByActiveProfile(all, secondProfile))

        // Membership isolation: primary is member of ownedByPrimary; secondProfile is NOT
        assertTrue(CommunityDiscoveryEngine.isProfileMember(ownedByPrimary, primaryProfile))
        assertFalse(CommunityDiscoveryEngine.isProfileMember(ownedByPrimary, secondProfile))

        // Relevance ranking for secondProfile prioritizes Photography niche over unrelated Tech community
        val rankedForSecond = CommunityDiscoveryEngine.rankCommunities(all, secondProfile)
        assertEquals("comm_photo_1", rankedForSecond.first().community.id)

        // Search filtering matches by tag/name
        val filtered = CommunityDiscoveryEngine.rankCommunities(all, secondProfile, searchQuery = "golden")
        assertEquals(listOf("comm_photo_1"), filtered.map { it.community.id })
    }

    // ── 7. Active AI Creator Publishing & Balanced For You Ranking ───────────

    @Test
    fun aiCreatorPublishingGeneratesVariedNonDuplicatePostsAndBalancesForYouFeed() {
        val allPersonas = CelebrityCatalog.DIRECTORY
        val followedPersona = allPersonas[0]
        val blockedPersona = allPersonas[1]
        val notInterestedPersona = allPersonas[2]

        val activeAiChar = AiCharacter(
            characterId = "ai_nova_tech",
            username = "nova.builds",
            displayName = "Nova Vance",
            contentCategories = listOf("Tech"),
            bio = "Shipping creator tools and real-time mobile shaders every week.",
            status = "ACTIVE",
            interests = listOf("Tech", "Shaders", "Design")
        )

        val profile = PlayerProfile(
            userId = "uid_1",
            category = "Tech",
            interests = listOf("Tech", "Photography"),
            followingIds = listOf(followedPersona.id, activeAiChar.characterId),
            blockedAccountIds = listOf(blockedPersona.id),
            notInterestedIds = listOf(notInterestedPersona.id)
        )

        val generated = AiCreatorPublishingEngine.generateScheduledAiPosts(
            personas = allPersonas,
            aiCharacters = listOf(activeAiChar),
            profile = profile,
            refreshSeed = 3,
            maxPosts = 15
        )

        assertTrue("AI creators should actively publish feed posts", generated.size >= 5)
        assertFalse(generated.any { it.persona.id == blockedPersona.id })
        assertFalse(generated.any { it.persona.id == notInterestedPersona.id })
        // Unique post IDs and non-blank captions
        assertEquals(generated.size, generated.map { it.id }.distinct().size)
        generated.forEach { post ->
            assertTrue(post.caption.isNotBlank())
            when (post.format) {
                AiCreatorPublishingEngine.AiPostFormat.PHOTO ->
                    assertTrue(MediaValidationEngine.isDurableMediaReference(post.mediaKey))
                AiCreatorPublishingEngine.AiPostFormat.REEL -> {
                    assertTrue(MediaValidationEngine.isDurableMediaReference(post.mediaKey))
                    assertTrue(MediaValidationEngine.isDurableMediaReference(post.videoUrl))
                }
                AiCreatorPublishingEngine.AiPostFormat.TEXT ->
                    assertEquals("", post.videoUrl)
            }
        }

        // Balanced For You ranking + Following filter + Diversity pass
        val rankedForYou = AiCreatorPublishingEngine.rankForYouAiPosts(
            posts = generated,
            profile = profile,
            seenPostIds = emptySet(),
            refreshSeed = 3,
            followingOnly = false
        )
        assertEquals(generated.size, rankedForYou.size)
        for (i in 1 until rankedForYou.size) {
            if (rankedForYou.map { it.persona.id }.distinct().size > 1) {
                assertNotEquals(
                    "Diversity pass should prevent identical creator back-to-back",
                    rankedForYou[i - 1].persona.id,
                    rankedForYou[i].persona.id
                )
            }
        }

        val rankedFollowing = AiCreatorPublishingEngine.rankForYouAiPosts(
            posts = generated,
            profile = profile,
            seenPostIds = emptySet(),
            refreshSeed = 3,
            followingOnly = true
        )
        assertTrue(rankedFollowing.isNotEmpty())
        assertTrue(rankedFollowing.all { it.persona.id in profile.followingIds })
    }

    // ── 8. Scheduled AI Reels, Celebrity Expansion, Star Mode & Cross-Promo ─

    @Test
    fun aiCreatorScheduledReelsHavePlayableUrlsAndDurableThumbnails() {
        val profile = PlayerProfile(userId = "uid_reel_test", category = "Cinema")
        val reels = AiCreatorPublishingEngine.generateScheduledAiReels(
            personas = CelebrityCatalog.DIRECTORY,
            aiCharacters = emptyList(),
            profile = profile,
            refreshSeed = 2,
            maxReels = 10
        )
        assertEquals(10, reels.size)
        reels.forEach { reel ->
            assertEquals(AiCreatorPublishingEngine.AiPostFormat.REEL, reel.format)
            assertTrue(reel.videoUrl.startsWith("https://"))
            assertTrue(MediaValidationEngine.isDurableMediaReference(reel.mediaKey))
        }
    }

    @Test
    fun celebrityCatalogIncludesLadyGagaAndMarvelDcStars() {
        val gaga = CelebrityCatalog.findById("celeb_ladygaga")
        assertNotNull(gaga)
        assertTrue(gaga!!.simulatedFollowers > 50_000_000L)

        val marvelDcStars = CelebrityCatalog.DIRECTORY.filter {
            CelebrityCatalog.matchesCategory(it, "Marvel & DC")
        }
        val expectedIds = setOf(
            "celeb_rdj",
            "celeb_scarlett",
            "celeb_hemsworth",
            "celeb_tomholland",
            "celeb_benedict",
            "celeb_henrycavill",
            "celeb_galgadot",
            "celeb_margot",
            "celeb_jasonmomoa"
        )
        assertTrue(expectedIds.all { id -> marvelDcStars.any { it.id == id } })
        assertTrue(AvatarCatalog.avatarKeyForPersona(gaga).startsWith("avatar_char_"))
    }

    @Test
    fun celebrityStarModeEnforcesTierLimitsAndSingleBasicTrial() {
        val now = 1_800_000_000_000L
        val futureExpiry = now + 10L * 24L * 60L * 60L * 1000L

        val freeProfile = PlayerProfile(userId = "u1", subscriptionTier = "FREE")
        val freeEval = CelebrityStarModeEngine.evaluate(freeProfile, emptyList(), now)
        assertFalse(freeEval.allowed)
        assertEquals(0, freeEval.maxCelebritySlots)

        // Basic user with no prior trial can start 1x 48h trial
        val basicFresh = PlayerProfile(
            userId = "u2",
            subscriptionTier = "BASIC",
            isPremium = true,
            premiumSubscriptionStatus = "ACTIVE",
            premiumExpiresAtEpochMs = futureExpiry
        )
        val basicEval = CelebrityStarModeEngine.evaluate(basicFresh, emptyList(), now)
        assertTrue(basicEval.allowed)
        assertTrue(basicEval.isBasicTrialEligible)

        // Active Basic trial slot is usable within 48h, but cannot create a 2nd slot
        val gaga = CelebrityCatalog.findById("celeb_ladygaga")!!
        val celebSlot = ProfileIsolationEngine.createCelebrityProfileSlot(
            profileId = "celeb_ladygaga_1",
            ownerUid = "u2",
            persona = gaga,
            trialStartedAtEpochMs = now - 3_600_000L,
            nowMs = now
        )
        assertTrue(celebSlot.isCelebrityProfile)
        assertEquals("celeb_ladygaga", celebSlot.celebrityPersonaId)
        assertTrue(CelebrityStarModeEngine.isCelebritySlotUsable(basicFresh, celebSlot, now))
        val basicActiveEval = CelebrityStarModeEngine.evaluate(basicFresh, listOf(celebSlot), now)
        assertFalse(basicActiveEval.allowed)
        assertTrue(basicActiveEval.isBasicTrialActive)

        // After 48h, Basic trial expires permanently and cannot be restarted even if slot removed
        val after48h = now + CelebrityStarModeEngine.BASIC_TRIAL_DURATION_MS + 1_000L
        assertFalse(CelebrityStarModeEngine.isCelebritySlotUsable(basicFresh, celebSlot, after48h))
        val basicUsedProfile = basicFresh.copy(celebrityTrialStartedAtEpochMs = celebSlot.celebrityTrialStartedAtEpochMs)
        val basicExpiredEval = CelebrityStarModeEngine.evaluate(basicUsedProfile, emptyList(), after48h)
        assertFalse(basicExpiredEval.allowed)
        assertTrue(basicExpiredEval.isBasicTrialExpired)

        // Pro allows 1 slot; Max allows up to 3 slots
        val proProfile = basicFresh.copy(subscriptionTier = "PRO")
        assertEquals(1, CelebrityStarModeEngine.evaluate(proProfile, emptyList(), now).maxCelebritySlots)
        assertFalse(CelebrityStarModeEngine.evaluate(proProfile, listOf(celebSlot), now).allowed)

        val maxProfile = basicFresh.copy(subscriptionTier = "MAX")
        val maxEvalOneSlot = CelebrityStarModeEngine.evaluate(maxProfile, listOf(celebSlot), now)
        assertEquals(SubscriptionTier.MAX, maxEvalOneSlot.tier)
        assertEquals(3, maxEvalOneSlot.maxCelebritySlots)
        assertTrue(maxEvalOneSlot.allowed)

        val snap = ProfileIsolationEngine.snapshotToSlot(
            profile = freeProfile.copy(
                isCelebrityProfile = true,
                celebrityPersonaId = "celeb_rdj",
                celebrityTrialStartedAtEpochMs = now
            ),
            ownerUid = "u1",
            slotId = "celeb_rdj_1",
            isPrimary = false
        )
        assertTrue(snap.isCelebrityProfile)
        assertEquals("celeb_rdj", snap.celebrityPersonaId)
        assertEquals(now, snap.celebrityTrialStartedAtEpochMs)
    }

    @Test
    fun crossProfilePromotionFieldsArePreservedOnPostsAndStories() {
        val post = CreatorPost(
            id = "p_promo",
            profileId = "primary",
            promotedProfileId = "slot_music",
            promotedProfileHandle = "nova.beats",
            promotedProfileDisplayName = "Nova Beats",
            collaboratorHandle = "nova.beats",
            collaboratorDisplayName = "Nova Beats"
        )
        assertEquals("slot_music", post.promotedProfileId)
        assertEquals("nova.beats", post.promotedProfileHandle)
        assertEquals("Nova Beats", post.promotedProfileDisplayName)
        assertEquals("nova.beats", post.collaboratorHandle)

        val story = CreatorStory(
            id = "s_promo",
            profileId = "primary",
            promotedProfileId = "slot_music",
            promotedProfileHandle = "nova.beats",
            promotedProfileDisplayName = "Nova Beats"
        )
        assertEquals("slot_music", story.promotedProfileId)
        assertEquals("nova.beats", story.promotedProfileHandle)
    }
}
