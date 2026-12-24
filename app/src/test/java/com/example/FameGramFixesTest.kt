package com.example

import com.example.engine.CollaboratorAccessEngine
import com.example.engine.ReelsCatalog
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.PlayerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FameGramFixesTest {

    @Test
    fun bundledRawResForAlwaysResolvesValidOfflineReelResource() {
        val travelRes = ReelsCatalog.bundledRawResFor("scene_01_escape")
        val fashionRes = ReelsCatalog.bundledRawResFor("curated_fashion_runway")
        val carRes = ReelsCatalog.bundledRawResFor("https://example.com/subaru_joyride.mp4")
        val fallbackRes = ReelsCatalog.bundledRawResFor("")

        assertTrue(travelRes != 0)
        assertTrue(fashionRes != 0)
        assertTrue(carRes != 0)
        assertTrue(fallbackRes != 0)
        assertEquals(R.raw.reel_sample_2, travelRes)
        assertEquals(R.raw.reel_sample_3, fashionRes)
        assertEquals(R.raw.reel_sample_4, carRes)
    }

    @Test
    fun resolvePlayableVideoSourceShortCircuitsSampleBucketUrls() {
        val sampleCommon = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
        val sampleStorage = "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4"
        val userLocalFile = "file:///data/user/0/com.example/files/clip.mp4"
        val customHttps = "https://cdn.example.org/videos/custom.mp4"

        assertTrue(ReelsCatalog.isUnreliableRemoteSampleUrl(sampleCommon))
        assertTrue(ReelsCatalog.isUnreliableRemoteSampleUrl(sampleStorage))
        assertFalse(ReelsCatalog.isUnreliableRemoteSampleUrl(userLocalFile))
        assertFalse(ReelsCatalog.isUnreliableRemoteSampleUrl(customHttps))

        assertTrue(ReelsCatalog.resolvePlayableVideoSource(sampleCommon, "preset_studio").startsWith("raw://"))
        assertTrue(ReelsCatalog.resolvePlayableVideoSource(sampleStorage, "preset_lifestyle").startsWith("raw://"))
        assertTrue(ReelsCatalog.resolvePlayableVideoSource("", "preset_travel").startsWith("raw://"))
        assertEquals(userLocalFile, ReelsCatalog.resolvePlayableVideoSource(userLocalFile, "preset_studio"))
        assertEquals(customHttps, ReelsCatalog.resolvePlayableVideoSource(customHttps, "preset_studio"))
    }

    @Test
    fun collabIdFormattingAndSiblingTargetResolutionWorkAcrossProfiles() {
        assertEquals("FG-PRIMARY", CollaboratorAccessEngine.collabIdFor("primary"))
        assertEquals("FG-PRIMARY", CollaboratorAccessEngine.collabIdFor(""))
        assertEquals("FG-STUDIO", CollaboratorAccessEngine.collabIdFor("prof_studio"))

        val primarySlot = CreatorProfileSlot(
            id = "primary",
            username = "ishwer.main",
            displayName = "Ishwer"
        )
        val altSlot = CreatorProfileSlot(
            id = "prof_alt01",
            username = "ishwer.films",
            displayName = "Ishwer Films"
        )
        val slots = listOf(primarySlot, altSlot)
        val altCollabId = CollaboratorAccessEngine.collabIdFor("prof_alt01")

        // Matches by Collab ID, slot ID, and @username
        assertEquals(altSlot, CollaboratorAccessEngine.resolveSiblingTarget(altCollabId, "primary", slots))
        assertEquals(altSlot, CollaboratorAccessEngine.resolveSiblingTarget("prof_alt01", "primary", slots))
        assertEquals(altSlot, CollaboratorAccessEngine.resolveSiblingTarget("@ishwer.films", "primary", slots))

        // Never matches the active profile itself
        assertNull(CollaboratorAccessEngine.resolveSiblingTarget("FG-PRIMARY", "primary", slots))
        assertNull(CollaboratorAccessEngine.resolveSiblingTarget("ishwer.main", "primary", slots))
    }

    @Test
    fun collabTargetGuardAllowsSiblingProfilesAndBlocksUnownedCelebrities() {
        val primaryProfile = PlayerProfile(
            userId = "uid_1",
            activeProfileId = "primary",
            username = "ishwer.main",
            subscriptionTier = "FREE"
        )
        val altSlot = CreatorProfileSlot(
            id = "prof_music9",
            username = "ishwer.beats",
            displayName = "Ishwer Beats"
        )
        val ownedSlots = listOf(
            CreatorProfileSlot(id = "primary", username = "ishwer.main", displayName = "Ishwer"),
            altSlot
        )

        // Owned sibling Collab ID & non-celebrity creator handles are allowed
        val siblingCollabId = CollaboratorAccessEngine.collabIdFor(altSlot.id)
        assertTrue(
            CollaboratorAccessEngine.canInviteCollabTarget(
                inviterProfile = primaryProfile,
                targetHandleOrId = siblingCollabId,
                targetDisplayName = altSlot.displayName,
                ownedSlots = ownedSlots
            )
        )
        assertTrue(
            CollaboratorAccessEngine.canInviteCollabTarget(
                inviterProfile = primaryProfile,
                targetHandleOrId = "FG-FRIEND1",
                targetDisplayName = "Creator Friend",
                ownedSlots = ownedSlots
            )
        )

        // Unowned real-world celebrities cannot be invited as collaborators
        assertFalse(
            CollaboratorAccessEngine.canInviteCollabTarget(
                inviterProfile = primaryProfile,
                targetHandleOrId = "cristiano",
                targetDisplayName = "Cristiano Ronaldo",
                ownedSlots = ownedSlots
            )
        )
        assertFalse(
            CollaboratorAccessEngine.canInviteCollabTarget(
                inviterProfile = primaryProfile,
                targetHandleOrId = "leomessi",
                targetDisplayName = "Leo Messi",
                ownedSlots = ownedSlots
            )
        )
        assertFalse(
            CollaboratorAccessEngine.canInviteCollabTarget(
                inviterProfile = primaryProfile,
                targetHandleOrId = "aliabhatt",
                targetDisplayName = "Alia Bhatt",
                ownedSlots = ownedSlots
            )
        )
    }

    @Test
    fun collaborativePostDisplayRequiresAcceptedStatusAndNonCelebrityHandle() {
        val pendingPost = CreatorPost(
            id = "post_1",
            authorHandle = "ishwer.main",
            collaboratorHandle = "ishwer.beats",
            collaboratorStatus = "PENDING"
        )
        assertFalse(CollaboratorAccessEngine.shouldDisplayAsCollaborativePost(pendingPost))

        val acceptedPost = pendingPost.copy(collaboratorStatus = "ACCEPTED")
        assertTrue(CollaboratorAccessEngine.shouldDisplayAsCollaborativePost(acceptedPost))
        assertEquals(
            "@ishwer.main × @ishwer.beats",
            CollaboratorAccessEngine.formatCollaborativeHandles("ishwer.main", "ishwer.beats")
        )

        val blockedCelebPost = acceptedPost.copy(collaboratorHandle = "cristiano")
        assertFalse(CollaboratorAccessEngine.shouldDisplayAsCollaborativePost(blockedCelebPost))
        assertNotNull(blockedCelebPost.id)
    }
}
