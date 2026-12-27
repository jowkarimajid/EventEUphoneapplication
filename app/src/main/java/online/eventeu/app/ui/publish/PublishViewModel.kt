package online.eventeu.app.ui.publish

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import online.eventeu.app.EventEuApp
import online.eventeu.app.data.api.CategoryDto
import online.eventeu.app.data.api.CityDto
import online.eventeu.app.data.api.CountryDto
import online.eventeu.app.data.api.MetaDto
import online.eventeu.app.data.api.SubcategoryDto
import online.eventeu.app.data.image.ImageFormatException
import online.eventeu.app.data.image.ImagePreparer
import online.eventeu.app.data.image.ImageTooSmallException
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.withCode
import online.eventeu.app.data.outbox.OutboxWorker
import online.eventeu.app.data.outbox.OutgoingListing
import online.eventeu.app.data.outbox.SendResult
import online.eventeu.app.data.outbox.toListing
import online.eventeu.app.data.resultOf
import online.eventeu.app.i18n.Languages
import java.io.File
import java.io.IOException
import java.time.Instant

data class PublishUi(
    val draft: Draft = Draft(),
    val step: Step = Step.TYPE,
    val errors: Map<String, DraftError> = emptyMap(),
    /** Messages from the server (field -> message) after a rejected submit. */
    val serverErrors: Map<String, String> = emptyMap(),
    val meta: MetaDto? = null,
    val categories: List<CategoryDto> = emptyList(),
    val subcategories: List<SubcategoryDto> = emptyList(),
    val countries: List<CountryDto> = emptyList(),
    val cities: List<CityDto> = emptyList(),
    val loading: Boolean = true,
    val uploading: Boolean = false,
    val addingCity: Boolean = false,
    val cityAddError: String? = null,
    val cityAddSuccess: Boolean = false,
    val imageError: String? = null,
    val imageErrorCode: ErrorCode? = null,
    val submitting: Boolean = false,
    val submitError: String? = null,
    /** Submit failed for a reason other than a server answer; the screen shows a generic error. */
    val submitFailed: Boolean = false,
    /** The code of [submitFailed]; [submitError] has its code in the text. */
    val submitErrorCode: ErrorCode? = null,
    val publishedId: String? = null,
    /** Stored on the phone; it is sent as soon as there is a connection. */
    val savedOnPhone: Boolean = false,
)

class PublishViewModel(app: Application) : AndroidViewModel(app) {
    private val c = (app as EventEuApp).container
    private val _ui = MutableStateFlow(PublishUi())
    val ui: StateFlow<PublishUi> = _ui
    val session = c.auth.session

    /** Pictures stored for this form; those that no saved listing uses are deleted when it closes. */
    private val formImages = mutableSetOf<File>()

    /** What [loadForEdit] opened. */
    private var editing: String? = null

    init {
        viewModelScope.launch {
            val meta = resultOf { c.reference.meta() }.getOrNull()
            val cats = resultOf { c.reference.categories() }.getOrDefault(emptyList())
            val countries = resultOf { c.reference.countries() }.getOrDefault(emptyList())
            val s = c.settings.settings.first()
            // Any language may be used; default to the language the user reads the app in.
            val lang = Languages.current()
            _ui.update {
                val d = it.draft
                it.copy(
                    meta = meta, categories = cats, countries = countries, loading = false,
                    // A listing opened for editing may have arrived first; it keeps its own place and language.
                    draft = if (editing == null) Draft.new(s, lang)
                    else d.copy(categoryIsOther = cats.any { c -> c.id == d.categoryId && c.isOther }),
                )
            }
            if (editing == null) s.countryCode?.let { loadCities(it) }
        }
    }

    /** Opens one of the publisher's listings, published or still waiting on this phone. */
    fun loadForEdit(id: String) {
        if (editing == id) return
        editing = id
        viewModelScope.launch {
            resultOf {
                val waiting = c.outbox.find(id)
                val listing = waiting?.toListing() ?: c.listings.myListing(session.value?.userId.orEmpty(), id)
                val draft = Draft.from(listing, c.listings.absoluteUrl(listing.image?.url ?: listing.remoteImageUrl))
                if (waiting == null) draft
                else draft.copy(editingId = waiting.listingId, outboxId = waiting.id, localImagePath = waiting.imagePath)
            }.onSuccess { draft ->
                val cat = _ui.value.categories.firstOrNull { it.id == draft.categoryId }
                _ui.update { it.copy(draft = draft.copy(categoryIsOther = cat?.isOther == true), step = Step.TYPE) }
                loadSubcategories(draft.categoryId)
                loadCities(draft.countryCode)
            }.onFailure { e ->
                editing = null
                val code = c.errors.record(ErrorCode.EDIT_NOT_OPENED, e)
                _ui.update { it.copy(submitError = (e.message ?: e.javaClass.simpleName).withCode(code)) }
            }
        }
    }

    fun edit(transform: (Draft) -> Draft) = _ui.update { it.copy(draft = transform(it.draft), errors = emptyMap()) }

    fun selectCategory(cat: CategoryDto) {
        edit {
            it.copy(
                categoryId = cat.id,
                categoryIsOther = cat.isOther,
                subcategoryId = "",
                subcategoryIsOther = false,
                customSubcategory = "",
            )
        }
        _ui.update { it.copy(subcategories = emptyList()) }
        loadSubcategories(cat.id)
    }

    fun selectSubcategory(sub: SubcategoryDto?) =
        edit {
            it.copy(
                subcategoryId = sub?.id.orEmpty(),
                subcategoryIsOther = sub?.isOther == true,
                customSubcategory = if (sub?.isOther == true) it.customSubcategory else "",
            )
        }

    fun selectCountry(country: CountryDto) {
        edit { it.copy(countryCode = country.code, countryName = country.name, cityId = "", cityName = "") }
        _ui.update { it.copy(cityAddError = null, cityAddSuccess = false) }
        loadCities(country.code)
    }

    /** Adds a missing city to EventEU's shared reference catalogue for all users. */
    fun addCity(name: String) {
        val country = _ui.value.draft.countryCode
        val clean = name.trim()
        if (country.isBlank() || clean.length !in 2..80) {
            _ui.update { it.copy(cityAddError = "Enter a city name between 2 and 80 characters.", cityAddSuccess = false) }
            return
        }
        if (_ui.value.addingCity) return
        _ui.update { it.copy(addingCity = true, cityAddError = null, cityAddSuccess = false) }
        viewModelScope.launch {
            try {
                val city = c.reference.addCity(country, clean)
                val cities = resultOf { c.reference.cities(country) }.getOrDefault(_ui.value.cities)
                _ui.update { u ->
                    if (u.draft.countryCode != country) u.copy(addingCity = false)
                    else u.copy(
                        addingCity = false,
                        cities = (cities.filterNot { it.id == city.id } + city).sortedBy { it.name.lowercase() },
                        draft = u.draft.copy(cityId = city.id, cityName = city.name),
                        cityAddSuccess = true,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val code = c.errors.record(ErrorCode.CITY_NOT_ADDED, e)
                _ui.update { it.copy(addingCity = false, cityAddError = (e.message ?: "Could not add this city.").withCode(code), cityAddSuccess = false) }
            }
        }
    }

    private fun loadSubcategories(categoryId: String) = viewModelScope.launch {
        val subs = resultOf { c.reference.subcategories(categoryId) }.getOrDefault(emptyList())
        _ui.update { u ->
            if (u.draft.categoryId != categoryId) return@update u
            val sub = subs.firstOrNull { it.id == u.draft.subcategoryId }
            u.copy(subcategories = subs, draft = u.draft.copy(subcategoryIsOther = sub?.isOther == true))
        }
    }

    private fun loadCities(country: String) = viewModelScope.launch {
        if (country.isBlank()) return@launch
        val cities = resultOf { c.reference.cities(country) }.getOrDefault(emptyList())
        _ui.update { it.copy(cities = cities) }
    }

    private fun validate(step: Step?): Map<String, DraftError> {
        val u = _ui.value
        return DraftValidator.validate(
            u.draft, step, Instant.now(),
            u.meta?.maxFutureDays ?: 365,
            u.meta?.expiryChoicesDays ?: listOf(7, 14, 30, 60, 90, 180, 365),
        )
    }

    fun next() {
        val errors = validate(_ui.value.step)
        if (errors.isNotEmpty()) {
            _ui.update { it.copy(errors = errors) }
            return
        }
        val steps = Step.entries
        _ui.update { it.copy(step = steps[minOf(steps.lastIndex, it.step.ordinal + 1)], errors = emptyMap()) }
    }

    fun back(): Boolean {
        val s = _ui.value.step
        if (s.ordinal == 0) return false
        _ui.update { it.copy(step = Step.entries[s.ordinal - 1], errors = emptyMap()) }
        return true
    }

    fun goTo(step: Step) = _ui.update { it.copy(step = step) }

    fun attachImage(uri: Uri) {
        _ui.update { it.copy(uploading = true, imageError = null, imageErrorCode = null) }
        viewModelScope.launch {
            var step = ErrorCode.PICTURE_UNREADABLE
            try {
                val bytes = ImagePreparer.prepare(getApplication<Application>().contentResolver, uri)
                step = ErrorCode.PICTURE_NOT_STORED
                val file = c.outbox.storeImage(bytes)
                formImages += file
                edit { it.copy(localImagePath = file.path, imageUrl = file.toURI().toString(), remoteImageUrl = "", removeImage = false) }
                _ui.update { it.copy(uploading = false) }
            } catch (e: ImageTooSmallException) {
                val code = c.errors.record(ErrorCode.PICTURE_TOO_SMALL, e)
                _ui.update { it.copy(uploading = false, imageError = "too_small", imageErrorCode = code) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val failed = when {
                    e is ImageFormatException -> ErrorCode.PICTURE_FORMAT
                    e is IOException || e is SecurityException -> step
                    else -> ErrorCode.PICTURE
                }
                val code = c.errors.record(failed, e)
                _ui.update { it.copy(uploading = false, imageError = "failed", imageErrorCode = code) }
            }
        }
    }

    fun removeImage() =
        edit { it.copy(localImagePath = null, imageUrl = null, remoteImageUrl = "", removeImage = it.editingId != null) }

    fun submit() {
        val errors = validate(null)
        if (errors.isNotEmpty()) {
            _ui.update { it.copy(errors = errors, step = DraftValidator.stepOf(errors.keys.first())) }
            return
        }
        val u = _ui.value
        val d = u.draft
        val userId = session.value?.userId ?: return
        _ui.update { it.copy(submitting = true, submitError = null, submitFailed = false, serverErrors = emptyMap()) }
        viewModelScope.launch {
            try {
                // The phone comes first: from here on the listing survives a lost connection or a closed app.
                val entry = c.outbox.put(
                    userId,
                    OutgoingListing(
                        input = d.toInput(),
                        listingId = d.editingId,
                        imageFile = d.localImagePath?.let(::File),
                        countryName = d.countryName,
                        cityName = d.cityName,
                        categoryName = u.categories.firstOrNull { it.id == d.categoryId }?.name.orEmpty(),
                    ),
                    replaces = d.outboxId,
                )
                edit { it.copy(outboxId = entry) }
                val result = withTimeoutOrNull(SEND_NOW_MS) { c.outbox.send(entry) }
                    ?: SendResult.Waiting.also { c.errors.add(ErrorCode.SEND_TIMEOUT) }
                when (result) {
                    is SendResult.Sent -> _ui.update { it.copy(submitting = false, publishedId = result.listing.id) }
                    SendResult.Waiting -> {
                        OutboxWorker.schedule(getApplication())
                        _ui.update { it.copy(submitting = false, savedOnPhone = true) }
                    }
                    is SendResult.Rejected -> _ui.update {
                        it.copy(
                            submitting = false,
                            submitError = result.message,
                            serverErrors = result.fields,
                            step = result.fields.keys.firstOrNull()?.let(DraftValidator::stepOf) ?: it.step,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Anything else (for example a full disk) must not crash the app
                // or leave the Publish button stuck in "submitting".
                val code = c.errors.record(ErrorCode.LISTING_NOT_SAVED, e)
                _ui.update { it.copy(submitting = false, submitFailed = true, submitErrorCode = code, serverErrors = emptyMap()) }
            }
        }
    }

    /** Leaves the form; a listing that was already saved on the phone stays there. */
    fun abandon() = reset()

    /** Starts a new, empty listing after a successful publish. */
    fun reset() {
        val keep = _ui.value
        editing = null
        discardFormImages()
        _ui.value = PublishUi(
            meta = keep.meta, categories = keep.categories, countries = keep.countries, cities = keep.cities, loading = false,
            draft = Draft(
                languageCode = keep.draft.languageCode,
                countryCode = keep.draft.countryCode, countryName = keep.draft.countryName,
                cityId = keep.draft.cityId, cityName = keep.draft.cityName,
            ),
        )
    }

    override fun onCleared() = discardFormImages()

    private fun discardFormImages() {
        val files = formImages.toList()
        formImages.clear()
        if (files.isEmpty()) return
        getApplication<EventEuApp>().appScope.launch { files.forEach { c.outbox.discardImage(it) } }
    }

    private companion object {
        /** How long the form waits for the server before the listing is sent in the background. */
        const val SEND_NOW_MS = 25_000L
    }
}
