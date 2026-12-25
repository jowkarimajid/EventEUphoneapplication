package online.eventeu.app.ui.discover

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.data.AppSettings
import online.eventeu.app.data.SearchResults
import online.eventeu.app.data.api.CategoryDto
import online.eventeu.app.data.api.ListingQuery
import online.eventeu.app.data.db.DateWindow
import online.eventeu.app.data.db.DiscoverFilter
import online.eventeu.app.data.db.ListingEntity
import online.eventeu.app.data.db.SortOrder
import online.eventeu.app.data.resultOf
import online.eventeu.app.ui.onlineFlow
import java.time.ZoneId

/** Quick filters on the Discover screen (spec §21.5). */
enum class QuickFilter { ALL, TODAY, TOMORROW, WEEKEND, NEXT_7_DAYS, NEXT_30_DAYS, FREE, GATHERINGS, ANNOUNCEMENTS }

data class DiscoverUi(
    val quick: QuickFilter = QuickFilter.ALL,
    val allLocations: Boolean = false,
    val categoryId: String? = null,
    val listingType: String? = null,
    val admissionType: String? = null,
    val attendanceType: String? = null,
    val languageCode: String? = null,
    val sort: SortOrder = SortOrder.UPCOMING,
    val text: String = "",
    /** Free-text city refinement when the city is not in the reference catalogue. */
    val customCityQuery: String? = null,
)

/** What Discover lists now. [hasMore]: scrolling to the end can show more of them. */
data class Feed(val items: List<ListingEntity> = emptyList(), val hasMore: Boolean = false)

enum class MoreState { IDLE, LOADING, FAILED }

data class SyncUi(val running: Boolean = false, val failed: Boolean = false, val lastSyncedAt: Long = 0)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class DiscoverViewModel(app: Application) : AndroidViewModel(app) {
    private val c = (app as EventEuApp).container

    val settings: StateFlow<AppSettings?> = c.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val online: StateFlow<Boolean> = app.onlineFlow().stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val _ui = MutableStateFlow(DiscoverUi())
    val ui: StateFlow<DiscoverUi> = _ui

    private val _categories = MutableStateFlow<List<CategoryDto>>(emptyList())
    val categories: StateFlow<List<CategoryDto>> = _categories

    private val _sync = MutableStateFlow(SyncUi())
    val sync: StateFlow<SyncUi> = _sync

    /** Server search results while a text query is active and the device is online. */
    private val _remote = MutableStateFlow<SearchResults?>(null)

    /** How many downloaded listings are shown; grows while scrolling, starts again for other filters. */
    private val localLimit = MutableStateFlow(LOCAL_PAGE)

    private val localFeed = combine(settings, _ui) { s, ui -> ui.toFilter(s) }
        .distinctUntilChanged()
        .flatMapLatest { filter ->
            localLimit.value = LOCAL_PAGE
            localLimit.flatMapLatest { limit ->
                c.listings.observe(filter.copy(limit = limit)).map { Feed(it, hasMore = it.size >= limit) }
            }
        }

    val feed: StateFlow<Feed> = combine(localFeed, _remote) { local, remote ->
        remote?.let { Feed(it.items, hasMore = it.nextOffset != null) } ?: local
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Feed())

    private val _more = MutableStateFlow(MoreState.IDLE)
    val more: StateFlow<MoreState> = _more

    init {
        viewModelScope.launch { _categories.value = resultOf { c.reference.categories() }.getOrDefault(emptyList()) }
        viewModelScope.launch {
            settings.map { it?.country to it?.cityId }.distinctUntilChanged()
                .collect { (country, _) -> if (!country.isNullOrBlank() && country != AppSettings.ALL_COUNTRIES) refresh() }
        }
        viewModelScope.launch {
            combine(_ui.debounce(350).distinctUntilChanged(), online, settings) { ui, on, _ -> listOfNotNull(ui.customCityQuery, ui.text.trim().takeIf { it.isNotBlank() }).joinToString(" ").trim() to on }
                .collect { (text, on) -> searchRemote(text, on) }
        }
        viewModelScope.launch {
            c.db.syncState().all().firstOrNull()?.let { s -> _sync.update { it.copy(lastSyncedAt = s.lastSyncedAt) } }
        }
    }

    private fun DiscoverUi.toFilter(s: AppSettings?) = DiscoverFilter(
        country = if (allLocations) null else s?.countryCode,
        cityId = if (allLocations) null else s?.cityId?.takeIf { s.countryCode != null },
        categoryId = categoryId,
        listingType = listingType ?: when (quick) {
            QuickFilter.GATHERINGS -> "gathering"
            QuickFilter.ANNOUNCEMENTS -> "announcement"
            else -> null
        },
        admissionType = admissionType,
        attendanceType = attendanceType,
        languageCode = languageCode,
        freeOnly = quick == QuickFilter.FREE && admissionType == null,
        window = when (quick) {
            QuickFilter.TODAY -> DateWindow.TODAY
            QuickFilter.TOMORROW -> DateWindow.TOMORROW
            QuickFilter.WEEKEND -> DateWindow.WEEKEND
            QuickFilter.NEXT_7_DAYS -> DateWindow.WEEK
            QuickFilter.NEXT_30_DAYS -> DateWindow.MONTH
            else -> null
        },
        text = listOfNotNull(customCityQuery, text.trim().takeIf { it.isNotBlank() }).joinToString(" ").ifBlank { null },
        sort = sort,
    )

    private suspend fun searchRemote(text: String, isOnline: Boolean) {
        _more.value = MoreState.IDLE
        val ui = _ui.value
        val globalScope = ui.allLocations || settings.value?.country == AppSettings.ALL_COUNTRIES
        val hasFilters = globalScope || ui.customCityQuery != null || ui.quick != QuickFilter.ALL || ui.categoryId != null ||
            ui.listingType != null || ui.admissionType != null ||
            ui.attendanceType != null || ui.languageCode != null
        if (!isOnline || (text.length < 2 && !hasFilters)) {
            _remote.value = null
            return
        }
        val s = settings.value
        val filter = ui.toFilter(s)
        _remote.value = resultOf {
            c.listings.fetch(
                ListingQuery(
                    q = text.takeIf { it.length >= 2 },
                    country = filter.country,
                    city = filter.cityId,
                    category = ui.categoryId,
                    type = filter.listingType,
                    admission = ui.admissionType,
                    attendance = ui.attendanceType,
                    language = ui.languageCode,
                    free = (ui.quick == QuickFilter.FREE && ui.admissionType == null) || ui.admissionType == "free",
                    `when` = when (ui.quick) {
                        QuickFilter.TODAY -> "today"
                        QuickFilter.TOMORROW -> "tomorrow"
                        QuickFilter.WEEKEND -> "weekend"
                        QuickFilter.NEXT_7_DAYS -> "week"
                        QuickFilter.NEXT_30_DAYS -> "month"
                        else -> null
                    },
                    sort = if (ui.sort == SortOrder.NEWEST) "newest" else "upcoming",
                    timezone = ZoneId.systemDefault().id,
                    limit = 50,
                ),
            )
        }.getOrNull() // offline or failed requests fall back to the local SQL filter
    }

    /** Adds the next page: from the server for online results, else from the downloaded listings. */
    fun loadMore() {
        if (_more.value == MoreState.LOADING || !feed.value.hasMore) return
        val shown = _remote.value
        if (shown == null) {
            localLimit.update { it + LOCAL_PAGE }
            return
        }
        _more.value = MoreState.LOADING
        viewModelScope.launch {
            val longer = resultOf { c.listings.fetchMore(shown) }.getOrNull()
            // Another search may have replaced the list meanwhile; then this page belongs nowhere.
            if (_remote.value !== shown) return@launch
            if (longer != null) _remote.value = longer
            _more.value = if (longer != null) MoreState.IDLE else MoreState.FAILED
        }
    }

    fun setQuick(q: QuickFilter) = _ui.update { it.copy(quick = q) }
    fun setCategory(id: String?) = _ui.update { it.copy(categoryId = if (it.categoryId == id) null else id) }
    fun setCategoryFilter(id: String?) = _ui.update { it.copy(categoryId = id) }
    fun useSavedScope() = _ui.update { it.copy(allLocations = false) }

    fun resetDiscovery() = _ui.update {
        it.copy(
            quick = QuickFilter.ALL,
            allLocations = true,
            categoryId = null,
            listingType = null,
            admissionType = null,
            attendanceType = null,
            languageCode = null,
            text = "",
            customCityQuery = null,
        )
    }
    fun setSort(s: SortOrder) = _ui.update { it.copy(sort = s) }
    fun setText(t: String) = _ui.update { it.copy(text = t) }
    fun setCustomCityQuery(city: String?) = _ui.update { it.copy(customCityQuery = city?.trim()?.takeIf(String::isNotBlank)) }

    fun applyAdvancedFilters(
        listingType: String?,
        admissionType: String?,
        attendanceType: String?,
        languageCode: String?,
    ) = _ui.update {
        it.copy(
            listingType = listingType,
            admissionType = admissionType,
            attendanceType = attendanceType,
            languageCode = languageCode,
            quick = if (admissionType != null && it.quick == QuickFilter.FREE) QuickFilter.ALL else it.quick,
        )
    }

    fun clearAdvancedFilters() = applyAdvancedFilters(null, null, null, null)

    private var syncJob: kotlinx.coroutines.Job? = null

    fun refresh() {
        syncJob?.cancel() // a scope change supersedes a running sync; applied batches stay consistent
        syncJob = viewModelScope.launch {
            val country = settings.value?.country ?: c.settings.settings.first().country ?: return@launch
            if (country == AppSettings.ALL_COUNTRIES) return@launch
            _sync.update { it.copy(running = true, failed = false) }
            val ok = try {
                c.syncEngine.sync(country)
                true
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            _sync.update { SyncUi(running = false, failed = !ok, lastSyncedAt = if (ok) System.currentTimeMillis() else it.lastSyncedAt) }
        }
    }

    private companion object {
        const val LOCAL_PAGE = 200
    }
}
