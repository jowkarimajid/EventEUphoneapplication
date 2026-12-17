package online.eventeu.app.ui.discover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.data.api.CityDto
import online.eventeu.app.data.api.CountryDto
import online.eventeu.app.data.resultOf
import online.eventeu.app.ui.components.LuxuryEyebrow
import online.eventeu.app.ui.components.LuxuryPanel
import online.eventeu.app.ui.components.LuxurySectionHeading
import online.eventeu.app.ui.components.localName

/**
 * Selects the app's offline/discovery scope. This is intentionally separate from the event venue
 * address entered during publishing; it controls only which local event data is cached.
 */
@Composable
fun ScopePickerDialog(
    onDismiss: () -> Unit,
    onPicked: (country: CountryDto, city: CityDto?) -> Unit,
) {
    val container = (androidx.compose.ui.platform.LocalContext.current.applicationContext as EventEuApp).container
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    var countries by remember { mutableStateOf<List<CountryDto>?>(null) }
    var cities by remember { mutableStateOf<List<CityDto>?>(null) }
    var country by remember { mutableStateOf<CountryDto?>(null) }
    var city by remember { mutableStateOf<CityDto?>(null) }
    var query by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    suspend fun loadCountries() {
        loading = true
        error = false
        countries = resultOf { container.reference.countries() }
            .onFailure { error = true }
            .getOrNull()
        loading = false
    }

    LaunchedEffect(Unit) { loadCountries() }
    LaunchedEffect(countries, settings?.country) {
        val list = countries ?: return@LaunchedEffect
        if (country == null) {
            country = list.firstOrNull { it.code == settings?.country }
        }
    }
    LaunchedEffect(country?.code) {
        val selected = country ?: run {
            cities = null
            return@LaunchedEffect
        }
        cities = null
        city = null
        query = ""
        cities = resultOf { container.reference.cities(selected.code) }.getOrDefault(emptyList())
        city = cities?.firstOrNull { it.id == settings?.cityId }
    }

    val currentCountry = countries?.firstOrNull { it.code == settings?.country }
    val currentCity = if (settings?.cityId == null) null else cities?.firstOrNull { it.id == settings?.cityId }
    val currentScope = listOfNotNull(settings?.cityName, settings?.countryName).joinToString(", ")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            LuxurySectionHeading(
                title = stringResource(if (country == null) R.string.choose_country else R.string.choose_city),
                eyebrow = "EVENTEU  /  DISCOVERY AREA",
                supporting = stringResource(R.string.scope_picker_hint),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LuxuryPanel(padding = 12.dp) {
                    LuxuryEyebrow(stringResource(R.string.scope_current))
                    Text(
                        currentScope.ifBlank { stringResource(R.string.scope_not_selected) },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(stringResource(R.string.scope_current_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(if (country == null) R.string.scope_select_country else R.string.scope_select_city),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    if (country == null && countries != null) {
                        Text(
                            stringResource(R.string.scope_country_count, countries!!.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.filter_list)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                when {
                    error -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.error_network), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { /* retry below */ }) { Text(stringResource(R.string.retry)) }
                    }
                    loading && countries == null -> CircularProgressIndicator(Modifier.padding(16.dp))
                    country == null && countries == null -> CircularProgressIndicator(Modifier.padding(16.dp))
                    country == null -> LazyColumn(Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(
                            countries.orEmpty().filter {
                                query.isBlank() || it.localName().contains(query, ignoreCase = true) ||
                                    it.name.contains(query, ignoreCase = true) || it.code.contains(query, ignoreCase = true)
                            },
                            key = { it.code },
                        ) { item ->
                            ScopeOption(
                                title = item.localName(),
                                supporting = item.code,
                                selected = country?.code == item.code,
                                onClick = { country = item },
                            )
                        }
                    }
                    cities == null -> CircularProgressIndicator(Modifier.padding(16.dp))
                    else -> LazyColumn(Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        item(key = "all-cities") {
                            ScopeOption(
                                title = stringResource(R.string.all_cities),
                                supporting = stringResource(R.string.scope_all_cities_hint),
                                selected = city == null,
                                onClick = { city = null },
                            )
                        }
                        items(
                            cities.orEmpty().filter { query.isBlank() || it.name.contains(query, ignoreCase = true) ||
                                it.localizedNames.values.any { name -> name.contains(query, ignoreCase = true) } },
                            key = { it.id },
                        ) { item ->
                            ScopeOption(
                                title = item.localizedNames[java.util.Locale.getDefault().language] ?: item.name,
                                supporting = item.countryCode,
                                selected = city?.id == item.id,
                                onClick = { city = item },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = country != null && cities != null && !loading && !error,
                onClick = { country?.let { onPicked(it, city) } },
            ) { Text(stringResource(R.string.scope_apply)) }
        },
        dismissButton = {
            Row {
                if (country != null) {
                    TextButton(onClick = { country = null; city = null; query = "" }) {
                        Text(stringResource(R.string.back))
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

@Composable
private fun ScopeOption(
    title: String,
    supporting: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (supporting.isNotBlank()) {
                    Text(supporting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (selected) Text("✓", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        }
    }
}
