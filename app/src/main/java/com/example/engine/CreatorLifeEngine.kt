package com.example.engine

import com.example.data.*
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

data class HookGradeResult(
    val score: Int,
    val label: String,
    val tips: List<String>
)

data class NegotiationResult(
    val accepted: Boolean,
    val walkedAway: Boolean,
    val finalOfferCoins: Long,
    val message: String
)

data class TaxFilingSummary(
    val grossIncome: Long,
    val deductions: Long,
    val taxableAmount: Long,
    val taxRatePct: Int,
    val taxDue: Long
)

data class MediaKitSummary(
    val connections: Long,
    val avgReachPerPost: Long,
    val auraScore: Int,
    val level: Int,
    val niche: String,
    val suggestedPostRateCoins: Long,
    val suggestedReelRateCoins: Long,
    val suggestedLiveRateCoins: Long
)

object CreatorLifeEngine {

    const val MAX_PINNED_POSTS = 3
    const val BASE_MAX_STAFF = 4
    const val PRO_MAX_STAFF = 5

    fun maxStaffSlots(isPro: Boolean): Int = if (isPro) PRO_MAX_STAFF else BASE_MAX_STAFF

    fun xpRequiredForLevel(level: Int): Long {
        val lvl = level.coerceIn(1, 50)
        return 120L + (lvl - 1L) * 95L + ((lvl - 1L) * (lvl - 1L)) * 12L
    }

    fun computeLevelFromXp(xp: Long): Int {
        var lvl = 1
        var remaining = xp.coerceAtLeast(0L)
        while (lvl < 50) {
            val need = xpRequiredForLevel(lvl)
            if (remaining >= need) {
                remaining -= need
                lvl += 1
            } else {
                break
            }
        }
        return lvl
    }

    fun levelTitle(level: Int): String = when {
        level >= 45 -> "Global Legend"
        level >= 35 -> "Media Mogul"
        level >= 25 -> "Culture Icon"
        level >= 15 -> "Viral Architect"
        level >= 8 -> "Rising Creator"
        level >= 3 -> "Momentum Builder"
        else -> "Day One Creator"
    }

    fun gradePostCaption(
        caption: String,
        mediaType: String,
        energy: Int,
        gear: List<StudioGearItem>,
        mood: AlgorithmMood,
        trends: List<TrendTag>,
        staff: List<StaffMember>
    ): HookGradeResult {
        val clean = caption.trim()
        var score = 28
        val tips = mutableListOf<String>()

        if (clean.length >= 20) score += 12 else tips.add("Write a punchier hook (20+ chars).")
        if (clean.length >= 70) score += 8
        if (clean.contains("?") || clean.contains("!")) score += 8 else tips.add("Add a question or punchline for more Echoes.")
        if (clean.contains("#")) score += 7 else tips.add("Include a trending hashtag.")

        val matchedTrend = trends.any { it.isHot && clean.contains(it.tag, ignoreCase = true) }
        if (matchedTrend) score += 14 else tips.add("Use a hot Radar tag for surge reach.")

        val moodMatches = when (mood) {
            AlgorithmMood.MOTION_WAVE -> mediaType == "REEL"
            AlgorithmMood.PHOTO_GALLERY -> mediaType == "PHOTO"
            AlgorithmMood.STORY_HOURS -> clean.length >= 70
            AlgorithmMood.LIVE_PRIME -> mediaType == "LIVE"
        }
        if (moodMatches) score += 10 else tips.add("Algorithm favors ${mood.displayName} right now.")

        val camBonus = gear.firstOrNull { it.type == GearType.CAMERA }?.level ?: 0
        val lightBonus = gear.firstOrNull { it.type == GearType.LIGHTING }?.level ?: 0
        val thumbLevel = staff.firstOrNull { it.role == StaffRole.THUMBNAIL_ARTIST }?.level ?: 0
        score += camBonus * 3 + lightBonus * 2 + thumbLevel * 3

        if (energy < 25) {
            score -= 14
            tips.add("Low Energy hurts creativity — recharge first.")
        }

        val finalScore = score.coerceIn(10, 100)
        val label = when {
            finalScore >= 85 -> "Viral Hook"
            finalScore >= 68 -> "Strong"
            finalScore >= 48 -> "Decent"
            else -> "Weak Hook"
        }
        return HookGradeResult(finalScore, label, tips.take(3))
    }

    fun evaluateNegotiation(
        deal: BrandDeal,
        requestedCoins: Long,
        auraScore: Int,
        staff: List<StaffMember>,
        difficulty: DifficultyMode,
        random: Random = Random.Default
    ): NegotiationResult {
        val base = deal.basePayoutCoins.coerceAtLeast(1L)
        val clampedReq = requestedCoins.coerceAtLeast(base)
        val ratio = clampedReq.toDouble() / base.toDouble()
        val managerLevel = staff.firstOrNull { it.role == StaffRole.TALENT_MANAGER }?.level ?: 0
        val managerBonus = managerLevel * 0.11
        val auraBonus = ((auraScore - 50) / 100.0) * 0.25
        val diffPenalty = if (difficulty == DifficultyMode.HARDCORE) 0.12 else 0.0

        val acceptChance = (1.18 - (ratio - 1.0) * 1.45 + managerBonus + auraBonus - diffPenalty)
            .coerceIn(0.08, 0.96)
        val roll = random.nextDouble()
        return when {
            roll <= acceptChance -> NegotiationResult(
                accepted = true,
                walkedAway = false,
                finalOfferCoins = clampedReq,
                message = "${deal.brandName} accepted your counter-offer of $clampedReq coins!"
            )
            ratio > 1.55 + managerBonus -> NegotiationResult(
                accepted = false,
                walkedAway = true,
                finalOfferCoins = 0L,
                message = "${deal.brandName} walked away — your ask was too steep."
            )
            else -> {
                val compromise = (base * (1.0 + (ratio - 1.0) * 0.45)).roundToLong().coerceAtLeast(base)
                NegotiationResult(
                    accepted = true,
                    walkedAway = false,
                    finalOfferCoins = compromise,
                    message = "${deal.brandName} countered back at $compromise coins and locked the deal."
                )
            }
        }
    }

    fun tickStocks(
        stocks: List<StockAsset>,
        difficulty: DifficultyMode,
        random: Random = Random.Default
    ): List<StockAsset> = stocks.map { stock ->
        val vol = stock.volatilityPct + if (difficulty == DifficultyMode.HARDCORE) 3 else 0
        val swingPct = random.nextInt(-vol, vol + 1) / 100.0
        val nextPrice = maxOf(5L, (stock.price * (1.0 + swingPct)).roundToLong())
        stock.copy(prevPrice = stock.price, price = nextPrice)
    }

    fun stockTradeFee(subtotal: Long, isPro: Boolean): Long {
        if (isPro) return 0L // VIP Pro perk: zero-fee stock trades!
        return maxOf(1L, (subtotal * 0.02).roundToLong())
    }

    fun calculateDividendPayout(stocks: List<StockAsset>, holdings: List<StockHolding>): Long {
        var total = 0L
        for (h in holdings) {
            val asset = stocks.firstOrNull { it.ticker == h.ticker } ?: continue
            if (h.shares <= 0L || asset.dividendPct <= 0.0) continue
            val value = h.shares * asset.price
            total += (value * (asset.dividendPct / 100.0)).roundToLong()
        }
        return total
    }

    fun computeTaxFiling(grossIncome: Long, deductions: Long, difficulty: DifficultyMode): TaxFilingSummary {
        val gross = grossIncome.coerceAtLeast(0L)
        val ded = deductions.coerceIn(0L, gross)
        val taxable = (gross - ded).coerceAtLeast(0L)
        val rate = when {
            difficulty == DifficultyMode.HARDCORE && taxable > 5_000L -> 24
            taxable > 10_000L -> 20
            taxable > 2_000L -> 14
            taxable > 500L -> 8
            else -> 0
        }
        val due = (taxable * rate / 100.0).roundToLong()
        return TaxFilingSummary(gross, ded, taxable, rate, due)
    }

    fun maxLoanLimit(followers: Long, creditScore: Int): Long {
        val base = when {
            followers >= 1_000_000L -> 50_000L
            followers >= 100_000L -> 15_000L
            followers >= 10_000L -> 5_000L
            followers >= 500L -> 1_500L
            else -> 400L
        }
        val creditMult = when {
            creditScore >= 760 -> 1.5
            creditScore >= 680 -> 1.0
            creditScore >= 580 -> 0.7
            else -> 0.35
        }
        return (base * creditMult).roundToLong()
    }

    fun fanClubPeriodPayout(state: FanClubState): Long {
        if (!state.enabled) return 0L
        return state.bronzeMembers * state.bronzePrice +
            state.silverMembers * state.silverPrice +
            state.goldMembers * state.goldPrice
    }

    fun checkVerificationEligibility(
        followers: Long,
        auraScore: Int,
        postsCount: Long,
        streakDays: Int
    ): Pair<Boolean, List<String>> {
        val missing = mutableListOf<String>()
        if (followers < 10_000L) missing.add("Need 10000+ Connections (current: $followers)")
        if (auraScore < 65) missing.add("Need 65+ Aura score (current: $auraScore)")
        if (postsCount < 5L) missing.add("Publish 5+ Moments (current: $postsCount)")
        if (streakDays < 2) missing.add("Maintain a 2+ day streak (current: $streakDays)")
        return missing.isEmpty() to missing
    }

    fun prShieldReduction(staff: List<StaffMember>): Double {
        val prLevel = staff.firstOrNull { it.role == StaffRole.PR_AGENT }?.level ?: 0
        return (prLevel * 0.14).coerceAtMost(0.65)
    }

    fun teamReachMultiplier(staff: List<StaffMember>, gear: List<StudioGearItem>): Double {
        val editorLevel = staff.firstOrNull { it.role == StaffRole.EDITOR }?.level ?: 0
        val rigLevel = gear.firstOrNull { it.type == GearType.RIG }?.level ?: 0
        return 1.0 + editorLevel * 0.10 + rigLevel * 0.08
    }

    fun computeNetWorth(coins: Long, state: CreatorLifeState): Long {
        val stockValue = state.holdings.sumOf { h ->
            val p = state.stocks.firstOrNull { it.ticker == h.ticker }?.price ?: h.avgBuyPrice
            h.shares * p
        }
        val savings = state.savingsGoals.sumOf { it.depositedCoins }
        val estates = state.estates.filter { it.owned }.sumOf { it.currentValue }
        val garage = state.vehicles.filter { it.owned }.sumOf { it.buyPrice }
        val debt = state.loans.sumOf { it.remainingCoins }
        return (coins + stockValue + savings + estates + garage - debt).coerceAtLeast(0L)
    }

    fun buildMediaKit(
        followers: Long,
        auraScore: Int,
        level: Int,
        niche: String
    ): MediaKitSummary {
        val avgReach = if (followers <= 0L) 0L else (followers * (0.42 + auraScore / 400.0)).roundToLong()
        val baseRate = maxOf(15L, (followers * 0.008 * (1.0 + auraScore / 150.0)).roundToLong())
        return MediaKitSummary(
            connections = followers,
            avgReachPerPost = avgReach,
            auraScore = auraScore,
            level = level,
            niche = niche.ifBlank { "Lifestyle" },
            suggestedPostRateCoins = baseRate,
            suggestedReelRateCoins = (baseRate * 1.45).roundToLong(),
            suggestedLiveRateCoins = (baseRate * 2.1).roundToLong()
        )
    }

    fun buildLeaderboard(
        playerHandle: String,
        playerName: String,
        playerRegion: String,
        playerFollowers: Long,
        playerNetWorth: Long
    ): List<LeaderboardEntry> {
        val seeds = listOf(
            Triple("nova.empire", "Nova Sterling", 24_500_000L),
            Triple("kai.visuals", "Kai Vale", 14_200_000L),
            Triple("elena.lux", "Elena Lux", 9_800_000L),
            Triple("aarav.creates", "Aarav Rao", 6_400_000L),
            Triple("mira.travels", "Mira Chen", 4_100_000L),
            Triple("vikram.fit", "Vikram Malhotra", 2_600_000L),
            Triple("aria.music", "Aria Sound", 1_450_000L),
            Triple("jin.street", "Jin Park", 820_000L),
            Triple("rohan.tech", "Rohan Kapoor", 340_000L),
            Triple("tara.art", "Tara Sen", 125_000L),
            Triple("diya.glow", "Diya Mehta", 42_000L),
            Triple("noah.frames", "Noah Brooks", 9_500L),
            Triple("kabir.drops", "Kabir Gill", 2_100L),
            Triple("ananya.vlogs", "Ananya Verma", 480L)
        )
        val regions = listOf("India", "USA", "UK", "Japan", "Global", "UAE")
        val niches = listOf("Lifestyle", "Film", "Luxury", "Tech", "Travel", "Fitness", "Music")
        val list = seeds.mapIndexed { idx, (handle, name, fol) ->
            LeaderboardEntry(
                rank = 0,
                handle = handle,
                displayName = name,
                region = regions[idx % regions.size],
                niche = niches[idx % niches.size],
                followers = fol,
                netWorth = (fol * 1.4).roundToLong() + 500L
            )
        }.toMutableList()
        list.add(
            LeaderboardEntry(
                rank = 0,
                handle = playerHandle.ifBlank { "creator" },
                displayName = playerName.ifBlank { "You" },
                region = playerRegion.ifBlank { "India" },
                niche = "Creator",
                followers = playerFollowers,
                netWorth = playerNetWorth,
                isPlayer = true
            )
        )
        return list.sortedByDescending { it.followers }.mapIndexed { idx, item ->
            item.copy(rank = idx + 1)
        }
    }

    fun evaluateTrophies(
        trophies: List<TrophyItem>,
        followers: Long,
        coins: Long,
        netWorth: Long,
        posts: Long,
        lives: Long,
        dealsCompleted: Long,
        staffCount: Int,
        estatesOwned: Int,
        vehiclesOwned: Int,
        isVerified: Boolean,
        level: Int,
        streakDays: Int
    ): List<TrophyItem> = trophies.map { t ->
        if (t.unlocked) return@map t
        val hit = when (t.id) {
            "t_first_post" -> posts >= 1L
            "t_ten_posts" -> posts >= 10L
            "t_100_fol" -> followers >= 100L
            "t_1k_fol" -> followers >= 1_000L
            "t_10k_fol" -> followers >= 10_000L
            "t_100k_fol" -> followers >= 100_000L
            "t_1m_fol" -> followers >= 1_000_000L
            "t_10m_fol" -> followers >= 10_000_000L
            "t_first_live" -> lives >= 1L
            "t_five_lives" -> lives >= 5L
            "t_first_deal" -> dealsCompleted >= 1L
            "t_five_deals" -> dealsCompleted >= 5L
            "t_first_staff" -> staffCount >= 1
            "t_full_team" -> staffCount >= 4
            "t_first_estate" -> estatesOwned >= 1
            "t_first_car" -> vehiclesOwned >= 1
            "t_verified" -> isVerified
            "t_coin_1k" -> coins >= 1_000L
            "t_coin_10k" -> coins >= 10_000L
            "t_nw_50k" -> netWorth >= 50_000L
            "t_lvl_5" -> level >= 5
            "t_lvl_15" -> level >= 15
            "t_lvl_30" -> level >= 30
            "t_streak_7" -> streakDays >= 7
            else -> false
        }
        if (hit) t.copy(unlocked = true) else t
    }

    fun defaultState(nowEpochMs: Long = System.currentTimeMillis()): CreatorLifeState = CreatorLifeState(
        challenges = listOf(
            ChallengeItem("ch_1", "Late Night Aesthetics", "#NightFrame", 60L, 45),
            ChallengeItem("ch_2", "60-Second Glow Up", "#FameGlow", 90L, 65),
            ChallengeItem("ch_3", "Behind The Setup", "#DeskSetup", 55L, 40)
        ),
        trends = listOf(
            TrendTag("#FameGlow", "Lifestyle", 78, true),
            TrendTag("#NightFrame", "Photography", 64, true),
            TrendTag("#CreatorLife", "Vlogs", 49, true),
            TrendTag("#BuildInPublic", "Business", 35, true),
            TrendTag("#OldFilter", "Retro", -22, false)
        ),
        collabs = listOf(
            CollabInviteItem("cl_1", "Maya Lin", "maya.lens", "Travel", 12_500L, 35L, 180L),
            CollabInviteItem("cl_2", "Devon Fit", "devon.fit", "Fitness", 48_000L, 90L, 620L),
            CollabInviteItem("cl_3", "Kai Vale", "kai.visuals", "Film", 420_000L, 320L, 4_200L)
        ),
        deals = listOf(
            BrandDeal("bd_1", "PulseAudio", "Indie", 0L, 110L, 110L, 120L, 0L, nowEpochMs + 3 * 86_400_000L),
            BrandDeal("bd_2", "NovaWear", "Fashion", 500L, 280L, 280L, 900L, 0L, nowEpochMs + 4 * 86_400_000L),
            BrandDeal("bd_3", "Zenith Tech", "Tech", 5_000L, 850L, 850L, 6_000L, 0L, nowEpochMs + 5 * 86_400_000L),
            BrandDeal("bd_4", "Aurelia Luxury", "Luxury", 50_000L, 3_600L, 3_600L, 45_000L, 0L, nowEpochMs + 6 * 86_400_000L)
        ),
        stocks = listOf(
            StockAsset("FGXM", "FameGram Media", "Social", 120L, 118L, 1.5, 8),
            StockAsset("NVTC", "NovaTech Labs", "Tech", 240L, 245L, 0.8, 12),
            StockAsset("LXRY", "Aurelia Fashion", "Luxury", 180L, 176L, 2.2, 9),
            StockAsset("STRM", "StreamGrid Inc", "Video", 95L, 94L, 1.1, 14),
            StockAsset("CRTR", "Creator Index 50", "Index", 150L, 149L, 2.0, 5)
        ),
        affiliates = listOf(
            AffiliateLink("af_1", "StudioGear Co.", "FAME10", 12, 0L, 0L),
            AffiliateLink("af_2", "Aura Apparel", "CREATOR15", 15, 0L, 0L)
        ),
        bundles = listOf(
            MerchBundle("mb_1", "Creator Starter Kit", 20, 99L, 0L, true),
            MerchBundle("mb_2", "Obsidian Drop Pack", 15, 199L, 0L, false)
        ),
        awards = listOf(
            AwardNomination("aw_1", "Rising Star", 1, "1000+ Connections"),
            AwardNomination("aw_2", "Viral Icon", 1, "10000+ Connections"),
            AwardNomination("aw_3", "Business Mogul", 1, "5000+ Net Worth"),
            AwardNomination("aw_4", "Live King", 1, "3+ On Air Streams")
        ),
        trophies = listOf(
            TrophyItem("t_first_post", "First Spark", "Publish your first Moment", 40L, 4),
            TrophyItem("t_ten_posts", "Consistent Voice", "Publish 10 Moments", 120L, 6),
            TrophyItem("t_100_fol", "Hundred Club", "Reach 100 Connections", 60L, 4),
            TrophyItem("t_1k_fol", "Rising 1K", "Reach 1000 Connections", 180L, 6),
            TrophyItem("t_10k_fol", "Verified Ready", "Reach 10000 Connections", 450L, 8),
            TrophyItem("t_100k_fol", "Silver Plaque", "Reach 100000 Connections", 1_500L, 10),
            TrophyItem("t_1m_fol", "Millionaire Reach", "Reach 1000000 Connections", 6_000L, 14),
            TrophyItem("t_10m_fol", "Global Icon", "Reach 10000000 Connections", 20_000L, 18),
            TrophyItem("t_first_live", "On Air Debut", "Host your first Live stream", 50L, 4),
            TrophyItem("t_five_lives", "Live Regular", "Host 5 Live streams", 180L, 6),
            TrophyItem("t_first_deal", "Signed Talent", "Complete 1 sponsorship deal", 100L, 5),
            TrophyItem("t_five_deals", "Brand Magnet", "Complete 5 sponsorship deals", 500L, 8),
            TrophyItem("t_first_staff", "First Hire", "Recruit your first team member", 80L, 4),
            TrophyItem("t_full_team", "Agency Squad", "Build a 4-person creator team", 400L, 8),
            TrophyItem("t_first_estate", "Keyholder", "Buy your first property", 250L, 6),
            TrophyItem("t_first_car", "First Keys", "Buy your first luxury vehicle", 300L, 6),
            TrophyItem("t_verified", "Blue Tick", "Get officially verified", 600L, 12),
            TrophyItem("t_coin_1k", "Stacks", "Hold 1000 coins at once", 100L, 3),
            TrophyItem("t_coin_10k", "Treasury", "Hold 10000 coins at once", 500L, 6),
            TrophyItem("t_nw_50k", "Mogul Net Worth", "Reach 50000 net worth", 1_200L, 10),
            TrophyItem("t_lvl_5", "Level 5", "Reach Creator Level 5", 90L, 4),
            TrophyItem("t_lvl_15", "Level 15", "Reach Creator Level 15", 350L, 7),
            TrophyItem("t_lvl_30", "Level 30", "Reach Creator Level 30", 1_200L, 10),
            TrophyItem("t_streak_7", "Week Warrior", "Hit a 7-day check-in streak", 200L, 6)
        ),
        gear = GearType.entries.map { StudioGearItem(it, 0) },
        estates = listOf(
            EstateProperty("es_1", "Starter Studio Flat", "Mumbai", 450L, 450L, 4),
            EstateProperty("es_2", "Glass Creator Loft", "Bengaluru", 1_600L, 1_600L, 9),
            EstateProperty("es_3", "Skyline Penthouse", "Dubai", 6_500L, 6_500L, 16),
            EstateProperty("es_4", "FameGram HQ Villa", "Los Angeles", 22_000L, 22_000L, 26)
        ),
        vehicles = listOf(
            LuxuryVehicle("vh_1", "Street Coupe", "Apex", 380L, 4),
            LuxuryVehicle("vh_2", "Obsidian GT", "Veloce", 1_400L, 9),
            LuxuryVehicle("vh_3", "Electric Hypercar", "Solis", 4_800L, 16)
        ),
        wardrobe = listOf(
            WardrobeItem("wd_1", "Carbon Hoodie", "Apparel", 90L, 6),
            WardrobeItem("wd_2", "Minimalist Trench", "Outerwear", 260L, 14),
            WardrobeItem("wd_3", "Chrono Titanium Watch", "Watch", 1_100L, 28)
        ),
        circles = listOf(
            CommunityCircle("cc_1", "Cinematic Filmmakers", "Film", 48_200L),
            CommunityCircle("cc_2", "Brand Builders", "Business", 31_400L),
            CommunityCircle("cc_3", "Daily Vloggers", "Lifestyle", 72_800L),
            CommunityCircle("cc_4", "Tech Reviewers", "Tech", 59_100L)
        ),
        polls = listOf(
            CommunityPoll("pl_1", "Best content format this month?", "Motion Reels", "Photo Carousels", 642L, 388L, rewardCoins = 25L),
            CommunityPoll("pl_2", "Should creators disclose deals early?", "Yes Always", "After Launch", 815L, 219L, rewardCoins = 20L)
        ),
        vaultFolders = listOf(
            VaultFolder("vf_1", "Inspiration"),
            VaultFolder("vf_2", "Collab Ideas")
        ),
        quests = listOf(
            QuestItem("q_post", "Publish a Moment", "Daily", "POST", 0L, 1L, 45L, 50),
            QuestItem("q_story", "Drop a Flash", "Daily", "STORY", 0L, 1L, 30L, 35),
            QuestItem("q_poll", "Vote in a Circle Poll", "Daily", "POLL", 0L, 1L, 25L, 30),
            QuestItem("q_live", "Go On Air Live", "Weekly", "LIVE", 0L, 1L, 120L, 110),
            QuestItem("q_deal", "Close a Brand Deal", "Weekly", "DEAL", 0L, 1L, 180L, 140),
            QuestItem("q_stock", "Trade a Stock", "Weekly", "STOCK", 0L, 1L, 90L, 80)
        ),
        fanMail = listOf(
            FanMailItem("fm_1", "priya.daily", "How did you pick your content niche?", false, "", nowEpochMs - 3_600_000L),
            FanMailItem("fm_2", "leo.design", "What camera gear should beginners buy first?", false, "", nowEpochMs - 7_200_000L)
        ),
        moodLastRotatedEpochMs = nowEpochMs,
        lastTaxCycleEpochMs = nowEpochMs,
        lastWageCycleEpochMs = nowEpochMs,
        lastTickEpochMs = nowEpochMs
    )
}
