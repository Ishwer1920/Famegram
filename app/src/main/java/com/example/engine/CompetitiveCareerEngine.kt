package com.example.engine

import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.LiveStreamSession
import com.example.model.PlayerProfile
import kotlin.math.abs
import kotlin.math.min

/**
 * FameGram 7.0 — Competitive Gameplay & Progression Engine (Phase 6):
 *
 * 1. Collaboration Studio (7 formats, compatibility, real-user consent, no duplicate attribution)
 * 2. Creator Rivalries & 6-Axis Reputation (meaningful choices, recovery actions, no harsh offline penalty)
 * 3. Global Creator Awards (12 categories, Monthly/Seasonal/Annual, transparent multi-metric scoring, Sandbox-separated)
 * 4. Career Story Mode (10 chapters, automatically recognizes existing progress, preserves free-play)
 * 5. Career Ranks (7 ranks) & Daily/Weekly/Seasonal Missions (idempotent claim protection)
 */
object CompetitiveCareerEngine {

    // --- 1. COLLABORATION STUDIO ---

    enum class CollabFormat(val id: String, val label: String, val audienceCrossoverPct: Int) {
        JOINT_POST("JOINT_POST", "Joint Photo Post", 18),
        JOINT_REEL("JOINT_REEL", "Joint Viral Reel", 26),
        STORY_TAKEOVER("STORY_TAKEOVER", "24h Story Takeover", 15),
        MULTI_GUEST_LIVE("MULTI_GUEST_LIVE", "Multi-Guest Live", 28),
        COMMUNITY_EVENT("COMMUNITY_EVENT", "Community Event", 22),
        BRAND_CAMPAIGN("BRAND_CAMPAIGN", "Joint Brand Campaign", 24),
        CREATOR_CHALLENGE("CREATOR_CHALLENGE", "Creator Challenge", 25)
    }

    enum class CollabProposalStatus {
        PENDING_REAL_USER_CONSENT,
        ACCEPTED,
        DECLINED,
        DUPLICATE_BLOCKED
    }

    data class CollabProposalResult(
        val collabId: String,
        val status: CollabProposalStatus,
        val compatibilityScore: Int,
        val projectedNewFollowers: Long,
        val projectedVirtualCoins: Long,
        val message: String
    )

    fun evaluateCollaborationProposal(
        collabId: String,
        playerNiche: String,
        playerFollowers: Long,
        partner: LivingCreatorUniverseEngine.SimulatedCreatorProfile,
        format: CollabFormat,
        isRealUserPartner: Boolean = false,
        settledCollabIds: Set<String> = emptySet(),
        worldEvents: List<LivingCreatorUniverseEngine.WorldEvent> = emptyList()
    ): CollabProposalResult {
        if (collabId.isBlank() || collabId in settledCollabIds) {
            return CollabProposalResult(
                collabId = collabId,
                status = CollabProposalStatus.DUPLICATE_BLOCKED,
                compatibilityScore = 0,
                projectedNewFollowers = 0L,
                projectedVirtualCoins = 0L,
                message = "This collaboration was already attributed — duplicate rewards prevented."
            )
        }

        val nicheMatch = if (playerNiche.equals(partner.niche, ignoreCase = true)) 24 else 10
        val baseCompat = (42 + nicheMatch + (partner.archetype.collabOpenness / 3)).coerceIn(30, 99)
        val isCollabWeek = worldEvents.any { it.type == LivingCreatorUniverseEngine.WorldEventType.COLLABORATION_WEEK }
        val finalCompat = (baseCompat + if (isCollabWeek) 8 else 0).coerceIn(30, 99)

        if (isRealUserPartner || !partner.isSimulated) {
            return CollabProposalResult(
                collabId = collabId,
                status = CollabProposalStatus.PENDING_REAL_USER_CONSENT,
                compatibilityScore = finalCompat,
                projectedNewFollowers = 0L,
                projectedVirtualCoins = 0L,
                message = "Invitation sent! Real creators must explicitly consent before publishing jointly."
            )
        }

        val accepted = finalCompat >= 55 || partner.archetype.collabOpenness >= 70
        if (!accepted) {
            return CollabProposalResult(
                collabId = collabId,
                status = CollabProposalStatus.DECLINED,
                compatibilityScore = finalCompat,
                projectedNewFollowers = 0L,
                projectedVirtualCoins = 0L,
                message = "${partner.displayName} (Simulated) passed this time — grow niche synergy or try during Collaboration Week."
            )
        }

        val sharedBase = min(playerFollowers.coerceAtLeast(250L), partner.followerCount.coerceAtLeast(250L))
        val newFollowers = ((sharedBase * format.audienceCrossoverPct) / 1_000L).coerceIn(15L, 250_000L)
        val virtualCoins = (450L + (finalCompat * 12L) + (format.audienceCrossoverPct * 25L))
        return CollabProposalResult(
            collabId = collabId,
            status = CollabProposalStatus.ACCEPTED,
            compatibilityScore = finalCompat,
            projectedNewFollowers = newFollowers,
            projectedVirtualCoins = virtualCoins,
            message = "${partner.displayName} (Simulated) accepted your ${format.label} (${finalCompat}% match)!"
        )
    }

    // --- 2. CREATOR RIVALRIES & 6-AXIS REPUTATION ---

    data class SixAxisReputation(
        val audienceTrust: Int,
        val professionalism: Int,
        val communityReputation: Int,
        val brandReputation: Int,
        val collaborationReputation: Int,
        val creatorInfluence: Int
    ) {
        val overallScore: Int
            get() = (audienceTrust + professionalism + communityReputation + brandReputation + collaborationReputation + creatorInfluence) / 6
    }

    enum class ReputationAction(val id: String, val label: String) {
        TRANSPARENT_UPDATE("TRANSPARENT_UPDATE", "Host Transparent Q&A (+Trust & Community)"),
        DELIVER_BRAND_EXCELLENCE("DELIVER_BRAND", "Deliver Polished Campaign (+Brand & Pro)"),
        SUPPORT_SMALL_CREATOR("SUPPORT_PEER", "Spotlight Rising Creator (+Collab & Trust)"),
        HOST_CHARITY_LIVE("CHARITY_LIVE", "Host Community Showcase (+All Axes Recovery)")
    }

    fun computeSixAxisReputation(
        profile: PlayerProfile,
        posts: List<CreatorPost>,
        communities: List<Community>,
        liveSessions: List<LiveStreamSession>
    ): SixAxisReputation {
        val baseRep = (profile.reputation / 10L).toInt().coerceIn(35, 92)
        val postBonus = (posts.size * 2).coerceAtMost(15)
        val commBonus = (communities.count { !it.isSimulatedSeed && it.ownerUid == profile.userId } * 8).coerceAtMost(18)
        val liveBonus = (liveSessions.size * 4).coerceAtMost(16)
        val influenceBonus = when {
            profile.followerCount >= 1_000_000L -> 20
            profile.followerCount >= 50_000L -> 12
            profile.followerCount >= 5_000L -> 6
            else -> 2
        }
        return SixAxisReputation(
            audienceTrust = (baseRep + liveBonus / 2).coerceIn(25, 100),
            professionalism = (baseRep + postBonus / 2).coerceIn(25, 100),
            communityReputation = (baseRep + commBonus).coerceIn(25, 100),
            brandReputation = (baseRep + if (profile.isVerified) 10 else 3).coerceIn(25, 100),
            collaborationReputation = (baseRep + (posts.count { it.collaboratorHandle.isNotBlank() } * 5)).coerceIn(25, 100),
            creatorInfluence = (baseRep + influenceBonus).coerceIn(25, 100)
        )
    }

    fun applyReputationRecoveryAction(
        current: SixAxisReputation,
        action: ReputationAction
    ): SixAxisReputation = when (action) {
        ReputationAction.TRANSPARENT_UPDATE -> current.copy(
            audienceTrust = (current.audienceTrust + 6).coerceAtMost(100),
            communityReputation = (current.communityReputation + 4).coerceAtMost(100)
        )
        ReputationAction.DELIVER_BRAND_EXCELLENCE -> current.copy(
            brandReputation = (current.brandReputation + 6).coerceAtMost(100),
            professionalism = (current.professionalism + 5).coerceAtMost(100)
        )
        ReputationAction.SUPPORT_SMALL_CREATOR -> current.copy(
            collaborationReputation = (current.collaborationReputation + 7).coerceAtMost(100),
            audienceTrust = (current.audienceTrust + 3).coerceAtMost(100)
        )
        ReputationAction.HOST_CHARITY_LIVE -> SixAxisReputation(
            audienceTrust = (current.audienceTrust + 4).coerceAtMost(100),
            professionalism = (current.professionalism + 4).coerceAtMost(100),
            communityReputation = (current.communityReputation + 5).coerceAtMost(100),
            brandReputation = (current.brandReputation + 4).coerceAtMost(100),
            collaborationReputation = (current.collaborationReputation + 4).coerceAtMost(100),
            creatorInfluence = (current.creatorInfluence + 3).coerceAtMost(100)
        )
    }

    data class CreatorRivalryMatch(
        val rival: LivingCreatorUniverseEngine.SimulatedCreatorProfile,
        val intensityLabel: String,
        val playerLeadGap: Long,
        val narrativePrompt: String
    )

    fun buildActiveRivalries(
        profile: PlayerProfile,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<CreatorRivalryMatch> {
        val creators = LivingCreatorUniverseEngine.getActiveSimulatedCreators(nowEpochMs = nowEpochMs)
        return creators
            .sortedBy { abs(it.followerCount - profile.followerCount.coerceAtLeast(1_000L)) }
            .take(3)
            .map { rival ->
                val gap = profile.followerCount - rival.followerCount
                val intensity = when {
                    rival.archetype.rivalryIntensity >= 75 -> "Fierce Competitive Rival"
                    rival.archetype.rivalryIntensity >= 50 -> "Friendly Chart Race"
                    else -> "Respectful Peer Benchmark"
                }
                val prompt = if (gap >= 0L) {
                    "You lead ${rival.displayName} (Simulated) in reach — stay consistent with high-retention content."
                } else {
                    "${rival.displayName} (Simulated) is ahead in ${rival.niche} — ride an emerging trend or host a live to overtake!"
                }
                CreatorRivalryMatch(rival, intensity, gap, prompt)
            }
    }

    // --- 3. GLOBAL CREATOR AWARDS (12 CATEGORIES, TRANSPARENT MULTI-METRIC, SANDBOX SEPARATED) ---

    enum class AwardCadence(val id: String, val label: String) {
        MONTHLY("MONTHLY", "Monthly"),
        SEASONAL("SEASONAL", "Seasonal"),
        ANNUAL("ANNUAL", "Annual")
    }

    enum class AwardCategory(val id: String, val title: String, val metricSummary: String) {
        CREATOR_OF_THE_YEAR("CREATOR_YEAR", "Creator of the Year", "Consistency, Engagement, Influence & Community"),
        BREAKOUT_CREATOR("BREAKOUT", "Breakout Creator", "Velocity, Emerging Trends & Audience Growth"),
        BEST_LIVE_STREAMER("BEST_LIVE", "Best Live Streamer", "Live Sessions, Retention & Multi-Guest Energy"),
        BEST_COMMUNITY_LEADER("BEST_COMMUNITY", "Best Community Leader", "Community Health, Polls & Member Loyalty"),
        BEST_REEL_CREATOR("BEST_REEL", "Best Reel Creator", "Reel Retention, Watch Time & Shares"),
        MOST_INFLUENTIAL("MOST_INFLUENTIAL", "Most Influential Creator", "6-Axis Reputation & Cultural Impact"),
        BEST_GAMING_CREATOR("BEST_GAMING", "Best Gaming Creator", "Gaming Niche Engagement & Live Arenas"),
        BEST_LIFESTYLE_CREATOR("BEST_LIFESTYLE", "Best Lifestyle Creator", "Lifestyle Aesthetics, Saves & Trust"),
        BEST_COLLABORATION("BEST_COLLAB", "Best Collaboration", "Joint Creator Projects & Audience Synergy"),
        MOST_CREATIVE_CONTENT("MOST_CREATIVE", "Most Creative Content", "Original Hooks, Editing Polish & Variety"),
        TOP_ENTREPRENEUR("TOP_ENTREPRENEUR", "Top Creator Entrepreneur", "Creator HQ, Agency & Sustainable Economy"),
        FANS_CHOICE("FANS_CHOICE", "Fans' Choice Award", "Likes, Comments, Community Loyalty & Trust")
    }

    data class AwardNomination(
        val awardId: String,
        val category: AwardCategory,
        val cadence: AwardCadence,
        val compositeScore: Int, // 0..100 transparent multi-metric score (NOT followers alone!)
        val isEligibleForOrganicHallOfFame: Boolean,
        val isWinner: Boolean,
        val claimed: Boolean,
        val virtualCoinPrize: Long,
        val explanation: String
    )

    fun evaluateGlobalCreatorAwards(
        profile: PlayerProfile,
        posts: List<CreatorPost>,
        communities: List<Community>,
        liveSessions: List<LiveStreamSession>,
        reputation: SixAxisReputation,
        cadence: AwardCadence = AwardCadence.SEASONAL,
        claimedAwardIds: Set<String> = emptySet()
    ): List<AwardNomination> {
        val organicEligible = !profile.isSandboxMode
        val postCount = posts.size
        val reelCount = posts.count { it.mediaType == "REEL" }
        val collabCount = posts.count { it.collaboratorHandle.isNotBlank() }
        val ownedCommunities = communities.filter { !it.isSimulatedSeed && it.ownerUid == profile.userId }
        val bestCommHealth = ownedCommunities.maxOfOrNull { it.healthScore } ?: 0
        val engagementScore = ((profile.totalLikes + profile.totalComments * 3L) / profile.followerCount.coerceAtLeast(100L))
            .coerceIn(0L, 45L).toInt()

        val cadenceMult = when (cadence) {
            AwardCadence.MONTHLY -> 1L
            AwardCadence.SEASONAL -> 2L
            AwardCadence.ANNUAL -> 4L
        }

        return AwardCategory.entries.map { cat ->
            val score = when (cat) {
                AwardCategory.CREATOR_OF_THE_YEAR -> (reputation.overallScore * 0.55 + min(postCount * 3, 25) + engagementScore * 0.5).toInt()
                AwardCategory.BREAKOUT_CREATOR -> (40 + engagementScore + min(postCount * 4, 24)).coerceIn(10, 99)
                AwardCategory.BEST_LIVE_STREAMER -> (30 + min(liveSessions.size * 14, 45) + reputation.audienceTrust / 4).coerceIn(10, 99)
                AwardCategory.BEST_COMMUNITY_LEADER -> (25 + (bestCommHealth * 0.55).toInt() + reputation.communityReputation / 5).coerceIn(10, 99)
                AwardCategory.BEST_REEL_CREATOR -> (30 + min(reelCount * 12, 42) + engagementScore / 2).coerceIn(10, 99)
                AwardCategory.MOST_INFLUENTIAL -> reputation.overallScore
                AwardCategory.BEST_GAMING_CREATOR -> (35 + (if (profile.category.equals("Gaming", true)) 25 else 5) + min(liveSessions.size * 8, 25) + engagementScore / 2).coerceIn(10, 99)
                AwardCategory.BEST_LIFESTYLE_CREATOR -> (35 + (if (profile.category.equals("Lifestyle", true)) 25 else 5) + min(postCount * 4, 24) + reputation.audienceTrust / 5).coerceIn(10, 99)
                AwardCategory.BEST_COLLABORATION -> (28 + min(collabCount * 16, 44) + reputation.collaborationReputation / 4).coerceIn(10, 99)
                AwardCategory.MOST_CREATIVE_CONTENT -> (38 + min(postCount * 4, 30) + reputation.professionalism / 3).coerceIn(10, 99)
                AwardCategory.TOP_ENTREPRENEUR -> (32 + reputation.brandReputation / 2 + min((profile.coins / 10_000L).toInt(), 20)).coerceIn(10, 99)
                AwardCategory.FANS_CHOICE -> (30 + reputation.audienceTrust / 2 + engagementScore / 2).coerceIn(10, 99)
            }.coerceIn(0, 100)

            val awardId = "award_${cadence.id}_${cat.id}"
            val winnerThreshold = when (cadence) {
                AwardCadence.MONTHLY -> 68
                AwardCadence.SEASONAL -> 74
                AwardCadence.ANNUAL -> 82
            }
            val won = organicEligible && score >= winnerThreshold
            val explanation = if (!organicEligible) {
                "Sandbox Mode active — separated from Organic Hall of Fame rankings to preserve fairness."
            } else if (won) {
                "Qualified Winner ($score/100) based on ${cat.metricSummary}."
            } else {
                "Score $score/$winnerThreshold needed • Improve ${cat.metricSummary}."
            }

            AwardNomination(
                awardId = awardId,
                category = cat,
                cadence = cadence,
                compositeScore = score,
                isEligibleForOrganicHallOfFame = organicEligible,
                isWinner = won,
                claimed = awardId in claimedAwardIds,
                virtualCoinPrize = 1_200L * cadenceMult,
                explanation = explanation
            )
        }
    }

    // --- 4. CAREER STORY MODE (10 CHAPTERS, RECOGNIZES EXISTING PROGRESS, PRESERVES FREE-PLAY) ---

    data class StoryChapterProgress(
        val chapterNumber: Int,
        val title: String,
        val objective: String,
        val completed: Boolean,
        val currentProgressLabel: String,
        val rewardCoins: Long,
        val claimed: Boolean
    )

    fun evaluateCareerStoryChapters(
        profile: PlayerProfile,
        posts: List<CreatorPost>,
        communities: List<Community>,
        liveSessions: List<LiveStreamSession>,
        claimedChapterIds: Set<String> = emptySet()
    ): List<StoryChapterProgress> {
        val ownedCommunities = communities.count { !it.isSimulatedSeed && it.ownerUid == profile.userId }
        val maxPostLikes = posts.maxOfOrNull { it.likesCount } ?: 0L
        val rep = profile.reputation

        fun ch(num: Int, title: String, obj: String, done: Boolean, label: String, coins: Long) = StoryChapterProgress(
            chapterNumber = num,
            title = title,
            objective = obj,
            completed = done,
            currentProgressLabel = label,
            rewardCoins = coins,
            claimed = "story_ch_$num" in claimedChapterIds
        )

        return listOf(
            ch(1, "The First Post", "Publish your first post or reel on FameGram", posts.isNotEmpty() || profile.postsCount > 0, "${posts.size.coerceAtLeast(profile.postsCount.toInt())}/1 posts", 250L),
            ch(2, "Finding Your Audience", "Grow your account to 1,000 followers", profile.followerCount >= 1_000L, "${min(profile.followerCount, 1_000L)}/1K followers", 450L),
            ch(3, "First Viral Moment", "Earn 500+ likes on a single post or reach 5K total likes", maxPostLikes >= 500L || profile.totalLikes >= 5_000L, "${min(maxPostLikes, 500L)}/500 likes", 750L),
            ch(4, "Building a Community", "Create or lead an active Creator Community", ownedCommunities >= 1 || profile.joinedCommunityIds.isNotEmpty(), "${ownedCommunities.coerceAtLeast(if (profile.joinedCommunityIds.isNotEmpty()) 1 else 0)}/1 community", 900L),
            ch(5, "Live Spotlight", "Host a live broadcast in Live Studio", liveSessions.isNotEmpty(), "${liveSessions.size}/1 live stream", 1_100L),
            ch(6, "Brand Partnership", "Reach 25K followers & build brand reputation", profile.followerCount >= 25_000L && rep >= 200L, "${min(profile.followerCount, 25_000L)}/25K followers", 1_600L),
            ch(7, "Rising Rivalries", "Cross 100K followers and enter top creator races", profile.followerCount >= 100_000L, "${min(profile.followerCount, 100_000L)}/100K followers", 2_400L),
            ch(8, "Creator Studio Expansion", "Build a 500K-follower studio presence", profile.followerCount >= 500_000L, "${min(profile.followerCount, 500_000L)}/500K followers", 4_000L),
            ch(9, "Media Mogul", "Reach 5M followers & strong multi-axis reputation", profile.followerCount >= 5_000_000L, "${min(profile.followerCount, 5_000_000L)}/5M followers", 7_500L),
            ch(10, "Global Creator Icon", "Reach 50M followers & become a Global Creator Icon", profile.followerCount >= 50_000_000L, "${min(profile.followerCount, 50_000_000L)}/50M followers", 15_000L)
        )
    }

    // --- 5. CAREER PROGRESSION RANKS (7 RANKS) ---

    enum class CareerRank(
        val level: Int,
        val title: String,
        val minFollowers: Long,
        val minReputation: Long
    ) {
        NEW_CREATOR(1, "New Creator", 0L, 0L),
        RISING_CREATOR(2, "Rising Creator", 1_000L, 60L),
        INFLUENCER(3, "Influencer", 25_000L, 180L),
        VIRAL_STAR(4, "Viral Star", 250_000L, 350L),
        GLOBAL_CELEBRITY(5, "Global Celebrity", 2_500_000L, 550L),
        CREATOR_ICON(6, "Creator Icon", 25_000_000L, 750L),
        MEDIA_ENTREPRENEUR(7, "Media Entrepreneur", 100_000_000L, 900L);

        fun nextRank(): CareerRank? = entries.firstOrNull { it.level == level + 1 }
    }

    fun resolveCareerRank(followerCount: Long, reputation: Long): CareerRank =
        CareerRank.entries.lastOrNull { followerCount >= it.minFollowers && reputation >= it.minReputation }
            ?: CareerRank.NEW_CREATOR
}
