package online.eventeu.app.i18n

import java.util.Locale

enum class LayoutDir { LTR, RTL }

/** A language offered by the EventEU language selector. */
data class LanguageOption(
    val localeTag: String,
    val native: String,
    val name: String,
    val dir: LayoutDir,
    val useRtlFont: Boolean = false,
) {
    val displayLabel: String
        get() = if (name == "System default") name else "$name ($native)"
}

val SYSTEM_DEFAULT_LANGUAGE = LanguageOption(
    localeTag = "",
    native = "Follows Android device language",
    name = "System default",
    dir = LayoutDir.LTR,
)

val SUPPORTED_LANGUAGES: List<LanguageOption> = listOf(
    LanguageOption("af", "Afrikaans", "Afrikaans", LayoutDir.LTR),
    LanguageOption("sq", "Shqip", "Albanian", LayoutDir.LTR),
    LanguageOption("ar", "العربية", "Arabic", LayoutDir.RTL, useRtlFont = true),
    LanguageOption("hy", "Հայերեն", "Armenian", LayoutDir.LTR),
    LanguageOption("az", "Azərbaycan", "Azerbaijani", LayoutDir.LTR),
    LanguageOption("eu", "Euskara", "Basque", LayoutDir.LTR),
    LanguageOption("be", "Беларуская", "Belarusian", LayoutDir.LTR),
    LanguageOption("bn", "বাংলা", "Bengali", LayoutDir.LTR),
    LanguageOption("bs", "Bosanski", "Bosnian", LayoutDir.LTR),
    LanguageOption("bg", "Български", "Bulgarian", LayoutDir.LTR),
    LanguageOption("ca", "Català", "Catalan", LayoutDir.LTR),
    LanguageOption("zh-CN", "简体中文", "Chinese (Simplified)", LayoutDir.LTR),
    LanguageOption("zh-TW", "繁體中文", "Chinese (Traditional)", LayoutDir.LTR),
    LanguageOption("hr", "Hrvatski", "Croatian", LayoutDir.LTR),
    LanguageOption("cs", "Čeština", "Czech", LayoutDir.LTR),
    LanguageOption("da", "Dansk", "Danish", LayoutDir.LTR),
    LanguageOption("nl", "Nederlands", "Dutch", LayoutDir.LTR),
    LanguageOption("en", "English", "English", LayoutDir.LTR),
    LanguageOption("et", "Eesti", "Estonian", LayoutDir.LTR),
    LanguageOption("fi", "Suomi", "Finnish", LayoutDir.LTR),
    LanguageOption("fr", "Français", "French", LayoutDir.LTR),
    LanguageOption("gl", "Galego", "Galician", LayoutDir.LTR),
    LanguageOption("ka", "ქართული", "Georgian", LayoutDir.LTR),
    LanguageOption("de", "Deutsch", "German", LayoutDir.LTR),
    LanguageOption("el", "Ελληνικά", "Greek", LayoutDir.LTR),
    LanguageOption("gu", "ગુજરાતી", "Gujarati", LayoutDir.LTR),
    LanguageOption("he", "עברית", "Hebrew", LayoutDir.RTL),
    LanguageOption("hi", "हिन्दी", "Hindi", LayoutDir.LTR),
    LanguageOption("hu", "Magyar", "Hungarian", LayoutDir.LTR),
    LanguageOption("is", "Íslenska", "Icelandic", LayoutDir.LTR),
    LanguageOption("id", "Bahasa Indonesia", "Indonesian", LayoutDir.LTR),
    LanguageOption("ga", "Gaeilge", "Irish", LayoutDir.LTR),
    LanguageOption("it", "Italiano", "Italian", LayoutDir.LTR),
    LanguageOption("ja", "日本語", "Japanese", LayoutDir.LTR),
    LanguageOption("kk", "Қазақша", "Kazakh", LayoutDir.LTR),
    LanguageOption("ko", "한국어", "Korean", LayoutDir.LTR),
    LanguageOption("lv", "Latviešu", "Latvian", LayoutDir.LTR),
    LanguageOption("lt", "Lietuvių", "Lithuanian", LayoutDir.LTR),
    LanguageOption("mk", "Македонски", "Macedonian", LayoutDir.LTR),
    LanguageOption("ms", "Bahasa Melayu", "Malay", LayoutDir.LTR),
    LanguageOption("mt", "Malti", "Maltese", LayoutDir.LTR),
    LanguageOption("no", "Norsk", "Norwegian", LayoutDir.LTR),
    LanguageOption("fa", "فارسی", "Persian", LayoutDir.RTL, useRtlFont = true),
    LanguageOption("pl", "Polski", "Polish", LayoutDir.LTR),
    LanguageOption("pt", "Português", "Portuguese", LayoutDir.LTR),
    LanguageOption("pa", "ਪੰਜਾਬੀ", "Punjabi", LayoutDir.LTR),
    LanguageOption("ro", "Română", "Romanian", LayoutDir.LTR),
    LanguageOption("ru", "Русский", "Russian", LayoutDir.LTR),
    LanguageOption("sr", "Српски", "Serbian", LayoutDir.LTR),
    LanguageOption("sk", "Slovenčina", "Slovak", LayoutDir.LTR),
    LanguageOption("sl", "Slovenščina", "Slovenian", LayoutDir.LTR),
    LanguageOption("es", "Español", "Spanish", LayoutDir.LTR),
    LanguageOption("sw", "Kiswahili", "Swahili", LayoutDir.LTR),
    LanguageOption("sv", "Svenska", "Swedish", LayoutDir.LTR),
    LanguageOption("ta", "தமிழ்", "Tamil", LayoutDir.LTR),
    LanguageOption("th", "ไทย", "Thai", LayoutDir.LTR),
    LanguageOption("tr", "Türkçe", "Turkish", LayoutDir.LTR),
    LanguageOption("uk", "Українська", "Ukrainian", LayoutDir.LTR),
    LanguageOption("ur", "اردو", "Urdu", LayoutDir.RTL, useRtlFont = true),
).sortedBy { it.name.lowercase(Locale.ROOT) }

val ALL_LANGUAGE_OPTIONS: List<LanguageOption> =
    listOf(SYSTEM_DEFAULT_LANGUAGE) + SUPPORTED_LANGUAGES
