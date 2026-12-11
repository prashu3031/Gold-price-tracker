package com.example.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GoldSnapshot
import com.example.data.HistoricalPoint
import com.example.data.Karat
import com.example.data.Market
import com.example.data.PriceFormatter
import com.example.data.WeightUnit
import com.example.ui.theme.LocalGoldColors
import com.example.ui.theme.MonoTextStyles
import kotlin.math.roundToInt

/**
 * Interactive historical price line chart with smooth cubic Bezier curve,
 * gradient area fill, and full touch/drag scrubbing crosshair.
 */
@Composable
fun InteractivePriceHistoryChart(
    points: List<HistoricalPoint>,
    market: Market,
    karat: Karat,
    weightUnit: WeightUnit,
    includeIndiaTax: Boolean,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val goldColors = LocalGoldColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val showInr = market != Market.USA
    val values = remember(points, showInr, karat, weightUnit, includeIndiaTax) {
        points.map { pt ->
            if (showInr) pt.priceInr(karat, weightUnit.grams, includeIndiaTax)
            else pt.priceUsd(karat, weightUnit.grams)
        }
    }

    var selectedIndex by remember(points, market, karat, weightUnit) { mutableStateOf<Int?>(null) }
    val revealProgress = remember(points, market, karat, weightUnit) { Animatable(0f) }
    LaunchedEffect(points, market, karat, weightUnit) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (isLoading && points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = primaryColor,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Loading market history...",
                        style = MaterialTheme.typography.bodySmall,
                        color = onSurfaceVariant
                    )
                }
            }
            return
        }

        if (values.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Historical chart unavailable offline",
                    style = MaterialTheme.typography.bodyMedium,
                    color = onSurfaceVariant
                )
            }
            return
        }

        val activeIdx = (selectedIndex ?: values.lastIndex).coerceIn(0, values.lastIndex)
        val activeValue = values[activeIdx]
        val firstValue = values.first()
        val delta = activeValue - firstValue
        val deltaPct = if (firstValue > 0.0) (delta / firstValue) * 100.0 else 0.0
        val isPositive = delta >= 0.0
        val trendColor = if (isPositive) goldColors.gain else goldColors.loss

        val minVal = values.min()
        val maxVal = values.max()
        val span = (maxVal - minVal).coerceAtLeast(maxVal * 0.005)
        val paddedMin = minVal - span * 0.12
        val paddedMax = maxVal + span * 0.12

        // Scrubbed / active point summary bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                val activePoint = points[activeIdx]
                val headerLabel = if (selectedIndex != null) {
                    if (activePoint.dateIso.contains(":")) activePoint.dateIso
                    else "${activePoint.label} (${activePoint.dateIso})"
                } else {
                    "Latest • ${karat.label} (${weightUnit.label})"
                }
                Text(
                    text = headerLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (showInr) PriceFormatter.formatInr(activeValue)
                    else PriceFormatter.formatUsd(activeValue),
                    style = MonoTextStyles.CardPrice,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isPositive) goldColors.gainContainer else goldColors.lossContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = PriceFormatter.formatSignedPercent(deltaPct),
                        style = MonoTextStyles.Badge,
                        color = trendColor
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (selectedIndex != null) "Touch & drag chart" else "Range High ${
                        if (showInr) PriceFormatter.formatInr(maxVal) else PriceFormatter.formatUsd(maxVal, false)
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = onSurfaceVariant
                )
            }
        }

        // Main interactive Canvas line chart
        val lineColor = if (showInr) goldColors.indiaLine else goldColors.usaLine
        val gridColor = goldColors.chartGrid

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(188.dp)
                .testTag("history_line_chart")
                .pointerInput(values) {
                    detectTapGestures(
                        onTap = { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * (values.size - 1))
                                .roundToInt()
                                .coerceIn(0, values.lastIndex)
                            selectedIndex = if (selectedIndex == idx) null else idx
                        }
                    )
                }
                .pointerInput(values) {
                    detectHorizontalDragGestures(
                        onDragEnd = { /* keep last selected point visible until tapped again */ },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (values.size - 1))
                                .roundToInt()
                                .coerceIn(0, values.lastIndex)
                            selectedIndex = idx
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topPad = 14.dp.toPx()
                val bottomPad = 14.dp.toPx()
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val chartW = size.width.coerceAtLeast(1f)
                val stepX = chartW / (values.size - 1).coerceAtLeast(1)

                // Horizontal dashed grid lines
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
                for (row in 0..3) {
                    val y = topPad + (chartH * row / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(chartW, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }

                val coords = values.mapIndexed { i, v ->
                    val normY = ((v - paddedMin) / (paddedMax - paddedMin).coerceAtLeast(0.0001)).toFloat()
                    val x = i * stepX
                    val y = topPad + chartH * (1f - normY)
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }

                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, topPad + chartH)
                    lineTo(coords.first().x, topPad + chartH)
                    close()
                }

                clipRect(right = chartW * revealProgress.value) {
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.30f),
                                lineColor.copy(alpha = 0.04f),
                                Color.Transparent
                            ),
                            startY = topPad,
                            endY = topPad + chartH
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Active / scrubbed point crosshair & glowing node
                val activeCoord = coords[activeIdx]
                if (selectedIndex != null) {
                    drawLine(
                        color = lineColor.copy(alpha = 0.55f),
                        start = Offset(activeCoord.x, topPad),
                        end = Offset(activeCoord.x, topPad + chartH),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                drawCircle(
                    color = lineColor.copy(alpha = 0.25f),
                    radius = 10.dp.toPx(),
                    center = activeCoord
                )
                drawCircle(
                    color = surfaceColor,
                    radius = 5.5.dp.toPx(),
                    center = activeCoord
                )
                drawCircle(
                    color = lineColor,
                    radius = 3.8.dp.toPx(),
                    center = activeCoord
                )
            }
        }

        // X-axis date labels + Min/Max footer
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val midIndex = points.size / 2
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant
            )
            Text(
                text = points[midIndex].label,
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant
            )
            Text(
                text = points.last().label,
                style = MaterialTheme.typography.labelSmall,
                color = primaryColor
            )
        }
    }
}

/**
 * Dual-line percentage growth comparison chart: India (INR) vs USA (USD)
 * showing currency depreciation impact on Indian gold returns over time.
 */
@Composable
fun IndiaVsUsaComparisonChart(
    points: List<HistoricalPoint>,
    modifier: Modifier = Modifier
) {
    val goldColors = LocalGoldColors.current
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    if (points.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Loading India vs USA trend...",
                style = MaterialTheme.typography.bodySmall,
                color = onSurfaceVariant
            )
        }
        return
    }

    val baseInr = points.first().xauInrPerOz
    val baseUsd = points.first().xauUsdPerOz
    val inrPctSeries = remember(points) {
        points.map { if (baseInr > 0) ((it.xauInrPerOz - baseInr) / baseInr) * 100.0 else 0.0 }
    }
    val usdPctSeries = remember(points) {
        points.map { if (baseUsd > 0) ((it.xauUsdPerOz - baseUsd) / baseUsd) * 100.0 else 0.0 }
    }

    var scrubbedIdx by remember(points) { mutableStateOf<Int?>(null) }
    val activeIdx = (scrubbedIdx ?: points.lastIndex).coerceIn(0, points.lastIndex)
    val activeInrPct = inrPctSeries[activeIdx]
    val activeUsdPct = usdPctSeries[activeIdx]
    val activeFx = points[activeIdx].usdToInr

    val combined = inrPctSeries + usdPctSeries
    val minPct = combined.min()
    val maxPct = combined.max()
    val span = (maxPct - minPct).coerceAtLeast(1.0)
    val low = minPct - span * 0.15
    val high = maxPct + span * 0.15

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend & scrubbed values
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendPill(
                    color = goldColors.indiaLine,
                    label = "India INR",
                    value = PriceFormatter.formatSignedPercent(activeInrPct)
                )
                LegendPill(
                    color = goldColors.usaLine,
                    label = "USA USD",
                    value = PriceFormatter.formatSignedPercent(activeUsdPct)
                )
            }
            Text(
                text = "₹${String.format(java.util.Locale.US, "%.2f", activeFx)}/$",
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant
            )
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .testTag("india_vs_usa_chart")
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val idx = ((offset.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                            .roundToInt()
                            .coerceIn(0, points.lastIndex)
                        scrubbedIdx = if (scrubbedIdx == idx) null else idx
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                            .roundToInt()
                            .coerceIn(0, points.lastIndex)
                        scrubbedIdx = idx
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val chartW = size.width.coerceAtLeast(1f)
                val stepX = chartW / (points.size - 1).coerceAtLeast(1)

                fun yFor(pct: Double): Float {
                    val norm = ((pct - low) / (high - low).coerceAtLeast(0.01)).toFloat()
                    return topPad + chartH * (1f - norm)
                }

                // Zero baseline
                if (0.0 in low..high) {
                    val zeroY = yFor(0.0)
                    drawLine(
                        color = goldColors.chartGrid.copy(alpha = 0.45f),
                        start = Offset(0f, zeroY),
                        end = Offset(chartW, zeroY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }

                fun buildSmoothPath(series: List<Double>): Pair<Path, List<Offset>> {
                    val pts = series.mapIndexed { i, pct -> Offset(i * stepX, yFor(pct)) }
                    val path = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 0 until pts.lastIndex) {
                            val p0 = pts[i]
                            val p1 = pts[i + 1]
                            val cx = (p0.x + p1.x) / 2f
                            cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        }
                    }
                    return path to pts
                }

                val (usaPath, usaCoords) = buildSmoothPath(usdPctSeries)
                val (indiaPath, indiaCoords) = buildSmoothPath(inrPctSeries)

                drawPath(
                    path = usaPath,
                    color = goldColors.usaLine,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = indiaPath,
                    color = goldColors.indiaLine,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active point markers
                val inPt = indiaCoords[activeIdx]
                val usPt = usaCoords[activeIdx]
                if (scrubbedIdx != null) {
                    drawLine(
                        color = onSurfaceVariant.copy(alpha = 0.35f),
                        start = Offset(inPt.x, topPad),
                        end = Offset(inPt.x, topPad + chartH),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }
                drawCircle(color = surfaceColor, radius = 5.dp.toPx(), center = usPt)
                drawCircle(color = goldColors.usaLine, radius = 3.5.dp.toPx(), center = usPt)
                drawCircle(color = surfaceColor, radius = 5.dp.toPx(), center = inPt)
                drawCircle(color = goldColors.indiaLine, radius = 3.5.dp.toPx(), center = inPt)
            }
        }

        Spacer(Modifier.height(6.dp))
        val spreadDiff = activeInrPct - activeUsdPct
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points[activeIdx].label,
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant
            )
            Text(
                text = "FX Spread Impact: ${PriceFormatter.formatSignedPercent(spreadDiff)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (spreadDiff >= 0) goldColors.indiaLine else goldColors.usaLine
            )
        }
    }
}

@Composable
private fun LegendPill(
    color: Color,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "$label ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoTextStyles.Badge,
            color = color
        )
    }
}

/**
 * Grouped bar chart comparing 10g vs 8g (1 Sovereign) across 24K, 22K, and 18K gold.
 */
@Composable
fun KaratWeightBarChart(
    snapshot: GoldSnapshot,
    market: Market,
    includeIndiaTax: Boolean,
    modifier: Modifier = Modifier
) {
    val goldColors = LocalGoldColors.current
    val showInr = market != Market.USA
    val karats = listOf(Karat.K24, Karat.K22, Karat.K18)
    var selectedKaratIdx by remember { mutableIntStateOf(0) }

    val maxPrice = if (showInr) {
        snapshot.priceInr(Karat.K24, 10.0, includeIndiaTax)
    } else {
        snapshot.priceUsd(Karat.K24, 10.0)
    }.coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BarLegendDot(color = goldColors.gold24k, label = "10g")
                BarLegendDot(color = goldColors.gold22k, label = "8g (1 Sov)")
            }
            val focusedKarat = karats[selectedKaratIdx]
            val p10 = if (showInr) snapshot.priceInr(focusedKarat, 10.0, includeIndiaTax)
            else snapshot.priceUsd(focusedKarat, 10.0)
            val p8 = if (showInr) snapshot.priceInr(focusedKarat, 8.0, includeIndiaTax)
            else snapshot.priceUsd(focusedKarat, 8.0)
            Text(
                text = "${focusedKarat.label}: ${
                    if (showInr) "${PriceFormatter.formatInr(p10)} / ${PriceFormatter.formatInr(p8)}"
                    else "${PriceFormatter.formatUsd(p10, false)} / ${PriceFormatter.formatUsd(p8, false)}"
                }",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            karats.forEachIndexed { idx, karat ->
                val price10g = if (showInr) snapshot.priceInr(karat, 10.0, includeIndiaTax)
                else snapshot.priceUsd(karat, 10.0)
                val price8g = if (showInr) snapshot.priceInr(karat, 8.0, includeIndiaTax)
                else snapshot.priceUsd(karat, 8.0)

                val frac10 by animateFloatAsState(
                    targetValue = (price10g / maxPrice).toFloat().coerceIn(0.1f, 1f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "bar10_$idx"
                )
                val frac8 by animateFloatAsState(
                    targetValue = (price8g / maxPrice).toFloat().coerceIn(0.1f, 1f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "bar8_$idx"
                )

                val isSelected = selectedKaratIdx == idx
                val baseBarColor = when (karat) {
                    Karat.K24 -> goldColors.gold24k
                    Karat.K22 -> goldColors.gold22k
                    Karat.K18 -> goldColors.gold18k
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else Color.Transparent
                        )
                        .clickable { selectedKaratIdx = idx }
                        .padding(vertical = 6.dp, horizontal = 6.dp)
                        .testTag("karat_bar_${karat.label.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(94.dp)
                    ) {
                        val barW = (size.width * 0.30f).coerceAtMost(24.dp.toPx())
                        val gap = 6.dp.toPx()
                        val startX = (size.width - (barW * 2 + gap)) / 2f
                        val h10 = size.height * frac10
                        val h8 = size.height * frac8
                        val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                        // 10g bar
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(baseBarColor, baseBarColor.copy(alpha = 0.55f))
                            ),
                            topLeft = Offset(startX, size.height - h10),
                            size = Size(barW, h10),
                            cornerRadius = radius
                        )
                        // 8g bar
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    baseBarColor.copy(alpha = 0.70f),
                                    baseBarColor.copy(alpha = 0.30f)
                                )
                            ),
                            topLeft = Offset(startX + barW + gap, size.height - h8),
                            size = Size(barW, h8),
                            cornerRadius = radius
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = karat.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) baseBarColor else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = karat.subtitle.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Donut chart for Calculator screen breaking down Gold Value, Making Charges, and Tax/GST.
 */
@Composable
fun CostBreakdownDonutChart(
    goldValue: Double,
    makingValue: Double,
    taxValue: Double,
    centerLabel: String,
    modifier: Modifier = Modifier
) {
    val goldColors = LocalGoldColors.current
    val total = (goldValue + makingValue + taxValue).coerceAtLeast(0.01)
    val goldSweep = ((goldValue / total) * 360.0).toFloat()
    val makingSweep = ((makingValue / total) * 360.0).toFloat()
    val taxSweep = ((taxValue / total) * 360.0).toFloat()

    Box(
        modifier = modifier.size(148.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 16.dp.toPx()
            val inset = strokeW / 2f
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            val topLeft = Offset(inset, inset)

            var start = -90f
            drawArc(
                color = goldColors.gold24k,
                startAngle = start,
                sweepAngle = goldSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt)
            )
            start += goldSweep
            if (makingSweep > 0.5f) {
                drawArc(
                    color = goldColors.usaLine,
                    startAngle = start,
                    sweepAngle = makingSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                )
                start += makingSweep
            }
            if (taxSweep > 0.5f) {
                drawArc(
                    color = goldColors.gold18k,
                    startAngle = start,
                    sweepAngle = taxSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "TOTAL",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = centerLabel,
                style = MonoTextStyles.CompactPrice,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
