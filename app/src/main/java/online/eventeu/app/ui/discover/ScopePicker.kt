package online.eventeu.app.ui.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import online.eventeu.app.ui.apple.AlertDialog
import online.eventeu.app.ui.apple.CircularProgressIndicator
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.data.api.CityDto
import online.eventeu.app.data.api.CountryDto
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.errorCode
import online.eventeu.app.data.log.withCode
import online.eventeu.app.data.resultOf
import online.eventeu.app.ui.components.EditorialPageHeader
import online.eventeu.app.ui.components.EditorialPanel
import online.eventeu.app.ui.components.EditorialSectionHeader
import online.eventeu.app.ui.components.localName

/**
 * Chooses the offline scope: a country and optionally one city (spec §18.2). Only that scope is
 * downloaded, never all of Europe.
 */
@Composable
fun ScopePickerDialog(
    onDismiss: () -> Unit,
    onPicked: (country: CountryDto, city: CityDto?) -> Unit,
    onCustomCity: (country: CountryDto, cityName: String) -> Unit = { _, _ -> },
) {
    val container = (LocalContext.current.applicationContext as EventEuApp).container
    val currentScope by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    var countries by remember { mutableStateOf<List<CountryDto>?>(null) }
    var cities by remember { mutableStateOf<List<CityDto>?>(null) }
    var country by remember { mutableStateOf<CountryDto?>(null) }
    var query by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<ErrorCode?>(null) }

    LaunchedEffect(Unit) {
        countries = resultOf { container.reference.countries() }.onFailure { error = errorCode(ErrorCode.PLACES_AND_CATEGORIES, it) }.getOrNull()
    }
    LaunchedEffect(country) {
        val c = country ?: return@LaunchedEffect
        cities = null
        query = ""
        cities = resultOf { container.reference.cities(c.code) }.getOrDefault(emptyList())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            EditorialPageHeader(
                title = stringResource(if (country == null) R.string.choose_country else R.string.choose_city),
                eyebrow = stringResource(R.string.scope_header_eyebrow),
                subtitle = stringResource(R.string.scope_description),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                EditorialPanel {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.scope_current_title), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(
                            listOfNotNull(currentScope?.cityName, currentScope?.countryName).joinToString(", ").ifBlank { stringResource(R.string.scope_not_selected) },
                            style = MaterialTheme.typography.titleMedium,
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
                if (country != null && query.isNotBlank()) {
                    TextButton(
                        onClick = { onCustomCity(country!!, query.trim()) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Use ‘${query.trim()}’ as a custom city search")
                    }
                }
                val q = query.trim().lowercase()
                when {
                    error != null -> Text(stringResource(R.string.error_network).withCode(error), Modifier.padding(top = 12.dp))
                    country == null && countries == null -> CircularProgressIndicator(Modifier.padding(16.dp))
                    country == null -> {
                        EditorialSectionHeader(title = stringResource(R.string.scope_country_step))
                        LazyColumn(Modifier.heightIn(max = 400.dp)) {
                        items(countries!!.filter { q.isEmpty() || it.localName().lowercase().contains(q) || it.name.lowercase().contains(q) }, key = { it.code }) { c ->
                            Row(c.localName()) { country = c }
                        }
                        }
                    }
                    cities == null -> CircularProgressIndicator(Modifier.padding(16.dp))
                    else -> {
                        EditorialSectionHeader(title = stringResource(R.string.scope_city_step))
                        LazyColumn(Modifier.heightIn(max = 400.dp)) {
                            item { Row(stringResource(R.string.all_cities)) { onPicked(country!!, null) } }
                            items(cities!!.filter { q.isEmpty() || it.name.lowercase().contains(q) }, key = { it.id }) { city ->
                                Row(city.localizedNames[java.util.Locale.getDefault().language] ?: city.name) { onPicked(country!!, city) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { if (country != null) country = null else onDismiss() }) {
                Text(stringResource(if (country != null) R.string.back else R.string.cancel))
            }
        },
    )
}

@Composable
private fun Row(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp, horizontal = 4.dp),
    )
    HorizontalDivider()
}
