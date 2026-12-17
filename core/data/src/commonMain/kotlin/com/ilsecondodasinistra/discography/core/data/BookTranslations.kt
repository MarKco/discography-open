package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.SourceLine
import com.ilsecondodasinistra.discography.core.catalog.SourceSong
import com.ilsecondodasinistra.discography.core.catalog.TranslationPlacer
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** One song of a "Testi commentati" book as `catalog/books/books.json` (written by `tools/translations/books_export.py`). */
@Serializable
internal data class BookSongDto(
    val artist: String,
    val title: String,
    val shown: String = "",
    val label: String,
    val credit: String,
    val original: List<List<String>>,
    val italian: List<List<String>>,
    val commentary: String = "",
)

/** A song of a book ready to be laid over the lyrics of a track: [label] is the translator's name in the selector, [credit] the general note, [commentary] an essay (may be empty). */
internal class BookSong(val label: String, val credit: String, val commentary: String, val song: SourceSong)

/**
 * The books bundled with the catalog (Zoppo on King Crimson, Morandi on U2, De Liso on Genesis, Pizzi on Zappa): a record added later finds its songs here
 * by artist + title and gets the book's translation and commentary, as the importer does for the catalog. Books quote only some verses: the placement is
 * judged with the "partial" gate.
 */
internal class BookTranslations(private val assets: CatalogAssets) {
    private val mutex = Mutex()
    private var index: Map<Pair<String, String>, List<BookSongDto>>? = null

    private suspend fun load(): Map<Pair<String, String>, List<BookSongDto>> = mutex.withLock {
        index ?: run {
            val text = assets.booksJson()
            val items = text?.let { runCatching { Json { ignoreUnknownKeys = true }.decodeFromString(ListSerializer(BookSongDto.serializer()), it) }.getOrNull() }.orEmpty()
            items.groupBy { it.artist to it.title }.also { index = it }
        }
    }

    /** The book songs for a track of [artist] called [title] (both as the record shows them). */
    suspend fun find(artist: String, title: String): List<BookSong> =
        load()[key(artist) to key(title)].orEmpty().map { d ->
            BookSong(d.label, d.credit, d.commentary, SourceSong(
                title = "",
                original = d.original.map { st -> st.map { SourceLine(it) } },
                italian = d.italian.map { st -> st.map { SourceLine(it) } },
                generalNotes = listOfNotNull(d.commentary.takeIf { it.isNotBlank() }?.let { "Commento di ${d.credit.removePrefix("Traduzione di ").substringBefore(",")}\n\n$it" }, d.credit),
            ))
        }

    companion object {
        private val BRACKETS = Regex("\\(.*?\\)|\\[.*?\\]")

        /** Same key as `_site_key` of the importer: parentheses dropped, words in a-z/0-9. */
        fun key(text: String): String = TranslationPlacer.words(BRACKETS.replace(text, "")).joinToString(" ")
    }
}
