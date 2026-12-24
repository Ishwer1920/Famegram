package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.data.CreatorExpansionWave2Store
import com.example.data.LegacyCapsule
import com.example.data.SeriesSeason
import com.example.data.Wave2State
import com.example.engine.CreatorExpansionWave2Engine
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.CrystalLossCoral
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.SparkAmber
import java.util.UUID
import kotlin.math.roundToLong

@Composable
fun CreatorHubWave2Tab(
    state: Wave2State,
    store: CreatorExpansionWave2Store,
    coins: Long,
    followerCount: Long,
    businessLifetimeRev: Long,
    isPro: Boolean,
    onCoinsDelta: (Long, String, String) -> Unit,
    onFollowersDelta: (Long, String) -> Unit,
    onMessage: (String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 Studio, 1 Supply, 2 Legacy, 3 Social, 4 Wealth+
    val subTabs = listOf("Studio (11)", "Supply (11)", "Legacy (11)", "Social (11)", "Wealth+ (11)")

    var seriesInput by remember { mutableStateOf("") }
    var bookInput by remember { mutableStateOf(state.bookTitle) }
    var capsuleInput by remember { mutableStateOf("") }
    var voiceTopic by remember { mutableStateOf("") }

    val valuation = remember(coins, followerCount, businessLifetimeRev, state) {
        CreatorExpansionWave2Engine.computeEmpireValuation(coins, followerCount, businessLifetimeRev, state)
    }
    val ipoPct = remember(valuation, state) {
        CreatorExpansionWave2Engine.computeIpoReadinessPct(valuation, state)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            subTabs.forEachIndexed { idx, label ->
                val sel = subTab == idx
                Surface(
                    onClick = { subTab = idx },
                    shape = RoundedCornerShape(50),
                    color = if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.height(48.dp).testTag("wave2_subtab_$idx")
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = if (sel) FontWeight.Black else FontWeight.SemiBold,
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (subTab) {
                // PILLAR A: Studio & Production (11 features)
                0 -> {
                    item { HubSectionHeader("Studio & Production (11 Features)", "Scripts, color grades, B-roll, thumbnail labs, series & gear.") }
                    item {
                        HubGlassCard {
                            Text("1. Script Writer Templates", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.scriptTemplates.forEach { sc ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${sc.title} (${sc.niche}) • Used ${sc.uses}x", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text(sc.hook, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            store.update { s ->
                                                s.copy(scriptTemplates = s.scriptTemplates.map { if (it.id == sc.id) it.copy(uses = it.uses + 1) else it })
                                            }
                                            onFollowersDelta(if (isPro) 15L else 8L, "Script ${sc.title}")
                                            onMessage("Loaded '${sc.title}' script template!")
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.height(48.dp)
                                    ) { Text("Use", fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("2. Color Grading Presets", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CreatorExpansionWave2Engine.colorGrades.forEach { grade ->
                                    val sel = state.selectedColorGrade == grade
                                    Surface(
                                        onClick = {
                                            store.update { it.copy(selectedColorGrade = grade) }
                                            onMessage("Color grade set: $grade")
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = if (sel) BrandGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, if (sel) BrandGold else MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.height(48.dp)
                                    ) { Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { Text(grade, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) BrandGold else MaterialTheme.colorScheme.onSurface) } }
                                }
                            }
                            Text("3. B-Roll Vault: ${state.bRollClips} clips ready", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            OutlinedButton(
                                onClick = {
                                    store.update { it.copy(bRollClips = it.bRollClips + 3) }
                                    onMessage("Recorded +3 B-Roll vault clips!")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Shoot +3 B-Roll Clips") }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("4. Thumbnail A/B Title Lab", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            OutlinedTextField(value = state.thumbnailTitleA, onValueChange = { v -> store.update { it.copy(thumbnailTitleA = v.take(64)) } }, label = { Text("Title A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = state.thumbnailTitleB, onValueChange = { v -> store.update { it.copy(thumbnailTitleB = v.take(64)) } }, label = { Text("Title B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            if (state.lastThumbnailWinner.isNotBlank()) {
                                Text(state.lastThumbnailWinner, color = BrandEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    val (a, b) = CreatorExpansionWave2Engine.scoreThumbnailAB(state.thumbnailTitleA, state.thumbnailTitleB)
                                    val res = if (a >= b) "Winner: A ($a vs $b CTR score)" else "Winner: B ($b vs $a CTR score)"
                                    store.update { it.copy(lastThumbnailWinner = res) }
                                    onMessage(res)
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Run CTR A/B Test", fontWeight = FontWeight.Bold) }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("5. Upload Timing Optimizer: ${state.optimalUploadHour}", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CreatorExpansionWave2Engine.uploadHours.forEach { slot ->
                                    val sel = state.optimalUploadHour == slot
                                    OutlinedButton(onClick = { store.update { it.copy(optimalUploadHour = slot) } }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) {
                                        Text(slot, fontSize = 11.sp, color = if (sel) BrandEmerald else MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                            Text("6. Series / Season Manager (${state.seriesList.size} shows)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            state.seriesList.forEach { s ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${s.title} • Ep ${s.episodes} • ${formatCompactCount(s.totalViews)} views", fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    OutlinedButton(
                                        onClick = {
                                            val viewAdd = (followerCount / 10L).coerceAtLeast(150L)
                                            store.update { st -> st.copy(seriesList = st.seriesList.map { if (it.id == s.id) it.copy(episodes = it.episodes + 1, totalViews = it.totalViews + viewAdd) else it }) }
                                            onCoinsDelta(35L, "Series", "Published ${s.title} Ep ${s.episodes + 1}")
                                            onMessage("Published new episode! +35c & +${formatCompactCount(viewAdd)} views.")
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.height(48.dp)
                                    ) { Text("+Ep", fontSize = 11.sp) }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = seriesInput, onValueChange = { seriesInput = it.take(36) }, label = { Text("New Series") }, singleLine = true, modifier = Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        if (seriesInput.isNotBlank()) {
                                            store.update { st -> st.copy(seriesList = st.seriesList + SeriesSeason("ser_${UUID.randomUUID().toString().take(6)}", seriesInput.trim())) }
                                            seriesInput = ""
                                            onMessage("Created new creator series!")
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.height(48.dp)
                                ) { Text("Add") }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("7. Multi-Cam Rig Lv.${state.multiCamLevel}", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            val camCost = state.multiCamLevel * 180L
                            Button(
                                onClick = {
                                    if (coins < camCost) { onMessage("Need $camCost coins."); return@Button }
                                    onCoinsDelta(-camCost, "Studio", "Multi-Cam Rig Lv.${state.multiCamLevel + 1}")
                                    store.update { it.copy(multiCamLevel = it.multiCamLevel + 1) }
                                    onMessage("Upgraded to Multi-Cam Rig Lv.${state.multiCamLevel + 1}!")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Upgrade Multi-Cam ($camCost c)") }
                            Text("8. Sound FX Pack (${state.soundFxUnlocked.size}/${CreatorExpansionWave2Engine.soundFxPack.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            val nextFx = CreatorExpansionWave2Engine.soundFxPack.firstOrNull { it !in state.soundFxUnlocked }
                            if (nextFx != null) {
                                OutlinedButton(
                                    onClick = {
                                        if (coins < 60L) { onMessage("Need 60 coins."); return@OutlinedButton }
                                        onCoinsDelta(-60L, "Studio", "Sound FX: $nextFx")
                                        store.update { it.copy(soundFxUnlocked = it.soundFxUnlocked + nextFx) }
                                        onMessage("Unlocked Sound FX: $nextFx!")
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) { Text("Unlock '$nextFx' (60c)") }
                            } else {
                                Text("All Sound FX unlocked!", color = BrandEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("9. Subtitle Auto-Sync", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Switch(checked = state.subtitleAutoSync, onCheckedChange = { on -> store.update { it.copy(subtitleAutoSync = on) } })
                            }
                            OutlinedTextField(
                                value = state.sponsorScriptSlotText,
                                onValueChange = { v -> store.update { it.copy(sponsorScriptSlotText = v.take(80)) } },
                                label = { Text("10. Sponsor Script Read Slot") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("11. Weekly Content Calendar: ${state.calendarPostsThisWeek.sum()} posts across 7 days", style = MaterialTheme.typography.labelSmall, color = PrismCyan, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { idx, d ->
                                    val c = state.calendarPostsThisWeek.getOrElse(idx) { 0 }
                                    Surface(
                                        onClick = {
                                            store.update { st -> st.copy(calendarPostsThisWeek = st.calendarPostsThisWeek.mapIndexed { i, v -> if (i == idx) (v + 1).coerceAtMost(5) else v }) }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (c > 0) BrandEmerald.copy(alpha = (0.18f + c * 0.14f).coerceAtMost(0.85f)) else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(d, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text("$c", fontSize = 12.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // PILLAR B: Global Business & Supply Chain (11 features)
                1 -> {
                    item {
                        val mult = CreatorExpansionWave2Engine.computeSupplyBoostMultiplier(state)
                        HubSectionHeader("Global Supply Chain (11 Features)", "Active multiplier: ${String.format(java.util.Locale.US, "%.2fx", mult)} across logistics.")
                    }
                    item {
                        HubGlassCard {
                            Text("1. Factory Suppliers", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.suppliers.forEach { sup ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${sup.name} (${sup.region})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text("Quality ${sup.qualityScore} • -${sup.unitCostDiscountPct}% unit cost", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (!sup.active && coins < sup.cost) { onMessage("Need ${sup.cost}c."); return@OutlinedButton }
                                            if (!sup.active) onCoinsDelta(-sup.cost, "Supply", "Signed ${sup.name}")
                                            store.update { st -> st.copy(suppliers = st.suppliers.map { it.copy(active = it.id == sup.id) }) }
                                            onMessage("Active supplier: ${sup.name}!")
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.height(48.dp)
                                    ) { Text(if (sup.active) "Active" else "${sup.cost}c", fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("2. Global Warehouses (India / USA / EU / APAC)", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.warehouses.forEach { wh ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${wh.region} — ${wh.hubCity}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text("+${wh.stockBoostPct}% fulfillment speed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (wh.unlocked) {
                                        Text("ACTIVE", color = BrandEmerald, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                if (coins < wh.cost) { onMessage("Need ${wh.cost}c."); return@OutlinedButton }
                                                onCoinsDelta(-wh.cost, "Supply", "Opened ${wh.hubCity}")
                                                store.update { st -> st.copy(warehouses = st.warehouses.map { if (it.id == wh.id) it.copy(unlocked = true) else it }) }
                                                onMessage("Opened ${wh.hubCity} warehouse!")
                                            },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.height(48.dp)
                                        ) { Text("${wh.cost}c", fontSize = 11.sp) }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("3. Shipping Speed: ${state.shippingSpeedTier}", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                CreatorExpansionWave2Engine.shippingTiers.forEach { tier ->
                                    val sel = state.shippingSpeedTier == tier
                                    OutlinedButton(onClick = { store.update { it.copy(shippingSpeedTier = tier) } }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp), contentPadding = PaddingValues(4.dp)) {
                                        Text(tier.substringBefore(" "), fontSize = 11.sp, color = if (sel) BrandGold else MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                            Text("4. Dynamic Pricing Multiplier: ${state.dynamicPriceMultiplierPct}%", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Slider(
                                value = state.dynamicPriceMultiplierPct.toFloat(),
                                onValueChange = { v -> store.update { it.copy(dynamicPriceMultiplierPct = v.toInt()) } },
                                valueRange = 80f..160f
                            )
                            Text("5. Warranty Reserve: ${formatCompactCount(state.warrantyReserveCoins)}c", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            OutlinedButton(
                                onClick = {
                                    if (coins < 100L) { onMessage("Need 100c."); return@OutlinedButton }
                                    onCoinsDelta(-100L, "Supply", "Funded Warranty Reserve")
                                    store.update { it.copy(warrantyReserveCoins = it.warrantyReserveCoins + 100L) }
                                    onMessage("Added +100c to Warranty Reserve.")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Deposit +100c to Warranty Reserve") }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("6. Retail Pop-Up Stores", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.popups.forEach { p ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${p.city} • Rev ${formatCompactCount(p.revenueGenerated)}c", fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                                    if (p.open) Text("OPEN", color = BrandEmerald, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                    else OutlinedButton(onClick = {
                                        if (coins < p.cost) { onMessage("Need ${p.cost}c."); return@OutlinedButton }
                                        onCoinsDelta(-p.cost, "Pop-Up", "Opened ${p.city} pop-up")
                                        store.update { st -> st.copy(popups = st.popups.map { if (it.id == p.id) it.copy(open = true) else it }) }
                                        onMessage("Pop-up store OPEN in ${p.city}!")
                                    }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text("${p.cost}c", fontSize = 11.sp) }
                                }
                            }
                            Text("7. Influencer Seeding Runs: ${state.seedingCampaignRuns}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Button(
                                onClick = {
                                    if (coins < 120L) { onMessage("Need 120c."); return@Button }
                                    onCoinsDelta(-120L, "Seeding", "PR Seeding Box Run")
                                    onFollowersDelta(120L, "Influencer Seeding")
                                    store.update { it.copy(seedingCampaignRuns = it.seedingCampaignRuns + 1) }
                                    onMessage("Shipped seeding boxes! +120 Connections.")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Run Seeding Campaign (120c)") }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("8. Wholesale B2B Contracts", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.b2bContracts.forEach { c ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${c.client} (${formatCompactCount(c.units)} units)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text("Payout: ${formatCompactCount(c.payoutCoins)}c", style = MaterialTheme.typography.labelSmall, color = BrandGold)
                                    }
                                    if (c.status == "COMPLETED") Text("DONE", color = BrandEmerald, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                    else OutlinedButton(onClick = {
                                        onCoinsDelta(c.payoutCoins, "B2B", "Fulfilled ${c.client}")
                                        store.update { st -> st.copy(b2bContracts = st.b2bContracts.map { if (it.id == c.id) it.copy(status = "COMPLETED") else it }) }
                                        onMessage("Fulfilled ${c.client}! +${formatCompactCount(c.payoutCoins)}c.")
                                    }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text("Fulfill", fontSize = 11.sp) }
                                }
                            }
                            Text("9. Competitor Watchlist", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            state.competitors.forEach { comp ->
                                Text("• ${comp.name} (@${comp.handle}) — ${formatCompactCount(comp.followers)} fans (${comp.niche})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        if (state.trademarkFiled) return@OutlinedButton
                                        if (coins < 300L) { onMessage("Need 300c."); return@OutlinedButton }
                                        onCoinsDelta(-300L, "Legal", "Filed Brand Trademark")
                                        store.update { it.copy(trademarkFiled = true) }
                                        onMessage("10. Brand Trademark REGISTERED!")
                                    },
                                    enabled = !state.trademarkFiled,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text(if (state.trademarkFiled) "Trademarked ✓" else "10. Trademark (300c)", fontSize = 10.5.sp) }
                                OutlinedButton(
                                    onClick = {
                                        onCoinsDelta(250L, "Franchise", "Sold Brand Franchise License")
                                        store.update { it.copy(franchiseLicensesSold = it.franchiseLicensesSold + 1) }
                                        onMessage("11. Sold Franchise #${state.franchiseLicensesSold + 1}! +250c.")
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("11. Franchise (${state.franchiseLicensesSold})", fontSize = 10.5.sp) }
                            }
                        }
                    }
                }

                // PILLAR C: Press, Fame & Legacy (11 features)
                2 -> {
                    item { HubSectionHeader("Press, Fame & Legacy (11 Features)", "Forbes Creator Rank: ${CreatorExpansionWave2Engine.computeForbesRankLabel(valuation)}") }
                    item {
                        HubGlassCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    onCoinsDelta(140L, "Press", "Held Press Conference")
                                    onFollowersDelta(220L, "Press Conference")
                                    store.update { it.copy(pressConferencesHeld = it.pressConferencesHeld + 1) }
                                    onMessage("1. Press Conference held! +140c & +220 fans.")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) {
                                    Text("1. Press (${state.pressConferencesHeld})", fontSize = 11.sp)
                                }
                                Button(onClick = {
                                    if (state.documentaryStatus == "RELEASED") { onMessage("Documentary already released!"); return@Button }
                                    onCoinsDelta(650L, "Documentary", "Netflix-style Documentary Deal")
                                    onFollowersDelta(1_500L, "Documentary Premiere")
                                    store.update { it.copy(documentaryStatus = "RELEASED") }
                                    onMessage("2. Documentary PREMIERED! +650c & +1500 fans.")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) {
                                    Text("2. Doc: ${state.documentaryStatus}", fontSize = 10.5.sp)
                                }
                            }
                            OutlinedTextField(value = bookInput, onValueChange = { bookInput = it.take(48) }, label = { Text("3. Publish Book / Course Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                val t = bookInput.ifBlank { "Creator Playbook" }
                                onCoinsDelta(280L, "Book", "Published $t")
                                store.update { it.copy(bookTitle = t, bookSalesCoins = it.bookSalesCoins + 280L) }
                                onMessage("Published '$t'! Sales: +280c.")
                            }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text("Publish Book/Course (Earned ${formatCompactCount(state.bookSalesCoins)}c)")
                            }
                            OutlinedButton(onClick = {
                                onCoinsDelta(220L, "Speaking", "Keynote Speaking Booking")
                                store.update { it.copy(speakingBookings = it.speakingBookings + 1) }
                                onMessage("4. Keynote booked! +220c.")
                            }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text("4. Book Speaking Keynote (${state.speakingBookings})")
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("5. World Tour Cities", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.worldTourStops.forEach { stop ->
                                val ok = followerCount >= stop.minFollowers
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${stop.city} — ${stop.venue}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text("Need ${formatCompactCount(stop.minFollowers)} fans • +${formatCompactCount(stop.payoutCoins)}c", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (stop.completed) Text("SOLD OUT", color = BrandEmerald, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                    else OutlinedButton(enabled = ok, onClick = {
                                        onCoinsDelta(stop.payoutCoins, "Tour", "${stop.city} Show")
                                        onFollowersDelta(stop.minFollowers / 20L, "World Tour ${stop.city}")
                                        store.update { st -> st.copy(worldTourStops = st.worldTourStops.map { if (it.id == stop.id) it.copy(completed = true) else it }) }
                                        onMessage("Sold out ${stop.city}! +${stop.payoutCoins}c.")
                                    }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text("Play", fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("6. Walk of Fame • 7. Charity • 8. FameCon • 9. Hall of Fame", fontWeight = FontWeight.Black, fontSize = 13.5.sp)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(enabled = !state.walkOfFameUnlocked && followerCount >= 50_000L, onClick = {
                                    store.update { it.copy(walkOfFameUnlocked = true) }
                                    onMessage("Walk of Fame Star UNLOCKED!")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text(if (state.walkOfFameUnlocked) "Star ★" else "6. Star", fontSize = 11.sp) }
                                OutlinedButton(onClick = {
                                    onCoinsDelta(400L, "FameCon", "Hosted Fan Convention")
                                    store.update { it.copy(fameConHostedCount = it.fameConHostedCount + 1) }
                                    onMessage("8. Hosted FameCon #${state.fameConHostedCount + 1}! +400c.")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text("8. FameCon (${state.fameConHostedCount})", fontSize = 10.5.sp) }
                                OutlinedButton(enabled = !state.hallOfFameInducted && followerCount >= 500_000L, onClick = {
                                    store.update { it.copy(hallOfFameInducted = true) }
                                    onMessage("9. Inducted into FameGram Hall of Fame!")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text(if (state.hallOfFameInducted) "HoF ✓" else "9. HoF", fontSize = 11.sp) }
                            }
                            state.charities.forEach { ch ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${ch.name} • Donated ${formatCompactCount(ch.donatedCoins)}c", fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    OutlinedButton(onClick = {
                                        if (coins < 100L) { onMessage("Need 100c."); return@OutlinedButton }
                                        onCoinsDelta(-100L, "Charity", "Donated to ${ch.name}")
                                        store.update { st -> st.copy(charities = st.charities.map { if (it.id == ch.id) it.copy(donatedCoins = it.donatedCoins + 100L) else it }) }
                                        onMessage("Donated 100c to ${ch.name}!")
                                    }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text("+100c", fontSize = 11.sp) }
                                }
                            }
                            OutlinedTextField(value = capsuleInput, onValueChange = { capsuleInput = it.take(80) }, label = { Text("10. Legacy Vault Time Capsule") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                if (capsuleInput.isBlank()) return@Button
                                store.update { st -> st.copy(legacyCapsules = listOf(LegacyCapsule("cap_${UUID.randomUUID().toString().take(6)}", capsuleInput.trim(), System.currentTimeMillis())) + st.legacyCapsules) }
                                capsuleInput = ""
                                onMessage("Sealed message in Legacy Vault!")
                            }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Seal Capsule (${state.legacyCapsules.size} saved)") }
                            Text("11. Forbes Creator Rank: ${CreatorExpansionWave2Engine.computeForbesRankLabel(valuation)}", color = BrandGold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                        }
                    }
                }

                // PILLAR D: Community & Social Depth (11 features)
                3 -> {
                    item { HubSectionHeader("Community & Social Depth (11 Features)", "Superfans, fan art contests, AMA queues, mentees & voice lounges.") }
                    item {
                        HubGlassCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    onFollowersDelta(45L, "Superfan Shoutout")
                                    store.update { it.copy(superfanShoutoutsSent = it.superfanShoutoutsSent + 1) }
                                    onMessage("1. Sent Superfan Shoutout! +45 Connections.")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text("1. Shoutout (${state.superfanShoutoutsSent})", fontSize = 11.sp) }
                                OutlinedButton(onClick = {
                                    store.update { it.copy(btsExclusiveCount = it.btsExclusiveCount + 1) }
                                    onCoinsDelta(55L, "BTS", "Behind-the-scenes unlock")
                                    onMessage("8. Posted BTS drop! +55c.")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text("8. BTS (${state.btsExclusiveCount})", fontSize = 11.sp) }
                            }
                            Text("2. Fan Art Contest", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.fanArtEntries.forEach { fa ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${fa.title} by ${fa.artist} • ${fa.votes} votes", fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    OutlinedButton(onClick = {
                                        store.update { st -> st.copy(fanArtEntries = st.fanArtEntries.map { it.copy(crowned = it.id == fa.id, votes = if (it.id == fa.id) it.votes + 25 else it.votes) }) }
                                        onMessage("Crowned ${fa.artist} Fan Art Winner!")
                                    }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text(if (fa.crowned) "Winner ★" else "Crown", fontSize = 11.sp) }
                                }
                            }
                            Text("3. AMA Live Queue", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.amaQueue.forEach { q ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${q.fanName}: \"${q.question}\"", fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    OutlinedButton(enabled = !q.answered, onClick = {
                                        store.update { st -> st.copy(amaQueue = st.amaQueue.map { if (it.id == q.id) it.copy(answered = true) else it }) }
                                        onFollowersDelta(25L, "AMA Answer")
                                        onMessage("Answered ${q.fanName}'s AMA!")
                                    }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text(if (q.answered) "Done" else "Reply", fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("4. Creator Mentorship Program", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.mentees.forEach { m ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${m.name} (@${m.handle}) • ${m.progressPct}%", fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                                    OutlinedButton(enabled = !m.graduated, onClick = {
                                        val nextPct = (m.progressPct + 25).coerceAtMost(100)
                                        val grad = nextPct >= 100
                                        store.update { st -> st.copy(mentees = st.mentees.map { if (it.id == m.id) it.copy(progressPct = nextPct, graduated = grad) else it }) }
                                        if (grad) onCoinsDelta(300L, "Mentorship", "${m.name} graduated!")
                                        onMessage(if (grad) "${m.name} graduated! +300c bonus." else "Coached ${m.name} to $nextPct%!")
                                    }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text(if (m.graduated) "Grad" else "Coach", fontSize = 11.sp) }
                                }
                            }
                            Text("5. Collab Split Ratio: ${state.collabSplitPct}% You / ${100 - state.collabSplitPct}% Partner", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Slider(value = state.collabSplitPct.toFloat(), onValueChange = { v -> store.update { it.copy(collabSplitPct = v.toInt()) } }, valueRange = 20f..80f)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = {
                                    onCoinsDelta(95L, "League", "Won Challenge League")
                                    store.update { it.copy(challengeLeagueWins = it.challengeLeagueWins + 1) }
                                    onMessage("6. League win #${state.challengeLeagueWins + 1}! +95c.")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text("6. League (${state.challengeLeagueWins})", fontSize = 10.5.sp) }
                                OutlinedButton(onClick = {
                                    onFollowersDelta(60L, "Reaction Video")
                                    store.update { it.copy(reactionQueueCount = it.reactionQueueCount + 1) }
                                    onMessage("7. Reaction published! +60 fans.")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text("7. React (${state.reactionQueueCount})", fontSize = 10.5.sp) }
                                OutlinedButton(onClick = {
                                    onFollowersDelta(30L, "Fan Birthday")
                                    store.update { it.copy(birthdaysCelebrated = it.birthdaysCelebrated + 1) }
                                    onMessage("9. Sent birthday wish! +30 fans.")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text("9. Bday (${state.birthdaysCelebrated})", fontSize = 10.5.sp) }
                            }
                            OutlinedTextField(value = voiceTopic, onValueChange = { voiceTopic = it.take(40) }, label = { Text("10. Voice Lounge Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    val t = voiceTopic.ifBlank { "Late Night Creator Hangout" }
                                    store.update { it.copy(activeVoiceLounge = t) }
                                    onMessage("Opened Voice Lounge: $t")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text(if (state.activeVoiceLounge.isBlank()) "Open Lounge" else "Update Lounge", fontSize = 11.sp) }
                                OutlinedButton(onClick = {
                                    if (coins < 80L) { onMessage("Need 80c."); return@OutlinedButton }
                                    onCoinsDelta(-80L, "Mod", "Hired Community Moderator")
                                    store.update { it.copy(moderatorTeamCount = it.moderatorTeamCount + 1) }
                                    onMessage("11. Hired Mod #${state.moderatorTeamCount + 1}!")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text("11. +Mod (${state.moderatorTeamCount})", fontSize = 11.sp) }
                            }
                        }
                    }
                }

                // PILLAR E: Wealth, Tech & Automation (11 features)
                else -> {
                    item {
                        HubGlassCard(variant = GlassVariant.PREMIUM) {
                            Text("11. Empire Valuation & IPO Readiness", fontWeight = FontWeight.Black, fontSize = 15.sp, color = BrandGold)
                            Text("${formatCompactCount(valuation)} coins valuation • IPO ${ipoPct}%", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            LinearProgressIndicator(
                                progress = { (ipoPct / 100f).coerceIn(0f, 1f) },
                                color = BrandGold,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                            )
                            Text("Rank: ${CreatorExpansionWave2Engine.computeForbesRankLabel(valuation)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("1. Creator Tokens (Simulated Market)", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.tokens.forEach { tok ->
                                val px = tok.priceCoins.roundToLong().coerceAtLeast(1L)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${tok.symbol} (${tok.name}) • ${px}c", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text("Held: ${String.format(java.util.Locale.US, "%.1f", tok.held)}", style = MaterialTheme.typography.labelSmall, color = PrismCyan)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(onClick = {
                                            if (coins < px) { onMessage("Need ${px}c."); return@OutlinedButton }
                                            onCoinsDelta(-px, "Token", "Bought 1 ${tok.symbol}")
                                            store.update { st -> st.copy(tokens = st.tokens.map { if (it.symbol == tok.symbol) it.copy(held = it.held + 1.0) else it }) }
                                        }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text("Buy", fontSize = 10.5.sp) }
                                        OutlinedButton(enabled = tok.held >= 1.0, onClick = {
                                            onCoinsDelta(px, "Token", "Sold 1 ${tok.symbol}")
                                            store.update { st -> st.copy(tokens = st.tokens.map { if (it.symbol == tok.symbol) it.copy(held = (it.held - 1.0).coerceAtLeast(0.0)) else it }) }
                                        }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text("Sell", fontSize = 10.5.sp) }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("2. Angel Startup Investments", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.angelStartups.forEach { st ->
                                val valNow = ((st.investedCoins * st.multiplePct) / 100.0).roundToLong()
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${st.name} (${st.sector})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text("Value: ${formatCompactCount(valNow)}c (${st.multiplePct}%)", style = MaterialTheme.typography.labelSmall, color = if (st.multiplePct >= 100) BrandEmerald else CrystalLossCoral)
                                    }
                                    OutlinedButton(onClick = {
                                        if (coins < st.buyInCoins) { onMessage("Need ${st.buyInCoins}c."); return@OutlinedButton }
                                        onCoinsDelta(-st.buyInCoins, "Angel", "Invested in ${st.name}")
                                        store.update { w -> w.copy(angelStartups = w.angelStartups.map { if (it.id == st.id) it.copy(investedCoins = it.investedCoins + st.buyInCoins) else it }) }
                                        onMessage("Invested ${st.buyInCoins}c in ${st.name}!")
                                    }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text("+${st.buyInCoins}c", fontSize = 10.5.sp) }
                                }
                            }
                        }
                    }
                    item {
                        HubGlassCard {
                            Text("3. Rental Income Properties", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            state.rentalProperties.forEach { rp ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${rp.name} (+${rp.incomePerTick}c/tick)", fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    if (rp.owned) Text("OWNED", color = BrandEmerald, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                    else OutlinedButton(onClick = {
                                        if (coins < rp.cost) { onMessage("Need ${rp.cost}c."); return@OutlinedButton }
                                        onCoinsDelta(-rp.cost, "Property", "Bought ${rp.name}")
                                        store.update { w -> w.copy(rentalProperties = w.rentalProperties.map { if (it.id == rp.id) it.copy(owned = true) else it }) }
                                        onMessage("Purchased ${rp.name}!")
                                    }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text("${rp.cost}c", fontSize = 11.sp) }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("4. Tax Advisor Audit Shield", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                Switch(checked = state.taxShieldActive, onCheckedChange = { on -> store.update { it.copy(taxShieldActive = on) } })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("5. Gear & PR Insurance Policy", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                Switch(checked = state.gearInsuranceActive, onCheckedChange = { on -> store.update { it.copy(gearInsuranceActive = on) } })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("6. Auto-Repost Scheduler", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                Switch(checked = state.autoRepostEnabled, onCheckedChange = { on -> store.update { it.copy(autoRepostEnabled = on) } })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    store.update { it.copy(exportedReportsCount = it.exportedReportsCount + 1) }
                                    onMessage("7. Snapshot #${state.exportedReportsCount + 1} saved: Valuation ${formatCompactCount(valuation)}c.")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text("7. Export (${state.exportedReportsCount})", fontSize = 10.5.sp) }
                                OutlinedButton(onClick = {
                                    val idea = CreatorExpansionWave2Engine.captionIdeaBank.random()
                                    store.update { it.copy(selectedCaptionIdea = idea) }
                                    onMessage("8. Caption Idea ready!")
                                }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f).height(48.dp)) { Text("8. Idea Bank", fontSize = 10.5.sp) }
                            }
                            if (state.selectedCaptionIdea.isNotBlank()) {
                                Text("\"${state.selectedCaptionIdea}\"", style = MaterialTheme.typography.labelSmall, color = SparkAmber)
                            }
                            Button(onClick = {
                                val cost = state.cpmTierLevel * 200L
                                if (coins < cost) { onMessage("Need ${cost}c."); return@Button }
                                onCoinsDelta(-cost, "CPM", "Ad CPM Optimizer Lv.${state.cpmTierLevel + 1}")
                                store.update { it.copy(cpmTierLevel = it.cpmTierLevel + 1) }
                                onMessage("9. Ad CPM Optimizer Lv.${state.cpmTierLevel + 1}!")
                            }, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text("9. Upgrade CPM Tier Lv.${state.cpmTierLevel} (${String.format(java.util.Locale.US, "%.2fx", CreatorExpansionWave2Engine.computeCpmMultiplier(state))})")
                            }
                            Text("10. Sponsorship Renewal Reminders", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            state.renewalReminders.forEach { r ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${r.brand} • ${r.daysLeft}d left", fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    OutlinedButton(enabled = !r.renewed, onClick = {
                                        onCoinsDelta(180L, "Renewal", "Renewed ${r.brand}")
                                        store.update { w -> w.copy(renewalReminders = w.renewalReminders.map { if (it.id == r.id) it.copy(renewed = true) else it }) }
                                        onMessage("Renewed ${r.brand}! +180c.")
                                    }, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) { Text(if (r.renewed) "Renewed" else "Renew", fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}
