package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.currentDayKey
import com.example.core.formatCompactCount
import com.example.core.formatExactNumber
import com.example.core.formatRelativeTime
import com.example.engine.MilestoneAndTaskCatalog
import com.example.model.CoinTransaction
import com.example.model.PlayerProfile
import com.example.ui.components.AnimatedCompactCounterText
import com.example.ui.components.AnimatedHorizontalMetricBar
import com.example.ui.components.AnimatedMiniCompletionRing
import com.example.ui.components.StatisticsMath
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoinGold
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksAndRewardsScreen(
    profile: PlayerProfile,
    transactions: List<CoinTransaction>,
    progressProvider: (String) -> Long,
    onBack: () -> Unit,
    onClaimDailyLogin: () -> Unit,
    onClaimTask: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Missions & Challenges, 1 = Coin History
    val todayKey = remember { currentDayKey() }
    val claimedToday = profile.lastLoginDayKey == todayKey

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Tasks & Creator Coins", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tasks_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        // Creator Coins Balance & Animated Challenge Completion Hero Card
        val completedCount = MilestoneAndTaskCatalog.CHALLENGES.count { it.id in profile.completedTaskIds }
        val totalChallenges = MilestoneAndTaskCatalog.CHALLENGES.size
        val completionRatio = StatisticsMath.computeMilestoneRatio(completedCount.toLong(), totalChallenges.toLong())
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedMiniCompletionRing(
                    progress = completionRatio,
                    centerText = "$completedCount/$totalChallenges",
                    accentColor = BrandEmerald,
                    ringSize = 54.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CREATOR COINS • DAY ${profile.dailyLoginStreak.coerceAtLeast(1)} STREAK",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.MonetizationOn,
                            contentDescription = null,
                            tint = if (profile.sandboxUnlimited) BrandEmerald else BrandCoinGold,
                            modifier = Modifier.size(24.dp)
                        )
                        if (profile.sandboxUnlimited) {
                            Text(
                                text = "UNLIMITED",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            AnimatedCompactCounterText(
                                targetValue = profile.coins,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Button(
                    onClick = onClaimDailyLogin,
                    enabled = !claimedToday,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandAmber),
                    modifier = Modifier.testTag("claim_daily_login_button")
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (claimedToday) "Day ${profile.dailyLoginStreak} ✓" else "+25 Daily",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Missions & Events") },
                modifier = Modifier.testTag("tasks_tab_missions")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Coin History (${transactions.size})") },
                modifier = Modifier.testTag("tasks_tab_history")
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(MilestoneAndTaskCatalog.CHALLENGES, key = { it.id }) { task ->
                    val claimed = task.id in profile.completedTaskIds
                    val progress = progressProvider(task.id).coerceAtMost(task.targetValue)
                    val readyToClaim = !claimed && progress >= task.targetValue
                    val fraction = (progress.toFloat() / task.targetValue.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_card_${task.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = BrandCoral.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = task.type,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandCoral,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = task.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (claimed) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "Completed",
                                        tint = BrandEmerald,
                                        modifier = Modifier.size(28.dp)
                                    )
                                } else {
                                    Button(
                                        onClick = { onClaimTask(task.id) },
                                        enabled = readyToClaim || task.id == "task_daily_login",
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("claim_task_${task.id}")
                                    ) {
                                        Text(
                                            text = "+${task.rewardCoins}",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            AnimatedHorizontalMetricBar(
                                label = "Mission progress",
                                progress = if (claimed) 1f else fraction,
                                valueText = "${formatCompactCount(if (claimed) task.targetValue else progress)} / ${formatCompactCount(task.targetValue)}",
                                barColor = if (claimed || readyToClaim) BrandEmerald else BrandCopper,
                                secondaryColor = BrandGold,
                                barHeight = 7.dp
                            )
                        }
                    }
                }
            }
        } else {
            if (transactions.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("No Coin Transactions Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Claim your daily login or upload a post to earn Creator Coins!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transactions, key = { it.id }) { tx ->
                        val positive = tx.amount >= 0L
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${tx.category} • ${formatRelativeTime(tx.createdAt)} • Bal: ${formatCompactCount(tx.balanceAfter)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (positive) "+${formatCompactCount(tx.amount)}" else formatCompactCount(tx.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (positive) BrandEmerald else BrandCoral,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
