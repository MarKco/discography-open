package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TimelineSourcesTest {
    private fun record(key: String, releaseId: Long = key.hashCode().toLong(), added: String = "2020-05-17 10:00:00", original: String? = null, year: Int? = null) =
        RecordSummary(
            key = key, releaseId = releaseId, title = "T$key", artist = "A", year = year, originalYear = original?.take(4)?.toIntOrNull(), label = "L", catalogNumber = "",
            formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(), styles = emptyList(),
            dateAdded = added, originalReleased = original, cover = null, searchText = "",
        )

    private fun purchase(key: String, date: String?, kind: PurchaseKind = PurchaseKind.Purchased) =
        Purchase(key, 1, kind, null, date?.let(PartialDate::parse), null, emptySet())

    @Test
    fun addedUsesTheDayAndSkipsBadDates() {
        val events = TimelineSources.added(listOf(record("a"), record("b", added = "garbage")))
        assertEquals(listOf("2020-05-17"), events.map { it.date.toString() })
    }

    @Test
    fun releasedKeepsThePrecisionOfTheDate() {
        val events = TimelineSources.released(listOf(record("a", original = "1975-09-12"), record("b", original = "1975"), record("c", year = 1990), record("d")))
        assertEquals(listOf("1975-09-12", "1975", "1990"), events.map { it.date.toString() })
    }

    @Test
    fun purchasesKeepKindAndSetUndatedApart() {
        val result = TimelineSources.purchases(
            listOf(record("a"), record("b"), record("c"), record("d")),
            mapOf("a" to purchase("a", "2016-03"), "b" to purchase("b", null), "c" to purchase("c", "2016", PurchaseKind.Gift)),
        )
        assertEquals(listOf("2016-03", "2016"), result.events.map { it.date.toString() })
        assertEquals(PurchaseKind.Gift, result.events[1].item.kind)
        assertEquals(listOf("b"), result.undated.map { it.recordKey })
    }

    private fun listen(id: Long, releaseId: Long, at: String) = HistoryEntry(
        Listen(id, releaseId, "k$releaseId", LocalDate.parse(at.take(10)).atStartOfDay().plusHours(at.takeLast(2).toLong()).toInstant(ZoneOffset.UTC).toEpochMilli(), 0, 0, 0, 1f, false),
        null,
    )

    @Test
    fun listensAreOneCoverPerRecordPerDayWithTheCount() {
        val r1 = record("k1", releaseId = 1)
        val r2 = record("k2", releaseId = 2)
        val entries = listOf(
            listen(1, 1, "2024-03-01T09").copy(record = r1), listen(2, 1, "2024-03-01T20").copy(record = r1),
            listen(3, 2, "2024-03-01T12").copy(record = r2), listen(4, 1, "2024-03-02T09").copy(record = r1),
            listen(5, 9, "2024-03-02T10"),
        )
        val events = TimelineSources.listens(entries, ZoneOffset.UTC)
        assertEquals(listOf("2024-03-01", "2024-03-01", "2024-03-02", "2024-03-02"), events.map { it.date.toString() })
        assertEquals(listOf("k1", "k2", "k1", ""), events.map { it.item.recordKey }.let { it.take(3) + it.drop(3) })
        assertEquals(listOf(2, 1, 1), events.take(3).map { it.item.count })
        // The listen of a record that left the collection stays, as an empty grey placeholder.
        assertTrue(events.last().item.removed)
    }

    @Test
    fun halfListensAreMarkedOnlyWhenAllOfTheDayWereHalf() {
        val r1 = record("k1", releaseId = 1)
        fun entry(id: Long, hour: String, weight: Float) = listen(id, 1, "2024-03-01T$hour").let { it.copy(listen = it.listen.copy(weight = weight), record = r1) }
        assertTrue(TimelineSources.listens(listOf(entry(1, "09", 0.5f)), ZoneOffset.UTC).single().item.half)
        assertTrue(!TimelineSources.listens(listOf(entry(1, "09", 0.5f), entry(2, "20", 1f)), ZoneOffset.UTC).single().item.half)
    }

    private fun nowPlaying(key: String) = NowPlaying(1, key, "T$key", "A", "thumb", 0, 1000, 0)

    @Test
    fun theRecordOnTheTurntableIsMarkedTodayOrAdded() {
        val today = LocalDate.of(2024, 3, 10)
        val r1 = record("k1", releaseId = 1)
        val added = TimelineSources.withPlaying(emptyList(), nowPlaying("k1"), today)
        assertEquals("2024-03-10", added.single().date.toString())
        assertTrue(added.single().item.playing)
        val already = TimelineSources.listens(listOf(listen(1, 1, "2024-03-10T08").copy(record = r1)), ZoneOffset.UTC)
        val marked = TimelineSources.withPlaying(already, nowPlaying("k1"), today)
        assertEquals(1, marked.size)
        assertTrue(marked.single().item.playing)
        assertEquals(1, marked.single().item.count)
        assertEquals(already, TimelineSources.withPlaying(already, null, today))
    }
}
