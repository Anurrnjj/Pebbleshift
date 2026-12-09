package com.example.habitflow.ui

import com.example.habitflow.data.Habit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HabitStreakTest {
    private fun habit(start: LocalDate, mask: Int) = Habit(id = 1, name = "Read", daysMask = mask, createdEpochDay = start.toEpochDay())
    private fun done(vararg days: LocalDate) = days.associate { (1L to it.toEpochDay()) to 1 }

    @Test fun skipsUnscheduledDays() {
        val monday = LocalDate.of(2026, 12, 7)
        val h = habit(monday, (1 shl 0) or (1 shl 2))
        assertEquals(HabitStreak(2, 2), habitStreak(h, done(monday, monday.plusDays(2)), monday.plusDays(3)))
    }
    @Test fun missedScheduledDayBreaksStreak() {
        val monday = LocalDate.of(2026, 12, 7)
        val h = habit(monday, 127)
        assertEquals(HabitStreak(1, 1), habitStreak(h, done(monday, monday.plusDays(2)), monday.plusDays(2)))
    }
    @Test fun pendingTodayDoesNotBreakStreak() {
        val monday = LocalDate.of(2026, 12, 7)
        assertEquals(HabitStreak(1, 1), habitStreak(habit(monday, 127), done(monday), monday.plusDays(1)))
        assertEquals(HabitStreak(0, 1), habitStreak(habit(monday, 127), done(monday), monday.plusDays(2)))
    }
    @Test fun respectsCreationDateAndWeekday() {
        val monday = LocalDate.of(2026, 12, 7)
        val h = habit(monday, 1)
        assertFalse(scheduled(h, monday.minusWeeks(1)))
        assertTrue(scheduled(h, monday))
        assertFalse(scheduled(h, monday.plusDays(1)))
    }
    @Test fun futureCreatedOrEmptyMaskReturnsZeroStreak() {
        val monday = LocalDate.of(2026, 12, 7)
        assertEquals(HabitStreak(0, 0), habitStreak(habit(monday.plusDays(2), 127), done(monday), monday))
        assertEquals(HabitStreak(0, 0), habitStreak(habit(monday, 0), done(monday), monday))
    }
}
