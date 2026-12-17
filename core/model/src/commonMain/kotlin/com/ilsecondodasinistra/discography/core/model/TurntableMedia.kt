package com.ilsecondodasinistra.discography.core.model

/**
 * What of a release goes on the turntable. Some releases bundle a CD or DVD copy of the album
 * (or a live video): those discs and their tracks are not part of the record's playing time.
 */
object TurntableMedia {
    /** Discogs format names played on a turntable. */
    private val TURNTABLE = setOf("Vinyl", "Flexi-disc", "Shellac", "Lathe Cut", "Acetate")

    /** Discogs format names that only wrap the others. */
    private val CONTAINERS = setOf("Box Set", "All Media", "Vinyl Box")

    /** "CD1", "CD-1", "CD2-9 i", "DVD-3", "BD1": tracks of the bundled discs. */
    private val OTHER_MEDIA_POSITION = Regex("^(CD|DVD|BD|Blu-?ray)", RegexOption.IGNORE_CASE)

    /** "A1", "D", "LP-A1": a side of a vinyl. */
    private val SIDE_POSITION = Regex("^(LP-?)?[A-Z]")

    /** Discs of a release, given its formats as (name, quantity): only the vinyl ones when there is vinyl. */
    fun discCount(formats: List<Pair<String, Int>>): Int {
        val discs = formats.filter { it.first !in CONTAINERS }
        val vinyl = discs.filter { it.first in TURNTABLE }
        return (vinyl.ifEmpty { discs }).sumOf { it.second }.coerceAtLeast(1)
    }

    /**
     * The tracks of the vinyl of a release with format names [formats]. When other media come along,
     * their tracks are left out: positions like "CD-1"/"DVD1-2", or plain numbers next to lettered sides
     * (Discogs numbers the CD "1, 2…" after the "A1…B4" of the LP). Falls back to all the tracks
     * when nothing would be left.
     */
    fun tracks(tracks: List<Track>, formats: List<String>): List<Track> {
        val hasVinyl = formats.any { it in TURNTABLE }
        val hasOther = formats.any { it !in TURNTABLE && it !in CONTAINERS }
        if (!hasVinyl || !hasOther) return tracks
        val lettered = tracks.any { it.type != TrackType.Heading && isSide(it.position) }
        fun onVinyl(position: String): Boolean? {
            val p = position.trim()
            return when {
                p.isEmpty() -> null
                OTHER_MEDIA_POSITION.containsMatchIn(p) -> false
                lettered && p.first().isDigit() -> false
                else -> true
            }
        }
        val kept = tracks.filterIndexed { i, track ->
            when (track.type) {
                TrackType.Heading -> true
                // An index without position belongs where its sub tracks are.
                TrackType.Index -> onVinyl(track.position)
                    ?: tracks.drop(i + 1).firstOrNull { it.type == TrackType.Track }?.let { onVinyl(it.position) }
                    ?: true
                TrackType.Track -> onVinyl(track.position) ?: true
            }
        }
        return if (kept.any { it.type == TrackType.Track }) kept else tracks
    }

    private fun isSide(position: String): Boolean {
        val p = position.trim()
        return SIDE_POSITION.containsMatchIn(p) && !OTHER_MEDIA_POSITION.containsMatchIn(p)
    }
}
