package com.ilsecondodasinistra.discography.core.data.songtexts

import com.ilsecondodasinistra.discography.core.catalog.GeniusNotes
import com.ilsecondodasinistra.discography.core.catalog.LrclibHit
import com.ilsecondodasinistra.discography.core.catalog.LyricsChoice
import com.ilsecondodasinistra.discography.core.catalog.LyricsMatch
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.TrackLyrics
import com.ilsecondodasinistra.discography.core.catalog.TrackNote
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** What a download of the lyrics or the notes of a record gave: [Done] (maybe empty), or [Retry] = a network problem or a refusal, try again later. */
internal sealed interface SongTextsResult<out T> {
    data class Done<T>(val value: T) : SongTextsResult<T>
    data object Retry : SongTextsResult<Nothing>
}

/** A track of a record as it is asked for: the track's own artist (compilations), else the record's first main artist. */
internal class AskedTrack(val position: String, val title: String, val artist: String, val seconds: Int?)

internal fun askedTracks(record: RecordDto): List<AskedTrack> {
    val mainArtist = record.artists.firstOrNull()?.name?.takeUnless { it.startsWith("Various", ignoreCase = true) }
    return record.tracklist.filter { it.type == "track" && it.title.isNotBlank() }.mapNotNull { t ->
        val artist = t.artists.firstOrNull()?.name ?: mainArtist ?: return@mapNotNull null
        AskedTrack(t.position, t.title, artist, LyricsMatch.seconds(t.duration))
    }
}

/**
 * The lyrics (LRCLIB, public API, no key) and the notes (Genius' official API, token compiled in) of the songs of a record added from Discogs: the same strict matching as the
 * importer's `lyrics` step, a looser second try for tracks the strict one finds nothing for. Best effort and polite: a few requests a second at most, a refusal (429, 401/403) stops at once.
 */
internal class SongTextsFetcher(private val http: SongTextsHttp = SongTextsHttp()) {
    private val json = Json { ignoreUnknownKeys = true }
    private val hitsSerializer = ListSerializer(LrclibHit.serializer())

    val canAskNotes: Boolean get() = GeniusToken.VALUE.isNotBlank()

    /** Track position → lyrics for the tracks that have some. [SongTextsResult.Retry] when LRCLIB could not be reached. */
    suspend fun lyrics(tracks: List<AskedTrack>): SongTextsResult<Map<String, TrackLyrics>> {
        val found = linkedMapOf<String, TrackLyrics>()
        for (t in tracks) {
            val hits = search(t.artist, t.title) ?: return SongTextsResult.Retry
            var lyrics = LyricsMatch.toLyrics(LyricsMatch.choose(hits, t.artist, t.title, null, t.seconds))
            if (lyrics == null) lyrics = when (val r = relaxed(t)) { is SongTextsResult.Done -> r.value; SongTextsResult.Retry -> return SongTextsResult.Retry }
            if (lyrics != null) found[t.position] = lyrics.copy(title = t.title)
        }
        return SongTextsResult.Done(found)
    }

    /** The looser try of the importer's `lyrics-retry`: the title without notes, the artist written in other ways, a free search. */
    private suspend fun relaxed(t: AskedTrack): SongTextsResult<TrackLyrics?> {
        val cleaned = t.title.replace(Regex("""\s*[(\[].*?[)\]]"""), "").substringBefore(" - ").substringBefore(" / ").replace(Regex("""^\s*\d{1,2}\s*[.)]\s+"""), "").trim()
        val titles = listOf(t.title, cleaned).filter { it.length >= 3 && (it == t.title || !LyricsMatch.hasPartNote(t.title)) }.distinct()
        val artists = LyricsMatch.artistVariants(t.artist)
        val queries = artists.flatMap { a -> titles.map { title -> a to title } }.filter { (a, title) -> !(a == t.artist && title == t.title) }.map { (a, title) -> a to searchLazy(a, title) } +
            titles.map { title -> artists.first() to freeSearchLazy("${artists.first()} $title") }
        for ((artist, hitsOf) in queries) {
            val hits = hitsOf() ?: return SongTextsResult.Retry
            val (choice, loose) = LyricsMatch.chooseRelaxed(hits, artist, t.title, null, t.seconds)
            val lyrics = when {
                choice is LyricsChoice.Instrumental -> LyricsMatch.toLyrics(choice)
                choice !is LyricsChoice.Found && choice !is LyricsChoice.Dubious -> null
                loose -> LyricsMatch.toPlainLyrics(choice)
                else -> LyricsMatch.toLyrics(choice)
            }
            if (lyrics != null) return SongTextsResult.Done(lyrics)
        }
        return SongTextsResult.Done(null)
    }

    private fun searchLazy(artist: String, title: String): suspend () -> List<LrclibHit>? = { search(artist, title) }
    private fun freeSearchLazy(text: String): suspend () -> List<LrclibHit>? = { decode(http.lrclib("search?q=${enc(text)}")) }

    private suspend fun search(artist: String, title: String): List<LrclibHit>? = decode(http.lrclib("search?track_name=${enc(title)}&artist_name=${enc(artist)}"))

    private fun decode(reply: SongTextsHttp.Reply): List<LrclibHit>? = when (reply) {
        is SongTextsHttp.Reply.Body -> runCatching { json.decodeFromString(hitsSerializer, reply.text) }.getOrDefault(emptyList())
        SongTextsHttp.Reply.NotFound -> emptyList()
        SongTextsHttp.Reply.Failed -> null
    }

    /** Track position → notes (description first) for the tracks Genius has annotations for. [SongTextsResult.Retry] on a refusal or a network problem. */
    suspend fun notes(tracks: List<AskedTrack>): SongTextsResult<Map<String, List<TrackNote>>> {
        val found = linkedMapOf<String, List<TrackNote>>()
        val bySong = HashMap<String, List<TrackNote>>()
        for (t in tracks) {
            val key = "${LyricsMatch.normalizeArtist(t.artist)}|${LyricsMatch.normalize(t.title)}"
            val list = bySong[key] ?: (notesOf(t) ?: return SongTextsResult.Retry).also { bySong[key] = it }
            if (list.isNotEmpty()) found[t.position] = list
        }
        return SongTextsResult.Done(found)
    }

    /** The notes of one song; empty when Genius doesn't have it or it has no annotations; null = ask again later. */
    private suspend fun notesOf(t: AskedTrack): List<TrackNote>? {
        val search = when (val r = http.genius("/search?q=${enc("${t.artist} ${t.title}")}&per_page=10")) {
            is SongTextsHttp.Reply.Body -> r.text
            SongTextsHttp.Reply.NotFound -> return emptyList()
            SongTextsHttp.Reply.Failed -> return null
        }
        val (id, count) = GeniusNotes.pickSong(search, t.artist, t.title) ?: return emptyList()
        if (count == 0) return emptyList()
        val pages = mutableListOf<String>()
        var page = 1
        while (page <= 4) {
            val body = when (val r = http.genius("/referents?song_id=$id&text_format=plain&per_page=50&page=$page")) {
                is SongTextsHttp.Reply.Body -> r.text
                SongTextsHttp.Reply.NotFound -> break
                SongTextsHttp.Reply.Failed -> return null
            }
            pages += body
            page = GeniusNotes.nextPage(body) ?: break
        }
        val about = when (val r = http.genius("/songs/$id?text_format=plain")) {
            is SongTextsHttp.Reply.Body -> GeniusNotes.descriptionOf(r.text)
            SongTextsHttp.Reply.NotFound -> null
            SongTextsHttp.Reply.Failed -> return null
        }
        return listOfNotNull(about) + GeniusNotes.notesOf(pages)
    }

    private fun enc(s: String) = URLEncoder.encode(s, Charsets.UTF_8.name())
}

/** The two hosts, each paced on its own. A refusal (429, 401, 403) is [Reply.Failed] like a network problem: the job gives up for now and the next start asks again. */
internal open class SongTextsHttp {
    sealed interface Reply {
        data class Body(val text: String) : Reply
        data object NotFound : Reply
        data object Failed : Reply
    }

    private val lrclibGate = Mutex(); private var lrclibLast = 0L
    private val geniusGate = Mutex(); private var geniusLast = 0L
    private val siteGate = Mutex(); private var siteLast = 0L

    /** Why the last [site] call failed (HTTP status, a verification page or the exception): for the translation log. */
    @Volatile var lastProblem: String = ""

    /**
     * A page of a translation site (one request every 2 s for all of them together, the importer's pace). A 403/429 or a challenge page is [Reply.Failed]
     * (never bypassed: the job stops and asks again at another start).
     */
    open suspend fun site(url: String, charset: String = "UTF-8"): Reply = when (val r = get(url, siteGate, 2_000, { siteLast }, { siteLast = it }, null, "DiscographyOfflineImporter/1.0", charset)) {
        is Reply.Body -> {
            val head = r.text.take(3000).lowercase()
            if ("cf-challenge" in head || "just a moment" in head || "captcha" in head) { lastProblem = "pagina di verifica (challenge/captcha)"; Reply.Failed } else r
        }
        else -> r
    }

    open suspend fun lrclib(path: String): Reply = get("https://lrclib.net/api/$path", lrclibGate, 300, { lrclibLast }, { lrclibLast = it }, null)

    open suspend fun genius(path: String): Reply =
        get("https://api.genius.com$path", geniusGate, 1_100, { geniusLast }, { geniusLast = it }, GeniusToken.VALUE)

    private suspend fun get(url: String, gate: Mutex, interval: Long, last: () -> Long, setLast: (Long) -> Unit, token: String?, agent: String = "DiscographyOffline/1.0 (personal offline vinyl catalog)", charset: String = "UTF-8"): Reply = withContext(Dispatchers.IO) {
        gate.withLock {
            val wait = interval - (System.currentTimeMillis() - last())
            if (wait > 0) delay(wait)
            setLast(System.currentTimeMillis())
            runCatching {
                val c = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 20_000
                    setRequestProperty("User-Agent", agent)
                    setRequestProperty("Accept", "application/json")
                    if (token != null) setRequestProperty("Authorization", "Bearer $token")
                }
                try {
                    when (c.responseCode) {
                        200 -> Reply.Body(c.inputStream.bufferedReader(charset(charset)).readText())
                        404 -> Reply.NotFound
                        else -> { lastProblem = "HTTP ${c.responseCode}"; Reply.Failed }
                    }
                } finally {
                    c.disconnect()
                }
            }.getOrElse { lastProblem = it.message ?: it::class.simpleName.orEmpty(); Reply.Failed }
        }
    }
}
