@file:OptIn(ExperimentalSerializationApi::class)

package online.eventeu.app.data.api

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

// Data transfer objects for the EventEU API v1 (backend internal/api/openapi.yaml).
// Every successful response is wrapped in {"data": ...}; errors use {"error": {...}}.

@Serializable
data class Envelope<T>(val data: T)

@Serializable
data class ErrorEnvelope(val error: ApiErrorBody)

@Serializable
data class ApiErrorBody(
    val code: String = "",
    val message: String = "",
    val fields: Map<String, String> = emptyMap(),
    /** The server's own error code, which also stands in its log. */
    val ref: String = "",
)

@Serializable
data class PageDto<T>(
    val items: List<T> = emptyList(),
    @SerialName("next_cursor") val nextCursor: String? = null,
    val total: Int? = null,
)

@Serializable
data class TokenPairDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("access_expires_at") val accessExpiresAt: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("refresh_expires_at") val refreshExpiresAt: String,
)

@Serializable
data class UserDto(
    val id: String,
    val email: String = "",
    @SerialName("display_name") val displayName: String = "",
    val status: String = "",
)

@Serializable
data class PublisherDto(
    @SerialName("user_id") val userId: String = "",
    @SerialName("display_name") val displayName: String = "",
    val bio: String = "",
    @SerialName("website_url") val websiteUrl: String? = null,
    @SerialName("active_listings") val activeListings: Int = 0,
)

@Serializable
data class ProfileDto(
    @SerialName("user_id") val userId: String = "",
    @SerialName("display_name") val displayName: String = "",
    val bio: String = "",
    @SerialName("website_url") val websiteUrl: String? = null,
)

@Serializable
data class LoginResponse(val tokens: TokenPairDto, val user: UserDto)

@Serializable
data class RefreshResponse(val tokens: TokenPairDto)

@Serializable
data class MeResponse(val user: UserDto, val profile: ProfileDto? = null)

@Serializable
data class LanguageDto(
    @JsonNames("Code", "code") val code: String,
    @JsonNames("Name", "name") val name: String,
)

@Serializable
data class MapConfigDto(
    @SerialName("style_url") val styleUrl: String = "",
    @SerialName("tile_url") val tileUrl: String = "",
    val attribution: String = "",
)

@Serializable
data class MetaDto(
    @SerialName("listing_types") val listingTypes: List<String> = emptyList(),
    @SerialName("attendance_types") val attendanceTypes: List<String> = emptyList(),
    @SerialName("admission_types") val admissionTypes: List<String> = emptyList(),
    val languages: List<LanguageDto> = emptyList(),
    @SerialName("expiry_choices_days") val expiryChoicesDays: List<Int> = listOf(7, 14, 30, 60, 90, 180, 365),
    @SerialName("max_future_days") val maxFutureDays: Int = 365,
    @SerialName("report_reasons") val reportReasons: List<String> = emptyList(),
    @SerialName("update_change_types") val updateChangeTypes: List<String> = emptyList(),
    @SerialName("max_images_per_listing") val maxImagesPerListing: Int = 1,
    val map: MapConfigDto = MapConfigDto(),
    @SerialName("google_client_id") val googleClientId: String = "",
)

@Serializable
data class CategoryDto(
    val id: String,
    val slug: String = "",
    val name: String,
    val translations: Map<String, String> = emptyMap(),
    val icon: String = "",
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("is_other") val isOther: Boolean = false,
)

@Serializable
data class SubcategoryDto(
    val id: String,
    @SerialName("category_id") val categoryId: String = "",
    val name: String,
    val translations: Map<String, String> = emptyMap(),
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("is_other") val isOther: Boolean = false,
)

@Serializable
data class CountryDto(
    val code: String,
    val name: String,
    val slug: String = "",
    @SerialName("localized_names") val localizedNames: Map<String, String> = emptyMap(),
)

@Serializable
data class CityDto(
    val id: String,
    @SerialName("country_code") val countryCode: String,
    val name: String,
    val slug: String = "",
    @SerialName("localized_names") val localizedNames: Map<String, String> = emptyMap(),
    val latitude: Double? = null,
    val longitude: Double? = null,
)

@Serializable
data class CityCreateInputDto(val name: String)

@Serializable
data class ImageInfoDto(
    val id: String,
    val url: String,
    val width: Int = 0,
    val height: Int = 0,
    @SerialName("alt_text") val altText: String = "",
    val caption: String = "",
)

@Serializable
data class ListingDto(
    val id: String,
    val slug: String = "",
    @SerialName("creator_type") val creatorType: String = "user",
    val lifecycle: String = "ordinary",
    @SerialName("listing_type") val listingType: String,
    @SerialName("category_id") val categoryId: String,
    @SerialName("category_name") val categoryName: String = "",
    @SerialName("subcategory_id") val subcategoryId: String? = null,
    @SerialName("subcategory_name") val subcategoryName: String? = null,
    @SerialName("custom_subcategory_name") val customSubcategoryName: String? = null,
    val title: String,
    val description: String = "",
    @SerialName("country_code") val countryCode: String,
    @SerialName("country_name") val countryName: String = "",
    @SerialName("city_id") val cityId: String? = null,
    @SerialName("city_name") val cityName: String? = null,
    @SerialName("location_name") val locationName: String = "",
    val address: String = "",
    @SerialName("region_name") val regionName: String = "",
    @SerialName("district_name") val districtName: String = "",
    @SerialName("neighborhood") val neighborhood: String = "",
    @SerialName("street_name") val streetName: String = "",
    @SerialName("street_type") val streetType: String = "",
    @SerialName("street_number") val streetNumber: String = "",
    @SerialName("building_name") val buildingName: String = "",
    @SerialName("block_name") val blockName: String = "",
    @SerialName("entrance") val entrance: String = "",
    @SerialName("floor_number") val floorNumber: String = "",
    @SerialName("unit_number") val unitNumber: String = "",
    @SerialName("postal_code") val postalCode: String = "",
    @SerialName("po_box") val poBox: String = "",
    @SerialName("landmark") val landmark: String = "",
    @SerialName("landmark_details") val landmarkDetails: String = "",
    @SerialName("directions") val directions: String = "",
    @SerialName("access_instructions") val accessInstructions: String = "",
    @SerialName("address_notes") val addressNotes: String = "",
    @SerialName("formatted_address") val formattedAddress: String = "",
    @SerialName("address_language") val addressLanguage: String = "",
    @SerialName("plus_code") val plusCode: String = "",
    @SerialName("what3words_address") val what3wordsAddress: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("start_at") val startAt: String? = null,
    @SerialName("end_at") val endAt: String? = null,
    val timezone: String = "UTC",
    @SerialName("expiry_days") val expiryDays: Int? = null,
    @SerialName("attendance_type") val attendanceType: String = "",
    @SerialName("admission_type") val admissionType: String = "",
    @SerialName("website_url") val websiteUrl: String? = null,
    @SerialName("registration_url") val registrationUrl: String? = null,
    @SerialName("ticket_url") val ticketUrl: String? = null,
    @SerialName("organizer_name") val organizerName: String? = null,
    @SerialName("event_format") val eventFormat: String = "",
    @SerialName("minimum_age") val minimumAge: Int? = null,
    @SerialName("age_restriction_note") val ageRestrictionNote: String = "",
    @SerialName("indoor_outdoor") val indoorOutdoor: String = "unknown",
    @SerialName("parking_available") val parkingAvailable: Boolean? = null,
    @SerialName("wheelchair_accessible") val wheelchairAccessible: Boolean? = null,
    @SerialName("public_transport_info") val publicTransportInfo: String = "",
    @SerialName("venue_facilities") val venueFacilities: List<String> = emptyList(),
    @SerialName("door_time") val doorTime: String? = null,
    @SerialName("sales_status") val salesStatus: String = "unknown",
    @SerialName("refund_policy") val refundPolicy: String = "",
    @SerialName("contact_email") val contactEmail: String? = null,
    @SerialName("contact_phone") val contactPhone: String? = null,
    @SerialName("contact_whatsapp") val contactWhatsApp: String? = null,
    @SerialName("remote_image_url") val remoteImageUrl: String = "",
    @SerialName("remote_image_alt_text") val remoteImageAltText: String = "",
    @SerialName("remote_image_caption") val remoteImageCaption: String = "",
    @SerialName("publisher_name") val publisherName: String = "",
    /** Public profile ID of an ordinary publisher; null for EventEU-created listings. */
    @SerialName("publisher_id") val publisherId: String? = null,
    @SerialName("language_code") val languageCode: String = "",
    val status: String = "active",
    val image: ImageInfoDto? = null,
    val tags: List<String> = emptyList(),
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("occurrence_id") val occurrenceId: String? = null,
)

/** Body of POST/PUT /api/v1/listings. Null fields are omitted. */
@Serializable
data class ListingInputDto(
    @SerialName("listing_type") val listingType: String,
    @SerialName("category_id") val categoryId: String,
    @SerialName("subcategory_id") val subcategoryId: String? = null,
    @SerialName("custom_subcategory_name") val customSubcategoryName: String? = null,
    val title: String,
    val description: String,
    @SerialName("country_code") val countryCode: String,
    @SerialName("city_id") val cityId: String? = null,
    @SerialName("location_name") val locationName: String? = null,
    val address: String? = null,
    @SerialName("region_name") val regionName: String? = null,
    @SerialName("district_name") val districtName: String? = null,
    @SerialName("neighborhood") val neighborhood: String? = null,
    @SerialName("street_name") val streetName: String? = null,
    @SerialName("street_type") val streetType: String? = null,
    @SerialName("street_number") val streetNumber: String? = null,
    @SerialName("building_name") val buildingName: String? = null,
    @SerialName("block_name") val blockName: String? = null,
    @SerialName("entrance") val entrance: String? = null,
    @SerialName("floor_number") val floorNumber: String? = null,
    @SerialName("unit_number") val unitNumber: String? = null,
    @SerialName("postal_code") val postalCode: String? = null,
    @SerialName("po_box") val poBox: String? = null,
    @SerialName("landmark") val landmark: String? = null,
    @SerialName("landmark_details") val landmarkDetails: String? = null,
    @SerialName("directions") val directions: String? = null,
    @SerialName("access_instructions") val accessInstructions: String? = null,
    @SerialName("address_notes") val addressNotes: String? = null,
    @SerialName("formatted_address") val formattedAddress: String? = null,
    @SerialName("address_language") val addressLanguage: String? = null,
    @SerialName("plus_code") val plusCode: String? = null,
    @SerialName("what3words_address") val what3wordsAddress: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("start_at") val startAt: String? = null,
    @SerialName("end_at") val endAt: String? = null,
    val timezone: String,
    @SerialName("expiry_days") val expiryDays: Int? = null,
    @SerialName("attendance_type") val attendanceType: String,
    @SerialName("admission_type") val admissionType: String,
    @SerialName("website_url") val websiteUrl: String? = null,
    @SerialName("registration_url") val registrationUrl: String? = null,
    @SerialName("ticket_url") val ticketUrl: String? = null,
    @SerialName("organizer_name") val organizerName: String? = null,
    @SerialName("event_format") val eventFormat: String = "",
    @SerialName("minimum_age") val minimumAge: Int? = null,
    @SerialName("age_restriction_note") val ageRestrictionNote: String = "",
    @SerialName("indoor_outdoor") val indoorOutdoor: String = "unknown",
    @SerialName("parking_available") val parkingAvailable: Boolean? = null,
    @SerialName("wheelchair_accessible") val wheelchairAccessible: Boolean? = null,
    @SerialName("public_transport_info") val publicTransportInfo: String = "",
    @SerialName("venue_facilities") val venueFacilities: List<String> = emptyList(),
    @SerialName("door_time") val doorTime: String? = null,
    @SerialName("sales_status") val salesStatus: String = "unknown",
    @SerialName("refund_policy") val refundPolicy: String = "",
    @SerialName("contact_email") val contactEmail: String? = null,
    @SerialName("contact_phone") val contactPhone: String? = null,
    @SerialName("contact_whatsapp") val contactWhatsApp: String? = null,
    @SerialName("remote_image_url") val remoteImageUrl: String? = null,
    @SerialName("remote_image_alt_text") val remoteImageAltText: String? = null,
    @SerialName("remote_image_caption") val remoteImageCaption: String? = null,
    @SerialName("image_alt_text") val imageAltText: String? = null,
    @SerialName("image_caption") val imageCaption: String? = null,
    @SerialName("language_code") val languageCode: String,
    @SerialName("image_id") val imageId: String? = null,
    @SerialName("remove_image") val removeImage: Boolean? = null,
    @SerialName("event_details_present") val eventDetailsPresent: Boolean = false,
    val tags: List<String>? = null,
)

@Serializable
data class UploadedImageDto(
    val id: String,
    val url: String,
    val width: Int = 0,
    val height: Int = 0,
)

@Serializable
data class MapMarkerDto(
    val id: String,
    val title: String,
    val slug: String = "",
    val latitude: Double,
    val longitude: Double,
    @SerialName("listing_type") val listingType: String = "",
    val category: String = "",
    @SerialName("start_at") val startAt: String? = null,
    @SerialName("city_name") val cityName: String? = null,
    @SerialName("admission_type") val admissionType: String = "",
    @SerialName("image_url") val imageUrl: String? = null,
)

@Serializable
data class MapResponse(val items: List<MapMarkerDto> = emptyList(), val truncated: Boolean = false)

@Serializable
data class BootstrapPageDto(
    val country: String,
    @SerialName("snapshot_cursor") val snapshotCursor: Long,
    val items: List<ListingDto> = emptyList(),
    @SerialName("next_page_token") val nextPageToken: String? = null,
    @SerialName("has_more") val hasMore: Boolean = false,
    /** Size of the whole download; first page only, and not from older servers. */
    val total: Int? = null,
)

@Serializable
data class ChangesDto(
    val country: String,
    @SerialName("from_cursor") val fromCursor: Long,
    @SerialName("next_cursor") val nextCursor: Long,
    @SerialName("has_more") val hasMore: Boolean = false,
    val upserts: List<ListingDto> = emptyList(),
    @SerialName("deleted_ids") val deletedIds: List<String> = emptyList(),
    @SerialName("resync_required") val resyncRequired: Boolean = false,
)

@Serializable
data class ReportInputDto(
    @SerialName("listing_id") val listingId: String,
    val reason: String,
    val explanation: String? = null,
)

@Serializable
data class ProposedDataDto(
    @SerialName("start_at") val startAt: String? = null,
    @SerialName("end_at") val endAt: String? = null,
    @SerialName("location_name") val locationName: String? = null,
    val address: String? = null,
    val other: String? = null,
)

@Serializable
data class UpdateReportInputDto(
    @SerialName("listing_id") val listingId: String,
    val email: String,
    val phone: String,
    @SerialName("change_type") val changeType: String,
    val description: String,
    @SerialName("proposed_data") val proposedData: ProposedDataDto? = null,
)

@Serializable
data class SubmittedDto(val id: String = "", val status: String = "")

@Serializable
data class PrivateContactDto(
    @SerialName("first_name") val firstName: String = "",
    @SerialName("last_name") val lastName: String = "",
    @SerialName("phone_e164") val phoneE164: String = "",
    @SerialName("phone_verified") val phoneVerified: Boolean = false,
    @SerialName("address_country_code") val addressCountryCode: String = "",
    @SerialName("address_city_id") val addressCityId: String = "",
    @SerialName("address_region_name") val addressRegionName: String = "",
    @SerialName("address_district_name") val addressDistrictName: String = "",
    @SerialName("address_well_known_place") val addressWellKnownPlace: String = "",
    @SerialName("address_street_type") val addressStreetType: String = "",
    @SerialName("address_street_name") val addressStreetName: String = "",
    @SerialName("address_street_number") val addressStreetNumber: String = "",
    @SerialName("address_building_name") val addressBuildingName: String = "",
    @SerialName("address_block_tower") val addressBlockTower: String = "",
    @SerialName("address_entrance_gate") val addressEntranceGate: String = "",
    @SerialName("address_floor_number") val addressFloorNumber: String = "",
    @SerialName("address_unit_suite") val addressUnitSuite: String = "",
    @SerialName("address_postal_code") val addressPostalCode: String = "",
    @SerialName("address_po_box") val addressPOBox: String = "",
    @SerialName("address_nearby_landmark") val addressNearbyLandmark: String = "",
    @SerialName("address_landmark_details") val addressLandmarkDetails: String = "",
    @SerialName("address_written_directions") val addressWrittenDirections: String = "",
    @SerialName("address_access_instructions") val addressAccessInstructions: String = "",
    @SerialName("address_notes") val addressNotes: String = "",
    @SerialName("address_plus_code") val addressPlusCode: String = "",
    @SerialName("address_what3words") val addressWhat3Words: String = "",
)

@Serializable
data class PrivateContactInputDto(
    @SerialName("first_name") val firstName: String,
    @SerialName("last_name") val lastName: String,
    @SerialName("phone_e164") val phoneE164: String,
    @SerialName("address_country_code") val addressCountryCode: String,
    @SerialName("address_city_id") val addressCityId: String,
    @SerialName("address_region_name") val addressRegionName: String,
    @SerialName("address_district_name") val addressDistrictName: String,
    @SerialName("address_well_known_place") val addressWellKnownPlace: String,
    @SerialName("address_street_type") val addressStreetType: String,
    @SerialName("address_street_name") val addressStreetName: String,
    @SerialName("address_street_number") val addressStreetNumber: String,
    @SerialName("address_building_name") val addressBuildingName: String,
    @SerialName("address_block_tower") val addressBlockTower: String,
    @SerialName("address_entrance_gate") val addressEntranceGate: String,
    @SerialName("address_floor_number") val addressFloorNumber: String,
    @SerialName("address_unit_suite") val addressUnitSuite: String,
    @SerialName("address_postal_code") val addressPostalCode: String,
    @SerialName("address_po_box") val addressPOBox: String,
    @SerialName("address_nearby_landmark") val addressNearbyLandmark: String,
    @SerialName("address_landmark_details") val addressLandmarkDetails: String,
    @SerialName("address_written_directions") val addressWrittenDirections: String,
    @SerialName("address_access_instructions") val addressAccessInstructions: String,
    @SerialName("address_notes") val addressNotes: String,
    @SerialName("address_plus_code") val addressPlusCode: String,
    @SerialName("address_what3words") val addressWhat3Words: String,
)

/** PUT /users/me/profile replaces the whole public profile, so every field is required here. */
@Serializable
data class ProfileInputDto(
    @SerialName("display_name") val displayName: String,
    val bio: String,
    @SerialName("website_url") val websiteUrl: String,
)

@Serializable
data class NonceDto(val nonce: String, @SerialName("expires_in") val expiresIn: Int = 600)

/** The nonce is always sent: the server checks it against the ID token to stop token replay. */
@Serializable
data class GoogleLoginInput(@SerialName("id_token") val idToken: String, val nonce: String)

/** Why somebody deletes their account; the server keeps it without their name and email. */
@Serializable
data class LeavingFeedbackDto(val reason: String, val suggestion: String = "")

@Serializable
data class RefreshInput(@SerialName("refresh_token") val refreshToken: String)
