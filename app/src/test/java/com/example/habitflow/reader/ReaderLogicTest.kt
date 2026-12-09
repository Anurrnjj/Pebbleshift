package com.example.habitflow.reader

import com.example.habitflow.data.AnnotationKind
import com.example.habitflow.data.AnnotationShape
import com.example.habitflow.data.BookAnnotation
import com.example.habitflow.data.ReadingSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReaderLogicTest {
    @Test
    fun derivesCleanTitleFromPdfFileNames() {
        assertEquals("Atomic Habits", deriveBookTitle("Atomic_Habits.pdf"))
        assertEquals("Deep Work", deriveBookTitle("folder/sub/Deep__Work.PDF"))
        assertEquals("7-Habits Summary", deriveBookTitle("7-Habits   Summary.pdf"))
        assertEquals("Untitled Book", deriveBookTitle(".pdf"))
        assertEquals("Untitled Book", deriveBookTitle("   "))
        assertEquals("Untitled Book", deriveBookTitle(null))
    }

    @Test
    fun clampsAndCalculatesReadingProgress() {
        assertEquals(0, clampPageIndex(-3, 120))
        assertEquals(119, clampPageIndex(999, 120))
        assertEquals(0, clampPageIndex(5, 0))

        assertEquals(0, readingProgressPercent(0, 0))
        assertEquals(100, readingProgressPercent(0, 1))
        assertEquals(25, readingProgressPercent(24, 100))
        assertEquals(100, readingProgressPercent(99, 100))
    }

    @Test
    fun parsesAndTogglesBookmarkedPagesSortedAndBounded() {
        assertEquals(setOf(0, 4, 12), parseBookmarkedPages("12, 0, bad, -2, 4, 12, 99", pageCount = 20))
        val added = toggleBookmarkedPage("4,12", pageIndex = 1, pageCount = 20)
        assertEquals("1,4,12", added)
        val removed = toggleBookmarkedPage(added, pageIndex = 4, pageCount = 20)
        assertEquals("1,12", removed)
        // Out-of-bounds page leaves valid bookmarks unchanged.
        assertEquals("1,12", toggleBookmarkedPage(removed, pageIndex = 20, pageCount = 20))
    }

    @Test
    fun buildsSentenceAndParagraphAnnotationsAndRejectsTinyTaps() {
        // Tiny drag is ignored as an accidental tap.
        assertNull(
            buildAnnotationRect(
                startX = 0.20f,
                startY = 0.30f,
                endX = 0.21f,
                endY = 0.30f,
                shape = AnnotationShape.SENTENCE,
                kind = AnnotationKind.HIGHLIGHT
            )
        )

        // Reversed right-to-left sentence drag normalizes bounds and snaps horizontally to startY.
        val sentence = buildAnnotationRect(
            startX = 0.80f,
            startY = 0.40f,
            endX = 0.20f,
            endY = 0.46f,
            shape = AnnotationShape.SENTENCE,
            kind = AnnotationKind.HIGHLIGHT,
            thickness = StrokeThickness.MEDIUM
        )
        assertNotNull(sentence)
        sentence!!
        assertEquals(0.20f, sentence.left, 0.0001f)
        assertEquals(0.80f, sentence.right, 0.0001f)
        assertEquals(0.40f, (sentence.top + sentence.bottom) / 2f, 0.0005f)
        assertEquals(StrokeThickness.MEDIUM.sentenceBandHeight, sentence.height, 0.0005f)

        // Paragraph drag spans full normalized rectangle and clamps inside [0, 1].
        val paragraph = buildAnnotationRect(
            startX = -0.1f,
            startY = 0.20f,
            endX = 1.2f,
            endY = 0.55f,
            shape = AnnotationShape.PARAGRAPH,
            kind = AnnotationKind.UNDERLINE
        )
        assertNotNull(paragraph)
        paragraph!!
        assertEquals(0f, paragraph.left, 0.0001f)
        assertEquals(1f, paragraph.right, 0.0001f)
        assertEquals(0.20f, paragraph.top, 0.0001f)
        assertEquals(0.55f, paragraph.bottom, 0.0001f)
    }

    @Test
    fun hitTestsSmallestOverlappingAnnotationFirst() {
        val paragraph = BookAnnotation(
            id = 1L,
            bookId = 1L,
            pageIndex = 0,
            kind = AnnotationKind.HIGHLIGHT,
            shape = AnnotationShape.PARAGRAPH,
            left = 0.1f,
            top = 0.2f,
            right = 0.9f,
            bottom = 0.5f,
            colorArgb = 0xFFFFD84DL,
            createdAt = 100L
        )
        val sentence = BookAnnotation(
            id = 2L,
            bookId = 1L,
            pageIndex = 0,
            kind = AnnotationKind.UNDERLINE,
            shape = AnnotationShape.SENTENCE,
            left = 0.2f,
            top = 0.30f,
            right = 0.6f,
            bottom = 0.31f,
            colorArgb = 0xFF5EEAD4L,
            createdAt = 101L
        )
        val hitInner = hitTestAnnotation(listOf(paragraph, sentence), normX = 0.35f, normY = 0.305f)
        assertEquals(2L, hitInner?.id)

        val hitOuter = hitTestAnnotation(listOf(paragraph, sentence), normX = 0.85f, normY = 0.45f)
        assertEquals(1L, hitOuter?.id)

        assertNull(hitTestAnnotation(listOf(paragraph, sentence), normX = 0.02f, normY = 0.90f))
        assertNull(hitTestAnnotation(listOf(paragraph, sentence), normX = Float.NaN, normY = 0.305f))

        // Inverted bounds still hit-test properly, and equal-area ties prefer newer createdAt / id.
        val invertedOld = BookAnnotation(
            id = 3L,
            bookId = 1L,
            pageIndex = 0,
            kind = AnnotationKind.HIGHLIGHT,
            shape = AnnotationShape.SENTENCE,
            left = 0.7f,
            top = 0.85f,
            right = 0.5f,
            bottom = 0.80f,
            colorArgb = 0xFFFFD84DL,
            createdAt = 100L
        )
        val invertedNew = invertedOld.copy(id = 4L, createdAt = 200L)
        assertEquals(4L, hitTestAnnotation(listOf(invertedOld, invertedNew), normX = 0.6f, normY = 0.825f)?.id)
    }

    @Test
    fun rejectsNonFiniteCoordinatesInAnnotationRect() {
        assertNull(
            buildAnnotationRect(
                startX = Float.NaN,
                startY = 0.3f,
                endX = 0.6f,
                endY = 0.4f,
                shape = AnnotationShape.SENTENCE,
                kind = AnnotationKind.HIGHLIGHT
            )
        )
        assertNull(
            buildAnnotationRect(
                startX = 0.1f,
                startY = 0.3f,
                endX = Float.POSITIVE_INFINITY,
                endY = 0.4f,
                shape = AnnotationShape.PARAGRAPH,
                kind = AnnotationKind.UNDERLINE
            )
        )
    }

    @Test
    fun calculatesReadingStatsStreaksAndWeeklyTotals() {
        val today = LocalDate.of(2026, 12, 9)
        val todayEpoch = today.toEpochDay()
        val sessions = listOf(
            // Earlier 3-day streak: 6, 5, 4 days ago
            ReadingSession(1, 1L, "Book", todayEpoch - 6, 600, 600, true, 5, 1L),
            ReadingSession(2, 1L, "Book", todayEpoch - 5, 900, 900, true, 8, 2L),
            ReadingSession(3, 1L, "Book", todayEpoch - 4, 300, null, false, 3, 3L),
            // Gap on today - 3
            // Active streak ending yesterday (pending today must not break streak)
            ReadingSession(4, 1L, "Book", todayEpoch - 2, 1200, 1200, true, 10, 4L),
            ReadingSession(5, 1L, "Book", todayEpoch - 1, 450, 900, false, 4, 5L)
        )
        val statsBeforeToday = calculateReadingStats(sessions, today)
        assertEquals(0L, statsBeforeToday.todaySeconds)
        assertEquals(3450L, statsBeforeToday.totalSeconds)
        assertEquals(3, statsBeforeToday.completedGoals)
        assertEquals(2, statsBeforeToday.currentStreakDays)
        assertEquals(3, statsBeforeToday.bestStreakDays)
        assertEquals(listOf(600L, 900L, 300L, 0L, 1200L, 450L, 0L), statsBeforeToday.weeklySeconds)

        val withToday = sessions + ReadingSession(6, 1L, "Book", todayEpoch, 900, 900, true, 7, 6L)
        val statsWithToday = calculateReadingStats(withToday, today)
        assertEquals(900L, statsWithToday.todaySeconds)
        assertEquals(3, statsWithToday.currentStreakDays)
        assertEquals(3, statsWithToday.bestStreakDays)
        assertEquals(4, statsWithToday.completedGoals)
    }

    @Test
    fun computesTimerClockAndFormattingAccurately() {
        val elapsed = computeTimerElapsedSeconds(
            baseElapsedMs = 65_000L,
            startedAtRealtimeMs = 10_000L,
            nowRealtimeMs = 45_500L
        )
        assertEquals(100L, elapsed)
        assertEquals(800L, computeTimerRemainingSeconds(900L, elapsed))
        assertEquals(0L, computeTimerRemainingSeconds(60L, 120L))
        assertEquals(0.5f, computeTimerProgress(TimerMode.COUNTDOWN, 600L, 300L), 0.0001f)

        assertEquals("00:00", formatTimerClock(0L))
        assertEquals("15:00", formatTimerClock(900L))
        assertEquals("1:02:05", formatTimerClock(3725L))

        assertEquals("0m", formatReadingDuration(0L))
        assertEquals("45s", formatReadingDuration(45L))
        assertEquals("12m", formatReadingDuration(720L))
        assertEquals("1h 15m", formatReadingDuration(4500L))
        assertEquals("2h", formatReadingDuration(7200L))

        assertEquals("512 B", formatFileSize(512L))
        assertEquals("2 KB", formatFileSize(2048L))
        assertEquals("1.5 MB", formatFileSize(1_572_864L))
    }

    @Test
    fun exportsSortedReadableAnnotationsSummary() {
        val list = listOf(
            BookAnnotation(2, 1L, 11, AnnotationKind.UNDERLINE, AnnotationShape.SENTENCE, 0.1f, 0.2f, 0.5f, 0.21f, 0xFFFFD84DL, "Systems beat goals.", 2L),
            BookAnnotation(1, 1L, 2, AnnotationKind.HIGHLIGHT, AnnotationShape.PARAGRAPH, 0.1f, 0.3f, 0.9f, 0.5f, 0xFF5EEAD4L, "", 1L)
        )
        val out = formatAnnotationsExport("Atomic Habits", list)
        assertTrue(out.startsWith("Atomic Habits\nReading marks (2)"))
        val idxPage3 = out.indexOf("Page 3 · Highlight (Paragraph)")
        val idxPage12 = out.indexOf("Page 12 · Underline (Sentence)")
        assertTrue(idxPage3 in 0 until idxPage12)
        assertTrue(out.contains("Systems beat goals."))
    }
}
