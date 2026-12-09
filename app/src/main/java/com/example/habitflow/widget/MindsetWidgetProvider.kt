package com.example.habitflow.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.habitflow.R
import com.example.habitflow.mindset.MindsetCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate

class MindsetWidgetProvider : AppWidgetProvider() {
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
        if (intent.action == ACTION_SHUFFLE_QUOTE) {
            val appCtx = context.applicationContext
            val pending = goAsync()
            WidgetUpdater.scope.launch {
                try {
                    val today = LocalDate.now()
                    val todayEpoch = today.toEpochDay()
                    val quotes = MindsetCatalog.quotes
                    val currentId = readTodayQuoteOverride(appCtx, todayEpoch)
                        ?: pickWidgetQuote(quotes, today, null).quoteId
                    val nextId = nextShuffledQuoteId(quotes, currentId)
                    if (!nextId.isNullOrBlank()) {
                        saveTodayQuoteOverride(appCtx, todayEpoch, nextId)
                    }
                    WidgetUpdater.refreshMindsetNow(appCtx)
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
        const val ACTION_SHUFFLE_QUOTE = "com.example.habitflow.widget.ACTION_SHUFFLE_QUOTE"
        private const val WIDGET_PREFS = "widget_prefs"
        private const val KEY_QUOTE_DAY = "mindset_quote_day"
        private const val KEY_QUOTE_ID = "mindset_quote_id"

        private fun readTodayQuoteOverride(context: Context, todayEpoch: Long): String? {
            val prefs = context.applicationContext.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            if (prefs.getLong(KEY_QUOTE_DAY, Long.MIN_VALUE) != todayEpoch) return null
            return prefs.getString(KEY_QUOTE_ID, null)?.takeIf { it.isNotBlank() }
        }

        private fun saveTodayQuoteOverride(context: Context, todayEpoch: Long, quoteId: String) {
            context.applicationContext
                .getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_QUOTE_DAY, todayEpoch)
                .putString(KEY_QUOTE_ID, quoteId)
                .apply()
        }

        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val today = LocalDate.now()
            val overrideId = readTodayQuoteOverride(context, today.toEpochDay())
            val snapshot = pickWidgetQuote(MindsetCatalog.quotes, today, overrideId)
            val themeStyle = WidgetGraphics.resolveThemeStyle(context)
            val bgRes = WidgetGraphics.resolveCardBackgroundRes(themeStyle.themeId)

            val openMindsetPi = WidgetRoutes.createLaunchPendingIntent(
                context = context,
                destination = WidgetDestination.MINDSET,
                requestCode = 7301,
                quoteId = snapshot.quoteId.takeIf { it.isNotBlank() }
            )
            val shuffleIntent = Intent(context, MindsetWidgetProvider::class.java).apply {
                action = ACTION_SHUFFLE_QUOTE
            }
            val shufflePi = PendingIntent.getBroadcast(
                context,
                7302,
                shuffleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_mindset)
                views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)
                views.setTextColor(R.id.widget_eyebrow, themeStyle.eyebrowArgb)
                views.setTextViewText(R.id.widget_eyebrow, snapshot.eyebrow)
                views.setTextViewText(R.id.widget_quote_text, snapshot.quoteText)
                views.setTextViewText(R.id.widget_quote_attribution, snapshot.attribution)

                if (snapshot.applicationLine.isNotEmpty()) {
                    views.setViewVisibility(R.id.widget_quote_action, View.VISIBLE)
                    views.setTextViewText(R.id.widget_quote_action, snapshot.applicationLine)
                } else {
                    views.setViewVisibility(R.id.widget_quote_action, View.GONE)
                }

                views.setOnClickPendingIntent(R.id.widget_root, openMindsetPi)
                views.setOnClickPendingIntent(R.id.widget_quote_body, openMindsetPi)
                views.setOnClickPendingIntent(R.id.widget_quote_action, openMindsetPi)
                views.setOnClickPendingIntent(R.id.widget_shuffle_btn, shufflePi)

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
