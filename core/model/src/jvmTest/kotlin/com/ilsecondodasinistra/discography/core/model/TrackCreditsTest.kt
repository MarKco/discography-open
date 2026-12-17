package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackCreditsTest {
    private val sides = listOf("A1", "A2", "A3", "A4", "B1", "B2")

    @Test
    fun listsOfTracksAreReadTheWayDiscogsWritesThem() {
        assertEquals(setOf("A1", "A3"), trackPositionsOf("A1, A3", sides))
        assertEquals(setOf("A1", "A2", "A3"), trackPositionsOf("A1 to A3", sides))
        assertEquals(setOf("A2", "A3", "A4", "B1"), trackPositionsOf("A2–B1", sides))
        assertEquals(setOf("A1", "A2", "A3", "B2"), trackPositionsOf("A1–A3, B2", sides))
        assertEquals(setOf("B1", "B2"), trackPositionsOf("B", sides))
        // A side at the end of a range is its last track.
        assertEquals(setOf("A3", "A4", "B1", "B2"), trackPositionsOf("A3 to B", sides))
    }

    @Test
    fun plainNumbersAndDiscTrackPositions() {
        val numbers = listOf("1", "2", "3", "4", "5")
        assertEquals(setOf("1", "2", "3", "5"), trackPositionsOf("1-3, 5", numbers))
        assertEquals(setOf("2", "3"), trackPositionsOf("2 to 3", numbers))
        // "1-1" is disc 1, track 1: not a range.
        val discs = listOf("1-1", "1-2", "2-1", "2-2")
        assertEquals(setOf("1-2"), trackPositionsOf("1-2", discs))
        assertEquals(setOf("1-2", "2-1"), trackPositionsOf("1-2, 2-1", discs))
    }

    @Test
    fun anUnreadableListCoversNothing() {
        assertTrue(trackPositionsOf("bonus tracks", sides).isEmpty())
        assertTrue(trackPositionsOf("", sides).isEmpty())
        assertTrue(trackPositionsOf("Z9", sides).isEmpty())
    }

    private fun track(position: String, vararg credits: Credit, type: TrackType = TrackType.Track) =
        Track(position, type, "Song $position", null, emptyList(), credits.toList())

    private val tracklist = listOf(
        track("", type = TrackType.Heading),
        track("A1", Credit(1, "Ann", "Vocals", null)),
        track("A2"),
        track("A3", Credit(2, "Bob", "Guitar", null, fromMusicBrainz = true)),
    )

    @Test
    fun theTracksOwnCreditsAndTheReleaseOnesThatListIt() {
        val release = listOf(
            Credit(3, "Cid", "Drums", "A1–A2"),
            Credit(4, "Dan", "Bass", "A3"),
            Credit(5, "Eve", "Producer", null),
            Credit(6, "Fay", "Design", null),
        )
        val a1 = creditsOfTrack(release, tracklist, 1)
        assertEquals(listOf("Ann", "Cid"), a1.onTrack.musicians.map { it.name })
        assertTrue(a1.onTrack.others.isEmpty())
        // Without a list of tracks Discogs means the record: kept apart.
        assertEquals(listOf("Eve"), a1.wholeRecord.musicians.map { it.name })
        assertEquals(listOf("Fay"), a1.wholeRecord.others.map { it.name })
        val a3 = creditsOfTrack(release, tracklist, 3)
        assertEquals(listOf("Bob", "Dan"), a3.onTrack.musicians.map { it.name })
        assertTrue(a3.onTrack.musicians.first().fromMusicBrainz)
    }

    @Test
    fun aTrackWithoutCreditsStillHasTheRecordWideOnes() {
        val a2 = creditsOfTrack(listOf(Credit(5, "Eve", "Producer", null)), tracklist, 2)
        assertTrue(a2.onTrack.isEmpty)
        assertEquals(listOf("Eve"), a2.wholeRecord.musicians.map { it.name })
        assertTrue(creditsOfTrack(emptyList(), tracklist, 2).isEmpty)
    }

    @Test
    fun aRoleSplitByKindGoesToMusiciansAndOthersAndWhatTheTrackSaysIsNotRepeated() {
        val release = listOf(Credit(1, "Ann", "Vocals, Lyrics By", null), Credit(1, "Ann", "Vocals", "A3"))
        val a1 = creditsOfTrack(release, tracklist, 1)
        // On A1 Ann already has "Vocals" of her own: the record-wide list keeps only what is new.
        assertEquals(listOf("Vocals"), a1.onTrack.musicians.single().roles)
        assertTrue(a1.wholeRecord.musicians.isEmpty())
        assertEquals(listOf("Lyrics By"), a1.wholeRecord.others.single().roles)
    }

    @Test
    fun headingsHaveNoCredits() {
        assertTrue(creditsOfTrack(listOf(Credit(5, "Eve", "Producer", null)), tracklist, 0).isEmpty)
        assertTrue(creditsOfTrack(emptyList(), tracklist, 99).isEmpty)
    }

    @Test
    fun peopleWithoutADiscogsIdAreToldApartByName() {
        val tracks = listOf(track("A1", Credit(0, "Gus", "Piano", null), Credit(0, "Hal", "Piano", null), Credit(0, "Gus", "Organ", null)))
        val group = creditsOfTrack(emptyList(), tracks, 0).onTrack
        assertEquals(listOf("Gus" to listOf("Piano", "Organ"), "Hal" to listOf("Piano")), group.musicians.map { it.name to it.roles })
    }
}
