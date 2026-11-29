package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCopperDark
import com.example.ui.theme.BrandCopperGlow
import com.example.ui.theme.BrandCopperSoft
import com.example.ui.theme.BrandGold
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkOnSurface
import com.example.ui.theme.DarkOnSurfaceMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class AmbientParticle(
    val xFraction: Float,
    val startYFraction: Float,
    val radiusPx: Float,
    val speedFactor: Float,
    val phaseOffset: Float,
    val warmGold: Boolean
)

/**
 * Creative multi-stage FameGram Brand Intro Screen:
 * Stage 1 (Orbital Ignition): Twin copper & gold energy comets spiral inward from opposing orbits
 *         and collide at the emblem core with a luminous shockwave ring and starburst flare.
 * Stage 2 (Crest & Lightning Trace): Frosted squircle crest draws around the center while dual
 *         electric energy trails carve out the geometric FameGram "F" ribbon with trailing sparks.
 * Stage 3 (Molten Fill, Spring Pop & Specular Shimmer): The "F" fills with metallic copper-gold
 *         gradient with tactile spring bounce, diagonal crystalline light shimmer sweep, and
 *         counter-rotating celestial halo rings with an orbiting star node.
 * Stage 4 (Kinetic Typography): Letter-by-letter staggered "FameGram" rise with tracking lock-in,
 *         shimmering creator pill badge, and animated spotlight audio-equalizer bars.
 */
@Composable
fun AnimatedBrandIntroScreen(
    onFinished: () -> Unit
) {
    val cometConverge = remember { Animatable(0f) }
    val shockwaveProgress = remember { Animatable(0f) }
    val crestProgress = remember { Animatable(0f) }
    val drawProgress = remember { Animatable(0f) }
    val glowFill = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(0.86f) }
    val shimmerSweep = remember { Animatable(-0.6f) }
    val logoSettle = remember { Animatable(0f) }
    val letterTracking = remember { Animatable(7.5f) }
    var showBrandTitle by remember { mutableStateOf(false) }
    var showTagline by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "famegram_intro_ambient")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val particleDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_drift"
    )
    val eqPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_pulse"
    )

    val ambientParticles = remember {
        List(18) { i ->
            AmbientParticle(
                xFraction = ((i * 37 + 11) % 94 + 3) / 100f,
                startYFraction = ((i * 53 + 17) % 100) / 100f,
                radiusPx = 2.2f + (i % 4) * 1.35f,
                speedFactor = 0.55f + (i % 5) * 0.16f,
                phaseOffset = i * 0.65f,
                warmGold = i % 3 == 0
            )
        }
    }

    LaunchedEffect(Unit) {
        // Stage 1: Twin comets spiral inward and collide at center
        cometConverge.animateTo(1f, animationSpec = tween(480, easing = FastOutSlowInEasing))

        // Stage 2: Shockwave burst + frosted crest outline + electric "F" trace run in choreography
        launch {
            shockwaveProgress.animateTo(1f, animationSpec = tween(620, easing = FastOutSlowInEasing))
        }
        launch {
            crestProgress.animateTo(1f, animationSpec = tween(720, easing = FastOutSlowInEasing))
        }
        drawProgress.animateTo(1f, animationSpec = tween(820, easing = FastOutSlowInEasing))

        // Stage 3: Molten metallic fill + tactile spring pop + diagonal specular shimmer sweep
        showBrandTitle = true
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            letterTracking.animateTo(0.8f, animationSpec = tween(680, easing = FastOutSlowInEasing))
        }
        glowFill.animateTo(1f, animationSpec = tween(380, easing = FastOutSlowInEasing))
        launch {
            shimmerSweep.animateTo(1.6f, animationSpec = tween(760, easing = FastOutSlowInEasing))
        }
        logoSettle.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        showTagline = true

        delay(820)
        if (!finished) {
            finished = true
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF281710),
                        Color(0xFF140D0C),
                        DarkBackground,
                        Color(0xFF050406)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("animated_brand_intro_screen")
    ) {
        // Full-bleed atmospheric bokeh stardust + volumetric spotlight beams
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.44f)

            // Slow volumetric spotlight rays behind the emblem
            rotate(degrees = orbitAngle * 0.28f, pivot = center) {
                for (ray in 0 until 6) {
                    val angleRad = (ray * 60f) * (PI / 180.0)
                    val rayLen = maxOf(w, h) * 0.65f
                    val end = Offset(
                        center.x + (cos(angleRad) * rayLen).toFloat(),
                        center.y + (sin(angleRad) * rayLen).toFloat()
                    )
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                BrandCopper.copy(alpha = 0.08f * (0.35f + glowFill.value * 0.65f)),
                                Color.Transparent
                            ),
                            start = center,
                            end = end
                        ),
                        start = center,
                        end = end,
                        strokeWidth = 38f
                    )
                }
            }

            // Drifting ambient ember / bokeh particles
            ambientParticles.forEach { p ->
                val yFrac = (p.startYFraction - particleDrift * p.speedFactor + 1f) % 1f
                val swayX = sin(particleDrift * 2f * PI.toFloat() + p.phaseOffset) * 14f
                val pos = Offset(w * p.xFraction + swayX, h * yFrac)
                val alpha = (0.14f + 0.24f * sin(yFrac * PI.toFloat())).coerceIn(0f, 0.42f)
                val baseColor = if (p.warmGold) BrandGold else BrandCopperGlow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(baseColor.copy(alpha = alpha), Color.Transparent),
                        center = pos,
                        radius = p.radiusPx * 3.8f
                    ),
                    radius = p.radiusPx * 3.8f,
                    center = pos
                )
                drawCircle(
                    color = baseColor.copy(alpha = alpha * 1.4f),
                    radius = p.radiusPx * 0.7f,
                    center = pos
                )
            }
        }

        // Subtle Skip button
        TextButton(
            onClick = {
                if (!finished) {
                    finished = true
                    onFinished()
                }
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("intro_skip_button")
        ) {
            Text(
                text = "Skip",
                color = DarkOnSurfaceMuted,
                style = MaterialTheme.typography.labelLarge
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Animated emblem stage with tactile spring scale
            Canvas(
                modifier = Modifier
                    .size(220.dp)
                    .graphicsLayer {
                        scaleX = emblemScale.value
                        scaleY = emblemScale.value
                    }
                    .testTag("intro_emblem_canvas")
            ) {
                val w = size.width
                val h = size.height
                val center = Offset(w * 0.5f, h * 0.5f)

                // Ambient glowing copper-gold aura
                val haloRadius = (w * 0.22f) + (w * 0.34f * glowFill.value)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BrandCopper.copy(alpha = 0.38f * (0.3f + glowFill.value * 0.7f)),
                            BrandGold.copy(alpha = 0.16f * glowFill.value),
                            Color.Transparent
                        ),
                        center = center,
                        radius = haloRadius
                    ),
                    radius = haloRadius,
                    center = center
                )

                // Stage 1: Twin counter-rotating orbital comets spiraling into the core
                if (cometConverge.value < 0.99f) {
                    val t = cometConverge.value
                    val spiralRadius = (w * 0.44f) * (1f - t)
                    for (cometIndex in 0..1) {
                        val baseAngle = t * 2.4f * PI.toFloat() + (cometIndex * PI.toFloat())
                        val head = Offset(
                            center.x + cos(baseAngle) * spiralRadius,
                            center.y + sin(baseAngle) * spiralRadius
                        )
                        val cometColor = if (cometIndex == 0) BrandGold else BrandCopperSoft
                        // Luminous comet tail (6 tapered dots)
                        for (seg in 1..6) {
                            val tailT = (t - seg * 0.035f).coerceAtLeast(0f)
                            val tailR = (w * 0.44f) * (1f - tailT)
                            val tailA = tailT * 2.4f * PI.toFloat() + (cometIndex * PI.toFloat())
                            val tailPos = Offset(
                                center.x + cos(tailA) * tailR,
                                center.y + sin(tailA) * tailR
                            )
                            drawCircle(
                                color = cometColor.copy(alpha = (1f - seg / 7f) * 0.65f),
                                radius = (7f - seg * 0.8f).coerceAtLeast(1.8f),
                                center = tailPos
                            )
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, cometColor, BrandCopper, Color.Transparent),
                                center = head,
                                radius = 24f
                            ),
                            radius = 24f,
                            center = head
                        )
                        drawCircle(color = Color.White, radius = 4.5f, center = head)
                    }
                }

                // Stage 1->2 transition: Ignition shockwave ripple + 4-point starburst
                if (shockwaveProgress.value > 0f && shockwaveProgress.value < 1f) {
                    val sp = shockwaveProgress.value
                    val ringRadius = w * (0.06f + 0.44f * sp)
                    val ringAlpha = (1f - sp).coerceIn(0f, 1f)
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(BrandGold, BrandCopperSoft, BrandAmber, BrandGold)
                        ),
                        radius = ringRadius,
                        center = center,
                        alpha = ringAlpha * 0.85f,
                        style = Stroke(width = (8f * (1f - sp * 0.7f)).coerceAtLeast(1.5f))
                    )
                    // Crisp 4-point starburst flash at center
                    val starLen = w * 0.24f * (1f - sp * 0.5f) * ringAlpha
                    if (starLen > 4f) {
                        drawLine(
                            color = Color.White.copy(alpha = ringAlpha * 0.9f),
                            start = Offset(center.x - starLen, center.y),
                            end = Offset(center.x + starLen, center.y),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = BrandGold.copy(alpha = ringAlpha * 0.9f),
                            start = Offset(center.x, center.y - starLen),
                            end = Offset(center.x, center.y + starLen),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Stage 2: Sculpted dark-glass squircle emblem crest
                if (crestProgress.value > 0f) {
                    val crestInset = w * 0.16f
                    val crestSize = w - crestInset * 2f
                    val crestCorner = CornerRadius(crestSize * 0.28f, crestSize * 0.28f)
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF241714).copy(alpha = 0.88f * crestProgress.value),
                                Color(0xFF120C0B).copy(alpha = 0.94f * crestProgress.value)
                            ),
                            start = Offset(crestInset, crestInset),
                            end = Offset(w - crestInset, h - crestInset)
                        ),
                        topLeft = Offset(crestInset, crestInset),
                        size = Size(crestSize, crestSize),
                        cornerRadius = crestCorner
                    )
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                BrandGold.copy(alpha = 0.65f * crestProgress.value),
                                BrandCopper.copy(alpha = 0.35f * crestProgress.value),
                                BrandCopperSoft.copy(alpha = 0.55f * crestProgress.value)
                            ),
                            start = Offset(crestInset, crestInset),
                            end = Offset(w - crestInset, h - crestInset)
                        ),
                        topLeft = Offset(crestInset, crestInset),
                        size = Size(crestSize, crestSize),
                        cornerRadius = crestCorner,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // Stylized geometric FameGram "F" ribbon path
                val monogramPath = Path().apply {
                    moveTo(w * 0.31f, h * 0.74f)
                    lineTo(w * 0.37f, h * 0.37f)
                    cubicTo(
                        w * 0.39f, h * 0.25f,
                        w * 0.47f, h * 0.22f,
                        w * 0.72f, h * 0.22f
                    )
                    lineTo(w * 0.67f, h * 0.35f)
                    lineTo(w * 0.47f, h * 0.35f)
                    lineTo(w * 0.45f, h * 0.48f)
                    lineTo(w * 0.65f, h * 0.48f)
                    lineTo(w * 0.61f, h * 0.60f)
                    lineTo(w * 0.43f, h * 0.60f)
                    lineTo(w * 0.41f, h * 0.74f)
                    close()
                }

                // Dual-segment lightning trace path
                val tracePath = Path().apply {
                    moveTo(w * 0.35f, h * 0.74f)
                    lineTo(w * 0.40f, h * 0.34f)
                    cubicTo(w * 0.42f, h * 0.27f, w * 0.49f, h * 0.27f, w * 0.70f, h * 0.27f)
                    moveTo(w * 0.40f, h * 0.53f)
                    lineTo(w * 0.63f, h * 0.53f)
                }

                val measure = PathMeasure()
                measure.setPath(tracePath, false)
                val drawn = Path()
                val currentLength = measure.length * drawProgress.value
                measure.getSegment(0f, currentLength, drawn, true)

                if (drawProgress.value > 0f) {
                    // Wide electric copper glow stroke
                    drawPath(
                        path = drawn,
                        brush = Brush.linearGradient(
                            colors = listOf(BrandCopperDark, BrandCopper, BrandGold)
                        ),
                        style = Stroke(width = 22f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        alpha = 0.28f + 0.24f * (1f - logoSettle.value)
                    )
                    // Hot white-gold core lightning ribbon
                    drawPath(
                        path = drawn,
                        brush = Brush.linearGradient(
                            colors = listOf(BrandCopper, BrandCopperSoft, BrandGold, Color.White)
                        ),
                        style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        alpha = 1f - (logoSettle.value * 0.62f)
                    )

                    // Leading spark head with electric crackle micro-particles
                    if (drawProgress.value < 0.99f) {
                        val headPos = measure.getPosition(currentLength)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, BrandGold, BrandCopper, Color.Transparent),
                                center = headPos,
                                radius = 26f
                            ),
                            radius = 26f,
                            center = headPos
                        )
                        for (i in 0 until 6) {
                            val angle = (drawProgress.value * 20f + i * 1.05f) * PI.toFloat()
                            val dist = 9f + (i % 3) * 7f
                            drawCircle(
                                color = if (i % 2 == 0) BrandGold else BrandCopperGlow,
                                radius = 2.6f,
                                center = Offset(headPos.x + cos(angle) * dist, headPos.y + sin(angle) * dist)
                            )
                        }
                    }
                }

                // Stage 3: Molten metallic gradient fill + crystalline diagonal specular shimmer sweep
                if (glowFill.value > 0.04f) {
                    drawPath(
                        path = monogramPath,
                        brush = Brush.linearGradient(
                            colors = listOf(BrandGold, BrandCopperSoft, BrandCopper, BrandCopperDark),
                            start = Offset(w * 0.28f, h * 0.20f),
                            end = Offset(w * 0.72f, h * 0.78f)
                        ),
                        alpha = glowFill.value
                    )

                    // Crystalline light sweep clipped cleanly to the "F" monogram
                    if (shimmerSweep.value in -0.5f..1.55f) {
                        clipPath(monogramPath) {
                            val sweepCenterX = w * shimmerSweep.value
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.65f),
                                        BrandGold.copy(alpha = 0.45f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sweepCenterX - w * 0.22f, h * 0.15f),
                                    end = Offset(sweepCenterX + w * 0.22f, h * 0.85f)
                                )
                            )
                        }
                    }

                    // Crisp metallic rim highlight
                    drawPath(
                        path = monogramPath,
                        color = BrandGold.copy(alpha = 0.48f * (1f - logoSettle.value * 0.45f)),
                        style = Stroke(width = 2.2f, join = StrokeJoin.Round)
                    )
                }

                // Counter-rotating celestial orbital rings + glowing orbiting star node
                if (logoSettle.value > 0f) {
                    val alphaSettle = logoSettle.value
                    // Outer dashed copper ring (clockwise)
                    rotate(degrees = orbitAngle, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    BrandCopper.copy(alpha = 0.55f * alphaSettle),
                                    BrandGold.copy(alpha = 0.45f * alphaSettle),
                                    Color.Transparent
                                )
                            ),
                            radius = w * 0.46f,
                            center = center,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(26f, 16f))
                            )
                        )
                        // Orbiting star satellite node
                        val starPos = Offset(center.x + w * 0.46f, center.y)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, BrandGold, Color.Transparent),
                                center = starPos,
                                radius = 12f
                            ),
                            radius = 12f,
                            center = starPos,
                            alpha = alphaSettle
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = alphaSettle),
                            radius = 3.2f,
                            center = starPos
                        )
                    }

                    // Inner fine counter-rotating gold arc
                    rotate(degrees = -orbitAngle * 1.4f, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Transparent,
                                    BrandGold.copy(alpha = 0.35f * alphaSettle),
                                    Color.Transparent
                                )
                            ),
                            radius = w * 0.415f,
                            center = center,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Stage 4: Kinetic Brand Wordmark ("Fame" + warm copper-gold "Gram")
            AnimatedVisibility(
                visible = showBrandTitle,
                enter = fadeIn(tween(420)) + slideInVertically(tween(460)) { it / 2 }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Fame",
                        color = DarkOnSurface,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = letterTracking.value.sp
                    )
                    Text(
                        text = "Gram",
                        color = BrandCopperSoft,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = letterTracking.value.sp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Shimmering creator tagline pill with live animated 3-bar pulse
            AnimatedVisibility(
                visible = showTagline,
                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 2 }
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BrandCopper.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.32f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    ) {
                        // Subtle animated 3-bar spotlight wave
                        Canvas(modifier = Modifier.size(width = 14.dp, height = 12.dp)) {
                            val barW = size.width / 5f
                            for (i in 0..2) {
                                val hFrac = 0.35f + 0.65f * ((sin(eqPulse + i * 1.4f) + 1f) * 0.5f)
                                val barH = size.height * hFrac
                                val x = i * barW * 1.8f
                                drawRoundRect(
                                    color = if (i == 1) BrandGold else BrandCopperSoft,
                                    topLeft = Offset(x, size.height - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "YOUR CREATOR STORY BEGINS",
                            color = BrandCopperGlow,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        )
                    }
                }
            }
        }
    }
}
