package online.eventeu.app.i18n

import androidx.appcompat.app.AppCompatDelegate
import java.util.Locale

/**
 * Language lists for the app.
 *
 * English is the default (res/values). The UI is translated into the languages in [UI];
 * event content can be written in any language in [CONTENT] and is translated on the device
 * into the reader's language, while the original text is always kept.
 */
object Languages {
    /** Languages the app's own interface is translated into. "" means "follow the system". */
    val UI: List<String> = listOf("", "en", "de", "fr", "es", "it", "fa", "ar", "ru", "zh", "hi")

    /** Languages a publisher can choose for a listing's text. English is not required. */
    val CONTENT: List<String> = listOf(
        // EU official languages
        "bg", "cs", "da", "de", "el", "en", "es", "et", "fi", "fr", "ga", "hr", "hu", "it",
        "lt", "lv", "mt", "nl", "pl", "pt", "ro", "sk", "sl", "sv",
        // Other European and community languages
        "sq", "bs", "ca", "eu", "gl", "is", "mk", "no", "sr", "tr", "uk", "be", "cy", "lb",
        // Required non-European languages
        "fa", "ar", "ru", "zh", "hi",
        // Common community languages in Europe
        "ur", "bn", "pa", "ku", "ps", "he", "ja", "ko", "vi", "tl", "ti", "am", "so", "sw",
    )

    /** The language's own name, e.g. "Deutsch", "فارسی", "中文". */
    fun nativeName(code: String): String {
        val l = Locale.forLanguageTag(code)
        val name = l.getDisplayLanguage(l)
        return if (name.isBlank() || name == code) code else name.replaceFirstChar { it.titlecase(l) }
    }

    /**
     * Content languages offered when publishing: the server's list merged with [CONTENT], so a
     * language is never missing just because the server list is shorter. Sorted by native name.
     */
    fun contentChoices(server: List<String>): List<String> =
        (CONTENT + server.map { it.lowercase() }).distinct().sortedBy { nativeName(it).lowercase() }

    /** The language the user reads the app in: the per-app choice if set, else the device language. */
    fun current(): String {
        val app = AppCompatDelegate.getApplicationLocales()
        val locale = if (!app.isEmpty) app[0] else null
        return (locale ?: Locale.getDefault()).language.ifBlank { "en" }
    }
}
