package online.eventeu.app.ui.publish

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import online.eventeu.app.R
import online.eventeu.app.data.db.ListingEntity
import online.eventeu.app.i18n.Languages
import online.eventeu.app.ui.account.SignInPrompt
import online.eventeu.app.ui.components.ListingCard
import online.eventeu.app.ui.components.ListingImage
import online.eventeu.app.ui.components.MessageState
import online.eventeu.app.ui.components.LuxuryEyebrow
import online.eventeu.app.ui.components.LuxuryPanel
import online.eventeu.app.ui.components.LuxurySectionHeading
import online.eventeu.app.ui.components.admissionLabel
import online.eventeu.app.ui.components.attendanceLabel
import online.eventeu.app.ui.components.listingTypeLabel
import online.eventeu.app.ui.components.localName
import online.eventeu.app.ui.map.LocationPickerDialog
import org.maplibre.android.geometry.LatLng
import java.time.ZoneId

private val TYPES = listOf("event", "announcement", "gathering", "call_for_participation")
private val ATTENDANCE = listOf("in_person", "online", "hybrid", "not_applicable")
private val ADMISSION = listOf("free", "paid", "donation", "invitation_only", "not_applicable")

/** Progressive publishing flow (spec §21.7). Publishing is free and unlimited. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublishScreen(
    editId: String? = null,
    onDone: (listingId: String) -> Unit,
    vm: PublishViewModel = viewModel(key = "publish-${editId ?: "new"}"),
) {
    val session by vm.session.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(editId, ui.categories) { if (editId != null && ui.categories.isNotEmpty()) vm.loadForEdit(editId) }

    if (session == null) {
        SignInPrompt(stringResource(R.string.sign_in_to_publish))
        return
    }
    if (ui.loading) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { CircularProgressIndicator() }
        return
    }
    ui.publishedId?.let { id ->
        MessageState(
            title = stringResource(if (editId != null) R.string.updated_success else R.string.published_success),
            icon = Icons.Outlined.CheckCircle,
            actionLabel = stringResource(R.string.view_listing),
            onAction = { vm.reset(); onDone(id) },
        )
        return
    }

    BackHandler(enabled = ui.step.ordinal > 0) { vm.back() }
    val err = errorTexts(ui)
    val d = ui.draft
    var addressDetailsExpanded by remember(d.editingId) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        LinearProgressIndicator(progress = { (ui.step.ordinal + 1f) / Step.entries.size }, modifier = Modifier.fillMaxWidth())
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            LuxuryEyebrow("EVENTEU  /  PUBLISH")
            LuxurySectionHeading(
                title = stringResource(ui.step.title()),
                supporting = stringResource(R.string.publish_step_supporting),
            )
            LuxuryPanel {
            when (ui.step) {
                Step.TYPE -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TYPES.forEach { t ->
                            FilterChip(selected = d.listingType == t, onClick = { vm.edit { it.copy(listingType = t) } }, label = { Text(stringResource(listingTypeLabel(t))) })
                        }
                    }
                    Dropdown(stringResource(R.string.field_category), ui.categories, ui.categories.firstOrNull { it.id == d.categoryId },
                        { it.localName() }, err["category_id"]) { vm.selectCategory(it) }
                    if (ui.subcategories.isNotEmpty()) {
                        Dropdown(stringResource(R.string.field_subcategory), ui.subcategories, ui.subcategories.firstOrNull { it.id == d.subcategoryId },
                            { it.translations[java.util.Locale.getDefault().language] ?: it.name }, err["subcategory_id"]) { vm.selectSubcategory(it) }
                    }
                    if (d.categoryIsOther || d.subcategoryIsOther) {
                        Field(d.customSubcategory, { v -> vm.edit { it.copy(customSubcategory = v) } }, stringResource(R.string.field_custom_subcategory), err["custom_subcategory_name"], 80)
                    }
                    Dropdown(stringResource(R.string.field_event_format), listOf("", "concert", "festival", "conference", "workshop", "exhibition", "sports", "theatre", "market", "screening", "other"), d.eventFormat, { if (it.isBlank()) "—" else it.replaceFirstChar { ch -> ch.uppercase() } }) { v -> vm.edit { it.copy(eventFormat = v) } }
                }
                Step.TEXT -> {
                    Field(d.title, { v -> vm.edit { it.copy(title = v) } }, stringResource(R.string.field_title), err["title"], 160)
                    Field(d.description, { v -> vm.edit { it.copy(description = v) } }, stringResource(R.string.field_description), err["description"], 10000, minLines = 6)
                    val langs = remember(ui.meta) { Languages.contentChoices(ui.meta?.languages.orEmpty().map { it.code }) }
                    Dropdown(stringResource(R.string.field_language), langs, langs.firstOrNull { it == d.languageCode }, { Languages.nativeName(it) }, err["language_code"]) { l ->
                        vm.edit { it.copy(languageCode = l) }
                    }
                    Field(d.tags, { v -> vm.edit { it.copy(tags = v) } }, stringResource(R.string.field_tags), err["tags"], 300, hint = stringResource(R.string.field_tags_hint))
                }
                Step.DATE -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = d.hasDates, onCheckedChange = { v -> vm.edit { it.copy(hasDates = v) } })
                        Spacer(Modifier.padding(4.dp))
                        Text(stringResource(R.string.has_dates))
                    }
                    if (d.hasDates) {
                        DateField(stringResource(R.string.field_start_date), d.startDate, err["start_at"]) { v ->
                            vm.edit { it.copy(startDate = v, endDate = it.endDate?.takeIf { e -> !e.isBefore(v) } ?: v) }
                        }
                        TimeField(stringResource(R.string.field_start_time), d.startTime, null) { v -> vm.edit { it.copy(startTime = v) } }
                        DateField(stringResource(R.string.field_end_date), d.endDate, null) { v -> vm.edit { it.copy(endDate = v) } }
                        TimeField(stringResource(R.string.field_end_time), d.endTime, err["end_at"]) { v -> vm.edit { it.copy(endTime = v) } }
                        TimeField(stringResource(R.string.field_door_time), d.doorTime, err["door_time"]) { v -> vm.edit { it.copy(doorTime = v) } }
                        Text(stringResource(R.string.max_future_days, ui.meta?.maxFutureDays ?: 365), style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text(stringResource(R.string.field_expiry), style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (ui.meta?.expiryChoicesDays ?: listOf(7, 14, 30, 60, 90, 180, 365)).forEach { days ->
                                FilterChip(selected = d.expiryDays == days, onClick = { vm.edit { it.copy(expiryDays = days) } },
                                    label = { Text(pluralStringResource(R.plurals.days, days, days)) })
                            }
                        }
                        err["expiry_days"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    }
                    Dropdown(stringResource(R.string.field_timezone), EUROPE_ZONES, d.timezone, { it }, err["timezone"]) { z -> vm.edit { it.copy(timezone = z) } }
                }
                Step.PLACE -> {
                    Dropdown(stringResource(R.string.field_attendance), ATTENDANCE, d.attendanceType, { stringResource(attendanceLabel(it)) }) { v -> vm.edit { it.copy(attendanceType = v) } }
                    Dropdown(stringResource(R.string.field_country), ui.countries, ui.countries.firstOrNull { it.code == d.countryCode }, { it.localName() }, err["country_code"]) { vm.selectCountry(it) }
                    Dropdown(stringResource(R.string.field_city), ui.cities, ui.cities.firstOrNull { it.id == d.cityId }, { it.name }, err["city_id"]) { city ->
                        vm.edit { it.copy(cityId = city.id, cityName = city.name) }
                    }
                    Field(d.locationName, { v -> vm.edit { it.copy(locationName = v) } }, stringResource(R.string.field_location_name), err["location_name"], 200)
                    Field(d.address, { v -> vm.edit { it.copy(address = v) } }, stringResource(R.string.field_address), err["address"], 300)
                    TextButton(
                        onClick = { addressDetailsExpanded = !addressDetailsExpanded },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(R.string.address_details) +
                                if (addressDetailsExpanded) "  −" else "  +",
                        )
                    }
                    if (addressDetailsExpanded) {
                        Text(stringResource(R.string.address_region), style = MaterialTheme.typography.labelLarge)
                        Field(d.regionName, { v -> vm.edit { it.copy(regionName = v) } }, stringResource(R.string.address_region), err["region_name"], 120)
                        Field(d.districtName, { v -> vm.edit { it.copy(districtName = v) } }, stringResource(R.string.address_district), err["district_name"], 120)
                        Field(d.wellKnownPlace, { v -> vm.edit { it.copy(wellKnownPlace = v) } }, stringResource(R.string.address_well_known_place), err["well_known_place"], 160)
                        Text(stringResource(R.string.address_street_name), style = MaterialTheme.typography.labelLarge)
                        Field(d.streetType, { v -> vm.edit { it.copy(streetType = v) } }, stringResource(R.string.address_street_type), err["street_type"], 40)
                        Field(d.streetName, { v -> vm.edit { it.copy(streetName = v) } }, stringResource(R.string.address_street_name), err["street_name"], 160)
                        Field(d.streetNumber, { v -> vm.edit { it.copy(streetNumber = v) } }, stringResource(R.string.address_street_number), err["street_number"], 40)
                        Field(d.buildingName, { v -> vm.edit { it.copy(buildingName = v) } }, stringResource(R.string.address_building_name), err["building_name"], 160)
                        Field(d.blockTower, { v -> vm.edit { it.copy(blockTower = v) } }, stringResource(R.string.address_block_tower), err["block_tower"], 80)
                        Field(d.entranceGate, { v -> vm.edit { it.copy(entranceGate = v) } }, stringResource(R.string.address_entrance_gate), err["entrance_gate"], 80)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f)) {
                                Field(d.floor, { v -> vm.edit { it.copy(floor = v) } }, stringResource(R.string.address_floor), err["floor"], 40)
                            }
                            Column(Modifier.weight(1f)) {
                                Field(d.unitSuite, { v -> vm.edit { it.copy(unitSuite = v) } }, stringResource(R.string.address_unit_suite), err["unit_suite"], 40)
                            }
                        }
                        Field(d.postalCode, { v -> vm.edit { it.copy(postalCode = v) } }, stringResource(R.string.address_postal_code), err["postal_code"], 24)
                        Field(d.poBox, { v -> vm.edit { it.copy(poBox = v) } }, stringResource(R.string.address_po_box), err["po_box"], 40)
                        Text(stringResource(R.string.address_nearby_landmark), style = MaterialTheme.typography.labelLarge)
                        Field(d.nearbyLandmark, { v -> vm.edit { it.copy(nearbyLandmark = v) } }, stringResource(R.string.address_nearby_landmark), err["nearby_landmark"], 160)
                        Field(d.landmarkDetails, { v -> vm.edit { it.copy(landmarkDetails = v) } }, stringResource(R.string.address_landmark_details), err["landmark_details"], 1000, minLines = 2)
                        Field(d.writtenDirections, { v -> vm.edit { it.copy(writtenDirections = v) } }, stringResource(R.string.address_written_directions), err["written_directions"], 2000, minLines = 3)
                        Field(d.accessInstructions, { v -> vm.edit { it.copy(accessInstructions = v) } }, stringResource(R.string.address_access_instructions), err["access_instructions"], 1000, minLines = 2)
                        Field(d.addressNotes, { v -> vm.edit { it.copy(addressNotes = v) } }, stringResource(R.string.address_notes), err["address_notes"], 1000, minLines = 2)
                        Field(d.plusCode, { v -> vm.edit { it.copy(plusCode = v) } }, stringResource(R.string.address_plus_code), err["plus_code"], 32)
                        Field(d.what3wordsAddress, { v -> vm.edit { it.copy(what3wordsAddress = v.trim().lowercase()) } }, stringResource(R.string.address_what3words), err["what3words_address"], 64)
                    }
                    Dropdown(stringResource(R.string.field_admission), ADMISSION, d.admissionType, { stringResource(admissionLabel(it)) }) { v -> vm.edit { it.copy(admissionType = v) } }
                }
                Step.DETAILS -> {
                    Field(d.minimumAge, { v -> vm.edit { it.copy(minimumAge = v) } }, stringResource(R.string.field_minimum_age), err["minimum_age"], 3, keyboard = KeyboardType.Number)
                    Field(d.ageRestrictionNote, { v -> vm.edit { it.copy(ageRestrictionNote = v) } }, stringResource(R.string.field_age_note), maxLength = 1000)
                    Dropdown(stringResource(R.string.field_indoor_outdoor), listOf("unknown", "indoor", "outdoor", "both"), d.indoorOutdoor, { it }) { v -> vm.edit { it.copy(indoorOutdoor = v) } }
                    Dropdown(stringResource(R.string.field_parking), listOf("unknown", "true", "false"), d.parkingAvailable.ifBlank { "unknown" }, { if (it == "true") stringResource(R.string.yes) else if (it == "false") stringResource(R.string.no) else stringResource(R.string.unknown) }) { v -> vm.edit { it.copy(parkingAvailable = if (v == "unknown") "" else v) } }
                    Dropdown(stringResource(R.string.field_wheelchair), listOf("unknown", "true", "false"), d.wheelchairAccessible.ifBlank { "unknown" }, { if (it == "true") stringResource(R.string.yes) else if (it == "false") stringResource(R.string.no) else stringResource(R.string.unknown) }) { v -> vm.edit { it.copy(wheelchairAccessible = if (v == "unknown") "" else v) } }
                    Field(d.publicTransportInfo, { v -> vm.edit { it.copy(publicTransportInfo = v) } }, stringResource(R.string.field_public_transport), maxLength = 2000, minLines = 2)
                    Field(d.venueFacilities, { v -> vm.edit { it.copy(venueFacilities = v) } }, stringResource(R.string.field_venue_facilities), maxLength = 1500)
                }
                Step.MAP -> MapStep(ui, vm)
                Step.LINKS -> {
                    Field(d.organizerName, { v -> vm.edit { it.copy(organizerName = v) } }, stringResource(R.string.field_organizer), err["organizer_name"], 200)
                    Field(d.websiteUrl, { v -> vm.edit { it.copy(websiteUrl = v) } }, stringResource(R.string.field_website), err["website_url"], 500, keyboard = KeyboardType.Uri)
                    Field(d.registrationUrl, { v -> vm.edit { it.copy(registrationUrl = v) } }, stringResource(R.string.field_registration), err["registration_url"], 500, keyboard = KeyboardType.Uri)
                    Field(d.ticketUrl, { v -> vm.edit { it.copy(ticketUrl = v) } }, stringResource(R.string.field_tickets), err["ticket_url"], 500, keyboard = KeyboardType.Uri,
                        hint = stringResource(R.string.field_tickets_hint))
                    Dropdown(stringResource(R.string.field_sales_status), listOf("unknown", "not_on_sale", "on_sale", "sold_out", "sales_ended", "cancelled"), d.salesStatus, { it }) { v -> vm.edit { it.copy(salesStatus = v) } }
                    Field(d.refundPolicy, { v -> vm.edit { it.copy(refundPolicy = v) } }, stringResource(R.string.field_refund_policy), maxLength = 4000, minLines = 2)
                    Field(d.contactEmail, { v -> vm.edit { it.copy(contactEmail = v) } }, stringResource(R.string.field_contact_email), maxLength = 254, keyboard = KeyboardType.Email)
                    Field(d.contactPhone, { v -> vm.edit { it.copy(contactPhone = v) } }, stringResource(R.string.field_contact_phone), maxLength = 40, keyboard = KeyboardType.Phone)
                    Field(d.contactWhatsApp, { v -> vm.edit { it.copy(contactWhatsApp = v) } }, stringResource(R.string.field_contact_whatsapp), maxLength = 40, keyboard = KeyboardType.Phone)
                }
                Step.IMAGE -> ImageStep(ui, vm)
                Step.PREVIEW -> {
                    Text(stringResource(R.string.preview_hint), style = MaterialTheme.typography.bodyMedium)
                    ListingCard(d.toPreview(ui), onClick = {}, featured = d.imageUrl != null)
                    if (ui.serverErrors.isNotEmpty() || ui.submitError != null || ui.submitFailed) {
                        Text(ui.submitError ?: stringResource(R.string.error_generic), color = MaterialTheme.colorScheme.error)
                        ui.serverErrors.forEach { (k, v) ->
                            TextButton(onClick = { vm.goTo(DraftValidator.stepOf(k)) }) { Text("$k: $v") }
                        }
                    }
                }
            }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (ui.step.ordinal > 0) OutlinedButton(onClick = { vm.back() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.back)) }
            if (ui.step == Step.PREVIEW) {
                Button(onClick = vm::submit, enabled = !ui.submitting && !ui.uploading, modifier = Modifier.weight(1f)) {
                    Text(stringResource(if (d.editingId != null) R.string.save_changes else R.string.publish))
                }
            } else {
                Button(onClick = vm::next, enabled = !ui.uploading, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.next)) }
            }
        }
    }
}

@Composable
private fun MapStep(ui: PublishUi, vm: PublishViewModel) {
    val d = ui.draft
    var open by remember { mutableStateOf(false) }
    Text(stringResource(R.string.location_optional_hint), style = MaterialTheme.typography.bodyMedium)
    if (d.latitude != null && d.longitude != null) {
        Text("%.5f, %.5f".format(java.util.Locale.ROOT, d.latitude, d.longitude), style = MaterialTheme.typography.bodySmall)
    }
    val styleUrl = ui.meta?.map?.styleUrl.orEmpty()
    if (styleUrl.isBlank()) {
        Text(stringResource(R.string.map_unavailable), color = MaterialTheme.colorScheme.error)
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { open = true }) { Text(stringResource(R.string.pick_on_map)) }
            if (d.latitude != null) OutlinedButton(onClick = { vm.edit { it.copy(latitude = null, longitude = null) } }) { Text(stringResource(R.string.clear_location)) }
        }
    }
    if (open) {
        val city = ui.cities.firstOrNull { it.id == d.cityId }
        LocationPickerDialog(
            styleUrl = styleUrl,
            initial = if (d.latitude != null && d.longitude != null) LatLng(d.latitude, d.longitude) else null,
            fallbackCenter = if (city?.latitude != null && city.longitude != null) LatLng(city.latitude, city.longitude) else null,
            onDismiss = { open = false },
            onPicked = { lat, lng -> open = false; vm.edit { it.copy(latitude = lat, longitude = lng) } },
        )
    }
}

@Composable
private fun ImageStep(ui: PublishUi, vm: PublishViewModel) {
    val d = ui.draft
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(vm::attachImage) }
    Text(stringResource(R.string.image_hint), style = MaterialTheme.typography.bodyMedium)
    ListingImage(d.imageUrl ?: d.remoteImageUrl.takeIf { it.isNotBlank() }, d.listingType, Modifier.fillMaxWidth().height(200.dp).clip(MaterialTheme.shapes.medium))
    if (ui.uploading) LinearProgressIndicator(Modifier.fillMaxWidth())
    ui.imageError?.let {
        Text(
            when (it) {
                "too_small" -> stringResource(R.string.image_too_small)
                "failed" -> stringResource(R.string.upload_failed)
                else -> it
            },
            color = MaterialTheme.colorScheme.error,
        )
    }
    Field(d.remoteImageUrl, { value ->
        vm.edit { old ->
            val url = value.trim()
            old.copy(remoteImageUrl = url, imageUrl = url.ifBlank { if (old.imageId != null) old.imageUrl else null },
                imageId = if (url.isNotBlank()) null else old.imageId,
                removeImage = if (url.isNotBlank() && old.editingId != null) true else old.removeImage)
        }
    }, stringResource(R.string.field_remote_image_url), maxLength = 2048, keyboard = KeyboardType.Uri)
    Field(d.remoteImageAltText, { v -> vm.edit { it.copy(remoteImageAltText = v) } }, stringResource(R.string.field_image_alt), maxLength = 500)
    Field(d.remoteImageCaption, { v -> vm.edit { it.copy(remoteImageCaption = v) } }, stringResource(R.string.field_image_caption), maxLength = 1000)
    Field(d.imageAltText, { v -> vm.edit { it.copy(imageAltText = v) } }, stringResource(R.string.field_uploaded_image_alt), maxLength = 500)
    Field(d.imageCaption, { v -> vm.edit { it.copy(imageCaption = v) } }, stringResource(R.string.field_uploaded_image_caption), maxLength = 1000)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(enabled = !ui.uploading, onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            Text(stringResource(if (d.imageUrl == null) R.string.add_image else R.string.change_image))
        }
        if (d.imageUrl != null || d.remoteImageUrl.isNotBlank()) OutlinedButton(onClick = vm::removeImage) { Text(stringResource(R.string.remove_image)) }
    }
}

@Composable
private fun errorTexts(ui: PublishUi): Map<String, String> {
    val out = mutableMapOf<String, String>()
    ui.errors.forEach { (k, e) ->
        out[k] = when (e) {
            DraftError.REQUIRED -> stringResource(R.string.error_required)
            DraftError.TITLE_LENGTH -> stringResource(R.string.error_title_length)
            DraftError.DESCRIPTION_LENGTH -> stringResource(R.string.error_description_length)
            DraftError.END_BEFORE_START -> stringResource(R.string.error_end_before_start)
            DraftError.START_IN_PAST -> stringResource(R.string.error_start_in_past)
            DraftError.TOO_FAR_AHEAD -> stringResource(R.string.max_future_days, ui.meta?.maxFutureDays ?: 365)
            DraftError.INVALID_URL -> stringResource(R.string.error_url)
            DraftError.INVALID_TIMEZONE -> stringResource(R.string.error_required)
            DraftError.EXPIRY_REQUIRED -> stringResource(R.string.error_expiry)
            DraftError.INVALID_AGE -> stringResource(R.string.error_age)
        }
    }
    out.putAll(ui.serverErrors.filterKeys { it !in out })
    return out
}

private fun Step.title() = when (this) {
    Step.TYPE -> R.string.step_type
    Step.TEXT -> R.string.step_text
    Step.DATE -> R.string.step_date
    Step.PLACE -> R.string.step_location
    Step.DETAILS -> R.string.step_details
    Step.MAP -> R.string.step_map
    Step.LINKS -> R.string.step_links
    Step.IMAGE -> R.string.step_image
    Step.PREVIEW -> R.string.step_preview
}

private fun Draft.toPreview(ui: PublishUi): ListingEntity {
    val now = System.currentTimeMillis()
    return ListingEntity(
        id = editingId ?: "preview", slug = "", creatorType = "user", lifecycle = "ordinary", listingType = listingType,
        categoryId = categoryId, categoryName = ui.categories.firstOrNull { it.id == categoryId }?.localName().orEmpty(),
        subcategoryName = null, customSubcategoryName = customSubcategory.ifBlank { null }, title = title, description = description,
        languageCode = languageCode, countryCode = countryCode, countryName = countryName, cityId = cityId.ifBlank { null },
        cityName = cityName.ifBlank { null }, locationName = locationName, address = address,
        regionName = regionName, districtName = districtName, wellKnownPlace = wellKnownPlace,
        streetType = streetType, streetName = streetName, streetNumber = streetNumber,
        buildingName = buildingName, blockTower = blockTower, entranceGate = entranceGate,
        floor = floor, unitSuite = unitSuite, postalCode = postalCode, poBox = poBox,
        nearbyLandmark = nearbyLandmark, landmarkDetails = landmarkDetails,
        writtenDirections = writtenDirections, accessInstructions = accessInstructions, addressNotes = addressNotes,
        plusCode = plusCode, what3wordsAddress = what3wordsAddress,
        latitude = latitude, longitude = longitude,
        startAt = if (hasDates) startInstant()?.toEpochMilli() else null, endAt = if (hasDates) endInstant()?.toEpochMilli() else null,
        timezone = timezone, attendanceType = attendanceType, admissionType = admissionType, websiteUrl = null, registrationUrl = null,
        ticketUrl = null, organizerName = organizerName.ifBlank { null }, publisherName = "", imageUrl = imageUrl, imageWidth = 0,
        imageHeight = 0, tags = tagList().joinToString(","), expiresAt = null, createdAt = now, updatedAt = now, occurrenceId = null,
        synced = false, cachedAt = now,
    )
}

/** IANA zones for European countries; the device zone is included if missing. */
private val EUROPE_ZONES: List<String> = (ZoneId.getAvailableZoneIds().filter { it.startsWith("Europe/") || it.startsWith("Atlantic/") } +
    ZoneId.systemDefault().id).distinct().sorted()
