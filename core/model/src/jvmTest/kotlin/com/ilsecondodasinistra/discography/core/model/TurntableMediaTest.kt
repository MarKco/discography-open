package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TurntableMediaTest {

    private fun track(position: String, type: TrackType = TrackType.Track) =
        Track(position, type, "t", null, emptyList(), emptyList())

    private fun positions(tracks: List<Track>) = tracks.filter { it.type == TrackType.Track }.map { it.position }

    @Test
    fun `counts only the vinyl when other media come along`() {
        assertEquals(1, TurntableMedia.discCount(listOf("Vinyl" to 1, "CD" to 1)))
        assertEquals(2, TurntableMedia.discCount(listOf("Vinyl" to 2, "CD" to 1, "All Media" to 1)))
        assertEquals(4, TurntableMedia.discCount(listOf("Box Set" to 1, "Vinyl" to 4, "DVD" to 1)))
        assertEquals(2, TurntableMedia.discCount(listOf("Vinyl" to 1, "Flexi-disc" to 1, "All Media" to 1)))
    }

    @Test
    fun `a release without vinyl counts all its discs`() {
        assertEquals(1, TurntableMedia.discCount(listOf("CD" to 1, "Box Set" to 1)))
        assertEquals(1, TurntableMedia.discCount(emptyList()))
    }

    @Test
    fun `drops the tracks of a CD or DVD`() {
        val elsewhere = listOf(track("A1"), track("B1"), track("CD1"), track("CD2"))
        assertEquals(listOf("A1", "B1"), positions(TurntableMedia.tracks(elsewhere, listOf("Vinyl", "CD"))))
        val toronto = listOf(track("LP-A1"), track("LP-H3"), track("DVD-1"), track("DVD-21"))
        assertEquals(listOf("LP-A1", "LP-H3"), positions(TurntableMedia.tracks(toronto, listOf("Box Set", "Vinyl", "DVD"))))
    }

    @Test
    fun `plain numbers next to lettered sides are the CD`() {
        val crac = listOf(
            track("", TrackType.Heading), track("A1"), track("B4"),
            track("", TrackType.Heading), track("1"), track("7"),
        )
        assertEquals(listOf("A1", "B4"), positions(TurntableMedia.tracks(crac, listOf("Box Set", "Vinyl", "CD"))))
    }

    @Test
    fun `an index without position follows its sub tracks`() {
        val tracks = listOf(track("CD2-8"), track("", TrackType.Index), track("CD2-9 i"), track("LP-A1"))
        val kept = TurntableMedia.tracks(tracks, listOf("CD", "Vinyl"))
        assertEquals(listOf("LP-A1"), kept.map { it.position })
    }

    @Test
    fun `vinyl only, or nothing left, keeps every track`() {
        val numbered = listOf(track("1"), track("2"))
        assertEquals(numbered, TurntableMedia.tracks(numbered, listOf("Vinyl")))
        val onlyCd = listOf(track("CD-1"), track("CD-2"))
        assertEquals(onlyCd, TurntableMedia.tracks(onlyCd, listOf("Vinyl", "CD")))
    }
}
