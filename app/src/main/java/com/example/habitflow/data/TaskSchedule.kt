package com.example.habitflow.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

const val MAX_TASK_DAILY_TARGET = 6

private val scheduleShortDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")

/** ISO weekday index matching Habit.daysMask: Monday = 0 .. Sunday = 6. */
fun isoDayOfWeekIndex(epochDay: Long): Int {
    val rem = ((epochDay + 3L) % 7L).toInt()
    return if (rem < 0) rem + 7 else rem
}

val Task.isRecurring: Boolean
    get() = repeatStartEpochDay != null && repeatEndEpochDay != null && repeatEndEpochDay >= repeatStartEpochDay

val Task.effectiveDailyTarget: Int
    get() = if (isRecurring) dailyTarget.coerceIn(1, MAX_TASK_DAILY_TARGET) else 1

fun parseDailyTimesMinutes(raw: String): List<Int> {
    if (raw.isBlank()) return emptyList()
    return raw.split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 0..1439 }
        .distinct()
        .sorted()
}

fun encodeDailyTimesMinutes(times: List<Int>): String =
    times.asSequence()
        .filter { it in 0..1439 }
        .distinct()
        .sorted()
        .take(MAX_TASK_DAILY_TARGET)
        .joinToString(",")

/**
 * Smart default waking-hour time slots for common daily frequencies
 * (e.g., medications taken 2x, 3x, or 4x daily).
 */
fun defaultTimesForDailyTarget(target: Int): List<Int> = when (target.coerceIn(1, MAX_TASK_DAILY_TARGET)) {
    1 -> listOf(9 * 60)                                               // 9:00 AM
    2 -> listOf(9 * 60, 21 * 60)                                      // 9:00 AM, 9:00 PM
    3 -> listOf(8 * 60, 14 * 60, 20 * 60)                             // 8:00 AM, 2:00 PM, 8:00 PM
    4 -> listOf(8 * 60, 12 * 60, 16 * 60, 20 * 60)                    // 8 AM, 12 PM, 4 PM, 8 PM
    5 -> listOf(8 * 60, 11 * 60, 14 * 60, 17 * 60, 20 * 60)           // 8 AM, 11 AM, 2 PM, 5 PM, 8 PM
    else -> listOf(7 * 60, 10 * 60, 13 * 60, 16 * 60, 19 * 60, 22 * 60)
}

fun Task.slotTimesMinutes(): List<Int> {
    if (!isRecurring) return emptyList()
    val parsed = parseDailyTimesMinutes(dailyTimesMinutes)
    return if (parsed.isEmpty()) emptyList() else parsed.take(effectiveDailyTarget)
}

fun Task.hasSpecificDailyTimes(): Boolean = slotTimesMinutes().size == effectiveDailyTarget

fun Task.isScheduledOn(epochDay: Long): Boolean {
    if (!isRecurring) return false
    val start = repeatStartEpochDay ?: return false
    val end = repeatEndEpochDay ?: return false
    if (epochDay !in start..end) return false
    val mask = repeatDaysMask and 127
    if (mask == 0) return false
    return (mask and (1 shl isoDayOfWeekIndex(epochDay))) != 0
}

fun Task.scheduledEpochDays(): List<Long> {
    if (!isRecurring) return emptyList()
    val start = repeatStartEpochDay ?: return emptyList()
    val end = repeatEndEpochDay ?: return emptyList()
    val mask = repeatDaysMask and 127
    if (mask == 0 || end < start) return emptyList()
    // Bound span defensively against corrupt backup spans.
    val safeEnd = minOf(end, start + 3650L)
    val result = ArrayList<Long>((safeEnd - start + 1).toInt().coerceAtMost(366))
    var dow = isoDayOfWeekIndex(start)
    for (day in start..safeEnd) {
        if ((mask and (1 shl dow)) != 0) {
            result.add(day)
        }
        dow = if (dow == 6) 0 else dow + 1
    }
    return result
}

fun Task.scheduledDaysCount(): Int {
    if (!isRecurring) return 0
    val start = repeatStartEpochDay ?: return 0
    val end = repeatEndEpochDay ?: return 0
    val mask = repeatDaysMask and 127
    if (mask == 0 || end < start) return 0
    val safeEnd = minOf(end, start + 3650L)
    var count = 0
    var dow = isoDayOfWeekIndex(start)
    for (day in start..safeEnd) {
        if ((mask and (1 shl dow)) != 0) count++
        dow = if (dow == 6) 0 else dow + 1
    }
    return count
}

/** 1-based ordinal of [epochDay] among this recurring task's scheduled days, or null if not scheduled. */
fun Task.dayNumberInCourse(epochDay: Long): Int? {
    if (!isScheduledOn(epochDay)) return null
    val start = repeatStartEpochDay ?: return null
    val mask = repeatDaysMask and 127
    var index = 0
    var dow = isoDayOfWeekIndex(start)
    for (day in start..epochDay) {
        if ((mask and (1 shl dow)) != 0) index++
        dow = if (dow == 6) 0 else dow + 1
    }
    return index
}

fun Task.slotTimeMillis(epochDay: Long, slotIndex: Int, zone: ZoneId = ZoneId.systemDefault()): Long? {
    val times = slotTimesMinutes()
    val minutes = times.getOrNull(slotIndex) ?: return null
    val date = LocalDate.ofEpochDay(epochDay)
    return date.atTime(LocalTime.of(minutes / 60, minutes % 60))
        .atZone(zone)
        .toInstant()
        .toEpochMilli()
}

fun formatScheduleMinutes(totalMinutes: Int): String {
    val clamped = ((totalMinutes % 1440) + 1440) % 1440
    val hour24 = clamped / 60
    val min = clamped % 60
    val suffix = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return if (min == 0) "$hour12 $suffix" else "%d:%02d %s".format(hour12, min, suffix)
}

fun formatScheduleMinutesFull(totalMinutes: Int): String {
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

fun formatRecurringSummary(
    start: LocalDate,
    end: LocalDate,
    daysMask: Int,
    dailyTarget: Int,
    timesMinutes: List<Int>
): String {
    val target = dailyTarget.coerceIn(1, MAX_TASK_DAILY_TARGET)
    val freqPart = when {
        target == 1 && daysMask == 127 -> "Once daily"
        target == 1 -> "1× on selected days"
        daysMask == 127 -> "${target}× daily"
        else -> "${target}× on selected days"
    }
    val timesPart = if (timesMinutes.size == target) {
        " (${timesMinutes.joinToString(", ") { formatScheduleMinutes(it) }})"
    } else if (target > 1) {
        " (anytime)"
    } else {
        ""
    }
    val spanDays = (end.toEpochDay() - start.toEpochDay() + 1L).coerceAtLeast(1L)
    val rangePart = if (start == end) {
        start.format(scheduleShortDateFmt)
    } else {
        "$spanDays days · ${start.format(scheduleShortDateFmt)} – ${end.format(scheduleShortDateFmt)}"
    }
    return "$freqPart$timesPart · $rangePart"
}

/**
 * Mirrors [nextHabitEntryOnToggle]: preserves first [TaskOccurrenceLog.completedAt]
 * across accidental unchecks and re-checks.
 */
fun nextTaskOccurrenceLogOnToggle(
    existing: TaskOccurrenceLog?,
    taskId: Long,
    epochDay: Long,
    slotIndex: Int,
    done: Boolean,
    nowMillis: Long
): TaskOccurrenceLog? = if (done) {
    TaskOccurrenceLog(
        taskId = taskId,
        epochDay = epochDay,
        slotIndex = slotIndex,
        status = 1,
        completedAt = resolveFirstCompletedAt(existing?.completedAt, nowMillis)
    )
} else {
    val firstCompletedAt = existing?.completedAt?.takeIf { it > 0L }
    if (firstCompletedAt != null) {
        TaskOccurrenceLog(
            taskId = taskId,
            epochDay = epochDay,
            slotIndex = slotIndex,
            status = 0,
            completedAt = firstCompletedAt
        )
    } else {
        null
    }
}
