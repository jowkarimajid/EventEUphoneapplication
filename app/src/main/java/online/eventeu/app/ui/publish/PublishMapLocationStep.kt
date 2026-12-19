package online.eventeu.app.ui.publish

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import online.eventeu.app.R
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.ui.map.LocationPickerDialog
import org.maplibre.android.geometry.LatLng
import java.util.Locale

/** Fifth publishing step. Coordinates are optional and are persisted in the shared Draft. */
@Composable
fun PublishMapLocationStep(
    ui: PublishUi,
    vm: PublishViewModel,
) {
    val draft = ui.draft
    val adsAllowed = rememberAdsAllowed()
    var pickerOpen by remember { mutableStateOf(false) }
    val hasPin = draft.latitude != null && draft.longitude != null
    val coordinates = if (hasPin) {
        String.format(Locale.ROOT, "%.5f, %.5f", draft.latitude, draft.longitude)
    } else {
        "Not set"
    }
    val styleUrl = ui.meta?.map?.styleUrl.orEmpty()
    val tileUrl = ui.meta?.map?.tileUrl.orEmpty()
    val mapAttribution = ui.meta?.map?.attribution.orEmpty()
    val mapAvailable = styleUrl.isNotBlank() || tileUrl.isNotBlank()
    val city = ui.cities.firstOrNull { it.id == draft.cityId }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = vm::back, modifier = Modifier.size(40.dp)) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Step 4",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            "Step 5 of ${Step.entries.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(40.dp))
                    }
                    LinearProgressIndicator(
                        progress = { 0.55f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Text(
                        "Map Pin (Optional)",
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
                            Text("Next: Organiser & Links", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "A map pin is optional. Listings without coordinates still appear in Discover lists, but cannot appear as precise pins on the Map.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().height(256.dp),
            ) {
                Box(Modifier.fillMaxSize()) {
                    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, h * .31f), androidx.compose.ui.geometry.Offset(w, h * .43f), 2f)
                        drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, h * .66f), androidx.compose.ui.geometry.Offset(w, h * .59f), 2f)
                        drawLine(gridColor, androidx.compose.ui.geometry.Offset(w * .31f, 0f), androidx.compose.ui.geometry.Offset(w * .36f, h), 2f)
                        drawLine(gridColor, androidx.compose.ui.geometry.Offset(w * .67f, 0f), androidx.compose.ui.geometry.Offset(w * .61f, h), 2f)
                    }
                    if (hasPin) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = "Selected map pin",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.height(40.dp),
                        )
                    }
                    Text(
                        "© OpenStreetMap",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Selected coordinates", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(coordinates, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { pickerOpen = true },
                            enabled = mapAvailable,
                            shape = CircleShape,
                        ) {
                            Text("Pick on Map", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = { vm.edit { it.copy(latitude = null, longitude = null) } },
                            enabled = hasPin,
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            if (!mapAvailable) {
                Text("Map service is currently unavailable. You can continue without a pin.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            if (adsAllowed) BannerAd(Modifier.fillMaxWidth())
        }
    }

    if (pickerOpen) {
        LocationPickerDialog(
            styleUrl = styleUrl,
            tileUrl = tileUrl,
            attribution = mapAttribution,
            initial = if (hasPin) LatLng(draft.latitude!!, draft.longitude!!) else null,
            fallbackCenter = if (city?.latitude != null && city.longitude != null) LatLng(city.latitude, city.longitude) else null,
            onDismiss = { pickerOpen = false },
            onPicked = { lat, lng ->
                pickerOpen = false
                vm.edit { it.copy(latitude = lat, longitude = lng) }
            },
        )
    }
}
