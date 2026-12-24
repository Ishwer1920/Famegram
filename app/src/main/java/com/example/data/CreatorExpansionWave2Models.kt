package com.example.data

data class ScriptTemplate(val id: String, val title: String, val hook: String, val niche: String, val uses: Int = 0)
data class SeriesSeason(val id: String, val title: String, val episodes: Int = 1, val totalViews: Long = 0L)
data class FactorySupplier(val id: String, val name: String, val region: String, val qualityScore: Int, val unitCostDiscountPct: Int, val cost: Long, val active: Boolean = false)
data class GlobalWarehouse(val id: String, val region: String, val hubCity: String, val stockBoostPct: Int, val cost: Long, val unlocked: Boolean = false)
data class RetailPopup(val id: String, val city: String, val cost: Long, val revenueGenerated: Long = 0L, val open: Boolean = false)
data class B2bContract(val id: String, val client: String, val units: Long, val payoutCoins: Long, val status: String = "OPEN")
data class CompetitorEntry(val name: String, val handle: String, val followers: Long, val niche: String)
data class WorldTourStop(val id: String, val city: String, val venue: String, val minFollowers: Long, val payoutCoins: Long, val completed: Boolean = false)
data class CharityCause(val id: String, val name: String, val donatedCoins: Long = 0L, val auraGainPer100: Int = 2)
data class AmaQuestion(val id: String, val fanName: String, val question: String, val answered: Boolean = false)
data class MenteeRookie(val id: String, val name: String, val handle: String, val progressPct: Int = 0, val graduated: Boolean = false)
data class FanArtEntry(val id: String, val artist: String, val title: String, val votes: Int = 0, val crowned: Boolean = false)
data class CreatorToken(val symbol: String, val name: String, val priceCoins: Double, val held: Double = 0.0)
data class AngelStartup(val id: String, val name: String, val sector: String, val buyInCoins: Long, val investedCoins: Long = 0L, val multiplePct: Int = 100)
data class RentalProperty(val id: String, val name: String, val cost: Long, val incomePerTick: Long, val owned: Boolean = false)
data class RenewalReminder(val id: String, val brand: String, val daysLeft: Int, val renewed: Boolean = false)
data class LegacyCapsule(val id: String, val message: String, val sealedAtEpochMs: Long)

data class Wave2State(
    // Pillar A: Studio & Production (11)
    val scriptTemplates: List<ScriptTemplate> = defaultScripts(),
    val selectedColorGrade: String = "Obsidian Cinema",
    val bRollClips: Int = 4,
    val thumbnailTitleA: String = "I Tried The Viral Challenge",
    val thumbnailTitleB: String = "24 Hours Living Like A Billionaire",
    val lastThumbnailWinner: String = "",
    val optimalUploadHour: String = "7:00 PM Peak",
    val seriesList: List<SeriesSeason> = listOf(SeriesSeason("ser_1", "Creator Diaries", 3, 1200L)),
    val multiCamLevel: Int = 1,
    val soundFxUnlocked: List<String> = listOf("Pop Whoosh", "Bass Drop"),
    val subtitleAutoSync: Boolean = true,
    val sponsorScriptSlotText: String = "",
    val calendarPostsThisWeek: List<Int> = listOf(1, 0, 2, 1, 0, 1, 2),

    // Pillar B: Global Business & Supply Chain (11)
    val suppliers: List<FactorySupplier> = defaultSuppliers(),
    val warehouses: List<GlobalWarehouse> = defaultWarehouses(),
    val shippingSpeedTier: String = "Standard",
    val dynamicPriceMultiplierPct: Int = 100,
    val warrantyReserveCoins: Long = 0L,
    val popups: List<RetailPopup> = defaultPopups(),
    val seedingCampaignRuns: Int = 0,
    val b2bContracts: List<B2bContract> = defaultB2b(),
    val competitors: List<CompetitorEntry> = defaultCompetitors(),
    val trademarkFiled: Boolean = false,
    val franchiseLicensesSold: Int = 0,

    // Pillar C: Press, Fame & Legacy (11)
    val pressConferencesHeld: Int = 0,
    val documentaryStatus: String = "UNANNOUNCED",
    val bookTitle: String = "",
    val bookSalesCoins: Long = 0L,
    val speakingBookings: Int = 0,
    val worldTourStops: List<WorldTourStop> = defaultTourStops(),
    val walkOfFameUnlocked: Boolean = false,
    val charities: List<CharityCause> = defaultCharities(),
    val fameConHostedCount: Int = 0,
    val hallOfFameInducted: Boolean = false,
    val legacyCapsules: List<LegacyCapsule> = emptyList(),
    val forbesRankLabel: String = "Unranked",

    // Pillar D: Community & Social Depth (11)
    val superfanShoutoutsSent: Int = 0,
    val fanArtEntries: List<FanArtEntry> = defaultFanArt(),
    val amaQueue: List<AmaQuestion> = defaultAma(),
    val mentees: List<MenteeRookie> = defaultMentees(),
    val collabSplitPct: Int = 50,
    val challengeLeagueWins: Int = 0,
    val reactionQueueCount: Int = 3,
    val btsExclusiveCount: Int = 0,
    val birthdaysCelebrated: Int = 0,
    val activeVoiceLounge: String = "",
    val moderatorTeamCount: Int = 0,

    // Pillar E: Wealth, Tech & Automation (11)
    val tokens: List<CreatorToken> = defaultTokens(),
    val angelStartups: List<AngelStartup> = defaultStartups(),
    val rentalProperties: List<RentalProperty> = defaultRentals(),
    val taxShieldActive: Boolean = false,
    val gearInsuranceActive: Boolean = false,
    val autoRepostEnabled: Boolean = false,
    val exportedReportsCount: Int = 0,
    val selectedCaptionIdea: String = "",
    val cpmTierLevel: Int = 1,
    val renewalReminders: List<RenewalReminder> = defaultRenewals(),
    val ipoReadinessPct: Int = 0
)

private fun defaultScripts() = listOf(
    ScriptTemplate("sc_1", "Hook-Story-Offer", "Wait until you see what happened in 60 seconds...", "Viral"),
    ScriptTemplate("sc_2", "Day In The Life", "5:30 AM studio run before the drop goes live.", "Lifestyle"),
    ScriptTemplate("sc_3", "Gear Breakdown", "Every camera & lens inside my creator studio.", "Tech"),
    ScriptTemplate("sc_4", "Product Teaser", "We sold out fast last time — this drop is bigger.", "Business")
)

private fun defaultSuppliers() = listOf(
    FactorySupplier("sup_in", "Surat Apparel Co.", "India", 82, 12, 180L, active = true),
    FactorySupplier("sup_pt", "Porto Knit Labs", "EU", 93, 18, 420L),
    FactorySupplier("sup_jp", "Osaka Tech Foundry", "APAC", 97, 25, 900L)
)

private fun defaultWarehouses() = listOf(
    GlobalWarehouse("wh_in", "India", "Mumbai Hub", 20, 220L),
    GlobalWarehouse("wh_us", "USA", "Los Angeles Hub", 30, 520L),
    GlobalWarehouse("wh_eu", "EU", "Amsterdam Hub", 28, 480L),
    GlobalWarehouse("wh_ap", "APAC", "Tokyo Hub", 35, 760L)
)

private fun defaultPopups() = listOf(
    RetailPopup("pop_1", "Mumbai Bandra", 260L),
    RetailPopup("pop_2", "Tokyo Shibuya", 540L),
    RetailPopup("pop_3", "New York SoHo", 780L),
    RetailPopup("pop_4", "London Shoreditch", 620L)
)

private fun defaultB2b() = listOf(
    B2bContract("b2b_1", "MetroMall Retail", 250L, 420L),
    B2bContract("b2b_2", "Apex Athletic Chain", 1_000L, 1_150L),
    B2bContract("b2b_3", "Horizon Dept Stores", 5_000L, 2_800L)
)

private fun defaultCompetitors() = listOf(
    CompetitorEntry("Kai Vale", "kai.visuals", 2_400_000L, "Cinema"),
    CompetitorEntry("Mira Chen", "mira.travels", 1_850_000L, "Travel"),
    CompetitorEntry("Aarav Pulse", "aarav.drops", 980_000L, "Streetwear"),
    CompetitorEntry("Nova Labs", "novalabs", 4_200_000L, "Tech")
)

private fun defaultTourStops() = listOf(
    WorldTourStop("tr_1", "Delhi", "Creator Arena", 5_000L, 480L),
    WorldTourStop("tr_2", "Dubai", "Future Dome", 25_000L, 1_100L),
    WorldTourStop("tr_3", "London", "Indigo Hall", 100_000L, 2_400L),
    WorldTourStop("tr_4", "New York", "Times Theater", 500_000L, 5_500L)
)

private fun defaultCharities() = listOf(
    CharityCause("ch_1", "Youth Creator Grants", 0L, 3),
    CharityCause("ch_2", "Clean Ocean Initiative", 0L, 2),
    CharityCause("ch_3", "Digital Schools Fund", 0L, 4)
)

private fun defaultFanArt() = listOf(
    FanArtEntry("fa_1", "@ria.draws", "Obsidian Persona Portrait", 184),
    FanArtEntry("fa_2", "@dev.3d", "Neon Sneaker Concept", 242),
    FanArtEntry("fa_3", "@luna.ink", "Spark Burst Wallpaper", 165)
)

private fun defaultAma() = listOf(
    AmaQuestion("ama_1", "Aryan", "How did you get your first 1000 Connections?"),
    AmaQuestion("ama_2", "Maya", "What camera lens do you shoot Motion with?"),
    AmaQuestion("ama_3", "Leo", "When is the next limited shoe drop?")
)

private fun defaultMentees() = listOf(
    MenteeRookie("men_1", "Kiran", "kiran.creates", 20),
    MenteeRookie("men_2", "Zoe", "zoe.lens", 45)
)

private fun defaultTokens() = listOf(
    CreatorToken("FAME", "FameCoin", 24.0),
    CreatorToken("AURA", "AuraShare", 58.0),
    CreatorToken("DROP", "DropIndex", 112.0)
)

private fun defaultStartups() = listOf(
    AngelStartup("st_1", "LensSync AI", "Creator Tools", 300L),
    AngelStartup("st_2", "DropShipX", "Logistics", 600L),
    AngelStartup("st_3", "AudioVibe", "Podcasts", 450L)
)

private fun defaultRentals() = listOf(
    RentalProperty("rp_1", "City Studio Loft", 500L, 8L),
    RentalProperty("rp_2", "Content Creator House", 1_400L, 26L),
    RentalProperty("rp_3", "Media Tower Floor", 3_600L, 75L)
)

private fun defaultRenewals() = listOf(
    RenewalReminder("ren_1", "Volt Drinks", 3),
    RenewalReminder("ren_2", "PixelGear Audio", 7),
    RenewalReminder("ren_3", "KicksLab", 12)
)
