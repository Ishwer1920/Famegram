package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmplifyIceBlue
import com.example.ui.theme.LocalThemeMode
import com.example.ui.theme.PrismCyan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Floating Black Liquid Glass 5-Tab Navigation Dock matching the approved reference:
 * Pulse (heartbeat waveform) | Discover (compass) | Create (circle +) | Motion (play) | Persona (silhouette)
 * with a curved optical glass selection bubble smoothly sliding between tabs.
 */
@Composable
fun FloatingPrismBottomDock(
    activeRoute: String,
    profileInitials: String,
    onSelectHome: () -> Unit,
    onOpenCreateMenu: () -> Unit,
    onSelectReels: () -> Unit,
    onSelectProfile: () -> Unit,
    onLongPressProfile: () -> Unit = onSelectProfile,
    onSelectExplore: () -> Unit,
    onLongPressSearch4s: () -> Unit = onSelectExplore,
    modifier: Modifier = Modifier
) {
    val isDark = LocalThemeMode.current.isDark
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var searchHoldProgress by remember { mutableFloatStateOf(0f) }

    val capsuleBg = if (isDark) Color(0xE0060608) else Color(0xE0FFFFFF)
    val activeTint = if (isDark) Color(0xFFF5F5F7) else Color(0xFF0F172A)
    val inactiveTint = if (isDark) Color(0xFF9CA3AF) else Color(0xFF475569)

    val selectedIndex = when (activeRoute) {
        "home", "pulse" -> 0
        "explore", "discover" -> 1
        "create" -> 2
        "reels", "motion" -> 3
        "profile", "persona" -> 4
        else -> 0
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("floating_prism_bottom_dock"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(34.dp),
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.85f else 0.18f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.90f else 0.22f)
                )
                .clip(RoundedCornerShape(34.dp))
                .background(capsuleBg)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.14f else 0.88f),
                            Color.White.copy(alpha = if (isDark) 0.02f else 0.18f),
                            Color.White.copy(alpha = if (isDark) 0.05f else 0.20f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = if (isDark) {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.44f),
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.26f)
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.98f),
                                PrismCyan.copy(alpha = 0.42f),
                                Color(0xFFF43F5E).copy(alpha = 0.34f),
                                Color(0xFFFBBF24).copy(alpha = 0.30f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(700f, 160f)
                        )
                    },
                    shape = RoundedCornerShape(34.dp)
                )
                .padding(horizontal = 5.dp, vertical = 5.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tabWidth = maxWidth / 5f
                val bubbleX by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "glass_selection_bubble_x"
                )

                // Optical curved Liquid Glass Selection Bubble
                GlassSelectionBubble(
                    modifier = Modifier
                        .offset(x = bubbleX)
                        .width(tabWidth)
                        .fillMaxHeight()
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Pulse — Heartbeat waveform icon
                    PrismDockTab(
                        label = "Pulse",
                        selected = selectedIndex == 0,
                        activeTint = activeTint,
                        inactiveTint = inactiveTint,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectHome()
                        },
                        testTag = "nav_home",
                        modifier = Modifier.weight(1f)
                    ) { tint, selected ->
                        PulseWaveformIcon(
                            tint = tint,
                            strokeWidthDp = if (selected) 2.1f else 1.7f,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // 2. Discover — Compass icon (preserves 4s hold gesture)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(28.dp))
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    var triggeredLongHold = false
                                    val holdJob = scope.launch {
                                        var elapsed = 0L
                                        while (elapsed < SEARCH_LONG_PRESS_DURATION_MS) {
                                            delay(50L)
                                            elapsed += 50L
                                            searchHoldProgress = if (elapsed >= 350L) {
                                                ((elapsed - 350L).toFloat() / (SEARCH_LONG_PRESS_DURATION_MS - 350L).toFloat())
                                                    .coerceIn(0f, 1f)
                                            } else {
                                                0f
                                            }
                                        }
                                        triggeredLongHold = true
                                        searchHoldProgress = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLongPressSearch4s()
                                    }
                                    val up = waitForUpOrCancellation()
                                    holdJob.cancel()
                                    searchHoldProgress = 0f
                                    if (!triggeredLongHold && up != null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectExplore()
                                    }
                                }
                            }
                            .semantics { contentDescription = "Discover" }
                            .testTag("nav_explore"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (searchHoldProgress > 0f) {
                            Canvas(modifier = Modifier.size(44.dp)) {
                                drawArc(
                                    color = AmplifyIceBlue,
                                    startAngle = -90f,
                                    sweepAngle = 360f * searchHoldProgress,
                                    useCenter = false,
                                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                        val discoverTint by animateColorAsState(
                            targetValue = if (selectedIndex == 1 || searchHoldProgress > 0f) activeTint else inactiveTint,
                            label = "dock_tint_discover"
                        )
                        val discoverScale by animateFloatAsState(
                            targetValue = if (selectedIndex == 1) 1.06f else 1f,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                            label = "dock_scale_discover"
                        )
                        Column(
                            modifier = Modifier.scale(discoverScale),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selectedIndex == 1) Icons.Rounded.Explore else Icons.Outlined.Explore,
                                contentDescription = "Discover",
                                tint = discoverTint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Discover",
                                fontSize = 10.sp,
                                fontWeight = if (selectedIndex == 1) FontWeight.Bold else FontWeight.Medium,
                                color = discoverTint,
                                maxLines = 1
                            )
                        }
                    }

                    // 3. Create — Circular plus icon
                    PrismDockTab(
                        label = "Create",
                        selected = selectedIndex == 2,
                        activeTint = activeTint,
                        inactiveTint = inactiveTint,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenCreateMenu()
                        },
                        testTag = "nav_create_orb",
                        modifier = Modifier.weight(1f)
                    ) { tint, selected ->
                        Icon(
                            imageVector = if (selected) Icons.Rounded.AddCircle else Icons.Outlined.AddCircleOutline,
                            contentDescription = "Create Moment, Motion, Flash or go On Air",
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // 4. Motion — Cinematic playback triangle icon
                    PrismDockTab(
                        label = "Motion",
                        selected = selectedIndex == 3,
                        activeTint = activeTint,
                        inactiveTint = inactiveTint,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectReels()
                        },
                        testTag = "nav_reels",
                        modifier = Modifier.weight(1f)
                    ) { tint, selected ->
                        Icon(
                            imageVector = if (selected) Icons.Rounded.PlayArrow else Icons.Outlined.PlayArrow,
                            contentDescription = "Motion",
                            tint = tint,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // 5. Persona — Person silhouette icon
                    PrismDockTab(
                        label = "Persona",
                        selected = selectedIndex == 4,
                        activeTint = activeTint,
                        inactiveTint = inactiveTint,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectProfile()
                        },
                        testTag = "nav_profile",
                        modifier = Modifier.weight(1f)
                    ) { tint, selected ->
                        Icon(
                            imageVector = if (selected) Icons.Rounded.Person else Icons.Outlined.PersonOutline,
                            contentDescription = "Persona",
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Curved optical Liquid Glass selection bubble gliding between dock destinations.
 */
@Composable
fun GlassSelectionBubble(modifier: Modifier = Modifier) {
    val isDark = LocalThemeMode.current.isDark
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(
                if (isDark) {
                    Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color(0xFF1A1A22).copy(alpha = 0.90f),
                            Color(0xFF0A0A0E).copy(alpha = 0.92f)
                        )
                    )
                } else {
                    Brush.radialGradient(
                        listOf(Color.White, Color(0xFFEAF2FF))
                    )
                }
            )
            .border(
                width = 1.1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.65f else 0.98f),
                        Color.White.copy(alpha = if (isDark) 0.14f else 0.30f),
                        Color.White.copy(alpha = if (isDark) 0.30f else 0.50f)
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
    )
}

/**
 * Custom crisp heartbeat waveform glyph representing Pulse.
 */
@Composable
fun PulseWaveformIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 1.9f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.06f, h * 0.54f)
            lineTo(w * 0.28f, h * 0.54f)
            lineTo(w * 0.39f, h * 0.18f)
            lineTo(w * 0.52f, h * 0.84f)
            lineTo(w * 0.63f, h * 0.42f)
            lineTo(w * 0.72f, h * 0.54f)
            lineTo(w * 0.94f, h * 0.54f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = strokeWidthDp.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun PrismDockTab(
    label: String,
    selected: Boolean,
    activeTint: Color,
    inactiveTint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    icon: @Composable (tint: Color, selected: Boolean) -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (selected) activeTint else inactiveTint,
        label = "dock_tint_$label"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "dock_scale_$label"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(28.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .semantics { contentDescription = label }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier.scale(scale),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            icon(tint, selected)
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = tint,
                maxLines = 1
            )
        }
    }
}
