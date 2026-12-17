package online.eventeu.app.ui.publish

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import online.eventeu.app.R
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.api.CityDto
import online.eventeu.app.data.api.CountryDto
import online.eventeu.app.ui.components.localName

private val locationAttendanceTypes = listOf("in_person", "online", "hybrid", "not_applicable")
private val locationAdmissionTypes = listOf("free", "paid", "donation", "invitation_only", "not_applicable")

/** Fourth step of the real publishing flow; all edits update the submitted Draft. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublishLocationStep(
    ui: PublishUi,
    vm: PublishViewModel,
    errors: Map<String, String>,
) {
    val draft = ui.draft
    val adsAllowed = rememberAdsAllowed()
    var countryQuery by remember { mutableStateOf("") }
    var cityQuery by remember { mutableStateOf("") }
    var newCityName by remember { mutableStateOf("") }
    var showAddCity by remember { mutableStateOf(false) }

    LaunchedEffect(ui.cityAddSuccess) {
        if (ui.cityAddSuccess) {
            newCityName = ""
            cityQuery = ""
            showAddCity = false
        }
    }

    val filteredCountries = remember(ui.countries, countryQuery) {
        ui.countries.filter {
            val q = countryQuery.trim()
            q.isEmpty() || it.name.contains(q, true) || it.localName().contains(q, true) || it.code.contains(q, true)
        }
    }
    val filteredCities = remember(ui.cities, cityQuery) {
        ui.cities.filter {
            val q = cityQuery.trim()
            q.isEmpty() || it.name.contains(q, true) || it.localizedNames.values.any { label -> label.contains(q, true) }
        }
    }
    val selectedCountry = ui.countries.firstOrNull { it.code == draft.countryCode }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = vm::back, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.publish_back_to_step_three))
                        }
                        Text(
                            stringResource(R.string.publish_step_progress, 4, Step.entries.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(40.dp))
                    }
                    LinearProgressIndicator(
                        progress = { 0.44f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Text(
                        stringResource(R.string.publish_location_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = vm::back, modifier = Modifier.height(48.dp)) {
                            Text(stringResource(R.string.back), color = MaterialTheme.colorScheme.onSurface)
                        }
                        Button(
                            onClick = vm::next,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text(stringResource(R.string.publish_next_map_pin), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(stringResource(R.string.field_country), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                OutlinedTextField(
                    value = countryQuery,
                    onValueChange = { countryQuery = it },
                    placeholder = { Text(stringResource(R.string.publish_country_search_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Surface(
                    Modifier.fillMaxWidth().heightIn(max = 180.dp),
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    when {
                        ui.countries.isEmpty() -> Text(stringResource(R.string.publish_no_countries), Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        filteredCountries.isEmpty() -> Text(stringResource(R.string.publish_no_countries), Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else -> LazyColumn {
                            items(filteredCountries, key = { it.code }) { country ->
                                LocationReferenceRow(
                                    label = country.localName(),
                                    selected = country.code == draft.countryCode,
                                    onClick = {
                                        countryQuery = ""
                                        cityQuery = ""
                                        newCityName = ""
                                        showAddCity = false
                                        vm.selectCountry(country)
                                    },
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
                errors["country_code"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.field_city), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                    TextButton(onClick = { showAddCity = !showAddCity }) {
                        Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.publish_add_city))
                    }
                }
                AnimatedVisibility(visible = showAddCity) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = newCityName,
                            onValueChange = { newCityName = it },
                            placeholder = { Text(stringResource(R.string.publish_add_city_name_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            supportingText = { Text(stringResource(R.string.publish_shared_city_note)) },
                        )
                        Button(
                            onClick = { vm.addCity(newCityName) },
                            enabled = !ui.addingCity && newCityName.trim().length in 2..80 && selectedCountry != null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (ui.addingCity) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(stringResource(R.string.publish_add_city_to_shared))
                        }
                        ui.cityAddError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                        if (ui.cityAddSuccess) {
                            Text(stringResource(R.string.publish_city_added_shared), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                OutlinedTextField(
                    value = cityQuery,
                    onValueChange = { cityQuery = it },
                    placeholder = { Text(stringResource(R.string.publish_city_search_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Surface(
                    Modifier.fillMaxWidth().heightIn(max = 170.dp),
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    when {
                        ui.cities.isEmpty() -> Text(stringResource(R.string.publish_no_cities), Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        filteredCities.isEmpty() -> Text(stringResource(R.string.publish_no_cities), Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else -> LazyColumn {
                            items(filteredCities, key = { it.id }) { city ->
                                LocationReferenceRow(
                                    label = city.localizedNames[java.util.Locale.getDefault().language] ?: city.name,
                                    selected = city.id == draft.cityId,
                                    onClick = {
                                        cityQuery = ""
                                        newCityName = ""
                                        showAddCity = false
                                        vm.edit { it.copy(cityId = city.id, cityName = city.name) }
                                    },
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
                errors["city_id"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }

            PublishLocationField(
                label = stringResource(R.string.field_location_name),
                value = draft.locationName,
                onValueChange = { v -> vm.edit { it.copy(locationName = v) } },
                error = errors["location_name"],
                optional = true,
            )
            PublishLocationField(
                label = stringResource(R.string.field_address),
                value = draft.address,
                onValueChange = { v -> vm.edit { it.copy(address = v) } },
                error = errors["address"],
                optional = true,
            )

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(stringResource(R.string.publish_attendance_type), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    locationAttendanceTypes.forEach { option ->
                        FilterChip(
                            selected = draft.attendanceType == option,
                            onClick = { vm.edit { it.copy(attendanceType = option) } },
                            label = { Text(stringResource(online.eventeu.app.ui.components.attendanceLabel(option))) },
                            shape = CircleShape,
                        )
                    }
                }
                errors["attendance_type"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(stringResource(R.string.publish_admission_type), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    locationAdmissionTypes.forEach { option ->
                        FilterChip(
                            selected = draft.admissionType == option,
                            onClick = { vm.edit { it.copy(admissionType = option) } },
                            label = { Text(stringResource(online.eventeu.app.ui.components.admissionLabel(option))) },
                            shape = CircleShape,
                        )
                    }
                }
                errors["admission_type"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }

            if (adsAllowed) BannerAd(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun LocationReferenceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 46.dp).clickable(onClick = onClick)
            .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .42f) else MaterialTheme.colorScheme.surface)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun PublishLocationField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: String?,
    optional: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            if (optional) "$label (optional)" else label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
            isError = error != null,
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}
