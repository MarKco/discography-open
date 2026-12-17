package com.ilsecondodasinistra.discography.core.model

/** A note on a song (Genius annotation): [fragment] = the words it comments on ("" = the whole song or a heading like "[Chorus]"). [textIt] = the Italian translation of [text] when there is one (null = none: the note is shown as it is). [source] = where a note that is not a Genius annotation comes from (a book: "Commento di Michele Pizzi"); null = Genius. */
data class SongNote(val fragment: String, val text: String, val votes: Int = 0, val verified: Boolean = false, val description: Boolean = false, val textIt: String? = null, val source: String? = null)

/** A note placed on the lines [firstLine]..[lastLine] of the lyrics. */
data class AnchoredNote(val note: SongNote, val firstLine: Int, val lastLine: Int)

/** Where the notes of a song go: [anchored] on lines of the lyrics, [general] = the ones that comment on no findable words. */
data class NotesLayout(val anchored: List<AnchoredNote>, val general: List<SongNote>) {
    /** The notes whose words include [line] (most voted first). */
    fun notesAt(line: Int): List<AnchoredNote> = anchored.filter { line in it.firstLine..it.lastLine }.sortedByDescending { it.note.votes }

    val isEmpty get() = anchored.isEmpty() && general.isEmpty()

    /** The description of the song (shown on top of the lyrics), when Genius has one. */
    val description: SongNote? get() = general.firstOrNull { it.description }

    /** Every note in the order the sheet lists them: the description, the other general notes, then the ones on the verses. */
    val all: List<SongNote> get() = general.sortedByDescending { it.description } + anchored.map { it.note }

    companion object {
        val Empty = NotesLayout(emptyList(), emptyList())
    }
}

/**
 * Places [notes] on [lines]: the words of a note's fragment are looked for in the lyrics read as one text, so a different line breaking between the two
 * sources doesn't matter (case, accents and punctuation ignored, a word is matched whole). The first occurrence wins (a chorus comes back many times; its note
 * is on its first sung line). A note whose words are not found goes to [NotesLayout.general]. The most voted notes come first in both.
 */
fun layoutNotes(lines: List<LyricLine>, notes: List<SongNote>): NotesLayout {
    if (notes.isEmpty()) return NotesLayout.Empty
    // " w1 w2 w3 " for every line, joined by a space, remembering where each line starts.
    val starts = IntArray(lines.size)
    val text = StringBuilder(" ")
    lines.forEachIndexed { i, line ->
        starts[i] = text.length
        val words = normalizeLyric(line.text)
        if (words.isNotEmpty()) text.append(words).append(' ')
    }
    val whole = text.toString()
    fun lineAt(offset: Int): Int {
        var lo = 0; var hi = lines.lastIndex
        while (lo < hi) { val mid = (lo + hi + 1) / 2; if (starts[mid] <= offset) lo = mid else hi = mid - 1 }
        return lo
    }
    // The words of the text with the offset each one starts at, for the fallback below.
    val words = ArrayList<String>(); val wordStarts = ArrayList<Int>()
    run {
        var i = 0
        while (i < whole.length) {
            if (whole[i] == ' ') { i++; continue }
            val end = whole.indexOf(' ', i).let { if (it < 0) whole.length else it }
            words += whole.substring(i, end); wordStarts += i
            i = end
        }
    }
    val anchored = ArrayList<AnchoredNote>(); val general = ArrayList<SongNote>()
    for (note in notes.sortedByDescending { it.votes }) {
        if (note.description) { general += note; continue }
        val fragment = normalizeLyric(note.fragment)
        val at = if (fragment.length < 4) -1 else whole.indexOf(" $fragment ").let { if (it >= 0) it else whole.indexOf(" $fragment") }
        if (at >= 0) {
            val first = lineAt(at + 1)
            val last = lineAt(at + fragment.length)
            anchored += AnchoredNote(note, first, maxOf(first, last))
            continue
        }
        // The whole phrase isn't there (one word spelt differently, an "outro" in front…): look for its beginning and its end.
        val span = if (fragment.length < 4) null else fragmentSpan(fragment.split(' '), words)
        if (span == null) { general += note; continue }
        val first = lineAt(wordStarts[span.first])
        val last = lineAt(wordStarts[span.last])
        anchored += AnchoredNote(note, first, maxOf(first, last))
    }
    return NotesLayout(anchored, general)
}

private const val EDGE_WORDS = 4

/**
 * Fallback of [layoutNotes] for a [fragment] (already normalized, split into words) that doesn't appear whole in [words]: its first [EDGE_WORDS] words
 * (skipping up to two leading ones) must appear **exactly once** in the text, else nothing is placed; its last [EDGE_WORDS] words are then looked for after
 * them, within twice the fragment's length. Without the end only the beginning counts and the span is as long as the fragment. Returns the first and the last word index.
 */
private fun fragmentSpan(fragment: List<String>, words: List<String>): IntRange? {
    val n = fragment.size
    if (n < EDGE_WORDS + 1) return null
    fun occurrences(part: List<String>): List<Int> =
        (0..words.size - part.size).filter { i -> part.indices.all { words[i + it] == part[it] } }
    for (skip in 0 until minOf(3, n - EDGE_WORDS)) {
        val starts = occurrences(fragment.subList(skip, skip + EDGE_WORDS))
        if (starts.size != 1) continue
        val s = starts.single()
        val end = occurrences(fragment.takeLast(EDGE_WORDS)).firstOrNull { it >= s }?.let { it + EDGE_WORDS - 1 }
        if (end != null && end - s + 1 <= n * 2 + 4) return s..end
        return s..minOf(words.lastIndex, s + n - skip - 1)
    }
    return null
}
