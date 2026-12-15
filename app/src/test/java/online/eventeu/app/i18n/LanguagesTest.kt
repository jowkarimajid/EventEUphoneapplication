package online.eventeu.app.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LanguagesTest {
    @Test fun englishIsTheFirstRealUiLanguage() {
        assertEquals("", Languages.UI.first())
        assertEquals("en", Languages.UI[1])
    }

    @Test fun allRequestedLanguagesAreInThePicker() {
        val requested = listOf(
            "en", "fa", "ar", "tr", "es", "fr", "it", "de", "pt", "ru", "hi", "ur",
            "ja", "ko", "zh", "id", "ms", "fil", "vi", "th", "bn", "ta", "te", "kn", "mr", "gu", "pa", "he", "ka",
            "el", "uk", "be", "pl", "nl", "sv", "da", "no", "fi", "is", "ro", "cs", "sk", "sl", "hu", "bg", "hr",
            "mk", "sq", "lt", "lv", "et", "ca", "gl", "ga", "cy", "mt",
            "sw", "af", "ht",
        )
        assertEquals(59, requested.size)
        for (code in requested) {
            assertTrue(code, code in Languages.UI)
            assertTrue(code, code in Languages.CONTENT)
        }
        assertEquals(59, Languages.NATIVE_NAMES.size)
    }

    @Test fun nativeNamesAreTheOnesSpeakersUse() {
        assertEquals("Deutsch", Languages.nativeName("de"))
        assertEquals("فارسی", Languages.nativeName("fa"))
        assertEquals("Kreyòl ayisyen", Languages.nativeName("ht"))
        assertEquals("עברית", Languages.nativeName("iw")) // legacy Android code
    }

    @Test fun legacyCodesAreNormalized() {
        assertEquals("he", Languages.normalize("iw"))
        assertEquals("id", Languages.normalize("in"))
        assertEquals("no", Languages.normalize("nb"))
        assertEquals("fil", Languages.normalize("tl"))
        assertEquals("tl", Languages.mlKitCode("fil"))
        assertEquals("he", Languages.mlKitCode("iw"))
    }

    @Test fun contentChoicesMergeServerListWithoutDuplicates() {
        val choices = Languages.contentChoices(listOf("EN", "xx", "fa", "nb"))
        assertTrue("xx" in choices)
        assertEquals(choices.size, choices.toSet().size)
        assertTrue(Languages.CONTENT.all { it in choices })
    }

    @Test fun contentCodesPassServerValidation() {
        val re = Regex("^[a-z]{2,3}$")
        assertTrue(Languages.CONTENT.all { re.matches(it) })
    }

    /** Every language marked as translated has a strings.xml (tests run in the app module). */
    @Test fun translatedUiLanguagesHaveResources() {
        for (code in Languages.TRANSLATED_UI - "en") {
            assertTrue(code, File("src/main/res/values-$code/strings.xml").isFile)
        }
    }
}
