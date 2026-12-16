package com.example.engine

import com.example.model.AiCharacter
import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import kotlin.math.abs
import kotlin.math.ln1p
import kotlin.math.min

/**
 * Canonical 3-page horizontal feed navigation model for FameGram:
 * For You (0) -> Following (1) -> Messages & Communities Hub (2).
 */
enum class FeedSectionPage(val index: Int, val label: String) {
    FOR_YOU(0, "For You"),
    FOLLOWING(1, "Following"),
    MESSAGES_HUB(2, "Messages");

    companion object {
        const val PAGE_COUNT = 3
        val INITIAL_PAGE = FOR_YOU

        fun fromIndex(index: Int): FeedSectionPage =
            entries.firstOrNull { it.index == index.coerceIn(0, PAGE_COUNT - 1) } ?: FOR_YOU

        fun swipeLeftNext(currentIndex: Int): Int =
            (currentIndex + 1).coerceAtMost(MESSAGES_HUB.index)

        fun swipeRightPrevious(currentIndex: Int): Int =
            (currentIndex - 1).coerceAtLeast(FOR_YOU.index)
    }
}

/**
 * Helper for mixed Photo + Video carousel slides inside `CreatorPost.mediaKeys` (up to 10 items).
 * Encodes video slides as `"video:::<videoPath>|thumb:::<thumbPath>"` while photo slides stay
 * plain file paths or preset keys, ensuring full backwards compatibility with Firestore rules.
 */
object MixedMediaCarouselHelper {
    private const val VIDEO_PREFIX = "video:::"
    private const val THUMB_SEP = "|thumb:::"

    data class CarouselMediaSlide(
        val isVideo: Boolean,
        val mediaKey: String,
        val videoUrl: String,
        val thumbnailKey: String
    )

    fun encodeVideoSlide(videoPathOrUrl: String, thumbKey: String = ""): String {
        val cleanVideo = videoPathOrUrl.trim()
        val cleanThumb = thumbKey.trim()
        return if (cleanThumb.isNotBlank()) {
            "$VIDEO_PREFIX$cleanVideo$THUMB_SEP$cleanThumb"
        } else {
            "$VIDEO_PREFIX$cleanVideo"
        }
    }

    fun isEncodedVideoSlide(raw: String): Boolean = raw.trim().startsWith(VIDEO_PREFIX)

    fun parseSlide(raw: String, fallbackPreset: String = "preset_lifestyle"): CarouselMediaSlide {
        val clean = raw.trim()
        if (!clean.startsWith(VIDEO_PREFIX)) {
            return CarouselMediaSlide(
                isVideo = false,
                mediaKey = clean.ifBlank { fallbackPreset },
                videoUrl = "",
                thumbnailKey = clean.ifBlank { fallbackPreset }
            )
        }
        val body = clean.removePrefix(VIDEO_PREFIX)
        val parts = body.split(THUMB_SEP, limit = 2)
        val videoPart = parts.getOrNull(0)?.trim().orEmpty()
        val thumbPart = parts.getOrNull(1)?.trim().orEmpty().ifBlank { fallbackPreset }
        return CarouselMediaSlide(
            isVideo = true,
            mediaKey = thumbPart,
            videoUrl = videoPart,
            thumbnailKey = thumbPart
        )
    }

    fun parseSlides(post: CreatorPost): List<CarouselMediaSlide> {
        val rawEntries = post.mediaKeys.filter { it.isNotBlank() }
        if (rawEntries.isNotEmpty()) {
            return rawEntries.take(10).map { entry ->
                parseSlide(entry, fallbackPreset = post.mediaKey.ifBlank { "preset_lifestyle" })
            }
        }
        val isSingleVideo = post.mediaType == "VIDEO" || post.mediaType == "REEL" || post.videoUrl.isNotBlank()
        return listOf(
            CarouselMediaSlide(
                isVideo = isSingleVideo,
                mediaKey = post.mediaKey.ifBlank { "preset_lifestyle" },
                videoUrl = post.videoUrl,
                thumbnailKey = post.mediaKey.ifBlank { "preset_lifestyle" }
            )
        )
    }
}

/**
 * Pure media & publishing validation helper used before Firestore writes.
 * Fixes the root cause where Photo posts submitted `mediaType = "IMAGE"` while
 * Firestore rules require `PHOTO`, `VIDEO`, or `REEL`, supports mixed photo+video carousels,
 * and validates 1-month (30-day) scheduled publish timestamps.
 */
object MediaValidationEngine {
    const val MAX_PHOTO_BYTES: Long = 25L * 1024L * 1024L // 25 MB
    const val MAX_VIDEO_BYTES: Long = 150L * 1024L * 1024L // 150 MB
    const val MIN_SCHEDULE_LEAD_MS: Long = 5L * 60L * 1000L // 5 minutes
    const val MAX_SCHEDULE_WINDOW_MS: Long = 30L * 24L * 60L * 60L * 1000L // 30 days (1 month)

    sealed interface ValidationResult {
        data class Valid(
            val normalizedMediaType: String,
            val primaryMediaKey: String,
            val mediaKeys: List<String>,
            val videoUrl: String
        ) : ValidationResult

        data class Invalid(val reason: String, val errorCode: String) : ValidationResult
    }

    fun validateScheduleEpochMs(scheduledEpochMs: Long, nowMs: Long = System.currentTimeMillis()): String? {
        if (scheduledEpochMs <= 0L) return null
        if (scheduledEpochMs < nowMs + MIN_SCHEDULE_LEAD_MS) {
            return "Choose a scheduled date & time at least 5 minutes in the future."
        }
        if (scheduledEpochMs > nowMs + MAX_SCHEDULE_WINDOW_MS + 60_000L) {
            return "Scheduled posts can be queued up to 30 days (1 month) ahead."
        }
        return null
    }

    fun normalizeMediaType(rawType: String): String = when (rawType.trim().uppercase()) {
        "IMAGE", "PHOTO", "CAROUSEL", "SCHEDULE", "SCHEDULED" -> "PHOTO"
        "VIDEO" -> "VIDEO"
        "REEL" -> "REEL"
        else -> "PHOTO"
    }

    fun isDurableMediaReference(ref: String): Boolean {
        val clean = ref.trim()
        if (clean.isBlank()) return false
        if (MixedMediaCarouselHelper.isEncodedVideoSlide(clean)) {
            val slide = MixedMediaCarouselHelper.parseSlide(clean)
            return slide.videoUrl.isNotBlank() && isDurableMediaReference(slide.videoUrl)
        }
        if (clean.startsWith("content://")) return false
        return clean.startsWith("file://") ||
            clean.startsWith("/") ||
            clean.startsWith("https://") ||
            clean.startsWith("http://") ||
            clean.startsWith("avatar_") ||
            clean.startsWith("curated_") ||
            clean.startsWith("preset_")
    }

    fun validatePostPublish(
        rawMediaType: String,
        mediaKey: String,
        mediaKeys: List<String>,
        videoUrl: String,
        isAuthenticated: Boolean = true,
        isNetworkAvailable: Boolean = true,
        mediaFileBytes: Long? = null
    ): ValidationResult {
        if (!isAuthenticated) {
            return ValidationResult.Invalid("Please sign in to publish content.", "AUTH_REQUIRED")
        }
        if (!isNetworkAvailable) {
            return ValidationResult.Invalid("No internet connection. Reconnect and tap Retry.", "NETWORK_UNAVAILABLE")
        }

        val normalizedType = normalizeMediaType(rawMediaType)
        val hasMixedVideoSlide = mediaKeys.any { MixedMediaCarouselHelper.isEncodedVideoSlide(it) }
        val isVideo = normalizedType == "VIDEO" || normalizedType == "REEL"

        if (mediaFileBytes != null) {
            if (mediaFileBytes <= 0L) {
                return ValidationResult.Invalid("Selected media file is empty or unreadable.", "UNSUPPORTED_MEDIA")
            }
            val limit = if (isVideo || hasMixedVideoSlide) MAX_VIDEO_BYTES else MAX_PHOTO_BYTES
            if (mediaFileBytes > limit) {
                val mb = limit / (1024L * 1024L)
                return ValidationResult.Invalid("Selected file exceeds the ${mb}MB limit.", "FILE_TOO_LARGE")
            }
        }

        val cleanPrimary = mediaKey.trim().ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY }
        if (!isDurableMediaReference(cleanPrimary)) {
            return ValidationResult.Invalid(
                "Could not save selected image to app storage. Please pick the image again or retry.",
                "STORAGE_COPY_FAILED"
            )
        }

        val cleanList = mediaKeys
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .ifEmpty { listOf(cleanPrimary) }
            .take(10)

        if (cleanList.any { !isDurableMediaReference(it) }) {
            return ValidationResult.Invalid(
                "One or more selected media items could not be saved safely. Tap Retry or re-select.",
                "STORAGE_COPY_FAILED"
            )
        }

        val firstSlideVideo = cleanList
            .firstOrNull { MixedMediaCarouselHelper.isEncodedVideoSlide(it) }
            ?.let { MixedMediaCarouselHelper.parseSlide(it).videoUrl }
            .orEmpty()

        val cleanVideo = if (isVideo) {
            val resolved = videoUrl.trim().ifBlank { firstSlideVideo }.ifBlank { ReelsCatalog.defaultVideoForPreset(cleanPrimary) }
            if (!isDurableMediaReference(resolved)) {
                return ValidationResult.Invalid(
                    "Could not prepare the selected video for playback. Tap Retry or pick another clip.",
                    "VIDEO_STORAGE_FAILED"
                )
            }
            resolved
        } else {
            firstSlideVideo
        }

        return ValidationResult.Valid(
            normalizedMediaType = normalizedType,
            primaryMediaKey = cleanPrimary,
            mediaKeys = cleanList,
            videoUrl = cleanVideo
        )
    }

    fun humanReadablePublishError(error: Throwable?): String {
        val msg = error?.message.orEmpty()
        val lower = msg.lowercase()
        return when {
            lower.contains("permission_denied") || lower.contains("permission denied") ->
                "Publish permission error. Please ensure you're signed in and tap Retry."
            lower.contains("unauthenticated") || lower.contains("sign in") ->
                "Authentication expired. Sign in again to publish."
            lower.contains("unavailable") || lower.contains("network") || lower.contains("unable to resolve host") || lower.contains("timeout") ->
                "Network unavailable or timed out. Your draft is saved—tap Retry."
            lower.contains("too large") || lower.contains("quota") ->
                "Media file is too large or quota reached. Try a smaller file."
            msg.isNotBlank() -> msg.take(160)
            else -> "Couldn't publish post right now. Your draft is safe—tap Retry."
        }
    }
}

/**
 * Deterministic ordered Story tray & viewer sequence builder (Phases 7 & 8).
 * Guarantees:
 * - Normal Story tray contains ONLY the active profile's Story + followed creators' Stories.
 * - Never inserts random unfollowed AI accounts into the Story tray.
 * - Viewing your own Story advances smoothly to the next followed creator's Story instead
 *   of returning prematurely to the feed.
 */
object StorySequenceEngine {

    data class OrderedStoryAccount(
        val accountKey: String,
        val isOwner: Boolean,
        val persona: DirectoryPersona?,
        val handle: String,
        val displayName: String,
        val avatarMediaKey: String?,
        val avatarColorHex: String,
        val initials: String,
        val verified: Boolean,
        val isFollowed: Boolean
    )

    fun eligibleActiveOwnStories(
        stories: List<CreatorStory>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<CreatorStory> = stories.filter { s ->
        !s.archived && (s.expiresAtEpochMs == 0L || s.expiresAtEpochMs > nowEpochMs)
    }

    /**
     * Returns ONLY followed creators eligible for the Story tray (excluding blocked accounts).
     * Never injects random unfollowed celebrities or strangers.
     */
    fun followedStoryPersonas(
        profile: PlayerProfile,
        allPersonas: List<DirectoryPersona>,
        aiCharacters: List<AiCharacter> = emptyList(),
        followedAiIds: Set<String> = emptySet()
    ): List<DirectoryPersona> {
        val blocked = profile.blockedAccountIds.toSet()
        val followedIds = profile.followingIds.toSet() + followedAiIds

        val fromDirectory = allPersonas.filter { p ->
            p.id !in blocked && p.id in followedIds
        }
        val directoryIds = fromDirectory.map { it.id }.toSet()

        val fromAiWorld = aiCharacters
            .filter { ch ->
                ch.status == "ACTIVE" &&
                    ch.characterId !in blocked &&
                    ch.characterId in followedIds &&
                    ch.characterId !in directoryIds
            }
            .map { it.toDirectoryPersona() }

        return (fromDirectory + fromAiWorld)
            .distinctBy { it.id }
    }

    /**
     * Builds the stable ordered list of Story accounts for the viewer:
     * 1) Active profile's own Story (when active stories exist)
     * 2) Followed creators' Stories
     * 3) Explicit target creator (only if opened directly from Profile/Explore while unfollowed)
     */
    fun buildViewerSequence(
        profile: PlayerProfile,
        activeOwnStories: List<CreatorStory>,
        allPersonas: List<DirectoryPersona>,
        aiCharacters: List<AiCharacter> = emptyList(),
        followedAiIds: Set<String> = emptySet(),
        explicitTargetPersona: DirectoryPersona? = null
    ): List<OrderedStoryAccount> {
        val result = mutableListOf<OrderedStoryAccount>()
        if (activeOwnStories.isNotEmpty()) {
            result.add(
                OrderedStoryAccount(
                    accountKey = "owner_${ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)}",
                    isOwner = true,
                    persona = null,
                    handle = profile.username,
                    displayName = profile.displayName.ifBlank { profile.username },
                    avatarMediaKey = profile.avatarPreset.ifBlank { null },
                    avatarColorHex = "#E8A23B",
                    initials = profile.displayName.take(2).ifBlank { "FG" }.uppercase(),
                    verified = profile.verifiedBadge,
                    isFollowed = true
                )
            )
        }

        val followed = followedStoryPersonas(profile, allPersonas, aiCharacters, followedAiIds)
        val addedIds = mutableSetOf<String>()
        followed.forEach { p ->
            if (addedIds.add(p.id)) {
                result.add(
                    OrderedStoryAccount(
                        accountKey = p.id,
                        isOwner = false,
                        persona = p,
                        handle = p.handle,
                        displayName = p.name,
                        avatarMediaKey = p.samplePostMediaKey.ifBlank { null },
                        avatarColorHex = p.avatarColorHex,
                        initials = p.initials,
                        verified = p.verifiedSimulated,
                        isFollowed = true
                    )
                )
            }
        }

        if (explicitTargetPersona != null &&
            explicitTargetPersona.id !in profile.blockedAccountIds &&
            addedIds.add(explicitTargetPersona.id)
        ) {
            result.add(
                OrderedStoryAccount(
                    accountKey = explicitTargetPersona.id,
                    isOwner = false,
                    persona = explicitTargetPersona,
                    handle = explicitTargetPersona.handle,
                    displayName = explicitTargetPersona.name,
                    avatarMediaKey = explicitTargetPersona.samplePostMediaKey.ifBlank { null },
                    avatarColorHex = explicitTargetPersona.avatarColorHex,
                    initials = explicitTargetPersona.initials,
                    verified = explicitTargetPersona.verifiedSimulated,
                    isFollowed = explicitTargetPersona.id in profile.followingIds
                )
            )
        }

        return result
    }
}

/**
 * Multi-signal Creator Recommendation Engine (Phase 8).
 * Ranks recommended creators using profile completeness, niche & interest overlap,
 * engagement quality, recent activity, creator badge status, logarithmic follower signal,
 * and explicit user feedback (never follower count alone, never fabricated stats).
 */
object CreatorRecommendationEngine {

    data class RecommendedCreator(
        val persona: DirectoryPersona,
        val score: Double,
        val reason: String,
        val isFollowing: Boolean,
        val isAiSimulated: Boolean = true
    )

    fun rankRecommendedCreators(
        profile: PlayerProfile,
        personas: List<DirectoryPersona>,
        aiCharacters: List<AiCharacter> = emptyList(),
        excludeFollowed: Boolean = true,
        limit: Int = 12
    ): List<RecommendedCreator> {
        val blocked = profile.blockedAccountIds.toSet()
        val notInterested = profile.notInterestedIds.toSet()
        val followed = profile.followingIds.toSet()
        val userSignals = (profile.interests + profile.contentPreferences + listOf(profile.category))
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()

        val aiPersonas = aiCharacters
            .filter { it.status == "ACTIVE" }
            .map { it.toDirectoryPersona() }
        val pool = (aiPersonas + personas)
            .distinctBy { it.id }
            .filter { p ->
                p.id !in blocked &&
                    p.id !in notInterested &&
                    (!excludeFollowed || p.id !in followed)
            }

        return pool.map { p ->
            var score = 0.0
            var primaryReason = "Active ${p.niche} creator"

            // 1. Profile completeness (bio + media + interests + communication style)
            var completeness = 0.0
            if (p.bio.trim().length >= 12) completeness += 8.0
            if (p.samplePostMediaKey.isNotBlank()) completeness += 6.0
            if (p.interests.isNotEmpty()) completeness += 5.0
            if (p.samplePostCaption.isNotBlank() || p.openerMessage.isNotBlank()) completeness += 5.0
            score += completeness

            // 2. Shared niche & interest overlap
            val creatorTokens = (p.interests + listOf(p.niche, p.category))
                .map { it.trim().lowercase() }
                .filter { it.isNotBlank() }
            val matchedInterest = userSignals.firstOrNull { sig ->
                creatorTokens.any { tok -> tok.contains(sig) || sig.contains(tok) }
            }
            if (matchedInterest != null) {
                score += 34.0
                primaryReason = "Matches your ${matchedInterest.replaceFirstChar { it.uppercase() }} interest"
            }

            // 3. Engagement quality (likes-to-follower ratio, capped so small high-engagement creators shine)
            val engQuality = if (p.simulatedFollowers > 0L) {
                ((p.samplePostLikes.toDouble() / p.simulatedFollowers.toDouble()) * 100.0).coerceIn(0.5, 18.0)
            } else {
                6.0
            }
            score += engQuality * 1.6

            // 4. Logarithmic follower weight (strictly secondary, never sole ranking driver)
            score += ln1p(p.simulatedFollowers.coerceAtLeast(0L).toDouble()) * 0.9

            // 5. Verified / established creator bonus
            if (p.verifiedSimulated) score += 6.0

            // 6. Recent activity bonus (AI World characters & active creators with sample posts/stories)
            if (p.sampleStoryText.isNotBlank() || p.sampleVideoUrl.isNotBlank()) score += 8.0
            if (p.id.startsWith("ai_")) {
                score += 10.0
                if (matchedInterest == null) primaryReason = "Active AI Creator in ${p.niche}"
            }

            RecommendedCreator(
                persona = p,
                score = score,
                reason = primaryReason,
                isFollowing = p.id in followed,
                isAiSimulated = true
            )
        }
            .sortedByDescending { it.score }
            .take(limit)
    }
}

/**
 * Relevance-driven Community 2.0 Discovery, Multi-Factor Ranking & Plan Limit Engine.
 *
 * Balances:
 * - User interests & creator category overlap
 * - Followed AI characters / hosts
 * - Recent 24h & 7d growth velocity from `CommunityLeagueEngine`
 * - Recent post & poll activity
 * - Community quality (description, rules, verification)
 * - New-community fairness boost so promising small communities get real discovery
 * - Category diversity interleaving so feeds never look repetitive
 */
object CommunityDiscoveryEngine {

    data class RankedCommunity(
        val community: Community,
        val relevanceScore: Double,
        val reason: String,
        val isJoined: Boolean,
        val isOwner: Boolean,
        val growth24h: Long = 0L,
        val isRisingNew: Boolean = false
    )

    fun membershipKey(userId: String, profileId: String): String {
        val normProfile = ProfileIsolationEngine.normalizeProfileId(profileId)
        return "${userId.trim()}__$normProfile"
    }

    fun isProfileMember(community: Community, profile: PlayerProfile): Boolean {
        val key = membershipKey(profile.userId, profile.activeProfileId)
        return community.id in profile.joinedCommunityIds ||
            key in community.memberIds ||
            (ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId) == ProfileIsolationEngine.PRIMARY_PROFILE_ID &&
                profile.userId.isNotBlank() && profile.userId in community.memberIds)
    }

    fun isProfilePendingApproval(community: Community, profile: PlayerProfile): Boolean {
        val key = membershipKey(profile.userId, profile.activeProfileId)
        return key in community.pendingJoinRequestUids
    }

    fun isProfileOwner(community: Community, profile: PlayerProfile): Boolean {
        if (community.isSimulatedSeed) return false
        if (community.ownerUserId != profile.userId) return false
        return ProfileIsolationEngine.belongsToActiveProfile(community.ownerProfileId, profile.activeProfileId)
    }

    fun countOwnedByActiveProfile(communities: List<Community>, profile: PlayerProfile): Int =
        communities.count { isProfileOwner(it, profile) }

    fun rankCommunities(
        communities: List<Community>,
        profile: PlayerProfile,
        followedHandles: Set<String> = emptySet(),
        searchQuery: String = "",
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<RankedCommunity> {
        val q = searchQuery.trim().lowercase()
        val userInterests = (profile.interests + profile.contentPreferences + listOf(profile.category))
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()
        val followedLower = followedHandles.map { it.trim().lowercase() }.toSet()

        val scored = communities
            .filter { c ->
                q.isEmpty() ||
                    c.name.lowercase().contains(q) ||
                    c.description.lowercase().contains(q) ||
                    c.category.lowercase().contains(q) ||
                    c.ownerHandle.lowercase().contains(q) ||
                    c.interestTags.any { it.lowercase().contains(q) }
            }
            .map { c ->
                val joined = isProfileMember(c, profile)
                val owner = isProfileOwner(c, profile)
                val growth24 = CommunityLeagueEngine.computePeriodGrowth(
                    community = c,
                    period = CommunityLeagueEngine.LeaderboardPeriod.HOURS_24,
                    nowEpochMs = nowEpochMs
                )
                val net24 = growth24.netNewMembers.coerceAtLeast(0L)
                val members = c.reconciledMemberCount
                val isRisingNew = members in 10L..3_500L && net24 >= 10L

                var score = 0.0
                var reason = "Active ${c.category} community"

                // 1. Ownership & membership signal
                if (owner) {
                    score += 68.0
                    reason = "Created by @${profile.username}"
                } else if (joined) {
                    score += 22.0
                    reason = "You're a member"
                }

                // 2. Interest & creator niche overlap
                val tagTokens = (c.interestTags + listOf(c.category))
                    .map { it.trim().lowercase() }
                    .filter { it.isNotBlank() }
                val matched = userInterests.firstOrNull { u ->
                    tagTokens.any { t -> t.contains(u) || u.contains(t) } ||
                        c.description.lowercase().contains(u)
                }
                if (matched != null) {
                    score += 44.0
                    if (!owner && !joined) {
                        val pretty = matched.replaceFirstChar { it.uppercase() }
                        reason = if (matched.equals(profile.category, ignoreCase = true)) {
                            "Trending in your $pretty category"
                        } else {
                            "Because you follow $pretty creators"
                        }
                    }
                }

                // 3. Followed creator host boost
                if (c.ownerHandle.lowercase() in followedLower) {
                    score += 28.0
                    if (!owner && !joined) {
                        reason = "Hosted by @${c.ownerHandle} whom you follow"
                    }
                }

                // 4. Recent 24h growth velocity
                if (net24 > 0L) {
                    score += ln1p(net24.toDouble()) * 3.8
                    if (!owner && !joined && matched == null && net24 >= 100L) {
                        reason = "Fast-growing • +$net24 in 24h"
                    }
                }

                // 5. Recent posting & poll activity
                score += ln1p((c.postCount + c.activePollVotesCount / 10L).coerceAtLeast(0L).toDouble()) * 2.1

                // 6. Community completeness & quality
                if (c.description.trim().length >= 25) score += 5.0
                if (c.rulesList.isNotEmpty()) score += 3.0
                if (c.verifiedCommunity) score += 6.0
                if (c.isFeaturedTrending) score += 7.0

                // 7. New-community fairness boost (prevents small promising communities from being buried)
                if (isRisingNew && !owner) {
                    score += 18.0
                    if (!joined && matched == null) {
                        reason = "Rising community in ${c.category}"
                    }
                }

                // 8. Logarithmic size factor (secondary — never lets raw size monopolize)
                score += ln1p(members.coerceAtLeast(0L).toDouble()) * 1.15

                RankedCommunity(
                    community = c,
                    relevanceScore = score,
                    reason = reason,
                    isJoined = joined,
                    isOwner = owner,
                    growth24h = net24,
                    isRisingNew = isRisingNew
                )
            }
            .sortedWith(
                compareByDescending<RankedCommunity> { it.relevanceScore }
                    .thenByDescending { it.growth24h }
                    .thenBy { it.community.id }
            )

        // Category diversity interleaving for non-owned discovery recommendations
        val owned = scored.filter { it.isOwner }
        val pool = scored.filterNot { it.isOwner }.toMutableList()
        val diversified = mutableListOf<RankedCommunity>()
        while (pool.isNotEmpty()) {
            val lastCat = diversified.lastOrNull()?.community?.category
            val nextIdx = pool.indexOfFirst { !it.community.category.equals(lastCat, ignoreCase = true) }
                .takeIf { it >= 0 } ?: 0
            diversified.add(pool.removeAt(nextIdx))
        }
        return owned + diversified
    }
}

/**
 * Active AI Creator Content Publishing & Balanced For You Ranking Engine (Phase 12).
 * Generates varied, personality-consistent, duplicate-free AI creator Image posts,
 * Text posts, and Reels backed exclusively by verified real media assets (never fake URLs).
 */
object AiCreatorPublishingEngine {

    enum class AiPostFormat { PHOTO, TEXT, REEL }

    data class AiPublishedFeedPost(
        val id: String,
        val persona: DirectoryPersona,
        val format: AiPostFormat,
        val mediaKey: String,
        val videoUrl: String,
        val caption: String,
        val hashtags: List<String>,
        val topicKey: String,
        val likesCount: Long,
        val commentsCount: Long,
        val publishedAgeHours: Int,
        val isAiSimulated: Boolean = true,
        val recommendationReason: String = ""
    )

    private data class TopicTemplate(
        val topicKey: String,
        val format: AiPostFormat,
        val mediaKey: String,
        val videoUrl: String,
        val captionBuilder: (DirectoryPersona) -> String,
        val hashtags: List<String>
    )

    private val VERIFIED_PHOTO_KEYS = AvatarCatalog.SCENE_AVATARS.map { it.key }

    /**
     * Generates a scheduled batch of varied, duplicate-checked AI creator posts across
     * Image posts, Text posts, and Reels using each creator's niche, personality, and topic rotation.
     */
    fun generateScheduledAiPosts(
        personas: List<DirectoryPersona>,
        aiCharacters: List<AiCharacter>,
        profile: PlayerProfile,
        refreshSeed: Int,
        alreadyPublishedFingerprints: Set<String> = emptySet(),
        maxPosts: Int = 24
    ): List<AiPublishedFeedPost> {
        val blocked = profile.blockedAccountIds.toSet()
        val notInterested = profile.notInterestedIds.toSet()
        val followedIds = profile.followingIds.toSet()
        val rawCreators = (aiCharacters.filter { it.status == "ACTIVE" }.map { it.toDirectoryPersona() } + personas)
            .distinctBy { it.id }
            .filter { it.id !in blocked && it.id !in notInterested }
        val followedCreators = rawCreators.filter { it.id in followedIds }
        val otherCreators = rawCreators.filter { it.id !in followedIds }
        val rotatedOther = if (otherCreators.isNotEmpty()) {
            val offset = abs(refreshSeed * 5) % otherCreators.size
            if (offset == 0) otherCreators else otherCreators.drop(offset) + otherCreators.take(offset)
        } else {
            emptyList()
        }
        val allCreators = followedCreators + rotatedOther

        val usedFingerprints = alreadyPublishedFingerprints.toMutableSet()
        val results = mutableListOf<AiPublishedFeedPost>()
        val reelPool = ReelsCatalog.DISCOVERY_REELS

        allCreators.forEachIndexed { idx, persona ->
            if (results.size >= maxPosts) return@forEachIndexed
            val scheduleSlot = abs(persona.id.hashCode() + refreshSeed * 7 + idx * 3)
            val format = when (scheduleSlot % 5) {
                0, 1 -> AiPostFormat.PHOTO
                2 -> AiPostFormat.REEL
                3 -> AiPostFormat.TEXT
                else -> AiPostFormat.PHOTO
            }

            val templates = templatesForNiche(persona, reelPool, scheduleSlot)
            val picked = templates.firstOrNull { it.format == format }
                ?: templates[scheduleSlot % templates.size]
            val caption = picked.captionBuilder(persona)
            val moderation = ModerationEngine.evaluateOutgoingMessage(caption, 0L, false)
            if (moderation.isViolation) return@forEachIndexed

            val fingerprint = "${persona.id}|${picked.topicKey}|${caption.lowercase().hashCode()}"
            if (!usedFingerprints.add(fingerprint)) return@forEachIndexed

            val ageHours = (scheduleSlot % 14) + 1
            val baseLikes = when {
                persona.samplePostLikes > 0L -> (persona.samplePostLikes / 12L).coerceIn(140L, 480_000L)
                persona.simulatedFollowers > 0L -> (persona.simulatedFollowers / 18L).coerceIn(85L, 250_000L)
                else -> (180L + (scheduleSlot % 900)).toLong()
            }
            val baseComments = (baseLikes / 28L).coerceIn(8L, 4_200L)

            val resolvedFormat = if (format == AiPostFormat.REEL && picked.videoUrl.isNotBlank()) {
                AiPostFormat.REEL
            } else if (format == AiPostFormat.TEXT) {
                AiPostFormat.TEXT
            } else {
                AiPostFormat.PHOTO
            }
            val resolvedMediaKey = if (resolvedFormat == AiPostFormat.TEXT) {
                ""
            } else {
                picked.mediaKey.takeIf { MediaValidationEngine.isDurableMediaReference(it) }
                    ?: VERIFIED_PHOTO_KEYS[scheduleSlot % VERIFIED_PHOTO_KEYS.size]
            }

            results.add(
                AiPublishedFeedPost(
                    id = "ai_post_${persona.id}_${picked.topicKey}_${refreshSeed % 4}",
                    persona = persona,
                    format = resolvedFormat,
                    mediaKey = resolvedMediaKey,
                    videoUrl = if (resolvedFormat == AiPostFormat.REEL) picked.videoUrl else "",
                    caption = caption,
                    hashtags = picked.hashtags,
                    topicKey = picked.topicKey,
                    likesCount = baseLikes,
                    commentsCount = baseComments,
                    publishedAgeHours = ageHours,
                    isAiSimulated = true
                )
            )
        }

        return results
    }

    /**
     * Generates dedicated AI bot & creator Reels backed by verified streamable MP4 URLs
     * so the Reels tab stays lively with active AI creators alongside curated directory reels.
     */
    fun generateScheduledAiReels(
        personas: List<DirectoryPersona>,
        aiCharacters: List<AiCharacter>,
        profile: PlayerProfile,
        refreshSeed: Int,
        maxReels: Int = 12
    ): List<AiPublishedFeedPost> {
        val blocked = profile.blockedAccountIds.toSet()
        val notInterested = profile.notInterestedIds.toSet()
        val rawCreators = (aiCharacters.filter { it.status == "ACTIVE" }.map { it.toDirectoryPersona() } + personas)
            .distinctBy { it.id }
            .filter { it.id !in blocked && it.id !in notInterested }
        val reelPool = ReelsCatalog.DISCOVERY_REELS
        if (rawCreators.isEmpty() || reelPool.isEmpty()) return emptyList()

        val offset = abs(refreshSeed * 3) % rawCreators.size
        val rotated = rawCreators.drop(offset) + rawCreators.take(offset)
        val results = mutableListOf<AiPublishedFeedPost>()

        rotated.forEachIndexed { idx, persona ->
            if (results.size >= maxReels) return@forEachIndexed
            val seed = abs(persona.id.hashCode() + refreshSeed * 11 + idx * 5)
            val reelTemplate = templatesForNiche(persona, reelPool, seed)
                .firstOrNull { it.format == AiPostFormat.REEL }
                ?: return@forEachIndexed
            val resolvedVideoUrl = reelTemplate.videoUrl.ifBlank {
                reelPool[seed % reelPool.size].videoUrl
            }
            if (resolvedVideoUrl.isBlank()) return@forEachIndexed

            val baseLikes = when {
                persona.samplePostLikes > 0L -> (persona.samplePostLikes / 10L).coerceIn(220L, 520_000L)
                persona.simulatedFollowers > 0L -> (persona.simulatedFollowers / 16L).coerceIn(140L, 280_000L)
                else -> (240L + (seed % 980)).toLong()
            }
            val caption = reelTemplate.captionBuilder(persona)
            val mediaKey = reelTemplate.mediaKey.takeIf { MediaValidationEngine.isDurableMediaReference(it) }
                ?: VERIFIED_PHOTO_KEYS[seed % VERIFIED_PHOTO_KEYS.size]

            results.add(
                AiPublishedFeedPost(
                    id = "ai_reel_${persona.id}_${seed % 97}",
                    persona = persona,
                    format = AiPostFormat.REEL,
                    mediaKey = mediaKey,
                    videoUrl = resolvedVideoUrl,
                    caption = caption,
                    hashtags = reelTemplate.hashtags,
                    topicKey = reelTemplate.topicKey,
                    likesCount = baseLikes,
                    commentsCount = (baseLikes / 24L).coerceIn(12L, 5_400L),
                    publishedAgeHours = (seed % 10) + 1,
                    isAiSimulated = true,
                    recommendationReason = if (persona.id in profile.followingIds) {
                        "Reel from @${persona.handle} you follow"
                    } else {
                        "AI Creator Reel • ${persona.niche}"
                    }
                )
            )
        }
        return results
    }

    /**
     * Balanced For You ranking:
     * Combines interest relevance, follow relationship, freshness, engagement quality,
     * creator diversity (caps consecutive items from the same creator), and unseen boost on refresh.
     */
    fun rankForYouAiPosts(
        posts: List<AiPublishedFeedPost>,
        profile: PlayerProfile,
        seenPostIds: Set<String>,
        refreshSeed: Int,
        followingOnly: Boolean = false
    ): List<AiPublishedFeedPost> {
        val followed = profile.followingIds.toSet()
        val notInterested = profile.notInterestedIds.toSet()
        val userSignals = (profile.interests + profile.contentPreferences + listOf(profile.category))
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()

        val eligible = posts.filter { post ->
            post.id !in notInterested &&
                post.persona.id !in notInterested &&
                (!followingOnly || post.persona.id in followed)
        }

        val scored = eligible.map { post ->
            var score = 0.0
            var reason = "Fresh in ${post.persona.niche}"

            if (post.id !in seenPostIds) score += 36.0
            if (post.persona.id in followed) {
                score += 26.0
                reason = "From @${post.persona.handle} you follow"
            }

            val postTokens = (post.hashtags + post.persona.interests + listOf(post.persona.niche, post.topicKey))
                .map { it.removePrefix("#").lowercase() }
            val matched = userSignals.firstOrNull { u -> postTokens.any { t -> t.contains(u) || u.contains(t) } }
            if (matched != null) {
                score += 32.0
                if (post.persona.id !in followed) {
                    reason = "Matches your ${matched.replaceFirstChar { it.uppercase() }} interest"
                }
            }

            // Freshness decay (newer hours score higher)
            score += (20.0 - post.publishedAgeHours.coerceIn(1, 20)).coerceAtLeast(1.0) * 1.2

            // Engagement quality (normalized logarithmically, not raw follower count)
            score += ln1p(post.likesCount.toDouble()) * 0.9

            // Format variety bonus for playable Reels
            if (post.format == AiPostFormat.REEL) score += 6.0

            // Gentle deterministic rotation on refresh so pull-to-refresh surfaces fresh picks
            score += (abs(post.id.hashCode() + refreshSeed * 19) % 13) * 0.7

            post.copy(recommendationReason = reason) to score
        }.sortedByDescending { it.second }

        // Diversity pass: prevent same creator from appearing back-to-back
        val diversified = mutableListOf<AiPublishedFeedPost>()
        val remaining = scored.map { it.first }.toMutableList()
        while (remaining.isNotEmpty()) {
            val lastCreatorId = diversified.lastOrNull()?.persona?.id
            val nextIdx = remaining.indexOfFirst { it.persona.id != lastCreatorId }.takeIf { it >= 0 } ?: 0
            diversified.add(remaining.removeAt(nextIdx))
        }
        return diversified
    }

    private fun templatesForNiche(
        persona: DirectoryPersona,
        reelPool: List<CuratedVideoReel>,
        seed: Int
    ): List<TopicTemplate> {
        val nicheLower = persona.niche.lowercase()
        val safePhoto = persona.samplePostMediaKey.takeIf { MediaValidationEngine.isDurableMediaReference(it) }
            ?: VERIFIED_PHOTO_KEYS[seed % VERIFIED_PHOTO_KEYS.size]
        val altPhoto = VERIFIED_PHOTO_KEYS[(seed + 2) % VERIFIED_PHOTO_KEYS.size]
        val matchingReel = reelPool.firstOrNull { it.personaId == persona.id }
            ?: reelPool.getOrNull(seed % reelPool.size.coerceAtLeast(1))
        val safeVideoUrl = persona.sampleVideoUrl.ifBlank { matchingReel?.videoUrl.orEmpty() }
        val tagBase = persona.niche.replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "Creator" }

        return listOf(
            TopicTemplate(
                topicKey = "craft_breakdown",
                format = AiPostFormat.PHOTO,
                mediaKey = safePhoto,
                videoUrl = "",
                captionBuilder = { p ->
                    when {
                        nicheLower.contains("tech") || nicheLower.contains("gam") ->
                            "Tweaked the lighting and frame pacing on tonight's build—small polish passes make the biggest difference in viewer retention."
                        nicheLower.contains("photo") || nicheLower.contains("travel") ->
                            "Chased soft late-afternoon light for 40 minutes before capturing this frame. Natural contrast beats heavy filters every time."
                        nicheLower.contains("fit") || nicheLower.contains("sport") ->
                            "Consistent 35-minute sessions beat chaotic 2-hour marathons. Showing up when energy is low is the real edge."
                        nicheLower.contains("music") ->
                            "Layered subtle ambient room tone underneath the main hook today—suddenly the whole chorus breathes."
                        else ->
                            p.samplePostCaption.ifBlank {
                                "Sharing a quick behind-the-scenes frame from today's ${p.niche.lowercase()} studio session."
                            }
                    }
                },
                hashtags = listOf("#$tagBase", "#BehindTheScenes", "#CreatorStudio")
            ),
            TopicTemplate(
                topicKey = "short_reel_cut",
                format = AiPostFormat.REEL,
                mediaKey = altPhoto,
                videoUrl = safeVideoUrl,
                captionBuilder = { p ->
                    "Quick 15-second ${p.niche.lowercase()} reel cut — tested a tighter opening hook in the first 2 seconds. Would you watch part 2?"
                },
                hashtags = listOf("#$tagBase", "#ReelChallenge", "#CreatorGrowth")
            ),
            TopicTemplate(
                topicKey = "creator_note",
                format = AiPostFormat.TEXT,
                mediaKey = "",
                videoUrl = "",
                captionBuilder = { p ->
                    when {
                        nicheLower.contains("tech") || nicheLower.contains("gam") ->
                            "Honest creator note: shipping one clean playable demo teaches more than planning ten perfectionist threads. What are you building this week?"
                        nicheLower.contains("music") ->
                            "Unpopular opinion: a rough voice-memo melody with real emotion always outperforms an over-compressed track. Drop your current favorite chord vibe."
                        nicheLower.contains("fit") || nicheLower.contains("sport") ->
                            "Reminder for every creator grinding late: hydration, daylight, and a 20-minute walk will save your focus more than a third coffee."
                        else ->
                            "Creator check-in from @${p.handle}: what topic in ${p.niche.lowercase()} do you wish more people talked about honestly?"
                    }
                },
                hashtags = listOf("#$tagBase", "#CreatorThoughts", "#FameGram")
            )
        )
    }
}
