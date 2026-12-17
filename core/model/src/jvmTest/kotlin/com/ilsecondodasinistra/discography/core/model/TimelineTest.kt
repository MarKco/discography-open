package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineTest {
    private fun item(key: String) = TimelineItem(key, key, "A", null)
    private fun event(date: String, key: String) = TimelineEvent(PartialDate.parse(date).orFail(), item(key))

    @Test
    fun groupsByDateOldestFirst() {
        val t = Timeline.build(listOf(event("2020-05-02", "b"), event("2020-05-01", "a"), event("2020-05-02", "c")), minGapDays = 90)
        assertEquals(listOf("2020-05-01", "2020-05-02"), t.columns.map { it.date.toString() })
        assertEquals(listOf("b", "c"), t.columns[1].items.map { it.recordKey })
        assertEquals(3, t.itemCount)
    }

    @Test
    fun partialDatesStayInTheirOwnColumnAndSortCoarseFirst() {
        val t = Timeline.build(listOf(event("2016-01-01", "d"), event("2016", "y"), event("2016-01", "m")), minGapDays = 90)
        assertEquals(listOf("2016", "2016-01", "2016-01-01"), t.columns.map { it.date.toString() })
        // No gap between them: a year already covers the days after it.
        assertTrue(t.entries.none { it is TimelineGap })
    }

    @Test
    fun gapOnlyWhenLongEnough() {
        val short = Timeline.build(listOf(event("2020-01-01", "a"), event("2020-03-15", "b")), minGapDays = 90)
        assertTrue(short.entries.none { it is TimelineGap })
        val long = Timeline.build(listOf(event("2020-01-01", "a"), event("2020-06-01", "b")), minGapDays = 90)
        val gap = long.entries.filterIsInstance<TimelineGap>().single()
        assertEquals(152L, gap.days)
        assertEquals(5, gap.months)
        assertEquals(listOf(TimelineColumn::class, TimelineGap::class, TimelineColumn::class), long.entries.map { it::class })
    }

    @Test
    fun gapsForListensUseTheirOwnThreshold() {
        val t = Timeline.build(listOf(event("2024-01-01", "a"), event("2024-01-20", "b")), minGapDays = 14)
        assertEquals(19L, t.entries.filterIsInstance<TimelineGap>().single().days)
    }

    @Test
    fun markersFollowMonthsAndYears() {
        val t = Timeline.build(
            listOf(event("2019-12-30", "a"), event("2019-12-31", "b"), event("2020-01-02", "c"), event("2020-01-03", "d"), event("2020-02-01", "e")),
            minGapDays = 90,
        )
        assertEquals(
            listOf(TimelineMarker.Year, TimelineMarker.None, TimelineMarker.Year, TimelineMarker.None, TimelineMarker.Month),
            t.columns.map { it.marker },
        )
    }

    @Test
    fun emptyAndUndated() {
        val t = Timeline.build(emptyList(), 90, undated = listOf(item("x")))
        assertTrue(t.isEmpty)
        assertEquals(1, t.undated.size)
    }
}
