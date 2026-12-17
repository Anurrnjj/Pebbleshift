package com.example.habitflow.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habitflow.data.Habit
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val revampShortDayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("E")
private val revampBlockDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d")
private val revampWeekdayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
private val revampWeekdayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val revampHourlyTicks = listOf("12a", "6a", "12p", "6p", "11p")
private val revampTimeWindows = listOf(
    "Morning" to "5a–12p",
    "Afternoon" to "12p–5p",
    "Evening" to "5p–9p",
    "Night" to "9p–5a"
)

/**
 * Atomic Habits "Never Miss Twice" priority alert — only appears when at least one active
 * habit missed its previous scheduled day and hasn't been completed today.
 */
@Composable
internal fun NeverMissTwiceCard(
    comebackHabits: List<Habit>,
    modifier: Modifier = Modifier
) {
    if (comebackHabits.isEmpty()) return
    val palette = PebbleTheme.palette
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        smoked = true,
        borderBrush = palette.accentRimBorder
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    tint = palette.accentAmber,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Never miss twice",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentAmber
                )
            }
            Text(
                text = "Missing once is an accident. Do even the 2-minute version today to keep the identity alive.",
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = palette.textSecondary
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                comebackHabits.take(3).forEach { habit ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassHabitIconCircle(iconValue = habit.emoji, size = 28.dp, iconSize = 14.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = habit.name.capitalizeFirst(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (habit.note.isNotBlank()) {
                                    Text(
                                        text = "2-min start: ${habit.note.trim()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentAmber.copy(alpha = 0.90f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = "Back today",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accentAmber
                            )
                        }
                    }
                }
                if (comebackHabits.size > 3) {
                    Text(
                        text = "+${comebackHabits.size - 3} more ready for a comeback",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }
    }
}

/**
 * Primary Habit Progress hero powered by EMA System Strength (compounding momentum),
 * Identity Votes, and the 14-day Majority Election bar.
 */
@Composable
internal fun SystemStrengthHeroCard(
    stats: Stats,
    profileMotto: String,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val todayRatio = if (stats.todayTotal == 0) 0f else stats.todayCompleted.toFloat() / stats.todayTotal
    val animatedTodayRatio by animateFloatAsState(
        targetValue = todayRatio.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "system strength today ring"
    )
    val recentPct = if (stats.recentBallotTotal == 0) 0 else stats.recentBallotDone * 100 / stats.recentBallotTotal
    val recentFraction = if (stats.recentBallotTotal == 0) 0f else stats.recentBallotDone.toFloat() / stats.recentBallotTotal
    val narrative = remember(stats, profileMotto, palette.pureWhite, palette.accentAmber) {
        buildTodayVotesAnnotated(
            stats = stats,
            profileMotto = profileMotto,
            emphasisColor = palette.pureWhite,
            identityColor = palette.accentAmber
        )
    }
    val deltaText = when {
        stats.systemStrengthDelta > 0 -> "+${stats.systemStrengthDelta}% vs 7d"
        stats.systemStrengthDelta < 0 -> "${stats.systemStrengthDelta}% vs 7d"
        stats.completed > 0 -> "Steady · 7d"
        else -> null
    }
    val bounceRateText = when {
        stats.resolvedMisses > 0 -> "${stats.bounceBacks * 100 / stats.resolvedMisses}%"
        stats.completed > 0 -> "100%"
        else -> "—"
    }
    val majorityHeading = when {
        stats.recentBallotTotal == 0 -> "Start today's ballot"
        recentPct > 50 -> "Winning the majority · $recentPct%"
        recentPct == 50 -> "Split ballot · 50%"
        else -> "Building your majority · $recentPct%"
    }

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        smoked = true,
        borderBrush = if (stats.todayCompleted > 0) palette.accentRimBorder else palette.glassBorder
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "System strength",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentAmber
                        )
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Share,
                            contentDescription = "Share progress",
                            size = 28.dp,
                            iconSize = 14.dp,
                            onClick = onShare
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${stats.systemStrength}%",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        if (deltaText != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.obsidian,
                                border = BorderStroke(
                                    1.dp,
                                    if (stats.systemStrengthDelta >= 0) palette.accentRimBorder else palette.glassSubtleBorder
                                )
                            ) {
                                Text(
                                    text = deltaText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (stats.systemStrengthDelta >= 0) palette.accentAmber else palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = narrative,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 19.sp,
                        color = palette.textSecondary
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = palette.obsidian,
                    border = BorderStroke(1.dp, palette.accentRimBorder),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { animatedTodayRatio },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 4.5.dp,
                            strokeCap = StrokeCap.Round,
                            color = palette.accentOrange,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (stats.todayTotal == 0) "Rest" else "${stats.todayCompleted}/${stats.todayTotal}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.pureWhite,
                                maxLines = 1
                            )
                            Text(
                                text = if (stats.todayTotal == 0) "day" else "today",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = palette.textMuted
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = majorityHeading,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (recentPct > 50) palette.accentAmber else palette.textPrimary
                    )
                    if (stats.recentBallotTotal > 0) {
                        Text(
                            text = "${stats.recentBallotDone}/${stats.recentBallotTotal}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
                MajorityBallotBar(fraction = recentFraction)
                Text(
                    text = "Compounding EMA score · slips gently decay instead of resetting to zero.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ProgressInlineStat("Votes cast", "${stats.completed}", Modifier.weight(1f))
                ProgressInlineStat("Recovery", bounceRateText, Modifier.weight(1f))
                ProgressInlineStat("Shown up", "${stats.activeDays}d", Modifier.weight(1f))
            }
        }
    }
}

/**
 * Full-width 12-week (84-day) macro consistency heatmap across all active habits.
 * Reinforces long-term consistency visually rather than obsessing over a single broken day.
 */
@Composable
internal fun MacroConsistencyHeatmapCard(
    stats: Stats,
    today: LocalDate,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val weekDelta = stats.weekVotes - stats.prevWeekVotes
    val weekBadge = when {
        stats.prevWeekVotes > 0 && weekDelta > 0 -> "+$weekDelta vs last wk"
        stats.prevWeekVotes > 0 && weekDelta < 0 -> "$weekDelta vs last wk"
        stats.weekVotes > 0 -> "${pluralVotes(stats.weekVotes)} this wk"
        else -> "12 weeks"
    }
    // Align 12 columns so each row corresponds to Monday (0) .. Sunday (6)
    val startDate = remember(today) { today.minusDays(83) }
    val leadingPad = remember(startDate) { startDate.dayOfWeek.value - 1 } // Mon = 0 .. Sun = 6
    val totalCells = leadingPad + 84
    val columns = (totalCells + 6) / 7

    val levelNone = Color.White.copy(alpha = 0.05f)
    val levelZero = Color.White.copy(alpha = 0.11f)
    val levelLow = palette.accentOrange.copy(alpha = 0.34f)
    val levelMid = palette.accentOrange.copy(alpha = 0.68f)
    val levelFull = palette.accentAmber

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "12-week consistency",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${stats.majorityDays} winning ${if (stats.majorityDays == 1) "day" else "days"} (≥50%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.obsidian,
                    border = BorderStroke(1.dp, if (weekDelta > 0) palette.accentRimBorder else palette.glassSubtleBorder)
                ) {
                    Text(
                        text = weekBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (weekDelta > 0) palette.accentAmber else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.height(108.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text("M", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = palette.textMuted)
                    Text("W", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = palette.textMuted)
                    Text("F", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = palette.textMuted)
                    Text("S", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = palette.textMuted)
                }
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(108.dp)
                ) {
                    val rows = 7
                    val gap = 3.5.dp.toPx()
                    val cellW = ((size.width - gap * (columns - 1)) / columns).coerceAtLeast(2f)
                    val cellH = ((size.height - gap * (rows - 1)) / rows).coerceAtLeast(2f)
                    val cellSize = minOf(cellW, cellH)
                    val totalGridW = columns * cellSize + (columns - 1) * gap
                    val totalGridH = rows * cellSize + (rows - 1) * gap
                    val offsetX = (size.width - totalGridW) / 2f
                    val offsetY = (size.height - totalGridH) / 2f
                    val radius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())

                    for (cell in 0 until columns * rows) {
                        val col = cell / 7
                        val row = cell % 7
                        val dataIdx = cell - leadingPad
                        if (dataIdx !in 0 until 84) continue
                        val frac = stats.heatmap84.getOrElse(dataIdx) { -1f }
                        val color = when {
                            frac < 0f -> levelNone
                            frac == 0f -> levelZero
                            frac < 0.5f -> levelLow
                            frac < 1f -> levelMid
                            else -> levelFull
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(
                                x = offsetX + col * (cellSize + gap),
                                y = offsetY + row * (cellSize + gap)
                            ),
                            size = Size(cellSize, cellSize),
                            cornerRadius = radius
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Macro consistency beats micro perfection",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = palette.textMuted
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Less", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = palette.textMuted)
                    listOf(levelZero, levelLow, levelMid, levelFull).forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(2.5.dp))
                                .background(c)
                        )
                    }
                    Text("More", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = palette.textMuted)
                }
            }
        }
    }
}

/**
 * Unified Rhythm & Pattern Deck combining Trend (7d/30d), Weekly Rhythm (Mon–Sun), and
 * Peak Cue Hours (24h + 4 time windows) inside one compact, scannable interactive card.
 */
@Composable
internal fun HabitInsightsDeckCard(
    stats: Stats,
    monthly: Boolean,
    today: LocalDate,
    onToggleMonthly: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = Trend, 1 = By Day, 2 = Peak Time
    val trendValues = if (monthly) stats.monthly else stats.weekly
    val trendLabels = remember(monthly, today) {
        if (monthly) (5 downTo 0).map { today.minusDays((it * 5).toLong()).format(revampBlockDateFmt) }
        else (6 downTo 0).map { today.minusDays(it.toLong()).format(revampShortDayFmt).take(1) }
    }
    val takeaway = remember(stats, mode) {
        when (mode) {
            0 -> {
                val (eyebrow, body) = buildBeliefTakeaway(stats)
                "$eyebrow · $body"
            }
            1 -> when {
                stats.lowestWeekday != null ->
                    "Friction day: ${revampWeekdayNames[stats.lowestWeekday]} dips lowest — plan a 2-minute version to keep momentum."
                stats.bestWeekday != null ->
                    "Strongest on ${revampWeekdayNames[stats.bestWeekday]} — use that momentum to anchor harder habits."
                else -> "Complete scheduled habits across the week to uncover your natural rhythm."
            }
            else -> when {
                stats.peakHour != null && stats.avgCompletionMinute != null ->
                    "Peak window: ${formatHourShort(stats.peakHour)} (avg ${formatMinuteOfDay(stats.avgCompletionMinute)}) — ideal time to stack a new habit."
                stats.peakHour != null ->
                    "Peak window: ${formatHourShort(stats.peakHour)} — stack new cues around this hour."
                else -> "Complete a habit to discover when you naturally follow through."
            }
        }
    }

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Rhythm & cues",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TrendTogglePill("Trend", selected = mode == 0, onClick = { mode = 0 })
                    TrendTogglePill("Days", selected = mode == 1, onClick = { mode = 1 })
                    TrendTogglePill("Hours", selected = mode == 2, onClick = { mode = 2 })
                }
            }

            AnimatedContent(
                targetState = mode,
                transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(120))) },
                label = "habit insights deck mode"
            ) { activeMode ->
                when (activeMode) {
                    0 -> {
                        val avgPct = remember(trendValues) {
                            if (trendValues.isEmpty()) 0 else (trendValues.average() * 100.0).roundToInt()
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$avgPct% avg · ${if (monthly) "last 30 days" else "last 7 days"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    TrendTogglePill("7d", selected = !monthly, onClick = { onToggleMonthly(false) })
                                    TrendTogglePill("30d", selected = monthly, onClick = { onToggleMonthly(true) })
                                }
                            }
                            SmoothAreaTrendChart(values = trendValues)
                            Row(Modifier.fillMaxWidth()) {
                                trendValues.forEachIndexed { idx, value ->
                                    val isLast = idx == trendValues.lastIndex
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
                                            text = trendLabels.getOrElse(idx) { "" },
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
                    1 -> {
                        val bestBarBrush = remember(palette) {
                            Brush.verticalGradient(listOf(palette.pureWhite, palette.accentAmber))
                        }
                        val regularBarBrush = remember(palette) {
                            Brush.verticalGradient(listOf(palette.accentAmber, palette.accentOrange))
                        }
                        val lowBarBrush = remember {
                            Brush.verticalGradient(listOf(Color(0xFFFFA6AE), Color(0xFFD95363)))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(114.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            (0..6).forEach { idx ->
                                val rate = stats.weekdayRates.getOrElse(idx) { 0f }.coerceIn(0f, 1f)
                                val isBest = idx == stats.bestWeekday && rate > 0f
                                val isLow = idx == stats.lowestWeekday
                                Column(
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Text(
                                        text = "${(rate * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = if (isBest || isLow) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            isBest -> palette.accentAmber
                                            isLow -> Color(0xFFFFA6AE)
                                            else -> palette.textMuted
                                        },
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
                                                    .fillMaxHeight(rate.coerceIn(0.10f, 1f))
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        when {
                                                            isBest -> bestBarBrush
                                                            isLow -> lowBarBrush
                                                            else -> regularBarBrush
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = revampWeekdayLetters[idx],
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isBest || isLow) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isBest) palette.pureWhite else if (isLow) Color(0xFFFFA6AE) else palette.textMuted
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        val totalTimed = remember(stats.timeOfDayCounts) { stats.timeOfDayCounts.sum() }
                        val maxHour = remember(stats.hourlyCompletions) { (stats.hourlyCompletions.maxOrNull() ?: 0).coerceAtLeast(1) }
                        if (totalTimed == 0) {
                            Text(
                                text = "Complete habits to map your natural peak hours.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                                modifier = Modifier.padding(vertical = 18.dp)
                            )
                        } else {
                            val activeBrush = remember(palette) {
                                Brush.verticalGradient(listOf(palette.accentAmber, palette.accentOrange))
                            }
                            val windowBarBrush = remember(palette) {
                                Brush.horizontalGradient(listOf(palette.accentOrange, palette.accentAmber))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Canvas(Modifier.fillMaxWidth().height(76.dp)) {
                                    val barCount = 24
                                    val gap = 3.dp.toPx()
                                    val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                                    for (h in 0 until barCount) {
                                        val count = stats.hourlyCompletions.getOrElse(h) { 0 }
                                        val x = h * (barW + gap)
                                        drawRoundRect(
                                            color = Color.White.copy(alpha = 0.07f),
                                            topLeft = Offset(x, 0f),
                                            size = Size(barW, size.height),
                                            cornerRadius = CornerRadius(4f)
                                        )
                                        if (count > 0) {
                                            val frac = (count.toFloat() / maxHour).coerceIn(0.14f, 1f)
                                            val barH = (size.height * frac).coerceAtLeast(4.dp.toPx())
                                            if (h == stats.peakHour) {
                                                drawRoundRect(
                                                    color = palette.pureWhite,
                                                    topLeft = Offset(x, size.height - barH),
                                                    size = Size(barW, barH),
                                                    cornerRadius = CornerRadius(4f)
                                                )
                                            } else {
                                                drawRoundRect(
                                                    brush = activeBrush,
                                                    topLeft = Offset(x, size.height - barH),
                                                    size = Size(barW, barH),
                                                    cornerRadius = CornerRadius(4f)
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    revampHourlyTicks.forEach { tick ->
                                        Text(tick, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = palette.textMuted)
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    revampTimeWindows.forEachIndexed { idx, (name, hoursHint) ->
                                        val count = stats.timeOfDayCounts.getOrElse(idx) { 0 }
                                        val pct = if (totalTimed == 0) 0 else (count * 100f / totalTimed).roundToInt()
                                        val ratio = if (totalTimed == 0) 0f else count.toFloat() / totalTimed
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (count > 0) palette.textPrimary else palette.textMuted,
                                                modifier = Modifier.width(68.dp)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(Color.White.copy(alpha = 0.09f))
                                            ) {
                                                if (ratio > 0f) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(ratio.coerceIn(0.04f, 1f))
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
                                                fontSize = 9.5.sp,
                                                color = palette.textMuted,
                                                modifier = Modifier.width(42.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = takeaway,
                    style = MaterialTheme.typography.labelSmall,
                    lineHeight = 16.sp,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }
    }
}

/**
 * Per-habit strength card pairing EMA Habit Strength (0–100%), Lally automaticity stage,
 * subtle secondary streak/comeback badge, and a responsive full-width 28-day mini grid.
 */
@Composable
internal fun HabitStrengthEvidenceCard(
    habit: Habit,
    totalVotes: Int,
    recent14Pct: Int,
    strength: Int,
    strengthDelta: Int,
    currentStreak: Int,
    isComeback: Boolean,
    lookup: Map<Pair<Long, Long>, Int>,
    today: LocalDate,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val cleanIdentity = remember(habit.identity) { normalizeIdentityLabel(habit.identity) }
    val stage = remember(totalVotes) { habitStageLabel(totalVotes) }
    val strengthFraction by animateFloatAsState(
        targetValue = (strength / 100f).coerceIn(0f, 1f),
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "habit strength ${habit.id}"
    )
    val cells28 = remember(habit.id, habit.daysMask, habit.createdEpochDay, lookup, today) {
        IntArray(28) { i ->
            val day = today.minusDays((27 - i).toLong())
            when (lookup[habit.id to day.toEpochDay()] ?: 0) {
                1 -> 1
                2 -> 2
                else -> if (scheduled(habit, day)) 3 else 0
            }
        }
    }
    val doneColor = Color(0xFF52D17A)
    val failedColor = Color(0xFFE56B6B)
    val missedColor = Color.White.copy(alpha = 0.20f)
    val unscheduledColor = Color.White.copy(alpha = 0.06f)

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        smoked = true,
        borderBrush = if (isComeback) palette.accentRimBorder else palette.glassSubtleBorder
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassHabitIconCircle(iconValue = habit.emoji, size = 36.dp, iconSize = 17.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = habit.name.capitalizeFirst(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildString {
                        append(pluralVotes(totalVotes))
                        if (stage != null) append(" · $stage")
                        append(" · ${recent14Pct}% (14d)")
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (cleanIdentity.isNotEmpty()) {
                        Text(
                            text = "Becoming $cleanIdentity",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentAmber.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "$strength%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.pureWhite
                    )
                    when {
                        isComeback -> Text(
                            text = "Comeback",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentAmber
                        )
                        currentStreak > 0 -> Text(
                            text = "⚡ ${currentStreak}d",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentAmber
                        )
                        strengthDelta != 0 -> Text(
                            text = if (strengthDelta > 0) "+${strengthDelta}%" else "${strengthDelta}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = palette.textMuted
                        )
                    }
                }
            }

            // Habit Strength bar
            LinearProgressIndicator(
                progress = { strengthFraction },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                color = palette.accentOrange,
                trackColor = Color.White.copy(alpha = 0.10f),
                strokeCap = StrokeCap.Round
            )

            // Full-width responsive 28-day (2 rows × 14 days) compact strip
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            ) {
                val cols = 14
                val rows = 2
                val gap = 4.dp.toPx()
                val cellW = ((size.width - gap * (cols - 1)) / cols).coerceAtLeast(3f)
                val cellH = ((size.height - gap * (rows - 1)) / rows).coerceAtLeast(3f)
                val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                for (i in 0 until 28) {
                    val row = i / cols
                    val col = i % cols
                    val color = when (cells28[i]) {
                        1 -> doneColor
                        2 -> failedColor
                        0 -> unscheduledColor
                        else -> missedColor
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(col * (cellW + gap), row * (cellH + gap)),
                        size = Size(cellW, cellH),
                        cornerRadius = radius
                    )
                }
            }
        }
    }
}

/**
 * First-class To-Do Execution Pulse hero: focuses on rolling 30-day follow-through,
 * weekly velocity delta, on-time planning realism, and gentle carry-over awareness.
 */
@Composable
internal fun TodoPulseHeroCard(
    taskStats: TaskStats,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val weeklySum = remember(taskStats.weeklyCompleted) { taskStats.weeklyCompleted.sum() }
    val velocityDelta = weeklySum - taskStats.prevWeekCompleted
    val velocityLabel = when {
        taskStats.prevWeekCompleted > 0 && velocityDelta > 0 -> "+$velocityDelta vs last wk"
        taskStats.prevWeekCompleted > 0 && velocityDelta < 0 -> "$velocityDelta vs last wk"
        weeklySum > 0 -> "$weeklySum this week"
        else -> null
    }
    val todayRatio = if (taskStats.todayTotal == 0) 0f else taskStats.todayCompleted.toFloat() / taskStats.todayTotal
    val animatedToday by animateFloatAsState(
        targetValue = todayRatio.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "todo pulse today ring"
    )
    val onTimeText = taskStats.onTimePercent?.let { "$it%" } ?: "—"

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        smoked = true,
        borderBrush = if (taskStats.todayCompleted > 0) palette.accentRimBorder else palette.glassBorder
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "30-day follow-through",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentAmber
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${taskStats.rolling30Percent}%",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        if (velocityLabel != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.obsidian,
                                border = BorderStroke(
                                    1.dp,
                                    if (velocityDelta >= 0) palette.accentRimBorder else palette.glassSubtleBorder
                                )
                            ) {
                                Text(
                                    text = velocityLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (velocityDelta >= 0) palette.accentAmber else palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (taskStats.rolling30Total > 0) {
                            "${taskStats.rolling30Done} of ${taskStats.rolling30Total} tasks & doses completed in the last 30 days."
                        } else {
                            "Plan clear next actions and track your execution velocity."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 19.sp,
                        color = palette.textSecondary
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = palette.obsidian,
                    border = BorderStroke(1.dp, palette.accentRimBorder),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { animatedToday },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 4.5.dp,
                            strokeCap = StrokeCap.Round,
                            color = palette.accentOrange,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (taskStats.todayTotal == 0) "Clear" else "${taskStats.todayCompleted}/${taskStats.todayTotal}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.pureWhite,
                                maxLines = 1
                            )
                            Text(
                                text = "today",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = palette.textMuted
                            )
                        }
                    }
                }
            }

            if (taskStats.carryOverOpen > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${taskStats.carryOverOpen} earlier open ${if (taskStats.carryOverOpen == 1) "task" else "tasks"} — reschedule or clear when ready.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ProgressInlineStat("This week", "$weeklySum", Modifier.weight(1f))
                ProgressInlineStat("On time", onTimeText, Modifier.weight(1f))
                ProgressInlineStat("Upcoming", "${taskStats.upcomingOpen}", Modifier.weight(1f))
            }
        }
    }
}

/**
 * Adherence summary for active and recently finished multi-day / multi-times-per-day schedules.
 */
@Composable
internal fun ActiveCoursesProgressCard(
    courses: List<CourseProgressSummary>,
    modifier: Modifier = Modifier
) {
    if (courses.isEmpty()) return
    val palette = PebbleTheme.palette
    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = null,
                        tint = palette.accentAmber,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Multi-day schedules",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                }
                Text(
                    text = "${courses.size} ${if (courses.size == 1) "course" else "courses"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }

            courses.forEachIndexed { idx, course ->
                val ratio = if (course.totalCourseSlots == 0) 0f
                else (course.completedSoFarSlots.toFloat() / course.totalCourseSlots).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = course.title.capitalizeFirst(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = buildString {
                                if (course.isFinished) append("Finished · ${course.totalDays}d")
                                else if (course.currentDay > 0) append("Day ${course.currentDay}/${course.totalDays}")
                                else append("Starts soon · ${course.totalDays}d")
                                if (course.dailyTarget > 1) append(" · ${course.dailyTarget}×/day")
                                append(" · ${course.completedSoFarSlots}/${course.totalCourseSlots}")
                            }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${course.adherencePercent}%",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (course.adherencePercent >= 80) Color(0xFF52D17A) else palette.accentAmber
                            )
                            if (course.isActiveToday) {
                                Text(
                                    text = "${course.todayDone}/${course.dailyTarget} today",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = palette.textSecondary
                                )
                            } else if (course.isFinished) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF52D17A),
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Complete",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = Color(0xFF52D17A)
                                    )
                                }
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                        color = if (course.adherencePercent >= 80) Color(0xFF52D17A) else palette.accentOrange,
                        trackColor = Color.White.copy(alpha = 0.10f),
                        strokeCap = StrokeCap.Round
                    )
                }
                if (idx < courses.lastIndex) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                }
            }
        }
    }
}

/**
 * Dual-mode To-Do bar chart: switch seamlessly between past 7-day completed throughput
 * (with daily average reference line) and upcoming 7-day workload forecast.
 */
@Composable
internal fun TodoThroughputAndLoadCard(
    taskStats: TaskStats,
    today: LocalDate,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    var showForecast by rememberSaveable { mutableStateOf(false) }

    val pastLabels = remember(today) {
        (6 downTo 0).map { today.minusDays(it.toLong()).format(revampShortDayFmt).take(1) }
    }
    val futureLabels = remember(today) {
        (0..6).map { today.plusDays(it.toLong()).format(revampShortDayFmt).take(1) }
    }
    val counts = if (showForecast) taskStats.next7DaysLoad else taskStats.weeklyCompleted
    val labels = if (showForecast) futureLabels else pastLabels
    val totalInWindow = remember(counts) { counts.sum() }
    val maxVal = remember(counts) { (counts.maxOrNull() ?: 0).coerceAtLeast(1) }
    val avgPerDay = if (counts.isEmpty()) 0f else totalInWindow.toFloat() / counts.size
    val barBrush = remember(palette) {
        Brush.verticalGradient(listOf(palette.accentAmber, palette.accentOrange))
    }
    val todayBrush = remember(palette) {
        Brush.verticalGradient(listOf(palette.pureWhite, palette.accentAmber))
    }

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (showForecast) "Upcoming workload" else "Weekly throughput",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (showForecast) {
                            "$totalInWindow open across the next 7 days"
                        } else {
                            "$totalInWindow completed · ${"%.1f".format(avgPerDay)}/day avg"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TrendTogglePill("Done", selected = !showForecast, onClick = { showForecast = false })
                    TrendTogglePill("Next 7d", selected = showForecast, onClick = { showForecast = true })
                }
            }

            Box(modifier = Modifier.fillMaxWidth().height(104.dp)) {
                if (!showForecast && avgPerDay > 0f) {
                    val avgFrac = (avgPerDay / maxVal).coerceIn(0f, 1f)
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 18.dp, bottom = 18.dp)
                    ) {
                        val y = size.height * (1f - avgFrac)
                        drawLine(
                            color = palette.accentAmber.copy(alpha = 0.45f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    counts.forEachIndexed { idx, count ->
                        val isTodayCol = if (showForecast) idx == 0 else idx == counts.lastIndex
                        val ratio = count.toFloat() / maxVal
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (count > 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (isTodayCol && count > 0) palette.accentAmber else if (count > 0) palette.pureWhite else palette.textMuted
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.52f)
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(ratio.coerceIn(0.14f, 1f))
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isTodayCol) todayBrush else barBrush)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = labels.getOrElse(idx) { "" },
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isTodayCol) FontWeight.Bold else FontWeight.Normal,
                                color = if (isTodayCol) palette.accentAmber else palette.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Highlights when the user actually closes out tasks across the 4 day windows.
 */
@Composable
internal fun TodoPeakWindowCard(
    taskStats: TaskStats,
    modifier: Modifier = Modifier
) {
    val peakHour = taskStats.peakTaskHour ?: return
    val totalTimed = remember(taskStats.taskTimeOfDayCounts) { taskStats.taskTimeOfDayCounts.sum() }
    if (totalTimed == 0) return
    val palette = PebbleTheme.palette
    val windowBarBrush = remember(palette) {
        Brush.horizontalGradient(listOf(palette.accentOrange, palette.accentAmber))
    }

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Peak execution window",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Protect this block for your most important task",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                revampTimeWindows.forEachIndexed { idx, (name, hoursHint) ->
                    val count = taskStats.taskTimeOfDayCounts.getOrElse(idx) { 0 }
                    val pct = (count * 100f / totalTimed).roundToInt()
                    val ratio = count.toFloat() / totalTimed
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (count > 0) palette.textPrimary else palette.textMuted,
                            modifier = Modifier.width(68.dp)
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
                                        .fillMaxWidth(ratio.coerceIn(0.04f, 1f))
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
                            fontSize = 9.5.sp,
                            color = palette.textMuted,
                            modifier = Modifier.width(42.dp)
                        )
                    }
                }
            }
        }
    }
}
