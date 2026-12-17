package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LastfmCardsTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 11, 30)
    private fun epoch(date: LocalDate) = date.atStartOfDay(zone).toEpochSecond()

    private fun session(date: LocalDate, weight: Float = 1f, seconds: Long = 600, releaseId: Long? = null, tracks: Int = 3, estimated: Boolean = false) =
        StreamListen(releaseId, "a:x|y", "X", "Y", null, epoch(date), epoch(date) + seconds, tracks, tracks, weight, false, seconds, estimated, true)

    private fun listen(date: LocalDate, hours: Long = 1, streamed: Boolean = false) = Listen(
        id = 1, releaseId = 1, instanceKey = "k", startedAt = epoch(date) * 1000, endedAt = epoch(date) * 1000, listenedMs = hours * 3_600_000, durationMs = hours * 3_600_000,
        weight = 1f, manual = false, streamed = streamed,
    )

    private fun record(id: Long, added: String) = RecordSummary(
        key = "k$id", releaseId = id, title = "T$id", artist = "A", year = null, originalYear = null, label = "", catalogNumber = "", formatDisplay = "", formatCategory = FormatCategory.SingleLp,
        discCount = 1, rating = null, folder = "", genres = emptyList(), styles = emptyList(), dateAdded = added, cover = null, searchText = "",
    )

    @Test
    fun theTwoSidesAreCountedInThePeriodOnly() {
        val data = LastfmData(
            listOf(
                session(today.minusDays(3), weight = 1f, seconds = 3_600),
                // A song heard on its own: time, but no listen.
                session(today.minusDays(2), weight = 0f, seconds = 240, estimated = true),
                session(today.minusDays(100), weight = 1f, seconds = 7_200),
            ),
            240,
        )
        val vinyl = listOf(listen(today.minusDays(1), hours = 2), listen(today.minusDays(200), hours = 1), listen(today.minusDays(1), hours = 5, streamed = true))
        val month = LastfmCards.versus(vinyl, data, StatsPeriod.Days30, zone, today)
        assertEquals(1f, month.vinylListens)
        assertEquals(7_200L, month.vinylSeconds)
        assertEquals(1f, month.streamListens)
        assertEquals(3_840L, month.streamSeconds)
        assertTrue(month.estimated)
        assertEquals(7_200f / (7_200 + 3_840), month.vinylShare.orFail(), 0.0001f)
        val all = LastfmCards.versus(vinyl, data, StatsPeriod.All, zone, today)
        assertEquals(2f, all.vinylListens)
        assertEquals(2f, all.streamListens)
    }

    @Test
    fun withoutAnyTimeThereIsNoShare() {
        assertNull(LastfmCards.versus(emptyList(), LastfmData.Empty, StatsPeriod.All, zone, today).vinylShare)
    }

    @Test
    fun aRecordHeardLongBeforeItWasAddedIsListedLongestFirst() {
        val data = LastfmData(
            listOf(
                session(LocalDate.of(2020, 1, 1), releaseId = 1),
                // Later streams of the same record don't move the first one.
                session(LocalDate.of(2024, 1, 1), releaseId = 1),
                session(LocalDate.of(2023, 6, 1), releaseId = 2),
                // One track on its own, a record heard after it was added, and an album not owned: none of them count.
                session(LocalDate.of(2010, 1, 1), releaseId = 3, tracks = 1),
                session(LocalDate.of(2026, 1, 1), releaseId = 4),
                session(LocalDate.of(2010, 1, 1), releaseId = null),
            ),
            240,
        )
        val records = listOf(record(1, "2025-03-01 10:00:00"), record(2, "2023-06-10 10:00:00"), record(3, "2025-01-01 10:00:00"), record(4, "2025-01-01 10:00:00"))
        val found = LastfmCards.streamedFirst(data, records, zone)
        // Record 2 waited only 9 days: under the minimum.
        assertEquals(listOf(1L), found.map { it.record.releaseId })
        assertEquals(LocalDate.of(2020, 1, 1), found[0].firstStream)
        assertEquals(LocalDate.of(2025, 3, 1), found[0].added)
        assertTrue(found[0].days > 1_800)
    }
}
