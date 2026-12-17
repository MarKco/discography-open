package com.ilsecondodasinistra.discography.core.database

import testsupport.orFail
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** Room works on the desktop target: bundled SQLite, real files, same file names as Android. */
class JvmDatabasesTest {
    private val folder = Files.createTempDirectory("discography-db").toFile()

    @Test
    fun userCatalogAndListeningRoundTrip() = runBlocking {
        val databases = JvmDatabases(folder)
        val userCatalog = databases.userCatalog()
        userCatalog.wishlistDao().insert(WishlistEntity(releaseId = 42, addedAt = 1_000))
        userCatalog.wishlistDao().insert(WishlistEntity(releaseId = 42, addedAt = 2_000)) // same release keeps the first date
        assertEquals(listOf(WishlistEntity(42, 1_000)), userCatalog.wishlistDao().all())
        userCatalog.close()

        val listening = databases.listening()
        listening.listenDao().insert(ListenEntity(releaseId = 7, instanceKey = "7", startedAt = 10, endedAt = 20, listenedMs = 10, durationMs = 10, weight = 1f, source = ListenEntity.SOURCE_MANUAL))
        assertEquals(1, listening.listenDao().all().size)
        listening.close()

        // Reopened from disk: the data is still there.
        val again = databases.userCatalog()
        assertEquals(1, again.wishlistDao().all().size)
        again.close()
        assertEquals(setOf("added.db", "listening.db"), folder.list().orFail().filter { it.endsWith(".db") }.toSet())
    }

    @Test
    fun catalogDatabaseOpens() = runBlocking {
        val catalog = JvmDatabases(folder).catalog()
        assertEquals(emptyList<Any>(), catalog.collectionDao().recordKeys())
        catalog.close()
    }

    @Test
    fun lastfmHistoryRoundTripsAndIsClearedKeepingWhatWasLearnt() = runBlocking {
        val databases = JvmDatabases(folder)
        val lastfm = databases.lastfm()
        val dao = lastfm.lastfmDao()
        val album = dao.insertAlbum(LastfmAlbumEntity(artist = "Tool", album = "Lateralus", artistKey = "tool", albumKey = "lateralus"))
        assertEquals(album, dao.albumId("tool", "lateralus"))
        assertEquals(-1L, dao.insertAlbum(LastfmAlbumEntity(artist = "TOOL", album = "Lateralus", artistKey = "tool", albumKey = "lateralus")))
        val plays = listOf(LastfmScrobbleEntity(10, album, "Schism"), LastfmScrobbleEntity(20, album, "Parabola"))
        assertEquals(listOf(1L, 2L).size, dao.insertScrobbles(plays).count { it >= 0 })
        // The same play again is ignored.
        assertEquals(0, dao.insertScrobbles(plays).count { it >= 0 })
        assertEquals(listOf("Schism", "Parabola"), dao.plays().map { it.track })
        assertEquals(10L, dao.oldestAt())
        assertEquals(20L, dao.newestAt())
        dao.setCover(album, "https://x/1.jpg")
        dao.setCover(album, "https://x/2.jpg")
        assertEquals("https://x/1.jpg", dao.album(album).orFail().cover)
        dao.setState(LastfmStateEntity("user", "someone"))
        assertEquals("someone", dao.state("user"))

        // An album whose length was asked stays when the history is cleared; the others go.
        val other = dao.insertAlbum(LastfmAlbumEntity(artist = "Tool", album = "Salival", artistKey = "tool", albumKey = "salival"))
        dao.setInfo(album, trackCount = 13, seconds = 4_800, cover = null, checkedAt = 5)
        dao.clearHistory()
        assertEquals(0, dao.count())
        assertEquals(null, dao.state("user"))
        assertEquals(13, dao.album(album).orFail().trackCount)
        assertEquals(null, dao.album(other))
        lastfm.close()
        assertEquals(true, folder.list().orFail().contains("lastfm.db"))
    }
}
