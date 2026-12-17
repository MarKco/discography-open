package com.ilsecondodasinistra.discography.core.model

/** What `album.getInfo` told about an album: how many tracks and how long (either may be unknown). */
data class AlbumLength(val trackCount: Int?, val seconds: Int?)

/**
 * A session of streaming with what it counts for: [weight] listens (1, 0.5 or 0, the same units as the turntable's listens) and [seconds] of music.
 * [estimated] = [seconds] is not the sum of real lengths (an album not owned, a track without a time).
 */
data class StreamListen(
    val releaseId: Long?,
    val albumKey: String,
    val artist: String,
    val album: String,
    /** A Last.fm picture for an album not owned; an owned record has its own cover in the catalog. */
    val cover: String?,
    /** Epoch seconds. */
    val startedAt: Long,
    val endedAt: Long,
    val tracks: Int,
    val plays: Int,
    val weight: Float,
    val needsInfo: Boolean,
    val seconds: Long,
    val estimated: Boolean,
    val hasAlbum: Boolean,
)

/** The whole streaming history turned into [StreamListen]s, oldest first. */
data class LastfmData(val listens: List<StreamListen>, val averageTrackSeconds: Int) {
    companion object {
        val Empty = LastfmData(emptyList(), LastfmAnalysis.DEFAULT_TRACK_SECONDS)
    }
}

/** The step from plays to listens and listening time. Pure. */
object LastfmAnalysis {
    const val DEFAULT_TRACK_SECONDS = 240

    /** The average length of a track needs this many albums of known length to be trusted; before, the usual four minutes. */
    private const val MIN_ALBUMS_FOR_AVERAGE = 25

    /**
     * [lengths] and [covers] are by [StreamSession.albumKey] of an album not owned ("a:<artist>|<album>"); [tracklists] by release id (the owned records, with the times Discogs gives).
     * [needInfoSince] only matters to the caller (which albums to ask about); it is not used here.
     */
    fun compute(
        plays: List<Scrobble>,
        records: List<RecordSummary>,
        tracklists: Map<Long, List<OwnedTrack>>,
        lengths: Map<String, AlbumLength>,
        covers: Map<String, String>,
    ): LastfmData {
        val sessions = LastfmSessions.build(plays, LastfmMatcher(records))
        val seen = LastfmSessions.seenTracks(sessions)
        val average = averageTrackSeconds(lengths)
        // Each owned record's tracklist is normalized once (a session of a record would do it again).
        val keyed = tracklists.mapValues { (_, list) -> list.map { LastfmNames.trackKey(it.title) to it.seconds }.filter { it.first.isNotEmpty() } }
        val listens = sessions.map { s ->
            val length = lengths[s.albumKey]
            val verdict = when {
                !s.hasAlbum -> StreamVerdict(0f)
                s.releaseId != null -> StreamWeight.ownedKeyed(s.tracks, keyed[s.releaseId].orEmpty())
                else -> StreamWeight.unowned(s.tracks.size, seen[s.albumKey] ?: s.tracks.size, length?.trackCount)
            }
            val (seconds, estimated) = timeOf(s, keyed[s.releaseId].orEmpty(), length, average)
            StreamListen(
                releaseId = s.releaseId, albumKey = s.albumKey, artist = s.artist, album = s.album, cover = covers[s.albumKey],
                startedAt = s.startedAt, endedAt = s.endedAt, tracks = s.tracks.size, plays = s.scrobbles,
                weight = verdict.weight, needsInfo = verdict.needsInfo, seconds = seconds, estimated = estimated, hasAlbum = s.hasAlbum,
            )
        }
        return LastfmData(listens, average)
    }

    private fun averageTrackSeconds(lengths: Map<String, AlbumLength>): Int {
        val known = lengths.values.mapNotNull { l ->
            val seconds = l.seconds
            val tracks = l.trackCount
            if (seconds != null && tracks != null && tracks > 0) seconds.toLong() to tracks.toLong() else null
        }
        if (known.size < MIN_ALBUMS_FOR_AVERAGE) return DEFAULT_TRACK_SECONDS
        return (known.sumOf { it.first } / known.sumOf { it.second }).toInt().coerceIn(60, 900)
    }

    /** Music played in a session: the real times for an owned record's tracks, the average of the album (or of everything) for the rest. */
    private fun timeOf(s: StreamSession, tracklist: List<Pair<String, Int?>>, length: AlbumLength?, average: Int): Pair<Long, Boolean> {
        if (s.releaseId != null && tracklist.isNotEmpty()) {
            val byTitle = HashMap<String, Int>()
            for ((title, seconds) in tracklist) seconds?.takeIf { it > 0 }?.let { byTitle.putIfAbsent(title, it) }
            val own = byTitle.values.takeIf { it.isNotEmpty() }?.average()?.toInt() ?: average
            var estimated = false
            var total = 0L
            for (track in s.tracks) {
                val seconds = byTitle[track]
                if (seconds == null) estimated = true
                total += seconds ?: own
            }
            // A track played twice counts twice, at the average of what was played.
            val extra = (s.scrobbles - s.tracks.size).coerceAtLeast(0)
            return (total + extra * (total / s.tracks.size.coerceAtLeast(1))) to estimated
        }
        val perTrack = length?.let { l ->
            val seconds = l.seconds
            val tracks = l.trackCount
            if (seconds != null && tracks != null && tracks > 0) seconds / tracks else null
        } ?: average
        return (s.scrobbles.toLong() * perTrack) to true
    }
}
