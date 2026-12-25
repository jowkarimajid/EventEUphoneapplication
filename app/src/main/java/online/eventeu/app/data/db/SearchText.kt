package online.eventeu.app.data.db

import java.text.Normalizer

private val MARKS = Regex("\\p{M}+")

/** Letters that are not a base letter plus an accent, as people without that keyboard type them. */
private val LETTERS = mapOf(
    'ß' to "ss", 'ø' to "o", 'ł' to "l", 'đ' to "d", 'ð' to "d", 'þ' to "th", 'æ' to "ae", 'œ' to "oe", 'ı' to "i", 'ς' to "σ",
)

/**
 * Text as the phone's own search compares it: lower case and without accents, so "kolner" finds
 * "Kölner" and "αθηνα" finds "Αθήνα". SQLite's LIKE only ignores the case of A to Z.
 */
fun foldForSearch(text: String): String {
    val plain = MARKS.replace(Normalizer.normalize(text, Normalizer.Form.NFD), "").lowercase()
    // Lowercasing the Turkish "İ" adds a mark again.
    val lower = MARKS.replace(plain, "")
    if (lower.none { it in LETTERS }) return lower
    return buildString(lower.length + 8) { lower.forEach { c -> LETTERS[c]?.let(::append) ?: append(c) } }
}

/** The words someone typed; a listing matches when it contains every one of them. */
fun searchWords(text: String): List<String> =
    foldForSearch(text).split(Regex("\\s+")).filter { it.isNotEmpty() }.distinct().take(8)
