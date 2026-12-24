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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
    FULL,       // Large avatars (Profile header, selected Frame Studio preview, Public Profile)
    SIMPLIFIED, // Medium avatars (Feed headers, Stories, Leaderboards, Community detail)
    STATIC      // Dense lists, Studio thumbnails, Battery Saver, Reduced Motion, or paused lifecycle
}

enum class FrameMotif {
    AURORA_FLOW,
    CURIOUS_CAT,
    PLAYFUL_PUPPY,
    ROYAL_MAJESTY,
    DRAGON_GUARDIAN,
    PANDA_HUG,
    PHOENIX_WINGS,
    SPACE_EXPLORER,
    MYSTIC_FOX,
    BUTTERFLY_AURA,
    OCEAN_SPIRIT,
    INFINITY_CROWN
}

@Immutable
data class ProfileFrameSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val requiredTier: ProfileFrameTier,
    val motif: FrameMotif,
    val cycleDurationMs: Int,
    val palette: List<Color>,
    val accentGlow: Color,
    val hasOrbitParticles: Boolean = false,
    val hasSparkles: Boolean = false,
    val hasCrownEmblem: Boolean = false,
    val hasCircuitSegments: Boolean = false,
    val hasTopCharacterMotif: Boolean = false
)

/**
 * FameGram 5.5 — Complete 12-Frame Premium Animated Profile Frame Registry:
 * Preserves all 12 canonical IDs for seamless backward compatibility with Firestore & existing accounts
 * while upgrading visuals to distinctive animal, character, elemental, and royal emblem cosmetics.
 * - PRO unlocks exactly 3 frames: Aurora Flow, Curious Cat, Playful Puppy.
 * - MAX unlocks all 12 frames (the 3 Pro frames + 9 Max-exclusive signature frames).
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
            subtitle = "Flowing purple, mint & rose liquid aurora ribbon",
            requiredTier = ProfileFrameTier.PRO,
            motif = FrameMotif.AURORA_FLOW,
            cycleDurationMs = 5_800,
            palette = listOf(Color(0xFF9B5DE5), Color(0xFF43E8B5), Color(0xFFFF8FAB), Color(0xFF9B5DE5)),
            accentGlow = Color(0xFF8B5CF6),
            hasSparkles = true
        ),
        ProfileFrameSpec(
            id = FRAME_SOLAR_PULSE,
            name = "Curious Cat",
            subtitle = "Playful animated kitten ears & glowing amber whiskers",
            requiredTier = ProfileFrameTier.PRO,
            motif = FrameMotif.CURIOUS_CAT,
            cycleDurationMs = 3_200,
            palette = listOf(Color(0xFFFF7A59), Color(0xFFFDE68A), Color(0xFFFF9E7D), Color(0xFFFF7A59)),
            accentGlow = Color(0xFFFF8C61),
            hasTopCharacterMotif = true
        ),
        ProfileFrameSpec(
            id = FRAME_OCEAN_FLOW,
            name = "Playful Puppy",
            subtitle = "Bouncy puppy ears & bright sky-blue paw shimmer",
            requiredTier = ProfileFrameTier.PRO,
            motif = FrameMotif.PLAYFUL_PUPPY,
            cycleDurationMs = 3_600,
            palette = listOf(Color(0xFF38BDF8), Color(0xFFFDE047), Color(0xFF0EA5E9), Color(0xFF38BDF8)),
            accentGlow = Color(0xFF38BDF8),
            hasTopCharacterMotif = true
        )
    )

    val maxExclusiveFrames: List<ProfileFrameSpec> = listOf(
        ProfileFrameSpec(
            id = FRAME_ROYAL_GOLD,
            name = "Royal Majesty",
            subtitle = "Liquid champagne gold ring with jewelled tiara sheen",
            requiredTier = ProfileFrameTier.MAX,
            motif = FrameMotif.ROYAL_MAJESTY,
            cycleDurationMs = 5_000,
            palette = listOf(Color(0xFFB8860B), Color(0xFFFFE5A3), Color(0xFFD4AF37), Color(0xFFFFF4D1), Color(0xFFB8860B)),
            accentGlow = Color(0xFFF5D08A),
            hasCrownEmblem = true,
            hasSparkles = true
        ),
        ProfileFrameSpec(
            id = FRAME_GALAXY_ORBIT,
            name = "Dragon Guardian",
            subtitle = "Mythic emerald & obsidian scale crest with rising embers",
            requiredTier = ProfileFrameTier.MAX,
            motif = FrameMotif.DRAGON_GUARDIAN,
            cycleDurationMs = 5_400,
            palette = listOf(Color(0xFF065F46), Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFF064E3B), Color(0xFF065F46)),
            accentGlow = Color(0xFF10B981),
            hasOrbitParticles = true,
            hasTopCharacterMotif = true
        ),
        ProfileFrameSpec(
            id = FRAME_DIAMOND_FROST,
            name = "Panda Hug",
            subtitle = "Cozy panda ears with frosted bamboo leaf glints",
            requiredTier = ProfileFrameTier.MAX,
            motif = FrameMotif.PANDA_HUG,
            cycleDurationMs = 4_600,
            palette = listOf(Color(0xFFE2E8F0), Color(0xFF1E293B), Color(0xFF6EE7B7), Color(0xFFFFFFFF), Color(0xFFE2E8F0)),
            accentGlow = Color(0xFF6EE7B7),
            hasSparkles = true,
            hasTopCharacterMotif = true
        ),
        ProfileFrameSpec(
            id = FRAME_CRIMSON_FLAME,
            name = "Phoenix Wings",
            subtitle = "Radiant crimson & gold feather plumes with ember sparks",
            requiredTier = ProfileFrameTier.MAX,
            motif = FrameMotif.PHOENIX_WINGS,
            cycleDurationMs = 4_000,
            palette = listOf(Color(0xFF991B1B), Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFFDE047), Color(0xFF991B1B)),
            accentGlow = Color(0xFFEF4444),
            hasOrbitParticles = true,
            hasTopCharacterMotif = true
        ),
        ProfileFrameSpec(
            id = FRAME_CYBER_CIRCUIT,
            name = "Space Explorer",
            subtitle = "Cosmic cyan orbital track with mini-planet & starlight",
            requiredTier = ProfileFrameTier.MAX,
            motif = FrameMotif.SPACE_EXPLORER,
            cycleDurationMs = 4_400,
            palette = listOf(Color(0xFF0F172A), Color(0xFF22D3EE), Color(0xFF818CF8), Color(0xFF0284C7), Color(0xFF0F172A)),
            accentGlow = Color(0xFF22D3EE),
            hasCircuitSegments = true,
            hasOrbitParticles = true
        ),
        ProfileFrameSpec(
            id = FRAME_ECLIPSE,
            name = "Mystic Fox",
            subtitle = "Kitsune ear crest & golden eclipse wisps in motion",
            requiredTier = ProfileFrameTier.MAX,
            motif = FrameMotif.MYSTIC_FOX,
            cycleDurationMs = 5_200,
            palette = listOf(Color(0xFF1E1B4B), Color(0xFFF97316), Color(0xFFF5D08A), Color(0xFF7C3AED), Color(0xFF1E1B4B)),
            accentGlow = Color(0xFFF59E0B),
            hasSparkles = true,
            hasTopCharacterMotif = true
        ),
        ProfileFrameSpec(
            id = FRAME_PRISM,
            name = "Butterfly Aura",
            subtitle = "Iridescent glass ring with animated fluttering wings",
            requiredTier = ProfileFrameTier.MAX,
            motif = FrameMotif.BUTTERFLY_AURA,
            cycleDurationMs = 5_600,
            palette = listOf(
                Color(0xFF93C5FD),
                Color(0xFFC4B5FD),
                Color(0xFFF9A8D4),
                Color(0xFFFDE68A),
                Color(0xFF6EE7B7),
                Color(0xFF93C5FD)
            ),
            accentGlow = Color(0xFFF9A8D4),
            hasSparkles = true,
            hasTopCharacterMotif = true
        ),
        ProfileFrameSpec(
            id = FRAME_CELESTIAL,
            name = "Ocean Spirit",
            subtitle = "Luminous pearl & aqua tidal waves with seafoam glints",
            requiredTier = ProfileFrameTier.MAX,
            motif = FrameMotif.OCEAN_SPIRIT,
            cycleDurationMs = 5_400,
            palette = listOf(Color(0xFF0E7490), Color(0xFF67E8F9), Color(0xFFE0F2FE), Color(0xFF0284C7), Color(0xFF0E7490)),
            accentGlow = Color(0xFF67E8F9),
            hasOrbitParticles = true,
            hasSparkles = true
        ),
        ProfileFrameSpec(
            id = FRAME_INFINITY_CROWN,
            name = "Infinity Crown",
            subtitle = "Signature gold & violet ring with animated floating crown",
            requiredTier = ProfileFrameTier.MAX,
            motif = FrameMotif.INFINITY_CROWN,
            cycleDurationMs = 5_800,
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
 * Reusable Animated Profile Avatar (FameGram 5.5):
 * - ALWAYS renders the profile photograph as a perfect, stationary circle (zero rotation/distortion).
 * - Animal ears, crowns, wings & emblems sit strictly outside the circular photo boundary.
 * - Automatically pauses animations when lifecycle is paused/backgrounded, in Battery Saver,
 *   Reduced Motion, or when [FrameRenderMode.STATIC] is requested (e.g., Studio grid thumbnails).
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
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isLifecycleResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val spec = remember(frameId) { ProfileFrameRegistry.findById(frameId) }
    val effectiveMode = remember(renderMode, runtime.shouldAnimateProfileFrames, isLifecycleResumed) {
        if (!runtime.shouldAnimateProfileFrames || !isLifecycleResumed) FrameRenderMode.STATIC else renderMode
    }

    val ringThickness = when {
        size >= 84.dp -> 4.6.dp
        size >= 52.dp -> 3.2.dp
        else -> 2.4.dp
    }
    val hasFrameOrStory = spec != null || hasUnreadStory || hasSeenStory || isLive
    val hasTopDecoration = spec != null && (spec.hasCrownEmblem || spec.hasTopCharacterMotif) && size >= 44.dp
    val topExtraSpace = if (hasTopDecoration) {
        if (size >= 84.dp) 16.dp else 10.dp
    } else 0.dp
    val outerDiameter = if (hasFrameOrStory) size + (ringThickness * 2) + 6.dp else size

    val speedClamped = animationSpeed.coerceIn(0.5f, 1.6f)
    val intensityClamped = (animationIntensity * runtime.settings.animationIntensity).coerceIn(0.3f, 1.4f)
    val cycleMs = remember(spec, speedClamped) {
        val base = spec?.cycleDurationMs ?: 4_000
        (base / speedClamped).toInt().coerceIn(1_600, 12_000)
    }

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
        0.22f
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
        modifier = modifier.size(width = outerDiameter, height = outerDiameter + topExtraSpace),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier.size(outerDiameter),
            contentAlignment = Alignment.Center
        ) {
            // Surrounding Frame / Story Ring Canvas (photo stays strictly circular & stationary inside)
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

        // Top Animal Ears / Character Crest / Royal Crown perched cleanly above the ring (never covering photo)
        if (spec != null && hasTopDecoration) {
            val badgeWidth = if (size >= 84.dp) outerDiameter * 0.72f else outerDiameter * 0.68f
            val badgeHeight = if (size >= 84.dp) 22.dp else 14.dp
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = badgeWidth, height = badgeHeight)
            ) {
                drawTopFrameMotif(
                    motif = spec.motif,
                    palette = framePalette,
                    phase = phase,
                    animated = effectiveMode != FrameRenderMode.STATIC
                )
            }
        }
    }
}

private fun DrawScope.drawTopFrameMotif(
    motif: FrameMotif,
    palette: List<Color>,
    phase: Float,
    animated: Boolean
) {
    val w = size.width
    val h = size.height
    val primary = palette.firstOrNull() ?: Color(0xFFF5D08A)
    val accent = palette.getOrElse(1) { Color.White }
    val sway = if (animated) sin(phase * 2.0 * PI).toFloat() else 0f

    when (motif) {
        FrameMotif.CURIOUS_CAT -> {
            // Animated twitching cat ears perched cleanly on the top rim with crisp dark contour
            val twitch = sway * h * 0.12f
            val outline = Color(0xCC06070D)
            val outlineStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            val leftEar = Path().apply {
                moveTo(w * 0.14f, h * 0.96f)
                lineTo(w * 0.22f + twitch * 0.3f, h * 0.12f + twitch)
                lineTo(w * 0.39f, h * 0.88f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(w * 0.86f, h * 0.96f)
                lineTo(w * 0.78f - twitch * 0.3f, h * 0.12f - twitch)
                lineTo(w * 0.61f, h * 0.88f)
                close()
            }
            drawPath(leftEar, color = outline, style = outlineStroke)
            drawPath(rightEar, color = outline, style = outlineStroke)
            drawPath(leftEar, color = primary)
            drawPath(rightEar, color = primary)
            // Soft pink inner ears
            val innerLeft = Path().apply {
                moveTo(w * 0.20f, h * 0.86f)
                lineTo(w * 0.24f + twitch * 0.2f, h * 0.34f + twitch)
                lineTo(w * 0.33f, h * 0.84f)
                close()
            }
            val innerRight = Path().apply {
                moveTo(w * 0.80f, h * 0.86f)
                lineTo(w * 0.76f - twitch * 0.2f, h * 0.34f - twitch)
                lineTo(w * 0.67f, h * 0.84f)
                close()
            }
            drawPath(innerLeft, color = Color(0xFFFFB3C1))
            drawPath(innerRight, color = Color(0xFFFFB3C1))
        }
        FrameMotif.PLAYFUL_PUPPY -> {
            // Rounded floppy puppy ears with playful bounce
            val bounce = sway * h * 0.10f
            drawOval(
                color = primary,
                topLeft = Offset(w * 0.08f, h * 0.22f + bounce),
                size = Size(w * 0.24f, h * 0.72f)
            )
            drawOval(
                color = primary,
                topLeft = Offset(w * 0.68f, h * 0.22f - bounce),
                size = Size(w * 0.24f, h * 0.72f)
            )
            drawCircle(color = accent, radius = h * 0.18f, center = Offset(w * 0.50f, h * 0.58f - bounce * 0.4f))
        }
        FrameMotif.PANDA_HUG -> {
            // Iconic round dark panda ears with cute white highlights
            val bob = sway * h * 0.06f
            drawCircle(color = Color(0xFF1E293B), radius = h * 0.42f, center = Offset(w * 0.22f, h * 0.56f + bob))
            drawCircle(color = Color(0xFF1E293B), radius = h * 0.42f, center = Offset(w * 0.78f, h * 0.56f - bob))
            drawCircle(color = Color(0xFF6EE7B7).copy(alpha = 0.85f), radius = h * 0.14f, center = Offset(w * 0.22f, h * 0.52f + bob))
            drawCircle(color = Color(0xFF6EE7B7).copy(alpha = 0.85f), radius = h * 0.14f, center = Offset(w * 0.78f, h * 0.52f - bob))
        }
        FrameMotif.MYSTIC_FOX -> {
            // Tall sleek kitsune ears with glowing golden tips
            val lift = sway * h * 0.09f
            val leftFox = Path().apply {
                moveTo(w * 0.15f, h * 0.96f)
                lineTo(w * 0.18f, h * 0.04f + lift)
                lineTo(w * 0.38f, h * 0.88f)
                close()
            }
            val rightFox = Path().apply {
                moveTo(w * 0.85f, h * 0.96f)
                lineTo(w * 0.82f, h * 0.04f - lift)
                lineTo(w * 0.62f, h * 0.88f)
                close()
            }
            drawPath(leftFox, brush = Brush.verticalGradient(listOf(Color(0xFFF5D08A), Color(0xFFF97316))))
            drawPath(rightFox, brush = Brush.verticalGradient(listOf(Color(0xFFF5D08A), Color(0xFFF97316))))
        }
        FrameMotif.DRAGON_GUARDIAN -> {
            // Curved twin dragon horns + emerald jewel
            val leftHorn = Path().apply {
                moveTo(w * 0.22f, h * 0.95f)
                quadraticTo(w * 0.08f, h * 0.45f, w * 0.16f, h * 0.08f)
                quadraticTo(w * 0.26f, h * 0.45f, w * 0.36f, h * 0.90f)
                close()
            }
            val rightHorn = Path().apply {
                moveTo(w * 0.78f, h * 0.95f)
                quadraticTo(w * 0.92f, h * 0.45f, w * 0.84f, h * 0.08f)
                quadraticTo(w * 0.74f, h * 0.45f, w * 0.64f, h * 0.90f)
                close()
            }
            drawPath(leftHorn, brush = Brush.verticalGradient(listOf(Color(0xFFF59E0B), Color(0xFF065F46))))
            drawPath(rightHorn, brush = Brush.verticalGradient(listOf(Color(0xFFF59E0B), Color(0xFF065F46))))
            drawCircle(Color(0xFF34D399), radius = h * 0.17f, center = Offset(w * 0.50f, h * 0.70f))
        }
        FrameMotif.PHOENIX_WINGS -> {
            // Rising golden-crimson wing crest feathers
            val wingLift = sway * h * 0.12f
            val plumeLeft = Path().apply {
                moveTo(w * 0.46f, h * 0.92f)
                quadraticTo(w * 0.18f, h * 0.32f + wingLift, w * 0.06f, h * 0.18f + wingLift)
                quadraticTo(w * 0.26f, h * 0.65f, w * 0.44f, h * 0.95f)
                close()
            }
            val plumeRight = Path().apply {
                moveTo(w * 0.54f, h * 0.92f)
                quadraticTo(w * 0.82f, h * 0.32f - wingLift, w * 0.94f, h * 0.18f - wingLift)
                quadraticTo(w * 0.74f, h * 0.65f, w * 0.56f, h * 0.95f)
                close()
            }
            drawPath(plumeLeft, brush = Brush.linearGradient(listOf(Color(0xFFFDE047), Color(0xFFEF4444))))
            drawPath(plumeRight, brush = Brush.linearGradient(listOf(Color(0xFFFDE047), Color(0xFFEF4444))))
        }
        FrameMotif.BUTTERFLY_AURA -> {
            // Animated fluttering pastel butterfly perched on top right
            val flap = 0.72f + 0.28f * sin(phase * 4.0 * PI).toFloat()
            val bx = w * 0.50f
            val by = h * 0.55f
            drawOval(
                color = Color(0xFFF9A8D4).copy(alpha = 0.92f),
                topLeft = Offset(bx - w * 0.22f * flap, by - h * 0.34f),
                size = Size(w * 0.22f * flap, h * 0.48f)
            )
            drawOval(
                color = Color(0xFFC4B5FD).copy(alpha = 0.92f),
                topLeft = Offset(bx, by - h * 0.34f),
                size = Size(w * 0.22f * flap, h * 0.48f)
            )
            drawLine(
                color = Color(0xFF7C3AED),
                start = Offset(bx, by - h * 0.25f),
                end = Offset(bx, by + h * 0.22f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        FrameMotif.ROYAL_MAJESTY, FrameMotif.INFINITY_CROWN -> {
            val shimmer = 0.78f + 0.22f * sway
            val floatY = if (animated) sway * h * 0.06f else 0f
            val crownPath = Path().apply {
                moveTo(w * 0.22f, h * 0.92f + floatY)
                lineTo(w * 0.16f, h * 0.28f + floatY)
                lineTo(w * 0.38f, h * 0.56f + floatY)
                lineTo(w * 0.50f, h * 0.08f + floatY)
                lineTo(w * 0.62f, h * 0.56f + floatY)
                lineTo(w * 0.84f, h * 0.28f + floatY)
                lineTo(w * 0.78f, h * 0.92f + floatY)
                close()
            }
            drawPath(
                path = crownPath,
                color = Color(0xD905060C),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = crownPath,
                brush = Brush.linearGradient(
                    listOf(
                        Color(0xFFD4AF37),
                        Color(0xFFFFF4D1).copy(alpha = shimmer),
                        Color(0xFFF5B727)
                    )
                )
            )
            val gemColor = if (motif == FrameMotif.INFINITY_CROWN) Color(0xFFA78BFA) else Color(0xFF38BDF8)
            drawCircle(Color(0xCC05060C), radius = h * 0.15f, center = Offset(w * 0.50f, h * 0.62f + floatY))
            drawCircle(gemColor, radius = h * 0.12f, center = Offset(w * 0.50f, h * 0.62f + floatY))
        }
        else -> Unit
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
        val glowAlpha = (0.28f * breathe * intensity).coerceIn(0.10f, 0.44f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(spec.accentGlow.copy(alpha = glowAlpha), Color.Transparent),
                center = center,
                radius = size.minDimension * 0.56f
            ),
            radius = size.minDimension * 0.56f,
            center = center
        )
    }

    // 1b. Crisp obsidian depth groove behind main ring so gradients pop cleanly on dark glass
    drawCircle(
        color = Color(0xD9040407),
        radius = radius,
        center = center,
        style = Stroke(width = ringPx + 2.8.dp.toPx())
    )

    // 1c. Fine outer hairline glass rim
    drawCircle(
        color = Color.White.copy(alpha = (0.22f * intensity).coerceIn(0.10f, 0.36f)),
        radius = radius + ringPx * 0.62f,
        center = center,
        style = Stroke(width = 0.75.dp.toPx())
    )

    // 2. Primary circular ring with traveling chromatic/metallic sweep
    val safePalette = if (palette.size >= 2) palette else listOf(Color(0xFFF5D08A), Color(0xFF7C3AED), Color(0xFFF5D08A))
    rotate(degrees = angleDeg, pivot = center) {
        drawCircle(
            brush = Brush.sweepGradient(safePalette, center = center),
            radius = radius,
            center = center,
            style = Stroke(width = ringPx, cap = StrokeCap.Round)
        )

        // Traveling optical highlight arcs simulating curved liquid glass reflection
        if (renderMode != FrameRenderMode.STATIC) {
            val arcInset = (size.minDimension / 2f) - radius
            val arcDiameter = radius * 2f
            drawArc(
                color = Color.White.copy(alpha = (0.76f * intensity).coerceIn(0.30f, 0.94f)),
                startAngle = -42f,
                sweepAngle = if (spec.motif == FrameMotif.MYSTIC_FOX) 82f else 58f,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = ringPx * 0.38f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = (0.44f * intensity).coerceIn(0.18f, 0.64f)),
                startAngle = 140f,
                sweepAngle = 36f,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = ringPx * 0.24f, cap = StrokeCap.Round)
            )
        }
    }

    // 2b. Inner precision metallic bevel separating ring cleanly from portrait photo
    drawCircle(
        color = Color.White.copy(alpha = 0.36f),
        radius = (radius - ringPx * 0.48f).coerceAtLeast(1f),
        center = center,
        style = Stroke(width = 0.95.dp.toPx())
    )

    // 3. Space Explorer segmented orbital arcs
    if (spec.hasCircuitSegments && renderMode != FrameRenderMode.STATIC) {
        val outerR = radius + ringPx * 0.52f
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

    // 4. Orbiting stars / embers / planets (strictly bounded <= 3 particles)
    if (spec.hasOrbitParticles && renderMode == FrameRenderMode.FULL) {
        val count = 3
        for (i in 0 until count) {
            val theta = (phase * 2.0 * PI) + (i * (2.0 * PI / count))
            val px = center.x + (radius + ringPx * 0.25f) * cos(theta).toFloat()
            val py = center.y + (radius + ringPx * 0.25f) * sin(theta).toFloat()
            val pColor = when (spec.motif) {
                FrameMotif.PHOENIX_WINGS -> Color(0xFFFDE047)
                FrameMotif.DRAGON_GUARDIAN -> Color(0xFF34D399)
                FrameMotif.OCEAN_SPIRIT -> Color(0xFF67E8F9)
                else -> Color.White
            }
            drawCircle(
                color = pColor.copy(alpha = 0.90f),
                radius = (2.2.dp.toPx() * (0.7f + 0.3f * sin(theta * 2.0).toFloat())),
                center = Offset(px, py)
            )
        }
    }

    // 5. Restrained 4-point sparkles (strictly bounded <= 3)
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
