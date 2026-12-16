package com.example.engine

import com.example.model.CreatorProfileSlot
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile

/**
 * Priority 1 (Stage 2): Strict Multi-Account Isolation & Safe Legacy Migration Engine.
 *
 * Separates Authentication Identity (`uid` / Gmail) from Social Profile (`profileId`).
 * Ensures every new social profile starts with zero followers, zero posts/reels/stories,
 * zero likes/views, zero promotions, zero live sessions, and zero inherited verification.
 */
object ProfileIsolationEngine {

    const val PRIMARY_PROFILE_ID = "primary"

    fun normalizeProfileId(rawProfileId: String?): String =
        rawProfileId?.trim()?.ifBlank { PRIMARY_PROFILE_ID } ?: PRIMARY_PROFILE_ID

    /**
     * Determines whether a record tagged with [recordProfileId] is visible under [activeProfileId].
     * - Under the original `"primary"` profile: legacy untagged records (`""`) or `"primary"` are visible.
     * - Under any secondary profile (`prof_...`): ONLY records explicitly tagged with that exact `profileId`
     *   are visible — preventing any cross-account leakage or inheritance.
     */
    fun belongsToActiveProfile(recordProfileId: String?, activeProfileId: String?): Boolean {
        val active = normalizeProfileId(activeProfileId)
        val record = recordProfileId?.trim().orEmpty()
        return if (active == PRIMARY_PROFILE_ID) {
            record.isEmpty() || record == PRIMARY_PROFILE_ID
        } else {
            record == active
        }
    }

    /**
     * Creates a completely clean, zero-inheritance [CreatorProfileSlot] for a newly added social account
     * under the same authenticated Gmail/Firebase UID.
     */
    fun createFreshProfileSlot(
        profileId: String,
        ownerUid: String,
        username: String,
        displayName: String,
        bio: String,
        category: String,
        nowMs: Long = System.currentTimeMillis()
    ): CreatorProfileSlot {
        val cleanHandle = username.trim().lowercase().replace(Regex("[^a-z0-9._]"), "").take(30)
            .ifBlank { "creator_${nowMs % 10000}" }
        return CreatorProfileSlot(
            id = profileId.ifBlank { "prof_$nowMs" },
            userId = ownerUid,
            username = cleanHandle,
            displayName = displayName.trim().take(50).ifBlank { "New Creator" },
            bio = bio.trim().take(200).ifBlank { "Starting my creator story on FameGram." },
            category = category.trim().take(40).ifBlank { "Digital Creator" },
            avatarPreset = "curated_cinematic_alpine_lake",
            coverBannerPreset = "curated_sunset_dunes",
            profileTheme = "SUNSET",
            profileLayout = "GRID",
            privateAccount = false,
            interests = emptyList(),
            contentPreferences = emptyList(),
            followerCount = 0L,
            followingCount = 0L,
            coins = 0L,
            reputation = 10L,
            totalLikes = 0L,
            totalComments = 0L,
            totalShares = 0L,
            totalReach = 0L,
            verifiedBadge = false,
            creatorBadgeTier = "NONE",
            isPrimary = false,
            purchasedFollowers = 0L,
            totalReelViews = 0L,
            totalStoryViews = 0L,
            totalCoinsEarned = 0L,
            totalCoinsSpent = 0L,
            dailyLoginStreak = 0L,
            lastLoginDayKey = "",
            followingIds = emptyList(),
            closeFriendsIds = emptyList(),
            savedDirectoryPostIds = emptyList(),
            blockedAccountIds = emptyList(),
            restrictedAccountIds = emptyList(),
            reportedContentIds = emptyList(),
            notInterestedIds = emptyList(),
            completedTaskIds = emptyList(),
            unlockedMilestoneIds = emptyList(),
            highlights = emptyList(),
            growthHistory = listOf(0L),
            joinedCommunityIds = emptyList(),
            recentSearches = emptyList(),
            createdAtEpochMs = nowMs
        )
    }

    /**
     * Creates a Celebrity Star Mode [CreatorProfileSlot] linked to a catalog celebrity persona.
     */
    fun createCelebrityProfileSlot(
        profileId: String,
        ownerUid: String,
        persona: DirectoryPersona,
        trialStartedAtEpochMs: Long = 0L,
        nowMs: Long = System.currentTimeMillis()
    ): CreatorProfileSlot {
        val cleanHandle = persona.handle.trim().lowercase().replace(Regex("[^a-z0-9._]"), "").take(30)
            .ifBlank { "star_${nowMs % 10000}" }
        val followers = persona.simulatedFollowers.coerceAtLeast(100_000L)
        val following = persona.simulatedFollowing.coerceAtLeast(10L)
        return CreatorProfileSlot(
            id = profileId.ifBlank { "celeb_${persona.id}_$nowMs" },
            userId = ownerUid,
            username = cleanHandle,
            displayName = persona.name.trim().take(50),
            bio = persona.bio.trim().take(200),
            category = persona.niche.trim().take(40).ifBlank { "Celebrity" },
            avatarPreset = AvatarCatalog.avatarKeyForPersona(persona),
            coverBannerPreset = persona.samplePostMediaKey.ifBlank { "preset_studio" },
            profileTheme = "GOLD",
            profileLayout = "GRID",
            privateAccount = false,
            interests = listOf(persona.niche.ifBlank { "Entertainment" }, "Celebrity"),
            contentPreferences = listOf("Photos", "Reels"),
            followerCount = followers,
            followingCount = following,
            coins = 25_000L,
            reputation = 950L,
            totalLikes = 0L,
            totalComments = 0L,
            totalShares = 0L,
            totalReach = 0L,
            verifiedBadge = true,
            creatorBadgeTier = "GLOBAL_ICON",
            isPrimary = false,
            purchasedFollowers = 0L,
            totalReelViews = 0L,
            totalStoryViews = 0L,
            totalCoinsEarned = 25_000L,
            totalCoinsSpent = 0L,
            dailyLoginStreak = 1L,
            lastLoginDayKey = "",
            followingIds = emptyList(),
            closeFriendsIds = emptyList(),
            savedDirectoryPostIds = emptyList(),
            blockedAccountIds = emptyList(),
            restrictedAccountIds = emptyList(),
            reportedContentIds = emptyList(),
            notInterestedIds = emptyList(),
            completedTaskIds = emptyList(),
            unlockedMilestoneIds = emptyList(),
            highlights = emptyList(),
            growthHistory = listOf(followers),
            joinedCommunityIds = emptyList(),
            recentSearches = emptyList(),
            isCelebrityProfile = true,
            celebrityPersonaId = persona.id,
            celebrityTrialStartedAtEpochMs = trialStartedAtEpochMs.coerceAtLeast(0L),
            createdAtEpochMs = nowMs
        )
    }

    /**
     * Snapshots the full per-profile state from [PlayerProfile] into its [CreatorProfileSlot]
     * before switching accounts, so no social data is lost or leaked.
     */
    fun snapshotToSlot(
        profile: PlayerProfile,
        ownerUid: String,
        slotId: String,
        isPrimary: Boolean
    ): CreatorProfileSlot = CreatorProfileSlot(
        id = slotId,
        userId = ownerUid,
        username = profile.username,
        displayName = profile.displayName,
        bio = profile.bio,
        website = profile.website,
        category = profile.category,
        avatarPreset = profile.avatarPreset,
        coverBannerPreset = profile.coverBannerPreset,
        profileTheme = profile.profileTheme,
        profileLayout = profile.profileLayout,
        privateAccount = profile.privateAccount,
        interests = profile.interests,
        contentPreferences = profile.contentPreferences,
        followerCount = profile.followerCount,
        followingCount = profile.followingCount,
        coins = profile.coins,
        reputation = profile.reputation,
        totalLikes = profile.totalLikes,
        totalComments = profile.totalComments,
        totalShares = profile.totalShares,
        totalReach = profile.totalReach,
        verifiedBadge = profile.verifiedBadge,
        creatorBadgeTier = profile.creatorBadgeTier,
        isPrimary = isPrimary,
        purchasedFollowers = profile.purchasedFollowers,
        totalReelViews = profile.totalReelViews,
        totalStoryViews = profile.totalStoryViews,
        totalCoinsEarned = profile.totalCoinsEarned,
        totalCoinsSpent = profile.totalCoinsSpent,
        dailyLoginStreak = profile.dailyLoginStreak,
        lastLoginDayKey = profile.lastLoginDayKey,
        followingIds = profile.followingIds,
        closeFriendsIds = profile.closeFriendsIds,
        savedDirectoryPostIds = profile.savedDirectoryPostIds,
        blockedAccountIds = profile.blockedAccountIds,
        restrictedAccountIds = profile.restrictedAccountIds,
        reportedContentIds = profile.reportedContentIds,
        notInterestedIds = profile.notInterestedIds,
        completedTaskIds = profile.completedTaskIds,
        unlockedMilestoneIds = profile.unlockedMilestoneIds,
        highlights = profile.highlights,
        growthHistory = profile.growthHistory,
        joinedCommunityIds = profile.joinedCommunityIds,
        recentSearches = profile.recentSearches,
        bioCommunityId = profile.bioCommunityId,
        bioCommunityName = profile.bioCommunityName,
        equippedProfileFrameId = profile.equippedProfileFrameId,
        preferredProfileFrameId = profile.preferredProfileFrameId,
        profileFrameColor = profile.profileFrameColor,
        profileFrameAnimationSpeed = profile.profileFrameAnimationSpeed,
        profileFrameAnimationIntensity = profile.profileFrameAnimationIntensity,
        profileFrameUpdatedAt = profile.profileFrameUpdatedAt,
        isCelebrityProfile = profile.isCelebrityProfile,
        celebrityPersonaId = profile.celebrityPersonaId,
        celebrityTrialStartedAtEpochMs = profile.celebrityTrialStartedAtEpochMs
    )

    data class LegacyRecordInput(
        val id: String,
        val collection: String,
        val existingProfileId: String,
        val createdAtEpochMs: Long
    )

    enum class MigrationResolution {
        ALREADY_SCOPED,
        ASSIGNED_TO_PRIMARY,
        AMBIGUOUS_PRESERVED
    }

    data class MigrationEntry(
        val id: String,
        val collection: String,
        val resolution: MigrationResolution,
        val targetProfileId: String?
    )

    data class ProfileMigrationReport(
        val alreadyScopedCount: Int,
        val assignedToPrimaryCount: Int,
        val ambiguousCount: Int,
        val entries: List<MigrationEntry>
    )

    /**
     * Non-destructive migration planner (Stage 2.4):
     * - Already-tagged records keep their `profileId`.
     * - Untagged records created BEFORE any secondary profile existed are safely assigned to `"primary"`.
     * - Untagged records created AFTER a secondary profile existed are preserved and flagged `AMBIGUOUS_PRESERVED`
     *   rather than randomly reassigned or deleted.
     */
    fun buildSafeMigrationPlan(
        records: List<LegacyRecordInput>,
        profiles: List<CreatorProfileSlot>
    ): ProfileMigrationReport {
        val earliestSecondaryCreatedMs = profiles
            .filter { !it.isPrimary && it.id != PRIMARY_PROFILE_ID && it.createdAtEpochMs > 0L }
            .minOfOrNull { it.createdAtEpochMs }

        val entries = records.map { rec ->
            val cleanPid = rec.existingProfileId.trim()
            when {
                cleanPid.isNotEmpty() -> MigrationEntry(
                    id = rec.id,
                    collection = rec.collection,
                    resolution = MigrationResolution.ALREADY_SCOPED,
                    targetProfileId = cleanPid
                )
                earliestSecondaryCreatedMs == null ||
                    (rec.createdAtEpochMs in 1L until earliestSecondaryCreatedMs) -> MigrationEntry(
                    id = rec.id,
                    collection = rec.collection,
                    resolution = MigrationResolution.ASSIGNED_TO_PRIMARY,
                    targetProfileId = PRIMARY_PROFILE_ID
                )
                else -> MigrationEntry(
                    id = rec.id,
                    collection = rec.collection,
                    resolution = MigrationResolution.AMBIGUOUS_PRESERVED,
                    targetProfileId = null
                )
            }
        }

        return ProfileMigrationReport(
            alreadyScopedCount = entries.count { it.resolution == MigrationResolution.ALREADY_SCOPED },
            assignedToPrimaryCount = entries.count { it.resolution == MigrationResolution.ASSIGNED_TO_PRIMARY },
            ambiguousCount = entries.count { it.resolution == MigrationResolution.AMBIGUOUS_PRESERVED },
            entries = entries
        )
    }
}
