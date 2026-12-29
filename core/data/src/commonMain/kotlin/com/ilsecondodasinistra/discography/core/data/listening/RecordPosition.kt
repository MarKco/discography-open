package com.ilsecondodasinistra.discography.core.data.listening

import com.ilsecondodasinistra.discography.core.model.DISC_CHANGE_MS
import com.ilsecondodasinistra.discography.core.model.Record
import com.ilsecondodasinistra.discography.core.model.SIDE_CHANGE_MS
import com.ilsecondodasinistra.discography.core.model.positionDisc
import com.ilsecondodasinistra.discography.core.model.SideTrack
import com.ilsecondodasinistra.discography.core.model.SongMatcher
import com.ilsecondodasinistra.discography.core.model.Track
import com.ilsecondodasinistra.discography.core.model.TrackType
import com.ilsecondodasinistra.discography.core.model.TurntableMedia

/** Where on the record a recognised song is: how much of it was played already. */
object RecordPosition {
    /** The track of [record] that [songTitle] names, null when the record's own list has no such title. */
    fun trackOf(record: Record, songTitle: String): Track? = SongMatcher.trackOf(songTitle, TurntableMedia.tracks(record.tracklist, record.formats.map { it.name }))

    /** A recognised song as a session: how far in the record is, how long the session lasts and the tracks it goes through. */
    class SideSession(val elapsedMs: Long, val durationMs: Long, val firstTrackMs: Long, val tracks: List<SideTrack>)

    /**
     * True when [track] is on a side other than the first one of the record ("B", "C"…): there the user is asked whether the whole record goes on or only that side.
     * On the first side, or on a record without sides (CDs, numbered tracks), the whole record is assumed.
     */
    fun isLaterSide(record: Record, track: Track): Boolean {
        val all = playable(record)
        val side = sideOf(track.position)
        return side.isNotEmpty() && all.map { sideOf(it.position) }.distinct().size > 1 && side != sideOf(all.first().position)
    }

    /** The label of the side [track] is on ("B"), blank when there are no sides. */
    fun sideLabel(track: Track): String = sideOf(track.position)

    /**
     * Where the record is when the song [track] is at [songPositionMs]: the tracks before it **on the same side** plus the time into the song (a later side is what is on the
     * platter, the sides before are not counted). [wholeRecord]: the session lasts the whole record, the recognised side first and the other sides after it; otherwise only
     * the recognised side is on (flipping it is a new "Riconosci" or "Metti su"). Tracks without a time count as the average of the known ones. Never beyond the end of
     * the session minus a minute, so it does not end as soon as it starts. Between two sides the session leaves [SIDE_CHANGE_MS] (turning the record over), between two
     * discs [DISC_CHANGE_MS]: the session lasts that much longer, and the listen counts only what was played ([NowPlaying.activeAt]).
     */
    fun sideSession(record: Record, track: Track, songPositionMs: Long?, wholeRecord: Boolean = true): SideSession {
        val all = playable(record)
        val side = sideOf(track.position)
        val known = all.mapNotNull { RecordDuration.parse(it.duration) }
        val average = if (known.isEmpty()) DEFAULT_TRACK_MS else known.sum() / known.size
        val ordered = all.filter { sideOf(it.position) == side } + if (wholeRecord) all.filter { sideOf(it.position) != side } else emptyList()
        var start = 0L
        val tracks = ArrayList<SideTrack>()
        ordered.forEachIndexed { index, t ->
            // Turning the record over, or changing the disc, takes time: the next side doesn't start right after the last track.
            val previous = ordered.getOrNull(index - 1)
            if (previous != null && sideOf(previous.position) != sideOf(t.position)) {
                start += if (positionDisc(previous.position) != positionDisc(t.position)) DISC_CHANGE_MS else SIDE_CHANGE_MS
            }
            val duration = RecordDuration.parse(t.duration) ?: average
            tracks += SideTrack(t.position, t.title, start, duration)
            start += duration
        }
        val mine = tracks.firstOrNull { it.position == track.position && it.title == track.title } ?: tracks.first()
        val inSong = (songPositionMs ?: 0L).coerceIn(0L, mine.durationMs)
        return SideSession(
            elapsedMs = (mine.startMs + inSong).coerceIn(0L, (start - 60_000L).coerceAtLeast(0L)),
            durationMs = start,
            firstTrackMs = tracks.first().durationMs,
            tracks = tracks,
        )
    }

    /**
     * The sides of a record put on by hand from its beginning; null when they can't be told: a track without a time (a guess would call for the change at the wrong
     * moment) or nothing to turn over.
     */
    fun wholeSession(record: Record): SideSession? {
        val all = playable(record)
        if (all.any { RecordDuration.parse(it.duration) == null } || all.distinctBy { sideOf(it.position) }.size < 2) return null
        return sideSession(record, all.first(), 0L)
    }

    /** Milliseconds played when the song was at [songPositionMs] (see [sideSession]). */
    fun elapsedMs(record: Record, track: Track, songPositionMs: Long?): Long = sideSession(record, track, songPositionMs).elapsedMs

    private fun playable(record: Record): List<Track> =
        TurntableMedia.tracks(record.tracklist, record.formats.map { it.name }).filter { it.type == TrackType.Track }

    private const val DEFAULT_TRACK_MS = 4 * 60_000L

    /** "A1" → "A", "B2" → "B", "2-3" (disc 2) → "2", "3" → "" (no sides). */
    internal fun sideOf(position: String): String {
        val letters = position.replace(Regex("^LP-?", RegexOption.IGNORE_CASE), "").takeWhile { it.isLetter() }
        if (letters.isNotEmpty()) return letters.uppercase()
        return if ('-' in position) position.substringBefore('-') else ""
    }
}
