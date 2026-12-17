package online.eventeu.app.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LanguageOptionTest {
    @Test
    fun pickerContainsExactlyThe59DesignLanguages() {
        assertEquals(59, SUPPORTED_LANGUAGES.size)
    }

    @Test
    fun languagesAreSortedAlphabeticallyByEnglishName() {
        assertEquals(
            SUPPORTED_LANGUAGES.sortedBy { it.name.lowercase(Locale.ROOT) },
            SUPPORTED_LANGUAGES,
        )
    }

    @Test
    fun localeTagsAreUnique() {
        assertEquals(59, SUPPORTED_LANGUAGES.map { it.localeTag.lowercase(Locale.ROOT) }.toSet().size)
    }

    @Test
    fun rightToLeftLanguagesMatchTheDesign() {
        val rtl = SUPPORTED_LANGUAGES.filter { it.dir == LayoutDir.RTL }.map { it.localeTag }.toSet()
        assertEquals(setOf("ar", "he", "fa", "ur"), rtl)
        assertTrue(SUPPORTED_LANGUAGES.filter { it.useRtlFont }.all { it.dir == LayoutDir.RTL })
    }

    @Test
    fun simplifiedAndTraditionalChineseUseDistinctLocaleTags() {
        assertTrue(SUPPORTED_LANGUAGES.any { it.name == "Chinese (Simplified)" && it.localeTag == "zh-CN" })
        assertTrue(SUPPORTED_LANGUAGES.any { it.name == "Chinese (Traditional)" && it.localeTag == "zh-TW" })
    }

    @Test
    fun systemDefaultIsSeparateFromThe59LanguageOptions() {
        assertEquals("", SYSTEM_DEFAULT_LANGUAGE.localeTag)
        assertEquals(60, ALL_LANGUAGE_OPTIONS.size)
        assertEquals(SYSTEM_DEFAULT_LANGUAGE, ALL_LANGUAGE_OPTIONS.first())
    }
}
