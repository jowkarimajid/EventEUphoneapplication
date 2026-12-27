package online.eventeu.app.ui.scope

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBackIos
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.CircularProgressIndicator
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.EventEuApp
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.AppSettings
import online.eventeu.app.data.api.CityDto
import online.eventeu.app.data.api.CountryDto
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.errorCode
import online.eventeu.app.data.log.withCode
import online.eventeu.app.data.resultOf
import online.eventeu.app.ui.components.localName
import kotlinx.coroutines.flow.first

/**
 * Full-screen scope editor backed by the existing reference API and Room cache.
 * Custom city names are discovery text refinements, not new canonical backend city records.
 */
@Composable
fun GeographicScopeScreen(
    initialCountryCode: String? = null,
    initialCityId: String? = null,
    onBack: () -> Unit,
    onApply: (country: CountryDto?, city: CityDto?, customCityQuery: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val container = (context.applicationContext as EventEuApp).container
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val adsAllowed = rememberAdsAllowed()

    var countries by remember { mutableStateOf<List<CountryDto>>(emptyList()) }
    var cities by remember { mutableStateOf<List<CityDto>>(emptyList()) }
    var selectedCountry by remember { mutableStateOf<CountryDto?>(null) }
    var selectedCity by remember { mutableStateOf<CityDto?>(null) }
    var countryQuery by remember { mutableStateOf("") }
    var cityQuery by remember { mutableStateOf("") }
    var newCityInput by remember { mutableStateOf("") }
    var showAddCityBox by remember { mutableStateOf(false) }
    var loadingCountries by remember { mutableStateOf(true) }
    var loadingCities by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<ErrorCode?>(null) }
    var savedCityId by remember { mutableStateOf(initialCityId) }
    var countrySuggestionsOpen by remember { mutableStateOf(false) }
    var citySuggestionsOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val savedSettings = container.settings.settings.first()
        savedCityId = initialCityId ?: savedSettings.cityId
        val result = resultOf { container.reference.countries() }
        countries = result.getOrDefault(emptyList())
        error = result.exceptionOrNull()?.let { errorCode(ErrorCode.PLACES_AND_CATEGORIES, it) }
        loadingCountries = false
        val savedCode = initialCountryCode ?: savedSettings.country
        selectedCountry = if (savedCode == AppSettings.ALL_COUNTRIES) null else (
            countries.firstOrNull { it.code == savedCode }
                ?: countries.firstOrNull { it.code.equals("AT", true) }
                ?: countries.firstOrNull()
        )
        countryQuery = selectedCountry?.localName() ?: "All countries"
    }

    LaunchedEffect(selectedCountry?.code) {
        val country = selectedCountry
        if (country == null) {
            cities = emptyList()
            selectedCity = null
            cityQuery = "All cities"
            citySuggestionsOpen = false
            newCityInput = ""
            showAddCityBox = false
            loadingCities = false
            return@LaunchedEffect
        }
        loadingCities = true
        val result = resultOf { container.reference.cities(country.code) }
        cities = result.getOrDefault(emptyList())
        result.onFailure { error = errorCode(ErrorCode.PLACES_AND_CATEGORIES, it) }
        selectedCity = cities.firstOrNull { it.id == savedCityId }
        cityQuery = selectedCity?.let { it.localizedNames[java.util.Locale.getDefault().language] ?: it.name } ?: "All cities"
        loadingCities = false
    }

    val filteredCountries = remember(countries, countryQuery) {
        countries.filter {
            val q = countryQuery.trim()
            q.isEmpty() || it.name.contains(q, true) || it.localName().contains(q, true) || it.code.contains(q, true)
        }
    }
    val filteredCities = remember(cities, cityQuery) {
        cities.filter {
            val q = cityQuery.trim()
            q.isEmpty() || it.name.contains(q, true) || it.localizedNames.values.any { localized -> localized.contains(q, true) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBackIos, contentDescription = "Back to Discover")
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Geographic Scope", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Discovery region only — not the event venue address",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            if (adsAllowed) Surface(color = MaterialTheme.colorScheme.background) {
                Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    BannerAd(Modifier.fillMaxWidth())
                }
            }
        },
    ) { innerPadding ->
        Column(
            Modifier.fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Outlined.Public, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Current scope", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (selectedCountry == null) "All countries · All cities" else listOfNotNull(selectedCountry?.localName(), selectedCity?.name ?: newCityInput.trim().takeIf { it.isNotEmpty() } ?: "All cities").joinToString(" · "),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onBack) { Text("Cancel") }
                    TextButton(
                        enabled = !loadingCountries && !loadingCities && !countrySuggestionsOpen && (selectedCountry?.let { countryQuery.equals(it.localName(), ignoreCase = true) } ?: true),
                        onClick = {
                            val country = selectedCountry
                            val typedCity = if (country == null) null else newCityInput.trim().takeIf { it.isNotEmpty() }
                                ?: cityQuery.trim().takeIf { it.isNotEmpty() && !it.equals("All cities", ignoreCase = true) }
                            val exactCity = typedCity?.let { query ->
                                cities.firstOrNull { city ->
                                    city.name.equals(query, true) || city.localizedNames.values.any { it.equals(query, true) }
                                }
                            }
                            val custom = typedCity?.takeIf { exactCity == null }
                            onApply(country, if (country == null) null else exactCity ?: selectedCity, custom)
                        },
                    ) { Text("Save", fontWeight = FontWeight.SemiBold) }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("1. Country (Europe)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                    Text("${countries.size} countries", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedTextField(
                    value = countryQuery,
                    onValueChange = { countryQuery = it; countrySuggestionsOpen = true },
                    placeholder = { Text("Search European country...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                )
                if (countrySuggestionsOpen && countryQuery.trim().isNotEmpty()) Surface(
                    Modifier.fillMaxWidth().heightIn(max = 210.dp),
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    when {
                        loadingCountries -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        else -> LazyColumn {
                            item(key = "all-countries") {
                                ScopeChoiceRow("All countries", selectedCountry == null) {
                                    selectedCountry = null
                                    countryQuery = "All countries"
                                    countrySuggestionsOpen = false
                                    selectedCity = null
                                    cityQuery = "All cities"
                                    citySuggestionsOpen = false
                                    newCityInput = ""
                                    showAddCityBox = false
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            if (filteredCountries.isEmpty()) {
                                item { Text("No countries found", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            } else items(filteredCountries, key = { it.code }) { country ->
                                ScopeChoiceRow(country.localName(), selectedCountry?.code == country.code) {
                                    selectedCountry = country
                                    countryQuery = country.localName()
                                    countrySuggestionsOpen = false
                                    selectedCity = null
                                    cityQuery = "All cities"
                                    citySuggestionsOpen = false
                                    newCityInput = ""
                                    showAddCityBox = false
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("2. City", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                    TextButton(enabled = selectedCountry != null, onClick = { showAddCityBox = !showAddCityBox }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                        Icon(Icons.Outlined.AddCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add city")
                    }
                }
                AnimatedVisibility(showAddCityBox) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCityInput,
                            onValueChange = { newCityInput = it; cityQuery = it; selectedCity = null },
                            placeholder = { Text("Enter a city to search...") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = { cityQuery = newCityInput.trim(); selectedCity = null },
                            enabled = newCityInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(52.dp),
                        ) { Text("Use") }
                    }
                }
                OutlinedTextField(
                    value = cityQuery,
                    onValueChange = { cityQuery = it; newCityInput = it; selectedCity = null; citySuggestionsOpen = true },
                    enabled = selectedCountry != null,
                    placeholder = { Text("Search city...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                )
                if (citySuggestionsOpen && cityQuery.trim().isNotEmpty()) Surface(
                    Modifier.fillMaxWidth().heightIn(max = 174.dp),
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    when {
                        loadingCities -> Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        selectedCountry == null -> ScopeChoiceRow("All cities", true) { selectedCity = null }
                        else -> LazyColumn {
                            item(key = "all-cities") {
                                ScopeChoiceRow("All cities", selectedCity == null && newCityInput.isBlank()) {
                                    selectedCity = null
                                    cityQuery = "All cities"
                                    citySuggestionsOpen = false
                                    newCityInput = ""
                                    showAddCityBox = false
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            if (filteredCities.isEmpty()) {
                                item { Text("No matching city. Use Add city to search this custom name.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            } else items(filteredCities, key = { it.id }) { city ->
                                ScopeChoiceRow(
                                    city.localizedNames[java.util.Locale.getDefault().language] ?: city.name,
                                    selectedCity?.id == city.id && newCityInput.isBlank(),
                                ) {
                                    selectedCity = city
                                    cityQuery = city.localizedNames[java.util.Locale.getDefault().language] ?: city.name
                                    citySuggestionsOpen = false
                                    newCityInput = ""
                                    showAddCityBox = false
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
            error?.let {
                Text(
                    "Some reference data could not be refreshed. Cached data may still be available.".withCode(it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ScopeChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick)
            .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .45f) else Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        if (selected) Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
    }
}
