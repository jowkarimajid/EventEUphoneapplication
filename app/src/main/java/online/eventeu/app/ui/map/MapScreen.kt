package online.eventeu.app.ui.map

import android.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.data.api.CategoryDto
import online.eventeu.app.data.api.ListingQuery
import online.eventeu.app.data.api.MapMarkerDto
import online.eventeu.app.data.db.DiscoverFilter
import online.eventeu.app.data.db.parseTime
import online.eventeu.app.data.resultOf
import online.eventeu.app.ui.components.Dates
import online.eventeu.app.ui.components.MessageState
import online.eventeu.app.ui.components.LuxuryEyebrow
import online.eventeu.app.ui.components.LuxuryPanel
import online.eventeu.app.ui.components.localName
import online.eventeu.app.ui.discover.ScopePickerDialog
import online.eventeu.app.ui.components.admissionLabel
import online.eventeu.app.ui.components.listingTypeLabel
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import java.time.Instant
import java.time.ZoneId

private const val SOURCE = "eventeu-listings"
private const val LAYER = "eventeu-listings-layer"

/**
 * Discovery map (spec §12.3): viewport-bounded queries, marker selection and a summary card.
 * Offline it shows synced listings that have coordinates. Listings without coordinates are
 * never drawn as precise markers.
 */
@Composable
fun MapScreen(onOpen: (String) -> Unit, focusLat: Double? = null, focusLng: Double? = null) {
    val c = (LocalContext.current.applicationContext as EventEuApp).container
    var styleUrl by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<MapMarkerDto?>(null) }
    var truncated by remember { mutableStateOf(false) }
    var markerCount by remember { mutableIntStateOf(0) }
    var mapReference by remember { mutableStateOf<MapLibreMap?>(null) }
    var reloadMarkers by remember { mutableStateOf<(() -> Unit)?>(null) }
    var activeCategory by remember { mutableStateOf<String?>(null) }
    var categories by remember { mutableStateOf<List<CategoryDto>>(emptyList()) }
    var pickScope by remember { mutableStateOf(false) }
    val settings by c.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    var queryJob by remember { mutableStateOf<Job?>(null) }

    if (pickScope) {
        ScopePickerDialog(
            onDismiss = { pickScope = false },
            onPicked = { country, city ->
                pickScope = false
                scope.launch {
                    c.changeScope(country, city)
                    reloadMarkers?.invoke()
                }
            },
        )
    }

    LaunchedEffect(Unit) {
        styleUrl = resultOf { c.reference.meta().map.styleUrl }.getOrNull().orEmpty()
        categories = resultOf { c.reference.categories() }.getOrDefault(emptyList())
        loaded = true
    }

    val url = styleUrl
    if (!loaded) return
    if (url.isNullOrBlank()) {
        MessageState(stringResource(R.string.map_unavailable), stringResource(R.string.map_unavailable_hint), Icons.Outlined.Map)
        return
    }

    Box(Modifier.fillMaxSize()) {
        MapLibreView(url, Modifier.fillMaxSize()) { map, style ->
            style.addSource(GeoJsonSource(SOURCE, FeatureCollection.fromFeatures(emptyList())))
            style.addLayer(
                CircleLayer(LAYER, SOURCE).withProperties(
                    PropertyFactory.circleRadius(8f),
                    PropertyFactory.circleColor(Color.parseColor("#D2B477")),
                    PropertyFactory.circleStrokeWidth(2f),
                    PropertyFactory.circleStrokeColor(Color.WHITE),
                ),
            )
            mapReference = map
            scope.launch {
                val s = c.settings.settings.first()
                val target = when {
                    focusLat != null && focusLng != null -> LatLng(focusLat, focusLng) to 14.0
                    else -> {
                        val city = s.country?.let { cc -> resultOf { c.reference.cities(cc) }.getOrNull()?.firstOrNull { it.id == s.cityId } }
                        if (city?.latitude != null && city.longitude != null) LatLng(city.latitude, city.longitude) to 11.0
                        else LatLng(50.0, 10.0) to 3.5 // Europe
                    }
                }
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(target.first, target.second))
            }
            val refresh = {
                queryJob?.cancel()
                queryJob = scope.launch {
                    delay(250)
                    val (markers, cut) = loadMarkers(c, map, activeCategory)
                    markerCount = markers.size
                    truncated = cut
                    style.getSourceAs<GeoJsonSource>(SOURCE)?.setGeoJson(FeatureCollection.fromFeatures(markers.map { it.toFeature() }))
                    markerCache = markers.associateBy { it.id }
                }
            }
            reloadMarkers = refresh
            map.addOnCameraIdleListener { refresh() }
            map.addOnMapClickListener { point ->
                val hit = map.queryRenderedFeatures(map.projection.toScreenLocation(point), LAYER).firstOrNull()
                selected = hit?.getStringProperty("id")?.let { markerCache[it] }
                hit != null
            }
        }

        Column(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LuxuryPanel(padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { pickScope = true },
                        label = {
                            Text(listOfNotNull(settings?.cityName, settings?.countryName).joinToString(", ").ifBlank { stringResource(R.string.choose_location) })
                        },
                        leadingIcon = { Icon(Icons.Outlined.Place, null) },
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                    Text(stringResource(R.string.map_pin_count, markerCount), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                if (categories.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(selected = activeCategory == null, onClick = { activeCategory = null; reloadMarkers?.invoke() }, label = { Text(stringResource(R.string.map_category_all)) })
                        }
                        items(categories.filterNot { it.isOther }, key = { it.id }) { category ->
                            FilterChip(
                                selected = activeCategory == category.id,
                                onClick = { activeCategory = if (activeCategory == category.id) null else category.id; reloadMarkers?.invoke() },
                                label = { Text(category.localName()) },
                            )
                        }
                    }
                }
                Button(onClick = { reloadMarkers?.invoke() }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.search_this_area))
                }
            }
            if (truncated) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                    Text(stringResource(R.string.map_truncated), Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Text(
            "© OpenStreetMap contributors",
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = if (selected == null) 14.dp else 150.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        selected?.let { m ->
            LuxuryPanel(
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
                padding = 16.dp,
            ) {
                LuxuryEyebrow(stringResource(listingTypeLabel(m.listingType)) + "  /  " + m.category)
                Text(m.title, style = MaterialTheme.typography.titleLarge)
                val date = parseTime(m.startAt)?.let { Dates.dateTime(it) }
                Text(
                    listOfNotNull(date, m.cityName, stringResource(admissionLabel(m.admissionType))).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { onOpen(m.id) }) { Text(stringResource(R.string.open_details)) }
            }
        }
    }
}

private var markerCache: Map<String, MapMarkerDto> = emptyMap()

private fun MapMarkerDto.toFeature(): Feature =
    Feature.fromGeometry(Point.fromLngLat(longitude, latitude)).apply { addStringProperty("id", id) }

/** Online: viewport query to the API. Offline or on failure: synced listings with coordinates. */
private suspend fun loadMarkers(
    c: online.eventeu.app.AppContainer,
    map: MapLibreMap,
    categoryId: String?,
): Pair<List<MapMarkerDto>, Boolean> {
    val b = map.projection.visibleRegion.latLngBounds
    val bbox = doubleArrayOf(b.longitudeWest, b.latitudeSouth, b.longitudeEast, b.latitudeNorth)
    return resultOf {
        val r = c.api.mapListings(ListingQuery(category = categoryId, timezone = ZoneId.systemDefault().id), bbox)
        r.items to r.truncated
    }.getOrElse {
        val s = c.settings.settings.first()
        val local = c.listings.observe(DiscoverFilter(country = s.country, cityId = s.cityId, categoryId = categoryId, limit = 500)).first()
        local.filter { l ->
            val lat = l.latitude; val lng = l.longitude
            lat != null && lng != null && lat in b.latitudeSouth..b.latitudeNorth && lng in b.longitudeWest..b.longitudeEast
        }.map { l ->
            MapMarkerDto(
                id = l.id, title = l.title, latitude = l.latitude!!, longitude = l.longitude!!, listingType = l.listingType,
                category = l.categoryName, startAt = l.startAt?.let { Instant.ofEpochMilli(it).toString() },
                cityName = l.cityName, admissionType = l.admissionType,
            )
        } to false
    }
}
