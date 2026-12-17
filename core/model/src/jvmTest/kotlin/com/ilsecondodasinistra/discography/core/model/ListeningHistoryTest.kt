package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningHistoryTest {
    private val zone = ZoneId.of("Europe/Rome")

    // 2026-10-30 is a Friday.
    private val today = LocalDate.of(2026, 10, 30)

    private fun record(key: String, release: Long, title: String, artist: String = "Artista") = RecordSummary(
        key = key, releaseId = release, title = title, artist = artist, year = 2000, originalYear = null, label = "", catalogNumber = "",
        formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(),
        styles = emptyList(), dateAdded = "2020-01-01", cover = null, searchText = "",
    )

    private fun listen(id: Long, release: Long, at: LocalDateTime, weight: Float = 1f, key: String = "$release") = Listen(
        id = id, releaseId = release, instanceKey = key,
        startedAt = at.atZone(zone).toInstant().toEpochMilli(),
        endedAt = 0, listenedMs = 0, durationMs = 0, weight = weight, manual = true,
    )

    private fun at(day: Int, hour: Int = 20, month: Int = 10, year: Int = 2026) = LocalDateTime.of(year, month, day, hour, 0)

    private val records = listOf(record("1", 1, "Àlbum Uno", "Franco Battiato"), record("2", 2, "Second", "Fabrizio De André"), record("2-2", 2, "Second"))

    @Test
    fun entriesAreNewestFirstAndTiesGoByIdDescending() {
        val listens = listOf(listen(1, 1, at(28)), listen(3, 2, at(29)), listen(2, 1, at(29)))
        assertEquals(listOf(3L, 2L, 1L), ListeningHistory.entries(listens, records).map { it.listen.id })
    }

    @Test
    fun theCopyThatWasPutOnIsShownElseAnyCopyElseNone() {
        val entries = ListeningHistory.entries(
            listOf(listen(1, 2, at(29), key = "2-2"), listen(2, 2, at(28), key = "gone"), listen(3, 9, at(27))),
            records,
        )
        assertEquals("2-2", entries[0].record?.key)
        assertEquals("2", entries[1].record?.key)
        assertNull(entries[2].record)
    }

    @Test
    fun latestSkipsRemovedRecordsAndStopsAtTheCount() {
        val entries = ListeningHistory.entries(listOf(listen(1, 1, at(26)), listen(2, 9, at(27)), listen(3, 2, at(28)), listen(4, 1, at(29))), records)
        assertEquals(listOf(4L, 3L), ListeningHistory.latest(entries, 2).map { it.listen.id })
        assertEquals(listOf(4L, 3L, 1L), ListeningHistory.latest(entries, 5).map { it.listen.id })
    }

    private fun filtered(period: HistoryPeriod, weight: HistoryWeight = HistoryWeight.All, query: String = "", entries: List<HistoryEntry>) =
        ListeningHistory.filter(entries, period, weight, query, zone, today).map { it.listen.id }

    @Test
    fun periodsFollowTheStatsPage() {
        val entries = ListeningHistory.entries(
            listOf(
                listen(1, 1, at(30)),                          // today
                listen(2, 1, at(26)),                          // Monday of this week
                listen(3, 1, at(25)),                          // Sunday, the week before
                listen(4, 1, at(1, month = 10)),               // 29 days ago
                listen(5, 1, at(30, month = 9)),               // 30 days ago
                listen(6, 1, at(31, month = 10, year = 2025)), // within 12 months
                listen(7, 1, at(30, month = 10, year = 2025)), // 12 months and a day ago
            ),
            records,
        )
        assertEquals(listOf(1L), filtered(HistoryPeriod.Today, entries = entries))
        assertEquals(listOf(1L, 2L), filtered(HistoryPeriod.Week, entries = entries).sorted())
        assertEquals(listOf(1L, 2L, 3L, 4L), filtered(HistoryPeriod.Last30Days, entries = entries).sorted())
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 6L), filtered(HistoryPeriod.Last12Months, entries = entries).sorted())
        assertEquals(listOf(6L, 7L), filtered(HistoryPeriod.Year(2025), entries = entries).sorted())
        assertEquals(7, filtered(HistoryPeriod.All, entries = entries).size)
    }

    @Test
    fun halfAndFullFilters() {
        val entries = ListeningHistory.entries(listOf(listen(1, 1, at(29)), listen(2, 1, at(28), weight = 0.5f)), records)
        assertEquals(listOf(1L), filtered(HistoryPeriod.All, HistoryWeight.Full, entries = entries))
        assertEquals(listOf(2L), filtered(HistoryPeriod.All, HistoryWeight.Half, entries = entries))
    }

    @Test
    fun searchMatchesWordPrefixesOfTitleAndArtistIgnoringAccentsAndDropsRemovedRecords() {
        val entries = ListeningHistory.entries(listOf(listen(1, 1, at(29)), listen(2, 2, at(28)), listen(3, 9, at(27))), records)
        assertEquals(listOf(1L), filtered(HistoryPeriod.All, query = "album", entries = entries))
        assertEquals(listOf(1L), filtered(HistoryPeriod.All, query = "batt uno", entries = entries))
        assertEquals(listOf(2L), filtered(HistoryPeriod.All, query = "de andre", entries = entries))
        assertEquals(emptyList<Long>(), filtered(HistoryPeriod.All, query = "bum", entries = entries))
        assertEquals(listOf(1L, 2L, 3L), filtered(HistoryPeriod.All, query = "  ", entries = entries))
    }

    @Test
    fun daysGroupTheNewestFirstEntries() {
        val entries = ListeningHistory.entries(listOf(listen(1, 1, at(29, 9)), listen(2, 2, at(29, 21)), listen(3, 1, at(27))), records)
        val days = ListeningHistory.days(entries, zone)
        assertEquals(listOf(LocalDate.of(2026, 10, 29), LocalDate.of(2026, 10, 27)), days.map { it.date })
        assertEquals(listOf(2L, 1L), days[0].entries.map { it.listen.id })
    }

    @Test
    fun aListenJustBeforeMidnightBelongsToThatDayInTheLocalZone() {
        val entries = ListeningHistory.entries(listOf(listen(1, 1, LocalDateTime.of(2026, 10, 29, 23, 59))), records)
        assertEquals(LocalDate.of(2026, 10, 29), ListeningHistory.days(entries, zone).single().date)
    }

    @Test
    fun yearsAreNewestFirst() {
        val entries = ListeningHistory.entries(listOf(listen(1, 1, at(1, year = 2024)), listen(2, 1, at(1, year = 2026)), listen(3, 1, at(2, year = 2024))), records)
        assertEquals(listOf(2026, 2024), ListeningHistory.years(entries, zone))
    }

    @Test
    fun periodsSurviveTheirTextForm() {
        listOf(HistoryPeriod.All, HistoryPeriod.Today, HistoryPeriod.Week, HistoryPeriod.Last30Days, HistoryPeriod.Last12Months, HistoryPeriod.Year(2025))
            .forEach { assertEquals(it, HistoryPeriod.decode(it.encode())) }
        assertEquals(HistoryPeriod.All, HistoryPeriod.decode(null))
        assertEquals(HistoryPeriod.All, HistoryPeriod.decode("boh"))
        assertTrue(HistoryPeriod.Year(2025).contains(LocalDate.of(2025, 6, 1), today))
    }
}
