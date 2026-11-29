package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.formatCompactCount
import com.example.core.resolvePresetDrawable
import com.example.model.MilestoneDefinition
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoinGold
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandVerifiedBlue
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.GoldEmpireGradient
import com.example.ui.theme.StoryRingGradient
import com.example.ui.theme.parseHexColor

@Composable
fun MediaArtwork(
    mediaKey: String,
    contentDescription: String = "",
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center
) {
    val context = LocalContext.current
    val presetRes = resolvePresetDrawable(mediaKey)
    val curatedAsset = remember(mediaKey) { com.example.engine.MediaLibraryCatalog.findByKey(mediaKey) }
    val imageData: Any? = when {
        presetRes != null -> presetRes
        curatedAsset?.drawableRes != null -> curatedAsset.drawableRes
        mediaKey.startsWith("content://") || mediaKey.startsWith("file://") || mediaKey.startsWith("http") -> mediaKey
        else -> null
    }
    if (imageData != null) {
        val request = remember(context, imageData) {
            ImageRequest.Builder(context)
                .data(imageData)
                .crossfade(true)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            modifier = modifier
        )
    } else if (curatedAsset != null) {
        val c1 = parseHexColor(curatedAsset.primaryHex, Color(0xFF1F2430))
        val c2 = parseHexColor(curatedAsset.secondaryHex, Color(0xFF4A5568))
        val c3 = parseHexColor(curatedAsset.accentHex, BrandAmber)
        Box(
            modifier = modifier.background(
                Brush.linearGradient(colors = listOf(c1, c2, c1))
            ),
            contentAlignment = Alignment.BottomStart
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = c3.copy(alpha = 0.28f),
                    radius = size.minDimension * 0.48f,
                    center = Offset(size.width * 0.78f, size.height * 0.24f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.34f,
                    center = Offset(size.width * 0.22f, size.height * 0.78f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.07f),
                    topLeft = Offset(size.width * 0.08f, size.height * 0.12f),
                    size = Size(size.width * 0.84f, size.height * 0.76f),
                    cornerRadius = CornerRadius(24f, 24f),
                    style = Stroke(width = 2f)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f))
                        )
                    )
                    .padding(14.dp)
            ) {
                Text(
                    text = curatedAsset.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = c3,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = curatedAsset.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    } else {
        val fallbackRequest = remember(context) {
            ImageRequest.Builder(context)
                .data(R.drawable.img_feed_lifestyle)
                .crossfade(true)
                .build()
        }
        AsyncImage(
            model = fallbackRequest,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            modifier = modifier
        )
    }
}

@Composable
fun CreatorAvatar(
    initials: String,
    colorHex: String = "#E1306C",
    accentHex: String = "#FF9A3C",
    mediaKey: String? = null,
    size: Dp = 44.dp,
    showStoryRing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val outerSize = if (showStoryRing) size + 6.dp else size
    Box(
        modifier = modifier
            .size(outerSize)
            .then(
                if (showStoryRing) {
                    Modifier
                        .clip(CircleShape)
                        .background(StoryRingGradient)
                        .padding(2.5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                        .padding(2.dp)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!mediaKey.isNullOrBlank() && (resolvePresetDrawable(mediaKey) != null || mediaKey.startsWith("content://") || mediaKey.startsWith("file://"))) {
            MediaArtwork(
                mediaKey = mediaKey,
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
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(primary, accent))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials.take(2).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.36f).sp
                )
            }
        }
    }
}

@Composable
fun VerifiedBadgeIcon(
    tier: String = "VERIFIED",
    size: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val tint = when (tier) {
        "GLOBAL_ICON", "GOLD" -> BrandGold
        "SILVER" -> Color(0xFFB0BEC5)
        else -> BrandVerifiedBlue
    }
    Icon(
        imageVector = Icons.Default.Verified,
        contentDescription = "Verified creator badge",
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun CoinBalancePill(
    coins: Long,
    unlimited: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("coin_balance_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MonetizationOn,
                contentDescription = "Creator Coins",
                tint = if (unlimited) BrandEmerald else BrandCoinGold,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (unlimited) "UNLIMITED" else formatCompactCount(coins),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun FictionalSimulationBadge(
    text: String = "Fictional AI Simulation",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = BrandViolet.copy(alpha = 0.16f),
        modifier = modifier.border(
            width = 1.dp,
            color = BrandViolet.copy(alpha = 0.4f),
            shape = RoundedCornerShape(8.dp)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SmartToy,
                contentDescription = null,
                tint = BrandViolet,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun FollowerGrowthChart(
    points: List<Long>,
    modifier: Modifier = Modifier
) {
    val lineColor = BrandCoral
    val fillTop = BrandMagenta.copy(alpha = 0.32f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val chartData = remember(points) {
        when {
            points.isEmpty() -> listOf(0L, 0L)
            points.size == 1 -> listOf(0L, points.first())
            else -> points
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padH = 12.dp.toPx()
        val padV = 14.dp.toPx()
        val plotW = (w - padH * 2).coerceAtLeast(1f)
        val plotH = (h - padV * 2).coerceAtLeast(1f)

        // Subtle horizontal grid lines
        for (i in 0..3) {
            val y = padV + plotH * (i / 3f)
            drawLine(
                color = gridColor,
                start = Offset(padH, y),
                end = Offset(w - padH, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val minVal = chartData.minOrNull() ?: 0L
        val maxVal = (chartData.maxOrNull() ?: 1L).coerceAtLeast(minVal + 1L)
        val range = (maxVal - minVal).toFloat()

        val coords = chartData.mapIndexed { idx, value ->
            val x = padH + (idx.toFloat() / (chartData.size - 1).coerceAtLeast(1)) * plotW
            val normalized = (value - minVal) / range
            val y = padV + plotH * (1f - normalized)
            Offset(x, y)
        }

        val linePath = Path().apply {
            coords.forEachIndexed { i, pt ->
                if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, padV + plotH)
            lineTo(coords.first().x, padV + plotH)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(fillTop, Color.Transparent),
                startY = padV,
                endY = padV + plotH
            )
        )

        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(listOf(BrandAmber, lineColor, BrandViolet)),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        coords.forEachIndexed { idx, pt ->
            if (idx == coords.lastIndex || coords.size <= 10) {
                drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pt)
                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
            }
        }
    }
}

@Composable
fun EngagementBarChart(
    labels: List<String>,
    values: List<Long>,
    modifier: Modifier = Modifier
) {
    val maxVal = (values.maxOrNull() ?: 1L).coerceAtLeast(1L)
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val count = values.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.52f).coerceAtMost(36.dp.toPx())
            values.forEachIndexed { idx, v ->
                val ratio = (v.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                val barH = size.height * ratio
                val left = idx * slotW + (slotW - barW) / 2f
                val top = size.height - barH
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(BrandCoral, BrandViolet)),
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            labels.forEach { lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun MilestoneCelebrationDialog(
    milestone: MilestoneDefinition,
    onDismiss: () -> Unit
) {
    val scale = remember { Animatable(0.75f) }
    LaunchedEffect(milestone.id) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .scale(scale.value)
                .border(2.dp, GoldEmpireGradient, RoundedCornerShape(26.dp))
                .testTag("milestone_celebration_dialog")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(GoldEmpireGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Milestone Trophy",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "MILESTONE UNLOCKED",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandAmber,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = milestone.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${formatCompactCount(milestone.requiredFollowers)} Followers Reached",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Reward: +${formatCompactCount(milestone.rewardCoins)} Creator Coins",
                            style = MaterialTheme.typography.titleSmall,
                            color = BrandCoinGold,
                            fontWeight = FontWeight.Bold
                        )
                        milestone.unlocks.forEach { perk ->
                            Text(
                                text = "• $perk",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("milestone_dismiss_button")
                ) {
                    Text("Claim & Continue", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SandboxUnlockedDialog(
    onDismiss: () -> Unit
) {
    val scale = remember { Animatable(0.65f) }
    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF101820),
            modifier = Modifier
                .fillMaxWidth()
                .scale(scale.value)
                .border(
                    2.dp,
                    Brush.linearGradient(listOf(BrandEmerald, BrandAmber, BrandCoral)),
                    RoundedCornerShape(26.dp)
                )
                .testTag("sandbox_unlocked_dialog")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(BrandEmerald, BrandViolet))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Unlimited Sandbox Unlocked",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "UNLIMITED SANDBOX UNLOCKED",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandEmerald,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "God-Mode Creator Studio",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Unlimited Creator Coins enabled. All Sandbox Follower Generator limits and coin deductions are permanently bypassed on your profile.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFC8D5E0),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sandbox_unlocked_dismiss_button")
                ) {
                    Text("Enter Unlimited Sandbox", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PremiumUnlockedCelebrationDialog(
    sourceLabel: String = "FameGram Premium Monthly",
    onDismiss: () -> Unit
) {
    val scale = remember { Animatable(0.65f) }
    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF150B26),
            modifier = Modifier
                .fillMaxWidth()
                .scale(scale.value)
                .border(
                    2.dp,
                    Brush.linearGradient(listOf(BrandGold, BrandAmber, BrandViolet)),
                    RoundedCornerShape(28.dp)
                )
                .testTag("premium_unlocked_dialog")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(BrandGold, BrandViolet))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "FameGram Premium Unlocked",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "FAMEGRAM PREMIUM ACTIVE",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandGold,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Welcome to VIP Status",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$sourceLabel is now active on your account. Enjoy unlimited AI DMs, posts, stories, likes, comments, VIP creator badges, and priority AI conversations.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD5C8EB),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandGold,
                        contentColor = Color(0xFF1A1002)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("premium_unlocked_dismiss_button")
                ) {
                    Text("Explore Premium Features", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun FeedSkeletonLoadingView(modifier: Modifier = Modifier) {
    val shimmerAlpha = remember { Animatable(0.35f) }
    LaunchedEffect(Unit) {
        while (true) {
            shimmerAlpha.animateTo(0.85f)
            shimmerAlpha.animateTo(0.35f)
        }
    }
    val blockColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha.value)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(blockColor)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(blockColor)
                    )
                }
            }
        }

        // Story tray shimmer
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(5) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(blockColor)
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(blockColor)
                    )
                }
            }
        }

        // Feed cards shimmer
        repeat(2) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(blockColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(blockColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(blockColor)
                )
            }
        }
    }
}

