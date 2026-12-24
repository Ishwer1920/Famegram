package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToLong

data class HashtagPerfItem(
    val tag: String,
    val score: Int,
    val uses: Int
)

data class AutoReplyRule(
    val id: String,
    val keyword: String,
    val replyText: String,
    val enabled: Boolean = true
)

data class RemixQueueItem(
    val id: String,
    val title: String,
    val targetFormat: String = "Motion",
    val done: Boolean = false
)

data class AffiliateLinkItem(
    val id: String,
    val label: String,
    val code: String,
    val clicks: Long = 0L,
    val earnedCoins: Long = 0L
)

data class FanTierPerk(
    val id: String,
    val tierName: String,
    val perkText: String,
    val active: Boolean = true
)

data class Wave3State(
    val audienceMood: Int = 76,
    val viralStreakCharges: Int = 1,
    val accountHealth: Int = 92,
    val shadowbanRisk: Int = 4,
    val selectedAudioTrend: String = "Midnight Glass Drift",
    val selectedTimezone: String = "IST (India)",
    val crossPostSyncEnabled: Boolean = true,
    val weeklyGoalTarget: Long = 1_000L,
    val weeklyGoalClaimed: Boolean = false,
    val dropTitle: String = "Signature Capsule Vol. 1",
    val dropDaysLeft: Int = 7,
    val dropHype: Int = 34,
    val selectedBioVibe: String = "Minimal",
    val generatedBio: String = "Building moments in Dark Liquid Glass.",
    val pressHeadline: String = "Creator crosses new growth milestone on FameGram",
    val burnoutMoodLabel: String = "Energized",
    val collabBoostCount: Int = 0,
    val lastPollTemplate: String = "Next drop: Hoodie or Sneakers?",
    val splitManagerPct: Int = 15,
    val splitEditorPct: Int = 15,
    val splitTaxPct: Int = 20,
    val simPostsPerDay: Int = 2,
    val simReachPerPost: Long = 2_500L,
    val hashtags: List<HashtagPerfItem> = listOf(
        HashtagPerfItem("#famegram", 84, 3),
        HashtagPerfItem("#liquidglass", 78, 2),
        HashtagPerfItem("#creatorlife", 71, 4)
    ),
    val autoReplies: List<AutoReplyRule> = listOf(
        AutoReplyRule("ar_collab", "collab", "Appreciate you! Drop your idea + dates here.", true),
        AutoReplyRule("ar_price", "price", "Check my Business Hub drop for live stock!", true)
    ),
    val remixQueue: List<RemixQueueItem> = listOf(
        RemixQueueItem("rm_1", "Turn top Moment into 15s Motion reel", "Motion", false)
    ),
    val affiliateLinks: List<AffiliateLinkItem> = listOf(
        AffiliateLinkItem("af_1", "Creator Gear Kit", "FAME10", 42L, 120L)
    ),
    val fanPerks: List<FanTierPerk> = listOf(
        FanTierPerk("fp_1", "Inner Circle", "Early access to drops & private Flashes", true),
        FanTierPerk("fp_2", "Superfan VIP", "Monthly shoutout + custom Echo priority", true)
    )
)

data class MilestoneProgress(
    val currentLabel: String,
    val targetCount: Long,
    val remaining: Long,
    val progressFraction: Float
)

data class RevenueSplitResult(
    val creatorPct: Int,
    val managerPct: Int,
    val editorPct: Int,
    val taxPct: Int,
    val creatorAmount: Long
)

object CreatorExpansionWave3Engine {
    val MILESTONES = listOf(
        100L to "100",
        1_000L to "1K",
        10_000L to "10K",
        100_000L to "100K",
        1_000_000L to "1M",
        10_000_000L to "10M",
        100_000_000L to "100M",
        1_000_000_000L to "1B"
    )

    val AUDIO_TRENDS = listOf(
        "Midnight Glass Drift" to "+18% Motion reach",
        "Velvet Echo Pulse" to "+22% Flash replies",
        "Obsidian Bassline" to "+15% Spark speed",
        "Crystal Dawn Lo-Fi" to "+12% Vault saves"
    )

    val TIMEZONE_WINDOWS = mapOf(
        "IST (India)" to "7:30 PM – 10:30 PM IST",
        "EST (US East)" to "6:00 PM – 9:00 PM EST",
        "PST (US West)" to "5:00 PM – 8:30 PM PST",
        "GMT (UK/EU)" to "7:00 PM – 10:00 PM GMT",
        "JST (Tokyo)" to "8:00 PM – 11:00 PM JST"
    )

    val COLLAB_PARTNERS = listOf(
        Triple("Kai Vale", "Motion Director", 120L),
        Triple("Elena Lux", "Brand Strategist", 260L),
        Triple("Rohan Cuts", "Viral Editor", 95L),
        Triple("Nora Bloom", "Lifestyle Icon", 180L)
    )

    val POLL_TEMPLATES = listOf(
        "Next drop: Hoodie or Sneakers?",
        "Rate this setup 1–10?",
        "24h Studio Vlog or Q&A Live?",
        "Analog exact counts or Digital 1M?"
    )

    fun computeMilestone(followers: Long): MilestoneProgress {
        val safe = followers.coerceAtLeast(0L)
        val next = MILESTONES.firstOrNull { safe < it.first }
            ?: return MilestoneProgress("1B+", 1_000_000_000L, 0L, 1f)
        val prev = MILESTONES.lastOrNull { safe >= it.first }?.first ?: 0L
        val span = (next.first - prev).coerceAtLeast(1L)
        val frac = ((safe - prev).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        return MilestoneProgress(
            currentLabel = next.second,
            targetCount = next.first,
            remaining = (next.first - safe).coerceAtLeast(0L),
            progressFraction = frac
        )
    }

    fun generateBio(vibe: String, displayName: String): String {
        val name = displayName.trim().ifBlank { "Creator" }
        return when (vibe.lowercase()) {
            "luxury" -> "$name • Curating elevated drops, cinema & timeless taste."
            "tech" -> "$name • Building digital worlds, apps & creator systems."
            "funny" -> "$name • Professionally overthinking captions since day one."
            else -> "$name • Stories, Motion & visual moments in Dark Liquid Glass."
        }
    }

    fun calculateRevenueSplit(
        totalRevenue: Long,
        managerPct: Int,
        editorPct: Int,
        taxPct: Int
    ): RevenueSplitResult {
        val mgr = managerPct.coerceIn(0, 40)
        val edt = editorPct.coerceIn(0, 40)
        val tax = taxPct.coerceIn(0, 45)
        val totalCut = (mgr + edt + tax).coerceAtMost(95)
        val creatorPct = (100 - totalCut).coerceAtLeast(5)
        val creatorAmount = (totalRevenue.coerceAtLeast(0L) * creatorPct) / 100L
        return RevenueSplitResult(
            creatorPct = creatorPct,
            managerPct = mgr,
            editorPct = edt,
            taxPct = tax,
            creatorAmount = creatorAmount
        )
    }

    fun simulateMonthlyConnections(postsPerDay: Int, avgReach: Long, healthScore: Int, crossPost: Boolean): Long {
        val base = postsPerDay.coerceIn(1, 10) * 30L * (avgReach.coerceAtLeast(100L) / 50L)
        val healthMult = (healthScore.coerceIn(20, 100) / 100.0)
        val syncMult = if (crossPost) 1.22 else 1.0
        return (base * healthMult * syncMult).roundToLong().coerceAtLeast(10L)
    }

    fun buildPressRelease(displayName: String, handle: String, followersFormatted: String, headline: String): String {
        return "FOR IMMEDIATE RELEASE — ${headline.trim().ifBlank { "$displayName hits a new FameGram milestone" }}. " +
            "@${handle.trim().ifBlank { "creator" }} now connects with $followersFormatted fans globally with high audience loyalty."
    }

    fun applyHealthCleanse(currentHealth: Int, currentRisk: Int): Pair<Int, Int> {
        val nextHealth = (currentHealth + 10).coerceIn(0, 100)
        val nextRisk = (currentRisk - 8).coerceIn(0, 100)
        return nextHealth to nextRisk
    }

    fun viralStreakMultiplier(charges: Int, streakDays: Int): Double {
        val base = 1.0 + (streakDays.coerceIn(0, 30) * 0.02)
        val bonus = charges.coerceIn(0, 5) * 0.10
        return (base + bonus).coerceAtMost(2.5)
    }
}

class CreatorExpansionWave3Store(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<Wave3State> = _state.asStateFlow()

    fun update(transform: (Wave3State) -> Wave3State) {
        val next = transform(_state.value)
        save(next)
        _state.value = next
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        _state.value = Wave3State()
    }

    private fun load(): Wave3State = runCatching {
        val raw = prefs.getString(KEY_STATE, "").orEmpty()
        if (raw.isBlank()) return Wave3State()
        val o = JSONObject(raw)
        val hashArr = o.optJSONArray("hashtags")
        val hashtags = if (hashArr != null) {
            buildList {
                for (i in 0 until hashArr.length()) {
                    val h = hashArr.getJSONObject(i)
                    add(HashtagPerfItem(h.optString("tag"), h.optInt("score", 60), h.optInt("uses", 1)))
                }
            }
        } else Wave3State().hashtags

        val arArr = o.optJSONArray("autoReplies")
        val autoReplies = if (arArr != null) {
            buildList {
                for (i in 0 until arArr.length()) {
                    val r = arArr.getJSONObject(i)
                    add(AutoReplyRule(r.optString("id", UUID.randomUUID().toString()), r.optString("keyword"), r.optString("replyText"), r.optBoolean("enabled", true)))
                }
            }
        } else Wave3State().autoReplies

        val rmArr = o.optJSONArray("remixQueue")
        val remixQueue = if (rmArr != null) {
            buildList {
                for (i in 0 until rmArr.length()) {
                    val r = rmArr.getJSONObject(i)
                    add(RemixQueueItem(r.optString("id", UUID.randomUUID().toString()), r.optString("title"), r.optString("targetFormat", "Motion"), r.optBoolean("done", false)))
                }
            }
        } else Wave3State().remixQueue

        val afArr = o.optJSONArray("affiliateLinks")
        val affiliateLinks = if (afArr != null) {
            buildList {
                for (i in 0 until afArr.length()) {
                    val a = afArr.getJSONObject(i)
                    add(AffiliateLinkItem(a.optString("id", UUID.randomUUID().toString()), a.optString("label"), a.optString("code"), a.optLong("clicks", 0L), a.optLong("earnedCoins", 0L)))
                }
            }
        } else Wave3State().affiliateLinks

        val fpArr = o.optJSONArray("fanPerks")
        val fanPerks = if (fpArr != null) {
            buildList {
                for (i in 0 until fpArr.length()) {
                    val f = fpArr.getJSONObject(i)
                    add(FanTierPerk(f.optString("id", UUID.randomUUID().toString()), f.optString("tierName"), f.optString("perkText"), f.optBoolean("active", true)))
                }
            }
        } else Wave3State().fanPerks

        Wave3State(
            audienceMood = o.optInt("audienceMood", 76).coerceIn(0, 100),
            viralStreakCharges = o.optInt("viralStreakCharges", 1).coerceIn(0, 5),
            accountHealth = o.optInt("accountHealth", 92).coerceIn(0, 100),
            shadowbanRisk = o.optInt("shadowbanRisk", 4).coerceIn(0, 100),
            selectedAudioTrend = o.optString("selectedAudioTrend", "Midnight Glass Drift"),
            selectedTimezone = o.optString("selectedTimezone", "IST (India)"),
            crossPostSyncEnabled = o.optBoolean("crossPostSyncEnabled", true),
            weeklyGoalTarget = o.optLong("weeklyGoalTarget", 1_000L).coerceAtLeast(100L),
            weeklyGoalClaimed = o.optBoolean("weeklyGoalClaimed", false),
            dropTitle = o.optString("dropTitle", "Signature Capsule Vol. 1"),
            dropDaysLeft = o.optInt("dropDaysLeft", 7).coerceIn(0, 90),
            dropHype = o.optInt("dropHype", 34).coerceIn(0, 100),
            selectedBioVibe = o.optString("selectedBioVibe", "Minimal"),
            generatedBio = o.optString("generatedBio", "Building moments in Dark Liquid Glass."),
            pressHeadline = o.optString("pressHeadline", "Creator crosses new growth milestone on FameGram"),
            burnoutMoodLabel = o.optString("burnoutMoodLabel", "Energized"),
            collabBoostCount = o.optInt("collabBoostCount", 0),
            lastPollTemplate = o.optString("lastPollTemplate", "Next drop: Hoodie or Sneakers?"),
            splitManagerPct = o.optInt("splitManagerPct", 15).coerceIn(0, 40),
            splitEditorPct = o.optInt("splitEditorPct", 15).coerceIn(0, 40),
            splitTaxPct = o.optInt("splitTaxPct", 20).coerceIn(0, 45),
            simPostsPerDay = o.optInt("simPostsPerDay", 2).coerceIn(1, 10),
            simReachPerPost = o.optLong("simReachPerPost", 2_500L).coerceAtLeast(100L),
            hashtags = hashtags,
            autoReplies = autoReplies,
            remixQueue = remixQueue,
            affiliateLinks = affiliateLinks,
            fanPerks = fanPerks
        )
    }.getOrDefault(Wave3State())

    private fun save(s: Wave3State) {
        val o = JSONObject().apply {
            put("audienceMood", s.audienceMood)
            put("viralStreakCharges", s.viralStreakCharges)
            put("accountHealth", s.accountHealth)
            put("shadowbanRisk", s.shadowbanRisk)
            put("selectedAudioTrend", s.selectedAudioTrend)
            put("selectedTimezone", s.selectedTimezone)
            put("crossPostSyncEnabled", s.crossPostSyncEnabled)
            put("weeklyGoalTarget", s.weeklyGoalTarget)
            put("weeklyGoalClaimed", s.weeklyGoalClaimed)
            put("dropTitle", s.dropTitle)
            put("dropDaysLeft", s.dropDaysLeft)
            put("dropHype", s.dropHype)
            put("selectedBioVibe", s.selectedBioVibe)
            put("generatedBio", s.generatedBio)
            put("pressHeadline", s.pressHeadline)
            put("burnoutMoodLabel", s.burnoutMoodLabel)
            put("collabBoostCount", s.collabBoostCount)
            put("lastPollTemplate", s.lastPollTemplate)
            put("splitManagerPct", s.splitManagerPct)
            put("splitEditorPct", s.splitEditorPct)
            put("splitTaxPct", s.splitTaxPct)
            put("simPostsPerDay", s.simPostsPerDay)
            put("simReachPerPost", s.simReachPerPost)
            put("hashtags", JSONArray().apply {
                s.hashtags.take(12).forEach {
                    put(JSONObject().apply { put("tag", it.tag); put("score", it.score); put("uses", it.uses) })
                }
            })
            put("autoReplies", JSONArray().apply {
                s.autoReplies.take(12).forEach {
                    put(JSONObject().apply { put("id", it.id); put("keyword", it.keyword); put("replyText", it.replyText); put("enabled", it.enabled) })
                }
            })
            put("remixQueue", JSONArray().apply {
                s.remixQueue.take(15).forEach {
                    put(JSONObject().apply { put("id", it.id); put("title", it.title); put("targetFormat", it.targetFormat); put("done", it.done) })
                }
            })
            put("affiliateLinks", JSONArray().apply {
                s.affiliateLinks.take(12).forEach {
                    put(JSONObject().apply { put("id", it.id); put("label", it.label); put("code", it.code); put("clicks", it.clicks); put("earnedCoins", it.earnedCoins) })
                }
            })
            put("fanPerks", JSONArray().apply {
                s.fanPerks.take(12).forEach {
                    put(JSONObject().apply { put("id", it.id); put("tierName", it.tierName); put("perkText", it.perkText); put("active", it.active) })
                }
            })
        }
        prefs.edit().putString(KEY_STATE, o.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "famegram_wave3_lab_v1"
        private const val KEY_STATE = "state_json"
    }
}
