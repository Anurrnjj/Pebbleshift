package com.example.habitflow.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconManagerTest {
    @Test
    fun everyThemeHasUniqueAliasIconAndColor() {
        val aliases = GlassColorTheme.entries.map { AppIconManager.aliasClassFor(it) }
        val icons = GlassColorTheme.entries.map { AppIconManager.iconResFor(it) }
        val colors = GlassColorTheme.entries.map { AppIconManager.accentArgbFor(it) }

        assertEquals(GlassColorTheme.entries.size, aliases.distinct().size)
        assertEquals(GlassColorTheme.entries.size, icons.distinct().size)
        assertEquals(GlassColorTheme.entries.size, colors.distinct().size)
        assertTrue(aliases.all { it.startsWith("com.example.habitflow.Launcher") })
    }

    @Test
    fun resolveTargetThemeRespectsToggleAndFallback() {
        assertEquals(GlassColorTheme.BLUE, AppIconManager.resolveTargetTheme(true, "blue"))
        assertEquals(GlassColorTheme.VIOLET, AppIconManager.resolveTargetTheme(true, "violet"))
        assertEquals(GlassColorTheme.VIOLET, AppIconManager.resolveTargetTheme(true, "unknown"))
        assertEquals(GlassColorTheme.VIOLET, AppIconManager.resolveTargetTheme(false, "blue"))
        assertNotEquals(
            AppIconManager.accentArgbFor(GlassColorTheme.RED),
            AppIconManager.accentArgbFor(GlassColorTheme.EMERALD)
        )
    }
}
