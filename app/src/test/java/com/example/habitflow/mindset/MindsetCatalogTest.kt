package com.example.habitflow.mindset

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

class MindsetCatalogTest {
    @Test
    fun catalogHasExpectedCountsAndUniqueIds() {
        assertEquals(119, MindsetCatalog.quotes.size)
        assertEquals(58, MindsetCatalog.principles.size)
        assertEquals(4, MindsetCatalog.laws.size)
        assertEquals(65, MindsetCatalog.reminders.size)
        assertEquals(67, MindsetCatalog.challenges.size)
        assertEquals(69, MindsetCatalog.examples.size)
        assertEquals(39, MindsetCatalog.reflections.size)
        assertEquals(23, MindsetCatalog.atomicChapters.size)
        assertEquals(20, MindsetCatalog.companionBooks.size)

        val ids = MindsetCatalog.searchIndex.map { it.id }
        assertEquals("All Mindset IDs must be globally unique", ids.size, ids.distinct().size)
        ids.forEach { id ->
            assertNotNull("findById must resolve $id", MindsetCatalog.findById(id))
        }
    }

    @Test
    fun originalRemindersAreMarkedDistinctlyFromBookExcerpts() {
        val originals = MindsetCatalog.quotes.filter { it.isOriginalReminder }
        assertEquals(45, originals.size)
        assertTrue(originals.all { it.source.origin == SourceOrigin.PEBBLESHIFT_ORIGINAL })

        val bookQuotes = MindsetCatalog.quotes.filterNot { it.isOriginalReminder }
        assertEquals(74, bookQuotes.size)
        assertTrue(bookQuotes.none { it.source.origin == SourceOrigin.PEBBLESHIFT_ORIGINAL })
    }

    @Test
    fun quoteOfTheDayIsDeterministicPerDateAndVariesWithoutAdjacentRepeats() {
        val quotes = MindsetCatalog.quotes
        val start = LocalDate.of(2026, 12, 8)
        assertEquals(
            MindsetDailyEngine.quoteOfTheDay(start, quotes),
            MindsetDailyEngine.quoteOfTheDay(start, quotes)
        )

        val alignedEpoch = Math.floorDiv(start.toEpochDay(), quotes.size.toLong()) * quotes.size.toLong()
        val alignedStart = LocalDate.ofEpochDay(alignedEpoch)
        val seenInFirstCycle = mutableSetOf<String>()
        var previousId: String? = null
        for (dayOffset in 0 until quotes.size) {
            val date = alignedStart.plusDays(dayOffset.toLong())
            val picked = MindsetDailyEngine.quoteOfTheDay(date, quotes)
            assertNotEquals("Quote should not repeat on consecutive day $date", previousId, picked.id)
            seenInFirstCycle.add(picked.id)
            previousId = picked.id
        }
        assertEquals("Every quote in catalog should appear once per aligned cycle", quotes.size, seenInFirstCycle.size)

        val nextCycleStart = alignedStart.plusDays(quotes.size.toLong())
        val nextDayPicked = MindsetDailyEngine.quoteOfTheDay(nextCycleStart, quotes)
        assertNotEquals("Cycle boundary must not repeat yesterday's quote", previousId, nextDayPicked.id)

        val smallPool = listOf("A", "B", "C")
        var prevSmall: String? = null
        for (offset in 0 until 200) {
            val pick = MindsetDailyEngine.pickForDate(start.plusDays(offset.toLong()), smallPool)
            assertNotEquals("Small pool must never repeat adjacent day at offset $offset", prevSmall, pick)
            prevSmall = pick
        }
    }

    @Test
    fun challengeOfTheDayAndSingleItemFallbackWorkSafely() {
        val challenges = MindsetCatalog.challenges
        val day = LocalDate.of(2026, 12, 8)
        val first = MindsetDailyEngine.challengeOfTheDay(day, challenges)
        val second = MindsetDailyEngine.challengeOfTheDay(day.plusDays(1), challenges)
        assertEquals(first, MindsetDailyEngine.challengeOfTheDay(day, challenges))
        assertNotEquals(first.id, second.id)

        val single = listOf(challenges.first())
        assertEquals(challenges.first(), MindsetDailyEngine.pickForDate(day, single))
    }

    @Test
    fun randomOtherQuoteSkipsCurrentQuote() {
        val quotes = MindsetCatalog.quotes
        val current = quotes.first().id
        val rng = Random(42)
        repeat(20) {
            val next = MindsetDailyEngine.randomOtherQuote(current, quotes, rng)
            assertNotEquals(current, next.id)
        }
    }

    @Test
    fun contextualReminderAdaptsToHabitsStreakAndTime() {
        val reminders = MindsetCatalog.reminders
        val mondayMorning = LocalDateTime.of(2026, 12, 7, 8, 30)
        val mondayEvening = LocalDateTime.of(2026, 12, 7, 20, 0)
        val sundayAfternoon = LocalDateTime.of(2026, 12, 13, 15, 0)

        val emptyHabitCue = MindsetDailyEngine.contextualReminder(mondayMorning, 0, true, reminders)
        assertEquals(ReminderSituation.PROCRASTINATION, emptyHabitCue.situation)

        val comebackCue = MindsetDailyEngine.contextualReminder(mondayMorning, 2, false, reminders)
        assertEquals(ReminderSituation.COMEBACK, comebackCue.situation)

        val morningCue = MindsetDailyEngine.contextualReminder(mondayMorning, 2, true, reminders)
        assertEquals(ReminderSituation.MORNING, morningCue.situation)

        val eveningCue = MindsetDailyEngine.contextualReminder(mondayEvening, 2, true, reminders)
        assertEquals(ReminderSituation.EVENING, eveningCue.situation)

        val sundayCue = MindsetDailyEngine.contextualReminder(sundayAfternoon, 2, true, reminders)
        assertEquals(ReminderSituation.WEEKLY, sundayCue.situation)
    }

    @Test
    fun searchMatchesMultiWordQueriesAcrossCategories() {
        val stacking = MindsetCatalog.search("habit stacking")
        assertTrue(stacking.isNotEmpty())
        assertTrue(stacking.any { it.id == "p_09" || it.id == "q_11" })

        val deepWork = MindsetCatalog.search("deep work newport")
        assertTrue(deepWork.isNotEmpty())
        assertTrue(deepWork.any { it.tab == MindsetTab.LIBRARY || it.tab == MindsetTab.TIPS })

        assertFalse(MindsetCatalog.search("   ").isNotEmpty())
        assertEquals(
            MindsetCatalog.search("habit stacking"),
            MindsetCatalog.search("  HABIT   Stacking  ")
        )
    }

    @Test
    fun bookmarkedEntriesHandlesEmptyAndResolvesSavedItems() {
        assertTrue(MindsetCatalog.bookmarkedEntries(emptySet()).isEmpty())
        val saved = MindsetCatalog.bookmarkedEntries(setOf("q_01", "re_06", "nonexistent_id"))
        assertEquals(2, saved.size)
        assertTrue(saved.any { it.id == "q_01" })
        assertTrue(saved.any { it.id == "re_06" })
    }

    @Test
    fun quickToolsAndReflectionExportFieldKeysAreValid() {
        val quickToolIds = listOf("re_06", "re_04", "re_03", "re_01", "re_07", "re_17")
        quickToolIds.forEach { id ->
            val selection = MindsetCatalog.findById(id)
            assertTrue("Quick tool $id must resolve to Reflection", selection is MindsetSelection.Reflection)
        }

        MindsetCatalog.reflections.filter { it.supportsIdentityMottoExport }.forEach { ex ->
            val keys = ex.fields.map { it.key }.toSet()
            assertTrue(
                "Identity motto export exercise ${ex.id} must define 'identity' or 'next_identity'",
                "identity" in keys || "next_identity" in keys
            )
        }

        MindsetCatalog.reflections.filter { it.supportsTaskExport }.forEach { ex ->
            assertTrue("Task export exercise ${ex.id} must define at least one field", ex.fields.isNotEmpty())
        }
    }
}
