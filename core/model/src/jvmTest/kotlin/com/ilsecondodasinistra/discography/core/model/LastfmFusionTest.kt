package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LastfmFusionTest {
    private fun record(id: Long, title: String, artist: String) = RecordSummary(
        key = "k$id", releaseId = id, title = title, artist = artist, year = 1991, originalYear = null, label = "", catalogNumber = "",
        formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(),
        styles = emptyList(), dateAdded = "2020-01-01", cover = null, searchText = "",
    )

    private fun listen(releaseId: Long?, key: String, artist: String, album: String, weight: Float, at: Long = 1_000, seconds: Long = 600, cover: String? = null, hasAlbum: Boolean = true) =
        StreamListen(releaseId, key, artist, album, cover, at, at + seconds, 3, 3, weight, false, seconds, false, hasAlbum)

    @Test
    fun anOwnedRecordStreamedBecomesAListenOfThatRecord() {
        val tool = record(7, "Lateralus", "Tool")
        val data = LastfmData(listOf(listen(7, "r:7", "Tool", "Lateralus", 1f, at = 2_000)), 240)
        val fusion = LastfmFusion.build(data, listOf(tool), emptyMap())
        val l = fusion.listens.single()
        assertEquals(7L, l.releaseId)
        assertEquals("k7", l.instanceKey)
        assertTrue(l.streamed)
        assertEquals(2_000_000L, l.startedAt)
        assertEquals(600_000L, l.listenedMs)
        assertTrue(fusion.streamOnly.isEmpty())
    }

    @Test
    fun anAlbumNotOwnedGetsASummaryWithItsCoverAndANegativeId() {
        val data = LastfmData(listOf(listen(null, "a:max richter|sleep", "Max Richter", "Sleep", 1f, cover = "https://x/sleep.jpg")), 240)
        val fusion = LastfmFusion.build(data, emptyList(), emptyMap())
        val summary = fusion.streamOnly.single()
        assertEquals("lastfm:a:max richter|sleep", summary.key)
        assertTrue(summary.releaseId < 0)
        assertEquals("https://x/sleep.jpg", summary.cover?.thumbPath)
        assertEquals(summary.releaseId, fusion.listens.single().releaseId)
        assertTrue(LastfmFusion.isStreamKey(summary.key))
        assertEquals(LastfmFusion.streamReleaseId("a:max richter|sleep"), summary.releaseId)
        assertNotEquals(LastfmFusion.streamReleaseId("a:max richter|sleep"), LastfmFusion.streamReleaseId("a:max richter|three worlds"))
    }

    @Test
    fun twoSessionsOfTheSameAlbumShareOneSummary() {
        val a = listen(null, "a:x|y", "X", "Y", 1f, at = 1_000)
        val b = listen(null, "a:x|y", "X", "Y", 0.5f, at = 900_000)
        val fusion = LastfmFusion.build(LastfmData(listOf(a, b), 240), emptyList(), emptyMap())
        assertEquals(1, fusion.streamOnly.size)
        assertEquals(2, fusion.listens.size)
        assertEquals(2, fusion.listens.map { it.id }.toSet().size)
    }

    @Test
    fun songsHeardOnTheirOwnAreNotListens() {
        val data = LastfmData(
            listOf(
                listen(null, "a:x|y", "X", "Y", 0f),
                listen(null, "n:x", "X", "", 0f, hasAlbum = false),
                listen(null, "n:z", "Z", "", 1f, hasAlbum = false),
            ),
            240,
        )
        assertTrue(LastfmFusion.build(data, emptyList(), emptyMap()).listens.isEmpty())
    }

    @Test
    fun anArtistStreamedAndOwnedIsOnePerson() {
        val tool = record(7, "Lateralus", "Tool")
        val ref = ArtistRef(99, "Tool")
        val data = LastfmData(listOf(listen(null, "a:tool|undertow", "TOOL", "Undertow", 1f)), 240)
        val fusion = LastfmFusion.build(data, listOf(tool), mapOf("k7" to listOf(ref)))
        assertEquals(listOf(ref), fusion.mainArtists["lastfm:a:tool|undertow"])
        // An artist the collection does not have gets no ref: the statistics group by name.
        val other = LastfmFusion.build(LastfmData(listOf(listen(null, "a:nobody|x", "Nobody", "X", 1f)), 240), listOf(tool), mapOf("k7" to listOf(ref)))
        assertNull(other.mainArtists["lastfm:a:nobody|x"])
    }

    @Test
    fun listeningStatsCountsStreamedAlbumsButNotAsPartOfTheCollection() {
        val tool = record(7, "Lateralus", "Tool")
        val data = LastfmData(
            listOf(
                listen(7, "r:7", "Tool", "Lateralus", 1f, at = 1_700_000_000),
                listen(null, "a:max richter|sleep", "Max Richter", "Sleep", 1f, at = 1_700_100_000),
            ),
            240,
        )
        val fusion = LastfmFusion.build(data, listOf(tool), emptyMap())
        val stats = ListeningStats(fusion.listens, listOf(tool), fusion.mainArtists, java.time.ZoneOffset.UTC, java.time.LocalDate.of(2023, 12, 1), fusion.streamOnly)
        val kpis = stats.kpis(StatsPeriod.All)
        assertEquals(2f, kpis.listens)
        assertEquals(2, kpis.records)
        // One of the collection's single record was listened to: the share is about the collection only.
        assertEquals(1f, kpis.collectionShare)
        assertEquals(0, stats.neverListenedCount())
        assertEquals(listOf("Lateralus", "Sleep").toSet(), stats.records(StatsPeriod.All, StatsMeasure.Listens).map { it.record.title }.toSet())
    }
}
