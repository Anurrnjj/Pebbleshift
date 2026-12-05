package com.example.habitflow.ui

import com.example.habitflow.data.Habit
import com.example.habitflow.data.HabitEntry
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class AnalyticsTest {
    private val today = LocalDate.of(2026, 12, 10)
    private fun habit(id: Long = 1, start: LocalDate = today.minusDays(6), archived: Boolean = false) =
        Habit(id = id, name = "Read", createdEpochDay = start.toEpochDay(), archived = archived)
    private fun entry(id: Long, date: LocalDate) = HabitEntry(id, date.toEpochDay(), 1)

    @Test fun perfectWeekRequiresFullSevenDaysOfHistory() {
        val h = habit(start = today)
        val badges = calculateAchievements(listOf(h), listOf(entry(1, today)), today)
        assertFalse(badges.first { it.id == "week" }.unlocked)
        assertTrue(badges.first { it.id == "first" }.unlocked)
    }
    @Test fun completeSevenDayHistoryUnlocksPerfectWeek() {
        val h = habit()
        val entries = (0L..6L).map { entry(1, today.minusDays(it)) }
        val badges = calculateAchievements(listOf(h), entries, today)
        assertTrue(badges.first { it.id == "week" }.unlocked)
        assertTrue(badges.first { it.id == "seven" }.unlocked)
    }
    @Test fun archivedHabitsDoNotContributeToOverviewOrBadges() {
        val h = habit(archived = true)
        val entries = listOf(entry(1, today))
        assertEquals(0, calculateStats(listOf(h), entries, today).completed)
        assertFalse(calculateAchievements(listOf(h), entries, today).first { it.id == "first" }.unlocked)
    }
    @Test fun streakOverviewUsesBestIndividualHabit() {
        val h = habit(start = today.minusDays(2))
        val entries = (0L..2L).map { entry(1, today.minusDays(it)) }
        val stats = calculateStats(listOf(h), entries, today)
        assertEquals(3, stats.current)
        assertEquals(3, stats.best)
        assertEquals(100, stats.percent)
    }
    @Test fun neverMissTwiceCanRecoverAfterACompletedDay() {
        val h = habit(start = today.minusDays(3))
        assertFalse(calculateStats(listOf(h), emptyList(), today).neverMissTwice)
        assertTrue(calculateStats(listOf(h), listOf(entry(1, today)), today).neverMissTwice)
    }
}
