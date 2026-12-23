package online.eventeu.app.data.db

import androidx.sqlite.db.SimpleSQLiteQuery
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

enum class DateWindow { TODAY, TOMORROW, WEEKEND, WEEK, MONTH }

enum class SortOrder { UPCOMING, NEWEST }

/** Discover filters applied to the local database (and mirrored to the API when online). */
data class DiscoverFilter(
    val country: String? = null,
    val cityId: String? = null,
    val categoryId: String? = null,
    val listingType: String? = null,
    val admissionType: String? = null,
    val attendanceType: String? = null,
    val languageCode: String? = null,
    val freeOnly: Boolean = false,
    val window: DateWindow? = null,
    val text: String? = null,
    val sort: SortOrder = SortOrder.UPCOMING,
    val limit: Int = 200,
)

/** [start, end) of a date window in the given zone. The weekend runs Friday 18:00 to Monday 00:00. */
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
    }
}

fun DiscoverFilter.toSql(now: Instant, zone: ZoneId): SimpleSQLiteQuery {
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
    if (freeOnly) where += "admissionType = 'free'"
    window?.let {
        val (from, to) = it.range(now, zone)
        where += "startAt IS NOT NULL AND startAt < ? AND COALESCE(endAt, startAt) >= ?"
        args += to; args += from
    }
    text?.trim()?.takeIf { it.isNotEmpty() }?.let { t ->
        val like = "%" + t.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
        where += "(title LIKE ? ESCAPE '\\' OR cityName LIKE ? ESCAPE '\\' OR categoryName LIKE ? ESCAPE '\\' " +
            "OR organizerName LIKE ? ESCAPE '\\' OR tags LIKE ? ESCAPE '\\')"
        repeat(5) { args += like }
    }
    val order = when (sort) {
        // By the real event date: events running now count as "now" (they come first, the one ending
        // soonest first), then the others by start; undated listings last. Never by import time.
        SortOrder.UPCOMING -> {
            args += nowMs
            "CASE WHEN startAt IS NULL THEN 1 ELSE 0 END, MAX(COALESCE(startAt, 0), ?), " +
                "COALESCE(startAt, 0), COALESCE(endAt, startAt, 0), createdAt DESC"
        }
        SortOrder.NEWEST -> "createdAt DESC"
    }
    val sql = "SELECT * FROM listings WHERE " + where.joinToString(" AND ") + " ORDER BY $order LIMIT $limit"
    return SimpleSQLiteQuery(sql, args.toTypedArray())
}
