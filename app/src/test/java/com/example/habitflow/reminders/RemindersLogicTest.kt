package com.example.habitflow.reminders

import com.example.habitflow.data.Habit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime

class RemindersLogicTest {
    private val zone = ZoneOffset.UTC
    // 2026-12-14 is a Monday (ISO day 1 -> bit 0).
    private val monday = LocalDate.of(2026, 12, 14)

    @Test
    fun nextHabitTriggerSchedulesSameDayWhenInFuture() {
        val habit = Habit(
            id = 1L,
            name = "Read",
            daysMask = 127,
            reminderMinutes = 9 * 60, // 09:00
            createdEpochDay = monday.toEpochDay()
        )
        val now = monday.atTime(8, 30).atZone(zone)
        val trigger = nextHabitTrigger(habit, now)

        assertNotNull(trigger)
        assertEquals(monday.toEpochDay(), trigger!!.epochDay)
        assertEquals(monday.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(), trigger.triggerAtMillis)
    }

    @Test
    fun nextHabitTriggerAdvancesToNextScheduledWeekdayWhenPassed() {
        val monWedFriMask = (1 shl 0) or (1 shl 2) or (1 shl 4)
        val habit = Habit(
            id = 2L,
            name = "Run",
            daysMask = monWedFriMask,
            reminderMinutes = 9 * 60,
            createdEpochDay = monday.toEpochDay()
        )
        val now = monday.atTime(9, 5).atZone(zone)
        val trigger = nextHabitTrigger(habit, now)

        val wednesday = monday.plusDays(2)
        assertNotNull(trigger)
        assertEquals(wednesday.toEpochDay(), trigger!!.epochDay)
        assertEquals(wednesday.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(), trigger.triggerAtMillis)
    }

    @Test
    fun nextHabitTriggerWrapsFullWeekForSingleWeekdayHabit() {
        val mondayOnlyMask = 1 shl 0
        val habit = Habit(
            id = 3L,
            name = "Weekly review",
            daysMask = mondayOnlyMask,
            reminderMinutes = 9 * 60,
            createdEpochDay = monday.toEpochDay()
        )
        val now = monday.atTime(9, 1).atZone(zone)
        val trigger = nextHabitTrigger(habit, now)

        val nextMonday = monday.plusDays(7)
        assertNotNull(trigger)
        assertEquals(nextMonday.toEpochDay(), trigger!!.epochDay)
    }

    @Test
    fun nextHabitTriggerWithMinEpochDayPreventsEarlyFireDuplicate() {
        val habit = Habit(
            id = 4L,
            name = "Stretch",
            daysMask = 127,
            reminderMinutes = 9 * 60,
            createdEpochDay = monday.toEpochDay()
        )
        // Simulate alarm waking up 2 minutes early at 08:58 on Monday
        val earlyWake = monday.atTime(8, 58).atZone(zone)
        val trigger = nextHabitTrigger(habit, earlyWake.plusMinutes(1), minEpochDay = monday.toEpochDay() + 1L)

        val tuesday = monday.plusDays(1)
        assertNotNull(trigger)
        assertEquals(tuesday.toEpochDay(), trigger!!.epochDay)
    }

    @Test
    fun nextHabitTriggerRespectsFutureStartDateAndRejectsArchived() {
        val wednesday = monday.plusDays(2)
        val futureHabit = Habit(
            id = 5L,
            name = "Journal",
            daysMask = 127,
            reminderMinutes = 7 * 60,
            createdEpochDay = wednesday.toEpochDay()
        )
        val now = monday.atTime(6, 0).atZone(zone)
        val trigger = nextHabitTrigger(futureHabit, now)
        assertNotNull(trigger)
        assertEquals(wednesday.toEpochDay(), trigger!!.epochDay)

        assertNull(nextHabitTrigger(futureHabit.copy(archived = true), now))
        assertNull(nextHabitTrigger(futureHabit.copy(reminderMinutes = null), now))
        assertNull(nextHabitTrigger(futureHabit.copy(daysMask = 0), now))
    }

    @Test
    fun catchUpEligibilityDeliversDelayedRemindersOnceWithinWindow() {
        val scheduled = ZonedDateTime.of(2026, 12, 14, 9, 0, 0, 0, zone).toInstant().toEpochMilli()

        // 5 minutes delayed by Doze, never notified -> eligible
        assertTrue(isCatchUpEligible(scheduled, lastNotifiedAtMillis = null, nowMillis = scheduled + 5 * 60_000L))

        // Already notified for this exact trigger -> not eligible (no duplicate)
        assertFalse(isCatchUpEligible(scheduled, lastNotifiedAtMillis = scheduled, nowMillis = scheduled + 5 * 60_000L))

        // Older than catch-up window -> not eligible (no stale spam)
        assertFalse(
            isCatchUpEligible(
                scheduled,
                lastNotifiedAtMillis = null,
                nowMillis = scheduled + CATCH_UP_WINDOW_MILLIS + 60_000L
            )
        )

        // Still in the future beyond early leeway -> not eligible yet
        assertFalse(isCatchUpEligible(scheduled, lastNotifiedAtMillis = null, nowMillis = scheduled - 60_000L))

        // Coalesced sweep: second habit at exact same minute while wakeup is 2s early -> eligible
        assertTrue(
            isCatchUpEligible(
                scheduled,
                lastNotifiedAtMillis = null,
                nowMillis = scheduled - 2_000L,
                earlyLeewayMillis = SWEEP_EARLY_LEEWAY_MILLIS
            )
        )
    }

    @Test
    fun habitScheduledOnDayValidatesLateNightOccurrenceDay() {
        val fridayOnly = 1 shl 4 // Friday = ISO day 5 -> bit 4
        val friday = LocalDate.of(2026, 12, 18)
        val saturday = friday.plusDays(1)
        val habit = Habit(
            id = 6L,
            name = "Evening wind-down",
            daysMask = fridayOnly,
            reminderMinutes = 23 * 60 + 55,
            createdEpochDay = friday.toEpochDay()
        )

        assertTrue(habitScheduledOnDay(habit, friday.toEpochDay()))
        assertFalse(habitScheduledOnDay(habit, saturday.toEpochDay()))
    }

    @Test
    fun snoozeDurationClampsTo20To60MinutesRange() {
        assertEquals(20, normalizeSnoozeMinutes(null))
        assertEquals(20, normalizeSnoozeMinutes(5))
        assertEquals(20, normalizeSnoozeMinutes(15))
        assertEquals(20, normalizeSnoozeMinutes(20))
        assertEquals(30, normalizeSnoozeMinutes(30))
        assertEquals(45, normalizeSnoozeMinutes(45))
        assertEquals(60, normalizeSnoozeMinutes(60))
        assertEquals(60, normalizeSnoozeMinutes(90))
        assertEquals(20 * 60_000L, snoozeDurationMillis(null))
        assertEquals(45 * 60_000L, snoozeDurationMillis(45))
        assertEquals(60 * 60_000L, snoozeDurationMillis(120))
    }

    @Test
    fun snoozePickerOptionsCover30To60MinutesAndFormatLabels() {
        assertEquals(listOf(30, 45, 60), SNOOZE_PICKER_MINUTES.toList())
        assertEquals("20 min", formatSnoozeActionLabel(20))
        assertEquals("30 min", formatSnoozeActionLabel(30))
        assertEquals("45 min", formatSnoozeActionLabel(45))
        assertEquals("1 hour", formatSnoozeActionLabel(60))
    }

    @Test
    fun autoFollowupAdvancesEvery10MinUpToCapAndRespectsToggle() {
        assertEquals(10, AUTO_FOLLOWUP_DELAY_MINUTES)
        assertEquals(10 * 60_000L, AUTO_FOLLOWUP_MILLIS)
        assertEquals(1, nextAutoFollowupCount(0, autoFollowupEnabled = true))
        assertEquals(2, nextAutoFollowupCount(1, autoFollowupEnabled = true))
        assertEquals(3, nextAutoFollowupCount(2, autoFollowupEnabled = true))
        assertNull(nextAutoFollowupCount(3, autoFollowupEnabled = true))
        assertNull(nextAutoFollowupCount(0, autoFollowupEnabled = false))
        assertEquals(1, nextAutoFollowupCount(-2, autoFollowupEnabled = true))
    }
}
