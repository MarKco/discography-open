package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LastfmTest {
    private var next = 1L
    private fun record(title: String, artist: String, vararg tracks: String, live: LiveState = LiveState.None) = RecordSummary(
        key = "k${next}", releaseId = next++, title = title, artist = artist, year = 1991, originalYear = null, label = "", catalogNumber = "",
        formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(),
        styles = emptyList(), dateAdded = "2020-01-01", cover = null, searchText = "", trackTitles = tracks.toList(), live = live,
    )

    private fun scrobbles(artist: String, album: String, start: Long, gap: Long, vararg tracks: String) =
        tracks.mapIndexed { i, t -> Scrobble(start + i * gap, artist, album, t) }

    // --- names ---

    @Test
    fun spacesHyphensAndApostrophesDoNotTellAlbumsApart() {
        val matcher = LastfmMatcher(listOf(record("Deloused In The Comatorium", "The Mars Volta"), record("Lifes Rich Pageant", "R.E.M.")))
        assertEquals("Deloused In The Comatorium", matcher.album("The Mars Volta", "De-Loused in the Comatorium")?.title)
        assertEquals("Lifes Rich Pageant", matcher.album("R.E.M.", "Life's Rich Pageant - Deluxe Edition")?.title)
    }

    @Test
    fun aLeadingYearAndTheEditionYearAreIgnored() {
        val matcher = LastfmMatcher(listOf(record("Electro Shock Blues", "Eels"), record("Eye In The Sky", "The Alan Parsons Project")))
        assertEquals("Electro Shock Blues", matcher.album("Eels", "1998 - Electro-Shock Blues")?.title)
        assertEquals("Eye In The Sky", matcher.album("The Alan Parsons Project", "1982 - EYE IN THE SKY (2017 35th Anniversary Edition)")?.title)
    }

    @Test
    fun numbersInsideATitleTellVolumesApart() {
        val matcher = LastfmMatcher(listOf(record("You Can't Do That On Stage Anymore, Vol. 2", "Frank Zappa")))
        assertNull(matcher.album("Frank Zappa", "You Can't Do That On Stage Anymore, Vol. 4"))
        assertEquals("You Can't Do That On Stage Anymore, Vol. 2", matcher.album("Frank Zappa", "You Can't Do That On Stage Anymore, Vol. 2")?.title)
    }

    @Test
    fun aTrailingLiveIsDroppedOnlyForALiveRecord() {
        val studio = record("Il Padrone Della Festa", "Fabi Silvestri Gazzè")
        val live = record("Il Padrone Della Festa", "Fabi Silvestri Gazzè", live = LiveState.Live)
        assertEquals(live.releaseId, LastfmMatcher(listOf(studio.copy(title = "Altro"), live)).album("Fabi Silvestri Gazzè", "Il Padrone Della Festa - Live")?.releaseId)
        assertNull(LastfmMatcher(listOf(studio)).album("Fabi Silvestri Gazzè", "Il Padrone Della Festa - Live"))
    }

    @Test
    fun theArtistMustAgree() {
        val matcher = LastfmMatcher(listOf(record("Greatest Hits", "Queen")))
        assertNull(matcher.album("ABBA", "Greatest Hits"))
        assertEquals("Greatest Hits", matcher.album("Queen", "Greatest Hits")?.title)
    }

    @Test
    fun greatestHitsIIIsNotGreatestHits() {
        val matcher = LastfmMatcher(listOf(record("Greatest Hits", "Queen", "Bohemian Rhapsody", "Under Pressure")))
        assertNull(matcher.album("Queen", "Greatest Hits II (2011 Remaster)", listOf("Radio Ga Ga")))
    }

    // --- tracks ---

    @Test
    fun theTracksDecideWhenTheNamesDiffer() {
        val owned = record("David Byrne's American Utopia On Broadway", "David Byrne", "I Zimbra", "Lazy", "Everybody's Coming To My House", "Once In A Lifetime")
        val matcher = LastfmMatcher(listOf(owned))
        val played = listOf("I Zimbra", "Lazy", "Once in a Lifetime")
        assertEquals(owned.releaseId, matcher.album("David Byrne", "American Utopia on Broadway (Original Cast Recording)", played)?.releaseId)
    }

    @Test
    fun aFewTracksInCommonAreNotEnough() {
        val owned = record("Hits", "Genesis", "Mama", "Land Of Confusion", "Invisible Touch", "Follow You Follow Me", "Turn It On Again")
        assertNull(LastfmMatcher(listOf(owned)).album("Genesis", "Another Album", listOf("Mama", "Other One", "Other Two", "Other Three")))
    }

    @Test
    fun aTrackWithoutAlbumFindsItsRecordOnlyWhenOneRecordHasIt() {
        val a = record("Lateralus", "Tool", "Schism", "Lateralus")
        val b = record("Salival", "Tool", "Schism")
        assertEquals(a.releaseId, LastfmMatcher(listOf(a)).track("Tool", "Lateralus")?.releaseId)
        assertNull(LastfmMatcher(listOf(a, b)).track("Tool", "Schism"))
        assertNull(LastfmMatcher(listOf(a)).track("Radiohead", "Lateralus"))
    }

    // --- sessions ---

    @Test
    fun playsOfTheSameAlbumCloseInTimeAreOneSession() {
        val owned = record("Lateralus", "Tool", "Schism", "Parabola", "Lateralus")
        val plays = scrobbles("Tool", "Lateralus", 1_000, 240, "Schism", "Parabola", "Lateralus")
        val sessions = LastfmSessions.build(plays, LastfmMatcher(listOf(owned)))
        assertEquals(1, sessions.size)
        assertEquals(owned.releaseId, sessions[0].releaseId)
        assertEquals(3, sessions[0].tracks.size)
        assertEquals(1_000L, sessions[0].startedAt)
    }

    @Test
    fun aLongPauseStartsAnotherSession() {
        val plays = scrobbles("Tool", "Lateralus", 0, 4 * 3600, "Schism", "Parabola")
        assertEquals(2, LastfmSessions.build(plays, LastfmMatcher(emptyList())).size)
    }

    @Test
    fun interleavedAlbumsKeepTheirOwnSessions() {
        val plays = listOf(
            Scrobble(0, "A", "One", "x1"), Scrobble(60, "B", "Two", "y1"), Scrobble(120, "A", "One", "x2"), Scrobble(180, "B", "Two", "y2"),
        )
        val sessions = LastfmSessions.build(plays, LastfmMatcher(emptyList()))
        assertEquals(2, sessions.size)
        assertTrue(sessions.all { it.releaseId == null && it.tracks.size == 2 })
    }

    @Test
    fun anAlbumNotOwnedIsKeptByItsName() {
        val sessions = LastfmSessions.build(scrobbles("Max Richter", "Sleep", 0, 600, "Dream 3", "Path 5"), LastfmMatcher(emptyList()))
        assertEquals(1, sessions.size)
        assertNull(sessions[0].releaseId)
        assertEquals("Max Richter", sessions[0].artist)
        assertEquals("Sleep", sessions[0].album)
    }

    @Test
    fun aPlayWithoutAlbumIsAnAlbumListenOnlyWhenTheTrackIsOwned() {
        val owned = record("Lateralus", "Tool", "Schism", "Lateralus")
        val plays = listOf(Scrobble(0, "Tool", "", "Schism"), Scrobble(60, "Tool", "", "Lateralus"), Scrobble(120, "Nobody", "", "Nothing"))
        val sessions = LastfmSessions.build(plays, LastfmMatcher(listOf(owned)))
        val albums = sessions.filter { it.hasAlbum }
        assertEquals(1, albums.size)
        assertEquals(2, albums[0].tracks.size)
        // The unknown song still happened: it is kept as listening time, with no album.
        assertEquals(1, sessions.count { !it.hasAlbum })
    }

    @Test
    fun seenTracksAreTheDifferentOnesEverPlayedOfAnAlbum() {
        val plays = scrobbles("A", "One", 0, 60, "a", "b") + scrobbles("A", "One", 100_000, 60, "b", "c")
        val sessions = LastfmSessions.build(plays, LastfmMatcher(emptyList()))
        assertEquals(mapOf("a:a|one" to 3), LastfmSessions.seenTracks(sessions))
    }

    // --- weight ---

    private val tracklist = listOf(OwnedTrack("One", 600), OwnedTrack("Two", 120), OwnedTrack("Three", 120), OwnedTrack("Four", 360))

    @Test
    fun anOwnedRecordUsesTimeNotTheNumberOfTracks() {
        // One long track is more than half of the record.
        assertEquals(1f, StreamWeight.owned(setOf("one"), tracklist).weight)
        // Three short ones are less than half of it, but more than one track.
        assertEquals(0.5f, StreamWeight.owned(setOf("two", "three"), tracklist).weight)
        assertEquals(0f, StreamWeight.owned(setOf("two"), tracklist).weight)
        assertEquals(0f, StreamWeight.owned(setOf("nothing here"), tracklist).weight)
    }

    @Test
    fun anOwnedRecordWithoutTimesFallsBackToTheNumberOfTracks() {
        val bare = listOf("A", "B", "C", "D").map { OwnedTrack(it, null) }
        assertEquals(1f, StreamWeight.owned(setOf("a", "b"), bare).weight)
        assertEquals(0f, StreamWeight.owned(setOf("a"), bare).weight)
    }

    @Test
    fun missingTimesTakeTheAverageOfTheKnownOnes() {
        val mixed = listOf(OwnedTrack("A", 300), OwnedTrack("B", null), OwnedTrack("C", 300), OwnedTrack("D", null))
        assertEquals(1f, StreamWeight.owned(setOf("a", "b"), mixed).weight)
    }

    @Test
    fun anAlbumWithAKnownLengthIsListenedToWhenHalfOfItWasPlayed() {
        assertEquals(1f, StreamWeight.unowned(distinctPlayed = 2, seenTracks = 2, knownTracks = 3).weight)
        assertEquals(0f, StreamWeight.unowned(distinctPlayed = 2, seenTracks = 2, knownTracks = 10).weight)
        assertEquals(1f, StreamWeight.unowned(distinctPlayed = 5, seenTracks = 5, knownTracks = 10).weight)
        assertEquals(1f, StreamWeight.unowned(distinctPlayed = 1, seenTracks = 1, knownTracks = 1).weight)
        assertEquals(0f, StreamWeight.unowned(distinctPlayed = 1, seenTracks = 1, knownTracks = 9).weight)
    }

    @Test
    fun anAlbumOfUnknownLengthIsJudgedByWhatWasEverPlayed() {
        assertEquals(StreamVerdict(0f), StreamWeight.unowned(1, 1, null))
        // Less than half of the tracks ever played of it: certainly not listened to.
        assertEquals(StreamVerdict(0f), StreamWeight.unowned(2, 8, null))
        // Half or more of a long set of tracks: listened to.
        assertEquals(StreamVerdict(1f), StreamWeight.unowned(4, 7, null))
        // A short set of tracks may be a whole EP or two songs of a long album: a half, to be settled when the length is known.
        val ambiguous = StreamWeight.unowned(2, 3, null)
        assertEquals(0.5f, ambiguous.weight)
        assertTrue(ambiguous.needsInfo)
        assertFalse(StreamWeight.unowned(4, 7, null).needsInfo)
    }

    // --- review fixes ---

    @Test
    fun anEditionTailIsNotPartOfATrackTitle() {
        assertEquals("time", LastfmNames.trackKey("Time - 2011 Remaster"))
        assertEquals("take a pebble", LastfmNames.trackKey("Take A Pebble - 2012 Stereo Mix"))
        assertEquals("canzone delle domande consuete", LastfmNames.trackKey("Canzone Delle Domande Consuete - Remastered 2007"))
        assertEquals("cirrus minor", LastfmNames.trackKey("Cirrus Minor - 1996 Digital Remaster"))
        assertEquals("wealth", LastfmNames.trackKey("Wealth - 1997 Remastered Version"))
        // Words that are part of a title stay: nothing in the tail says "edition".
        assertEquals("lonely radio", LastfmNames.trackKey("Lonely Radio"))
        assertEquals("radio", LastfmNames.trackKey("Radio"))
        assertEquals("track 1999", LastfmNames.trackKey("Track 1999"))
        assertEquals("version", LastfmNames.trackKey("Version"))
        assertEquals(LastfmNames.trackKey("Sheep"), LastfmNames.trackKey("Sheep (2011 Remaster)"))
    }

    @Test
    fun aRemasteredTrackFindsItsPlaceInTheTracklist() {
        val animals = listOf(OwnedTrack("Pigs On The Wing (Part One)", 70), OwnedTrack("Dogs", 1_000), OwnedTrack("Pigs (Three Different Ones)", 700), OwnedTrack("Sheep", 600))
        val played = setOf(LastfmNames.trackKey("Dogs - 2011 Remaster"), LastfmNames.trackKey("Pigs - 2011 Remaster"))
        assertEquals(1f, StreamWeight.owned(played, animals).weight)
        val matcher = LastfmMatcher(listOf(record("Animals", "Pink Floyd", "Dogs", "Sheep")))
        assertEquals("Animals", matcher.track("Pink Floyd", "Dogs - 2011 Remaster")?.title)
    }

    @Test
    fun namesInAnotherScriptStayDifferent() {
        assertTrue(LastfmNames.albumName("友達がいました") != LastfmNames.albumName("日本語のアルバム"))
        assertEquals(LastfmNames.albumName("友達がいました"), LastfmNames.albumName("友達がいました"))
        assertTrue(LastfmNames.artistKey("飛鶴").isNotEmpty())
        // Latin names are as before.
        assertEquals("tool", LastfmNames.artistKey("The Tool"))
        val plays = scrobbles("飛鶴", "一", 0, 60, "a1", "a2") + scrobbles("飛鶴", "二", 10_000, 60, "b1", "b2")
        assertEquals(2, LastfmSessions.build(plays, LastfmMatcher(emptyList())).size)
    }

    @Test
    fun aCompilationIsNotARecordJustBecauseItSharesSomeSongs() {
        val owned = record("Invisible Touch", "Genesis", "Mama", "Land Of Confusion", "Invisible Touch", "Tonight Tonight Tonight")
        val matcher = LastfmMatcher(listOf(owned))
        val played = listOf("Mama", "Land Of Confusion", "Invisible Touch")
        assertNull(matcher.album("Genesis", "Hits", played))
        // The same songs under a name that shares a word with the record are its tracks.
        assertEquals(owned.releaseId, matcher.album("Genesis", "Invisible Touch (Deluxe Edition 2007)", played)?.releaseId)
        assertEquals(owned.releaseId, matcher.album("Genesis", "Touch - Remastered", played)?.releaseId)
    }

    @Test
    fun aLongTrackDoesNotEndTheSession() {
        // 40 minutes between two plays (a long track in between) is still the same sitting; two hours is not.
        val plays = scrobbles("Max Richter", "Sleep", 0, 2_400, "Dream 3", "Path 5", "Space 6") + scrobbles("Max Richter", "Sleep", 3 * 3600 + 20_000, 60, "Dream 3", "Path 5")
        val sessions = LastfmSessions.build(plays, LastfmMatcher(emptyList()))
        assertEquals(2, sessions.size)
        assertEquals(3, sessions.first().tracks.size)
    }
}
