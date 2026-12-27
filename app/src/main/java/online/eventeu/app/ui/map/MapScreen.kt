package online.eventeu.app.ui.map

import android.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import online.eventeu.app.ui.apple.Card
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.api.CityDto
import online.eventeu.app.data.api.CountryDto
import online.eventeu.app.data.api.ListingQuery
import online.eventeu.app.data.api.MapMarkerDto
import online.eventeu.app.data.db.DiscoverFilter
import online.eventeu.app.data.db.MapArea
import online.eventeu.app.data.db.parseTime
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.withCode
import online.eventeu.app.data.resultOf
import online.eventeu.app.ui.components.Dates
import online.eventeu.app.ui.components.MessageState
import online.eventeu.app.ui.components.admissionLabel
import online.eventeu.app.ui.components.listingTypeLabel
import online.eventeu.app.ui.components.localName
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

private const val SOURCE = "eventeu-listings"
private const val LAYER = "eventeu-listings-layer"
private const val MAX_MARKERS = 1000

private enum class MapDateFilter(val label: String) {
    ALL("Any time"),
    TODAY("Today"),
    THIS_WEEK("This week"),
    THIS_WEEKEND("This weekend"),
    THIS_MONTH("This month"),
    THIS_SEASON("This season"),
    THIS_YEAR("This year"),
    NEXT_YEAR("Next year"),
}

private fun MapDateFilter.range(zone: ZoneId, now: Instant = Instant.now()): Pair<String?, String?> {
    if (this == MapDateFilter.ALL) return null to null
    val today = now.atZone(zone).toLocalDate()
    fun start(day: LocalDate) = day.atStartOfDay(zone).toInstant()
    val (from, until) = when (this) {
        MapDateFilter.ALL -> return null to null
        MapDateFilter.TODAY -> today to today.plusDays(1)
        MapDateFilter.THIS_WEEK -> {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            monday to monday.plusWeeks(1)
        }
        MapDateFilter.THIS_WEEKEND -> {
            val friday = when (today.dayOfWeek) {
                DayOfWeek.SATURDAY, DayOfWeek.SUNDAY -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.FRIDAY))
                else -> today.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY))
            }
            val weekendStart = friday.atTime(18, 0).atZone(zone).toInstant()
            val effectiveStart = if (weekendStart.isBefore(now)) now else weekendStart
            return effectiveStart.toString() to start(friday.plusDays(3)).toString()
        }
        MapDateFilter.THIS_MONTH -> {
            val month = YearMonth.from(today)
            month.atDay(1) to month.plusMonths(1).atDay(1)
        }
        MapDateFilter.THIS_SEASON -> {
            val firstMonth = ((today.monthValue - 1) / 3) * 3 + 1
            val quarter = YearMonth.of(today.year, firstMonth)
            quarter.atDay(1) to quarter.plusMonths(3).atDay(1)
        }
        MapDateFilter.THIS_YEAR -> LocalDate.of(today.year, 1, 1) to LocalDate.of(today.year + 1, 1, 1)
        MapDateFilter.NEXT_YEAR -> LocalDate.of(today.year + 1, 1, 1) to LocalDate.of(today.year + 2, 1, 1)
    }
    return start(from).toString() to start(until).toString()
}

/**
 * Europe-wide discovery map. Country, city and time filters are independent and are applied
 * to the viewport query; with both location filters set to All, markers from every country
 * in the visible map area are returned.
 */
@Composable
fun MapScreen(
    onOpen: (String) -> Unit,
    onOpenScope: () -> Unit = {},
    onOpenFilters: () -> Unit = {},
    focusLat: Double? = null,
    focusLng: Double? = null,
) {
    val c = (LocalContext.current.applicationContext as EventEuApp).container
    val markerColor = MaterialTheme.colorScheme.primary.toArgb()
    val adsAllowed = rememberAdsAllowed()

    var countries by remember { mutableStateOf<List<CountryDto>>(emptyList()) }
    var cities by remember { mutableStateOf<List<CityDto>>(emptyList()) }
    var selectedCountryCode by remember { mutableStateOf<String?>(null) }
    var selectedCityId by remember { mutableStateOf<String?>(null) }
    var selectedWhen by remember { mutableStateOf(MapDateFilter.ALL) }
    var pinnedCount by remember { mutableStateOf(0) }
    var refreshViewport by remember { mutableStateOf<(() -> Unit)?>(null) }
    var styleUrl by remember { mutableStateOf<String?>(null) }
    var tileUrl by remember { mutableStateOf<String?>(null) }
    var mapAttribution by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<MapMarkerDto?>(null) }
    var truncated by remember { mutableStateOf(false) }
    var activeMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var mapMenuExpanded by remember { mutableStateOf(true) }
    // A map opened from a listing stays on that place until another country or city is chosen.
    var followFilters by remember { mutableStateOf(focusLat == null || focusLng == null) }
    /** Why there is no map to show. */
    var mapError by remember { mutableStateOf<ErrorCode?>(null) }
    val scope = rememberCoroutineScope()
    var queryJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
        val config = resultOf { c.reference.meta().map }
            .onFailure { mapError = c.errors.record(ErrorCode.MAP, it) }.getOrNull()
        if (config != null && config.styleUrl.isNullOrBlank() && config.tileUrl.isNullOrBlank()) {
            c.errors.add(ErrorCode.MAP_NOT_CONFIGURED)
            mapError = ErrorCode.MAP_NOT_CONFIGURED
        }
        styleUrl = config?.styleUrl.orEmpty()
        tileUrl = config?.tileUrl.orEmpty()
        mapAttribution = config?.attribution.orEmpty()
        countries = resultOf { c.reference.countries() }.getOrDefault(emptyList())
        selectedCountryCode = c.settings.settings.first().countryCode
        loaded = true
    }

    LaunchedEffect(selectedCountryCode) {
        selectedCityId = null
        cities = if (selectedCountryCode == null) emptyList() else {
            resultOf { c.reference.cities(selectedCountryCode!!) }.getOrDefault(emptyList())
        }
    }

    LaunchedEffect(activeMap, selectedCountryCode, selectedCityId, cities) {
        val map = activeMap ?: return@LaunchedEffect
        if (!followFilters) return@LaunchedEffect
        val city = cities.firstOrNull { it.id == selectedCityId }
        if (city?.latitude != null && city.longitude != null) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(city.latitude, city.longitude), 11.0))
        } else if (selectedCountryCode != null) {
            val located = cities.mapNotNull { item ->
                if (item.latitude != null && item.longitude != null) LatLng(item.latitude, item.longitude) else null
            }
            if (located.isNotEmpty()) {
                val center = LatLng(located.map { it.latitude }.average(), located.map { it.longitude }.average())
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(center, 5.5))
            }
        } else if (focusLat == null || focusLng == null) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(50.0, 10.0), 2.2))
        }
    }

    val currentCountry by rememberUpdatedState(selectedCountryCode)
    val currentCity by rememberUpdatedState(selectedCityId)
    val dateRange = selectedWhen.range(ZoneId.systemDefault())
    val currentFrom by rememberUpdatedState(dateRange.first)
    val currentTo by rememberUpdatedState(dateRange.second)

    val url = styleUrl
    val tiles = tileUrl
    if (!loaded) return
    if (url.isNullOrBlank() && tiles.isNullOrBlank()) {
        MessageState(stringResource(R.string.map_unavailable).withCode(mapError), stringResource(R.string.map_unavailable_hint), Icons.Outlined.Map)
        return
    }

    val countryLabel = countries.firstOrNull { it.code == selectedCountryCode }?.localName() ?: "All countries"
    val cityLabel = cities.firstOrNull { it.id == selectedCityId }?.let { it.localizedNames[java.util.Locale.getDefault().language] ?: it.name } ?: "All cities"

    Box(Modifier.fillMaxSize()) {
        MapLibreView(
            styleUrl = url,
            tileUrl = tiles,
            attribution = mapAttribution,
            modifier = Modifier.fillMaxSize(),
        ) { map, style ->
            activeMap = map
            style.addSource(GeoJsonSource(SOURCE, FeatureCollection.fromFeatures(emptyList())))
            style.addLayer(
                CircleLayer(LAYER, SOURCE).withProperties(
                    PropertyFactory.circleRadius(8f),
                    PropertyFactory.circleColor(markerColor),
                    PropertyFactory.circleStrokeWidth(2f),
                    PropertyFactory.circleStrokeColor(Color.WHITE),
                ),
            )
            scope.launch {
                val target = when {
                    focusLat != null && focusLng != null -> LatLng(focusLat, focusLng) to 14.0
                    else -> LatLng(50.0, 10.0) to 2.2
                }
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(target.first, target.second))
            }
            refreshViewport = {
                queryJob?.cancel()
                queryJob = scope.launch {
                    delay(250)
                    val (markers, cut) = loadMarkers(c, map, currentCountry, currentCity, currentFrom, currentTo)
                    truncated = cut
                    pinnedCount = markers.size
                    style.getSourceAs<GeoJsonSource>(SOURCE)?.setGeoJson(
                        FeatureCollection.fromFeatures(markers.map { it.toFeature() }),
                    )
                    markerCache = markers.associateBy { it.id }
                }
            }
            map.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                    mapMenuExpanded = false
                }
            }
            map.addOnCameraIdleListener { refreshViewport?.invoke() }
            map.addOnMapClickListener { point ->
                val hit = map.queryRenderedFeatures(map.projection.toScreenLocation(point), LAYER).firstOrNull()
                selected = hit?.getStringProperty("id")?.let { markerCache[it] }
                hit != null
            }
        }

        if (mapMenuExpanded) {
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(12.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                border = androidx.compose.foundation.BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Map · EventEU", style = MaterialTheme.typography.titleLarge)
                            Text(
                                if (selectedCountryCode == null) "Events across all countries" else countryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            onClick = onOpenFilters,
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Tune, contentDescription = null)
                                Text("Filters", Modifier.padding(start = 5.dp), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Surface(
                            onClick = { mapMenuExpanded = false },
                            modifier = Modifier.padding(start = 6.dp),
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Text("−", Modifier.padding(horizontal = 12.dp, vertical = 5.dp), style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterDropdown(
                            title = "Country",
                            selectedLabel = countryLabel,
                            selectedValue = selectedCountryCode,
                            options = listOf("All countries" to null) + countries.map { it.localName() to it.code },
                            onSelect = {
                                followFilters = true
                                selectedCountryCode = it
                                selectedCityId = null
                                if (it == null) activeMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(50.0, 10.0), 3.5))
                            },
                            searchable = true,
                            modifier = Modifier.weight(1f),
                        )
                        FilterDropdown(
                            title = "City",
                            selectedLabel = cityLabel,
                            selectedValue = selectedCityId,
                            options = listOf("All cities" to null) + cities.map { (it.localizedNames[java.util.Locale.getDefault().language] ?: it.name) to it.id },
                            onSelect = { followFilters = true; selectedCityId = it },
                            searchable = true,
                            modifier = Modifier.weight(1f),
                        )
                        FilterDropdown(
                            title = "Time",
                            selectedLabel = selectedWhen.label,
                            selectedValue = selectedWhen.name,
                            options = MapDateFilter.entries.map { it.label to it.name },
                            onSelect = { value -> selectedWhen = MapDateFilter.entries.firstOrNull { it.name == value } ?: MapDateFilter.ALL },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("$pinnedCount events in this map area", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(
                            onClick = { refreshViewport?.invoke() },
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text("Search area", Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        } else {
            Surface(
                onClick = { mapMenuExpanded = true },
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                border = androidx.compose.foundation.BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 4.dp,
            ) {
                Icon(
                    Icons.Outlined.Tune,
                    contentDescription = "Show map controls",
                    modifier = Modifier.padding(13.dp),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        if (truncated) {
            Surface(
                Modifier.align(Alignment.TopCenter).padding(top = if (mapMenuExpanded) 166.dp else 64.dp, start = 12.dp, end = 12.dp),
                shape = MaterialTheme.shapes.small,
                tonalElevation = 3.dp,
            ) {
                Text(stringResource(R.string.map_truncated), Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.bodySmall)
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            selected?.let { marker ->
                Card(onClick = { onOpen(marker.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(listingTypeLabel(marker.listingType)) + " · " + marker.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(marker.title, style = MaterialTheme.typography.titleMedium)
                        val date = parseTime(marker.startAt)?.let { Dates.dateTime(it) }
                        Text(listOfNotNull(date, marker.cityName, stringResource(admissionLabel(marker.admissionType))).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.open_details), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            if (adsAllowed) BannerAd(Modifier.fillMaxWidth())
        }
    }

    LaunchedEffect(selectedCountryCode, selectedCityId, selectedWhen) {
        selected = null
        refreshViewport?.invoke()
    }
}

@Composable
private fun FilterDropdown(
    title: String,
    selectedLabel: String,
    selectedValue: String?,
    options: List<Pair<String, String?>>,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    searchable: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    if (!searchable) {
        Box(modifier) {
            Surface(
                onClick = { expanded = true },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                    Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(selectedLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 420.dp)) {
                options.forEach { (label, value) ->
                    DropdownMenuItem(
                        text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        onClick = { onSelect(value); expanded = false },
                        trailingIcon = if (value == selectedValue) ({ Text("✓", color = MaterialTheme.colorScheme.primary) }) else null,
                    )
                }
            }
        }
    } else {
        var query by remember { mutableStateOf("") }
        var pendingValue by remember(selectedValue) { mutableStateOf(selectedValue) }
        var hasPending by remember(selectedValue) { mutableStateOf(false) }
        val pendingLabel = if (hasPending) options.firstOrNull { it.second == pendingValue }?.first ?: selectedLabel else selectedLabel
        Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Surface(
                onClick = { expanded = true; query = "" },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                    Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(pendingLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (hasPending) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(onClick = { onSelect(pendingValue); hasPending = false }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp)) { Text("Save", style = MaterialTheme.typography.labelSmall) }
                    TextButton(onClick = { pendingValue = selectedValue; hasPending = false }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp)) { Text("Cancel", style = MaterialTheme.typography.labelSmall) }
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 420.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Type to search…") },
                    singleLine = true,
                    modifier = Modifier.padding(horizontal = 8.dp).fillMaxWidth(),
                )
                val matches = options.filter { query.trim().isNotEmpty() && it.first.contains(query.trim(), ignoreCase = true) }
                if (matches.isEmpty()) {
                    DropdownMenuItem(text = { Text(if (query.isBlank()) "Type a few letters" else "No matches") }, onClick = {}, enabled = false)
                } else {
                    matches.take(30).forEach { (label, value) ->
                        DropdownMenuItem(
                            text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = { pendingValue = value; hasPending = true; expanded = false; query = "" },
                            trailingIcon = if (value == pendingValue) ({ Text("✓", color = MaterialTheme.colorScheme.primary) }) else null,
                        )
                    }
                }
            }
        }
    }
}

private var markerCache: Map<String, MapMarkerDto> = emptyMap()

private fun MapMarkerDto.toFeature(): Feature =
    Feature.fromGeometry(Point.fromLngLat(longitude, latitude)).apply { addStringProperty("id", id) }

/**
 * The chosen country is read from the phone once its download is complete. Until then it comes, like
 * other countries and "all countries", from the server while online; offline the map shows what the phone has of them.
 */
private suspend fun loadMarkers(
    c: online.eventeu.app.AppContainer,
    map: MapLibreMap,
    country: String?,
    city: String?,
    from: String?,
    to: String?,
): Pair<List<MapMarkerDto>, Boolean> {
    val bounds = map.projection.visibleRegion.latLngBounds
    val area = MapArea(bounds.longitudeWest, bounds.latitudeSouth, bounds.longitudeEast, bounds.latitudeNorth)
    val onPhone = country != null && c.settings.settings.first().countryCode == country && c.listings.isDownloaded(country)
    if (!onPhone) {
        resultOf {
            val query = ListingQuery(country = country, city = city, from = from, to = to, timezone = ZoneId.systemDefault().id)
            c.api.mapListings(query, doubleArrayOf(area.west, area.south, area.east, area.north))
        }.onSuccess { return it.items to it.truncated }.onFailure { c.errors.record(ErrorCode.MAP_EVENTS, it) }
    }
    val range = if (from == null || to == null) null else Instant.parse(from).toEpochMilli() to Instant.parse(to).toEpochMilli()
    val (rows, truncated) = c.listings.markers(
        DiscoverFilter(country = country, cityId = city, range = range, area = area, limit = MAX_MARKERS),
    )
    return rows.map { row ->
        MapMarkerDto(
            id = row.id,
            title = row.title,
            latitude = row.latitude,
            longitude = row.longitude,
            listingType = row.listingType,
            category = row.categoryName,
            startAt = row.startAt?.let { Instant.ofEpochMilli(it).toString() },
            cityName = row.cityName,
            admissionType = row.admissionType,
        )
    } to truncated
}
