package com.ilsecondodasinistra.discography.core.model

/** A note of the translator: [on] = the words it comments on in the translation ("" = none in particular). */
data class TranslatorNote(val on: String, val text: String)

/** The Italian lines [italian] translate the lines [from] … [from] + [count] - 1 of the lyrics. */
data class TranslationChunk(val from: Int, val count: Int, val italian: List<String>, val notes: List<TranslatorNote> = emptyList())

/** One translator's translation of one track: [label] names the source, [title] is the translated title, the [chunks] are ordered and do not overlap, the [notes] belong to the whole song. */
data class TrackTranslation(val title: String, val chunks: List<TranslationChunk>, val notes: List<TranslatorNote> = emptyList(), val label: String = "", val approximate: Boolean = false) {
    /** Every note in reading order: the ones of the whole song first, then those of each passage. */
    val allNotes: List<TranslatorNote> get() = notes + chunks.flatMap { it.notes }

    /**
     * Who made it, as the source says ("Traducanzone di Andrea Buriani"): the first note of the whole song that is one short line (the importers write the
     * credit there; a commentary is several paragraphs), without the closing "(site, page)" reference. Null when there is none.
     */
    val credit: String?
        get() = notes.map { it.text.trim() }.firstOrNull { it.isNotEmpty() && '\n' !in it && it.length <= MAX_CREDIT }
            ?.replace(SOURCE_REFERENCE, "")?.trim()?.takeIf { it.isNotEmpty() }
}

private const val MAX_CREDIT = 300
private val SOURCE_REFERENCE = Regex("""\s*\([^()]*\)\s*$""")

/**
 * One row of the translated view: the original lines [from] … [from] + [count] - 1 and what translates them ([italian], empty when no translation
 * covers them: a chorus the translator wrote once, a part left out). The side-by-side view draws a row as two cells, so the two texts scroll as one.
 */
data class TranslationRow(val from: Int, val count: Int, val italian: List<String>, val notes: List<TranslatorNote>) {
    val last get() = from + count - 1
    val isTranslated get() = italian.isNotEmpty()
    operator fun contains(line: Int) = line in from..last
}

/**
 * The rows of a song: every chunk is a row, and the lines between chunks (and before the first, after the last) are rows without translation.
 * Chunks that fall outside the lyrics or overlap an earlier one are ignored, so a translation made for another version of the text can't break the screen.
 * Blank lines between passages (stanza breaks) are kept as untranslated rows so the original keeps its spacing.
 */
fun translationRows(lineCount: Int, translation: TrackTranslation?): List<TranslationRow> {
    val rows = ArrayList<TranslationRow>()
    var next = 0
    for (c in translation?.chunks.orEmpty().sortedBy { it.from }) {
        if (c.count < 1 || c.from < next || c.from + c.count > lineCount) continue
        if (c.from > next) rows += TranslationRow(next, c.from - next, emptyList(), emptyList())
        rows += TranslationRow(c.from, c.count, c.italian, c.notes)
        next = c.from + c.count
    }
    if (next < lineCount) rows += TranslationRow(next, lineCount - next, emptyList(), emptyList())
    return rows
}

/** The index in [rows] of the row that holds [line] (-1 when [line] is negative or past the end). */
fun rowIndexOf(rows: List<TranslationRow>, line: Int): Int {
    if (line < 0) return -1
    var lo = 0
    var hi = rows.lastIndex
    while (lo <= hi) {
        val mid = (lo + hi) / 2
        val r = rows[mid]
        when {
            line < r.from -> hi = mid - 1
            line > r.last -> lo = mid + 1
            else -> return mid
        }
    }
    return -1
}

/**
 * How the version chips name the translations: the versions of one source numbered in the order they are shown ("Antiwarsongs", "Antiwarsongs 2", …),
 * whatever number the importer gave them (it numbers a site's pages in the order it met them, then puts the approximate ones last: "Antiwarsongs 4" could
 * come second). [labels] are distinct, in the order shown; the map goes from each label to its name.
 */
fun versionChipNames(labels: List<String>): Map<String, String> {
    val seen = HashMap<String, Int>()
    return labels.associateWith { label ->
        val base = label.replace(TRAILING_NUMBER, "")
        val n = (seen[base] ?: 0) + 1
        seen[base] = n
        if (n == 1) base else "$base $n"
    }
}

private val TRAILING_NUMBER = Regex(""" \d+$""")

/** A translated title as it is shown: one written all in capitals (as many sites do: "I TEMPI STANNO CAMBIANDO") in sentence case; the others as they are. */
fun tidyTranslatedTitle(title: String): String {
    val letters = title.filter { it.isLetter() }
    if (letters.length < 4 || letters.any { it.isLowerCase() }) return title
    val lower = title.lowercase()
    val first = lower.indexOfFirst { it.isLetter() }
    return lower.substring(0, first) + lower[first].titlecase() + lower.substring(first + 1)
}
