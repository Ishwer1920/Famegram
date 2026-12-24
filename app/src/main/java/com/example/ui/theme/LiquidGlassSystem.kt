package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.motion.GraphicsQualityMode
import com.example.ui.motion.LocalMotionRuntime
import com.example.ui.motion.MotionRuntimeState

/**
 * FameGram 5.5 — Adaptive Liquid Glass Design System.
 *
 * Recreates frosted translucent glassmorphism natively in Compose (soft internal specular reflection,
 * fine luminous bevel edge, subtle elevation depth, strict text legibility across all 4 themes)
 * without relying on expensive real-time backdrop blur everywhere or stretched raster backgrounds.
 *
 * Automatically adapts to Graphics & Motion runtime settings:
 * - ULTRA -> FULL_LIQUID (multi-stop specular sheen + inner bevel + soft depth shadow)
 * - BALANCED -> ADAPTIVE_FROSTED (crisp frosted translucency + single-pass specular highlight)
 * - BATTERY_SAVER / Reduced Motion / Glass Blur Disabled -> SOLID_FALLBACK (clean translucent/solid surface)
 */
enum class GlassVariant {
    NAVIGATION,
    FLOATING_ACTION,
    CARD,
    MODAL,
    BOTTOM_SHEET,
    MESSAGING,
    PREMIUM,
    SETTINGS,
    MEDIA_OVERLAY
}

enum class GlassRenderTier {
    FULL_LIQUID,
    ADAPTIVE_FROSTED,
    SOLID_FALLBACK
}

data class GlassMaterialSpec(
    val containerColor: Color,
    val topSheenBrush: Brush,
    val borderBrush: Brush,
    val borderWidth: Dp,
    val cornerRadius: Dp,
    val shadowElevation: Dp,
    val innerBevelColor: Color
)

object LiquidGlassTokens {

    fun resolveTier(runtime: MotionRuntimeState): GlassRenderTier {
        if (!runtime.settings.glassBlurEnabled ||
            runtime.isReducedMotion ||
            runtime.settings.qualityMode == GraphicsQualityMode.BATTERY_SAVER
        ) {
            return GlassRenderTier.SOLID_FALLBACK
        }
        return when (runtime.settings.qualityMode) {
            GraphicsQualityMode.ULTRA_EXPERIENCE -> GlassRenderTier.FULL_LIQUID
            GraphicsQualityMode.BALANCED -> GlassRenderTier.ADAPTIVE_FROSTED
            GraphicsQualityMode.BATTERY_SAVER -> GlassRenderTier.SOLID_FALLBACK
        }
    }

    fun resolveSpec(
        variant: GlassVariant,
        isDark: Boolean,
        tier: GlassRenderTier,
        accentColor: Color = Color(0xFF4F8BFF)
    ): GlassMaterialSpec {
        val isSolid = tier == GlassRenderTier.SOLID_FALLBACK
        val isFull = tier == GlassRenderTier.FULL_LIQUID

        val cornerRadius = when (variant) {
            GlassVariant.NAVIGATION -> 30.dp
            GlassVariant.FLOATING_ACTION -> 26.dp
            GlassVariant.CARD -> 22.dp
            GlassVariant.MODAL -> 28.dp
            GlassVariant.BOTTOM_SHEET -> 30.dp
            GlassVariant.MESSAGING -> 20.dp
            GlassVariant.PREMIUM -> 24.dp
            GlassVariant.SETTINGS -> 20.dp
            GlassVariant.MEDIA_OVERLAY -> 16.dp
        }

        val containerColor = when (variant) {
            GlassVariant.NAVIGATION -> if (isDark) {
                Color(0xFF0C0C11).copy(alpha = if (isSolid) 0.96f else 0.78f)
            } else {
                Color(0xFFFFFFFF).copy(alpha = if (isSolid) 0.98f else 0.78f)
            }
            GlassVariant.FLOATING_ACTION -> if (isDark) {
                Color(0xFF141419).copy(alpha = if (isSolid) 0.96f else 0.84f)
            } else {
                Color(0xFFFFFFFF).copy(alpha = if (isSolid) 0.98f else 0.84f)
            }
            GlassVariant.CARD -> if (isDark) {
                Color(0xFF0B0B10).copy(alpha = if (isSolid) 0.96f else 0.80f)
            } else {
                Color(0xFFFFFFFF).copy(alpha = if (isSolid) 0.98f else 0.78f)
            }
            GlassVariant.MODAL -> if (isDark) {
                Color(0xFF0E0E14).copy(alpha = if (isSolid) 0.98f else 0.90f)
            } else {
                Color(0xFFFCFDFE).copy(alpha = if (isSolid) 0.99f else 0.90f)
            }
            GlassVariant.BOTTOM_SHEET -> if (isDark) {
                Color(0xFF0E0E14).copy(alpha = if (isSolid) 0.98f else 0.90f)
            } else {
                Color(0xFFFFFFFF).copy(alpha = if (isSolid) 0.99f else 0.90f)
            }
            GlassVariant.MESSAGING -> if (isDark) {
                Color(0xFF141419).copy(alpha = if (isSolid) 0.95f else 0.82f)
            } else {
                Color(0xFFF8FAFE).copy(alpha = if (isSolid) 0.97f else 0.84f)
            }
            GlassVariant.PREMIUM -> if (isDark) {
                Color(0xFF121218).copy(alpha = if (isSolid) 0.96f else 0.84f)
            } else {
                Color(0xFFFFFDFF).copy(alpha = if (isSolid) 0.98f else 0.86f)
            }
            GlassVariant.SETTINGS -> if (isDark) {
                Color(0xFF0B0B10).copy(alpha = if (isSolid) 0.96f else 0.82f)
            } else {
                Color(0xFFFFFFFF).copy(alpha = if (isSolid) 0.98f else 0.84f)
            }
            GlassVariant.MEDIA_OVERLAY -> Color(0xFF050507).copy(alpha = if (isSolid) 0.80f else 0.56f)
        }

        val sheenAlphaTop = when {
            isSolid -> if (isDark) 0.04f else 0.16f
            variant == GlassVariant.MEDIA_OVERLAY -> 0.18f
            variant == GlassVariant.PREMIUM -> if (isDark) 0.24f else 0.78f
            isFull -> if (isDark) 0.22f else 0.86f
            else -> if (isDark) 0.14f else 0.68f
        }
        val sheenAlphaMid = sheenAlphaTop * 0.22f

        val topSheenBrush = if (variant == GlassVariant.PREMIUM) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = sheenAlphaTop),
                    PrismCyan.copy(alpha = if (isDark) 0.10f else 0.08f),
                    PrismRose.copy(alpha = if (isDark) 0.08f else 0.06f),
                    Color.Transparent
                ),
                start = Offset(0f, 0f),
                end = Offset(640f, 480f)
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = sheenAlphaTop),
                    Color.White.copy(alpha = sheenAlphaMid),
                    Color.Transparent
                )
            )
        }

        val borderBrush = when {
            variant == GlassVariant.MEDIA_OVERLAY -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.40f),
                    PrismCyan.copy(alpha = 0.24f),
                    PrismRose.copy(alpha = 0.20f),
                    Color.White.copy(alpha = 0.14f)
                )
            )
            !isDark && !isSolid -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    PrismCyan.copy(alpha = if (variant == GlassVariant.NAVIGATION || variant == GlassVariant.PREMIUM) 0.56f else 0.36f),
                    Color.White.copy(alpha = 0.92f),
                    PrismRose.copy(alpha = if (variant == GlassVariant.NAVIGATION || variant == GlassVariant.PREMIUM) 0.48f else 0.30f),
                    PrismAmber.copy(alpha = if (variant == GlassVariant.NAVIGATION || variant == GlassVariant.PREMIUM) 0.42f else 0.24f),
                    PrismViolet.copy(alpha = if (variant == GlassVariant.NAVIGATION || variant == GlassVariant.PREMIUM) 0.46f else 0.26f)
                ),
                start = Offset(0f, 0f),
                end = Offset(520f, 380f)
            )
            isDark && !isSolid -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.30f),
                    LiquidIceBlue.copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.08f),
                    LiquidSilver.copy(alpha = 0.14f)
                )
            )
            else -> Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.20f else 0.85f),
                    (if (isDark) Color.White else Color(0xFFCBD5E1)).copy(alpha = if (isDark) 0.08f else 0.35f)
                )
            )
        }

        val shadow = when {
            isSolid -> when (variant) {
                GlassVariant.NAVIGATION, GlassVariant.MODAL, GlassVariant.BOTTOM_SHEET -> 6.dp
                GlassVariant.MEDIA_OVERLAY -> 0.dp
                else -> 2.dp
            }
            variant == GlassVariant.NAVIGATION -> if (isDark) 14.dp else 14.dp
            variant == GlassVariant.MODAL || variant == GlassVariant.BOTTOM_SHEET -> 18.dp
            variant == GlassVariant.FLOATING_ACTION -> 12.dp
            variant == GlassVariant.MEDIA_OVERLAY -> 0.dp
            else -> if (isFull) 10.dp else 6.dp
        }

        return GlassMaterialSpec(
            containerColor = containerColor,
            topSheenBrush = topSheenBrush,
            borderBrush = borderBrush,
            borderWidth = when (variant) {
                GlassVariant.NAVIGATION, GlassVariant.MODAL, GlassVariant.FLOATING_ACTION -> 1.25.dp
                GlassVariant.PREMIUM -> 1.15.dp
                else -> 1.dp
            },
            cornerRadius = cornerRadius,
            shadowElevation = shadow,
            innerBevelColor = Color.White.copy(alpha = if (isDark) 0.12f else 0.78f)
        )
    }
}

/**
 * Sunlit ambient crystal prism backdrop so translucent white frosted glass cards
 * softly refract sky cyan, blush rose, champagne amber, and lavender hues.
 */
@Composable
fun CrystalPrismBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalThemeMode.current.isDark
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .drawWithContent {
                if (!isDark) {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(PrismCyan.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(w * 0.12f, h * 0.08f),
                            radius = w * 0.72f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(PrismRose.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(w * 0.90f, h * 0.18f),
                            radius = w * 0.65f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(PrismAmber.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(w * 0.80f, h * 0.78f),
                            radius = w * 0.70f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(PrismViolet.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(w * 0.14f, h * 0.84f),
                            radius = w * 0.68f
                        )
                    )
                }
                drawContent()
            },
        content = {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onBackground
            ) {
                content()
            }
        }
    )
}

/**
 * Reusable FameGram Liquid Glass container supporting all 9 GlassVariants with
 * adaptive rendering, double specular bevels, and rainbow prism edge dispersion.
 */
@Composable
fun LiquidGlassSurface(
    variant: GlassVariant,
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    prismEdge: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val runtime = LocalMotionRuntime.current
    val isDark = LocalThemeMode.current.isDark
    val tier = LiquidGlassTokens.resolveTier(runtime)
    val spec = LiquidGlassTokens.resolveSpec(variant, isDark, tier, accentColor)
    val resolvedShape = shape ?: RoundedCornerShape(spec.cornerRadius)
    val borderBrush = if (prismEdge) spec.borderBrush else Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (isDark) 0.25f else 0.88f),
            Color.White.copy(alpha = if (isDark) 0.08f else 0.25f)
        )
    )
    val resolvedContentColor = if (variant == GlassVariant.MEDIA_OVERLAY) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Surface(
        shape = resolvedShape,
        color = spec.containerColor,
        contentColor = resolvedContentColor,
        shadowElevation = spec.shadowElevation,
        modifier = modifier
            .clip(resolvedShape)
            .then(clickMod)
            .border(
                width = spec.borderWidth,
                brush = borderBrush,
                shape = resolvedShape
            )
    ) {
        Box(
            modifier = Modifier
                .background(spec.topSheenBrush)
                .drawWithContent {
                    drawContent()
                    if (tier != GlassRenderTier.SOLID_FALLBACK) {
                        val inset = 1.6.dp.toPx()
                        val cr = (spec.cornerRadius - 1.6.dp).coerceAtLeast(4.dp).toPx()
                        drawRoundRect(
                            color = spec.innerBevelColor,
                            topLeft = Offset(inset, inset),
                            size = Size(
                                (size.width - inset * 2f).coerceAtLeast(1f),
                                (size.height - inset * 2f).coerceAtLeast(1f)
                            ),
                            cornerRadius = CornerRadius(cr, cr),
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                    }
                }
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    variant: GlassVariant = GlassVariant.CARD,
    cornerRadius: Dp? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    prismEdge: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    LiquidGlassSurface(
        variant = variant,
        modifier = modifier,
        shape = cornerRadius?.let { RoundedCornerShape(it) },
        accentColor = accentColor,
        contentPadding = contentPadding,
        prismEdge = prismEdge,
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    variant: GlassVariant = GlassVariant.MEDIA_OVERLAY,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
    prismEdge: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    LiquidGlassSurface(
        variant = variant,
        shape = RoundedCornerShape(50),
        modifier = modifier,
        accentColor = accentColor,
        contentPadding = contentPadding,
        prismEdge = prismEdge,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
fun LiquidGlassSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
