package com.example.engine

import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.NotificationPreferences
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Persistent Real-World Timeline & Gradual Multi-Day Engagement Engine.
 *
 * Default clock ratio: 1 real-world second = 1 simulated second.
 * Engagement NEVER dumps instantly in seconds; instead it follows a realistic
 * multi-day social distribution curve:
 * - Initial minutes (0 – 10 min): ~3%
 * - First hour (10 min – 1 hr): ~12%
 * - First 6 hours (1 hr – 6 hr): ~36%
 * - First 24 hours (6 hr – 24 hr): ~72%
 * - Days 2–3 (24 hr – 72 hr): ~89%
 * - Days 4–7 (72 hr – 168 hr): ~97%
 * - Long-tail (> 7 days): approaches 100% + gentle organic tail ticks
 */
object WorldClockEngine {

    const val ONE_MINUTE_MS: Long = 60_000L
    const val ONE_HOUR_MS: Long = 3_600_000L
    const val ONE_DAY_MS: Long = 86_400_000L
    const val SEVEN_DAYS_MS: Long = 7L * ONE_DAY_MS

    data class PostProgressDelta(
        val postId: String,
        val viewsDelta: Long,
        val likesDelta: Long,
        val commentsDelta: Long,
        val sharesDelta: Long,
        val savesDelta: Long,
        val followersDelta: Long,
        val unfollowsDelta: Long,
        val viralJustTriggered: Boolean,
        val newComments: List<String>,
        val newLastSimulatedEpochMs: Long
    ) {
        val hasAnyChange: Boolean
            get() = viewsDelta > 0L || likesDelta > 0L || commentsDelta > 0L ||
                sharesDelta > 0L || followersDelta > 0L || viralJustTriggered
    }

    data class StoryProgressDelta(
        val storyId: String,
        val viewsDelta: Long,
        val reactionsDelta: Long,
        val followersDelta: Long,
        val newViewers: List<StoryViewerEntry>,
        val newReplies: List<String>,
        val isExpired: Boolean,
        val newLastSimulatedEpochMs: Long,
        val pollVoteIncrements: List<Long> = emptyList()
    ) {
        val hasAnyChange: Boolean
            get() = viewsDelta > 0L || reactionsDelta > 0L || followersDelta > 0L ||
                newViewers.isNotEmpty() || newReplies.isNotEmpty() || pollVoteIncrements.any { it > 0L }
    }

    data class OfflineCatchUpSummary(
        val elapsedRealMs: Long,
        val elapsedSimulatedMs: Long,
        val postDeltas: List<PostProgressDelta>,
        val storyDeltas: List<StoryProgressDelta>,
        val totalNewFollowers: Long,
        val totalLostFollowers: Long,
        val totalNewLikes: Long,
        val totalNewComments: Long,
        val totalNewShares: Long,
        val totalNewViews: Long,
        val totalNewReelViews: Long,
        val totalNewStoryViews: Long,
        val returningFollowers: Long,
        val triggerOfflineAiPersonaId: String?,
        val triggerCollabInvite: Boolean
    ) {
        val hasMeaningfulEvents: Boolean
            get() = totalNewLikes > 0L || totalNewComments > 0L || totalNewFollowers > 0L ||
                totalNewStoryViews > 0L || triggerOfflineAiPersonaId != null || triggerCollabInvite
    }

    /**
     * Evaluates cumulative engagement fraction in `[0.0, 1.0]` for a post of age [ageMs].
     * Piece-wise smooth curve spanning initial minutes -> 1h -> 6h -> 24h -> days 2-3 -> days 4-7 -> long tail.
     */
    fun postCumulativeFraction(ageMs: Long): Double {
        if (ageMs <= 0L) return 0.0
        val minutes = ageMs.toDouble() / ONE_MINUTE_MS.toDouble()
        return when {
            minutes <= 10.0 -> {
                // Initial 10 minutes: gentle organic discovery ramp up to 3.0%
                0.03 * (minutes / 10.0)
            }
            minutes <= 60.0 -> {
                // First hour: momentum builds from 3% -> 12%
                val t = (minutes - 10.0) / 50.0
                0.03 + 0.09 * t
            }
            minutes <= 360.0 -> {
                // First 6 hours: primary recommendation push 12% -> 36%
                val t = (minutes - 60.0) / 300.0
                0.12 + 0.24 * t
            }
            minutes <= 1_440.0 -> {
                // First 24 hours: Explore & Reels distribution 36% -> 72%
                val t = (minutes - 360.0) / 1_080.0
                0.36 + 0.36 * t
            }
            minutes <= 4_320.0 -> {
                // Days 2-3: secondary recommendation wave 72% -> 89%
                val t = (minutes - 1_440.0) / 2_880.0
                0.72 + 0.17 * t
            }
            minutes <= 10_080.0 -> {
                // Days 4-7: tapering discovery 89% -> 97%
                val t = (minutes - 4_320.0) / 5_760.0
                0.89 + 0.08 * t
            }
            else -> {
                // Long-tail (> 7 days): smooth asymptotic approach to 100%
                val extraDays = (minutes - 10_080.0) / 1_440.0
                (0.97 + 0.03 * (1.0 - exp(-extraDays / 10.0))).coerceIn(0.97, 1.0)
            }
        }
    }

    /**
     * Evaluates cumulative engagement fraction in `[0.0, 1.0]` for a 24-hour story of age [ageMs].
     */
    fun storyCumulativeFraction(ageMs: Long): Double {
        if (ageMs <= 0L) return 0.0
        val hours = ageMs.toDouble() / ONE_HOUR_MS.toDouble()
        return when {
            hours <= 0.25 -> 0.06 * (hours / 0.25) // first 15 min: 6%
            hours <= 1.0 -> 0.06 + 0.18 * ((hours - 0.25) / 0.75) // 1h: 24%
            hours <= 6.0 -> 0.24 + 0.38 * ((hours - 1.0) / 5.0) // 6h: 62%
            hours <= 16.0 -> 0.62 + 0.28 * ((hours - 6.0) / 10.0) // 16h: 90%
            hours <= 24.0 -> 0.90 + 0.10 * ((hours - 16.0) / 8.0) // 24h: 100%
            else -> 1.0
        }
    }

    /**
     * Computes deterministic, duplicate-safe incremental engagement delta for a post
     * between `post.lastSimulatedEpochMs` and `effectiveNowMs`.
     */
    fun computePostProgressDelta(
        post: CreatorPost,
        effectiveNowMs: Long,
        knownFollowerHandles: List<String>
    ): PostProgressDelta {
        val publishedMs = when {
            post.publishedEpochMs > 0L -> post.publishedEpochMs
            post.createdAt != null -> post.createdAt.toDate().time
            else -> effectiveNowMs
        }
        val prevMs = max(publishedMs, post.lastSimulatedEpochMs)
        if (effectiveNowMs <= prevMs) {
            return PostProgressDelta(
                postId = post.id,
                viewsDelta = 0L,
                likesDelta = 0L,
                commentsDelta = 0L,
                sharesDelta = 0L,
                savesDelta = 0L,
                followersDelta = 0L,
                unfollowsDelta = 0L,
                viralJustTriggered = false,
                newComments = emptyList(),
                newLastSimulatedEpochMs = prevMs
            )
        }

        // Legacy posts created before v3.0.0 without targets get a gentle long-tail target
        val targetLikes = if (post.targetLikes > 0L) post.targetLikes else max(post.likesCount + 25L, (post.likesCount * 1.15).roundToLong())
        val targetViews = if (post.targetViews > 0L) post.targetViews else max(post.viewsCount + 120L, (post.viewsCount * 1.2).roundToLong())
        val targetComments = if (post.targetComments > 0L) post.targetComments else max(post.commentsCount + 2L, (targetLikes * 0.04).roundToLong())
        val targetShares = if (post.targetShares > 0L) post.targetShares else max(post.sharesCount + 2L, (targetLikes * 0.03).roundToLong())
        val targetFollowers = if (post.targetFollowers > 0L) post.targetFollowers else max(1L, (targetViews * 0.008).roundToLong())

        val prevAge = (prevMs - publishedMs).coerceAtLeast(0L)
        val currAge = (effectiveNowMs - publishedMs).coerceAtLeast(0L)

        val prevFrac = postCumulativeFraction(prevAge)
        val currFrac = postCumulativeFraction(currAge)

        val expectedViews = (targetViews * currFrac).roundToLong()
        val expectedLikes = (targetLikes * currFrac).roundToLong()
        val expectedComments = (targetComments * currFrac).roundToLong()
        val expectedShares = (targetShares * currFrac).roundToLong()

        val prevExpectedViews = (targetViews * prevFrac).roundToLong()
        val prevExpectedLikes = (targetLikes * prevFrac).roundToLong()
        val prevExpectedComments = (targetComments * prevFrac).roundToLong()
        val prevExpectedShares = (targetShares * prevFrac).roundToLong()
        val prevExpectedFollowers = (targetFollowers * prevFrac).roundToLong()
        val currExpectedFollowers = (targetFollowers * currFrac).roundToLong()

        // Ensure monotonic, non-duplicative progression bounded by remaining target
        val viewsDelta = max(0L, min(expectedViews - prevExpectedViews, (targetViews - post.viewsCount).coerceAtLeast(0L)))
        val likesDelta = max(0L, min(expectedLikes - prevExpectedLikes, (targetLikes - post.likesCount).coerceAtLeast(0L)))
        val commentsDelta = max(0L, min(expectedComments - prevExpectedComments, (targetComments - post.commentsCount).coerceAtLeast(0L)))
        val sharesDelta = max(0L, min(expectedShares - prevExpectedShares, (targetShares - post.sharesCount).coerceAtLeast(0L)))
        val savesDelta = (likesDelta / 9L).coerceAtLeast(0L)
        val followersDelta = max(0L, currExpectedFollowers - prevExpectedFollowers)

        // Occasional tiny natural churn on low-quality posts after 6h
        val seed = (post.id.hashCode().toLong() shl 16) xor (effectiveNowMs / ONE_HOUR_MS)
        val rng = Random(seed)
        val unfollowsDelta = if (post.qualityScore < 65L && currAge > 6 * ONE_HOUR_MS && followersDelta > 15L && rng.nextDouble() < 0.25) {
            max(1L, (followersDelta * 0.08).roundToLong())
        } else {
            0L
        }

        // Viral boost triggers naturally once momentum crosses the 25% mark on high-target reels/posts
        val viralJustTriggered = !post.viralBoost && currFrac >= 0.22 && targetViews >= 1_500L && post.qualityScore >= 75L && rng.nextDouble() < 0.35

        val commentSamplesToAdd = if (commentsDelta > 0L) {
            val count = min(3, commentsDelta.toInt())
            val celebHandles = CelebrityCatalog.DIRECTORY
                .filter { it.id != "admin_famegram" }
                .take(24)
                .map { it.handle }
            val fallbackHandles = listOf("its_riya", "arjun.creates", "maya.vibes", "rohan.vlogs")
            val pool = (knownFollowerHandles + celebHandles + fallbackHandles)
                .map { it.trim().removePrefix("@") }
                .filter { it.isNotBlank() }
                .distinct()
            val phrases = listOf(
                "This keeps popping up on my Explore feed!",
                "Unreal pacing and framing on this one!",
                "Saved instantly for inspo!",
                "Algorithm is loving this drop right now",
                "Quality keeps leveling up every single week!",
                "Cleanest drop on my feed today!",
                "Drop the behind-the-scenes on this!"
            )
            List(count) { idx ->
                val h = pool[(kotlin.math.abs(seed.toInt()) + idx * 7) % pool.size]
                val p = phrases[(kotlin.math.abs(seed.toInt()) + idx * 3) % phrases.size]
                "$h|$p"
            }
        } else {
            emptyList()
        }

        return PostProgressDelta(
            postId = post.id,
            viewsDelta = viewsDelta,
            likesDelta = likesDelta,
            commentsDelta = commentsDelta,
            sharesDelta = sharesDelta,
            savesDelta = savesDelta,
            followersDelta = followersDelta,
            unfollowsDelta = unfollowsDelta,
            viralJustTriggered = viralJustTriggered,
            newComments = commentSamplesToAdd,
            newLastSimulatedEpochMs = effectiveNowMs
        )
    }

    /**
     * Computes deterministic incremental engagement delta for an active 24h story.
     */
    fun computeStoryProgressDelta(
        story: CreatorStory,
        effectiveNowMs: Long,
        knownFollowerHandles: List<String>
    ): StoryProgressDelta {
        val publishedMs = when {
            story.publishedEpochMs > 0L -> story.publishedEpochMs
            story.createdAt != null -> story.createdAt.toDate().time
            else -> effectiveNowMs
        }
        val expiresAt = if (story.expiresAtEpochMs > 0L) story.expiresAtEpochMs else publishedMs + ONE_DAY_MS
        val clampedNow = min(effectiveNowMs, expiresAt)
        val isExpired = effectiveNowMs >= expiresAt
        val prevMs = max(publishedMs, story.lastSimulatedEpochMs)

        if (clampedNow <= prevMs) {
            return StoryProgressDelta(
                storyId = story.id,
                viewsDelta = 0L,
                reactionsDelta = 0L,
                followersDelta = 0L,
                newViewers = emptyList(),
                newReplies = emptyList(),
                isExpired = isExpired,
                newLastSimulatedEpochMs = clampedNow
            )
        }

        // Community-promoted stories always receive a discovery seed even for 0-follower creators
        val targetViews = if (story.promotedCommunityId.isNotBlank()) {
            max(story.targetViews, max(story.viewsCount + 120L, 120L))
        } else {
            story.targetViews
        }

        // New organic accounts with zero targetViews stay at 0 genuine views (never fabricate fake celebrity views!)
        if (targetViews <= 0L) {
            return StoryProgressDelta(
                storyId = story.id,
                viewsDelta = 0L,
                reactionsDelta = 0L,
                followersDelta = 0L,
                newViewers = emptyList(),
                newReplies = emptyList(),
                isExpired = isExpired,
                newLastSimulatedEpochMs = clampedNow
            )
        }

        val targetReactions = if (story.targetReactions > 0L) story.targetReactions else max(story.reactionsCount, (targetViews * 0.14).roundToLong())
        val targetFollowers = if (story.targetFollowers > 0L) story.targetFollowers else max(0L, (targetViews * 0.025).roundToLong())

        val prevFrac = storyCumulativeFraction((prevMs - publishedMs).coerceAtLeast(0L))
        val currFrac = storyCumulativeFraction((clampedNow - publishedMs).coerceAtLeast(0L))

        val expectedTotalViews = (targetViews * currFrac).roundToLong()
        val rawViewsDelta = max(
            0L,
            min(
                max(expectedTotalViews - story.viewsCount, (targetViews * currFrac).roundToLong() - (targetViews * prevFrac).roundToLong()),
                (targetViews - story.viewsCount).coerceAtLeast(0L)
            )
        )
        val viewsDelta = if (rawViewsDelta == 0L && story.viewsCount == 0L && (clampedNow - publishedMs) >= 5_000L && targetViews > 0L) {
            1L
        } else {
            rawViewsDelta
        }
        val reactionsDelta = max(0L, min((targetReactions * currFrac).roundToLong() - (targetReactions * prevFrac).roundToLong(), (targetReactions - story.reactionsCount).coerceAtLeast(0L)))
        val followersDelta = max(0L, (targetFollowers * currFrac).roundToLong() - (targetFollowers * prevFrac).roundToLong())

        // Strictly deduplicate viewers by lowercase handle and NEVER inject real celebrities
        val existingHandles = story.viewers
            .map { QuotaAndLoyaltyEngine.parseStoryViewer(it).handle.trim().removePrefix("@").lowercase() }
            .filter { it.isNotBlank() }
            .toMutableSet()
        val newViewers = mutableListOf<StoryViewerEntry>()
        if (viewsDelta > 0L) {
            val reactionPalette = listOf("", "🔥", "😍", "👏", "❤️", "")
            val seed = kotlin.math.abs((story.id.hashCode() + (clampedNow / ONE_MINUTE_MS).toInt()))

            // Prefer actual follower handles first, then clearly-marked fictional demo accounts
            val followerCandidates = knownFollowerHandles
                .map { it.trim().removePrefix("@") }
                .filter { it.isNotBlank() && it.lowercase() !in existingHandles && !DemoCommunityAccounts.isBlockedCelebrityIdentity(it) }
                .distinctBy { it.lowercase() }
                .map { handle ->
                    val pretty = handle.replace('.', ' ').replace('_', ' ')
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                        .ifBlank { handle }
                    DemoCommunityAccount(
                        id = "follower_$handle",
                        displayName = pretty,
                        handle = handle,
                        bio = "Follower",
                        avatarColorHex = "#DF2C83",
                        initials = pretty.take(2).uppercase(),
                        isDemoAccount = false
                    )
                }

            val demoCandidates = DemoCommunityAccounts.ACCOUNTS
                .filter { it.handle.lowercase() !in existingHandles }

            val candidatePool = if (followerCandidates.isNotEmpty()) followerCandidates else demoCandidates
            val toAdd = min(3, min(viewsDelta.toInt(), candidatePool.size))
            for (i in 0 until toAdd) {
                val acct = candidatePool[(seed + i) % candidatePool.size]
                if (existingHandles.add(acct.handle.lowercase())) {
                    newViewers.add(
                        StoryViewerEntry(
                            handle = acct.handle,
                            displayName = acct.displayName,
                            reactionEmoji = if ((seed + i) % 2 == 0) reactionPalette[(seed + i) % reactionPalette.size] else "",
                            liked = (seed + i) % 3 == 0,
                            viewedAtEpochMs = clampedNow,
                            avatarColorHex = acct.avatarColorHex,
                            isOnline = (seed + i) % 2 == 0
                        )
                    )
                }
            }
        }

        val pollVoteIncrements = if (story.pollOptions.size >= 2 && viewsDelta > 0L) {
            val totalNewVotes = max(1L, (viewsDelta * 0.28).roundToLong()).coerceAtMost(viewsDelta)
            val optionCount = story.pollOptions.size
            val buckets = MutableList(optionCount) { 0L }
            val voteSeed = kotlin.math.abs(story.id.hashCode() + (clampedNow / 10_000L).toInt())
            val leadingIdx = voteSeed % optionCount
            val leadVotes = max(1L, (totalNewVotes * 0.58).roundToLong()).coerceAtMost(totalNewVotes)
            buckets[leadingIdx] += leadVotes
            var remaining = totalNewVotes - leadVotes
            var cursor = (leadingIdx + 1) % optionCount
            while (remaining > 0L) {
                buckets[cursor] += 1L
                remaining -= 1L
                cursor = (cursor + 1) % optionCount
            }
            buckets
        } else {
            emptyList()
        }

        val newReplies = if ((reactionsDelta > 0L || (story.questionPrompt.isNotBlank() && viewsDelta > 0L)) && story.replies.size < 12) {
            val pool = knownFollowerHandles
                .filter { it.isNotBlank() && !DemoCommunityAccounts.isBlockedCelebrityIdentity(it) }
                .ifEmpty { DemoCommunityAccounts.ACCOUNTS.map { it.handle } }
            val seedIdx = kotlin.math.abs(story.id.hashCode() + story.replies.size * 17)
            val handle = pool[seedIdx % pool.size]
            if (story.questionPrompt.isNotBlank()) {
                val qaAnswers = listOf(
                    "10/10 energy! Drop a full behind-the-scenes reel next!",
                    "Honestly loving this era — can you share your editing setup?",
                    "So inspiring! Definitely film a day-in-the-life next!",
                    "Huge fan! That vibe is unmatched right now."
                )
                listOf("@$handle: ${qaAnswers[seedIdx % qaAnswers.size]}")
            } else {
                listOf("@$handle: Love this story update!")
            }
        } else {
            emptyList()
        }

        return StoryProgressDelta(
            storyId = story.id,
            viewsDelta = viewsDelta,
            reactionsDelta = reactionsDelta,
            followersDelta = followersDelta,
            newViewers = newViewers,
            newReplies = newReplies,
            isExpired = isExpired,
            newLastSimulatedEpochMs = clampedNow,
            pollVoteIncrements = pollVoteIncrements
        )
    }

    /**
     * Processes a full real-world or offline catch-up window across all active posts, stories,
     * follower drift, returning followers, offline AI messages, and collaboration invites.
     */
    fun computeOfflineCatchUp(
        lastSyncEpochMs: Long,
        realNowMs: Long,
        speedMultiplier: Long,
        posts: List<CreatorPost>,
        stories: List<CreatorStory>,
        currentFollowers: Long,
        knownFollowerHandles: List<String>
    ): OfflineCatchUpSummary {
        val safeLast = if (lastSyncEpochMs <= 0L) realNowMs else lastSyncEpochMs
        val elapsedRealMs = (realNowMs - safeLast).coerceAtLeast(0L)
        val safeMultiplier = speedMultiplier.coerceIn(1L, 86_400L)
        val elapsedSimulatedMs = elapsedRealMs * safeMultiplier
        val effectiveNowMs = safeLast + elapsedSimulatedMs

        val postDeltas = posts.take(15).map { post ->
            computePostProgressDelta(post, effectiveNowMs, knownFollowerHandles)
        }.filter { it.hasAnyChange }

        val storyDeltas = stories.take(10).map { story ->
            computeStoryProgressDelta(story, effectiveNowMs, knownFollowerHandles)
        }.filter { it.hasAnyChange }

        val postFollowers = postDeltas.sumOf { it.followersDelta }
        val postUnfollows = postDeltas.sumOf { it.unfollowsDelta }
        val storyFollowers = storyDeltas.sumOf { it.followersDelta }

        // Returning followers appear gently after 4+ hours away
        val returningFollowers = if (elapsedSimulatedMs >= 4L * ONE_HOUR_MS && currentFollowers >= 100L) {
            max(1L, (currentFollowers * 0.0005).roundToLong()).coerceAtMost(500L)
        } else {
            0L
        }

        val totalLikes = postDeltas.sumOf { it.likesDelta }
        val totalComments = postDeltas.sumOf { it.commentsDelta }
        val totalShares = postDeltas.sumOf { it.sharesDelta }
        val totalPostViews = postDeltas.sumOf { it.viewsDelta }
        val reelIds = posts.filter { it.mediaType == "REEL" }.map { it.id }.toSet()
        val totalReelViews = postDeltas.filter { it.postId in reelIds }.sumOf { it.viewsDelta }
        val totalStoryViews = storyDeltas.sumOf { it.viewsDelta }

        // Offline AI persona message trigger after >= 45 simulated minutes away
        val offlineAiPersona = if (elapsedSimulatedMs >= 45L * ONE_MINUTE_MS) {
            val activePersonas = listOf("bestfriend_maya", "friend_riya", "inf_arjun", "rival_dev", "fan_rohan", "brand_nova")
            val idx = kotlin.math.abs((effectiveNowMs / (45L * ONE_MINUTE_MS)).toInt()) % activePersonas.size
            activePersonas[idx]
        } else {
            null
        }

        // Collaboration invite trigger after >= 3 simulated hours away
        val triggerCollab = elapsedSimulatedMs >= 3L * ONE_HOUR_MS

        return OfflineCatchUpSummary(
            elapsedRealMs = elapsedRealMs,
            elapsedSimulatedMs = elapsedSimulatedMs,
            postDeltas = postDeltas,
            storyDeltas = storyDeltas,
            totalNewFollowers = postFollowers + storyFollowers + returningFollowers,
            totalLostFollowers = postUnfollows,
            totalNewLikes = totalLikes,
            totalNewComments = totalComments,
            totalNewShares = totalShares,
            totalNewViews = totalPostViews + totalStoryViews,
            totalNewReelViews = totalReelViews,
            totalNewStoryViews = totalStoryViews,
            returningFollowers = returningFollowers,
            triggerOfflineAiPersonaId = offlineAiPersona,
            triggerCollabInvite = triggerCollab
        )
    }

    /**
     * Checks whether [currentHourOfDay] (0..23) falls inside the user's configured Quiet Hours.
     */
    fun isInQuietHours(prefs: NotificationPreferences, currentHourOfDay: Int): Boolean {
        if (!prefs.quietHoursEnabled) return false
        val start = prefs.quietHoursStartHour.coerceIn(0, 23)
        val end = prefs.quietHoursEndHour.coerceIn(0, 23)
        val hour = currentHourOfDay.coerceIn(0, 23)
        return if (start == end) {
            false
        } else if (start < end) {
            hour in start until end
        } else {
            // Overnight window (e.g., 23:00 -> 07:00)
            hour >= start || hour < end
        }
    }

    /**
     * Evaluates Quiet Hours using the user's persisted [NotificationPreferences.timezoneId]
     * (or device default timezone if blank) at [nowEpochMs].
     */
    fun isInQuietHoursForTimezone(
        prefs: NotificationPreferences,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!prefs.quietHoursEnabled) return false
        val tz = if (prefs.timezoneId.isNotBlank()) {
            java.util.TimeZone.getTimeZone(prefs.timezoneId)
        } else {
            java.util.TimeZone.getDefault()
        }
        val cal = java.util.Calendar.getInstance(tz).apply { timeInMillis = nowEpochMs }
        return isInQuietHours(prefs, cal.get(java.util.Calendar.HOUR_OF_DAY))
    }

    /**
     * Evaluates whether a given notification type is enabled in the user's [NotificationPreferences].
     */
    fun isNotificationTypeEnabled(prefs: NotificationPreferences, type: String): Boolean {
        return when (type.uppercase()) {
            "FOLLOW" -> prefs.newFollowers
            "LIKE" -> prefs.postLikes
            "COMMENT", "MENTION" -> prefs.comments
            "SHARE" -> prefs.postShares
            "SAVE" -> prefs.postSaves
            "REEL", "VIRAL" -> prefs.reelEngagement
            "STORY" -> prefs.storyActivity
            "DM", "GROUP_DM" -> prefs.directMessages
            "CELEB", "AI_DM" -> prefs.aiMessages
            "CALL", "MISSED_CALL" -> prefs.callsEnabled
            "LIVE", "LIVE_INVITE" -> prefs.liveStreamsEnabled
            "COLLAB" -> prefs.collaborations
            "BRAND", "PROMOTION" -> prefs.brandOpportunities
            "MILESTONE" -> prefs.creatorMilestones
            "DAILY" -> prefs.dailyRewards
            "ANNOUNCEMENT", "ADMIN_ANNOUNCEMENT", "ADMIN", "NEW_FEATURE", "MAINTENANCE", "COMMUNITY_GUIDELINE" -> prefs.adminAnnouncements
            "ACCOUNT_UPDATE", "ACCOUNT_STATUS", "BILLING", "SUBSCRIPTION", "SECURITY", "UPDATE", "IMPORTANT_UPDATE" -> prefs.importantAccountUpdates
            "EVENT", "SYSTEM", "COMMUNITY" -> prefs.events
            else -> true
        }
    }
}
