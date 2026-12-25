package online.eventeu.app.ui.publish

import online.eventeu.app.data.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class NewDraftTest {
    @Test
    fun `a new draft starts at the place the user browses`() {
        val d = Draft.new(AppSettings(country = "CY", countryName = "Cyprus", cityId = "c1", cityName = "Nicosia"), "fa")
        assertEquals(listOf("CY", "Cyprus", "c1", "Nicosia", "fa"), listOf(d.countryCode, d.countryName, d.cityId, d.cityName, d.languageCode))
    }

    @Test
    fun `browsing all countries leaves the country to be chosen`() {
        val d = Draft.new(AppSettings(country = AppSettings.ALL_COUNTRIES, countryName = "All"), "en")
        assertEquals("", d.countryCode)
        assertEquals("", d.countryName)
        val errors = DraftValidator.validate(d, Step.PLACE, java.time.Instant.now(), 365, listOf(7))
        assertEquals(DraftError.REQUIRED, errors["country_code"])
    }
}
