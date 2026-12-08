package com.example.habitflow.ui

import com.example.habitflow.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TaskFilteringTest {
    private val zone = ZoneOffset.UTC
    private val yesterday = LocalDate.of(2026, 12, 7)
    private val today = LocalDate.of(2026, 12, 8)
    private val tomorrow = LocalDate.of(2026, 12, 9)

    private fun millisOn(date: LocalDate): Long =
        date.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun nextDayHidesPreviousDaysTasksInTodayAndAllViews() {
        val yesterdayUndatedOpen = Task(id = 1, title = "Old open undated", completed = false, dueAt = null, createdEpochDay = yesterday.toEpochDay())
        val yesterdayUndatedDone = Task(id = 2, title = "Old done undated", completed = true, dueAt = null, createdEpochDay = yesterday.toEpochDay())
        val yesterdayDatedOpen = Task(id = 3, title = "Old dated open", completed = false, dueAt = millisOn(yesterday), createdEpochDay = yesterday.toEpochDay())
        val legacyTask = Task(id = 4, title = "Legacy undated", completed = false, dueAt = null, createdEpochDay = 0L)
        val todayOpen = Task(id = 5, title = "Today open", completed = false, dueAt = null, createdEpochDay = today.toEpochDay())
        val todayDone = Task(id = 6, title = "Today done", completed = true, dueAt = millisOn(today), createdEpochDay = today.toEpochDay())
        val tomorrowOpen = Task(id = 7, title = "Tomorrow task", completed = false, dueAt = millisOn(tomorrow), createdEpochDay = today.toEpochDay())

        val allTasks = listOf(
            yesterdayUndatedOpen,
            yesterdayUndatedDone,
            yesterdayDatedOpen,
            legacyTask,
            todayOpen,
            todayDone,
            tomorrowOpen
        )

        val todayView = filterVisibleTasks(allTasks, selected = today, today = today, showAllTasks = false, zone = zone)
        assertEquals(listOf(5L, 6L), todayView.map { it.id })

        val allView = filterVisibleTasks(allTasks, selected = today, today = today, showAllTasks = true, zone = zone)
        assertEquals(listOf(5L, 7L, 6L), allView.map { it.id })

        val yesterdayHistoryView = filterVisibleTasks(allTasks, selected = yesterday, today = today, showAllTasks = false, zone = zone)
        assertEquals(listOf(1L, 3L, 2L), yesterdayHistoryView.map { it.id })

        assertNull(taskEffectiveDate(legacyTask, zone))
    }

    @Test
    fun allToggleOnDifferentDateDoesNotIncludeOtherDaysTasks() {
        val dayAfterTomorrow = tomorrow.plusDays(1)
        val yesterdayTask = Task(id = 1, title = "Yesterday task", completed = false, dueAt = millisOn(yesterday), createdEpochDay = yesterday.toEpochDay())
        val todayTask = Task(id = 2, title = "Today task", completed = false, dueAt = millisOn(today), createdEpochDay = today.toEpochDay())
        val tomorrowTask = Task(id = 3, title = "Tomorrow task", completed = false, dueAt = millisOn(tomorrow), createdEpochDay = today.toEpochDay())
        val laterTask = Task(id = 4, title = "Later task", completed = false, dueAt = millisOn(dayAfterTomorrow), createdEpochDay = today.toEpochDay())

        val allTasks = listOf(yesterdayTask, todayTask, tomorrowTask, laterTask)

        val onTomorrow = filterVisibleTasks(allTasks, selected = tomorrow, today = today, showAllTasks = true, zone = zone)
        assertEquals(listOf(3L), onTomorrow.map { it.id })

        val onYesterday = filterVisibleTasks(allTasks, selected = yesterday, today = today, showAllTasks = true, zone = zone)
        assertEquals(listOf(1L), onYesterday.map { it.id })
    }
}
