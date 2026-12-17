package com.example.habitflow.ui

import com.example.habitflow.data.Habit
import com.example.habitflow.data.HabitEntry
import com.example.habitflow.data.Task
import com.example.habitflow.data.TaskOccurrenceLog
import com.example.habitflow.data.defaultTimesForDailyTarget
import com.example.habitflow.data.encodeDailyTimesMinutes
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

    @Test fun identityLabelNormalizationStripsLeadingPhrasesAndMergesBuckets() {
        assertEquals("a reader", normalizeIdentityLabel("  I am becoming a reader. "))
        assertEquals("a runner", normalizeIdentityLabel("Become   a runner!"))
        assertEquals("calm under pressure", normalizeIdentityLabel("I'm calm under pressure"))
        assertEquals("", normalizeIdentityLabel("   "))

        val h1 = Habit(id = 1, name = "Read 5 pages", identity = "I am a reader", createdEpochDay = today.minusDays(3).toEpochDay())
        val h2 = Habit(id = 2, name = "Take book notes", identity = "becoming A Reader.", createdEpochDay = today.minusDays(3).toEpochDay())
        val h3 = Habit(id = 3, name = "Walk", identity = "an active person", createdEpochDay = today.minusDays(3).toEpochDay())
        val h4 = Habit(id = 4, name = "Drink water", identity = "", createdEpochDay = today.minusDays(3).toEpochDay())
        val entries = listOf(
            entry(1, today.minusDays(1)),
            entry(1, today),
            entry(2, today),
            entry(3, today.minusDays(2)),
            entry(3, today.minusDays(1)),
            entry(4, today)
        )
        val stats = calculateStats(listOf(h1, h2, h3, h4), entries, today)
        assertEquals(2, stats.identityVotes.size)
        assertEquals(1, stats.unlinkedIdentityHabitCount)
        val reader = stats.identityVotes[0]
        assertEquals("a reader", reader.label)
        assertEquals(2, reader.todayVotes)
        assertEquals(3, reader.totalVotes)
        assertEquals(8, reader.scheduledTotal)
        assertEquals(37, reader.majorityPercent)
        assertEquals(5, reader.nextMilestone)
        assertEquals(2, reader.habitCount)
        val active = stats.identityVotes[1]
        assertEquals("an active person", active.label)
        assertEquals(0, active.todayVotes)
        assertEquals(2, active.totalVotes)
    }

    @Test fun bounceBackCountsSingleMissEpisodesFairlyAndFlagsComebackToday() {
        // h1: done d-5, missed d-4, done d-3 (bounce back #1), missed d-2, missed d-1 (1 double-miss episode), open today (not comeback since already missed twice)
        val h1 = habit(id = 1, start = today.minusDays(5))
        // h2: done d-2, missed d-1, open today -> comeback ready today, not penalized yet
        val h2 = habit(id = 2, start = today.minusDays(2))
        val entries = listOf(
            entry(1, today.minusDays(5)),
            entry(1, today.minusDays(3)),
            entry(2, today.minusDays(2))
        )
        val before = calculateStats(listOf(h1, h2), entries, today)
        assertEquals(1, before.bounceBacks)
        assertEquals(2, before.resolvedMisses)
        assertEquals(setOf(2L), before.comebackHabitIds)

        // Completing h2 today converts its comeback into a recovered bounce-back
        val after = calculateStats(listOf(h1, h2), entries + entry(2, today), today)
        assertEquals(2, after.bounceBacks)
        assertEquals(3, after.resolvedMisses)
        assertTrue(after.comebackHabitIds.isEmpty())
    }

    @Test fun todayVotesNarrativeAvoidsOverAttributingUnlinkedVotes() {
        val h1 = Habit(id = 1, name = "Read", identity = "a reader", createdEpochDay = today.toEpochDay())
        val h2 = Habit(id = 2, name = "Water", identity = "", createdEpochDay = today.toEpochDay())
        val stats = calculateStats(listOf(h1, h2), listOf(entry(1, today), entry(2, today)), today)
        val text = buildTodayVotesAnnotated(
            stats = stats,
            profileMotto = "",
            emphasisColor = androidx.compose.ui.graphics.Color.White,
            identityColor = androidx.compose.ui.graphics.Color.Yellow
        ).text
        assertEquals("Today you cast 2 votes — including 1 vote toward becoming a reader.", text)
        assertEquals(1, stats.activeDays)
        assertEquals(1, stats.majorityDays)
        assertEquals(5, nextVoteMilestone(4))
        assertEquals(66, nextVoteMilestone(50))
        assertEquals(null, habitStageLabel(0))
        assertEquals("Seeding", habitStageLabel(5))
        assertEquals("Growing", habitStageLabel(18))
        assertEquals("Rooting", habitStageLabel(45))
        assertEquals("Anchored", habitStageLabel(66))
    }

    @Test fun emaStrengthCompoundsAndDecaysGentlyOnSingleSlip() {
        val h = habit(id = 1, start = today.minusDays(29))
        val all30 = (0L..29L).map { entry(1, today.minusDays(it)) }
        val fullStats = calculateStats(listOf(h), all30, today)
        assertTrue(fullStats.systemStrength >= 75)
        assertEquals(84, fullStats.heatmap84.size)
        assertEquals(1f, fullStats.heatmap84.last(), 0.001f)

        // Missing a single day (yesterday) should gently dip strength rather than resetting to 0
        val slipped = all30.filterNot { it.epochDay == today.minusDays(1).toEpochDay() }
        val slippedStats = calculateStats(listOf(h), slipped, today)
        assertTrue(slippedStats.systemStrength in 65 until fullStats.systemStrength)
        assertEquals(slippedStats.systemStrength, slippedStats.perHabitStrength[1L])
    }

    @Test fun taskStatsTrackRecurringCoursesVelocityOnTimeAndCarryOver() {
        val zone = ZoneOffset.UTC
        val start = today.minusDays(2)
        val end = today.plusDays(4)
        val medCourse = Task(
            id = 10L,
            title = "Vitamin D",
            createdEpochDay = start.toEpochDay(),
            repeatStartEpochDay = start.toEpochDay(),
            repeatEndEpochDay = end.toEpochDay(),
            repeatDaysMask = 127,
            dailyTarget = 2,
            dailyTimesMinutes = encodeDailyTimesMinutes(defaultTimesForDailyTarget(2)) // 9 AM, 9 PM
        )
        val dueToday10am = today.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val doneToday930am = today.atTime(9, 30).atZone(zone).toInstant().toEpochMilli()
        val onTimeOneOff = Task(
            id = 11L,
            title = "Email report",
            completed = true,
            dueAt = dueToday10am,
            completedAt = doneToday930am,
            createdEpochDay = today.toEpochDay()
        )
        val carryOver = Task(
            id = 12L,
            title = "Old open task",
            completed = false,
            createdEpochDay = today.minusDays(2).toEpochDay()
        )
        val logs = listOf(
            TaskOccurrenceLog(10L, start.toEpochDay(), 0, 1, start.atTime(9, 5).atZone(zone).toInstant().toEpochMilli()),
            TaskOccurrenceLog(10L, start.toEpochDay(), 1, 1, start.atTime(21, 0).atZone(zone).toInstant().toEpochMilli()),
            TaskOccurrenceLog(10L, today.toEpochDay(), 0, 1, today.atTime(9, 0).atZone(zone).toInstant().toEpochMilli())
        )
        val ts = calculateTaskStats(listOf(medCourse, onTimeOneOff, carryOver), today, zone, taskLogs = logs)

        assertEquals(1, ts.carryOverOpen)
        assertEquals(100, ts.onTimePercent)
        assertEquals(1, ts.activeCourses.size)
        val course = ts.activeCourses.single()
        assertEquals("Vitamin D", course.title)
        assertEquals(3, course.currentDay)
        assertEquals(7, course.totalDays)
        assertEquals(1, course.todayDone)
        assertEquals(50, course.adherencePercent) // 3 completed out of 6 due so far (3 days × 2/day)
        assertTrue(course.isActiveToday)
        assertFalse(course.isFinished)
    }
}
