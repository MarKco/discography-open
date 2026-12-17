package com.ilsecondodasinistra.discography.core.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SleeveCreditsMergeTest {
    private fun record(credits: List<CreditDto> = emptyList()) = RecordDto(
        instanceKey = "1", releaseId = 5, title = "Vol. 3", artistsDisplay = "Brunori Sas", formatDisplay = "LP",
        tracklist = listOf(TrackDto("A1", "track", "Arrivederci Tristezza"), TrackDto("A2", "track", "Mambo Reazionario"), TrackDto("B1", "track", "Maddalena E Madonna")),
        credits = credits, catalogNumber = "", labelDisplay = "", folder = "", dateAdded = "",
    )

    private val override = SleeveCredits(
        5, "booklet",
        listOf(
            SleeveCreditEntry("Stefano Amato", "Cello", "A1, B1"),
            SleeveCreditEntry("Stefano Amato", "Mandolin", "A2"),
            SleeveCreditEntry("Giovanni Versari", "Mastered By"),
        ),
    )

    @Test
    fun aCreditWithTracksLandsOnThoseTracksAndOneWithoutOnTheRecord() {
        val result = SleeveCreditsMerge.apply(record(), override, emptyMap())
        val tracks = result.record.tracklist
        assertEquals(listOf("Cello"), tracks[0].credits.map { it.role })
        assertEquals(listOf("Mandolin"), tracks[1].credits.map { it.role })
        assertEquals(listOf("Cello"), tracks[2].credits.map { it.role })
        assertEquals(listOf("Giovanni Versari" to "Mastered By"), result.record.credits.map { it.name to it.role })
        assertTrue((tracks.flatMap { it.credits } + result.record.credits).all { it.main })
    }

    @Test
    fun theIdIsTheCatalogsWhenTheNameIsKnownElseAStableSyntheticOne() {
        val known = SleeveCreditsMerge.apply(record(), override, mapOf(CreditMerge.normalize("Stefano Amato") to 77L)).record
        assertEquals(77L, known.tracklist[0].credits.single().artistId)
        val a = SleeveCreditsMerge.apply(record(), override, emptyMap()).record.credits.single().artistId
        val b = SleeveCreditsMerge.apply(record(), override, emptyMap()).record.credits.single().artistId
        assertEquals(a, b)
        assertTrue(a >= MusicBrainzCredits.SYNTHETIC_BASE)
    }

    @Test
    fun whatThePressingAlreadySaysWinsAndApplyingTwiceAddsNothing() {
        val own = record(credits = listOf(CreditDto(9, "Giovanni Versari", null, "Mastered By")))
        val first = SleeveCreditsMerge.apply(own, override, emptyMap())
        assertEquals(1, first.record.credits.size)
        assertEquals(3, first.added)
        assertEquals(0, SleeveCreditsMerge.apply(first.record, override, emptyMap()).added)
    }

    @Test
    fun aCreditThePressingAlreadyKnowsOnlyAsMusicDoesNotBlockTheLyricistsOnTheSleeve() {
        // Discogs knows "Music By" for the whole record; the sleeve names who wrote the words of two songs. Another source would have been refused (one writer per song).
        val own = record(credits = listOf(CreditDto(9, "Manolo Diaz", null, "Music By")))
        val lyrics = SleeveCredits(5, "sleeve", listOf(SleeveCreditEntry("León Felipe", "Lyrics By", "A1, B1")))
        val result = SleeveCreditsMerge.apply(own, lyrics, emptyMap())
        assertEquals(listOf("A1", "B1"), result.record.tracklist.filter { t -> t.credits.any { it.name == "León Felipe" } }.map { it.position })
    }

    @Test
    fun removalsTakeOutOnlyEarlierHandMadeCreditsOfTheRecordAndTheNewReadingWins() {
        val earlier = listOf(
            CreditDto(1, "Feiez", null, "Tenor Saxophone", main = true),
            CreditDto(2, "Fabio Treves", null, "Harmonica", main = true),
            CreditDto(3, "Feiez", null, "Tenor Saxophone"), // Discogs' own: stays
        )
        val reading = SleeveCredits(
            5, "sleeve",
            listOf(SleeveCreditEntry("Fabio Treves", "Harmonica", "A1, B1"), SleeveCreditEntry("Paolo Panigada", "Tenor Saxophone", "A2")),
            remove = listOf(SleeveCreditEntry("Feiez", "Tenor Saxophone"), SleeveCreditEntry("Fabio Treves", "Harmonica")),
        )
        val first = SleeveCreditsMerge.apply(record(credits = earlier), reading, emptyMap())
        assertEquals(listOf(3L), first.record.credits.map { it.artistId })
        assertEquals(listOf("Fabio Treves"), first.record.tracklist[0].credits.map { it.name })
        assertEquals(listOf("Paolo Panigada"), first.record.tracklist[1].credits.map { it.name })
        // The harmonica now on tracks is not removed again by the same file: nothing changes the second time.
        val second = SleeveCreditsMerge.apply(first.record, reading, emptyMap())
        assertEquals(0, second.added)
        assertEquals(first.record, second.record)
    }

    @Test
    fun aPersonWhoAlreadyPlaysSomethingStillGetsTheOtherInstrumentsTheSleeveNames() {
        val own = record(credits = listOf(CreditDto(9, "Luca Bonaffini", null, "Backing Vocals")))
        val reading = SleeveCredits(5, "sleeve", listOf(SleeveCreditEntry("Luca Bonaffini", "Harmonica", "A2"), SleeveCreditEntry("Luca Bonaffini", "Backing Vocals")))
        val result = SleeveCreditsMerge.apply(own, reading, emptyMap())
        assertEquals(listOf("Harmonica"), result.record.tracklist[1].credits.map { it.role })
        // The very same credit the pressing already has is not added again.
        assertEquals(listOf("Backing Vocals"), result.record.credits.map { it.role })
    }
}
