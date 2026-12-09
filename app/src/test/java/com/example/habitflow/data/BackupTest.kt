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
                compactMode = true,
                notifications = true,
                sound = false,
                haptics = true
            )
        )
        validateBackupPayload(payload)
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
}
