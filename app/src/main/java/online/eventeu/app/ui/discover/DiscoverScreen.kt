package online.eventeu.app.ui.discover

import android.text.format.DateUtils
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.BuildConfig
import online.eventeu.app.ads.FeedNativeAd
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.AppSettings
import online.eventeu.app.data.db.SortOrder
import online.eventeu.app.data.api.CategoryDto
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
import online.eventeu.app.ui.components.symbol

private const val AD_EVERY = 6

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DiscoverScreen(
    onOpen: (String) -> Unit,
    onOpenScope: () -> Unit = {},
    initialCustomCityQuery: String? = null,
    vm: DiscoverViewModel = viewModel(),
) {
    val container = (LocalContext.current.applicationContext as EventEuApp).container
    val settings by vm.settings.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val feed by vm.feed.collectAsStateWithLifecycle()
    val listings = feed.items
    val more by vm.more.collectAsStateWithLifecycle()
    val sync by vm.sync.collectAsStateWithLifecycle()
    val online by vm.online.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val canShowAds = rememberAdsAllowed()
    var filtersOpen by remember { mutableStateOf(false) }
    var inspectorExpanded by remember { mutableStateOf(false) }
    var previewState by remember { mutableStateOf("Live") }
    LaunchedEffect(initialCustomCityQuery) { vm.setCustomCityQuery(initialCustomCityQuery) }

    if (filtersOpen) {
        DiscoverFiltersDialog(
            ui = ui,
            categories = categories,
            onDismiss = { filtersOpen = false },
            onApply = { date, type, admission, attendance, language, categoryId ->
                val datePresets = setOf(
                    QuickFilter.ALL, QuickFilter.TODAY, QuickFilter.TOMORROW,
                    QuickFilter.WEEKEND, QuickFilter.NEXT_7_DAYS, QuickFilter.NEXT_30_DAYS,
                )
                if (date != QuickFilter.ALL || ui.quick in datePresets) vm.setQuick(date)
                vm.applyAdvancedFilters(type, admission, attendance, language)
                vm.setCategoryFilter(categoryId)
                filtersOpen = false
            },
            onClear = {
                vm.clearAdvancedFilters()
                vm.setQuick(QuickFilter.ALL)
                vm.setCategoryFilter(null)
                filtersOpen = false
            },
        )
    }

    val currentSettings = settings
    if (currentSettings != null && currentSettings.country == null) {
        MessageState(
            title = stringResource(R.string.no_scope_title),
            body = stringResource(R.string.no_scope_hint),
            icon = Icons.Outlined.TravelExplore,
            actionLabel = stringResource(R.string.choose_location),
            onAction = onOpenScope,
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = sync.running,
            onRefresh = vm::refresh,
            // Measure the refresh container against the remaining screen height.
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                stickyHeader(key = "discover-sticky-header") {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxWidth(),
                        shadowElevation = 2.dp,
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Box(
                                        Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("E", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                                    }
                                    Text("EventEU", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                                }
                                AssistChip(
                                    onClick = onOpenScope,
                                    label = {
                                        Text(
                                            if (currentSettings?.country == AppSettings.ALL_COUNTRIES) stringResource(R.string.all_countries)
                                            else listOfNotNull(ui.customCityQuery ?: currentSettings?.cityName, currentSettings?.countryName)
                                                .joinToString(", ").ifBlank { stringResource(R.string.choose_location) },
                                            maxLines = 1,
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Outlined.Place, contentDescription = null) },
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistChip(
                                    onClick = onOpenScope,
                                    label = {
                                        Text(
                                            if (currentSettings?.country == AppSettings.ALL_COUNTRIES) stringResource(R.string.all_countries)
                                            else currentSettings?.countryName ?: stringResource(R.string.choose_country),
                                            maxLines = 1,
                                        )
                                    },
                                )
                                AssistChip(
                                    onClick = onOpenScope,
                                    label = {
                                        Text(
                                            if (currentSettings?.country == AppSettings.ALL_COUNTRIES) stringResource(R.string.all_cities)
                                            else ui.customCityQuery ?: currentSettings?.cityName ?: stringResource(R.string.choose_city),
                                            maxLines = 1,
                                        )
                                    },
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
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    placeholder = { Text(stringResource(R.string.discover_search_hint)) },
                                )
                                TextButton(onClick = vm::resetDiscovery) {
                                    Text(stringResource(R.string.reset_discovery))
                                }
                                IconButton(onClick = { filtersOpen = true }) {
                                    Icon(Icons.Outlined.Tune, contentDescription = stringResource(R.string.search_filters_title))
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                item {
                                    FilterChip(
                                        selected = ui.quick == QuickFilter.TODAY,
                                        onClick = { vm.setQuick(if (ui.quick == QuickFilter.TODAY) QuickFilter.ALL else QuickFilter.TODAY) },
                                        label = { Text(stringResource(R.string.chip_today)) },
                                        shape = CircleShape,
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = ui.quick == QuickFilter.WEEKEND,
                                        onClick = { vm.setQuick(if (ui.quick == QuickFilter.WEEKEND) QuickFilter.ALL else QuickFilter.WEEKEND) },
                                        label = { Text(stringResource(R.string.chip_weekend)) },
                                        shape = CircleShape,
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = ui.quick == QuickFilter.FREE,
                                        onClick = { vm.setQuick(if (ui.quick == QuickFilter.FREE) QuickFilter.ALL else QuickFilter.FREE) },
                                        label = { Text(stringResource(R.string.chip_free)) },
                                        shape = CircleShape,
                                    )
                                }
                                item {
                                    AssistChip(
                                        onClick = { vm.setSort(if (ui.sort == SortOrder.UPCOMING) SortOrder.NEWEST else SortOrder.UPCOMING) },
                                        label = { Text(stringResource(if (ui.sort == SortOrder.UPCOMING) R.string.section_upcoming else R.string.section_latest)) },
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "discover-state-inspector") {
                    StateInspectorCard(
                        expanded = inspectorExpanded,
                        selected = previewState,
                        onToggle = { inspectorExpanded = !inspectorExpanded },
                        onSelect = { previewState = it },
                    )
                }

                if (categories.isNotEmpty()) {
                    item(key = "discover-category-stories") {
                        CategoryStoryStrip(
                            categories = categories,
                            selectedId = ui.categoryId,
                            onSelect = vm::setCategory,
                        )
                    }
                }

                if (previewState == "Offline" || !online) {
                    item(key = "discover-offline-banner") { OfflineBanner(Modifier.padding(horizontal = 16.dp)) }
                }
                if (previewState == "Syncing" || sync.running) {
                    item(key = "discover-syncing") {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val firstDownload = sync.running && sync.total > 0
                            if (firstDownload) {
                                LinearProgressIndicator(progress = { sync.downloaded.toFloat() / sync.total }, modifier = Modifier.weight(1f))
                            } else {
                                LinearProgressIndicator(Modifier.weight(1f))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (firstDownload) stringResource(R.string.download_progress, sync.downloaded, sync.total) else "Synchronizing…",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
                if (previewState == "Sync Failure" || sync.failed) {
                    item(key = "discover-sync-failure") {
                        Surface(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Sync failed. Check your connection.",
                                    Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                TextButton(onClick = vm::refresh) { Text(stringResource(R.string.retry)) }
                            }
                        }
                    }
                }

                when {
                    previewState == "Loading" -> item(key = "discover-loading") { DiscoverLoadingCard() }
                    previewState == "No Scope" -> item(key = "discover-no-scope") {
                        MessageState(
                            title = stringResource(R.string.no_scope_title),
                            body = stringResource(R.string.no_scope_hint),
                            icon = Icons.Outlined.TravelExplore,
                            actionLabel = stringResource(R.string.choose_location),
                            onAction = onOpenScope,
                            modifier = Modifier.padding(top = 20.dp),
                        )
                    }
                    previewState == "No Results" || (listings.isEmpty() && !sync.running) -> item(key = "discover-empty") {
                        MessageState(
                            title = stringResource(R.string.no_results),
                            body = stringResource(if (online) R.string.no_results_hint else R.string.no_results_offline),
                            icon = Icons.Outlined.EventBusy,
                            actionLabel = stringResource(R.string.retry),
                            onAction = vm::refresh,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                        )
                    }
                    else -> {
                        if (listings.isNotEmpty()) {
                            item(key = "discover-results-heading") {
                                EditorialSectionHeader(
                                    title = stringResource(if (ui.sort == SortOrder.UPCOMING) R.string.section_upcoming else R.string.section_latest),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                )
                            }
                        }
                        itemsIndexed(listings, key = { _, listing -> listing.id }) { index, listing ->
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (index == 0 && listing.imageUrl != null && ui.sort == SortOrder.UPCOMING) {
                                    DiscoverFeaturedCarousel(listing, onClick = { onOpen(listing.id) })
                                } else {
                                    ListingCard(
                                        listing,
                                        onClick = { onOpen(listing.id) },
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                                if (canShowAds && online && (index + 1) % AD_EVERY == 0) {
                                    if (BuildConfig.ADMOB_NATIVE_UNIT_ID.isNotBlank()) {
                                        FeedNativeAd(stringResource(R.string.ad_label), Modifier.padding(horizontal = 16.dp))
                                    } else {
                                        BannerAd(Modifier.padding(horizontal = 16.dp))
                                    }
                                }
                            }
                        }
                        if (feed.hasMore) {
                            item(key = "discover-more") {
                                // Runs when the end of the list comes into view, again after each page.
                                LaunchedEffect(listings.size) { vm.loadMore() }
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    if (more == MoreState.FAILED) {
                                        TextButton(onClick = vm::loadMore) { Text(stringResource(R.string.retry)) }
                                    } else {
                                        LinearProgressIndicator(Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }
                        item(key = "discover-bottom-ad") {
                            if (canShowAds && online) BannerAd(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryStoryStrip(
    categories: List<online.eventeu.app.data.api.CategoryDto>,
    selectedId: String?,
    onSelect: (String) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(categories, key = { it.id }) { category ->
            val selected = selectedId == category.id
            val symbol = category.symbol()
            Column(
                modifier = Modifier.width(68.dp).clickable { onSelect(category.id) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier.size(58.dp)
                        .clip(CircleShape)
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            CircleShape,
                        )
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        symbol,
                        fontSize = 22.sp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    category.localName(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun StateInspectorCard(
    expanded: Boolean,
    selected: String,
    onToggle: () -> Unit,
    onSelect: (String) -> Unit,
) {
    if (!BuildConfig.DEBUG) return
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onToggle),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Inspect Discover States", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (expanded) "−" else "+", color = MaterialTheme.colorScheme.primary)
            }
            if (expanded) {
                val states = listOf("Live", "Loading", "No Scope", "No Results", "Offline", "Syncing", "Sync Failure")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(states) { state ->
                        SuggestionChip(
                            onClick = { onSelect(state) },
                            label = { Text(state, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                Text("Preview: $selected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun DiscoverLoadingCard() {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
            Box(Modifier.fillMaxWidth(.65f).height(14.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh))
            Box(Modifier.fillMaxWidth(.9f).height(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh))
            Box(Modifier.fillMaxWidth(.45f).height(14.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh))
        }
    }
}


@Composable
private fun DiscoverFeaturedCarousel(
    listing: online.eventeu.app.data.db.ListingEntity,
    onClick: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    Box(Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            if (page == 0) {
                ListingCard(
                    listing,
                    onClick = onClick,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    featured = true,
                )
            } else {
                Surface(
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        Modifier.fillMaxWidth().height(220.dp).padding(24.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "EVENTEU · FEATURED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(listing.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                            if (listing.description.isNotBlank()) {
                                Text(
                                    listing.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                )
                            }
                        }
                        Text(
                            online.eventeu.app.ui.components.listingMetaLine(listing),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Surface(
            Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 28.dp),
            color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = .88f),
            shape = CircleShape,
        ) {
            Text(
                "${pagerState.currentPage + 1} / 2",
                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.inverseOnSurface,
                style = MaterialTheme.typography.labelSmall,
            )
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
    categories: List<CategoryDto>,
    onDismiss: () -> Unit,
    onApply: (date: QuickFilter, listingType: String?, admission: String?, attendance: String?, language: String?, categoryId: String?) -> Unit,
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
    var categoryId by remember(ui.categoryId) { mutableStateOf(ui.categoryId.orEmpty()) }
    var admission by remember(ui.admissionType) { mutableStateOf(ui.admissionType.orEmpty()) }
    var attendance by remember(ui.attendanceType) { mutableStateOf(ui.attendanceType.orEmpty()) }
    var language by remember(ui.languageCode) { mutableStateOf(ui.languageCode.orEmpty()) }
    val listingTypes = listOf("", "event", "announcement", "gathering", "call_for_participation")
    val categoryOptions = listOf("") + categories.sortedBy { it.sortOrder }.map { it.id }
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
                                        categoryId.ifBlank { null },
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
                        label = stringResource(R.string.field_category),
                        options = categoryOptions,
                        selected = categoryId,
                        text = { value ->
                            if (value.isBlank()) stringResource(R.string.filter_any)
                            else categories.firstOrNull { it.id == value }?.localName() ?: value
                        },
                    ) { categoryId = it }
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
