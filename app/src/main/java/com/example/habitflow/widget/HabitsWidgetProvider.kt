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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

class HabitsWidgetProvider : AppWidgetProvider() {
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
        if (intent.action == ACTION_TOGGLE_HABIT) {
            val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
            if (habitId <= 0L) return
            val app = context.applicationContext as? HabitApp ?: return
            val pending = goAsync()
            WidgetUpdater.scope.launch {
                try {
                    val todayEpoch = LocalDate.now().toEpochDay()
                    val existing = app.db.habits().entry(habitId, todayEpoch)
                    val nextDone = existing?.status != 1
                    app.repository.setDone(habitId, todayEpoch, nextDone, refreshWidgets = false)
                    if (nextDone) {
                        app.reminders.dismissHabitForDay(habitId, todayEpoch)
                    }
                    WidgetUpdater.refreshHabitsNow(app)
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
        const val ACTION_TOGGLE_HABIT = "com.example.habitflow.widget.ACTION_TOGGLE_HABIT"
        const val EXTRA_HABIT_ID = "com.example.habitflow.widget.EXTRA_HABIT_ID"

        suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val app = context.applicationContext as? HabitApp ?: return
            val today = LocalDate.now()
            val habits = app.db.habits().all()
            val entries = app.db.habits().allEntries()
            val snapshot = buildHabitsWidgetSnapshot(habits, entries, today)
            val themeStyle = WidgetGraphics.resolveThemeStyle(context)
            val bgRes = WidgetGraphics.resolveCardBackgroundRes(themeStyle.themeId)
            val ringBitmap = WidgetGraphics.renderProgressRingBitmap(
                context = context,
                percent = snapshot.percent,
                accentArgb = themeStyle.accentArgb
            )

            val openHabitsPi = WidgetRoutes.createLaunchPendingIntent(
                context = context,
                destination = WidgetDestination.HABITS,
                requestCode = 7101
            )
            val addHabitPi = WidgetRoutes.createLaunchPendingIntent(
                context = context,
                destination = WidgetDestination.HABITS_CREATE,
                requestCode = 7102
            )
            // Explicit broadcast intent with FLAG_MUTABLE so Android 14+ merges per-row fillInIntent extras safely.
            val toggleTemplateIntent = Intent(context, HabitsWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_HABIT
            }
            val toggleTemplatePi = PendingIntent.getBroadcast(
                context,
                7103,
                toggleTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_habits)
                views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)
                views.setTextColor(R.id.widget_eyebrow, themeStyle.eyebrowArgb)
                views.setTextViewText(R.id.widget_eyebrow, "TODAY'S HABITS")
                views.setTextViewText(
                    R.id.widget_subtitle,
                    if (snapshot.totalCount == 0) {
                        snapshot.dateLabel
                    } else if (snapshot.completedCount == snapshot.totalCount) {
                        "All ${snapshot.totalCount} done ✦"
                    } else {
                        "${snapshot.completedCount} / ${snapshot.totalCount} done"
                    }
                )
                views.setImageViewBitmap(R.id.widget_progress_ring, ringBitmap)

                if (snapshot.bestCurrentStreak > 0) {
                    views.setViewVisibility(R.id.widget_streak_pill, View.VISIBLE)
                    views.setTextViewText(R.id.widget_streak_pill, "🔥 ${snapshot.bestCurrentStreak}d")
                } else {
                    views.setViewVisibility(R.id.widget_streak_pill, View.GONE)
                }

                views.setOnClickPendingIntent(R.id.widget_header, openHabitsPi)
                views.setOnClickPendingIntent(R.id.widget_empty, addHabitPi)
                views.setOnClickPendingIntent(R.id.widget_add_btn, addHabitPi)

                val serviceIntent = Intent(context, HabitsWidgetService::class.java).apply {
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

class HabitsWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        HabitsRemoteViewsFactory(applicationContext)
}

private class HabitsRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {
    @Volatile
    private var rows: List<WidgetHabitRow> = emptyList()
    @Volatile
    private var themeStyle: WidgetThemeStyle = resolveWidgetThemeStyle(null)

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        val identity = Binder.clearCallingIdentity()
        try {
            val app = context.applicationContext as? HabitApp ?: return
            themeStyle = WidgetGraphics.resolveThemeStyle(context)
            val snapshot = runBlocking(Dispatchers.IO) {
                val habits = app.db.habits().all()
                val entries = app.db.habits().allEntries()
                buildHabitsWidgetSnapshot(habits, entries, LocalDate.now())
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
        val views = RemoteViews(context.packageName, R.layout.widget_habit_row)
        if (position !in current.indices) return views
        val item = current[position]
        val style = themeStyle

        views.setTextViewText(R.id.row_emoji, item.emoji)
        views.setTextViewText(R.id.row_title, item.title)
        views.setTextColor(R.id.row_title, if (item.completed) 0x99FFFFFF.toInt() else Color.WHITE)
        views.setInt(
            R.id.row_title,
            "setPaintFlags",
            if (item.completed) Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG else Paint.ANTI_ALIAS_FLAG
        )

        if (item.streak > 0) {
            views.setViewVisibility(R.id.row_meta, View.VISIBLE)
            views.setTextViewText(R.id.row_meta, "${item.streak}d streak")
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
            putExtra(HabitsWidgetProvider.EXTRA_HABIT_ID, item.id)
        }
        views.setOnClickFillInIntent(R.id.widget_row_root, fillIn)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = rows.getOrNull(position)?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
