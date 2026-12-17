package com.ilsecondodasinistra.discography.core.model

/** One play logged on Last.fm. [at] is epoch seconds; [album] is empty when the scrobbler gave none. */
data class Scrobble(val at: Long, val artist: String, val album: String, val track: String)

/** The names an album answers to once the usual noise is ignored: [strict] keys match any release, [live] ones only a live record. */
data class AlbumKeys(val strict: Set<String>, val live: Set<String>)

/** How the titles of Last.fm and Discogs are compared. Pure. */
object LastfmNames {
    /**
     * [QuizData.normalizeTrack], but a name that has nothing in a-z or 0-9 (Japanese, Cyrillic, Greek…) is not "nothing": its own letters and digits stay, so two such names are
     * still two names (otherwise every album of every artist written in another script would be one).
     */
    fun fold(text: String): String = QuizData.normalizeTrack(text).ifEmpty { text.lowercase().filter { it.isLetterOrDigit() } }

    fun artistKey(name: String): String = fold(name).removePrefix("the ")

    /** An album name as the database keeps it (what two spellings of the same album share). */
    fun albumName(title: String): String = fold(title)

    /**
     * A track title as it is compared with the tracklist of a record: the same, without the edition tail Last.fm and the streaming services add ("Time - 2011 Remaster",
     * "Take A Pebble - 2012 Stereo Mix", "Glad - Remastered Version"). A tail is only taken off when it has a word that says "edition" ([TRACK_STRONG]); "Radio" or "Original"
     * alone are part of a title, and at least one word always stays.
     */
    fun trackKey(title: String): String {
        val base = fold(title)
        if (base.isEmpty()) return base
        val words = base.split(' ')
        var i = words.size
        var kept = words.size
        var strong = false
        while (i > 1) {
            val word = words[i - 1]
            when {
                word in TRACK_STRONG -> strong = true
                word in TRACK_WEAK || YEAR.matches(word) || ORDINAL.matches(word) -> Unit
                else -> break
            }
            i--
            if (strong) kept = i
        }
        return if (kept == words.size) base else words.subList(0, kept).joinToString(" ")
    }

    /** Identity of an album not owned in [StreamSession.albumKey] and in the maps of [LastfmAnalysis]. */
    fun albumKey(artist: String, album: String): String = "a:${artistKey(artist)}|${albumName(album)}"

    /**
     * Case, accents, punctuation and bracketed notes are already gone (`normalizeTrack`); then each title also answers without its spaces ("De-Loused" = "Deloused"),
     * without a leading year ("1998 - Electro-Shock Blues"), without trailing edition words and the year or ordinal they bring ("Life's Rich Pageant - Deluxe Edition",
     * "1982 - Eye In The Sky (2017 35th Anniversary Edition)"). A trailing "Live" is only dropped for a live record ([AlbumKeys.live]: Discogs often omits it).
     * Numbers inside the title are never touched ("Vol. 2" is not "Vol. 4").
     */
    fun albumKeys(title: String): AlbumKeys {
        val base = fold(title)
        if (base.isEmpty()) return AlbumKeys(emptySet(), emptySet())
        val core = core(base.split(' '))
        val strict = setOf(base, base.replace(" ", ""), core.joinToString(" "), core.joinToString(""))
        val live = if (core.size > 1 && core.last() == "live") core.dropLast(1) else null
        return AlbumKeys(strict.filter { it.isNotEmpty() }.toSet(), live?.let { setOf(it.joinToString(" "), it.joinToString("")) }.orEmpty())
    }

    private fun core(tokens: List<String>): List<String> {
        var words = tokens
        if (words.size > 1 && YEAR.matches(words.first())) words = words.drop(1)
        var removed = false
        while (words.size > 1) {
            val last = words.last()
            if (last in EDITION_WORDS || removed && (YEAR.matches(last) || ORDINAL.matches(last))) {
                words = words.dropLast(1)
                removed = true
            } else break
        }
        return words
    }

    private val TRACK_STRONG = setOf("remaster", "remastered", "version", "mix", "edit", "deluxe", "anniversary", "edition", "expanded", "bonus", "reissue")
    private val TRACK_WEAK = setOf("digital", "stereo", "mono", "album", "single", "radio", "original", "track", "tracks")
    private val YEAR = Regex("""(19|20)\d\d""")
    private val ORDINAL = Regex("""\d{1,3}(st|nd|rd|th)""")
    private val EDITION_WORDS = setOf(
        "deluxe", "expanded", "anniversary", "edition", "remaster", "remastered", "version", "mono", "stereo", "bonus", "tracks", "reissue", "special", "legacy",
    )
}

/**
 * Which record of the collection an album of Last.fm is. Pure: built once from the collection, answers from memory.
 * The title decides (same artist, same [LastfmNames.albumKeys]); when the names differ ("American Utopia On Broadway (Original Cast Recording)" against
 * "David Byrne's American Utopia On Broadway") the tracks decide: most of what was played is on one record of that artist.
 * Copies of a release count once; two releases of the same album (two pressings) give the lowest release id, so the answer never flips.
 */
class LastfmMatcher(records: List<RecordSummary>) {
    private val releases = records.distinctBy { it.releaseId }.sortedBy { it.releaseId }
    private val byStrict = HashMap<String, MutableList<RecordSummary>>()
    private val byLive = HashMap<String, MutableList<RecordSummary>>()
    private val tracks: Map<Long, Set<String>> = releases.associate { r -> r.releaseId to r.trackTitles.map(LastfmNames::trackKey).filter { it.isNotEmpty() }.toSet() }
    private val byArtist = HashMap<String, MutableList<RecordSummary>>()
    /** The people of an artist credit, once per different credit (the same artist comes with tens of albums). Not thread-safe: one matching at a time. */
    private val partsOf = HashMap<String, List<String>>()
    private fun parts(artist: String) = partsOf.getOrPut(artist) { SongMatcher.artistParts(artist) }

    init {
        for (r in releases) {
            val keys = LastfmNames.albumKeys(r.title)
            keys.strict.forEach { byStrict.getOrPut(it) { ArrayList() } += r }
            if (r.live != LiveState.None) keys.strict.forEach { byLive.getOrPut(it) { ArrayList() } += r }
            SongMatcher.artistParts(r.artist).plus(LastfmNames.artistKey(r.artist)).toSet().forEach { byArtist.getOrPut(it) { ArrayList() } += r }
        }
    }

    /** The record that is [album] by [artist]; [playedTracks] (titles as Last.fm gives them) back the guess when the names differ. */
    fun album(artist: String, album: String, playedTracks: Collection<String> = emptyList()): RecordSummary? {
        val wanted = parts(artist)
        val keys = LastfmNames.albumKeys(album)
        keys.strict.firstNotNullOfOrNull { key -> byStrict[key]?.firstOrNull { SongMatcher.sameArtist(wanted, it.artist) } }?.let { return it }
        keys.live.firstNotNullOfOrNull { key -> byLive[key]?.firstOrNull { SongMatcher.sameArtist(wanted, it.artist) } }?.let { return it }
        return byTracks(wanted, album, playedTracks)
    }

    /** The record that has a track of this name by [artist] when there is exactly one (a song on several records tells nothing). */
    fun track(artist: String, track: String): RecordSummary? {
        val wanted = LastfmNames.trackKey(track)
        if (wanted.isEmpty()) return null
        val found = candidates(parts(artist)).filter { wanted in tracks.getValue(it.releaseId) }
        return found.singleOrNull()
    }

    private fun byTracks(wanted: List<String>, album: String, playedTracks: Collection<String>): RecordSummary? {
        // Most albums played are by artists the collection does not have: nothing to compare with, and nothing to normalize.
        // The titles must also share a word: two or three songs that happen to be on a record are no proof that a compilation or a live album *is* that record.
        val albumWords = words(album)
        val candidates = candidates(wanted).filter { r -> words(r.title).any { it in albumWords } }
        if (candidates.isEmpty() || playedTracks.size < MIN_OVERLAP) return null
        val played = playedTracks.map(LastfmNames::trackKey).filter { it.isNotEmpty() }.toSet()
        if (played.size < MIN_OVERLAP) return null
        val scored = candidates.map { it to played.count { t -> t in tracks.getValue(it.releaseId) } }
            .filter { (_, hits) -> hits >= MIN_OVERLAP && hits.toDouble() / played.size >= OVERLAP_SHARE }
        val best = scored.maxOfOrNull { it.second } ?: return null
        return scored.filter { it.second == best }.minByOrNull { it.first.releaseId }?.first
    }

    private fun words(title: String): Set<String> = LastfmNames.albumName(title).split(' ').filter { it.length >= MIN_WORD }.toSet()

    private fun candidates(wanted: List<String>): List<RecordSummary> =
        wanted.flatMap { byArtist[it].orEmpty() }.distinctBy { it.releaseId }.filter { SongMatcher.sameArtist(wanted, it.artist) }

    private companion object {
        const val MIN_OVERLAP = 2
        const val MIN_WORD = 3
        const val OVERLAP_SHARE = 0.6
    }
}

/** An uninterrupted stretch of one album on Last.fm: [releaseId] is the record of the collection, null for an album not owned. */
data class StreamSession(
    val releaseId: Long?,
    /** Identity of the album when it is not owned (artist and album, normalized); the release id otherwise. */
    val albumKey: String,
    val artist: String,
    val album: String,
    /** Epoch seconds. */
    val startedAt: Long,
    val endedAt: Long,
    /** The different tracks played, normalized. */
    val tracks: Set<String>,
    val scrobbles: Int,
) {
    /** False for the plays that came with no album and are no record of the collection: they count as listening time, never as an album listened to. */
    val hasAlbum: Boolean get() = !albumKey.startsWith(NO_ALBUM)

    companion object {
        const val NO_ALBUM = "n:"
    }
}

/** Groups the plays of an album into sessions. Pure. */
object LastfmSessions {
    /** Two plays of the same album more than this far apart are two sessions (the gap includes the track just played: a 40-minute track is not the end of the album). */
    const val GAP_SECONDS = 60 * 60L

    fun build(scrobbles: List<Scrobble>, matcher: LastfmMatcher, gapSeconds: Long = GAP_SECONDS): List<StreamSession> {
        val sorted = scrobbles.sortedBy { it.at }
        // Normalizing is regular expressions: do it once per different name (a few tens of thousands), not once per play (a few hundred thousand).
        val artistKeys = HashMap<String, String>()
        val albumNames = HashMap<String, String>()
        val trackNames = HashMap<String, String>()
        fun artistKey(name: String) = artistKeys.getOrPut(name) { LastfmNames.artistKey(name) }
        fun albumName(title: String) = albumNames.getOrPut(title) { LastfmNames.albumName(title) }
        fun trackName(title: String) = trackNames.getOrPut(title) { LastfmNames.trackKey(title) }
        // The album a (artist, album) pair is: decided once, with every track ever played of it, so a few plays do not match what many would not.
        val played = HashMap<Pair<String, String>, MutableSet<String>>()
        for (s in sorted) if (s.album.isNotBlank()) played.getOrPut(artistKey(s.artist) to albumName(s.album)) { HashSet() } += s.track
        val albumRecord = HashMap<Pair<String, String>, RecordSummary?>()
        val trackRecord = HashMap<Pair<String, String>, RecordSummary?>()

        class Open(val releaseId: Long?, val key: String, val artist: String, val album: String, val start: Long, var last: Long, val tracks: MutableSet<String>, var n: Int)
        val open = HashMap<String, Open>()
        val out = ArrayList<StreamSession>()
        fun close(o: Open) { out += StreamSession(o.releaseId, o.key, o.artist, o.album, o.start, o.last, o.tracks, o.n) }

        for (s in sorted) {
            val artist = artistKey(s.artist)
            val record: RecordSummary?
            val key: String
            if (s.album.isNotBlank()) {
                val pair = artist to albumName(s.album)
                record = albumRecord.getOrPut(pair) { matcher.album(s.artist, s.album, played[pair].orEmpty()) }
                key = if (record != null) "r:${record.releaseId}" else "a:${pair.first}|${pair.second}"
            } else {
                // No album given: the track may still say which record it is (a song of a single record of that artist).
                record = trackRecord.getOrPut(artist to trackName(s.track)) { matcher.track(s.artist, s.track) }
                key = if (record != null) "r:${record.releaseId}" else "${StreamSession.NO_ALBUM}$artist"
            }
            val track = trackName(s.track)
            val current = open[key]
            if (current != null && s.at - current.last <= gapSeconds) {
                current.tracks += track; current.n++; current.last = s.at
            } else {
                if (current != null) close(current)
                open[key] = Open(record?.releaseId, key, record?.artist ?: s.artist, record?.title ?: s.album, s.at, s.at, hashSetOf(track), 1)
            }
        }
        open.values.forEach(::close)
        return out.sortedBy { it.startedAt }
    }

    /** How many different tracks of each album were ever played (a lower bound of its length), by [StreamSession.albumKey]. */
    fun seenTracks(sessions: List<StreamSession>): Map<String, Int> {
        val all = HashMap<String, MutableSet<String>>()
        sessions.forEach { all.getOrPut(it.albumKey) { HashSet() } += it.tracks }
        return all.mapValues { it.value.size }
    }
}

/** A track of an owned record as the weight needs it. */
data class OwnedTrack(val title: String, val seconds: Int?)

/** What a session counts for. [needsInfo] = the length of the album would change the answer (ask Last.fm for it when there is time). */
data class StreamVerdict(val weight: Float, val needsInfo: Boolean = false)

/**
 * When a session of streaming counts as having listened to the album, in the same units as the listens of the app (1 = whole, 0.5 = half, 0 = not counted). Pure.
 * An owned record has its tracklist and durations: half of its time is a whole listen, more than one track is a half one, as for the turntable.
 * An album not owned has no tracklist: with its track count known (from Last.fm) half of it is a whole listen; without, the tracks played are compared with the
 * different ones ever played of it, and an album that may be a short EP or a long one with two tracks tried counts a half until it is known.
 */
object StreamWeight {
    /** Albums of which this many different tracks were played are taken as long enough to count by themselves. */
    const val LONG_ENOUGH = 6

    fun owned(played: Set<String>, tracklist: List<OwnedTrack>): StreamVerdict =
        ownedKeyed(played, tracklist.map { LastfmNames.trackKey(it.title) to it.seconds }.filter { it.first.isNotEmpty() })

    /** [owned] for a tracklist already normalized (one title key and time per track): [LastfmAnalysis] prepares each record once, not once per session. */
    internal fun ownedKeyed(played: Set<String>, keyed: List<Pair<String, Int?>>): StreamVerdict {
        val known = keyed.mapNotNull { it.second }.filter { it > 0 }
        val average = if (known.isEmpty()) 1.0 else known.average()
        fun length(seconds: Int?) = seconds?.takeIf { it > 0 }?.toDouble() ?: average
        val total = keyed.sumOf { length(it.second) }
        val heard = keyed.filter { it.first in played }
        if (heard.isEmpty() || total <= 0.0) return StreamVerdict(0f)
        val weight = when {
            heard.sumOf { length(it.second) } * 2 >= total -> 1f
            heard.size >= 2 -> 0.5f
            else -> 0f
        }
        return StreamVerdict(weight)
    }

    fun unowned(distinctPlayed: Int, seenTracks: Int, knownTracks: Int?): StreamVerdict = when {
        knownTracks != null -> StreamVerdict(if (distinctPlayed * 2 >= knownTracks && distinctPlayed >= 1 && (distinctPlayed >= 2 || knownTracks <= 2)) 1f else 0f)
        distinctPlayed < 2 -> StreamVerdict(0f)
        distinctPlayed * 2 < seenTracks -> StreamVerdict(0f)
        seenTracks >= LONG_ENOUGH -> StreamVerdict(1f)
        else -> StreamVerdict(0.5f, needsInfo = true)
    }
}
