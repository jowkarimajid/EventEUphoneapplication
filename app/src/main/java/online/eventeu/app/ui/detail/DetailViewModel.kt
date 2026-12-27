package online.eventeu.app.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.ReportInputDto
import online.eventeu.app.data.db.ListingEntity
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.resultOf
import online.eventeu.app.translate.TranslationOutcome

sealed interface TranslationUi {
    data object Idle : TranslationUi
    data object Working : TranslationUi
    data class Shown(val title: String, val description: String, val from: String) : TranslationUi
    data object ModelMissing : TranslationUi
    /** [code] is null for a language the phone cannot translate, which is no error. */
    data class Unavailable(val code: ErrorCode?) : TranslationUi
}

class DetailViewModel(app: Application, saved: SavedStateHandle) : AndroidViewModel(app) {
    private val c = (app as EventEuApp).container
    val id: String = checkNotNull(saved["id"])

    val listing: StateFlow<ListingEntity?> = c.listings.observeListing(id).stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val signedIn = c.auth.session

    /** True when the listing no longer exists (deleted or expired). */
    val gone = MutableStateFlow(false)
    /** Why the listing could not be loaded. */
    val loadFailed = MutableStateFlow<ErrorCode?>(null)
    val translation = MutableStateFlow<TranslationUi>(TranslationUi.Idle)
    val showOriginal = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            if (!c.listings.isSynced(id)) {
                try {
                    c.listings.refreshListing(id)
                } catch (e: ApiException) {
                    if (e.status == 404) {
                        gone.value = true
                        c.listings.forget(id)
                        return@launch
                    }
                    val code = c.errors.record(ErrorCode.OPEN_PAGE, e)
                    if (listing.value == null) {
                        loadFailed.value = code
                        return@launch
                    }
                }
            }
            // A sync or the expiry clean-up can remove the listing while it is open.
            c.listings.observeListing(id).first { it == null }
            gone.value = true
        }
        viewModelScope.launch {
            val l = listing.filterNotNull().first()
            val auto = c.settings.settings.first().autoTranslate
            if (auto) translate(l, allowDownload = false)
        }
    }

    fun translateNow() {
        val l = listing.value ?: return
        showOriginal.value = false
        viewModelScope.launch { translate(l, allowDownload = true) }
    }

    private suspend fun translate(l: ListingEntity, allowDownload: Boolean) {
        translation.value = TranslationUi.Working
        translation.value = when (val r = c.translation.translate(l, c.translation.targetLanguage(), allowDownload)) {
            is TranslationOutcome.Translated -> TranslationUi.Shown(r.title, r.description, r.from)
            TranslationOutcome.NotNeeded -> TranslationUi.Idle
            TranslationOutcome.ModelMissing -> TranslationUi.ModelMissing
            TranslationOutcome.Unsupported -> TranslationUi.Unavailable(null)
            is TranslationOutcome.Failed -> TranslationUi.Unavailable(
                c.errors.record(if (r.downloading) ErrorCode.LANGUAGE_DOWNLOAD else ErrorCode.TRANSLATION, r.error),
            )
        }
    }

    fun toggleOriginal() { showOriginal.value = !showOriginal.value }

    /** Ordinary report (spec §8). Reports enter moderation and never change the listing directly. */
    suspend fun report(reason: String, explanation: String, step: ErrorCode = ErrorCode.REPORT): Result<Unit> = resultOf {
        c.listings.report(ReportInputDto(id, reason, explanation.ifBlank { null }))
        Unit
    }.onFailure {
        // 409 is no error: this listing was already reported.
        if ((it as? ApiException)?.status != 409) c.errors.record(step, it)
    }

    /** "Report incorrect translation" is sent as an ordinary report with reason "other". */
    suspend fun reportTranslation(note: String): Result<Unit> {
        val t = translation.value as? TranslationUi.Shown
        val text = buildString {
            append("[translation] Incorrect on-device translation")
            if (t != null) append(" (").append(t.from).append(" → ").append(c.translation.targetLanguage()).append(")")
            if (note.isNotBlank()) append(": ").append(note)
        }
        return report("other", text, ErrorCode.TRANSLATION_REPORT)
    }
}
