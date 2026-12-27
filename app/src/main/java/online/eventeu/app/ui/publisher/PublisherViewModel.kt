package online.eventeu.app.ui.publisher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.ListingQuery
import online.eventeu.app.data.api.PublisherDto
import online.eventeu.app.data.db.ListingEntity
import online.eventeu.app.data.db.toEntity
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.resultOf

/** Public publisher profile (final design, screen 47). Online only: profiles are not part of the offline scope. */
sealed interface PublisherUi {
    data object Loading : PublisherUi
    data object NotFound : PublisherUi
    data class Failed(val code: ErrorCode) : PublisherUi
    data class Loaded(val publisher: PublisherDto, val listings: List<ListingEntity>) : PublisherUi
}

class PublisherViewModel(app: Application, saved: SavedStateHandle) : AndroidViewModel(app) {
    private val c = (app as EventEuApp).container
    val id: String = checkNotNull(saved["id"])

    private val _ui = MutableStateFlow<PublisherUi>(PublisherUi.Loading)
    val ui: StateFlow<PublisherUi> = _ui.asStateFlow()

    init { load() }

    fun load() {
        _ui.value = PublisherUi.Loading
        viewModelScope.launch {
            val r = resultOf {
                val profile = c.api.publisher(id)
                val now = System.currentTimeMillis()
                val page = c.api.listings(ListingQuery(publisher = id, sort = "newest", limit = PAGE_SIZE))
                PublisherUi.Loaded(profile, page.items.map { it.toEntity(false, now, c.api::absoluteUrl) })
            }
            _ui.value = r.getOrElse { e ->
                if ((e as? ApiException)?.status == 404) PublisherUi.NotFound
                else PublisherUi.Failed(c.errors.record(ErrorCode.PUBLISHER_PAGE, e))
            }
        }
    }

    private companion object {
        /** The most the backend returns at once. */
        const val PAGE_SIZE = 100
    }
}
