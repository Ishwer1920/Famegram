package com.example.ui.frames

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.resolvePresetDrawable
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.SubscriptionTier
import com.example.model.PlayerProfile
import com.example.ui.components.MediaArtwork
import com.example.ui.motion.LocalMotionRuntime
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.parseHexColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Entitlement tier required to EQUIP a profile frame.
 * NOTE: Entitlements control who can EQUIP a frame; ALL users (including Free) can VIEW equipped frames on profiles.
 */
enum class ProfileFrameTier(val badgeLabel: String) {
    PRO("PRO"),
    MAX("MAX")
}

enum class FrameRenderMode {
    FULL,       // Large avatars (Profile header, Frame Studio, Public Profile)
    SIMPLIFIED, // Medium avatars (Feed headers, Stories, Leaderboards, Community detail)
    STATIC      // Dense lists, Battery Saver, Reduced Motion, or off-screen fallback
}

@Immutable
data class ProfileFrameSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val requiredTier: ProfileFrameTier,
    val cycleDurationMs: Int,
    val palette: List<Color>,
    val accentGlow: Color,
    val hasOrbitParticles: Boolean = false,
    val hasSparkles: Boolean = false,
    val hasCrownEmblem: Boolean = false,
    val hasCircuitSegments: Boolean = false
)

/**
 * Complete 12-Frame Premium Animated Profile Frame Registry:
 * - PRO unlocks exactly 3 frames: Aurora Flow, Solar Pulse, Ocean Flow.
 * - MAX unlocks all 12 frames (the 3 Pro frames + 9 Max-exclusive frames).
 */
object ProfileFrameRegistry {

    const val FRAME_AURORA_FLOW = "aurora_flow"
    const val FRAME_SOLAR_PULSE = "solar_pulse"
    const val FRAME_OCEAN_FLOW = "ocean_flow"
    const val FRAME_ROYAL_GOLD = "royal_gold"
    const val FRAME_GALAXY_ORBIT = "galaxy_orbit"
    const val FRAME_DIAMOND_FROST = "diamond_frost"
    const val FRAME_CRIMSON_FLAME = "crimson_flame"
    const val FRAME_CYBER_CIRCUIT = "cyber_circuit"
    const val FRAME_ECLIPSE = "eclipse"
    const val FRAME_PRISM = "prism"
    const val FRAME_CELESTIAL = "celestial"
    const val FRAME_INFINITY_CROWN = "infinity_crown"

    val proFrames: List<ProfileFrameSpec> = listOf(
        ProfileFrameSpec(
            id = FRAME_AURORA_FLOW,
            name = "Aurora Flow",
            subtitle = "Purple, mint & soft pink traveling gradient",
            requiredTier = ProfileFrameTier.PRO,
            cycleDurationMs = 6_000,
            palette = listOf(Color(0xFF9B5DE5), Color(0xFF43E8B5), Color(0xFFFF8FAB), Color(0xFF9B5DE5)),
            accentGlow = Color(0xFF8B5CF6)
        ),
        ProfileFrameSpec(
            id = FRAME_SOLAR_PULSE,
            name = "Solar Pulse",
            subtitle = "Warm coral-orange & champagne gold breathing glow",
            requiredTier = ProfileFrameTier.PRO,
            cycleDurationMs = 2_600,
            palette = listOf(Color(0xFFFF5733), Color(0xFFF5D08A), Color(0xFFFF8C61), Color(0xFFFF5733)),
            accentGlow = Color(0xFFFF7052)
        ),
        ProfileFrameSpec(
            id = FRAME_OCEAN_FLOW,
            name = "Ocean Flow",
            subtitle = "Deep blue & cyan fluid wave highlights",
            requiredTier = ProfileFrameTier.PRO,
            cycleDurationMs = 5_000,
            palette = listOf(Color(0xFF0B3D91), Color(0xFF06B6D4), Color(0xFF67E8F9), Color(0xFF0B3D91)),
            accentGlow = Color(0xFF06B6D4)
        )
    )

    val maxExclusiveFrames: List<ProfileFrameSpec> = listOf(
        ProfileFrameSpec(
            id = FRAME_ROYAL_GOLD,
            name = "Royal Gold",
            subtitle = "Metallic champagne gold with traveling shimmer",
            requiredTier = ProfileFrameTier.MAX,
            cycleDurationMs = 5_000,
            palette = listOf(Color(0xFFB8860B), Color(0xFFFFE5A3), Color(0xFFD4AF37), Color(0xFFFFF4D1), Color(0xFFB8860B)),
            accentGlow = Color(0xFFF5D08A)
        ),
        ProfileFrameSpec(
            id = FRAME_GALAXY_ORBIT,
            name = "Galaxy Orbit",
            subtitle = "Midnight blue & violet with orbiting stars",
            requiredTier = ProfileFrameTier.MAX,
            cycleDurationMs = 6_500,
            palette = listOf(Color(0xFF1E1B4B), Color(0xFF6D28D9), Color(0xFFA78BFA), Color(0xFF312E81), Color(0xFF1E1B4B)),
            accentGlow = Color(0xFF8B5CF6),
            hasOrbitParticles = true
        ),
        ProfileFrameSpec(
            id = FRAME_DIAMOND_FROST,
            name = "Diamond Frost",
            subtitle = "Ice blue, silver & white crystal sparkles",
            requiredTier = ProfileFrameTier.MAX,
            cycleDurationMs = 5_000,
            palette = listOf(Color(0xFF93C5FD), Color(0xFFFFFFFF), Color(0xFFCBD5E1), Color(0xFFE0F2FE), Color(0xFF93C5FD)),
            accentGlow = Color(0xFFBAE6FD),
            hasSparkles = true
        ),
        ProfileFrameSpec(
            id = FRAME_CRIMSON_FLAME,
            name = "Crimson Flame",
            subtitle = "Deep red & orange embers in fluid motion",
            requiredTier = ProfileFrameTier.MAX,
            cycleDurationMs = 4_000,
            palette = listOf(Color(0xFF991B1B), Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFFBBF24), Color(0xFF991B1B)),
            accentGlow = Color(0xFFEF4444),
            hasOrbitParticles = true
        ),
        ProfileFrameSpec(
            id = FRAME_CYBER_CIRCUIT,
            name = "Cyber Circuit",
            subtitle = "Thin cyan tech ring with traveling circuit pulses",
            requiredTier = ProfileFrameTier.MAX,
            cycleDurationMs = 4_000,
            palette = listOf(Color(0xFF0E7490), Color(0xFF22D3EE), Color(0xFFA5F3FC), Color(0xFF0284C7), Color(0xFF0E7490)),
            accentGlow = Color(0xFF22D3EE),
            hasCircuitSegments = true
        ),
        ProfileFrameSpec(
            id = FRAME_ECLIPSE,
            name = "Eclipse",
            subtitle = "Dark metallic ring with golden eclipse halo",
            requiredTier = ProfileFrameTier.MAX,
            cycleDurationMs = 6_000,
            palette = listOf(Color(0xFF18181B), Color(0xFF27272A), Color(0xFFF5D08A), Color(0xFFD97706), Color(0xFF18181B)),
            accentGlow = Color(0xFFF5D08A)
        ),
        ProfileFrameSpec(
            id = FRAME_PRISM,
            name = "Prism",
            subtitle = "Smooth holographic glass iridescence",
            requiredTier = ProfileFrameTier.MAX,
            cycleDurationMs = 7_000,
            palette = listOf(
                Color(0xFF93C5FD),
                Color(0xFFC4B5FD),
                Color(0xFFF9A8D4),
                Color(0xFFFDE68A),
                Color(0xFF6EE7B7),
                Color(0xFF93C5FD)
            ),
            accentGlow = Color(0xFFC4B5FD)
        ),
        ProfileFrameSpec(
            id = FRAME_CELESTIAL,
            name = "Celestial",
            subtitle = "Silver & lavender with soft star twinkles",
            requiredTier = ProfileFrameTier.MAX,
            cycleDurationMs = 6_500,
            palette = listOf(Color(0xFFE2E8F0), Color(0xFFC4B5FD), Color(0xFF94A3B8), Color(0xFFEDE9FE), Color(0xFFE2E8F0)),
            accentGlow = Color(0xFFC4B5FD),
            hasSparkles = true
        ),
        ProfileFrameSpec(
            id = FRAME_INFINITY_CROWN,
            name = "Infinity Crown",
            subtitle = "Signature gold & violet ring with crown emblem",
            requiredTier = ProfileFrameTier.MAX,
            cycleDurationMs = 6_000,
            palette = listOf(Color(0xFFD4AF37), Color(0xFFFFECAD), Color(0xFF7C3AED), Color(0xFFA78BFA), Color(0xFFD4AF37)),
            accentGlow = Color(0xFFF5D08A),
            hasSparkles = true,
            hasCrownEmblem = true
        )
    )

    val allFrames: List<ProfileFrameSpec> = proFrames + maxExclusiveFrames

    val maxCustomTintPresets: List<Pair<String, String>> = listOf(
        "" to "Original",
        "#F5D08A" to "Champagne",
        "#FF5733" to "Coral",
        "#7C3AED" to "Royal Violet",
        "#06B6D4" to "Glacier Cyan",
        "#EC4899" to "Rose Glass",
        "#10B981" to "Emerald"
    )

    fun findById(id: String?): ProfileFrameSpec? {
        if (id.isNullOrBlank()) return null
        return allFrames.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }
    }
}

/**
 * Authoritative Subscription Entitlement Manager for Premium Profile Frames.
 * Integrates strictly with [QuotaAndLoyaltyEngine.resolveActiveTier].
 */
object ProfileFrameEntitlementManager {

    fun unlockedFramesForTier(tier: SubscriptionTier): List<ProfileFrameSpec> = when (tier) {
        SubscriptionTier.FREE, SubscriptionTier.BASIC -> emptyList()
        SubscriptionTier.PRO -> ProfileFrameRegistry.proFrames
        SubscriptionTier.MAX -> ProfileFrameRegistry.allFrames
    }

    fun canEquipFrame(tier: SubscriptionTier, frameId: String?): Boolean {
        if (frameId.isNullOrBlank()) return true // Removing frame / default static is always allowed
        val spec = ProfileFrameRegistry.findById(frameId) ?: return false
        return when (tier) {
            SubscriptionTier.FREE, SubscriptionTier.BASIC -> false
            SubscriptionTier.PRO -> spec.requiredTier == ProfileFrameTier.PRO
            SubscriptionTier.MAX -> true
        }
    }

    fun canEquipFrame(profile: PlayerProfile, frameId: String?): Boolean =
        canEquipFrame(QuotaAndLoyaltyEngine.resolveActiveTier(profile), frameId)

    fun canUseMaxCustomizations(tier: SubscriptionTier): Boolean = tier == SubscriptionTier.MAX

    fun canUseMaxCustomizations(profile: PlayerProfile): Boolean =
        QuotaAndLoyaltyEngine.resolveActiveTier(profile) == SubscriptionTier.MAX

    /**
     * Resolves the effective equipped frame respecting downgrade & restoration rules:
     * - Free/Basic: always returns null (static default frame).
     * - Pro: allows Pro frames; if equipped frame was Max-exclusive, gracefully falls back to
     *   a preferred Pro frame if eligible or null (never crashes or leaves an ineligible frame active).
     * - Max: allows all 12 frames (and restores `preferredProfileFrameId` if equipped was cleared by a prior downgrade).
     */
    fun resolveEffectiveEquippedFrameId(profile: PlayerProfile): String? {
        val tier = QuotaAndLoyaltyEngine.resolveActiveTier(profile)
        val equipped = profile.equippedProfileFrameId.trim()
        if (equipped.isNotBlank() && canEquipFrame(tier, equipped)) {
            return equipped
        }
        val preferred = profile.preferredProfileFrameId.trim()
        if (preferred.isNotBlank() && equipped.isBlank() && canEquipFrame(tier, preferred)) {
            return preferred
        }
        return null
    }
}

/**
 * Reusable Animated Profile Avatar (FameGram 4.0):
 * - ALWAYS renders the profile photograph as a perfect, stationary circle (zero rotation/distortion).
 * - Only the surrounding frame animates; outer padding is reserved so nearby UI never shifts or overlaps.
 * - Cleanly distinguishes unread Story Ring indicators from Premium Profile Frames.
 * - Automatically degrades to [FrameRenderMode.STATIC] when off-screen, backgrounded, in Battery Saver, or Reduced Motion.
 */
@Composable
fun AnimatedProfileAvatar(
    initials: String,
    mediaKey: String? = null,
    colorHex: String = "#E1306C",
    accentHex: String = "#FF9A3C",
    size: Dp = 44.dp,
    frameId: String? = null,
    customTintHex: String = "",
    animationSpeed: Float = 1.0f,
    animationIntensity: Float = 1.0f,
    renderMode: FrameRenderMode = FrameRenderMode.SIMPLIFIED,
    hasUnreadStory: Boolean = false,
    hasSeenStory: Boolean = false,
    isLive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val runtime = LocalMotionRuntime.current
    val spec = remember(frameId) { ProfileFrameRegistry.findById(frameId) }
    val effectiveMode = remember(renderMode, runtime.shouldAnimateProfileFrames) {
        if (!runtime.shouldAnimateProfileFrames) FrameRenderMode.STATIC else renderMode
    }

    val ringThickness = when {
        size >= 84.dp -> 4.5.dp
        size >= 52.dp -> 3.2.dp
        else -> 2.4.dp
    }
    val hasFrameOrStory = spec != null || hasUnreadStory || hasSeenStory || isLive
    val crownExtraTop = if (spec?.hasCrownEmblem == true && effectiveMode != FrameRenderMode.STATIC && size >= 52.dp) 10.dp else 0.dp
    val outerDiameter = if (hasFrameOrStory) size + (ringThickness * 2) + 6.dp else size

    val speedClamped = animationSpeed.coerceIn(0.6f, 1.6f)
    val intensityClamped = (animationIntensity * runtime.settings.animationIntensity).coerceIn(0.4f, 1.5f)
    val cycleMs = remember(spec, speedClamped) {
        val base = spec?.cycleDurationMs ?: 4_000
        (base / speedClamped).toInt().coerceIn(1_800, 12_000)
    }

    // Only attach an infinite transition when actually animating a visible frame or live pulse
    val phase = if (effectiveMode != FrameRenderMode.STATIC && (spec != null || isLive)) {
        val transition = rememberInfiniteTransition(label = "profile_frame_${spec?.id ?: "live"}")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = cycleMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "frame_phase"
        )
        value
    } else {
        0.18f
    }

    val customTintColor = remember(customTintHex) {
        if (customTintHex.isNotBlank()) parseHexColor(customTintHex, Color.Transparent) else Color.Transparent
    }

    val framePalette = remember(spec, customTintColor) {
        if (spec == null) emptyList()
        else if (customTintColor != Color.Transparent) {
            listOf(customTintColor, spec.palette.getOrElse(1) { Color.White }, customTintColor.copy(alpha = 0.72f), customTintColor)
        } else {
            spec.palette
        }
    }

    Box(
        modifier = modifier.size(width = outerDiameter, height = outerDiameter + crownExtraTop),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier.size(outerDiameter),
            contentAlignment = Alignment.Center
        ) {
            // Surrounding Frame / Story Ring Canvas (photo itself stays strictly stationary inside)
            if (spec != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawPremiumProfileFrame(
                        spec = spec,
                        palette = framePalette,
                        phase = phase,
                        ringPx = ringThickness.toPx(),
                        intensity = intensityClamped,
                        renderMode = effectiveMode
                    )
                }
            } else if (hasUnreadStory || hasSeenStory || isLive) {
                val storyStrokePx = if (size >= 64.dp) 3.dp else 2.4.dp
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = storyStrokePx.toPx()
                    val inset = stroke / 2f + 1.dp.toPx()
                    val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
                    if (isLive) {
                        val pulse = 0.65f + 0.35f * sin(phase * 2f * PI).toFloat()
                        drawCircle(
                            color = Color(0xFFFF3355).copy(alpha = 0.22f * pulse),
                            radius = this.size.minDimension / 2f,
                            center = center
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(Color(0xFFFF3355), Color(0xFFFF7A59), Color(0xFFFF3355))),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    } else if (hasUnreadStory) {
                        drawArc(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFFFF5733), Color(0xFFFF9560), Color(0xFFDF2B8F), Color(0xFFF5D08A))
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    } else {
                        drawArc(
                            color = Color(0xFF94A3B8).copy(alpha = 0.45f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke * 0.85f)
                        )
                    }
                }
            }

            // Inner Crisp Separator + Perfectly Circular Stationary Profile Photograph
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(if (hasFrameOrStory) 2.dp else 0.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val hasMedia = !mediaKey.isNullOrBlank() && (
                    resolvePresetDrawable(mediaKey) != null ||
                        mediaKey.startsWith("content://") ||
                        mediaKey.startsWith("file://") ||
                        mediaKey.startsWith("http")
                    )
                if (hasMedia) {
                    MediaArtwork(
                        mediaKey = mediaKey!!,
                        contentDescription = "Profile picture",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    val primary = parseHexColor(colorHex)
                    val accent = parseHexColor(accentHex, BrandAmber)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(listOf(primary, accent))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials.take(2).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = (size.value * 0.34f).coerceIn(10f, 30f).sp
                        )
                    }
                }
            }

            // Distinct unread Story indicator dot when BOTH a Premium Frame AND an unread Story exist
            if (spec != null && hasUnreadStory) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-1).dp, y = (-1).dp)
                        .size(if (size >= 64.dp) 16.dp else 11.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF5733))
                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                )
            }
        }

        // Infinity Crown emblem perched cleanly above the ring (never overlapping the photo)
        if (spec?.hasCrownEmblem == true && size >= 52.dp) {
            val crownShimmer = 0.78f + 0.22f * sin(phase * 2f * PI).toFloat()
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = 24.dp, height = 14.dp)
            ) {
                val w = this.size.width
                val h = this.size.height
                val crownPath = Path().apply {
                    moveTo(w * 0.10f, h * 0.90f)
                    lineTo(w * 0.04f, h * 0.26f)
                    lineTo(w * 0.32f, h * 0.56f)
                    lineTo(w * 0.50f, h * 0.08f)
                    lineTo(w * 0.68f, h * 0.56f)
                    lineTo(w * 0.96f, h * 0.26f)
                    lineTo(w * 0.90f, h * 0.90f)
                    close()
                }
                drawPath(
                    path = crownPath,
                    brush = Brush.linearGradient(
                        listOf(
                            Color(0xFFD4AF37),
                            Color(0xFFFFF4D1).copy(alpha = crownShimmer),
                            Color(0xFFF5B727)
                        )
                    )
                )
                drawCircle(Color(0xFFA78BFA), radius = 1.8.dp.toPx(), center = Offset(w * 0.50f, h * 0.58f))
            }
        }
    }
}

private fun DrawScope.drawPremiumProfileFrame(
    spec: ProfileFrameSpec,
    palette: List<Color>,
    phase: Float,
    ringPx: Float,
    intensity: Float,
    renderMode: FrameRenderMode
) {
    val radius = (size.minDimension / 2f) - ringPx * 0.7f
    val angleDeg = phase * 360f
    val breathe = 0.62f + 0.38f * sin(phase * 2f * PI).toFloat()

    // 1. Soft restrained outer ambient illumination
    if (renderMode == FrameRenderMode.FULL) {
        val glowAlpha = when (spec.id) {
            ProfileFrameRegistry.FRAME_SOLAR_PULSE -> (0.28f * breathe * intensity).coerceIn(0.08f, 0.42f)
            ProfileFrameRegistry.FRAME_ECLIPSE -> (0.24f * breathe * intensity).coerceIn(0.06f, 0.36f)
            else -> (0.18f * intensity).coerceIn(0.05f, 0.30f)
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(spec.accentGlow.copy(alpha = glowAlpha), Color.Transparent),
                center = center,
                radius = size.minDimension * 0.53f
            ),
            radius = size.minDimension * 0.53f,
            center = center
        )
    }

    // 2. Primary circular ring with traveling gradient / metallic reflection
    val safePalette = if (palette.size >= 2) palette else listOf(Color(0xFFF5D08A), Color(0xFF7C3AED), Color(0xFFF5D08A))
    rotate(degrees = if (spec.id == ProfileFrameRegistry.FRAME_SOLAR_PULSE) 0f else angleDeg, pivot = center) {
        val strokeWidth = if (spec.id == ProfileFrameRegistry.FRAME_SOLAR_PULSE && renderMode != FrameRenderMode.STATIC) {
            ringPx * (0.92f + 0.16f * breathe)
        } else {
            ringPx
        }
        drawCircle(
            brush = Brush.sweepGradient(safePalette, center = center),
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // Traveling highlight reflection arc
        if (renderMode != FrameRenderMode.STATIC) {
            val arcInset = (size.minDimension / 2f) - radius
            val arcDiameter = radius * 2f
            drawArc(
                color = Color.White.copy(alpha = (0.55f * intensity).coerceIn(0.2f, 0.78f)),
                startAngle = -35f,
                sweepAngle = if (spec.id == ProfileFrameRegistry.FRAME_ECLIPSE) 80f else 48f,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = strokeWidth * 0.45f, cap = StrokeCap.Round)
            )
        }
    }

    // 3. Cyber Circuit segmented outer ring arcs
    if (spec.hasCircuitSegments && renderMode != FrameRenderMode.STATIC) {
        val outerR = radius + ringPx * 0.55f
        val inset = (size.minDimension / 2f) - outerR
        val diam = outerR * 2f
        for (seg in 0 until 4) {
            val start = (seg * 90f - angleDeg * 0.65f) % 360f
            drawArc(
                color = Color(0xFF67E8F9).copy(alpha = 0.72f),
                startAngle = start,
                sweepAngle = 28f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(diam, diam),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }

    // 4. Orbiting celestial stars / embers (strictly bounded particle count <= 4)
    if (spec.hasOrbitParticles && renderMode == FrameRenderMode.FULL) {
        val count = 3
        for (i in 0 until count) {
            val theta = (phase * 2.0 * PI) + (i * (2.0 * PI / count))
            val px = center.x + (radius + ringPx * 0.25f) * cos(theta).toFloat()
            val py = center.y + (radius + ringPx * 0.25f) * sin(theta).toFloat()
            val pColor = if (spec.id == ProfileFrameRegistry.FRAME_CRIMSON_FLAME) Color(0xFFFDE047) else Color.White
            drawCircle(
                color = pColor.copy(alpha = 0.88f),
                radius = (2.1.dp.toPx() * (0.7f + 0.3f * sin(theta * 2.0).toFloat())),
                center = Offset(px, py)
            )
        }
    }

    // 5. Restrained 4-point crystal / celestial sparkles (strictly bounded <= 3)
    if (spec.hasSparkles && renderMode == FrameRenderMode.FULL) {
        val sparkleAngles = listOf(42.0, 168.0, 294.0)
        sparkleAngles.forEachIndexed { idx, deg ->
            val twinkle = ((sin((phase * 2.0 * PI) + idx * 2.1) + 1.0) / 2.0).toFloat()
            if (twinkle > 0.35f) {
                val rad = deg * PI / 180.0
                val sx = center.x + (radius + ringPx * 0.35f) * cos(rad).toFloat()
                val sy = center.y + (radius + ringPx * 0.35f) * sin(rad).toFloat()
                val arm = (3.4.dp.toPx() * twinkle).coerceAtLeast(1.5f)
                val starColor = Color.White.copy(alpha = (twinkle * 0.92f).coerceIn(0f, 1f))
                drawLine(starColor, Offset(sx - arm, sy), Offset(sx + arm, sy), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(starColor, Offset(sx, sy - arm), Offset(sx, sy + arm), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}
