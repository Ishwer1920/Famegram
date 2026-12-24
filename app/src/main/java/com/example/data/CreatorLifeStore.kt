package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.engine.CreatorLifeEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Versioned on-device persistence for all 55 Creator Life expansion features.
 * Uses built-in org.json with safe defaults for zero-lag boot & backward compatibility.
 */
class CreatorLifeStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<CreatorLifeState> = _state.asStateFlow()

    fun update(transform: (CreatorLifeState) -> CreatorLifeState) {
        val next = transform(_state.value)
        _state.value = next
        save(next)
    }

    fun addLedgerAndLog(
        state: CreatorLifeState,
        category: String,
        description: String,
        amountCoins: Long,
        timelineHeadline: String? = null,
        timelineDetail: String = ""
    ): CreatorLifeState {
        val now = System.currentTimeMillis()
        val entry = LedgerEntry(
            id = "ldg_${UUID.randomUUID().toString().take(8)}",
            category = category,
            description = description,
            amountCoins = amountCoins,
            timestampEpochMs = now
        )
        val nextLedger = (listOf(entry) + state.ledger).take(60)
        val nextTaxable = if (amountCoins > 0L && category != "Loan" && category != "Stock") {
            state.taxableIncomePeriod + amountCoins
        } else state.taxableIncomePeriod
        val nextDeductions = if (amountCoins < 0L && category in setOf("Studio", "Team", "Business", "Deal")) {
            state.taxDeductionsPeriod + (-amountCoins)
        } else state.taxDeductionsPeriod
        val nextTimeline = if (!timelineHeadline.isNullOrBlank()) {
            (listOf(TimelineEntry("tl_${UUID.randomUUID().toString().take(8)}", category, timelineHeadline, timelineDetail, now)) + state.timeline).take(80)
        } else state.timeline
        return state.copy(
            ledger = nextLedger,
            taxableIncomePeriod = nextTaxable,
            taxDeductionsPeriod = nextDeductions,
            timeline = nextTimeline
        )
    }

    fun grantXp(state: CreatorLifeState, addXp: Int): CreatorLifeState {
        val nextXp = (state.xp + addXp).coerceAtLeast(0L)
        val nextLvl = CreatorLifeEngine.computeLevelFromXp(nextXp)
        val nextTimeline = if (nextLvl > state.level) {
            (listOf(
                TimelineEntry(
                    "tl_lvl_${nextLvl}_${System.currentTimeMillis()}",
                    "Level",
                    "Reached Creator Level $nextLvl",
                    "Unlocked title: ${CreatorLifeEngine.levelTitle(nextLvl)}",
                    System.currentTimeMillis()
                )
            ) + state.timeline).take(80)
        } else state.timeline
        return state.copy(xp = nextXp, level = nextLvl, timeline = nextTimeline)
    }

    fun advanceQuest(state: CreatorLifeState, metricKey: String, delta: Long = 1L): CreatorLifeState {
        val nextQuests = state.quests.map { q ->
            if (q.metricKey == metricKey && !q.claimed) {
                q.copy(progress = (q.progress + delta).coerceAtMost(q.target))
            } else q
        }
        return state.copy(quests = nextQuests)
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        _state.value = CreatorLifeEngine.defaultState()
    }

    private fun save(s: CreatorLifeState) {
        val o = JSONObject().apply {
            put("auraScore", s.auraScore)
            put("energy", s.energy)
            put("isBurnedOut", s.isBurnedOut)
            put("xp", s.xp)
            put("level", s.level)
            put("dailyStreak", s.dailyStreak)
            put("streakFreezeTokens", s.streakFreezeTokens)
            put("lastCheckInDayKey", s.lastCheckInDayKey)
            put("lastSpinDayKey", s.lastSpinDayKey)
            put("verificationStatus", s.verificationStatus.name)
            put("verifiedSinceEpochMs", s.verifiedSinceEpochMs)
            put("algorithmMood", s.algorithmMood.name)
            put("moodLastRotatedEpochMs", s.moodLastRotatedEpochMs)
            put("abTestWins", s.abTestWins)
            put("remixCount", s.remixCount)
            put("creditScore", s.creditScore)
            put("taxableIncomePeriod", s.taxableIncomePeriod)
            put("taxDeductionsPeriod", s.taxDeductionsPeriod)
            put("taxesDueCoins", s.taxesDueCoins)
            put("lastTaxCycleEpochMs", s.lastTaxCycleEpochMs)
            put("lastWageCycleEpochMs", s.lastWageCycleEpochMs)
            put("awardsSeason", s.awardsSeason)
            put("lastVacationEpochMs", s.lastVacationEpochMs)
            put("totalPostsTracked", s.totalPostsTracked)
            put("totalLivesTracked", s.totalLivesTracked)
            put("totalSalesTracked", s.totalSalesTracked)
            put("totalDealsCompleted", s.totalDealsCompleted)
            put("lastTickEpochMs", s.lastTickEpochMs)

            put("pinnedPostIds", JSONArray(s.pinnedPostIds))
            put("hiddenCommentTokens", JSONArray(s.hiddenCommentTokens))

            put("challenges", JSONArray().apply {
                s.challenges.forEach { c ->
                    put(JSONObject().put("id", c.id).put("title", c.title).put("hashtag", c.hashtag).put("rewardCoins", c.rewardCoins).put("bonusXp", c.bonusXp).put("completed", c.completed))
                }
            })
            put("trends", JSONArray().apply {
                s.trends.forEach { t ->
                    put(JSONObject().put("tag", t.tag).put("category", t.category).put("momentumPct", t.momentumPct).put("isHot", t.isHot))
                }
            })
            put("scheduledPosts", JSONArray().apply {
                s.scheduledPosts.forEach { p ->
                    put(JSONObject().put("id", p.id).put("caption", p.caption).put("mediaType", p.mediaType).put("mediaKey", p.mediaKey).put("publishAtEpochMs", p.publishAtEpochMs).put("dateLabel", p.dateLabel).put("peakBonusPct", p.peakBonusPct).put("published", p.published))
                }
            })
            put("drafts", JSONArray().apply {
                s.drafts.forEach { d ->
                    put(JSONObject().put("id", d.id).put("title", d.title).put("caption", d.caption).put("mediaType", d.mediaType).put("mediaKey", d.mediaKey).put("updatedAtMs", d.updatedAtMs))
                }
            })
            put("collabs", JSONArray().apply {
                s.collabs.forEach { c ->
                    put(JSONObject().put("id", c.id).put("creatorName", c.creatorName).put("handle", c.handle).put("niche", c.niche).put("followerCount", c.followerCount).put("feeCoins", c.feeCoins).put("estGainConnections", c.estGainConnections).put("status", c.status))
                }
            })
            s.activeRivalry?.let { r ->
                put("activeRivalry", JSONObject().put("id", r.id).put("rivalHandle", r.rivalHandle).put("rivalName", r.rivalName).put("accusation", r.accusation).put("severity", r.severity).put("resolved", r.resolved))
            }
            put("deals", JSONArray().apply {
                s.deals.forEach { d ->
                    put(JSONObject().put("id", d.id).put("brandName", d.brandName).put("tier", d.tier).put("minFollowers", d.minFollowers).put("basePayoutCoins", d.basePayoutCoins).put("negotiatedPayoutCoins", d.negotiatedPayoutCoins).put("targetViews", d.targetViews).put("progressViews", d.progressViews).put("deadlineEpochMs", d.deadlineEpochMs).put("status", d.status))
                }
            })
            put("stocks", JSONArray().apply {
                s.stocks.forEach { st ->
                    put(JSONObject().put("ticker", st.ticker).put("name", st.name).put("sector", st.sector).put("price", st.price).put("prevPrice", st.prevPrice).put("dividendPct", st.dividendPct).put("volatilityPct", st.volatilityPct))
                }
            })
            put("holdings", JSONArray().apply {
                s.holdings.forEach { h ->
                    put(JSONObject().put("ticker", h.ticker).put("shares", h.shares).put("avgBuyPrice", h.avgBuyPrice))
                }
            })
            put("savingsGoals", JSONArray().apply {
                s.savingsGoals.forEach { g ->
                    put(JSONObject().put("id", g.id).put("title", g.title).put("depositedCoins", g.depositedCoins).put("targetCoins", g.targetCoins).put("apyPct", g.apyPct).put("lastAccrualEpochMs", g.lastAccrualEpochMs))
                }
            })
            put("loans", JSONArray().apply {
                s.loans.forEach { l ->
                    put(JSONObject().put("id", l.id).put("principalCoins", l.principalCoins).put("remainingCoins", l.remainingCoins).put("interestPct", l.interestPct).put("nextPaymentEpochMs", l.nextPaymentEpochMs))
                }
            })
            put("ledger", JSONArray().apply {
                s.ledger.take(60).forEach { e ->
                    put(JSONObject().put("id", e.id).put("category", e.category).put("description", e.description).put("amountCoins", e.amountCoins).put("timestampEpochMs", e.timestampEpochMs))
                }
            })
            put("affiliates", JSONArray().apply {
                s.affiliates.forEach { a ->
                    put(JSONObject().put("id", a.id).put("brandName", a.brandName).put("code", a.code).put("commissionPct", a.commissionPct).put("clicks", a.clicks).put("earnedCoins", a.earnedCoins))
                }
            })
            put("bundles", JSONArray().apply {
                s.bundles.forEach { b ->
                    put(JSONObject().put("id", b.id).put("title", b.title).put("discountPct", b.discountPct).put("priceCoins", b.priceCoins).put("unitsSold", b.unitsSold).put("active", b.active))
                }
            })
            put("fanClub", JSONObject().apply {
                val fc = s.fanClub
                put("enabled", fc.enabled); put("bronzePrice", fc.bronzePrice); put("silverPrice", fc.silverPrice); put("goldPrice", fc.goldPrice)
                put("bronzeMembers", fc.bronzeMembers); put("silverMembers", fc.silverMembers); put("goldMembers", fc.goldMembers)
                put("lifetimeCoins", fc.lifetimeCoins); put("lastPayoutEpochMs", fc.lastPayoutEpochMs)
            })
            put("fanGifts", JSONArray().apply {
                s.fanGifts.take(40).forEach { g ->
                    put(JSONObject().put("id", g.id).put("fanHandle", g.fanHandle).put("giftName", g.giftName).put("coinValue", g.coinValue).put("timestampEpochMs", g.timestampEpochMs))
                }
            })
            put("fanMail", JSONArray().apply {
                s.fanMail.take(30).forEach { m ->
                    put(JSONObject().put("id", m.id).put("fanHandle", m.fanHandle).put("question", m.question).put("answered", m.answered).put("answerText", m.answerText).put("timestampEpochMs", m.timestampEpochMs))
                }
            })
            put("awards", JSONArray().apply {
                s.awards.forEach { a ->
                    put(JSONObject().put("id", a.id).put("category", a.category).put("season", a.season).put("minScoreLabel", a.minScoreLabel).put("won", a.won).put("ceremonyDone", a.ceremonyDone))
                }
            })
            put("trophies", JSONArray().apply {
                s.trophies.forEach { t ->
                    put(JSONObject().put("id", t.id).put("title", t.title).put("description", t.description).put("rewardCoins", t.rewardCoins).put("rewardAura", t.rewardAura).put("unlocked", t.unlocked).put("claimed", t.claimed))
                }
            })
            put("staff", JSONArray().apply {
                s.staff.forEach { st ->
                    put(JSONObject().put("id", st.id).put("role", st.role.name).put("name", st.name).put("level", st.level).put("morale", st.morale))
                }
            })
            put("gear", JSONArray().apply {
                s.gear.forEach { g ->
                    put(JSONObject().put("type", g.type.name).put("level", g.level))
                }
            })
            put("estates", JSONArray().apply {
                s.estates.forEach { e ->
                    put(JSONObject().put("id", e.id).put("name", e.name).put("location", e.location).put("buyPrice", e.buyPrice).put("currentValue", e.currentValue).put("statusBonus", e.statusBonus).put("owned", e.owned))
                }
            })
            put("vehicles", JSONArray().apply {
                s.vehicles.forEach { v ->
                    put(JSONObject().put("id", v.id).put("name", v.name).put("brand", v.brand).put("buyPrice", v.buyPrice).put("auraBoost", v.auraBoost).put("owned", v.owned))
                }
            })
            put("wardrobe", JSONArray().apply {
                s.wardrobe.forEach { w ->
                    put(JSONObject().put("id", w.id).put("name", w.name).put("slot", w.slot).put("buyPrice", w.buyPrice).put("luxuryPoints", w.luxuryPoints).put("owned", w.owned))
                }
            })
            s.pendingLifeEvent?.let { ev ->
                put("pendingLifeEvent", JSONObject().put("id", ev.id).put("title", ev.title).put("prompt", ev.prompt).put("choiceALabel", ev.choiceALabel).put("choiceBLabel", ev.choiceBLabel).put("resolved", ev.resolved))
            }
            put("circles", JSONArray().apply {
                s.circles.forEach { c ->
                    put(JSONObject().put("id", c.id).put("name", c.name).put("niche", c.niche).put("members", c.members).put("joined", c.joined).put("postsCount", c.postsCount))
                }
            })
            put("polls", JSONArray().apply {
                s.polls.forEach { p ->
                    put(JSONObject().put("id", p.id).put("question", p.question).put("optionA", p.optionA).put("optionB", p.optionB).put("votesA", p.votesA).put("votesB", p.votesB).put("votedOption", p.votedOption).put("rewardCoins", p.rewardCoins))
                }
            })
            put("vaultFolders", JSONArray().apply {
                s.vaultFolders.forEach { f ->
                    put(JSONObject().put("id", f.id).put("name", f.name).put("postIds", JSONArray(f.postIds)))
                }
            })
            put("timeline", JSONArray().apply {
                s.timeline.take(80).forEach { t ->
                    put(JSONObject().put("id", t.id).put("category", t.category).put("headline", t.headline).put("detail", t.detail).put("timestampEpochMs", t.timestampEpochMs))
                }
            })
            put("quests", JSONArray().apply {
                s.quests.forEach { q ->
                    put(JSONObject().put("id", q.id).put("title", q.title).put("period", q.period).put("metricKey", q.metricKey).put("progress", q.progress).put("target", q.target).put("rewardCoins", q.rewardCoins).put("rewardXp", q.rewardXp).put("claimed", q.claimed))
                }
            })
        }
        prefs.edit().putString(KEY_STATE, o.toString()).apply()
    }

    private fun load(): CreatorLifeState {
        val def = CreatorLifeEngine.defaultState()
        val raw = prefs.getString(KEY_STATE, "").orEmpty()
        if (raw.isBlank()) return def
        return runCatching {
            val o = JSONObject(raw)
            val challenges = o.optJSONArray("challenges")?.mapObjects { c ->
                ChallengeItem(c.optString("id"), c.optString("title"), c.optString("hashtag"), c.optLong("rewardCoins"), c.optInt("bonusXp"), c.optBoolean("completed"))
            }?.takeIf { it.isNotEmpty() } ?: def.challenges
            val trends = o.optJSONArray("trends")?.mapObjects { t ->
                TrendTag(t.optString("tag"), t.optString("category"), t.optInt("momentumPct"), t.optBoolean("isHot"))
            }?.takeIf { it.isNotEmpty() } ?: def.trends
            val scheduled = o.optJSONArray("scheduledPosts")?.mapObjects { p ->
                ScheduledPostItem(p.optString("id"), p.optString("caption"), p.optString("mediaType", "PHOTO"), p.optString("mediaKey", "avatar_studio_01"), p.optLong("publishAtEpochMs"), p.optString("dateLabel"), p.optInt("peakBonusPct", 20), p.optBoolean("published"))
            } ?: emptyList()
            val drafts = o.optJSONArray("drafts")?.mapObjects { d ->
                DraftPostItem(d.optString("id"), d.optString("title"), d.optString("caption"), d.optString("mediaType", "PHOTO"), d.optString("mediaKey", "avatar_studio_01"), d.optLong("updatedAtMs"))
            } ?: emptyList()
            val collabs = o.optJSONArray("collabs")?.mapObjects { c ->
                CollabInviteItem(c.optString("id"), c.optString("creatorName"), c.optString("handle"), c.optString("niche"), c.optLong("followerCount"), c.optLong("feeCoins"), c.optLong("estGainConnections"), c.optString("status", "OPEN"))
            }?.takeIf { it.isNotEmpty() } ?: def.collabs
            val rivalry = o.optJSONObject("activeRivalry")?.let { r ->
                RivalryEvent(r.optString("id"), r.optString("rivalHandle"), r.optString("rivalName"), r.optString("accusation"), r.optInt("severity", 1), r.optBoolean("resolved"))
            }
            val deals = o.optJSONArray("deals")?.mapObjects { d ->
                BrandDeal(d.optString("id"), d.optString("brandName"), d.optString("tier"), d.optLong("minFollowers"), d.optLong("basePayoutCoins"), d.optLong("negotiatedPayoutCoins"), d.optLong("targetViews"), d.optLong("progressViews"), d.optLong("deadlineEpochMs"), d.optString("status", "AVAILABLE"))
            }?.takeIf { it.isNotEmpty() } ?: def.deals
            val stocks = o.optJSONArray("stocks")?.mapObjects { st ->
                StockAsset(st.optString("ticker"), st.optString("name"), st.optString("sector"), st.optLong("price", 100L), st.optLong("prevPrice", 100L), st.optDouble("dividendPct", 1.0), st.optInt("volatilityPct", 8))
            }?.takeIf { it.isNotEmpty() } ?: def.stocks
            val holdings = o.optJSONArray("holdings")?.mapObjects { h ->
                StockHolding(h.optString("ticker"), h.optLong("shares"), h.optLong("avgBuyPrice"))
            } ?: emptyList()
            val savings = o.optJSONArray("savingsGoals")?.mapObjects { g ->
                SavingsGoal(g.optString("id"), g.optString("title"), g.optLong("depositedCoins"), g.optLong("targetCoins"), g.optInt("apyPct", 8), g.optLong("lastAccrualEpochMs"))
            } ?: emptyList()
            val loans = o.optJSONArray("loans")?.mapObjects { l ->
                BankLoan(l.optString("id"), l.optLong("principalCoins"), l.optLong("remainingCoins"), l.optInt("interestPct", 10), l.optLong("nextPaymentEpochMs"))
            } ?: emptyList()
            val ledger = o.optJSONArray("ledger")?.mapObjects { e ->
                LedgerEntry(e.optString("id"), e.optString("category"), e.optString("description"), e.optLong("amountCoins"), e.optLong("timestampEpochMs"))
            } ?: emptyList()
            val affiliates = o.optJSONArray("affiliates")?.mapObjects { a ->
                AffiliateLink(a.optString("id"), a.optString("brandName"), a.optString("code"), a.optInt("commissionPct", 10), a.optLong("clicks"), a.optLong("earnedCoins"))
            }?.takeIf { it.isNotEmpty() } ?: def.affiliates
            val bundles = o.optJSONArray("bundles")?.mapObjects { b ->
                MerchBundle(b.optString("id"), b.optString("title"), b.optInt("discountPct", 15), b.optLong("priceCoins", 99L), b.optLong("unitsSold"), b.optBoolean("active"))
            }?.takeIf { it.isNotEmpty() } ?: def.bundles
            val fanClub = o.optJSONObject("fanClub")?.let { fc ->
                FanClubState(fc.optBoolean("enabled"), fc.optLong("bronzePrice", 10L), fc.optLong("silverPrice", 25L), fc.optLong("goldPrice", 60L), fc.optLong("bronzeMembers"), fc.optLong("silverMembers"), fc.optLong("goldMembers"), fc.optLong("lifetimeCoins"), fc.optLong("lastPayoutEpochMs"))
            } ?: FanClubState()
            val gifts = o.optJSONArray("fanGifts")?.mapObjects { g ->
                FanGiftItem(g.optString("id"), g.optString("fanHandle"), g.optString("giftName"), g.optLong("coinValue"), g.optLong("timestampEpochMs"))
            } ?: emptyList()
            val fanMail = o.optJSONArray("fanMail")?.mapObjects { m ->
                FanMailItem(m.optString("id"), m.optString("fanHandle"), m.optString("question"), m.optBoolean("answered"), m.optString("answerText"), m.optLong("timestampEpochMs"))
            }?.takeIf { it.isNotEmpty() } ?: def.fanMail
            val awards = o.optJSONArray("awards")?.mapObjects { a ->
                AwardNomination(a.optString("id"), a.optString("category"), a.optInt("season", 1), a.optString("minScoreLabel"), a.optBoolean("won"), a.optBoolean("ceremonyDone"))
            }?.takeIf { it.isNotEmpty() } ?: def.awards
            val trophies = o.optJSONArray("trophies")?.mapObjects { t ->
                TrophyItem(t.optString("id"), t.optString("title"), t.optString("description"), t.optLong("rewardCoins"), t.optInt("rewardAura"), t.optBoolean("unlocked"), t.optBoolean("claimed"))
            }?.takeIf { it.isNotEmpty() } ?: def.trophies
            val staff = o.optJSONArray("staff")?.mapObjects { st ->
                val role = StaffRole.entries.firstOrNull { it.name == st.optString("role") } ?: StaffRole.EDITOR
                StaffMember(st.optString("id"), role, st.optString("name"), st.optInt("level", 1), st.optInt("morale", 85))
            } ?: emptyList()
            val gear = o.optJSONArray("gear")?.mapObjects { g ->
                val type = GearType.entries.firstOrNull { it.name == g.optString("type") } ?: GearType.CAMERA
                StudioGearItem(type, g.optInt("level", 0))
            }?.takeIf { it.isNotEmpty() } ?: def.gear
            val estates = o.optJSONArray("estates")?.mapObjects { e ->
                EstateProperty(e.optString("id"), e.optString("name"), e.optString("location"), e.optLong("buyPrice"), e.optLong("currentValue"), e.optInt("statusBonus"), e.optBoolean("owned"))
            }?.takeIf { it.isNotEmpty() } ?: def.estates
            val vehicles = o.optJSONArray("vehicles")?.mapObjects { v ->
                LuxuryVehicle(v.optString("id"), v.optString("name"), v.optString("brand"), v.optLong("buyPrice"), v.optInt("auraBoost"), v.optBoolean("owned"))
            }?.takeIf { it.isNotEmpty() } ?: def.vehicles
            val wardrobe = o.optJSONArray("wardrobe")?.mapObjects { w ->
                WardrobeItem(w.optString("id"), w.optString("name"), w.optString("slot"), w.optLong("buyPrice"), w.optInt("luxuryPoints"), w.optBoolean("owned"))
            }?.takeIf { it.isNotEmpty() } ?: def.wardrobe
            val lifeEv = o.optJSONObject("pendingLifeEvent")?.let { ev ->
                LifeMilestoneCard(ev.optString("id"), ev.optString("title"), ev.optString("prompt"), ev.optString("choiceALabel"), ev.optString("choiceBLabel"), ev.optBoolean("resolved"))
            }
            val circles = o.optJSONArray("circles")?.mapObjects { c ->
                CommunityCircle(c.optString("id"), c.optString("name"), c.optString("niche"), c.optLong("members"), c.optBoolean("joined"), c.optLong("postsCount"))
            }?.takeIf { it.isNotEmpty() } ?: def.circles
            val polls = o.optJSONArray("polls")?.mapObjects { p ->
                CommunityPoll(p.optString("id"), p.optString("question"), p.optString("optionA"), p.optString("optionB"), p.optLong("votesA"), p.optLong("votesB"), p.optString("votedOption"), p.optLong("rewardCoins", 20L))
            }?.takeIf { it.isNotEmpty() } ?: def.polls
            val folders = o.optJSONArray("vaultFolders")?.mapObjects { f ->
                val ids = f.optJSONArray("postIds")?.let { arr -> List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() } } ?: emptyList()
                VaultFolder(f.optString("id"), f.optString("name"), ids)
            }?.takeIf { it.isNotEmpty() } ?: def.vaultFolders
            val timeline = o.optJSONArray("timeline")?.mapObjects { t ->
                TimelineEntry(t.optString("id"), t.optString("category"), t.optString("headline"), t.optString("detail"), t.optLong("timestampEpochMs"))
            } ?: emptyList()
            val quests = o.optJSONArray("quests")?.mapObjects { q ->
                QuestItem(q.optString("id"), q.optString("title"), q.optString("period"), q.optString("metricKey"), q.optLong("progress"), q.optLong("target"), q.optLong("rewardCoins"), q.optInt("rewardXp"), q.optBoolean("claimed"))
            }?.takeIf { it.isNotEmpty() } ?: def.quests

            CreatorLifeState(
                auraScore = o.optInt("auraScore", 55),
                energy = o.optInt("energy", 100),
                isBurnedOut = o.optBoolean("isBurnedOut", false),
                xp = o.optLong("xp", 0L),
                level = o.optInt("level", 1),
                dailyStreak = o.optInt("dailyStreak", 0),
                streakFreezeTokens = o.optInt("streakFreezeTokens", 1),
                lastCheckInDayKey = o.optString("lastCheckInDayKey"),
                lastSpinDayKey = o.optString("lastSpinDayKey"),
                verificationStatus = VerificationStatus.entries.firstOrNull { it.name == o.optString("verificationStatus") } ?: VerificationStatus.NONE,
                verifiedSinceEpochMs = o.optLong("verifiedSinceEpochMs", 0L),
                algorithmMood = AlgorithmMood.entries.firstOrNull { it.name == o.optString("algorithmMood") } ?: AlgorithmMood.MOTION_WAVE,
                moodLastRotatedEpochMs = o.optLong("moodLastRotatedEpochMs", def.moodLastRotatedEpochMs),
                challenges = challenges,
                trends = trends,
                scheduledPosts = scheduled,
                drafts = drafts,
                collabs = collabs,
                activeRivalry = rivalry,
                pinnedPostIds = o.optJSONArray("pinnedPostIds")?.let { arr -> List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() } } ?: emptyList(),
                hiddenCommentTokens = o.optJSONArray("hiddenCommentTokens")?.let { arr -> List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() } } ?: emptyList(),
                abTestWins = o.optInt("abTestWins", 0),
                remixCount = o.optInt("remixCount", 0),
                deals = deals,
                stocks = stocks,
                holdings = holdings,
                savingsGoals = savings,
                loans = loans,
                creditScore = o.optInt("creditScore", 680),
                taxableIncomePeriod = o.optLong("taxableIncomePeriod", 0L),
                taxDeductionsPeriod = o.optLong("taxDeductionsPeriod", 0L),
                taxesDueCoins = o.optLong("taxesDueCoins", 0L),
                lastTaxCycleEpochMs = o.optLong("lastTaxCycleEpochMs", def.lastTaxCycleEpochMs),
                lastWageCycleEpochMs = o.optLong("lastWageCycleEpochMs", def.lastWageCycleEpochMs),
                ledger = ledger,
                affiliates = affiliates,
                bundles = bundles,
                fanClub = fanClub,
                fanGifts = gifts,
                fanMail = fanMail,
                awards = awards,
                awardsSeason = o.optInt("awardsSeason", 1),
                trophies = trophies,
                staff = staff,
                gear = gear,
                estates = estates,
                vehicles = vehicles,
                wardrobe = wardrobe,
                pendingLifeEvent = lifeEv,
                lastVacationEpochMs = o.optLong("lastVacationEpochMs", 0L),
                circles = circles,
                polls = polls,
                vaultFolders = folders,
                timeline = timeline,
                quests = quests,
                totalPostsTracked = o.optLong("totalPostsTracked", 0L),
                totalLivesTracked = o.optLong("totalLivesTracked", 0L),
                totalSalesTracked = o.optLong("totalSalesTracked", 0L),
                totalDealsCompleted = o.optLong("totalDealsCompleted", 0L),
                lastTickEpochMs = o.optLong("lastTickEpochMs", def.lastTickEpochMs)
            )
        }.getOrDefault(def)
    }

    private fun <T> JSONArray.mapObjects(block: (JSONObject) -> T): List<T> = buildList {
        for (i in 0 until length()) {
            optJSONObject(i)?.let { add(block(it)) }
        }
    }

    companion object {
        private const val PREFS_NAME = "famegram_creator_life_v1"
        private const val KEY_STATE = "state_json"
    }
}
