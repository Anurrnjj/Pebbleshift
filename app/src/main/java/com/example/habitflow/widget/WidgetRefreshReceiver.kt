package com.example.habitflow.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MIDNIGHT_REFRESH) return
        val appCtx = context.applicationContext
        val pending = goAsync()
        WidgetUpdater.scope.launch {
            try {
                WidgetUpdater.refreshAllNow(appCtx)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_MIDNIGHT_REFRESH = "com.example.habitflow.widget.ACTION_MIDNIGHT_REFRESH"
    }
}
