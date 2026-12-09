package com.example.habitflow.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitIconCatalogTest {
    @Test
    fun catalogEntriesHaveUniqueIdsAndValidCategories() {
        val ids = HabitIconCatalog.all.map { it.id }
        assertEquals(ids.distinct().size, ids.size)
        assertTrue(HabitIconCatalog.all.size >= 150)

        val validCategories = HabitIconCatalog.categories.toSet()
        HabitIconCatalog.all.forEach { entry ->
            assertTrue("Blank id", entry.id.isNotBlank())
            assertTrue("Blank label for ${entry.id}", entry.label.isNotBlank())
            assertTrue("Unknown category ${entry.category} for ${entry.id}", entry.category in validCategories)
            assertTrue("Blank fallbackEmoji for ${entry.id}", entry.fallbackEmoji.isNotBlank())
            assertFalse("Fallback emoji must not be token for ${entry.id}", isGlassIconToken(entry.fallbackEmoji))
        }
    }

    @Test
    fun resolvesTokensLegacyEmojisAndDefaultsSafely() {
        assertEquals("book", HabitIconCatalog.resolveIconId(glassIconToken("book")))
        assertEquals("eco", HabitIconCatalog.resolveIconId(""))
        assertEquals("eco", HabitIconCatalog.resolveIconId(null))
        assertEquals("eco", HabitIconCatalog.resolveIconId("icon:does_not_exist"))

        // Legacy emojis with and without variation selectors map cleanly.
        assertEquals("workout", HabitIconCatalog.resolveIconId("🏋️"))
        assertEquals("workout", HabitIconCatalog.resolveIconId("🏋"))
        assertEquals("book", HabitIconCatalog.resolveIconId("📖"))
        assertEquals("water", HabitIconCatalog.resolveIconId("💧"))
        assertEquals("eco", HabitIconCatalog.resolveIconId("🌱"))

        // Unmapped custom Unicode emoji returns null so callers can preserve it.
        assertNull(HabitIconCatalog.resolveIconId("🪕"))
    }

    @Test
    fun fallbackEmojiNeverLeaksRawIconTokens() {
        HabitIconCatalog.all.forEach { entry ->
            val fallback = HabitIconCatalog.fallbackEmoji(glassIconToken(entry.id))
            assertFalse(fallback.startsWith(GLASS_ICON_PREFIX))
            assertTrue(fallback.isNotBlank())
        }
        assertEquals("🌱", HabitIconCatalog.fallbackEmoji("icon:nonexistent"))
        assertEquals("🌱", HabitIconCatalog.fallbackEmoji(""))
        assertEquals("🪕", HabitIconCatalog.fallbackEmoji("🪕"))
    }

    @Test
    fun searchFiltersByCategoryAndKeywordsCaseInsensitively() {
        val gymHits = HabitIconCatalog.search("GYM")
        assertTrue(gymHits.any { it.id == "workout" })

        val readStudyHits = HabitIconCatalog.search("pdf", category = "Study")
        assertTrue(readStudyHits.any { it.id == "book" })
        assertTrue(readStudyHits.all { it.category == "Study" })

        val fitnessAll = HabitIconCatalog.search("", category = "Fitness")
        assertTrue(fitnessAll.isNotEmpty())
        assertTrue(fitnessAll.all { it.category == "Fitness" })

        assertTrue(HabitIconCatalog.search("zzzz_no_match").isEmpty())
    }

    @Test
    fun defaultEntryExists() {
        assertNotNull(HabitIconCatalog.findById(DEFAULT_HABIT_ICON_ID))
    }
}
