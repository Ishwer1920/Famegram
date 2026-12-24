package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import kotlin.math.roundToLong
import kotlin.random.Random

enum class ProductCategory(
    val displayName: String,
    val baseLaunchCost: Long,
    val suggestedPrice: Long,
    val baseDemand: Int
) {
    SHORTS("Shorts", 60L, 28L, 26),
    SHOES("Shoes", 140L, 95L, 38),
    HOODIES("Hoodies", 100L, 64L, 32),
    PERFUMES("Perfumes", 120L, 78L, 30),
    STREETWEAR("Streetwear", 160L, 110L, 42),
    GADGETS("Tech Gadgets", 220L, 145L, 45),
    DRINKS("Energy Drinks", 90L, 18L, 48),
    MERCH("Merch Drop", 75L, 35L, 34);

    companion object {
        fun fromName(raw: String): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: SHORTS
    }
}

enum class VentureType(
    val displayName: String,
    val subtitle: String,
    val launchCost: Long,
    val primaryMetricLabel: String
) {
    WEBSITE("My Website", "Custom domain, traffic, SEO & ad revenue", 80L, "Views"),
    APP("Mobile App", "iOS/Android app, downloads, DAU & IAP", 180L, "Downloads"),
    AD_AGENCY("Ad Agency", "Brand clients, campaigns & retainers", 140L, "Clients"),
    STUDIO("Production Studio", "Video shoots, sponsors & collabs", 220L, "Projects"),
    NEWSLETTER("Creator Newsletter", "Subscribers, open rate & sponsors", 60L, "Subscribers");

    companion object {
        fun fromName(raw: String): VentureType =
            entries.firstOrNull { it.name == raw } ?: WEBSITE
    }
}

data class BrandProduct(
    val id: String,
    val name: String,
    val category: ProductCategory,
    val retailPrice: Long,
    val inventory: Long,
    val unitsSold: Long,
    val totalRevenue: Long,
    val views: Long,
    val promoted: Boolean,
    val createdAtMs: Long,
    val imageKey: String = "",
    val launchDateLabel: String = "",
    val isPreLaunch: Boolean = false,
    val statusTag: String = "LIVE", // SHOWCASE, HYPED, PRE-ORDER, LIVE, VIRAL, PAUSED, STRUGGLING, SOLD OUT
    val unlimitedStock: Boolean = false,
    val hypeScore: Int = 0,
    val autoSaleActive: Boolean = false
) {
    fun resolvedImageKey(): String = imageKey.ifBlank {
        when (category) {
            ProductCategory.SHOES -> "product_sneaker"
            ProductCategory.SHORTS, ProductCategory.HOODIES, ProductCategory.STREETWEAR, ProductCategory.MERCH -> "product_apparel"
            ProductCategory.PERFUMES, ProductCategory.GADGETS, ProductCategory.DRINKS -> "product_fragrance"
        }
    }
}

data class BusinessTickSummary(
    val earnedCoins: Long = 0L,
    val unitsSold: Long = 0L,
    val viewsGained: Long = 0L,
    val bonusFollowers: Long = 0L,
    val soldOutNames: List<String> = emptyList()
)

object BusinessAutoSimEngine {
    fun computeHypeMultiplier(hypeScore: Int): Double =
        1.0 + (hypeScore.coerceIn(0, 100) / 100.0) * 1.8

    fun stepProductTick(
        item: BrandProduct,
        followerCount: Long,
        isPro: Boolean,
        roll: Double = Random.nextDouble()
    ): Triple<BrandProduct, Long, Long> {
        val proMult = if (isPro) 1.35 else 1.0
        val promoMult = if (item.promoted) 1.9 else 1.0
        val hypeMult = computeHypeMultiplier(item.hypeScore)
        val audienceBase = when {
            followerCount <= 0L -> 0L
            followerCount < 500L -> (followerCount / 25L).coerceAtLeast(1L)
            followerCount < 10_000L -> (followerCount / 40L).coerceAtLeast(15L)
            followerCount < 1_000_000L -> (followerCount / 90L).coerceAtLeast(180L)
            else -> (followerCount / 180L).coerceAtLeast(8_000L)
        }

        // Phase 1: Showcase / Pre-Launch builds organic Views + Hype automatically
        if (item.isPreLaunch) {
            val viewGain = ((audienceBase * (if (item.promoted) 1.8 else 0.85) * proMult).roundToLong())
                .coerceAtLeast(if (followerCount > 0L) 2L else 0L)
            val hypeGain = when {
                followerCount >= 100_000L -> if (item.promoted) 8 else 5
                followerCount >= 1_000L -> if (item.promoted) 6 else 3
                else -> if (item.promoted) 4 else 1
            }
            val nextHype = (item.hypeScore + hypeGain).coerceIn(0, 100)
            val updated = item.copy(
                views = item.views + viewGain,
                hypeScore = nextHype,
                statusTag = if (nextHype >= 70) "HYPED" else "SHOWCASE"
            )
            return Triple(updated, 0L, 0L)
        }

        // Paused or sold-out products still accumulate light discovery views
        val hasStock = item.unlimitedStock || item.inventory > 0L
        if (!item.autoSaleActive || !hasStock) {
            val trickleViews = (audienceBase / 8L).coerceAtLeast(if (followerCount > 0L && item.promoted) 3L else 0L)
            val nextTag = if (!hasStock) "SOLD OUT" else if (!item.autoSaleActive) "PAUSED" else item.statusTag
            return Triple(item.copy(views = item.views + trickleViews, statusTag = nextTag), 0L, 0L)
        }

        // Phase 2: LIVE Auto-Sale — Views & sales stream automatically!
        val viewGain = ((audienceBase * promoMult * hypeMult * proMult).roundToLong())
            .coerceAtLeast(if (followerCount > 0L) 3L else 1L)
        val isViral = roll > 0.84 || (item.hypeScore >= 85 && roll > 0.65)
        val conversionRate = when {
            followerCount >= 1_000_000L -> 0.045
            followerCount >= 10_000L -> 0.032
            else -> 0.024
        }
        val rawUnits = ((viewGain * conversionRate * (if (isViral) 2.1 else 1.0)).roundToLong())
            .coerceAtLeast(if (followerCount > 0L) 1L else 0L)
        val soldNow = if (item.unlimitedStock) rawUnits else rawUnits.coerceAtMost(item.inventory.coerceAtLeast(0L))
        val unitMargin = (item.retailPrice * 0.65).roundToLong().coerceAtLeast(3L)
        val earned = soldNow * unitMargin
        val nextInv = if (item.unlimitedStock) item.inventory else (item.inventory - soldNow).coerceAtLeast(0L)
        val nextTag = when {
            !item.unlimitedStock && nextInv <= 0L -> "SOLD OUT"
            isViral -> "VIRAL"
            else -> "LIVE"
        }
        val updated = item.copy(
            inventory = nextInv,
            unitsSold = item.unitsSold + soldNow,
            totalRevenue = item.totalRevenue + earned,
            views = item.views + viewGain,
            statusTag = nextTag,
            autoSaleActive = item.autoSaleActive && (item.unlimitedStock || nextInv > 0L),
            hypeScore = (item.hypeScore + if (isViral) 2 else 0).coerceAtMost(100)
        )
        return Triple(updated, earned, soldNow)
    }
}

data class NewsletterIssue(
    val publication: String,
    val headline: String,
    val newsType: String
)

data class DigitalVenture(
    val id: String,
    val type: VentureType,
    val name: String,
    val urlOrHandle: String,
    val niche: String,
    val primaryCount: Long,
    val pendingRevenue: Long,
    val totalRevenue: Long,
    val level: Int,
    val engagementRate: Int,
    val createdAtMs: Long
)

data class BusinessState(
    val brandName: String = "",
    val products: List<BrandProduct> = emptyList(),
    val ventures: List<DigitalVenture> = emptyList(),
    val lifetimeRevenue: Long = 0L
)

class BusinessEmpireStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<BusinessState> = _state.asStateFlow()

    fun canLaunchMoreProducts(isPro: Boolean): Boolean =
        isPro || _state.value.products.size < FREE_MAX_PRODUCTS

    fun launchProduct(
        name: String,
        category: ProductCategory,
        retailPrice: Long,
        isPro: Boolean,
        availableCoins: Long,
        imageKey: String = "",
        launchDateLabel: String = "",
        isPreLaunch: Boolean = true,
        initialStock: Long = 100L,
        unlimitedStock: Boolean = false
    ): Result<Pair<BrandProduct, Long>> {
        val cleanName = name.trim().take(40).ifBlank { "Signature ${category.displayName}" }
        if (!canLaunchMoreProducts(isPro)) {
            return Result.failure(IllegalStateException("Basic plan allows $FREE_MAX_PRODUCTS products. Unlock Pro to launch unlimited drops & promote!"))
        }
        val cost = category.baseLaunchCost
        if (availableCoins < cost) {
            return Result.failure(IllegalStateException("Need $cost coins to launch $cleanName (you have $availableCoins)."))
        }
        val safePrice = retailPrice.coerceIn(5L, 9_999L)
        val safeStock = if (unlimitedStock) 0L else initialStock.coerceIn(1L, MAX_FINITE_STOCK)
        // Realistic: ALWAYS start at 0 views — Showcase builds organic hype before sales start!
        val product = BrandProduct(
            id = "prod_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            category = category,
            retailPrice = safePrice,
            inventory = safeStock,
            unitsSold = 0L,
            totalRevenue = 0L,
            views = 0L,
            promoted = false,
            createdAtMs = System.currentTimeMillis(),
            imageKey = imageKey.trim(),
            launchDateLabel = launchDateLabel.trim().take(32),
            isPreLaunch = isPreLaunch,
            statusTag = if (isPreLaunch) "SHOWCASE" else "LIVE",
            unlimitedStock = unlimitedStock,
            hypeScore = 0,
            autoSaleActive = !isPreLaunch
        )
        val updated = _state.value.copy(products = listOf(product) + _state.value.products)
        save(updated)
        _state.value = updated
        return Result.success(product to cost)
    }

    fun launchPreOrderNow(productId: String): BrandProduct? {
        val list = _state.value.products.toMutableList()
        val idx = list.indexOfFirst { it.id == productId }
        if (idx < 0) return null
        val cur = list[idx]
        val hasStock = cur.unlimitedStock || cur.inventory > 0L
        val updatedItem = cur.copy(
            isPreLaunch = false,
            autoSaleActive = hasStock,
            statusTag = if (hasStock) "LIVE" else "SOLD OUT"
        )
        list[idx] = updatedItem
        val next = _state.value.copy(products = list)
        save(next)
        _state.value = next
        return updatedItem
    }

    fun toggleAutoSale(productId: String): BrandProduct? {
        val list = _state.value.products.toMutableList()
        val idx = list.indexOfFirst { it.id == productId }
        if (idx < 0) return null
        val cur = list[idx]
        if (cur.isPreLaunch) return launchPreOrderNow(productId)
        val hasStock = cur.unlimitedStock || cur.inventory > 0L
        val nextActive = !cur.autoSaleActive && hasStock
        val updatedItem = cur.copy(
            autoSaleActive = nextActive,
            statusTag = when {
                !hasStock -> "SOLD OUT"
                nextActive -> "LIVE"
                else -> "PAUSED"
            }
        )
        list[idx] = updatedItem
        val next = _state.value.copy(products = list)
        save(next)
        _state.value = next
        return updatedItem
    }

    fun setUnlimitedStock(productId: String, unlimited: Boolean): BrandProduct? {
        val list = _state.value.products.toMutableList()
        val idx = list.indexOfFirst { it.id == productId }
        if (idx < 0) return null
        val cur = list[idx]
        val nextTag = if (unlimited && cur.statusTag == "SOLD OUT") "LIVE" else cur.statusTag
        val updatedItem = cur.copy(
            unlimitedStock = unlimited,
            statusTag = nextTag
        )
        list[idx] = updatedItem
        val next = _state.value.copy(products = list)
        save(next)
        _state.value = next
        return updatedItem
    }

    fun tickBusinessEmpire(followerCount: Long, isPro: Boolean): BusinessTickSummary {
        val current = _state.value
        if (current.products.isEmpty()) return BusinessTickSummary()
        var earnedTotal = 0L
        var unitsTotal = 0L
        var viewsTotal = 0L
        val soldOut = mutableListOf<String>()
        val nextProducts = current.products.map { prod ->
            val wasLive = !prod.isPreLaunch && (prod.unlimitedStock || prod.inventory > 0L)
            val (updated, earned, sold) = BusinessAutoSimEngine.stepProductTick(prod, followerCount, isPro)
            earnedTotal += earned
            unitsTotal += sold
            viewsTotal += (updated.views - prod.views).coerceAtLeast(0L)
            if (wasLive && !updated.unlimitedStock && updated.inventory <= 0L) {
                soldOut.add(updated.name)
            }
            updated
        }
        val next = current.copy(
            products = nextProducts,
            lifetimeRevenue = current.lifetimeRevenue + earnedTotal
        )
        save(next)
        _state.value = next
        val bonusFollowers = (unitsTotal / 25L).coerceAtMost(5_000L)
        return BusinessTickSummary(
            earnedCoins = earnedTotal,
            unitsSold = unitsTotal,
            viewsGained = viewsTotal,
            bonusFollowers = bonusFollowers,
            soldOutNames = soldOut
        )
    }

    fun runProductSale(
        productId: String,
        isPro: Boolean,
        followerCount: Long
    ): Result<Triple<BrandProduct, Long, Long>> {
        val list = _state.value.products.toMutableList()
        val idx = list.indexOfFirst { it.id == productId }
        if (idx < 0) return Result.failure(IllegalStateException("Product not found."))
        val item = list[idx]
        if (item.isPreLaunch) {
            return Result.failure(IllegalStateException("Scheduled for ${item.launchDateLabel.ifBlank { "later" }}. Tap 'Go Live' when ready to sell, or Promote teaser!"))
        }
        if (!item.unlimitedStock && item.inventory <= 0L) {
            return Result.failure(IllegalStateException("Out of stock! Restock or enable Unlimited Stock."))
        }

        // Realistic hustle: beginners can struggle/flop or lose coins on slow drops!
        val isBeginner = followerCount < 500L
        val roll = Random.nextDouble()
        val flopChance = when {
            item.promoted -> 0.08
            item.hypeScore >= 60 -> 0.07
            isBeginner -> 0.34
            followerCount < 10_000L -> 0.20
            else -> 0.10
        }
        val viralChance = when {
            followerCount >= 100_000L -> 0.35
            item.hypeScore >= 70 -> 0.32
            item.promoted -> 0.26
            isBeginner -> 0.06
            else -> 0.15
        }

        if (roll < flopChance) {
            val loss = if (isBeginner) Random.nextLong(4L, 14L) else Random.nextLong(10L, 28L)
            val newViews = item.views + if (isBeginner) Random.nextLong(6L, 28L) else Random.nextLong(80L, 420L)
            val updatedItem = item.copy(
                views = newViews,
                statusTag = "STRUGGLING"
            )
            list[idx] = updatedItem
            val next = _state.value.copy(products = list)
            save(next)
            _state.value = next
            return Result.success(Triple(updatedItem, -loss, 0L))
        }

        val isViral = roll > (1.0 - viralChance)
        val audienceScale = when {
            followerCount < 500L -> Random.nextLong(1L, 4L)
            followerCount < 10_000L -> Random.nextLong(3L, 18L)
            followerCount < 100_000L -> Random.nextLong(15L, 65L)
            followerCount < 1_000_000L -> Random.nextLong(60L, 320L)
            else -> Random.nextLong(500L, 4_500L)
        }
        val proMult = if (isPro) 1.35 else 1.0
        val promoMult = if (item.promoted) 1.9 else 1.0
        val hypeMult = BusinessAutoSimEngine.computeHypeMultiplier(item.hypeScore)
        val viralMult = if (isViral) 2.2 else 1.0

        val rawSold = (audienceScale * proMult * promoMult * hypeMult * viralMult).roundToLong().coerceAtLeast(1L)
        val soldNow = if (item.unlimitedStock) rawSold else rawSold.coerceAtMost(item.inventory)
        val earned = soldNow * (item.retailPrice * 0.65).roundToLong().coerceAtLeast(3L)
        val newViews = item.views + if (isBeginner) {
            soldNow * Random.nextLong(8L, 22L)
        } else {
            soldNow * Random.nextLong(22L, 68L)
        }
        val nextInventory = if (item.unlimitedStock) item.inventory else (item.inventory - soldNow).coerceAtLeast(0L)
        val updatedItem = item.copy(
            inventory = nextInventory,
            unitsSold = item.unitsSold + soldNow,
            totalRevenue = item.totalRevenue + earned,
            views = newViews,
            statusTag = when {
                !item.unlimitedStock && nextInventory <= 0L -> "SOLD OUT"
                isViral -> "VIRAL"
                else -> "LIVE"
            }
        )
        list[idx] = updatedItem
        val next = _state.value.copy(
            products = list,
            lifetimeRevenue = _state.value.lifetimeRevenue + earned
        )
        save(next)
        _state.value = next
        val bonusFollowers = when {
            isViral -> maxOf(3L, soldNow / 2L)
            else -> (soldNow / 3L).coerceAtLeast(if (isBeginner) 0L else 1L)
        }
        return Result.success(Triple(updatedItem, earned, bonusFollowers))
    }

    fun togglePromoteProduct(productId: String, isPro: Boolean, followerCount: Long = 0L): Result<BrandProduct> {
        val list = _state.value.products.toMutableList()
        val idx = list.indexOfFirst { it.id == productId }
        if (idx < 0) return Result.failure(IllegalStateException("Product not found."))
        val item = list[idx]
        val bump = when {
            followerCount >= 100_000L -> Random.nextLong(4_500L, 18_000L)
            followerCount >= 1_000L -> Random.nextLong(240L, 950L)
            else -> Random.nextLong(18L, 75L)
        }
        val updatedItem = item.copy(
            promoted = !item.promoted,
            views = if (!item.promoted) item.views + bump else item.views,
            hypeScore = if (!item.promoted) (item.hypeScore + 18).coerceAtMost(100) else item.hypeScore
        )
        list[idx] = updatedItem
        val next = _state.value.copy(products = list)
        save(next)
        _state.value = next
        return Result.success(updatedItem)
    }

    fun restockProduct(productId: String, amount: Long = 100L): Result<Pair<BrandProduct, Long>> {
        val list = _state.value.products.toMutableList()
        val idx = list.indexOfFirst { it.id == productId }
        if (idx < 0) return Result.failure(IllegalStateException("Product not found."))
        val safeAmt = amount.coerceIn(1L, MAX_FINITE_STOCK)
        // Fair bulk discount for huge billion-scale restocks
        val cost = when {
            safeAmt >= 1_000_000L -> (safeAmt / 10_000L).coerceIn(150L, 1_500L)
            safeAmt >= 10_000L -> (safeAmt / 120L).coerceIn(80L, 450L)
            else -> (safeAmt * 0.45).roundToLong().coerceIn(10L, 250L)
        }
        val cur = list[idx]
        val nextInv = (cur.inventory + safeAmt).coerceAtMost(MAX_FINITE_STOCK)
        val updatedItem = cur.copy(
            inventory = nextInv,
            statusTag = if (cur.statusTag == "SOLD OUT") "LIVE" else cur.statusTag
        )
        list[idx] = updatedItem
        val next = _state.value.copy(products = list)
        save(next)
        _state.value = next
        return Result.success(updatedItem to cost)
    }

    fun launchVenture(
        type: VentureType,
        name: String,
        urlOrHandle: String,
        niche: String,
        availableCoins: Long,
        isPro: Boolean,
        followerCount: Long = 0L
    ): Result<Pair<DigitalVenture, Long>> {
        val cleanName = name.trim().take(40).ifBlank { type.displayName }
        val cleanUrl = urlOrHandle.trim().take(80).ifBlank {
            when (type) {
                VentureType.WEBSITE -> "https://${cleanName.lowercase().replace(" ", "")}.com"
                else -> "@${cleanName.lowercase().replace(" ", "_")}"
            }
        }
        val cost = type.launchCost
        if (availableCoins < cost) {
            return Result.failure(IllegalStateException("Need $cost coins to build ${type.displayName} (you have $availableCoins)."))
        }
        // Strictly organic starting traffic based on real Connections (beginners start at 0!)
        val startMetric = when {
            type == VentureType.AD_AGENCY || type == VentureType.STUDIO -> 0L
            followerCount <= 0L -> 0L
            followerCount < 1_000L -> Random.nextLong(2L, 18L)
            followerCount < 100_000L -> (followerCount * 0.04).roundToLong().coerceAtLeast(10L)
            else -> (followerCount * 0.14).roundToLong() // Influencers see huge sudden launch spikes!
        }
        val venture = DigitalVenture(
            id = "ven_${UUID.randomUUID().toString().take(8)}",
            type = type,
            name = cleanName,
            urlOrHandle = cleanUrl,
            niche = niche.trim().take(32).ifBlank { "Creator" },
            primaryCount = startMetric,
            pendingRevenue = 0L,
            totalRevenue = 0L,
            level = 1,
            engagementRate = if (followerCount >= 100_000L) Random.nextInt(45, 78) else Random.nextInt(8, 28),
            createdAtMs = System.currentTimeMillis()
        )
        val next = _state.value.copy(ventures = listOf(venture) + _state.value.ventures)
        save(next)
        _state.value = next
        return Result.success(venture to cost)
    }

    fun boostVenture(ventureId: String, isPro: Boolean, followerCount: Long = 0L): DigitalVenture? {
        val list = _state.value.ventures.toMutableList()
        val idx = list.indexOfFirst { it.id == ventureId }
        if (idx < 0) return null
        val cur = list[idx]
        val mult = (if (isPro) 1.6 else 1.0) * (1.0 + (cur.level - 1) * 0.35)
        val gainCount = when (cur.type) {
            VentureType.AD_AGENCY, VentureType.STUDIO -> if (followerCount >= 10_000L) Random.nextLong(1L, 4L) else 1L
            else -> when {
                followerCount <= 200L -> (Random.nextLong(4L, 28L) * mult).roundToLong()
                followerCount < 10_000L -> (Random.nextLong(45L, 240L) * mult).roundToLong()
                followerCount < 100_000L -> (Random.nextLong(400L, 2_200L) * mult).roundToLong()
                else -> (Random.nextLong(8_000L, 42_000L) * mult).roundToLong()
            }
        }
        val gainRev = when {
            followerCount <= 200L -> Random.nextLong(2L, 12L)
            followerCount < 10_000L -> (Random.nextLong(12L, 48L) * mult).roundToLong()
            else -> (Random.nextLong(80L, 380L) * mult).roundToLong()
        }
        val updated = cur.copy(
            primaryCount = cur.primaryCount + gainCount,
            pendingRevenue = cur.pendingRevenue + gainRev,
            engagementRate = (cur.engagementRate + Random.nextInt(1, 5)).coerceAtMost(98)
        )
        list[idx] = updated
        val next = _state.value.copy(ventures = list)
        save(next)
        _state.value = next
        return updated
    }

    fun generateNewsletterIssues(creatorName: String, followerCount: Long): List<NewsletterIssue> {
        val clean = creatorName.ifBlank { "Creator" }
        return if (followerCount >= 100_000L) {
            listOf(
                NewsletterIssue("The Creator Times", "$clean crosses massive reach milestone across FameGram", "Feature"),
                NewsletterIssue("Global Trend Post", "Why brands are rushing to partner with $clean right now", "Launch Buzz"),
                NewsletterIssue("Pulse Chronicle", "Fans react to $clean's rapid climb & upcoming drops", "Viral Hit")
            )
        } else {
            listOf(
                NewsletterIssue("Indie Creator Weekly", "Rising creator $clean builds organic community from scratch", "Spotlight"),
                NewsletterIssue("Digital Biz Review", "First-time hustle: $clean tests early drops & ventures", "Industry Pick")
            )
        }
    }

    fun upgradeVenture(ventureId: String): Pair<DigitalVenture, Long>? {
        val list = _state.value.ventures.toMutableList()
        val idx = list.indexOfFirst { it.id == ventureId }
        if (idx < 0) return null
        val cur = list[idx]
        val cost = cur.level * 65L
        val updated = cur.copy(
            level = cur.level + 1,
            primaryCount = cur.primaryCount + 120L,
            engagementRate = (cur.engagementRate + 6).coerceAtMost(99)
        )
        list[idx] = updated
        val next = _state.value.copy(ventures = list)
        save(next)
        _state.value = next
        return updated to cost
    }

    fun collectVentureRevenue(ventureId: String): Long {
        val list = _state.value.ventures.toMutableList()
        val idx = list.indexOfFirst { it.id == ventureId }
        if (idx < 0) return 0L
        val cur = list[idx]
        val amount = cur.pendingRevenue
        if (amount <= 0L) return 0L
        list[idx] = cur.copy(
            pendingRevenue = 0L,
            totalRevenue = cur.totalRevenue + amount
        )
        val next = _state.value.copy(
            ventures = list,
            lifetimeRevenue = _state.value.lifetimeRevenue + amount
        )
        save(next)
        _state.value = next
        return amount
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        _state.value = BusinessState()
    }

    private fun load(): BusinessState {
        val brand = prefs.getString(KEY_BRAND, "").orEmpty()
        val lifetime = prefs.getLong(KEY_LIFETIME, 0L)
        val prodRaw = prefs.getString(KEY_PRODUCTS, "").orEmpty()
        val venRaw = prefs.getString(KEY_VENTURES, "").orEmpty()
        val products = prodRaw.split(REC).mapNotNull { rec ->
            val p = rec.split(FLD)
            if (p.size < 10) return@mapNotNull null
            BrandProduct(
                id = p[0],
                name = p[1],
                category = ProductCategory.fromName(p[2]),
                retailPrice = p[3].toLongOrNull() ?: 35L,
                inventory = p[4].toLongOrNull() ?: 0L,
                unitsSold = p[5].toLongOrNull() ?: 0L,
                totalRevenue = p[6].toLongOrNull() ?: 0L,
                views = p[7].toLongOrNull() ?: 0L,
                promoted = p[8] == "1",
                createdAtMs = p[9].toLongOrNull() ?: 0L,
                imageKey = p.getOrNull(10).orEmpty(),
                launchDateLabel = p.getOrNull(11).orEmpty(),
                isPreLaunch = p.getOrNull(12) == "1",
                statusTag = p.getOrNull(13).orEmpty().ifBlank { "LIVE" },
                unlimitedStock = p.getOrNull(14) == "1",
                hypeScore = p.getOrNull(15)?.toIntOrNull() ?: 0,
                autoSaleActive = p.getOrNull(16) == "1"
            )
        }
        val ventures = venRaw.split(REC).mapNotNull { rec ->
            val p = rec.split(FLD)
            if (p.size < 11) return@mapNotNull null
            DigitalVenture(
                id = p[0],
                type = VentureType.fromName(p[1]),
                name = p[2],
                urlOrHandle = p[3],
                niche = p[4],
                primaryCount = p[5].toLongOrNull() ?: 0L,
                pendingRevenue = p[6].toLongOrNull() ?: 0L,
                totalRevenue = p[7].toLongOrNull() ?: 0L,
                level = p[8].toIntOrNull() ?: 1,
                engagementRate = p[9].toIntOrNull() ?: 25,
                createdAtMs = p[10].toLongOrNull() ?: 0L
            )
        }
        return BusinessState(brand, products, ventures, lifetime)
    }

    private fun save(state: BusinessState) {
        val prodStr = state.products.joinToString(REC) { p ->
            listOf(
                clean(p.id), clean(p.name), p.category.name, p.retailPrice,
                p.inventory, p.unitsSold, p.totalRevenue, p.views,
                if (p.promoted) "1" else "0", p.createdAtMs, clean(p.imageKey),
                clean(p.launchDateLabel), if (p.isPreLaunch) "1" else "0", clean(p.statusTag),
                if (p.unlimitedStock) "1" else "0", p.hypeScore, if (p.autoSaleActive) "1" else "0"
            ).joinToString(FLD)
        }
        val venStr = state.ventures.joinToString(REC) { v ->
            listOf(
                clean(v.id), v.type.name, clean(v.name), clean(v.urlOrHandle),
                clean(v.niche), v.primaryCount, v.pendingRevenue, v.totalRevenue,
                v.level, v.engagementRate, v.createdAtMs
            ).joinToString(FLD)
        }
        prefs.edit()
            .putString(KEY_BRAND, state.brandName)
            .putLong(KEY_LIFETIME, state.lifetimeRevenue)
            .putString(KEY_PRODUCTS, prodStr)
            .putString(KEY_VENTURES, venStr)
            .apply()
    }

    private fun clean(raw: String): String = raw.replace(FLD, " ").replace(REC, " ")

    companion object {
        const val FREE_MAX_PRODUCTS = 2
        const val MAX_FINITE_STOCK = 999_999_999_999L
        private const val PREFS_NAME = "famegram_business_empire_v1"
        private const val KEY_BRAND = "brand_name"
        private const val KEY_LIFETIME = "lifetime_revenue"
        private const val KEY_PRODUCTS = "products_raw"
        private const val KEY_VENTURES = "ventures_raw"
        private const val FLD = "\u001F"
        private const val REC = "\u001E"
    }
}
