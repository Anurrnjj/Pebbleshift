package com.example.habitflow.reader

import com.example.habitflow.data.AnnotationKind
import com.example.habitflow.data.AnnotationShape
import com.example.habitflow.data.BookAnnotation
import com.example.habitflow.data.ReadingSession
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ReaderPaperTheme(val id: String, val label: String) {
    LIGHT("light", "Paper"),
    SEPIA("sepia", "Sepia"),
    NIGHT("night", "Night");

    fun next(): ReaderPaperTheme = when (this) {
        LIGHT -> SEPIA
        SEPIA -> NIGHT
        NIGHT -> LIGHT
    }

    companion object {
        fun fromId(id: String?): ReaderPaperTheme =
            entries.firstOrNull { it.id == id } ?: LIGHT
    }
}

enum class TimerMode(val id: String, val label: String) {
    COUNTDOWN("countdown", "Goal timer"),
    STOPWATCH("stopwatch", "Stopwatch");

    companion object {
        fun fromId(id: String?): TimerMode =
            entries.firstOrNull { it.id == id } ?: COUNTDOWN
    }
}

enum class StrokeThickness(
    val id: String,
    val shortLabel: String,
    val sentenceBandHeight: Float,
    val underlineBandHeight: Float
) {
    THIN("thin", "S", 0.015f, 0.0032f),
    MEDIUM("medium", "M", 0.023f, 0.0046f),
    TALL("tall", "L", 0.034f, 0.0064f)
}

data class HighlightSwatch(
    val id: String,
    val label: String,
    val argb: Long
)

val readerHighlightSwatches: List<HighlightSwatch> = listOf(
    HighlightSwatch("sunlit", "Sunlit", 0xFFFFD84DL),
    HighlightSwatch("mint", "Mint", 0xFF5EEAD4L),
    HighlightSwatch("sky", "Sky", 0xFF7DD3FCL),
    HighlightSwatch("rose", "Rose", 0xFFFDA4AFL),
    HighlightSwatch("lavender", "Lavender", 0xFFC4B5FDL)
)

val readerTimerPresetsMinutes: List<Int> = listOf(5, 10, 15, 20, 30, 45, 60)

const val MIN_TIMER_MINUTES = 1
const val MAX_TIMER_MINUTES = 180
const val MIN_LOGGABLE_SESSION_SECONDS = 10L

data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val area: Float get() = width * height
}

data class ReadingStats(
    val todaySeconds: Long = 0L,
    val totalSeconds: Long = 0L,
    val totalSessions: Int = 0,
    val completedGoals: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val weeklySeconds: List<Long> = List(7) { 0L }
)

private val pdfExtensionRegex = Regex("\\.pdf$", RegexOption.IGNORE_CASE)
private val multiWhitespaceRegex = Regex("\\s+")

fun deriveBookTitle(displayName: String?): String {
    val leaf = displayName
        ?.trim()
        ?.substringAfterLast('/')
        ?.substringAfterLast('\\')
        .orEmpty()
    val stripped = pdfExtensionRegex.replace(leaf, "")
        .replace('_', ' ')
        .replace(multiWhitespaceRegex, " ")
        .trim()
    return stripped.ifEmpty { "Untitled Book" }.take(120)
}

fun clampPageIndex(pageIndex: Int, pageCount: Int): Int {
    if (pageCount <= 0) return 0
    return pageIndex.coerceIn(0, pageCount - 1)
}

fun readingProgressFraction(currentPage: Int, pageCount: Int): Float {
    if (pageCount <= 0) return 0f
    if (pageCount == 1) return 1f
    val clamped = clampPageIndex(currentPage, pageCount)
    return ((clamped + 1).toFloat() / pageCount.toFloat()).coerceIn(0f, 1f)
}

fun readingProgressPercent(currentPage: Int, pageCount: Int): Int =
    (readingProgressFraction(currentPage, pageCount) * 100f).roundToInt().coerceIn(0, 100)

fun parseBookmarkedPages(raw: String, pageCount: Int = Int.MAX_VALUE): Set<Int> {
    if (raw.isBlank()) return emptySet()
    val upperExclusive = if (pageCount <= 0) Int.MAX_VALUE else pageCount
    return raw.split(',')
        .asSequence()
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 0 until upperExclusive }
        .toSortedSet()
}

fun encodeBookmarkedPages(pages: Set<Int>): String =
    pages.asSequence()
        .filter { it >= 0 }
        .distinct()
        .sorted()
        .joinToString(",")

fun toggleBookmarkedPage(raw: String, pageIndex: Int, pageCount: Int): String {
    if (pageCount <= 0 || pageIndex !in 0 until pageCount) {
        return encodeBookmarkedPages(parseBookmarkedPages(raw, pageCount))
    }
    val next = parseBookmarkedPages(raw, pageCount).toMutableSet()
    if (!next.add(pageIndex)) next.remove(pageIndex)
    return encodeBookmarkedPages(next)
}

/**
 * Converts a drag gesture in normalized PDF page space ([0f..1f]) into a clean annotation rect.
 * Returns null when the drag is too short (e.g. an accidental tap).
 */
fun buildAnnotationRect(
    startX: Float,
    startY: Float,
    endX: Float,
    endY: Float,
    shape: Int,
    kind: Int,
    thickness: StrokeThickness = StrokeThickness.MEDIUM
): NormalizedRect? {
    if (!startX.isFinite() || !startY.isFinite() || !endX.isFinite() || !endY.isFinite()) return null
    val sx = startX.coerceIn(0f, 1f)
    val sy = startY.coerceIn(0f, 1f)
    val ex = endX.coerceIn(0f, 1f)
    val ey = endY.coerceIn(0f, 1f)
    val minX = minOf(sx, ex)
    val maxX = maxOf(sx, ex)
    val minY = minOf(sy, ey)
    val maxY = maxOf(sy, ey)
    val dx = maxX - minX
    val dy = maxY - minY

    return if (shape == AnnotationShape.SENTENCE) {
        if (dx < 0.022f) return null
        val bandHeight = if (kind == AnnotationKind.UNDERLINE) {
            thickness.underlineBandHeight
        } else {
            thickness.sentenceBandHeight
        }
        val half = bandHeight / 2f
        val top = (sy - half).coerceIn(0f, (1f - bandHeight).coerceAtLeast(0f))
        val bottom = (top + bandHeight).coerceIn(top + 0.002f, 1f)
        NormalizedRect(left = minX, top = top, right = maxX, bottom = bottom)
    } else {
        if (dx < 0.028f) return null
        val minBand = thickness.sentenceBandHeight
        if (dy < 0.012f) {
            if (dx < 0.05f) return null
            val midY = (sy + ey) / 2f
            val top = (midY - minBand / 2f).coerceIn(0f, (1f - minBand).coerceAtLeast(0f))
            val bottom = (top + minBand).coerceIn(top + 0.004f, 1f)
            NormalizedRect(left = minX, top = top, right = maxX, bottom = bottom)
        } else {
            NormalizedRect(left = minX, top = minY, right = maxX, bottom = maxY)
        }
    }
}

/**
 * Finds the best matching annotation under a normalized tap point, preferring smaller annotations
 * (so a sentence underline inside a paragraph highlight stays easy to tap) and newer marks on ties.
 */
fun hitTestAnnotation(
    annotations: List<BookAnnotation>,
    normX: Float,
    normY: Float,
    padX: Float = 0.016f,
    padY: Float = 0.018f
): BookAnnotation? {
    if (!normX.isFinite() || !normY.isFinite() || annotations.isEmpty()) return null
    var best: BookAnnotation? = null
    var bestArea = Float.POSITIVE_INFINITY
    var bestDistY = Float.POSITIVE_INFINITY
    for (i in annotations.indices) {
        val ann = annotations[i]
        val l = minOf(ann.left, ann.right)
        val r = maxOf(ann.left, ann.right)
        val t = minOf(ann.top, ann.bottom)
        val b = maxOf(ann.top, ann.bottom)
        if (normX in (l - padX)..(r + padX) && normY in (t - padY)..(b + padY)) {
            val area = (r - l) * (b - t)
            val distY = abs(((t + b) / 2f) - normY)
            val prev = best
            if (prev == null) {
                best = ann
                bestArea = area
                bestDistY = distY
            } else {
                val areaCmp = area.compareTo(bestArea)
                val better = when {
                    areaCmp != 0 -> areaCmp < 0
                    else -> {
                        val distCmp = distY.compareTo(bestDistY)
                        when {
                            distCmp != 0 -> distCmp < 0
                            ann.createdAt != prev.createdAt -> ann.createdAt > prev.createdAt
                            else -> ann.id > prev.id
                        }
                    }
                }
                if (better) {
                    best = ann
                    bestArea = area
                    bestDistY = distY
                }
            }
        }
    }
    return best
}

fun calculateReadingStats(
    sessions: List<ReadingSession>,
    today: LocalDate = LocalDate.now()
): ReadingStats {
    if (sessions.isEmpty()) return ReadingStats()

    val todayEpoch = today.toEpochDay()
    var todaySeconds = 0L
    var totalSeconds = 0L
    var totalSessions = 0
    var completedGoals = 0
    val activeDays = sortedSetOf<Long>()
    val weekly = LongArray(7)

    for (i in sessions.indices) {
        val s = sessions[i]
        val dur = s.durationSeconds
        if (dur <= 0L) continue
        totalSessions++
        totalSeconds += dur
        if (s.completedGoal) completedGoals++
        val day = s.epochDay
        if (day == todayEpoch) todaySeconds += dur
        if (day <= todayEpoch) {
            activeDays.add(day)
            val offset = todayEpoch - day
            if (offset in 0L..6L) {
                weekly[(6L - offset).toInt()] += dur
            }
        }
    }
    if (totalSessions == 0) return ReadingStats()

    val currentStreak = when {
        todayEpoch in activeDays -> countConsecutiveBack(activeDays, todayEpoch)
        (todayEpoch - 1L) in activeDays -> countConsecutiveBack(activeDays, todayEpoch - 1L)
        else -> 0
    }

    var bestStreak = 0
    var run = 0
    var prev: Long? = null
    for (day in activeDays) {
        run = if (prev != null && day == prev + 1L) run + 1 else 1
        if (run > bestStreak) bestStreak = run
        prev = day
    }

    return ReadingStats(
        todaySeconds = todaySeconds,
        totalSeconds = totalSeconds,
        totalSessions = totalSessions,
        completedGoals = completedGoals,
        currentStreakDays = currentStreak,
        bestStreakDays = bestStreak,
        weeklySeconds = weekly.toList()
    )
}

private fun countConsecutiveBack(days: Set<Long>, startDay: Long): Int {
    var count = 0
    var d = startDay
    while (d in days) {
        count++
        d--
    }
    return count
}

fun computeTimerElapsedSeconds(
    baseElapsedMs: Long,
    startedAtRealtimeMs: Long?,
    nowRealtimeMs: Long
): Long {
    val runningDelta = if (startedAtRealtimeMs != null) {
        (nowRealtimeMs - startedAtRealtimeMs).coerceAtLeast(0L)
    } else {
        0L
    }
    return ((baseElapsedMs.coerceAtLeast(0L) + runningDelta) / 1000L).coerceAtLeast(0L)
}

fun computeTimerRemainingSeconds(targetSeconds: Long, elapsedSeconds: Long): Long =
    (targetSeconds.coerceAtLeast(0L) - elapsedSeconds.coerceAtLeast(0L)).coerceAtLeast(0L)

fun computeTimerProgress(mode: TimerMode, targetSeconds: Long, elapsedSeconds: Long): Float =
    when (mode) {
        TimerMode.COUNTDOWN -> {
            if (targetSeconds <= 0L) 0f
            else (elapsedSeconds.toFloat() / targetSeconds.toFloat()).coerceIn(0f, 1f)
        }
        TimerMode.STOPWATCH -> {
            val cycle = (elapsedSeconds % 60L).toFloat()
            (cycle / 60f).coerceIn(0f, 1f)
        }
    }

fun formatTimerClock(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

fun formatReadingDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    if (safe == 0L) return "0m"
    if (safe < 60L) return "${safe}s"
    val totalMinutes = safe / 60L
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
        hours > 0L && mins > 0L -> "${hours}h ${mins}m"
        hours > 0L -> "${hours}h"
        else -> "${mins}m"
    }
}

fun formatFileSize(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
        safe >= 1024L -> "${(safe / 1024L).coerceAtLeast(1L)} KB"
        else -> "$safe B"
    }
}

fun formatAnnotationsExport(bookTitle: String, annotations: List<BookAnnotation>): String {
    val cleanTitle = bookTitle.trim().ifEmpty { "Untitled Book" }
    if (annotations.isEmpty()) return "$cleanTitle — No highlights or underlines yet."
    val sorted = annotations.sortedWith(compareBy<BookAnnotation> { it.pageIndex }.thenBy { it.top }.thenBy { it.createdAt })
    val builder = StringBuilder()
    builder.append(cleanTitle).append('\n')
    builder.append("Reading marks (").append(sorted.size).append(")").append("\n\n")
    sorted.forEach { ann ->
        val kindLabel = if (ann.kind == AnnotationKind.UNDERLINE) "Underline" else "Highlight"
        val scopeLabel = if (ann.shape == AnnotationShape.PARAGRAPH) "Paragraph" else "Sentence"
        builder.append("• Page ").append(ann.pageIndex + 1)
            .append(" · ").append(kindLabel).append(" (").append(scopeLabel).append(')')
        val note = ann.note.trim()
        if (note.isNotEmpty()) {
            builder.append("\n  ").append(note)
        }
        builder.append('\n')
    }
    return builder.toString().trimEnd()
}
