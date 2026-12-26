package online.eventeu.app.ui.map

import android.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.R
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Point

/**
 * Publisher location selection (spec §12.2): tap a point on the map. GPS permission is not
 * needed and no reverse geocoding is done.
 */
@Composable
fun LocationPickerDialog(
    styleUrl: String?,
    tileUrl: String?,
    attribution: String,
    initial: LatLng?,
    fallbackCenter: LatLng?,
    onDismiss: () -> Unit,
    onPicked: (Double, Double) -> Unit,
) {
    var point by remember { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column {
                Box(Modifier.weight(1f)) {
                    MapLibreView(
                        styleUrl = styleUrl,
                        tileUrl = tileUrl,
                        attribution = attribution,
                        modifier = Modifier.fillMaxSize(),
                    ) { map, style ->
                        val source = GeoJsonSource("pick")
                        initial?.let {
                            source.setGeoJson(Point.fromLngLat(it.longitude, it.latitude))
                        }
                        style.addSource(source)
                        style.addLayer(
                            CircleLayer("pick-layer", "pick").withProperties(
                                PropertyFactory.circleRadius(10f),
                                PropertyFactory.circleColor(Color.parseColor("#E7A34B")),
                                PropertyFactory.circleStrokeWidth(3f),
                                PropertyFactory.circleStrokeColor(Color.parseColor("#172B3A")),
                            ),
                        )
                        val center = initial ?: fallbackCenter
                        map.moveCamera(CameraUpdateFactory.newLatLngZoom(center ?: LatLng(50.0, 10.0), if (center != null) 13.0 else 3.5))
                        map.addOnMapClickListener { p ->
                            point = p
                            source.setGeoJson(Point.fromLngLat(p.longitude, p.latitude))
                            true
                        }
                    }
                    Surface(Modifier.align(Alignment.TopCenter).padding(12.dp), shape = MaterialTheme.shapes.small, tonalElevation = 3.dp) {
                        Text(stringResource(R.string.pick_on_map_hint), Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    Button(enabled = point != null, onClick = { point?.let { onPicked(it.latitude, it.longitude) } }) {
                        Text(stringResource(R.string.use_this_location))
                    }
                }
            }
        }
    }
}
