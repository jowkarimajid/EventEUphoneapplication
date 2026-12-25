package online.eventeu.app.data.db

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class LocalQueryTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private fun at(s: String): Instant = LocalDateTime.parse(s).atZone(zone).toInstant()
    private fun ms(s: String) = at(s).toEpochMilli()

    @Test
    fun `weekend on a Wednesday runs Friday evening to Monday`() {
        val (from, to) = DateWindow.WEEKEND.range(at("2026-12-16T10:00"), zone)
        assertEquals(ms("2026-12-18T18:00"), from)
        assertEquals(ms("2026-12-21T00:00"), to)
    }

    @Test
    fun `weekend on a Saturday starts now`() {
        val now = at("2026-12-19T15:30")
        val (from, to) = DateWindow.WEEKEND.range(now, zone)
        assertEquals(now.toEpochMilli(), from)
        assertEquals(ms("2026-12-21T00:00"), to)
    }

    @Test
    fun `today ends at local midnight across a DST change`() {
        // 2027-03-28 is the spring-forward day in Berlin (23 hours long).
        val (_, to) = DateWindow.TODAY.range(at("2027-03-28T09:00"), zone)
        assertEquals(ms("2027-03-29T00:00"), to)
    }

    @Test
    fun `filter builds parameterised SQL and escapes LIKE wildcards`() {
        val q = DiscoverFilter(
            country = "CY",
            admissionType = "paid",
            attendanceType = "in_person",
            languageCode = "de",
            text = "50%_off",
        ).toSql(at("2026-12-16T10:00"), zone)
        val sql = q.sql
        assertTrue(sql.contains("countryCode = ?"))
        assertTrue(sql.contains("admissionType = ?"))
        assertTrue(sql.contains("attendanceType = ?"))
        assertTrue(sql.contains("languageCode = ?"))
        assertTrue(sql.contains("ESCAPE"))
        assertFalse(sql.contains("50%_off"))
        assertEquals(2 + 1 + 3 + 1 + 2, q.argCount) // now x2, scope + three filters, one word, today for the order
    }

    @Test
    fun `month filter matches the backend one month window`() {
        val (_, to) = DateWindow.MONTH.range(at("2026-12-17T15:00"), zone)
        assertEquals(ms("2027-01-17T00:00"), to)
    }

    @Test
    fun `tomorrow filter uses local midnight boundaries`() {
        val (from, to) = DateWindow.TOMORROW.range(at("2026-12-17T15:00"), zone)
        assertEquals(ms("2026-12-18T00:00"), from)
        assertEquals(ms("2026-12-19T00:00"), to)
    }

    @Test
    fun `this month, season and year run from now to the end of the period`() {
        fun end(window: DateWindow, now: String): Long {
            val (from, to) = window.range(at(now), zone)
            assertEquals(ms(now), from)
            return to
        }
        assertEquals(ms("2027-01-01T00:00"), end(DateWindow.THIS_MONTH, "2026-12-31T15:00"))
        assertEquals(ms("2027-01-01T00:00"), end(DateWindow.THIS_YEAR, "2026-12-31T15:00"))
        // Winter runs over the turn of the year.
        assertEquals(ms("2027-03-01T00:00"), end(DateWindow.THIS_SEASON, "2026-12-31T15:00"))
        assertEquals(ms("2027-03-01T00:00"), end(DateWindow.THIS_SEASON, "2027-02-28T15:00"))
        assertEquals(ms("2027-06-01T00:00"), end(DateWindow.THIS_SEASON, "2027-03-01T15:00"))
        assertEquals(ms("2027-12-01T00:00"), end(DateWindow.THIS_SEASON, "2027-11-30T15:00"))
    }

    @Test
    fun `search ignores case, accents and special letters`() {
        assertEquals("kolner strasse", foldForSearch("Kölner Straße"))
        assertEquals("αθηνα οδοσ", foldForSearch("Αθήνα Οδός"))
        assertEquals("lodz", foldForSearch("Łódź"))
        assertEquals("istanbul", foldForSearch("İstanbul"))
        assertEquals("diyarbakir", foldForSearch("Diyarbakır"))
        assertEquals("софия", foldForSearch("СОФИЯ"))
        assertEquals(listOf("jazz", "wien"), searchWords("  Jazz   wien JAZZ "))
    }
}
