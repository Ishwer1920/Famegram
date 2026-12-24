package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.core.formatRelativeTime
import com.example.data.BankLoan
import com.example.data.CreatorLifeState
import com.example.data.CreatorLifeStore
import com.example.data.SavingsGoal
import com.example.engine.CreatorLifeEngine
import com.example.engine.DifficultyMode
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.CrystalLossCoral
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.PrismCyan
import java.util.UUID
import kotlin.math.roundToLong

@Composable
fun CreatorHubWealthTab(
    lifeState: CreatorLifeState,
    lifeStore: CreatorLifeStore,
    coins: Long,
    followerCount: Long,
    difficulty: DifficultyMode,
    isPro: Boolean,
    onCoinsDelta: (Long, String, String) -> Unit,
    onOpenProRedeem: () -> Unit,
    onMessage: (String) -> Unit
) {
    var askBumpText by remember { mutableStateOf("25") }
    var goalTitle by remember { mutableStateOf("") }
    var goalDeposit by remember { mutableStateOf("100") }
    var loanAmount by remember { mutableStateOf("250") }

    val taxSummary = remember(lifeState.taxableIncomePeriod, lifeState.taxDeductionsPeriod, difficulty) {
        CreatorLifeEngine.computeTaxFiling(lifeState.taxableIncomePeriod, lifeState.taxDeductionsPeriod, difficulty)
    }
    val maxLoan = remember(followerCount, lifeState.creditScore) {
        CreatorLifeEngine.maxLoanLimit(followerCount, lifeState.creditScore)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 12, 13, 14: Brand Sponsorship Marketplace + Counter-Offer Negotiator + Deliverable Tracker
        item { HubSectionHeader("Brand Sponsorships", "Negotiate higher payouts or fulfill deliverables.") }
        items(lifeState.deals, key = { it.id }) { deal ->
            val eligible = followerCount >= deal.minFollowers
            HubGlassCard(variant = if (deal.status == "ACTIVE") GlassVariant.PREMIUM else GlassVariant.SETTINGS) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${deal.brandName} • ${deal.tier}", fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Text("Need ${formatCompactCount(deal.minFollowers)} fans • Payout ${formatCompactCount(deal.negotiatedPayoutCoins)}c", style = MaterialTheme.typography.labelSmall, color = BrandGold)
                    }
                    Text(deal.status, fontSize = 11.sp, fontWeight = FontWeight.Black, color = if (deal.status == "COMPLETED") BrandEmerald else if (deal.status == "ACTIVE") PrismCyan else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (deal.status == "AVAILABLE" && eligible) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = askBumpText,
                            onValueChange = { askBumpText = it.filter(Char::isDigit).take(3) },
                            label = { Text("+Ask %") },
                            singleLine = true,
                            modifier = Modifier.width(90.dp)
                        )
                        Button(
                            onClick = {
                                val pct = askBumpText.toLongOrNull()?.coerceIn(0L, 120L) ?: 0L
                                val ask = (deal.basePayoutCoins * (100L + pct)) / 100L
                                val res = CreatorLifeEngine.evaluateNegotiation(deal, ask, lifeState.auraScore, lifeState.staff, difficulty)
                                lifeStore.update { s ->
                                    val nextDeals = s.deals.map {
                                        if (it.id == deal.id) {
                                            if (res.walkedAway) it.copy(status = "WALKED_AWAY")
                                            else it.copy(status = "ACTIVE", negotiatedPayoutCoins = res.finalOfferCoins)
                                        } else it
                                    }
                                    s.copy(deals = nextDeals)
                                }
                                onMessage(res.message)
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Negotiate & Sign", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                    }
                } else if (deal.status == "ACTIVE") {
                    LinearProgressIndicator(
                        progress = { (deal.progressViews.toFloat() / deal.targetViews.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f) },
                        color = BrandEmerald,
                        modifier = Modifier.fillMaxWidth().height(5.dp)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Views: ${formatCompactCount(deal.progressViews)} / ${formatCompactCount(deal.targetViews)}", style = MaterialTheme.typography.labelSmall)
                        if (deal.progressViews >= deal.targetViews) {
                            Button(
                                onClick = {
                                    onCoinsDelta(deal.negotiatedPayoutCoins, "Deal", "${deal.brandName} sponsorship")
                                    lifeStore.update { s ->
                                        val next = s.copy(
                                            deals = s.deals.map { if (it.id == deal.id) it.copy(status = "COMPLETED") else it },
                                            totalDealsCompleted = s.totalDealsCompleted + 1L
                                        )
                                        lifeStore.grantXp(lifeStore.advanceQuest(next, "DEAL"), 80)
                                    }
                                    onMessage("Deal paid! +${formatCompactCount(deal.negotiatedPayoutCoins)} coins.")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.height(48.dp)
                            ) { Text("Collect", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }

        // 15, 16: Creator Stock Market + Dividends
        item {
            HubSectionHeader("Creator Stock Market", if (isPro) "VIP Pro: 0% trading fees!" else "2% fee per trade (0% with Pro code).")
            val divPayout = CreatorLifeEngine.calculateDividendPayout(lifeState.stocks, lifeState.holdings)
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Pending Dividend: ${formatCompactCount(divPayout)}c", fontWeight = FontWeight.Bold, color = BrandEmerald, fontSize = 12.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                val nextStocks = CreatorLifeEngine.tickStocks(lifeState.stocks, difficulty)
                                lifeStore.update { it.copy(stocks = nextStocks) }
                                onMessage("Market prices refreshed!")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Tick", fontSize = 11.sp) }
                        if (divPayout > 0L) {
                            Button(
                                onClick = {
                                    onCoinsDelta(divPayout, "Dividend", "Portfolio dividend payout")
                                    onMessage("Claimed ${formatCompactCount(divPayout)}c in dividends!")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.height(48.dp)
                            ) { Text("Claim", fontSize = 11.sp) }
                        }
                    }
                }
                if (!isPro) {
                    OutlinedButton(onClick = onOpenProRedeem, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Unlock 0% Stock Fees with Pro Code", fontSize = 11.5.sp, color = BrandGold)
                    }
                }
            }
        }
        items(lifeState.stocks, key = { it.ticker }) { stock ->
            val holding = lifeState.holdings.firstOrNull { it.ticker == stock.ticker }
            val diff = stock.price - stock.prevPrice
            val tint = if (diff >= 0L) BrandEmerald else CrystalLossCoral
            val fee = CreatorLifeEngine.stockTradeFee(stock.price, isPro)
            HubGlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${stock.ticker} • ${stock.name}", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        Text("Price ${formatCompactCount(stock.price)}c (${if (diff >= 0) "+$diff" else "$diff"}) • Div ${stock.dividendPct}%", style = MaterialTheme.typography.labelSmall, color = tint)
                        if (holding != null && holding.shares > 0L) {
                            val pnl = (stock.price - holding.avgBuyPrice) * holding.shares
                            Text("Own ${holding.shares} sh • P&L ${if (pnl >= 0) "+$pnl" else "$pnl"}c", fontSize = 11.sp, color = if (pnl >= 0) BrandEmerald else CrystalLossCoral, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (holding == null || holding.shares <= 0L) return@OutlinedButton
                                val net = (stock.price - fee).coerceAtLeast(1L)
                                onCoinsDelta(net, "Stock", "Sold 1 ${stock.ticker}")
                                lifeStore.update { s ->
                                    val nextH = s.holdings.mapNotNull { h ->
                                        if (h.ticker == stock.ticker) {
                                            if (h.shares <= 1L) null else h.copy(shares = h.shares - 1L)
                                        } else h
                                    }
                                    lifeStore.advanceQuest(s.copy(holdings = nextH), "STOCK")
                                }
                                onMessage("Sold 1 ${stock.ticker} (+${net}c).")
                            },
                            enabled = (holding?.shares ?: 0L) > 0L,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Sell", fontSize = 11.sp) }
                        Button(
                            onClick = {
                                val totalCost = stock.price + fee
                                if (coins < totalCost) {
                                    onMessage("Need ${totalCost}c (incl. ${fee}c fee).")
                                    return@Button
                                }
                                onCoinsDelta(-totalCost, "Stock", "Bought 1 ${stock.ticker}")
                                lifeStore.update { s ->
                                    val cur = s.holdings.firstOrNull { it.ticker == stock.ticker }
                                    val nextH = if (cur == null) s.holdings + com.example.data.StockHolding(stock.ticker, 1L, stock.price)
                                    else s.holdings.map {
                                        if (it.ticker == stock.ticker) {
                                            val totalSh = it.shares + 1L
                                            val avg = ((it.avgBuyPrice * it.shares) + stock.price) / totalSh
                                            it.copy(shares = totalSh, avgBuyPrice = avg)
                                        } else it
                                    }
                                    lifeStore.advanceQuest(s.copy(holdings = nextH), "STOCK")
                                }
                                onMessage("Bought 1 ${stock.ticker} (-${totalCost}c).")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Buy", fontSize = 11.sp) }
                    }
                }
            }
        }

        // 17. High-Yield Savings Vault & Goals
        item {
            HubSectionHeader("High-Yield Vault", "Lock coins for steady 10% simulated interest.")
            HubGlassCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = goalTitle, onValueChange = { goalTitle = it.take(28) }, label = { Text("Goal name") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = goalDeposit, onValueChange = { goalDeposit = it.filter(Char::isDigit).take(7) }, label = { Text("Coins") }, singleLine = true, modifier = Modifier.width(96.dp))
                }
                Button(
                    onClick = {
                        val amt = goalDeposit.toLongOrNull() ?: 0L
                        if (amt <= 0L || coins < amt) {
                            onMessage("Enter a valid coin deposit you can afford.")
                            return@Button
                        }
                        onCoinsDelta(-amt, "Savings", "Vault deposit: ${goalTitle.ifBlank { "Creator Vault" }}")
                        val g = SavingsGoal("sg_${UUID.randomUUID().toString().take(6)}", goalTitle.ifBlank { "Creator Vault" }, amt, amt * 2L, 10, System.currentTimeMillis())
                        lifeStore.update { it.copy(savingsGoals = (listOf(g) + it.savingsGoals).take(8)) }
                        goalTitle = ""
                        onMessage("Deposited ${formatCompactCount(amt)}c into Vault!")
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Create Savings Goal", fontWeight = FontWeight.Bold) }
                lifeState.savingsGoals.forEach { g ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(g.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${formatCompactCount(g.depositedCoins)}c • ${g.apyPct}% APY", style = MaterialTheme.typography.labelSmall, color = BrandEmerald)
                        }
                        OutlinedButton(
                            onClick = {
                                val bonus = maxOf(1L, (g.depositedCoins * 0.05).roundToLong())
                                onCoinsDelta(g.depositedCoins + bonus, "Savings", "Withdrew ${g.title} (+$bonus interest)")
                                lifeStore.update { s -> s.copy(savingsGoals = s.savingsGoals.filterNot { it.id == g.id }) }
                                onMessage("Withdrew ${formatCompactCount(g.depositedCoins + bonus)}c (+${bonus}c interest).")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Withdraw", fontSize = 11.sp) }
                    }
                }
            }
        }

        // 18. Bank Loans & Credit Score
        item {
            HubSectionHeader("Bank Loans & Credit Score", "Credit ${lifeState.creditScore} • Limit ${formatCompactCount(maxLoan)}c")
            HubGlassCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = loanAmount, onValueChange = { loanAmount = it.filter(Char::isDigit).take(7) }, label = { Text("Borrow") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            val amt = loanAmount.toLongOrNull() ?: 0L
                            if (amt <= 0L || amt > maxLoan) {
                                onMessage("Enter an amount between 1 and ${formatCompactCount(maxLoan)}c.")
                                return@Button
                            }
                            val repay = (amt * 1.12).roundToLong()
                            val loan = BankLoan("ln_${UUID.randomUUID().toString().take(6)}", amt, repay, 12, System.currentTimeMillis() + 5 * 86_400_000L)
                            onCoinsDelta(amt, "Loan", "Bank loan approved (+$amt)")
                            lifeStore.update { it.copy(loans = it.loans + loan) }
                            onMessage("Loan funded! Repay total: ${formatCompactCount(repay)}c.")
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Borrow", fontWeight = FontWeight.Bold) }
                }
                lifeState.loans.forEach { l ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Owed: ${formatCompactCount(l.remainingCoins)}c (${l.interestPct}%)", fontSize = 12.5.sp, color = CrystalLossCoral, fontWeight = FontWeight.Bold)
                        OutlinedButton(
                            onClick = {
                                if (coins < l.remainingCoins) {
                                    onMessage("Need ${formatCompactCount(l.remainingCoins)}c to pay off loan.")
                                    return@OutlinedButton
                                }
                                onCoinsDelta(-l.remainingCoins, "Loan", "Repaid loan in full")
                                lifeStore.update { s ->
                                    s.copy(
                                        loans = s.loans.filterNot { it.id == l.id },
                                        creditScore = (s.creditScore + 18).coerceAtMost(850)
                                    )
                                }
                                onMessage("Loan cleared! Credit Score +18.")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Pay Off", fontSize = 11.sp) }
                    }
                }
            }
        }

        // 19. Quarterly Tax Filing & Deductions
        item {
            HubSectionHeader("Quarterly Taxes", "Studio, Team & Business costs automatically deduct.")
            HubGlassCard {
                Text("Gross: ${formatCompactCount(taxSummary.grossIncome)}c • Deductions: ${formatCompactCount(taxSummary.deductions)}c", style = MaterialTheme.typography.bodySmall)
                Text("Tax Rate: ${taxSummary.taxRatePct}% • Due: ${formatCompactCount(taxSummary.taxDue)}c", fontWeight = FontWeight.Black, color = if (taxSummary.taxDue > 0L) CrystalLossCoral else BrandEmerald)
                Button(
                    onClick = {
                        if (taxSummary.taxDue > 0L && coins < taxSummary.taxDue) {
                            onMessage("Not enough coins to file taxes right now.")
                            return@Button
                        }
                        if (taxSummary.taxDue > 0L) onCoinsDelta(-taxSummary.taxDue, "Tax", "Quarterly income tax filed")
                        lifeStore.update { s ->
                            s.copy(
                                taxableIncomePeriod = 0L,
                                taxDeductionsPeriod = 0L,
                                taxesDueCoins = 0L,
                                auraScore = (s.auraScore + 2).coerceIn(0, 100),
                                lastTaxCycleEpochMs = System.currentTimeMillis()
                            )
                        }
                        onMessage("Taxes filed cleanly! Aura +2.")
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = if (taxSummary.taxDue > 0L) CrystalLossCoral else BrandEmerald),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text(if (taxSummary.taxDue > 0L) "File & Pay ${formatCompactCount(taxSummary.taxDue)}c" else "All Clear • Close Period", fontWeight = FontWeight.Bold) }
            }
        }

        // 21 & 22: Merch Bundles & Affiliate Link Tracker
        item {
            HubSectionHeader("Merch Bundles & Affiliates", "Passive creator sales scaled by Connections.")
            HubGlassCard {
                lifeState.bundles.forEach { b ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${b.title} (${b.discountPct}% OFF)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Sold ${formatCompactCount(b.unitsSold)} • ${b.priceCoins}c", style = MaterialTheme.typography.labelSmall, color = BrandGold)
                        }
                        OutlinedButton(
                            onClick = {
                                val units = maxOf(1L, (followerCount / 4_000L).coerceIn(1L, 40L))
                                val rev = units * b.priceCoins
                                onCoinsDelta(rev, "Business", "Flash bundle: ${b.title} x$units")
                                lifeStore.update { s ->
                                    s.copy(bundles = s.bundles.map { if (it.id == b.id) it.copy(unitsSold = it.unitsSold + units, active = true) else it })
                                }
                                onMessage("Sold $units bundles (+${formatCompactCount(rev)}c)!")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Run Flash", fontSize = 11.sp) }
                    }
                }
                lifeState.affiliates.forEach { a ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${a.brandName} • Code: ${a.code}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Text("${a.commissionPct}% • Earned ${formatCompactCount(a.earnedCoins)}c", style = MaterialTheme.typography.labelSmall, color = PrismCyan)
                        }
                        OutlinedButton(
                            onClick = {
                                val clicks = maxOf(3L, (followerCount / 1_200L).coerceIn(3L, 250L))
                                val payout = maxOf(8L, (clicks * a.commissionPct / 10L))
                                onCoinsDelta(payout, "Affiliate", "${a.brandName} link commission")
                                lifeStore.update { s ->
                                    s.copy(affiliates = s.affiliates.map { if (it.id == a.id) it.copy(clicks = it.clicks + clicks, earnedCoins = it.earnedCoins + payout) else it })
                                }
                                onMessage("$clicks clicks • +${payout}c commission!")
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Share Link", fontSize = 11.sp) }
                    }
                }
            }
        }

        // 20. Weekly Financial Ledger
        item { HubSectionHeader("Financial Ledger", "Exact itemized cashflow history.") }
        if (lifeState.ledger.isEmpty()) {
            item { HubGlassCard { Text("No transactions yet. Deals, trades, and sales appear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        } else {
            items(lifeState.ledger.take(12), key = { it.id }) { e ->
                val tint = if (e.amountCoins >= 0L) BrandEmerald else CrystalLossCoral
                HubGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${e.category}: ${e.description}", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1)
                            Text(formatRelativeTime(e.timestampEpochMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = if (e.amountCoins >= 0L) "+${formatCompactCount(e.amountCoins)}c" else "${formatCompactCount(e.amountCoins)}c",
                            fontWeight = FontWeight.Black,
                            color = tint,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
