package online.eventeu.app.ui.map

import android.content.Context
import android.os.Bundle
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import online.eventeu.app.EventEuApp
import online.eventeu.app.data.log.ErrorCode

/**
 * MapLibre Native in Compose (spec §12). Prefer the backend's hosted style URL; when it is
 * unset, build a minimal raster style from the backend's tile URL. Tiles are loaded directly
 * from the provider, never proxied.
 */
@Composable
fun MapLibreView(
    styleUrl: String?,
    tileUrl: String? = null,
    attribution: String = "",
    modifier: Modifier = Modifier,
    onReady: (MapLibreMap, Style) -> Unit,
) {
    val context = LocalContext.current
    val mapView = remember {
        createMapView(context).apply {
            addOnDidFailLoadingMapListener { message ->
                (context.applicationContext as? EventEuApp)?.container?.errors?.add(ErrorCode.MAP, detail = message.orEmpty())
            }
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    DisposableEffect(styleUrl, tileUrl, attribution) {
        val styleBuilder = if (!styleUrl.isNullOrBlank()) {
            Style.Builder().fromUri(styleUrl)
        } else {
            requireNotNull(tileUrl) { "A map style URL or raster tile URL is required" }
            Style.Builder().fromJson(rasterStyleJson(tileUrl, attribution))
        }
        mapView.getMapAsync { map ->
            map.setStyle(styleBuilder) { style -> onReady(map, style) }
        }
        onDispose { }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun createMapView(context: Context): MapView {
    MapLibre.getInstance(context)
    return MapView(context).apply { onCreate(Bundle()) }
}

/** Builds a MapLibre style for a configured XYZ raster tile template. */
private fun rasterStyleJson(tileUrl: String, attribution: String): String =
    JSONObject()
        .put("version", 8)
        .put("name", "EventEU raster map")
        .put(
            "sources",
            JSONObject().put(
                "eventeu-raster",
                JSONObject()
                    .put("type", "raster")
                    .put("tiles", JSONArray().put(tileUrl))
                    .put("tileSize", 256)
                    .put("attribution", attribution),
            ),
        )
        .put(
            "layers",
            JSONArray().put(
                JSONObject()
                    .put("id", "eventeu-raster-layer")
                    .put("type", "raster")
                    .put("source", "eventeu-raster"),
            ),
        )
        .toString()
