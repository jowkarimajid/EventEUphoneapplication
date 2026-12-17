package online.eventeu.app.ui.discover

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RectangleShape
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
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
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
import online.eventeu.app.ui.components.Dates
import online.eventeu.app.ui.components.EditorialPageHeader
import online.eventeu.app.ui.components.admissionLabel
import online.eventeu.app.ui.components.attendanceLabel
import online.eventeu.app.ui.components.listingTypeLabel
import online.eventeu.app.i18n.Languages
import online.eventeu.app.ui.publish.Dropdown
import online.eventeu.app.ui.components.EditorialSectionHeader
import online.eventeu.app.ui.components.ListingCard
import online.eventeu.app.ui.components.MessageState
import online.eventeu.app.ui.components.OfflineBanner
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
    var filtersOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (pickScope) {
        ScopePickerDialog(onDismiss = { pickScope = false }, onPicked = { country, city ->
            pickScope = false
            scope.launch { container.changeScope(country, city) }
        })
    }
    if (filtersOpen) {
        DiscoverFiltersDialog(
            ui = ui,
            onDismiss = { filtersOpen = false },
            onApply = { date, type, admission, attendance, language ->
                val datePresets = setOf(
                    QuickFilter.ALL, QuickFilter.TODAY, QuickFilter.TOMORROW,
                    QuickFilter.WEEKEND, QuickFilter.NEXT_7_DAYS, QuickFilter.NEXT_30_DAYS,
                )
                if (date != QuickFilter.ALL || ui.quick in datePresets) vm.setQuick(date)
                vm.applyAdvancedFilters(type, admission, attendance, language)
                filtersOpen = false
            },
            onClear = {
                vm.clearAdvancedFilters()
                vm.setQuick(QuickFilter.ALL)
                vm.setCategory(null)
                filtersOpen = false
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // The geographic scope is shown as two distinct controls, as in screen 02.
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = { pickScope = true },
                                label = { Text(s?.countryName?.ifBlank { null } ?: stringResource(R.string.choose_country), maxLines = 1) },
                                leadingIcon = { Icon(Icons.Outlined.Place, null) },
                            )
                            AssistChip(
                                onClick = { pickScope = true },
                                label = { Text(s?.cityName?.ifBlank { null } ?: stringResource(R.string.choose_city), maxLines = 1) },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = ui.text,
                                onValueChange = vm::setText,
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = CircleShape,
                                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                placeholder = { Text(stringResource(R.string.discover_search_hint)) },
                            )
                            IconButton(onClick = { filtersOpen = true }) {
                                Icon(Icons.Outlined.Tune, contentDescription = stringResource(R.string.search_filters_title))
                            }
                        }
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

                if (items.isNotEmpty()) {
                    item(key = "results-heading") {
                        EditorialSectionHeader(
                            title = stringResource(if (ui.sort == SortOrder.UPCOMING) R.string.section_upcoming else R.string.section_latest),
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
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
    QuickFilter.TOMORROW -> R.string.chip_tomorrow
    QuickFilter.WEEKEND -> R.string.chip_weekend
    QuickFilter.NEXT_7_DAYS -> R.string.chip_next_7_days
    QuickFilter.NEXT_30_DAYS -> R.string.chip_next_30_days
    QuickFilter.FREE -> R.string.chip_free
    QuickFilter.GATHERINGS -> R.string.chip_gatherings
    QuickFilter.ANNOUNCEMENTS -> R.string.chip_announcements
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscoverFiltersDialog(
    ui: DiscoverUi,
    onDismiss: () -> Unit,
    onApply: (date: QuickFilter, listingType: String?, admission: String?, attendance: String?, language: String?) -> Unit,
    onClear: () -> Unit,
) {
    var date by remember(ui.quick) {
        mutableStateOf(
            ui.quick.takeIf {
                it in setOf(QuickFilter.ALL, QuickFilter.TODAY, QuickFilter.TOMORROW, QuickFilter.WEEKEND, QuickFilter.NEXT_7_DAYS, QuickFilter.NEXT_30_DAYS)
            } ?: QuickFilter.ALL,
        )
    }
    var listingType by remember(ui.listingType) { mutableStateOf(ui.listingType.orEmpty()) }
    var admission by remember(ui.admissionType) { mutableStateOf(ui.admissionType.orEmpty()) }
    var attendance by remember(ui.attendanceType) { mutableStateOf(ui.attendanceType.orEmpty()) }
    var language by remember(ui.languageCode) { mutableStateOf(ui.languageCode.orEmpty()) }
    val listingTypes = listOf("", "event", "announcement", "gathering", "call_for_participation")
    val admissions = listOf("", "free", "paid", "donation", "invitation_only", "not_applicable")
    val attendances = listOf("", "in_person", "online", "hybrid", "not_applicable")
    val languages = remember { listOf("") + Languages.CONTENT.sortedBy { Languages.nativeName(it) } }
    val dateOptions = listOf(
        QuickFilter.ALL,
        QuickFilter.TODAY,
        QuickFilter.TOMORROW,
        QuickFilter.WEEKEND,
        QuickFilter.NEXT_7_DAYS,
        QuickFilter.NEXT_30_DAYS,
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            color = MaterialTheme.colorScheme.background,
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(stringResource(R.string.search_filters_title)) },
                        navigationIcon = {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back))
                            }
                        },
                    )
                },
                bottomBar = {
                    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = onClear) { Text(stringResource(R.string.clear)) }
                            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                            Button(
                                onClick = {
                                    onApply(
                                        date,
                                        listingType.ifBlank { null },
                                        admission.ifBlank { null },
                                        attendance.ifBlank { null },
                                        language.ifBlank { null },
                                    )
                                },
                            ) { Text(stringResource(R.string.apply)) }
                        }
                    }
                },
            ) { padding ->
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    EditorialPageHeader(
                        title = stringResource(R.string.search_filters_title),
                        subtitle = stringResource(R.string.search_filters_hint),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditorialSectionHeader(title = stringResource(R.string.filter_date))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(dateOptions) { choice ->
                                FilterChip(
                                    selected = date == choice,
                                    onClick = { date = choice },
                                    label = { Text(stringResource(choice.label())) },
                                )
                            }
                        }
                    }
                    Dropdown(
                        label = stringResource(R.string.field_listing_type),
                        options = listingTypes,
                        selected = listingType,
                        text = { value -> if (value.isBlank()) stringResource(R.string.filter_any) else stringResource(listingTypeLabel(value)) },
                    ) { listingType = it }
                    Dropdown(
                        label = stringResource(R.string.field_admission),
                        options = admissions,
                        selected = admission,
                        text = { value -> if (value.isBlank()) stringResource(R.string.filter_any) else stringResource(admissionLabel(value)) },
                    ) { admission = it }
                    Dropdown(
                        label = stringResource(R.string.field_attendance),
                        options = attendances,
                        selected = attendance,
                        text = { value -> if (value.isBlank()) stringResource(R.string.filter_any) else stringResource(attendanceLabel(value)) },
                    ) { attendance = it }
                    Dropdown(
                        label = stringResource(R.string.field_language),
                        options = languages,
                        selected = language,
                        text = { value -> if (value.isBlank()) stringResource(R.string.filter_any) else Languages.nativeName(value) },
                    ) { language = it }
                }
            }
        }
    }
}
