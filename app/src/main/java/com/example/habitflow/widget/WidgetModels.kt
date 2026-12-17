package com.example.habitflow.widget

import com.example.habitflow.data.Habit
import com.example.habitflow.data.HabitEntry
import com.example.habitflow.data.Task
import com.example.habitflow.data.TaskOccurrenceLog
import com.example.habitflow.data.effectiveDailyTarget
import com.example.habitflow.data.formatScheduleMinutes
import com.example.habitflow.data.isRecurring
import com.example.habitflow.data.isScheduledOn
import com.example.habitflow.data.slotTimeMillis
import com.example.habitflow.data.slotTimesMinutes
import com.example.habitflow.mindset.MindsetDailyEngine
import com.example.habitflow.mindset.MindsetQuote
import com.example.habitflow.ui.GlassColorTheme
import com.example.habitflow.ui.HabitIconCatalog
import com.example.habitflow.ui.capitalizeFirst
import com.example.habitflow.ui.filterVisibleTasks
import com.example.habitflow.ui.habitStreak
import com.example.habitflow.ui.scheduled
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

private val widgetDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
private val widgetTimeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

/** Theme colors for home-screen widgets, matched directly to PebbleShift's [GlassColorTheme]. */
data class WidgetThemeStyle(
    val themeId: String,
    val accentArgb: Int,
    val eyebrowArgb: Int,
    val subtleTextArgb: Int
)

fun resolveWidgetThemeStyle(colorThemeId: String?): WidgetThemeStyle =
    when (GlassColorTheme.fromId(colorThemeId)) {
        GlassColorTheme.RED -> WidgetThemeStyle(
            themeId = GlassColorTheme.RED.id,
            accentArgb = 0xFFFF3B49.toInt(),
            eyebrowArgb = 0xFFFFD6DA.toInt(),
            subtleTextArgb = 0xFFB8FFFFFF.toInt()
        )
        GlassColorTheme.ORANGE -> WidgetThemeStyle(
            themeId = GlassColorTheme.ORANGE.id,
            accentArgb = 0xFFFF8C3B.toInt(),
            eyebrowArgb = 0xFFFFD166.toInt(),
            subtleTextArgb = 0xFFB8FFFFFF.toInt()
        )
        GlassColorTheme.BLUE -> WidgetThemeStyle(
            themeId = GlassColorTheme.BLUE.id,
            accentArgb = 0xFF53A8FF.toInt(),
            eyebrowArgb = 0xFF93C5FD.toInt(),
            subtleTextArgb = 0xFFB8FFFFFF.toInt()
        )
        GlassColorTheme.EMERALD -> WidgetThemeStyle(
            themeId = GlassColorTheme.EMERALD.id,
            accentArgb = 0xFF34D399.toInt(),
            eyebrowArgb = 0xFFA7F3D0.toInt(),
            subtleTextArgb = 0xFFB8FFFFFF.toInt()
        )
        GlassColorTheme.VIOLET -> WidgetThemeStyle(
            themeId = GlassColorTheme.VIOLET.id,
            accentArgb = 0xFFA78BFA.toInt(),
            eyebrowArgb = 0xFFDDD6FE.toInt(),
            subtleTextArgb = 0xFFB8FFFFFF.toInt()
        )
        GlassColorTheme.MONO -> WidgetThemeStyle(
            themeId = GlassColorTheme.MONO.id,
            accentArgb = 0xFFE2E8F0.toInt(),
            eyebrowArgb = 0xFFF8FAFC.toInt(),
            subtleTextArgb = 0xFFB8FFFFFF.toInt()
        )
    }

data class WidgetHabitRow(
    val id: Long,
    val emoji: String,
    val title: String,
    val streak: Int,
    val completed: Boolean
)

data class WidgetHabitsSnapshot(
    val dateLabel: String,
    val completedCount: Int,
    val totalCount: Int,
    val percent: Int,
    val bestCurrentStreak: Int,
    val items: List<WidgetHabitRow>
)

data class WidgetTaskRow(
    val id: Long,
    val title: String,
    val meta: String,
    val isOverdue: Boolean,
    val completed: Boolean
)

data class WidgetTasksSnapshot(
    val dateLabel: String,
    val openCount: Int,
    val doneCount: Int,
    val items: List<WidgetTaskRow>
)

data class WidgetQuoteSnapshot(
    val quoteId: String,
    val eyebrow: String,
    val quoteText: String,
    val attribution: String,
    val applicationLine: String
)

fun buildHabitsWidgetSnapshot(
    habits: List<Habit>,
    entries: List<HabitEntry>,
    today: LocalDate = LocalDate.now()
): WidgetHabitsSnapshot {
    val todayEpoch = today.toEpochDay()
    val scheduledToday = habits.filter { !it.archived && scheduled(it, today) }
    val lookup = HashMap<Pair<Long, Long>, Int>(entries.size * 2)
    for (entry in entries) {
        lookup[entry.habitId to entry.epochDay] = entry.status
    }

    var completedCount = 0
    var bestStreak = 0
    val rows = ArrayList<WidgetHabitRow>(scheduledToday.size)
    for (habit in scheduledToday) {
        val done = lookup[habit.id to todayEpoch] == 1
        if (done) completedCount++
        val currentStreak = habitStreak(habit, lookup, today).current
        if (currentStreak > bestStreak) bestStreak = currentStreak
        rows.add(
            WidgetHabitRow(
                id = habit.id,
                emoji = HabitIconCatalog.fallbackEmoji(habit.emoji),
                title = habit.name.capitalizeFirst().ifEmpty { "Habit" },
                streak = currentStreak,
                completed = done
            )
        )
    }

    // Show incomplete habits first so the next action is always at the top of the widget.
    rows.sortWith(compareBy<WidgetHabitRow> { it.completed }.thenByDescending { it.id })

    val totalCount = rows.size
    val percent = if (totalCount == 0) 0 else ((completedCount * 100f) / totalCount.toFloat()).roundToInt().coerceIn(0, 100)

    return WidgetHabitsSnapshot(
        dateLabel = today.format(widgetDateFmt),
        completedCount = completedCount,
        totalCount = totalCount,
        percent = percent,
        bestCurrentStreak = bestStreak,
        items = rows
    )
}

fun buildTasksWidgetSnapshot(
    tasks: List<Task>,
    today: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
    taskLogs: List<TaskOccurrenceLog> = emptyList()
): WidgetTasksSnapshot {
    val todayEpoch = today.toEpochDay()
    val doneSlotsByTask = HashMap<Long, HashSet<Int>>()
    for (log in taskLogs) {
        if (log.epochDay == todayEpoch && log.status == 1) {
            doneSlotsByTask.getOrPut(log.taskId) { HashSet() }.add(log.slotIndex)
        }
    }
    val visible = filterVisibleTasks(
        tasks = tasks,
        selected = today,
        today = today,
        showAllTasks = false,
        zone = zone
    )
    var openCount = 0
    var doneCount = 0
    val rows = ArrayList<WidgetTaskRow>(visible.size)
    for (task in visible) {
        if (task.isRecurring) {
            val target = task.effectiveDailyTarget
            val doneSet = doneSlotsByTask[task.id].orEmpty()
            val doneSlots = (0 until target).count { it in doneSet }
            val allDone = doneSlots >= target
            if (allDone) doneCount++ else openCount++
            val times = task.slotTimesMinutes()
            val nextPendingIdx = (0 until target).firstOrNull { it !in doneSet }
            val nextSlotMs = nextPendingIdx?.let { task.slotTimeMillis(todayEpoch, it, zone) }
            val isOverdue = !allDone && nextSlotMs != null && nextSlotMs < nowMillis
            val meta = when {
                allDone && target > 1 -> "All $target done"
                allDone -> "Done today"
                nextPendingIdx != null && times.size == target -> {
                    val timeStr = formatScheduleMinutes(times[nextPendingIdx])
                    val prefix = if (target > 1) "$doneSlots/$target · " else ""
                    if (isOverdue) "${prefix}Overdue $timeStr" else "${prefix}Next $timeStr"
                }
                target > 1 -> "$doneSlots/$target today"
                else -> "Scheduled today"
            }
            rows.add(
                WidgetTaskRow(
                    id = task.id,
                    title = task.title.capitalizeFirst().ifEmpty { "Task" },
                    meta = meta,
                    isOverdue = isOverdue,
                    completed = allDone
                )
            )
        } else {
            if (task.completed) doneCount++ else openCount++
            val dueAt = task.dueAt
            val isOverdue = !task.completed && dueAt != null && dueAt < nowMillis
            val meta = when {
                dueAt != null -> {
                    val timeStr = Instant.ofEpochMilli(dueAt).atZone(zone).format(widgetTimeFmt)
                    if (isOverdue) "Overdue · $timeStr" else "Due $timeStr"
                }
                else -> ""
            }
            rows.add(
                WidgetTaskRow(
                    id = task.id,
                    title = task.title.capitalizeFirst().ifEmpty { "Task" },
                    meta = meta,
                    isOverdue = isOverdue,
                    completed = task.completed
                )
            )
        }
    }
    rows.sortBy { it.completed }

    return WidgetTasksSnapshot(
        dateLabel = today.format(widgetDateFmt),
        openCount = openCount,
        doneCount = doneCount,
        items = rows
    )
}

fun pickWidgetQuote(
    quotes: List<MindsetQuote>,
    today: LocalDate = LocalDate.now(),
    overrideQuoteId: String? = null
): WidgetQuoteSnapshot {
    if (quotes.isEmpty()) {
        return WidgetQuoteSnapshot(
            quoteId = "",
            eyebrow = "DAILY MINDSET",
            quoteText = "“Small daily habits compound into lasting identity.”",
            attribution = "— PebbleShift",
            applicationLine = "Take one tiny step right now."
        )
    }
    val chosen = overrideQuoteId
        ?.takeIf { it.isNotBlank() }
        ?.let { id -> quotes.firstOrNull { it.id == id } }
        ?: MindsetDailyEngine.quoteOfTheDay(today, quotes)

    val tag = chosen.categoryTag.trim()
    val eyebrow = if (tag.isNotEmpty()) "DAILY MINDSET · ${tag.uppercase(Locale.ROOT)}" else "DAILY MINDSET"
    val credit = chosen.source.quietCredit()
    val attribution = if (!credit.isNullOrBlank()) "— $credit" else "— PebbleShift Mindset"
    val cleanText = chosen.quoteText.trim().trim('"', '“', '”')
    val application = chosen.application.trim().ifEmpty { chosen.meaning.trim() }

    return WidgetQuoteSnapshot(
        quoteId = chosen.id,
        eyebrow = eyebrow,
        quoteText = "“$cleanText”",
        attribution = attribution,
        applicationLine = application
    )
}

fun nextShuffledQuoteId(
    quotes: List<MindsetQuote>,
    currentQuoteId: String,
    random: Random = Random.Default
): String? {
    if (quotes.isEmpty()) return null
    return MindsetDailyEngine.randomOtherQuote(currentQuoteId, quotes, random).id
}
