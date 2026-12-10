package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCount
import com.example.engine.CreatorEmpireEngine
import com.example.engine.LivingCreatorUniverseEngine
import com.example.model.PlayerProfile
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandViolet

/**
 * Creator Center 4.0 — Creator Empire & Economy 3.0 Tab (Lazy-Loaded, Illustrated HQ, Simulated Currency).
 */
@Composable
fun CreatorEmpireTabContent(
    profile: PlayerProfile
) {
    var empireState by remember(profile.activeProfileId) {
        mutableStateOf(CreatorEmpireEngine.CreatorEmpireState())
    }
    val hasSandboxCoins = remember(profile) { com.example.engine.EntitlementResolver.hasActiveSandbox(profile) }
    var virtualTreasury by remember(profile.activeProfileId, profile.coins) {
        mutableLongStateOf(profile.coins.coerceAtLeast(0L))
    }
    var subSection by remember { mutableStateOf("HQ") } // HQ, BUSINESS, AGENCY, MARKET, ECONOMY
    var statusFeedback by remember { mutableStateOf<String?>(null) }

    val worldEvents = remember { LivingCreatorUniverseEngine.getActiveWorldEvents() }
    val offers = remember(profile.followerCount, worldEvents) {
        CreatorEmpireEngine.generateMarketplaceOffers(profile.followerCount, worldEvents)
    }
    val bonuses = remember(empireState) { empireState.hqBonuses }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("creator_empire_tab_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Treasury & Empire Command Summary Card (Clearly labeled Simulated Virtual Currency)
        item(key = "empire_summary_banner") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    BrandViolet.copy(alpha = 0.25f),
                                    BrandMagenta.copy(alpha = 0.16f),
                                    BrandGold.copy(alpha = 0.18f)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Creator Empire • ${empireState.hq.tier.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Simulated Virtual Currency • Not Real Money",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = BrandGold.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = if (hasSandboxCoins) "Unlimited (Sandbox)" else "${formatCompactCount(virtualTreasury)} Virtual Coins",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EmpireStatPill("Quality", "+${bonuses.contentQualityBonusPct}%", Modifier.weight(1f))
                            EmpireStatPill("Live Ret.", "+${bonuses.liveRetentionBonusPct}%", Modifier.weight(1f))
                            EmpireStatPill("Agency", "+${empireState.agencyBonusPct}%", Modifier.weight(1f))
                            EmpireStatPill("Brands", "${empireState.businesses.size}/${empireState.hq.tier.maxBusinessSlots}", Modifier.weight(1f))
                        }
                        statusFeedback?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandEmerald
                            )
                        }
                    }
                }
            }
        }

        // Compact Sub-Section Filter Pills
        item(key = "empire_sub_tabs") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val sections = listOf(
                    "HQ" to "HQ & Gear",
                    "BUSINESS" to "Businesses (${empireState.businesses.size})",
                    "AGENCY" to "Agency (${empireState.staff.size}/${empireState.hq.tier.maxStaffCapacity})",
                    "MARKET" to "Marketplace",
                    "ECONOMY" to "Economy 3.0"
                )
                items(sections, key = { it.first }) { (id, label) ->
                    FilterChip(
                        selected = subSection == id,
                        onClick = { subSection = id },
                        label = { Text(label, fontWeight = if (subSection == id) FontWeight.Bold else FontWeight.Medium) },
                        modifier = Modifier.testTag("empire_subtab_$id")
                    )
                }
            }
        }

        when (subSection) {
            "HQ" -> {
                item(key = "hq_tier_card") {
                    val nextTier = empireState.hq.tier.nextTier()
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Apartment, contentDescription = null, tint = BrandViolet)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Tier ${empireState.hq.tier.level}/6 • ${empireState.hq.tier.title}", fontWeight = FontWeight.ExtraBold)
                                    Text(empireState.hq.tier.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { empireState.hq.tier.level / 6f },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                            )
                            if (nextTier != null) {
                                Button(
                                    onClick = {
                                        if (hasSandboxCoins || virtualTreasury >= nextTier.upgradeCost) {
                                            val tx = CreatorEmpireEngine.EconomyTransaction(
                                                id = "hq_upgrade_${nextTier.level}",
                                                label = "HQ Upgraded: ${nextTier.title}",
                                                amountCoins = if (hasSandboxCoins) 0L else -nextTier.upgradeCost,
                                                category = "HQ_UPGRADE"
                                            )
                                            val settled = CreatorEmpireEngine.recordIdempotentTransaction(virtualTreasury, empireState.ledger, tx)
                                            if (settled != null) {
                                                virtualTreasury = settled.first
                                                empireState = empireState.copy(
                                                    hq = empireState.hq.copy(tier = nextTier),
                                                    ledger = settled.second
                                                )
                                                statusFeedback = "Upgraded HQ to ${nextTier.title}!"
                                            }
                                        } else {
                                            statusFeedback = "Need ${formatCompactCount(nextTier.upgradeCost)} virtual coins for ${nextTier.title}."
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("hq_upgrade_tier_btn")
                                ) {
                                    Icon(Icons.Default.Upgrade, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Upgrade to ${nextTier.title} (${formatCompactCount(nextTier.upgradeCost)} coins)")
                                }
                            } else {
                                Text("Global Creator Empire HQ reached!", color = BrandGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                items(CreatorEmpireEngine.HqEquipmentType.entries, key = { it.id }) { eqType ->
                    val lvl = empireState.hq.equipmentLevels[eqType] ?: 1
                    val cost = CreatorEmpireEngine.equipmentUpgradeCost(eqType, lvl)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${eqType.label} • Lv.$lvl/10", fontWeight = FontWeight.Bold)
                                Text("Boosts ${eqType.focusBenefit}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(
                                enabled = lvl < 10,
                                onClick = {
                                    if (hasSandboxCoins || virtualTreasury >= cost) {
                                        val tx = CreatorEmpireEngine.EconomyTransaction(
                                            id = "eq_${eqType.id}_${lvl + 1}",
                                            label = "Upgraded ${eqType.label} Lv.${lvl + 1}",
                                            amountCoins = if (hasSandboxCoins) 0L else -cost,
                                            category = "EQUIPMENT"
                                        )
                                        val settled = CreatorEmpireEngine.recordIdempotentTransaction(virtualTreasury, empireState.ledger, tx)
                                        if (settled != null) {
                                            virtualTreasury = settled.first
                                            val updatedMap = empireState.hq.equipmentLevels.toMutableMap()
                                            updatedMap[eqType] = lvl + 1
                                            empireState = empireState.copy(
                                                hq = empireState.hq.copy(equipmentLevels = updatedMap),
                                                ledger = settled.second
                                            )
                                            statusFeedback = "${eqType.label} upgraded to Lv.${lvl + 1}!"
                                        }
                                    } else {
                                        statusFeedback = "Need ${formatCompactCount(cost)} virtual coins to upgrade ${eqType.label}."
                                    }
                                },
                                modifier = Modifier.testTag("hq_eq_upgrade_${eqType.id}")
                            ) {
                                Text(if (lvl >= 10) "Maxed" else "${formatCompactCount(cost)}c")
                            }
                        }
                    }
                }
            }

            "BUSINESS" -> {
                if (empireState.businesses.isNotEmpty()) {
                    item(key = "owned_businesses_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Your Virtual Businesses", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Button(
                                onClick = {
                                    val cycleId = "biz_cycle_${System.currentTimeMillis() / 10_000L}"
                                    var totalNet = 0L
                                    empireState.businesses.forEach { b ->
                                        val rep = CreatorEmpireEngine.evaluateBusinessCycle(b, marketDemandFactor = 1.05, creatorInfluenceBonusPct = bonuses.brandReputationBonusPct)
                                        totalNet += rep.netSimulatedProfit
                                    }
                                    totalNet -= empireState.totalSalariesPerCycle
                                    val tx = CreatorEmpireEngine.EconomyTransaction(
                                        id = cycleId,
                                        label = "Business Cycle Settlement (${empireState.businesses.size} units)",
                                        amountCoins = totalNet,
                                        category = "BUSINESS_CYCLE"
                                    )
                                    val settled = CreatorEmpireEngine.recordIdempotentTransaction(virtualTreasury, empireState.ledger, tx)
                                    if (settled != null) {
                                        virtualTreasury = settled.first
                                        empireState = empireState.copy(ledger = settled.second)
                                        statusFeedback = if (totalNet >= 0L) "Collected +${formatCompactCount(totalNet)} simulated net profit!" else "Operating cycle loss: ${formatCompactCount(totalNet)} coins."
                                    } else {
                                        statusFeedback = "Cycle already settled — wait a moment before next settlement."
                                    }
                                },
                                modifier = Modifier.testTag("biz_collect_cycle_btn")
                            ) {
                                Text("Run Operating Cycle")
                            }
                        }
                    }
                    items(empireState.businesses, key = { it.id }) { biz ->
                        val report = remember(biz, bonuses) {
                            CreatorEmpireEngine.evaluateBusinessCycle(biz, marketDemandFactor = 1.0, creatorInfluenceBonusPct = bonuses.brandReputationBonusPct)
                        }
                        val upgCost = CreatorEmpireEngine.businessUpgradeCost(biz)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, if (report.isProfitable) BrandEmerald.copy(alpha = 0.4f) else BrandCoral.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${biz.name} (Lv.${biz.level})", fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        text = if (report.netSimulatedProfit >= 0L) "+${formatCompactCount(report.netSimulatedProfit)}c/cycle" else "${formatCompactCount(report.netSimulatedProfit)}c/cycle",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (report.isProfitable) BrandEmerald else BrandCoral
                                    )
                                }
                                Text(
                                    text = "Rev ${formatCompactCount(report.grossSimulatedRevenue)}c • Cost ${formatCompactCount(report.operatingExpenses)}c • Rep ${biz.reputation}/100",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(report.healthNote, style = MaterialTheme.typography.labelSmall)
                                OutlinedButton(
                                    onClick = {
                                        if (hasSandboxCoins || virtualTreasury >= upgCost) {
                                            val tx = CreatorEmpireEngine.EconomyTransaction(
                                                id = "biz_upg_${biz.id}_${biz.level + 1}",
                                                label = "Upgraded ${biz.name} to Lv.${biz.level + 1}",
                                                amountCoins = if (hasSandboxCoins) 0L else -upgCost,
                                                category = "BUSINESS_UPGRADE"
                                            )
                                            val settled = CreatorEmpireEngine.recordIdempotentTransaction(virtualTreasury, empireState.ledger, tx)
                                            if (settled != null) {
                                                virtualTreasury = settled.first
                                                empireState = empireState.copy(
                                                    businesses = empireState.businesses.map {
                                                        if (it.id == biz.id) it.copy(level = it.level + 1, reputation = (it.reputation + 6).coerceAtMost(100), staffSkillAvg = (it.staffSkillAvg + 5).coerceAtMost(100))
                                                        else it
                                                    },
                                                    ledger = settled.second
                                                )
                                                statusFeedback = "${biz.name} upgraded to Lv.${biz.level + 1}!"
                                            }
                                        } else {
                                            statusFeedback = "Need ${formatCompactCount(upgCost)} virtual coins to upgrade ${biz.name}."
                                        }
                                    }
                                ) {
                                    Text("Upgrade Business (${formatCompactCount(upgCost)}c)")
                                }
                            }
                        }
                    }
                }
                item(key = "launch_biz_header") {
                    Text("Launch New Virtual Venture (9 Categories)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                items(CreatorEmpireEngine.BusinessCategory.entries, key = { it.id }) { cat ->
                    val alreadyOwned = empireState.businesses.any { it.category == cat }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.BusinessCenter, contentDescription = null, tint = BrandGold)
                                Column {
                                    Text(cat.label, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Startup ${formatCompactCount(cat.startupCost)}c • Base Cost ${formatCompactCount(cat.baseOperatingCost)}c",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                enabled = !alreadyOwned && empireState.businesses.size < empireState.hq.tier.maxBusinessSlots,
                                onClick = {
                                    if (hasSandboxCoins || virtualTreasury >= cat.startupCost) {
                                        val bizId = "biz_${cat.id.lowercase()}"
                                        val tx = CreatorEmpireEngine.EconomyTransaction(
                                            id = "launch_$bizId",
                                            label = "Launched ${cat.label}",
                                            amountCoins = if (hasSandboxCoins) 0L else -cat.startupCost,
                                            category = "BUSINESS_LAUNCH"
                                        )
                                        val settled = CreatorEmpireEngine.recordIdempotentTransaction(virtualTreasury, empireState.ledger, tx)
                                        if (settled != null) {
                                            virtualTreasury = settled.first
                                            val newBiz = CreatorEmpireEngine.VirtualBusiness(
                                                id = bizId,
                                                name = "${profile.displayName.ifBlank { "Creator" }} ${cat.label}",
                                                category = cat
                                            )
                                            empireState = empireState.copy(
                                                businesses = empireState.businesses + newBiz,
                                                ledger = settled.second
                                            )
                                            statusFeedback = "Launched ${newBiz.name}!"
                                        }
                                    } else {
                                        statusFeedback = "Need ${formatCompactCount(cat.startupCost)} virtual coins to launch ${cat.label}."
                                    }
                                },
                                modifier = Modifier.testTag("launch_biz_${cat.id}")
                            ) {
                                Text(if (alreadyOwned) "Active" else "Launch")
                            }
                        }
                    }
                }
            }

            "AGENCY" -> {
                if (empireState.staff.isNotEmpty()) {
                    item(key = "active_staff_header") {
                        Text(
                            text = "Your Agency Team • Salaries ${formatCompactCount(empireState.totalSalariesPerCycle)}c/cycle",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    items(empireState.staff, key = { it.id }) { member ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${member.name} • ${member.rankTitle} ${member.role.title} (Sim)", fontWeight = FontWeight.Bold)
                                    Text("Prod ${member.productivityScore}%", color = BrandEmerald, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "Skill ${member.skillLevel}/100 • Lv.${member.experienceLevel} • Salary ${member.salaryPerCycle}c",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        val (trained, cost) = CreatorEmpireEngine.trainStaffMember(member)
                                        if (hasSandboxCoins || virtualTreasury >= cost) {
                                            if (!hasSandboxCoins) {
                                                virtualTreasury = CreatorEmpireEngine.safeAddCoins(virtualTreasury, -cost)
                                            }
                                            empireState = empireState.copy(staff = empireState.staff.map { if (it.id == member.id) trained else it })
                                            statusFeedback = "Trained ${member.name} (+8 skill)!"
                                        } else {
                                            statusFeedback = "Need ${formatCompactCount(cost)} virtual coins to train."
                                        }
                                    }) {
                                        Text("Train")
                                    }
                                    OutlinedButton(onClick = {
                                        val promoted = CreatorEmpireEngine.promoteStaffMember(member)
                                        empireState = empireState.copy(staff = empireState.staff.map { if (it.id == member.id) promoted else it })
                                        statusFeedback = "Promoted ${member.name} to ${promoted.rankTitle}!"
                                    }) {
                                        Text("Promote")
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "recruit_staff_header") {
                    Text("Recruit Specialized Staff (7 Roles)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                items(CreatorEmpireEngine.StaffRole.entries, key = { it.id }) { role ->
                    val hired = empireState.staff.any { it.role == role }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = BrandMagenta)
                                Column {
                                    Text(role.title, fontWeight = FontWeight.Bold)
                                    Text("${role.impactLabel} • Hire ${formatCompactCount(role.baseHireCost)}c • Salary ${role.baseSalary}c", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Button(
                                enabled = !hired && empireState.staff.size < empireState.hq.tier.maxStaffCapacity,
                                onClick = {
                                    if (hasSandboxCoins || virtualTreasury >= role.baseHireCost) {
                                        val staffId = "staff_${role.id.lowercase()}"
                                        val tx = CreatorEmpireEngine.EconomyTransaction(
                                            id = "hire_$staffId",
                                            label = "Hired ${role.title}",
                                            amountCoins = if (hasSandboxCoins) 0L else -role.baseHireCost,
                                            category = "AGENCY_HIRE"
                                        )
                                        val settled = CreatorEmpireEngine.recordIdempotentTransaction(virtualTreasury, empireState.ledger, tx)
                                        if (settled != null) {
                                            virtualTreasury = settled.first
                                            val newMember = CreatorEmpireEngine.AgencyStaffMember(
                                                id = staffId,
                                                name = listOf("Alex", "Sam", "Jordan", "Riley", "Taylor", "Morgan", "Casey")[role.ordinal % 7],
                                                role = role
                                            )
                                            empireState = empireState.copy(staff = empireState.staff + newMember, ledger = settled.second)
                                            statusFeedback = "Hired ${newMember.name} as ${role.title}!"
                                        }
                                    } else {
                                        statusFeedback = "Need ${formatCompactCount(role.baseHireCost)} virtual coins to hire ${role.title}."
                                    }
                                },
                                modifier = Modifier.testTag("hire_staff_${role.id}")
                            ) {
                                Text(if (hired) "Hired" else "Hire")
                            }
                        }
                    }
                }
            }

            "MARKET" -> {
                item(key = "market_header") {
                    Text("Creator Marketplace • Fictional Simulated Brands", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                items(offers, key = { it.id }) { offer ->
                    val claimed = offer.id in empireState.ledger.claimedTransactionIds
                    val hasBrandMgr = empireState.staff.any { it.role == CreatorEmpireEngine.StaffRole.BRAND_MANAGER }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Handshake, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(18.dp))
                                    Text(offer.brandName, fontWeight = FontWeight.ExtraBold)
                                }
                                Text("+${formatCompactCount(offer.basePayoutCoins)}c", fontWeight = FontWeight.ExtraBold, color = BrandGold)
                            }
                            Text("${offer.campaignTitle} • ${offer.deliverableLabel} • +${offer.reputationBonus} Rep", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    enabled = !claimed,
                                    onClick = {
                                        val tx = CreatorEmpireEngine.EconomyTransaction(
                                            id = offer.id,
                                            label = "Sponsorship: ${offer.brandName}",
                                            amountCoins = offer.basePayoutCoins,
                                            category = "SPONSORSHIP"
                                        )
                                        val settled = CreatorEmpireEngine.recordIdempotentTransaction(virtualTreasury, empireState.ledger, tx)
                                        if (settled != null) {
                                            virtualTreasury = settled.first
                                            empireState = empireState.copy(ledger = settled.second)
                                            statusFeedback = "Accepted ${offer.brandName} for +${formatCompactCount(offer.basePayoutCoins)} virtual coins!"
                                        }
                                    },
                                    modifier = Modifier.testTag("accept_mkt_${offer.id}")
                                ) {
                                    Text(if (claimed) "Completed" else "Accept")
                                }
                                OutlinedButton(
                                    enabled = !claimed,
                                    onClick = {
                                        val outcome = CreatorEmpireEngine.negotiateMarketplaceOffer(
                                            offer = offer,
                                            requestedMultiplier = 1.22,
                                            brandReputationScore = (profile.reputation / 10L).toInt().coerceIn(25, 95),
                                            hasBrandManager = hasBrandMgr
                                        )
                                        if (outcome.accepted) {
                                            val tx = CreatorEmpireEngine.EconomyTransaction(
                                                id = offer.id,
                                                label = "Negotiated: ${offer.brandName}",
                                                amountCoins = outcome.finalPayoutCoins,
                                                category = "SPONSORSHIP"
                                            )
                                            val settled = CreatorEmpireEngine.recordIdempotentTransaction(virtualTreasury, empireState.ledger, tx)
                                            if (settled != null) {
                                                virtualTreasury = settled.first
                                                empireState = empireState.copy(ledger = settled.second)
                                            }
                                        }
                                        statusFeedback = outcome.brandResponseMessage
                                    }
                                ) {
                                    Text("Negotiate +22%")
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item(key = "economy_ledger_summary") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.AttachMoney, contentDescription = null, tint = BrandEmerald)
                                Text("Creator Economy 3.0 Ledger (Virtual)", fontWeight = FontWeight.ExtraBold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EmpireStatPill("Income", "+${formatCompactCount(empireState.ledger.totalSimulatedIncome)}c", Modifier.weight(1f))
                                EmpireStatPill("Expenses", "-${formatCompactCount(empireState.ledger.totalSimulatedExpenses)}c", Modifier.weight(1f))
                                EmpireStatPill("Net", "${formatCompactCount(empireState.ledger.netSimulatedEarnings)}c", Modifier.weight(1f))
                            }
                        }
                    }
                }
                if (empireState.ledger.transactions.isEmpty()) {
                    item(key = "economy_empty") {
                        Text(
                            text = "No virtual economy transactions yet. Upgrade HQ gear, launch a business, or complete a simulated marketplace deal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(empireState.ledger.transactions, key = { it.id }) { tx ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                    Text(tx.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = if (tx.amountCoins >= 0L) "+${formatCompactCount(tx.amountCoins)}c" else "${formatCompactCount(tx.amountCoins)}c",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (tx.amountCoins >= 0L) BrandEmerald else BrandCoral
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmpireStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
