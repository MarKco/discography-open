package com.ilsecondodasinistra.discography.core.data.lastfm

import testsupport.orFail
import com.ilsecondodasinistra.discography.core.database.JvmDatabases
import com.ilsecondodasinistra.discography.core.database.LastfmDatabase
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LastfmSyncTest {
    /** Last.fm with a history: pages are newest first, `to` inclusive, `from` exclusive; [failAfter] pages are served, then it is busy once. */
    private class FakeLastfm(var plays: List<LastfmPlay>, var failAfter: Int? = null, var shortOnCall: Int? = null, var onCall: (suspend (Int) -> Unit)? = null) : LastfmSource {
        override val hasKey = true
        var calls = 0
        val lengths = HashMap<String, LastfmAlbumInfo?>()
        override suspend fun recent(user: String, to: Long?, from: Long?, limit: Int): LastfmPage {
            if (failAfter != null && calls >= failAfter.orFail()) { failAfter = null; throw LastfmException(LastfmException.Reason.Busy) }
            calls++
            onCall?.invoke(calls)
            val range = plays.filter { (to == null || it.at <= to) && (from == null || it.at > from) }.sortedByDescending { it.at }
            // A glitch of Last.fm: this page comes back with a handful of plays although many more are older (the total says so, too).
            if (shortOnCall == calls) return LastfmPage(range.size, range.take(5))
            return LastfmPage(range.size, range.take(limit))
        }
        override suspend fun albumInfo(artist: String, album: String): LastfmAlbumInfo? {
            if (album == "boom") throw LastfmException(LastfmException.Reason.Busy)
            return lengths["$artist|$album"]
        }
    }

    private val folder = Files.createTempDirectory("discography-lastfm").toFile()
    private val databases = JvmDatabases(folder)
    private val db: LastfmDatabase = databases.lastfm()
    private val dao = db.lastfmDao()

    @After
    fun close() = db.close()

    private fun play(at: Long, album: String = "Album ${at / 100}", track: String = "t$at") = LastfmPlay(at, "Artist", album, track, cover = if (at % 2 == 0L) "https://x/$at.jpg" else null)
    private fun history(n: Int) = (1..n).map { play(it * 10L) }

    @Test
    fun theFirstDownloadStoresEveryPlayAndRemembersItIsComplete() = runBlocking {
        val sync = LastfmSync(dao, FakeLastfm(history(450)), barrenRetryMs = 0)
        val seen = mutableListOf<LastfmProgress>()
        val run = sync.sync("someone") { seen += it }
        assertEquals(450, run.added)
        assertEquals(450, dao.count())
        assertTrue(sync.isComplete("someone"))
        assertEquals(4_500L, sync.baselineAt())
        assertEquals(450, seen.last().done)
        assertEquals(450, seen.first().total)
    }

    @Test
    fun aDownloadThatStopsGoesOnFromWhereItGot() = runBlocking {
        val fake = FakeLastfm(history(900), failAfter = 2)
        val sync = LastfmSync(dao, fake, barrenRetryMs = 0)
        try { sync.sync("someone"); throw AssertionError("expected Busy") } catch (e: LastfmException) { assertEquals(LastfmException.Reason.Busy, e.reason) }
        // Two pages of 200, the second starting at the oldest play of the first (`to` is inclusive): 399 different plays.
        assertEquals(399, dao.count())
        assertFalse(sync.isComplete("someone"))
        val seen = mutableListOf<LastfmProgress>()
        val run = sync.sync("someone") { seen += it }
        assertEquals(501, run.added)
        // The bar goes on from what was already stored and ends on the whole history.
        assertTrue(seen.first().done > 399)
        assertEquals(900, seen.last().done)
        assertEquals(900, dao.count())
        assertTrue(sync.isComplete("someone"))
    }

    @Test
    fun anUpdateOnlyAsksForWhatIsNewer() = runBlocking {
        val fake = FakeLastfm(history(300))
        val sync = LastfmSync(dao, fake, barrenRetryMs = 0)
        sync.sync("someone")
        fake.plays = fake.plays + (301..305).map { play(it * 10L) }
        fake.calls = 0
        val run = sync.sync("someone")
        assertEquals(5, run.added)
        assertEquals(305, dao.count())
        // The page with the new plays and two looks that find nothing more (one is not enough to believe it).
        assertEquals(3, fake.calls)
        // Nothing new: the same two looks, nothing stored.
        fake.calls = 0
        assertEquals(0, sync.sync("someone").added)
        assertEquals(2, fake.calls)
    }

    @Test
    fun theSamePlayIsNeverStoredTwice() = runBlocking {
        val fake = FakeLastfm(history(250))
        val sync = LastfmSync(dao, fake, barrenRetryMs = 0)
        sync.sync("someone")
        // Pretend it was never complete: the whole history comes again.
        dao.clearState("complete")
        sync.sync("someone")
        assertEquals(250, dao.count())
    }

    @Test
    fun anotherUserStartsFromScratchButKeepsWhatWasLearntAboutAlbums() = runBlocking {
        val fake = FakeLastfm(history(20))
        val sync = LastfmSync(dao, fake, barrenRetryMs = 0)
        sync.sync("someone")
        val album = dao.albums().first()
        dao.setInfo(album.id, 12, 3_000, null, 1)
        fake.plays = (1..5).map { play(it * 10L, album = "Other") }
        sync.sync("somebody")
        assertEquals(5, dao.count())
        assertEquals("somebody", dao.state("user"))
        assertEquals(12, dao.album(album.id).orFail().trackCount)
    }

    @Test
    fun coversAreKeptOncePerAlbum() = runBlocking {
        val fake = FakeLastfm(
            listOf(
                LastfmPlay(10, "Artist", "A", "x", "https://x/old.jpg"),
                LastfmPlay(20, "Artist", "A", "y", "https://x/mid.jpg"),
                LastfmPlay(30, "Artist", "A", "z", null),
            ),
        )
        LastfmSync(dao, fake, barrenRetryMs = 0).sync("someone")
        // Newest first: the play without a cover changes nothing, the first picture seen stays.
        assertEquals("https://x/mid.jpg", dao.albums().single().cover)
    }

    @Test
    fun learningLengthsStoresAnswersAndStopsWhenBusy() = runBlocking {
        val fake = FakeLastfm(emptyList())
        fake.lengths["Artist|EP"] = LastfmAlbumInfo(3, 600, "https://x/ep.jpg", emptyList())
        val sync = LastfmSync(dao, fake, barrenRetryMs = 0)
        fun album(name: String) = com.ilsecondodasinistra.discography.core.database.LastfmAlbumEntity(artist = "Artist", album = name, artistKey = "artist", albumKey = name.lowercase())
        val ids = listOf("EP", "Unknown", "boom", "Later").map { dao.insertAlbum(album(it)) }
        val settled = sync.learnLengths(dao.albums(), limit = 10)
        assertEquals(2, settled)
        assertEquals(3, dao.album(ids[0]).orFail().trackCount)
        assertEquals("https://x/ep.jpg", dao.album(ids[0]).orFail().cover)
        // Not known by Last.fm: asked, so it is not asked again.
        assertNull(dao.album(ids[1]).orFail().trackCount)
        assertTrue(dao.album(ids[1]).orFail().infoCheckedAt != null)
        assertNull(dao.album(ids[3]).orFail().infoCheckedAt)
    }

    @Test
    fun aShortPageInTheMiddleOfTheHistoryDoesNotEndTheDownload() = runBlocking {
        // The second request comes back with 5 plays although 700 older ones are left: the walk goes on from the oldest of them and still gets everything.
        val fake = FakeLastfm(history(900), shortOnCall = 2)
        val sync = LastfmSync(dao, fake, barrenRetryMs = 0)
        sync.sync("someone")
        assertEquals(900, dao.count())
        assertTrue(sync.isComplete("someone"))
    }

    @Test
    fun anEmptyAnswerIsNotACompleteHistory() = runBlocking {
        val sync = LastfmSync(dao, FakeLastfm(emptyList()), barrenRetryMs = 0)
        assertEquals(0, sync.sync("someone").added)
        assertFalse(sync.isComplete("someone"))
    }

    @Test
    fun theUserNameDoesNotTellUpperFromLowerCase() = runBlocking {
        val fake = FakeLastfm(history(30))
        val sync = LastfmSync(dao, fake, barrenRetryMs = 0)
        sync.sync("someuser1990")
        assertTrue(sync.isComplete("SomeUser1990"))
        // Typed with other capitals: nothing is wiped and downloaded again.
        fake.calls = 0
        sync.sync("SomeUser1990")
        assertEquals(30, dao.count())
        assertEquals(2, fake.calls)
    }

    @Test
    fun aDownloadStopsWhenAnotherUserIsSetWhileItRuns() = runBlocking<Unit> {
        val fake = FakeLastfm(history(900))
        // Between two pages the user is changed (the Settings dialog clears the history and the next run would set the new one).
        fake.onCall = { call -> if (call == 2) dao.clearHistory() }
        val sync = LastfmSync(dao, fake, barrenRetryMs = 0)
        try {
            sync.sync("someone")
            throw AssertionError("expected the download to stop")
        } catch (e: kotlinx.coroutines.CancellationException) {
            // The plays of the old user did not go on piling up in the cleared database.
            assertEquals(0, dao.count())
        }
    }
}
