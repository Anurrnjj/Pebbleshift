package com.example.habitflow.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

object WidgetUpdater {
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun widgetIds(context: Context, providerClass: Class<*>): IntArray {
        val manager = AppWidgetManager.getInstance(context) ?: return IntArray(0)
        return try {
            manager.getAppWidgetIds(ComponentName(context, providerClass)) ?: IntArray(0)
        } catch (_: Throwable) {
            IntArray(0)
        }
    }

    fun hasAnyWidgets(context: Context): Boolean {
        val appCtx = context.applicationContext
        return widgetIds(appCtx, HabitsWidgetProvider::class.java).isNotEmpty() ||
            widgetIds(appCtx, TasksWidgetProvider::class.java).isNotEmpty() ||
            widgetIds(appCtx, MindsetWidgetProvider::class.java).isNotEmpty()
    }

    suspend fun refreshHabitsNow(context: Context) {
        val appCtx = context.applicationContext
        val ids = widgetIds(appCtx, HabitsWidgetProvider::class.java)
        if (ids.isEmpty()) return
        val manager = AppWidgetManager.getInstance(appCtx) ?: return
        HabitsWidgetProvider.updateWidgets(appCtx, manager, ids)
    }

    suspend fun refreshTasksNow(context: Context) {
        val appCtx = context.applicationContext
        val ids = widgetIds(appCtx, TasksWidgetProvider::class.java)
        if (ids.isEmpty()) return
        val manager = AppWidgetManager.getInstance(appCtx) ?: return
        TasksWidgetProvider.updateWidgets(appCtx, manager, ids)
    }

    fun refreshMindsetNow(context: Context) {
        val appCtx = context.applicationContext
        val ids = widgetIds(appCtx, MindsetWidgetProvider::class.java)
        if (ids.isEmpty()) return
        val manager = AppWidgetManager.getInstance(appCtx) ?: return
        MindsetWidgetProvider.updateWidgets(appCtx, manager, ids)
    }

    suspend fun refreshAllNow(context: Context) {
        val appCtx = context.applicationContext
        refreshHabitsNow(appCtx)
        refreshTasksNow(appCtx)
        refreshMindsetNow(appCtx)
        syncMidnightRefresh(appCtx)
    }

    fun refreshHabits(context: Context) {
        val appCtx = context.applicationContext
        if (widgetIds(appCtx, HabitsWidgetProvider::class.java).isEmpty()) return
        scope.launch {
            try {
                refreshHabitsNow(appCtx)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    fun refreshTasks(context: Context) {
        val appCtx = context.applicationContext
        if (widgetIds(appCtx, TasksWidgetProvider::class.java).isEmpty()) return
        scope.launch {
            try {
                refreshTasksNow(appCtx)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    fun refreshMindset(context: Context) {
        val appCtx = context.applicationContext
        if (widgetIds(appCtx, MindsetWidgetProvider::class.java).isEmpty()) return
        scope.launch {
            try {
                refreshMindsetNow(appCtx)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    fun refreshAll(context: Context) {
        val appCtx = context.applicationContext
        if (!hasAnyWidgets(appCtx)) {
            syncMidnightRefresh(appCtx)
            return
        }
        scope.launch {
            try {
                refreshAllNow(appCtx)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    /** Schedules an inexact daily midnight refresh when at least one widget is placed, or cancels it otherwise. */
    fun syncMidnightRefresh(context: Context) {
        val appCtx = context.applicationContext
        val alarm = appCtx.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(appCtx, WidgetRefreshReceiver::class.java).apply {
            action = WidgetRefreshReceiver.ACTION_MIDNIGHT_REFRESH
        }
        if (!hasAnyWidgets(appCtx)) {
            val existing = PendingIntent.getBroadcast(
                appCtx,
                MIDNIGHT_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (existing != null) {
                alarm.cancel(existing)
                existing.cancel()
            }
            return
        }
        val pi = PendingIntent.getBroadcast(
            appCtx,
            MIDNIGHT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val zone = ZoneId.systemDefault()
        val nextMidnightMs = LocalDate.now(zone)
            .plusDays(1)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli() + 5_000L
        try {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC, nextMidnightMs, pi)
        } catch (_: Throwable) {
        }
    }

    private const val MIDNIGHT_REQUEST_CODE = 7401
}
