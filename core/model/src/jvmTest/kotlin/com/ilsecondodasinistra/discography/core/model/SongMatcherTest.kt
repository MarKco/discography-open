package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongMatcherTest {
    private fun record(key: String, title: String, artist: String, vararg tracks: String) = RecordSummary(
        key = key, releaseId = key.hashCode().toLong(), title = title, artist = artist, year = 1991, originalYear = null, label = "", catalogNumber = "",
        formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(),
        styles = emptyList(), dateAdded = "2020-01-01", cover = null, searchText = "", trackTitles = tracks.toList(),
    )

    private val treni = record("treni", "I Treni A Vapore", "Fiorella Mannoia", "Inevitabilmente", "Sull'orlo", "Quello che le donne non dicono")
    private val live = record("live", "Concerti", "Fiorella Mannoia", "Inevitabilmente")
    private val other = record("other", "Altro", "Mina", "Inevitabilmente")

    @Test
    fun theServiceTitleWithAnExtraNoteStillFindsTheTrack() {
        val found = SongMatcher.find("Inevitabilmente (Lettera dal carcere)", "Fiorella Mannoia", "I Treni a Vapore", listOf(treni))
        assertEquals(1, found.size)
        assertEquals("Inevitabilmente", found[0].trackTitle)
        assertTrue(found[0].exactTitle)
        assertTrue(found[0].sameAlbum)
    }

    @Test
    fun theArtistMustAgreeSoAHomonymousSongOfAnotherArtistIsLeftOut() {
        val found = SongMatcher.find("Inevitabilmente", "Fiorella Mannoia", null, listOf(other, treni, live))
        // Mina's record has a track of that name: found, but only as a weak match, and the decision ignores it while the artist agrees elsewhere.
        assertEquals(listOf("other"), found.filter { !it.artistAgrees }.map { it.record.key })
        val decision = SongMatcher.decide(found) as SongDecision.Choose
        assertEquals(setOf("treni", "live"), decision.matches.map { it.record.key }.toSet())
    }

    @Test
    fun theRecordOnScreenWinsWhenTheChoiceWouldBeAsked() {
        val found = SongMatcher.find("Inevitabilmente", "Fiorella Mannoia", null, listOf(treni, live))
        assertTrue(SongMatcher.decide(found) is SongDecision.Choose)
        val onLive = SongMatcher.decide(found, live.releaseId) as SongDecision.Single
        assertEquals("live", onLive.match.record.key)
        // A record that does not hold the song changes nothing.
        assertTrue(SongMatcher.decide(found, other.releaseId) is SongDecision.Choose)
    }

    @Test
    fun theRecordOnScreenAlsoSettlesAWeakMatch() {
        val found = SongMatcher.find("Inevitabilmente", "Fiorella Mannoia", null, listOf(other))
        assertTrue(SongMatcher.decide(found) is SongDecision.Choose)
        assertEquals("other", (SongMatcher.decide(found, other.releaseId) as SongDecision.Single).match.record.key)
    }

    @Test
    fun theRecordNamedAsTheAlbumComesFirst() {
        val found = SongMatcher.find("Inevitabilmente", "Fiorella Mannoia", "I Treni a Vapore", listOf(live, treni))
        assertEquals(listOf("treni", "live"), found.map { it.record.key })
    }

    @Test
    fun accentsApostrophesAndCaseAreIgnored() {
        assertEquals(1, SongMatcher.find("SULL’ORLO", "fiorella mannoia", null, listOf(treni)).size)
        assertEquals(1, SongMatcher.find("Quello Che Le Donne Non Dicono", "Fiorella Mannoia", null, listOf(treni)).size)
    }

    @Test
    fun aSubtitleOrMedleyOnlyMatchesLoosely() {
        val record = record("r", "R", "Mina", "Città vuota")
        val found = SongMatcher.find("Città vuota - Live", "Mina", null, listOf(record))
        assertEquals(1, found.size)
        assertEquals(false, found[0].exactTitle)
    }

    @Test
    fun aFeaturedArtistOrABandWithTheOtherNameStillMatches() {
        val duet = record("d", "D", "Fiorella Mannoia", "Duetto")
        assertEquals(1, SongMatcher.find("Duetto", "Fiorella Mannoia & Ligabue", null, listOf(duet)).size)
        val band = record("b", "B", "Pink Floyd", "Time")
        assertEquals(1, SongMatcher.find("Time", "The Pink Floyd", null, listOf(band)).size)
    }

    @Test
    fun aSoundtrackCreditedToItsCastMatchesByAlbumWhenTheArtistDiffers() {
        val ost = record("ost", "La La Land (Original Motion Picture Soundtrack)", "Justin Hurwitz", "Another Day Of Sun", "City Of Stars")
        val found = SongMatcher.find("Another Day of Sun", "La La Land Cast", "La La Land (Original Motion Picture Soundtrack)", listOf(ost))
        assertEquals(1, found.size)
        assertTrue(SongMatcher.decide(found) is SongDecision.Single)
        // Another album and another artist: only the title is the same, so it is a weak match.
        assertEquals(false, SongMatcher.find("Another Day of Sun", "La La Land Cast", "Un altro album", listOf(ost)).single().artistAgrees)
    }

    @Test
    fun aCompilationMatchesOnlyWhenTheAlbumIsTheSame() {
        val various = record("v", "Sanremo 1991", "Various", "Inevitabilmente")
        assertTrue(SongMatcher.find("Inevitabilmente", "Fiorella Mannoia", "Sanremo 1991", listOf(various)).isNotEmpty())
        assertEquals(false, SongMatcher.find("Inevitabilmente", "Fiorella Mannoia", "Un altro", listOf(various)).single().artistAgrees)
    }

    @Test
    fun nothingMatchesAnEmptyOrUnreadableTitle() {
        assertTrue(SongMatcher.find("(Live)", "Mina", null, listOf(treni)).isEmpty())
        assertTrue(SongMatcher.find(".orFail()!", "Mina", null, listOf(treni)).isEmpty())
    }

    @Test
    fun trackOfFindsThePositionInTheRecordsOwnList() {
        val tracks = listOf(
            Track("A", TrackType.Heading, "Lato A", null, emptyList(), emptyList()),
            Track("A1", TrackType.Track, "Inevitabilmente", "4:10", emptyList(), emptyList()),
            Track("A2", TrackType.Track, "Sull'orlo", "3:50", emptyList(), emptyList()),
        )
        assertEquals("A2", SongMatcher.trackOf("Sull’orlo", tracks)?.position)
        assertEquals("A1", SongMatcher.trackOf("Inevitabilmente (Lettera dal carcere)", tracks)?.position)
        assertNull(SongMatcher.trackOf("Lato A", tracks))
    }

    private fun decide(album: String?, vararg records: RecordSummary) =
        SongMatcher.decide(SongMatcher.find("Inevitabilmente", "Fiorella Mannoia", album, records.toList()))

    @Test
    fun noMatchIsNotInTheCollection() {
        assertEquals(SongDecision.NotInCollection, SongMatcher.decide(SongMatcher.find("Altra canzone", "Mina", null, listOf(treni))))
    }

    @Test
    fun aTitleAloneIsAskedAboutNeverStartedByItself() {
        val decision = decide(null, other) as SongDecision.Choose
        assertEquals(listOf("other"), decision.matches.map { it.record.key })
    }

    @Test
    fun aVeryShortTitleAloneIsNotWorthAsking() {
        val intro = record("i", "I", "Mina", "Sì")
        assertTrue(SongMatcher.find("Sì", "Fiorella Mannoia", null, listOf(intro)).isEmpty())
    }

    @Test
    fun aLooseTitleAloneIsNotAskedAbout() {
        val r = record("r", "R", "Mina", "Città vuota - Live")
        assertTrue(SongMatcher.find("Città vuota", "Fiorella Mannoia", null, listOf(r)).isEmpty())
    }

    @Test
    fun oneReleaseIsChosenEvenWithSeveralCopies() {
        val copy = treni.copy(key = "treni-2")
        val decision = decide("I Treni a Vapore", treni, copy) as SongDecision.Single
        assertEquals("treni", decision.match.record.key)
    }

    @Test
    fun theOnlyRecordWithTheNamedAlbumWinsOverALiveRecord() {
        val decision = decide("I Treni a Vapore", live, treni) as SongDecision.Single
        assertEquals("treni", decision.match.record.key)
    }

    @Test
    fun twoEquallyLikelyReleasesAreAskedAbout() {
        val decision = decide(null, live, treni)
        assertTrue(decision is SongDecision.Choose)
        assertEquals(setOf("live", "treni"), (decision as SongDecision.Choose).matches.map { it.record.key }.toSet())
    }

    @Test
    fun anExactTitleBeatsALooseOneWhenNoAlbumIsNamed() {
        val loose = record("loose", "Dal vivo", "Fiorella Mannoia", "Inevitabilmente - Live")
        val decision = decide(null, loose, treni.copy(trackTitles = listOf("Inevitabilmente"))) as SongDecision.Single
        assertEquals("treni", decision.match.record.key)
    }

    @Test
    fun aTrailingPartNumberOrALeadingTrackNumberDoesNotHideTheSong() {
        val pf = record("pf", "Wish You Were Here", "Pink Floyd", "Shine On You Crazy Diamond, Pt. 1-5", "05. Welcome To The Machine")
        assertEquals(1, SongMatcher.find("Shine On You Crazy Diamond (Parts I-V)", "Pink Floyd", null, listOf(pf)).size)
        assertEquals(1, SongMatcher.find("Welcome To The Machine", "Pink Floyd", null, listOf(pf)).size)
    }

    @Test
    fun eachSideOfAMedleyFindsTheRecord() {
        val ost = record("m", "La La Land", "Justin Hurwitz", "Summer Montage / Madeline", "Epilogue / The End")
        assertEquals(1, SongMatcher.find("Summer Montage", "Justin Hurwitz", null, listOf(ost)).size)
        assertEquals(1, SongMatcher.find("Madeline", "Justin Hurwitz", null, listOf(ost)).size)
        assertEquals(1, SongMatcher.find("The End", "Justin Hurwitz", null, listOf(ost)).size)
    }

    @Test
    fun shortPartsAreNotEnoughToMatch() {
        val r = record("s", "S", "Mina", "Io / Tu")
        assertTrue(SongMatcher.find("Io", "Mina", null, listOf(r)).isEmpty())
    }
}
