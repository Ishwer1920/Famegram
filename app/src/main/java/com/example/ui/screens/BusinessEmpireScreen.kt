package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AppShortcut
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.formatCompactCount
import com.example.data.BrandProduct
import com.example.data.BusinessEmpireStore
import com.example.data.BusinessState
import com.example.data.DigitalVenture
import com.example.data.ProductCategory
import com.example.data.VentureType
import com.example.ui.components.MediaArtwork
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismRose
import com.example.ui.theme.SparkAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessEmpireScreen(
    businessState: BusinessState,
    businessStore: BusinessEmpireStore,
    coins: Long,
    followerCount: Long,
    isPro: Boolean,
    onCoinsDelta: (Long) -> Unit,
    onFollowersDelta: (Long) -> Unit,
    onOpenProRedeem: () -> Unit,
    onPromoteToFeed: (BrandProduct) -> Unit = {},
    onMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Brand & Products, 1 = Digital Empire
    var showLaunchProduct by remember { mutableStateOf(false) }
    var launchVentureType by remember { mutableStateOf<VentureType?>(null) }
    var restockTargetProduct by remember { mutableStateOf<BrandProduct?>(null) }
    var openedVentureId by remember { mutableStateOf<String?>(null) }
    var ventureCategoryFilter by remember { mutableStateOf<VentureType?>(null) }

    val openedVenture = remember(businessState.ventures, openedVentureId) {
        businessState.ventures.firstOrNull { it.id == openedVentureId }
    }

    BackHandler(enabled = openedVenture != null) {
        openedVentureId = null
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Column {
                        Text(
                            text = openedVenture?.name ?: "Business Hub",
                            fontWeight = FontWeight.Black,
                            fontSize = 19.sp
                        )
                        Text(
                            text = if (openedVenture != null) openedVenture.urlOrHandle else "Brand • Products • Websites & Empire",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { if (openedVenture != null) openedVentureId = null else onBack() },
                        modifier = Modifier.testTag("business_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    LiquidGlassPill(
                        variant = GlassVariant.FLOATING_ACTION,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.MonetizationOn,
                            contentDescription = "Coins",
                            tint = BrandGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = formatCompactCount(coins),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (openedVenture != null) {
            val pressIssues = remember(openedVenture.id, followerCount) {
                businessStore.generateNewsletterIssues(openedVenture.name, followerCount)
            }
            VentureLiveDashboard(
                venture = openedVenture,
                coins = coins,
                isPro = isPro,
                products = businessState.products,
                newsletterIssues = pressIssues,
                onBoost = {
                    val updated = businessStore.boostVenture(openedVenture.id, isPro, followerCount)
                    if (updated != null) {
                        val fg = if (followerCount >= 100_000L) 25L else if (isPro) 5L else 1L
                        onFollowersDelta(fg)
                        onMessage("${updated.type.displayName} updated! Pending revenue: ${updated.pendingRevenue} coins.")
                    }
                },
                onUpgrade = {
                    val res = businessStore.upgradeVenture(openedVenture.id)
                    if (res != null) {
                        val (updated, cost) = res
                        if (coins < cost) {
                            onMessage("Need $cost coins to upgrade to Lv.${updated.level}.")
                        } else {
                            onCoinsDelta(-cost)
                            onMessage("Upgraded ${updated.name} to Lv.${updated.level}!")
                        }
                    }
                },
                onCollect = {
                    val collected = businessStore.collectVentureRevenue(openedVenture.id)
                    if (collected > 0L) {
                        onCoinsDelta(collected)
                        onMessage("Collected +$collected coins from ${openedVenture.name}!")
                    } else {
                        onMessage("No pending revenue yet — grow traffic first!")
                    }
                },
                onOpenPro = onOpenProRedeem,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary Glass Card
                item {
                    LiquidGlassCard(
                        variant = GlassVariant.PREMIUM,
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "LIFETIME REVENUE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "${formatCompactCount(businessState.lifetimeRevenue)} coins",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Surface(
                                onClick = onOpenProRedeem,
                                shape = RoundedCornerShape(50),
                                color = if (isPro) BrandEmerald.copy(alpha = 0.16f) else BrandGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, if (isPro) BrandEmerald else BrandGold)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPro) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (isPro) BrandEmerald else BrandGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isPro) "PRO UNLOCKED" else "UNLOCK PRO",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isPro) BrandEmerald else BrandGold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (isPro) {
                                "Unlimited products, ad promotion boosts, and full digital empire revenue multipliers active."
                            } else {
                                "Starter tier: launch up to ${BusinessEmpireStore.FREE_MAX_PRODUCTS} basic products. Redeem Pro (famegramlife) to promote products & unlock full growth boosts."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Segmented Glass Tabs
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf("Brand & Products", "Websites & Empire").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Surface(
                                onClick = { activeTab = idx },
                                shape = RoundedCornerShape(50),
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("business_tab_$idx")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeTab == 0) {
                    // Launch Product Hero CTA
                    item {
                        LiquidGlassCard(
                            variant = GlassVariant.CARD,
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(16.dp),
                            onClick = { showLaunchProduct = true },
                            modifier = Modifier.testTag("launch_product_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = if (businessState.products.isEmpty()) "Launch Your First Product" else "Launch New Product Drop",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp
                                        )
                                        Text(
                                            text = "Shorts • Shoes • Hoodies • Perfumes • Gadgets • Merch",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.Rounded.Add, contentDescription = "Launch product")
                            }
                        }
                    }

                    // Active Products
                    items(businessState.products, key = { it.id }) { prod ->
                        ProductGlassCard(
                            product = prod,
                            isPro = isPro,
                            onSell = {
                                if (prod.isPreLaunch) {
                                    businessStore.launchPreOrderNow(prod.id)
                                    onMessage("${prod.name} is now LIVE for sales!")
                                    return@ProductGlassCard
                                }
                                businessStore.runProductSale(prod.id, isPro, followerCount)
                                    .onSuccess { (updated, earned, folGain) ->
                                        onCoinsDelta(earned)
                                        if (folGain > 0L) onFollowersDelta(folGain)
                                        if (earned < 0L) {
                                            onMessage("Slow drop for ${updated.name}: ${earned} coins (hustle harder or promote!).")
                                        } else {
                                            onMessage("${updated.statusTag}: Sold ${prod.name}! +$earned coins • +$folGain Connections")
                                        }
                                    }
                                    .onFailure { onMessage(it.message ?: "Sale failed") }
                            },
                            onPromote = {
                                businessStore.togglePromoteProduct(prod.id, isPro, followerCount)
                                    .onSuccess { updated ->
                                        if (updated.promoted) {
                                            onPromoteToFeed(updated)
                                            onMessage(
                                                if (updated.isPreLaunch && updated.launchDateLabel.isNotBlank())
                                                    "Teaser for ${updated.name} (Launching ${updated.launchDateLabel}) posted to Pulse!"
                                                else "Promoted ${updated.name} directly to your Pulse Feed!"
                                            )
                                        } else {
                                            onMessage("Promotion paused.")
                                        }
                                    }
                                    .onFailure {
                                        onMessage(it.message ?: "Could not promote")
                                    }
                            },
                            onToggleAutoSale = {
                                val updated = businessStore.toggleAutoSale(prod.id)
                                if (updated != null) {
                                    onMessage(
                                        when {
                                            updated.autoSaleActive -> "${updated.name} auto-sale is LIVE! Views & sales stream automatically."
                                            updated.statusTag == "SOLD OUT" -> "${updated.name} is sold out! Tap Restock or set Unlimited Stock."
                                            else -> "${updated.name} auto-sale paused."
                                        }
                                    )
                                }
                            },
                            onRestock = {
                                restockTargetProduct = prod
                            }
                        )
                    }

                    if (businessState.products.isEmpty()) {
                        item {
                            Text(
                                text = "Quick-pick a category to start your brand:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(ProductCategory.entries.chunked(2)) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { cat ->
                                    LiquidGlassCard(
                                        variant = GlassVariant.SETTINGS,
                                        contentPadding = PaddingValues(14.dp),
                                        onClick = { showLaunchProduct = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.height(6.dp))
                                        Text(cat.displayName, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                        Text(
                                            text = "From ${cat.baseLaunchCost} coins",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Tab 2: Websites, Apps, Agencies, Studios, Newsletters
                    item {
                        Text(
                            text = "Build Digital Ventures",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    items(VentureType.entries, key = { it.name }) { type ->
                        val icon = when (type) {
                            VentureType.WEBSITE -> Icons.Rounded.Language
                            VentureType.APP -> Icons.Rounded.AppShortcut
                            VentureType.AD_AGENCY -> Icons.Rounded.Campaign
                            VentureType.STUDIO -> Icons.Rounded.Videocam
                            VentureType.NEWSLETTER -> Icons.Rounded.MailOutline
                        }
                        LiquidGlassCard(
                            variant = GlassVariant.CARD,
                            contentPadding = PaddingValues(14.dp),
                            onClick = { launchVentureType = type },
                            modifier = Modifier.testTag("build_venture_${type.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = PrismCyan.copy(alpha = 0.14f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(icon, contentDescription = null, tint = PrismCyan)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(type.displayName, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                    Text(
                                        text = type.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LiquidGlassPill(
                                    variant = GlassVariant.FLOATING_ACTION,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "${type.launchCost} c",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        color = BrandGold
                                    )
                                }
                            }
                        }
                    }

                    if (businessState.ventures.isNotEmpty()) {
                        item {
                            Text(
                                text = "Your Live Ventures (${businessState.ventures.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        // Category filter pills so Websites, Apps, Agencies, Studios & Newsletters never mix confusingly
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf<Pair<VentureType?, String>>(
                                    null to "All",
                                    VentureType.WEBSITE to "Websites",
                                    VentureType.APP to "Apps",
                                    VentureType.AD_AGENCY to "Ad Agency",
                                    VentureType.STUDIO to "Studio",
                                    VentureType.NEWSLETTER to "Newsletter"
                                ).forEach { (typeOpt, label) ->
                                    val selected = ventureCategoryFilter == typeOpt
                                    Surface(
                                        onClick = { ventureCategoryFilter = typeOpt },
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) PrismCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, if (selected) PrismCyan else MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) PrismCyan else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val grouped = businessState.ventures
                            .filter { ventureCategoryFilter == null || it.type == ventureCategoryFilter }
                            .groupBy { it.type }

                        grouped.forEach { (vType, listForType) ->
                            item(key = "header_${vType.name}") {
                                Text(
                                    text = "${vType.displayName.uppercase()} (${listForType.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrismCyan,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(listForType, key = { it.id }) { venture ->
                                LiquidGlassCard(
                                    variant = GlassVariant.PREMIUM,
                                    contentPadding = PaddingValues(15.dp),
                                    onClick = { openedVentureId = venture.id },
                                    modifier = Modifier.testTag("open_venture_${venture.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(venture.name, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                            Text(
                                                text = "${venture.type.displayName} • ${venture.urlOrHandle}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PrismCyan,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = "${formatCompactCount(venture.primaryCount)} ${venture.type.primaryMetricLabel} • Lv.${venture.level} • ${venture.pendingRevenue} pending",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "Open →",
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(36.dp)) }
            }
        }
    }

    if (showLaunchProduct) {
        LaunchProductDialog(
            onDismiss = { showLaunchProduct = false },
            onLaunch = { name, cat, price, imageKey, launchDate, isPreLaunch, initStock, unlimitedStock ->
                businessStore.launchProduct(
                    name = name,
                    category = cat,
                    retailPrice = price,
                    isPro = isPro,
                    availableCoins = coins,
                    imageKey = imageKey,
                    launchDateLabel = launchDate,
                    isPreLaunch = isPreLaunch,
                    initialStock = initStock,
                    unlimitedStock = unlimitedStock
                )
                    .onSuccess { (prod, cost) ->
                        onCoinsDelta(-cost)
                        showLaunchProduct = false
                        onMessage(
                            if (prod.isPreLaunch) "Showcase LIVE for ${prod.name}! Views & Hype build automatically before you start the sale."
                            else "LIVE Auto-Sale started for ${prod.name}! Views & sales stream automatically."
                        )
                    }
                    .onFailure {
                        onMessage(it.message ?: "Could not launch")
                        if (!businessStore.canLaunchMoreProducts(isPro)) {
                            showLaunchProduct = false
                            onOpenProRedeem()
                        }
                    }
            }
        )
    }

    if (restockTargetProduct != null) {
        val target = businessState.products.firstOrNull { it.id == restockTargetProduct!!.id } ?: restockTargetProduct!!
        RestockProductDialog(
            product = target,
            coins = coins,
            onDismiss = { restockTargetProduct = null },
            onToggleUnlimited = { enabled ->
                businessStore.setUnlimitedStock(target.id, enabled)
                onMessage(if (enabled) "${target.name} set to UNLIMITED stock!" else "${target.name} switched back to finite stock.")
                restockTargetProduct = null
            },
            onAddStock = { qty ->
                val res = businessStore.restockProduct(target.id, qty)
                res.onSuccess { (updated, cost) ->
                    if (coins < cost) {
                        onMessage("Need $cost coins to add ${formatCompactCount(qty)} stock.")
                    } else {
                        onCoinsDelta(-cost)
                        onMessage("Restocked +${formatCompactCount(qty)} to ${updated.name} (Stock: ${formatCompactCount(updated.inventory)}).")
                    }
                }
                restockTargetProduct = null
            }
        )
    }

    if (launchVentureType != null) {
        val type = launchVentureType!!
        LaunchVentureDialog(
            type = type,
            onDismiss = { launchVentureType = null },
            onCreate = { name, url, niche ->
                businessStore.launchVenture(type, name, url, niche, coins, isPro, followerCount)
                    .onSuccess { (venture, cost) ->
                        onCoinsDelta(-cost)
                        launchVentureType = null
                        openedVentureId = venture.id
                        onMessage("Built ${venture.name}! Live dashboard opened.")
                    }
                    .onFailure { onMessage(it.message ?: "Could not build venture") }
            }
        )
    }
}

@Composable
private fun ProductGlassCard(
    product: BrandProduct,
    isPro: Boolean,
    onSell: () -> Unit,
    onPromote: () -> Unit,
    onToggleAutoSale: () -> Unit,
    onRestock: () -> Unit
) {
    val hypeMult = com.example.data.BusinessAutoSimEngine.computeHypeMultiplier(product.hypeScore)
    LiquidGlassCard(
        variant = GlassVariant.CARD,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            ) {
                MediaArtwork(
                    mediaKey = product.resolvedImageKey(),
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${product.category.displayName} • ${product.retailPrice} coins/unit",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val badgeColor = when (product.statusTag) {
                "SHOWCASE", "PRE-ORDER" -> BrandGold
                "HYPED" -> SparkAmber
                "STRUGGLING", "SOLD OUT" -> PrismRose
                "PAUSED" -> MaterialTheme.colorScheme.onSurfaceVariant
                "VIRAL" -> BrandEmerald
                else -> if (product.promoted) BrandEmerald else PrismCyan
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = badgeColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, badgeColor)
            ) {
                Text(
                    text = if (product.promoted && product.statusTag == "LIVE") "AUTO • PROMO" else product.statusTag,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        // Phase 1 Hype & Multiplier Bar
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (product.isPreLaunch) "Showcase Hype ${product.hypeScore}% • builds Views before sale" else "Demand Hype ${product.hypeScore}% • ${String.format(java.util.Locale.US, "%.1fx", hypeMult)} boost",
                style = MaterialTheme.typography.labelSmall,
                color = if (product.hypeScore >= 70) BrandGold else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (product.autoSaleActive && !product.isPreLaunch) "AUTO ON" else if (product.isPreLaunch) "PRE-LAUNCH" else "MANUAL",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = if (product.autoSaleActive && !product.isPreLaunch) BrandEmerald else PrismCyan
            )
        }
        androidx.compose.material3.LinearProgressIndicator(
            progress = { (product.hypeScore / 100f).coerceIn(0f, 1f) },
            color = if (product.hypeScore >= 70) BrandGold else PrismCyan,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
        )
        if (product.isPreLaunch && product.launchDateLabel.isNotBlank()) {
            Text(
                text = "Scheduled Launch: ${product.launchDateLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = BrandGold,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MiniStat("Views", formatCompactCount(product.views))
            MiniStat("Sold", formatCompactCount(product.unitsSold))
            MiniStat("Stock", if (product.unlimitedStock) "UNLIMITED" else formatCompactCount(product.inventory))
            MiniStat("Revenue", "${formatCompactCount(product.totalRevenue)}c")
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = if (product.isPreLaunch) onSell else onToggleAutoSale,
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1.1f).height(48.dp)
            ) {
                Text(
                    text = when {
                        product.isPreLaunch -> "Start Sale"
                        product.autoSaleActive -> "Pause Auto"
                        else -> "Start Auto"
                    },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = onPromote,
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RocketLaunch,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (product.promoted) "Unboost" else "Promote", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            OutlinedButton(
                onClick = onRestock,
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(48.dp).testTag("restock_product_${product.id}")
            ) {
                Icon(Icons.Rounded.Inventory2, contentDescription = "Restock or Unlimited Stock", modifier = Modifier.size(16.dp))
            }
        }
        if (!product.isPreLaunch && (product.unlimitedStock || product.inventory > 0L)) {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSell,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Text("Flash Push Sale Burst", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun VentureLiveDashboard(
    venture: DigitalVenture,
    coins: Long,
    isPro: Boolean,
    products: List<BrandProduct>,
    newsletterIssues: List<com.example.data.NewsletterIssue>,
    onBoost: () -> Unit,
    onUpgrade: () -> Unit,
    onCollect: () -> Unit,
    onOpenPro: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard(
                variant = GlassVariant.PREMIUM,
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = venture.type.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = PrismCyan,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(venture.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text(
                    text = "${venture.urlOrHandle} • ${venture.niche} • Level ${venture.level}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniStat(venture.type.primaryMetricLabel, formatCompactCount(venture.primaryCount))
                    MiniStat("Engagement", "${venture.engagementRate}%")
                    MiniStat("Pending", "${venture.pendingRevenue}c")
                    MiniStat("Total", "${formatCompactCount(venture.totalRevenue)}c")
                }
            }
        }
        item {
            Button(
                onClick = onBoost,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("venture_boost_button")
            ) {
                Icon(Icons.Rounded.TrendingUp, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (venture.type == VentureType.WEBSITE) "Publish Article & Grow Views" else "Grow Organic Traffic",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCollect,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("venture_collect_button")
                ) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = BrandGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Collect (${venture.pendingRevenue}c)", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onUpgrade,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("venture_upgrade_button")
                ) {
                    Icon(Icons.Rounded.Upgrade, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upgrade (${venture.level * 65}c)", fontWeight = FontWeight.Bold)
                }
            }
        }
        // Featured Product Promotions inside Websites & Apps (fills empty space cleanly)
        if (venture.type == VentureType.WEBSITE || venture.type == VentureType.APP) {
            item {
                LiquidGlassCard(variant = GlassVariant.CARD) {
                    Text("Featured Product Promotions", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Spacer(Modifier.height(6.dp))
                    if (products.isEmpty()) {
                        Text(
                            text = "Launch a product in Brand & Products to showcase promotions inside this ${venture.type.displayName}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        products.take(4).forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        text = "${p.category.displayName} • ${p.retailPrice}c • ${p.statusTag}" +
                                            if (p.launchDateLabel.isNotBlank()) " • Launch ${p.launchDateLabel}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text("${formatCompactCount(p.views)} views", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PrismCyan)
                            }
                        }
                    }
                }
            }
        }
        // Newspaper / Press Headlines inside Creator Newsletter
        if (venture.type == VentureType.NEWSLETTER) {
            item {
                LiquidGlassCard(variant = GlassVariant.CARD) {
                    Text("Press & Newspaper Features", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Spacer(Modifier.height(8.dp))
                    newsletterIssues.forEach { issue ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(issue.publication, color = BrandGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(issue.newsType, color = PrismCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(issue.headline, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }
                        }
                    }
                }
            }
        }
        if (!isPro) {
            item {
                LiquidGlassCard(
                    variant = GlassVariant.SETTINGS,
                    onClick = onOpenPro
                ) {
                    Text("Unlock Pro Multipliers", fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "Redeem code famegramlife in Pro Hub for faster venture growth & ad multipliers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            LiquidGlassCard(variant = GlassVariant.CARD) {
                Text("Live Analytics Snapshot", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Wallet balance: ${formatCompactCount(coins)} coins • Bounce rate: ${(48 - venture.level * 4).coerceAtLeast(14)}% • Conversion: ${(2.4 + venture.level * 0.6).format1()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun Double.format1(): String = String.format(java.util.Locale.US, "%.1f", this)

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Black, fontSize = 14.sp)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
    }
}

@Composable
private fun RestockProductDialog(
    product: BrandProduct,
    coins: Long,
    onDismiss: () -> Unit,
    onToggleUnlimited: (Boolean) -> Unit,
    onAddStock: (Long) -> Unit
) {
    var qtyText by remember { mutableStateOf("1000") }
    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            variant = GlassVariant.MODAL,
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Text("Restock ${product.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (product.unlimitedStock) "Current stock: UNLIMITED" else "Current stock: ${formatCompactCount(product.inventory)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Unlimited Stock", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text(
                        "Best for million & billion-follower drops",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                androidx.compose.material3.Switch(
                    checked = product.unlimitedStock,
                    onCheckedChange = onToggleUnlimited,
                    modifier = Modifier.testTag("restock_unlimited_switch")
                )
            }
            if (!product.unlimitedStock) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit).take(12) },
                    label = { Text("Custom Restock Quantity") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(100L to "+100", 10_000L to "+10K", 1_000_000L to "+1M", 1_000_000_000L to "+1B").forEach { (amt, lbl) ->
                        OutlinedButton(
                            onClick = { onAddStock(amt) },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) { Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onAddStock(qtyText.toLongOrNull()?.coerceAtLeast(1L) ?: 100L) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Add Custom Stock (Wallet: ${formatCompactCount(coins)}c)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun LaunchProductDialog(
    onDismiss: () -> Unit,
    onLaunch: (
        name: String,
        category: ProductCategory,
        price: Long,
        imageKey: String,
        launchDateLabel: String,
        isPreLaunch: Boolean,
        initialStock: Long,
        unlimitedStock: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ProductCategory.SHOES) }
    var priceText by remember { mutableStateOf(ProductCategory.SHOES.suggestedPrice.toString()) }
    var stockText by remember { mutableStateOf("500") }
    var unlimitedStock by remember { mutableStateOf(false) }
    var showcaseFirst by remember { mutableStateOf(true) }
    var launchDateText by remember { mutableStateOf("") }
    var selectedImageKey by remember { mutableStateOf("product_sneaker") }

    val catalogPhotos = remember {
        listOf(
            "product_sneaker" to "Sneakers",
            "product_apparel" to "Apparel",
            "product_fragrance" to "Luxury",
            "avatar_studio_01" to "Editorial",
            "avatar_studio_02" to "Studio",
            "avatar_scene_13" to "Loft"
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageKey = uri.toString()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            variant = GlassVariant.MODAL,
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Text("Launch New Product", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    MediaArtwork(
                        mediaKey = selectedImageKey,
                        contentDescription = "Selected product photo",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("business_pick_gallery_photo_btn")
                    ) {
                        Text("Pick from Gallery", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Or pick a crisp studio shot:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                catalogPhotos.forEach { (key, label) ->
                    val chosen = selectedImageKey == key
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { selectedImageKey = key }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (chosen) 2.dp else 0.8.dp,
                                    color = if (chosen) PrismCyan else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            MediaArtwork(mediaKey = key, contentDescription = label, modifier = Modifier.fillMaxSize())
                        }
                        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProductCategory.entries.forEach { cat ->
                    val active = cat == selectedCategory
                    Surface(
                        onClick = {
                            selectedCategory = cat
                            priceText = cat.suggestedPrice.toString()
                            if (!selectedImageKey.startsWith("content://")) {
                                selectedImageKey = when (cat) {
                                    ProductCategory.SHOES -> "product_sneaker"
                                    ProductCategory.SHORTS, ProductCategory.HOODIES, ProductCategory.STREETWEAR, ProductCategory.MERCH -> "product_apparel"
                                    ProductCategory.PERFUMES, ProductCategory.GADGETS, ProductCategory.DRINKS -> "product_fragrance"
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                    ) {
                        Text(cat.displayName, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Product Name") },
                placeholder = { Text("e.g. Obsidian Runner V1") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Price (c)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = if (unlimitedStock) "UNLIMITED" else stockText,
                    onValueChange = { if (!unlimitedStock) stockText = it.filter { ch -> ch.isDigit() }.take(12) },
                    label = { Text("Initial Stock") },
                    enabled = !unlimitedStock,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Unlimited Stock (for huge audiences)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                androidx.compose.material3.Switch(
                    checked = unlimitedStock,
                    onCheckedChange = { unlimitedStock = it },
                    modifier = Modifier.testTag("launch_unlimited_stock_switch")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Showcase Before Sale (Hype Phase)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text("Gain Views & Hype first, then tap Start Sale", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Switch(
                    checked = showcaseFirst,
                    onCheckedChange = { showcaseFirst = it },
                    modifier = Modifier.testTag("launch_showcase_first_switch")
                )
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = launchDateText,
                onValueChange = { launchDateText = it.take(28) },
                label = { Text("Launch Date Label (optional)") },
                placeholder = { Text("e.g. Dec 28 • 6:00 PM") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    val isPre = showcaseFirst || launchDateText.isNotBlank()
                    onLaunch(
                        name,
                        selectedCategory,
                        priceText.toLongOrNull() ?: selectedCategory.suggestedPrice,
                        selectedImageKey,
                        launchDateText.trim(),
                        isPre,
                        stockText.toLongOrNull()?.coerceIn(1L, BusinessEmpireStore.MAX_FINITE_STOCK) ?: 500L,
                        unlimitedStock
                    )
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(
                    text = if (showcaseFirst) "Showcase Product (${selectedCategory.baseLaunchCost}c)" else "Launch & Auto-Sell (${selectedCategory.baseLaunchCost}c)",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun LaunchVentureDialog(
    type: VentureType,
    onDismiss: () -> Unit,
    onCreate: (name: String, url: String, niche: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var niche by remember { mutableStateOf("Creator") }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            variant = GlassVariant.MODAL,
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Text("Build ${type.displayName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Text(
                text = type.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text(if (type == VentureType.WEBSITE) "Website URL" else "Handle / Domain") },
                placeholder = { Text(if (type == VentureType.WEBSITE) "https://mybrand.com" else "@myventure") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("venture_url_input")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                placeholder = { Text("e.g. Nova Digital") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("venture_name_input")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = niche,
                onValueChange = { niche = it },
                label = { Text("Category / Niche") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onCreate(name, url, niche) },
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("venture_launch_confirm_button")
            ) {
                Text("Build & Open (${type.launchCost} coins)", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
