package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCopperGlow
import com.example.ui.theme.BrandCopperSoft
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandLiveRed
import com.example.ui.theme.BrandViolet
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

/**
 * Data slice for [AnimatedStackedDonutChart].
 */
data class DonutChartSegment(
    val label: String,
    val value: Long,
    val color: Color,
    val detailText: String = ""
)

/**
 * Pure, deterministic statistics calculations backing FameGram's animated charts.
 * Safe against empty series, negative inputs, NaN/Infinity, and 1B+ superstar scales.
 */
object StatisticsMath {

    fun normalizeSeries(points: List<Long>): List<Float> {
        if (points.isEmpty()) return listOf(0f, 0f)
        val sanitized = points.map { it.coerceAtLeast(0L) }
        val minVal = sanitized.minOrNull() ?: 0L
        val maxVal = sanitized.maxOrNull() ?: 0L
        val range = (maxVal - minVal).toDouble()
        if (range <= 0.0) {
            val flat = if (maxVal > 0L) 0.5f else 0.05f
            return if (sanitized.size == 1) listOf(flat, flat) else sanitized.map { flat }
        }
        val normalized = sanitized.map { ((it - minVal).toDouble() / range).toFloat().coerceIn(0f, 1f) }
        return if (normalized.size == 1) listOf(0f, normalized.first()) else normalized
    }

    fun computePercentDelta(previous: Long, current: Long): Double {
        val safePrev = previous.coerceAtLeast(0L)
        val safeCurr = current.coerceAtLeast(0L)
        if (safePrev == 0L) return if (safeCurr > 0L) 100.0 else 0.0
        val raw = ((safeCurr - safePrev).toDouble() / safePrev.toDouble()) * 100.0
        return raw.coerceIn(-999.9, 9999.9)
    }

    fun formatPercentDelta(deltaPct: Double): String {
        if (deltaPct.isNaN() || deltaPct.isInfinite()) return "0.0%"
        val clamped = deltaPct.coerceIn(-999.9, 9999.9)
        return when {
            clamped > 0.05 -> String.format(Locale.US, "+%.1f%%", clamped)
            clamped < -0.05 -> String.format(Locale.US, "%.1f%%", clamped)
            else -> "0.0%"
        }
    }

    fun computeDonutFractions(values: List<Long>): List<Float> {
        val sanitized = values.map { it.coerceAtLeast(0L) }
        val total = sanitized.sum()
        if (total <= 0L) return sanitized.map { 0f }
        return sanitized.map { (it.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f) }
    }

    fun computeMilestoneRatio(current: Long, target: Long): Float {
        if (target <= 0L) return 1f
        return (current.coerceAtLeast(0L).toDouble() / target.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    fun sampleIndexForTouchX(touchX: Float, width: Float, pointCount: Int): Int {
        if (pointCount <= 1 || width <= 0f) return 0
        val fraction = (touchX / width).coerceIn(0f, 1f)
        return (fraction * (pointCount - 1)).roundToInt().coerceIn(0, pointCount - 1)
    }

    fun computeEngagementRatePct(interactions: Long, reachOrFollowers: Long): Double {
        val safeInteractions = interactions.coerceAtLeast(0L)
        val denom = reachOrFollowers.coerceAtLeast(1L)
        return ((safeInteractions.toDouble() / denom.toDouble()) * 100.0).coerceIn(0.0, 99.9)
    }

    fun computeDeliverySuccessRatePct(sentCount: Int, totalCount: Int): Float {
        if (totalCount <= 0) return 1f
        return (sentCount.coerceIn(0, totalCount).toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    }
}

/**
 * Smoothly animates a compact count (e.g., 0 -> 14.2K -> 1.8M) whenever [targetValue] changes.
 */
@Composable
fun AnimatedCompactCounterText(
    targetValue: Long,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    style: TextStyle = MaterialTheme.typography.titleLarge,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    color: Color = MaterialTheme.colorScheme.onSurface,
    maxLines: Int = 1
) {
    val safeTarget = targetValue.coerceAtLeast(0L)
    val animatedFloat by animateFloatAsState(
        targetValue = safeTarget.toFloat(),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "compact_counter_anim"
    )
    val displayedValue = if (safeTarget > 100_000_000L) {
        safeTarget
    } else {
        animatedFloat.roundToLong().coerceAtLeast(0L)
    }
    Text(
        text = "$prefix${formatCompactCount(displayedValue)}$suffix",
        style = style,
        fontWeight = fontWeight,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Smoothly animates an exact comma-separated count (e.g., 0 -> 1 -> 5 -> 12 -> 25 -> 2,000,000)
 * whenever [targetValue] changes, optionally displaying a subtle live delta badge (+N / -N).
 */
@Composable
fun AnimatedExactCounterText(
    targetValue: Long,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    style: TextStyle = MaterialTheme.typography.titleMedium,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    color: Color = MaterialTheme.colorScheme.onSurface,
    maxLines: Int = 1,
    showLiveDelta: Boolean = false
) {
    val safeTarget = targetValue.coerceAtLeast(0L)
    var previousValue by remember { mutableStateOf(safeTarget) }
    var lastDelta by remember { mutableStateOf(0L) }
    LaunchedEffect(safeTarget) {
        if (safeTarget != previousValue) {
            lastDelta = safeTarget - previousValue
            previousValue = safeTarget
        }
    }
    val animatedFloat by animateFloatAsState(
        targetValue = safeTarget.toFloat(),
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "exact_counter_anim"
    )
    val displayedValue = if (safeTarget > 50_000_000L) {
        safeTarget
    } else {
        animatedFloat.roundToLong().coerceAtLeast(0L)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "$prefix${com.example.core.formatExactNumber(displayedValue)}$suffix",
            style = style,
            fontWeight = fontWeight,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
        if (showLiveDelta && lastDelta != 0L) {
            LiveStatDeltaPill(delta = lastDelta)
        }
    }
}

/**
 * Subtle increase/decrease indicator pill for genuine live statistics changes (e.g., +1,284).
 */
@Composable
fun LiveStatDeltaPill(
    delta: Long,
    modifier: Modifier = Modifier
) {
    if (delta == 0L) return
    val isPositive = delta > 0L
    val accent = if (isPositive) BrandEmerald else BrandLiveRed
    val label = if (isPositive) "+${com.example.core.formatExactNumber(delta)}" else com.example.core.formatExactNumber(delta)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

/**
 * Professional editorial KPI stat tile with icon badge, animated counter,
 * optional delta pill, and optional mini trend sparkline.
 */
@Composable
fun AnimatedStatKpiCard(
    label: String,
    valueText: String? = null,
    numericValue: Long? = null,
    numericPrefix: String = "",
    numericSuffix: String = "",
    icon: ImageVector? = null,
    accentColor: Color = BrandCopper,
    deltaBadge: String? = null,
    deltaPositive: Boolean = true,
    sparklinePoints: List<Long> = emptyList(),
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = accentColor.copy(alpha = 0.24f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(accentColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!deltaBadge.isNullOrBlank()) {
                    val pillColor = if (deltaPositive) BrandEmerald else BrandLiveRed
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pillColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = deltaBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = pillColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (numericValue != null) {
                AnimatedCompactCounterText(
                    targetValue = numericValue,
                    prefix = numericPrefix,
                    suffix = numericSuffix,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Text(
                    text = valueText.orEmpty(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (sparklinePoints.size >= 2) {
                MiniSparkline(
                    points = sparklinePoints,
                    lineColor = accentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                )
            }
        }
    }
}

/**
 * Compact animated sparkline suitable for KPI tiles and live telemetry drawers.
 */
@Composable
fun MiniSparkline(
    points: List<Long>,
    lineColor: Color = BrandCopper,
    modifier: Modifier = Modifier
) {
    val reveal = remember(points.size) { Animatable(0f) }
    LaunchedEffect(points) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }
    val normalized = remember(points) { StatisticsMath.normalizeSeries(points) }

    Canvas(modifier = modifier) {
        if (normalized.size < 2) return@Canvas
        val pad = 3.dp.toPx()
        val w = (size.width - pad * 2).coerceAtLeast(1f)
        val h = (size.height - pad * 2).coerceAtLeast(1f)

        val coords = normalized.mapIndexed { idx, norm ->
            val x = pad + (idx.toFloat() / (normalized.size - 1).coerceAtLeast(1)) * w
            val y = pad + h * (1f - norm)
            Offset(x, y)
        }
        val path = buildSmoothPath(coords)
        clipRect(right = size.width * reveal.value) {
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        val last = coords.last()
        if (reveal.value > 0.92f) {
            drawCircle(color = lineColor, radius = 3.dp.toPx(), center = last)
        }
    }
}

/**
 * Smooth Cubic-Bezier Area Chart with left-to-right sweep reveal, dashed reference gridlines,
 * Y-axis compact labels, peak indicator, and interactive touch/drag scrubber tooltip.
 */
@Composable
fun InteractiveGrowthAreaChart(
    points: List<Long>,
    pointLabels: List<String> = emptyList(),
    unitLabel: String = "followers",
    accentGradient: List<Color> = listOf(BrandGold, BrandCopper, BrandViolet),
    modifier: Modifier = Modifier
) {
    val chartData = remember(points) {
        when {
            points.isEmpty() -> listOf(0L, 0L)
            points.size == 1 -> listOf(0L, points.first().coerceAtLeast(0L))
            else -> points.map { it.coerceAtLeast(0L) }
        }
    }
    val minVal = remember(chartData) { chartData.minOrNull() ?: 0L }
    val maxVal = remember(chartData) { (chartData.maxOrNull() ?: 1L).coerceAtLeast(minVal + 1L) }
    val midVal = remember(minVal, maxVal) { minVal + (maxVal - minVal) / 2L }

    var selectedIdx by remember(chartData) { mutableIntStateOf(-1) }
    val sweepProgress = remember(chartData) { Animatable(0f) }
    LaunchedEffect(chartData) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
        )
    }

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val activeIdx = selectedIdx.takeIf { it in chartData.indices }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Interactive scrubber readout header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val shownIdx = activeIdx ?: chartData.lastIndex
            val shownValue = chartData[shownIdx]
            val shownPointLabel = pointLabels.getOrNull(shownIdx) ?: "Point ${shownIdx + 1}"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (activeIdx != null) BrandGold else BrandCopper)
                )
                Text(
                    text = if (activeIdx != null) {
                        "$shownPointLabel: ${formatCompactCount(shownValue)} $unitLabel"
                    } else {
                        "Peak ${formatCompactCount(chartData.maxOrNull() ?: 0L)} • Tap or drag chart"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (activeIdx != null) BrandGold else labelColor,
                    fontWeight = if (activeIdx != null) FontWeight.Bold else FontWeight.Medium
                )
            }
            AnimatedVisibility(visible = activeIdx != null, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandCopperSoft,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { selectedIdx = -1 }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact Y-axis scale column
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .height(144.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(formatCompactCount(maxVal), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = labelColor)
                Text(formatCompactCount(midVal), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = labelColor)
                Text(formatCompactCount(minVal), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = labelColor)
            }

            Spacer(modifier = Modifier.width(6.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .pointerInput(chartData) {
                        detectTapGestures { offset ->
                            selectedIdx = StatisticsMath.sampleIndexForTouchX(
                                touchX = offset.x,
                                width = size.width.toFloat(),
                                pointCount = chartData.size
                            )
                        }
                    }
                    .pointerInput(chartData) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, _ ->
                                selectedIdx = StatisticsMath.sampleIndexForTouchX(
                                    touchX = change.position.x,
                                    width = size.width.toFloat(),
                                    pointCount = chartData.size
                                )
                            }
                        )
                    }
                    .testTag("interactive_growth_area_chart")
            ) {
                val padH = 10.dp.toPx()
                val padV = 12.dp.toPx()
                val plotW = (size.width - padH * 2).coerceAtLeast(1f)
                val plotH = (size.height - padV * 2).coerceAtLeast(1f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                for (i in 0..2) {
                    val y = padV + plotH * (i / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(padH, y),
                        end = Offset(size.width - padH, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }

                val range = (maxVal - minVal).toDouble().coerceAtLeast(1.0)
                val coords = chartData.mapIndexed { idx, value ->
                    val x = padH + (idx.toFloat() / (chartData.size - 1).coerceAtLeast(1)) * plotW
                    val norm = ((value - minVal).toDouble() / range).toFloat().coerceIn(0f, 1f)
                    val y = padV + plotH * (1f - norm)
                    Offset(x, y)
                }

                val smoothLine = buildSmoothPath(coords)
                val fillPath = Path().apply {
                    addPath(smoothLine)
                    lineTo(coords.last().x, padV + plotH)
                    lineTo(coords.first().x, padV + plotH)
                    close()
                }

                val revealRight = padH + plotW * sweepProgress.value + padH
                clipRect(right = revealRight) {
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                BrandCopper.copy(alpha = 0.34f),
                                BrandViolet.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            startY = padV,
                            endY = padV + plotH
                        )
                    )
                    drawPath(
                        path = smoothLine,
                        brush = Brush.horizontalGradient(accentGradient),
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                val highlightIndex = activeIdx ?: coords.lastIndex
                if (highlightIndex in coords.indices && sweepProgress.value > 0.75f) {
                    val pt = coords[highlightIndex]
                    if (activeIdx != null) {
                        drawLine(
                            color = BrandGold.copy(alpha = 0.7f),
                            start = Offset(pt.x, padV),
                            end = Offset(pt.x, padV + plotH),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }
                    drawCircle(color = BrandCopperGlow.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = pt)
                    drawCircle(color = BrandCopper, radius = 5.dp.toPx(), center = pt)
                    drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = pt)
                }
            }
        }
    }
}

/**
 * Multi-segment animated Donut Chart with center summary callout and interactive tap-to-inspect legend.
 */
@Composable
fun AnimatedStackedDonutChart(
    segments: List<DonutChartSegment>,
    centerValueText: String,
    centerLabel: String,
    ringSize: Dp = 148.dp,
    strokeWidth: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    val nonZeroSegments = remember(segments) { segments.filter { it.value > 0L } }
    val fractions = remember(nonZeroSegments) {
        StatisticsMath.computeDonutFractions(nonZeroSegments.map { it.value })
    }
    var selectedSegmentIdx by remember(nonZeroSegments) { mutableIntStateOf(-1) }

    val reveal = remember(nonZeroSegments) { Animatable(0f) }
    LaunchedEffect(nonZeroSegments) {
        reveal.snapTo(0f)
        reveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
        )
    }

    val activeSeg = selectedSegmentIdx.takeIf { it in nonZeroSegments.indices }?.let { nonZeroSegments[it] }
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(ringSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = strokeWidth.toPx()
                val diameter = (size.minDimension - strokePx).coerceAtLeast(1f)
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                // Empty/base track ring
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                if (nonZeroSegments.isNotEmpty()) {
                    val gapDegrees = if (nonZeroSegments.size > 1) 4f else 0f
                    var startAngle = -90f
                    nonZeroSegments.forEachIndexed { idx, seg ->
                        val targetSweep = (360f * fractions[idx] - gapDegrees).coerceAtLeast(3f)
                        val animatedSweep = targetSweep * reveal.value
                        val isHighlighted = selectedSegmentIdx == -1 || selectedSegmentIdx == idx
                        val segStroke = if (selectedSegmentIdx == idx) strokePx * 1.18f else strokePx
                        drawArc(
                            color = seg.color.copy(alpha = if (isHighlighted) 1f else 0.35f),
                            startAngle = startAngle,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = segStroke, cap = StrokeCap.Butt)
                        )
                        startAngle += 360f * fractions[idx]
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 14.dp)
            ) {
                Text(
                    text = activeSeg?.let { formatCompactCount(it.value) } ?: centerValueText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = activeSeg?.color ?: MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = activeSeg?.label ?: centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (segments.isEmpty() || nonZeroSegments.isEmpty()) {
                Text(
                    text = "No activity recorded yet. Start publishing or interacting to populate live breakdowns.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                nonZeroSegments.forEachIndexed { idx, seg ->
                    val pct = (fractions[idx] * 100f).roundToInt()
                    val isSelected = selectedSegmentIdx == idx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) seg.color.copy(alpha = 0.16f) else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedSegmentIdx = if (selectedSegmentIdx == idx) -1 else idx
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(seg.color)
                                )
                                Text(
                                    text = seg.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${formatCompactCount(seg.value)} ($pct%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = seg.color
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Spring-animated vertical bar chart with tap-to-highlight bar selection and exact value badges.
 */
@Composable
fun AnimatedVerticalBarChart(
    labels: List<String>,
    values: List<Long>,
    barColors: List<Color> = listOf(BrandCopper, BrandGold, BrandEmerald, BrandViolet, BrandCopperSoft),
    modifier: Modifier = Modifier
) {
    val safeValues = remember(values) { values.map { it.coerceAtLeast(0L) } }
    val maxVal = (safeValues.maxOrNull() ?: 1L).coerceAtLeast(1L)
    var selectedIdx by remember(safeValues) { mutableIntStateOf(-1) }

    val reveal = remember(safeValues) { Animatable(0f) }
    LaunchedEffect(safeValues) {
        reveal.snapTo(0f)
        reveal.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Active bar summary line
        val activeLabel = selectedIdx.takeIf { it in labels.indices }?.let { idx ->
            "${labels[idx]}: ${formatCompactCount(safeValues.getOrElse(idx) { 0L })}"
        }
        if (activeLabel != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = BrandCopper.copy(alpha = 0.16f)
            ) {
                Text(
                    text = activeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Value labels above bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            safeValues.forEachIndexed { idx, v ->
                val isSelected = selectedIdx == idx
                Text(
                    text = formatCompactCount(v),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isSelected) BrandGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .pointerInput(safeValues) {
                    detectTapGestures { offset ->
                        val count = safeValues.size.coerceAtLeast(1)
                        val slotW = size.width.toFloat() / count
                        val idx = (offset.x / slotW).toInt().coerceIn(0, count - 1)
                        selectedIdx = if (selectedIdx == idx) -1 else idx
                    }
                }
        ) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            for (i in 0..2) {
                val y = size.height * (i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash
                )
            }

            val count = safeValues.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.52f).coerceAtMost(38.dp.toPx())
            val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())

            safeValues.forEachIndexed { idx, v ->
                val baseRatio = (v.toDouble() / maxVal.toDouble()).toFloat().coerceIn(0.05f, 1f)
                val barH = (size.height * baseRatio * reveal.value).coerceAtLeast(6.dp.toPx())
                val left = idx * slotW + (slotW - barW) / 2f
                val top = size.height - barH
                val topColor = barColors[idx % barColors.size]
                val dimmed = selectedIdx != -1 && selectedIdx != idx
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            topColor.copy(alpha = if (dimmed) 0.35f else 1f),
                            topColor.copy(alpha = if (dimmed) 0.14f else 0.48f)
                        ),
                        startY = top,
                        endY = size.height
                    ),
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = corner
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            labels.forEachIndexed { idx, lbl ->
                val isSelected = selectedIdx == idx
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedIdx = if (selectedIdx == idx) -1 else idx },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Animated horizontal metric progress bar with rounded gradient fill, luminous cap, and readout label.
 */
@Composable
fun AnimatedHorizontalMetricBar(
    label: String,
    progress: Float,
    valueText: String,
    barColor: Color = BrandCopper,
    secondaryColor: Color = BrandGold,
    barHeight: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "horizontal_metric_bar"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = barColor
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(50))
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackColor, cornerRadius = radius)
            val fillWidth = (size.width * animatedProgress).coerceAtLeast(if (animatedProgress > 0f) size.height else 0f)
            if (fillWidth > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(barColor, secondaryColor)),
                    size = Size(fillWidth, size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

/**
 * Compact circular completion ring for Tasks/Milestones/Admin health cards.
 */
@Composable
fun AnimatedMiniCompletionRing(
    progress: Float,
    centerText: String,
    accentColor: Color = BrandEmerald,
    ringSize: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "mini_completion_ring"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 6.dp.toPx()
            val diameter = (size.minDimension - strokePx).coerceAtLeast(1f)
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(accentColor, BrandGold, accentColor)
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0.04f) {
                val angleRad = ((-90f + 360f * animatedProgress) * PI / 180.0)
                val radius = diameter / 2f
                val endX = size.width / 2f + (radius * cos(angleRad)).toFloat()
                val endY = size.height / 2f + (radius * sin(angleRad)).toFloat()
                drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = Offset(endX, endY))
            }
        }
        Text(
            text = centerText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun buildSmoothPath(coords: List<Offset>): Path {
    return Path().apply {
        if (coords.isEmpty()) return@apply
        moveTo(coords.first().x, coords.first().y)
        if (coords.size == 2) {
            lineTo(coords[1].x, coords[1].y)
            return@apply
        }
        for (i in 1 until coords.size) {
            val prev = coords[i - 1]
            val curr = coords[i]
            val controlX = (prev.x + curr.x) / 2f
            cubicTo(controlX, prev.y, controlX, curr.y, curr.x, curr.y)
        }
    }
}
