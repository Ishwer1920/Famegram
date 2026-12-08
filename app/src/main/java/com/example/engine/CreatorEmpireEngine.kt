package com.example.engine

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * FameGram 7.0 — Creator Empire & Economy 3.0 Engine (Phase 5):
 *
 * Covers:
 * - Virtual Businesses (9 categories, revenue vs operating expenses, non-guaranteed profitability)
 * - Creator Headquarters (6 progression tiers + 8 upgradeable equipment types)
 * - Creator Agency 3.0 (7 specialized staff roles, recruitment, training, promotion, salaries)
 * - Creator Marketplace & Sponsorships (fictional simulated brands, negotiation, idempotent claims)
 * - Creator Economy 3.0 (income/expense ledger, idempotent rewards, overflow-safe virtual coins)
 *
 * All businesses, sponsors, staff, and earnings are explicitly simulated virtual game currency.
 */
object CreatorEmpireEngine {

    const val MAX_VIRTUAL_COINS = 1_000_000_000_000L // 1 Trillion overflow safety ceiling

    fun safeAddCoins(current: Long, delta: Long): Long {
        if (delta == 0L) return current.coerceIn(0L, MAX_VIRTUAL_COINS)
        return try {
            Math.addExact(current, delta).coerceIn(0L, MAX_VIRTUAL_COINS)
        } catch (_: ArithmeticException) {
            if (delta > 0L) MAX_VIRTUAL_COINS else 0L
        }
    }

    // --- 1. VIRTUAL BUSINESSES (9 CATEGORIES) ---

    enum class BusinessCategory(
        val id: String,
        val label: String,
        val startupCost: Long,
        val baseRevenue: Long,
        val baseOperatingCost: Long
    ) {
        MERCHANDISE_BRAND("MERCH", "Merchandise Brand", 4_500L, 1_800L, 950L),
        GAMING_ORG("GAMING_ORG", "Gaming Organization", 12_000L, 4_600L, 2_800L),
        PRODUCTION_STUDIO("PROD_STUDIO", "Production Studio", 18_000L, 6_400L, 3_900L),
        MEDIA_COMPANY("MEDIA_CO", "Media Company", 30_000L, 10_500L, 6_400L),
        LIFESTYLE_BRAND("LIFESTYLE", "Lifestyle Brand", 9_000L, 3_400L, 1_900L),
        TALENT_AGENCY("TALENT_AGENCY", "Talent Agency", 22_000L, 8_100L, 4_900L),
        TECH_STARTUP("TECH_STARTUP", "Tech Startup", 40_000L, 14_800L, 9_800L),
        EDUCATION_ACADEMY("ACADEMY", "Education Academy", 7_500L, 2_900L, 1_500L),
        EVENT_MANAGEMENT("EVENTS", "Event Management", 15_000L, 5_600L, 3_400L)
    }

    data class VirtualBusiness(
        val id: String,
        val name: String,
        val category: BusinessCategory,
        val level: Int = 1,
        val reputation: Int = 52,       // 0..100
        val employeeCount: Int = 2,
        val staffSkillAvg: Int = 50,    // 0..100
        val activeContracts: Int = 1,
        val assetsValue: Long = category.startupCost,
        val isSimulated: Boolean = true
    )

    data class BusinessCycleReport(
        val businessId: String,
        val grossSimulatedRevenue: Long,
        val operatingExpenses: Long,
        val netSimulatedProfit: Long,
        val isProfitable: Boolean,
        val healthNote: String
    )

    /**
     * Evaluates one operating cycle of a virtual business.
     * Deliberately NOT automatically profitable: low demand, weak reputation, or bloated headcount
     * with low skill causes a simulated operating loss requiring strategic upgrades or management.
     */
    fun evaluateBusinessCycle(
        business: VirtualBusiness,
        marketDemandFactor: Double = 1.0,
        creatorInfluenceBonusPct: Int = 0
    ): BusinessCycleReport {
        val demand = marketDemandFactor.coerceIn(0.45, 1.65)
        val repFactor = 0.50 + (business.reputation.coerceIn(0, 100) / 100.0) * 0.90
        val skillFactor = 0.55 + (business.staffSkillAvg.coerceIn(0, 100) / 100.0) * 0.85
        val levelFactor = 1.0 + (business.level.coerceIn(1, 20) - 1) * 0.22
        val contractFactor = 1.0 + (business.activeContracts.coerceIn(0, 10) * 0.12)
        val influenceFactor = 1.0 + (creatorInfluenceBonusPct.coerceIn(0, 50) / 100.0)

        val grossRevenue = (
            business.category.baseRevenue.toDouble() *
                demand *
                repFactor *
                skillFactor *
                levelFactor *
                contractFactor *
                influenceFactor
            ).roundToLong().coerceAtLeast(0L)

        val headcountOverhead = business.employeeCount.coerceAtLeast(1) * (business.category.baseOperatingCost / 4L)
        val levelOverhead = (business.level.coerceIn(1, 20) - 1) * (business.category.baseOperatingCost / 5L)
        val operatingExpenses = (business.category.baseOperatingCost + headcountOverhead + levelOverhead).coerceAtLeast(100L)

        val net = grossRevenue - operatingExpenses
        val note = when {
            net > operatingExpenses / 2L -> "Thriving margins — ready for expansion or new contracts."
            net >= 0L -> "Modestly profitable — train staff or boost brand reputation for higher yield."
            else -> "Operating at a simulated loss — lower overhead, train staff, or ride stronger demand."
        }
        return BusinessCycleReport(
            businessId = business.id,
            grossSimulatedRevenue = grossRevenue,
            operatingExpenses = operatingExpenses,
            netSimulatedProfit = net,
            isProfitable = net >= 0L,
            healthNote = note
        )
    }

    fun businessUpgradeCost(business: VirtualBusiness): Long {
        val lvl = business.level.coerceIn(1, 20)
        return (business.category.startupCost * 0.55 * lvl).roundToLong().coerceAtLeast(1_500L)
    }

    // --- 2. CREATOR HEADQUARTERS (6 TIERS + 8 EQUIPMENT TYPES) ---

    enum class HqTier(
        val level: Int,
        val title: String,
        val tagline: String,
        val upgradeCost: Long,
        val maxStaffCapacity: Int,
        val maxBusinessSlots: Int
    ) {
        BEDROOM_SETUP(1, "Bedroom Setup", "Desk lamp, passion, and your first uploads.", 0L, 1, 1),
        HOME_STUDIO(2, "Home Studio", "Acoustic panels and dedicated filming corner.", 6_000L, 2, 2),
        DEDICATED_OFFICE(3, "Dedicated Office", "Private creator suite for shoots & meetings.", 18_000L, 4, 3),
        PRODUCTION_HQ(4, "Production Headquarters", "Multi-set studio with control room & edit bays.", 45_000L, 6, 5),
        MEDIA_COMPANY_HQ(5, "Media Company HQ", "Multi-floor creator network & brand lounge.", 110_000L, 9, 7),
        GLOBAL_CREATOR_EMPIRE(6, "Global Creator Empire", "Flagship international studio campus.", 250_000L, 14, 9);

        fun nextTier(): HqTier? = entries.firstOrNull { it.level == level + 1 }
    }

    enum class HqEquipmentType(
        val id: String,
        val label: String,
        val focusBenefit: String,
        val baseCost: Long
    ) {
        CAMERA("CAMERA", "Cinema Camera", "Content Quality", 1_800L),
        MICROPHONE("MIC", "Broadcast Microphone", "Live Retention", 1_200L),
        LIGHTING("LIGHTING", "Key & Rim Lighting", "Content Quality", 1_000L),
        EDITING_WORKSTATION("EDITING", "Editing Workstation", "Production Speed", 2_400L),
        STREAMING_SETUP("STREAMING", "Multi-Cam Streaming Rig", "Live Retention", 2_200L),
        RECORDING_EQUIPMENT("RECORDING", "Acoustic & Audio Booth", "Content Quality", 1_900L),
        STUDIO_DECORATION("DECOR", "Signature Studio Set", "Brand Reputation", 1_500L),
        PRODUCTION_FACILITIES("FACILITIES", "Full Production Wing", "Staff Productivity", 3_500L)
    }

    data class HqState(
        val tier: HqTier = HqTier.BEDROOM_SETUP,
        val equipmentLevels: Map<HqEquipmentType, Int> = HqEquipmentType.entries.associateWith { 1 }
    )

    data class HqBonuses(
        val contentQualityBonusPct: Int,
        val productionEfficiencyPct: Int,
        val liveRetentionBonusPct: Int,
        val brandReputationBonusPct: Int,
        val staffProductivityBonusPct: Int
    )

    fun equipmentUpgradeCost(type: HqEquipmentType, currentLevel: Int): Long {
        val lvl = currentLevel.coerceIn(1, 10)
        return (type.baseCost * lvl * 1.35).roundToLong()
    }

    fun computeHqBonuses(hq: HqState): HqBonuses {
        val tierBase = (hq.tier.level - 1) * 4
        fun eq(t: HqEquipmentType) = (hq.equipmentLevels[t] ?: 1).coerceIn(1, 10) - 1
        val quality = (tierBase + eq(HqEquipmentType.CAMERA) * 3 + eq(HqEquipmentType.LIGHTING) * 2 + eq(HqEquipmentType.RECORDING_EQUIPMENT) * 2).coerceIn(0, 45)
        val efficiency = (tierBase + eq(HqEquipmentType.EDITING_WORKSTATION) * 4 + eq(HqEquipmentType.PRODUCTION_FACILITIES) * 2).coerceIn(0, 45)
        val liveRet = (tierBase + eq(HqEquipmentType.MICROPHONE) * 3 + eq(HqEquipmentType.STREAMING_SETUP) * 3).coerceIn(0, 45)
        val brandRep = (tierBase + eq(HqEquipmentType.STUDIO_DECORATION) * 4 + eq(HqEquipmentType.CAMERA)).coerceIn(0, 45)
        val staffProd = (tierBase + eq(HqEquipmentType.PRODUCTION_FACILITIES) * 4 + eq(HqEquipmentType.EDITING_WORKSTATION)).coerceIn(0, 45)
        return HqBonuses(
            contentQualityBonusPct = quality,
            productionEfficiencyPct = efficiency,
            liveRetentionBonusPct = liveRet,
            brandReputationBonusPct = brandRep,
            staffProductivityBonusPct = staffProd
        )
    }

    // --- 3. CREATOR AGENCY 3.0 (7 STAFF ROLES) ---

    enum class StaffRole(
        val id: String,
        val title: String,
        val impactLabel: String,
        val baseHireCost: Long,
        val baseSalary: Long
    ) {
        VIDEO_EDITOR("VIDEO_EDITOR", "Video Editor", "+Content Quality & Speed", 2_200L, 420L),
        SOCIAL_MEDIA_MANAGER("SOCIAL_MANAGER", "Social Media Manager", "+Organic Consistency", 2_000L, 380L),
        COMMUNITY_MANAGER("COMMUNITY_MANAGER", "Community Manager", "+Community Health & XP", 1_900L, 360L),
        MARKETING_MANAGER("MARKETING_MANAGER", "Marketing Manager", "+Business & Discovery", 2_800L, 520L),
        BRAND_MANAGER("BRAND_MANAGER", "Brand Manager", "+Sponsorship Negotiation", 3_100L, 580L),
        CREATIVE_DIRECTOR("CREATIVE_DIRECTOR", "Creative Director", "+Viral Concept Score", 3_800L, 690L),
        LIVE_MODERATOR("LIVE_MOD", "Live Moderator", "+Live Safety & Retention", 1_600L, 310L)
    }

    data class AgencyStaffMember(
        val id: String,
        val name: String,
        val role: StaffRole,
        val skillLevel: Int = 55,       // 1..100
        val experienceLevel: Int = 1,   // 1..10
        val salaryPerCycle: Long = role.baseSalary,
        val rankTitle: String = "Associate",
        val isSimulated: Boolean = true
    ) {
        val productivityScore: Int
            get() = ((skillLevel * 0.65) + (experienceLevel * 3.5)).toInt().coerceIn(20, 100)
    }

    fun trainStaffMember(staff: AgencyStaffMember): Pair<AgencyStaffMember, Long> {
        val cost = (900L * staff.experienceLevel.coerceIn(1, 10))
        val updated = staff.copy(
            skillLevel = (staff.skillLevel + 8).coerceAtMost(100),
            experienceLevel = (staff.experienceLevel + 1).coerceAtMost(10)
        )
        return updated to cost
    }

    fun promoteStaffMember(staff: AgencyStaffMember): AgencyStaffMember {
        val nextRank = when (staff.rankTitle) {
            "Associate" -> "Senior"
            "Senior" -> "Lead"
            "Lead" -> "Director"
            else -> "Executive Partner"
        }
        return staff.copy(
            rankTitle = nextRank,
            skillLevel = (staff.skillLevel + 5).coerceAtMost(100),
            salaryPerCycle = (staff.salaryPerCycle * 1.18).roundToLong()
        )
    }

    fun computeAgencyBonusPct(staff: List<AgencyStaffMember>, hqStaffProductivityBonusPct: Int): Int {
        if (staff.isEmpty()) return 0
        val raw = staff.sumOf { it.productivityScore / 18 }
        val hqBoost = 1.0 + (hqStaffProductivityBonusPct.coerceIn(0, 45) / 100.0)
        return (raw * hqBoost).toInt().coerceIn(0, 40)
    }

    // --- 4. CREATOR MARKETPLACE & SPONSORSHIPS (FICTIONAL SIMULATED BRANDS) ---

    data class MarketplaceOffer(
        val id: String,
        val brandName: String,
        val campaignTitle: String,
        val category: String,
        val basePayoutCoins: Long,
        val reputationBonus: Long,
        val minFollowersRequired: Long,
        val deliverableLabel: String,
        val isSimulatedBrand: Boolean = true
    )

    data class NegotiationOutcome(
        val accepted: Boolean,
        val finalPayoutCoins: Long,
        val brandResponseMessage: String
    )

    fun generateMarketplaceOffers(
        followerCount: Long,
        worldEvents: List<LivingCreatorUniverseEngine.WorldEvent> = emptyList()
    ): List<MarketplaceOffer> {
        val eventMult = worldEvents.fold(1.0) { acc, ev -> acc * ev.sponsorshipMultiplier }
        val scale = when {
            followerCount >= 10_000_000L -> 8.0
            followerCount >= 1_000_000L -> 4.0
            followerCount >= 100_000L -> 2.0
            followerCount >= 10_000L -> 1.25
            else -> 1.0
        }
        val catalog = listOf(
            MarketplaceOffer("mkt_lumina", "Lumina Gear (Sim)", "Studio Keylight Showcase", "Tech", (1_400L * scale * eventMult).roundToLong(), 25L, 500L, "1 Post or Reel"),
            MarketplaceOffer("mkt_vortex", "Vortex Zero (Sim)", "Weekend Arena Energy Drop", "Gaming", (2_200L * scale * eventMult).roundToLong(), 35L, 2_500L, "1 Live Mention"),
            MarketplaceOffer("mkt_nebula", "Nebula Audio (Sim)", "Creator Mic Acoustic Test", "Music", (3_000L * scale * eventMult).roundToLong(), 45L, 10_000L, "1 Reel + Story"),
            MarketplaceOffer("mkt_kinetix", "Kinetix Wear (Sim)", "Autumn Capsule Lookbook", "Fashion", (4_200L * scale * eventMult).roundToLong(), 55L, 25_000L, "1 Carousel Post"),
            MarketplaceOffer("mkt_solaris", "Solaris Cloud (Sim)", "Global Creator Workflow", "Business", (6_500L * scale * eventMult).roundToLong(), 75L, 100_000L, "1 Dedicated Feature")
        )
        return catalog
    }

    /**
     * Negotiates a fictional brand sponsorship offer.
     * Moderate requests (<= 1.25x) succeed reliably with strong brand reputation; overly greedy asks fail.
     */
    fun negotiateMarketplaceOffer(
        offer: MarketplaceOffer,
        requestedMultiplier: Double,
        brandReputationScore: Int,
        hasBrandManager: Boolean
    ): NegotiationOutcome {
        val mult = requestedMultiplier.coerceIn(1.0, 2.0)
        val leverage = (brandReputationScore.coerceIn(0, 100) / 100.0) * 0.28 +
            (if (hasBrandManager) 0.14 else 0.0)
        val maxAcceptableMult = 1.08 + leverage
        return when {
            mult <= maxAcceptableMult -> NegotiationOutcome(
                accepted = true,
                finalPayoutCoins = (offer.basePayoutCoins * mult).roundToLong(),
                brandResponseMessage = "${offer.brandName} accepted your negotiated virtual terms!"
            )
            mult <= maxAcceptableMult + 0.15 -> {
                val counter = (offer.basePayoutCoins * maxAcceptableMult).roundToLong()
                NegotiationOutcome(
                    accepted = true,
                    finalPayoutCoins = counter,
                    brandResponseMessage = "${offer.brandName} countered at $counter virtual coins and finalized the deal."
                )
            }
            else -> NegotiationOutcome(
                accepted = false,
                finalPayoutCoins = 0L,
                brandResponseMessage = "${offer.brandName} declined — requested fee exceeded their simulated budget."
            )
        }
    }

    // --- 5. CREATOR ECONOMY 3.0 LEDGER & IDEMPOTENT SETTLEMENT ---

    data class EconomyTransaction(
        val id: String,
        val label: String,
        val amountCoins: Long, // positive = income, negative = expense
        val category: String,
        val timestampMs: Long = System.currentTimeMillis()
    )

    data class EconomyLedgerSummary(
        val totalSimulatedIncome: Long,
        val totalSimulatedExpenses: Long,
        val netSimulatedEarnings: Long,
        val transactions: List<EconomyTransaction>,
        val claimedTransactionIds: Set<String>
    )

    fun recordIdempotentTransaction(
        currentBalance: Long,
        ledger: EconomyLedgerSummary,
        transaction: EconomyTransaction
    ): Pair<Long, EconomyLedgerSummary>? {
        if (transaction.id.isBlank() || transaction.id in ledger.claimedTransactionIds) {
            return null // Duplicate reward/expense prevented
        }
        val nextBalance = safeAddCoins(currentBalance, transaction.amountCoins)
        val nextIncome = if (transaction.amountCoins > 0L) {
            safeAddCoins(ledger.totalSimulatedIncome, transaction.amountCoins)
        } else {
            ledger.totalSimulatedIncome
        }
        val nextExpenses = if (transaction.amountCoins < 0L) {
            safeAddCoins(ledger.totalSimulatedExpenses, -transaction.amountCoins)
        } else {
            ledger.totalSimulatedExpenses
        }
        val updatedLedger = ledger.copy(
            totalSimulatedIncome = nextIncome,
            totalSimulatedExpenses = nextExpenses,
            netSimulatedEarnings = nextIncome - nextExpenses,
            transactions = (listOf(transaction) + ledger.transactions).take(50),
            claimedTransactionIds = ledger.claimedTransactionIds + transaction.id
        )
        return nextBalance to updatedLedger
    }

    // --- 6. FULL EMPIRE STATE CONTAINER ---

    data class CreatorEmpireState(
        val hq: HqState = HqState(),
        val businesses: List<VirtualBusiness> = emptyList(),
        val staff: List<AgencyStaffMember> = emptyList(),
        val ledger: EconomyLedgerSummary = EconomyLedgerSummary(0L, 0L, 0L, emptyList(), emptySet())
    ) {
        val totalSalariesPerCycle: Long
            get() = staff.sumOf { it.salaryPerCycle }

        val hqBonuses: HqBonuses
            get() = computeHqBonuses(hq)

        val agencyBonusPct: Int
            get() = computeAgencyBonusPct(staff, hqBonuses.staffProductivityBonusPct)
    }
}
