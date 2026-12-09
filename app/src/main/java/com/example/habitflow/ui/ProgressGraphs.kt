package com.example.habitflow.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val weekdayShortLabels = listOf("M", "T", "W", "T", "F", "S", "S")
private val weekdayFullNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val hourlyTicks = listOf("12a", "6a", "12p", "6p", "11p")
private val guideFractions = floatArrayOf(0f, 0.5f, 1f)
private val trendShortDayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("E")
private val trendBlockDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d")
private val timeOfDayWindows = listOf(
    "Morning" to "5a–12p",
    "Afternoon" to "12p–5p",
    "Evening" to "5p–9p",
    "Night" to "9p–5a"
)

internal fun formatHourShort(hour: Int): String {
    val h = ((hour % 24) + 24) % 24
    return when {
        h == 0 -> "12 AM"
        h < 12 -> "$h AM"
        h == 12 -> "12 PM"
        else -> "${h - 12} PM"
    }
}

internal fun formatMinuteOfDay(totalMinutes: Int): String {
    val clamped = ((totalMinutes % 1440) + 1440) % 1440
    val hour24 = clamped / 60
    val min = clamped % 60
    val suffix = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "%d:%02d %s".format(hour12, min, suffix)
}

@Composable
internal fun ConsistencyTrendCard(
    values: List<Float>,
    monthly: Boolean,
    today: LocalDate,
    onToggleMonthly: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val labels = remember(monthly, today) {
        if (monthly) {
            (5 downTo 0).map { today.minusDays((it * 5).toLong()).format(trendBlockDateFormatter) }
        } else {
            (6 downTo 0).map { today.minusDays(it.toLong()).format(trendShortDayFormatter).take(1) }
        }
    }
    val avgPct = remember(values) {
        if (values.isEmpty()) 0 else (values.average() * 100.0).roundToInt()
    }

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Consistency trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "$avgPct% avg · ${if (monthly) "last 30 days" else "last 7 days"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TrendTogglePill("7d", selected = !monthly, onClick = { onToggleMonthly(false) })
                    TrendTogglePill("30d", selected = monthly, onClick = { onToggleMonthly(true) })
                }
            }

            SmoothAreaTrendChart(values = values)

            Row(Modifier.fillMaxWidth()) {
                values.forEachIndexed { idx, value ->
                    val isLast = idx == values.lastIndex
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(value * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                            color = if (isLast) palette.accentAmber else palette.textSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = labels.getOrElse(idx) { "" },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (isLast) palette.textPrimary else palette.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    val bg by animateColorAsState(
        targetValue = if (selected) palette.pureWhite else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(160),
        label = "trend toggle bg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) palette.obsidian else palette.textSecondary,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun SmoothAreaTrendChart(values: List<Float>) {
    val palette = PebbleTheme.palette
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "area chart progress"
    )

    val lineColor = palette.accentOrange
    val dotOuter = palette.pureWhite
    val fillBrush = remember(palette) {
        Brush.verticalGradient(
            listOf(
                palette.accentOrange.copy(alpha = 0.34f),
                palette.accentOrange.copy(alpha = 0.02f)
            )
        )
    }
    val guideColor = Color.White.copy(alpha = 0.09f)
    val linePath = remember { Path() }
    val fillPath = remember { Path() }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        val topPad = 8.dp.toPx()
        val bottomPad = 6.dp.toPx()
        val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val guideStroke = 1.dp.toPx()

        // Subtle horizontal 100%, 50%, 0% guide lines
        for (frac in guideFractions) {
            val y = topPad + usableHeight * frac
            drawLine(
                color = guideColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = guideStroke
            )
        }

        val count = values.size
        if (count == 0) return@Canvas

        val slot = size.width / count
        val currentProgress = progress
        fun pointX(i: Int) = i * slot + slot / 2f
        fun pointY(i: Int) = topPad + usableHeight * (1f - values[i].coerceIn(0f, 1f) * currentProgress)

        if (count >= 2) {
            linePath.reset()
            val firstX = pointX(0)
            val firstY = pointY(0)
            linePath.moveTo(firstX, firstY)
            var prevX = firstX
            var prevY = firstY
            for (i in 1 until count) {
                val curX = pointX(i)
                val curY = pointY(i)
                val midX = (prevX + curX) / 2f
                linePath.cubicTo(midX, prevY, midX, curY, curX, curY)
                prevX = curX
                prevY = curY
            }
            fillPath.reset()
            fillPath.addPath(linePath)
            fillPath.lineTo(prevX, topPad + usableHeight)
            fillPath.lineTo(firstX, topPad + usableHeight)
            fillPath.close()
            drawPath(path = fillPath, brush = fillBrush)
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        val latestOuterRadius = 4.5.dp.toPx()
        val regularRadius = 3.2.dp.toPx()
        val latestInnerRadius = 2.2.dp.toPx()
        for (idx in 0 until count) {
            val pt = Offset(pointX(idx), pointY(idx))
            val isLatest = idx == count - 1
            drawCircle(
                color = if (isLatest) dotOuter else lineColor,
                radius = if (isLatest) latestOuterRadius else regularRadius,
                center = pt
            )
            if (isLatest) {
                drawCircle(
                    color = lineColor,
                    radius = latestInnerRadius,
                    center = pt
                )
            }
        }
    }
}

@Composable
internal fun CompletionTimeCard(
    hourlyCompletions: List<Int>,
    timeOfDayCounts: List<Int>,
    peakHour: Int?,
    avgCompletionMinute: Int?,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val totalTimed = remember(timeOfDayCounts) { timeOfDayCounts.sum() }
    val maxHourCount = remember(hourlyCompletions) { (hourlyCompletions.maxOrNull() ?: 0).coerceAtLeast(1) }

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val animScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(480, easing = FastOutSlowInEasing),
        label = "hourly graph scale"
    )

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Completion time",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (avgCompletionMinute != null) {
                            "Avg ${formatMinuteOfDay(avgCompletionMinute)}"
                        } else {
                            "When you check off habits"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                if (peakHour != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder)
                    ) {
                        Text(
                            text = "Peak · ${formatHourShort(peakHour)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (totalTimed == 0) {
                // Clean minimal 24h empty state
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Canvas(Modifier.fillMaxWidth().height(54.dp)) {
                        val barCount = 24
                        val gap = 3.dp.toPx()
                        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                        for (h in 0 until barCount) {
                            val x = h * (barW + gap)
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.09f),
                                topLeft = Offset(x, size.height - 8.dp.toPx()),
                                size = Size(barW, 8.dp.toPx()),
                                cornerRadius = CornerRadius(4f)
                            )
                        }
                    }
                    Text(
                        text = "Complete a habit to start mapping your peak hours.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            } else {
                // 24-hour distribution bar chart
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val activeBrush = remember(palette) {
                        Brush.verticalGradient(listOf(palette.accentAmber, palette.accentOrange))
                    }
                    Canvas(Modifier.fillMaxWidth().height(88.dp)) {
                        val barCount = 24
                        val gap = 3.dp.toPx()
                        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                        val baselineY = size.height

                        for (h in 0 until barCount) {
                            val count = hourlyCompletions.getOrElse(h) { 0 }
                            val x = h * (barW + gap)
                            // Track
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.07f),
                                topLeft = Offset(x, 0f),
                                size = Size(barW, baselineY),
                                cornerRadius = CornerRadius(5f)
                            )
                            if (count > 0) {
                                val frac = (count.toFloat() / maxHourCount).coerceIn(0.14f, 1f) * animScale
                                val barH = (baselineY * frac).coerceAtLeast(4.dp.toPx())
                                val isPeak = h == peakHour
                                if (isPeak) {
                                    drawRoundRect(
                                        color = palette.pureWhite,
                                        topLeft = Offset(x, baselineY - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(5f)
                                    )
                                } else {
                                    drawRoundRect(
                                        brush = activeBrush,
                                        topLeft = Offset(x, baselineY - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(5f)
                                    )
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        hourlyTicks.forEach { tick ->
                            Text(
                                text = tick,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = palette.textMuted
                            )
                        }
                    }
                }

                // 4-window time-of-day breakdown
                val windowBarBrush = remember(palette) {
                    Brush.horizontalGradient(listOf(palette.accentOrange, palette.accentAmber))
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    timeOfDayWindows.forEachIndexed { idx, (windowName, hoursHint) ->
                        val count = timeOfDayCounts.getOrElse(idx) { 0 }
                        val pct = if (totalTimed == 0) 0 else (count * 100f / totalTimed).roundToInt()
                        val ratio = if (totalTimed == 0) 0f else count.toFloat() / totalTimed
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = windowName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (count > 0) palette.textPrimary else palette.textMuted,
                                modifier = Modifier.width(72.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.09f))
                            ) {
                                if (ratio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((ratio * animScale).coerceIn(0.04f, 1f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(windowBarBrush)
                                    )
                                }
                            }
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (pct > 0) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (pct > 0) palette.textPrimary else palette.textMuted,
                                modifier = Modifier.width(34.dp)
                            )
                            Text(
                                text = hoursHint,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = palette.textMuted,
                                modifier = Modifier.width(44.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WeekdayRhythmCard(
    weekdayRates: List<Float>,
    bestWeekday: Int?,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val animScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(460, easing = FastOutSlowInEasing),
        label = "weekday rhythm scale"
    )

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Weekly rhythm",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Completion rate by day",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                if (bestWeekday != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder)
                    ) {
                        Text(
                            text = "Best · ${weekdayFullNames.getOrElse(bestWeekday) { "" }}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            val bestBarBrush = remember(palette) {
                Brush.verticalGradient(listOf(palette.pureWhite, palette.accentAmber))
            }
            val regularBarBrush = remember(palette) {
                Brush.verticalGradient(listOf(palette.accentAmber, palette.accentOrange))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                (0..6).forEach { idx ->
                    val rate = weekdayRates.getOrElse(idx) { 0f }.coerceIn(0f, 1f)
                    val isBest = idx == bestWeekday && rate > 0f
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = "${(rate * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = if (isBest) FontWeight.Bold else FontWeight.Normal,
                            color = if (isBest) palette.accentAmber else palette.textMuted,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.56f)
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (rate > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight((rate * animScale).coerceIn(0.10f, 1f))
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isBest) bestBarBrush else regularBarBrush)
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = weekdayShortLabels[idx],
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isBest) FontWeight.Bold else FontWeight.Medium,
                            color = if (isBest) palette.pureWhite else palette.textMuted
                        )
                    }
                }
            }
        }
    }
}
