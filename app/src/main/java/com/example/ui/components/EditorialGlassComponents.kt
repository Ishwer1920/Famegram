package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.os.Build
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.model.CreatorProfileSlot
import com.example.ui.theme.BentoCardSurface
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandLiveRed
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderDark
import com.example.ui.theme.GlassPanelDark
import com.example.ui.theme.GlassPanelElevated
import com.example.ui.theme.GlassPillDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SurgicalGlassBg
import com.example.ui.theme.VioletCyanGradient
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable translucent glass pill surface with crisp hairline border matching the editorial reference UI.
 */
@Composable
fun GlassPillSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(28.dp),
    containerColor: Color = GlassPanelDark,
    borderColor: Color = GlassBorderDark,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 8.dp,
        content = content
    )
}

/**
 * Circular translucent glass button (minimum 48.dp touch target for Android accessibility).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    size: Dp = 48.dp,
    active: Boolean = false,
    activeTint: Color = Color(0xFF101014),
    activeBackground: Color = Color(0xFFF5F4F0),
    inactiveTint: Color = Color.White,
    inactiveBackground: Color = GlassPanelElevated,
    badgeCount: Int = 0
) {
    val haptic = LocalHapticFeedback.current
    Box(modifier = modifier) {
        Surface(
            shape = CircleShape,
            color = if (active) activeBackground else inactiveBackground,
            border = BorderStroke(
                width = 1.dp,
                color = if (active) activeBackground else GlassBorderDark
            ),
            shadowElevation = if (active) 10.dp else 4.dp,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick?.let { longAction ->
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            longAction()
                        }
                    }
                )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (active) activeTint else inactiveTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (badgeCount > 0) {
            Surface(
                shape = CircleShape,
                color = BrandLiveRed,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
    }
}

/**
 * Cinematic Live status badge ("LIVE" pill) styled directly after the attached design reference.
 */
@Composable
fun LiveBadgePill(
    text: String = "LIVE",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = BrandLiveRed
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Text(
                text = text,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
    }
}

/**
 * Animated multi-bar audio waveform used in Voice & Video Calls and Voice Messages (matching reference UI).
 */
@Composable
fun LiveAudioWaveformIndicator(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = Color.White,
    barCount: Int = 9
) {
    val transition = rememberInfiniteTransition(label = "audio_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val weight = if (isActive) {
                val raw = sin(phase + i * 0.85f)
                0.28f + 0.72f * ((raw + 1f) / 2f)
            } else {
                0.22f
            }
            val barHeight = (6f + 22f * weight).dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor.copy(alpha = if (isActive) 0.92f else 0.35f))
            )
        }
    }
}

/**
 * Reference-inspired luminous circular Cred / Creator Score / Milestone Progress Ring Gauge
 * (styled directly after the "Your cred / 1,080 Points" circular arc card in the reference image).
 */
@Composable
fun CreatorCredCircularGauge(
    primaryValueText: String,
    primaryLabel: String,
    badgePillText: String,
    progress: Float,
    headline: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val targetProgress = progress.coerceIn(0.05f, 1f)
    val clampedProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "creator_cred_ring_progress"
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF141419),
        border = BorderStroke(1.dp, GlassBorderDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 15.dp.toPx()
                    val diameter = size.minDimension - strokePx
                    val topLeft = Offset(
                        (size.width - diameter) / 2f,
                        (size.height - diameter) / 2f
                    )
                    val arcSize = Size(diameter, diameter)

                    // Background track ring
                    drawArc(
                        color = Color(0xFF262630),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Luminous sand-gold to violet progress arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFF8B5CF6),
                                Color(0xFFE1749C),
                                Color(0xFFF5B762),
                                Color(0xFFFFE49E),
                                Color(0xFF8B5CF6)
                            )
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * clampedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Endpoint luminous dot
                    val angleRad = ((-90f + 360f * clampedProgress) * PI / 180.0)
                    val radius = diameter / 2f
                    val endX = size.width / 2f + (radius * cos(angleRad)).toFloat()
                    val endY = size.height / 2f + (radius * sin(angleRad)).toFloat()
                    drawCircle(
                        color = Color.White,
                        radius = 6.dp.toPx(),
                        center = Offset(endX, endY)
                    )
                }

                // Floating milestone target pill on upper-left of ring
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFF5F4F0),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 8.dp, y = 44.dp)
                ) {
                    Text(
                        text = badgePillText,
                        color = Color(0xFF141419),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = primaryValueText,
                        color = Color.White,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = primaryLabel,
                        color = Color(0xFF9C9AA6),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = headline,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = Color(0xFF9C9AA6),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}

/**
 * Staggered layered visual collage preview inspired by the "Posts / My stories" screen in the reference image.
 */
@Composable
fun StaggeredEditorialCollage(
    items: List<Pair<String, String>>, // mediaKey to label
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.size < 3) return
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(226.dp)
    ) {
        // Left back card
        Surface(
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, GlassBorderDark),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 4.dp, y = 16.dp)
                .rotate(-5f)
                .size(width = 122.dp, height = 164.dp)
                .clickable { onItemClick(0) }
        ) {
            Box {
                MediaArtwork(
                    mediaKey = items[0].first,
                    contentDescription = items[0].second,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA000000))))
                )
                Text(
                    text = items[0].second,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                )
            }
        }

        // Right back card
        Surface(
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, GlassBorderDark),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-4).dp, y = 14.dp)
                .rotate(5f)
                .size(width = 122.dp, height = 164.dp)
                .clickable { onItemClick(2) }
        ) {
            Box {
                MediaArtwork(
                    mediaKey = items[2].first,
                    contentDescription = items[2].second,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA000000))))
                )
                Text(
                    text = items[2].second,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                )
            }
        }

        // Hero centered foreground card
        Surface(
            shape = RoundedCornerShape(26.dp),
            shadowElevation = 14.dp,
            border = BorderStroke(1.2.dp, Color(0x38FFFFFF)),
            modifier = Modifier
                .align(Alignment.Center)
                .size(width = 156.dp, height = 204.dp)
                .clickable { onItemClick(1) }
        ) {
            Box {
                MediaArtwork(
                    mediaKey = items[1].first,
                    contentDescription = items[1].second,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Featured",
                        color = BrandAmber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = items[1].second,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Modern Creation Menu bottom sheet opened from the floating circular '+' orb.
 * Provides direct entry to all 6 creation modes:
 * Upload Image, Record Video, Create Reel, Create Story, Go Live, Schedule Post.
 */
enum class CreateMenuOption(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val testTagId: String
) {
    UPLOAD_IMAGE("New Post", "Multi-photo carousel, filters & edits", Icons.Default.CameraAlt, BrandAmber, "create_menu_image"),
    RECORD_VIDEO("Video Post", "Trim clip, cover frame & captions", Icons.Default.Videocam, Color(0xFF2563EB), "create_menu_video"),
    CREATE_REEL("Create Reel", "Vertical short video + audio & text", Icons.Default.Movie, BrandViolet, "create_menu_reel"),
    CREATE_STORY("24h Story", "Polls, Q&A stickers, countdown & links", Icons.Default.AutoAwesome, BrandEmerald, "create_menu_story"),
    GO_LIVE("Go Live", "Real CameraX stream, live chat & guests", Icons.Default.LiveTv, BrandLiveRed, "create_menu_live"),
    CREATE_COMMUNITY("Community", "Launch a fan hub & creator channel", Icons.Default.Groups, Color(0xFF06B6D4), "create_menu_community"),
    SCHEDULE_POST("Schedule Post", "Queue a drop on your real-world clock", Icons.Default.Schedule, BrandCoral, "create_menu_schedule")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernCreateMenuSheet(
    onDismiss: () -> Unit,
    onSelectOption: (CreateMenuOption) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xBC07080E))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            // Soft blurred ambient light orbs behind the frosted popup for a true liquid-glass feel
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(54.dp)
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-30).dp, y = (-60).dp)
                        .size(240.dp)
                        .clip(CircleShape)
                        .background(BrandViolet.copy(alpha = 0.28f))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 40.dp, y = (-120).dp)
                        .size(220.dp)
                        .clip(CircleShape)
                        .background(BrandCoral.copy(alpha = 0.24f))
                )
            }

            // Floating Frosted Glass Create Popup
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color(0xD9151722),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.08f),
                            BrandViolet.copy(alpha = 0.32f)
                        )
                    )
                ),
                shadowElevation = 24.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 18.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("create_glass_blur_popup")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "CREATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB5A9FF),
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.6.sp
                            )
                            Text(
                                text = "Share something new",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Create Menu",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    // 2-column frosted glass grid preserving all 7 creation options & testTags
                    val rows = CreateMenuOption.entries.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { option ->
                                Surface(
                                    onClick = {
                                        onDismiss()
                                        onSelectOption(option)
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (option == CreateMenuOption.GO_LIVE) {
                                        option.accent.copy(alpha = 0.18f)
                                    } else {
                                        Color.White.copy(alpha = 0.07f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (option == CreateMenuOption.GO_LIVE) {
                                            option.accent.copy(alpha = 0.52f)
                                        } else {
                                            Color.White.copy(alpha = 0.13f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(option.testTagId)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = option.accent.copy(alpha = 0.22f),
                                            border = BorderStroke(1.dp, option.accent.copy(alpha = 0.42f)),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = option.icon,
                                                    contentDescription = option.title,
                                                    tint = option.accent,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = option.title,
                                                color = Color.White,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = option.subtitle,
                                                color = Color(0xFFB4B6C7),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

const val SEARCH_LONG_PRESS_DURATION_MS = 4_000L

/**
 * Full-width flat editorial bottom navigation bar:
 * 1) Feed, 2) Search (tap -> Explore; continuous 4-second hold -> haptic + open & auto-focus search),
 * 3) Create '+' rounded square, 4) Reels (dedicated Reels destination),
 * 5) Active Profile Avatar (tap -> Profile; long-press -> haptic + Account Switcher).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FlatEditorialBottomBar(
    activeRoute: String,
    profileAvatarKey: String?,
    profileInitials: String,
    onSelectHome: () -> Unit,
    onSelectExplore: () -> Unit,
    onLongPressSearch4s: () -> Unit = onSelectExplore,
    onOpenCreateMenu: () -> Unit,
    onSelectReels: () -> Unit,
    onSelectProfile: () -> Unit,
    onLongPressProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val barSurface = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
    val hairlineColor = MaterialTheme.colorScheme.outlineVariant
    val activeTint = MaterialTheme.colorScheme.onSurface
    val inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = MaterialTheme.colorScheme.primary
    var searchHoldProgress by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barSurface)
            .navigationBarsPadding()
            .testTag("flat_editorial_bottom_bar")
    ) {
        HorizontalDivider(thickness = 1.dp, color = hairlineColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Feed (Home)
            val homeSelected = activeRoute == "home"
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSelectHome)
                    .testTag("nav_home"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (homeSelected) Icons.Rounded.AutoAwesome else Icons.Outlined.Explore,
                    contentDescription = "Feed",
                    tint = if (homeSelected) accentColor else inactiveTint,
                    modifier = Modifier.size(25.dp)
                )
            }

            // 2. Search / Explore (tap -> open Explore; continuous 4-second hold -> haptic + open & focus Search input)
            val exploreSelected = activeRoute == "explore"
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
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
                            color = accentColor.copy(alpha = 0.2f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * searchHoldProgress,
                            useCenter = false,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search and Explore. Hold for 4 seconds to focus search immediately",
                    tint = if (exploreSelected || searchHoldProgress > 0f) accentColor else inactiveTint,
                    modifier = Modifier.size(26.dp)
                )
            }

            // 3. Create '+' rounded-square icon inline
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenCreateMenu)
                    .testTag("nav_create_orb"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.8.dp, activeTint),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Create Post, Reel, Story, Go Live or Community",
                            tint = activeTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // 4. Reels (dedicated bottom destination — Messages lives on Page 3 of Home Feed & top-right header)
            val reelsSelected = activeRoute == "reels"
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSelectReels)
                    .testTag("nav_reels"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (reelsSelected) Icons.Rounded.Movie else Icons.Outlined.Movie,
                    contentDescription = "Reels",
                    tint = if (reelsSelected) accentColor else inactiveTint,
                    modifier = Modifier.size(25.dp)
                )
            }

            // 5. Active Profile Avatar (tap -> Profile; long press -> haptic + Account Switcher)
            val profileSelected = activeRoute == "profile"
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = onSelectProfile,
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPressProfile()
                        }
                    )
                    .testTag("nav_profile"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (profileSelected) 2.dp else 1.dp,
                        color = if (profileSelected) MaterialTheme.colorScheme.primary else hairlineColor
                    ),
                    modifier = Modifier.size(31.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(1.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CreatorAvatar(
                            initials = profileInitials.ifBlank { "FG" },
                            mediaKey = profileAvatarKey,
                            size = 27.dp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating translucent circular bottom navigation cluster directly inspired by the attached UI reference.
 * Respects WindowInsets.navigationBars cleanly with generous 48.dp+ touch targets.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingEditorialBottomDock(
    items: List<Triple<String, ImageVector, Boolean>>, // route, icon, selected
    onSelectRoute: (String) -> Unit,
    onOpenCreateMenu: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPressProfile: (() -> Unit)? = null,
    profileAvatarKey: String? = null,
    profileInitials: String = ""
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassPillSurface(
            shape = RoundedCornerShape(34.dp),
            containerColor = SurgicalGlassBg,
            borderColor = Color.White.copy(alpha = 0.18f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, (route, icon, selected) ->
                    if (idx == 2) {
                        // Central luminous Create '+' circular button styled with the FameGram logo sunset gradient
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .shadow(14.dp, CircleShape, ambientColor = BrandCoral, spotColor = BrandGold)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.CreateOrbGradient)
                                .clickable(onClick = onOpenCreateMenu)
                                .testTag("nav_create_orb"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Open Create Studio Menu",
                                tint = Color.White,
                                modifier = Modifier.size(27.dp)
                            )
                        }
                    }
                    if (route == "profile" && (profileInitials.isNotBlank() || !profileAvatarKey.isNullOrBlank())) {
                        Surface(
                            shape = CircleShape,
                            color = if (selected) Color(0xFFF8F6FC) else Color(0x16FFFFFF),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) BrandCoral else GlassBorderDark
                            ),
                            shadowElevation = if (selected) 10.dp else 4.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = { onSelectRoute(route) },
                                    onLongClick = onLongPressProfile?.let { longAction ->
                                        {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            longAction()
                                        }
                                    }
                                )
                                .testTag("nav_$route")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CreatorAvatar(
                                    initials = profileInitials.ifBlank { "FG" },
                                    mediaKey = profileAvatarKey,
                                    size = 34.dp
                                )
                            }
                        }
                    } else {
                        GlassCircleButton(
                            icon = icon,
                            contentDescription = route.replaceFirstChar { it.uppercase() },
                            onClick = { onSelectRoute(route) },
                            onLongClick = if (route == "profile") onLongPressProfile else null,
                            size = 48.dp,
                            active = selected,
                            activeBackground = Color(0xFFF8F6FC),
                            activeTint = Color(0xFF12111D),
                            inactiveBackground = Color(0x16FFFFFF),
                            inactiveTint = Color(0xFFC9C5DD),
                            modifier = Modifier.testTag("nav_$route")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Instagram-style multi-account switcher modal sheet opened by long-pressing the bottom dock Profile tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSwitcherBottomSheet(
    profiles: List<CreatorProfileSlot>,
    activeProfileId: String,
    onSelectProfile: (String) -> Unit,
    onAddAccount: () -> Unit,
    onManageAccounts: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Switch Creator Account",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Long-press the profile icon anytime to switch between accounts under your login.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((profiles.size.coerceIn(1, 5) * 68).dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(profiles, key = { it.id }) { slot ->
                    val isActive = slot.id == activeProfileId
                    val initials = slot.displayName
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifBlank { slot.username.take(2).uppercase() }
                    Surface(
                        onClick = {
                            if (!isActive) {
                                onSelectProfile(slot.id)
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CreatorAvatar(
                                initials = initials,
                                mediaKey = slot.avatarPreset.ifBlank { null },
                                size = 42.dp,
                                showStoryRing = isActive
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = slot.displayName.ifBlank { slot.username },
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (slot.verifiedBadge) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified",
                                            tint = Color(0xFF3897F0),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "@${slot.username} • ${formatCompactCount(slot.followerCount)} followers",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Active account",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onManageAccounts()
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Manage")
                }
                Button(
                    onClick = {
                        onDismiss()
                        onAddAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Account")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * 2026 OLED Bento-Grid Stat Tile with 1.dp hairline border and tabular typography.
 */
@Composable
fun BentoStatTile(
    label: String,
    value: String,
    accent: Color = NeonCyan,
    subtitle: String = "",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = BentoCardSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFA6A3BD),
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9CA3AF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Smooth gradient Creator Growth Sparkline Chart for the Bento Analytics dashboard.
 */
@Composable
fun CreatorGrowthSparkline(
    points: List<Long>,
    modifier: Modifier = Modifier
) {
    val safePoints = if (points.size >= 2) points else listOf(0L, points.firstOrNull() ?: 10L)
    Canvas(modifier = modifier) {
        val maxVal = (safePoints.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()
        val minVal = (safePoints.minOrNull() ?: 0L).toFloat()
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val stepX = size.width / (safePoints.size - 1).coerceAtLeast(1)

        val path = androidx.compose.ui.graphics.Path()
        safePoints.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normY = (value - minVal) / range
            val y = size.height - (normY * (size.height * 0.78f)) - (size.height * 0.11f)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            brush = VioletCyanGradient,
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Compact viewer / engagement pill (e.g. "2 ✋", "37 👁") matching the live stream bottom bar in the reference image.
 */
@Composable
fun GlassMetricPill(
    icon: ImageVector,
    count: Long,
    contentDescription: String,
    onClick: (() -> Unit)? = null,
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = RoundedCornerShape(24.dp),
        color = Color(0xB818181F),
        border = BorderStroke(1.dp, GlassBorderDark),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = formatCompactCount(count),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
