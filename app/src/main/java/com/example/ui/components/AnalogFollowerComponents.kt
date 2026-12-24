package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.engine.CreatorDifficultyEngine
import com.example.engine.DecayOutcome
import com.example.engine.DifficultyMode
import com.example.engine.FollowerEvent
import com.example.engine.HateWaveResponse
import com.example.engine.MomentumStatus
import com.example.ui.theme.CrystalGainEmerald
import com.example.ui.theme.CrystalLossCoral
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.PrismAmber
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismRose
import com.example.ui.theme.PrismViolet
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Analog rolling mechanical odometer for follower count:
 * - Digits slide UP with emerald highlight on gains
 * - Digits slide DOWN with coral tremor shake on losses
 * - Uses tabular lining numerals so width never jitters during rolls.
 */
@Composable
fun AnalogFollowerOdometer(
    count: Long,
    lastDelta: Long,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 30.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold
) {
    val safeCount = count.coerceAtLeast(0L)
    val formatted = remember(safeCount) {
        NumberFormat.getIntegerInstance(Locale.US).format(safeCount)
    }
    val shakeX = remember { Animatable(0f) }

    LaunchedEffect(safeCount, lastDelta) {
        if (lastDelta < 0L) {
            listOf(-10f, 10f, -7f, 7f, -4f, 0f).forEach { target ->
                shakeX.animateTo(target, animationSpec = tween(durationMillis = 48))
            }
        } else {
            shakeX.snapTo(0f)
        }
    }

    val targetTint = when {
        lastDelta > 0L -> CrystalGainEmerald
        lastDelta < 0L -> CrystalLossCoral
        else -> MaterialTheme.colorScheme.onSurface
    }
    val tint by animateColorAsState(
        targetValue = targetTint,
        animationSpec = tween(durationMillis = 420),
        label = "odometer_tint"
    )

    Row(
        modifier = modifier
            .offset { IntOffset(shakeX.value.roundToInt(), 0) }
            .testTag("analog_follower_odometer"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        formatted.forEachIndexed { index, ch ->
            if (ch.isDigit()) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        val slideUp = lastDelta >= 0L
                        if (slideUp) {
                            (slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180)))
                                .togetherWith(slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(150)))
                        } else {
                            (slideInVertically(tween(260, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(180)))
                                .togetherWith(slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(150)))
                        }
                    },
                    label = "odometer_digit_$index"
                ) { digit ->
                    Text(
                        text = digit.toString(),
                        style = TextStyle(
                            color = tint,
                            fontSize = fontSize,
                            fontWeight = fontWeight,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            } else {
                Text(
                    text = ch.toString(),
                    style = TextStyle(
                        color = tint.copy(alpha = 0.72f),
                        fontSize = fontSize,
                        fontWeight = fontWeight,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

/**
 * Signed floating delta chip shown beside the odometer on gains or losses.
 */
@Composable
fun FloatingFollowerDeltaPill(
    delta: Long,
    reason: String,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val isGain = delta >= 0L
    val accent = if (isGain) CrystalGainEmerald else CrystalLossCoral
    val signText = if (isGain) "+${abs(delta)}" else "-${abs(delta)}"

    AnimatedVisibility(
        visible = visible && delta != 0L,
        enter = fadeIn(tween(200)) + slideInVertically(spring(stiffness = Spring.StiffnessMedium)) { it / 2 },
        exit = fadeOut(tween(280)) + slideOutVertically(tween(240)) { -it / 2 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = accent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isGain) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                    contentDescription = if (isGain) "Follower gain" else "Follower loss",
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "$signText $reason",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Crystal Prism Momentum & Difficulty Dashboard Card shown on the Home feed & Profile.
 */
@Composable
fun MomentumMeterGlassCard(
    followerCount: Long,
    lastDelta: Long,
    lastReason: String,
    showDeltaPill: Boolean,
    momentumScore: Int,
    streakDays: Int,
    hoursSinceLastPost: Int,
    difficultyMode: DifficultyMode,
    recentEvents: List<FollowerEvent>,
    onSelectDifficulty: (DifficultyMode) -> Unit,
    onSimulateIdleTest: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val status = CreatorDifficultyEngine.momentumStatus(momentumScore)
    val statusColor = when (status) {
        MomentumStatus.HOT_STREAK -> CrystalGainEmerald
        MomentumStatus.STEADY -> PrismCyan
        MomentumStatus.COOLING -> PrismAmber
        MomentumStatus.UNDER_FIRE -> CrystalLossCoral
    }
    val progress by animateFloatAsState(
        targetValue = (momentumScore / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "momentum_fill"
    )
    val graceRemaining = (difficultyMode.graceHours - hoursSinceLastPost).coerceAtLeast(0)

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("momentum_meter_card"),
        variant = GlassVariant.CARD,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "LIVE FOLLOWERS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalogFollowerOdometer(
                        count = followerCount,
                        lastDelta = lastDelta,
                        fontSize = 30.sp
                    )
                    FloatingFollowerDeltaPill(
                        delta = lastDelta,
                        reason = lastReason,
                        visible = showDeltaPill
                    )
                }
            }

            LiquidGlassPill(
                variant = GlassVariant.FLOATING_ACTION,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = when (status) {
                        MomentumStatus.HOT_STREAK -> Icons.Rounded.LocalFireDepartment
                        MomentumStatus.STEADY -> Icons.Rounded.AutoAwesome
                        MomentumStatus.COOLING -> Icons.Rounded.Bolt
                        MomentumStatus.UNDER_FIRE -> Icons.Rounded.WarningAmber
                    },
                    contentDescription = status.label,
                    tint = statusColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = status.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Prism Momentum Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(9.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            when (status) {
                                MomentumStatus.UNDER_FIRE -> listOf(CrystalLossCoral, PrismRose)
                                MomentumStatus.COOLING -> listOf(PrismAmber, PrismRose)
                                else -> listOf(PrismCyan, PrismViolet, CrystalGainEmerald)
                            }
                        )
                    )
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Momentum $momentumScore/100 • ${streakDays}d streak",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (graceRemaining > 0) "Decay in ${graceRemaining}h" else "Decay active!",
                style = MaterialTheme.typography.labelSmall,
                color = if (graceRemaining <= 3) CrystalLossCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(12.dp))

        // Selectable Normal vs Hardcore Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DifficultyMode.entries.forEach { mode ->
                val selected = mode == difficultyMode
                val accent = if (mode == DifficultyMode.HARDCORE) PrismRose else PrismCyan
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (selected) 1.4.dp else 1.dp,
                        color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectDifficulty(mode) }
                        .testTag("difficulty_chip_${mode.id.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (mode == DifficultyMode.HARDCORE) Icons.Rounded.LocalFireDepartment else Icons.Rounded.Shield,
                            contentDescription = mode.displayName,
                            tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (mode == DifficultyMode.HARDCORE) "Hardcore" else "Normal",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (recentEvents.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val latest = recentEvents.first()
            val evColor = if (latest.delta >= 0L) CrystalGainEmerald else CrystalLossCoral
            val evSign = if (latest.delta >= 0L) "+${latest.delta}" else "${latest.delta}"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Latest: $evSign • ${latest.reason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = evColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onSimulateIdleTest != null && followerCount > 0L) {
                    TextButton(
                        onClick = onSimulateIdleTest,
                        modifier = Modifier.testTag("simulate_inactivity_button")
                    ) {
                        Text(
                            text = "Test Drop",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CrystalLossCoral
                        )
                    }
                }
            }
        }
    }
}

/**
 * Crystal glass dialog shown when returning after inactivity decay or during a hate wave.
 */
@Composable
fun WhileYouWereAwayGlassCard(
    outcome: DecayOutcome,
    onRespondCalmly: () -> Unit,
    onPostComeback: () -> Unit,
    onIgnore: () -> Unit
) {
    Dialog(onDismissRequest = onIgnore) {
        LiquidGlassCard(
            variant = GlassVariant.MODAL,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.testTag("while_you_were_away_dialog")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = CrystalLossCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CrystalLossCoral.copy(alpha = 0.5f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Activity alert",
                            tint = CrystalLossCoral,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = outcome.headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Away for ${outcome.hoursAway}h • Missed ${outcome.missedCycles} cycle(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "-${outcome.lostFollowers}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = CrystalLossCoral
                )
                Text(
                    text = "followers unfollowed while your feed went quiet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (outcome.hateComments.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    outcome.hateComments.forEach { comment ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CrystalLossCoral.copy(alpha = 0.08f),
                            border = BorderStroke(0.8.dp, CrystalLossCoral.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = comment,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onPostComeback,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("away_post_comeback_button")
            ) {
                Text("Post a Comeback", fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRespondCalmly,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("away_respond_calmly_button")
                ) {
                    Text("Reply Calmly", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = onIgnore,
                    modifier = Modifier
                        .weight(0.75f)
                        .height(48.dp)
                        .testTag("away_ignore_button")
                ) {
                    Text("Ignore", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Dialog triggered when a newly published post receives a hate wave.
 */
@Composable
fun HateWaveActionDialog(
    lostFollowers: Long,
    comments: List<String>,
    onResolve: (HateWaveResponse) -> Unit
) {
    Dialog(onDismissRequest = { onResolve(HateWaveResponse.IGNORE) }) {
        LiquidGlassCard(
            variant = GlassVariant.MODAL,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.testTag("hate_wave_dialog")
        ) {
            Text(
                text = "Hate Wave Incoming",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = CrystalLossCoral
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "-$lostFollowers followers reacted harshly to your latest drop. How do you handle it?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            comments.forEach { comment ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrystalLossCoral.copy(alpha = 0.08f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Text(
                        text = comment,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onResolve(HateWaveResponse.RESPOND_CALMLY) },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("hate_respond_calmly_button")
            ) {
                Text("Respond Calmly (+Recover)", fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onResolve(HateWaveResponse.POST_COMEBACK) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hate_comeback_button")
                ) {
                    Text("Comeback", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = { onResolve(HateWaveResponse.IGNORE) },
                    modifier = Modifier
                        .weight(0.8f)
                        .height(48.dp)
                        .testTag("hate_ignore_button")
                ) {
                    Text("Ignore", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
