package com.example.habitflow.reminders

import com.example.habitflow.data.Habit
import com.example.habitflow.data.Task
import com.example.habitflow.data.defaultTimesForDailyTarget
import com.example.habitflow.data.encodeDailyTimesMinutes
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
    fun snoozeDurationNormalizesAndFormatsClearOneTapActionLabels() {
        assertEquals(15, QUICK_SNOOZE_MINUTES)
        assertEquals(60, LONG_SNOOZE_MINUTES)
        assertEquals(15, normalizeSnoozeMinutes(null))
        assertEquals(5, normalizeSnoozeMinutes(1))
        assertEquals(15, normalizeSnoozeMinutes(15))
        assertEquals(30, normalizeSnoozeMinutes(30))
        assertEquals(60, normalizeSnoozeMinutes(60))
        assertEquals(180, normalizeSnoozeMinutes(240))
        assertEquals(15 * 60_000L, snoozeDurationMillis(null))
        assertEquals(60 * 60_000L, snoozeDurationMillis(60))

        assertEquals("Snooze 15m", formatSnoozeActionLabel(QUICK_SNOOZE_MINUTES))
        assertEquals("Snooze 1h", formatSnoozeActionLabel(LONG_SNOOZE_MINUTES))
        assertEquals("Snooze 30m", formatSnoozeActionLabel(30))
        assertEquals("Snooze 2h", formatSnoozeActionLabel(120))
    }

    @Test
    fun autoFollowupAdvancesEvery10MinUpToCapAndFormatsSubText() {
        assertEquals(10, AUTO_FOLLOWUP_DELAY_MINUTES)
        assertEquals(10 * 60_000L, AUTO_FOLLOWUP_MILLIS)
        assertEquals(1, nextAutoFollowupCount(0, autoFollowupEnabled = true))
        assertEquals(2, nextAutoFollowupCount(1, autoFollowupEnabled = true))
        assertEquals(3, nextAutoFollowupCount(2, autoFollowupEnabled = true))
        assertNull(nextAutoFollowupCount(3, autoFollowupEnabled = true))
        assertNull(nextAutoFollowupCount(0, autoFollowupEnabled = false))
        assertEquals(1, nextAutoFollowupCount(-2, autoFollowupEnabled = true))

        assertNull(formatDeliverySubText(DeliveryKind.SCHEDULED))
        assertEquals("Snoozed reminder", formatDeliverySubText(DeliveryKind.SNOOZE))
        assertEquals("Follow-up 1 of 3", formatDeliverySubText(DeliveryKind.AUTO_FOLLOWUP, followupAttempt = 1))
        assertEquals("Follow-up 2 of 3", formatDeliverySubText(DeliveryKind.AUTO_FOLLOWUP, followupAttempt = 2))
        assertEquals("Final follow-up", formatDeliverySubText(DeliveryKind.AUTO_FOLLOWUP, followupAttempt = 3))
    }

    @Test
    fun isFiredAlarmCurrentRejectsCancelledAndSupersededBroadcasts() {
        val t1 = 1_700_000_000_000L
        val t2 = 1_700_003_600_000L

        // Active scheduled alarm matches
        assertTrue(isFiredAlarmCurrent(DeliveryKind.SCHEDULED, extraTriggerAt = t1, persistedTriggerAt = t1))
        // Racing broadcast from edited/advanced schedule rejected
        assertFalse(isFiredAlarmCurrent(DeliveryKind.SCHEDULED, extraTriggerAt = t1, persistedTriggerAt = t2))
        // Cleared scheduled alarm rejected unless matching one-off task reminderAt fallback
        assertFalse(isFiredAlarmCurrent(DeliveryKind.SCHEDULED, extraTriggerAt = t1, persistedTriggerAt = 0L))
        assertTrue(
            isFiredAlarmCurrent(
                DeliveryKind.SCHEDULED,
                extraTriggerAt = t1,
                persistedTriggerAt = 0L,
                expectedScheduledTriggerAt = t1
            )
        )

        // Snooze and follow-up must still exist in persisted state and match exact trigger
        assertTrue(isFiredAlarmCurrent(DeliveryKind.SNOOZE, extraTriggerAt = t1, persistedTriggerAt = t1))
        assertFalse(isFiredAlarmCurrent(DeliveryKind.SNOOZE, extraTriggerAt = t1, persistedTriggerAt = 0L))
        assertFalse(isFiredAlarmCurrent(DeliveryKind.SNOOZE, extraTriggerAt = t1, persistedTriggerAt = t2))

        assertTrue(isFiredAlarmCurrent(DeliveryKind.AUTO_FOLLOWUP, extraTriggerAt = t1, persistedTriggerAt = t1))
        assertFalse(isFiredAlarmCurrent(DeliveryKind.AUTO_FOLLOWUP, extraTriggerAt = t1, persistedTriggerAt = 0L))
        assertFalse(isFiredAlarmCurrent(DeliveryKind.AUTO_FOLLOWUP, extraTriggerAt = t1, persistedTriggerAt = t2))
    }

    @Test
    fun habitNotificationCopyUsesCleanGrammarAndDeduplicatesIdentityPrefix() {
        val fullHabit = Habit(
            id = 10L,
            name = "put on my running shoes",
            emoji = "🏃",
            cue = "at 7:00 AM in the kitchen.",
            identity = "I am becoming A runner!",
            note = "Shoes right by the front door"
        )
        val fullCopy = formatHabitNotificationCopy(fullHabit)
        assertEquals("🏃 Put on my running shoes", fullCopy.title)
        assertEquals("At 7:00 AM in the kitchen · Vote to become a runner", fullCopy.text)
        assertEquals(
            "At 7:00 AM in the kitchen · Vote to become a runner\nNote: Shoes right by the front door",
            fullCopy.expandedText
        )

        val nounHabit = Habit(id = 11L, name = "gym", emoji = "🏋️")
        val nounCopy = formatHabitNotificationCopy(nounHabit)
        assertEquals("🏋️ Gym", nounCopy.title)
        assertEquals("Small steps build lasting change.", nounCopy.text)
        assertNull(nounCopy.expandedText)

        val identityOnly = Habit(id = 12L, name = "Read 1 page", emoji = "📖", identity = "become a lifelong reader.")
        val idCopy = formatHabitNotificationCopy(identityOnly)
        assertEquals("📖 Read 1 page", idCopy.title)
        assertEquals("Cast a vote to become a lifelong reader.", idCopy.text)
        assertFalse(idCopy.text.contains("become become"))
        assertFalse(idCopy.text.contains(".."))
    }

    @Test
    fun taskAndRecurringTaskNotificationCopyFormatCleanly() {
        val now = ZonedDateTime.of(2026, 12, 14, 10, 0, 0, 0, zone)
        val dueToday = Task(
            id = 20L,
            title = "pay electricity bill",
            dueAt = ZonedDateTime.of(2026, 12, 14, 18, 0, 0, 0, zone).toInstant().toEpochMilli()
        )
        val todayCopy = formatTaskNotificationCopy(dueToday, now)
        assertEquals("Pay electricity bill", todayCopy.title)
        assertEquals("Due today at 6:00 PM", todayCopy.text)

        val dueTomorrow = Task(
            id = 21L,
            title = "Call dentist",
            dueAt = ZonedDateTime.of(2026, 12, 15, 9, 30, 0, 0, zone).toInstant().toEpochMilli()
        )
        assertEquals("Due tomorrow at 9:30 AM", formatTaskNotificationCopy(dueTomorrow, now).text)

        val noDue = Task(id = 22L, title = "Clean desk", dueAt = null)
        assertEquals("To-do reminder", formatTaskNotificationCopy(noDue, now).text)

        val recurring = Task(
            id = 23L,
            title = "take vitamins",
            createdEpochDay = monday.toEpochDay(),
            repeatStartEpochDay = monday.toEpochDay(),
            repeatEndEpochDay = monday.plusDays(6).toEpochDay(),
            repeatDaysMask = 127,
            dailyTarget = 3,
            dailyTimesMinutes = encodeDailyTimesMinutes(defaultTimesForDailyTarget(3)),
            repeatRemindOffsetMinutes = 0
        )
        val recCopy = formatRecurringTaskNotificationCopy(recurring, monday.plusDays(1).toEpochDay(), slotIndex = 1)
        assertEquals("Take vitamins", recCopy.title)
        assertEquals("2:00 PM · Check-in 2 of 3 · Day 2 of 7", recCopy.text)
    }

    @Test
    fun nextExactMinuteMillisAlignsRelativePresetsToZeroSeconds() {
        // 10:14:47 -> next exact minute is 10:15:00 -> +30m = 10:45:00
        val tenFourteen47 = ZonedDateTime.of(2026, 12, 14, 10, 14, 47, 0, zone).toInstant().toEpochMilli()
        val expected45 = ZonedDateTime.of(2026, 12, 14, 10, 45, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected45, nextExactMinuteMillis(tenFourteen47, 30))

        // Exact minute boundary 10:14:00 -> +30m = 10:44:00
        val tenFourteen00 = ZonedDateTime.of(2026, 12, 14, 10, 14, 0, 0, zone).toInstant().toEpochMilli()
        val expected44 = ZonedDateTime.of(2026, 12, 14, 10, 44, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected44, nextExactMinuteMillis(tenFourteen00, 30))
    }

    @Test
    fun scheduleChangeDetectorsDistinguishCosmeticVsScheduleEdits() {
        val h1 = Habit(id = 1L, name = "Read", reminderMinutes = 540, daysMask = 127, createdEpochDay = monday.toEpochDay())
        assertFalse(hasHabitReminderScheduleChanged(null, h1))
        assertFalse(hasHabitReminderScheduleChanged(h1, h1.copy(name = "Read 2 pages", note = "Updated")))
        assertTrue(hasHabitReminderScheduleChanged(h1, h1.copy(reminderMinutes = 600)))
        assertTrue(hasHabitReminderScheduleChanged(h1, h1.copy(daysMask = 31)))
        assertTrue(hasHabitReminderScheduleChanged(h1, h1.copy(archived = true)))

        val t1 = Task(id = 2L, title = "Pay rent", reminderAt = 1_700_000_000_000L)
        assertFalse(hasTaskReminderScheduleChanged(null, t1))
        assertFalse(hasTaskReminderScheduleChanged(t1, t1.copy(title = "Pay monthly rent")))
        assertTrue(hasTaskReminderScheduleChanged(t1, t1.copy(reminderAt = 1_700_003_600_000L)))
        assertTrue(hasTaskReminderScheduleChanged(t1, t1.copy(completed = true)))
    }
}
