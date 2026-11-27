package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCount
import com.example.core.formatExactNumber
import com.example.engine.FollowerSimulationEngine
import com.example.model.PlayerProfile
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoinGold
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandViolet

private val GENERATOR_PRESETS = listOf(
    100L, 500L, 1_000L, 5_000L, 10_000L, 50_000L, 100_000L, 1_000_000L, 10_000_000L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndSandboxScreen(
    profile: PlayerProfile,
    userEmail: String,
    onBack: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSubmitSecretCode: (String, onError: (String) -> Unit) -> Unit,
    onConfirmFollowerGenerator: (Long) -> Unit,
    onSignOut: () -> Unit
) {
    var accessCodeInput by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }

    var followerInputText by remember { mutableStateOf("1000") }
    val requestedFollowers = followerInputText.filter { it.isDigit() }.toLongOrNull() ?: 0L

    val quote = remember(profile.followerCount, requestedFollowers, profile.coins, profile.sandboxUnlimited) {
        FollowerSimulationEngine.calculateFollowerPurchase(
            currentFollowers = profile.followerCount,
            requestedFollowers = requestedFollowers,
            currentCoins = profile.coins,
            unlimitedSandbox = profile.sandboxUnlimited
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Settings & Sandbox", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance Section
            item(key = "appearance_section") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.DarkMode, contentDescription = null, tint = BrandAmber)
                            Column {
                                Text("Dark Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (profile.darkMode) "Obsidian Creator Dark" else "Editorial Crisp Light",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = profile.darkMode,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier.testTag("dark_mode_switch")
                        )
                    }
                }
            }

            // SANDBOX MODE HEADER & UNLOCK SECTION
            item(key = "sandbox_mode_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.5.dp,
                            color = if (profile.sandboxUnlimited) BrandEmerald else BrandViolet.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(20.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (profile.sandboxUnlimited) Icons.Default.AutoAwesome else Icons.Default.Key,
                                    contentDescription = null,
                                    tint = if (profile.sandboxUnlimited) BrandEmerald else BrandViolet
                                )
                                Text(
                                    text = "SANDBOX",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                color = if (profile.sandboxUnlimited) BrandEmerald.copy(alpha = 0.2f) else BrandAmber.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (profile.sandboxUnlimited) "UNLIMITED SANDBOX" else "NORMAL SANDBOX",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (profile.sandboxUnlimited) BrandEmerald else BrandAmber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (profile.sandboxUnlimited) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.LockOpen, contentDescription = null, tint = BrandEmerald, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Unlimited Creator Coins and unrestricted Follower Generator are permanently unlocked on your account.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandEmerald
                                )
                            }
                        } else {
                            Text(
                                text = "In Normal Sandbox mode, earn Creator Coins through posts, tasks, and sponsorships to fund Sandbox tools. Have a special access code?",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = accessCodeInput,
                                    onValueChange = {
                                        accessCodeInput = it
                                        codeError = null
                                    },
                                    label = { Text("Secret Access Code") },
                                    singleLine = true,
                                    isError = codeError != null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sandbox_secret_code_input")
                                )
                                Button(
                                    onClick = {
                                        onSubmitSecretCode(accessCodeInput) { err ->
                                            codeError = err
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandViolet),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("sandbox_secret_code_confirm")
                                ) {
                                    Text("Unlock", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (codeError != null) {
                                Text(
                                    text = codeError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("sandbox_secret_code_error")
                                )
                            }
                        }
                    }
                }
            }

            // FOLLOWER GENERATOR SECTION
            item(key = "follower_generator_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, tint = BrandCoral)
                            Column {
                                Text(
                                    text = "FOLLOWER GENERATOR",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Generates real simulated accounts with unique handles, bios, interests & natural engagement.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Quick Preset Packages
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(GENERATOR_PRESETS) { preset ->
                                FilterChip(
                                    selected = requestedFollowers == preset,
                                    onClick = { followerInputText = preset.toString() },
                                    label = { Text("+${formatCompactCount(preset)}") },
                                    modifier = Modifier.testTag("generator_preset_$preset")
                                )
                            }
                        }

                        // Custom Follower Input
                        OutlinedTextField(
                            value = followerInputText,
                            onValueChange = { raw ->
                                followerInputText = raw.filter { it.isDigit() }.take(9)
                            },
                            label = { Text("Desired Followers (Custom Number)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("follower_generator_input")
                        )

                        // Live Mathematical Calculator Card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CalculatorRow("Current Followers", formatExactNumber(quote.currentFollowers))
                                CalculatorRow("Requested Followers", "+${formatExactNumber(quote.requestedFollowers)}")
                                CalculatorRow("Price per Follower", "${quote.pricePerFollower} Creator Coins")
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                CalculatorRow(
                                    label = "Total Coin Cost",
                                    value = if (quote.unlimitedMode) {
                                        "${formatExactNumber(quote.totalCost)} (FREE • Unlimited)"
                                    } else {
                                        "${formatExactNumber(quote.totalCost)} coins"
                                    },
                                    valueColor = if (quote.unlimitedMode) BrandEmerald else BrandCoinGold,
                                    bold = true
                                )
                                CalculatorRow(
                                    label = "Remaining Coins",
                                    value = if (quote.unlimitedMode) {
                                        "UNLIMITED"
                                    } else if (quote.canAfford) {
                                        formatExactNumber(quote.remainingCoins)
                                    } else {
                                        "Insufficient (${formatExactNumber(profile.coins)} available)"
                                    },
                                    valueColor = if (quote.canAfford) BrandEmerald else BrandCoral,
                                    bold = true
                                )
                            }
                        }

                        Button(
                            onClick = { onConfirmFollowerGenerator(requestedFollowers) },
                            enabled = quote.canAfford,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (profile.sandboxUnlimited) BrandEmerald else BrandMagenta
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("follower_generator_confirm_button")
                        ) {
                            Text(
                                text = if (profile.sandboxUnlimited) {
                                    "Generate +${formatCompactCount(requestedFollowers)} Followers (Free)"
                                } else {
                                    "Confirm Purchase (${formatCompactCount(quote.totalCost)} Coins)"
                                },
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Account & Sign Out
            item(key = "account_section") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Cloud Save Account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Signed in as $userEmail\nPurchased followers tracked: ${formatExactNumber(profile.purchasedFollowers)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}
