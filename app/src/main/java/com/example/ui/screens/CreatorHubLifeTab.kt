package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.data.CreatorLifeState
import com.example.data.CreatorLifeStore
import com.example.data.LifeMilestoneCard
import com.example.data.StaffMember
import com.example.data.StaffRole
import com.example.data.VacationPackage
import com.example.engine.CreatorLifeEngine
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.CrystalLossCoral
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.SparkAmber
import java.util.UUID

@Composable
fun CreatorHubLifeTab(
    lifeState: CreatorLifeState,
    lifeStore: CreatorLifeStore,
    coins: Long,
    isPro: Boolean,
    onCoinsDelta: (Long, String, String) -> Unit,
    onFollowersDelta: (Long, String) -> Unit,
    onOpenProRedeem: () -> Unit,
    onMessage: (String) -> Unit
) {
    val maxSlots = CreatorLifeEngine.maxStaffSlots(isPro)
    val vacations = listOf(
        VacationPackage("vc_1", "Power Nap & Reset", "Local Spa", 0L, 28, 1),
        VacationPackage("vc_2", "Goa Weekend Break", "Goa Coast", 95L, 65, 4),
        VacationPackage("vc_3", "Alpine Creator Retreat", "Swiss Alps", 320L, 100, 9)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 42 & 43: Wellness, Energy, Burnout & Vacations
        item {
            HubGlassCard(variant = GlassVariant.PREMIUM) {
                Text(
                    text = if (lifeState.isBurnedOut) "Energy: ${lifeState.energy}/100 (BURNED OUT)" else "Creator Energy: ${lifeState.energy}/100",
                    fontWeight = FontWeight.Black,
                    color = if (lifeState.energy < 30 || lifeState.isBurnedOut) CrystalLossCoral else BrandEmerald,
                    fontSize = 15.sp
                )
                LinearProgressIndicator(
                    progress = { (lifeState.energy / 100f).coerceIn(0f, 1f) },
                    color = if (lifeState.energy < 30) CrystalLossCoral else BrandEmerald,
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                )
                Text(
                    text = if (isPro) "VIP Pro perk: faster recharge & extra recovery on trips." else "Grinding while tired hurts Hook Score and Sparks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                vacations.forEach { v ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${v.title} • ${v.destination}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("+${v.energyRestore} Energy • +${v.auraBoost} Aura", style = MaterialTheme.typography.labelSmall, color = PrismCyan)
                        }
                        OutlinedButton(
                            onClick = {
                                if (coins < v.costCoins) {
                                    onMessage("Need ${v.costCoins}c for this recharge trip.")
                                    return@OutlinedButton
                                }
                                if (v.costCoins > 0L) onCoinsDelta(-v.costCoins, "Wellness", v.title)
                                val bonus = if (isPro) 15 else 0
                                lifeStore.update { s ->
                                    s.copy(
                                        energy = (s.energy + v.energyRestore + bonus).coerceIn(0, 100),
                                        isBurnedOut = false,
                                        auraScore = (s.auraScore + v.auraBoost).coerceIn(0, 100),
                                        lastVacationEpochMs = System.currentTimeMillis()
                                    )
                                }
                                onMessage("Recharged at ${v.destination}! Energy & Aura restored.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text(if (v.costCoins == 0L) "Free" else "${v.costCoins}c", fontSize = 11.5.sp) }
                    }
                }
            }
        }

        // 44. Random Life Milestone Event Card
        item {
            HubSectionHeader("Career Event Card", "Key choices that shape your FameGram story.")
            val ev = lifeState.pendingLifeEvent
            if (ev != null && !ev.resolved) {
                HubGlassCard(variant = GlassVariant.PREMIUM) {
                    Text(ev.title, fontWeight = FontWeight.Black, color = SparkAmber)
                    Text(ev.prompt, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onFollowersDelta(180L, ev.title)
                                lifeStore.update { s -> s.copy(auraScore = (s.auraScore + 5).coerceIn(0, 100), pendingLifeEvent = null) }
                                onMessage("Great choice! +180 Connections & +5 Aura.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text(ev.choiceALabel, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = {
                                onCoinsDelta(140L, "Event", ev.title)
                                lifeStore.update { s -> s.copy(pendingLifeEvent = null) }
                                onMessage("Smart move! +140 coins.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text(ev.choiceBLabel, fontSize = 11.sp) }
                    }
                }
            } else {
                HubGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Check for new career invitations.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = {
                                val nextEv = listOf(
                                    LifeMilestoneCard("ev_1", "Top Podcast Invite", "Host asks you for a candid 2-hour creator interview.", "Share Story", "Plug Merch"),
                                    LifeMilestoneCard("ev_2", "Charity Stream Offer", "Co-host a weekend fundraiser for local schools.", "Match Gift", "Rally Fans"),
                                    LifeMilestoneCard("ev_3", "Magazine Feature", "Style mag wants an exclusive studio tour.", "Go Bold", "Take Fee")
                                ).random()
                                lifeStore.update { it.copy(pendingLifeEvent = nextEv) }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("New Event", fontSize = 11.5.sp) }
                    }
                }
            }
        }

        // 34, 35, 36, 37: Team Hiring Board, Salaries, Morale, Training, Manager & PR Shield
        item {
            HubSectionHeader("Creator Team (${lifeState.staff.size} / $maxSlots)", if (isPro) "VIP Pro +1 team slot unlocked." else "Unlock a 5th slot with Pro code.")
            if (!isPro && lifeState.staff.size >= maxSlots) {
                OutlinedButton(onClick = onOpenProRedeem, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Unlock Extra Team Slot (Pro)", color = BrandGold, fontSize = 12.sp)
                }
            }
        }
        items(StaffRole.entries, key = { it.name }) { role ->
            val hired = lifeState.staff.firstOrNull { it.role == role }
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (hired != null) "${role.title} • Lv ${hired.level}" else role.title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text(role.perkSummary, style = MaterialTheme.typography.labelSmall, color = PrismCyan)
                        Text(if (hired != null) "Wage ${role.monthlyWage}c • Morale ${hired.morale}%" else "Hire ${role.hireCost}c • Wage ${role.monthlyWage}c", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (hired == null) {
                        Button(
                            onClick = {
                                if (lifeState.staff.size >= maxSlots) {
                                    onMessage("Team slots full ($maxSlots). Unlock Pro for +1 slot.")
                                    return@Button
                                }
                                if (coins < role.hireCost) {
                                    onMessage("Need ${role.hireCost}c to hire ${role.title}.")
                                    return@Button
                                }
                                onCoinsDelta(-role.hireCost, "Team", "Hired ${role.title}")
                                val member = StaffMember("st_${UUID.randomUUID().toString().take(6)}", role, role.title, 1, 90)
                                lifeStore.update { s -> lifeStore.grantXp(s.copy(staff = s.staff + member), 50) }
                                onMessage("Hired ${role.title}! Perk is now active.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Hire", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    } else {
                        val trainCost = role.hireCost * hired.level
                        OutlinedButton(
                            onClick = {
                                if (hired.level >= 5) return@OutlinedButton
                                if (coins < trainCost) {
                                    onMessage("Need ${trainCost}c to train ${role.title}.")
                                    return@OutlinedButton
                                }
                                onCoinsDelta(-trainCost, "Team", "Trained ${role.title} Lv ${hired.level + 1}")
                                lifeStore.update { s ->
                                    s.copy(staff = s.staff.map { if (it.id == hired.id) it.copy(level = it.level + 1, morale = (it.morale + 10).coerceAtMost(100)) else it })
                                }
                                onMessage("${role.title} leveled up to Lv ${hired.level + 1}!")
                            },
                            enabled = hired.level < 5,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text(if (hired.level >= 5) "MAX" else "Train ${trainCost}c", fontSize = 11.sp) }
                    }
                }
            }
        }

        // 38. Studio Gear Upgrades
        item { HubSectionHeader("Studio Gear Upgrades", "Boost baseline Hook Score, reach & retention.") }
        items(lifeState.gear, key = { it.type.name }) { g ->
            val nextCost = g.type.baseCost * (g.level + 1)
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${g.type.title} • Lv ${g.level}/${g.type.maxLevel}", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        Text(g.type.perkPerLevel, style = MaterialTheme.typography.labelSmall, color = BrandGold)
                    }
                    Button(
                        onClick = {
                            if (g.level >= g.type.maxLevel) return@Button
                            if (coins < nextCost) {
                                onMessage("Need ${formatCompactCount(nextCost)}c for upgrade.")
                                return@Button
                            }
                            onCoinsDelta(-nextCost, "Studio", "Upgraded ${g.type.title} Lv ${g.level + 1}")
                            lifeStore.update { s ->
                                lifeStore.grantXp(s.copy(gear = s.gear.map { if (it.type == g.type) it.copy(level = it.level + 1) else it }), 35)
                            }
                            onMessage("${g.type.title} upgraded to Lv ${g.level + 1}!")
                        },
                        enabled = g.level < g.type.maxLevel,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) { Text(if (g.level >= g.type.maxLevel) "MAX" else "${formatCompactCount(nextCost)}c", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        // 39. Real Estate Portfolio
        item { HubSectionHeader("Real Estate Portfolio", "Own studios & penthouses that add Net Worth.") }
        items(lifeState.estates, key = { it.id }) { e ->
            HubGlassCard(variant = if (e.owned) GlassVariant.PREMIUM else GlassVariant.SETTINGS) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${e.name} • ${e.location}", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        Text("Value ${formatCompactCount(e.currentValue)}c • +${e.statusBonus} Aura", style = MaterialTheme.typography.labelSmall, color = BrandEmerald)
                    }
                    if (!e.owned) {
                        Button(
                            onClick = {
                                if (coins < e.buyPrice) {
                                    onMessage("Need ${formatCompactCount(e.buyPrice)}c to purchase.")
                                    return@Button
                                }
                                onCoinsDelta(-e.buyPrice, "Estate", "Bought ${e.name}")
                                lifeStore.update { s ->
                                    lifeStore.addLedgerAndLog(
                                        s.copy(estates = s.estates.map { if (it.id == e.id) it.copy(owned = true) else it }, auraScore = (s.auraScore + e.statusBonus).coerceIn(0, 100)),
                                        "Estate", "Bought ${e.name}", 0L, "Property Acquired", e.name
                                    )
                                }
                                onMessage("Welcome to ${e.name}! +${e.statusBonus} Aura.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Buy ${formatCompactCount(e.buyPrice)}c", fontSize = 11.sp) }
                    } else {
                        Text("OWNED", color = BrandEmerald, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                    }
                }
            }
        }

        // 40. Luxury Garage
        item { HubSectionHeader("Luxury Garage", "Collectibles for lifestyle flex & Aura.") }
        items(lifeState.vehicles, key = { it.id }) { v ->
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${v.brand} ${v.name}", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        Text("+${v.auraBoost} Aura • ${formatCompactCount(v.buyPrice)}c", style = MaterialTheme.typography.labelSmall, color = SparkAmber)
                    }
                    if (!v.owned) {
                        OutlinedButton(
                            onClick = {
                                if (coins < v.buyPrice) {
                                    onMessage("Need ${formatCompactCount(v.buyPrice)}c.")
                                    return@OutlinedButton
                                }
                                onCoinsDelta(-v.buyPrice, "Garage", "Bought ${v.name}")
                                lifeStore.update { s ->
                                    s.copy(vehicles = s.vehicles.map { if (it.id == v.id) it.copy(owned = true) else it }, auraScore = (s.auraScore + v.auraBoost).coerceIn(0, 100))
                                }
                                onMessage("Parked ${v.name} in your Garage!")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Buy", fontSize = 11.5.sp) }
                    } else {
                        Text("PARKED", color = BrandGold, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                    }
                }
            }
        }

        // 41. Designer Wardrobe & Watch Vault
        item { HubSectionHeader("Wardrobe & Watch Vault", "Boosts luxury brand appeal.") }
        items(lifeState.wardrobe, key = { it.id }) { w ->
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${w.name} (${w.slot})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("+${w.luxuryPoints} Luxury • ${formatCompactCount(w.buyPrice)}c", style = MaterialTheme.typography.labelSmall, color = PrismCyan)
                    }
                    if (!w.owned) {
                        OutlinedButton(
                            onClick = {
                                if (coins < w.buyPrice) {
                                    onMessage("Need ${formatCompactCount(w.buyPrice)}c.")
                                    return@OutlinedButton
                                }
                                onCoinsDelta(-w.buyPrice, "Wardrobe", "Bought ${w.name}")
                                lifeStore.update { s ->
                                    s.copy(wardrobe = s.wardrobe.map { if (it.id == w.id) it.copy(owned = true) else it }, auraScore = (s.auraScore + 2).coerceIn(0, 100))
                                }
                                onMessage("Added ${w.name} to your Vault!")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Acquire", fontSize = 11.5.sp) }
                    } else {
                        Text("OWNED", color = BrandEmerald, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}
