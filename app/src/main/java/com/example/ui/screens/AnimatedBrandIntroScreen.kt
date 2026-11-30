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
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrandApertureMagenta
import com.example.ui.theme.BrandObsidianInk
import com.example.ui.theme.BrandStarGold
import com.example.ui.theme.BrandSunsetCoral
import com.example.ui.theme.BrandTangerine
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkOnSurface
import com.example.ui.theme.DarkOnSurfaceMuted
import com.example.ui.theme.FameLogoGradient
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
    val colorIndex: Int
)

/**
 * FameGram v5.3.0 Brand Intro Screen — Built around the New Aperture-Starburst Logo & EVOKIN STUDIOS.
 *
 * Stage 1 (Aperture Iris Ignition): Twin sunset-magenta & star-gold energy arcs converge into the
 *         lens core, triggering a luminous shockwave ring.
 * Stage 2 (Aperture Logo Reveal): The iconic FameGram 6-blade sunset aperture logo (`img_launcher_mark`)
 *         unfolds with rotational iris motion, spring bounce, and a top-right 4-point starburst glint.
 * Stage 3 (Celestial Rings & Kinetic Wordmark): Counter-rotating sunset orbital rings frame the logo
 *         as the gradient "FameGram" wordmark rises and locks tracking.
 * Stage 4 (EVOKIN STUDIOS Signature): Animated editorial organization signature ("A PRODUCTION BY
 *         EVOKIN STUDIOS") fades in cleanly at the lower stage.
 */
@Composable
fun AnimatedBrandIntroScreen(
    onFinished: () -> Unit
) {
    val cometConverge = remember { Animatable(0f) }
    val shockwaveProgress = remember { Animatable(0f) }
    val logoReveal = remember { Animatable(0f) }
    val logoRotation = remember { Animatable(-48f) }
    val emblemScale = remember { Animatable(0.72f) }
    val starFlash = remember { Animatable(0f) }
    val orbitSettle = remember { Animatable(0f) }
    val letterTracking = remember { Animatable(7.5f) }
    var showBrandTitle by remember { mutableStateOf(false) }
    var showTagline by remember { mutableStateOf(false) }
    var showStudioCredit by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "famegram_aperture_ambient")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val particleDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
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
        List(20) { i ->
            AmbientParticle(
                xFraction = ((i * 37 + 11) % 94 + 3) / 100f,
                startYFraction = ((i * 53 + 17) % 100) / 100f,
                radiusPx = 2.0f + (i % 4) * 1.35f,
                speedFactor = 0.50f + (i % 5) * 0.15f,
                phaseOffset = i * 0.65f,
                colorIndex = i % 3
            )
        }
    }

    LaunchedEffect(Unit) {
        // Stage 1: Converging energy arcs ignite the aperture core
        cometConverge.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))

        // Stage 2: Shockwave ripple + rotational iris unfold of the new FameGram logo
        launch {
            shockwaveProgress.animateTo(1f, animationSpec = tween(640, easing = FastOutSlowInEasing))
        }
        launch {
            logoRotation.animateTo(0f, animationSpec = tween(720, easing = FastOutSlowInEasing))
        }
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        logoReveal.animateTo(1f, animationSpec = tween(580, easing = FastOutSlowInEasing))

        // Stage 3: Top-right 4-point starburst glint + celestial orbital ring + wordmark reveal
        showBrandTitle = true
        launch {
            starFlash.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            letterTracking.animateTo(0.8f, animationSpec = tween(640, easing = FastOutSlowInEasing))
        }
        orbitSettle.animateTo(1f, animationSpec = tween(440, easing = FastOutSlowInEasing))
        showTagline = true
        delay(180)
        showStudioCredit = true

        delay(980)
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
                        Color(0xFF28132B),
                        Color(0xFF151224),
                        BrandObsidianInk,
                        DarkBackground
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("animated_brand_intro_screen")
    ) {
        // Atmospheric volumetric sunset spotlight rays & floating stardust particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.42f)

            rotate(degrees = orbitAngle * 0.25f, pivot = center) {
                for (ray in 0 until 6) {
                    val angleRad = (ray * 60f) * (PI / 180.0)
                    val rayLen = maxOf(w, h) * 0.65f
                    val end = Offset(
                        center.x + (cos(angleRad) * rayLen).toFloat(),
                        center.y + (sin(angleRad) * rayLen).toFloat()
                    )
                    val rayTint = if (ray % 2 == 0) BrandApertureMagenta else BrandTangerine
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                rayTint.copy(alpha = 0.085f * (0.35f + logoReveal.value * 0.65f)),
                                Color.Transparent
                            ),
                            start = center,
                            end = end
                        ),
                        start = center,
                        end = end,
                        strokeWidth = 42f
                    )
                }
            }

            ambientParticles.forEach { p ->
                val yFrac = (p.startYFraction - particleDrift * p.speedFactor + 1f) % 1f
                val swayX = sin(particleDrift * 2f * PI.toFloat() + p.phaseOffset) * 14f
                val pos = Offset(w * p.xFraction + swayX, h * yFrac)
                val alpha = (0.14f + 0.25f * sin(yFrac * PI.toFloat())).coerceIn(0f, 0.44f)
                val baseColor = when (p.colorIndex) {
                    0 -> BrandStarGold
                    1 -> BrandSunsetCoral
                    else -> BrandApertureMagenta
                }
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
                    color = baseColor.copy(alpha = alpha * 1.45f),
                    radius = p.radiusPx * 0.7f,
                    center = pos
                )
            }
        }

        // Skip button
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

        // Center Stage: New FameGram Aperture-Starburst Logo + Celestial Rings + Wordmark
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(236.dp),
                contentAlignment = Alignment.Center
            ) {
                // Background glow, orbital rings, convergence comets & shockwave canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("intro_emblem_canvas")
                ) {
                    val w = size.width
                    val center = Offset(w * 0.5f, size.height * 0.5f)

                    // Sunset aperture aura bloom
                    val haloRadius = (w * 0.24f) + (w * 0.30f * logoReveal.value)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                BrandSunsetCoral.copy(alpha = 0.36f * (0.25f + logoReveal.value * 0.75f)),
                                BrandApertureMagenta.copy(alpha = 0.22f * logoReveal.value),
                                BrandStarGold.copy(alpha = 0.10f * logoReveal.value),
                                Color.Transparent
                            ),
                            center = center,
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = center
                    )

                    // Stage 1: Twin converging comets
                    if (cometConverge.value < 0.99f) {
                        val t = cometConverge.value
                        val spiralRadius = (w * 0.44f) * (1f - t)
                        for (cometIndex in 0..1) {
                            val baseAngle = t * 2.4f * PI.toFloat() + (cometIndex * PI.toFloat())
                            val head = Offset(
                                center.x + cos(baseAngle) * spiralRadius,
                                center.y + sin(baseAngle) * spiralRadius
                            )
                            val cometColor = if (cometIndex == 0) BrandStarGold else BrandApertureMagenta
                            for (seg in 1..6) {
                                val tailT = (t - seg * 0.035f).coerceAtLeast(0f)
                                val tailR = (w * 0.44f) * (1f - tailT)
                                val tailA = tailT * 2.4f * PI.toFloat() + (cometIndex * PI.toFloat())
                                val tailPos = Offset(
                                    center.x + cos(tailA) * tailR,
                                    center.y + sin(tailA) * tailR
                                )
                                drawCircle(
                                    color = cometColor.copy(alpha = (1f - seg / 7f) * 0.68f),
                                    radius = (7f - seg * 0.8f).coerceAtLeast(1.8f),
                                    center = tailPos
                                )
                            }
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.White, cometColor, BrandSunsetCoral, Color.Transparent),
                                    center = head,
                                    radius = 24f
                                ),
                                radius = 24f,
                                center = head
                            )
                            drawCircle(color = Color.White, radius = 4.5f, center = head)
                        }
                    }

                    // Shockwave ripple ring on iris ignition
                    if (shockwaveProgress.value > 0f && shockwaveProgress.value < 1f) {
                        val sp = shockwaveProgress.value
                        val ringRadius = w * (0.08f + 0.42f * sp)
                        val ringAlpha = (1f - sp).coerceIn(0f, 1f)
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(BrandApertureMagenta, BrandSunsetCoral, BrandStarGold, BrandApertureMagenta)
                            ),
                            radius = ringRadius,
                            center = center,
                            alpha = ringAlpha * 0.88f,
                            style = Stroke(width = (7f * (1f - sp * 0.65f)).coerceAtLeast(1.5f))
                        )
                    }

                    // Counter-rotating celestial rings around the new FameGram logo
                    if (orbitSettle.value > 0f) {
                        val alphaSettle = orbitSettle.value
                        rotate(degrees = orbitAngle, pivot = center) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        BrandApertureMagenta.copy(alpha = 0.65f * alphaSettle),
                                        BrandSunsetCoral.copy(alpha = 0.65f * alphaSettle),
                                        BrandStarGold.copy(alpha = 0.72f * alphaSettle),
                                        Color.Transparent
                                    )
                                ),
                                radius = w * 0.455f,
                                center = center,
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 14f))
                                )
                            )
                            val starPos = Offset(center.x + w * 0.455f, center.y)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.White, BrandStarGold, Color.Transparent),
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

                        rotate(degrees = -orbitAngle * 1.35f, pivot = center) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        BrandViolet.copy(alpha = 0.42f * alphaSettle),
                                        BrandStarGold.copy(alpha = 0.35f * alphaSettle),
                                        Color.Transparent
                                    )
                                ),
                                radius = w * 0.405f,
                                center = center,
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }
                    }
                }

                // Actual New FameGram Aperture-Starburst Logo Artwork with smooth iris rotation & spring scale
                if (logoReveal.value > 0.02f) {
                    Surface(
                        shape = CircleShape,
                        color = BrandObsidianInk,
                        border = BorderStroke(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    BrandApertureMagenta.copy(alpha = 0.85f * logoReveal.value),
                                    BrandSunsetCoral.copy(alpha = 0.85f * logoReveal.value),
                                    BrandStarGold.copy(alpha = 0.9f * logoReveal.value)
                                )
                            )
                        ),
                        shadowElevation = 18.dp,
                        modifier = Modifier
                            .size(152.dp)
                            .graphicsLayer {
                                scaleX = emblemScale.value
                                scaleY = emblemScale.value
                                rotationZ = logoRotation.value
                                alpha = logoReveal.value
                            }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_launcher_mark),
                            contentDescription = "FameGram aperture starburst logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }

                // Accent 4-point starburst glint synced to the logo's top-right star
                if (starFlash.value > 0f && starFlash.value < 1f) {
                    val sf = starFlash.value
                    val glintAlpha = sin(sf * PI.toFloat()).coerceIn(0f, 1f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val starCenter = Offset(size.width * 0.67f, size.height * 0.33f)
                        val armLen = 30.dp.toPx() * (0.4f + 0.6f * glintAlpha)
                        val starPath = Path().apply {
                            moveTo(starCenter.x, starCenter.y - armLen)
                            quadraticTo(starCenter.x, starCenter.y, starCenter.x + armLen, starCenter.y)
                            quadraticTo(starCenter.x, starCenter.y, starCenter.x, starCenter.y + armLen)
                            quadraticTo(starCenter.x, starCenter.y, starCenter.x - armLen, starCenter.y)
                            quadraticTo(starCenter.x, starCenter.y, starCenter.x, starCenter.y - armLen)
                            close()
                        }
                        drawPath(
                            path = starPath,
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, BrandStarGold, Color.Transparent),
                                center = starCenter,
                                radius = armLen
                            ),
                            alpha = glintAlpha * 0.92f
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Stage 3: Kinetic Brand Wordmark in Logo Gradient
            AnimatedVisibility(
                visible = showBrandTitle,
                enter = fadeIn(tween(420)) + slideInVertically(tween(440)) { it / 2 }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Fame",
                        color = DarkOnSurface,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = letterTracking.value.sp
                    )
                    Text(
                        text = "Gram",
                        style = TextStyle(
                            brush = FameLogoGradient,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = letterTracking.value.sp
                        )
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Creator pulse pill
            AnimatedVisibility(
                visible = showTagline,
                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 2 }
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BrandApertureMagenta.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(BrandApertureMagenta.copy(alpha = 0.55f), BrandStarGold.copy(alpha = 0.55f)))
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    ) {
                        Canvas(modifier = Modifier.size(width = 14.dp, height = 12.dp)) {
                            val barW = size.width / 5f
                            for (i in 0..2) {
                                val hFrac = 0.35f + 0.65f * ((sin(eqPulse + i * 1.4f) + 1f) * 0.5f)
                                val barH = size.height * hFrac
                                val x = i * barW * 1.8f
                                drawRoundRect(
                                    color = when (i) {
                                        0 -> BrandApertureMagenta
                                        1 -> BrandStarGold
                                        else -> BrandSunsetCoral
                                    },
                                    topLeft = Offset(x, size.height - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "CREATE • CONNECT • RISE",
                            color = Color(0xFFFFDFC8),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                    }
                }
            }
        }

        // Stage 4: Official EVOKIN STUDIOS Organization Signature Footer
        AnimatedVisibility(
            visible = showStudioCredit,
            enter = fadeIn(tween(480)) + slideInVertically(tween(460)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("intro_evokin_studios_badge")
            ) {
                Text(
                    text = "A SOCIAL EXPERIENCE BY",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkOnSurfaceMuted,
                    letterSpacing = 2.0.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(1.5.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, BrandStarGold)))
                    )
                    Text(
                        text = "EVOKIN STUDIOS",
                        style = TextStyle(
                            brush = Brush.linearGradient(listOf(BrandStarGold, BrandTangerine, BrandSunsetCoral)),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 3.2.sp
                        )
                    )
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(1.5.dp)
                            .background(Brush.horizontalGradient(listOf(BrandSunsetCoral, Color.Transparent)))
                    )
                }
            }
        }
    }
}
