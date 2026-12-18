package online.eventeu.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorThemeTest {
    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return (maxOf(la, lb) / minOf(la, lb)).toDouble()
    }

    @Test
    fun everyThemeMeetsWcagAaForText() {
        for (theme in ColorTheme.entries) for (dark in listOf(false, true)) {
            val s = colorSchemeFor(theme, dark)
            val pairs = mapOf(
                "onPrimary/primary" to (s.onPrimary to s.primary),
                "onBackground/background" to (s.onBackground to s.background),
                "onSurface/surface" to (s.onSurface to s.surface),
                "primary/background" to (s.primary to s.background),
                "primary/surface" to (s.primary to s.surface),
                "onSurfaceVariant/surface" to (s.onSurfaceVariant to s.surface),
                "onSurfaceVariant/surfaceVariant" to (s.onSurfaceVariant to s.surfaceVariant),
                "onPrimaryContainer/primaryContainer" to (s.onPrimaryContainer to s.primaryContainer),
                "onSecondaryContainer/secondaryContainer" to (s.onSecondaryContainer to s.secondaryContainer),
                "onTertiaryContainer/tertiaryContainer" to (s.onTertiaryContainer to s.tertiaryContainer),
                "onSurface/surfaceContainer" to (s.onSurface to s.surfaceContainer),
            )
            for ((name, pair) in pairs) {
                val ratio = contrast(pair.first, pair.second)
                assertTrue("$theme dark=$dark $name is $ratio", ratio >= 4.5)
            }
        }
    }

    @Test
    fun legacyStoredIdsRemainBackwardCompatible() {
        assertEquals(ColorTheme.TEAL, ColorTheme.fromId("teal"))
        assertEquals(ColorTheme.OCEAN, ColorTheme.fromId("ocean"))
        assertEquals(ColorTheme.VIOLET, ColorTheme.fromId("violet"))
        assertEquals(ColorTheme.SUNSET, ColorTheme.fromId("sunset"))
        assertEquals(ColorTheme.BERRY, ColorTheme.fromId("berry"))
    }

    @Test
    fun newDesignNamesResolveToTheSamePersistedThemeIds() {
        assertEquals(ColorTheme.TEAL, ColorTheme.fromId("obsidian_gold"))
        assertEquals(ColorTheme.OCEAN, ColorTheme.fromId("midnight_electric"))
        assertEquals(ColorTheme.VIOLET, ColorTheme.fromId("ivory_forest"))
        assertEquals(ColorTheme.SUNSET, ColorTheme.fromId("sunset_pop"))
        assertEquals(ColorTheme.BERRY, ColorTheme.fromId("emerald_prestige"))
    }

    @Test
    fun brightnessModeSystemFollowsTheDeviceAndExplicitModesOverrideIt() {
        assertTrue(DarkMode.SYSTEM.isDark(systemDark = true))
        org.junit.Assert.assertFalse(DarkMode.SYSTEM.isDark(systemDark = false))
        assertTrue(DarkMode.DARK.isDark(systemDark = false))
        org.junit.Assert.assertFalse(DarkMode.LIGHT.isDark(systemDark = true))
    }

    @Test
    fun unknownIdsFallBackToDefaults() {
        assertEquals(ColorTheme.TEAL, ColorTheme.fromId(null))
        assertEquals(ColorTheme.TEAL, ColorTheme.fromId("neon"))
        assertEquals(DarkMode.SYSTEM, DarkMode.fromId(null))
        assertEquals(DarkMode.DARK, DarkMode.fromId("dark"))
    }

    @Test
    fun allFivePalettesHaveTheApprovedNames() {
        assertEquals(
            listOf("Obsidian Gold", "Midnight Electric", "Ivory & Forest", "Sunset Pop", "Emerald Prestige"),
            ColorTheme.entries.map { it.displayName },
        )
    }
}
