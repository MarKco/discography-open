package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.TrackLyrics
import com.ilsecondodasinistra.discography.core.database.AddedSongTextDao
import com.ilsecondodasinistra.discography.core.model.LyricsHit
import com.ilsecondodasinistra.discography.core.model.LyricsIndex
import com.ilsecondodasinistra.discography.core.model.QuizLyrics
import com.ilsecondodasinistra.discography.core.model.SongLyrics
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * The lyrics that ship with the catalog (`catalog/lyrics/<releaseId>.json`, written by the importer step `lyrics`): per release, track position → lyrics.
 * Read on demand; the last few releases stay in memory (opening a record's page and then its lyrics reads the file once).
 */
class LyricsRepository internal constructor(private val assets: CatalogAssets, private val downloaded: AddedSongTextDao) {
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = MapSerializer(String.serializer(), TrackLyrics.serializer())
    private val mutex = Mutex()
    private val cache = LinkedHashMap<Long, Map<String, SongLyrics>>()

    /** Track position → lyrics for the tracks of [releaseId] that have some (empty when none: most releases of a catalog without the step). */
    suspend fun of(releaseId: Long): Map<String, SongLyrics> = mutex.withLock {
        cache[releaseId]?.let { return it }
        val parsed = load(releaseId)
        cache[releaseId] = parsed
        if (cache.size > MAX_CACHED) cache.remove(cache.keys.first())
        parsed
    }

    private suspend fun load(releaseId: Long): Map<String, SongLyrics> {
        val found = (assets.lyricsJson(releaseId) ?: downloaded.get(releaseId)?.lyricsJson)?.let { text -> runCatching { json.decodeFromString(serializer, text) }.getOrNull() }.orEmpty()
            .mapNotNull { (position, t) -> SongLyrics.of(t.lrc, t.text, t.instrumental, t.title, t.other)?.let { position to it } }.toMap()
        // A translation document that brings the song's own text replaces what the catalog has (or fills the gap): the Italian lines are laid over that text.
        val own = parseTranslations(translationText(assets, downloaded, releaseId)).mapNotNull { (position, t) ->
            t.original?.takeIf { it.isNotBlank() }?.let { text -> SongLyrics.of(null, text, false, found[position]?.title.orEmpty().ifBlank { t.versions.firstOrNull()?.title.orEmpty() })?.let { position to it } }
        }.toMap()
        return if (own.isEmpty()) found else found + own
    }

    /** Every track that has sung lyrics, as the quiz needs them (instrumental ones and texts of another version left out: not sure enough to ask about). Reads every lyrics file. */
    suspend fun allForQuiz(): List<QuizLyrics> = releaseIds().flatMap { id ->
        load(id).filterValues { !it.instrumental && !it.otherVersion && it.title.isNotBlank() }.map { (position, l) -> QuizLyrics(id, position, l.title, l.lines.map { it.text }) }
    }

    /** Every release that has lyrics: the catalog's and the ones downloaded for added records (a translation document can bring a text of its own too, see the translations). */
    suspend fun releasesWithLyrics(): Set<Long> = releaseIds().toSet()

    /** Every release that has lyrics: the catalog's and the ones downloaded for added records. */
    private suspend fun releaseIds(): List<Long> = (assets.lyricsReleaseIds() + downloaded.all().filter { it.lyricsJson != "{}" }.map { it.releaseId }).distinct()

    /** The texts of [releaseId] were just stored (a download for an added record): forget what was read, the search index is rebuilt at the next search. */
    suspend fun changed(releaseId: Long) {
        mutex.withLock { cache.remove(releaseId) }
        indexMutex.withLock { index = null }
    }

    private val indexMutex = Mutex()
    private var index: LyricsIndex? = null

    /** The tracks whose lyrics contain [query] (see [LyricsIndex.search]). The first call reads every lyrics file of the catalog (a second or so). */
    suspend fun search(query: String, limit: Int = 100): List<LyricsHit> = index().search(query, limit)

    /** Builds the search index now (the first [search] would do it), so that the first words typed are answered at once. */
    suspend fun warmUp() { index() }

    private suspend fun index(): LyricsIndex = indexMutex.withLock {
        index ?: LyricsIndex().also { built ->
            releaseIds().forEach { id -> load(id).forEach { (position, lyrics) -> built.add(id, position, lyrics.lines) } }
            index = built
        }
    }

    private companion object {
        const val MAX_CACHED = 8
    }
}
