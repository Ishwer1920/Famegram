package com.example

import com.example.engine.ProfileIsolationEngine
import com.example.engine.ProfileIsolationEngine.LegacyRecordInput
import com.example.engine.ProfileIsolationEngine.MigrationResolution
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.LiveStreamSession
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiAccountIsolationTest {

    @Test
    fun newSecondaryProfiles_startWithZeroMetricsAndNoInheritanceFromPrimary() {
        val accountTwo = ProfileIsolationEngine.createFreshProfileSlot(
            profileId = "prof_two",
            ownerUid = "gmail_uid_1",
            username = "creator_two",
            displayName = "Account Two",
            bio = "Second channel",
            category = "Tech",
            nowMs = 2_000_000L
        )
        val accountThree = ProfileIsolationEngine.createFreshProfileSlot(
            profileId = "prof_three",
            ownerUid = "gmail_uid_1",
            username = "creator_three",
            displayName = "Account Three",
            bio = "Third channel",
            category = "Travel",
            nowMs = 3_000_000L
        )

        listOf(accountTwo, accountThree).forEach { slot ->
            assertEquals(0L, slot.followerCount)
            assertEquals(0L, slot.followingCount)
            assertEquals(0L, slot.coins)
            assertEquals(0L, slot.totalLikes)
            assertEquals(0L, slot.totalComments)
            assertEquals(0L, slot.totalShares)
            assertEquals(0L, slot.totalReach)
            assertEquals(0L, slot.totalReelViews)
            assertEquals(0L, slot.totalStoryViews)
            assertFalse(slot.verifiedBadge)
            assertEquals("NONE", slot.creatorBadgeTier)
            assertTrue(slot.followingIds.isEmpty())
            assertTrue(slot.highlights.isEmpty())
            assertTrue(slot.joinedCommunityIds.isEmpty())
        }
    }

    @Test
    fun profileScopedContent_strictlyIsolatedAcrossThreeAccountsUnderSameUid() {
        val posts = listOf(
            CreatorPost(id = "p_legacy", userId = "uid1", profileId = "", mediaType = "PHOTO", caption = "Legacy primary"),
            CreatorPost(id = "p_one", userId = "uid1", profileId = "primary", mediaType = "REEL", caption = "Account One Reel"),
            CreatorPost(id = "p_two", userId = "uid1", profileId = "prof_two", mediaType = "PHOTO", caption = "Account Two Photo")
        )
        val stories = listOf(
            CreatorStory(id = "s_one", userId = "uid1", profileId = "primary", overlayText = "One Story"),
            CreatorStory(id = "s_three", userId = "uid1", profileId = "prof_three", overlayText = "Three Story")
        )
        val promos = listOf(
            PromotionCampaign(id = "pr_one", userId = "uid1", profileId = "primary", contentId = "p_one")
        )
        val lives = listOf(
            LiveStreamSession(id = "l_one", userId = "uid1", profileId = "primary", title = "One Live")
        )

        // Account One sees its own + legacy untagged records, never Account Two/Three
        val onePosts = posts.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, "primary") }
        assertEquals(listOf("p_legacy", "p_one"), onePosts.map { it.id })

        // Account Two sees ONLY p_two, 0 stories, 0 promotions, 0 live sessions
        val twoPosts = posts.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, "prof_two") }
        val twoStories = stories.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, "prof_two") }
        val twoPromos = promos.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, "prof_two") }
        val twoLives = lives.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, "prof_two") }
        assertEquals(listOf("p_two"), twoPosts.map { it.id })
        assertTrue(twoStories.isEmpty())
        assertTrue(twoPromos.isEmpty())
        assertTrue(twoLives.isEmpty())

        // Account Three sees ONLY s_three, 0 posts, 0 promotions, 0 live sessions
        val threePosts = posts.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, "prof_three") }
        val threeStories = stories.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, "prof_three") }
        assertTrue(threePosts.isEmpty())
        assertEquals(listOf("s_three"), threeStories.map { it.id })
    }

    @Test
    fun snapshotToSlot_preservesFullPrimaryAccountStateAcrossSwitches() {
        val primaryProfile = PlayerProfile(
            userId = "uid1",
            activeProfileId = "primary",
            username = "creator_one",
            displayName = "Account One",
            followerCount = 1_000_000L,
            followingCount = 2L,
            followingIds = listOf("celeb_1", "celeb_2"),
            highlights = listOf("hl_travel"),
            verifiedBadge = true,
            creatorBadgeTier = "GLOBAL_ICON",
            totalReelViews = 500_000L,
            growthHistory = listOf(1000L, 1_000_000L)
        )

        val snap = ProfileIsolationEngine.snapshotToSlot(
            profile = primaryProfile,
            ownerUid = "uid1",
            slotId = "primary",
            isPrimary = true
        )

        assertEquals(1_000_000L, snap.followerCount)
        assertEquals(listOf("celeb_1", "celeb_2"), snap.followingIds)
        assertEquals(listOf("hl_travel"), snap.highlights)
        assertTrue(snap.verifiedBadge)
        assertEquals("GLOBAL_ICON", snap.creatorBadgeTier)
        assertEquals(500_000L, snap.totalReelViews)
    }

    @Test
    fun safeMigrationPlanner_preservesAmbiguousRecordsWithoutArbitraryReassignment() {
        val profiles = listOf(
            ProfileIsolationEngine.createFreshProfileSlot(
                profileId = "prof_two",
                ownerUid = "uid1",
                username = "creator_two",
                displayName = "Account Two",
                bio = "Bio",
                category = "Tech",
                nowMs = 5_000L
            )
        )
        val records = listOf(
            LegacyRecordInput(id = "r1", collection = "posts", existingProfileId = "prof_two", createdAtEpochMs = 6_000L),
            LegacyRecordInput(id = "r2", collection = "posts", existingProfileId = "", createdAtEpochMs = 1_000L),
            LegacyRecordInput(id = "r3", collection = "stories", existingProfileId = "", createdAtEpochMs = 7_000L)
        )

        val report = ProfileIsolationEngine.buildSafeMigrationPlan(records, profiles)
        assertEquals(1, report.alreadyScopedCount)
        assertEquals(1, report.assignedToPrimaryCount)
        assertEquals(1, report.ambiguousCount)

        val ambiguous = report.entries.first { it.id == "r3" }
        assertEquals(MigrationResolution.AMBIGUOUS_PRESERVED, ambiguous.resolution)
        assertNull(ambiguous.targetProfileId)
    }
}
