package online.eventeu.app.ui.map

import android.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Card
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.R
import online.eventeu.app.data.api.ListingQuery
import online.eventeu.app.data.api.MapMarkerDto
import online.eventeu.app.data.db.DiscoverFilter
import online.eventeu.app.data.db.parseTime
import online.eventeu.app.data.resultOf
import online.eventeu.app.ui.components.Dates
import online.eventeu.app.ui.components.MessageState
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
fun MapScreen(onOpen: (String) -> Unit, onOpenScope: () -> Unit = {}, onOpenFilters: () -> Unit = {}, focusLat: Double? = null, focusLng: Double? = null) {
    val c = (LocalContext.current.applicationContext as EventEuApp).container
    val settings by c.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val markerColor = MaterialTheme.colorScheme.primary.toArgb()
    val adsAllowed = rememberAdsAllowed()
    var pinnedCount by remember { mutableStateOf(0) }
    var refreshViewport by remember { mutableStateOf<(() -> Unit)?>(null) }
    var styleUrl by remember { mutableStateOf<String?>(null) }
    var tileUrl by remember { mutableStateOf<String?>(null) }
    var mapAttribution by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<MapMarkerDto?>(null) }
    var truncated by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var queryJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
        val config = resultOf { c.reference.meta().map }.getOrNull()
        styleUrl = config?.styleUrl.orEmpty()
        tileUrl = config?.tileUrl.orEmpty()
        mapAttribution = config?.attribution.orEmpty()
        loaded = true
    }

    val url = styleUrl
    val tiles = tileUrl
    if (!loaded) return
    if (url.isNullOrBlank() && tiles.isNullOrBlank()) {
        MessageState(stringResource(R.string.map_unavailable), stringResource(R.string.map_unavailable_hint), Icons.Outlined.Map)
        return
    }

    Box(Modifier.fillMaxSize()) {
        MapLibreView(
            styleUrl = url,
            tileUrl = tiles,
            attribution = mapAttribution,
            modifier = Modifier.fillMaxSize(),
        ) { map, style ->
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
            refreshViewport = {
                queryJob?.cancel()
                queryJob = scope.launch {
                    delay(250)
                    val (markers, cut) = loadMarkers(c, map)
                    truncated = cut
                    pinnedCount = markers.size
                    style.getSourceAs<GeoJsonSource>(SOURCE)?.setGeoJson(FeatureCollection.fromFeatures(markers.map { it.toFeature() }))
                    markerCache = markers.associateBy { it.id }
                }
            }
            map.addOnCameraIdleListener { refreshViewport?.invoke() }
            map.addOnMapClickListener { point ->
                val hit = map.queryRenderedFeatures(map.projection.toScreenLocation(point), LAYER).firstOrNull()
                selected = hit?.getStringProperty("id")?.let { markerCache[it] }
                hit != null
            }
        }

        Surface(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(12.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Map · " + (settings?.cityName ?: stringResource(R.string.choose_city)), style = MaterialTheme.typography.titleLarge)
                        Text(settings?.countryName.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(onClick = onOpenFilters, shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Tune, contentDescription = null)
                            Text("Filters", Modifier.padding(start = 5.dp), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    Surface(onClick = onOpenScope, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(9.dp)) { Text("Country", style = MaterialTheme.typography.labelSmall); Text(settings?.countryName ?: stringResource(R.string.choose_country), maxLines = 1, style = MaterialTheme.typography.labelLarge) }
                    }
                    Surface(onClick = onOpenScope, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(9.dp)) { Text("City", style = MaterialTheme.typography.labelSmall); Text(settings?.cityName ?: stringResource(R.string.choose_city), maxLines = 1, style = MaterialTheme.typography.labelLarge) }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                    Text("$pinnedCount pinned events", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(onClick = { refreshViewport?.invoke() }, shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                        Text("Search area", Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
        if (truncated) {
            Surface(Modifier.align(Alignment.TopCenter).padding(top = 84.dp, start = 12.dp, end = 12.dp), shape = MaterialTheme.shapes.small, tonalElevation = 3.dp) {
                Text(stringResource(R.string.map_truncated), Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.bodySmall)
            }
        }

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        selected?.let { m ->
            Card(onClick = { onOpen(m.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(listingTypeLabel(m.listingType)) + " · " + m.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(m.title, style = MaterialTheme.typography.titleMedium)
                    val date = parseTime(m.startAt)?.let { Dates.dateTime(it) }
                    Text(listOfNotNull(date, m.cityName, stringResource(admissionLabel(m.admissionType))).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(R.string.open_details), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        if (adsAllowed) BannerAd(Modifier.fillMaxWidth())
        }
    }
}

private var markerCache: Map<String, MapMarkerDto> = emptyMap()

private fun MapMarkerDto.toFeature(): Feature =
    Feature.fromGeometry(Point.fromLngLat(longitude, latitude)).apply { addStringProperty("id", id) }

/** Online: viewport query to the API. Offline or on failure: synced listings with coordinates. */
private suspend fun loadMarkers(c: online.eventeu.app.AppContainer, map: MapLibreMap): Pair<List<MapMarkerDto>, Boolean> {
    val b = map.projection.visibleRegion.latLngBounds
    val bbox = doubleArrayOf(b.longitudeWest, b.latitudeSouth, b.longitudeEast, b.latitudeNorth)
    return resultOf {
        val r = c.api.mapListings(ListingQuery(timezone = ZoneId.systemDefault().id), bbox)
        r.items to r.truncated
    }.getOrElse {
        val s = c.settings.settings.first()
        val local = c.listings.observe(DiscoverFilter(country = s.country, limit = 500)).first()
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
