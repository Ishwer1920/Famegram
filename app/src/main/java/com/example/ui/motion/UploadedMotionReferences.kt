package com.example.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.formatCompactCount
import com.example.core.formatExactNumber
import com.example.ui.theme.BrandApertureMagenta
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandStarGold
import com.example.ui.theme.BrandSunsetCoral
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

// =================================================================================================
// UPLOADED ANIMATION 01 — ACHIEVEMENT MEDAL (Reference: reward_animation.mp4)
// Scalloped rosette medal with dark star bezel, ribbon tails, champagne-gold/magenta glow,
// 4-point twinkling sparkles, skip support, and idempotent confirmed claim action.
// =================================================================================================

@Composable
fun AchievementMedalRevealDialog(
    title: String,
    subtitle: String,
    rewardLabel: String,
    badgeLabel: String = "ACHIEVEMENT UNLOCKED",
    isMajorChampagneGold: Boolean = false,
    onClaimOrContinue: () -> Unit,
    onSkip: () -> Unit = onClaimOrContinue
) {
    val runtime = LocalMotionRuntime.current
    val haptic = LocalHapticFeedback.current
    val scaleAnim = remember { Animatable(if (runtime.isReducedMotion) 1f else 0.35f) }
    val contentAlpha = remember { Animatable(if (runtime.isReducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (runtime.settings.hapticFeedbackEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        if (!runtime.isReducedMotion) {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            contentAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
    }

    val sparklePhase = if (runtime.shouldRunContinuousAnimations) {
        val inf = rememberInfiniteTransition(label = "medal_sparkle")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "medal_phase"
        )
        p
    } else {
        0.35f
    }

    Dialog(
        onDismissRequest = onSkip,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(onClick = onSkip)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.2.dp,
                    color = if (isMajorChampagneGold) BrandStarGold.copy(alpha = 0.65f) else BrandApertureMagenta.copy(alpha = 0.45f)
                ),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("achievement_medal_reveal_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = (if (isMajorChampagneGold) BrandStarGold else BrandApertureMagenta).copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = badgeLabel,
                                color = if (isMajorChampagneGold) Color(0xFFB45309) else BrandApertureMagenta,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.testTag("achievement_medal_skip")
                        ) {
                            Text("Skip", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Reference-matched Scalloped Achievement Medal with Ribbons & 4-Point Sparkles
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .scale(scaleAnim.value),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawAchievementRosetteMedal(
                                phase = sparklePhase,
                                isChampagneGold = isMajorChampagneGold,
                                showSparkles = runtime.shouldRenderParticles
                            )
                        }
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (rewardLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BrandStarGold.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, BrandStarGold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = rewardLabel,
                                color = if (MaterialTheme.colorScheme.background.red < 0.5f) BrandStarGold else Color(0xFF92400E),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onClaimOrContinue,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMajorChampagneGold) Color(0xFFD97706) else BrandApertureMagenta,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("achievement_medal_claim_btn")
                    ) {
                        Text("Claim & Continue", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawAchievementRosetteMedal(
    phase: Float,
    isChampagneGold: Boolean,
    showSparkles: Boolean
) {
    val cx = size.width / 2f
    val cy = size.height * 0.43f
    val outerR = size.minDimension * 0.34f
    val primaryColor = if (isChampagneGold) Color(0xFFD97706) else Color(0xFFC026D3)
    val brightColor = if (isChampagneGold) Color(0xFFFDE68A) else Color(0xFFE879F9)
    val darkSteel = Color(0xFF2B2E36)
    val midSteel = Color(0xFF474C59)

    // 1. Twin Ribbon Tails below the medal
    val leftRibbon = Path().apply {
        moveTo(cx - outerR * 0.42f, cy + outerR * 0.65f)
        lineTo(cx - outerR * 0.54f, size.height * 0.94f)
        lineTo(cx - outerR * 0.28f, size.height * 0.85f)
        lineTo(cx - outerR * 0.06f, size.height * 0.96f)
        lineTo(cx + outerR * 0.04f, cy + outerR * 0.65f)
        close()
    }
    val rightRibbon = Path().apply {
        moveTo(cx + outerR * 0.06f, cy + outerR * 0.65f)
        lineTo(cx + outerR * 0.16f, size.height * 0.96f)
        lineTo(cx + outerR * 0.34f, size.height * 0.85f)
        lineTo(cx + outerR * 0.56f, size.height * 0.94f)
        lineTo(cx + outerR * 0.44f, cy + outerR * 0.65f)
        close()
    }
    drawPath(leftRibbon, brush = Brush.verticalGradient(listOf(primaryColor, brightColor)))
    drawPath(rightRibbon, brush = Brush.verticalGradient(listOf(brightColor, primaryColor)))

    // 2. Scalloped Outer Rosette
    val scallops = 10
    for (i in 0 until scallops) {
        val rad = (i * 360.0 / scallops) * PI / 180.0
        val sx = cx + outerR * 0.82f * cos(rad).toFloat()
        val sy = cy + outerR * 0.82f * sin(rad).toFloat()
        drawCircle(color = primaryColor, radius = outerR * 0.30f, center = Offset(sx, sy))
    }
    drawCircle(
        brush = Brush.radialGradient(listOf(brightColor, primaryColor), center = Offset(cx, cy), radius = outerR),
        radius = outerR * 0.92f,
        center = Offset(cx, cy)
    )

    // 3. Dark Metallic Ring + 8 Radial Spikes (matching reward_animation.mp4)
    drawCircle(color = midSteel, radius = outerR * 0.72f, center = Offset(cx, cy))
    for (i in 0 until 8) {
        val deg = i * 45f
        rotate(degrees = deg, pivot = Offset(cx, cy)) {
            val spike = Path().apply {
                moveTo(cx, cy - outerR * 0.96f)
                lineTo(cx - outerR * 0.14f, cy - outerR * 0.60f)
                lineTo(cx + outerR * 0.14f, cy - outerR * 0.60f)
                close()
            }
            drawPath(spike, color = if (i % 2 == 0) darkSteel else midSteel)
        }
    }

    // 4. Inner Vibrant Medallion + Crisp 5-Point Star
    drawCircle(
        brush = Brush.radialGradient(listOf(brightColor, primaryColor), center = Offset(cx, cy), radius = outerR * 0.54f),
        radius = outerR * 0.52f,
        center = Offset(cx, cy)
    )
    val starPath = Path()
    val starOuter = outerR * 0.42f
    val starInner = outerR * 0.18f
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) starOuter else starInner
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val px = cx + r * cos(angle).toFloat()
        val py = cy + r * sin(angle).toFloat()
        if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
    }
    starPath.close()
    drawPath(starPath, color = darkSteel)

    // 5. Four-point white twinkling sparkles around the medal
    if (showSparkles) {
        val spots = listOf(
            Triple(0.14f, 0.26f, 0f),
            Triple(0.86f, 0.18f, 0.33f),
            Triple(0.88f, 0.72f, 0.66f),
            Triple(0.16f, 0.78f, 0.18f)
        )
        spots.forEach { (fx, fy, offset) ->
            val twinkle = ((sin((phase + offset) * 2.0 * PI) + 1.0) / 2.0).toFloat()
            val arm = (size.minDimension * 0.065f) * (0.45f + 0.55f * twinkle)
            val centerPt = Offset(size.width * fx, size.height * fy)
            val diamond = Path().apply {
                moveTo(centerPt.x, centerPt.y - arm)
                lineTo(centerPt.x + arm * 0.30f, centerPt.y - arm * 0.30f)
                lineTo(centerPt.x + arm, centerPt.y)
                lineTo(centerPt.x + arm * 0.30f, centerPt.y + arm * 0.30f)
                lineTo(centerPt.x, centerPt.y + arm)
                lineTo(centerPt.x - arm * 0.30f, centerPt.y + arm * 0.30f)
                lineTo(centerPt.x - arm, centerPt.y)
                lineTo(centerPt.x - arm * 0.30f, centerPt.y - arm * 0.30f)
                close()
            }
            drawPath(diamond, color = Color.White.copy(alpha = (0.35f + 0.65f * twinkle).coerceIn(0f, 1f)))
        }
    }
}

// =================================================================================================
// UPLOADED ANIMATION 02 — ALIEN CONNECT BUTTON (Reference: button_load.mp4)
// Dark pill button with luminous violet underglow; on tap enters pending state with tilted UFO,
// tractor beam, and alien flying across before resolving into confirmed Connected or Error state.
// =================================================================================================

enum class AlienConnectState {
    IDLE,
    CONNECTING,
    CONNECTED,
    FAILED
}

@Composable
fun AlienConnectButton(
    state: AlienConnectState,
    idleLabel: String = "Connect",
    connectedLabel: String = "Connected",
    errorMessage: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val haptic = LocalHapticFeedback.current
    val isConnecting = state == AlienConnectState.CONNECTING
    val isConnected = state == AlienConnectState.CONNECTED
    val isFailed = state == AlienConnectState.FAILED

    val ufoProgress = if (isConnecting && !runtime.isReducedMotion) {
        val inf = rememberInfiniteTransition(label = "alien_connect_ufo")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = MotionTokens.LEVEL4_CONNECT_MS, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ufo_x"
        )
        p
    } else {
        0.5f
    }

    val scale by animateFloatAsState(
        targetValue = if (isConnecting) 0.97f else 1f,
        animationSpec = MotionTokens.microSpring(),
        label = "alien_btn_scale"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .height(if (isConnecting) 76.dp else 52.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            // UFO + Tractor Beam + Green Alien hovering above the button during CONNECTING state
            if (isConnecting && !runtime.isReducedMotion) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    val x = size.width * (0.20f + 0.60f * ufoProgress)
                    val y = 14.dp.toPx() + sin(ufoProgress * PI).toFloat() * 3.dp.toPx()
                    val tilt = (ufoProgress - 0.5f) * -22f

                    // Translucent violet tractor beam
                    val beam = Path().apply {
                        moveTo(x - 6.dp.toPx(), y + 5.dp.toPx())
                        lineTo(x + 6.dp.toPx(), y + 5.dp.toPx())
                        lineTo(x + 17.dp.toPx(), size.height)
                        lineTo(x - 17.dp.toPx(), size.height)
                        close()
                    }
                    drawPath(
                        beam,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xA6C084FC), Color(0x187C3AED))
                        )
                    )

                    // Cute green alien head lifted in the beam
                    val alienY = y + 17.dp.toPx() - sin(ufoProgress * PI).toFloat() * 4.dp.toPx()
                    drawOval(
                        color = Color(0xFF4ADE80),
                        topLeft = Offset(x - 7.dp.toPx(), alienY - 8.dp.toPx()),
                        size = Size(14.dp.toPx(), 16.dp.toPx())
                    )
                    // Alien dark almond eyes
                    drawOval(
                        color = Color(0xFF18181B),
                        topLeft = Offset(x - 4.8.dp.toPx(), alienY - 2.dp.toPx()),
                        size = Size(3.6.dp.toPx(), 5.dp.toPx())
                    )
                    drawOval(
                        color = Color(0xFF18181B),
                        topLeft = Offset(x + 1.2.dp.toPx(), alienY - 2.dp.toPx()),
                        size = Size(3.6.dp.toPx(), 5.dp.toPx())
                    )

                    // Tilted Metallic UFO Saucer with glowing cyan dome
                    rotate(degrees = tilt, pivot = Offset(x, y)) {
                        drawOval(
                            color = NeonCyan,
                            topLeft = Offset(x - 6.dp.toPx(), y - 8.dp.toPx()),
                            size = Size(12.dp.toPx(), 9.dp.toPx())
                        )
                        drawOval(
                            brush = Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color(0xFFF8FAFC), Color(0xFF64748B))),
                            topLeft = Offset(x - 15.dp.toPx(), y - 3.dp.toPx()),
                            size = Size(30.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }
            }

            // Luminous violet underglow pill button
            val glowColor = when (state) {
                AlienConnectState.CONNECTED -> Color(0xFF10B981)
                AlienConnectState.FAILED -> Color(0xFFEF4444)
                else -> ElectricViolet
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .scale(scale)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            if (isConnected) listOf(Color(0xFF059669), Color(0xFF047857))
                            else listOf(Color(0xFF27272E), Color(0xFF141419))
                        )
                    )
                    .clickable(enabled = !isConnecting) {
                        if (runtime.settings.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onClick()
                    }
                    .testTag("alien_connect_button"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(glowColor.copy(alpha = 0.65f), Color.White.copy(alpha = 0.72f), glowColor.copy(alpha = 0.65f))
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = if (isConnecting) 2.2.dp.toPx() else 1.4.dp.toPx())
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isConnected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Connected",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    } else if (isFailed) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Retry connect",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = when (state) {
                            AlienConnectState.IDLE -> idleLabel
                            AlienConnectState.CONNECTING -> "Connecting…"
                            AlienConnectState.CONNECTED -> connectedLabel
                            AlienConnectState.FAILED -> "Retry $idleLabel"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
        if (isFailed && !errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

// =================================================================================================
// UPLOADED ANIMATION 03 — THREE-DOT FLUID LOADER (Reference: loading_2.mp4)
// Glossy turquoise/theme-adapted fluid droplets bouncing in staggered sinusoidal wave with
// squash-and-stretch. Stops immediately on completion; static in reduced-motion mode.
// =================================================================================================

@Composable
fun ThreeDotFluidLoader(
    message: String = "",
    dotColor: Color = Color(0xFF14C8B8),
    dotSize: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val phase = if (runtime.shouldRunContinuousAnimations) {
        val inf = rememberInfiniteTransition(label = "three_dot_fluid")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 980, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "fluid_phase"
        )
        p
    } else {
        0f
    }

    Column(
        modifier = modifier.testTag("three_dot_fluid_loader"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(
            modifier = Modifier
                .width(dotSize * 5.2f)
                .height(dotSize * 2.4f)
        ) {
            val baseR = dotSize.toPx() / 2f
            val spacing = dotSize.toPx() * 1.55f
            val startX = (size.width - spacing * 2f) / 2f
            val midY = size.height * 0.56f
            val amp = if (runtime.isReducedMotion) 0f else dotSize.toPx() * 0.58f

            for (i in 0 until 3) {
                val wave = sin(phase - i * 0.95f)
                val cx = startX + i * spacing
                val cy = midY - wave * amp
                // Subtle fluid stretch when rising/falling, round at peak (matching loading_2.mp4)
                val stretchY = if (runtime.isReducedMotion) 1f else 1f + abs(cos(phase - i * 0.95f)) * 0.22f
                val squashX = 1f / stretchY
                val rx = baseR * squashX
                val ry = baseR * stretchY

                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.55f), dotColor, dotColor.copy(alpha = 0.85f)),
                        center = Offset(cx - rx * 0.28f, cy - ry * 0.30f),
                        radius = baseR * 1.6f
                    ),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f)
                )
            }
        }
        if (message.isNotBlank()) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// =================================================================================================
// UPLOADED ANIMATION 04 — ROTATING COIN LOADER (Reference: loading_animation.mp4)
// Circular ring of 8 metallic 3D-flipping FameGram coins ("F") orbiting smoothly; transitions
// cleanly into a confirmed checkmark burst on authoritative economy success.
// =================================================================================================

@Composable
fun RotatingCoinLoader(
    isCompleted: Boolean = false,
    label: String = "",
    size: Dp = 64.dp,
    goldTheme: Boolean = true,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val phase = if (!isCompleted && runtime.shouldRunContinuousAnimations) {
        val inf = rememberInfiniteTransition(label = "rotating_coins")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_750, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "coin_orbit_phase"
        )
        p
    } else {
        0.15f
    }

    Column(
        modifier = modifier.testTag("rotating_coin_loader"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF10B981).copy(alpha = 0.18f),
                    border = BorderStroke(1.5.dp, Color(0xFF10B981)),
                    modifier = Modifier.size(size * 0.74f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Transaction confirmed",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(size * 0.42f)
                        )
                    }
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = 8
                    val orbitR = this.size.minDimension * 0.34f
                    val coinR = this.size.minDimension * 0.135f
                    val lightMetallic = if (goldTheme) Color(0xFFFFF3C4) else Color(0xFFF1F5F9)
                    val midMetallic = if (goldTheme) BrandStarGold else Color(0xFFCBD5E1)
                    val darkMetallic = if (goldTheme) Color(0xFFB45309) else Color(0xFF64748B)

                    for (i in 0 until count) {
                        val orbitAngle = ((i.toFloat() / count) + phase) * 2.0 * PI
                        val cx = center.x + orbitR * cos(orbitAngle).toFloat()
                        val cy = center.y + orbitR * sin(orbitAngle).toFloat()
                        // 3D vertical flip factor per coin (matching loading_animation.mp4)
                        val flip = abs(cos((phase * 2.0 * PI) + i * 0.78)).toFloat().coerceIn(0.16f, 1f)
                        val rx = coinR * flip
                        val ry = coinR

                        withTransform({
                            rotate(degrees = (orbitAngle * 180.0 / PI).toFloat() + 90f, pivot = Offset(cx, cy))
                        }) {
                            // Coin edge thickness
                            drawOval(
                                color = darkMetallic,
                                topLeft = Offset(cx - rx - 1.2.dp.toPx(), cy - ry),
                                size = Size(rx * 2f + 2.4.dp.toPx(), ry * 2f)
                            )
                            // Coin metallic face
                            drawOval(
                                brush = Brush.linearGradient(
                                    colors = listOf(lightMetallic, midMetallic, darkMetallic),
                                    start = Offset(cx - rx, cy - ry),
                                    end = Offset(cx + rx, cy + ry)
                                ),
                                topLeft = Offset(cx - rx, cy - ry),
                                size = Size(rx * 2f, ry * 2f)
                            )
                            // Inner engraved FameGram "F" stroke when face is wide enough
                            if (flip > 0.42f) {
                                val fStroke = (coinR * 0.18f).coerceAtLeast(1f)
                                drawLine(
                                    color = darkMetallic.copy(alpha = 0.85f),
                                    start = Offset(cx - rx * 0.28f, cy - ry * 0.42f),
                                    end = Offset(cx - rx * 0.28f, cy + ry * 0.42f),
                                    strokeWidth = fStroke,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = darkMetallic.copy(alpha = 0.85f),
                                    start = Offset(cx - rx * 0.28f, cy - ry * 0.42f),
                                    end = Offset(cx + rx * 0.34f, cy - ry * 0.42f),
                                    strokeWidth = fStroke,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = darkMetallic.copy(alpha = 0.85f),
                                    start = Offset(cx - rx * 0.28f, cy),
                                    end = Offset(cx + rx * 0.22f, cy),
                                    strokeWidth = fStroke,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// =================================================================================================
// UPLOADED ANIMATION 05 — LIVE ROLLING NUMBER COUNTERS & ENGAGEMENT CAPSULE
// (Reference: number_count_animation.mp4)
// Supports smooth retargeting without animation queues, increasing & decreasing values, tabular
// font metrics, optional growth delta chip, and static rendering in reduced-motion mode.
// =================================================================================================

@Composable
fun LiveRollingNumberCounter(
    value: Long,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    prefix: String = "",
    suffix: String = "",
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight = FontWeight.Bold,
    showGrowthDelta: Boolean = false
) {
    val runtime = LocalMotionRuntime.current
    val displayMode = com.example.core.NumberDisplayFormatter.currentMode
    var startValue by remember { mutableLongStateOf(value) }
    var targetValue by remember { mutableLongStateOf(value) }
    var activeDelta by remember { mutableLongStateOf(0L) }
    var flashPositive by remember { mutableStateOf<Boolean?>(null) }
    val progress = remember { Animatable(1f) }
    val deltaAlpha = remember { Animatable(0f) }
    val deltaOffsetY = remember { Animatable(0f) }

    LaunchedEffect(value, runtime.isReducedMotion) {
        if (value == targetValue) return@LaunchedEffect
        val prevDisplayed = (startValue + (targetValue - startValue) * progress.value.toDouble()).roundToLong()
        val delta = value - targetValue
        startValue = prevDisplayed
        targetValue = value
        activeDelta = delta
        flashPositive = delta > 0L

        if (runtime.isReducedMotion) {
            progress.snapTo(1f)
            deltaAlpha.snapTo(0f)
            deltaOffsetY.snapTo(0f)
            flashPositive = null
            return@LaunchedEffect
        }

        progress.snapTo(0f)
        deltaAlpha.snapTo(1f)
        deltaOffsetY.snapTo(6f)
        try {
            kotlinx.coroutines.coroutineScope {
                val rollJob = launch {
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = runtime.settings.scaleDurationMs(MotionTokens.LEVEL3_COUNTER_MS).coerceAtLeast(380),
                            easing = MotionTokens.SmoothDecelerateEasing
                        )
                    )
                }
                val driftJob = launch {
                    deltaOffsetY.animateTo(
                        targetValue = -16f,
                        animationSpec = tween(durationMillis = 1200, easing = MotionTokens.SmoothDecelerateEasing)
                    )
                }
                val fadeJob = launch {
                    kotlinx.coroutines.delay(950)
                    deltaAlpha.animateTo(0f, animationSpec = tween(420))
                }
                rollJob.join()
                driftJob.join()
                fadeJob.join()
            }
        } finally {
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                flashPositive = null
                deltaAlpha.snapTo(0f)
                deltaOffsetY.snapTo(0f)
            }
        }
    }

    val displayed = remember(startValue, targetValue, progress.value) {
        if (progress.value >= 0.999f) targetValue
        else (startValue + (targetValue - startValue) * progress.value.toDouble()).roundToLong()
    }
    val formatted = remember(displayed, compact, prefix, suffix, displayMode) {
        val core = if (compact) com.example.core.NumberDisplayFormatter.format(displayed, displayMode) else formatExactNumber(displayed)
        "$prefix$core$suffix"
    }
    val targetTint = when {
        !showGrowthDelta -> color
        flashPositive == true -> Color(0xFF10B981)
        flashPositive == false -> Color(0xFFF43F5E)
        else -> color
    }
    val animatedColor by animateColorAsState(
        targetValue = targetTint,
        animationSpec = tween(durationMillis = 260),
        label = "rolling_number_tint"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = formatted,
            style = style.copy(fontFeatureSettings = "tnum"),
            color = animatedColor,
            fontWeight = fontWeight,
            maxLines = 1
        )
        if (showGrowthDelta && activeDelta != 0L && deltaAlpha.value > 0.01f) {
            val isGain = activeDelta > 0L
            val deltaText = if (isGain) {
                "+${com.example.core.NumberDisplayFormatter.format(activeDelta, displayMode)}"
            } else {
                com.example.core.NumberDisplayFormatter.format(activeDelta, displayMode)
            }
            Text(
                text = deltaText,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = if (isGain) Color(0xFF10B981) else Color(0xFFF43F5E),
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer {
                        alpha = deltaAlpha.value
                        translationY = deltaOffsetY.value - 14.dp.toPx()
                    }
            )
        }
    }
}

/**
 * Signature floating coral-red Engagement Capsule with bottom speech-bubble pointer and vertical
 * rolling odometer numbers (directly inspired by number_count_animation.mp4).
 */
@Composable
fun EngagementCapsulePill(
    likesCount: Long,
    commentsCount: Long,
    followersOrSharesCount: Long,
    visible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 2 },
        exit = fadeOut(tween(220)) + slideOutVertically(tween(220)) { it / 2 },
        modifier = modifier
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFFF5733),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CapsuleMetricItem(Icons.Filled.Favorite, likesCount, runtime.isReducedMotion)
                    CapsuleMetricItem(Icons.Filled.ChatBubble, commentsCount, runtime.isReducedMotion)
                    CapsuleMetricItem(Icons.Filled.Person, followersOrSharesCount, runtime.isReducedMotion)
                }
            }
            // Speech-bubble pointer triangle underneath
            Canvas(modifier = Modifier.size(width = 14.dp, height = 7.dp)) {
                val tri = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width / 2f, size.height)
                    close()
                }
                drawPath(tri, color = Color(0xFFFF5733))
            }
        }
    }
}

@Composable
private fun CapsuleMetricItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Long,
    reducedMotion: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(15.dp)
        )
        if (reducedMotion) {
            Text(
                text = formatCompactCount(count),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
            )
        } else {
            AnimatedContent(
                targetState = count,
                transitionSpec = {
                    if (targetState >= initialState) {
                        (slideInVertically(tween(260)) { it } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically(tween(260)) { -it } + fadeOut(tween(180)))
                    } else {
                        (slideInVertically(tween(260)) { -it } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically(tween(260)) { it } + fadeOut(tween(180)))
                    }
                },
                label = "capsule_odometer"
            ) { value ->
                Text(
                    text = formatCompactCount(value),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}
