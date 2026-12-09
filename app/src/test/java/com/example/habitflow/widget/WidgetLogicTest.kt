package com.example.habitflow.widget

import com.example.habitflow.data.Habit
import com.example.habitflow.data.HabitEntry
import com.example.habitflow.data.Task
import com.example.habitflow.mindset.MindsetCatalog
import com.example.habitflow.ui.GlassColorTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random

class WidgetLogicTest {
    private val today = LocalDate.of(2026, 12, 9) // Wednesday (ISO day 3 -> bit 2 -> mask 4)
    private val todayEpoch = today.toEpochDay()
    private val zone = ZoneId.of("UTC")

    @Test
    fun habitsSnapshotFiltersArchivedAndUnscheduledAndSortsRemainingFirst() {
        val habits = listOf(
            Habit(id = 1L, name = "read book", emoji = "📖", daysMask = 127, createdEpochDay = todayEpoch - 5),
            Habit(id = 2L, name = "run 5k", emoji = "🏃", daysMask = 127, createdEpochDay = todayEpoch - 3),
            Habit(id = 3L, name = "archived habit", emoji = "🌱", daysMask = 127, createdEpochDay = todayEpoch - 5, archived = true),
            // Scheduled only on Monday (bit 0 = 1), not Wednesday
            Habit(id = 4L, name = "monday review", emoji = "🗓️", daysMask = 1, createdEpochDay = todayEpoch - 10)
        )
        val entries = listOf(
            HabitEntry(1L, todayEpoch - 2, 1),
            HabitEntry(1L, todayEpoch - 1, 1),
            HabitEntry(1L, todayEpoch, 1),
            HabitEntry(2L, todayEpoch - 1, 1)
        )

        val snap = buildHabitsWidgetSnapshot(habits, entries, today)
        assertEquals(2, snap.totalCount)
        assertEquals(1, snap.completedCount)
        assertEquals(50, snap.percent)
        assertEquals(3, snap.bestCurrentStreak)
        assertEquals(listOf(2L, 1L), snap.items.map { it.id })
        assertFalse(snap.items[0].completed)
        assertEquals("Run 5k", snap.items[0].title)
        assertEquals(1, snap.items[0].streak)
        assertTrue(snap.items[1].completed)
        assertEquals("Read book", snap.items[1].title)
        assertEquals(3, snap.items[1].streak)
    }

    @Test
    fun habitsSnapshotHandlesEmptyList() {
        val snap = buildHabitsWidgetSnapshot(emptyList(), emptyList(), today)
        assertEquals(0, snap.totalCount)
        assertEquals(0, snap.completedCount)
        assertEquals(0, snap.percent)
        assertEquals(0, snap.bestCurrentStreak)
        assertTrue(snap.items.isEmpty())
    }

    @Test
    fun tasksSnapshotFiltersTodayDetectsOverdueAndSortsOpenFirst() {
        val morningDue = today.atTime(LocalTime.of(9, 0)).atZone(zone).toInstant().toEpochMilli()
        val eveningDue = today.atTime(LocalTime.of(19, 30)).atZone(zone).toInstant().toEpochMilli()
        val nowMidday = today.atTime(LocalTime.of(12, 0)).atZone(zone).toInstant().toEpochMilli()
        val tomorrowDue = today.plusDays(1).atTime(LocalTime.of(10, 0)).atZone(zone).toInstant().toEpochMilli()

        val tasks = listOf(
            Task(id = 10L, title = "completed task", completed = true, dueAt = morningDue, createdEpochDay = todayEpoch),
            Task(id = 11L, title = "overdue task", completed = false, dueAt = morningDue, createdEpochDay = todayEpoch),
            Task(id = 12L, title = "evening task", completed = false, dueAt = eveningDue, createdEpochDay = todayEpoch),
            Task(id = 13L, title = "tomorrow task", completed = false, dueAt = tomorrowDue, createdEpochDay = todayEpoch)
        )

        val snap = buildTasksWidgetSnapshot(tasks, today, nowMidday, zone)
        assertEquals(2, snap.openCount)
        assertEquals(1, snap.doneCount)
        assertEquals(3, snap.items.size)
        assertFalse(snap.items[0].completed)
        assertFalse(snap.items[1].completed)
        assertTrue(snap.items[2].completed)

        val overdueRow = snap.items.first { it.id == 11L }
        assertTrue(overdueRow.isOverdue)
        assertTrue(overdueRow.meta.startsWith("Overdue"))

        val eveningRow = snap.items.first { it.id == 12L }
        assertFalse(eveningRow.isOverdue)
        assertTrue(eveningRow.meta.startsWith("Due"))

        val doneRow = snap.items.first { it.id == 10L }
        assertFalse(doneRow.isOverdue)
    }

    @Test
    fun quotePickerIsDeterministicRespectsOverrideAndShufflesToDifferentQuote() {
        val quotes = MindsetCatalog.quotes
        val dailyA = pickWidgetQuote(quotes, today, overrideQuoteId = null)
        val dailyB = pickWidgetQuote(quotes, today, overrideQuoteId = null)
        assertEquals(dailyA.quoteId, dailyB.quoteId)
        assertTrue(dailyA.quoteText.startsWith("“"))
        assertTrue(dailyA.quoteText.endsWith("”"))
        assertTrue(dailyA.eyebrow.startsWith("DAILY MINDSET"))

        val other = quotes.first { it.id != dailyA.quoteId }
        val overridden = pickWidgetQuote(quotes, today, overrideQuoteId = other.id)
        assertEquals(other.id, overridden.quoteId)

        // Unknown override gracefully falls back to daily quote.
        val fallback = pickWidgetQuote(quotes, today, overrideQuoteId = "nonexistent_id")
        assertEquals(dailyA.quoteId, fallback.quoteId)

        val shuffled = nextShuffledQuoteId(quotes, dailyA.quoteId, Random(42))
        assertNotNull(shuffled)
        assertNotEquals(dailyA.quoteId, shuffled)
        assertNull(nextShuffledQuoteId(emptyList(), "any"))
    }

    @Test
    fun themeStyleMapsAllColorThemesAndFallsBackToViolet() {
        GlassColorTheme.entries.forEach { theme ->
            val style = resolveWidgetThemeStyle(theme.id)
            assertEquals(theme.id, style.themeId)
        }
        assertEquals(GlassColorTheme.VIOLET.id, resolveWidgetThemeStyle("unknown").themeId)
        assertEquals(GlassColorTheme.VIOLET.id, resolveWidgetThemeStyle(null).themeId)
    }

    @Test
    fun widgetDestinationsRoundTripCleanly() {
        WidgetDestination.entries.forEach { dest ->
            assertEquals(dest, WidgetDestination.fromKey(dest.routeKey))
        }
        assertNull(WidgetDestination.fromKey("invalid"))
        assertNull(WidgetDestination.fromKey(null))
    }
}
