package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AllCreditsTest {
    private fun track(position: String, vararg credits: Credit, type: TrackType = TrackType.Track) =
        Track(position, type, "t$position", null, emptyList(), credits.toList())

    private val banfi = Credit(1, "Aldo Banfi", "Keyboards", null)

    @Test
    fun musicianOnlyOnTracksJoinsTheReleaseCredits() {
        val producer = Credit(9, "Francesco De Gregori", "Producer", null)
        val tracklist = listOf(
            track("A1", banfi), track("A2", banfi), track("A3", banfi), track("A4", banfi),
            track("B1"), track("B2", banfi), track("B3", banfi),
        )
        val all = mergeCredits(listOf(producer), tracklist)
        assertEquals(listOf(producer, banfi.copy(tracks = "A1–A4, B2, B3")), all)
    }

    @Test
    fun personWithTheSameRoleOnTheReleaseIsNotRepeated() {
        val onRelease = banfi.copy(tracks = "A1 to A2")
        assertEquals(listOf(onRelease), mergeCredits(listOf(onRelease), listOf(track("A1", banfi), track("A2", banfi))))
    }

    @Test
    fun anotherRoleOfTheSamePersonIsAdded() {
        val bass = banfi.copy(role = "Bass")
        val all = mergeCredits(listOf(bass), listOf(track("A1", banfi), track("A2")))
        assertEquals(listOf(bass, banfi.copy(tracks = "A1")), all)
    }

    @Test
    fun creditOnEveryTrackHasNoTrackList() {
        assertNull(mergeCredits(emptyList(), listOf(track("A1", banfi), track("A2", banfi))).single().tracks)
    }

    @Test
    fun creditsWithoutDiscogsIdAreToldApartByName() {
        val a = Credit(0, "Mario", "Bass", null)
        val b = Credit(0, "Luigi", "Bass", null)
        assertEquals(2, mergeCredits(emptyList(), listOf(track("A1", a), track("A2", b), track("A3"))).size)
    }

    @Test
    fun headingsAreNotTracks() {
        val tracklist = listOf(track("", type = TrackType.Heading), track("A1", banfi), track("A2"))
        assertEquals("A1", mergeCredits(emptyList(), tracklist).single().tracks)
    }
}
