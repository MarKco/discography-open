package com.ilsecondodasinistra.discography.core.model

import java.text.Normalizer

/** A place where the searched words were found: line [line] of the lyrics of the track at [position] of the release. */
data class LyricsHit(val releaseId: Long, val position: String, val line: Int, val exact: Boolean)

/**
 * Search over the words of all the lyrics. Only a normalized copy of each line is kept (case, accents and punctuation gone), so the index is
 * about as big as the lyrics themselves; the text to show is read again from the lyrics of the few hits.
 *
 * A track matches when its words are found in one line or in two consecutive ones (a verse often breaks in the middle of a phrase): [LyricsHit.exact]
 * = the whole phrase, in this order; otherwise every word of the query, each as the beginning of a word.
 */
class LyricsIndex {
    private class Track(val releaseId: Long, val position: String, val lines: List<String>)

    private val tracks = ArrayList<Track>()

    val size get() = tracks.size

    fun add(releaseId: Long, position: String, lines: List<LyricLine>) {
        if (lines.isEmpty()) return
        tracks += Track(releaseId, position, lines.map { normalizeLyric(it.text) })
    }

    /** Best hit of each track, phrase matches first, up to [limit]. A query shorter than 3 letters finds nothing. */
    fun search(query: String, limit: Int = 100): List<LyricsHit> {
        val phrase = normalizeLyric(query)
        if (phrase.length < 3) return emptyList()
        val words = phrase.split(' ')
        val exact = ArrayList<LyricsHit>()
        val loose = ArrayList<LyricsHit>()
        for (t in tracks) {
            var looseAt = -1
            var exactAt = -1
            for (i in t.lines.indices) {
                val own = t.lines[i]
                val next = t.lines.getOrNull(i + 1)
                val window = if (next != null) "$own $next" else own
                // The phrase starts at the beginning of a word (it may stop in the middle of one: the user is still typing).
                if (" $window".contains(" $phrase")) {
                    // The line where it begins: this one, unless the whole phrase is in the next (the window of two lines found it one line early).
                    exactAt = if (" $own".contains(" $phrase") || next == null || !" $next".contains(" $phrase")) i else i + 1
                    break
                }
                if (looseAt < 0 && words.all { w -> " $window".contains(" $w") }) {
                    // Same: the line that has the first of the words.
                    looseAt = if (next != null && words.none { w -> " $own".contains(" $w") }) i + 1 else i
                }
            }
            if (exactAt >= 0) exact += LyricsHit(t.releaseId, t.position, exactAt, exact = true)
            else if (looseAt >= 0) loose += LyricsHit(t.releaseId, t.position, looseAt, exact = false)
            if (exact.size >= limit) break
        }
        return (exact + loose).take(limit)
    }
}

private val LYRIC_MARKS = Regex("""\p{Mn}+""")
private val LYRIC_APOSTROPHES = Regex("['’`]")
private val LYRIC_NON_ALNUM = Regex("""[^\p{L}\p{N}]+""")

/** Lowercase, no accents, apostrophes dropped, anything else that isn't a letter or a digit is one space. */
fun normalizeLyric(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(LYRIC_MARKS, "").lowercase()
        .replace(LYRIC_APOSTROPHES, "").replace(LYRIC_NON_ALNUM, " ").trim()
