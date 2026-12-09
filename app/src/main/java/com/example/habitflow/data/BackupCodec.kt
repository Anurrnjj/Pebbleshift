package com.example.habitflow.data

const val BACKUP_FORMAT_V1 = 1
const val BACKUP_FORMAT_V2 = 2
const val MIN_BACKUP_EPOCH_DAY = -25567L // 1900-01-01
const val MAX_BACKUP_EPOCH_DAY = 73050L  // 2170-01-01

data class BackupSettings(
    val name: String = "",
    val avatar: String = "",
    val bio: String = "",
    val themeMode: String = "dark",
    val colorThemeId: String = "violet",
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
    val habitIdSet = HashSet<Long>(payload.habits.size * 2)
    for (h in payload.habits) {
        require(habitIdSet.add(h.id)) { "Duplicate habit IDs in backup." }
        require(
            h.id > 0 &&
                h.name.isNotBlank() &&
                h.daysMask in 1..127 &&
                h.createdEpochDay in MIN_BACKUP_EPOCH_DAY..MAX_BACKUP_EPOCH_DAY &&
                (h.reminderMinutes == null || h.reminderMinutes in 0..1439)
        ) { "Backup contains invalid habit data." }
    }

    val entryKeys = HashSet<Pair<Long, Long>>(payload.entries.size * 2)
    for (entry in payload.entries) {
        require(
            entry.habitId in habitIdSet &&
                entry.epochDay in MIN_BACKUP_EPOCH_DAY..MAX_BACKUP_EPOCH_DAY &&
                entry.status in 1..2 &&
                (entry.completedAt == null || entry.completedAt >= 0L)
        ) { "Backup contains invalid habit history entries." }
        require(entryKeys.add(entry.habitId to entry.epochDay)) {
            "Duplicate habit history entries in backup."
        }
    }

    val taskIdSet = HashSet<Long>(payload.tasks.size * 2)
    for (t in payload.tasks) {
        require(taskIdSet.add(t.id)) { "Duplicate task IDs in backup." }
        require(
            t.id > 0 &&
                t.title.isNotBlank() &&
                t.createdEpochDay in MIN_BACKUP_EPOCH_DAY..MAX_BACKUP_EPOCH_DAY
        ) { "Backup contains invalid task data." }
    }
}
