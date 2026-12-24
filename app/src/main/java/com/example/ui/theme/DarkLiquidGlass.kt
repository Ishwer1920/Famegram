package com.example.ui.theme

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.motion.GraphicsQualityMode
import com.example.ui.motion.LocalMotionRuntime
import com.example.ui.motion.MotionRuntimeState

/**
 * FameGram Dark Liquid Glass — Optical Rendering Tiers with mandatory graceful fallback:
 * 1. [LIQUID_REFRACTION]: API 31+RenderEffect optical backdrop + layered specular bevel + light reflection sweep.
 * 2. [FROSTED_BLUR]: Dark translucent frosted glass + fine luminous top/rim edge + subtle depth shadow.
 * 3. [TRANSLUCENT_FALLBACK]: Performance-friendly translucent dark surface with clean hairline border.
 */
enum class DarkGlassTier {
    LIQUID_REFRACTION,
    FROSTED_BLUR,
    TRANSLUCENT_FALLBACK
}

@Immutable
object DarkLiquidGlassTokens {
    val Background = LiquidBlackBg
    val SecondaryBackground = LiquidBlackSecondary
    val ElevatedSurface = LiquidBlackElevated
    val PrimaryText = LiquidTextPrimary
    val SecondaryText = LiquidTextSecondary
    val IceBlue = LiquidIceBlue
    val Silver = LiquidSilver
    val HairlineBorder = LiquidGlassBorderSubtle
    val LuminousBorder = LiquidGlassBorderEdge
    val Separator = LiquidGlassSeparator

    fun resolveTier(runtime: MotionRuntimeState): DarkGlassTier {
        if (!runtime.settings.glassBlurEnabled ||
            runtime.isReducedMotion ||
            runtime.settings.qualityMode == GraphicsQualityMode.BATTERY_SAVER
        ) {
            return DarkGlassTier.TRANSLUCENT_FALLBACK
        }
        return if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            runtime.settings.qualityMode == GraphicsQualityMode.ULTRA_EXPERIENCE
        ) {
            DarkGlassTier.LIQUID_REFRACTION
        } else {
            DarkGlassTier.FROSTED_BLUR
        }
    }

    fun edgeBrush(isDark: Boolean = true, emphasized: Boolean = false): Brush {
        return if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (emphasized) 0.42f else 0.28f),
                    LiquidIceBlue.copy(alpha = if (emphasized) 0.22f else 0.12f),
                    Color.White.copy(alpha = if (emphasized) 0.10f else 0.06f),
                    Color.White.copy(alpha = if (emphasized) 0.22f else 0.14f)
                ),
                start = Offset(0f, 0f),
                end = Offset(520f, 420f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    PrismCyan.copy(alpha = 0.36f),
                    Color.White.copy(alpha = 0.86f)
                )
            )
        }
    }

    fun surfaceTint(elevated: Boolean = false, alpha: Float = 0.78f, isDark: Boolean = true): Color {
        return if (isDark) {
            val base = if (elevated) LiquidBlackElevated else LiquidBlackSecondary
            base.copy(alpha = alpha.coerceIn(0.45f, 0.98f))
        } else {
            Color.White.copy(alpha = alpha.coerceIn(0.74f, 0.98f))
        }
    }
}

/**
 * Hardware-accelerated frosted backdrop layer that degrades cleanly across API 24–36+
 * without blurring foreground text or icons.
 */
@Composable
fun FrostedBlurSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tintAlpha: Float = 0.74f,
    blurRadiusPx: Float = 26f,
    content: @Composable BoxScope.() -> Unit
) {
    val runtime = LocalMotionRuntime.current
    val isDark = LocalThemeMode.current.isDark
    val tier = DarkLiquidGlassTokens.resolveTier(runtime)
    val effectiveAlpha = if (tier == DarkGlassTier.TRANSLUCENT_FALLBACK) (tintAlpha + 0.14f).coerceAtMost(0.96f) else tintAlpha

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                color = DarkLiquidGlassTokens.surfaceTint(elevated = false, alpha = effectiveAlpha, isDark = isDark),
                shape = shape
            )
    ) {
        // Dedicated background optical glaze layer — blurred only on API 31+ ULTRA
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (tier == DarkGlassTier.LIQUID_REFRACTION && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.graphicsLayer {
                            renderEffect = RenderEffect.createBlurEffect(
                                blurRadiusPx,
                                blurRadiusPx,
                                Shader.TileMode.CLAMP
                            ).asComposeRenderEffect()
                        }
                    } else {
                        Modifier
                    }
                )
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.10f else 0.72f),
                            LiquidIceBlue.copy(alpha = if (isDark) 0.04f else 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

/**
 * Core Dark Liquid Glass optical container with translucent tinted body,
 * fine illuminated glass edge, subtle inner specular bevel, soft depth shadow,
 * and optional moving light reflection.
 */
@Composable
fun DarkLiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevated: Boolean = false,
    emphasizedEdge: Boolean = false,
    enableShimmer: Boolean = false,
    shadowElevation: Dp = 10.dp,
    tintAlpha: Float = 0.78f,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val runtime = LocalMotionRuntime.current
    val isDark = LocalThemeMode.current.isDark
    val tier = DarkLiquidGlassTokens.resolveTier(runtime)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !runtime.isReducedMotion) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "dark_glass_press"
    )

    val shimmerOffset = if (enableShimmer && runtime.shouldRunContinuousAnimations && tier != DarkGlassTier.TRANSLUCENT_FALLBACK) {
        val transition = rememberInfiniteTransition(label = "glass_reflection")
        val value by transition.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "glass_reflection_offset"
        )
        value
    } else {
        -2f
    }

    val containerAlpha = when (tier) {
        DarkGlassTier.LIQUID_REFRACTION -> tintAlpha
        DarkGlassTier.FROSTED_BLUR -> (tintAlpha + 0.05f).coerceAtMost(0.92f)
        DarkGlassTier.TRANSLUCENT_FALLBACK -> (tintAlpha + 0.14f).coerceAtMost(0.96f)
    }

    val borderBrush = DarkLiquidGlassTokens.edgeBrush(isDark = isDark, emphasized = emphasizedEdge)
    val resolvedShadow = if (tier == DarkGlassTier.TRANSLUCENT_FALLBACK) (shadowElevation * 0.35f) else shadowElevation

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .scale(pressScale)
            .then(
                if (resolvedShadow > 0.dp) {
                    Modifier.shadow(
                        elevation = resolvedShadow,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.72f else 0.16f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.78f else 0.20f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(
                color = DarkLiquidGlassTokens.surfaceTint(elevated = elevated, alpha = containerAlpha, isDark = isDark),
                shape = shape
            )
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) (if (tier == DarkGlassTier.LIQUID_REFRACTION) 0.12f else 0.08f) else 0.68f),
                        Color.White.copy(alpha = if (isDark) 0.02f else 0.12f),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = if (emphasizedEdge) 1.15.dp else 0.85.dp,
                brush = borderBrush,
                shape = shape
            )
            .drawWithContent {
                drawContent()
                if (tier != DarkGlassTier.TRANSLUCENT_FALLBACK) {
                    val inset = 1.2.dp.toPx()
                    val cr = 20.dp.toPx().coerceAtMost(size.minDimension / 2f)
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (isDark) 0.08f else 0.55f),
                        topLeft = Offset(inset, inset),
                        size = Size(
                            (size.width - inset * 2f).coerceAtLeast(1f),
                            (size.height - inset * 2f).coerceAtLeast(1f)
                        ),
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = 0.65.dp.toPx())
                    )
                }
                if (shimmerOffset > -1f) {
                    val startX = size.width * shimmerOffset
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isDark) 0.08f else 0.28f),
                                Color.Transparent
                            ),
                            start = Offset(startX - 90f, 0f),
                            end = Offset(startX + 90f, size.height)
                        )
                    )
                }
            }
            .then(clickMod)
            .padding(contentPadding),
        content = {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface
            ) {
                content()
            }
        }
    )
}

/**
 * Spring-reactive Dark Liquid Glass pill button with optional icon.
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    emphasized: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    testTag: String? = null
) {
    val isDark = LocalThemeMode.current.isDark
    val runtime = LocalMotionRuntime.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !runtime.isReducedMotion) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "glass_btn_scale"
    )

    val bg = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        emphasized -> accentColor.copy(alpha = if (isDark) 0.22f else 0.92f)
        isDark -> Color(0xCC18181F)
        else -> Color(0xE8FFFFFF)
    }
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        emphasized && !isDark -> Color.White
        emphasized && isDark -> LiquidTextPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor by animateColorAsState(
        targetValue = if (emphasized && enabled) accentColor.copy(alpha = 0.55f) else Color.White.copy(alpha = if (isDark) 0.22f else 0.65f),
        label = "glass_btn_border"
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .scale(scale)
            .clip(RoundedCornerShape(50))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.12f else 0.35f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Circular translucent glass icon button enforcing strict 48.dp minimum touch targets.
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null
) {
    val isDark = LocalThemeMode.current.isDark
    IconButton(
        onClick = onClick,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .clip(CircleShape)
                .background(
                    if (isDark) Color(0xBF141419) else Color(0xDBFFFFFF)
                )
                .border(
                    width = 0.9.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.32f else 0.92f),
                            Color.White.copy(alpha = if (isDark) 0.08f else 0.25f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Sleek Dark Liquid Glass search input bar.
 */
@Composable
fun GlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val isDark = LocalThemeMode.current.isDark
    DarkLiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(50),
        elevated = true,
        shadowElevation = 6.dp,
        tintAlpha = if (isDark) 0.84f else 0.88f,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Reusable Dark Liquid Glass modal bottom sheet respecting navigation bar insets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalThemeMode.current.isDark
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (isDark) Color(0xF20D0D12) else Color(0xF7FFFFFF),
        scrimColor = Color.Black.copy(alpha = 0.62f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                GlassThinSeparator()
            }
            content()
        }
    }
}

/**
 * Reusable Dark Liquid Glass dialog frame.
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    buttons: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        DarkLiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(28.dp),
            elevated = true,
            emphasizedEdge = true,
            shadowElevation = 24.dp,
            tintAlpha = 0.94f,
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                GlassThinSeparator()
                content()
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    content = buttons
                )
            }
        }
    }
}

/**
 * Razor-thin translucent glass separator for continuous feeds and grouped settings.
 */
@Composable
fun GlassThinSeparator(
    modifier: Modifier = Modifier
) {
    val isDark = LocalThemeMode.current.isDark
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.5.dp,
        color = if (isDark) LiquidGlassSeparator else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    )
}

/**
 * Alias wrapper exposing a standard `GlassNavigationDock` entry point matching the Dark Liquid Glass system.
 */
@Composable
fun GlassNavigationDock(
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
    com.example.ui.components.FloatingPrismBottomDock(
        activeRoute = activeRoute,
        profileInitials = profileInitials,
        onSelectHome = onSelectHome,
        onOpenCreateMenu = onOpenCreateMenu,
        onSelectReels = onSelectReels,
        onSelectProfile = onSelectProfile,
        onLongPressProfile = onLongPressProfile,
        onSelectExplore = onSelectExplore,
        onLongPressSearch4s = onLongPressSearch4s,
        modifier = modifier
    )
}
