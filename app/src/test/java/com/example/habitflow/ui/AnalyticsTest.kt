package com.example.habitflow.ui

import com.example.habitflow.data.Habit
import com.example.habitflow.data.HabitEntry
import com.example.habitflow.data.Task
import java.time.LocalDate
import java.time.ZoneOffset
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

    @Test fun habitStatsTrackTodayCompletedAndTotal() {
        val h1 = habit(id = 1)
        val h2 = habit(id = 2)
        val stats = calculateStats(listOf(h1, h2), listOf(entry(1, today)), today)
        assertEquals(1, stats.todayCompleted)
        assertEquals(2, stats.todayTotal)
    }

    @Test fun taskStatsComputeTodayUpcomingAndWeeklyCompletionSeparately() {
        val zone = ZoneOffset.UTC
        val yesterday = today.minusDays(1)
        val tomorrow = today.plusDays(1)
        fun millis(d: LocalDate) = d.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()

        val tasks = listOf(
            Task(id = 1, title = "Yesterday done", completed = true, createdEpochDay = yesterday.toEpochDay()),
            Task(id = 2, title = "Today done", completed = true, createdEpochDay = today.toEpochDay()),
            Task(id = 3, title = "Today open", completed = false, dueAt = millis(today), createdEpochDay = today.toEpochDay()),
            Task(id = 4, title = "Upcoming open", completed = false, dueAt = millis(tomorrow), createdEpochDay = today.toEpochDay())
        )
        val ts = calculateTaskStats(tasks, today, zone)
        assertEquals(1, ts.todayCompleted)
        assertEquals(2, ts.todayTotal)
        assertEquals(50, ts.todayPercent)
        assertEquals(1, ts.upcomingOpen)
        assertEquals(2, ts.totalCompleted)
        assertEquals(4, ts.totalTasks)
        assertEquals(50, ts.overallPercent)
        assertEquals(listOf(0, 0, 0, 0, 0, 1, 1), ts.weeklyCompleted)
    }

    @Test fun habitAchievementsShowcaseProgressesWithRepetitionsAndStreaks() {
        val h1 = habit(id = 1, start = today.minusDays(99))
        val oneRep = calculateHabitAchievements(listOf(h1), listOf(entry(1, today)), today).single()
        assertEquals(1, oneRep.totalRepetitions)
        assertEquals(listOf("1", "3", "5"), oneRep.showcaseBadges.map { it.badgeNumber })
        assertEquals(listOf(true, false, false), oneRep.showcaseBadges.map { it.unlocked })
        assertTrue(oneRep.showcaseBadges.all { it.shape == BadgeShape.HEXAGON })

        val threeRepsEntries = (0L..2L).map { entry(1, today.minusDays(it)) }
        val threeReps = calculateHabitAchievements(listOf(h1), threeRepsEntries, today).single()
        assertEquals(3, threeReps.totalRepetitions)
        assertEquals(listOf("3", "5", "7"), threeReps.showcaseBadges.map { it.badgeNumber })
        assertEquals(listOf(BadgeShape.HEXAGON, BadgeShape.HEXAGON, BadgeShape.FLAME), threeReps.showcaseBadges.map { it.shape })
        assertEquals(listOf(true, false, false), threeReps.showcaseBadges.map { it.unlocked })

        val sevenDaysEntries = (0L..6L).map { entry(1, today.minusDays(it)) }
        val sevenDays = calculateHabitAchievements(listOf(h1), sevenDaysEntries, today).single()
        assertEquals(7, sevenDays.currentStreak)
        assertEquals(7, sevenDays.bestStreak)
        assertTrue(sevenDays.badges.first { it.id == "habit_1_streak_7" }.unlocked)

        val hundredRepsEntries = (0L..99L).map { entry(1, today.minusDays(it)) }
        val hundredReps = calculateHabitAchievements(listOf(h1), hundredRepsEntries, today).single()
        assertEquals(100, hundredReps.totalRepetitions)
        assertEquals(listOf("50", "100", "60"), hundredReps.showcaseBadges.map { it.badgeNumber })
        assertTrue(hundredReps.showcaseBadges.all { it.unlocked })
    }

    @Test fun archivedHabitsExcludedFromHabitAchievements() {
        val archived = habit(id = 1, archived = true)
        assertTrue(calculateHabitAchievements(listOf(archived), listOf(entry(1, today)), today).isEmpty())
    }

    @Test fun collectNewlyUnlockedCelebrationsReturnsOnlyUnseenUnlockedItems() {
        val h = habit(id = 1, start = today.minusDays(6))
        val entries = (0L..2L).map { entry(1, today.minusDays(it)) }
        val groups = calculateHabitAchievements(listOf(h), entries, today)
        val milestones = calculateAchievements(listOf(h), entries, today)

        val celebrations = collectNewlyUnlockedCelebrations(
            groups = groups,
            milestones = milestones,
            seenKeys = setOf("habit_1_rep_1", "milestone_first")
        )
        assertEquals(listOf("habit_1_rep_3"), celebrations.map { it.key })
        assertEquals("3", celebrations.single().badgeNumber)
        assertEquals(BadgeShape.HEXAGON, celebrations.single().shape)
    }

    @Test fun statsComputeCompletionTimeDistributionAndWeekdayRates() {
        val zone = ZoneOffset.UTC
        val h = habit(id = 1, start = today.minusDays(6))
        fun ts(day: LocalDate, hour: Int, minute: Int) =
            day.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

        val entries = listOf(
            HabitEntry(1, today.minusDays(2).toEpochDay(), 1, completedAt = ts(today.minusDays(2), 8, 0)),
            HabitEntry(1, today.minusDays(1).toEpochDay(), 1, completedAt = ts(today.minusDays(1), 8, 30)),
            HabitEntry(1, today.toEpochDay(), 1, completedAt = ts(today, 19, 0))
        )
        val stats = calculateStats(listOf(h), entries, today, zone)
        assertEquals(2, stats.hourlyCompletions[8])
        assertEquals(1, stats.hourlyCompletions[19])
        assertEquals(listOf(2, 0, 1, 0), stats.timeOfDayCounts)
        assertEquals(8, stats.peakHour)
        assertNotNull(stats.avgCompletionMinute)
        assertEquals(1f, stats.weekdayRates[today.dayOfWeek.value - 1], 0.001f)
        assertNotNull(stats.bestWeekday)
    }

    @Test fun statsComputeWeeklyMonthlyBucketsAndPerHabitRatesAccurately() {
        val h = habit(id = 1, start = today.minusDays(29))
        val entries = (0L..4L).map { entry(1, today.minusDays(it)) }
        val stats = calculateStats(listOf(h), entries, today)
        assertEquals(5, stats.completed)
        assertEquals(5, stats.current)
        assertEquals(5, stats.best)
        assertEquals(listOf(0f, 0f, 1f, 1f, 1f, 1f, 1f), stats.weekly)
        assertEquals(listOf(0f, 0f, 0f, 0f, 0f, 1f), stats.monthly)
        assertEquals(5 to 16, stats.perHabit[1L])
    }
}
