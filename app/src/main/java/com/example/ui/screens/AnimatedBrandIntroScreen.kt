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
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.CrystalCanvas
import com.example.ui.theme.CrystalInk
import com.example.ui.theme.CrystalMuted
import com.example.ui.theme.PrismAmber
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismEdgeBrush
import com.example.ui.theme.PrismRose
import com.example.ui.theme.PrismViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Animated Crystal Prism Liquid Glass Brand Intro showcasing the 3D glass FameGram emblem
 * on a sunlit #F4F6FA canvas with rainbow dispersion halo, lens bloom, and liquid sheen.
 */
@Composable
fun AnimatedBrandIntroScreen(
    onFinished: () -> Unit
) {
    val emblemScale = remember { Animatable(0.84f) }
    val emblemAlpha = remember { Animatable(0f) }
    val shockwave = remember { Animatable(0f) }
    val sheenSlide = remember { Animatable(-1f) }
    var showWordmark by remember { mutableStateOf(false) }
    var showBadge by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "prism_intro_ambient")
    val haloSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_spin"
    )

    LaunchedEffect(Unit) {
        launch {
            emblemAlpha.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
        }
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
        launch {
            delay(60)
            shockwave.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        delay(120)
        showWordmark = true
        launch {
            sheenSlide.animateTo(1.6f, tween(460, easing = FastOutSlowInEasing))
        }
        delay(100)
        showBadge = true
        delay(680)
        if (!finished) {
            finished = true
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050507))
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("animated_brand_intro_screen")
    ) {
        // Subtle obsidian glass caustic light glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.09f), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.42f),
                    radius = w * 0.62f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(PrismCyan.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.24f),
                    radius = w * 0.52f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(PrismViolet.copy(alpha = 0.07f), Color.Transparent),
                    center = Offset(w * 0.84f, h * 0.62f),
                    radius = w * 0.55f
                )
            )
        }

        // Skip affordance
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
                color = Color(0xFFB0B7C6),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(240.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("intro_emblem_canvas")
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)

                    rotate(degrees = haloSpin, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.45f),
                                    Color.Transparent,
                                    PrismCyan.copy(alpha = 0.32f),
                                    Color.White.copy(alpha = 0.22f),
                                    PrismViolet.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.45f)
                                )
                            ),
                            radius = size.minDimension * 0.45f,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    if (shockwave.value in 0.01f..0.99f) {
                        val sp = shockwave.value
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(Color.White, PrismCyan, Color.White, PrismViolet, Color.White)
                            ),
                            radius = size.minDimension * (0.28f + 0.28f * sp),
                            center = center,
                            alpha = (1f - sp) * 0.55f,
                            style = Stroke(width = (4f * (1f - sp * 0.6f)).coerceAtLeast(1.2f))
                        )
                    }
                }

                // Sculptural 3D Obsidian Liquid Glass FameGram Emblem
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .graphicsLayer {
                            scaleX = emblemScale.value
                            scaleY = emblemScale.value
                            alpha = emblemAlpha.value
                        }
                        .shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(42.dp),
                            ambientColor = Color.Black,
                            spotColor = Color.White.copy(alpha = 0.16f)
                        )
                        .clip(RoundedCornerShape(42.dp))
                        .background(Color(0xFF0A0C12))
                        .border(width = 1.6.dp, brush = PrismEdgeBrush, shape = RoundedCornerShape(42.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_launcher_mark),
                        contentDescription = "FameGram 3D obsidian liquid glass emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val offsetX = size.width * sheenSlide.value
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                start = Offset(offsetX - 80f, 0f),
                                end = Offset(offsetX + 80f, size.height)
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            AnimatedVisibility(
                visible = showWordmark,
                enter = fadeIn(tween(420)) + slideInVertically(tween(440)) { it / 2 }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "FameGram",
                        color = Color.White,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            AnimatedVisibility(
                visible = showBadge,
                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 2 }
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "OBSIDIAN LIQUID GLASS",
                            color = Color(0xFFE5EAF3),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp
                        )
                    }
                }
            }
        }
    }
}
