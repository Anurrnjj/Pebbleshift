package com.example.habitflow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habitflow.data.Habit
import com.example.habitflow.data.HabitEntry
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val detailTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
private val detailDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")
private val detailShortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")
private val dayNamesShort = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val habitDetailSheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

private fun formatScheduleMask(mask: Int): String = when (mask) {
    127 -> "Every day"
    31 -> "Weekdays"
    96 -> "Weekends"
    else -> (0..6).filter { mask and (1 shl it) != 0 }.joinToString(", ") { dayNamesShort[it] }.ifEmpty { "Custom" }
}

private data class RecentCompletionLog(
    val date: LocalDate,
    val completedAt: Long?
)

@Composable
internal fun HabitDetailSheet(
    habit: Habit,
    entries: List<HabitEntry>,
    selectedDate: LocalDate,
    today: LocalDate,
    doneOnSelected: Boolean,
    achievementGroup: HabitAchievementGroup?,
    backHandlerEnabled: Boolean = true,
    onToggleSelected: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PebbleTheme.palette
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val sheetShape = habitDetailSheetShape
    var monthly by rememberSaveable(habit.id) { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    val habitEntries = remember(habit.id, entries) {
        entries.filter { it.habitId == habit.id }
    }
    val statusLookup = remember(habitEntries) {
        habitEntries.associate { (it.habitId to it.epochDay) to it.status }
    }
    val selectedEntry = remember(habitEntries, selectedDate) {
        habitEntries.firstOrNull { it.epochDay == selectedDate.toEpochDay() && it.status == 1 }
    }
    val selectedFinishedTime = remember(selectedEntry, doneOnSelected, zone) {
        if (!doneOnSelected) null
        else selectedEntry?.completedAt?.takeIf { it > 0L }?.let {
            Instant.ofEpochMilli(it).atZone(zone).toLocalTime().format(detailTimeFormatter)
        }
    }

    val habitStats = remember(habit, habitEntries, today, zone) {
        calculateStats(listOf(habit.copy(archived = false)), habitEntries, today, zone)
    }
    val resolvedGroup = remember(achievementGroup, habit, habitEntries, today) {
        achievementGroup ?: calculateHabitAchievements(listOf(habit.copy(archived = false)), habitEntries, today).firstOrNull()
    }

    val recentLogs = remember(habitEntries) {
        habitEntries
            .filter { it.status == 1 }
            .sortedByDescending { it.epochDay }
            .take(6)
            .map { RecentCompletionLog(LocalDate.ofEpochDay(it.epochDay), it.completedAt?.takeIf { ts -> ts > 0L }) }
    }
    val timedMinutes = remember(habitEntries, zone) {
        habitEntries.mapNotNull { e ->
            if (e.status == 1 && e.completedAt != null && e.completedAt > 0L) {
                val lt = Instant.ofEpochMilli(e.completedAt).atZone(zone).toLocalTime()
                lt.hour * 60 + lt.minute
            } else null
        }
    }
    val earliestMin = remember(timedMinutes) { timedMinutes.minOrNull() }
    val latestMin = remember(timedMinutes) { timedMinutes.maxOrNull() }

    val last30Done = remember(habit.id, statusLookup, today) {
        (0..29).count { statusLookup[habit.id to today.minusDays(it.toLong()).toEpochDay()] == 1 }
    }
    val last30Scheduled = remember(habit, today) {
        (0..29).count { scheduled(habit, today.minusDays(it.toLong())) }
    }

    val overallRatio by animateFloatAsState(
        targetValue = (habitStats.percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "habit detail overall ratio"
    )
    val isFuture = selectedDate.isAfter(today)
    val displayName = remember(habit.name) { habit.name.capitalizeFirst() }
    val scheduleText = remember(habit.daysMask) { formatScheduleMask(habit.daysMask) }
    val reminderLabel = remember(habit.reminderMinutes) {
        habit.reminderMinutes?.coerceIn(0, 1439)?.let { LocalTime.of(it / 60, it % 60).format(detailTimeFormatter) }
    }
    val metaLine = remember(scheduleText, reminderLabel) {
        listOfNotNull(scheduleText, reminderLabel?.let { "Reminder $it" }).joinToString(" · ")
    }
    val startedLabel = remember(habit.createdEpochDay) {
        "Started ${LocalDate.ofEpochDay(habit.createdEpochDay).format(detailShortDateFormatter)}"
    }
    val dayLabel = remember(selectedDate, today) {
        if (selectedDate == today) "today" else selectedDate.format(detailShortDateFormatter)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 18.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = sheetShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, palette.glassBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.modalGradient, sheetShape)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Drag handle
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.28f))
                )

                // Top actions bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionLabel("Habit insights", color = palette.accentAmber)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Edit,
                            contentDescription = "Edit habit",
                            size = 36.dp,
                            iconSize = 17.dp,
                            onClick = onEdit
                        )
                        Box {
                            LiquidGlassIconCircle(
                                icon = Icons.Default.MoreHoriz,
                                contentDescription = "More options",
                                size = 36.dp,
                                iconSize = 17.dp,
                                onClick = { overflowOpen = true }
                            )
                            DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Share progress") },
                                    onClick = {
                                        overflowOpen = false
                                        shareAchievementText(
                                            context,
                                            "${habit.emoji} ${habit.name.capitalizeFirst()}: ${habitStats.completed} completions (${habitStats.percent}% consistency, ${habitStats.current}d streak) on PebbleShift!"
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Archive habit") },
                                    onClick = {
                                        overflowOpen = false
                                        onArchive()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete habit") },
                                    onClick = {
                                        overflowOpen = false
                                        onDelete()
                                    }
                                )
                            }
                        }
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Close,
                            contentDescription = "Close",
                            size = 36.dp,
                            iconSize = 17.dp,
                            onClick = onDismiss
                        )
                    }
                }

                // Hero identity + completion action card
                LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.obsidian,
                                border = BorderStroke(1.dp, palette.accentRimBorder),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(habit.emoji.ifBlank { "🌱" }, fontSize = 28.sp)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (habit.identity.isNotBlank() || habit.cue.isNotBlank() || habit.note.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (habit.identity.isNotBlank()) {
                                    Text(
                                        text = "Becoming ${habit.identity.trim()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accentAmber
                                    )
                                }
                                if (habit.cue.isNotBlank()) {
                                    Text(
                                        text = "Cue: ${habit.cue.trim()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                                if (habit.note.isNotBlank()) {
                                    Text(
                                        text = habit.note.trim(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onToggleSelected,
                            enabled = !isFuture,
                            shape = RoundedCornerShape(50),
                            color = when {
                                isFuture -> Color.White.copy(alpha = 0.08f)
                                doneOnSelected -> palette.pureWhite
                                else -> palette.obsidian
                            },
                            border = if (doneOnSelected) null else BorderStroke(1.dp, palette.accentRimBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        isFuture -> Icons.Default.Schedule
                                        doneOnSelected -> Icons.Default.CheckCircle
                                        else -> Icons.Default.Check
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        isFuture -> palette.textMuted
                                        doneOnSelected -> palette.obsidian
                                        else -> palette.accentAmber
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isFuture -> "Scheduled for $dayLabel"
                                        doneOnSelected && selectedFinishedTime != null -> "Done at $selectedFinishedTime · Undo"
                                        doneOnSelected -> "Completed $dayLabel · Undo"
                                        else -> "Mark done for $dayLabel"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isFuture -> palette.textMuted
                                        doneOnSelected -> palette.obsidian
                                        else -> palette.pureWhite
                                    }
                                )
                            }
                        }
                    }
                }

                // Key metrics overview card
                LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            HabitDetailMetric("Rate", "${habitStats.percent}%", Modifier.weight(1f), highlighted = true)
                            HabitDetailMetric("Done", "${habitStats.completed}", Modifier.weight(1f))
                            HabitDetailMetric("Streak", "${habitStats.current}d", Modifier.weight(1f))
                            HabitDetailMetric("Best", "${habitStats.best}d", Modifier.weight(1f))
                        }
                        LinearProgressIndicator(
                            progress = { overallRatio },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = palette.accentOrange,
                            trackColor = Color.White.copy(alpha = 0.12f),
                            strokeCap = StrokeCap.Round
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = startedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Text(
                                text = "$last30Done/${last30Scheduled.coerceAtLeast(last30Done)} in last 30 days",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                    }
                }

                // Consistency trend graph (7d / 30d)
                ConsistencyTrendCard(
                    values = if (monthly) habitStats.monthly else habitStats.weekly,
                    monthly = monthly,
                    today = today,
                    onToggleMonthly = { monthly = it }
                )

                // Time finished distribution graph
                CompletionTimeCard(
                    hourlyCompletions = habitStats.hourlyCompletions,
                    timeOfDayCounts = habitStats.timeOfDayCounts,
                    peakHour = habitStats.peakHour,
                    avgCompletionMinute = habitStats.avgCompletionMinute
                )

                // Recent finish times card
                LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Time finished",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (earliestMin != null && latestMin != null) {
                                        "Range ${formatMinuteOfDay(earliestMin)} – ${formatMinuteOfDay(latestMin)}"
                                    } else {
                                        "Recent check-offs"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                            habitStats.avgCompletionMinute?.let { avg ->
                                Text(
                                    text = "Avg ${formatMinuteOfDay(avg)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accentAmber
                                )
                            }
                        }
                        if (recentLogs.isEmpty()) {
                            Text(
                                text = "No completions logged yet. Complete this habit to record finish times.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                recentLogs.forEachIndexed { idx, log ->
                                    val dayText = when (log.date) {
                                        today -> "Today"
                                        today.minusDays(1) -> "Yesterday"
                                        else -> log.date.format(detailDateFormatter)
                                    }
                                    val timeText = log.completedAt?.let {
                                        Instant.ofEpochMilli(it).atZone(zone).toLocalTime().format(detailTimeFormatter)
                                    } ?: "Time not recorded"
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(if (log.completedAt != null) Color(0xFF52D17A) else palette.textMuted)
                                            )
                                            Text(
                                                text = dayText,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.textPrimary
                                            )
                                        }
                                        Text(
                                            text = timeText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (log.completedAt != null) palette.accentAmber else palette.textMuted
                                        )
                                    }
                                    if (idx < recentLogs.lastIndex) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Weekday rhythm graph
                WeekdayRhythmCard(
                    weekdayRates = habitStats.weekdayRates,
                    bestWeekday = habitStats.bestWeekday
                )

                // 30-day heatmap card
                LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Last 30 days",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "$last30Done done",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accentAmber
                            )
                        }
                        Heatmap(habit = habit, lookup = statusLookup, today = today, onGlass = true)
                    }
                }

                // Per-habit Achievements & Badges
                resolvedGroup?.let { group ->
                    val unlockedCount = remember(group.badges) { group.badges.count { it.unlocked } }
                    val badgeRatio = if (group.badges.isEmpty()) 0f else unlockedCount.toFloat() / group.badges.size
                    val repBadges = remember(group.badges) { group.badges.filterNot { it.isStreak } }
                    val streakBadges = remember(group.badges) { group.badges.filter { it.isStreak } }

                    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                        Column(
                            modifier = Modifier.padding(vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Achievements",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "$unlockedCount of ${group.badges.size} badges unlocked",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                                LiquidGlassIconCircle(
                                    icon = Icons.Default.Share,
                                    contentDescription = "Share achievements",
                                    size = 32.dp,
                                    iconSize = 15.dp,
                                    onClick = {
                                        shareAchievementText(
                                            context,
                                            "${habit.emoji} ${habit.name.capitalizeFirst()}: ${group.totalRepetitions} completions & $unlockedCount/${group.badges.size} badges unlocked on PebbleShift!"
                                        )
                                    }
                                )
                            }

                            LinearProgressIndicator(
                                progress = { badgeRatio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = palette.accentOrange,
                                trackColor = Color.White.copy(alpha = 0.12f),
                                strokeCap = StrokeCap.Round
                            )

                            Text(
                                text = "REPETITIONS",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                color = palette.textMuted,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(repBadges, key = { it.id }) { badge ->
                                    HabitDetailBadgeItem(badge = badge)
                                }
                            }

                            Text(
                                text = "STREAKS",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                color = palette.textMuted,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(streakBadges, key = { it.id }) { badge ->
                                    HabitDetailBadgeItem(badge = badge)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun HabitDetailMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val palette = PebbleTheme.palette
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (highlighted) palette.accentAmber else palette.pureWhite,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun HabitDetailBadgeItem(badge: HabitBadge) {
    val palette = PebbleTheme.palette
    Column(
        modifier = Modifier.width(68.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AchievementBadgeGraphic(
            badgeNumber = badge.badgeNumber,
            shape = badge.shape,
            unlocked = badge.unlocked,
            isStreak = badge.isStreak,
            size = 58.dp
        )
        Text(
            text = if (badge.isStreak) "${badge.target}d" else "${badge.target}x",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (badge.unlocked) FontWeight.Bold else FontWeight.Normal,
            color = if (badge.unlocked) palette.textPrimary else palette.textMuted,
            textAlign = TextAlign.Center
        )
        if (!badge.unlocked) {
            Text(
                text = "${badge.progress}/${badge.target}",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = palette.textMuted.copy(alpha = 0.8f)
            )
        }
    }
}
