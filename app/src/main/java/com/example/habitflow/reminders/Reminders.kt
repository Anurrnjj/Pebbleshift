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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.room.withTransaction
import com.example.habitflow.HabitApp
import com.example.habitflow.MainActivity
import com.example.habitflow.R
import com.example.habitflow.data.Habit
import com.example.habitflow.data.HabitEntry
import com.example.habitflow.data.Task
import com.example.habitflow.ui.AppIconManager
import com.example.habitflow.ui.GlassColorTheme
import com.example.habitflow.ui.HabitIconCatalog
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

private const val CHANNEL_HABITS = "habit_reminders"
private const val CHANNEL_TASKS = "task_reminders"
private const val ACTION_REMINDER = "com.example.habitflow.REMINDER"
private const val ACTION_SNOOZE_FIRE = "com.example.habitflow.SNOOZE_FIRE"
private const val ACTION_MARK_DONE = "com.example.habitflow.MARK_DONE"
private const val ACTION_SNOOZE = "com.example.habitflow.SNOOZE"
private const val SNOOZE_MILLIS = 15 * 60_000L
private val ALLOWED_BOOT_ACTIONS = setOf(
    Intent.ACTION_BOOT_COMPLETED,
    Intent.ACTION_MY_PACKAGE_REPLACED,
    Intent.ACTION_DATE_CHANGED,
    Intent.ACTION_TIME_CHANGED,
    Intent.ACTION_TIMEZONE_CHANGED,
    "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
)

class Reminders(private val context: Context) {
    private val alarm = context.getSystemService(AlarmManager::class.java)
    private val notificationsManager = context.getSystemService(NotificationManager::class.java)
    private val alarmLock = Any()
    private val rescheduleMutex = Mutex()

    private fun brandColor(): Int {
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val theme = AppIconManager.resolveTargetTheme(
            matchAppIcon = prefs.getBoolean(AppIconManager.PREF_MATCH_APP_ICON, true),
            colorThemeId = prefs.getString("color_theme", GlassColorTheme.VIOLET.id)
        )
        return AppIconManager.accentArgbFor(theme)
    }

    fun createChannel() {
        notificationsManager.deleteNotificationChannel("reminders")
        notificationsManager.createNotificationChannel(
            NotificationChannel(CHANNEL_HABITS, "Habit reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Identity-based reminders for your habits"
                enableVibration(true)
            }
        )
        notificationsManager.createNotificationChannel(
            NotificationChannel(CHANNEL_TASKS, "To-do reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Direct reminders for your to-do tasks"
                enableVibration(true)
            }
        )
    }

    private fun notificationsEnabled(): Boolean =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("notifications", true)

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()

    private fun broadcastIntent(action: String, uriPath: String, type: String, id: Long): Intent =
        Intent(context, ReminderReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("habitflow://$uriPath/$type/$id"))
            .putExtra("type", type)
            .putExtra("id", id)

    private fun pendingBroadcast(action: String, uriPath: String, type: String, id: Long): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            0,
            broadcastIntent(action, uriPath, type, id),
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
        alarm.cancel(existing)
        existing.cancel()
    }

    private fun scheduleAlarm(action: String, uriPath: String, type: String, id: Long, millis: Long) {
        val pi = pendingBroadcast(action, uriPath, type, id)
        try {
            if (canScheduleExact()) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        } catch (_: SecurityException) {
            try {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            } catch (_: SecurityException) {
            } catch (_: IllegalStateException) {
            }
        } catch (_: IllegalStateException) {
        }
    }

    fun dismiss(type: String, id: Long) {
        synchronized(alarmLock) {
            cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id)
            notificationsManager.cancel("$type:$id", 0)
        }
    }

    fun cancel(type: String, id: Long) {
        synchronized(alarmLock) {
            cancelAlarm(ACTION_REMINDER, "reminder", type, id)
            cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id)
            notificationsManager.cancel("$type:$id", 0)
        }
    }

    fun snooze(type: String, id: Long) {
        synchronized(alarmLock) {
            cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id)
            notificationsManager.cancel("$type:$id", 0)
            if (!notificationsEnabled()) return
            scheduleAlarm(ACTION_SNOOZE_FIRE, "snooze", type, id, System.currentTimeMillis() + SNOOZE_MILLIS)
        }
    }

    fun habit(h: Habit) = scheduleHabit(h, ZonedDateTime.now())

    internal fun habitAfterFire(h: Habit) = scheduleHabit(h, ZonedDateTime.now().plusMinutes(1))

    private fun scheduleHabit(h: Habit, minTrigger: ZonedDateTime) {
        if (h.id <= 0L) return
        synchronized(alarmLock) {
            cancelAlarm(ACTION_REMINDER, "reminder", "habit", h.id)
            val minutes = h.reminderMinutes
            if (minutes == null || minutes !in 0..1439 || h.archived || (h.daysMask and 127) == 0 || !notificationsEnabled()) {
                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "habit", h.id)
                notificationsManager.cancel("habit:${h.id}", 0)
                return
            }
            val startDate = LocalDate.ofEpochDay(h.createdEpochDay)
            val minDate = minTrigger.toLocalDate()
            val baseDate = if (startDate.isAfter(minDate)) startDate else minDate
            for (offset in 0..7) {
                val d = baseDate.plusDays(offset.toLong())
                if (h.daysMask and (1 shl (d.dayOfWeek.value - 1)) == 0) continue
                val at = d.atTime(minutes / 60, minutes % 60).atZone(minTrigger.zone)
                if (at.isAfter(minTrigger)) {
                    scheduleAlarm(ACTION_REMINDER, "reminder", "habit", h.id, at.toInstant().toEpochMilli())
                    return
                }
            }
        }
    }

    fun task(t: Task) {
        if (t.id <= 0L) return
        synchronized(alarmLock) {
            cancelAlarm(ACTION_REMINDER, "reminder", "task", t.id)
            val reminderAt = t.reminderAt
            if (t.completed || reminderAt == null || !notificationsEnabled()) {
                cancelAlarm(ACTION_SNOOZE_FIRE, "snooze", "task", t.id)
                notificationsManager.cancel("task:${t.id}", 0)
                return
            }
            if (reminderAt > System.currentTimeMillis()) {
                scheduleAlarm(ACTION_REMINDER, "reminder", "task", t.id, reminderAt)
            }
        }
    }

    suspend fun reschedule() = withContext(Dispatchers.IO) {
        rescheduleMutex.withLock {
            val db = (context.applicationContext as HabitApp).db
            db.habits().all().forEach(::habit)
            db.tasks().active().forEach(::task)
        }
    }

    private fun postNotification(
        channel: String,
        type: String,
        id: Long,
        title: String,
        text: String,
        expandedText: String? = null
    ) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val launch = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val doneAction = pendingBroadcast(ACTION_MARK_DONE, "action-done", type, id)
        val snoozeAction = pendingBroadcast(ACTION_SNOOZE, "action-snooze", type, id)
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
        notificationsManager.notify("$type:$id", 0, builder.build())
    }

    fun notifyHabit(h: Habit) {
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
        postNotification(CHANNEL_HABITS, "habit", h.id, title, shortText, bigText)
    }

    fun notifyTask(t: Task) {
        val dueText = t.dueAt?.let {
            "Due " + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("MMM d, h:mm a"))
        } ?: "To-do reminder"
        postNotification(CHANNEL_TASKS, "task", t.id, t.title, dueText)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val type = intent.getStringExtra("type") ?: return
        val id = intent.getLongExtra("id", -1L)
        if (id <= 0L) return
        val app = context.applicationContext as? HabitApp ?: return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val enabled = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                    .getBoolean("notifications", true)
                when (action) {
                    ACTION_MARK_DONE -> {
                        if (type == "habit") {
                            val today = LocalDate.now().toEpochDay()
                            app.db.withTransaction {
                                if (app.db.habits().get(id) != null) {
                                    app.db.habits().setEntry(HabitEntry(id, today, 1, System.currentTimeMillis()))
                                }
                            }
                            app.reminders.dismiss("habit", id)
                            WidgetUpdater.refreshHabitsNow(app)
                        } else if (type == "task") {
                            app.db.withTransaction {
                                app.db.tasks().get(id)?.let { t ->
                                    if (!t.completed) app.db.tasks().save(t.copy(completed = true))
                                }
                            }
                            app.reminders.cancel("task", id)
                            WidgetUpdater.refreshTasksNow(app)
                        }
                    }
                    ACTION_SNOOZE -> app.reminders.snooze(type, id)
                    ACTION_REMINDER, ACTION_SNOOZE_FIRE -> {
                        val isSnooze = action == ACTION_SNOOZE_FIRE
                        if (type == "habit") {
                            app.db.habits().get(id)?.let { h ->
                                if (h.reminderMinutes != null && !h.archived) {
                                    val todayDate = LocalDate.now()
                                    val today = todayDate.toEpochDay()
                                    val scheduledToday = (h.daysMask and (1 shl (todayDate.dayOfWeek.value - 1))) != 0
                                    if (enabled && today >= h.createdEpochDay && (isSnooze || scheduledToday) && app.db.habits().entry(id, today)?.status != 1) {
                                        app.reminders.notifyHabit(h)
                                    }
                                    if (!isSnooze) app.reminders.habitAfterFire(h)
                                }
                            }
                        } else if (type == "task") {
                            app.db.tasks().get(id)?.let { t ->
                                if (enabled && !t.completed && (t.reminderAt != null || isSnooze)) {
                                    app.reminders.notifyTask(t)
                                }
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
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
            } catch (_: Exception) {
            } finally {
                result.finish()
            }
        }
    }
}
