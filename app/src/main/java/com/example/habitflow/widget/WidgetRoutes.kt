package com.example.habitflow.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.habitflow.MainActivity

enum class WidgetDestination(val routeKey: String) {
    HABITS("habits"),
    HABITS_CREATE("habits_create"),
    TASKS("tasks"),
    TASKS_CREATE("tasks_create"),
    MINDSET("mindset");

    companion object {
        fun fromKey(raw: String?): WidgetDestination? =
            entries.firstOrNull { it.routeKey == raw }
    }
}

data class WidgetNavRequest(
    val requestId: Long,
    val destination: WidgetDestination,
    val quoteId: String? = null
)

object WidgetRoutes {
    const val EXTRA_DESTINATION = "com.example.habitflow.widget.EXTRA_DESTINATION"
    const val EXTRA_QUOTE_ID = "com.example.habitflow.widget.EXTRA_QUOTE_ID"

    fun parseIntent(intent: Intent?, requestId: Long): WidgetNavRequest? {
        val rawDest = intent?.getStringExtra(EXTRA_DESTINATION) ?: return null
        val dest = WidgetDestination.fromKey(rawDest) ?: return null
        val quoteId = intent.getStringExtra(EXTRA_QUOTE_ID)?.takeIf { it.isNotBlank() }
        return WidgetNavRequest(
            requestId = requestId,
            destination = dest,
            quoteId = quoteId
        )
    }

    fun clearIntentExtras(intent: Intent?) {
        intent?.removeExtra(EXTRA_DESTINATION)
        intent?.removeExtra(EXTRA_QUOTE_ID)
    }

    fun createLaunchPendingIntent(
        context: Context,
        destination: WidgetDestination,
        requestCode: Int,
        quoteId: String? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.example.habitflow.widget.OPEN_${destination.name}"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DESTINATION, destination.routeKey)
            if (!quoteId.isNullOrBlank()) {
                putExtra(EXTRA_QUOTE_ID, quoteId)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
