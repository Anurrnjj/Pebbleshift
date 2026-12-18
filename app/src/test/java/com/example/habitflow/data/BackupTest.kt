package com.example.habitflow.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupTest {
    private val sampleHabit = Habit(
        id = 1L,
        name = "Read 1 page",
        emoji = "📖",
        note = "2-min rule",
        daysMask = 127,
        reminderMinutes = 540,
        createdEpochDay = 20428L,
        archived = false,
        cue = "after coffee",
        identity = "a reader"
    )

    @Test
    fun acceptsLegacyFormatV1WithoutSettings() {
        val payload = BackupPayload(
            format = BACKUP_FORMAT_V1,
            habits = listOf(sampleHabit),
            entries = listOf(HabitEntry(1L, 20428L, 1)),
            tasks = listOf(Task(1L, "Buy groceries", completed = false)),
            settings = null
        )
        validateBackupPayload(payload)
    }

    @Test
    fun acceptsFormatV2WithSettings() {
        val payload = BackupPayload(
            format = BACKUP_FORMAT_V2,
            habits = listOf(sampleHabit),
            entries = listOf(HabitEntry(1L, 20428L, 1)),
            tasks = listOf(Task(2L, "Review goals", completed = true)),
            settings = BackupSettings(
                name = "Alex",
                avatar = "🚀",
                bio = "consistent builder",
                themeMode = "dark",
                colorThemeId = "blue",
                compactHabits = true,
                compactTasks = false,
                notifications = true,
                autoFollowup = false,
                sound = false,
                haptics = true
            )
        )
        validateBackupPayload(payload)
        assertEquals(true, BackupSettings().autoFollowup)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedFutureFormat() {
        validateBackupPayload(
            BackupPayload(
                format = 99,
                habits = emptyList(),
                entries = emptyList(),
                tasks = emptyList()
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOrphanHabitEntries() {
        validateBackupPayload(
            BackupPayload(
                format = BACKUP_FORMAT_V2,
                habits = listOf(sampleHabit),
                entries = listOf(HabitEntry(habitId = 999L, epochDay = 20428L, status = 1)),
                tasks = emptyList()
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateTaskIds() {
        validateBackupPayload(
            BackupPayload(
                format = BACKUP_FORMAT_V2,
                habits = emptyList(),
                entries = emptyList(),
                tasks = listOf(Task(1L, "A"), Task(1L, "B"))
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOutOfRangeTaskCreatedEpochDay() {
        validateBackupPayload(
            BackupPayload(
                format = BACKUP_FORMAT_V2,
                habits = emptyList(),
                entries = emptyList(),
                tasks = listOf(Task(1L, "Corrupt date", createdEpochDay = Long.MAX_VALUE))
            )
        )
    }

    @Test
    fun acceptsLegacyTaskWithZeroCreatedEpochDay() {
        validateBackupPayload(
            BackupPayload(
                format = BACKUP_FORMAT_V1,
                habits = emptyList(),
                entries = emptyList(),
                tasks = listOf(Task(1L, "Legacy task", createdEpochDay = 0L))
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateHabitEntries() {
        validateBackupPayload(
            BackupPayload(
                format = BACKUP_FORMAT_V2,
                habits = listOf(sampleHabit),
                entries = listOf(
                    HabitEntry(habitId = 1L, epochDay = 20428L, status = 1),
                    HabitEntry(habitId = 1L, epochDay = 20428L, status = 2)
                ),
                tasks = emptyList()
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeEntryCompletedAt() {
        validateBackupPayload(
            BackupPayload(
                format = BACKUP_FORMAT_V2,
                habits = listOf(sampleHabit),
                entries = listOf(HabitEntry(habitId = 1L, epochDay = 20428L, status = 1, completedAt = -1L)),
                tasks = emptyList()
            )
        )
    }

    @Test
    fun normalizesUnknownThemeModeToSystem() {
        assertEquals("dark", normalizeThemeMode("dark"))
        assertEquals("light", normalizeThemeMode("light"))
        assertEquals("system", normalizeThemeMode("system"))
        assertEquals("system", normalizeThemeMode("unknown"))
        assertEquals("system", normalizeThemeMode(null))
    }

    @Test
    fun resolvesSeparateCompactModeWithLegacyFallback() {
        assertEquals(true, resolveCompactMode(explicitValue = null, legacyValue = true))
        assertEquals(false, resolveCompactMode(explicitValue = null, legacyValue = false))
        assertEquals(false, resolveCompactMode(explicitValue = false, legacyValue = true))
        assertEquals(true, resolveCompactMode(explicitValue = true, legacyValue = false))
    }

    @Test
    fun habitPreservesFirstCompletedAtAcrossUncheckAndRecheck() {
        val firstTime = 1_700_000_000_000L
        val secondTime = 1_700_003_600_000L

        val firstDone = nextHabitEntryOnToggle(
            existing = null,
            habitId = 1L,
            epochDay = 20428L,
            done = true,
            nowMillis = firstTime
        )
        assertEquals(HabitEntry(1L, 20428L, 1, firstTime), firstDone)

        val unchecked = nextHabitEntryOnToggle(
            existing = firstDone,
            habitId = 1L,
            epochDay = 20428L,
            done = false,
            nowMillis = secondTime
        )
        assertEquals(HabitEntry(1L, 20428L, 0, firstTime), unchecked)

        val rechecked = nextHabitEntryOnToggle(
            existing = unchecked,
            habitId = 1L,
            epochDay = 20428L,
            done = true,
            nowMillis = secondTime
        )
        assertEquals(HabitEntry(1L, 20428L, 1, firstTime), rechecked)
    }

    @Test
    fun habitWithoutTimestampClearsOnUncheck() {
        val cleared = nextHabitEntryOnToggle(
            existing = HabitEntry(1L, 20428L, 1, completedAt = null),
            habitId = 1L,
            epochDay = 20428L,
            done = false,
            nowMillis = 1_700_000_000_000L
        )
        assertEquals(null, cleared)
    }

    @Test
    fun taskPreservesFirstCompletedAtAcrossUncheckAndRecheck() {
        val firstTime = 1_700_000_000_000L
        val secondTime = 1_700_007_200_000L
        val openTask = Task(id = 10L, title = "Write report", completed = false)

        val firstCompleted = reconcileTaskCompletion(
            incoming = openTask.copy(completed = true),
            existing = openTask,
            nowMillis = firstTime
        )
        assertEquals(true, firstCompleted.completed)
        assertEquals(firstTime, firstCompleted.completedAt)

        val unchecked = reconcileTaskCompletion(
            incoming = firstCompleted.copy(completed = false),
            existing = firstCompleted,
            nowMillis = secondTime
        )
        assertEquals(false, unchecked.completed)
        assertEquals(firstTime, unchecked.completedAt)

        val rechecked = reconcileTaskCompletion(
            incoming = unchecked.copy(completed = true),
            existing = unchecked,
            nowMillis = secondTime
        )
        assertEquals(true, rechecked.completed)
        assertEquals(firstTime, rechecked.completedAt)
    }

    @Test
    fun acceptsPreservedUncheckedHabitEntryInBackup() {
        validateBackupPayload(
            BackupPayload(
                format = BACKUP_FORMAT_V2,
                habits = listOf(sampleHabit),
                entries = listOf(HabitEntry(habitId = 1L, epochDay = 20428L, status = 0, completedAt = 1_700_000_000_000L)),
                tasks = listOf(Task(1L, "Done task", completed = true, completedAt = 1_700_000_000_000L))
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeTaskCompletedAt() {
        validateBackupPayload(
            BackupPayload(
                format = BACKUP_FORMAT_V2,
                habits = emptyList(),
                entries = emptyList(),
                tasks = listOf(Task(1L, "Invalid", completed = true, completedAt = -1L))
            )
        )
    }

    @Test
    fun acceptsRecurringTaskAndOccurrenceLogsInBackup() {
        val course = Task(
            id = 5L,
            title = "Eye drops",
            createdEpochDay = 20428L,
            repeatStartEpochDay = 20428L,
            repeatEndEpochDay = 20434L,
            repeatDaysMask = 127,
            dailyTarget = 3,
            dailyTimesMinutes = "480,840,1200",
            repeatRemindOffsetMinutes = 0
        )
        val logs = listOf(
            TaskOccurrenceLog(taskId = 5L, epochDay = 20428L, slotIndex = 0, status = 1, completedAt = 1_700_000_000_000L)
        )
        validateBackupPayload(
            BackupPayload(
                format = BACKUP_FORMAT_V2,
                habits = emptyList(),
                entries = emptyList(),
                tasks = listOf(course),
                taskLogs = logs
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOrphanTaskOccurrenceLogs() {
        validateBackupPayload(
            BackupPayload(
                format = BACKUP_FORMAT_V2,
                habits = emptyList(),
                entries = emptyList(),
                tasks = emptyList(),
                taskLogs = listOf(TaskOccurrenceLog(taskId = 999L, epochDay = 20428L, slotIndex = 0, status = 1))
            )
        )
    }
}
