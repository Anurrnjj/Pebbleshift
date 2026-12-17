package com.example.habitflow.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.habitflow.HabitApp
import com.example.habitflow.MainActivity
import com.example.habitflow.R
import com.example.habitflow.data.Habit
import com.example.habitflow.data.Task
import com.example.habitflow.data.TaskOccurrenceLog
import com.example.habitflow.data.dayNumberInCourse
import com.example.habitflow.data.effectiveDailyTarget
import com.example.habitflow.data.formatScheduleMinutesFull
import com.example.habitflow.data.isRecurring
import com.example.habitflow.data.isScheduledOn
import com.example.habitflow.data.scheduledDaysCount
import com.example.habitflow.data.slotTimesMinutes
import com.example.habitflow.ui.AppIconManager
import com.example.habitflow.ui.GlassColorTheme
import com.example.habitflow.ui.HabitIconCatalog
import com.example.habitflow.widget.WidgetDestination
import com.example.habitflow.widget.WidgetRoutes
import com.example.habitflow.widget.WidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private const val TAG = "PebbleReminders"
internal const val CHANNEL_HABITS = "habit_reminders"
internal const val CHANNEL_TASKS = "task_reminders"
private const val PREFS_STATE = "reminder_state"
private const val ACTION_REMINDER = "com.example.habitflow.REMINDER"
private const val ACTION_SNOOZE_FIRE = "com.example.habitflow.SNOOZE_FIRE"
private const val ACTION_MARK_DONE = "com.example.habitflow.MARK_DONE"
private const val ACTION_SNOOZE = "com.example.habitflow.SNOOZE"
private const val EXTRA_TYPE = "type"
private const val EXTRA_ID = "id"
private const val EXTRA_EPOCH_DAY = "epoch_day"
private const val EXTRA_SLOT_INDEX = "slot_index"
private const val EXTRA_TRIGGER_AT = "trigger_at"
private const val SNOOZE_MILLIS = 15 * 60_000L
internal const val CATCH_UP_WINDOW_MILLIS = 2 * 60 * 60_000L
internal const val SWEEP_EARLY_LEEWAY_MILLIS = 15_000L
private const val ACTION_QUICKBOOT = "android.intent.action.QUICKBOOT_POWERON"
private const val ACTION_HTC_QUICKBOOT = "com.htc.intent.action.QUICKBOOT_POWERON"

private val ALLOWED_BOOT_ACTIONS = setOf(
    Intent.ACTION_BOOT_COMPLETED,
    ACTION_QUICKBOOT,
    ACTION_HTC_QUICKBOOT,
    Intent.ACTION_MY_PACKAGE_REPLACED,
    Intent.ACTION_DATE_CHANGED,
    Intent.ACTION_TIME_CHANGED,
    Intent.ACTION_TIMEZONE_CHANGED,
    "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
)

internal data class HabitTrigger(
    val epochDay: Long,
    val triggerAtMillis: Long
)

internal data class TaskSlotTrigger(
    val epochDay: Long,
    val slotIndex: Int,
    val triggerAtMillis: Long
)

internal fun nextRecurringTaskTrigger(
    task: Task,
    minTrigger: ZonedDateTime,
    completedSlots: Set<Pair<Long, Int>> = emptySet(),
    minSlotKey: Pair<Long, Int>? = null
): TaskSlotTrigger? {
    if (task.id <= 0L || !task.isRecurring) return null
    val offsetMinutes = task.repeatRemindOffsetMinutes ?: return null
    val times = task.slotTimesMinutes()
    if (times.isEmpty()) return null
    val startEpoch = task.repeatStartEpochDay ?: return null
    val endEpoch = minOf(task.repeatEndEpochDay ?: return null, startEpoch + 3650L)
    val scanStart = maxOf(startEpoch, minTrigger.toLocalDate().toEpochDay() - 1L)
    if (scanStart > endEpoch) return null

    for (dayEpoch in scanStart..endEpoch) {
        if (!task.isScheduledOn(dayEpoch)) continue
        val date = LocalDate.ofEpochDay(dayEpoch)
        for (slotIdx in times.indices) {
            if (minSlotKey != null && (dayEpoch < minSlotKey.first || (dayEpoch == minSlotKey.first && slotIdx <= minSlotKey.second))) {
                continue
            }
            if ((dayEpoch to slotIdx) in completedSlots) continue
            val minutes = times[slotIdx]
            val slotZdt = date.atTime(minutes / 60, minutes % 60).atZone(minTrigger.zone)
            val fireZdt = slotZdt.minusMinutes(offsetMinutes.toLong())
            if (fireZdt.isAfter(minTrigger)) {
                return TaskSlotTrigger(
                    epochDay = dayEpoch,
                    slotIndex = slotIdx,
                    triggerAtMillis = fireZdt.toInstant().toEpochMilli()
                )
            }
        }
    }
    return null
}

internal fun habitScheduledOnDay(habit: Habit, epochDay: Long): Boolean {
    if (epochDay < habit.createdEpochDay) return false
    val dow = LocalDate.ofEpochDay(epochDay).dayOfWeek.value - 1
    return (habit.daysMask and (1 shl dow)) != 0
}

internal fun nextHabitTrigger(
    habit: Habit,
    minTrigger: ZonedDateTime,
    minEpochDay: Long? = null
): HabitTrigger? {
    if (habit.id <= 0L) return null
    val minutes = habit.reminderMinutes ?: return null
    if (minutes !in 0..1439 || habit.archived || (habit.daysMask and 127) == 0) return null
    val startDate = LocalDate.ofEpochDay(habit.createdEpochDay)
    val minDate = minTrigger.toLocalDate()
    var baseDate = if (startDate.isAfter(minDate)) startDate else minDate
    if (minEpochDay != null) {
        val explicitMinDate = LocalDate.ofEpochDay(minEpochDay)
        if (explicitMinDate.isAfter(baseDate)) baseDate = explicitMinDate
    }
    for (offset in 0..7) {
        val d = baseDate.plusDays(offset.toLong())
        if ((habit.daysMask and (1 shl (d.dayOfWeek.value - 1))) == 0) continue
        val at = d.atTime(minutes / 60, minutes % 60).atZone(minTrigger.zone)
        if (at.isAfter(minTrigger)) {
            return HabitTrigger(epochDay = d.toEpochDay(), triggerAtMillis = at.toInstant().toEpochMilli())
        }
    }
    return null
}

internal fun isCatchUpEligible(
    scheduledAtMillis: Long,
    lastNotifiedAtMillis: Long?,
    nowMillis: Long,
    windowMillis: Long = CATCH_UP_WINDOW_MILLIS,
    earlyLeewayMillis: Long = 0L
): Boolean {
    if (scheduledAtMillis <= 0L) return false
    if (lastNotifiedAtMillis != null && lastNotifiedAtMillis == scheduledAtMillis) return false
    val effectiveNow = nowMillis + earlyLeewayMillis
    if (scheduledAtMillis > effectiveNow) return false
    return (nowMillis - scheduledAtMillis) <= windowMillis
}

enum class TestNotificationResult {
    SENT,
    APP_REMINDERS_OFF,
    SYSTEM_NOTIFICATIONS_OFF,
    CHANNEL_DISABLED
}

class Reminders(private val context: Context) {
    private val alarm: AlarmManager? = context.getSystemService(AlarmManager::class.java)
    private val notificationsManager: NotificationManager? = context.getSystemService(NotificationManager::class.java)
    private val powerManager: PowerManager? = context.getSystemService(PowerManager::class.java)
    private val statePrefs by lazy { context.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE) }
    private val alarmLock = Any()
    private val rescheduleMutex = Mutex()

    private fun schedKey(type: String, id: Long) = "sched:$type:$id"
    private fun schedDayKey(type: String, id: Long) = "sched_day:$type:$id"
    private fun schedSlotKey(type: String, id: Long) = "sched_slot:$type:$id"
    private fun notifiedKey(type: String, id: Long) = "notified:$type:$id"
    private fun snoozeKey(type: String, id: Long) = "snooze:$type:$id"
    private fun snoozeDayKey(type: String, id: Long) = "snooze_day:$type:$id"
    private fun snoozeSlotKey(type: String, id: Long) = "snooze_slot:$type:$id"

    private fun brandColor(): Int {
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val theme = AppIconManager.resolveTargetTheme(
            matchAppIcon = prefs.getBoolean(AppIconManager.PREF_MATCH_APP_ICON, true),
            colorThemeId = prefs.getString("color_theme", GlassColorTheme.VIOLET.id)
        )
        return AppIconManager.accentArgbFor(theme)
    }

    fun createChannel() {
        val nm = notificationsManager ?: return
        if (nm.getNotificationChannel("reminders") != null) {
            nm.deleteNotificationChannel("reminders")
        }
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_HABITS, "Habit reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Identity-based reminders for your habits"
                enableVibration(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_TASKS, "To-do reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Direct reminders for your to-do tasks"
                enableVibration(true)
            }
        )
    }

    fun notificationsEnabled(): Boolean =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("notifications", true)

    fun areSystemNotificationsEnabled(): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!runtimeGranted) return false
        return notificationsManager?.areNotificationsEnabled() ?: true
    }

    fun isChannelEnabled(channelId: String): Boolean {
        val nm = notificationsManager ?: return true
        val channel = nm.getNotificationChannel(channelId) ?: return true
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun areAllChannelsEnabled(): Boolean =
        isChannelEnabled(CHANNEL_HABITS) && isChannelEnabled(CHANNEL_TASKS)

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < 31 || (alarm?.canScheduleExactAlarms() == true)

    fun isIgnoringBatteryOptimizations(): Boolean =
        powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true

    private fun broadcastIntent(
        action: String,
        uriPath: String,
        type: String,
        id: Long,
        epochDay: Long? = null,
        triggerAtMillis: Long? = null,
        slotIndex: Int? = null
    ): Intent =
        Intent(context, ReminderReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("habitflow://$uriPath/$type/$id"))
            .putExtra(EXTRA_TYPE, type)
            .putExtra(EXTRA_ID, id)
            .apply {
                if (epochDay != null) putExtra(EXTRA_EPOCH_DAY, epochDay)
                if (triggerAtMillis != null) putExtra(EXTRA_TRIGGER_AT, triggerAtMillis)
                if (slotIndex != null) putExtra(EXTRA_SLOT_INDEX, slotIndex)
            }

    private fun pendingBroadcast(
        action: String,
        uriPath: String,
        type: String,
        id: Long,
        epochDay: Long? = null,
        triggerAtMillis: Long? = null,
        slotIndex: Int? = null
    ): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            0,
            broadcastIntent(action, uriPath, type, id, epochDay, triggerAtMillis, slotIndex),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun cancelAlarm(action: String, uriPath: String, type: String, id: Long) {
        val existing = PendingIntent.getBroadcast(
            context,
            0,
            broadcastIntent(action, uriPath, type, id),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarm?.cancel(existing)
        existing.cancel()
    }

    private fun scheduleAlarm(
        action: String,
        uriPath: String,
        type: String,
        id: Long,
        millis: Long,
        epochDay: Long? = null,
        slotIndex: Int? = null
    ) {
        val am = alarm ?: return
        val pi = pendingBroadcast(action, uriPath, type, id, epochDay = epochDay, triggerAtMillis = millis, slotIndex = slotIndex)
        try {
            if (canScheduleExact()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm rejected for $type:$id, falling back to inexact", e)
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            } catch (fallbackError: Exception) {
                Log.e(TAG, "Fallback alarm scheduling failed for $type:$id", fallbackError)
            }
        } catch (e: IllegalStateException) {
            Log.e(TAG, "AlarmManager refused alarm for $type:$id", e)
        }
    }

    private fun recordScheduled(type: String, id: Long, triggerAtMillis: Long, epochDay: Long? = null, slotIndex: Int? = null) {
        statePrefs.edit().apply {
            putLong(schedKey(type, id), triggerAtMillis)
            if (epochDay != null) putLong(schedDayKey(type, id), epochDay)
            else remove(schedDayKey(type, id))
            if (slotIndex != null) putInt(schedSlotKey(type, id), slotIndex)
            else remove(schedSlotKey(type, id))
            commit()
        }
    }

    private fun clearScheduled(type: String, id: Long) {
        statePrefs.edit()
            .remove(schedKey(type, id))
            .remove(schedDayKey(type, id))
            .remove(schedSlotKey(type, id))
            .commit()
    }

    private fun recordNotified(type: String, id: Long, triggerAtMillis: Long) {
        if (triggerAtMillis <= 0L) return
        statePrefs.edit()
            .putLong(notifiedKey(type, id), triggerAtMillis)
            .commit()
    }

    private fun getScheduledAt(type: String, id: Long): Long =
        statePrefs.getLong(schedKey(type, id), 0L)

    private fun getScheduledDay(type: String, id: Long): Long? =
        if (statePrefs.contains(schedDayKey(type, id))) statePrefs.getLong(schedDayKey(type, id), 0L) else null

    private fun getScheduledSlot(type: String, id: Long): Int? =
        if (statePrefs.contains(schedSlotKey(type, id))) statePrefs.getInt(schedSlotKey(type, id), 0) else null

    private fun getLastNotifiedAt(type: String, id: Long): Long? =
        if (statePrefs.contains(notifiedKey(type, id))) statePrefs.getLong(notifiedKey(type, id), 0L) else null

    private fun recordSnooze(type: String, id: Long, triggerAtMillis: Long, epochDay: Long? = null, slotIndex: Int? = null) {
        statePrefs.edit().apply {
            putLong(snoozeKey(type, id), triggerAtMillis)
            if (epochDay != null) putLong(snoozeDayKey(type, id), epochDay)
            else remove(snoozeDayKey(type, id))
            if (slotIndex != null) putInt(snoozeSlotKey(type, id), slotIndex)
            else remove(snoozeSlotKey(type, id))
            commit()
        }
    }

    private fun clearSnooze(type: String, id: Long) {
        statePrefs.edit()
            .remove(snoozeKey(type, id))
            .remove(snoozeDayKey(type, id))
            .remove(snoozeSlotKey(type, id))
            .commit()
    }

    private fun getSnoozeAt(type: String, id: Long): Long =
        statePrefs.getLong(snoozeKey(type, id), 0L)

    private fun getSnoozeDay(type: String, id: Long): Long? =
        if (statePrefs.contains(snoozeDayKey(type, id))) statePrefs.getLong(snoozeDayKey(type, id), 0L) else null

    private fun getSnoozeSlot(type: String, id: Long): Int? =
        if (statePrefs.contains(snoozeSlotKey(type, id))) statePrefs.getInt(snoozeSlotKey(type, id), 0) else null

    private fun clearAllItemState(type: String, id: Long) {
        statePrefs.edit()
            .remove(schedKey(type, id))
            .remove(schedDayKey(type, id))
            .remove(schedSlotKey(type, id))
            .remove(notifiedKey(type, id))
            .remove(snoozeKey(type, id))
            .remove(snoozeDayKey(type, id))
            .remove(snoozeSlotKey(type, id))
            .commit()
    }

    private fun clearAllScheduledAndSnoozeState() {
        synchronized(alarmLock) {
            val keysToRemove = statePrefs.all.keys.filter { key ->
                key.startsWith("sched:") ||
                    key.startsWith("sched_day:") ||
                    key.startsWith("sched_slot:") ||
                    key.startsWith("snooze:") ||
                    key.startsWith("snooze_day:") ||
                    key.startsWith("snooze_slot:")
            }
            if (keysToRemove.isNotEmpty()) {
                val editor = statePrefs.edit()
                keysToRemove.forEach { editor.remove(it) }
                editor.commit()
            }
        }
    }

    fun clearAllState() {
        synchronized(alarmLock) {
            statePrefs.edit().clear().commit()
        }
    }

    fun dismiss(type: String, id: Long) {
        synchronized(alarmLock) {
            cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id)
            clearSnooze(type, id)
            notificationsManager?.cancel("$type:$id", 0)
        }
    }

    fun cancel(type: String, id: Long) {
        synchronized(alarmLock) {
            cancelAlarm(ACTION_REMINDER, "reminder", type, id)
            cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id)
            clearAllItemState(type, id)
            notificationsManager?.cancel("$type:$id", 0)
        }
    }

    fun snooze(type: String, id: Long, epochDay: Long? = null, slotIndex: Int? = null) {
        synchronized(alarmLock) {
            cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id)
            clearSnooze(type, id)
            notificationsManager?.cancel("$type:$id", 0)
            if (!notificationsEnabled()) return
            val fireAt = System.currentTimeMillis() + SNOOZE_MILLIS
            val targetDay = epochDay ?: if (type == "habit") LocalDate.now().toEpochDay() else null
            recordSnooze(type, id, fireAt, targetDay, slotIndex)
            scheduleAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id, fireAt, epochDay = targetDay, slotIndex = slotIndex)
        }
    }

    fun habit(h: Habit) = scheduleHabit(h, ZonedDateTime.now(), minEpochDay = null)

    internal fun habitAfterFire(
        h: Habit,
        firedEpochDay: Long? = null,
        firedTriggerMillis: Long? = null
    ) {
        val nowPlusOne = ZonedDateTime.now().plusMinutes(1)
        val minTrigger = if (firedTriggerMillis != null && firedTriggerMillis > 0L) {
            val firedZdt = Instant.ofEpochMilli(firedTriggerMillis).atZone(nowPlusOne.zone).plusMinutes(1)
            if (firedZdt.isAfter(nowPlusOne)) firedZdt else nowPlusOne
        } else {
            nowPlusOne
        }
        val minDay = firedEpochDay?.plus(1L)
        scheduleHabit(h, minTrigger, minEpochDay = minDay)
    }

    private fun scheduleHabit(h: Habit, minTrigger: ZonedDateTime, minEpochDay: Long?) {
        if (h.id <= 0L) return
        synchronized(alarmLock) {
            cancelAlarm(ACTION_REMINDER, "reminder", "habit", h.id)
            if (!notificationsEnabled()) {
                clearScheduled("habit", h.id)
                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", h.id)
                clearSnooze("habit", h.id)
                notificationsManager?.cancel("habit:${h.id}", 0)
                return
            }
            val trigger = nextHabitTrigger(h, minTrigger, minEpochDay)
            if (trigger == null) {
                clearScheduled("habit", h.id)
                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", h.id)
                clearSnooze("habit", h.id)
                notificationsManager?.cancel("habit:${h.id}", 0)
                return
            }
            recordScheduled("habit", h.id, trigger.triggerAtMillis, trigger.epochDay)
            scheduleAlarm(
                action = ACTION_REMINDER,
                uriPath = "reminder",
                type = "habit",
                id = h.id,
                millis = trigger.triggerAtMillis,
                epochDay = trigger.epochDay
            )
        }
    }

    fun task(
        t: Task,
        completedSlots: Set<Pair<Long, Int>> = emptySet(),
        minTrigger: ZonedDateTime = ZonedDateTime.now(),
        minSlotKey: Pair<Long, Int>? = null
    ) {
        if (t.id <= 0L) return
        synchronized(alarmLock) {
            cancelAlarm(ACTION_REMINDER, "reminder", "task", t.id)
            if (t.isRecurring) {
                if (!notificationsEnabled() || t.repeatRemindOffsetMinutes == null) {
                    clearScheduled("task", t.id)
                    cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                    clearSnooze("task", t.id)
                    notificationsManager?.cancel("task:${t.id}", 0)
                    return
                }
                val trigger = nextRecurringTaskTrigger(t, minTrigger, completedSlots, minSlotKey)
                if (trigger == null) {
                    clearScheduled("task", t.id)
                    return
                }
                recordScheduled("task", t.id, trigger.triggerAtMillis, trigger.epochDay, trigger.slotIndex)
                scheduleAlarm(
                    action = ACTION_REMINDER,
                    uriPath = "reminder",
                    type = "task",
                    id = t.id,
                    millis = trigger.triggerAtMillis,
                    epochDay = trigger.epochDay,
                    slotIndex = trigger.slotIndex
                )
                return
            }
            val reminderAt = t.reminderAt
            if (t.completed || reminderAt == null || !notificationsEnabled()) {
                clearScheduled("task", t.id)
                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                clearSnooze("task", t.id)
                notificationsManager?.cancel("task:${t.id}", 0)
                return
            }
            if (reminderAt > System.currentTimeMillis()) {
                recordScheduled("task", t.id, reminderAt)
                scheduleAlarm(
                    action = ACTION_REMINDER,
                    uriPath = "reminder",
                    type = "task",
                    id = t.id,
                    millis = reminderAt
                )
            } else {
                clearScheduled("task", t.id)
            }
        }
    }

    private suspend fun deliverHabitIfDue(
        app: HabitApp,
        habit: Habit,
        targetEpochDay: Long,
        triggerAtMillis: Long,
        isSnooze: Boolean
    ): Boolean {
        if (habit.archived || habit.reminderMinutes == null) return false
        if (!notificationsEnabled()) return false
        if (targetEpochDay < habit.createdEpochDay) return false
        if (!isSnooze && !habitScheduledOnDay(habit, targetEpochDay)) return false
        if (app.db.habits().entry(habit.id, targetEpochDay)?.status == 1) return false

        val alreadyNotified = synchronized(alarmLock) {
            !isSnooze && triggerAtMillis > 0L && getLastNotifiedAt("habit", habit.id) == triggerAtMillis
        }
        if (alreadyNotified) return false
        val delivered = notifyHabit(habit, targetEpochDay)
        if (delivered && !isSnooze && triggerAtMillis > 0L) {
            synchronized(alarmLock) {
                recordNotified("habit", habit.id, triggerAtMillis)
            }
        }
        return delivered
    }

    private fun deliverTaskIfDue(
        task: Task,
        triggerAtMillis: Long,
        isSnooze: Boolean
    ): Boolean {
        if (task.completed || !notificationsEnabled()) return false
        if (!isSnooze && task.reminderAt == null) return false

        val alreadyNotified = synchronized(alarmLock) {
            !isSnooze && triggerAtMillis > 0L && getLastNotifiedAt("task", task.id) == triggerAtMillis
        }
        if (alreadyNotified) return false
        val delivered = notifyTask(task)
        if (delivered && !isSnooze && triggerAtMillis > 0L) {
            synchronized(alarmLock) {
                recordNotified("task", task.id, triggerAtMillis)
            }
        }
        return delivered
    }

    private suspend fun deliverRecurringTaskIfDue(
        app: HabitApp,
        task: Task,
        targetEpochDay: Long,
        slotIndex: Int,
        triggerAtMillis: Long,
        isSnooze: Boolean
    ): Boolean {
        if (!task.isRecurring || !notificationsEnabled()) return false
        if (!isSnooze && task.repeatRemindOffsetMinutes == null) return false
        if (!isSnooze && !task.isScheduledOn(targetEpochDay)) return false
        if (app.db.tasks().log(task.id, targetEpochDay, slotIndex)?.status == 1) return false

        val alreadyNotified = synchronized(alarmLock) {
            !isSnooze && triggerAtMillis > 0L && getLastNotifiedAt("task", task.id) == triggerAtMillis
        }
        if (alreadyNotified) return false
        val delivered = notifyRecurringTask(task, targetEpochDay, slotIndex)
        if (delivered && !isSnooze && triggerAtMillis > 0L) {
            synchronized(alarmLock) {
                recordNotified("task", task.id, triggerAtMillis)
            }
        }
        return delivered
    }

    internal suspend fun handleAlarmFire(
        app: HabitApp,
        action: String,
        type: String,
        id: Long,
        extraEpochDay: Long?,
        extraTriggerAt: Long?,
        extraSlotIndex: Int? = null
    ) = withContext(Dispatchers.IO) {
        rescheduleMutex.withLock {
            val isSnooze = action == ACTION_SNOOZE_FIRE
            val nowMillis = System.currentTimeMillis()
            val todayEpoch = LocalDate.now().toEpochDay()
            if (type == "habit") {
                val habit = app.db.habits().get(id)
                if (habit != null && habit.reminderMinutes != null && !habit.archived) {
                    val persistedTrigger = synchronized(alarmLock) {
                        if (isSnooze) getSnoozeAt("habit", id) else getScheduledAt("habit", id)
                    }
                    val persistedDay = synchronized(alarmLock) {
                        if (isSnooze) getSnoozeDay("habit", id) else getScheduledDay("habit", id)
                    }
                    val triggerAt = extraTriggerAt?.takeIf { it > 0L } ?: persistedTrigger
                    val targetDay = extraEpochDay ?: persistedDay ?: todayEpoch
                    if (isSnooze) {
                        synchronized(alarmLock) { clearSnooze("habit", id) }
                    }
                    deliverHabitIfDue(app, habit, targetDay, triggerAt, isSnooze)
                    if (!isSnooze) {
                        habitAfterFire(habit, firedEpochDay = targetDay, firedTriggerMillis = triggerAt)
                    }
                } else {
                    cancel("habit", id)
                }
            } else if (type == "task") {
                val task = app.db.tasks().get(id)
                if (task != null && task.isRecurring) {
                    val persistedTrigger = synchronized(alarmLock) {
                        if (isSnooze) getSnoozeAt("task", id) else getScheduledAt("task", id)
                    }
                    val persistedDay = synchronized(alarmLock) {
                        if (isSnooze) getSnoozeDay("task", id) else getScheduledDay("task", id)
                    }
                    val persistedSlot = synchronized(alarmLock) {
                        if (isSnooze) getSnoozeSlot("task", id) else getScheduledSlot("task", id)
                    }
                    val triggerAt = extraTriggerAt?.takeIf { it > 0L } ?: persistedTrigger
                    val targetDay = extraEpochDay ?: persistedDay ?: todayEpoch
                    val targetSlot = extraSlotIndex ?: persistedSlot ?: 0
                    if (isSnooze) {
                        synchronized(alarmLock) { clearSnooze("task", id) }
                    }
                    deliverRecurringTaskIfDue(app, task, targetDay, targetSlot, triggerAt, isSnooze)
                    if (!isSnooze) {
                        val completedSlots = completedSlotKeysFor(app.db.tasks().allLogs(), task.id)
                        val minNext = ZonedDateTime.now().plusSeconds(15)
                        task(task, completedSlots = completedSlots, minTrigger = minNext, minSlotKey = targetDay to targetSlot)
                    }
                } else if (task != null && !task.completed) {
                    val persistedTrigger = synchronized(alarmLock) {
                        if (isSnooze) getSnoozeAt("task", id) else getScheduledAt("task", id)
                    }
                    val triggerAt = extraTriggerAt?.takeIf { it > 0L }
                        ?: persistedTrigger.takeIf { it > 0L }
                        ?: (task.reminderAt ?: 0L)
                    if (isSnooze) {
                        synchronized(alarmLock) { clearSnooze("task", id) }
                    }
                    deliverTaskIfDue(task, triggerAt, isSnooze)
                    if (!isSnooze) {
                        synchronized(alarmLock) { clearScheduled("task", id) }
                    }
                } else {
                    cancel("task", id)
                }
            }
            // Coalesced sweep: deliver any other reminders due right now or recently delayed by Doze
            // in the same wakeup, and advance their next alarm.
            sweepDueRemindersLocked(app, nowMillis, earlyLeewayMillis = SWEEP_EARLY_LEEWAY_MILLIS)
        }
    }

    private fun completedSlotKeysFor(logs: List<TaskOccurrenceLog>, taskId: Long): Set<Pair<Long, Int>> {
        val set = HashSet<Pair<Long, Int>>()
        for (l in logs) {
            if (l.taskId == taskId && l.status == 1) {
                set.add(l.epochDay to l.slotIndex)
            }
        }
        return set
    }

    private suspend fun sweepDueRemindersLocked(
        app: HabitApp,
        nowMillis: Long,
        earlyLeewayMillis: Long
    ) {
        if (!notificationsEnabled()) return
        val todayEpoch = LocalDate.now().toEpochDay()
        val habits = app.db.habits().all()
        for (h in habits) {
            if (h.archived || h.reminderMinutes == null) continue
            val (schedAt, schedDay, lastNotified) = synchronized(alarmLock) {
                Triple(
                    getScheduledAt("habit", h.id),
                    getScheduledDay("habit", h.id),
                    getLastNotifiedAt("habit", h.id)
                )
            }
            if (isCatchUpEligible(schedAt, lastNotified, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                val targetDay = schedDay ?: Instant.ofEpochMilli(schedAt).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
                deliverHabitIfDue(app, h, targetDay, schedAt, isSnooze = false)
                habitAfterFire(h, firedEpochDay = targetDay, firedTriggerMillis = schedAt)
            }
            val (snoozeAt, snoozeDay) = synchronized(alarmLock) {
                getSnoozeAt("habit", h.id) to getSnoozeDay("habit", h.id)
            }
            if (isCatchUpEligible(snoozeAt, null, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                synchronized(alarmLock) {
                    cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", h.id)
                    clearSnooze("habit", h.id)
                }
                deliverHabitIfDue(app, h, snoozeDay ?: todayEpoch, snoozeAt, isSnooze = true)
            }
        }

        val allTasks = app.db.tasks().all()
        val allTaskLogs = app.db.tasks().allLogs()
        for (t in allTasks) {
            if (t.isRecurring) {
                if (t.repeatRemindOffsetMinutes != null) {
                    var schedAtLong = 0L
                    var schedDayLong: Long? = null
                    var schedSlotInt: Int? = null
                    var lastNotifiedLong: Long? = null
                    synchronized(alarmLock) {
                        schedAtLong = getScheduledAt("task", t.id)
                        schedDayLong = getScheduledDay("task", t.id)
                        schedSlotInt = getScheduledSlot("task", t.id)
                        lastNotifiedLong = getLastNotifiedAt("task", t.id)
                    }
                    if (isCatchUpEligible(schedAtLong, lastNotifiedLong, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                        val targetDay = schedDayLong ?: Instant.ofEpochMilli(schedAtLong).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
                        val targetSlot = schedSlotInt ?: 0
                        deliverRecurringTaskIfDue(app, t, targetDay, targetSlot, schedAtLong, isSnooze = false)
                        task(
                            t,
                            completedSlots = completedSlotKeysFor(allTaskLogs, t.id),
                            minTrigger = ZonedDateTime.now().plusSeconds(15),
                            minSlotKey = targetDay to targetSlot
                        )
                    }
                }
                val (snoozeAt, snoozeDay, snoozeSlot) = synchronized(alarmLock) {
                    Triple(getSnoozeAt("task", t.id), getSnoozeDay("task", t.id), getSnoozeSlot("task", t.id))
                }
                if (isCatchUpEligible(snoozeAt, null, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                    synchronized(alarmLock) {
                        cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                        clearSnooze("task", t.id)
                    }
                    deliverRecurringTaskIfDue(app, t, snoozeDay ?: todayEpoch, snoozeSlot ?: 0, snoozeAt, isSnooze = true)
                }
                continue
            }
            if (t.completed) continue
            val (schedAt, lastNotified) = synchronized(alarmLock) {
                getScheduledAt("task", t.id) to getLastNotifiedAt("task", t.id)
            }
            val candidateTrigger = when {
                schedAt > 0L -> schedAt
                t.reminderAt != null && t.reminderAt <= nowMillis + earlyLeewayMillis -> t.reminderAt
                else -> 0L
            }
            if (candidateTrigger > 0L &&
                isCatchUpEligible(candidateTrigger, lastNotified, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)
            ) {
                synchronized(alarmLock) {
                    cancelAlarm(ACTION_REMINDER, "reminder", "task", t.id)
                    clearScheduled("task", t.id)
                }
                deliverTaskIfDue(t, candidateTrigger, isSnooze = false)
            }
            val snoozeAt = synchronized(alarmLock) { getSnoozeAt("task", t.id) }
            if (isCatchUpEligible(snoozeAt, null, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                synchronized(alarmLock) {
                    cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                    clearSnooze("task", t.id)
                }
                deliverTaskIfDue(t, snoozeAt, isSnooze = true)
            }
        }
    }

    suspend fun reschedule() = withContext(Dispatchers.IO) {
        rescheduleMutex.withLock {
            val app = context.applicationContext as HabitApp
            val db = app.db
            val habits = db.habits().all()
            val allTasks = db.tasks().all()
            val allTaskLogs = db.tasks().allLogs()
            val activeTasks = allTasks.filter { it.isRecurring || !it.completed }
            val nowMillis = System.currentTimeMillis()

            if (!notificationsEnabled()) {
                habits.forEach { h ->
                    synchronized(alarmLock) {
                        cancelAlarm(ACTION_REMINDER, "reminder", "habit", h.id)
                        cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", h.id)
                        notificationsManager?.cancel("habit:${h.id}", 0)
                    }
                }
                allTasks.forEach { t ->
                    synchronized(alarmLock) {
                        cancelAlarm(ACTION_REMINDER, "reminder", "task", t.id)
                        cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                        notificationsManager?.cancel("task:${t.id}", 0)
                    }
                }
                clearAllScheduledAndSnoozeState()
                return@withLock
            }

            // Deliver any delayed/recently-due reminders before rescheduling so app launch,
            // reboot, or permission changes never silently cancel a pending Doze-deferred alarm.
            sweepDueRemindersLocked(app, nowMillis, earlyLeewayMillis = 0L)

            habits.forEach { h ->
                habit(h)
                reschedulePersistedSnooze("habit", h.id, allow = !h.archived && h.reminderMinutes != null, nowMillis = nowMillis)
            }
            activeTasks.forEach { t ->
                if (t.isRecurring) {
                    task(t, completedSlots = completedSlotKeysFor(allTaskLogs, t.id))
                    reschedulePersistedSnooze("task", t.id, allow = t.repeatRemindOffsetMinutes != null, nowMillis = nowMillis)
                } else {
                    task(t)
                    reschedulePersistedSnooze("task", t.id, allow = !t.completed, nowMillis = nowMillis)
                }
            }
            allTasks.filter { !it.isRecurring && it.completed }.forEach { t ->
                synchronized(alarmLock) {
                    cancelAlarm(ACTION_REMINDER, "reminder", "task", t.id)
                    cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                    clearScheduled("task", t.id)
                    clearSnooze("task", t.id)
                }
            }

            pruneOrphanedState(
                validHabitIds = habits.mapTo(HashSet()) { it.id },
                validTaskIds = allTasks.mapTo(HashSet()) { it.id }
            )
        }
    }

    private fun reschedulePersistedSnooze(type: String, id: Long, allow: Boolean, nowMillis: Long) {
        synchronized(alarmLock) {
            val snoozeAt = getSnoozeAt(type, id)
            if (!allow || snoozeAt <= nowMillis) {
                if (snoozeAt > 0L) {
                    cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id)
                    clearSnooze(type, id)
                }
                return
            }
            val snoozeDay = getSnoozeDay(type, id)
            val snoozeSlot = getSnoozeSlot(type, id)
            scheduleAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id, snoozeAt, epochDay = snoozeDay, slotIndex = snoozeSlot)
        }
    }

    private fun pruneOrphanedState(validHabitIds: Set<Long>, validTaskIds: Set<Long>) {
        synchronized(alarmLock) {
            val allKeys = statePrefs.all.keys
            val toRemove = mutableListOf<String>()
            for (key in allKeys) {
                val parts = key.split(':')
                if (parts.size != 3) continue
                val type = parts[1]
                val id = parts[2].toLongOrNull() ?: continue
                val exists = when (type) {
                    "habit" -> id in validHabitIds
                    "task" -> id in validTaskIds
                    else -> false
                }
                if (!exists) toRemove.add(key)
            }
            if (toRemove.isNotEmpty()) {
                val editor = statePrefs.edit()
                toRemove.forEach { editor.remove(it) }
                editor.commit()
            }
        }
    }

    private fun postNotification(
        channel: String,
        type: String,
        id: Long,
        title: String,
        text: String,
        expandedText: String? = null,
        epochDay: Long? = null,
        slotIndex: Int? = null
    ): Boolean {
        if (!areSystemNotificationsEnabled()) return false
        createChannel()
        if (!isChannelEnabled(channel)) return false
        val nm = notificationsManager ?: return false

        val destination = if (type == "task") WidgetDestination.TASKS else WidgetDestination.HABITS
        val launch = WidgetRoutes.createLaunchPendingIntent(
            context = context,
            destination = destination,
            requestCode = if (type == "task") 7502 else 7501
        )
        val doneAction = pendingBroadcast(ACTION_MARK_DONE, "action-done", type, id, epochDay = epochDay, slotIndex = slotIndex)
        val snoozeAction = pendingBroadcast(ACTION_SNOOZE, "action-snooze", type, id, epochDay = epochDay, slotIndex = slotIndex)
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_pebble_notif)
            .setColor(brandColor())
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(launch)
            .setAutoCancel(true)
            .addAction(0, "Mark done", doneAction)
            .addAction(0, "Snooze 15m", snoozeAction)
        if (!expandedText.isNullOrBlank()) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
        }
        return try {
            nm.notify("$type:$id", 0, builder.build())
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission rejected for $type:$id", e)
            false
        }
    }

    fun sendTestNotification(): TestNotificationResult {
        if (!notificationsEnabled()) return TestNotificationResult.APP_REMINDERS_OFF
        if (!areSystemNotificationsEnabled()) return TestNotificationResult.SYSTEM_NOTIFICATIONS_OFF
        createChannel()
        if (!areAllChannelsEnabled()) return TestNotificationResult.CHANNEL_DISABLED
        val nm = notificationsManager ?: return TestNotificationResult.SYSTEM_NOTIFICATIONS_OFF

        val launch = PendingIntent.getActivity(
            context,
            7500,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_HABITS)
            .setSmallIcon(R.drawable.ic_pebble_notif)
            .setColor(brandColor())
            .setContentTitle("PebbleShift reminders are working")
            .setContentText("You'll receive alerts here at your scheduled habit and task times.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(launch)
            .setAutoCancel(true)
            .build()
        return try {
            nm.notify("test:0", 0, notification)
            TestNotificationResult.SENT
        } catch (e: SecurityException) {
            Log.w(TAG, "Test notification failed due to permission", e)
            TestNotificationResult.SYSTEM_NOTIFICATIONS_OFF
        }
    }

    fun notifyHabit(h: Habit, epochDay: Long = LocalDate.now().toEpochDay()): Boolean {
        val identity = h.identity.trim()
        val cue = h.cue.trim()
        val note = h.note.trim()
        val glyph = HabitIconCatalog.fallbackEmoji(h.emoji)
        val title = if (identity.isNotEmpty()) {
            "$glyph Vote to become $identity"
        } else {
            "$glyph Time to ${h.name}"
        }
        val shortText = when {
            identity.isNotEmpty() && cue.isNotEmpty() -> "I will ${h.name}, $cue."
            identity.isNotEmpty() -> "${h.name} · Cast a vote for who you become."
            cue.isNotEmpty() -> "${h.name} ($cue)"
            note.isNotEmpty() -> note
            else -> "Small steps build lasting change."
        }
        val bigText = buildString {
            append("I will ${h.name}")
            if (cue.isNotEmpty()) append(", $cue")
            if (identity.isNotEmpty()) append(", so that I can become $identity")
            append(".")
            if (note.isNotEmpty()) append("\n2-min start: $note")
        }
        return postNotification(CHANNEL_HABITS, "habit", h.id, title, shortText, bigText, epochDay = epochDay)
    }

    fun notifyTask(t: Task): Boolean {
        val dueText = t.dueAt?.let {
            "Due " + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("MMM d, h:mm a"))
        } ?: "To-do reminder"
        return postNotification(CHANNEL_TASKS, "task", t.id, t.title, dueText)
    }

    fun notifyRecurringTask(t: Task, epochDay: Long, slotIndex: Int): Boolean {
        val times = t.slotTimesMinutes()
        val timeText = times.getOrNull(slotIndex)?.let(::formatScheduleMinutesFull)
        val target = t.effectiveDailyTarget
        val dayNum = t.dayNumberInCourse(epochDay)
        val totalDays = t.scheduledDaysCount()
        val text = buildString {
            if (timeText != null) append(timeText)
            if (target > 1) {
                if (isNotEmpty()) append(" · ")
                append("Dose ${slotIndex + 1} of $target")
            }
            if (dayNum != null && totalDays > 1) {
                if (isNotEmpty()) append(" · ")
                append("Day $dayNum of $totalDays")
            }
            if (isEmpty()) append("Scheduled reminder")
        }
        return postNotification(
            channel = CHANNEL_TASKS,
            type = "task",
            id = t.id,
            title = t.title,
            text = text,
            epochDay = epochDay,
            slotIndex = slotIndex
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val type = intent.getStringExtra(EXTRA_TYPE) ?: return
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        if (id <= 0L) return
        val extraEpochDay = if (intent.hasExtra(EXTRA_EPOCH_DAY)) intent.getLongExtra(EXTRA_EPOCH_DAY, -1L).takeIf { it >= 0L } else null
        val extraSlotIndex = if (intent.hasExtra(EXTRA_SLOT_INDEX)) intent.getIntExtra(EXTRA_SLOT_INDEX, -1).takeIf { it >= 0 } else null
        val extraTriggerAt = if (intent.hasExtra(EXTRA_TRIGGER_AT)) intent.getLongExtra(EXTRA_TRIGGER_AT, -1L).takeIf { it > 0L } else null
        val app = context.applicationContext as? HabitApp ?: return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_MARK_DONE -> {
                        if (type == "habit") {
                            val today = LocalDate.now().toEpochDay()
                            val targetDay = extraEpochDay?.coerceAtMost(today) ?: today
                            app.repository.setDone(id, targetDay, done = true, refreshWidgets = false)
                            app.reminders.dismiss("habit", id)
                            WidgetUpdater.refreshHabitsNow(app)
                        } else if (type == "task") {
                            app.db.tasks().get(id)?.let { t ->
                                if (t.isRecurring && extraEpochDay != null && extraSlotIndex != null) {
                                    app.repository.setTaskSlotDone(id, extraEpochDay, extraSlotIndex, done = true, refreshWidgets = false)
                                    app.reminders.dismiss("task", id)
                                    val completed = app.db.tasks().allLogs()
                                        .filter { it.taskId == id && it.status == 1 }
                                        .mapTo(HashSet()) { it.epochDay to it.slotIndex }
                                    app.reminders.task(t, completedSlots = completed)
                                } else {
                                    if (!t.completed) {
                                        app.repository.saveTask(t.copy(completed = true), refreshWidgets = false)
                                    }
                                    app.reminders.cancel("task", id)
                                }
                            }
                            WidgetUpdater.refreshTasksNow(app)
                        }
                    }
                    ACTION_SNOOZE -> app.reminders.snooze(type, id, epochDay = extraEpochDay, slotIndex = extraSlotIndex)
                    ACTION_REMINDER, ACTION_SNOOZE_FIRE -> {
                        app.reminders.handleAlarmFire(
                            app = app,
                            action = action,
                            type = type,
                            id = id,
                            extraEpochDay = extraEpochDay,
                            extraTriggerAt = extraTriggerAt,
                            extraSlotIndex = extraSlotIndex
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "ReminderReceiver error for $action $type:$id", e)
            } finally {
                pending.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in ALLOWED_BOOT_ACTIONS) return
        val app = context.applicationContext as? HabitApp ?: return
        val result = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.reminders.reschedule()
                WidgetUpdater.refreshAllNow(app)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "BootReceiver error for $action", e)
            } finally {
                result.finish()
            }
        }
    }
}
