package com.example.engine

import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * FameGram 7.1 — New Creator Discovery Engine.
 *
 * Gives newly registered and growing creators meaningful, balanced organic discovery
 * without requiring paid promotions, while preventing multi-account / repeated-creation
 * reward farming and clearly distinguishing simulated audiences from real users.
 *
 * Tunable discovery reach targets (eligible first 10 original posts & reels):
 * - 0 – 100 followers       : 200 – 800
 * - 100 – 1,000 followers   : 300 – 1,500
 * - 1,000 – 10,000 followers: 500 – 4,000
 * - 10,000+ (Established)   : Dynamic audience-based calculation
 */
object NewCreatorDiscoveryEngine {

    const val MAX_ELIGIBLE_NEW_CREATOR_POSTS: Int = 10
    const val ANTI_EXPLOIT_ACCOUNT_CHURN_COOLDOWN_MS: Long = 24L * 60L * 60L * 1000L
    const val MAX_DISCOVERY_GRANTS_PER_DEVICE_WINDOW: Int = 2

    enum class CreatorStage(
        val id: String,
        val label: String,
        val minDiscoveryReach: Long,
        val maxDiscoveryReach: Long
    ) {
        NEW_CREATOR("NEW_CREATOR", "New Creator (0–100)", 200L, 800L),
        EMERGING("EMERGING", "Emerging Creator (100–1K)", 300L, 1_500L),
        RISING("RISING", "Rising Creator (1K–10K)", 500L, 4_000L),
        ESTABLISHED("ESTABLISHED", "Established Creator (10K+)", 0L, 0L)
    }

    data class DiscoveryConfig(
        val eligiblePostWindow: Int = MAX_ELIGIBLE_NEW_CREATOR_POSTS,
        val reelReachMultiplier: Double = 1.25,
        val smallCreatorViralBaseChance: Double = 0.08,
        val smallCreatorViralMaxChance: Double = 0.24
    )

    data class DiscoveryAllocation(
        val stage: CreatorStage,
        val isNewCreatorBoostEligible: Boolean,
        val eligibilityReason: String,
        val discoveryReach: Long,
        val organicViralBreakout: Boolean,
        val viralMultiplier: Double,
        val contextualSavesTarget: Long,
        val contextualComments: List<String>,
        val isSimulatedAudience: Boolean = true,
        val antiExploitThrottled: Boolean = false
    )

    data class EmergingCreatorRecommendation(
        val id: String,
        val persona: DirectoryPersona,
        val stageBadge: String,
        val reason: String,
        val isSimulated: Boolean = true
    )

    fun resolveStage(followerCount: Long): CreatorStage {
        val safe = followerCount.coerceAtLeast(0L)
        return when {
            safe < 100L -> CreatorStage.NEW_CREATOR
            safe < 1_000L -> CreatorStage.EMERGING
            safe < 10_000L -> CreatorStage.RISING
            else -> CreatorStage.ESTABLISHED
        }
    }

    /**
     * Evaluates whether a post/reel qualifies for New Creator Discovery reach.
     * Guards against:
     * - Exceeding the first 10 eligible original posts/reels
     * - Low-effort duplicate/spam captions
     * - Repeated account creation farming (tracked via recentAccountCreationsInWindow)
     */
    fun computeDiscoveryAllocation(
        followerCount: Long,
        existingOriginalPostsCount: Int,
        qualityScore: Long,
        nicheCategory: String,
        caption: String,
        hashtags: List<String>,
        isReel: Boolean,
        isOriginalContent: Boolean = true,
        recentAccountCreationsInWindow: Int = 0,
        knownFollowerHandles: List<String> = emptyList(),
        config: DiscoveryConfig = DiscoveryConfig(),
        random: Random = Random.Default
    ): DiscoveryAllocation {
        val stage = resolveStage(followerCount)
        val safeQuality = qualityScore.coerceIn(30L, 100L)
        val antiExploitThrottled = recentAccountCreationsInWindow > MAX_DISCOVERY_GRANTS_PER_DEVICE_WINDOW

        val withinFirstTen = existingOriginalPostsCount in 0 until config.eligiblePostWindow
        val hasMinimumEffort = caption.trim().length >= 3 || hashtags.isNotEmpty() || safeQuality >= 50L
        val eligible = stage != CreatorStage.ESTABLISHED &&
            isOriginalContent &&
            withinFirstTen &&
            hasMinimumEffort &&
            !antiExploitThrottled

        val relevanceFactor = computeNicheRelevanceFactor(nicheCategory, caption, hashtags)
        val consistencyFactor = (1.0 + min(existingOriginalPostsCount, 10) * 0.035).coerceIn(1.0, 1.35)
        val qualityFactor = ((safeQuality - 40L).coerceAtLeast(0L) / 60.0).coerceIn(0.0, 1.0)

        // Occasional organic viral breakthrough for small creators — NEVER guaranteed
        val breakoutChance = if (eligible && safeQuality >= 70L) {
            (config.smallCreatorViralBaseChance +
                (safeQuality - 70L) * 0.004 +
                (if (isReel) 0.04 else 0.0) +
                (relevanceFactor - 1.0) * 0.15)
                .coerceIn(0.04, config.smallCreatorViralMaxChance)
        } else {
            0.0
        }
        val organicViralBreakout = eligible && random.nextDouble() < breakoutChance
        val viralMultiplier = if (organicViralBreakout) random.nextDouble(2.4, 5.2) else 1.0

        val baseReach = when {
            stage == CreatorStage.ESTABLISHED -> {
                // Dynamic audience-based calculation for 10K+ creators
                val audienceDiscovery = (followerCount * random.nextDouble(0.08, 0.22)).roundToLong()
                max(650L, audienceDiscovery)
            }
            eligible -> {
                val span = (stage.maxDiscoveryReach - stage.minDiscoveryReach).coerceAtLeast(1L)
                // Weight position inside the stage range by content quality + niche relevance + light variance
                val normalizedWeight = (0.20 + qualityFactor * 0.45 + (relevanceFactor - 0.9) * 0.35 + random.nextDouble(-0.12, 0.18))
                    .coerceIn(0.05, 1.0)
                val targetInBand = stage.minDiscoveryReach + (span * normalizedWeight).roundToLong()
                val reelFactor = if (isReel) config.reelReachMultiplier else 1.0
                val scaled = (targetInBand * reelFactor * consistencyFactor * viralMultiplier).roundToLong()
                if (organicViralBreakout) {
                    scaled.coerceAtLeast(stage.maxDiscoveryReach)
                } else {
                    scaled.coerceIn(stage.minDiscoveryReach, (stage.maxDiscoveryReach * 1.35).roundToLong())
                }
            }
            antiExploitThrottled -> {
                // Repeated account creation anti-exploit throttle: minimal organic seed only
                random.nextLong(25L, 75L)
            }
            else -> {
                // Post #11+ before reaching 10K followers still gets healthy steady Explore discovery
                val steadyMin = (stage.minDiscoveryReach * 0.45).roundToLong().coerceAtLeast(80L)
                val steadyMax = (stage.maxDiscoveryReach * 0.65).roundToLong().coerceAtLeast(steadyMin + 50L)
                random.nextLong(steadyMin, steadyMax + 1L)
            }
        }

        val savesRate = if (isReel) random.nextDouble(0.018, 0.042) else random.nextDouble(0.012, 0.032)
        val savesTarget = max(1L, (baseReach * savesRate * relevanceFactor).roundToLong())

        val contextualComments = buildContextualComments(
            nicheCategory = nicheCategory,
            isNewCreator = stage == CreatorStage.NEW_CREATOR || stage == CreatorStage.EMERGING,
            knownFollowerHandles = knownFollowerHandles,
            count = if (organicViralBreakout) 5 else 3,
            random = random
        )

        val reason = when {
            antiExploitThrottled -> "Discovery boost paused: repeated new-account cooldown active"
            stage == CreatorStage.ESTABLISHED -> "Dynamic established-audience distribution"
            !isOriginalContent -> "Non-original content excluded from New Creator Discovery"
            !withinFirstTen -> "Standard Explore discovery (initial 10-post launch window completed)"
            organicViralBreakout -> "New Creator Discovery • Organic breakout wave (Simulated)"
            else -> "New Creator Discovery • Launch post #${existingOriginalPostsCount + 1}/10 (Simulated)"
        }

        return DiscoveryAllocation(
            stage = stage,
            isNewCreatorBoostEligible = eligible,
            eligibilityReason = reason,
            discoveryReach = baseReach,
            organicViralBreakout = organicViralBreakout,
            viralMultiplier = viralMultiplier,
            contextualSavesTarget = savesTarget,
            contextualComments = contextualComments,
            isSimulatedAudience = true,
            antiExploitThrottled = antiExploitThrottled
        )
    }

    private fun computeNicheRelevanceFactor(
        nicheCategory: String,
        caption: String,
        hashtags: List<String>
    ): Double {
        var factor = 0.96
        val cleanNiche = nicheCategory.trim().lowercase()
        val combinedText = (caption + " " + hashtags.joinToString(" ")).lowercase()
        if (cleanNiche.isNotBlank()) {
            val tokens = cleanNiche.split(" ", "/", "&", "-").filter { it.length >= 3 }
            if (tokens.any { combinedText.contains(it) }) {
                factor += 0.14
            }
        }
        if (hashtags.size in 2..6) factor += 0.08
        if (caption.trim().length >= 24) factor += 0.06
        return factor.coerceIn(0.90, 1.30)
    }

    private fun buildContextualComments(
        nicheCategory: String,
        isNewCreator: Boolean,
        knownFollowerHandles: List<String>,
        count: Int,
        random: Random
    ): List<String> {
        val niche = nicheCategory.trim().lowercase()
        val nicheComments = when {
            niche.contains("gam") -> listOf(
                "Found this on For You — clean gameplay clips!",
                "That clutch timing was wild, instant follow!",
                "Underrated gaming creator right here!"
            )
            niche.contains("music") -> listOf(
                "Just discovered your sound on Explore — obsessed!",
                "This mix hits different on headphones!",
                "Dropping a save so I don't lose this track!"
            )
            niche.contains("fashion") || niche.contains("style") || niche.contains("beauty") -> listOf(
                "This styling is effortless, glad Explore recommended you!",
                "Color palette here is 10/10, instantly saved!",
                "How do you not have 100K followers yet?!"
            )
            niche.contains("tech") -> listOf(
                "Super crisp breakdown, actually learned something new!",
                "Clean setup and zero fluff — subscribed!",
                "More creators need to explain tech this clearly!"
            )
            niche.contains("travel") || niche.contains("photo") -> listOf(
                "The framing and lighting here belong in a magazine!",
                "Adding this spot to my bucket list immediately!",
                "Explore algorithm actually nailed this recommendation!"
            )
            else -> listOf(
                "Explore just put me onto your page — instant follow!",
                "Super fresh pacing, keep posting consistently!",
                "Early supporter here before this account blows up!"
            )
        }
        val earlySupporterLine = if (isNewCreator) {
            "Here from the early days — love discovering rising creators!"
        } else {
            "Your consistency is paying off big time!"
        }
        val allPhrases = nicheComments + earlySupporterLine
        val handles = if (knownFollowerHandles.isNotEmpty()) {
            knownFollowerHandles
        } else {
            listOf("arjun.creates", "its_riya", "maya.lens", "rohan.vlogs", "zoya.edits", "kabir.hub")
        }
        return (0 until count.coerceIn(1, 6)).map { idx ->
            val h = handles[(random.nextInt(handles.size) + idx) % handles.size]
            val p = allPhrases[(random.nextInt(allPhrases.size) + idx) % allPhrases.size]
            "$h|$p"
        }
    }

    /**
     * Generates emerging-creator recommendations for Explore & For You feeds,
     * clearly flagged as simulated discovery suggestions.
     */
    fun recommendEmergingCreators(
        viewerProfile: PlayerProfile,
        limit: Int = 6
    ): List<EmergingCreatorRecommendation> {
        val blocked = viewerProfile.blockedAccountIds.toSet()
        val notInterested = viewerProfile.notInterestedIds.toSet()
        val preferredCategory = viewerProfile.category.trim().lowercase()
        val interests = (viewerProfile.interests + viewerProfile.contentPreferences)
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }

        return CelebrityCatalog.DIRECTORY
            .asSequence()
            .filter { p -> p.id !in blocked && p.id !in notInterested }
            .filter { p -> p.simulatedFollowers in 150L..500_000L }
            .sortedByDescending { p ->
                var score = 100
                if (preferredCategory.isNotBlank() &&
                    (p.category.lowercase().contains(preferredCategory) || p.niche.lowercase().contains(preferredCategory))
                ) {
                    score += 45
                }
                if (interests.any { interest ->
                        p.category.lowercase().contains(interest) || p.niche.lowercase().contains(interest)
                    }
                ) {
                    score += 30
                }
                if (p.simulatedFollowers < 50_000L) score += 20
                if (viewerProfile.prioritizeNewCreators) score += 25
                score
            }
            .take(limit.coerceIn(1, 12))
            .map { p ->
                val stageBadge = when {
                    p.simulatedFollowers < 10_000L -> "Emerging Creator"
                    p.simulatedFollowers < 100_000L -> "Rising Voice"
                    else -> "Breakout Creator"
                }
                EmergingCreatorRecommendation(
                    id = "emerging_${p.id}",
                    persona = p,
                    stageBadge = stageBadge,
                    reason = "Simulated • ${p.category} creator gaining organic momentum",
                    isSimulated = true
                )
            }
            .toList()
    }
}
