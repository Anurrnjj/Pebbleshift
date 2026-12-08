package com.example.habitflow.data

const val BACKUP_FORMAT_V1 = 1
const val BACKUP_FORMAT_V2 = 2
const val MIN_BACKUP_EPOCH_DAY = -25567L // 1900-01-01
const val MAX_BACKUP_EPOCH_DAY = 73050L  // 2170-01-01

data class BackupSettings(
    val name: String = "",
    val avatar: String = "",
    val bio: String = "",
    val themeMode: String = "system",
    val colorThemeId: String = "red",
    val compactMode: Boolean = false,
    val notifications: Boolean = true,
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val matchAppIcon: Boolean = true
)

data class BackupPayload(
    val format: Int,
    val habits: List<Habit>,
    val entries: List<HabitEntry>,
    val tasks: List<Task>,
    val settings: BackupSettings? = null
)

fun normalizeThemeMode(raw: String?): String = when (raw) {
    "system", "dark", "light" -> raw
    else -> "system"
}

fun validateBackupPayload(payload: BackupPayload) {
    require(payload.format in BACKUP_FORMAT_V1..BACKUP_FORMAT_V2) {
        "Unsupported backup format (${payload.format}). Please update PebbleShift."
    }
    val habitIds = payload.habits.map { it.id }
    require(habitIds.distinct().size == habitIds.size) { "Duplicate habit IDs in backup." }
    require(
        payload.habits.all {
            it.id > 0 &&
                it.name.isNotBlank() &&
                it.daysMask in 1..127 &&
                it.createdEpochDay in MIN_BACKUP_EPOCH_DAY..MAX_BACKUP_EPOCH_DAY &&
                (it.reminderMinutes == null || it.reminderMinutes in 0..1439)
        }
    ) { "Backup contains invalid habit data." }

    val habitIdSet = habitIds.toSet()
    require(
        payload.entries.all { entry ->
            entry.habitId in habitIdSet &&
                entry.epochDay in MIN_BACKUP_EPOCH_DAY..MAX_BACKUP_EPOCH_DAY &&
                entry.status in 1..2
        }
    ) { "Backup contains invalid habit history entries." }

    val taskIds = payload.tasks.map { it.id }
    require(taskIds.distinct().size == taskIds.size) { "Duplicate task IDs in backup." }
    require(payload.tasks.all { it.id > 0 && it.title.isNotBlank() }) {
        "Backup contains invalid task data."
    }
}
