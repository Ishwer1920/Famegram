package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class CreatorExpansionWave2Store(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<Wave2State> = _state.asStateFlow()

    fun update(transform: (Wave2State) -> Wave2State) {
        val next = transform(_state.value)
        _state.value = next
        save(next)
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        _state.value = Wave2State()
    }

    private fun save(s: Wave2State) {
        val root = JSONObject().apply {
            put("selectedColorGrade", s.selectedColorGrade)
            put("bRollClips", s.bRollClips)
            put("thumbnailTitleA", s.thumbnailTitleA)
            put("thumbnailTitleB", s.thumbnailTitleB)
            put("lastThumbnailWinner", s.lastThumbnailWinner)
            put("optimalUploadHour", s.optimalUploadHour)
            put("multiCamLevel", s.multiCamLevel)
            put("subtitleAutoSync", s.subtitleAutoSync)
            put("sponsorScriptSlotText", s.sponsorScriptSlotText)
            put("shippingSpeedTier", s.shippingSpeedTier)
            put("dynamicPriceMultiplierPct", s.dynamicPriceMultiplierPct)
            put("warrantyReserveCoins", s.warrantyReserveCoins)
            put("seedingCampaignRuns", s.seedingCampaignRuns)
            put("trademarkFiled", s.trademarkFiled)
            put("franchiseLicensesSold", s.franchiseLicensesSold)
            put("pressConferencesHeld", s.pressConferencesHeld)
            put("documentaryStatus", s.documentaryStatus)
            put("bookTitle", s.bookTitle)
            put("bookSalesCoins", s.bookSalesCoins)
            put("speakingBookings", s.speakingBookings)
            put("walkOfFameUnlocked", s.walkOfFameUnlocked)
            put("fameConHostedCount", s.fameConHostedCount)
            put("hallOfFameInducted", s.hallOfFameInducted)
            put("forbesRankLabel", s.forbesRankLabel)
            put("superfanShoutoutsSent", s.superfanShoutoutsSent)
            put("collabSplitPct", s.collabSplitPct)
            put("challengeLeagueWins", s.challengeLeagueWins)
            put("reactionQueueCount", s.reactionQueueCount)
            put("btsExclusiveCount", s.btsExclusiveCount)
            put("birthdaysCelebrated", s.birthdaysCelebrated)
            put("activeVoiceLounge", s.activeVoiceLounge)
            put("moderatorTeamCount", s.moderatorTeamCount)
            put("taxShieldActive", s.taxShieldActive)
            put("gearInsuranceActive", s.gearInsuranceActive)
            put("autoRepostEnabled", s.autoRepostEnabled)
            put("exportedReportsCount", s.exportedReportsCount)
            put("selectedCaptionIdea", s.selectedCaptionIdea)
            put("cpmTierLevel", s.cpmTierLevel)
            put("ipoReadinessPct", s.ipoReadinessPct)

            put("soundFx", JSONArray(s.soundFxUnlocked))
            put("calendar", JSONArray(s.calendarPostsThisWeek))
            put("scripts", JSONArray().apply {
                s.scriptTemplates.forEach { t ->
                    put(JSONObject().put("id", t.id).put("title", t.title).put("hook", t.hook).put("niche", t.niche).put("uses", t.uses))
                }
            })
            put("series", JSONArray().apply {
                s.seriesList.forEach { x ->
                    put(JSONObject().put("id", x.id).put("title", x.title).put("ep", x.episodes).put("views", x.totalViews))
                }
            })
            put("suppliers", JSONArray().apply {
                s.suppliers.forEach { x ->
                    put(JSONObject().put("id", x.id).put("name", x.name).put("region", x.region).put("q", x.qualityScore).put("d", x.unitCostDiscountPct).put("cost", x.cost).put("active", x.active))
                }
            })
            put("warehouses", JSONArray().apply {
                s.warehouses.forEach { x ->
                    put(JSONObject().put("id", x.id).put("region", x.region).put("city", x.hubCity).put("boost", x.stockBoostPct).put("cost", x.cost).put("u", x.unlocked))
                }
            })
            put("popups", JSONArray().apply {
                s.popups.forEach { x ->
                    put(JSONObject().put("id", x.id).put("city", x.city).put("cost", x.cost).put("rev", x.revenueGenerated).put("open", x.open))
                }
            })
            put("b2b", JSONArray().apply {
                s.b2bContracts.forEach { x ->
                    put(JSONObject().put("id", x.id).put("client", x.client).put("units", x.units).put("pay", x.payoutCoins).put("st", x.status))
                }
            })
            put("tours", JSONArray().apply {
                s.worldTourStops.forEach { x ->
                    put(JSONObject().put("id", x.id).put("city", x.city).put("venue", x.venue).put("minF", x.minFollowers).put("pay", x.payoutCoins).put("done", x.completed))
                }
            })
            put("charities", JSONArray().apply {
                s.charities.forEach { x ->
                    put(JSONObject().put("id", x.id).put("name", x.name).put("don", x.donatedCoins).put("aura", x.auraGainPer100))
                }
            })
            put("capsules", JSONArray().apply {
                s.legacyCapsules.forEach { x ->
                    put(JSONObject().put("id", x.id).put("msg", x.message).put("ts", x.sealedAtEpochMs))
                }
            })
            put("fanArt", JSONArray().apply {
                s.fanArtEntries.forEach { x ->
                    put(JSONObject().put("id", x.id).put("artist", x.artist).put("title", x.title).put("votes", x.votes).put("cr", x.crowned))
                }
            })
            put("ama", JSONArray().apply {
                s.amaQueue.forEach { x ->
                    put(JSONObject().put("id", x.id).put("fan", x.fanName).put("q", x.question).put("ans", x.answered))
                }
            })
            put("mentees", JSONArray().apply {
                s.mentees.forEach { x ->
                    put(JSONObject().put("id", x.id).put("name", x.name).put("h", x.handle).put("p", x.progressPct).put("g", x.graduated))
                }
            })
            put("tokens", JSONArray().apply {
                s.tokens.forEach { x ->
                    put(JSONObject().put("sym", x.symbol).put("name", x.name).put("px", x.priceCoins).put("held", x.held))
                }
            })
            put("startups", JSONArray().apply {
                s.angelStartups.forEach { x ->
                    put(JSONObject().put("id", x.id).put("name", x.name).put("sec", x.sector).put("buy", x.buyInCoins).put("inv", x.investedCoins).put("mult", x.multiplePct))
                }
            })
            put("rentals", JSONArray().apply {
                s.rentalProperties.forEach { x ->
                    put(JSONObject().put("id", x.id).put("name", x.name).put("cost", x.cost).put("inc", x.incomePerTick).put("own", x.owned))
                }
            })
            put("renewals", JSONArray().apply {
                s.renewalReminders.forEach { x ->
                    put(JSONObject().put("id", x.id).put("brand", x.brand).put("days", x.daysLeft).put("ren", x.renewed))
                }
            })
        }
        prefs.edit().putString(KEY_JSON, root.toString()).apply()
    }

    private fun load(): Wave2State {
        val raw = prefs.getString(KEY_JSON, null) ?: return Wave2State()
        return runCatching {
            val o = JSONObject(raw)
            val d = Wave2State()
            val scripts = o.optJSONArray("scripts")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    ScriptTemplate(x.optString("id"), x.optString("title"), x.optString("hook"), x.optString("niche"), x.optInt("uses"))
                }
            } ?: d.scriptTemplates
            val series = o.optJSONArray("series")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    SeriesSeason(x.optString("id"), x.optString("title"), x.optInt("ep", 1), x.optLong("views"))
                }
            } ?: d.seriesList
            val suppliers = o.optJSONArray("suppliers")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    FactorySupplier(x.optString("id"), x.optString("name"), x.optString("region"), x.optInt("q"), x.optInt("d"), x.optLong("cost"), x.optBoolean("active"))
                }
            } ?: d.suppliers
            val warehouses = o.optJSONArray("warehouses")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    GlobalWarehouse(x.optString("id"), x.optString("region"), x.optString("city"), x.optInt("boost"), x.optLong("cost"), x.optBoolean("u"))
                }
            } ?: d.warehouses
            val popups = o.optJSONArray("popups")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    RetailPopup(x.optString("id"), x.optString("city"), x.optLong("cost"), x.optLong("rev"), x.optBoolean("open"))
                }
            } ?: d.popups
            val b2b = o.optJSONArray("b2b")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    B2bContract(x.optString("id"), x.optString("client"), x.optLong("units"), x.optLong("pay"), x.optString("st", "OPEN"))
                }
            } ?: d.b2bContracts
            val tours = o.optJSONArray("tours")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    WorldTourStop(x.optString("id"), x.optString("city"), x.optString("venue"), x.optLong("minF"), x.optLong("pay"), x.optBoolean("done"))
                }
            } ?: d.worldTourStops
            val charities = o.optJSONArray("charities")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    CharityCause(x.optString("id"), x.optString("name"), x.optLong("don"), x.optInt("aura", 2))
                }
            } ?: d.charities
            val capsules = o.optJSONArray("capsules")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    LegacyCapsule(x.optString("id"), x.optString("msg"), x.optLong("ts"))
                }
            } ?: d.legacyCapsules
            val fanArt = o.optJSONArray("fanArt")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    FanArtEntry(x.optString("id"), x.optString("artist"), x.optString("title"), x.optInt("votes"), x.optBoolean("cr"))
                }
            } ?: d.fanArtEntries
            val ama = o.optJSONArray("ama")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    AmaQuestion(x.optString("id"), x.optString("fan"), x.optString("q"), x.optBoolean("ans"))
                }
            } ?: d.amaQueue
            val mentees = o.optJSONArray("mentees")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    MenteeRookie(x.optString("id"), x.optString("name"), x.optString("h"), x.optInt("p"), x.optBoolean("g"))
                }
            } ?: d.mentees
            val tokens = o.optJSONArray("tokens")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    CreatorToken(x.optString("sym"), x.optString("name"), x.optDouble("px", 24.0), x.optDouble("held", 0.0))
                }
            } ?: d.tokens
            val startups = o.optJSONArray("startups")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    AngelStartup(x.optString("id"), x.optString("name"), x.optString("sec"), x.optLong("buy"), x.optLong("inv"), x.optInt("mult", 100))
                }
            } ?: d.angelStartups
            val rentals = o.optJSONArray("rentals")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    RentalProperty(x.optString("id"), x.optString("name"), x.optLong("cost"), x.optLong("inc"), x.optBoolean("own"))
                }
            } ?: d.rentalProperties
            val renewals = o.optJSONArray("renewals")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val x = arr.getJSONObject(i)
                    RenewalReminder(x.optString("id"), x.optString("brand"), x.optInt("days"), x.optBoolean("ren"))
                }
            } ?: d.renewalReminders
            val sfx = o.optJSONArray("soundFx")?.let { arr -> (0 until arr.length()).map { arr.getString(it) } } ?: d.soundFxUnlocked
            val cal = o.optJSONArray("calendar")?.let { arr -> (0 until arr.length()).map { arr.getInt(it) } } ?: d.calendarPostsThisWeek

            Wave2State(
                scriptTemplates = scripts,
                selectedColorGrade = o.optString("selectedColorGrade", d.selectedColorGrade),
                bRollClips = o.optInt("bRollClips", d.bRollClips),
                thumbnailTitleA = o.optString("thumbnailTitleA", d.thumbnailTitleA),
                thumbnailTitleB = o.optString("thumbnailTitleB", d.thumbnailTitleB),
                lastThumbnailWinner = o.optString("lastThumbnailWinner"),
                optimalUploadHour = o.optString("optimalUploadHour", d.optimalUploadHour),
                seriesList = series,
                multiCamLevel = o.optInt("multiCamLevel", 1),
                soundFxUnlocked = sfx,
                subtitleAutoSync = o.optBoolean("subtitleAutoSync", true),
                sponsorScriptSlotText = o.optString("sponsorScriptSlotText"),
                calendarPostsThisWeek = cal,
                suppliers = suppliers,
                warehouses = warehouses,
                shippingSpeedTier = o.optString("shippingSpeedTier", d.shippingSpeedTier),
                dynamicPriceMultiplierPct = o.optInt("dynamicPriceMultiplierPct", 100),
                warrantyReserveCoins = o.optLong("warrantyReserveCoins"),
                popups = popups,
                seedingCampaignRuns = o.optInt("seedingCampaignRuns"),
                b2bContracts = b2b,
                trademarkFiled = o.optBoolean("trademarkFiled"),
                franchiseLicensesSold = o.optInt("franchiseLicensesSold"),
                pressConferencesHeld = o.optInt("pressConferencesHeld"),
                documentaryStatus = o.optString("documentaryStatus", d.documentaryStatus),
                bookTitle = o.optString("bookTitle"),
                bookSalesCoins = o.optLong("bookSalesCoins"),
                speakingBookings = o.optInt("speakingBookings"),
                worldTourStops = tours,
                walkOfFameUnlocked = o.optBoolean("walkOfFameUnlocked"),
                charities = charities,
                fameConHostedCount = o.optInt("fameConHostedCount"),
                hallOfFameInducted = o.optBoolean("hallOfFameInducted"),
                legacyCapsules = capsules,
                forbesRankLabel = o.optString("forbesRankLabel", d.forbesRankLabel),
                superfanShoutoutsSent = o.optInt("superfanShoutoutsSent"),
                fanArtEntries = fanArt,
                amaQueue = ama,
                mentees = mentees,
                collabSplitPct = o.optInt("collabSplitPct", 50),
                challengeLeagueWins = o.optInt("challengeLeagueWins"),
                reactionQueueCount = o.optInt("reactionQueueCount", 3),
                btsExclusiveCount = o.optInt("btsExclusiveCount"),
                birthdaysCelebrated = o.optInt("birthdaysCelebrated"),
                activeVoiceLounge = o.optString("activeVoiceLounge"),
                moderatorTeamCount = o.optInt("moderatorTeamCount"),
                tokens = tokens,
                angelStartups = startups,
                rentalProperties = rentals,
                taxShieldActive = o.optBoolean("taxShieldActive"),
                gearInsuranceActive = o.optBoolean("gearInsuranceActive"),
                autoRepostEnabled = o.optBoolean("autoRepostEnabled"),
                exportedReportsCount = o.optInt("exportedReportsCount"),
                selectedCaptionIdea = o.optString("selectedCaptionIdea"),
                cpmTierLevel = o.optInt("cpmTierLevel", 1),
                renewalReminders = renewals,
                ipoReadinessPct = o.optInt("ipoReadinessPct")
            )
        }.getOrDefault(Wave2State())
    }

    companion object {
        private const val PREFS_NAME = "famegram_wave2_empire_v1"
        private const val KEY_JSON = "wave2_state_json"
    }
}
