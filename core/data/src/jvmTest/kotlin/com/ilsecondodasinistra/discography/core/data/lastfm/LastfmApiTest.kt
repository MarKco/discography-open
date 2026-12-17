package com.ilsecondodasinistra.discography.core.data.lastfm

import testsupport.orFail
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Talks to the real Last.fm: needs the key compiled in and `LASTFM_USER=<public profile>`; skipped otherwise. */
class LastfmApiTest {
    private val user = System.getenv("LASTFM_USER")
    private val api = LastfmApi()

    private fun live() = assumeTrue(api.hasKey && !user.isNullOrBlank())

    @Test
    fun aPageIsNewestFirstAndHasNoNowPlaying() = runBlocking {
        live()
        val page = api.recent(user, limit = 20)
        assertTrue(page.total > 0)
        assertTrue(page.plays.isNotEmpty() && page.plays.size <= 20)
        assertEquals(page.plays.sortedByDescending { it.at }, page.plays)
        assertTrue(page.plays.all { it.at > 0 && it.track.isNotBlank() })
    }

    @Test
    fun walkingBackWithToNeverRepeatsBeyondTheEdge() = runBlocking {
        live()
        val first = api.recent(user, limit = 10)
        val next = api.recent(user, to = first.plays.last().at, limit = 10)
        // `to` is inclusive: the oldest play of the first page may come again, and older ones follow.
        assertTrue(next.plays.any { it.at < first.plays.last().at })
        assertTrue(next.plays.all { it.at <= first.plays.last().at })
    }

    @Test
    fun anAlbumHasItsTracksAndLengths() = runBlocking {
        live()
        val info = api.albumInfo("Tool", "Lateralus").orFail()
        assertTrue(info.trackCount >= 9)
        assertTrue(info.tracks.any { it.name.contains("Schism") })
    }

    @Test
    fun anUnknownAlbumIsNull() = runBlocking {
        live()
        assertNull(api.albumInfo("Zzyzx Qwv Nobody", "Not An Album At All 12345"))
    }

    @Test
    fun anUnknownUserIsNoUser() = runBlocking<Unit> {
        live()
        try {
            api.recent("zz-no-such-user-9f3k2j1h", limit = 1)
            throw AssertionError("expected NoUser")
        } catch (e: LastfmException) {
            assertEquals(LastfmException.Reason.NoUser, e.reason)
        }
    }
}
