package online.eventeu.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local copy of a public listing. Rows with [synced] = true belong to at least one offline
 * scope (bootstrap + incremental sync); other rows are a short-lived cache of listings opened online.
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
) {
    val isAdminPublished get() = creatorType == "admin"
}

/** Independent cursor for every downloaded country/city scope. */
@Entity(
    tableName = "sync_state",
    indices = [Index("countryCode")],
)
data class SyncStateEntity(
    @PrimaryKey val scopeKey: String,
    val countryCode: String,
    val cityId: String?,
    val cursor: Long?,
    val bootstrapComplete: Boolean,
    val lastSyncedAt: Long,
) {
    companion object {
        fun key(country: String, cityId: String?): String = "$country:${cityId ?: "*"}"
    }
}

/** A listing may belong to more than one retained offline scope. */
@Entity(
    tableName = "listing_sync_scopes",
    primaryKeys = ["listingId", "scopeKey"],
    indices = [Index("scopeKey"), Index("listingId")],
    foreignKeys = [
        ForeignKey(
            entity = ListingEntity::class,
            parentColumns = ["id"],
            childColumns = ["listingId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ListingSyncScopeEntity(
    val listingId: String,
    val scopeKey: String,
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
