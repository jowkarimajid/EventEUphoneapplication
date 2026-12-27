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
import online.eventeu.app.data.db.range
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.resultOf
import online.eventeu.app.data.sync.SyncUi
import online.eventeu.app.ui.onlineFlow
import java.time.Instant
import java.time.ZoneId

/** Quick filters on the Discover screen (spec §21.5). */
enum class QuickFilter {
    ALL, TODAY, TOMORROW, WEEKEND, THIS_MONTH, THIS_SEASON, THIS_YEAR, NEXT_7_DAYS, NEXT_30_DAYS, GATHERINGS, ANNOUNCEMENTS;

    companion object {
        /** The choices under the search box. */
        val CHIPS = listOf(TODAY, WEEKEND, THIS_MONTH, THIS_SEASON, THIS_YEAR)

        /** The date choices in the filter dialog. */
        val DATES = listOf(ALL, TODAY, TOMORROW, WEEKEND, THIS_MONTH, THIS_SEASON, THIS_YEAR, NEXT_7_DAYS, NEXT_30_DAYS)
    }
}

data class DiscoverUi(
    val quick: QuickFilter = QuickFilter.ALL,
    val categoryId: String? = null,
    val listingType: String? = null,
    val admissionType: String? = null,
    val attendanceType: String? = null,
    val languageCode: String? = null,
    val text: String = "",
    /** Free-text city refinement when the city is not in the reference catalogue. */
    val customCityQuery: String? = null,
)

/** What Discover lists now. [hasMore]: scrolling to the end can show more of them. */
data class Feed(val items: List<ListingEntity> = emptyList(), val hasMore: Boolean = false)

enum class MoreState { IDLE, LOADING, FAILED }

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class DiscoverViewModel(app: Application) : AndroidViewModel(app) {
    private val c = (app as EventEuApp).container

    val settings: StateFlow<AppSettings?> = c.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val online: StateFlow<Boolean> = app.onlineFlow().stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val _ui = MutableStateFlow(DiscoverUi())
    val ui: StateFlow<DiscoverUi> = _ui

    private val _categories = MutableStateFlow<List<CategoryDto>>(emptyList())
    val categories: StateFlow<List<CategoryDto>> = _categories

    val sync: StateFlow<SyncUi> = c.sync.state

    /** Server results for "all countries", the only choice that is not on the phone. */
    private val _remote = MutableStateFlow<SearchResults?>(null)

    /** How many downloaded listings are shown; grows while scrolling, starts again for other filters. */
    private val localLimit = MutableStateFlow(LOCAL_PAGE)

    private val localFeed = combine(settings, _ui) { s, ui -> ui.toFilter(s) }
        .distinctUntilChanged()
        .debounce { if (it.text == null) 0 else TYPING_MS }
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

    /** Why the next page did not come, while [more] is FAILED. */
    val moreError = MutableStateFlow<ErrorCode?>(null)

    init {
        viewModelScope.launch { _categories.value = resultOf { c.reference.categories() }.getOrDefault(emptyList()) }
        viewModelScope.launch {
            // The connection came back after a sync that failed.
            online.collect { if (it && sync.value.failed) refresh() }
        }
        viewModelScope.launch {
            combine(_ui.debounce(350).distinctUntilChanged(), online, settings) { ui, on, _ -> listOfNotNull(ui.customCityQuery, ui.text.trim().takeIf { it.isNotBlank() }).joinToString(" ").trim() to on }
                .collect { (text, on) -> searchRemote(text, on) }
        }
    }

    private fun DiscoverUi.toFilter(s: AppSettings?) = DiscoverFilter(
        country = s?.countryCode,
        cityId = s?.cityId?.takeIf { s.countryCode != null },
        categoryId = categoryId,
        listingType = listingType ?: when (quick) {
            QuickFilter.GATHERINGS -> "gathering"
            QuickFilter.ANNOUNCEMENTS -> "announcement"
            else -> null
        },
        admissionType = admissionType,
        attendanceType = attendanceType,
        languageCode = languageCode,
        window = when (quick) {
            QuickFilter.TODAY -> DateWindow.TODAY
            QuickFilter.TOMORROW -> DateWindow.TOMORROW
            QuickFilter.WEEKEND -> DateWindow.WEEKEND
            QuickFilter.NEXT_7_DAYS -> DateWindow.WEEK
            QuickFilter.NEXT_30_DAYS -> DateWindow.MONTH
            QuickFilter.THIS_MONTH -> DateWindow.THIS_MONTH
            QuickFilter.THIS_SEASON -> DateWindow.THIS_SEASON
            QuickFilter.THIS_YEAR -> DateWindow.THIS_YEAR
            else -> null
        },
        text = listOfNotNull(customCityQuery, text.trim().takeIf { it.isNotBlank() }).joinToString(" ").ifBlank { null },
    )

    private suspend fun searchRemote(text: String, isOnline: Boolean) {
        _more.value = MoreState.IDLE
        val ui = _ui.value
        val s = settings.value
        if (!isOnline || s?.country != AppSettings.ALL_COUNTRIES) {
            _remote.value = null
            return
        }
        val filter = ui.toFilter(s)
        // The server has no name for these periods, so it gets their dates.
        val period = filter.window
            ?.takeIf { it == DateWindow.THIS_MONTH || it == DateWindow.THIS_SEASON || it == DateWindow.THIS_YEAR }
            ?.range(Instant.now(), ZoneId.systemDefault())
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
                    free = ui.admissionType == "free",
                    `when` = when (ui.quick) {
                        QuickFilter.TODAY -> "today"
                        QuickFilter.TOMORROW -> "tomorrow"
                        QuickFilter.WEEKEND -> "weekend"
                        QuickFilter.NEXT_7_DAYS -> "week"
                        QuickFilter.NEXT_30_DAYS -> "month"
                        else -> null
                    },
                    from = period?.first?.let { Instant.ofEpochMilli(it).toString() },
                    to = period?.second?.let { Instant.ofEpochMilli(it).toString() },
                    sort = "upcoming",
                    timezone = ZoneId.systemDefault().id,
                    limit = 50,
                ),
            )
        }.onFailure { c.errors.record(ErrorCode.SEARCH, it) }.getOrNull() // offline or failed requests fall back to the local SQL filter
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
            val longer = resultOf { c.listings.fetchMore(shown) }
                .onFailure { moreError.value = c.errors.record(ErrorCode.NEXT_PAGE, it) }.getOrNull()
            // Another search may have replaced the list meanwhile; then this page belongs nowhere.
            if (_remote.value !== shown) return@launch
            if (longer != null) _remote.value = longer
            _more.value = if (longer != null) MoreState.IDLE else MoreState.FAILED
        }
    }

    fun setQuick(q: QuickFilter) = _ui.update { it.copy(quick = q) }
    fun setCategory(id: String?) = _ui.update { it.copy(categoryId = if (it.categoryId == id) null else id) }
    fun setCategoryFilter(id: String?) = _ui.update { it.copy(categoryId = id) }

    /** Back to everything in the chosen country, which is on the phone. */
    fun resetDiscovery() {
        _ui.value = DiscoverUi()
        val s = settings.value ?: return
        val country = s.countryCode ?: return
        if (s.cityId != null) viewModelScope.launch { c.settings.setScope(country, s.countryName.orEmpty(), null, null) }
    }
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
        )
    }

    fun clearAdvancedFilters() = applyAdvancedFilters(null, null, null, null)

    fun refresh() = c.sync.refresh()

    private companion object {
        const val LOCAL_PAGE = 200

        /** Wait this long for the next letter before searching. */
        const val TYPING_MS = 200L
    }
}
