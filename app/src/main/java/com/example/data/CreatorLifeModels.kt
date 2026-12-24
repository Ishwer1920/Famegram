package com.example.data

enum class AlgorithmMood(
    val displayName: String,
    val favoredType: String,
    val multiplier: Float,
    val tip: String
) {
    MOTION_WAVE("Motion Wave", "REEL", 1.35f, "Short Motion clips get +35% reach."),
    PHOTO_GALLERY("Photo Gallery", "PHOTO", 1.28f, "Crisp photography posts climb faster."),
    STORY_HOURS("Storytelling Hours", "LONG_CAPTION", 1.25f, "Long captions (70+ chars) earn extra Echoes."),
    LIVE_PRIME("Live Prime", "LIVE", 1.40f, "On Air streams draw +40% crowd hype.")
}

data class ChallengeItem(
    val id: String,
    val title: String,
    val hashtag: String,
    val rewardCoins: Long,
    val bonusXp: Int,
    val completed: Boolean = false
)

data class TrendTag(
    val tag: String,
    val category: String,
    val momentumPct: Int, // positive = rising, negative = fading
    val isHot: Boolean
)

data class ScheduledPostItem(
    val id: String,
    val caption: String,
    val mediaType: String,
    val mediaKey: String,
    val publishAtEpochMs: Long,
    val dateLabel: String,
    val peakBonusPct: Int = 20,
    val published: Boolean = false
)

data class DraftPostItem(
    val id: String,
    val title: String,
    val caption: String,
    val mediaType: String,
    val mediaKey: String,
    val updatedAtMs: Long
)

data class CollabInviteItem(
    val id: String,
    val creatorName: String,
    val handle: String,
    val niche: String,
    val followerCount: Long,
    val feeCoins: Long,
    val estGainConnections: Long,
    val status: String = "OPEN" // OPEN, ACCEPTED, DECLINED
)

data class RivalryEvent(
    val id: String,
    val rivalHandle: String,
    val rivalName: String,
    val accusation: String,
    val severity: Int, // 1..3
    val resolved: Boolean = false
)

data class BrandDeal(
    val id: String,
    val brandName: String,
    val tier: String, // Indie, Tech, Fashion, Luxury
    val minFollowers: Long,
    val basePayoutCoins: Long,
    val negotiatedPayoutCoins: Long,
    val targetViews: Long,
    val progressViews: Long,
    val deadlineEpochMs: Long,
    val status: String = "AVAILABLE" // AVAILABLE, ACTIVE, COMPLETED, FAILED, WALKED_AWAY
)

data class StockAsset(
    val ticker: String,
    val name: String,
    val sector: String,
    val price: Long,
    val prevPrice: Long,
    val dividendPct: Double,
    val volatilityPct: Int
)

data class StockHolding(
    val ticker: String,
    val shares: Long,
    val avgBuyPrice: Long
)

data class SavingsGoal(
    val id: String,
    val title: String,
    val depositedCoins: Long,
    val targetCoins: Long,
    val apyPct: Int,
    val lastAccrualEpochMs: Long
)

data class BankLoan(
    val id: String,
    val principalCoins: Long,
    val remainingCoins: Long,
    val interestPct: Int,
    val nextPaymentEpochMs: Long
)

data class LedgerEntry(
    val id: String,
    val category: String,
    val description: String,
    val amountCoins: Long, // positive = income, negative = expense
    val timestampEpochMs: Long
)

data class AffiliateLink(
    val id: String,
    val brandName: String,
    val code: String,
    val commissionPct: Int,
    val clicks: Long,
    val earnedCoins: Long
)

data class MerchBundle(
    val id: String,
    val title: String,
    val discountPct: Int,
    val priceCoins: Long,
    val unitsSold: Long,
    val active: Boolean
)

data class FanClubState(
    val enabled: Boolean = false,
    val bronzePrice: Long = 10L,
    val silverPrice: Long = 25L,
    val goldPrice: Long = 60L,
    val bronzeMembers: Long = 0L,
    val silverMembers: Long = 0L,
    val goldMembers: Long = 0L,
    val lifetimeCoins: Long = 0L,
    val lastPayoutEpochMs: Long = 0L
)

data class FanGiftItem(
    val id: String,
    val fanHandle: String,
    val giftName: String,
    val coinValue: Long,
    val timestampEpochMs: Long
)

data class FanMailItem(
    val id: String,
    val fanHandle: String,
    val question: String,
    val answered: Boolean = false,
    val answerText: String = "",
    val timestampEpochMs: Long
)

data class AwardNomination(
    val id: String,
    val category: String,
    val season: Int,
    val minScoreLabel: String,
    val won: Boolean = false,
    val ceremonyDone: Boolean = false
)

data class LeaderboardEntry(
    val rank: Int,
    val handle: String,
    val displayName: String,
    val region: String,
    val niche: String,
    val followers: Long,
    val netWorth: Long,
    val isPlayer: Boolean = false
)

data class TrophyItem(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Long,
    val rewardAura: Int,
    val unlocked: Boolean = false,
    val claimed: Boolean = false
)

enum class VerificationStatus {
    NONE, PENDING, VERIFIED, REJECTED
}

enum class StaffRole(
    val title: String,
    val monthlyWage: Long,
    val hireCost: Long,
    val perkSummary: String
) {
    EDITOR("Video Editor", 45L, 90L, "+18% Motion & Moment reach per level"),
    THUMBNAIL_ARTIST("Thumbnail Artist", 35L, 70L, "+14% initial hook score & views"),
    TALENT_MANAGER("Talent Manager", 70L, 140L, "+20% sponsorship payout & deal odds"),
    PR_AGENT("PR Agent", 65L, 130L, "-35% hate-wave loss & faster Aura recovery"),
    SOCIAL_SCHEDULER("Social Scheduler", 40L, 80L, "+15% peak-hour queue bonus")
}

data class StaffMember(
    val id: String,
    val role: StaffRole,
    val name: String,
    val level: Int = 1,
    val morale: Int = 85
)

enum class GearType(
    val title: String,
    val baseCost: Long,
    val maxLevel: Int,
    val perkPerLevel: String
) {
    CAMERA("Cinema Camera", 80L, 5, "+8 quality score & +10% views"),
    LIGHTING("Studio Lighting", 55L, 5, "+6 quality score & +8% Sparks"),
    MIC("Broadcast Mic", 45L, 5, "+10% Live crowd retention"),
    RIG("Editing Rig", 110L, 5, "+12% faster post growth"),
    BACKDROP("Set Backdrop", 65L, 5, "+5 Aura cap & luxury aesthetic")
}

data class StudioGearItem(
    val type: GearType,
    val level: Int = 0
)

data class EstateProperty(
    val id: String,
    val name: String,
    val location: String,
    val buyPrice: Long,
    val currentValue: Long,
    val statusBonus: Int,
    val owned: Boolean = false
)

data class LuxuryVehicle(
    val id: String,
    val name: String,
    val brand: String,
    val buyPrice: Long,
    val auraBoost: Int,
    val owned: Boolean = false
)

data class WardrobeItem(
    val id: String,
    val name: String,
    val slot: String,
    val buyPrice: Long,
    val luxuryPoints: Int,
    val owned: Boolean = false
)

data class VacationPackage(
    val id: String,
    val title: String,
    val destination: String,
    val costCoins: Long,
    val energyRestore: Int,
    val auraBoost: Int
)

data class LifeMilestoneCard(
    val id: String,
    val title: String,
    val prompt: String,
    val choiceALabel: String,
    val choiceBLabel: String,
    val resolved: Boolean = false
)

data class CommunityCircle(
    val id: String,
    val name: String,
    val niche: String,
    val members: Long,
    val joined: Boolean = false,
    val postsCount: Long = 0L
)

data class CommunityPoll(
    val id: String,
    val question: String,
    val optionA: String,
    val optionB: String,
    val votesA: Long,
    val votesB: Long,
    val votedOption: String = "",
    val rewardCoins: Long = 20L
)

data class VaultFolder(
    val id: String,
    val name: String,
    val postIds: List<String> = emptyList()
)

data class TimelineEntry(
    val id: String,
    val category: String,
    val headline: String,
    val detail: String,
    val timestampEpochMs: Long
)

data class QuestItem(
    val id: String,
    val title: String,
    val period: String, // Daily, Weekly
    val metricKey: String, // POST, STORY, LIVE, SALE, STOCK, DEAL, POLL
    val progress: Long,
    val target: Long,
    val rewardCoins: Long,
    val rewardXp: Int,
    val claimed: Boolean = false
)

data class CreatorLifeState(
    val auraScore: Int = 55,
    val energy: Int = 100,
    val isBurnedOut: Boolean = false,
    val xp: Long = 0L,
    val level: Int = 1,
    val dailyStreak: Int = 0,
    val streakFreezeTokens: Int = 1,
    val lastCheckInDayKey: String = "",
    val lastSpinDayKey: String = "",
    val verificationStatus: VerificationStatus = VerificationStatus.NONE,
    val verifiedSinceEpochMs: Long = 0L,
    val algorithmMood: AlgorithmMood = AlgorithmMood.MOTION_WAVE,
    val moodLastRotatedEpochMs: Long = 0L,
    val challenges: List<ChallengeItem> = emptyList(),
    val trends: List<TrendTag> = emptyList(),
    val scheduledPosts: List<ScheduledPostItem> = emptyList(),
    val drafts: List<DraftPostItem> = emptyList(),
    val collabs: List<CollabInviteItem> = emptyList(),
    val activeRivalry: RivalryEvent? = null,
    val pinnedPostIds: List<String> = emptyList(),
    val hiddenCommentTokens: List<String> = emptyList(),
    val abTestWins: Int = 0,
    val remixCount: Int = 0,
    val deals: List<BrandDeal> = emptyList(),
    val stocks: List<StockAsset> = emptyList(),
    val holdings: List<StockHolding> = emptyList(),
    val savingsGoals: List<SavingsGoal> = emptyList(),
    val loans: List<BankLoan> = emptyList(),
    val creditScore: Int = 680,
    val taxableIncomePeriod: Long = 0L,
    val taxDeductionsPeriod: Long = 0L,
    val taxesDueCoins: Long = 0L,
    val lastTaxCycleEpochMs: Long = 0L,
    val lastWageCycleEpochMs: Long = 0L,
    val ledger: List<LedgerEntry> = emptyList(),
    val affiliates: List<AffiliateLink> = emptyList(),
    val bundles: List<MerchBundle> = emptyList(),
    val fanClub: FanClubState = FanClubState(),
    val fanGifts: List<FanGiftItem> = emptyList(),
    val fanMail: List<FanMailItem> = emptyList(),
    val awards: List<AwardNomination> = emptyList(),
    val awardsSeason: Int = 1,
    val trophies: List<TrophyItem> = emptyList(),
    val staff: List<StaffMember> = emptyList(),
    val gear: List<StudioGearItem> = emptyList(),
    val estates: List<EstateProperty> = emptyList(),
    val vehicles: List<LuxuryVehicle> = emptyList(),
    val wardrobe: List<WardrobeItem> = emptyList(),
    val pendingLifeEvent: LifeMilestoneCard? = null,
    val lastVacationEpochMs: Long = 0L,
    val circles: List<CommunityCircle> = emptyList(),
    val polls: List<CommunityPoll> = emptyList(),
    val vaultFolders: List<VaultFolder> = emptyList(),
    val timeline: List<TimelineEntry> = emptyList(),
    val quests: List<QuestItem> = emptyList(),
    val totalPostsTracked: Long = 0L,
    val totalLivesTracked: Long = 0L,
    val totalSalesTracked: Long = 0L,
    val totalDealsCompleted: Long = 0L,
    val lastTickEpochMs: Long = 0L
)
