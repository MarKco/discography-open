package com.ilsecondodasinistra.discography.core.catalog

import java.text.Normalizer
import kotlinx.serialization.Serializable

/** One result of LRCLIB's `/api/search` (only the fields the app needs). */
@Serializable
data class LrclibHit(
    val id: Long,
    val trackName: String = "",
    val artistName: String = "",
    val albumName: String? = null,
    val duration: Double? = null,
    val instrumental: Boolean = false,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
)

/** What the catalog keeps for one track: [lrc] = synced lyrics (`[mm:ss.xx] line`), else [text] = plain, else [instrumental]. */
@Serializable
data class TrackLyrics(
    val lrc: String? = null,
    val text: String? = null,
    val instrumental: Boolean = false,
    val source: Long = 0,
    /** The text is of another version of the song (a live one, an edit: the length differs): the words are usually the same, the times would not be. No [lrc] then. */
    val other: Boolean = false,
    /** Not LRCLIB: the site the text comes from (`rockit`). */
    val site: String? = null,
    /** The track's title in the catalog (the quiz needs it without reading the record). */
    val title: String = "",
)

sealed interface LyricsChoice {
    /** The right song, with [hit]'s lyrics. */
    data class Found(val hit: LrclibHit, val synced: Boolean) : LyricsChoice

    /**
     * Same artist and title but the length says another version (live, edit). The words are usually the same, so [best] is kept as a plain text without
     * times ([TrackLyrics.other]); the report lists it with the length it has.
     */
    data class Dubious(val reason: String, val alternatives: List<LrclibHit>, val best: LrclibHit) : LyricsChoice

    data class Instrumental(val hit: LrclibHit) : LyricsChoice

    /** Nothing for this artist and title (or a hit without any text). */
    data object None : LyricsChoice
}

/**
 * Picks, among LRCLIB's search results, the lyrics of one track of a record. Strict on purpose: the title and the artist must be the same
 * (case, accents, punctuation and "(Remastered)"-like notes ignored) and, when the track has a duration, the hit must be within
 * [DURATION_TOLERANCE] seconds of it; a wrong text is worse than a missing one. Among the good ones: the record's own album, then synced,
 * then the closest duration.
 */
object LyricsMatch {
    /** Seconds of difference between the track as pressed on vinyl and the digital one that LRCLIB lists (edits, fades and live applause differ a little). */
    const val DURATION_TOLERANCE = 12.0

    fun choose(hits: List<LrclibHit>, artist: String, title: String, album: String?, durationSeconds: Int?): LyricsChoice {
        val wantedTitle = normalize(title)
        val wantedArtist = normalizeArtist(artist)
        if (wantedTitle.isEmpty()) return LyricsChoice.None
        val same = hits.filter { normalize(it.trackName) == wantedTitle && sameArtist(wantedArtist, it.artistName) && it.hasContent() }
        if (same.isEmpty()) return LyricsChoice.None
        val fits = if (durationSeconds == null) same else same.filter { h -> h.duration == null || kotlin.math.abs(h.duration - durationSeconds) <= DURATION_TOLERANCE }
        if (fits.isEmpty()) {
            val lengths = same.mapNotNull { it.duration?.toInt() }.distinct().sorted()
            val wantedAlbum = album?.let(::normalize)?.takeIf { it.isNotEmpty() }
            // Only a hit with words is worth keeping; the one of the record's own album, then the closest in length.
            val target = durationSeconds ?: return LyricsChoice.None
            val best = same.filter { !it.plainLyrics.isNullOrBlank() || !it.syncedLyrics.isNullOrBlank() }.minWithOrNull(
                compareBy<LrclibHit> { !(wantedAlbum != null && it.albumName?.let(::normalize) == wantedAlbum) }
                    .thenBy { h -> h.duration?.let { kotlin.math.abs(it - target) } ?: 0.0 },
            ) ?: return LyricsChoice.None
            return LyricsChoice.Dubious("durata ${durationSeconds}s, LRCLIB: ${lengths.joinToString("s, ")}s", same, best)
        }
        val wantedAlbum = album?.let(::normalize)?.takeIf { it.isNotEmpty() }
        val best = fits.sortedWith(
            compareByDescending<LrclibHit> { wantedAlbum != null && it.albumName?.let(::normalize) == wantedAlbum }
                .thenByDescending { it.syncedLyrics != null }
                .thenBy { h -> if (durationSeconds != null && h.duration != null) kotlin.math.abs(h.duration - durationSeconds) else 0.0 },
        ).first()
        return if (best.syncedLyrics.isNullOrBlank() && best.plainLyrics.isNullOrBlank()) LyricsChoice.Instrumental(best) else LyricsChoice.Found(best, !best.syncedLyrics.isNullOrBlank())
    }

    /** The words of a [choice] that is not sure (the title was matched loosely): plain text, never times, flagged [TrackLyrics.other]. */
    fun toPlainLyrics(choice: LyricsChoice): TrackLyrics? = when (choice) {
        is LyricsChoice.Found -> TrackLyrics(text = plainText(choice.hit), other = true, source = choice.hit.id)
        is LyricsChoice.Dubious -> TrackLyrics(text = plainText(choice.best), other = true, source = choice.best.id)
        else -> null
    }

    fun toLyrics(choice: LyricsChoice): TrackLyrics? = when (choice) {
        is LyricsChoice.Found -> if (choice.synced) TrackLyrics(lrc = choice.hit.syncedLyrics, source = choice.hit.id) else TrackLyrics(text = choice.hit.plainLyrics?.trim(), source = choice.hit.id)
        is LyricsChoice.Instrumental -> TrackLyrics(instrumental = true, source = choice.hit.id)
        is LyricsChoice.Dubious -> TrackLyrics(text = plainText(choice.best), other = true, source = choice.best.id)
        else -> null
    }

    /** The words of [hit] without times: its plain text, else the synced one with the stamps taken off. */
    private fun plainText(hit: LrclibHit): String =
        hit.plainLyrics?.takeIf { it.isNotBlank() }?.trim()
            ?: hit.syncedLyrics.orEmpty().lines().joinToString("\n") { it.replace(Regex("^(\\s*\\[[^\\]]*])+\\s*"), "") }.trim()

    /** "m:ss" or "h:mm:ss" as Discogs writes it; null when there is none or it isn't a time. */
    fun seconds(duration: String?): Int? {
        val parts = duration?.trim()?.split(':')?.map { it.toIntOrNull() ?: return null } ?: return null
        val total = when (parts.size) { 2 -> parts[0] * 60 + parts[1]; 3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]; else -> return null }
        return total.takeIf { it > 0 }
    }

    /** `Peter Gabriel`, `Gabriel, Peter` and `The Doors` / `Doors, The` compare equal enough: leading "the", case, accents, punctuation. */
    fun normalizeArtist(name: String): String =
        normalize(name.replace(Regex("""\s*\(\d+\)$"""), "")).removePrefix("the ").trim()

    /** Equal, or one of the artists of a "A & B" / "A feat. B" credit (a duet is the same song). */
    private fun sameArtist(wanted: String, found: String): Boolean =
        wanted.isNotEmpty() && (normalizeArtist(found) == wanted || found.split(JOINERS).any { normalizeArtist(it) == wanted })

    private val JOINERS = Regex("""\s*(?:&|/|,|;|\bfeat\.?|\bfeaturing\b|\bwith\b|\band\b|\be\b|\bx\b)\s*""", RegexOption.IGNORE_CASE)

    private fun LrclibHit.hasContent() = instrumental || !plainLyrics.isNullOrBlank() || !syncedLyrics.isNullOrBlank()

    /**
     * The song's name without what a pressing adds: notes in brackets, a leading "Part 5:" or "1.", a subtitle after " - " and the second song of a
     * medley after " / " (or the other language of a bilingual title, " = "). Two titles that agree only after this are probably the same song, not surely: the words are kept without times.
     */
    fun cleanTitle(title: String): String {
        var t = stripNotes(title)
            .replace(Regex("""^\s*(?:part|pt\.?|parte)\s*\w+\s*[:.\-–]\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^\s*\d{1,2}\s*[.)\-–]\s+"""), "")
        t = t.substringBefore(" - ").substringBefore(" – ").substringBefore(" / ").substringBefore(" = ")
        return normalize(t)
    }

    /** Other ways to write an artist, to ask again: without "The", "Surname, Name" turned round, the first of a "A & B" credit. */
    fun artistVariants(artist: String): List<String> {
        val base = artist.replace(Regex("""\s*\(\d+\)$"""), "").trim()
        val out = linkedSetOf(base)
        if (base.startsWith("The ", ignoreCase = true)) out += base.substring(4)
        val comma = base.split(",").map { it.trim() }
        if (comma.size == 2 && comma.all { it.isNotEmpty() && !it.contains(' ') }) out += "${comma[1]} ${comma[0]}"
        else JOINERS.split(base).firstOrNull()?.trim()?.takeIf { it.isNotEmpty() && it != base }?.let { out += it }
        return out.toList()
    }

    /**
     * [choose] for a track no strict query found: the hits are compared by [cleanTitle]. The second value says the strict titles differ
     * (so the words are kept as a plain text of another version, see [toLyrics]).
     */
    fun chooseRelaxed(hits: List<LrclibHit>, artist: String, title: String, album: String?, durationSeconds: Int?): Pair<LyricsChoice, Boolean> {
        val wanted = cleanTitle(title)
        if (wanted.length < 3) return LyricsChoice.None to false
        val renamed = hits.map { h -> if (cleanTitle(h.trackName) == wanted) h.copy(trackName = title) else h }
        val choice = choose(renamed, artist, title, album, durationSeconds)
        val strictly = hits.any { normalize(it.trackName) == normalize(title) }
        return choice to !strictly
    }

    /** A title without case, accents, punctuation and "(Remastered)"-like notes. */
    fun normalize(title: String): String =
        Normalizer.normalize(stripNotes(title), Normalizer.Form.NFD)
            .replace(MARKS, "").lowercase().replace(APOSTROPHES, "").replace(NON_ALNUM, " ").trim().replace(SPACES, " ")

    /** A note that says which part of a work this is ("(Part Two)", "(II)", "(Intro)", "(Reprise)") is part of the title; "(Remastered)", "(Live)"… are not. */
    private val PART_NOTE = Regex("""^\s*(?:part|pt\.?|parte|movement|mvt\.?)\b.*|^\s*(?:[ivx]{1,5}|\d{1,2})\s*$|^\s*(?:intro|outro|reprise|prelude|interlude|coda)\b.*""", RegexOption.IGNORE_CASE)

    /** The title carries a note that names a part of a work ("(Part Two)"): it must not be shortened to the work's name. */
    fun hasPartNote(title: String): Boolean = NOTES.findAll(title).any { PART_NOTE.matches(it.value.substring(1, it.value.length - 1)) }

    private fun stripNotes(title: String): String = title.replace(NOTES) { m ->
        val inner = m.value.substring(1, m.value.length - 1)
        if (PART_NOTE.matches(inner)) " $inner " else " "
    }

    private val NOTES = Regex("""\([^)]*\)|\[[^]]*]""")
    private val APOSTROPHES = Regex("['’`]")
    private val MARKS = Regex("""\p{Mn}+""")
    private val NON_ALNUM = Regex("""[^\p{L}\p{N}]+""")
    private val SPACES = Regex("""\s+""")
}
