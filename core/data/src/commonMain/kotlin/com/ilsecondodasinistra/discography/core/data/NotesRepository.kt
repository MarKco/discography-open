package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.TrackNote
import com.ilsecondodasinistra.discography.core.database.AddedSongTextDao
import com.ilsecondodasinistra.discography.core.model.SongNote
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** A comment of a book about one song (`catalog/book-notes/<releaseId>.json`, written by `tools/books-notes`): [source] is the label shown ("Commento di Michele Pizzi"). */
@Serializable
internal data class BookNote(val source: String, val text: String)

/**
 * The notes (Genius annotations) that ship with the catalog (`catalog/notes/<releaseId>.json`, written by the importer step `genius-notes`): per release,
 * track position → notes. Read on demand, the last few releases stay in memory. A catalog without the step simply has none.
 */
class NotesRepository internal constructor(private val assets: CatalogAssets, private val downloaded: AddedSongTextDao) {
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = MapSerializer(String.serializer(), ListSerializer(TrackNote.serializer()))
    private val bookSerializer = MapSerializer(String.serializer(), ListSerializer(BookNote.serializer()))
    private val italianSerializer = MapSerializer(String.serializer(), ListSerializer(String.serializer()))
    private val mutex = Mutex()
    private val cache = LinkedHashMap<Long, Map<String, List<SongNote>>>()

    /** Track position → notes for the tracks of [releaseId] that have some. */
    suspend fun of(releaseId: Long): Map<String, List<SongNote>> = mutex.withLock {
        cache[releaseId]?.let { return it }
        val bundled = assets.notesJson(releaseId)
        val italian = if (bundled != null) assets.notesItJson(releaseId)?.let { text -> runCatching { json.decodeFromString(italianSerializer, text) }.getOrNull() }.orEmpty() else emptyMap()
        val parsed = (bundled ?: downloaded.get(releaseId)?.notesJson)?.let { text -> runCatching { json.decodeFromString(serializer, text) }.getOrNull() }.orEmpty()
            .mapValues { (position, list) ->
                val translated = italian[position].orEmpty()
                list.mapIndexed { i, it -> SongNote(it.fragment, it.text, it.votes, it.verified, it.description, translated.getOrNull(i)?.takeIf { t -> t.isNotBlank() }) }
            }
        // Comments of the books about a song: general notes (no fragment) after the Genius ones, with the book named as their source.
        val books = assets.bookNotesJson(releaseId)?.let { text -> runCatching { json.decodeFromString(bookSerializer, text) }.getOrNull() }.orEmpty()
        val merged = if (books.isEmpty()) parsed else (parsed.keys + books.keys).associateWith { position ->
            parsed[position].orEmpty() + books[position].orEmpty().map { SongNote(fragment = "", text = it.text, source = it.source) }
        }
        cache[releaseId] = merged
        if (cache.size > MAX_CACHED) cache.remove(cache.keys.first())
        merged
    }

    /** The notes of [releaseId] were just stored (a download for an added record): forget what was read. */
    suspend fun changed(releaseId: Long) { mutex.withLock { cache.remove(releaseId) } }

    private companion object {
        const val MAX_CACHED = 8
    }
}
