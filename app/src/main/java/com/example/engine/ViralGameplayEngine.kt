package com.example.engine

import com.example.model.BrandSponsorship
import com.example.model.PlayerProfile
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * FameGram v6.0 Viral Gameplay Engine:
 * 1. Trend Radar & Viral Sound/Topic Hijacking
 * 2. AI Creator Drama, Beefs & Collab Events ("Clout Wars")
 * 3. Live Stream Hype Combo Meter & Coin Super-Gifts
 * 4. Brand Sponsorship +25% Deal Negotiation
 * 5. Creator Trophy Shelf, Milestone Plaques & Daily Posting Streaks
 */
object ViralGameplayEngine {

    // --- 1. TREND RADAR ---

    enum class TrendStatus(val label: String, val multiplier: Double) {
        PEAK("Peak", 1.75),
        RISING("Rising", 1.38),
        FADING("Fading", 0.78)
    }

    data class TrendItem(
        val id: String,
        val hashtag: String,
        val audioHook: String,
        val formatHint: String,
        val category: String,
        val status: TrendStatus
    )

    private val TREND_POOL = listOf(
        TrendItem("tr_1", "#GlowUp24h", "Neon Pulse Beat", "Reel", "Lifestyle", TrendStatus.PEAK),
        TrendItem("tr_2", "#BentoDeskSetup", "Lo-Fi Synthwave", "Photo", "Tech", TrendStatus.RISING),
        TrendItem("tr_3", "#30SecHook", "Hyperpop Drop", "Reel", "Entertainment", TrendStatus.PEAK),
        TrendItem("tr_4", "#BehindTheCut", "Acoustic Vinyl", "Story", "Photography", TrendStatus.RISING),
        TrendItem("tr_5", "#ZeroToViral", "Midnight Bassline", "Reel", "Business", TrendStatus.PEAK),
        TrendItem("tr_6", "#ThrowbackFilter", "Retro 90s Tape", "Photo", "Fashion", TrendStatus.FADING)
    )

    fun getActiveTrends(nowMs: Long = System.currentTimeMillis()): List<TrendItem> {
        val hourBucket = ((nowMs / 3_600_000L) % TREND_POOL.size).toInt()
        return List(TREND_POOL.size) { idx ->
            TREND_POOL[(idx + hourBucket) % TREND_POOL.size]
        }
    }

    fun computeTrendReachMultiplier(textOrHashtags: String, nowMs: Long = System.currentTimeMillis()): Double {
        val lower = textOrHashtags.lowercase()
        val matched = getActiveTrends(nowMs).firstOrNull {
            lower.contains(it.hashtag.lowercase()) || lower.contains(it.audioHook.lowercase())
        }
        return matched?.status?.multiplier ?: 1.0
    }

    // --- 2. CLOUT WARS (AI CREATOR DRAMA & COLLAB EVENTS) ---

    enum class CloutWarChoice(val label: String) {
        COLLAB("Collab & Cross-Promote"),
        CLAP_BACK("Clap Back / Drop Response"),
        UNBOTHERED("Stay Unbothered")
    }

    data class CloutWarEvent(
        val id: String,
        val rivalHandle: String,
        val rivalName: String,
        val category: String,
        val prompt: String
    )

    data class CloutWarOutcome(
        val headline: String,
        val followerDelta: Long,
        val coinsDelta: Long,
        val hypeMultiplier: Double,
        val communityJoinBoost: Long
    )

    fun generateCloutWarEvent(profile: PlayerProfile, seed: Long = System.currentTimeMillis()): CloutWarEvent {
        val rivals = listOf(
            Triple("kaia.creates", "Kaia Vance", "just challenged your ${profile.category} aesthetic to a 24h Reel face-off!"),
            Triple("dev.builds", "Dev Kapoor", "dropped a viral thread questioning whether @${profile.username} can hit the next milestone this week."),
            Triple("aria.sound", "Aria Lin", "invited @${profile.username} to co-host a joint Neon Collab drop tonight!")
        )
        val pick = rivals[(seed.coerceAtLeast(0L) % rivals.size).toInt()]
        return CloutWarEvent(
            id = "clout_${seed / 1000L}",
            rivalHandle = pick.first,
            rivalName = pick.second,
            category = profile.category,
            prompt = "${pick.second} (@${pick.first}) ${pick.third}"
        )
    }

    fun resolveCloutWarChoice(
        event: CloutWarEvent,
        choice: CloutWarChoice,
        followerCount: Long
    ): CloutWarOutcome {
        val scaleBase = (followerCount.coerceAtLeast(100L) * 0.008).roundToLong().coerceIn(12L, 50_000L)
        return when (choice) {
            CloutWarChoice.COLLAB -> CloutWarOutcome(
                headline = "Cross-promo with @${event.rivalHandle} surged discovery!",
                followerDelta = (scaleBase * 1.4).roundToLong(),
                coinsDelta = 75L,
                hypeMultiplier = 1.6,
                communityJoinBoost = (scaleBase / 8L).coerceAtLeast(2L)
            )
            CloutWarChoice.CLAP_BACK -> CloutWarOutcome(
                headline = "Your clap-back reel trended across Explore!",
                followerDelta = (scaleBase * 1.9).roundToLong(),
                coinsDelta = 40L,
                hypeMultiplier = 2.0,
                communityJoinBoost = (scaleBase / 10L).coerceAtLeast(1L)
            )
            CloutWarChoice.UNBOTHERED -> CloutWarOutcome(
                headline = "Classy response boosted loyal community trust.",
                followerDelta = (scaleBase * 0.75).roundToLong(),
                coinsDelta = 110L,
                hypeMultiplier = 1.25,
                communityJoinBoost = (scaleBase / 6L).coerceAtLeast(3L)
            )
        }
    }

    // --- 3. LIVE STREAM HYPE COMBO & SUPER-GIFTS ---

    data class LiveHypeState(
        val comboCount: Int = 0,
        val hypeMultiplier: Int = 1, // 1x..5x
        val totalSuperGiftCoins: Long = 0L,
        val viralSurgeActive: Boolean = false
    )

    fun applyLiveInteraction(state: LiveHypeState, points: Int = 1): LiveHypeState {
        val nextCombo = (state.comboCount + points).coerceIn(0, 50)
        val nextMult = when {
            nextCombo >= 20 -> 5
            nextCombo >= 12 -> 4
            nextCombo >= 7 -> 3
            nextCombo >= 3 -> 2
            else -> 1
        }
        return state.copy(
            comboCount = nextCombo,
            hypeMultiplier = nextMult,
            viralSurgeActive = nextMult >= 2
        )
    }

    fun rollSuperGift(
        activeViewers: Long,
        hypeMultiplier: Int,
        roll: Double = Random.nextDouble(0.0, 1.0)
    ): Long {
        if (activeViewers <= 0L) return 0L
        val threshold = (0.18 + hypeMultiplier * 0.06).coerceAtMost(0.55)
        if (roll > threshold) return 0L
        val tierCoins = when {
            activeViewers >= 100_000L -> 150L
            activeViewers >= 5_000L -> 60L
            else -> 25L
        }
        return tierCoins * hypeMultiplier.coerceIn(1, 5)
    }

    // --- 4. BRAND SPONSORSHIP +25% DEAL NEGOTIATION ---

    data class DealNegotiationResult(
        val accepted: Boolean,
        val newRewardCoins: Long,
        val message: String
    )

    fun negotiateSponsorshipDeal(
        deal: BrandSponsorship,
        engagementRatePct: Double,
        roll: Double = Random.nextDouble(0.0, 1.0)
    ): DealNegotiationResult {
        val successChance = (0.35 + (engagementRatePct / 20.0)).coerceIn(0.30, 0.90)
        val boostedCoins = (deal.rewardCoins * 1.25).roundToLong().coerceAtLeast(deal.rewardCoins + 25L)
        return if (roll <= successChance) {
            DealNegotiationResult(
                accepted = true,
                newRewardCoins = boostedCoins,
                message = "${deal.brandName} accepted +25% payout (${boostedCoins} coins)!"
            )
        } else {
            DealNegotiationResult(
                accepted = false,
                newRewardCoins = deal.rewardCoins,
                message = "${deal.brandName} held firm at ${deal.rewardCoins} coins."
            )
        }
    }

    // --- 5. CREATOR TROPHY SHELF & DAILY STREAKS ---

    data class MilestonePlaque(
        val id: String,
        val title: String,
        val thresholdFollowers: Long,
        val accentHex: String
    )

    val PLAQUES = listOf(
        MilestonePlaque("plaque_1k", "1K Rising", 1_000L, "#10B981"),
        MilestonePlaque("plaque_10k", "10K Silver", 10_000L, "#CBD5E1"),
        MilestonePlaque("plaque_100k", "100K Cyan", 100_000L, "#06B6D4"),
        MilestonePlaque("plaque_1m", "1M Violet", 1_000_000L, "#9333EA"),
        MilestonePlaque("plaque_10m", "10M Diamond", 10_000_000L, "#38BDF8"),
        MilestonePlaque("plaque_1b", "1B Legend", 1_000_000_000L, "#F8CF58")
    )

    fun unlockedPlaquesFor(followerCount: Long): List<MilestonePlaque> =
        PLAQUES.filter { followerCount >= it.thresholdFollowers }

    fun streakReachMultiplier(streakDays: Long): Double =
        (1.0 + (streakDays.coerceIn(0L, 30L) * 0.03)).coerceIn(1.0, 1.90)
}
