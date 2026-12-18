package com.example.habitflow.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Binder
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.habitflow.HabitApp
import com.example.habitflow.R
import com.example.habitflow.data.isRecurring
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

class TasksWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val appCtx = context.applicationContext
        val pending = goAsync()
        WidgetUpdater.scope.launch {
            try {
                updateWidgets(appCtx, appWidgetManager, appWidgetIds)
                WidgetUpdater.syncMidnightRefresh(appCtx)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            } finally {
                pending.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        WidgetUpdater.syncMidnightRefresh(context.applicationContext)
    }

    override fun onDisabled(context: Context) {
        WidgetUpdater.syncMidnightRefresh(context.applicationContext)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_TASK) {
            val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
            if (taskId <= 0L) return
            val app = context.applicationContext as? HabitApp ?: return
            val pending = goAsync()
            WidgetUpdater.scope.launch {
                try {
                    val existing = app.db.tasks().get(taskId) ?: return@launch
                    if (existing.isRecurring) {
                        val todayEpoch = LocalDate.now().toEpochDay()
                        val markedDone = app.repository.toggleNextTaskSlot(existing, todayEpoch, refreshWidgets = false)
                        if (markedDone) {
                            app.reminders.dismiss("task", existing.id)
                        }
                        val completed = app.db.tasks().allLogs()
                            .filter { it.taskId == existing.id && it.status == 1 }
                            .mapTo(HashSet()) { it.epochDay to it.slotIndex }
                        app.reminders.task(existing, completedSlots = completed)
                    } else {
                        val updated = existing.copy(completed = !existing.completed)
                        app.repository.saveTask(updated, refreshWidgets = false)
                        app.reminders.task(updated)
                    }
                    WidgetUpdater.refreshTasksNow(app)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                } finally {
                    pending.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_TOGGLE_TASK = "com.example.habitflow.widget.ACTION_TOGGLE_TASK"
        const val EXTRA_TASK_ID = "com.example.habitflow.widget.EXTRA_TASK_ID"

        suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val app = context.applicationContext as? HabitApp ?: return
            val tasks = app.db.tasks().all()
            val taskLogs = app.db.tasks().allLogs()
            val snapshot = buildTasksWidgetSnapshot(tasks, LocalDate.now(), System.currentTimeMillis(), taskLogs = taskLogs)
            val themeStyle = WidgetGraphics.resolveThemeStyle(context)
            val bgRes = WidgetGraphics.resolveCardBackgroundRes(themeStyle.themeId)

            val openTasksPi = WidgetRoutes.createLaunchPendingIntent(
                context = context,
                destination = WidgetDestination.TASKS,
                requestCode = 7201
            )
            val addTaskPi = WidgetRoutes.createLaunchPendingIntent(
                context = context,
                destination = WidgetDestination.TASKS_CREATE,
                requestCode = 7202
            )
            // Explicit broadcast intent with FLAG_MUTABLE so Android 14+ merges per-row fillInIntent extras safely.
            val toggleTemplateIntent = Intent(context, TasksWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_TASK
            }
            val toggleTemplatePi = PendingIntent.getBroadcast(
                context,
                7203,
                toggleTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_tasks)
                views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)
                views.setTextColor(R.id.widget_eyebrow, themeStyle.eyebrowArgb)
                views.setTextViewText(R.id.widget_eyebrow, "TODAY'S TO-DO")
                views.setTextViewText(
                    R.id.widget_subtitle,
                    when {
                        snapshot.openCount == 0 && snapshot.doneCount == 0 -> "All clear"
                        snapshot.openCount == 0 -> "All ${snapshot.doneCount} done ✦"
                        else -> "${snapshot.openCount} open · ${snapshot.doneCount} done"
                    }
                )
                views.setTextViewText(R.id.widget_date_pill, snapshot.dateLabel)

                views.setOnClickPendingIntent(R.id.widget_header, openTasksPi)
                views.setOnClickPendingIntent(R.id.widget_empty, addTaskPi)
                views.setOnClickPendingIntent(R.id.widget_add_btn, addTaskPi)

                val serviceIntent = Intent(context, TasksWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                @Suppress("DEPRECATION")
                views.setRemoteAdapter(R.id.widget_list, serviceIntent)
                views.setEmptyView(R.id.widget_list, R.id.widget_empty)
                views.setPendingIntentTemplate(R.id.widget_list, toggleTemplatePi)

                appWidgetManager.updateAppWidget(widgetId, views)
                appWidgetManager.notifyAppWidgetViewDataChanged(widgetId, R.id.widget_list)
            }
        }
    }
}

class TasksWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        TasksRemoteViewsFactory(applicationContext)
}

private class TasksRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {
    @Volatile
    private var rows: List<WidgetTaskRow> = emptyList()
    @Volatile
    private var themeStyle: WidgetThemeStyle = resolveWidgetThemeStyle(null)

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        val identity = Binder.clearCallingIdentity()
        try {
            val app = context.applicationContext as? HabitApp ?: return
            themeStyle = WidgetGraphics.resolveThemeStyle(context)
            val snapshot = runBlocking(Dispatchers.IO) {
                val tasks = app.db.tasks().all()
                val taskLogs = app.db.tasks().allLogs()
                buildTasksWidgetSnapshot(tasks, LocalDate.now(), System.currentTimeMillis(), taskLogs = taskLogs)
            }
            rows = snapshot.items
        } catch (_: Throwable) {
            rows = emptyList()
        } finally {
            Binder.restoreCallingIdentity(identity)
        }
    }

    override fun onDestroy() {
        rows = emptyList()
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews {
        val current = rows
        val views = RemoteViews(context.packageName, R.layout.widget_task_row)
        if (position !in current.indices) return views
        val item = current[position]
        val style = themeStyle

        views.setTextViewText(R.id.row_title, item.title)
        views.setTextColor(R.id.row_title, if (item.completed) 0x99FFFFFF.toInt() else Color.WHITE)
        views.setInt(
            R.id.row_title,
            "setPaintFlags",
            if (item.completed) Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG else Paint.ANTI_ALIAS_FLAG
        )

        if (item.meta.isNotEmpty()) {
            views.setViewVisibility(R.id.row_meta, View.VISIBLE)
            views.setTextViewText(R.id.row_meta, item.meta)
            views.setTextColor(
                R.id.row_meta,
                if (item.isOverdue) 0xFFFFA6AE.toInt() else 0x9EFFFFFF.toInt()
            )
        } else {
            views.setViewVisibility(R.id.row_meta, View.GONE)
        }

        if (item.completed) {
            views.setImageViewResource(R.id.row_check_circle, R.drawable.widget_check_checked)
            views.setInt(R.id.row_check_circle, "setColorFilter", style.accentArgb)
            views.setViewVisibility(R.id.row_check_icon, View.VISIBLE)
        } else {
            views.setImageViewResource(R.id.row_check_circle, R.drawable.widget_check_unchecked)
            views.setInt(R.id.row_check_circle, "setColorFilter", Color.TRANSPARENT)
            views.setViewVisibility(R.id.row_check_icon, View.GONE)
        }

        val fillIn = Intent().apply {
            putExtra(TasksWidgetProvider.EXTRA_TASK_ID, item.id)
        }
        views.setOnClickFillInIntent(R.id.widget_row_root, fillIn)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = rows.getOrNull(position)?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
