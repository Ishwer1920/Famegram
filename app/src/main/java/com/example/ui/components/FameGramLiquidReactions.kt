package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.ui.motion.LocalMotionRuntime
import com.example.ui.theme.AmplifyIceBlue
import com.example.ui.theme.AmplifyIceBlueDeep
import com.example.ui.theme.EchoViolet
import com.example.ui.theme.EchoVioletDeep
import com.example.ui.theme.LocalThemeMode
import com.example.ui.theme.SparkAmber
import com.example.ui.theme.SparkAmberGlow
import com.example.ui.theme.VaultSilver
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared optical obsidian sphere renderer recreating the approved glossy Black Liquid Glass
 * reaction medallions (Spark, Echo, Amplify, Vault) with top crescent specular reflection,
 * curved dark inner refraction tint, and crisp luminous hairline rim.
 */
private fun DrawScope.drawGlassReactionSphere(
    accent: Color,
    active: Boolean,
    burstProgress: Float,
    isDark: Boolean
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension / 2f - 1.dp.toPx()

    // Base translucent sphere fill
    drawCircle(
        brush = Brush.radialGradient(
            colors = if (isDark) {
                listOf(
                    accent.copy(alpha = if (active) 0.42f else 0.19f),
                    Color(0xFF141418).copy(alpha = if (active) 0.92f else 0.88f),
                    Color(0xFF030305).copy(alpha = 0.96f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.96f),
                    accent.copy(alpha = if (active) 0.28f else 0.12f),
                    Color(0xFFE2E8F0).copy(alpha = 0.82f)
                )
            },
            center = Offset(cx, cy + r * 0.15f),
            radius = r * 1.15f
        ),
        radius = r,
        center = Offset(cx, cy)
    )

    // Bottom internal caustic glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = if (active) 0.55f else 0.22f),
                Color.Transparent
            ),
            center = Offset(cx, cy + r * 0.62f),
            radius = r * 0.65f
        ),
        radius = r * 0.92f,
        center = Offset(cx, cy)
    )

    // Outer optical rim highlight
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) (if (active) 0.85f else 0.52f) else 0.98f),
                accent.copy(alpha = if (active) 0.65f else 0.28f),
                Color.White.copy(alpha = if (isDark) 0.20f else 0.6f),
                accent.copy(alpha = if (active) 0.48f else 0.18f)
            ),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        ),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = if (active) 1.35.dp.toPx() else 0.9.dp.toPx())
    )

    // Curved upper-left liquid glass specular crescent
    drawArc(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.68f else 0.95f),
                Color.White.copy(alpha = 0.0f)
            ),
            start = Offset(cx - r * 0.6f, cy - r * 0.85f),
            end = Offset(cx + r * 0.4f, cy - r * 0.15f)
        ),
        startAngle = 200f,
        sweepAngle = 105f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.78f, cy - r * 0.78f),
        size = Size(r * 1.56f, r * 1.56f),
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    )

    // Burst shockwave ring when tapped
    if (burstProgress in 0.01f..0.99f) {
        drawCircle(
            color = accent.copy(alpha = (1f - burstProgress) * 0.7f),
            radius = r * (1f + burstProgress * 0.58f),
            center = Offset(cx, cy),
            style = Stroke(width = (1f - burstProgress) * 2.2.dp.toPx())
        )
    }
}

/**
 * Signature Spark (Like) Liquid Glass control — golden amber lightning bolt inside an
 * optical sphere with spring feedback and miniature golden electrical burst on tap.
 */
@Composable
fun SparkReaction(
    active: Boolean,
    count: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sphereSize: Dp = 32.dp,
    showCount: Boolean = true,
    verticalLayout: Boolean = false,
    testTag: String? = null
) {
    val isDark = LocalThemeMode.current.isDark
    val runtime = LocalMotionRuntime.current
    val haptic = LocalHapticFeedback.current
    var burstTrigger by remember { mutableIntStateOf(0) }
    val burst = remember { Animatable(0f) }

    LaunchedEffect(burstTrigger) {
        if (burstTrigger > 0 && !runtime.isReducedMotion) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (active) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "spark_scale"
    )

    val clickAction = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (!active) burstTrigger += 1
        onClick()
    }

    val sphereContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(sphereSize)
                .scale(scale),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawGlassReactionSphere(
                    accent = SparkAmber,
                    active = active,
                    burstProgress = burst.value,
                    isDark = isDark
                )

                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.30f

                // Mini golden electrical spark rays on burst
                if (burst.value in 0.01f..0.95f) {
                    val alpha = (1f - burst.value)
                    for (i in 0 until 6) {
                        val angle = (i * 60.0 + 18.0) * PI / 180.0
                        val inner = r * (1.2f + burst.value * 0.55f)
                        val outer = r * (1.55f + burst.value * 0.85f)
                        drawLine(
                            color = SparkAmberGlow.copy(alpha = alpha),
                            start = Offset(cx + (cos(angle) * inner).toFloat(), cy + (sin(angle) * inner).toFloat()),
                            end = Offset(cx + (cos(angle) * outer).toFloat(), cy + (sin(angle) * outer).toFloat()),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Crisp golden amber lightning bolt
                val bolt = Path().apply {
                    moveTo(cx + r * 0.22f, cy - r * 1.08f)
                    lineTo(cx - r * 0.68f, cy + r * 0.14f)
                    lineTo(cx - r * 0.02f, cy + r * 0.14f)
                    lineTo(cx - r * 0.24f, cy + r * 1.12f)
                    lineTo(cx + r * 0.72f, cy - r * 0.16f)
                    lineTo(cx + r * 0.06f, cy - r * 0.16f)
                    close()
                }
                drawPath(
                    path = bolt,
                    brush = Brush.verticalGradient(
                        listOf(
                            if (active) Color(0xFFFFF3C4) else SparkAmberGlow,
                            SparkAmber
                        )
                    )
                )
            }
        }
    }

    val labelText = formatCompactCount(count)
    val baseMod = modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(50))
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = clickAction
        )
        .semantics { contentDescription = if (active) "Remove Spark ($labelText)" else "Spark ($labelText)" }
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)

    if (verticalLayout) {
        Column(
            modifier = baseMod.padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            sphereContent()
            if (showCount) {
                Text(
                    text = labelText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) SparkAmberGlow else Color.White,
                    maxLines = 1
                )
            }
        }
    } else {
        Column(
            modifier = baseMod.padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                sphereContent()
                if (showCount) {
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (active) SparkAmberGlow else MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = "Spark",
                fontSize = 9.5.sp,
                color = if (active) SparkAmberGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/**
 * Signature Echo (Comment) Liquid Glass control — soft violet concentric sound waves inside
 * optical dark glass with sound-ripple feedback.
 */
@Composable
fun EchoReaction(
    count: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sphereSize: Dp = 32.dp,
    showCount: Boolean = true,
    verticalLayout: Boolean = false,
    testTag: String? = null
) {
    val isDark = LocalThemeMode.current.isDark
    val runtime = LocalMotionRuntime.current
    val haptic = LocalHapticFeedback.current
    var rippleTrigger by remember { mutableIntStateOf(0) }
    val ripple = remember { Animatable(0f) }

    LaunchedEffect(rippleTrigger) {
        if (rippleTrigger > 0 && !runtime.isReducedMotion) {
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        }
    }

    val sphereContent: @Composable () -> Unit = {
        Box(modifier = Modifier.size(sphereSize), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawGlassReactionSphere(
                    accent = EchoViolet,
                    active = ripple.value in 0.01f..0.75f,
                    burstProgress = ripple.value,
                    isDark = isDark
                )

                val cx = size.width / 2f
                val cy = size.height / 2f
                val baseR = size.minDimension * 0.24f

                // Concentric sound wave arcs matching the approved reference icon
                listOf(0.55f to 0.95f, 0.98f to 0.80f, 1.40f to 0.58f).forEachIndexed { idx, (mult, alpha) ->
                    val pulseShift = if (ripple.value > 0f) sin(ripple.value * PI).toFloat() * (idx + 1) * 0.6.dp.toPx() else 0f
                    val arcR = baseR * mult + pulseShift
                    drawArc(
                        brush = Brush.verticalGradient(
                            listOf(
                                EchoViolet.copy(alpha = alpha),
                                EchoVioletDeep.copy(alpha = alpha * 0.72f)
                            )
                        ),
                        startAngle = -52f,
                        sweepAngle = 104f,
                        useCenter = false,
                        topLeft = Offset(cx - baseR * 0.58f - arcR * 0.52f, cy - arcR),
                        size = Size(arcR * 1.45f, arcR * 2f),
                        style = Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }

    val labelText = formatCompactCount(count)
    val baseMod = modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(50))
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                rippleTrigger += 1
                onClick()
            }
        )
        .semantics { contentDescription = "Echoes ($labelText)" }
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)

    if (verticalLayout) {
        Column(
            modifier = baseMod.padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            sphereContent()
            if (showCount) {
                Text(
                    text = labelText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    } else {
        Column(
            modifier = baseMod.padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                sphereContent()
                if (showCount) {
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = "Echo",
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/**
 * Signature Amplify (Share) Liquid Glass control — ice blue tilted orbital ring with glowing node.
 */
@Composable
fun AmplifyReaction(
    count: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sphereSize: Dp = 32.dp,
    showCount: Boolean = true,
    verticalLayout: Boolean = false,
    testTag: String? = null
) {
    val isDark = LocalThemeMode.current.isDark
    val runtime = LocalMotionRuntime.current
    val haptic = LocalHapticFeedback.current
    var pulseTrigger by remember { mutableIntStateOf(0) }
    val pulse = remember { Animatable(0f) }

    LaunchedEffect(pulseTrigger) {
        if (pulseTrigger > 0 && !runtime.isReducedMotion) {
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        }
    }

    val sphereContent: @Composable () -> Unit = {
        Box(modifier = Modifier.size(sphereSize), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawGlassReactionSphere(
                    accent = AmplifyIceBlue,
                    active = pulse.value in 0.01f..0.75f,
                    burstProgress = pulse.value,
                    isDark = isDark
                )

                val cx = size.width / 2f
                val cy = size.height / 2f
                val rx = size.minDimension * 0.36f
                val ry = size.minDimension * 0.145f

                rotate(degrees = -26f + pulse.value * 40f, pivot = Offset(cx, cy)) {
                    drawOval(
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.95f),
                                AmplifyIceBlue,
                                AmplifyIceBlueDeep.copy(alpha = 0.72f)
                            ),
                            start = Offset(cx - rx, cy - ry),
                            end = Offset(cx + rx, cy + ry)
                        ),
                        topLeft = Offset(cx - rx, cy - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Orbiting energy node
                    val nodeX = cx + rx * 0.86f
                    val nodeY = cy - ry * 0.32f
                    drawCircle(
                        color = Color.White,
                        radius = 2.0.dp.toPx(),
                        center = Offset(nodeX, nodeY)
                    )
                }
            }
        }
    }

    val labelText = formatCompactCount(count)
    val baseMod = modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(50))
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                pulseTrigger += 1
                onClick()
            }
        )
        .semantics { contentDescription = "Amplify ($labelText)" }
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)

    if (verticalLayout) {
        Column(
            modifier = baseMod.padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            sphereContent()
            if (showCount) {
                Text(
                    text = labelText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    } else {
        Column(
            modifier = baseMod.padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                sphereContent()
                if (showCount) {
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = "Amplify",
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/**
 * Signature Vault (Save) Liquid Glass control — crisp silver glass bookmark with locking spring.
 */
@Composable
fun VaultReaction(
    saved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sphereSize: Dp = 32.dp,
    useSphereBackdrop: Boolean = false,
    showLabel: Boolean = false,
    testTag: String? = null
) {
    val isDark = LocalThemeMode.current.isDark
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (saved) 1.1f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "vault_scale"
    )

    val visual: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(sphereSize)
                .scale(scale),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (useSphereBackdrop || saved) {
                    drawGlassReactionSphere(
                        accent = VaultSilver,
                        active = saved,
                        burstProgress = 0f,
                        isDark = isDark
                    )
                }
                val cx = size.width / 2f
                val cy = size.height / 2f
                val w = size.minDimension * 0.23f
                val h = size.minDimension * 0.30f

                val path = Path().apply {
                    moveTo(cx - w, cy - h + 2.dp.toPx())
                    quadraticTo(cx - w, cy - h, cx - w + 2.dp.toPx(), cy - h)
                    lineTo(cx + w - 2.dp.toPx(), cy - h)
                    quadraticTo(cx + w, cy - h, cx + w, cy - h + 2.dp.toPx())
                    lineTo(cx + w, cy + h)
                    lineTo(cx, cy + h * 0.44f)
                    lineTo(cx - w, cy + h)
                    close()
                }
                val strokeColor = if (isDark) VaultSilver else Color(0xFF1E293B)
                if (saved) {
                    drawPath(
                        path = path,
                        brush = Brush.verticalGradient(listOf(Color.White, VaultSilver))
                    )
                } else {
                    drawPath(
                        path = path,
                        color = strokeColor,
                        style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }

    val baseMod = modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(50))
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        )
        .semantics { contentDescription = if (saved) "Remove from Vault" else "Save to Vault" }
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)

    if (showLabel) {
        Column(
            modifier = baseMod.padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            visual()
            Text(
                text = if (saved) "Vaulted" else "Vault",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (saved) VaultSilver else Color.White,
                maxLines = 1
            )
        }
    } else {
        Box(modifier = baseMod, contentAlignment = Alignment.Center) {
            visual()
        }
    }
}

/**
 * Compact circular Flash avatar (52dp default) with animated optical silver glass ring
 * for active Flashes, subtle muted ring for viewed Flashes, or glossy '+' bubble for My Flash.
 */
@Composable
fun FlashAvatar(
    label: String,
    mediaKey: String?,
    initials: String,
    avatarColorHex: String = "#1F2937",
    isOwnSlot: Boolean = false,
    hasActiveFlash: Boolean = false,
    viewed: Boolean = false,
    size: Dp = 52.dp,
    onClick: () -> Unit,
    onAddClick: (() -> Unit)? = null,
    testTag: String? = null
) {
    val runtime = LocalMotionRuntime.current
    val isDark = LocalThemeMode.current.isDark
    val ringRotation = if (hasActiveFlash && !viewed && runtime.shouldRunContinuousAnimations) {
        val transition = rememberInfiniteTransition(label = "flash_ring")
        val deg by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "flash_ring_deg"
        )
        deg
    } else {
        0f
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(size + 8.dp)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            if (isOwnSlot && !hasActiveFlash) {
                // Approved reference My Flash glossy obsidian '+' button
                Box(
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFF22222A),
                                    Color(0xFF0A0A0D)
                                ),
                                center = Offset(size.value * 0.8f, size.value * 0.7f)
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.56f),
                                    Color.White.copy(alpha = 0.14f),
                                    Color.White.copy(alpha = 0.28f)
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create Flash",
                        tint = if (isDark) Color(0xFFF5F5F7) else Color(0xFF0F172A),
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                // Animated silver glass ring around Flash portrait
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = if (hasActiveFlash && !viewed) 1.7.dp.toPx() else 0.9.dp.toPx()
                    val r = this.size.minDimension / 2f - strokeW / 2f
                    if (hasActiveFlash && !viewed) {
                        rotate(ringRotation) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.92f),
                                        AmplifyIceBlue.copy(alpha = 0.72f),
                                        Color.White.copy(alpha = 0.22f),
                                        VaultSilver.copy(alpha = 0.85f),
                                        Color.White.copy(alpha = 0.92f)
                                    )
                                ),
                                radius = r,
                                style = Stroke(width = strokeW)
                            )
                        }
                    } else {
                        drawCircle(
                            color = Color.White.copy(alpha = if (viewed) 0.20f else 0.34f),
                            radius = r,
                            style = Stroke(width = strokeW)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(size - 6.dp)
                        .clip(CircleShape)
                ) {
                    CreatorAvatar(
                        initials = initials,
                        colorHex = avatarColorHex,
                        mediaKey = mediaKey,
                        size = size - 6.dp,
                        showStoryRing = false
                    )
                }
                if (isOwnSlot && onAddClick != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF141418))
                            .border(1.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                            .clickable(onClick = onAddClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Flash",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (hasActiveFlash && !viewed) FontWeight.Medium else FontWeight.Normal,
            color = if (hasActiveFlash && !viewed) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Reusable Dark Liquid Glass segmented control (used in Connections / Following switcher).
 */
@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segmented"
) {
    val isDark = LocalThemeMode.current.isDark
    val count = options.size.coerceAtLeast(1)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(if (isDark) Color(0xCC0D0D12) else Color(0xFFEFF2F7))
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.28f else 0.9f),
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.4f)
                    )
                ),
                shape = RoundedCornerShape(50)
            )
            .padding(4.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val segW = maxWidth / count
            val bubbleOffset by animateDpAsState(
                targetValue = segW * selectedIndex.coerceIn(0, count - 1),
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
                label = "segment_bubble_x"
            )
            Box(
                modifier = Modifier
                    .offset(x = bubbleOffset)
                    .width(segW)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(if (isDark) Color(0xFF1F1F26) else Color.White)
                    .border(
                        width = 0.85.dp,
                        color = Color.White.copy(alpha = if (isDark) 0.34f else 0.8f),
                        shape = RoundedCornerShape(50)
                    )
            )
            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { idx, label ->
                    val selected = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(idx) }
                            )
                            .testTag("${testTagPrefix}_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
