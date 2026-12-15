package online.eventeu.app.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguagesTest {
    @Test fun englishIsTheFirstRealUiLanguage() {
        assertEquals("", Languages.UI.first())
        assertEquals("en", Languages.UI[1])
    }

    @Test fun requiredLanguagesAreOfferedForUiAndContent() {
        for (code in listOf("en", "de", "fr", "es", "it", "fa", "ar", "ru", "zh", "hi")) {
            assertTrue(code, code in Languages.UI)
            assertTrue(code, code in Languages.CONTENT)
        }
    }

    @Test fun contentChoicesMergeServerListWithoutDuplicates() {
        val choices = Languages.contentChoices(listOf("EN", "xx", "fa"))
        assertTrue("xx" in choices)
        assertEquals(choices.size, choices.toSet().size)
        assertTrue(Languages.CONTENT.all { it in choices })
    }

    @Test fun contentCodesPassServerValidation() {
        val re = Regex("^[a-z]{2,3}$")
        assertTrue(Languages.CONTENT.all { re.matches(it) })
    }

    @Test fun nativeNames() {
        assertEquals("Deutsch", Languages.nativeName("de"))
        assertEquals("English", Languages.nativeName("en"))
    }
}
