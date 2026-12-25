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
import online.eventeu.app.EventEuApp
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.CategoryDto
import online.eventeu.app.data.api.CityDto
import online.eventeu.app.data.api.CountryDto
import online.eventeu.app.data.api.MetaDto
import online.eventeu.app.data.api.SubcategoryDto
import online.eventeu.app.data.image.ImagePreparer
import online.eventeu.app.data.image.ImageTooSmallException
import online.eventeu.app.data.resultOf
import online.eventeu.app.i18n.Languages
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
    val submitting: Boolean = false,
    val submitError: String? = null,
    /** Submit failed for a reason other than a server answer; the screen shows a generic error. */
    val submitFailed: Boolean = false,
    val publishedId: String? = null,
)

class PublishViewModel(app: Application) : AndroidViewModel(app) {
    private val c = (app as EventEuApp).container
    private val _ui = MutableStateFlow(PublishUi())
    val ui: StateFlow<PublishUi> = _ui
    val session = c.auth.session

    /** Images uploaded in this flow but not (yet) attached; deleted if the user abandons them. */
    private val pendingUploads = mutableSetOf<String>()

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
                    draft = if (d.editingId == null) Draft.new(s, lang)
                    else d.copy(categoryIsOther = cats.any { c -> c.id == d.categoryId && c.isOther }),
                )
            }
            if (_ui.value.draft.editingId == null) s.countryCode?.let { loadCities(it) }
        }
    }

    /** Opens one of the publisher's listings for editing. */
    fun loadForEdit(id: String) {
        if (_ui.value.draft.editingId == id) return
        viewModelScope.launch {
            resultOf { c.listings.myListing(id) }.onSuccess { l ->
                val draft = Draft.from(l, c.listings.absoluteUrl(l.image?.url ?: l.remoteImageUrl))
                val cat = _ui.value.categories.firstOrNull { it.id == draft.categoryId }
                _ui.update { it.copy(draft = draft.copy(categoryIsOther = cat?.isOther == true), step = Step.TYPE) }
                loadSubcategories(draft.categoryId)
                loadCities(draft.countryCode)
            }.onFailure { e -> _ui.update { it.copy(submitError = e.message) } }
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
                _ui.update { it.copy(addingCity = false, cityAddError = e.message ?: "Could not add this city.", cityAddSuccess = false) }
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
        _ui.update { it.copy(uploading = true, imageError = null) }
        viewModelScope.launch {
            try {
                val bytes = ImagePreparer.prepare(getApplication<Application>().contentResolver, uri)
                val img = c.listings.uploadImage(bytes)
                pendingUploads += img.id
                _ui.value.draft.imageId?.let { old -> discard(old) }
                edit { it.copy(imageId = img.id, imageUrl = c.listings.absoluteUrl(img.url), remoteImageUrl = "", removeImage = false) }
                _ui.update { it.copy(uploading = false) }
            } catch (e: ImageTooSmallException) {
                _ui.update { it.copy(uploading = false, imageError = "too_small") }
            } catch (e: ApiException) {
                _ui.update { it.copy(uploading = false, imageError = e.message) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(uploading = false, imageError = "failed") }
            }
        }
    }

    fun removeImage() {
        _ui.value.draft.imageId?.let(::discard)
        edit { it.copy(imageId = null, imageUrl = null, remoteImageUrl = "", removeImage = it.editingId != null) }
    }

    private fun discard(id: String) {
        if (pendingUploads.remove(id)) viewModelScope.launch { c.listings.discardImage(id) }
    }

    fun submit() {
        val errors = validate(null)
        if (errors.isNotEmpty()) {
            _ui.update { it.copy(errors = errors, step = DraftValidator.stepOf(errors.keys.first())) }
            return
        }
        val d = _ui.value.draft
        _ui.update { it.copy(submitting = true, submitError = null, submitFailed = false, serverErrors = emptyMap()) }
        viewModelScope.launch {
            try {
                val saved = if (d.editingId == null) c.listings.create(d.toInput()) else c.listings.update(d.editingId, d.toInput())
                d.imageId?.let { pendingUploads.remove(it) }
                _ui.update { it.copy(submitting = false, publishedId = saved.id) }
            } catch (e: ApiException) {
                val firstField = e.fields.keys.firstOrNull()
                _ui.update {
                    it.copy(
                        submitting = false,
                        submitError = e.message,
                        serverErrors = e.fields,
                        step = firstField?.let(DraftValidator::stepOf) ?: it.step,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Anything else (for example a malformed response) must not crash the app
                // or leave the Publish button stuck in "submitting".
                _ui.update { it.copy(submitting = false, submitFailed = true, serverErrors = emptyMap()) }
            }
        }
    }

    /** Discards uncommitted uploads and abandons the current publishing draft. */
    fun abandon() {
        pendingUploads.toList().forEach(::discard)
        reset()
    }

    /** Starts a new, empty listing after a successful publish. */
    fun reset() {
        val keep = _ui.value
        pendingUploads.clear()
        _ui.value = PublishUi(
            meta = keep.meta, categories = keep.categories, countries = keep.countries, cities = keep.cities, loading = false,
            draft = Draft(
                languageCode = keep.draft.languageCode,
                countryCode = keep.draft.countryCode, countryName = keep.draft.countryName,
                cityId = keep.draft.cityId, cityName = keep.draft.cityName,
            ),
        )
    }

    override fun onCleared() {
        // Abandoned uploads are deleted; the backend also cleans up orphans (spec §10.4).
        val ids = pendingUploads.toList()
        if (ids.isNotEmpty()) {
            val app = getApplication<EventEuApp>()
            app.appScope.launch { ids.forEach { c.listings.discardImage(it) } }
        }
    }
}
