package com.example.engine

import com.example.model.ChallengeDefinition
import com.example.model.MilestoneDefinition
import com.example.model.PlayerProfile
import com.example.model.SponsorshipTemplate
import com.example.model.TrendingAudio

object MilestoneAndTaskCatalog {

    val MILESTONES: List<MilestoneDefinition> = listOf(
        MilestoneDefinition(
            id = "ms_10",
            requiredFollowers = 10L,
            title = "First 10 Followers",
            badgeTier = "NONE",
            rewardCoins = 35L,
            unlocks = listOf("Early Supporter Feed", "Community Discovery Boost")
        ),
        MilestoneDefinition(
            id = "ms_100",
            requiredFollowers = 100L,
            title = "New Creator",
            badgeTier = "NONE",
            rewardCoins = 50L,
            unlocks = listOf("Starter Creator Insights", "Fan DM Requests")
        ),
        MilestoneDefinition(
            id = "ms_1k",
            requiredFollowers = 1_000L,
            title = "Rising Creator",
            badgeTier = "RISING",
            rewardCoins = 250L,
            unlocks = listOf("Rising Creator Tag", "Starter Brand Offers")
        ),
        MilestoneDefinition(
            id = "ms_5k",
            requiredFollowers = 5_000L,
            title = "Micro Influencer",
            badgeTier = "RISING",
            rewardCoins = 450L,
            unlocks = listOf("Influencer Collab Invites", "Boosted Reel Reach")
        ),
        MilestoneDefinition(
            id = "ms_10k",
            requiredFollowers = 10_000L,
            title = "Verified-Style Influencer",
            badgeTier = "VERIFIED",
            rewardCoins = 1_000L,
            unlocks = listOf(
                "Influencer Dashboard",
                "Advanced Analytics",
                "Brand Collaboration Opportunities",
                "More Profile Customization",
                "Verified-Style Badge"
            )
        ),
        MilestoneDefinition(
            id = "ms_50k",
            requiredFollowers = 50_000L,
            title = "Popular Creator",
            badgeTier = "VERIFIED",
            rewardCoins = 2_500L,
            unlocks = listOf("High-Tier Sponsorships", "Trending Explore Placement")
        ),
        MilestoneDefinition(
            id = "ms_100k",
            requiredFollowers = 100_000L,
            title = "Silver Creator",
            badgeTier = "SILVER",
            rewardCoins = 5_000L,
            unlocks = listOf(
                "Premium Brand Deals",
                "Celebrity Collaborations",
                "Exclusive Events",
                "Silver Creator Badge"
            )
        ),
        MilestoneDefinition(
            id = "ms_500k",
            requiredFollowers = 500_000L,
            title = "Mega Influencer",
            badgeTier = "SILVER",
            rewardCoins = 12_000L,
            unlocks = listOf("Global Reel Virality Multiplier", "VIP Brand Retainers")
        ),
        MilestoneDefinition(
            id = "ms_1m",
            requiredFollowers = 1_000_000L,
            title = "Social Media Star",
            badgeTier = "GOLD",
            rewardCoins = 25_000L,
            unlocks = listOf(
                "Global Sponsorships",
                "Premium Creator Badge",
                "Luxury Lifestyle Unlocks",
                "Major Media Coverage"
            )
        ),
        MilestoneDefinition(
            id = "ms_5m",
            requiredFollowers = 5_000_000L,
            title = "Global Influencer",
            badgeTier = "GOLD",
            rewardCoins = 50_000L,
            unlocks = listOf("Worldwide Stadium Campaigns", "A-List Celebrity Priority Replies")
        ),
        MilestoneDefinition(
            id = "ms_10m",
            requiredFollowers = 10_000_000L,
            title = "Superstar",
            badgeTier = "GLOBAL_ICON",
            rewardCoins = 100_000L,
            unlocks = listOf(
                "International Campaigns",
                "Celebrity Status",
                "Exclusive Premium Features",
                "Global Recognition"
            )
        ),
        MilestoneDefinition(
            id = "ms_50m",
            requiredFollowers = 50_000_000L,
            title = "Internet Icon",
            badgeTier = "GLOBAL_ICON",
            rewardCoins = 250_000L,
            unlocks = listOf("Cultural Trendsetter Status", "Signature Global Brand Line")
        ),
        MilestoneDefinition(
            id = "ms_100m",
            requiredFollowers = 100_000_000L,
            title = "Global Legend",
            badgeTier = "GLOBAL_ICON",
            rewardCoins = 500_000L,
            unlocks = listOf("Hall of Fame Crown", "100M+ World Icon Legacy")
        )
    )

    val CHALLENGES: List<ChallengeDefinition> = listOf(
        ChallengeDefinition(
            id = "task_daily_login",
            title = "Complete daily login",
            subtitle = "Check in to your creator studio today",
            rewardCoins = 25L,
            type = "DAILY",
            targetValue = 1L
        ),
        ChallengeDefinition(
            id = "task_first_post",
            title = "Upload first post",
            subtitle = "Publish your very first photo or reel",
            rewardCoins = 50L,
            type = "DAILY",
            targetValue = 1L
        ),
        ChallengeDefinition(
            id = "task_three_stories",
            title = "Upload 3 stories",
            subtitle = "Keep your audience engaged with 3 stories",
            rewardCoins = 30L,
            type = "DAILY",
            targetValue = 3L
        ),
        ChallengeDefinition(
            id = "task_100_likes",
            title = "Get 100 likes",
            subtitle = "Reach 100 total likes across your content",
            rewardCoins = 50L,
            type = "DAILY",
            targetValue = 100L
        ),
        ChallengeDefinition(
            id = "task_1k_views",
            title = "Get 1,000 views",
            subtitle = "Reach 1,000 views on your reels",
            rewardCoins = 100L,
            type = "WEEKLY",
            targetValue = 1_000L
        ),
        ChallengeDefinition(
            id = "task_1k_followers",
            title = "Reach 1K followers",
            subtitle = "Grow your community to 1,000 followers",
            rewardCoins = 250L,
            type = "WEEKLY",
            targetValue = 1_000L
        ),
        ChallengeDefinition(
            id = "task_5_challenges",
            title = "Complete 5 challenges",
            subtitle = "Claim rewards from 5 creator challenges",
            rewardCoins = 150L,
            type = "WEEKLY",
            targetValue = 5L
        ),
        ChallengeDefinition(
            id = "task_viral_24h",
            title = "Become viral in 24 hours",
            subtitle = "Trigger a Viral Boost on any Reel",
            rewardCoins = 400L,
            type = "SPECIAL",
            targetValue = 1L
        ),
        ChallengeDefinition(
            id = "task_10k_followers",
            title = "Reach 10K followers",
            subtitle = "Unlock Verified-Style Influencer status",
            rewardCoins = 600L,
            type = "SPECIAL",
            targetValue = 10_000L
        ),
        ChallengeDefinition(
            id = "task_50k_reel_views",
            title = "Get 50K reel views",
            subtitle = "Hit 50,000 total views across your reels",
            rewardCoins = 800L,
            type = "SPECIAL",
            targetValue = 50_000L
        ),
        ChallengeDefinition(
            id = "task_celeb_reply",
            title = "Get a celebrity to reply",
            subtitle = "Start a simulated DM with any celebrity",
            rewardCoins = 300L,
            type = "EVENT",
            targetValue = 1L
        ),
        ChallengeDefinition(
            id = "task_collab_influencer",
            title = "Collaborate with an influencer",
            subtitle = "Chat with an influencer or tag them in a post",
            rewardCoins = 350L,
            type = "EVENT",
            targetValue = 1L
        ),
        ChallengeDefinition(
            id = "task_5_sponsored",
            title = "Complete 5 sponsored posts",
            subtitle = "Deliver 5 brand sponsorship posts",
            rewardCoins = 1_500L,
            type = "EVENT",
            targetValue = 5L
        ),
        ChallengeDefinition(
            id = "task_profile_complete",
            title = "Complete your creator profile",
            subtitle = "Add bio, category, cover photo & interests",
            rewardCoins = 40L,
            type = "DAILY",
            targetValue = 1L
        ),
        ChallengeDefinition(
            id = "task_photo_challenge",
            title = "Photography Challenge",
            subtitle = "Publish a high-quality photo with #photography or location",
            rewardCoins = 75L,
            type = "WEEKLY",
            targetValue = 1L
        ),
        ChallengeDefinition(
            id = "task_gaming_challenge",
            title = "Gaming Creator Challenge",
            subtitle = "Share a gaming Reel, post, or live highlight",
            rewardCoins = 85L,
            type = "WEEKLY",
            targetValue = 1L
        ),
        ChallengeDefinition(
            id = "task_music_challenge",
            title = "Music & Audio Challenge",
            subtitle = "Publish a Reel featuring a trending soundtrack",
            rewardCoins = 85L,
            type = "WEEKLY",
            targetValue = 1L
        ),
        ChallengeDefinition(
            id = "task_fitness_challenge",
            title = "Fitness & Wellness Challenge",
            subtitle = "Post fitness, training, or lifestyle motivation content",
            rewardCoins = 80L,
            type = "WEEKLY",
            targetValue = 1L
        ),
        ChallengeDefinition(
            id = "task_community_challenge",
            title = "Community Builder Challenge",
            subtitle = "Join or create a FameGram Community & participate",
            rewardCoins = 70L,
            type = "WEEKLY",
            targetValue = 1L
        ),
        ChallengeDefinition(
            id = "task_first_live",
            title = "First Successful Live Stream",
            subtitle = "Go live and welcome your first real or simulated audience",
            rewardCoins = 120L,
            type = "SPECIAL",
            targetValue = 1L
        )
    )

    data class CreatorAchievementStatus(
        val id: String,
        val title: String,
        val description: String,
        val rewardCoins: Long,
        val achieved: Boolean,
        val progressRatio: Float
    )

    fun evaluateZeroToStarAchievements(
        profile: PlayerProfile,
        postsCount: Int,
        hasViralReel: Boolean,
        hasCollab: Boolean,
        hasBrandOffer: Boolean,
        hasCompletedLive: Boolean
    ): List<CreatorAchievementStatus> = listOf(
        CreatorAchievementStatus(
            "ach_first_post", "First Post", "Publish your very first photo, video, or Reel", 50L,
            postsCount >= 1, (postsCount.coerceAtMost(1)).toFloat()
        ),
        CreatorAchievementStatus(
            "ach_10_followers", "First 10 Followers", "Earn your first 10 organic followers", 35L,
            profile.followerCount >= 10L, (profile.followerCount / 10f).coerceIn(0f, 1f)
        ),
        CreatorAchievementStatus(
            "ach_100_followers", "First 100 Followers", "Grow your audience to 100 followers", 50L,
            profile.followerCount >= 100L, (profile.followerCount / 100f).coerceIn(0f, 1f)
        ),
        CreatorAchievementStatus(
            "ach_1k_followers", "First 1,000 Followers", "Reach Rising Creator status at 1K followers", 250L,
            profile.followerCount >= 1_000L, (profile.followerCount / 1_000f).coerceIn(0f, 1f)
        ),
        CreatorAchievementStatus(
            "ach_10k_followers", "First 10,000 Followers", "Unlock Verified-Style Creator status", 1_000L,
            profile.followerCount >= 10_000L, (profile.followerCount / 10_000f).coerceIn(0f, 1f)
        ),
        CreatorAchievementStatus(
            "ach_viral_reel", "First Viral Reel", "Trigger an organic viral discovery surge on a Reel", 400L,
            hasViralReel, if (hasViralReel) 1f else 0f
        ),
        CreatorAchievementStatus(
            "ach_first_collab", "First Collaboration", "Partner with a fellow creator or influencer", 350L,
            hasCollab, if (hasCollab) 1f else 0f
        ),
        CreatorAchievementStatus(
            "ach_first_brand", "First Brand Opportunity", "Receive or complete your first brand sponsorship", 200L,
            hasBrandOffer, if (hasBrandOffer) 1f else 0f
        ),
        CreatorAchievementStatus(
            "ach_first_live", "First Successful Live Stream", "Host a live broadcast and engage viewers", 120L,
            hasCompletedLive, if (hasCompletedLive) 1f else 0f
        )
    )

    val TRENDING_AUDIOS: List<TrendingAudio> = listOf(
        TrendingAudio("aud_1", "Midnight Neon Pulse", "Kairo Beats", 24, "Trending #1"),
        TrendingAudio("aud_2", "Golden Hour Lo-Fi", "Aanya Studio", 18, "Aesthetic"),
        TrendingAudio("aud_3", "Mumbai Monsoon Groove", "Rhythm Collective", 22, "Viral Reels"),
        TrendingAudio("aud_4", "Velvet Runway Synth", "Maison Nova", 15, "Fashion"),
        TrendingAudio("aud_5", "Sunset Horizon Drop", "DJ Solis", 20, "Travel")
    )

    val SPONSORSHIP_TEMPLATES: List<SponsorshipTemplate> = listOf(
        SponsorshipTemplate(
            id = "sp_cafe_roast",
            brandName = "Solstice Cold Brew",
            category = "Food",
            campaignTitle = "Morning Creator Ritual",
            description = "Share a lifestyle photo featuring your studio coffee routine.",
            deliverableType = "PHOTO",
            requiredPosts = 1L,
            rewardCoins = 180L,
            reputationBoost = 8L,
            minFollowers = 0L,
            minReputation = 10L,
            deadlineDays = 5L
        ),
        SponsorshipTemplate(
            id = "sp_fit_pulse",
            brandName = "Aether Athletics",
            category = "Fitness",
            campaignTitle = "7-Day Energy Drop",
            description = "Publish 1 dynamic Reel showcasing activewear in motion.",
            deliverableType = "REEL",
            requiredPosts = 1L,
            rewardCoins = 420L,
            reputationBoost = 14L,
            minFollowers = 500L,
            minReputation = 12L,
            deadlineDays = 7L
        ),
        SponsorshipTemplate(
            id = "sp_nova_tech",
            brandName = "NovaTech Audio",
            category = "Technology",
            campaignTitle = "Studio Buds Pro Unboxing",
            description = "Create 1 Reel reviewing wireless studio audio quality.",
            deliverableType = "REEL",
            requiredPosts = 1L,
            rewardCoins = 950L,
            reputationBoost = 22L,
            minFollowers = 2_500L,
            minReputation = 20L,
            deadlineDays = 7L
        ),
        SponsorshipTemplate(
            id = "sp_velour_fashion",
            brandName = "Maison Velour",
            category = "Fashion",
            campaignTitle = "Autumn Streetwear Edit",
            description = "Publish 2 curated fashion photos tagging Maison Velour.",
            deliverableType = "PHOTO",
            requiredPosts = 2L,
            rewardCoins = 2_400L,
            reputationBoost = 35L,
            minFollowers = 10_000L,
            minReputation = 30L,
            deadlineDays = 10L
        ),
        SponsorshipTemplate(
            id = "sp_hyper_gaming",
            brandName = "Vortex Pro Gaming",
            category = "Gaming",
            campaignTitle = "UltraFrame Handheld Spotlight",
            description = "Drop 2 high-energy Reels testing the new flagship handheld.",
            deliverableType = "REEL",
            requiredPosts = 2L,
            rewardCoins = 6_500L,
            reputationBoost = 50L,
            minFollowers = 50_000L,
            minReputation = 45L,
            deadlineDays = 12L
        ),
        SponsorshipTemplate(
            id = "sp_azure_travel",
            brandName = "Azure Escapes",
            category = "Travel",
            campaignTitle = "Mediterranean Sunset Residency",
            description = "Capture 2 travel stories & posts from the coastal collection.",
            deliverableType = "PHOTO",
            requiredPosts = 2L,
            rewardCoins = 18_000L,
            reputationBoost = 75L,
            minFollowers = 100_000L,
            minReputation = 60L,
            deadlineDays = 14L
        ),
        SponsorshipTemplate(
            id = "sp_lumiere_luxury",
            brandName = "Lumiere Horlogerie",
            category = "Luxury",
            campaignTitle = "Global Ambassador Film",
            description = "Headline an international Reel showcase for the midnight timepiece.",
            deliverableType = "REEL",
            requiredPosts = 2L,
            rewardCoins = 65_000L,
            reputationBoost = 120L,
            minFollowers = 1_000_000L,
            minReputation = 100L,
            deadlineDays = 14L
        ),
        SponsorshipTemplate(
            id = "sp_cine_global",
            brandName = "Starlight Pictures",
            category = "Entertainment",
            campaignTitle = "World Premiere Red Carpet",
            description = "Host 3 premiere Reels with global entertainment coverage.",
            deliverableType = "REEL",
            requiredPosts = 3L,
            rewardCoins = 220_000L,
            reputationBoost = 200L,
            minFollowers = 10_000_000L,
            minReputation = 180L,
            deadlineDays = 21L
        )
    )

    fun currentMilestoneFor(followers: Long): MilestoneDefinition? {
        return MILESTONES.lastOrNull { followers >= it.requiredFollowers }
    }

    fun nextMilestoneFor(followers: Long): MilestoneDefinition? {
        return MILESTONES.firstOrNull { followers < it.requiredFollowers }
    }

    fun badgeTierFor(followers: Long): String {
        return currentMilestoneFor(followers)?.badgeTier ?: "NONE"
    }

    fun calculateChallengeProgress(
        taskId: String,
        profile: PlayerProfile,
        postsCount: Int,
        storiesCount: Int,
        hasViralReel: Boolean,
        hasCelebChat: Boolean,
        hasInfluencerCollab: Boolean,
        completedSponsoredPosts: Int
    ): Long {
        return when (taskId) {
            "task_daily_login" -> if (profile.dailyLoginStreak >= 1L) 1L else 0L
            "task_first_post" -> postsCount.toLong()
            "task_three_stories" -> storiesCount.toLong()
            "task_100_likes" -> profile.totalLikes
            "task_1k_views" -> profile.totalReelViews
            "task_1k_followers" -> profile.followerCount
            "task_5_challenges" -> profile.completedTaskIds.count { it != "task_5_challenges" }.toLong()
            "task_viral_24h" -> if (hasViralReel) 1L else 0L
            "task_10k_followers" -> profile.followerCount
            "task_50k_reel_views" -> profile.totalReelViews
            "task_celeb_reply" -> if (hasCelebChat) 1L else 0L
            "task_collab_influencer" -> if (hasInfluencerCollab) 1L else 0L
            "task_5_sponsored" -> completedSponsoredPosts.toLong()
            "task_profile_complete" -> if (profile.bio.isNotBlank() && profile.interests.isNotEmpty() && profile.coverBannerPreset.isNotBlank()) 1L else 0L
            "task_photo_challenge" -> if (postsCount >= 1) 1L else 0L
            "task_gaming_challenge" -> if (postsCount >= 1 && (profile.category.contains("Gaming", true) || profile.interests.any { it.contains("Gaming", true) })) 1L else 0L
            "task_music_challenge" -> if (profile.totalReelViews >= 100L || profile.interests.any { it.contains("Music", true) }) 1L else 0L
            "task_fitness_challenge" -> if (postsCount >= 1 && (profile.category.contains("Fitness", true) || profile.interests.any { it.contains("Fitness", true) })) 1L else 0L
            "task_community_challenge" -> if (profile.joinedCommunityIds.isNotEmpty()) 1L else 0L
            "task_first_live" -> if (profile.totalReach >= 500L) 1L else 0L
            else -> 0L
        }
    }
}
