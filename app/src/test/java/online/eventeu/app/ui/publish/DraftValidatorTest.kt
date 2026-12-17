package online.eventeu.app.ui.publish

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class DraftValidatorTest {
    private val now: Instant = Instant.parse("2026-12-15T12:00:00Z")
    private val choices = listOf(7, 14, 30, 60, 90, 180, 365)

    private val valid = Draft(
        listingType = "event", categoryId = "music_concerts", title = "Jazz night", description = "An evening of live jazz.",
        hasDates = true, startDate = LocalDate.of(2027, 1, 10), startTime = LocalTime.of(19, 0),
        endDate = LocalDate.of(2027, 1, 10), endTime = LocalTime.of(22, 0), timezone = "Europe/Nicosia",
        countryCode = "CY", cityId = "c1", languageCode = "en",
    )

    private fun errors(d: Draft) = DraftValidator.validate(d, null, now, 365, choices)

    @Test
    fun `a complete draft is valid`() = assertTrue(errors(valid).isEmpty())

    @Test
    fun `events more than 365 days ahead are rejected`() {
        val d = valid.copy(startDate = LocalDate.of(2028, 1, 1), endDate = LocalDate.of(2028, 1, 1))
        assertEquals(DraftError.TOO_FAR_AHEAD, errors(d)["start_at"])
    }

    @Test
    fun `new events in the past are rejected`() {
        val d = valid.copy(startDate = LocalDate.of(2026, 12, 1), endDate = LocalDate.of(2026, 12, 1))
        assertEquals(DraftError.START_IN_PAST, errors(d)["start_at"])
    }

    @Test
    fun `end must be after start`() {
        val d = valid.copy(endTime = LocalTime.of(18, 0))
        assertEquals(DraftError.END_BEFORE_START, errors(d)["end_at"])
    }

    @Test
    fun `undated listings need an approved expiry period`() {
        val d = valid.copy(hasDates = false, expiryDays = 45)
        assertEquals(DraftError.EXPIRY_REQUIRED, errors(d)["expiry_days"])
        assertTrue(errors(d.copy(expiryDays = 30)).isEmpty())
    }

    @Test
    fun `other category requires custom text`() {
        val d = valid.copy(categoryIsOther = true)
        assertEquals(DraftError.REQUIRED, errors(d)["custom_subcategory_name"])
    }

    @Test
    fun `city is required unless online`() {
        assertEquals(DraftError.REQUIRED, errors(valid.copy(cityId = ""))["city_id"])
        assertNull(errors(valid.copy(cityId = "", attendanceType = "online"))["city_id"])
    }

    @Test
    fun `links must be web URLs`() {
        assertEquals(DraftError.INVALID_URL, errors(valid.copy(ticketUrl = "javascript:alert(1)"))["ticket_url"])
        assertTrue(errors(valid.copy(ticketUrl = "https://tickets.example.com/x")).isEmpty())
    }

    @Test
    fun `validation can be limited to one step`() {
        val d = valid.copy(title = "", countryCode = "")
        val textErrors = DraftValidator.validate(d, Step.TEXT, now, 365, choices)
        assertEquals(setOf("title"), textErrors.keys)
    }

    @Test
    fun `input uses UTC instants and keeps the IANA zone`() {
        val input = valid.toInput()
        assertEquals("2027-01-10T17:00:00Z", input.startAt) // 19:00 in Nicosia (UTC+2)
        assertEquals("Europe/Nicosia", input.timezone)
        assertNull(input.expiryDays)
        assertNull(input.cityId?.takeIf { it.isBlank() })
    }

    @Test
    fun `summer time is handled`() {
        val d = valid.copy(startDate = LocalDate.of(2027, 7, 1), endDate = LocalDate.of(2027, 7, 1))
        assertEquals("2027-07-01T16:00:00Z", d.toInput().startAt) // UTC+3 in summer
    }

    @Test
    fun `door time is converted using the event timezone`() {
        val d = valid.copy(doorTime = LocalTime.of(18, 30))
        assertEquals("2027-01-10T16:30:00Z", d.toInput().doorTime)
    }

    @Test
    fun `minimum age is limited to zero through 120`() {
        assertTrue(errors(valid.copy(minimumAge = "18")).isEmpty())
        assertEquals(DraftError.INVALID_AGE, errors(valid.copy(minimumAge = "121"))["minimum_age"])
        assertEquals(DraftError.INVALID_AGE, errors(valid.copy(minimumAge = "adult"))["minimum_age"])
    }

    @Test
    fun `remote poster URL must use HTTP or HTTPS`() {
        assertEquals(DraftError.INVALID_URL, errors(valid.copy(remoteImageUrl = "javascript:alert(1)"))["remote_image_url"])
        assertTrue(errors(valid.copy(remoteImageUrl = "https://images.example.com/poster.jpg")).isEmpty())
    }

    @Test
    fun `event details payload is explicitly marked complete and format errors return to details step`() {
        assertTrue(valid.toInput().eventDetailsPresent)
        assertEquals(Step.DETAILS, DraftValidator.stepOf("event_format"))
    }

    @Test
    fun `tags are normalised and limited to ten`() {
        val d = valid.copy(tags = "Jazz, #live , jazz, a,b,c,d,e,f,g,h,i")
        val tags = d.tagList()
        assertEquals("jazz", tags.first())
        assertEquals(10, tags.size)
    }

    @Test
    fun `tags preserve spaces within each comma separated tag`() {
        assertEquals(listOf("chamber music", "live performance"), Draft(tags = "Chamber Music, #Live Performance").tagList())
    }

    @Test
    fun `server field names map to steps`() {
        assertEquals(Step.DATE, DraftValidator.stepOf("start_at"))
        assertEquals(Step.PLACE, DraftValidator.stepOf("city_id"))
        assertEquals(Step.PREVIEW, DraftValidator.stepOf("something_else"))
    }
}
