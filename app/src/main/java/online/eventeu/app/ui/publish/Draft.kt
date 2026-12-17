package online.eventeu.app.ui.publish

import online.eventeu.app.data.api.ListingDto
import online.eventeu.app.data.api.ListingInputDto
import online.eventeu.app.data.db.parseTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Editable listing draft for the publishing flow (spec §21.7). */
data class Draft(
    val editingId: String? = null,
    val listingType: String = "event",
    val categoryId: String = "",
    val categoryIsOther: Boolean = false,
    val subcategoryId: String = "",
    val subcategoryIsOther: Boolean = false,
    val customSubcategory: String = "",
    val title: String = "",
    val description: String = "",
    val languageCode: String = "en",
    val hasDates: Boolean = true,
    val startDate: LocalDate? = null,
    val startTime: LocalTime? = null,
    val endDate: LocalDate? = null,
    val endTime: LocalTime? = null,
    val timezone: String = ZoneId.systemDefault().id,
    val expiryDays: Int? = null,
    val countryCode: String = "",
    val countryName: String = "",
    val cityId: String = "",
    val cityName: String = "",
    val locationName: String = "",
    val address: String = "",
    val regionName: String = "",
    val districtName: String = "",
    val wellKnownPlace: String = "",
    val streetType: String = "",
    val streetName: String = "",
    val streetNumber: String = "",
    val buildingName: String = "",
    val blockTower: String = "",
    val entranceGate: String = "",
    val floor: String = "",
    val unitSuite: String = "",
    val postalCode: String = "",
    val poBox: String = "",
    val nearbyLandmark: String = "",
    val landmarkDetails: String = "",
    val writtenDirections: String = "",
    val accessInstructions: String = "",
    val addressNotes: String = "",
    val plusCode: String = "",
    val what3wordsAddress: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val attendanceType: String = "in_person",
    val admissionType: String = "free",
    val organizerName: String = "",
    val websiteUrl: String = "",
    val registrationUrl: String = "",
    val ticketUrl: String = "",
    val eventFormat: String = "",
    val minimumAge: String = "",
    val ageRestrictionNote: String = "",
    val indoorOutdoor: String = "unknown",
    val parkingAvailable: String = "",
    val wheelchairAccessible: String = "",
    val publicTransportInfo: String = "",
    val venueFacilities: String = "",
    val doorTime: LocalTime? = null,
    val salesStatus: String = "unknown",
    val refundPolicy: String = "",
    val contactEmail: String = "",
    val contactPhone: String = "",
    val contactWhatsApp: String = "",
    val remoteImageUrl: String = "",
    val remoteImageAltText: String = "",
    val remoteImageCaption: String = "",
    val imageAltText: String = "",
    val imageCaption: String = "",
    val tags: String = "",
    val imageId: String? = null,
    val imageUrl: String? = null,
    val removeImage: Boolean = false,
) {
    fun startInstant(): Instant? = at(startDate, startTime)
    fun endInstant(): Instant? = at(endDate ?: startDate, endTime)

    private fun at(d: LocalDate?, t: LocalTime?): Instant? {
        if (d == null || t == null) return null
        val zone = runCatching { ZoneId.of(timezone) }.getOrNull() ?: return null
        return ZonedDateTime.of(d, t, zone).toInstant() // DST gaps are shifted forward by java.time
    }

    fun tagList(): List<String> =
        tags.split(",", "#", " ").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().take(10)

    fun toInput(): ListingInputDto = ListingInputDto(
        listingType = listingType,
        categoryId = categoryId,
        subcategoryId = subcategoryId.ifBlank { null },
        customSubcategoryName = customSubcategory.trim().ifBlank { null },
        title = title.trim(),
        description = description.trim(),
        countryCode = countryCode,
        cityId = cityId.ifBlank { null },
        locationName = locationName.trim().ifBlank { null },
        address = address.trim().ifBlank { null },
        regionName = regionName.trim(),
        districtName = districtName.trim(),
        wellKnownPlace = wellKnownPlace.trim(),
        streetType = streetType.trim(),
        streetName = streetName.trim(),
        streetNumber = streetNumber.trim(),
        buildingName = buildingName.trim(),
        blockTower = blockTower.trim(),
        entranceGate = entranceGate.trim(),
        floor = floor.trim(),
        unitSuite = unitSuite.trim(),
        postalCode = postalCode.trim(),
        poBox = poBox.trim(),
        nearbyLandmark = nearbyLandmark.trim(),
        landmarkDetails = landmarkDetails.trim(),
        writtenDirections = writtenDirections.trim(),
        accessInstructions = accessInstructions.trim(),
        addressNotes = addressNotes.trim(),
        plusCode = plusCode.trim(),
        what3wordsAddress = what3wordsAddress.trim(),
        latitude = latitude,
        longitude = longitude,
        startAt = if (hasDates) startInstant()?.let(DateTimeFormatter.ISO_INSTANT::format) else null,
        endAt = if (hasDates) endInstant()?.let(DateTimeFormatter.ISO_INSTANT::format) else null,
        timezone = timezone,
        expiryDays = if (hasDates) null else expiryDays,
        attendanceType = attendanceType,
        admissionType = admissionType,
        websiteUrl = websiteUrl.trim().ifBlank { null },
        registrationUrl = registrationUrl.trim().ifBlank { null },
        ticketUrl = ticketUrl.trim().ifBlank { null },
        organizerName = organizerName.trim().ifBlank { null },
        eventFormat = eventFormat.trim(),
        minimumAge = minimumAge.trim().toIntOrNull(),
        ageRestrictionNote = ageRestrictionNote.trim(),
        indoorOutdoor = indoorOutdoor,
        parkingAvailable = when (parkingAvailable) { "true" -> true; "false" -> false; else -> null },
        wheelchairAccessible = when (wheelchairAccessible) { "true" -> true; "false" -> false; else -> null },
        publicTransportInfo = publicTransportInfo.trim(),
        venueFacilities = venueFacilities.split(",").map { it.trim() }.filter { it.isNotBlank() },
        doorTime = if (hasDates && startDate != null && doorTime != null) {
            startDate.atTime(doorTime).atZone(ZoneId.of(timezone)).toInstant().toString()
        } else null,
        salesStatus = salesStatus,
        refundPolicy = refundPolicy.trim(),
        contactEmail = contactEmail.trim().ifBlank { null },
        contactPhone = contactPhone.trim().ifBlank { null },
        contactWhatsApp = contactWhatsApp.trim().ifBlank { null },
        remoteImageUrl = remoteImageUrl.trim().ifBlank { null },
        remoteImageAltText = remoteImageAltText.trim().ifBlank { null },
        remoteImageCaption = remoteImageCaption.trim().ifBlank { null },
        imageAltText = imageAltText.trim().ifBlank { null },
        imageCaption = imageCaption.trim().ifBlank { null },
        eventDetailsPresent = true,
        languageCode = languageCode,
        imageId = imageId,
        removeImage = if (removeImage) true else null,
        tags = tagList(),
    )

    companion object {
        /** Loads one of the publisher's own listings for editing. */
        fun from(l: ListingDto, imageUrl: String?): Draft {
            val zone = runCatching { ZoneId.of(l.timezone) }.getOrDefault(ZoneId.systemDefault())
            val start = parseTime(l.startAt)?.let { Instant.ofEpochMilli(it).atZone(zone) }
            val end = parseTime(l.endAt)?.let { Instant.ofEpochMilli(it).atZone(zone) }
            return Draft(
                editingId = l.id,
                listingType = l.listingType,
                categoryId = l.categoryId,
                subcategoryId = l.subcategoryId.orEmpty(),
                customSubcategory = l.customSubcategoryName.orEmpty(),
                title = l.title,
                description = l.description,
                languageCode = l.languageCode.ifBlank { "en" },
                hasDates = start != null,
                startDate = start?.toLocalDate(),
                startTime = start?.toLocalTime(),
                endDate = end?.toLocalDate(),
                endTime = end?.toLocalTime(),
                timezone = l.timezone,
                expiryDays = l.expiryDays,
                countryCode = l.countryCode,
                countryName = l.countryName,
                cityId = l.cityId.orEmpty(),
                cityName = l.cityName.orEmpty(),
                locationName = l.locationName,
                address = l.address,
                regionName = l.regionName,
                districtName = l.districtName,
                wellKnownPlace = l.wellKnownPlace,
                streetType = l.streetType,
                streetName = l.streetName,
                streetNumber = l.streetNumber,
                buildingName = l.buildingName,
                blockTower = l.blockTower,
                entranceGate = l.entranceGate,
                floor = l.floor,
                unitSuite = l.unitSuite,
                postalCode = l.postalCode,
                poBox = l.poBox,
                nearbyLandmark = l.nearbyLandmark,
                landmarkDetails = l.landmarkDetails,
                writtenDirections = l.writtenDirections,
                accessInstructions = l.accessInstructions,
                addressNotes = l.addressNotes,
                plusCode = l.plusCode,
                what3wordsAddress = l.what3wordsAddress,
                latitude = l.latitude,
                longitude = l.longitude,
                attendanceType = l.attendanceType,
                admissionType = l.admissionType,
                organizerName = l.organizerName.orEmpty(),
                eventFormat = l.eventFormat,
                minimumAge = l.minimumAge?.toString().orEmpty(),
                ageRestrictionNote = l.ageRestrictionNote,
                indoorOutdoor = l.indoorOutdoor,
                parkingAvailable = l.parkingAvailable?.toString().orEmpty(),
                wheelchairAccessible = l.wheelchairAccessible?.toString().orEmpty(),
                publicTransportInfo = l.publicTransportInfo,
                venueFacilities = l.venueFacilities.joinToString(", "),
                doorTime = parseTime(l.doorTime)?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime() },
                salesStatus = l.salesStatus,
                refundPolicy = l.refundPolicy,
                contactEmail = l.contactEmail.orEmpty(),
                contactPhone = l.contactPhone.orEmpty(),
                contactWhatsApp = l.contactWhatsApp.orEmpty(),
                remoteImageUrl = l.remoteImageUrl,
                remoteImageAltText = l.remoteImageAltText,
                remoteImageCaption = l.remoteImageCaption,
                imageAltText = l.image?.altText.orEmpty(),
                imageCaption = l.image?.caption.orEmpty(),
                websiteUrl = l.websiteUrl.orEmpty(),
                registrationUrl = l.registrationUrl.orEmpty(),
                ticketUrl = l.ticketUrl.orEmpty(),
                tags = l.tags.joinToString(", "),
                imageId = null, // keep the current image unless a new one is uploaded or removed
                imageUrl = imageUrl,
            )
        }
    }
}

/** Client-side validation errors. The backend validates everything again (spec §5.2). */
enum class DraftError {
    REQUIRED, TITLE_LENGTH, DESCRIPTION_LENGTH, END_BEFORE_START, START_IN_PAST, TOO_FAR_AHEAD,
    INVALID_URL, INVALID_TIMEZONE, EXPIRY_REQUIRED, INVALID_AGE,
}

enum class Step { TYPE, TEXT, DATE, PLACE, DETAILS, MAP, LINKS, IMAGE, PREVIEW }

object DraftValidator {
    fun validate(d: Draft, step: Step?, now: Instant, maxFutureDays: Int, expiryChoices: List<Int>): Map<String, DraftError> {
        val e = linkedMapOf<String, DraftError>()
        fun on(s: Step) = step == null || step == s
        if (on(Step.TYPE)) {
            if (d.categoryId.isBlank()) e["category_id"] = DraftError.REQUIRED
            if ((d.categoryIsOther || d.subcategoryIsOther) && d.customSubcategory.isBlank()) e["custom_subcategory_name"] = DraftError.REQUIRED
        }
        if (on(Step.TEXT)) {
            if (d.title.trim().length !in 3..160) e["title"] = DraftError.TITLE_LENGTH
            if (d.description.trim().length !in 10..10000) e["description"] = DraftError.DESCRIPTION_LENGTH
        }
        if (on(Step.DATE)) {
            if (runCatching { ZoneId.of(d.timezone) }.isFailure) e["timezone"] = DraftError.INVALID_TIMEZONE
            if (d.hasDates) {
                val start = d.startInstant()
                val end = d.endInstant()
                when {
                    start == null -> e["start_at"] = DraftError.REQUIRED
                    end == null -> e["end_at"] = DraftError.REQUIRED
                    !end.isAfter(start) -> e["end_at"] = DraftError.END_BEFORE_START
                }
                if (start != null && d.editingId == null && !end.orElse(start).isAfter(now)) e["start_at"] = DraftError.START_IN_PAST
                if (start != null && start.isAfter(now.plusSeconds(maxFutureDays * 86_400L))) e["start_at"] = DraftError.TOO_FAR_AHEAD
            } else if (d.expiryDays == null || d.expiryDays !in expiryChoices) {
                e["expiry_days"] = DraftError.EXPIRY_REQUIRED
            }
        }
        if (on(Step.PLACE)) {
            if (d.countryCode.isBlank()) e["country_code"] = DraftError.REQUIRED
            if (d.attendanceType != "online" && d.cityId.isBlank()) e["city_id"] = DraftError.REQUIRED
        }
        if (on(Step.DETAILS)) {
            val age = d.minimumAge.toIntOrNull()
            if (d.minimumAge.isNotBlank() && (age == null || age !in 0..120)) e["minimum_age"] = DraftError.INVALID_AGE
        }
        if (on(Step.IMAGE) && d.remoteImageUrl.isNotBlank() && !isWebUrl(d.remoteImageUrl.trim())) e["remote_image_url"] = DraftError.INVALID_URL
        if (on(Step.LINKS)) {
            listOf("website_url" to d.websiteUrl, "registration_url" to d.registrationUrl, "ticket_url" to d.ticketUrl)
                .forEach { (k, v) -> if (v.isNotBlank() && !isWebUrl(v.trim())) e[k] = DraftError.INVALID_URL }
        }
        return e
    }

    private fun Instant?.orElse(other: Instant) = this ?: other

    fun isWebUrl(s: String): Boolean {
        val lower = s.lowercase()
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) return false
        val host = s.substringAfter("://").substringBefore('/').substringBefore('?')
        return host.contains('.') && host.none { it.isWhitespace() }
    }

    /** Which step shows a field, for jumping back to server-side validation errors. */
    fun stepOf(field: String): Step = when (field) {
        "listing_type", "category_id", "subcategory_id", "custom_subcategory_name", "event_format" -> Step.TYPE
        "title", "description", "language_code", "tags" -> Step.TEXT
        "start_at", "end_at", "timezone", "expiry_days", "door_time" -> Step.DATE
        "country_code", "city_id", "location_name", "address", "attendance_type", "admission_type",
        "region_name", "district_name", "well_known_place", "street_type", "street_name", "street_number",
        "building_name", "block_tower", "entrance_gate", "floor", "unit_suite", "postal_code", "po_box",
        "nearby_landmark", "landmark_details", "written_directions", "access_instructions", "address_notes",
        "plus_code", "what3words_address" -> Step.PLACE
        "minimum_age", "age_restriction_note", "indoor_outdoor", "parking_available", "wheelchair_accessible", "public_transport_info", "venue_facilities" -> Step.DETAILS
        "latitude", "longitude" -> Step.MAP
        "website_url", "registration_url", "ticket_url", "organizer_name", "sales_status", "refund_policy", "contact_email", "contact_phone", "contact_whatsapp" -> Step.LINKS
        "image_id", "remote_image_url" -> Step.IMAGE
        else -> Step.PREVIEW
    }
}
