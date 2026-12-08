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
    val shortDayFormatter = remember { DateTimeFormatter.ofPattern("E") }
    val blockDateFormatter = remember { DateTimeFormatter.ofPattern("M/d") }
    val labels = remember(monthly, today) {
        if (monthly) {
            (5 downTo 0).map { today.minusDays((it * 5).toLong()).format(blockDateFormatter) }
        } else {
            (6 downTo 0).map { today.minusDays(it.toLong()).format(shortDayFormatter).take(1) }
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

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        val topPad = 8.dp.toPx()
        val bottomPad = 6.dp.toPx()
        val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        // Subtle horizontal 100%, 50%, 0% guide lines
        listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = topPad + usableHeight * frac
            drawLine(
                color = guideColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        if (values.isEmpty()) return@Canvas

        val count = values.size
        val slot = size.width / count
        val points = values.mapIndexed { i, raw ->
            val v = (raw.coerceIn(0f, 1f) * progress)
            Offset(
                x = i * slot + slot / 2f,
                y = topPad + usableHeight * (1f - v)
            )
        }

        if (points.size >= 2) {
            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, topPad + usableHeight)
                lineTo(points.first().x, topPad + usableHeight)
                close()
            }
            drawPath(path = fillPath, brush = fillBrush)
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        points.forEachIndexed { idx, pt ->
            val isLatest = idx == points.lastIndex
            drawCircle(
                color = if (isLatest) dotOuter else lineColor,
                radius = if (isLatest) 4.5.dp.toPx() else 3.2.dp.toPx(),
                center = pt
            )
            if (isLatest) {
                drawCircle(
                    color = lineColor,
                    radius = 2.2.dp.toPx(),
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
                        listOf("12a", "6a", "12p", "6p", "11p").forEach { tick ->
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
                                            .background(
                                                Brush.horizontalGradient(listOf(palette.accentOrange, palette.accentAmber))
                                            )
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
                                        .background(
                                            if (isBest) {
                                                Brush.verticalGradient(listOf(palette.pureWhite, palette.accentAmber))
                                            } else {
                                                Brush.verticalGradient(listOf(palette.accentAmber, palette.accentOrange))
                                            }
                                        )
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
