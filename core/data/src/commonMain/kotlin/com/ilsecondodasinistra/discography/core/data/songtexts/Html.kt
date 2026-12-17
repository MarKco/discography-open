package com.ilsecondodasinistra.discography.core.data.songtexts

/** Small HTML helpers for the translation sites' pages (what the Python readers do with `re` and `html.unescape`). */
internal object Html {
    private val TAGS = Regex("<[^>]+>")
    private val ENTITY = Regex("&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);")
    private val SPACES = Regex("\\s+")
    private val NAMED = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ", "rsquo" to "’", "lsquo" to "‘", "rdquo" to "”", "ldquo" to "“",
        "hellip" to "…", "ndash" to "–", "mdash" to "—", "agrave" to "à", "egrave" to "è", "eacute" to "é", "igrave" to "ì", "ograve" to "ò", "ugrave" to "ù",
        "Egrave" to "È", "Eacute" to "É", "Agrave" to "À", "ccedil" to "ç", "uuml" to "ü", "ouml" to "ö", "auml" to "ä", "laquo" to "«", "raquo" to "»",
    )

    fun unescape(text: String): String = ENTITY.replace(text) { m ->
        val e = m.groupValues[1]
        when {
            e.startsWith("#x") -> e.drop(2).toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value
            e.startsWith("#") -> e.drop(1).toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
            else -> NAMED[e] ?: m.value
        }
    }

    /** `clean()` of the importer: no-break spaces and zero-width ones out, runs of blanks as one, trimmed. */
    fun clean(text: String): String = SPACES.replace(text.replace(' ', ' ').replace("​", ""), " ").trim()

    /** The text of a fragment: tags dropped, entities decoded, blanks squeezed. */
    fun plain(fragment: String): String = clean(unescape(TAGS.replace(fragment, "")))

    /** The paragraphs `<p …>…</p>` of a fragment, as raw inner HTML. */
    fun paragraphs(fragment: String): List<String> = Regex("<p[^>]*>(.*?)</p>", RegexOption.DOT_MATCHES_ALL).findAll(fragment).map { it.groupValues[1] }.toList()

    private val BR = Regex("<br\\s*/?>")

    /** A paragraph split at `<br>`. */
    fun lines(paragraphHtml: String): List<String> = BR.split(paragraphHtml)

    /** The `title` attribute and similar: decodes entities twice when the page escaped them twice. */
    fun unescapeTwice(text: String): String = unescape(unescape(text))
}
