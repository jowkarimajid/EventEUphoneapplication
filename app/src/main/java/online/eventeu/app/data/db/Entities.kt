package online.eventeu.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local copy of a public listing. Rows with [synced] = true belong to the offline scope
 * (bootstrap + incremental sync); other rows are a short-lived cache of listings opened online.
 */
@Entity(
    tableName = "listings",
    indices = [
        Index("countryCode", "startAt"),
        Index("countryCode", "cityId"),
        Index("expiresAt"),
        Index("categoryId"),
    ],
)
data class ListingEntity(
    @PrimaryKey val id: String,
    val slug: String,
    val creatorType: String,
    val lifecycle: String,
    val listingType: String,
    val categoryId: String,
    val categoryName: String,
    val subcategoryName: String?,
    val customSubcategoryName: String?,
    val title: String,
    val description: String,
    val languageCode: String,
    val countryCode: String,
    val countryName: String,
    val cityId: String?,
    val cityName: String?,
    val locationName: String,
    val address: String,
    val latitude: Double?,
    val longitude: Double?,
    val startAt: Long?,
    val endAt: Long?,
    val timezone: String,
    val attendanceType: String,
    val admissionType: String,
    val websiteUrl: String?,
    val registrationUrl: String?,
    val ticketUrl: String?,
    val organizerName: String?,
    val publisherName: String,
    val imageUrl: String?,
    val imageWidth: Int,
    val imageHeight: Int,
    val tags: String,
    val expiresAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val occurrenceId: String?,
    val synced: Boolean,
    val cachedAt: Long,
    /** Public profile ID of an ordinary publisher (null for EventEU listings and old cache rows). */
    val publisherId: String? = null,
    @ColumnInfo(defaultValue = "''") val eventFormat: String = "",
    val minimumAge: Int? = null,
    @ColumnInfo(defaultValue = "''") val ageRestrictionNote: String = "",
    @ColumnInfo(defaultValue = "'unknown'") val indoorOutdoor: String = "unknown",
    val parkingAvailable: Boolean? = null,
    val wheelchairAccessible: Boolean? = null,
    @ColumnInfo(defaultValue = "''") val publicTransportInfo: String = "",
    @ColumnInfo(defaultValue = "''") val venueFacilities: String = "",
    val doorTime: Long? = null,
    @ColumnInfo(defaultValue = "'unknown'") val salesStatus: String = "unknown",
    @ColumnInfo(defaultValue = "''") val refundPolicy: String = "",
    val contactEmail: String? = null,
    val contactPhone: String? = null,
    val contactWhatsApp: String? = null,
    @ColumnInfo(defaultValue = "''") val remoteImageUrl: String = "",
    @ColumnInfo(defaultValue = "''") val remoteImageAltText: String = "",
    @ColumnInfo(defaultValue = "''") val remoteImageCaption: String = "",
    @ColumnInfo(defaultValue = "''") val imageAltText: String = "",
    @ColumnInfo(defaultValue = "''") val imageCaption: String = "",
    @ColumnInfo(defaultValue = "''") val regionName: String = "",
    @ColumnInfo(defaultValue = "''") val districtName: String = "",
    @ColumnInfo(defaultValue = "''") val neighborhood: String = "",
    @ColumnInfo(defaultValue = "''") val streetName: String = "",
    @ColumnInfo(defaultValue = "''") val streetType: String = "",
    @ColumnInfo(defaultValue = "''") val streetNumber: String = "",
    @ColumnInfo(defaultValue = "''") val buildingName: String = "",
    @ColumnInfo(defaultValue = "''") val blockName: String = "",
    @ColumnInfo(defaultValue = "''") val entrance: String = "",
    @ColumnInfo(defaultValue = "''") val floorNumber: String = "",
    @ColumnInfo(defaultValue = "''") val unitNumber: String = "",
    @ColumnInfo(defaultValue = "''") val postalCode: String = "",
    @ColumnInfo(defaultValue = "''") val poBox: String = "",
    @ColumnInfo(defaultValue = "''") val landmark: String = "",
    @ColumnInfo(defaultValue = "''") val landmarkDetails: String = "",
    @ColumnInfo(defaultValue = "''") val directions: String = "",
    @ColumnInfo(defaultValue = "''") val accessInstructions: String = "",
    @ColumnInfo(defaultValue = "''") val addressNotes: String = "",
    @ColumnInfo(defaultValue = "''") val formattedAddress: String = "",
    @ColumnInfo(defaultValue = "''") val addressLanguage: String = "",
    @ColumnInfo(defaultValue = "''") val plusCode: String = "",
    @ColumnInfo(defaultValue = "''") val what3wordsAddress: String = "",
) {
    val isAdminPublished get() = creatorType == "admin"
}

/** Offline scope and cursor per country (spec §18). The cursor advances only after a fully applied batch. */
@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey val countryCode: String,
    val cityId: String?,
    val cursor: Long?,
    val bootstrapComplete: Boolean,
    val lastSyncedAt: Long,
)

/** On-device translations, keyed by the listing's last update so edits invalidate them. */
@Entity(tableName = "translations", primaryKeys = ["listingId", "targetLanguage"])
data class TranslationEntity(
    val listingId: String,
    val targetLanguage: String,
    val sourceLanguage: String,
    val sourceUpdatedAt: Long,
    val title: String,
    val description: String,
)

/** Cached reference data (countries, cities, categories, meta) as JSON. */
@Entity(tableName = "reference_cache")
data class ReferenceEntity(
    @PrimaryKey val key: String,
    val json: String,
    val fetchedAt: Long,
)
