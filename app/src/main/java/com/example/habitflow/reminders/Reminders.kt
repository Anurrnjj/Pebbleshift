package com.example.habitflow.reminders

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.habitflow.HabitApp
import com.example.habitflow.MainActivity
import com.example.habitflow.data.Habit
import com.example.habitflow.data.Task
import kotlinx.coroutines.*
import java.time.*

class Reminders(private val context: Context) {
    private val alarm = context.getSystemService(AlarmManager::class.java)
    fun createChannel() { context.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("reminders", "Habit and task reminders", NotificationManager.IMPORTANCE_DEFAULT)) }
    private fun pending(type: String, id: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).setAction("com.example.habitflow.REMINDER").setData(android.net.Uri.parse("habitflow://reminder/$type/$id")).putExtra("type", type).putExtra("id", id)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
    fun cancel(type: String, id: Long) { alarm.cancel(pending(type, id)) }
    private fun schedule(type: String, id: Long, millis: Long) {
        val pi = pending(type, id)
        try {
            if (Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        } catch (_: SecurityException) { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi) }
    }
    fun habit(h: Habit) {
        cancel("habit", h.id)
        val minutes = h.reminderMinutes ?: return
        if (h.archived || !context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("notifications", true)) return
        val now = ZonedDateTime.now()
        for (offset in 0..7) {
            val d = now.toLocalDate().plusDays(offset.toLong())
            if (h.daysMask and (1 shl (d.dayOfWeek.value - 1)) == 0) continue
            val at = d.atTime(minutes / 60, minutes % 60).atZone(now.zone)
            if (at.isAfter(now)) { schedule("habit", h.id, at.toInstant().toEpochMilli()); return }
        }
    }
    fun task(t: Task) { cancel("task", t.id); if (!context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("notifications", true)) return; t.reminderAt?.takeIf { !t.completed && it > System.currentTimeMillis() }?.let { schedule("task", t.id, it) } }
    suspend fun reschedule() = withContext(Dispatchers.IO) { val db = (context.applicationContext as HabitApp).db; db.habits().all().forEach(::habit); db.tasks().active().forEach(::task) }
    fun notify(type: String, id: Long, title: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val launch = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, "reminders").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(if (type == "habit") "Time for your habit" else "Task reminder").setContentText(title).setContentIntent(launch).setAutoCancel(true).build()
        context.getSystemService(NotificationManager::class.java).notify("$type:$id", 0, n)
    }
}
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra("type") ?: return; val id = intent.getLongExtra("id", -1); if (id < 0) return
        val pending = goAsync(); CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { try {
            val app = context.applicationContext as HabitApp
            if (type == "habit") app.db.habits().get(id)?.let { h -> if (h.reminderMinutes != null && !h.archived) { if (app.db.habits().entry(id, java.time.LocalDate.now().toEpochDay())?.status != 1 && context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("notifications", true)) app.reminders.notify(type, id, "${h.emoji} ${h.name}"); app.reminders.habit(h) } }
            else if (type == "task") app.db.tasks().get(id)?.let { if (!it.completed && it.reminderAt != null && context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("notifications", true)) app.reminders.notify(type, id, it.title) }
        } finally { pending.finish() } }
    }
}
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) { val result = goAsync(); CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { try { (context.applicationContext as HabitApp).reminders.reschedule() } finally { result.finish() } } }
}
