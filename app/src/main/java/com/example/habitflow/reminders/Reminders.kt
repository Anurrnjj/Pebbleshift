package com.example.habitflow.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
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
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.habitflow.HabitApp
import com.example.habitflow.MainActivity
import com.example.habitflow.R
import com.example.habitflow.data.Habit
import com.example.habitflow.data.PREF_AUTO_FOLLOWUP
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
import com.example.habitflow.ui.capitalizeFirst
import com.example.habitflow.ui.normalizeIdentityLabel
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
import java.util.Locale

private const val TAG = "PebbleReminders"
internal const val CHANNEL_HABITS = "habit_reminders"
internal const val CHANNEL_TASKS = "task_reminders"
private const val PREFS_STATE = "reminder_state"
private const val KEY_LAST_ZONE_ID = "meta:last_zone_id"
private const val ACTION_REMINDER = "com.example.habitflow.REMINDER"
private const val ACTION_SNOOZE_FIRE = "com.example.habitflow.SNOOZE_FIRE"
private const val ACTION_FOLLOWUP_FIRE = "com.example.habitflow.FOLLOWUP_FIRE"
private const val ACTION_MARK_DONE = "com.example.habitflow.MARK_DONE"
private const val ACTION_SNOOZE = "com.example.habitflow.SNOOZE"
private const val ACTION_DISMISS_NOTIF = "com.example.habitflow.DISMISS_NOTIF"
private const val ACTION_OPEN_FROM_NOTIF = "com.example.habitflow.OPEN_FROM_NOTIF"
private const val EXTRA_TYPE = "type"
private const val EXTRA_ID = "id"
private const val EXTRA_EPOCH_DAY = "epoch_day"
private const val EXTRA_SLOT_INDEX = "slot_index"
private const val EXTRA_TRIGGER_AT = "trigger_at"
private const val EXTRA_SNOOZE_MINUTES = "snooze_minutes"
private const val EXTRA_FOLLOWUP_COUNT = "followup_count"
private const val EXTRA_NOTIF_TOKEN = "notif_token"
internal const val AUTO_FOLLOWUP_DELAY_MINUTES = 10
internal const val AUTO_FOLLOWUP_MILLIS = AUTO_FOLLOWUP_DELAY_MINUTES * 60_000L
internal const val MAX_AUTO_FOLLOWUPS = 3
internal const val MIN_SNOOZE_MINUTES = 5
internal const val MAX_SNOOZE_MINUTES = 180
internal const val QUICK_SNOOZE_MINUTES = 15
internal const val LONG_SNOOZE_MINUTES = 60
internal const val DEFAULT_SNOOZE_MINUTES = QUICK_SNOOZE_MINUTES
internal const val CATCH_UP_WINDOW_MILLIS = 2 * 60 * 60_000L
internal const val SWEEP_EARLY_LEEWAY_MILLIS = 15_000L
private const val RECEIVER_WAKE_LOCK_TIMEOUT_MS = 15_000L
private const val ACTION_QUICKBOOT = "android.intent.action.QUICKBOOT_POWERON"
private const val ACTION_HTC_QUICKBOOT = "com.htc.intent.action.QUICKBOOT_POWERON"
private const val ACTION_EXACT_ALARM_STATE_CHANGED = "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
private const val ACTION_APP_BLOCK_STATE_CHANGED = "android.app.action.APP_BLOCK_STATE_CHANGED"
private const val ACTION_CHANNEL_BLOCK_STATE_CHANGED = "android.app.action.NOTIFICATION_CHANNEL_BLOCK_STATE_CHANGED"

private val ALLOWED_BOOT_ACTIONS = setOf(
    Intent.ACTION_BOOT_COMPLETED,
    ACTION_QUICKBOOT,
    ACTION_HTC_QUICKBOOT,
    Intent.ACTION_MY_PACKAGE_REPLACED,
    Intent.ACTION_DATE_CHANGED,
    Intent.ACTION_TIME_CHANGED,
    Intent.ACTION_TIMEZONE_CHANGED,
    ACTION_EXACT_ALARM_STATE_CHANGED,
    ACTION_APP_BLOCK_STATE_CHANGED,
    ACTION_CHANNEL_BLOCK_STATE_CHANGED
)

private val notifTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
private val notifDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")
private val multiSpaceRegex = Regex("\\s+")
private val leadingArticleRegex = Regex("^(A|An|The|Someone)\\b")

internal data class HabitTrigger(
    val epochDay: Long,
    val triggerAtMillis: Long
)

internal data class TaskSlotTrigger(
    val epochDay: Long,
    val slotIndex: Int,
    val triggerAtMillis: Long
)

internal data class NotificationCopy(
    val title: String,
    val text: String,
    val expandedText: String? = null
)

internal fun nextRecurringTaskTrigger(
    task: Task,
    minTrigger: ZonedDateTime,
    completedSlots: Set<Pair<Long, Int>> = emptySet(),
    minSlotKey: Pair<Long, Int>? = null
): TaskSlotTrigger? {
    if (task.id <= 0L || !task.isRecurring) return null
    val offsetMinutes = task.repeatRemindOffsetMinutes?.takeIf { it >= 0 } ?: return null
    val times = task.slotTimesMinutes()
    if (times.isEmpty()) return null
    val startEpoch = task.repeatStartEpochDay ?: return null
    val endEpoch = minOf(task.repeatEndEpochDay ?: return null, startEpoch + 3650L)
    val scanStart = maxOf(
        startEpoch,
        minTrigger.toLocalDate().toEpochDay() - 1L,
        minSlotKey?.first ?: Long.MIN_VALUE
    )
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

internal enum class DeliveryKind {
    SCHEDULED,
    SNOOZE,
    AUTO_FOLLOWUP
}

internal fun isFiredAlarmCurrent(
    deliveryKind: DeliveryKind,
    extraTriggerAt: Long?,
    persistedTriggerAt: Long,
    expectedScheduledTriggerAt: Long? = null
): Boolean = when (deliveryKind) {
    DeliveryKind.SNOOZE, DeliveryKind.AUTO_FOLLOWUP ->
        persistedTriggerAt > 0L && (extraTriggerAt == null || extraTriggerAt == persistedTriggerAt)
    DeliveryKind.SCHEDULED -> when {
        persistedTriggerAt > 0L && extraTriggerAt != null -> extraTriggerAt == persistedTriggerAt
        persistedTriggerAt <= 0L && extraTriggerAt != null && expectedScheduledTriggerAt != null ->
            extraTriggerAt == expectedScheduledTriggerAt
        persistedTriggerAt <= 0L -> false
        else -> true
    }
}

internal fun normalizeSnoozeMinutes(minutes: Int?): Int =
    (minutes ?: DEFAULT_SNOOZE_MINUTES).coerceIn(MIN_SNOOZE_MINUTES, MAX_SNOOZE_MINUTES)

internal fun snoozeDurationMillis(minutes: Int?): Long =
    normalizeSnoozeMinutes(minutes) * 60_000L

internal fun formatSnoozeActionLabel(minutes: Int): String {
    val normalized = normalizeSnoozeMinutes(minutes)
    return if (normalized % 60 == 0) {
        "Snooze ${normalized / 60}h"
    } else {
        "Snooze ${normalized}m"
    }
}

internal fun formatDeliverySubText(
    deliveryKind: DeliveryKind,
    followupAttempt: Int = 1,
    maxFollowups: Int = MAX_AUTO_FOLLOWUPS
): String? = when (deliveryKind) {
    DeliveryKind.SCHEDULED -> null
    DeliveryKind.SNOOZE -> "Snoozed reminder"
    DeliveryKind.AUTO_FOLLOWUP -> {
        val safeMax = maxFollowups.coerceAtLeast(1)
        val clamped = followupAttempt.coerceIn(1, safeMax)
        if (clamped >= safeMax) "Final follow-up" else "Follow-up $clamped of $safeMax"
    }
}

internal fun nextAutoFollowupCount(
    currentCount: Int,
    autoFollowupEnabled: Boolean,
    maxFollowups: Int = MAX_AUTO_FOLLOWUPS
): Int? {
    if (!autoFollowupEnabled || maxFollowups <= 0) return null
    val next = currentCount.coerceAtLeast(0) + 1
    return if (next <= maxFollowups) next else null
}

internal fun hasHabitReminderScheduleChanged(previous: Habit?, updated: Habit): Boolean {
    if (previous == null) return false
    return previous.reminderMinutes != updated.reminderMinutes ||
        previous.daysMask != updated.daysMask ||
        previous.createdEpochDay != updated.createdEpochDay ||
        previous.archived != updated.archived
}

internal fun hasTaskReminderScheduleChanged(previous: Task?, updated: Task): Boolean {
    if (previous == null) return false
    return previous.completed != updated.completed ||
        previous.reminderAt != updated.reminderAt ||
        previous.isRecurring != updated.isRecurring ||
        previous.repeatStartEpochDay != updated.repeatStartEpochDay ||
        previous.repeatEndEpochDay != updated.repeatEndEpochDay ||
        previous.repeatDaysMask != updated.repeatDaysMask ||
        previous.dailyTarget != updated.dailyTarget ||
        previous.dailyTimesMinutes != updated.dailyTimesMinutes ||
        previous.repeatRemindOffsetMinutes != updated.repeatRemindOffsetMinutes
}

private fun cleanSentenceText(raw: String): String =
    raw.trim().replace(multiSpaceRegex, " ")

private fun ensureSentencePunctuation(text: String): String {
    if (text.isEmpty()) return text
    return when (text.last()) {
        '.', '!', '?' -> text
        else -> "$text."
    }
}

private fun formatIdentityPhrase(raw: String): String {
    val normalized = normalizeIdentityLabel(raw)
    if (normalized.isEmpty()) return ""
    return leadingArticleRegex.replace(normalized) { match ->
        match.value.lowercase(Locale.ROOT)
    }
}

internal fun formatHabitNotificationCopy(h: Habit): NotificationCopy {
    val glyph = HabitIconCatalog.fallbackEmoji(h.emoji)
    val displayName = cleanSentenceText(h.name).capitalizeFirst().ifEmpty { "Habit reminder" }
    val cue = cleanSentenceText(h.cue).trimEnd('.', '!').capitalizeFirst()
    val identity = formatIdentityPhrase(h.identity)
    val note = cleanSentenceText(h.note)

    val title = "$glyph $displayName"
    val shortText = when {
        cue.isNotEmpty() && identity.isNotEmpty() -> "$cue · Vote to become $identity"
        identity.isNotEmpty() -> ensureSentencePunctuation("Cast a vote to become $identity")
        cue.isNotEmpty() -> ensureSentencePunctuation(cue)
        note.isNotEmpty() -> note
        else -> "Small steps build lasting change."
    }
    val expandedText = when {
        note.isNotEmpty() && (cue.isNotEmpty() || identity.isNotEmpty()) -> "$shortText\nNote: $note"
        shortText.length > 42 -> shortText
        else -> null
    }
    return NotificationCopy(title = title, text = shortText, expandedText = expandedText)
}

internal fun formatTaskNotificationCopy(
    t: Task,
    nowZdt: ZonedDateTime = ZonedDateTime.now()
): NotificationCopy {
    val title = cleanSentenceText(t.title).capitalizeFirst().ifEmpty { "To-do reminder" }
    val dueText = t.dueAt?.let { dueMillis ->
        val dueZdt = Instant.ofEpochMilli(dueMillis).atZone(nowZdt.zone)
        val timeStr = dueZdt.format(notifTimeFormatter)
        val today = nowZdt.toLocalDate()
        when (dueZdt.toLocalDate()) {
            today -> "Due today at $timeStr"
            today.plusDays(1) -> "Due tomorrow at $timeStr"
            today.minusDays(1) -> "Due yesterday at $timeStr"
            else -> "Due ${dueZdt.format(notifDateFormatter)} at $timeStr"
        }
    } ?: "To-do reminder"
    return NotificationCopy(title = title, text = dueText)
}

internal fun formatRecurringTaskNotificationCopy(
    t: Task,
    epochDay: Long,
    slotIndex: Int
): NotificationCopy {
    val title = cleanSentenceText(t.title).capitalizeFirst().ifEmpty { "Scheduled task" }
    val times = t.slotTimesMinutes()
    val target = t.effectiveDailyTarget
    val safeSlot = slotIndex.coerceIn(0, (target - 1).coerceAtLeast(0))
    val timeText = times.getOrNull(safeSlot)?.let(::formatScheduleMinutesFull)
    val dayNum = t.dayNumberInCourse(epochDay)
    val totalDays = t.scheduledDaysCount()
    val text = buildString {
        if (timeText != null) append(timeText)
        if (target > 1) {
            if (isNotEmpty()) append(" · ")
            append("Check-in ${safeSlot + 1} of $target")
        }
        if (dayNum != null && totalDays > 1) {
            if (isNotEmpty()) append(" · ")
            append("Day $dayNum of $totalDays")
        }
        if (isEmpty()) append("Scheduled reminder")
    }
    return NotificationCopy(title = title, text = text)
}

internal fun nextExactMinuteMillis(nowMillis: Long, offsetMinutes: Int): Long {
    val baseMinute = (nowMillis / 60_000L) * 60_000L
    val ceilMinute = if (nowMillis % 60_000L == 0L) baseMinute else baseMinute + 60_000L
    return ceilMinute + offsetMinutes.coerceAtLeast(1) * 60_000L
}

private fun acquireReceiverWakeLock(
    context: Context,
    tagSuffix: String,
    timeoutMs: Long = RECEIVER_WAKE_LOCK_TIMEOUT_MS
): PowerManager.WakeLock? {
    return try {
        val pm = context.getSystemService(PowerManager::class.java) ?: return null
        pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PebbleShift:$tagSuffix").apply {
            setReferenceCounted(false)
            acquire(timeoutMs)
        }
    } catch (e: Exception) {
        Log.w(TAG, "Unable to acquire wake lock for $tagSuffix", e)
        null
    }
}

class Reminders(private val context: Context) {
    private val alarm: AlarmManager? = context.getSystemService(AlarmManager::class.java)
    private val notificationsManager: NotificationManager? = context.getSystemService(NotificationManager::class.java)
    private val powerManager: PowerManager? = context.getSystemService(PowerManager::class.java)
    private val statePrefs by lazy { context.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE) }
    private val alarmLock = Any()
    private val rescheduleMutex = Mutex()

    @Volatile
    private var lastRescheduleElapsedMs: Long = 0L

    private fun schedKey(type: String, id: Long) = "sched:$type:$id"
    private fun schedDayKey(type: String, id: Long) = "sched_day:$type:$id"
    private fun schedSlotKey(type: String, id: Long) = "sched_slot:$type:$id"
    private fun notifiedKey(type: String, id: Long) = "notified:$type:$id"
    private fun snoozeKey(type: String, id: Long) = "snooze:$type:$id"
    private fun snoozeDayKey(type: String, id: Long) = "snooze_day:$type:$id"
    private fun snoozeSlotKey(type: String, id: Long) = "snooze_slot:$type:$id"
    private fun followupKey(type: String, id: Long) = "followup:$type:$id"
    private fun followupDayKey(type: String, id: Long) = "followup_day:$type:$id"
    private fun followupSlotKey(type: String, id: Long) = "followup_slot:$type:$id"
    private fun followupCountKey(type: String, id: Long) = "followup_count:$type:$id"
    private fun notifTokenKey(type: String, id: Long) = "notif_token:$type:$id"
    private fun notifDayKey(type: String, id: Long) = "notif_day:$type:$id"
    private fun notifSlotKey(type: String, id: Long) = "notif_slot:$type:$id"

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
                description = "Scheduled reminders for your habits"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_TASKS, "To-do reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Scheduled reminders for your to-do tasks"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
    }

    fun notificationsEnabled(): Boolean =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("notifications", true)

    fun autoFollowupEnabled(): Boolean =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean(PREF_AUTO_FOLLOWUP, true)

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
        slotIndex: Int? = null,
        snoozeMinutes: Int? = null,
        followupCount: Int? = null,
        notifToken: Long? = null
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
                if (snoozeMinutes != null) putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                if (followupCount != null) putExtra(EXTRA_FOLLOWUP_COUNT, followupCount)
                if (notifToken != null) putExtra(EXTRA_NOTIF_TOKEN, notifToken)
            }

    private fun pendingBroadcast(
        action: String,
        uriPath: String,
        type: String,
        id: Long,
        epochDay: Long? = null,
        triggerAtMillis: Long? = null,
        slotIndex: Int? = null,
        snoozeMinutes: Int? = null,
        followupCount: Int? = null,
        notifToken: Long? = null
    ): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            0,
            broadcastIntent(
                action = action,
                uriPath = uriPath,
                type = type,
                id = id,
                epochDay = epochDay,
                triggerAtMillis = triggerAtMillis,
                slotIndex = slotIndex,
                snoozeMinutes = snoozeMinutes,
                followupCount = followupCount,
                notifToken = notifToken
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notificationLaunchPendingIntent(
        type: String,
        id: Long,
        notifToken: Long
    ): PendingIntent {
        val destination = if (type == "task") WidgetDestination.TASKS else WidgetDestination.HABITS
        val intent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_FROM_NOTIF
            data = Uri.parse("habitflow://open-notif/$type/$id")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(WidgetRoutes.EXTRA_DESTINATION, destination.routeKey)
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_NOTIF_TOKEN, notifToken)
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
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
        slotIndex: Int? = null,
        followupCount: Int? = null
    ) {
        val am = alarm ?: return
        val pi = pendingBroadcast(
            action = action,
            uriPath = uriPath,
            type = type,
            id = id,
            epochDay = epochDay,
            triggerAtMillis = millis,
            slotIndex = slotIndex,
            followupCount = followupCount
        )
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

    private fun clearNotified(type: String, id: Long) {
        statePrefs.edit().remove(notifiedKey(type, id)).commit()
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

    private fun recordFollowup(
        type: String,
        id: Long,
        triggerAtMillis: Long,
        count: Int,
        epochDay: Long? = null,
        slotIndex: Int? = null
    ) {
        statePrefs.edit().apply {
            putLong(followupKey(type, id), triggerAtMillis)
            putInt(followupCountKey(type, id), count)
            if (epochDay != null) putLong(followupDayKey(type, id), epochDay)
            else remove(followupDayKey(type, id))
            if (slotIndex != null) putInt(followupSlotKey(type, id), slotIndex)
            else remove(followupSlotKey(type, id))
            commit()
        }
    }

    private fun clearFollowup(type: String, id: Long) {
        statePrefs.edit()
            .remove(followupKey(type, id))
            .remove(followupDayKey(type, id))
            .remove(followupSlotKey(type, id))
            .remove(followupCountKey(type, id))
            .commit()
    }

    private fun getFollowupAt(type: String, id: Long): Long =
        statePrefs.getLong(followupKey(type, id), 0L)

    private fun getFollowupDay(type: String, id: Long): Long? =
        if (statePrefs.contains(followupDayKey(type, id))) statePrefs.getLong(followupDayKey(type, id), 0L) else null

    private fun getFollowupSlot(type: String, id: Long): Int? =
        if (statePrefs.contains(followupSlotKey(type, id))) statePrefs.getInt(followupSlotKey(type, id), 0) else null

    private fun getFollowupCount(type: String, id: Long): Int =
        statePrefs.getInt(followupCountKey(type, id), 1).coerceAtLeast(1)

    private fun recordDisplayedNotification(type: String, id: Long, epochDay: Long? = null, slotIndex: Int? = null): Long {
        val prev = statePrefs.getLong(notifTokenKey(type, id), 0L)
        val token = maxOf(System.currentTimeMillis(), prev + 1L)
        statePrefs.edit().apply {
            putLong(notifTokenKey(type, id), token)
            if (epochDay != null) putLong(notifDayKey(type, id), epochDay)
            else remove(notifDayKey(type, id))
            if (slotIndex != null) putInt(notifSlotKey(type, id), slotIndex)
            else remove(notifSlotKey(type, id))
            commit()
        }
        return token
    }

    private fun getNotifToken(type: String, id: Long): Long? =
        if (statePrefs.contains(notifTokenKey(type, id))) statePrefs.getLong(notifTokenKey(type, id), 0L).takeIf { it > 0L } else null

    private fun getNotifDay(type: String, id: Long): Long? =
        if (statePrefs.contains(notifDayKey(type, id))) statePrefs.getLong(notifDayKey(type, id), 0L) else null

    private fun getNotifSlot(type: String, id: Long): Int? =
        if (statePrefs.contains(notifSlotKey(type, id))) statePrefs.getInt(notifSlotKey(type, id), 0) else null

    private fun clearNotifMeta(type: String, id: Long) {
        statePrefs.edit()
            .remove(notifTokenKey(type, id))
            .remove(notifDayKey(type, id))
            .remove(notifSlotKey(type, id))
            .commit()
    }

    private fun clearAllItemState(type: String, id: Long) {
        statePrefs.edit()
            .remove(schedKey(type, id))
            .remove(schedDayKey(type, id))
            .remove(schedSlotKey(type, id))
            .remove(notifiedKey(type, id))
            .remove(snoozeKey(type, id))
            .remove(snoozeDayKey(type, id))
            .remove(snoozeSlotKey(type, id))
            .remove(followupKey(type, id))
            .remove(followupDayKey(type, id))
            .remove(followupSlotKey(type, id))
            .remove(followupCountKey(type, id))
            .remove(notifTokenKey(type, id))
            .remove(notifDayKey(type, id))
            .remove(notifSlotKey(type, id))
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
                    key.startsWith("snooze_slot:") ||
                    key.startsWith("followup:") ||
                    key.startsWith("followup_day:") ||
                    key.startsWith("followup_slot:") ||
                    key.startsWith("followup_count:") ||
                    key.startsWith("notif_token:") ||
                    key.startsWith("notif_day:") ||
                    key.startsWith("notif_slot:")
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
            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", type, id)
            clearSnooze(type, id)
            clearFollowup(type, id)
            clearNotifMeta(type, id)
            notificationsManager?.cancel("$type:$id", 0)
        }
    }

    fun dismissHabitForDay(habitId: Long, epochDay: Long) {
        synchronized(alarmLock) {
            val todayEpoch = LocalDate.now().toEpochDay()
            val snoozeDay = getSnoozeDay("habit", habitId)
            if (getSnoozeAt("habit", habitId) > 0L && (snoozeDay == null || snoozeDay == epochDay)) {
                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", habitId)
                clearSnooze("habit", habitId)
            }
            val followupDay = getFollowupDay("habit", habitId)
            if (getFollowupAt("habit", habitId) > 0L && (followupDay == null || followupDay == epochDay)) {
                cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "habit", habitId)
                clearFollowup("habit", habitId)
            }
            val notifDay = getNotifDay("habit", habitId)
            if (notifDay == epochDay || (notifDay == null && epochDay == todayEpoch)) {
                clearNotifMeta("habit", habitId)
                notificationsManager?.cancel("habit:$habitId", 0)
            }
        }
    }

    fun reconcileRecurringTaskDone(task: Task, completedSlots: Set<Pair<Long, Int>>) {
        if (task.id <= 0L) return
        synchronized(alarmLock) {
            val snoozeDay = getSnoozeDay("task", task.id)
            val snoozeSlot = getSnoozeSlot("task", task.id)
            if (getSnoozeAt("task", task.id) > 0L && snoozeDay != null && snoozeSlot != null && (snoozeDay to snoozeSlot) in completedSlots) {
                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", task.id)
                clearSnooze("task", task.id)
            }
            val followupDay = getFollowupDay("task", task.id)
            val followupSlot = getFollowupSlot("task", task.id)
            if (getFollowupAt("task", task.id) > 0L && followupDay != null && followupSlot != null && (followupDay to followupSlot) in completedSlots) {
                cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", task.id)
                clearFollowup("task", task.id)
            }
            val notifDay = getNotifDay("task", task.id)
            val notifSlot = getNotifSlot("task", task.id)
            if (notifDay != null && notifSlot != null && (notifDay to notifSlot) in completedSlots) {
                clearNotifMeta("task", task.id)
                notificationsManager?.cancel("task:${task.id}", 0)
            }
        }
        task(task, completedSlots = completedSlots)
    }

    fun dismissAutoFollowup(type: String, id: Long, expectedToken: Long? = null) {
        synchronized(alarmLock) {
            if (expectedToken != null) {
                val currentToken = getNotifToken(type, id)
                if (currentToken != null && currentToken != expectedToken) return
            }
            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", type, id)
            clearFollowup(type, id)
            clearNotifMeta(type, id)
        }
    }

    fun cancel(type: String, id: Long) {
        synchronized(alarmLock) {
            cancelAlarm(ACTION_REMINDER, "reminder", type, id)
            cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id)
            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", type, id)
            clearAllItemState(type, id)
            notificationsManager?.cancel("$type:$id", 0)
        }
    }

    fun snooze(
        type: String,
        id: Long,
        durationMinutes: Int = DEFAULT_SNOOZE_MINUTES,
        epochDay: Long? = null,
        slotIndex: Int? = null
    ) {
        synchronized(alarmLock) {
            cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id)
            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", type, id)
            clearSnooze(type, id)
            clearFollowup(type, id)
            clearNotifMeta(type, id)
            notificationsManager?.cancel("$type:$id", 0)
            if (!notificationsEnabled()) return
            val fireAt = System.currentTimeMillis() + snoozeDurationMillis(durationMinutes)
            val targetDay = epochDay ?: if (type == "habit") LocalDate.now().toEpochDay() else null
            recordSnooze(type, id, fireAt, targetDay, slotIndex)
            scheduleAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id, fireAt, epochDay = targetDay, slotIndex = slotIndex)
        }
    }

    private fun scheduleNextAutoFollowup(
        type: String,
        id: Long,
        currentCount: Int,
        epochDay: Long? = null,
        slotIndex: Int? = null
    ) {
        val nextCount = nextAutoFollowupCount(currentCount, autoFollowupEnabled())
        synchronized(alarmLock) {
            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", type, id)
            clearFollowup(type, id)
            if (nextCount == null || !notificationsEnabled()) return
            val fireAt = System.currentTimeMillis() + AUTO_FOLLOWUP_MILLIS
            val targetDay = epochDay ?: if (type == "habit") LocalDate.now().toEpochDay() else null
            recordFollowup(type, id, fireAt, nextCount, targetDay, slotIndex)
            scheduleAlarm(
                action = ACTION_FOLLOWUP_FIRE,
                uriPath = "followup",
                type = type,
                id = id,
                millis = fireAt,
                epochDay = targetDay,
                slotIndex = slotIndex,
                followupCount = nextCount
            )
        }
    }

    fun onHabitSaved(previous: Habit?, updated: Habit) {
        if (updated.id <= 0L) return
        if (hasHabitReminderScheduleChanged(previous, updated)) {
            synchronized(alarmLock) {
                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", updated.id)
                cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "habit", updated.id)
                clearSnooze("habit", updated.id)
                clearFollowup("habit", updated.id)
                clearNotifMeta("habit", updated.id)
                clearNotified("habit", updated.id)
                notificationsManager?.cancel("habit:${updated.id}", 0)
            }
        }
        habit(updated)
    }

    fun onTaskSaved(previous: Task?, updated: Task, completedSlots: Set<Pair<Long, Int>> = emptySet()) {
        if (updated.id <= 0L) return
        if (hasTaskReminderScheduleChanged(previous, updated)) {
            synchronized(alarmLock) {
                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", updated.id)
                cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", updated.id)
                clearSnooze("task", updated.id)
                clearFollowup("task", updated.id)
                clearNotifMeta("task", updated.id)
                clearNotified("task", updated.id)
                notificationsManager?.cancel("task:${updated.id}", 0)
            }
        }
        task(updated, completedSlots = completedSlots)
    }

    fun habit(h: Habit, minTrigger: ZonedDateTime = ZonedDateTime.now()) =
        scheduleHabit(h, minTrigger, minEpochDay = null)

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
                cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "habit", h.id)
                clearSnooze("habit", h.id)
                clearFollowup("habit", h.id)
                clearNotifMeta("habit", h.id)
                notificationsManager?.cancel("habit:${h.id}", 0)
                return
            }
            val trigger = nextHabitTrigger(h, minTrigger, minEpochDay)
            if (trigger == null) {
                clearScheduled("habit", h.id)
                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", h.id)
                cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "habit", h.id)
                clearSnooze("habit", h.id)
                clearFollowup("habit", h.id)
                clearNotifMeta("habit", h.id)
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
                if (!notificationsEnabled() || t.repeatRemindOffsetMinutes == null || t.slotTimesMinutes().isEmpty()) {
                    clearScheduled("task", t.id)
                    cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                    cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                    clearSnooze("task", t.id)
                    clearFollowup("task", t.id)
                    clearNotifMeta("task", t.id)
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
                cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                clearSnooze("task", t.id)
                clearFollowup("task", t.id)
                clearNotifMeta("task", t.id)
                notificationsManager?.cancel("task:${t.id}", 0)
                return
            }
            val minTriggerMillis = minTrigger.toInstant().toEpochMilli()
            if (reminderAt > minTriggerMillis) {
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
        deliveryKind: DeliveryKind,
        followupAttempt: Int = 0
    ): Boolean {
        if (habit.archived || habit.reminderMinutes == null) return false
        if (!notificationsEnabled()) return false
        if (deliveryKind == DeliveryKind.AUTO_FOLLOWUP) {
            if (!autoFollowupEnabled()) return false
            val hasPendingSnooze = synchronized(alarmLock) { getSnoozeAt("habit", habit.id) > System.currentTimeMillis() }
            if (hasPendingSnooze) return false
        }
        if (!habitScheduledOnDay(habit, targetEpochDay)) return false
        if (app.db.habits().entry(habit.id, targetEpochDay)?.status == 1) return false

        val alreadyNotified = synchronized(alarmLock) {
            deliveryKind == DeliveryKind.SCHEDULED &&
                triggerAtMillis > 0L &&
                getLastNotifiedAt("habit", habit.id) == triggerAtMillis
        }
        if (alreadyNotified) return false
        val delivered = notifyHabit(habit, targetEpochDay, deliveryKind, followupAttempt)
        if (delivered) {
            if (deliveryKind == DeliveryKind.SCHEDULED && triggerAtMillis > 0L) {
                synchronized(alarmLock) {
                    recordNotified("habit", habit.id, triggerAtMillis)
                }
            }
            val baseCount = if (deliveryKind == DeliveryKind.AUTO_FOLLOWUP) followupAttempt else 0
            scheduleNextAutoFollowup("habit", habit.id, currentCount = baseCount, epochDay = targetEpochDay)
        }
        return delivered
    }

    private fun deliverTaskIfDue(
        task: Task,
        triggerAtMillis: Long,
        deliveryKind: DeliveryKind,
        followupAttempt: Int = 0
    ): Boolean {
        if (task.completed || task.isRecurring || !notificationsEnabled()) return false
        if (deliveryKind == DeliveryKind.AUTO_FOLLOWUP) {
            if (!autoFollowupEnabled()) return false
            val hasPendingSnooze = synchronized(alarmLock) { getSnoozeAt("task", task.id) > System.currentTimeMillis() }
            if (hasPendingSnooze) return false
        }
        if (deliveryKind == DeliveryKind.SCHEDULED && task.reminderAt == null) return false

        val alreadyNotified = synchronized(alarmLock) {
            deliveryKind == DeliveryKind.SCHEDULED &&
                triggerAtMillis > 0L &&
                getLastNotifiedAt("task", task.id) == triggerAtMillis
        }
        if (alreadyNotified) return false
        val delivered = notifyTask(task, deliveryKind, followupAttempt)
        if (delivered) {
            if (deliveryKind == DeliveryKind.SCHEDULED && triggerAtMillis > 0L) {
                synchronized(alarmLock) {
                    recordNotified("task", task.id, triggerAtMillis)
                }
            }
            val baseCount = if (deliveryKind == DeliveryKind.AUTO_FOLLOWUP) followupAttempt else 0
            scheduleNextAutoFollowup("task", task.id, currentCount = baseCount)
        }
        return delivered
    }

    private suspend fun deliverRecurringTaskIfDue(
        app: HabitApp,
        task: Task,
        targetEpochDay: Long,
        slotIndex: Int,
        triggerAtMillis: Long,
        deliveryKind: DeliveryKind,
        followupAttempt: Int = 0
    ): Boolean {
        if (!task.isRecurring || !notificationsEnabled()) return false
        if (slotIndex !in 0 until task.effectiveDailyTarget) return false
        if (!task.isScheduledOn(targetEpochDay)) return false
        if (deliveryKind == DeliveryKind.AUTO_FOLLOWUP) {
            if (!autoFollowupEnabled()) return false
            val hasPendingSnooze = synchronized(alarmLock) { getSnoozeAt("task", task.id) > System.currentTimeMillis() }
            if (hasPendingSnooze) return false
        }
        if (deliveryKind == DeliveryKind.SCHEDULED &&
            (task.repeatRemindOffsetMinutes == null || task.slotTimesMinutes().getOrNull(slotIndex) == null)
        ) return false
        if (app.db.tasks().log(task.id, targetEpochDay, slotIndex)?.status == 1) return false

        val alreadyNotified = synchronized(alarmLock) {
            deliveryKind == DeliveryKind.SCHEDULED &&
                triggerAtMillis > 0L &&
                getLastNotifiedAt("task", task.id) == triggerAtMillis
        }
        if (alreadyNotified) return false
        val delivered = notifyRecurringTask(task, targetEpochDay, slotIndex, deliveryKind, followupAttempt)
        if (delivered) {
            if (deliveryKind == DeliveryKind.SCHEDULED && triggerAtMillis > 0L) {
                synchronized(alarmLock) {
                    recordNotified("task", task.id, triggerAtMillis)
                }
            }
            val baseCount = if (deliveryKind == DeliveryKind.AUTO_FOLLOWUP) followupAttempt else 0
            scheduleNextAutoFollowup(
                type = "task",
                id = task.id,
                currentCount = baseCount,
                epochDay = targetEpochDay,
                slotIndex = slotIndex
            )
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
        extraSlotIndex: Int? = null,
        extraFollowupCount: Int? = null
    ) = withContext(Dispatchers.IO) {
        rescheduleMutex.withLock {
            val deliveryKind = when (action) {
                ACTION_SNOOZE_FIRE -> DeliveryKind.SNOOZE
                ACTION_FOLLOWUP_FIRE -> DeliveryKind.AUTO_FOLLOWUP
                else -> DeliveryKind.SCHEDULED
            }
            val nowMillis = System.currentTimeMillis()
            val todayEpoch = LocalDate.now().toEpochDay()
            var handledPrimaryItem = false

            if (type == "habit") {
                val habit = app.db.habits().get(id)
                if (habit != null && habit.reminderMinutes != null && !habit.archived) {
                    val (persistedTrigger, persistedDay, persistedCount) = synchronized(alarmLock) {
                        when (deliveryKind) {
                            DeliveryKind.SNOOZE -> Triple(getSnoozeAt("habit", id), getSnoozeDay("habit", id), 0)
                            DeliveryKind.AUTO_FOLLOWUP -> Triple(getFollowupAt("habit", id), getFollowupDay("habit", id), getFollowupCount("habit", id))
                            DeliveryKind.SCHEDULED -> Triple(getScheduledAt("habit", id), getScheduledDay("habit", id), 0)
                        }
                    }
                    if (isFiredAlarmCurrent(deliveryKind, extraTriggerAt, persistedTrigger)) {
                        val triggerAt = extraTriggerAt?.takeIf { it > 0L } ?: persistedTrigger
                        val targetDay = extraEpochDay ?: persistedDay ?: todayEpoch
                        val attempt = if (deliveryKind == DeliveryKind.AUTO_FOLLOWUP) {
                            extraFollowupCount ?: persistedCount
                        } else {
                            0
                        }
                        synchronized(alarmLock) {
                            if (deliveryKind == DeliveryKind.SNOOZE) {
                                clearSnooze("habit", id)
                            } else if (deliveryKind == DeliveryKind.SCHEDULED) {
                                val existingSnooze = getSnoozeAt("habit", id)
                                if (existingSnooze > 0L && existingSnooze <= nowMillis + SWEEP_EARLY_LEEWAY_MILLIS) {
                                    cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", id)
                                    clearSnooze("habit", id)
                                }
                            }
                            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "habit", id)
                            clearFollowup("habit", id)
                        }
                        deliverHabitIfDue(app, habit, targetDay, triggerAt, deliveryKind, followupAttempt = attempt)
                        if (deliveryKind == DeliveryKind.SCHEDULED) {
                            habitAfterFire(habit, firedEpochDay = targetDay, firedTriggerMillis = triggerAt)
                        }
                        handledPrimaryItem = true
                    }
                } else {
                    cancel("habit", id)
                    handledPrimaryItem = true
                }
            } else if (type == "task") {
                val task = app.db.tasks().get(id)
                if (task != null && task.isRecurring) {
                    val (persistedTrigger, persistedDay, persistedSlot) = synchronized(alarmLock) {
                        when (deliveryKind) {
                            DeliveryKind.SNOOZE -> Triple(getSnoozeAt("task", id), getSnoozeDay("task", id), getSnoozeSlot("task", id))
                            DeliveryKind.AUTO_FOLLOWUP -> Triple(getFollowupAt("task", id), getFollowupDay("task", id), getFollowupSlot("task", id))
                            DeliveryKind.SCHEDULED -> Triple(getScheduledAt("task", id), getScheduledDay("task", id), getScheduledSlot("task", id))
                        }
                    }
                    val persistedCount = synchronized(alarmLock) {
                        if (deliveryKind == DeliveryKind.AUTO_FOLLOWUP) getFollowupCount("task", id) else 0
                    }
                    if (isFiredAlarmCurrent(deliveryKind, extraTriggerAt, persistedTrigger)) {
                        val triggerAt = extraTriggerAt?.takeIf { it > 0L } ?: persistedTrigger
                        val targetDay = extraEpochDay ?: persistedDay ?: todayEpoch
                        val targetSlot = extraSlotIndex ?: persistedSlot ?: 0
                        val attempt = if (deliveryKind == DeliveryKind.AUTO_FOLLOWUP) {
                            extraFollowupCount ?: persistedCount
                        } else {
                            0
                        }
                        synchronized(alarmLock) {
                            if (deliveryKind == DeliveryKind.SNOOZE) {
                                clearSnooze("task", id)
                            } else if (deliveryKind == DeliveryKind.SCHEDULED) {
                                val existingSnooze = getSnoozeAt("task", id)
                                if (existingSnooze > 0L && existingSnooze <= nowMillis + SWEEP_EARLY_LEEWAY_MILLIS) {
                                    cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", id)
                                    clearSnooze("task", id)
                                }
                            }
                            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", id)
                            clearFollowup("task", id)
                        }
                        deliverRecurringTaskIfDue(app, task, targetDay, targetSlot, triggerAt, deliveryKind, followupAttempt = attempt)
                        if (deliveryKind == DeliveryKind.SCHEDULED) {
                            val completedSlots = completedSlotKeysFor(app.db.tasks().allLogs(), task.id)
                            task(task, completedSlots = completedSlots, minTrigger = ZonedDateTime.now(), minSlotKey = targetDay to targetSlot)
                        }
                        handledPrimaryItem = true
                    }
                } else if (task != null && !task.completed) {
                    val persistedTrigger = synchronized(alarmLock) {
                        when (deliveryKind) {
                            DeliveryKind.SNOOZE -> getSnoozeAt("task", id)
                            DeliveryKind.AUTO_FOLLOWUP -> getFollowupAt("task", id)
                            DeliveryKind.SCHEDULED -> getScheduledAt("task", id)
                        }
                    }
                    val persistedCount = synchronized(alarmLock) {
                        if (deliveryKind == DeliveryKind.AUTO_FOLLOWUP) getFollowupCount("task", id) else 0
                    }
                    if (isFiredAlarmCurrent(deliveryKind, extraTriggerAt, persistedTrigger, expectedScheduledTriggerAt = task.reminderAt)) {
                        val triggerAt = extraTriggerAt?.takeIf { it > 0L }
                            ?: persistedTrigger.takeIf { it > 0L }
                            ?: (task.reminderAt ?: 0L)
                        val attempt = if (deliveryKind == DeliveryKind.AUTO_FOLLOWUP) {
                            extraFollowupCount ?: persistedCount
                        } else {
                            0
                        }
                        synchronized(alarmLock) {
                            if (deliveryKind == DeliveryKind.SNOOZE) {
                                clearSnooze("task", id)
                            } else if (deliveryKind == DeliveryKind.SCHEDULED) {
                                val existingSnooze = getSnoozeAt("task", id)
                                if (existingSnooze > 0L && existingSnooze <= nowMillis + SWEEP_EARLY_LEEWAY_MILLIS) {
                                    cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", id)
                                    clearSnooze("task", id)
                                }
                            }
                            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", id)
                            clearFollowup("task", id)
                        }
                        deliverTaskIfDue(task, triggerAt, deliveryKind, followupAttempt = attempt)
                        if (deliveryKind == DeliveryKind.SCHEDULED) {
                            synchronized(alarmLock) { clearScheduled("task", id) }
                        }
                        handledPrimaryItem = true
                    }
                } else {
                    cancel("task", id)
                    handledPrimaryItem = true
                }
            }

            // Coalesced sweep: deliver any other reminders due right now or recently delayed by Doze
            // in the same wakeup, without double-delivering the primary item just handled above.
            sweepDueRemindersLocked(
                app = app,
                nowMillis = nowMillis,
                earlyLeewayMillis = SWEEP_EARLY_LEEWAY_MILLIS,
                skipItem = if (handledPrimaryItem) type to id else null
            )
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
        earlyLeewayMillis: Long,
        skipItem: Pair<String, Long>? = null
    ) {
        if (!notificationsEnabled()) return
        val todayEpoch = LocalDate.now().toEpochDay()
        val followupOn = autoFollowupEnabled()
        val habits = app.db.habits().all()
        for (h in habits) {
            if (h.archived || h.reminderMinutes == null) continue
            if (skipItem != null && skipItem.first == "habit" && skipItem.second == h.id) continue
            var deliveredThisItem = false

            val (schedAt, schedDay, lastNotified) = synchronized(alarmLock) {
                Triple(
                    getScheduledAt("habit", h.id),
                    getScheduledDay("habit", h.id),
                    getLastNotifiedAt("habit", h.id)
                )
            }
            if (isCatchUpEligible(schedAt, lastNotified, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                val targetDay = schedDay ?: Instant.ofEpochMilli(schedAt).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
                synchronized(alarmLock) {
                    val existingSnooze = getSnoozeAt("habit", h.id)
                    if (existingSnooze > 0L && existingSnooze <= nowMillis + earlyLeewayMillis) {
                        cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", h.id)
                        clearSnooze("habit", h.id)
                    }
                    cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "habit", h.id)
                    clearFollowup("habit", h.id)
                }
                if (deliverHabitIfDue(app, h, targetDay, schedAt, deliveryKind = DeliveryKind.SCHEDULED)) {
                    deliveredThisItem = true
                }
                habitAfterFire(h, firedEpochDay = targetDay, firedTriggerMillis = schedAt)
            }

            if (!deliveredThisItem) {
                val (snoozeAt, snoozeDay) = synchronized(alarmLock) {
                    getSnoozeAt("habit", h.id) to getSnoozeDay("habit", h.id)
                }
                if (isCatchUpEligible(snoozeAt, null, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                    synchronized(alarmLock) {
                        cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", h.id)
                        clearSnooze("habit", h.id)
                        cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "habit", h.id)
                        clearFollowup("habit", h.id)
                    }
                    if (deliverHabitIfDue(app, h, snoozeDay ?: todayEpoch, snoozeAt, deliveryKind = DeliveryKind.SNOOZE)) {
                        deliveredThisItem = true
                    }
                }
            }

            if (!deliveredThisItem) {
                val (followupAt, followupDay, followupCount) = synchronized(alarmLock) {
                    Triple(getFollowupAt("habit", h.id), getFollowupDay("habit", h.id), getFollowupCount("habit", h.id))
                }
                if (followupAt > 0L && !followupOn) {
                    synchronized(alarmLock) {
                        cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "habit", h.id)
                        clearFollowup("habit", h.id)
                    }
                } else if (isCatchUpEligible(followupAt, null, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                    synchronized(alarmLock) {
                        cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "habit", h.id)
                        clearFollowup("habit", h.id)
                    }
                    deliverHabitIfDue(
                        app = app,
                        habit = h,
                        targetEpochDay = followupDay ?: todayEpoch,
                        triggerAtMillis = followupAt,
                        deliveryKind = DeliveryKind.AUTO_FOLLOWUP,
                        followupAttempt = followupCount
                    )
                }
            }
        }

        val allTasks = app.db.tasks().all()
        val allTaskLogs = app.db.tasks().allLogs()
        for (t in allTasks) {
            if (skipItem != null && skipItem.first == "task" && skipItem.second == t.id) continue
            var deliveredThisItem = false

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
                        synchronized(alarmLock) {
                            val existingSnooze = getSnoozeAt("task", t.id)
                            if (existingSnooze > 0L && existingSnooze <= nowMillis + earlyLeewayMillis) {
                                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                                clearSnooze("task", t.id)
                            }
                            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                            clearFollowup("task", t.id)
                        }
                        if (deliverRecurringTaskIfDue(app, t, targetDay, targetSlot, schedAtLong, deliveryKind = DeliveryKind.SCHEDULED)) {
                            deliveredThisItem = true
                        }
                        task(
                            t,
                            completedSlots = completedSlotKeysFor(allTaskLogs, t.id),
                            minTrigger = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()),
                            minSlotKey = targetDay to targetSlot
                        )
                    }
                }
                if (!deliveredThisItem) {
                    val (snoozeAt, snoozeDay, snoozeSlot) = synchronized(alarmLock) {
                        Triple(getSnoozeAt("task", t.id), getSnoozeDay("task", t.id), getSnoozeSlot("task", t.id))
                    }
                    if (isCatchUpEligible(snoozeAt, null, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                        synchronized(alarmLock) {
                            cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                            clearSnooze("task", t.id)
                            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                            clearFollowup("task", t.id)
                        }
                        if (deliverRecurringTaskIfDue(app, t, snoozeDay ?: todayEpoch, snoozeSlot ?: 0, snoozeAt, deliveryKind = DeliveryKind.SNOOZE)) {
                            deliveredThisItem = true
                        }
                    }
                }
                if (!deliveredThisItem) {
                    var followupAt = 0L
                    var followupDay: Long? = null
                    var followupSlot: Int? = null
                    var followupCount = 1
                    synchronized(alarmLock) {
                        followupAt = getFollowupAt("task", t.id)
                        followupDay = getFollowupDay("task", t.id)
                        followupSlot = getFollowupSlot("task", t.id)
                        followupCount = getFollowupCount("task", t.id)
                    }
                    if (followupAt > 0L && !followupOn) {
                        synchronized(alarmLock) {
                            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                            clearFollowup("task", t.id)
                        }
                    } else if (isCatchUpEligible(followupAt, null, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                        synchronized(alarmLock) {
                            cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                            clearFollowup("task", t.id)
                        }
                        deliverRecurringTaskIfDue(
                            app = app,
                            task = t,
                            targetEpochDay = followupDay ?: todayEpoch,
                            slotIndex = followupSlot ?: 0,
                            triggerAtMillis = followupAt,
                            deliveryKind = DeliveryKind.AUTO_FOLLOWUP,
                            followupAttempt = followupCount
                        )
                    }
                }
                continue
            }

            if (t.completed) continue
            val (schedAt, lastNotified) = synchronized(alarmLock) {
                getScheduledAt("task", t.id) to getLastNotifiedAt("task", t.id)
            }
            val candidateTrigger = when {
                t.reminderAt == null -> 0L
                schedAt > 0L && schedAt == t.reminderAt -> schedAt
                t.reminderAt <= nowMillis + earlyLeewayMillis -> t.reminderAt
                else -> 0L
            }
            if (candidateTrigger > 0L &&
                isCatchUpEligible(candidateTrigger, lastNotified, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)
            ) {
                synchronized(alarmLock) {
                    cancelAlarm(ACTION_REMINDER, "reminder", "task", t.id)
                    clearScheduled("task", t.id)
                    val existingSnooze = getSnoozeAt("task", t.id)
                    if (existingSnooze > 0L && existingSnooze <= nowMillis + earlyLeewayMillis) {
                        cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                        clearSnooze("task", t.id)
                    }
                    cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                    clearFollowup("task", t.id)
                }
                if (deliverTaskIfDue(t, candidateTrigger, deliveryKind = DeliveryKind.SCHEDULED)) {
                    deliveredThisItem = true
                }
            }
            if (!deliveredThisItem) {
                val snoozeAt = synchronized(alarmLock) { getSnoozeAt("task", t.id) }
                if (isCatchUpEligible(snoozeAt, null, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                    synchronized(alarmLock) {
                        cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                        clearSnooze("task", t.id)
                        cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                        clearFollowup("task", t.id)
                    }
                    if (deliverTaskIfDue(t, snoozeAt, deliveryKind = DeliveryKind.SNOOZE)) {
                        deliveredThisItem = true
                    }
                }
            }
            if (!deliveredThisItem) {
                val (followupAt, followupCount) = synchronized(alarmLock) {
                    getFollowupAt("task", t.id) to getFollowupCount("task", t.id)
                }
                if (followupAt > 0L && !followupOn) {
                    synchronized(alarmLock) {
                        cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                        clearFollowup("task", t.id)
                    }
                } else if (isCatchUpEligible(followupAt, null, nowMillis, CATCH_UP_WINDOW_MILLIS, earlyLeewayMillis)) {
                    synchronized(alarmLock) {
                        cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                        clearFollowup("task", t.id)
                    }
                    deliverTaskIfDue(t, followupAt, deliveryKind = DeliveryKind.AUTO_FOLLOWUP, followupAttempt = followupCount)
                }
            }
        }
    }

    suspend fun rescheduleIfStale(minIntervalMillis: Long = 5_000L) {
        val elapsed = SystemClock.elapsedRealtime()
        if (lastRescheduleElapsedMs > 0L && (elapsed - lastRescheduleElapsedMs) < minIntervalMillis) {
            return
        }
        reschedule()
    }

    suspend fun reschedule() = withContext(Dispatchers.IO) {
        rescheduleMutex.withLock {
            val app = context.applicationContext as HabitApp
            val db = app.db
            val habits = db.habits().all()
            val habitEntries = db.habits().allEntries()
            val allTasks = db.tasks().all()
            val allTaskLogs = db.tasks().allLogs()
            val activeTasks = allTasks.filter { it.isRecurring || !it.completed }
            val currentZone = ZoneId.systemDefault()

            val zoneChanged = synchronized(alarmLock) {
                val prevZone = statePrefs.getString(KEY_LAST_ZONE_ID, null)
                if (prevZone != currentZone.id) {
                    statePrefs.edit().putString(KEY_LAST_ZONE_ID, currentZone.id).commit()
                }
                prevZone != null && prevZone != currentZone.id
            }

            if (!notificationsEnabled()) {
                habits.forEach { h ->
                    synchronized(alarmLock) {
                        cancelAlarm(ACTION_REMINDER, "reminder", "habit", h.id)
                        cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", h.id)
                        cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "habit", h.id)
                        notificationsManager?.cancel("habit:${h.id}", 0)
                    }
                }
                allTasks.forEach { t ->
                    synchronized(alarmLock) {
                        cancelAlarm(ACTION_REMINDER, "reminder", "task", t.id)
                        cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                        cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                        notificationsManager?.cancel("task:${t.id}", 0)
                    }
                }
                clearAllScheduledAndSnoozeState()
                lastRescheduleElapsedMs = SystemClock.elapsedRealtime()
                return@withLock
            }

            // Wall-clock schedules (habits & recurring tasks) belong to the device's local timezone.
            // If the timezone changed, clear stale wall-clock sched timestamps before sweeping so
            // traveling west/east never fires an old-timezone reminder at the wrong local hour.
            if (zoneChanged) {
                synchronized(alarmLock) {
                    habits.forEach { clearScheduled("habit", it.id) }
                    allTasks.filter { it.isRecurring }.forEach { clearScheduled("task", it.id) }
                }
            }

            // Capture a single instant so sweep and reschedule partition the timeline with zero gap.
            val nowZdt = ZonedDateTime.now(currentZone)
            val nowMillis = nowZdt.toInstant().toEpochMilli()

            // Deliver any delayed/recently-due reminders before rescheduling so app launch,
            // reboot, or permission changes never silently cancel a pending Doze-deferred alarm.
            sweepDueRemindersLocked(app, nowMillis, earlyLeewayMillis = 0L)

            val doneHabitDays = HashSet<Pair<Long, Long>>(habitEntries.size)
            for (e in habitEntries) {
                if (e.status == 1) doneHabitDays.add(e.habitId to e.epochDay)
            }

            habits.forEach { h ->
                val allowBase = !h.archived && h.reminderMinutes != null
                habit(h, minTrigger = nowZdt)
                val snoozeDay = synchronized(alarmLock) { getSnoozeDay("habit", h.id) }
                val allowSnooze = allowBase &&
                    (snoozeDay == null || (habitScheduledOnDay(h, snoozeDay) && (h.id to snoozeDay) !in doneHabitDays))
                reschedulePersistedSnooze("habit", h.id, allow = allowSnooze, nowMillis = nowMillis)

                val followupDay = synchronized(alarmLock) { getFollowupDay("habit", h.id) }
                val allowFollowup = allowBase &&
                    (followupDay == null || (habitScheduledOnDay(h, followupDay) && (h.id to followupDay) !in doneHabitDays))
                reschedulePersistedFollowup("habit", h.id, allow = allowFollowup, nowMillis = nowMillis)
            }
            activeTasks.forEach { t ->
                if (t.isRecurring) {
                    val completedSlots = completedSlotKeysFor(allTaskLogs, t.id)
                    val allowBase = t.repeatRemindOffsetMinutes != null && t.slotTimesMinutes().isNotEmpty()
                    task(t, completedSlots = completedSlots, minTrigger = nowZdt)

                    val (snoozeDay, snoozeSlot) = synchronized(alarmLock) {
                        getSnoozeDay("task", t.id) to getSnoozeSlot("task", t.id)
                    }
                    val allowSnooze = allowBase &&
                        snoozeDay != null &&
                        snoozeSlot != null &&
                        snoozeSlot in 0 until t.effectiveDailyTarget &&
                        t.isScheduledOn(snoozeDay) &&
                        (snoozeDay to snoozeSlot) !in completedSlots
                    reschedulePersistedSnooze("task", t.id, allow = allowSnooze, nowMillis = nowMillis)

                    val (followupDay, followupSlot) = synchronized(alarmLock) {
                        getFollowupDay("task", t.id) to getFollowupSlot("task", t.id)
                    }
                    val allowFollowup = allowBase &&
                        followupDay != null &&
                        followupSlot != null &&
                        followupSlot in 0 until t.effectiveDailyTarget &&
                        t.isScheduledOn(followupDay) &&
                        (followupDay to followupSlot) !in completedSlots
                    reschedulePersistedFollowup("task", t.id, allow = allowFollowup, nowMillis = nowMillis)
                } else {
                    val allow = !t.completed
                    task(t, minTrigger = nowZdt)
                    reschedulePersistedSnooze("task", t.id, allow = allow, nowMillis = nowMillis)
                    reschedulePersistedFollowup("task", t.id, allow = allow, nowMillis = nowMillis)
                }
            }
            allTasks.filter { !it.isRecurring && it.completed }.forEach { t ->
                synchronized(alarmLock) {
                    cancelAlarm(ACTION_REMINDER, "reminder", "task", t.id)
                    cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                    cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", "task", t.id)
                    clearScheduled("task", t.id)
                    clearSnooze("task", t.id)
                    clearFollowup("task", t.id)
                    clearNotifMeta("task", t.id)
                    notificationsManager?.cancel("task:${t.id}", 0)
                }
            }

            pruneOrphanedState(
                validHabitIds = habits.mapTo(HashSet()) { it.id },
                validTaskIds = allTasks.mapTo(HashSet()) { it.id }
            )
            lastRescheduleElapsedMs = SystemClock.elapsedRealtime()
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

    private fun reschedulePersistedFollowup(type: String, id: Long, allow: Boolean, nowMillis: Long) {
        synchronized(alarmLock) {
            val followupAt = getFollowupAt(type, id)
            if (!allow || !autoFollowupEnabled() || followupAt <= nowMillis) {
                if (followupAt > 0L) {
                    cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", type, id)
                    clearFollowup(type, id)
                }
                return
            }
            val followupDay = getFollowupDay(type, id)
            val followupSlot = getFollowupSlot(type, id)
            val followupCount = getFollowupCount(type, id)
            scheduleAlarm(
                action = ACTION_FOLLOWUP_FIRE,
                uriPath = "followup",
                type = type,
                id = id,
                millis = followupAt,
                epochDay = followupDay,
                slotIndex = followupSlot,
                followupCount = followupCount
            )
        }
    }

    private fun pruneOrphanedState(validHabitIds: Set<Long>, validTaskIds: Set<Long>) {
        synchronized(alarmLock) {
            val allKeys = statePrefs.all.keys
            val toRemove = mutableListOf<String>()
            val orphanedItems = HashSet<Pair<String, Long>>()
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
                if (!exists) {
                    toRemove.add(key)
                    if (type == "habit" || type == "task") {
                        orphanedItems.add(type to id)
                    }
                }
            }
            for ((type, id) in orphanedItems) {
                cancelAlarm(ACTION_REMINDER, "reminder", type, id)
                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id)
                cancelAlarm(ACTION_FOLLOWUP_FIRE, "followup", type, id)
                notificationsManager?.cancel("$type:$id", 0)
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
        copy: NotificationCopy,
        epochDay: Long? = null,
        slotIndex: Int? = null,
        deliveryKind: DeliveryKind = DeliveryKind.SCHEDULED,
        followupAttempt: Int = 0
    ): Boolean {
        if (!areSystemNotificationsEnabled()) return false
        createChannel()
        if (!isChannelEnabled(channel)) return false
        val nm = notificationsManager ?: return false

        val notifToken = synchronized(alarmLock) {
            recordDisplayedNotification(type, id, epochDay = epochDay, slotIndex = slotIndex)
        }
        val launch = notificationLaunchPendingIntent(type = type, id = id, notifToken = notifToken)
        val doneAction = pendingBroadcast(
            action = ACTION_MARK_DONE,
            uriPath = "action-done",
            type = type,
            id = id,
            epochDay = epochDay,
            slotIndex = slotIndex
        )
        val quickSnoozeAction = pendingBroadcast(
            action = ACTION_SNOOZE,
            uriPath = "action-snooze-$QUICK_SNOOZE_MINUTES",
            type = type,
            id = id,
            epochDay = epochDay,
            slotIndex = slotIndex,
            snoozeMinutes = QUICK_SNOOZE_MINUTES
        )
        val longSnoozeAction = pendingBroadcast(
            action = ACTION_SNOOZE,
            uriPath = "action-snooze-$LONG_SNOOZE_MINUTES",
            type = type,
            id = id,
            epochDay = epochDay,
            slotIndex = slotIndex,
            snoozeMinutes = LONG_SNOOZE_MINUTES
        )
        val dismissAction = pendingBroadcast(
            action = ACTION_DISMISS_NOTIF,
            uriPath = "action-dismiss",
            type = type,
            id = id,
            notifToken = notifToken
        )
        val subText = formatDeliverySubText(deliveryKind, followupAttempt)
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_pebble_notif)
            .setColor(brandColor())
            .setContentTitle(copy.title)
            .setContentText(copy.text)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(launch)
            .setDeleteIntent(dismissAction)
            .setAutoCancel(true)
            .addAction(
                NotificationCompat.Action.Builder(0, "Mark done", doneAction)
                    .setShowsUserInterface(false)
                    .build()
            )
            .addAction(
                NotificationCompat.Action.Builder(0, formatSnoozeActionLabel(QUICK_SNOOZE_MINUTES), quickSnoozeAction)
                    .setShowsUserInterface(false)
                    .build()
            )
            .addAction(
                NotificationCompat.Action.Builder(0, formatSnoozeActionLabel(LONG_SNOOZE_MINUTES), longSnoozeAction)
                    .setShowsUserInterface(false)
                    .build()
            )
        if (subText != null) {
            builder.setSubText(subText)
        }
        if (!copy.expandedText.isNullOrBlank()) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(copy.expandedText))
        }
        return try {
            // Cancel any lingering older notification for this item so sound, vibration, and heads-up
            // always alert cleanly even if an unread notification from earlier is still in the shade.
            nm.cancel("$type:$id", 0)
            nm.notify("$type:$id", 0, builder.build())
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission rejected for $type:$id", e)
            false
        }
    }

    internal fun notifyHabit(
        h: Habit,
        epochDay: Long = LocalDate.now().toEpochDay(),
        deliveryKind: DeliveryKind = DeliveryKind.SCHEDULED,
        followupAttempt: Int = 0
    ): Boolean {
        val copy = formatHabitNotificationCopy(h)
        return postNotification(
            channel = CHANNEL_HABITS,
            type = "habit",
            id = h.id,
            copy = copy,
            epochDay = epochDay,
            deliveryKind = deliveryKind,
            followupAttempt = followupAttempt
        )
    }

    internal fun notifyTask(
        t: Task,
        deliveryKind: DeliveryKind = DeliveryKind.SCHEDULED,
        followupAttempt: Int = 0
    ): Boolean {
        val copy = formatTaskNotificationCopy(t)
        return postNotification(
            channel = CHANNEL_TASKS,
            type = "task",
            id = t.id,
            copy = copy,
            deliveryKind = deliveryKind,
            followupAttempt = followupAttempt
        )
    }

    internal fun notifyRecurringTask(
        t: Task,
        epochDay: Long,
        slotIndex: Int,
        deliveryKind: DeliveryKind = DeliveryKind.SCHEDULED,
        followupAttempt: Int = 0
    ): Boolean {
        val copy = formatRecurringTaskNotificationCopy(t, epochDay, slotIndex)
        return postNotification(
            channel = CHANNEL_TASKS,
            type = "task",
            id = t.id,
            copy = copy,
            epochDay = epochDay,
            slotIndex = slotIndex,
            deliveryKind = deliveryKind,
            followupAttempt = followupAttempt
        )
    }

    internal fun getDisplayedDay(type: String, id: Long): Long? = synchronized(alarmLock) { getNotifDay(type, id) }
    internal fun getDisplayedSlot(type: String, id: Long): Int? = synchronized(alarmLock) { getNotifSlot(type, id) }

    companion object {
        fun consumeNotificationOpenIntent(intent: Intent?, app: HabitApp) {
            if (intent == null || intent.action != ACTION_OPEN_FROM_NOTIF) return
            val type = intent.getStringExtra(EXTRA_TYPE)
            val id = intent.getLongExtra(EXTRA_ID, -1L)
            val token = if (intent.hasExtra(EXTRA_NOTIF_TOKEN)) {
                intent.getLongExtra(EXTRA_NOTIF_TOKEN, -1L).takeIf { it > 0L }
            } else {
                null
            }
            intent.removeExtra(EXTRA_TYPE)
            intent.removeExtra(EXTRA_ID)
            intent.removeExtra(EXTRA_NOTIF_TOKEN)
            if (!type.isNullOrBlank() && id > 0L) {
                app.reminders.dismissAutoFollowup(type, id, expectedToken = token)
            }
        }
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
        val extraSnoozeMinutes = if (intent.hasExtra(EXTRA_SNOOZE_MINUTES)) intent.getIntExtra(EXTRA_SNOOZE_MINUTES, -1).takeIf { it > 0 } else null
        val extraFollowupCount = if (intent.hasExtra(EXTRA_FOLLOWUP_COUNT)) intent.getIntExtra(EXTRA_FOLLOWUP_COUNT, -1).takeIf { it > 0 } else null
        val extraNotifToken = if (intent.hasExtra(EXTRA_NOTIF_TOKEN)) intent.getLongExtra(EXTRA_NOTIF_TOKEN, -1L).takeIf { it > 0L } else null
        val app = context.applicationContext as? HabitApp ?: return

        val wakeLock = acquireReceiverWakeLock(context, "ReminderReceiver")
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_MARK_DONE -> {
                        if (type == "habit") {
                            val habit = app.db.habits().get(id)
                            if (habit != null && !habit.archived) {
                                val today = LocalDate.now().toEpochDay()
                                val targetDay = (extraEpochDay ?: app.reminders.getDisplayedDay("habit", id) ?: today)
                                    .coerceAtMost(today)
                                if (targetDay >= habit.createdEpochDay) {
                                    app.repository.setDone(id, targetDay, done = true, refreshWidgets = false)
                                }
                                app.reminders.dismiss("habit", id)
                                WidgetUpdater.refreshHabitsNow(app)
                            } else {
                                app.reminders.cancel("habit", id)
                            }
                        } else if (type == "task") {
                            val task = app.db.tasks().get(id)
                            if (task == null) {
                                app.reminders.cancel("task", id)
                            } else if (task.isRecurring) {
                                val targetDay = extraEpochDay ?: app.reminders.getDisplayedDay("task", id) ?: LocalDate.now().toEpochDay()
                                val targetSlot = (extraSlotIndex ?: app.reminders.getDisplayedSlot("task", id) ?: 0)
                                    .coerceIn(0, (task.effectiveDailyTarget - 1).coerceAtLeast(0))
                                app.repository.setTaskSlotDone(id, targetDay, targetSlot, done = true, refreshWidgets = false)
                                val completed = app.db.tasks().allLogs()
                                    .filter { it.taskId == id && it.status == 1 }
                                    .mapTo(HashSet()) { it.epochDay to it.slotIndex }
                                app.reminders.dismiss("task", id)
                                app.reminders.task(task, completedSlots = completed)
                                WidgetUpdater.refreshTasksNow(app)
                            } else {
                                if (!task.completed) {
                                    app.repository.saveTask(task.copy(completed = true), refreshWidgets = false)
                                }
                                app.reminders.cancel("task", id)
                                WidgetUpdater.refreshTasksNow(app)
                            }
                        }
                    }
                    ACTION_SNOOZE -> {
                        val minutes = normalizeSnoozeMinutes(extraSnoozeMinutes)
                        if (type == "habit") {
                            val habit = app.db.habits().get(id)
                            val targetDay = extraEpochDay ?: app.reminders.getDisplayedDay("habit", id) ?: LocalDate.now().toEpochDay()
                            val alreadyDone = habit != null && app.db.habits().entry(id, targetDay)?.status == 1
                            if (habit == null || habit.archived) {
                                app.reminders.cancel("habit", id)
                            } else if (alreadyDone) {
                                app.reminders.dismiss("habit", id)
                            } else {
                                app.reminders.snooze("habit", id, durationMinutes = minutes, epochDay = targetDay)
                            }
                        } else if (type == "task") {
                            val task = app.db.tasks().get(id)
                            if (task == null) {
                                app.reminders.cancel("task", id)
                            } else if (task.isRecurring) {
                                val targetDay = extraEpochDay ?: app.reminders.getDisplayedDay("task", id) ?: LocalDate.now().toEpochDay()
                                val targetSlot = extraSlotIndex ?: app.reminders.getDisplayedSlot("task", id) ?: 0
                                val alreadyDone = app.db.tasks().log(id, targetDay, targetSlot)?.status == 1
                                if (alreadyDone || targetSlot !in 0 until task.effectiveDailyTarget || !task.isScheduledOn(targetDay)) {
                                    app.reminders.dismiss("task", id)
                                } else {
                                    app.reminders.snooze("task", id, durationMinutes = minutes, epochDay = targetDay, slotIndex = targetSlot)
                                }
                            } else if (task.completed) {
                                app.reminders.cancel("task", id)
                            } else {
                                app.reminders.snooze("task", id, durationMinutes = minutes)
                            }
                        }
                    }
                    ACTION_DISMISS_NOTIF -> app.reminders.dismissAutoFollowup(
                        type = type,
                        id = id,
                        expectedToken = extraNotifToken
                    )
                    ACTION_REMINDER, ACTION_SNOOZE_FIRE, ACTION_FOLLOWUP_FIRE -> {
                        app.reminders.handleAlarmFire(
                            app = app,
                            action = action,
                            type = type,
                            id = id,
                            extraEpochDay = extraEpochDay,
                            extraTriggerAt = extraTriggerAt,
                            extraSlotIndex = extraSlotIndex,
                            extraFollowupCount = extraFollowupCount
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "ReminderReceiver error for $action $type:$id", e)
            } finally {
                try {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                } catch (_: Exception) {
                }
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
        val wakeLock = acquireReceiverWakeLock(context, "BootReceiver")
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
                try {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                } catch (_: Exception) {
                }
                result.finish()
            }
        }
    }
}
