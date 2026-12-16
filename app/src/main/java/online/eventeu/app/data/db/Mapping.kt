package online.eventeu.app.data.db

import online.eventeu.app.data.api.ListingDto
import java.time.OffsetDateTime

fun parseTime(value: String?): Long? =
    value?.takeIf { it.isNotBlank() }?.let { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() }

/** Converts an API listing. [resolveUrl] turns relative media paths into absolute URLs. */
fun ListingDto.toEntity(synced: Boolean, now: Long, resolveUrl: (String?) -> String?): ListingEntity = ListingEntity(
    id = id,
    slug = slug,
    creatorType = creatorType,
    lifecycle = lifecycle,
    listingType = listingType,
    categoryId = categoryId,
    categoryName = categoryName,
    subcategoryName = subcategoryName,
    customSubcategoryName = customSubcategoryName,
    title = title,
    description = description,
    languageCode = languageCode,
    countryCode = countryCode,
    countryName = countryName,
    cityId = cityId,
    cityName = cityName,
    locationName = locationName,
    address = address,
    latitude = latitude,
    longitude = longitude,
    startAt = parseTime(startAt),
    endAt = parseTime(endAt),
    timezone = timezone.ifBlank { "UTC" },
    attendanceType = attendanceType,
    admissionType = admissionType,
    websiteUrl = websiteUrl?.ifBlank { null },
    registrationUrl = registrationUrl?.ifBlank { null },
    ticketUrl = ticketUrl?.ifBlank { null },
    organizerName = organizerName?.ifBlank { null },
    publisherName = publisherName,
    imageUrl = resolveUrl(image?.url),
    imageWidth = image?.width ?: 0,
    imageHeight = image?.height ?: 0,
    tags = tags.joinToString(","),
    expiresAt = parseTime(expiresAt),
    createdAt = parseTime(createdAt) ?: now,
    updatedAt = parseTime(updatedAt) ?: now,
    occurrenceId = occurrenceId,
    synced = synced,
    cachedAt = now,
    publisherId = publisherId?.ifBlank { null },
)
