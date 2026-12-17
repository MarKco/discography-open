package com.ilsecondodasinistra.discography.core.data

import java.text.Normalizer

internal object SearchNormalizer {
    private val diacritics = Regex("\\p{Mn}+")
    private val separators = Regex("[^\\p{L}\\p{N}]+")

    /** Lowercase, no accents, words separated by a single space (with a leading one). */
    fun normalize(text: String): String =
        " " + Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(diacritics, "")
            .lowercase()
            .replace(separators, " ")
            .trim()

    fun tokens(query: String): List<String> = normalize(query).split(' ').filter { it.isNotBlank() }

    /** True when every token is the beginning of a word: "yes" matches "Yesterday", not "Eyes". */
    fun matchesWordPrefixes(normalizedText: String, tokens: List<String>): Boolean =
        tokens.all { normalizedText.contains(" $it") }
}
