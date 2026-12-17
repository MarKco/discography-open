package com.ilsecondodasinistra.discography.core.data

import testsupport.orFail
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.TrackDto
import com.ilsecondodasinistra.discography.core.data.songtexts.AddedSongTexts
import com.ilsecondodasinistra.discography.core.data.songtexts.SongTextsFetcher
import com.ilsecondodasinistra.discography.core.data.songtexts.SongTextsHttp
import com.ilsecondodasinistra.discography.core.data.songtexts.TranslationFinder
import com.ilsecondodasinistra.discography.core.database.AddedRecordDao
import com.ilsecondodasinistra.discography.core.database.AddedRecordEntity
import com.ilsecondodasinistra.discography.core.database.AddedSongTextDao
import com.ilsecondodasinistra.discography.core.database.AddedSongTextEntity
import java.io.File
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** In-memory [AddedSongTextDao] (the interface is small, a proxy keeps the test free of Room). */
internal fun fakeSongTextDao(rows: MutableMap<Long, AddedSongTextEntity> = mutableMapOf()): AddedSongTextDao =
    Proxy.newProxyInstance(AddedSongTextDao::class.java.classLoader, arrayOf(AddedSongTextDao::class.java)) { _, method, args ->
        when (method.name) {
            "get" -> rows[args[0] as Long]
            "all" -> rows.values.toList()
            "upsert" -> { (args[0] as AddedSongTextEntity).let { rows[it.releaseId] = it }; Unit }
            "delete" -> { rows.remove(args[0] as Long); Unit }
            else -> error(method.name)
        }
    } as AddedSongTextDao

class SongTextsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val json = Json

    private fun record(releaseId: Long, vararg titles: String) = RecordDto(
        instanceKey = "$releaseId", releaseId = releaseId, title = "Album", artistsDisplay = "Artist", formatDisplay = "LP", catalogNumber = "", labelDisplay = "", folder = "", dateAdded = "2020-01-01",
        artists = listOf(com.ilsecondodasinistra.discography.core.catalog.ArtistCreditDto(1, "Artist")),
        tracklist = titles.mapIndexed { i, t -> TrackDto(position = "A${i + 1}", title = t) },
    )

    private fun addedDao(vararg records: RecordDto): AddedRecordDao =
        Proxy.newProxyInstance(AddedRecordDao::class.java.classLoader, arrayOf(AddedRecordDao::class.java)) { _, method, _ ->
            check(method.name == "all") { method.name }
            records.map { AddedRecordEntity(it.instanceKey, it.releaseId, json.encodeToString(it), "[]", 0) }
        } as AddedRecordDao

    /** LRCLIB answers [answers] by title; anything else is "no hits". [fail] = every request fails (no network). */
    private class FakeHttp(val answers: Map<String, String>, val fail: Boolean = false) : SongTextsHttp() {
        var requests = 0
        override suspend fun lrclib(path: String): Reply {
            requests++
            if (fail) return Reply.Failed
            val hit = answers.entries.firstOrNull { path.contains("track_name=" + java.net.URLEncoder.encode(it.key, "UTF-8")) }
            return if (hit != null) Reply.Body(hit.value) else Reply.Body("[]")
        }
        override suspend fun genius(path: String): Reply = Reply.NotFound
        override suspend fun site(url: String, charset: String): Reply = Reply.NotFound
    }

    private fun hit(title: String, text: String) =
        """[{"id":7,"trackName":"$title","artistName":"Artist","albumName":"Album","duration":200.0,"instrumental":false,"plainLyrics":"$text","syncedLyrics":null}]"""

    private fun texts(dao: AddedSongTextDao, http: SongTextsHttp, vararg records: RecordDto, catalogIds: List<Long> = emptyList()): AddedSongTexts {
        val dir = File(folder.root, "catalog").apply { mkdirs() }
        File(dir, "lyrics").mkdirs()
        File(dir, "lyrics/index.txt").writeText(catalogIds.joinToString("\n"))
        val assets = FolderCatalog(dir)
        return AddedSongTexts(addedDao(*records), dao, assets, LyricsRepository(assets, dao), NotesRepository(assets, dao), SongTextsFetcher(http), TranslationRepository(assets, dao), TranslationFinder(BookTranslations(assets), http))
    }

    @Test
    fun theLyricsOfAnAddedRecordAreStoredAndReadBack() = runBlocking {
        val dao = fakeSongTextDao()
        val rec = record(5, "Blue Harbor", "Silent Pier")
        val job = texts(dao, FakeHttp(mapOf("Blue Harbor" to hit("Blue Harbor", "first line\\nsecond line"))), rec)
        assertEquals(1, job.pending())
        assertEquals(1, job.lookUp())
        assertEquals(setOf("A1"), Json.parseToJsonElement(dao.get(5).orFail().lyricsJson).let { (it as kotlinx.serialization.json.JsonObject).keys })
        // Genius has nothing for these songs (a test build may or may not carry a token): nothing waits
        assertEquals(0, job.pending())
    }

    @Test
    fun aNetworkFailureStoresNothingAndKeepsTheRecordPending() = runBlocking {
        val dao = fakeSongTextDao()
        val job = texts(dao, FakeHttp(emptyMap(), fail = true), record(5, "Blue Harbor"))
        assertEquals(0, job.lookUp())
        assertTrue(dao.all().isEmpty())
        assertEquals(1, job.pending())
    }

    @Test
    fun aReleaseTheCatalogHasLyricsForIsNotAsked() = runBlocking {
        val dao = fakeSongTextDao()
        val http = FakeHttp(emptyMap())
        val job = texts(dao, http, record(5, "Blue Harbor"), catalogIds = listOf(5))
        assertEquals(0, job.pending())
        job.lookUp()
        assertEquals(0, http.requests)
    }

    @Test
    fun aReleaseAlreadyAnsweredIsNotAskedAgain() = runBlocking {
        val dao = fakeSongTextDao()
        val http = FakeHttp(mapOf("Blue Harbor" to hit("Blue Harbor", "words")))
        val job = texts(dao, http, record(5, "Blue Harbor"))
        job.lookUp()
        val first = http.requests
        job.lookUp()
        assertEquals(first, http.requests)
    }

    @Test
    fun downloadedLyricsAreReadByTheRepositoryAndTheCatalogWins() = runBlocking {
        val rows = mutableMapOf(5L to AddedSongTextEntity(5, """{"A1":{"text":"downloaded words"}}""", "{}", true, true))
        val dao = fakeSongTextDao(rows)
        val dir = File(folder.root, "catalog").apply { mkdirs() }
        File(dir, "lyrics").mkdirs()
        File(dir, "lyrics/index.txt").writeText("6")
        File(dir, "lyrics/6.json").writeText("""{"A1":{"text":"catalog words"}}""")
        rows[6] = AddedSongTextEntity(6, """{"A1":{"text":"downloaded words"}}""", "{}", true, true)
        val repository = LyricsRepository(FolderCatalog(dir), dao)
        assertEquals(setOf("A1"), repository.of(5).keys)
        assertEquals("catalog words", repository.of(6).getValue("A1").lines.single().text)
        // and the search index sees the downloaded one
        assertEquals(listOf(5L), repository.search("downloaded words").map { it.releaseId }.distinct().filter { it == 5L })
    }

    @Test
    fun aBookTranslationIsLaidOverTheDownloadedLyrics() = runBlocking {
        val dao = fakeSongTextDao()
        val dir = File(folder.root, "catalog").apply { mkdirs() }
        File(dir, "lyrics").mkdirs()
        File(dir, "lyrics/index.txt").writeText("")
        File(dir, "books").mkdirs()
        File(dir, "books/books.json").writeText(
            """[{"artist":"artist","title":"blue harbor","label":"Libro","credit":"Traduzione di Tizio","original":[["the sea is blue","and the pier is long"],["i wait for you","every night alone"]],""" +
                """"italian":[["il mare e blu","e il molo e lungo"],["ti aspetto","ogni notte solo"]],"commentary":""}]""",
        )
        val assets = FolderCatalog(dir)
        val http = FakeHttp(mapOf("Blue Harbor" to hit("Blue Harbor", "the sea is blue\\nand the pier is long\\n\\ni wait for you\\nevery night alone")))
        val job = AddedSongTexts(addedDao(record(5, "Blue Harbor")), dao, assets, LyricsRepository(assets, dao), NotesRepository(assets, dao), SongTextsFetcher(http), TranslationRepository(assets, dao), TranslationFinder(BookTranslations(assets), http))
        job.lookUp()
        val translated = TranslationRepository(assets, dao).of(5).getValue("A1").single()
        assertEquals("Libro", translated.label)
        assertTrue(translated.chunks.isNotEmpty())
        assertTrue(dao.get(5).orFail().translationsChecked)
    }
}
