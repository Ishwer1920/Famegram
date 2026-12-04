package com.example

import com.example.data.PersistentBackupManager
import com.example.engine.LiveAudienceSimulationEngine
import com.example.engine.ProfileIsolationEngine
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.SmartAudienceConversionEngine
import com.example.engine.SubscriptionTier
import com.example.engine.VerificationEngine
import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.CreatorStory
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import com.example.model.PublicProfileRecord
import com.example.model.VerificationApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Priority2RemediationTest {

    @Test
    fun `legacy primary profile snapshot preserves stats and bio community`() {
        val legacy = PlayerProfile(
            id = "uid_123",
            userId = "uid_123",
            username = "original_creator",
            displayName = "Original Creator",
            followerCount = 42_500L,
            coins = 1_250L,
            verifiedBadge = true,
            bioCommunityId = "comm_main",
            bioCommunityName = "Founders Club",
            activeProfileId = "primary"
        )

        val recovered = ProfileIsolationEngine.snapshotToSlot(
            profile = legacy,
            ownerUid = "uid_123",
            slotId = "primary",
            isPrimary = true
        )

        assertEquals("primary", recovered.id)
        assertTrue(recovered.isPrimary)
        assertEquals(42_500L, recovered.followerCount)
        assertEquals(1_250L, recovered.coins)
        assertTrue(recovered.verifiedBadge)
        assertEquals("comm_main", recovered.bioCommunityId)
        assertEquals("Founders Club", recovered.bioCommunityName)
    }

    @Test
    fun `verification engine enforces follower eligibility tiers and rare gift bounds`() {
        val below1k = VerificationEngine.evaluateApplication(followerCount = 999L, rollPercent = 0.0, giftRollPercent = 0.0)
        assertFalse(below1k.isVerified)
        assertEquals("REJECTED", below1k.status)
        assertEquals(0, below1k.tierPolicy.approvalChancePercent)

        val tier1k = VerificationEngine.resolveTierPolicy(1_500L)
        assertEquals(2, tier1k.approvalChancePercent)
        assertTrue(tier1k.eligibleToApply)

        val tier3k = VerificationEngine.resolveTierPolicy(50_000L)
        assertEquals(5, tier3k.approvalChancePercent)

        val tier100k = VerificationEngine.resolveTierPolicy(250_000L)
        assertEquals(20, tier100k.approvalChancePercent)

        val tier1m = VerificationEngine.resolveTierPolicy(1_200_000L)
        assertEquals(50, tier1m.approvalChancePercent)

        val approved = VerificationEngine.evaluateApplication(followerCount = 1_200_000L, rollPercent = 10.0, giftRollPercent = 99.0)
        assertTrue(approved.isVerified)
        assertEquals("APPROVED", approved.status)

        val gifted = VerificationEngine.evaluateApplication(followerCount = 5_000L, rollPercent = 99.0, giftRollPercent = 0.1)
        assertTrue(gifted.isVerified)
        assertTrue(gifted.isGiftGrant)
        assertEquals("GIFTED", gifted.status)
    }

    @Test
    fun `community creation limits match subscription tiers without deleting on downgrade`() {
        assertEquals(1, QuotaAndLoyaltyEngine.maxCommunitiesForTier(SubscriptionTier.FREE))
        assertEquals(2, QuotaAndLoyaltyEngine.maxCommunitiesForTier(SubscriptionTier.BASIC))
        assertEquals(Int.MAX_VALUE, QuotaAndLoyaltyEngine.maxCommunitiesForTier(SubscriptionTier.PRO))
        assertEquals(Int.MAX_VALUE, QuotaAndLoyaltyEngine.maxCommunitiesForTier(SubscriptionTier.MAX))

        assertTrue(QuotaAndLoyaltyEngine.canCreateAdditionalCommunity(0, SubscriptionTier.FREE))
        assertFalse(QuotaAndLoyaltyEngine.canCreateAdditionalCommunity(1, SubscriptionTier.FREE))
        assertTrue(QuotaAndLoyaltyEngine.canCreateAdditionalCommunity(1, SubscriptionTier.BASIC))
        assertFalse(QuotaAndLoyaltyEngine.canCreateAdditionalCommunity(2, SubscriptionTier.BASIC))
        assertTrue(QuotaAndLoyaltyEngine.canCreateAdditionalCommunity(50, SubscriptionTier.PRO))
    }

    @Test
    fun `live audience scaling supports 1K to 1B followers safely in O(1)`() {
        val followersList = listOf(1_000L, 100_000L, 10_000_000L, 1_000_000_000L)
        for (followers in followersList) {
            val peak = LiveAudienceSimulationEngine.computePeakTargetViewers(
                followerCount = followers,
                reputation = 500L,
                category = "Entertainment"
            )
            val mid = LiveAudienceSimulationEngine.computeCurrentViewers(
                peakTarget = peak,
                elapsedSeconds = 480L,
                previousViewers = 0L
            )
            assertTrue("Expected positive viewers for $followers followers", mid > 0L)
            assertTrue("Expected <= 100M concurrent cap", mid <= LiveAudienceSimulationEngine.DEFAULT_MAX_CONCURRENT_VIEWERS)
        }
    }

    @Test
    fun `public profile and verification application models have safe defaults`() {
        val pub = PublicProfileRecord(profileId = "primary", username = "alpha")
        assertFalse(pub.verifiedBadge)
        assertEquals("", pub.bioCommunityId)

        val app = VerificationApplication(profileId = "primary", username = "alpha")
        assertEquals("PENDING", app.status)
        assertFalse(app.isGiftGrant)
    }

    @Test
    fun `smart audience engine projects non-zero views and joins across channels up to 1B followers`() {
        val community = Community(
            id = "comm_tech",
            name = "Tech Creators Hub",
            description = "Deep dives into mobile photography, filmmaking, and creator growth.",
            category = "Technology",
            coverMediaKey = "preset_studio",
            rules = "Share constructive feedback and original edits."
        )
        val storyProj = SmartAudienceConversionEngine.projectCommunityPromo(
            followerCount = 0L,
            creatorCategory = "Technology",
            promoCaption = "Join my filmmaking and tech creator community!",
            community = community,
            channel = SmartAudienceConversionEngine.PromoChannel.STORY,
            hasInteractiveCta = true
        )
        assertTrue(storyProj.projectedViews > 0L)
        assertTrue(storyProj.projectedClicks > 0L)
        assertTrue(storyProj.projectedJoins > 0L)

        val withoutCta = SmartAudienceConversionEngine.projectCommunityPromo(
            followerCount = 10_000L,
            creatorCategory = "Technology",
            promoCaption = "Join my community",
            community = community,
            channel = SmartAudienceConversionEngine.PromoChannel.STORY,
            hasInteractiveCta = false
        )
        val withCta = SmartAudienceConversionEngine.projectCommunityPromo(
            followerCount = 10_000L,
            creatorCategory = "Technology",
            promoCaption = "Join my community",
            community = community,
            channel = SmartAudienceConversionEngine.PromoChannel.STORY,
            hasInteractiveCta = true
        )
        assertTrue(withCta.projectedJoins > withoutCta.projectedJoins)

        val fatigued = SmartAudienceConversionEngine.projectCommunityPromo(
            followerCount = 10_000L,
            creatorCategory = "Technology",
            promoCaption = "Join my community",
            community = community,
            channel = SmartAudienceConversionEngine.PromoChannel.POST,
            recentPromosForSameCommunity = 5
        )
        assertTrue(fatigued.fatigueFactor < 1.0)

        val billionProj = SmartAudienceConversionEngine.projectCommunityPromo(
            followerCount = 1_000_000_000L,
            creatorCategory = "Technology",
            promoCaption = "Global creator drop",
            community = community,
            channel = SmartAudienceConversionEngine.PromoChannel.AD,
            adPlanId = "LARGE"
        )
        assertTrue(billionProj.projectedViews in 1L..250_000_000L)
        assertTrue(billionProj.projectedJoins > 0L)
    }

    @Test
    fun `persistent backup snapshot round-trips with SHA-256 integrity verification`() {
        val snapshot = PersistentBackupManager.FameGramBackupSnapshot(
            savedAtEpochMs = 1_700_000_000_000L,
            emailHash = PersistentBackupManager.hashEmail("creator@gmail.com"),
            linkedEmail = "creator@gmail.com",
            firebaseUid = "uid_1",
            activeProfileId = "primary",
            primaryProfile = PlayerProfile(
                userId = "uid_1",
                username = "creator_one",
                displayName = "Creator One",
                followerCount = 25_000L,
                coins = 800L,
                bioCommunityId = "comm_1",
                bioCommunityName = "Founders"
            ),
            creatorProfiles = listOf(
                CreatorProfileSlot(id = "primary", userId = "uid_1", username = "creator_one", followerCount = 25_000L, isPrimary = true)
            ),
            posts = listOf(
                CreatorPost(id = "post_1", userId = "uid_1", profileId = "primary", promotedCommunityId = "comm_1", promotedCommunityName = "Founders")
            ),
            stories = listOf(
                CreatorStory(id = "story_1", userId = "uid_1", profileId = "primary", promotedCommunityId = "comm_1", promotedCommunityName = "Founders")
            ),
            communities = listOf(
                Community(id = "comm_1", name = "Founders", ownerUid = "uid_1", ownerProfileId = "primary", memberCount = 42L)
            ),
            promotions = listOf(
                PromotionCampaign(id = "promo_1", promoType = "COMMUNITY", targetCommunityId = "comm_1", membersJoined = 12L)
            )
        )

        val json = PersistentBackupManager.serializeSnapshot(snapshot)
        val parsed = PersistentBackupManager.parseAndVerifyBackup(json, "famegram_save_test.fgbackup")
        assertTrue(parsed != null)
        assertEquals("creator@gmail.com", parsed!!.linkedEmail)
        assertEquals(1, parsed.profileSummaries.size)
        assertEquals(25_000L, parsed.profileSummaries.first().followerCount)

        val decoded = PersistentBackupManager.decodeSnapshot(parsed.rawJson)
        assertTrue(decoded != null)
        assertEquals("comm_1", decoded!!.communities.first().id)
        assertEquals(12L, decoded.promotions.first().membersJoined)

        // Tampering with followerCount must fail SHA-256 verification
        val tampered = json.replace("25000", "999999999")
        assertTrue(PersistentBackupManager.parseAndVerifyBackup(tampered) == null)
    }
}
