package com.ilsecondodasinistra.discography.core.data.lastfm

import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.listening.RecordDuration
import com.ilsecondodasinistra.discography.core.database.CollectionDao
import com.ilsecondodasinistra.discography.core.database.LastfmAlbumEntity
import com.ilsecondodasinistra.discography.core.database.LastfmDao
import com.ilsecondodasinistra.discography.core.model.AlbumLength
import com.ilsecondodasinistra.discography.core.model.LastfmAnalysis
import com.ilsecondodasinistra.discography.core.model.LastfmData
import com.ilsecondodasinistra.discography.core.model.OwnedTrack
import com.ilsecondodasinistra.discography.core.model.Scrobble
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * The streaming history as listens and listening time ([LastfmData]), computed from `lastfm.db` and the collection and kept in memory: the work (matching 170 000 plays with the
 * records takes a few seconds) is done once, then again only when the plays or the lengths change ([refresh], called after each download).
 */
class LastfmStats(
    private val dao: LastfmDao,
    private val collection: CollectionRepository,
    private val catalog: CollectionDao,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private val state = MutableStateFlow<LastfmData?>(null)

    /** Null until the first computation. */
    val data: StateFlow<LastfmData?> = state

    /** The computed statistics; when two callers ask at once (the warm-up at start and the page) the second waits for the first and does not compute again. */
    suspend fun load(): LastfmData = state.value ?: mutex.withLock { state.value ?: computeSafely() }

    /** Computes again (after a download or a length learnt). */
    suspend fun refresh(): LastfmData = mutex.withLock { computeSafely() }

    /**
     * The streaming history while [enabled] says so; null while it is off or still being read (a page does not wait for it). Shared by the pages that show it.
     */
    fun whileEnabled(enabled: Flow<Boolean>): Flow<LastfmData?> = enabled.distinctUntilChanged().flatMapLatest { on ->
        if (!on) flowOf<LastfmData?>(null) else flow<LastfmData?> {
            emit(state.value)
            if (state.value == null) load()
            emitAll(state)
        }
    }.distinctUntilChanged()

    /** A failure (a database that can't be read…) leaves no streaming data instead of a page waiting for ever: the statistics are the turntable's alone until the next try. */
    private suspend fun computeSafely(): LastfmData = try {
        compute()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        LastfmData.Empty.also { state.value = it }
    }

    private suspend fun compute(): LastfmData =
        withContext(Dispatchers.Default) {
            val plays = dao.plays().map { Scrobble(it.at, it.artist, it.album, it.track) }
            val albums = dao.albums()
            val lengths = albums.filter { it.infoCheckedAt != null && (it.trackCount != null || it.seconds != null) }
                .associate { it.key() to AlbumLength(it.trackCount, it.seconds) }
            val covers = albums.mapNotNull { a -> a.cover?.let { a.key() to it } }.toMap()
            val summaries = collection.observeSummaries().first()
            val tracklists = ownedTracklists()
            val data = LastfmAnalysis.compute(plays, summaries, tracklists, lengths, covers)
            state.value = data
            data
        }

    /**
     * The albums worth asking Last.fm about: those whose length would settle a half listen, played after [baselineAt] (what was played before the first download is history and keeps
     * the rule of thumb), not asked yet, the most recent first.
     */
    suspend fun albumsToLearn(baselineAt: Long?): List<LastfmAlbumEntity> {
        val data = load()
        val byKey = dao.albums().filter { it.infoCheckedAt == null }.associateBy { it.key() }
        return data.listens.asSequence()
            .filter { it.releaseId == null && it.needsInfo && (baselineAt == null || it.endedAt > baselineAt) }
            .sortedByDescending { it.endedAt }
            .mapNotNull { byKey[it.albumKey] }
            .distinctBy { it.id }
            .toList()
    }

    private suspend fun ownedTracklists(): Map<Long, List<OwnedTrack>> = catalog.releaseDetails().associate { row ->
        val dto = runCatching { json.decodeFromString<RecordDto>(row.detailJson) }.getOrNull()
        row.releaseId to dto?.tracklist.orEmpty().filter { it.type == "track" }
            .map { OwnedTrack(it.title, RecordDuration.parse(it.duration)?.let { ms -> (ms / 1000).toInt() }) }
    }

    private fun LastfmAlbumEntity.key() = "a:$artistKey|$albumKey"
}
