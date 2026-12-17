package com.ilsecondodasinistra.discography.core.catalog

import testsupport.orFail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsMatchTest {
    private fun hit(id: Long, title: String, artist: String, album: String? = null, duration: Double? = 200.0, synced: String? = "[00:01.00] a", plain: String? = "a") =
        LrclibHit(id, title, artist, album, duration, plainLyrics = plain, syncedLyrics = synced)

    @Test
    fun sameSongIsFoundWhateverTheNotes() {
        val c = LyricsMatch.choose(listOf(hit(1, "Time (2011 Remaster)", "Pink Floyd", duration = 410.0)), "Pink Floyd", "Time", null, 410)
        assertTrue(c is LyricsChoice.Found)
    }

    @Test
    fun anotherSongOrArtistIsNothing() {
        assertEquals(LyricsChoice.None, LyricsMatch.choose(listOf(hit(1, "Time After Time", "Cyndi Lauper")), "Pink Floyd", "Time", null, null))
        assertEquals(LyricsChoice.None, LyricsMatch.choose(listOf(hit(1, "Time", "Pink Floyd Tribute Band X")), "Pink Floyd", "Time", null, null))
        assertEquals(LyricsChoice.None, LyricsMatch.choose(listOf(hit(1, "Time", "Pink")), "Pink Floyd", "Time", null, null))
    }

    @Test
    fun aDuetCountsForEachOfItsArtists() {
        assertTrue(LyricsMatch.choose(listOf(hit(1, "Don't Give Up", "Peter Gabriel & Kate Bush")), "Kate Bush", "Don't Give Up", null, null) is LyricsChoice.Found)
    }

    @Test
    fun aDifferentLengthKeepsTheWordsButNotTheTimes() {
        val c = LyricsMatch.choose(listOf(hit(1, "Time", "Pink Floyd", duration = 700.0, plain = "le parole")), "Pink Floyd", "Time", null, 410)
        assertTrue(c is LyricsChoice.Dubious)
        assertEquals(TrackLyrics(text = "le parole", other = true, source = 1), LyricsMatch.toLyrics(c))
    }

    @Test
    fun aLittleDifferentLengthIsStillTheSameSong() {
        assertTrue(LyricsMatch.choose(listOf(hit(1, "Time", "Pink Floyd", duration = 420.0)), "Pink Floyd", "Time", null, 410) is LyricsChoice.Found)
        assertTrue(LyricsMatch.choose(listOf(hit(1, "Time", "Pink Floyd", duration = 424.0)), "Pink Floyd", "Time", null, 410) is LyricsChoice.Dubious)
    }

    @Test
    fun withoutPlainTextTheSyncedOneLosesItsStamps() {
        val c = LyricsMatch.choose(listOf(hit(1, "Time", "Pink Floyd", duration = 900.0, synced = "[00:01.00] uno\n[00:05.00] due", plain = null)), "Pink Floyd", "Time", null, 410)
        assertEquals("uno\ndue", LyricsMatch.toLyrics(c).orFail().text)
    }

    @Test
    fun withoutADurationTheTitleAndArtistAreEnough() {
        assertTrue(LyricsMatch.choose(listOf(hit(1, "Time", "Pink Floyd", duration = 700.0)), "Pink Floyd", "Time", null, null) is LyricsChoice.Found)
    }

    @Test
    fun theRecordsAlbumThenSyncedWins() {
        val hits = listOf(hit(1, "Time", "Pink Floyd", "Best Of"), hit(2, "Time", "Pink Floyd", "The Dark Side Of The Moon", synced = null), hit(3, "Time", "Pink Floyd", "The Dark Side Of The Moon"))
        assertEquals(3L, (LyricsMatch.choose(hits, "Pink Floyd", "Time", "The Dark Side of the Moon", null) as LyricsChoice.Found).hit.id)
        assertEquals(1L, (LyricsMatch.choose(hits.take(2), "Pink Floyd", "Time", "Other", null) as LyricsChoice.Found).hit.id)
    }

    @Test
    fun plainLyricsAreKeptWhenThereIsNoSyncedOne() {
        val c = LyricsMatch.choose(listOf(hit(1, "Time", "Pink Floyd", synced = null, plain = "testo")), "Pink Floyd", "Time", null, null)
        assertEquals(TrackLyrics(text = "testo", source = 1), LyricsMatch.toLyrics(c))
    }

    @Test
    fun instrumentalIsSaidAsSuch() {
        val h = LrclibHit(1, "Speak To Me", "Pink Floyd", instrumental = true)
        assertEquals(TrackLyrics(instrumental = true, source = 1), LyricsMatch.toLyrics(LyricsMatch.choose(listOf(h), "Pink Floyd", "Speak To Me", null, null)))
    }

    @Test
    fun durationsAreParsed() {
        assertEquals(426, LyricsMatch.seconds("7:06"))
        assertEquals(3725, LyricsMatch.seconds("1:02:05"))
        assertNull(LyricsMatch.seconds(""))
        assertNull(LyricsMatch.seconds(null))
        assertNull(LyricsMatch.seconds("abc"))
    }
}

class LyricsRelaxedTest {
    private fun hit(id: Long, title: String, artist: String, duration: Double? = 200.0) =
        LrclibHit(id, title, artist, null, duration, plainLyrics = "le parole", syncedLyrics = "[00:01.00] le parole")

    @Test
    fun theTitleLosesWhatAPressingAdds() {
        assertEquals("the young prince princess", LyricsMatch.cleanTitle("Part 5: The Young Prince & Princess").let { LyricsMatch.cleanTitle("The Young Prince & Princess") })
        assertEquals("lady of the lake", LyricsMatch.cleanTitle("Lady Of The Lake (Live)"))
        assertEquals("positivo", LyricsMatch.cleanTitle("Positivo / Negativo"))
        assertEquals("compenetrazione", LyricsMatch.cleanTitle("Compenetrazione - Live"))
        assertEquals("blue brains", LyricsMatch.cleanTitle("1. Blue Brains"))
        assertEquals("young prince", LyricsMatch.cleanTitle("Part 5: Young Prince"))
    }

    @Test
    fun artistsAreWrittenInOtherWaysToo() {
        assertEquals(listOf("The Doors", "Doors"), LyricsMatch.artistVariants("The Doors"))
        assertEquals(listOf("Gabriel, Peter", "Peter Gabriel"), LyricsMatch.artistVariants("Gabriel, Peter"))
        assertEquals(listOf("Simon & Garfunkel", "Simon"), LyricsMatch.artistVariants("Simon & Garfunkel"))
        assertEquals(listOf("Mina"), LyricsMatch.artistVariants("Mina (2)"))
    }

    @Test
    fun aRelaxedTitleIsFoundButMarkedAsNotSure() {
        val (choice, relaxed) = LyricsMatch.chooseRelaxed(listOf(hit(1, "Lady Of The Lake", "Rick Wakeman")), "Rick Wakeman", "Lady Of The Lake - Live Version", null, null)
        assertTrue(choice is LyricsChoice.Found)
        assertTrue(relaxed)
    }

    @Test
    fun aStrictTitleIsNotMarked() {
        val (choice, relaxed) = LyricsMatch.chooseRelaxed(listOf(hit(1, "Time", "Pink Floyd")), "Pink Floyd", "Time", null, null)
        assertTrue(choice is LyricsChoice.Found)
        assertEquals(false, relaxed)
    }

    @Test
    fun anotherSongStaysNothing() {
        assertEquals(LyricsChoice.None, LyricsMatch.chooseRelaxed(listOf(hit(1, "Lady Of The Night", "Rick Wakeman")), "Rick Wakeman", "Lady Of The Lake", null, null).first)
    }
}

class LyricsPartsTest {
    private fun hit(title: String) = LrclibHit(1, title, "Mike Oldfield", null, 200.0, plainLyrics = "le parole", syncedLyrics = "[00:01.00] le parole")

    @Test
    fun theParts_OfAWork_AreNotTheSameSong() {
        assertEquals(LyricsChoice.None, LyricsMatch.choose(listOf(hit("Incantations")), "Mike Oldfield", "Incantations (Part Two)", null, null))
        assertEquals(LyricsChoice.None, LyricsMatch.chooseRelaxed(listOf(hit("Incantations")), "Mike Oldfield", "Incantations (Part Two)", null, null).first)
        assertTrue(LyricsMatch.choose(listOf(hit("Incantations (Part Two)")), "Mike Oldfield", "Incantations (Part Two)", null, null) is LyricsChoice.Found)
    }

    @Test
    fun otherNotesStillGoAway() {
        assertEquals(LyricsMatch.normalize("Time"), LyricsMatch.normalize("Time (2011 Remaster)"))
        assertEquals(LyricsMatch.normalize("Time"), LyricsMatch.normalize("Time (Live)"))
        assertTrue(LyricsMatch.normalize("Time (Part 1)") != LyricsMatch.normalize("Time"))
        assertTrue(LyricsMatch.normalize("Capolinea (I)") != LyricsMatch.normalize("Capolinea (II)"))
    }
}

