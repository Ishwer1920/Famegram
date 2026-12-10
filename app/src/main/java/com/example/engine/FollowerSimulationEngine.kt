package com.example.engine

import com.example.model.FollowerPurchaseQuote
import com.example.model.PlayerProfile
import com.example.model.SimulatedFollower
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.random.Random

data class PostEngagementSimulation(
    val qualityScore: Long,
    val viralBoost: Boolean,
    val likesCount: Long,
    val commentsCount: Long,
    val sharesCount: Long,
    val viewsCount: Long,
    val avgWatchSeconds: Long,
    val gainedFollowers: Long,
    val unfollowedCount: Long,
    val sampleComments: List<String>,
    val coinReward: Long,
    val savesCount: Long = 0L,
    val discoveryLabel: String = "Simulated Audience",
    val isNewCreatorDiscoveryActive: Boolean = false
)

data class StoryEngagementSimulation(
    val viewsCount: Long,
    val reactionsCount: Long,
    val replies: List<String>,
    val gainedFollowers: Long,
    val coinReward: Long
)

object FollowerSimulationEngine {

    const val COINS_PER_FOLLOWER: Long = 2L

    private val FIRST_NAMES = listOf(
        "Arjun", "Riya", "Karan", "Isha", "Rohan", "Ananya", "Kabir", "Meera",
        "Vikram", "Zoya", "Aarav", "Nisha", "Dev", "Tara", "Maya", "Liam",
        "Sofia", "Noah", "Chloe", "Lucas", "Elena", "Mateo", "Priya", "Siddharth",
        "Neha", "Aisha", "Vivaan", "Sana", "Ethan", "Aria", "Aryan", "Diya",
        "Kunal", "Aditi", "Nikhil", "Kavya", "Reyansh", "Simran", "Hana", "Leo"
    )

    private val LAST_NAMES = listOf(
        "Verma", "Nair", "Kapoor", "Mehta", "Sen", "Rao", "Malhotra", "Desai",
        "Sharma", "Joshi", "Patel", "Bose", "Kulkarni", "Bhatia", "Gill", "Menon",
        "Carter", "Silva", "Rossi", "Park", "Kim", "Mendez", "Moreau", "Sato",
        "Bennett", "Cruz", "Alvarez", "Brooks", "Hayes", "Choudhary"
    )

    private val HANDLE_SUFFIXES = listOf(
        "creates", "vlogs", "daily", "studio", "lens", "frames", "diaries",
        "edits", "journal", "style", "moments", "travels", "visuals", "hub",
        "aesthetic", "clicks", "world", "stories", "co", "archive"
    )

    private val HANDLE_PREFIXES = listOf(
        "its_", "official_", "the", "lifestyle.with.", "frames.by.", "hello.", "real.", "just."
    )

    private val BIOS = listOf(
        "Coffee, camera rolls & sunset chasing.",
        "Minimalist design, street photography & good playlists.",
        "Documenting everyday aesthetics and travel notes.",
        "Tech enthusiast, reel editor & weekend runner.",
        "Curating style edits, rooftop cafes & city lights.",
        "Aspiring filmmaker sharing behind-the-scenes clips.",
        "Fitness mindset, clean nutrition & daily discipline.",
        "Foodie adventures, indie music & creative storytelling.",
        "Always discovering rising creators before they blow up.",
        "Visual storyteller capturing golden hour frames."
    )

    private val INTEREST_POOLS = listOf(
        listOf("Lifestyle", "Photography", "Travel"),
        listOf("Fashion", "Beauty", "Reels"),
        listOf("Technology", "Gaming", "Design"),
        listOf("Fitness", "Sports", "Wellness"),
        listOf("Food", "Cafes", "Vlogs"),
        listOf("Music", "Cinema", "Art")
    )

    private val PERSONALITIES = listOf(
        "Supportive Creator", "Hype Commenter", "Silent Liker", "Reel Sharer",
        "Aesthetic Curator", "Trend Watcher", "Superfan", "Casual Browser"
    )

    private val ACTIVITY_STATUSES = listOf("ACTIVE", "OCCASIONAL", "NIGHT_OWL", "POWER_FAN")

    private val AVATAR_COLORS = listOf(
        "#E1306C", "#FF5E62", "#833AB4", "#F77737", "#00897B",
        "#1E88E5", "#6A1B9A", "#D81B60", "#00838F", "#F57C00"
    )

    private val POSITIVE_COMMENTS = listOf(
        "This framing is unreal!!",
        "Been here since the early days, proud of your growth!",
        "Wait the lighting in this shot is insane",
        "Instantly saved this for inspiration!",
        "Algorithm finally blessed my feed today",
        "That audio choice fits the vibe so cleanly",
        "Need a tutorial on how you edit like this!",
        "Main character energy right here",
        "Watched this three times already!",
        "Collab when?? Your consistency is unmatched!"
    )

    private val STORY_REPLIES = listOf(
        "Love this behind-the-scenes look!",
        "Where was this shot? Looks amazing!",
        "Such a vibe! Drop the full reel soon!",
        "Obsessed with this track choice!",
        "You never miss with these stories!"
    )

    /**
     * Deprecated legacy client-side sandbox secret check.
     * Production sandbox entitlements are granted ONLY via Google Play Billing or server-verified flows.
     */
    fun validateSandboxCode(@Suppress("UNUSED_PARAMETER") input: String): Boolean = false

    fun calculateFollowerPurchase(
        currentFollowers: Long,
        requestedFollowers: Long,
        currentCoins: Long,
        unlimitedSandbox: Boolean
    ): FollowerPurchaseQuote {
        val safeRequested = requestedFollowers.coerceAtLeast(0L)
        val totalCost = if (safeRequested > Long.MAX_VALUE / COINS_PER_FOLLOWER) {
            Long.MAX_VALUE
        } else {
            safeRequested * COINS_PER_FOLLOWER
        }
        val effectiveCost = if (unlimitedSandbox) 0L else totalCost
        val canAfford = safeRequested > 0L && (unlimitedSandbox || currentCoins >= totalCost)
        val remaining = if (unlimitedSandbox) currentCoins else (currentCoins - effectiveCost).coerceAtLeast(0L)
        return FollowerPurchaseQuote(
            currentFollowers = currentFollowers,
            requestedFollowers = safeRequested,
            pricePerFollower = COINS_PER_FOLLOWER,
            totalCost = totalCost,
            remainingCoins = remaining,
            canAfford = canAfford,
            unlimitedMode = unlimitedSandbox
        )
    }

    /**
     * Authoritative profile-based follower purchase quote routed through [EntitlementResolver].
     */
    fun calculateFollowerPurchase(
        profile: PlayerProfile,
        requestedFollowers: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): FollowerPurchaseQuote = calculateFollowerPurchase(
        currentFollowers = profile.followerCount,
        requestedFollowers = requestedFollowers,
        currentCoins = profile.coins.coerceAtLeast(0L),
        unlimitedSandbox = EntitlementResolver.hasActiveSandbox(profile, nowMillis)
    )

    /**
     * Generates realistic individual simulated user accounts with authentic handle patterns
     * like `arjun.creates`, `its_riya`, `thetraveljournal`, `official_karan`, `lifestyle.with.isha`, `rohan.vlogs`.
     * Never produces meaningless bot patterns such as `user123456` or `bot998877`.
     */
    fun generateSimulatedFollowers(
        ownerUserId: String,
        count: Int,
        source: String,
        seedOffset: Long = System.currentTimeMillis()
    ): List<SimulatedFollower> {
        val clamped = count.coerceIn(0, 60)
        val usedHandles = mutableSetOf<String>()
        val result = ArrayList<SimulatedFollower>(clamped)

        for (i in 0 until clamped) {
            val rng = Random(seedOffset + i * 7919L)
            val first = FIRST_NAMES[rng.nextInt(FIRST_NAMES.size)]
            val last = LAST_NAMES[rng.nextInt(LAST_NAMES.size)]
            val handle = generateRealisticHandle(first, last, rng, usedHandles)
            usedHandles.add(handle)

            val interests = INTEREST_POOLS[rng.nextInt(INTEREST_POOLS.size)]
            val personality = PERSONALITIES[rng.nextInt(PERSONALITIES.size)]
            val status = ACTIVITY_STATUSES[rng.nextInt(ACTIVITY_STATUSES.size)]
            val engagementPct = when (status) {
                "POWER_FAN" -> rng.nextInt(45, 82).toLong()
                "ACTIVE" -> rng.nextInt(20, 48).toLong()
                "NIGHT_OWL" -> rng.nextInt(15, 40).toLong()
                else -> rng.nextInt(6, 22).toLong()
            }
            val initials = "${first.first()}${last.first()}".uppercase()

            result.add(
                SimulatedFollower(
                    userId = ownerUserId,
                    username = handle,
                    displayName = "$first $last",
                    bio = BIOS[rng.nextInt(BIOS.size)],
                    avatarColorHex = AVATAR_COLORS[rng.nextInt(AVATAR_COLORS.size)],
                    avatarInitials = initials,
                    followerCount = rng.nextLong(85L, 18_500L),
                    followingCount = rng.nextLong(120L, 1_450L),
                    interests = interests,
                    personality = personality,
                    activityStatus = status,
                    engagementRatePct = engagementPct,
                    source = source
                )
            )
        }
        return result
    }

    /**
     * Deterministic page generator for browsing massive audiences (e.g., 100K or 10M followers)
     * beyond the persisted Firestore roster without empty accounts.
     */
    fun generateDeterministicFollowerAt(ownerUserId: String, index: Long, source: String): SimulatedFollower {
        val rng = Random(index * 104729L + 31337L)
        val first = FIRST_NAMES[rng.nextInt(FIRST_NAMES.size)]
        val last = LAST_NAMES[rng.nextInt(LAST_NAMES.size)]
        val suffix = HANDLE_SUFFIXES[rng.nextInt(HANDLE_SUFFIXES.size)]
        val style = (index % 5L).toInt()
        val base = when (style) {
            0 -> "${first.lowercase()}.$suffix"
            1 -> "its_${first.lowercase()}_${last.lowercase().take(3)}"
            2 -> "official_${first.lowercase()}.${last.lowercase().take(4)}"
            3 -> "lifestyle.with.${first.lowercase()}"
            else -> "${first.lowercase()}.${last.lowercase()}"
        }
        val handle = if (index >= 40L) "${base.take(22)}.${(index % 89L) + 11L}" else base
        val interests = INTEREST_POOLS[rng.nextInt(INTEREST_POOLS.size)]
        val status = ACTIVITY_STATUSES[rng.nextInt(ACTIVITY_STATUSES.size)]
        return SimulatedFollower(
            id = "sim_$index",
            userId = ownerUserId,
            username = handle.take(36),
            displayName = "$first $last",
            bio = BIOS[rng.nextInt(BIOS.size)],
            avatarColorHex = AVATAR_COLORS[rng.nextInt(AVATAR_COLORS.size)],
            avatarInitials = "${first.first()}${last.first()}".uppercase(),
            followerCount = rng.nextLong(120L, 25_000L),
            followingCount = rng.nextLong(140L, 1_200L),
            interests = interests,
            personality = PERSONALITIES[rng.nextInt(PERSONALITIES.size)],
            activityStatus = status,
            engagementRatePct = rng.nextInt(8, 65).toLong(),
            source = source
        )
    }

    private fun generateRealisticHandle(
        first: String,
        last: String,
        rng: Random,
        used: Set<String>
    ): String {
        val f = first.lowercase()
        val l = last.lowercase()
        val suffix = HANDLE_SUFFIXES[rng.nextInt(HANDLE_SUFFIXES.size)]
        val prefix = HANDLE_PREFIXES[rng.nextInt(HANDLE_PREFIXES.size)]
        val candidates = listOf(
            "$f.$suffix",
            "$prefix$f",
            "$f.$l",
            "${f}_${suffix}",
            "the${suffix}by$f",
            "$f.${l.take(4)}.$suffix"
        )
        for (c in candidates) {
            val clean = c.take(32)
            if (clean !in used) return clean
        }
        return "${f}.${l.take(5)}.${rng.nextInt(11, 99)}"
    }

    fun calculateContentQuality(
        caption: String,
        hashtags: List<String>,
        location: String,
        taggedUsers: List<String>,
        audioTrack: String,
        isReel: Boolean
    ): Long {
        var score = 52L
        if (caption.trim().length >= 15) score += 12L
        if (caption.trim().length >= 50) score += 6L
        score += min(hashtags.size, 5) * 4L
        if (location.isNotBlank()) score += 5L
        if (taggedUsers.isNotEmpty()) score += 6L
        if (isReel && audioTrack.isNotBlank()) score += 10L
        return score.coerceIn(40L, 100L)
    }

    /**
     * Simulates realistic social media engagement using natural audience engagement probabilities
     * (never 100% of followers liking every post). Purchased followers participate naturally
     * at realistic probabilities alongside organic followers.
     */
    fun simulatePostEngagement(
        currentFollowers: Long,
        reputation: Long,
        existingPostsCount: Int,
        caption: String,
        hashtags: List<String>,
        location: String,
        taggedUsers: List<String>,
        audioTrack: String,
        isReel: Boolean,
        knownFollowerHandles: List<String>,
        random: Random = Random.Default,
        nicheCategory: String = "Digital Creator",
        isOriginalContent: Boolean = true,
        recentAccountCreationsInWindow: Int = 0
    ): PostEngagementSimulation {
        val quality = calculateContentQuality(caption, hashtags, location, taggedUsers, audioTrack, isReel)
        val audioBonus = MilestoneAndTaskCatalog.TRENDING_AUDIOS
            .firstOrNull { it.title == audioTrack }?.viralBonusPct ?: 0

        // Consistency bonus from having active posts
        val consistencyMultiplier = 1.0 + min(existingPostsCount, 20) * 0.025
        val reputationMultiplier = 1.0 + (reputation / 200.0)
        val qualityFactor = quality / 70.0

        // FameGram 7.1: Authoritative New Creator Discovery Engine integration
        val discoveryAlloc = NewCreatorDiscoveryEngine.computeDiscoveryAllocation(
            followerCount = currentFollowers,
            existingOriginalPostsCount = existingPostsCount,
            qualityScore = quality,
            nicheCategory = nicheCategory,
            caption = caption,
            hashtags = hashtags,
            isReel = isReel,
            isOriginalContent = isOriginalContent,
            recentAccountCreationsInWindow = recentAccountCreationsInWindow,
            knownFollowerHandles = knownFollowerHandles,
            random = random
        )

        // Viral probability for Reels & Posts (never guaranteed; small creators get balanced organic breakout chances)
        val viralChance = if (isReel) {
            (0.14 + (quality - 60) * 0.005 + audioBonus * 0.006).coerceIn(0.08, 0.48)
        } else {
            (0.06 + (quality - 65) * 0.003).coerceIn(0.04, 0.22)
        }
        val wentViral = discoveryAlloc.organicViralBreakout || (random.nextDouble() < viralChance)
        val viralMultiplier = when {
            discoveryAlloc.organicViralBreakout -> discoveryAlloc.viralMultiplier
            wentViral -> random.nextDouble(2.8, 7.5)
            else -> 1.0
        }

        // Discovery reach comes from NewCreatorDiscoveryEngine (guaranteed stage-balanced for 0..10K creators)
        val discoveryReach = discoveryAlloc.discoveryReach + min(hashtags.size, 6) * (if (isReel) 25L else 15L)

        // Natural engagement rate drops slightly as accounts grow into millions (authentic social curve)
        val naturalLikeRate = when {
            currentFollowers < 1_000L -> random.nextDouble(0.11, 0.22)
            currentFollowers < 10_000L -> random.nextDouble(0.075, 0.15)
            currentFollowers < 100_000L -> random.nextDouble(0.055, 0.12)
            currentFollowers < 1_000_000L -> random.nextDouble(0.04, 0.09)
            else -> random.nextDouble(0.025, 0.065)
        }

        val reachFromFollowers = (currentFollowers * random.nextDouble(0.28, 0.65)).roundToLong()
        val combinedViews = if (discoveryAlloc.isNewCreatorBoostEligible) {
            // Preserve the stage-balanced discovery reach band even for photo posts at 0 followers
            val scaledFollowerPortion = (reachFromFollowers * qualityFactor * consistencyMultiplier).roundToLong()
            discoveryReach + scaledFollowerPortion
        } else {
            val rawViews = ((discoveryReach + reachFromFollowers) * qualityFactor * consistencyMultiplier * viralMultiplier).roundToLong()
            if (isReel) max(rawViews, 120L) else max((rawViews * 0.65).roundToLong(), 60L)
        }
        val views = max(combinedViews, if (discoveryAlloc.isNewCreatorBoostEligible) discoveryAlloc.stage.minDiscoveryReach else 35L)

        val followerLikes = (currentFollowers * naturalLikeRate * qualityFactor).roundToLong()
        val discoveryViews = max(0L, views - reachFromFollowers)
        val discoveryLikes = (discoveryViews * random.nextDouble(0.06, 0.13)).roundToLong()
        val rawLikes = followerLikes + discoveryLikes
        val likes = max(8L, min(rawLikes, (views * 0.35).roundToLong().coerceAtLeast(8L)))

        val comments = max(1L, (likes * random.nextDouble(0.03, 0.085)).roundToLong())
        val shares = max(1L, (likes * random.nextDouble(0.02, 0.07)).roundToLong())
        val saves = max(discoveryAlloc.contextualSavesTarget, (likes * random.nextDouble(0.04, 0.11)).roundToLong())
        val avgWatchSec = if (isReel) {
            (11 + (quality / 5) + (if (wentViral) 9 else 0) + random.nextInt(0, 7)).coerceIn(8L, 58L)
        } else {
            0L
        }

        // Organic follower growth scales naturally with discovery + viral surge (anti-exploit aware)
        val conversionRate = if (isReel) random.nextDouble(0.020, 0.052) else random.nextDouble(0.015, 0.038)
        val gainedFollowers = if (discoveryAlloc.antiExploitThrottled) {
            max(1L, (views * 0.008).roundToLong()).coerceAtMost(8L)
        } else {
            max(
                if (currentFollowers < 100L && discoveryAlloc.isNewCreatorBoostEligible) random.nextLong(6L, 24L) else 3L,
                (views * conversionRate * reputationMultiplier * 0.50).roundToLong()
            ).coerceAtMost(max(500L, currentFollowers / 2 + 4_500L))
        }

        // Occasional natural unfollow simulation (0% when tiny, tiny 0.1-0.4% churn on larger accounts)
        val unfollowed = if (currentFollowers >= 500L && quality < 68L && random.nextDouble() < 0.35) {
            max(1L, (currentFollowers * random.nextDouble(0.001, 0.003)).roundToLong())
        } else {
            0L
        }

        val sampleComments = if (discoveryAlloc.isNewCreatorBoostEligible && discoveryAlloc.contextualComments.isNotEmpty()) {
            discoveryAlloc.contextualComments.take(min(5, comments.toInt().coerceAtLeast(2)))
        } else {
            buildSampleComments(knownFollowerHandles, random, count = min(5, comments.toInt().coerceAtLeast(2)))
        }

        val coinReward = (if (isReel) 25L else 15L) +
            (if (wentViral) 60L else 0L) +
            (if (quality >= 85L) 15L else 0L)

        return PostEngagementSimulation(
            qualityScore = quality,
            viralBoost = wentViral,
            likesCount = likes,
            commentsCount = comments,
            sharesCount = shares,
            viewsCount = views,
            avgWatchSeconds = avgWatchSec,
            gainedFollowers = gainedFollowers,
            unfollowedCount = unfollowed,
            sampleComments = sampleComments,
            coinReward = coinReward,
            savesCount = saves,
            discoveryLabel = discoveryAlloc.eligibilityReason,
            isNewCreatorDiscoveryActive = discoveryAlloc.isNewCreatorBoostEligible
        )
    }

    fun simulateStoryEngagement(
        currentFollowers: Long,
        overlayText: String,
        sticker: String,
        musicTrack: String,
        knownFollowerHandles: List<String>,
        random: Random = Random.Default
    ): StoryEngagementSimulation {
        val baseReach = random.nextLong(22L, 85L) + (currentFollowers * random.nextDouble(0.14, 0.34)).roundToLong()
        val bonus = (if (overlayText.isNotBlank()) 1.15 else 1.0) *
            (if (sticker.isNotBlank()) 1.12 else 1.0) *
            (if (musicTrack.isNotBlank()) 1.15 else 1.0)
        val views = max(12L, (baseReach * bonus).roundToLong())
        val reactions = max(2L, (views * random.nextDouble(0.08, 0.22)).roundToLong())
        val replyCount = random.nextInt(1, 4)
        val handlesPool = if (knownFollowerHandles.isNotEmpty()) {
            knownFollowerHandles
        } else {
            listOf("its_riya", "arjun.creates", "rohan.vlogs", "lifestyle.with.isha")
        }
        val replies = (0 until replyCount).map {
            val h = handlesPool[random.nextInt(handlesPool.size)]
            val r = STORY_REPLIES[random.nextInt(STORY_REPLIES.size)]
            "$h|$r"
        }
        val gained = max(2L, (views * random.nextDouble(0.02, 0.05)).roundToLong())
        return StoryEngagementSimulation(
            viewsCount = views,
            reactionsCount = reactions,
            replies = replies,
            gainedFollowers = gained,
            coinReward = 15L
        )
    }

    private fun buildSampleComments(
        knownHandles: List<String>,
        random: Random,
        count: Int
    ): List<String> {
        val pool = if (knownHandles.isNotEmpty()) {
            knownHandles
        } else {
            listOf("its_riya", "arjun.creates", "thetraveljournal", "official_karan", "lifestyle.with.isha", "rohan.vlogs")
        }
        return (0 until count).map {
            val handle = pool[random.nextInt(pool.size)]
            val comment = POSITIVE_COMMENTS[random.nextInt(POSITIVE_COMMENTS.size)]
            "$handle|$comment"
        }
    }

    /**
     * Splits a target count into realistic social-media S-curve waves (slow start,
     * momentum surge, smooth finish) whose sum is guaranteed to equal [total].
     */
    fun buildProgressiveWaves(total: Long, steps: Int = 12): List<Long> {
        val safeSteps = steps.coerceAtLeast(1)
        if (total <= 0L) return List(safeSteps) { 0L }

        val baseWeights = listOf(0.02, 0.04, 0.07, 0.11, 0.14, 0.15, 0.13, 0.11, 0.09, 0.06, 0.05, 0.03)
        val weights = if (safeSteps == baseWeights.size) {
            baseWeights
        } else {
            List(safeSteps) { idx ->
                val t = (idx + 0.5) / safeSteps.toDouble()
                // Bell-shaped organic velocity curve peaking around 45% through rollout
                val peak = 0.45
                val spread = 0.28
                kotlin.math.exp(-((t - peak) * (t - peak)) / (2.0 * spread * spread))
            }
        }
        val weightSum = weights.sum().coerceAtLeast(0.0001)
        val result = LongArray(safeSteps)
        var assigned = 0L
        var cumulativeWeight = 0.0

        for (i in 0 until safeSteps) {
            cumulativeWeight += weights[i]
            val targetCumulative = if (i == safeSteps - 1) {
                total
            } else {
                ((cumulativeWeight / weightSum) * total.toDouble()).roundToLong().coerceIn(assigned, total)
            }
            val delta = (targetCumulative - assigned).coerceAtLeast(0L)
            result[i] = delta
            assigned += delta
        }
        return result.toList()
    }

    data class PostLongTailDelta(
        val viewsDelta: Long,
        val likesDelta: Long,
        val commentsDelta: Long,
        val sharesDelta: Long,
        val newComment: String?
    )

    data class StoryLongTailDelta(
        val viewsDelta: Long,
        val reactionsDelta: Long,
        val newReply: String?
    )

    /**
     * Ongoing organic growth tick applied after a post reaches its initial rollout target
     * so views, likes, comments, and shares keep increasing naturally over time.
     */
    fun simulateLongTailPostTick(
        currentFollowers: Long,
        qualityScore: Long,
        isReel: Boolean,
        viralBoost: Boolean,
        knownFollowerHandles: List<String>,
        random: Random = Random.Default
    ): PostLongTailDelta {
        val scale = max(1L, (currentFollowers / 2_500L))
        val qualityBoost = if (qualityScore >= 80L) 1.4 else 1.0
        val viralFactor = if (viralBoost) 2.2 else 1.0
        val reelFactor = if (isReel) 1.8 else 1.0

        val baseViews = (random.nextLong(2L, 9L) * scale * qualityBoost * viralFactor * reelFactor)
            .roundToLong()
            .coerceIn(1L, 12_000L)
        val likesDelta = max(
            if (random.nextDouble() < 0.72) 1L else 0L,
            (baseViews * random.nextDouble(0.04, 0.14)).roundToLong()
        ).coerceAtMost(baseViews)

        val commentsDelta = if (likesDelta >= 3L && random.nextDouble() < 0.38) {
            max(1L, (likesDelta * random.nextDouble(0.03, 0.08)).roundToLong()).coerceAtMost(25L)
        } else if (random.nextDouble() < 0.16) {
            1L
        } else {
            0L
        }

        val sharesDelta = if (likesDelta >= 2L && random.nextDouble() < 0.34) {
            max(1L, (likesDelta * random.nextDouble(0.02, 0.07)).roundToLong()).coerceAtMost(20L)
        } else if (random.nextDouble() < 0.14) {
            1L
        } else {
            0L
        }

        val newComment = if (commentsDelta > 0L) {
            buildSampleComments(knownFollowerHandles, random, count = 1).firstOrNull()
        } else {
            null
        }

        return PostLongTailDelta(
            viewsDelta = baseViews,
            likesDelta = likesDelta,
            commentsDelta = commentsDelta,
            sharesDelta = sharesDelta,
            newComment = newComment
        )
    }

    /**
     * Ongoing organic growth tick applied to active unexpired 24h stories after their
     * initial rollout target is reached.
     */
    fun simulateLongTailStoryTick(
        currentFollowers: Long,
        knownFollowerHandles: List<String>,
        random: Random = Random.Default
    ): StoryLongTailDelta {
        val scale = max(1L, currentFollowers / 3_500L)
        val viewsDelta = (random.nextLong(1L, 6L) * scale).coerceIn(1L, 4_000L)
        val reactionsDelta = if (random.nextDouble() < 0.55) {
            max(1L, (viewsDelta * random.nextDouble(0.08, 0.22)).roundToLong()).coerceAtMost(viewsDelta)
        } else {
            0L
        }
        val newReply = if (reactionsDelta > 0L && random.nextDouble() < 0.25) {
            val pool = if (knownFollowerHandles.isNotEmpty()) {
                knownFollowerHandles
            } else {
                listOf("its_riya", "arjun.creates", "rohan.vlogs", "lifestyle.with.isha")
            }
            val handle = pool[random.nextInt(pool.size)]
            val text = STORY_REPLIES[random.nextInt(STORY_REPLIES.size)]
            "$handle|$text"
        } else {
            null
        }
        return StoryLongTailDelta(
            viewsDelta = viewsDelta,
            reactionsDelta = reactionsDelta,
            newReply = newReply
        )
    }
}
