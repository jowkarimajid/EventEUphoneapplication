package online.eventeu.app.data.db

import androidx.sqlite.db.SimpleSQLiteQuery
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** [WEEK] and [MONTH] are the next 7 days and the next month; the THIS_ ones end with the calendar period. */
enum class DateWindow { TODAY, TOMORROW, WEEKEND, WEEK, MONTH, THIS_MONTH, THIS_SEASON, THIS_YEAR }

/** Discover filters applied to the local database (and mirrored to the API for "all countries"). */
data class DiscoverFilter(
    val country: String? = null,
    val cityId: String? = null,
    val categoryId: String? = null,
    val listingType: String? = null,
    val admissionType: String? = null,
    val attendanceType: String? = null,
    val languageCode: String? = null,
    val window: DateWindow? = null,
    val text: String? = null,
    val limit: Int = 200,
    /** Events that overlap [first, second); used by the map, whose periods differ from [window]. */
    val range: Pair<Long, Long>? = null,
    val area: MapArea? = null,
)

data class MapArea(val west: Double, val south: Double, val east: Double, val north: Double)

/** What a map marker shows; far less than the whole listing. */
data class MarkerRow(
    val id: String,
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val listingType: String,
    val categoryName: String,
    val startAt: Long?,
    val cityName: String?,
    val admissionType: String,
)

/** Only the columns of [MarkerRow]. */
fun DiscoverFilter.toMarkerSql(now: Instant, zone: ZoneId): SimpleSQLiteQuery =
    toSql(now, zone, "id, title, latitude, longitude, listingType, categoryName, startAt, cityName, admissionType")

/**
 * [start, end) of a date window in the given zone. The weekend runs Friday 18:00 to Monday 00:00.
 * Seasons start on the first of March, June, September and December.
 */
fun DateWindow.range(now: Instant, zone: ZoneId): Pair<Long, Long> {
    val today: LocalDate = now.atZone(zone).toLocalDate() // LocalDate.ofInstant needs API 34
    fun startOf(d: LocalDate) = d.atStartOfDay(zone).toInstant().toEpochMilli()
    return when (this) {
        DateWindow.TODAY -> now.toEpochMilli() to startOf(today.plusDays(1))
        DateWindow.TOMORROW -> startOf(today.plusDays(1)) to startOf(today.plusDays(2))
        DateWindow.WEEKEND -> {
            val friday = if (today.dayOfWeek in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)) {
                today.with(TemporalAdjusters.previous(DayOfWeek.FRIDAY))
            } else {
                today.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY))
            }
            val from = maxOf(now.toEpochMilli(), friday.atTime(18, 0).atZone(zone).toInstant().toEpochMilli())
            from to startOf(friday.plusDays(3))
        }
        DateWindow.WEEK -> now.toEpochMilli() to startOf(today.plusDays(7))
        DateWindow.MONTH -> now.toEpochMilli() to startOf(today.plusMonths(1))
        DateWindow.THIS_MONTH -> now.toEpochMilli() to startOf(today.withDayOfMonth(1).plusMonths(1))
        DateWindow.THIS_SEASON ->
            now.toEpochMilli() to startOf(today.withDayOfMonth(1).plusMonths(3L - today.monthValue % 3))
        DateWindow.THIS_YEAR -> now.toEpochMilli() to startOf(LocalDate.of(today.year + 1, 1, 1))
    }
}

fun DiscoverFilter.toSql(now: Instant, zone: ZoneId, columns: String = "*"): SimpleSQLiteQuery {
    val where = mutableListOf<String>()
    val args = mutableListOf<Any>()
    val nowMs = now.toEpochMilli()
    where += "(expiresAt IS NULL OR expiresAt > ?)"; args += nowMs
    where += "(endAt IS NULL OR endAt > ?)"; args += nowMs
    country?.let { where += "countryCode = ?"; args += it }
    cityId?.let { where += "cityId = ?"; args += it }
    categoryId?.let { where += "categoryId = ?"; args += it }
    listingType?.let { where += "listingType = ?"; args += it }
    admissionType?.let { where += "admissionType = ?"; args += it }
    attendanceType?.let { where += "attendanceType = ?"; args += it }
    languageCode?.let { where += "languageCode = ?"; args += it }
    (range ?: window?.range(now, zone))?.let { (from, to) ->
        where += "startAt IS NOT NULL AND startAt < ? AND COALESCE(endAt, startAt) >= ?"
        args += to; args += from
    }
    area?.let {
        where += "latitude BETWEEN ? AND ? AND longitude BETWEEN ? AND ?"
        args += it.south; args += it.north; args += it.west; args += it.east
    }
    searchWords(text.orEmpty()).forEach { word ->
        where += "searchText LIKE ? ESCAPE '\\'"
        args += "%" + word.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
    }
    // By the real event date, never by import time: from today on, the nearest first; then undated
    // listings; then those with an earlier start that still run, the most recent first.
    val today = now.atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
    args += today; args += today
    val order = "CASE WHEN startAt IS NULL THEN 1 WHEN startAt >= ? THEN 0 ELSE 2 END, " +
        "CASE WHEN startAt >= ? THEN startAt ELSE -startAt END, COALESCE(endAt, startAt, 0), createdAt DESC"
    val sql = "SELECT $columns FROM listings WHERE " + where.joinToString(" AND ") + " ORDER BY $order LIMIT $limit"
    return SimpleSQLiteQuery(sql, args.toTypedArray())
}
