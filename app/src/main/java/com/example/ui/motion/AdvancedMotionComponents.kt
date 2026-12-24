package com.example.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.formatCompactCount
import com.example.ui.components.SEARCH_LONG_PRESS_DURATION_MS
import com.example.ui.frames.AnimatedProfileAvatar
import com.example.ui.frames.FrameRenderMode
import com.example.ui.theme.BrandApertureMagenta
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandLiveRed
import com.example.ui.theme.BrandStarGold
import com.example.ui.theme.BrandVerifiedBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LocalThemeMode
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// =================================================================================================
// ANIMATION 01 — LIQUID GLASS NAVIGATION 2.0 (Floating Frosted Glass + Spring Sliding Indicator)
// Preserves all 5 exact FameGram destinations: Home, Explore/4s-Search, Create '+', Reels, Profile.
// Respects WindowInsets.navigationBars, adapts to light & dark themes, and never blurs icons/labels.
// =================================================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiquidGlassBottomNavBar(
    activeRoute: String,
    profileAvatarKey: String?,
    profileInitials: String,
    profileFrameId: String? = null,
    unreadNotifications: Int = 0,
    onSelectHome: () -> Unit,
    onSelectExplore: () -> Unit,
    onLongPressSearch4s: () -> Unit = onSelectExplore,
    onOpenCreateMenu: () -> Unit,
    onSelectReels: () -> Unit,
    onSelectProfile: () -> Unit,
    onLongPressProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val themeMode = LocalThemeMode.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDark = themeMode.isDark
    val cs = MaterialTheme.colorScheme

    var searchHoldProgress by remember { mutableFloatStateOf(0f) }

    val selectedIndex = when (activeRoute) {
        "home" -> 0
        "explore" -> 1
        "create" -> 2
        "reels" -> 3
        "profile" -> 4
        else -> 0
    }

    val activeTint = if (isDark) com.example.ui.theme.LiquidTextPrimary else cs.onSurface
    val inactiveTint = if (isDark) com.example.ui.theme.LiquidTextSecondary.copy(alpha = 0.78f) else cs.onSurface.copy(alpha = 0.62f)
    val accentTint = if (isDark) com.example.ui.theme.LiquidIceBlue else cs.primary
    val capsuleBg = if (isDark) Color(0xCC0B0B10) else Color(0xE0FFFFFF)
    val dropletBg = if (isDark) Color(0xE6141419) else Color(0xF5FFFFFF)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("flat_editorial_bottom_bar"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .shadow(
                    elevation = if (runtime.settings.qualityMode == GraphicsQualityMode.BATTERY_SAVER) 4.dp else 18.dp,
                    shape = RoundedCornerShape(32.dp),
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.78f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.85f else 0.22f)
                )
                .clip(RoundedCornerShape(32.dp))
                .background(capsuleBg)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.12f else 0.76f),
                            Color.White.copy(alpha = if (isDark) 0.02f else 0.14f),
                            Color.Transparent
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = if (isDark) {
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.36f),
                                com.example.ui.theme.LiquidIceBlue.copy(alpha = 0.18f),
                                Color.White.copy(alpha = 0.08f),
                                Color.White.copy(alpha = 0.24f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.96f), Color.Black.copy(alpha = 0.08f))
                        )
                    },
                    shape = RoundedCornerShape(32.dp)
                )
                .padding(horizontal = 5.dp, vertical = 5.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tabWidth = maxWidth / 5f
                val dropletX by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = if (runtime.isReducedMotion) tween(1) else MotionTokens.navIndicatorSpring(),
                    label = "liquid_nav_droplet_x"
                )

                // Raised optical liquid-glass droplet pill sliding behind the selected tab
                Box(
                    modifier = Modifier
                        .offset(x = dropletX)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(26.dp))
                        .background(dropletBg)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) 0.16f else 0.94f),
                                    com.example.ui.theme.LiquidIceBlue.copy(alpha = if (isDark) 0.06f else 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(
                            width = 0.9.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDark) 0.44f else 0.96f),
                                    Color.White.copy(alpha = if (isDark) 0.10f else 0.25f)
                                )
                            ),
                            shape = RoundedCornerShape(26.dp)
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Feed (Home)
                    val homeSelected = activeRoute == "home"
                    val homeScale by animateFloatAsState(
                        targetValue = if (homeSelected && !runtime.isReducedMotion) 1.09f else 1f,
                        animationSpec = MotionTokens.microSpring(),
                        label = "nav_home_scale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .clickable {
                                if (runtime.settings.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelectHome()
                            }
                            .testTag("nav_home"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box {
                            Icon(
                                imageVector = if (homeSelected) Icons.Rounded.Home else Icons.Outlined.Home,
                                contentDescription = "Home",
                                tint = if (homeSelected) activeTint else inactiveTint,
                                modifier = Modifier
                                    .size(25.dp)
                                    .scale(homeScale)
                            )
                            if (unreadNotifications > 0 && !homeSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (-1).dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFED4956))
                                )
                            }
                        }
                    }

                    // 2. Search / Explore (tap -> Explore; 4-second hold -> haptic + open & auto-focus search)
                    val exploreSelected = activeRoute == "explore"
                    val exploreScale by animateFloatAsState(
                        targetValue = if (exploreSelected && !runtime.isReducedMotion) 1.09f else 1f,
                        animationSpec = MotionTokens.microSpring(),
                        label = "nav_explore_scale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    var triggeredLongHold = false
                                    val holdJob = scope.launch {
                                        val stepMs = 50L
                                        var elapsed = 0L
                                        while (elapsed < SEARCH_LONG_PRESS_DURATION_MS) {
                                            delay(stepMs)
                                            elapsed += stepMs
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
                                        if (runtime.settings.hapticFeedbackEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onSelectExplore()
                                    }
                                }
                            }
                            .testTag("nav_explore"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (searchHoldProgress > 0f) {
                            Canvas(modifier = Modifier.size(38.dp)) {
                                drawArc(
                                    color = accentTint.copy(alpha = 0.22f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = accentTint,
                                    startAngle = -90f,
                                    sweepAngle = 360f * searchHoldProgress,
                                    useCenter = false,
                                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search and Explore. Hold for 4 seconds to focus search immediately",
                            tint = if (exploreSelected || searchHoldProgress > 0f) activeTint else inactiveTint,
                            modifier = Modifier
                                .size(24.dp)
                                .scale(exploreScale)
                        )
                    }

                    // 3. Create '+'
                    val createSelected = activeRoute == "create"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .clickable {
                                if (runtime.settings.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onOpenCreateMenu()
                            }
                            .testTag("nav_create_orb"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (createSelected) Icons.Rounded.AddBox else Icons.Outlined.AddBox,
                            contentDescription = "Create Post, Reel, Story or Live",
                            tint = if (createSelected) activeTint else inactiveTint,
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    // 4. Reels
                    val reelsSelected = activeRoute == "reels"
                    val reelsScale by animateFloatAsState(
                        targetValue = if (reelsSelected && !runtime.isReducedMotion) 1.09f else 1f,
                        animationSpec = MotionTokens.microSpring(),
                        label = "nav_reels_scale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .clickable {
                                if (runtime.settings.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelectReels()
                            }
                            .testTag("nav_reels"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (reelsSelected) Icons.Rounded.Movie else Icons.Outlined.Movie,
                            contentDescription = "Reels",
                            tint = if (reelsSelected) activeTint else inactiveTint,
                            modifier = Modifier
                                .size(24.dp)
                                .scale(reelsScale)
                        )
                    }

                    // 5. Active Profile Circular Avatar (tap -> Profile; long-press -> Account Switcher)
                    val profileSelected = activeRoute == "profile"
                    val profileScale by animateFloatAsState(
                        targetValue = if (profileSelected && !runtime.isReducedMotion) 1.08f else 1f,
                        animationSpec = MotionTokens.microSpring(),
                        label = "nav_profile_scale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .combinedClickable(
                                onClick = {
                                    if (runtime.settings.hapticFeedbackEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectProfile()
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPressProfile()
                                }
                            )
                            .testTag("nav_profile"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(31.dp)
                                .clip(CircleShape)
                                .then(
                                    if (profileSelected) {
                                        Modifier.border(1.5.dp, activeTint, CircleShape).padding(2.dp)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedProfileAvatar(
                                initials = profileInitials.ifBlank { "FG" },
                                mediaKey = profileAvatarKey,
                                size = if (profileSelected) 25.dp else 27.dp,
                                frameId = profileFrameId,
                                renderMode = if (profileSelected) FrameRenderMode.SIMPLIFIED else FrameRenderMode.STATIC,
                                modifier = Modifier.scale(profileScale)
                            )
                        }
                    }
                }
            }
        }
    }
}

// =================================================================================================
// ANIMATION 09 — DYNAMIC ACTIVITY CAPSULE (In-App Compact Batched Event Capsule)
// Respects system status bar insets, expands 250-400ms, displays 2.5s, collapses 200-300ms.
// =================================================================================================

@Composable
fun DynamicActivityCapsuleOverlay(
    event: ActivityCapsuleEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    LaunchedEffect(event?.id, event?.timestampMs) {
        if (event != null) {
            delay(2_800L)
            onDismiss()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = event != null,
            enter = fadeIn(tween(runtime.settings.scaleDurationMs(220))) +
                scaleIn(tween(runtime.settings.scaleDurationMs(280)), initialScale = 0.86f) +
                expandVertically(tween(runtime.settings.scaleDurationMs(280))),
            exit = fadeOut(tween(runtime.settings.scaleDurationMs(200))) +
                scaleOut(tween(runtime.settings.scaleDurationMs(220)), targetScale = 0.88f) +
                shrinkVertically(tween(runtime.settings.scaleDurationMs(220)))
        ) {
            event?.let { ev ->
                val (icon, accent) = when (ev.category) {
                    ActivityCapsuleCategory.ACHIEVEMENT -> Icons.Filled.EmojiEvents to BrandStarGold
                    ActivityCapsuleCategory.RANK_UP -> Icons.Filled.TrendingUp to Color(0xFF10B981)
                    ActivityCapsuleCategory.VIRAL -> Icons.Filled.LocalFireDepartment to Color(0xFFFF5733)
                    ActivityCapsuleCategory.PROMO_COMPLETE -> Icons.Filled.RocketLaunch to ElectricViolet
                    ActivityCapsuleCategory.COMMUNITY_GROWTH -> Icons.Filled.Groups to Color(0xFF06B6D4)
                    ActivityCapsuleCategory.REVENUE -> Icons.Filled.MonetizationOn to BrandGold
                    ActivityCapsuleCategory.FOLLOWERS -> Icons.Filled.PersonAdd to BrandCoral
                }
                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    color = Color(0xE614151C),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    shadowElevation = 12.dp,
                    modifier = Modifier.testTag("dynamic_activity_capsule")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = 0.22f),
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = ev.title,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ev.detail.isNotBlank()) {
                                Text(
                                    text = ev.detail,
                                    color = Color(0xFFC4C6D2),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (ev.deltaValue > 0L) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "+${formatCompactCount(ev.deltaValue)}${ev.suffixLabel}",
                                    color = accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =================================================================================================
// ANIMATION 04 — DOUBLE-TAP HEART BURST (300-700ms, never duplicates likes)
// =================================================================================================

@Composable
fun DoubleTapHeartBurstOverlay(
    triggerNonce: Int,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }

    LaunchedEffect(triggerNonce) {
        if (triggerNonce <= 0) {
            alpha.snapTo(0f)
            scale.snapTo(0f)
            offsetY.snapTo(0f)
            return@LaunchedEffect
        }
        try {
            if (runtime.isReducedMotion) {
                scale.snapTo(1f)
                offsetY.snapTo(0f)
                alpha.snapTo(0.95f)
                delay(280L)
                alpha.snapTo(0f)
                scale.snapTo(0f)
            } else {
                offsetY.snapTo(10f)
                alpha.snapTo(1f)
                scale.snapTo(0.35f)
                scale.animateTo(
                    targetValue = 1.2f,
                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
                )
                scale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
                )
                delay(140L)
                coroutineScope {
                    launch { offsetY.animateTo(-42f, tween(240, easing = FastOutSlowInEasing)) }
                    launch { scale.animateTo(1.32f, tween(240, easing = FastOutSlowInEasing)) }
                    launch { alpha.animateTo(0f, tween(240, easing = LinearEasing)) }
                }
            }
        } finally {
            withContext(kotlinx.coroutines.NonCancellable) {
                alpha.snapTo(0f)
                scale.snapTo(0f)
                offsetY.snapTo(0f)
            }
        }
    }

    if (alpha.value > 0.01f) {
        Box(
            modifier = modifier
                .size(116.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    translationY = offsetY.value
                    this.alpha = alpha.value.coerceIn(0f, 1f)
                },
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.30f
                val a = alpha.value.coerceIn(0f, 1f)

                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFD166).copy(alpha = a * 0.55f),
                            Color(0xFFF59E0B).copy(alpha = a * 0.22f),
                            Color.Transparent
                        ),
                        center = androidx.compose.ui.geometry.Offset(cx, cy),
                        radius = size.minDimension * 0.5f
                    ),
                    radius = size.minDimension * 0.5f,
                    center = androidx.compose.ui.geometry.Offset(cx, cy)
                )

                val bolt = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx + r * 0.22f, cy - r * 1.15f)
                    lineTo(cx - r * 0.72f, cy + r * 0.14f)
                    lineTo(cx - r * 0.02f, cy + r * 0.14f)
                    lineTo(cx - r * 0.25f, cy + r * 1.18f)
                    lineTo(cx + r * 0.75f, cy - r * 0.16f)
                    lineTo(cx + r * 0.06f, cy - r * 0.16f)
                    close()
                }
                drawPath(
                    path = bolt,
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFF8DC).copy(alpha = a),
                            Color(0xFFF59E0B).copy(alpha = a)
                        )
                    )
                )
            }
        }
    }
}

// =================================================================================================
// ANIMATION 05 & 12 — FOLLOW / JOIN BUTTON TRANSFORMATION (200-350ms, pending/joined/requested)
// =================================================================================================

@Composable
fun AnimatedActionPillButton(
    isActive: Boolean,
    activeLabel: String,
    inactiveLabel: String,
    isPending: Boolean = false,
    pendingLabel: String = "Request Sent",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme

    val bgColor by animateColorAsState(
        targetValue = when {
            isPending -> cs.surfaceVariant
            isActive -> cs.surfaceVariant
            else -> cs.primary
        },
        animationSpec = tween(runtime.settings.scaleDurationMs(MotionTokens.LEVEL1_MICRO_MS)),
        label = "action_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isPending -> cs.onSurfaceVariant
            isActive -> cs.onSurface
            else -> cs.onPrimary
        },
        animationSpec = tween(runtime.settings.scaleDurationMs(MotionTokens.LEVEL1_MICRO_MS)),
        label = "action_pill_fg"
    )

    val labelText = when {
        isPending -> pendingLabel
        isActive -> activeLabel
        else -> inactiveLabel
    }

    Surface(
        onClick = {
            if (runtime.settings.hapticFeedbackEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        },
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = if (isActive || isPending) BorderStroke(1.dp, cs.outlineVariant) else null,
        modifier = modifier.height(38.dp)
    ) {
        AnimatedContent(
            targetState = Triple(isActive, isPending, labelText),
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(150))
            },
            label = "action_pill_content"
        ) { (active, pending, text) ->
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (active && !pending) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = BrandEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = text,
                    color = contentColor,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// =================================================================================================
// ANIMATION 25 — BOOKMARK SNAP (150-250ms)
// =================================================================================================

@Composable
fun AnimatedBookmarkButton(
    isSaved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tintSaved: Color = MaterialTheme.colorScheme.primary,
    tintUnsaved: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val runtime = LocalMotionRuntime.current
    val haptic = LocalHapticFeedback.current
    val scale = remember { Animatable(1f) }

    LaunchedEffect(isSaved) {
        if (!runtime.isReducedMotion) {
            scale.animateTo(0.80f, tween(80))
            scale.animateTo(1.14f, spring(dampingRatio = 0.45f, stiffness = 520f))
            scale.animateTo(1f, tween(110))
        }
    }

    IconButton(
        onClick = {
            if (runtime.settings.hapticFeedbackEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        },
        modifier = modifier.size(48.dp)
    ) {
        Icon(
            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
            contentDescription = if (isSaved) "Remove bookmark" else "Save post",
            tint = if (isSaved) tintSaved else tintUnsaved,
            modifier = Modifier
                .size(23.dp)
                .scale(scale.value)
        )
    }
}

// =================================================================================================
// ANIMATION 10 — VERIFICATION REVEAL (Plays once on reveal, then stays crisp & static)
// =================================================================================================

@Composable
fun AnimatedVerificationBadge(
    playRevealOnce: Boolean = false,
    size: Dp = 18.dp,
    tint: Color = BrandVerifiedBlue,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val scale = remember { Animatable(if (playRevealOnce && !runtime.isReducedMotion) 0.2f else 1f) }

    LaunchedEffect(playRevealOnce) {
        if (playRevealOnce && !runtime.isReducedMotion) {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = 360f)
            )
        }
    }

    Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = "Verified creator",
        tint = tint,
        modifier = modifier
            .size(size)
            .scale(scale.value)
    )
}

// =================================================================================================
// ANIMATION 14 — LIVE POLL RESULTS BAR (400-700ms spring percentage expansion)
// =================================================================================================

@Composable
fun AnimatedPollResultBar(
    fraction: Float,
    isSelected: Boolean,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = if (runtime.isReducedMotion) tween(1) else tween(
            durationMillis = runtime.settings.scaleDurationMs(MotionTokens.LEVEL3_POLL_MS),
            easing = MotionTokens.SmoothDecelerateEasing
        ),
        label = "poll_bar_fill"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedFraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(if (isSelected) accentColor else accentColor.copy(alpha = 0.45f))
        )
    }
}

// =================================================================================================
// ANIMATION 17 — PRO AND MAX CARD SHIMMER (4-8s traveling reflection, pauses in Battery Saver)
// =================================================================================================

fun Modifier.premiumCardShimmer(
    shimmerColor: Color = Color.White,
    cycleDurationMs: Int = 5_600
): Modifier = composed {
    val runtime = LocalMotionRuntime.current
    if (!runtime.shouldRunContinuousAnimations || !runtime.settings.allowCardShimmer) {
        return@composed this
    }
    val inf = rememberInfiniteTransition(label = "premium_card_shimmer")
    val progress by inf.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    this.drawWithContent {
        drawContent()
        val x = size.width * progress
        val band = size.width * 0.34f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    shimmerColor.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                start = Offset(x - band, 0f),
                end = Offset(x + band, size.height)
            )
        )
    }
}

// =================================================================================================
// ANIMATION 18 — AI CREATOR TYPING INDICATOR (800-1200ms)
// =================================================================================================

@Composable
fun AiCreatorTypingIndicator(
    creatorName: String = "",
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val phase = if (runtime.shouldRunContinuousAnimations) {
        val inf = rememberInfiniteTransition(label = "ai_typing_dots")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(950, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "typing_phase"
        )
        p
    } else 0f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.testTag("ai_creator_typing_indicator")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            for (i in 0 until 3) {
                val lift = if (runtime.isReducedMotion) 0f else sin(phase - i * 0.85f) * 3.5f
                Box(
                    modifier = Modifier
                        .offset(y = (-lift).dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.78f))
                )
            }
            if (creatorName.isNotBlank()) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "$creatorName is typing…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// =================================================================================================
// ANIMATION 07 — POST PUBLISHING / MESSAGE LAUNCH INLINE INDICATOR
// =================================================================================================

@Composable
fun PostPublishProgressIndicator(
    progress: Float,
    isConfirmed: Boolean,
    label: String = "Publishing…",
    modifier: Modifier = Modifier
) {
    val animProgress by animateFloatAsState(
        targetValue = if (isConfirmed) 1f else progress.coerceIn(0.05f, 0.98f),
        animationSpec = tween(260),
        label = "publish_progress"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isConfirmed) Icons.Filled.Check else Icons.AutoMirrored.Filled.Send,
                contentDescription = null,
                tint = if (isConfirmed) BrandEmerald else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isConfirmed) "Published!" else label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(if (isConfirmed) BrandEmerald else MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

// =================================================================================================
// ANIMATION 08 — VIRAL MOMENT BANNER (Triggered strictly by authoritative game engine)
// =================================================================================================

@Composable
fun ViralMomentBanner(
    headline: String,
    viewsCount: Long,
    likesCount: Long,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val pulse = if (runtime.shouldRunContinuousAnimations) {
        val inf = rememberInfiniteTransition(label = "viral_flame")
        val p by inf.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
            label = "flame_scale"
        )
        p
    } else 1f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFF5733).copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color(0xFFFF5733).copy(alpha = 0.42f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("viral_moment_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = "Viral Moment",
                tint = Color(0xFFFF5733),
                modifier = Modifier
                    .size(26.dp)
                    .scale(pulse)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiveRollingNumberCounter(
                        value = viewsCount,
                        suffix = " views",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFF5733)
                    )
                    LiveRollingNumberCounter(
                        value = likesCount,
                        suffix = " likes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// =================================================================================================
// ANIMATION 16 — DAILY REWARD GIFT REVEAL & ANIMATION 24 — CAMPAIGN LAUNCH & ANIMATION 21 — CHAMPION
// =================================================================================================

@Composable
fun DailyRewardGiftRevealDialog(
    streakDays: Long,
    rewardText: String,
    onDismiss: () -> Unit
) {
    val runtime = LocalMotionRuntime.current
    val pop = remember { Animatable(if (runtime.isReducedMotion) 1f else 0.4f) }
    LaunchedEffect(Unit) {
        if (!runtime.isReducedMotion) {
            pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 340f))
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, BrandStarGold.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = BrandStarGold.copy(alpha = 0.18f),
                    modifier = Modifier
                        .size(72.dp)
                        .scale(pop.value)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = "Daily Reward",
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                Text(
                    text = "Day $streakDays Reward Unlocked!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = rewardText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Awesome", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CampaignLaunchConfirmationBanner(
    communityName: String,
    channelLabel: String,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val rocketOffset = remember { Animatable(if (runtime.isReducedMotion) 0f else 18f) }
    LaunchedEffect(visible) {
        if (visible && !runtime.isReducedMotion) {
            rocketOffset.snapTo(18f)
            rocketOffset.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 320f))
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)) + expandVertically(tween(260)),
        exit = fadeOut(tween(200)) + shrinkVertically(tween(200)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = BrandEmerald.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RocketLaunch,
                    contentDescription = "Campaign active",
                    tint = BrandEmerald,
                    modifier = Modifier
                        .size(22.dp)
                        .offset(y = rocketOffset.value.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Campaign Active • $channelLabel",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandEmerald
                    )
                    Text(
                        text = "Now promoting $communityName to eligible viewers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// =================================================================================================
// ANIMATION 20 — ANIMATED EMPTY STATE CARD (Static in Battery Saver & Reduced Motion)
// =================================================================================================

@Composable
fun AnimatedEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val floatY = if (runtime.shouldRunContinuousAnimations) {
        val inf = rememberInfiniteTransition(label = "empty_float")
        val y by inf.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(2_400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "empty_y"
        )
        y
    } else 0f

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier
                    .size(60.dp)
                    .offset(y = floatY.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
