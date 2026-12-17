package com.ilsecondodasinistra.discography.core.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainReleaseCreditsTest {
    private fun track(position: String, title: String, vararg credits: CreditDto) = TrackDto(position, "track", title, credits = credits.toList())

    private fun record(vararg tracks: TrackDto, credits: List<CreditDto> = emptyList()) = RecordDto(
        instanceKey = "1", releaseId = 1, title = "Dondestan (Revisited)", artistsDisplay = "Robert Wyatt", formatDisplay = "LP",
        tracklist = tracks.toList(), credits = credits, catalogNumber = "", labelDisplay = "", folder = "", dateAdded = "",
    )

    private val titles = listOf("CP Jeebies", "N.I.O.", "Dondestan", "Sight Of The Wind", "Shrinkrap")
    private val wyatt = 10L
    private val benge = 11L

    /** The reissue: positions A1…B1, the writing credits only where MusicBrainz knew them (not on A4). */
    private fun reissue(vararg own: Pair<Int, CreditDto>, credits: List<CreditDto> = emptyList()) = record(
        *titles.mapIndexed { i, t -> track(if (i < 4) "A${i + 1}" else "B1", t, *own.filter { it.first == i }.map { it.second }.toTypedArray()) }.toTypedArray(),
        credits = credits,
    )

    /** The original: positions 1…5, who did what listed on the release with the tracks it covers. */
    private val mainTracks = titles.mapIndexed { i, t -> track("${i + 1}", t) }
    private val mainCredits = listOf(
        CreditDto(wyatt, "Robert Wyatt", null, "Music By", "1 to 4"),
        CreditDto(benge, "Alfreda Benge", null, "Lyrics By", "1 to 2"),
        CreditDto(12, "Matt Kemp", null, "Engineer, Mixed By"),
    )

    private fun merge(record: RecordDto) = MainReleaseCredits.merge(record, mainCredits, mainTracks)

    private fun names(t: TrackDto) = t.credits.map { it.name to it.role }

    @Test
    fun aTrackWithoutCreditsGetsWhatTheOriginalSaysForItAndIsFlagged() {
        val result = merge(reissue())
        val a4 = result.record.tracklist[3]
        assertEquals(listOf("Robert Wyatt" to "Music By"), names(a4))
        assertTrue(a4.credits.all { it.main && !it.mb })
        assertEquals(listOf("Robert Wyatt" to "Music By", "Alfreda Benge" to "Lyrics By"), names(result.record.tracklist[1]))
        // Not covered by "1 to 4" / "1 to 2".
        assertTrue(result.record.tracklist[4].credits.isEmpty())
    }

    @Test
    fun aTrackThatAlreadyHasAWritingCreditGetsNoOtherWritingCredit() {
        // MusicBrainz says Wyatt wrote A1; the original says Benge wrote the words of tracks 1–2: two lyricists for one song.
        val own = CreditDto(wyatt, "Robert Wyatt", null, "Composed By", mb = true)
        val result = merge(reissue(0 to own))
        assertEquals(listOf("Robert Wyatt" to "Composed By"), names(result.record.tracklist[0]))
        // The next track has none: it takes both.
        assertEquals(2, result.record.tracklist[1].credits.size)
    }

    @Test
    fun creditsWithoutTracksGoToTheRecordOnceSplitByRoleAndOnlyWhenTheKindIsMissing() {
        val result = merge(reissue())
        assertEquals(listOf("Engineer", "Mixed By"), result.record.credits.map { it.role })
        assertTrue(result.record.credits.all { it.name == "Matt Kemp" && it.main && it.tracks == null })
        // The pressing already credits him as an engineer (by name, even with another id): mixing is the same kind, nothing is added.
        val known = merge(reissue(credits = listOf(CreditDto(999, "Matt Kemp", null, "Engineer"))))
        assertEquals(listOf("Engineer"), known.record.credits.map { it.role })
        assertTrue(known.record.credits.none { it.main })
    }

    @Test
    fun aPersonWhoAlreadyHasThatKindOnATrackIsNotAddedAgain() {
        val own = CreditDto(wyatt, "Robert Wyatt", null, "Guitar", "A1–A2")
        val withGuitarOnTracks = MainReleaseCredits.merge(
            reissue(credits = listOf(own)),
            listOf(CreditDto(wyatt, "Robert Wyatt", null, "Bass Guitar", "1 to 2"), CreditDto(wyatt, "Robert Wyatt", null, "Organ", "3")),
            mainTracks,
        )
        // Performance on A1–A2 is there already; on A3 it is not.
        assertTrue(withGuitarOnTracks.record.tracklist[0].credits.isEmpty())
        assertEquals(listOf("Robert Wyatt" to "Organ"), names(withGuitarOnTracks.record.tracklist[2]))
    }

    @Test
    fun anotherEditionIsLeftAlone() {
        val other = record(track("A1", "Something else"), track("A2", "Another thing"), track("A3", "Nothing alike"))
        val result = merge(other)
        assertEquals(0, result.added)
        assertEquals(other, result.record)
    }

    @Test
    fun mergingTwiceAddsNothing() {
        val once = merge(reissue()).record
        val twice = merge(once)
        assertEquals(0, twice.added)
        assertEquals(once, twice.record)
    }

    @Test
    fun trackLevelCreditsOfTheOriginalAreUsedToo() {
        val withTrackCredit = mainTracks.toMutableList().also { it[3] = track("4", titles[3], CreditDto(13, "Hugh Hopper", null, "Bass")) }
        val result = MainReleaseCredits.merge(reissue(), emptyList(), withTrackCredit)
        assertEquals(listOf("Hugh Hopper" to "Bass"), names(result.record.tracklist[3]))
        assertFalse(result.record.tracklist[3].credits.any { it.mb })
    }

    @Test
    fun recordsSavedBeforeTheFlagStillDecode() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val credit = json.decodeFromString<CreditDto>("""{"artistId":1,"name":"A","role":"Guitar"}""")
        assertFalse(credit.main)
    }

    @Test
    fun aResequencedEditionIsMatchedByTitleNotByOrderAndTheArticleIsIgnored() {
        // The original runs in another order and writes "The Sight Of The Wind".
        val original = listOf("Costa", "The Sight Of The Wind", "Catholic Architecture", "Worship", "Shrinkrap", "CP Jeebies").mapIndexed { i, t -> track("${i + 1}", t) }
        val reissue = record(
            track("A1", "CP Jeebies"), track("A2", "Sight Of The Wind"), track("A3", "Shrinkrap"),
            track("B1", "Catholic Architecture"), track("B2", "Worship"), track("B3", "Costa (Memories)"),
        )
        val result = MainReleaseCredits.merge(reissue, listOf(CreditDto(wyatt, "Robert Wyatt", null, "Music By", "2")), original)
        assertEquals(listOf("Robert Wyatt" to "Music By"), names(result.record.tracklist[1]))
        assertEquals(1, result.added)
    }

    @Test
    fun theOrderIsNeverUsedToGuessASong() {
        // Same number of tracks, none with the same title: positions don't match either, so nothing is guessed.
        val original = listOf("One", "Two", "Three", "Four").mapIndexed { i, t -> track("${i + 1}", t) }
        val other = record(track("A1", "Uno"), track("A2", "Due"), track("A3", "Tre"), track("A4", "Quattro"))
        assertEquals(0, MainReleaseCredits.merge(other, listOf(CreditDto(wyatt, "Robert Wyatt", null, "Music By", "1")), original).added)
    }
}
