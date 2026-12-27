package online.eventeu.app.translate

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import online.eventeu.app.data.db.ListingEntity
import online.eventeu.app.data.db.TranslationDao
import online.eventeu.app.data.db.TranslationEntity
import online.eventeu.app.data.resultOf
import online.eventeu.app.i18n.Languages

sealed interface TranslationOutcome {
    data class Translated(val title: String, val description: String, val from: String, val to: String) : TranslationOutcome
    /** Same language as the UI: nothing to do. */
    data object NotNeeded : TranslationOutcome
    /** The language pair is not supported on the device. */
    data object Unsupported : TranslationOutcome
    /** The model is not on the device yet; [download] = true would fetch it (~30 MB per language). */
    data object ModelMissing : TranslationOutcome
    data class Failed(val error: Exception, val downloading: Boolean = false) : TranslationOutcome
}

/**
 * On-device translation with ML Kit (spec §13.3). Text never leaves the device for translation.
 * The original text is never overwritten; translations are cached per listing version.
 */
class TranslationService(private val cache: TranslationDao) {
    // Lazy: ML Kit is set up by its content provider, which may not have run yet (and does not
    // run under Robolectric) when the app container is created.
    private val models by lazy { RemoteModelManager.getInstance() }

    /** The reader's language: the language chosen in the app, else the device language. */
    fun targetLanguage(): String = Languages.current()

    suspend fun translate(listing: ListingEntity, target: String, allowDownload: Boolean): TranslationOutcome {
        val to = TranslateLanguage.fromLanguageTag(Languages.mlKitCode(target)) ?: return TranslationOutcome.Unsupported
        val source = detectSource(listing) ?: return TranslationOutcome.Unsupported
        if (source == to) return TranslationOutcome.NotNeeded

        cache.get(listing.id, to)?.takeIf { it.sourceUpdatedAt == listing.updatedAt }?.let {
            return TranslationOutcome.Translated(it.title, it.description, it.sourceLanguage, to)
        }

        var downloading = false
        return try {
            if (!allowDownload && (!isDownloaded(source) || !isDownloaded(to))) return TranslationOutcome.ModelMissing
            val translator = Translation.getClient(
                TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(to).build(),
            )
            try {
                downloading = true
                translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
                downloading = false
                val title = translator.translate(listing.title).await()
                val description = if (listing.description.isBlank()) "" else translateLong(translator, listing.description)
                cache.put(TranslationEntity(listing.id, to, source, listing.updatedAt, title, description))
                TranslationOutcome.Translated(title, description, source, to)
            } finally {
                translator.close()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            TranslationOutcome.Failed(e, downloading)
        }
    }

    /** Translates paragraph by paragraph to keep line breaks and stay within model limits. */
    private suspend fun translateLong(translator: com.google.mlkit.nl.translate.Translator, text: String): String {
        // joinToString's lambda is not inline, so the suspending translate call needs a plain loop.
        val out = StringBuilder()
        text.split("\n").forEachIndexed { i, line ->
            if (i > 0) out.append('\n')
            out.append(if (line.isBlank()) line else translator.translate(line).await())
        }
        return out.toString()
    }

    private suspend fun detectSource(listing: ListingEntity): String? {
        TranslateLanguage.fromLanguageTag(Languages.mlKitCode(listing.languageCode))?.let { return it }
        val client = LanguageIdentification.getClient()
        return try {
            val tag = client.identifyLanguage(listing.title + "\n" + listing.description.take(500)).await()
            if (tag == "und") null else TranslateLanguage.fromLanguageTag(Languages.mlKitCode(tag))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } finally {
            client.close()
        }
    }

    private suspend fun isDownloaded(lang: String): Boolean =
        lang == TranslateLanguage.ENGLISH ||
            resultOf { models.isModelDownloaded(TranslateRemoteModel.Builder(lang).build()).await() }.getOrDefault(false)
}
