package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LastfmAnalysisTest {
    private fun record(id: Long, title: String, artist: String, vararg tracks: String) = RecordSummary(
        key = "k$id", releaseId = id, title = title, artist = artist, year = 1991, originalYear = null, label = "", catalogNumber = "",
        formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(),
        styles = emptyList(), dateAdded = "2020-01-01", cover = null, searchText = "", trackTitles = tracks.toList(),
    )

    private fun plays(artist: String, album: String, start: Long, vararg tracks: String) = tracks.mapIndexed { i, t -> Scrobble(start + i * 200L, artist, album, t) }

    @Test
    fun anOwnedRecordUsesItsRealTimes() {
        val lateralus = record(1, "Lateralus", "Tool", "Schism", "Parabola", "Lateralus")
        val tracklist = mapOf(1L to listOf(OwnedTrack("Schism", 400), OwnedTrack("Parabola", 360), OwnedTrack("Lateralus", 560)))
        val data = LastfmAnalysis.compute(plays("Tool", "Lateralus", 0, "Schism", "Lateralus"), listOf(lateralus), tracklist, emptyMap(), emptyMap())
        val listen = data.listens.single()
        assertEquals(1L, listen.releaseId)
        assertEquals(960L, listen.seconds)
        assertFalse(listen.estimated)
        // 400 + 560 of 1320 seconds is more than half.
        assertEquals(1f, listen.weight)
    }

    @Test
    fun anOwnedTrackWithoutATimeIsEstimated() {
        val lateralus = record(1, "Lateralus", "Tool", "Schism", "Parabola")
        val tracklist = mapOf(1L to listOf(OwnedTrack("Schism", 400), OwnedTrack("Parabola", null)))
        val listen = LastfmAnalysis.compute(plays("Tool", "Lateralus", 0, "Schism", "Parabola"), listOf(lateralus), tracklist, emptyMap(), emptyMap()).listens.single()
        assertEquals(800L, listen.seconds)
        assertTrue(listen.estimated)
    }

    @Test
    fun anAlbumNotOwnedIsEstimatedFromItsKnownLengthOrTheAverage() {
        val sleep = plays("Max Richter", "Sleep", 0, "Dream 3", "Path 5")
        val key = "a:max richter|sleep"
        val known = LastfmAnalysis.compute(sleep, emptyList(), emptyMap(), mapOf(key to AlbumLength(trackCount = 2, seconds = 1_000)), emptyMap()).listens.single()
        assertEquals(1_000L, known.seconds)
        assertTrue(known.estimated)
        // Without any length: four minutes a track.
        val unknown = LastfmAnalysis.compute(sleep, emptyList(), emptyMap(), emptyMap(), emptyMap()).listens.single()
        assertEquals(480L, unknown.seconds)
    }

    @Test
    fun anAlbumNotOwnedKeepsItsCoverAndWeight() {
        val key = "a:max richter|sleep"
        val data = LastfmAnalysis.compute(
            plays("Max Richter", "Sleep", 0, "Dream 3", "Path 5"), emptyList(), emptyMap(),
            mapOf(key to AlbumLength(trackCount = 3, seconds = null)), mapOf(key to "https://x/sleep.jpg"),
        )
        val listen = data.listens.single()
        assertEquals("https://x/sleep.jpg", listen.cover)
        assertEquals(1f, listen.weight)
        assertFalse(listen.needsInfo)
    }

    @Test
    fun playsWithoutAnAlbumAreTimeButNeverAListen() {
        val data = LastfmAnalysis.compute(
            listOf(Scrobble(0, "Someone", "", "A"), Scrobble(100, "Someone", "", "B"), Scrobble(200, "Someone", "", "C"), Scrobble(300, "Someone", "", "D"), Scrobble(400, "Someone", "", "E"), Scrobble(500, "Someone", "", "F")),
            emptyList(), emptyMap(), emptyMap(), emptyMap(),
        )
        val loose = data.listens.single()
        assertFalse(loose.hasAlbum)
        assertEquals(0f, loose.weight)
        assertEquals(6L * LastfmAnalysis.DEFAULT_TRACK_SECONDS, loose.seconds)
    }

    @Test
    fun theAverageTrackFollowsTheKnownAlbumsOnlyOnceThereAreEnough() {
        fun lengths(n: Int) = (1..n).associate { "a:x|$it" to AlbumLength(trackCount = 10, seconds = 3_000) }
        assertEquals(LastfmAnalysis.DEFAULT_TRACK_SECONDS, LastfmAnalysis.compute(emptyList(), emptyList(), emptyMap(), lengths(5), emptyMap()).averageTrackSeconds)
        assertEquals(300, LastfmAnalysis.compute(emptyList(), emptyList(), emptyMap(), lengths(40), emptyMap()).averageTrackSeconds)
    }
}
