package online.eventeu.app.ui.discover

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TravelExplore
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
import online.eventeu.app.ui.components.Dates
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
    val scope = rememberCoroutineScope()

    if (pickScope) {
        ScopePickerDialog(onDismiss = { pickScope = false }, onPicked = { country, city ->
            pickScope = false
            scope.launch { container.changeScope(country, city) }
        })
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
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    stringResource(R.string.app_name).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    stringResource(R.string.nav_discover),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            TextButton(onClick = vm::refresh, enabled = online && !sync.running) {
                                Text(stringResource(R.string.sync_now))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = { pickScope = true },
                                label = {
                                    Text(s?.countryName ?: stringResource(R.string.choose_location))
                                },
                                leadingIcon = { Icon(Icons.Outlined.Place, null) },
                            )
                            AssistChip(
                                onClick = { pickScope = true },
                                label = {
                                    Text(s?.cityName ?: stringResource(R.string.choose_location))
                                },
                            )
                        }
                        OutlinedTextField(
                            value = ui.text,
                            onValueChange = vm::setText,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = CircleShape,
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
    QuickFilter.FREE -> R.string.chip_free
    QuickFilter.GATHERINGS -> R.string.chip_gatherings
    QuickFilter.ANNOUNCEMENTS -> R.string.chip_announcements
}
