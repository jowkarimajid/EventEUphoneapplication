package online.eventeu.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import online.eventeu.app.R
import online.eventeu.app.data.api.CategoryDto
import online.eventeu.app.data.api.CountryDto
import android.text.format.DateFormat
import java.time.Instant
import java.time.chrono.IsoChronology
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@StringRes
fun listingTypeLabel(type: String): Int = when (type) {
    "event" -> R.string.type_event
    "announcement" -> R.string.type_announcement
    "gathering" -> R.string.type_gathering
    "call_for_participation" -> R.string.type_call_for_participation
    else -> R.string.type_event
}

@StringRes
fun admissionLabel(v: String): Int = when (v) {
    "free" -> R.string.admission_free
    "paid" -> R.string.admission_paid
    "donation" -> R.string.admission_donation
    "invitation_only" -> R.string.admission_invitation_only
    else -> R.string.admission_not_applicable
}

@StringRes
fun attendanceLabel(v: String): Int = when (v) {
    "in_person" -> R.string.attendance_in_person
    "online" -> R.string.attendance_online
    "hybrid" -> R.string.attendance_hybrid
    else -> R.string.attendance_not_applicable
}

@StringRes
fun reportReasonLabel(v: String): Int = when (v) {
    "fake_scam" -> R.string.reason_fake_scam
    "spam" -> R.string.reason_spam
    "inappropriate" -> R.string.reason_inappropriate
    "illegal" -> R.string.reason_illegal
    "privacy_violation" -> R.string.reason_privacy_violation
    "harassment" -> R.string.reason_harassment
    "misleading_link" -> R.string.reason_misleading_link
    else -> R.string.reason_other
}

@StringRes
fun changeTypeLabel(v: String): Int = when (v) {
    "date_change" -> R.string.change_date_change
    "time_change" -> R.string.change_time_change
    "venue_change" -> R.string.change_venue_change
    "address_correction" -> R.string.change_address_correction
    "cancelled" -> R.string.change_cancelled
    "no_longer_taking_place" -> R.string.change_no_longer_taking_place
    "other_detail" -> R.string.change_other_detail
    else -> R.string.change_new_information
}

@Composable
fun typeText(type: String) = stringResource(listingTypeLabel(type))

/** Localised name of a category in the UI language, falling back to the canonical English name. */
fun CategoryDto.localName(locale: Locale = Locale.getDefault()): String = translations[locale.language] ?: name

/** Symbol in the category strip, by the backend's fixed category ID (slugs and names can be edited). */
fun CategoryDto.symbol(): String = when (id) {
    "music_concerts" -> "♫"
    "art_exhibitions" -> "✦"
    "cinema_film_media" -> "▣"
    "theatre_performing_arts" -> "◈"
    "festivals_celebrations" -> "✺"
    else -> name.take(1).uppercase()
}

fun CountryDto.localName(locale: Locale = Locale.getDefault()): String = localizedNames[locale.language] ?: name

/**
 * Date formatting. Dates are always shown in the Gregorian calendar (user decision, 2026-12-16),
 * also in Persian, Arabic and every other UI language, so every formatter is pinned to
 * [IsoChronology]. Locale-specific digits and month names are kept.
 */
object Dates {
    private fun zoneOf(tz: String): ZoneId = runCatching { ZoneId.of(tz) }.getOrDefault(ZoneId.systemDefault())

    private fun DateTimeFormatter.gregorian(locale: Locale): DateTimeFormatter =
        withLocale(locale).withChronology(IsoChronology.INSTANCE)

    private fun dateFmt(locale: Locale) = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).gregorian(locale)
    private fun timeFmt(locale: Locale) = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).gregorian(locale)

    /** Short weekday + day + month, such as "Fri, 18 Dec" or "جمعه ۱۸ دسامبر". */
    private fun shortDayFmt(locale: Locale): DateTimeFormatter {
        val pattern = runCatching { DateFormat.getBestDateTimePattern(locale, "EEEdMMM") }.getOrDefault("EEE d MMM")
        return DateTimeFormatter.ofPattern(pattern).gregorian(locale)
    }

    /**
     * Formats an event's date range in the event's own time zone (spec §5.7), using the UI
     * locale. If the viewer is in a different zone, the zone ID is appended to avoid ambiguity.
     */
    fun range(startMs: Long?, endMs: Long?, tz: String, locale: Locale = Locale.getDefault()): String? {
        if (startMs == null) return null
        val zone = zoneOf(tz)
        val start = Instant.ofEpochMilli(startMs).atZone(zone)
        val dateFmt = dateFmt(locale)
        val timeFmt = timeFmt(locale)
        val sb = StringBuilder(start.format(dateFmt)).append(", ").append(start.format(timeFmt))
        if (endMs != null) {
            val end = Instant.ofEpochMilli(endMs).atZone(zone)
            sb.append(" – ")
            if (end.toLocalDate() != start.toLocalDate()) sb.append(end.format(dateFmt)).append(", ")
            sb.append(end.format(timeFmt))
        }
        if (zone.rules.getOffset(start.toInstant()) != ZoneId.systemDefault().rules.getOffset(start.toInstant())) {
            sb.append(" (").append(zone.id).append(")")
        }
        return sb.toString()
    }

    /** Compact date for cards: "Fri, 18 Dec · 21:00" (or "Fri, 18 Dec – Sun, 20 Dec" for multi-day events). */
    fun short(startMs: Long?, endMs: Long?, tz: String, locale: Locale = Locale.getDefault()): String? {
        if (startMs == null) return null
        val zone = zoneOf(tz)
        val start = Instant.ofEpochMilli(startMs).atZone(zone)
        val dayFmt = shortDayFmt(locale)
        val end = endMs?.let { Instant.ofEpochMilli(it).atZone(zone) }
        return if (end != null && end.toLocalDate() != start.toLocalDate()) {
            start.format(dayFmt) + " – " + end.format(dayFmt)
        } else {
            start.format(dayFmt) + " · " + start.format(timeFmt(locale))
        }
    }

    /** True when the event runs today in its own time zone (start day up to end day). */
    fun isToday(startMs: Long?, endMs: Long?, tz: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (startMs == null) return false
        val zone = zoneOf(tz)
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val startDay = Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate()
        val endDay = endMs?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } ?: startDay
        return !today.isBefore(startDay) && !today.isAfter(endDay)
    }

    /** "Europe/Paris (UTC+01:00)" for the detail screen. */
    fun zoneLabel(startMs: Long?, tz: String): String {
        val zone = zoneOf(tz)
        val offset = zone.rules.getOffset(Instant.ofEpochMilli(startMs ?: System.currentTimeMillis()))
        val o = if (offset.totalSeconds == 0) "UTC" else "UTC" + offset.id
        return zone.id + " (" + o + ")"
    }

    fun day(ms: Long, locale: Locale = Locale.getDefault()): String =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(dateFmt(locale))

    fun time(ms: Long, locale: Locale = Locale.getDefault()): String =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(timeFmt(locale))

    fun dateTime(ms: Long, locale: Locale = Locale.getDefault()): String =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).gregorian(locale))
}
