package com.example.habitflow.data

import com.example.habitflow.reminders.nextRecurringTaskTrigger
import com.example.habitflow.ui.filterVisibleTasks
import com.example.habitflow.widget.buildTasksWidgetSnapshot
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TaskScheduleTest {
    private val zone = ZoneOffset.UTC
    // 2026-12-14 is a Monday (ISO bit 0).
    private val monday = LocalDate.of(2026, 12, 14)

    private fun medCourse(
        start: LocalDate = monday,
        days: Int = 7,
        dailyTarget: Int = 3,
        mask: Int = 127,
        remindOffset: Int? = 0
    ) = Task(
        id = 42L,
        title = "Take antibiotics",
        createdEpochDay = start.toEpochDay(),
        repeatStartEpochDay = start.toEpochDay(),
        repeatEndEpochDay = start.plusDays((days - 1).toLong()).toEpochDay(),
        repeatDaysMask = mask,
        dailyTarget = dailyTarget,
        dailyTimesMinutes = encodeDailyTimesMinutes(defaultTimesForDailyTarget(dailyTarget)),
        repeatRemindOffsetMinutes = remindOffset
    )

    @Test
    fun recurringCourseSchedulesOnlyWithinDateRangeAndWeekdayMask() {
        val monWedFri = (1 shl 0) or (1 shl 2) or (1 shl 4)
        val task = medCourse(days = 7, mask = monWedFri)

        assertTrue(task.isRecurring)
        assertEquals(3, task.scheduledDaysCount())
        assertTrue(task.isScheduledOn(monday.toEpochDay()))
        assertFalse(task.isScheduledOn(monday.plusDays(1).toEpochDay()))
        assertTrue(task.isScheduledOn(monday.plusDays(2).toEpochDay()))
        assertEquals(1, task.dayNumberInCourse(monday.toEpochDay()))
        assertEquals(2, task.dayNumberInCourse(monday.plusDays(2).toEpochDay()))
        assertEquals(3, task.dayNumberInCourse(monday.plusDays(4).toEpochDay()))
        assertNull(task.dayNumberInCourse(monday.plusDays(1).toEpochDay()))
        assertFalse(task.isScheduledOn(monday.minusDays(1).toEpochDay()))
        assertFalse(task.isScheduledOn(monday.plusDays(7).toEpochDay()))
    }

    @Test
    fun filterVisibleTasksShowsRecurringTaskOnlyOnScheduledDays() {
        val course = medCourse(days = 5)
        val dayBefore = filterVisibleTasks(listOf(course), selected = monday.minusDays(1), today = monday, showAllTasks = false, zone = zone)
        val dayThree = filterVisibleTasks(listOf(course), selected = monday.plusDays(2), today = monday, showAllTasks = false, zone = zone)
        val dayAfterEnd = filterVisibleTasks(listOf(course), selected = monday.plusDays(5), today = monday, showAllTasks = false, zone = zone)

        assertTrue(dayBefore.isEmpty())
        assertEquals(listOf(42L), dayThree.map { it.id })
        assertTrue(dayAfterEnd.isEmpty())
    }

    @Test
    fun nextRecurringTaskTriggerSkipsCompletedSlotsAndRespectsOffsetAndEnd() {
        val course = medCourse(days = 2, dailyTarget = 3, remindOffset = 15)
        // Default 3x times: 8:00 AM (480), 2:00 PM (840), 8:00 PM (1200) -> with 15m offset: 7:45, 13:45, 19:45
        val morning = monday.atTime(7, 30).atZone(zone)
        val first = nextRecurringTaskTrigger(course, morning)
        assertNotNull(first)
        assertEquals(monday.toEpochDay(), first!!.epochDay)
        assertEquals(0, first.slotIndex)
        assertEquals(monday.atTime(7, 45).atZone(zone).toInstant().toEpochMilli(), first.triggerAtMillis)

        // If slot 0 is already completed, skip straight to slot 1 (13:45)
        val skipFirst = nextRecurringTaskTrigger(course, morning, completedSlots = setOf(monday.toEpochDay() to 0))
        assertNotNull(skipFirst)
        assertEquals(1, skipFirst!!.slotIndex)
        assertEquals(monday.atTime(13, 45).atZone(zone).toInstant().toEpochMilli(), skipFirst.triggerAtMillis)

        // After the last dose on day 2, no further alarms are scheduled
        val afterCourse = monday.plusDays(1).atTime(20, 0).atZone(zone)
        assertNull(nextRecurringTaskTrigger(course, afterCourse))
    }

    @Test
    fun widgetSnapshotShowsDailySlotProgressAndOverdueDose() {
        val course = medCourse(days = 7, dailyTarget = 3)
        val logs = listOf(
            TaskOccurrenceLog(taskId = 42L, epochDay = monday.toEpochDay(), slotIndex = 0, status = 1, completedAt = 1000L)
        )
        // At 15:00 (3 PM), slot 1 (2:00 PM) is overdue!
        val now3pm = monday.atTime(15, 0).atZone(zone).toInstant().toEpochMilli()
        val snap = buildTasksWidgetSnapshot(listOf(course), today = monday, nowMillis = now3pm, zone = zone, taskLogs = logs)
        assertEquals(1, snap.openCount)
        assertEquals(0, snap.doneCount)
        assertTrue(snap.items.single().isOverdue)
        assertTrue(snap.items.single().meta.contains("1/3"))
    }

    @Test
    fun occurrenceLogPreservesFirstCompletedAtAcrossUncheckAndRecheck() {
        val t1 = 1_700_000_000_000L
        val t2 = 1_700_005_000_000L
        val first = nextTaskOccurrenceLogOnToggle(null, 42L, monday.toEpochDay(), 0, done = true, nowMillis = t1)
        assertEquals(TaskOccurrenceLog(42L, monday.toEpochDay(), 0, 1, t1), first)

        val unchecked = nextTaskOccurrenceLogOnToggle(first, 42L, monday.toEpochDay(), 0, done = false, nowMillis = t2)
        assertEquals(TaskOccurrenceLog(42L, monday.toEpochDay(), 0, 0, t1), unchecked)

        val rechecked = nextTaskOccurrenceLogOnToggle(unchecked, 42L, monday.toEpochDay(), 0, done = true, nowMillis = t2)
        assertEquals(TaskOccurrenceLog(42L, monday.toEpochDay(), 0, 1, t1), rechecked)
    }

    @Test
    fun recurringSummaryFormatsHumanReadableSentence() {
        val text = formatRecurringSummary(
            start = monday,
            end = monday.plusDays(6),
            daysMask = 127,
            dailyTarget = 3,
            timesMinutes = defaultTimesForDailyTarget(3)
        )
        assertTrue(text.contains("3× daily"))
        assertTrue(text.contains("7 days"))
        assertTrue(text.contains("8 AM"))
    }
}
