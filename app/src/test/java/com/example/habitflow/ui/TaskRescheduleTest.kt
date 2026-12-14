package com.example.habitflow.ui

import com.example.habitflow.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class TaskRescheduleTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 14)
    private val tomorrow = today.plusDays(1)
    private val nextWeek = today.plusDays(7)

    private fun at(date: LocalDate, hour: Int, minute: Int): Long =
        LocalDateTime.of(date, java.time.LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun rescheduleTaskToDateShiftsReminderRelativeToDueDate() {
        val task = Task(
            id = 1L,
            title = "Pay rent",
            dueAt = at(today, 18, 0),
            reminderAt = at(today, 17, 45),
            createdEpochDay = today.toEpochDay()
        )

        val moved = rescheduleTaskToDate(task, tomorrow, zone)

        assertEquals(at(tomorrow, 18, 0), moved.dueAt)
        assertEquals(at(tomorrow, 17, 45), moved.reminderAt)
    }

    @Test
    fun rescheduleTaskToDatePreservesPreviousEveningReminderOffset() {
        val task = Task(
            id = 2L,
            title = "Morning flight",
            dueAt = at(tomorrow, 8, 0),
            reminderAt = at(today, 21, 0),
            createdEpochDay = today.toEpochDay()
        )

        val moved = rescheduleTaskToDate(task, nextWeek, zone)

        assertEquals(at(nextWeek, 8, 0), moved.dueAt)
        assertEquals(at(nextWeek.minusDays(1), 21, 0), moved.reminderAt)
    }

    @Test
    fun rescheduleTaskToDateMovesReminderWhenDueDateIsNull() {
        val task = Task(
            id = 3L,
            title = "Call dentist",
            dueAt = null,
            reminderAt = at(today, 15, 30),
            createdEpochDay = today.toEpochDay()
        )

        val moved = rescheduleTaskToDate(task, tomorrow, zone)

        assertNull(moved.dueAt)
        assertEquals(at(tomorrow, 15, 30), moved.reminderAt)
        assertEquals(tomorrow.toEpochDay(), moved.createdEpochDay)
    }

    @Test
    fun rescheduleTaskToDateLeavesNullReminderNull() {
        val task = Task(
            id = 4L,
            title = "Buy groceries",
            dueAt = at(today, 18, 0),
            reminderAt = null,
            createdEpochDay = today.toEpochDay()
        )

        val moved = rescheduleTaskToDate(task, tomorrow, zone)

        assertEquals(at(tomorrow, 18, 0), moved.dueAt)
        assertNull(moved.reminderAt)
    }
}
