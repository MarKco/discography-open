package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnniversaryFinderTest {

    // The pressing is a reissue on the very same day: it must never be what the finder looks at.
    private fun record(key: String, original: String?, added: String = "2030-01-01 10:00:00", released: String? = "2018-10-01") = RecordSummary(
        key = key, releaseId = 1, title = key, artist = "A", year = null, originalYear = null, label = "",
        catalogNumber = "", formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1,
        rating = null, folder = "", genres = emptyList(), styles = emptyList(), dateAdded = added,
        released = released, originalReleased = original, cover = null, searchText = "",
    )

    private val today = LocalDate.of(2026, 10, 1)

    @Test
    fun `exact day wins, round anniversaries first`() {
        val result = AnniversaryFinder.find(
            listOf(record("a", "1976-10-01"), record("b", "1983-10-01"), record("c", "1990-10-03")),
            today,
        ).orFail()
        assertEquals(AnniversaryScope.Today, result.scope)
        assertEquals(listOf("a", "b"), result.items.map { it.record.key })
        assertEquals(50, result.items.first().yearsAgo)
    }

    @Test
    fun `falls back to the week, then to the month`() {
        assertEquals(AnniversaryScope.Week, AnniversaryFinder.find(listOf(record("c", "1990-09-29")), today).orFail().scope)
        val month = AnniversaryFinder.find(listOf(record("d", "1990-10-00"), record("e", "1990-10-20")), today).orFail()
        assertEquals(AnniversaryScope.Month, month.scope)
        assertEquals(2, month.items.size)
    }

    @Test
    fun `collection anniversaries count too`() {
        val result = AnniversaryFinder.find(listOf(record("f", "1970", added = "2016-10-01 20:00:00")), today).orFail()
        assertEquals(Anniversary.Added::class, result.items.single()::class)
        assertEquals(10, result.items.single().yearsAgo)
    }

    @Test
    fun `a reissue is not the anniversary of the first release`() {
        // Pressing from 2018-10-01, first released 1971-10-01: 55 years, and not "8 anni fa".
        val result = AnniversaryFinder.find(listOf(record("v", "1971-10-01")), today).orFail()
        assertEquals(AnniversaryScope.Today, result.scope)
        val released = result.items.single() as Anniversary.Released
        assertEquals(55, released.yearsAgo)
        assertEquals(1971, released.year)
        // Only the pressing's date known (no original date): nothing to celebrate.
        assertNull(AnniversaryFinder.find(listOf(record("w", null)), today))
    }

    @Test
    fun `month only dates keep their year`() {
        val result = AnniversaryFinder.find(listOf(record("m", "1971-10")), today).orFail()
        assertEquals(AnniversaryScope.Month, result.scope)
        assertEquals(1971, (result.items.single() as Anniversary.Released).year)
    }

    @Test
    fun `years are counted up to the day the anniversary falls on, across New Year`() {
        // 2 Jan 1990 seen on 30 Dec 2026: it is 37 years on 2 Jan 2027, not 36.
        val before = AnniversaryFinder.find(listOf(record("n", "1990-01-02")), LocalDate.of(2026, 12, 30)).orFail()
        assertEquals(AnniversaryScope.Week, before.scope)
        assertEquals(37, before.items.single().yearsAgo)
        // 30 Dec 1990 seen on 2 Jan 2027: it was 36 years on 30 Dec 2026.
        val after = AnniversaryFinder.find(listOf(record("o", "1990-12-30")), LocalDate.of(2027, 1, 2)).orFail()
        assertEquals(36, after.items.single().yearsAgo)
    }

    @Test
    fun `a date 0 years away is no anniversary, even when it is a few days from New Year`() {
        // Released 30 Dec 2026, seen on 1 Jan 2027: the closest 30 Dec is the release itself.
        assertNull(AnniversaryFinder.find(listOf(record("p", "2026-12-30")), LocalDate.of(2027, 1, 1)))
        // Joined the collection on 31 Dec 2026: same.
        assertNull(AnniversaryFinder.find(listOf(record("q", null, added = "2026-12-31 20:00:00")), LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun `29 February is celebrated on the 28th in a common year`() {
        val result = AnniversaryFinder.find(listOf(record("r", "1972-02-29")), LocalDate.of(2027, 2, 28)).orFail()
        assertEquals(AnniversaryScope.Today, result.scope)
        assertEquals(55, result.items.single().yearsAgo)
    }

    @Test
    fun `nothing around`() {
        assertNull(AnniversaryFinder.find(listOf(record("g", "1970")), today))
    }

    @Test
    fun `listening anniversaries, first listen apart`() {
        val zone = java.time.ZoneId.systemDefault()
        fun listen(date: String) = com.ilsecondodasinistra.discography.core.model.Listen(
            id = 0, releaseId = 1, instanceKey = "x", endedAt = 0, listenedMs = 0, durationMs = 0, weight = 1f, manual = true,
            startedAt = LocalDate.parse(date).atTime(21, 0).atZone(zone).toInstant().toEpochMilli(),
        )
        val records = listOf(record("x", original = null, released = null))
        val found = AnniversaryFinder.find(
            records,
            LocalDate.parse("2030-10-02"),
            listens = listOf(listen("2027-10-02"), listen("2029-10-02")),
        ).orFail()
        assertEquals(AnniversaryScope.Today, found.scope)
        assertEquals(
            listOf(Anniversary.FirstListen::class, Anniversary.Listened::class),
            found.items.map { it::class },
        )
        assertEquals(listOf(3, 1), found.items.map { it.yearsAgo })
    }
}
