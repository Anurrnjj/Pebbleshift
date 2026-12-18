package com.example.habitflow.data

const val BACKUP_FORMAT_V1 = 1
const val BACKUP_FORMAT_V2 = 2
const val MIN_BACKUP_EPOCH_DAY = -25567L // 1900-01-01
const val MAX_BACKUP_EPOCH_DAY = 73050L  // 2170-01-01

const val PREF_COMPACT_MODE_LEGACY = "compact_mode"
const val PREF_COMPACT_HABITS = "compact_habits"
const val PREF_COMPACT_TASKS = "compact_tasks"
const val PREF_AUTO_FOLLOWUP = "auto_followup"

fun resolveCompactMode(explicitValue: Boolean?, legacyValue: Boolean): Boolean =
    explicitValue ?: legacyValue

/**
 * Records [nowMillis] only on the first completion; preserves an existing positive timestamp
 * if the habit or task was unchecked and later marked complete again.
 */
fun resolveFirstCompletedAt(existingCompletedAt: Long?, nowMillis: Long): Long =
    existingCompletedAt?.takeIf { it > 0L } ?: nowMillis

/**
 * Computes the next [HabitEntry] state when toggling a habit for a day:
 * - Marking done preserves any previously recorded first [HabitEntry.completedAt].
 * - Unchecking keeps a `status = 0` record with the first [HabitEntry.completedAt] so an
 *   accidental uncheck followed by re-check preserves the original time.
 */
fun nextHabitEntryOnToggle(
    existing: HabitEntry?,
    habitId: Long,
    epochDay: Long,
    done: Boolean,
    nowMillis: Long
): HabitEntry? = if (done) {
    HabitEntry(
        habitId = habitId,
        epochDay = epochDay,
        status = 1,
        completedAt = resolveFirstCompletedAt(existing?.completedAt, nowMillis)
    )
} else {
    val firstCompletedAt = existing?.completedAt?.takeIf { it > 0L }
    if (firstCompletedAt != null) {
        HabitEntry(
            habitId = habitId,
            epochDay = epochDay,
            status = 0,
            completedAt = firstCompletedAt
        )
    } else {
        null
    }
}

/**
 * Reconciles a [Task] save so [Task.completedAt] is recorded only on its first completion
 * and preserved across accidental unchecks, re-checks, and edits.
 */
fun reconcileTaskCompletion(
    incoming: Task,
    existing: Task?,
    nowMillis: Long
): Task {
    val firstCompletedAt = existing?.completedAt?.takeIf { it > 0L }
        ?: incoming.completedAt?.takeIf { it > 0L }
    return when {
        incoming.completed -> incoming.copy(completedAt = firstCompletedAt ?: nowMillis)
        firstCompletedAt != null -> incoming.copy(completedAt = firstCompletedAt)
        else -> incoming
    }
}

data class BackupSettings(
    val name: String = "",
    val avatar: String = "",
    val bio: String = "",
    val themeMode: String = "dark",
    val colorThemeId: String = "violet",
    val compactHabits: Boolean = false,
    val compactTasks: Boolean = false,
    val notifications: Boolean = true,
    val autoFollowup: Boolean = true,
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val matchAppIcon: Boolean = true
)

data class BackupPayload(
    val format: Int,
    val habits: List<Habit>,
    val entries: List<HabitEntry>,
    val tasks: List<Task>,
    val settings: BackupSettings? = null,
    val taskLogs: List<TaskOccurrenceLog> = emptyList()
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
                entry.status in 0..2 &&
                (entry.completedAt == null || entry.completedAt >= 0L)
        ) { "Backup contains invalid habit history entries." }
        require(entryKeys.add(entry.habitId to entry.epochDay)) {
            "Duplicate habit history entries in backup."
        }
    }

    val taskIdSet = HashSet<Long>(payload.tasks.size * 2)
    for (t in payload.tasks) {
        require(taskIdSet.add(t.id)) { "Duplicate task IDs in backup." }
        val validRecurrence = (t.repeatStartEpochDay == null && t.repeatEndEpochDay == null) ||
            (t.repeatStartEpochDay != null &&
                t.repeatEndEpochDay != null &&
                t.repeatStartEpochDay in MIN_BACKUP_EPOCH_DAY..MAX_BACKUP_EPOCH_DAY &&
                t.repeatEndEpochDay in t.repeatStartEpochDay..MAX_BACKUP_EPOCH_DAY &&
                t.repeatDaysMask in 1..127 &&
                t.dailyTarget in 1..MAX_TASK_DAILY_TARGET)
        require(
            t.id > 0 &&
                t.title.isNotBlank() &&
                t.createdEpochDay in MIN_BACKUP_EPOCH_DAY..MAX_BACKUP_EPOCH_DAY &&
                (t.completedAt == null || t.completedAt >= 0L) &&
                validRecurrence &&
                (t.repeatRemindOffsetMinutes == null || t.repeatRemindOffsetMinutes in 0..120)
        ) { "Backup contains invalid task data." }
    }

    val taskLogKeys = HashSet<Triple<Long, Long, Int>>(payload.taskLogs.size * 2)
    for (log in payload.taskLogs) {
        require(
            log.taskId in taskIdSet &&
                log.epochDay in MIN_BACKUP_EPOCH_DAY..MAX_BACKUP_EPOCH_DAY &&
                log.slotIndex in 0 until MAX_TASK_DAILY_TARGET &&
                log.status in 0..1 &&
                (log.completedAt == null || log.completedAt >= 0L)
        ) { "Backup contains invalid task schedule logs." }
        require(taskLogKeys.add(Triple(log.taskId, log.epochDay, log.slotIndex))) {
            "Duplicate task schedule logs in backup."
        }
    }
}
