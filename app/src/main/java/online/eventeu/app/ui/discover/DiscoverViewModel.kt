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
enum class QuickFilter { ALL, TODAY, WEEKEND, MONTH, FREE, GATHERINGS, ANNOUNCEMENTS }

data class DiscoverUi(
    val quick: QuickFilter = QuickFilter.ALL,
    val categoryId: String? = null,
    val filterType: String? = null,
    val attendance: String? = null,
    val admission: String? = null,
    val language: String? = null,
    val organizer: String = "",
    val sort: SortOrder = SortOrder.UPCOMING,
    val text: String = "",
)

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
    private val _remote = MutableStateFlow<List<ListingEntity>?>(null)

    private val localItems = combine(settings, _ui) { s, ui -> s to ui }
        .flatMapLatest { (s, ui) -> c.listings.observe(ui.toFilter(s)) }

    val items: StateFlow<List<ListingEntity>> = combine(localItems, _remote, _ui) { local, remote, ui ->
        (remote ?: local).filter { listing ->
            (ui.filterType == null || listing.listingType == ui.filterType) &&
                (ui.attendance == null || listing.attendanceType == ui.attendance) &&
                (ui.admission == null || listing.admissionType == ui.admission) &&
                (ui.language == null || listing.languageCode.equals(ui.language, ignoreCase = true)) &&
                (ui.organizer.isBlank() || listing.organizerName.orEmpty().contains(ui.organizer, ignoreCase = true) ||
                    listing.publisherName.contains(ui.organizer, ignoreCase = true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { _categories.value = resultOf { c.reference.categories() }.getOrDefault(emptyList()) }
        viewModelScope.launch {
            settings.map { it?.country to it?.cityId }.distinctUntilChanged()
                .collect { (country, _) -> if (country != null) refresh() }
        }
        viewModelScope.launch {
            combine(_ui.debounce(350).distinctUntilChanged(), online, settings) { ui, on, _ -> ui.text.trim() to on }
                .collect { (text, on) -> searchRemote(text, on) }
        }
        viewModelScope.launch {
            c.db.syncState().all().firstOrNull()?.let { s -> _sync.update { it.copy(lastSyncedAt = s.lastSyncedAt) } }
        }
    }

    private fun DiscoverUi.toFilter(s: AppSettings?) = DiscoverFilter(
        country = s?.country,
        cityId = s?.cityId,
        categoryId = categoryId,
        listingType = filterType ?: when (quick) {
            QuickFilter.GATHERINGS -> "gathering"
            QuickFilter.ANNOUNCEMENTS -> "announcement"
            else -> null
        },
        freeOnly = quick == QuickFilter.FREE,
        window = when (quick) {
            QuickFilter.TODAY -> DateWindow.TODAY
            QuickFilter.WEEKEND -> DateWindow.WEEKEND
            QuickFilter.MONTH -> DateWindow.MONTH
            else -> null
        },
        text = text.ifBlank { null },
        sort = sort,
    )

    private suspend fun searchRemote(text: String, isOnline: Boolean) {
        val ui = _ui.value
        val hasRemoteCriteria = text.length >= 2 ||
            ui.categoryId != null || ui.filterType != null || ui.attendance != null ||
            ui.admission != null || ui.language != null || ui.organizer.isNotBlank() ||
            ui.quick != QuickFilter.ALL
        if (!isOnline || !hasRemoteCriteria) {
            _remote.value = null
            return
        }
        val s = settings.value
        _remote.value = resultOf {
            c.listings.fetch(
                ListingQuery(
                    q = text.takeIf { it.length >= 2 },
                    country = s?.country,
                    city = s?.cityId,
                    category = ui.categoryId,
                    type = ui.toFilter(s).listingType,
                    attendance = ui.attendance,
                    admission = ui.admission,
                    language = ui.language,
                    organizer = ui.organizer.trim().ifBlank { null },
                    free = ui.quick == QuickFilter.FREE,
                    `when` = when (ui.quick) { QuickFilter.TODAY -> "today"; QuickFilter.WEEKEND -> "weekend"; QuickFilter.MONTH -> "month"; else -> null },
                    timezone = ZoneId.systemDefault().id,
                    limit = 50,
                ),
            )
        }.getOrNull() // offline or failing search falls back to local results
    }

    fun setQuick(q: QuickFilter) = _ui.update { it.copy(quick = q) }
    fun setCategory(id: String?) = _ui.update { it.copy(categoryId = if (it.categoryId == id) null else id) }
    fun setSort(s: SortOrder) = _ui.update { it.copy(sort = s) }
    fun setText(t: String) = _ui.update { it.copy(text = t) }
    fun setFilters(type: String?, attendance: String?, admission: String?, language: String?, organizer: String) =
        _ui.update {
            it.copy(
                filterType = type?.takeIf(String::isNotBlank),
                attendance = attendance?.takeIf(String::isNotBlank),
                admission = admission?.takeIf(String::isNotBlank),
                language = language?.takeIf(String::isNotBlank),
                organizer = organizer.trim(),
            )
        }

    private var syncJob: kotlinx.coroutines.Job? = null

    fun refresh() {
        syncJob?.cancel() // a scope change supersedes a running sync; applied batches stay consistent
        syncJob = viewModelScope.launch {
            val country = settings.value?.country ?: c.settings.settings.first().country ?: return@launch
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
}
