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
    /**
     * Languages offered in the app's language picker, with the name each speaker knows it by.
     * The first group has a full UI translation (plus Chinese); for the others the UI falls back
     * to English while event content is still translated on the device into that language.
     */
    val NATIVE_NAMES: Map<String, String> = linkedMapOf(
        // Full UI translations
        "en" to "English", "fa" to "فارسی", "ar" to "العربية", "tr" to "Türkçe", "es" to "Español",
        "fr" to "Français", "it" to "Italiano", "de" to "Deutsch", "pt" to "Português", "ru" to "Русский",
        "hi" to "हिन्दी", "ur" to "اردو", "zh" to "中文",
        // Asia
        "ja" to "日本語", "ko" to "한국어", "id" to "Bahasa Indonesia", "ms" to "Bahasa Melayu",
        "fil" to "Filipino", "vi" to "Tiếng Việt", "th" to "ไทย", "bn" to "বাংলা", "ta" to "தமிழ்",
        "te" to "తెలుగు", "kn" to "ಕನ್ನಡ", "mr" to "मराठी", "gu" to "ગુજરાતી", "pa" to "ਪੰਜਾਬੀ",
        "he" to "עברית", "ka" to "ქართული",
        // Europe
        "el" to "Ελληνικά", "uk" to "Українська", "be" to "Беларуская", "pl" to "Polski", "nl" to "Nederlands",
        "sv" to "Svenska", "da" to "Dansk", "no" to "Norsk", "fi" to "Suomi", "is" to "Íslenska",
        "ro" to "Română", "cs" to "Čeština", "sk" to "Slovenčina", "sl" to "Slovenščina", "hu" to "Magyar",
        "bg" to "Български", "hr" to "Hrvatski", "mk" to "Македонски", "sq" to "Shqip", "lt" to "Lietuvių",
        "lv" to "Latviešu", "et" to "Eesti", "ca" to "Català", "gl" to "Galego", "ga" to "Gaeilge",
        "cy" to "Cymraeg", "mt" to "Malti",
        // Africa and the Caribbean
        "sw" to "Kiswahili", "af" to "Afrikaans", "ht" to "Kreyòl ayisyen",
    )

    /** Languages the app's own interface is translated into (res/values-xx). */
    val TRANSLATED_UI: Set<String> = setOf("en", "fa", "ar", "tr", "es", "fr", "it", "de", "pt", "ru", "hi", "ur", "zh")

    /** Picker entries. "" means "follow the system". */
    val UI: List<String> = listOf("") + NATIVE_NAMES.keys

    /** Languages a publisher can choose for a listing's text. English is not required. */
    val CONTENT: List<String> = (
        NATIVE_NAMES.keys + listOf(
            // More European and community languages
            "bs", "sr", "eu", "lb", "hy", "ku", "ps", "ti", "am", "so",
        )
        ).distinct()

    /** The language's own name, e.g. "Deutsch", "فارسی", "中文". */
    fun nativeName(code: String): String {
        NATIVE_NAMES[normalize(code)]?.let { return it }
        val l = Locale.forLanguageTag(code)
        val name = l.getDisplayLanguage(l)
        return if (name.isBlank() || name == code) code else name.replaceFirstChar { it.titlecase(l) }
    }

    /**
     * Turns Android's legacy codes into the ones used everywhere else: Java and older Android
     * report Hebrew as "iw", Indonesian as "in" and Yiddish as "ji"; Norwegian Bokmål is "nb".
     */
    fun normalize(code: String): String = when (val c = code.lowercase()) {
        "iw" -> "he"
        "in" -> "id"
        "ji" -> "yi"
        "nb", "nn" -> "no"
        "tl" -> "fil"
        else -> c
    }

    /** The code ML Kit translation uses for [code] (it calls Filipino "tl"). */
    fun mlKitCode(code: String): String = when (val c = normalize(code)) {
        "fil" -> "tl"
        else -> c
    }

    /**
     * Content languages offered when publishing: the server's list merged with [CONTENT], so a
     * language is never missing just because the server list is shorter. Sorted by native name.
     */
    fun contentChoices(server: List<String>): List<String> =
        (CONTENT + server.map { normalize(it) }).distinct().sortedBy { nativeName(it).lowercase() }

    /** The language the user reads the app in: the per-app choice if set, else the device language. */
    fun current(): String {
        val app = AppCompatDelegate.getApplicationLocales()
        val locale = if (!app.isEmpty) app[0] else null
        return normalize((locale ?: Locale.getDefault()).language.ifBlank { "en" })
    }
}
