package online.eventeu.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import online.eventeu.app.R
import online.eventeu.app.data.api.CategoryDto
import online.eventeu.app.data.api.CountryDto
import java.time.Instant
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
fun CountryDto.localName(locale: Locale = Locale.getDefault()): String = localizedNames[locale.language] ?: name

object Dates {
    /**
     * Formats an event's date range in the event's own time zone (spec §5.7), using the UI
     * locale. If the viewer is in a different zone, the zone ID is appended to avoid ambiguity.
     */
    fun range(startMs: Long?, endMs: Long?, tz: String, locale: Locale = Locale.getDefault()): String? {
        if (startMs == null) return null
        val zone = runCatching { ZoneId.of(tz) }.getOrDefault(ZoneId.systemDefault())
        val start = Instant.ofEpochMilli(startMs).atZone(zone)
        val dateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        val timeFmt = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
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

    fun day(ms: Long, locale: Locale = Locale.getDefault()): String =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))

    fun dateTime(ms: Long, locale: Locale = Locale.getDefault()): String =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale))
}
