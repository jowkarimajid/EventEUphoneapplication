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
import online.eventeu.app.data.db.SyncStateEntity
import online.eventeu.app.data.resultOf
import online.eventeu.app.data.sync.SyncWorker
import online.eventeu.app.ui.onlineFlow
import java.time.ZoneId

/** Quick filters on the Discover screen (spec §21.5). */
enum class QuickFilter { ALL, TODAY, WEEKEND, FREE, GATHERINGS, ANNOUNCEMENTS }

data class DiscoverUi(
    val quick: QuickFilter = QuickFilter.ALL,
    val categoryId: String? = null,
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

    val items: StateFlow<List<ListingEntity>> = combine(localItems, _remote) { local, remote -> remote ?: local }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { _categories.value = resultOf { c.reference.categories() }.getOrDefault(emptyList()) }
        viewModelScope.launch {
            settings.map { it?.country to it?.cityId }.distinctUntilChanged()
                .collect { (country, _) -> if (country != null) refresh() }
        }
        viewModelScope.launch {
            online.distinctUntilChanged().collect { connected ->
                if (connected) refresh()
            }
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
        listingType = when (quick) {
            QuickFilter.GATHERINGS -> "gathering"
            QuickFilter.ANNOUNCEMENTS -> "announcement"
            else -> null
        },
        freeOnly = quick == QuickFilter.FREE,
        window = when (quick) {
            QuickFilter.TODAY -> DateWindow.TODAY
            QuickFilter.WEEKEND -> DateWindow.WEEKEND
            else -> null
        },
        text = text.ifBlank { null },
        sort = sort,
    )

    private suspend fun searchRemote(text: String, isOnline: Boolean) {
        if (text.length < 2 || !isOnline) {
            _remote.value = null
            return
        }
        val s = settings.value
        val country = s?.country
        if (country != null) {
            val key = SyncStateEntity.key(country, s.cityId)
            val state = c.db.syncState().get(key)
            val hasLocalScope = c.db.listingSyncScopes().idsForScope(key).isNotEmpty()
            if (state?.bootstrapComplete == true || hasLocalScope) {
                _remote.value = null
                return
            }
        }
        val ui = _ui.value
        _remote.value = resultOf {
            c.listings.fetch(
                ListingQuery(
                    q = text,
                    country = country,
                    city = s?.cityId,
                    category = ui.categoryId,
                    type = ui.toFilter(s).listingType,
                    free = ui.quick == QuickFilter.FREE,
                    `when` = when (ui.quick) { QuickFilter.TODAY -> "today"; QuickFilter.WEEKEND -> "weekend"; else -> null },
                    timezone = ZoneId.systemDefault().id,
                    limit = 50,
                ),
            )
        }.getOrNull() // use the server only before any local scope snapshot exists
    }

    fun setQuick(q: QuickFilter) = _ui.update { it.copy(quick = q) }
    fun setCategory(id: String?) = _ui.update { it.copy(categoryId = if (it.categoryId == id) null else id) }
    fun setSort(s: SortOrder) = _ui.update { it.copy(sort = s) }
    fun setText(t: String) = _ui.update { it.copy(text = t) }

    private var syncJob: kotlinx.coroutines.Job? = null

    fun refresh() {
        syncJob?.cancel() // a scope change supersedes a running sync; committed batches stay consistent
        syncJob = viewModelScope.launch {
            val current = settings.value ?: c.settings.settings.first()
            val country = current.country ?: return@launch
            val cityId = current.cityId
            _sync.update { it.copy(running = true, failed = false) }

            val state = c.db.syncState().get(SyncStateEntity.key(country, cityId))
            val needsBootstrap = state?.bootstrapComplete != true || state.cursor == null
            if (needsBootstrap && !current.allowMeteredDownloads && !SyncWorker.isUnmetered(getApplication())) {
                // Leave the existing offline data untouched; the scheduled worker will bootstrap on Wi-Fi.
                _sync.update { it.copy(running = false, failed = false) }
                return@launch
            }

            val ok = try {
                c.syncEngine.sync(country, cityId)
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
