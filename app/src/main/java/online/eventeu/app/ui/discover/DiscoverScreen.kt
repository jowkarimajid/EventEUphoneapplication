package online.eventeu.app.ui.discover

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.BuildConfig
import online.eventeu.app.ads.FeedNativeAd
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.db.SortOrder
import online.eventeu.app.data.api.CategoryDto
import online.eventeu.app.i18n.Languages
import online.eventeu.app.ui.publish.Dropdown
import online.eventeu.app.ui.components.Dates
import online.eventeu.app.ui.components.ListingCard
import online.eventeu.app.ui.components.MessageState
import online.eventeu.app.ui.components.OfflineBanner
import online.eventeu.app.ui.components.LuxuryEyebrow
import online.eventeu.app.ui.components.LuxuryPanel
import online.eventeu.app.ui.components.LuxurySectionHeading
import online.eventeu.app.ui.components.admissionLabel
import online.eventeu.app.ui.components.attendanceLabel
import online.eventeu.app.ui.components.listingTypeLabel
import online.eventeu.app.ui.components.localName

private const val AD_EVERY = 6
private const val MAX_CATEGORY_CHIPS = 8 // never show all categories at once (spec §21.5)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(onOpen: (String) -> Unit, vm: DiscoverViewModel = viewModel()) {
    val container = (LocalContext.current.applicationContext as EventEuApp).container
    val settings by vm.settings.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val items by vm.items.collectAsStateWithLifecycle()
    val sync by vm.sync.collectAsStateWithLifecycle()
    val online by vm.online.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val canShowAds = rememberAdsAllowed()
    var pickScope by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (pickScope) {
        ScopePickerDialog(onDismiss = { pickScope = false }, onPicked = { country, city ->
            pickScope = false
            scope.launch { container.changeScope(country, city) }
        })
    }
    if (showFilters) {
        DiscoverFiltersDialog(
            ui = ui,
            categories = categories,
            onDismiss = { showFilters = false },
            onChooseScope = { showFilters = false; pickScope = true },
            onClear = {
                vm.setQuick(QuickFilter.ALL)
                vm.setCategory(null)
                vm.setFilters(null, null, null, null, "")
            },
            onApply = { quick, category, type, attendance, admission, language, organizer ->
                vm.setQuick(quick)
                vm.setCategory(category)
                vm.setFilters(type, attendance, admission, language, organizer)
                showFilters = false
            },
        )
    }

    val s = settings
    if (s != null && s.country == null) {
        MessageState(
            title = stringResource(R.string.no_scope_title),
            body = stringResource(R.string.no_scope_hint),
            icon = Icons.Outlined.TravelExplore,
            actionLabel = stringResource(R.string.choose_location),
            onAction = { pickScope = true },
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        if (!online) OfflineBanner()
        if (sync.running) LinearProgressIndicator(Modifier.fillMaxWidth())

        PullToRefreshBox(isRefreshing = false, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        LuxurySectionHeading(
                            title = stringResource(R.string.nav_discover),
                            eyebrow = "EVENTEU  /  CITY GUIDE",
                            supporting = listOfNotNull(s?.cityName, s?.countryName).joinToString(", ").ifEmpty { stringResource(R.string.choose_location) },
                        )
                        LuxuryPanel(padding = 16.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                AssistChip(
                                    onClick = { pickScope = true },
                                    label = {
                                        Text(listOfNotNull(s?.cityName, s?.countryName).joinToString(", ").ifEmpty { stringResource(R.string.choose_location) })
                                    },
                                    leadingIcon = { Icon(Icons.Outlined.Place, null) },
                                )
                                TextButton(onClick = { showFilters = true }) {
                                    Text(stringResource(R.string.filter_advanced))
                                }
                            }
                            OutlinedTextField(
                                value = ui.text,
                                onValueChange = vm::setText,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = MaterialTheme.shapes.large,
                                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                placeholder = { Text(stringResource(R.string.discover_search_hint)) },
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(QuickFilter.entries.toList()) { q ->
                                    FilterChip(selected = ui.quick == q, onClick = { vm.setQuick(q) }, label = { Text(stringResource(q.label())) })
                                }
                            }
                            if (categories.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(categories.filterNot { it.isOther }.take(MAX_CATEGORY_CHIPS), key = { it.id }) { cat ->
                                        FilterChip(
                                            selected = ui.categoryId == cat.id,
                                            onClick = { vm.setCategory(cat.id) },
                                            label = { Text(cat.localName()) },
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SingleChoiceSegmentedButtonRow {
                                    SortOrder.entries.forEachIndexed { i, so ->
                                        SegmentedButton(
                                            selected = ui.sort == so,
                                            onClick = { vm.setSort(so) },
                                            shape = SegmentedButtonDefaults.itemShape(i, SortOrder.entries.size),
                                        ) { Text(stringResource(if (so == SortOrder.UPCOMING) R.string.section_upcoming else R.string.section_latest)) }
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) {
                                    when {
                                        sync.failed -> Text(stringResource(R.string.sync_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                        sync.lastSyncedAt > 0 -> Text(
                                            stringResource(R.string.last_synced, if (DateUtils.isToday(sync.lastSyncedAt)) Dates.time(sync.lastSyncedAt) else Dates.dateTime(sync.lastSyncedAt)) + " · " + stringResource(R.string.saved_offline),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (online) TextButton(onClick = vm::refresh, enabled = !sync.running) { Text(stringResource(R.string.sync_now)) }
                            }
                        }
                        LuxurySectionHeading(
                            title = stringResource(if (ui.sort == SortOrder.UPCOMING) R.string.featured_events else R.string.latest_events),
                            supporting = stringResource(R.string.latest_events),
                        )
                    }
                }

                if (items.isEmpty() && !sync.running) {
                    item(key = "empty") {
                        MessageState(
                            title = stringResource(R.string.no_results),
                            body = stringResource(if (online) R.string.no_results_hint else R.string.no_results_offline),
                            icon = Icons.Outlined.EventBusy,
                            actionLabel = stringResource(R.string.retry),
                            onAction = vm::refresh,
                            modifier = Modifier.padding(top = 24.dp),
                        )
                    }
                }

                itemsIndexed(items, key = { _, it -> it.id }) { index, listing ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // The first upcoming listing with an image is the featured card (final design).
                        ListingCard(
                            listing,
                            onClick = { onOpen(listing.id) },
                            featured = index == 0 && listing.imageUrl != null && ui.sort == SortOrder.UPCOMING,
                        )
                        if (canShowAds && online && (index + 1) % AD_EVERY == 0) {
                            // Native ads are preferred (spec §3.2); without a native unit a banner is used.
                            if (BuildConfig.ADMOB_NATIVE_UNIT_ID.isNotBlank()) FeedNativeAd(stringResource(R.string.ad_label))
                            else BannerAd()
                        }
                    }
                }
            }
        }
    }
}

private fun QuickFilter.label() = when (this) {
    QuickFilter.ALL -> R.string.chip_all
    QuickFilter.TODAY -> R.string.chip_today
    QuickFilter.WEEKEND -> R.string.chip_weekend
    QuickFilter.MONTH -> R.string.chip_month
    QuickFilter.FREE -> R.string.chip_free
    QuickFilter.GATHERINGS -> R.string.chip_gatherings
    QuickFilter.ANNOUNCEMENTS -> R.string.chip_announcements
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoverFiltersDialog(
    ui: DiscoverUi,
    categories: List<CategoryDto>,
    onDismiss: () -> Unit,
    onChooseScope: () -> Unit,
    onClear: () -> Unit,
    onApply: (QuickFilter, String?, String?, String?, String?, String?, String) -> Unit,
) {
    var quick by remember(ui.quick) { mutableStateOf(ui.quick) }
    var category by remember(ui.categoryId) { mutableStateOf(ui.categoryId) }
    var type by remember(ui.filterType) { mutableStateOf(ui.filterType) }
    var attendance by remember(ui.attendance) { mutableStateOf(ui.attendance) }
    var admission by remember(ui.admission) { mutableStateOf(ui.admission) }
    var language by remember(ui.language) { mutableStateOf(ui.language) }
    var organizer by remember(ui.organizer) { mutableStateOf(ui.organizer) }
    val contentLanguages = remember { Languages.contentChoices(emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { LuxurySectionHeading(title = stringResource(R.string.filter_advanced), eyebrow = "DISCOVER") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TextButton(onClick = onChooseScope) {
                    Icon(Icons.Outlined.Place, contentDescription = null)
                    Text(stringResource(R.string.filter_scope))
                }
                LuxuryPanel(padding = 14.dp) {
                    Text(stringResource(R.string.filter_date_range), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(QuickFilter.ALL, QuickFilter.TODAY, QuickFilter.WEEKEND, QuickFilter.MONTH).forEach { option ->
                            FilterChip(selected = quick == option, onClick = { quick = option }, label = { Text(stringResource(option.label())) })
                        }
                    }
                }
                LuxuryPanel(padding = 14.dp) {
                    Text(stringResource(R.string.field_category), style = MaterialTheme.typography.titleSmall)
                    Dropdown(
                        stringResource(R.string.field_category),
                        listOf("") + categories.filterNot { it.isOther }.map { it.id },
                        category.orEmpty(),
                        { id ->
                            if (id.isBlank()) stringResource(R.string.chip_all)
                            else categories.firstOrNull { it.id == id }?.localName().orEmpty()
                        },
                    ) { category = it.ifBlank { null } }
                }
                LuxuryPanel(padding = 14.dp) {
                    Text(stringResource(R.string.filter_listing_type), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == null, onClick = { type = null }, label = { Text(stringResource(R.string.chip_all)) })
                        listOf("event", "announcement", "gathering", "call_for_participation").forEach { option ->
                            FilterChip(selected = type == option, onClick = { type = option }, label = { Text(stringResource(listingTypeLabel(option))) })
                        }
                    }
                }
                LuxuryPanel(padding = 14.dp) {
                    Text(stringResource(R.string.filter_attendance), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = attendance == null, onClick = { attendance = null }, label = { Text(stringResource(R.string.chip_all)) })
                        listOf("in_person", "online", "hybrid", "not_applicable").forEach { option ->
                            FilterChip(selected = attendance == option, onClick = { attendance = option }, label = { Text(stringResource(attendanceLabel(option))) })
                        }
                    }
                }
                LuxuryPanel(padding = 14.dp) {
                    Text(stringResource(R.string.filter_admission), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = admission == null, onClick = { admission = null }, label = { Text(stringResource(R.string.chip_all)) })
                        listOf("free", "paid", "donation", "invitation_only", "not_applicable").forEach { option ->
                            FilterChip(selected = admission == option, onClick = { admission = option }, label = { Text(stringResource(admissionLabel(option))) })
                        }
                    }
                }
                LuxuryPanel(padding = 14.dp) {
                    Text(stringResource(R.string.filter_content_language), style = MaterialTheme.typography.titleSmall)
                    Dropdown(
                        stringResource(R.string.filter_content_language),
                        listOf("") + contentLanguages,
                        language.orEmpty(),
                        { if (it.isBlank()) stringResource(R.string.chip_all) else Languages.nativeName(it) },
                    ) { language = it.ifBlank { null } }
                    online.eventeu.app.ui.publish.Field(
                        organizer,
                        { organizer = it },
                        stringResource(R.string.filter_organizer),
                        maxLength = 120,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(quick, category, type, attendance, admission, language, organizer) }) {
                Text(stringResource(R.string.filter_apply))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    quick = QuickFilter.ALL
                    category = null
                    type = null
                    attendance = null
                    admission = null
                    language = null
                    organizer = ""
                    onClear()
                }) { Text(stringResource(R.string.filter_clear)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}
