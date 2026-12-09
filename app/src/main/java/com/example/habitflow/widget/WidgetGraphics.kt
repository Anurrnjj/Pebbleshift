package com.example.habitflow.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.habitflow.R
import com.example.habitflow.ui.GlassColorTheme
import kotlin.math.roundToInt

object WidgetGraphics {
    fun resolveThemeStyle(context: Context): WidgetThemeStyle {
        val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val colorThemeId = prefs.getString("color_theme", GlassColorTheme.VIOLET.id)
        return resolveWidgetThemeStyle(colorThemeId)
    }

    fun resolveCardBackgroundRes(themeId: String): Int = when (GlassColorTheme.fromId(themeId)) {
        GlassColorTheme.RED -> R.drawable.widget_card_red
        GlassColorTheme.ORANGE -> R.drawable.widget_card_orange
        GlassColorTheme.BLUE -> R.drawable.widget_card_blue
        GlassColorTheme.EMERALD -> R.drawable.widget_card_emerald
        GlassColorTheme.VIOLET -> R.drawable.widget_card_violet
        GlassColorTheme.MONO -> R.drawable.widget_card_mono
    }

    /** Renders a crisp antialiased circular progress ring bitmap for the Today's Habits widget. */
    fun renderProgressRingBitmap(
        context: Context,
        percent: Int,
        accentArgb: Int,
        sizeDp: Int = 44
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceIn(1f, 4f)
        val sizePx = (sizeDp * density).roundToInt().coerceIn(48, 192)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val strokePx = (3.8f * density).coerceAtLeast(3f)

        // Obsidian disc backdrop matching HabitsScreen's circular progress badge
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0xE60B0B0E.toInt()
        }
        canvas.drawCircle(cx, cy, cx - 1f, bgPaint)

        // Subtle glass rim
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (1f * density).coerceAtLeast(1f)
            color = 0x40FFFFFF
        }
        canvas.drawCircle(cx, cy, cx - rimPaint.strokeWidth, rimPaint)

        // Progress track
        val pad = strokePx + (2.5f * density)
        val arcRect = RectF(pad, pad, sizePx - pad, sizePx - pad)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            color = 0x2EFFFFFF
        }
        canvas.drawOval(arcRect, trackPaint)

        // Active accent arc
        val clamped = percent.coerceIn(0, 100)
        if (clamped > 0) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                strokeCap = Paint.Cap.ROUND
                color = accentArgb
            }
            val sweep = (clamped / 100f) * 360f
            canvas.drawArc(arcRect, -90f, sweep, false, arcPaint)
        }

        // Centered bold percentage text
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            textSize = (if (clamped >= 100) 10.5f else 11.5f) * density
        }
        val fm = textPaint.fontMetrics
        val baseline = cy - (fm.ascent + fm.descent) / 2f
        canvas.drawText("$clamped%", cx, baseline, textPaint)

        return bitmap
    }
}
