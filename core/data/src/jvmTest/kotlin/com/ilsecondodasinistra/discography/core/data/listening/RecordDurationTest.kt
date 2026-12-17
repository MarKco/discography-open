package com.ilsecondodasinistra.discography.core.data.listening

import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.Track
import com.ilsecondodasinistra.discography.core.model.TrackType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordDurationTest {

    private fun track(position: String, duration: String?, type: TrackType = TrackType.Track) =
        Track(position, type, "t", duration, emptyList(), emptyList())

    private val second = 1000L
    private val minute = 60 * second

    @Test
    fun `parses minutes and hours`() {
        assertEquals(3 * minute + 3 * second, RecordDuration.parse("3:03"))
        assertEquals(minute * 61 + second, RecordDuration.parse("1:01:01"))
        assertNull(RecordDuration.parse(""))
        assertNull(RecordDuration.parse("abc"))
    }

    @Test
    fun `sums known durations and fills missing ones with the average`() {
        val d = RecordDuration.estimate(
            listOf(track("A1", "4:00"), track("A2", null), track("B1", "2:00")),
            FormatCategory.SingleLp, 1,
        )
        assertEquals(9 * minute, d.totalMs)
        assertEquals(4 * minute, d.firstTrackMs)
        assertTrue(d.estimated)
    }

    @Test
    fun `index duration replaces its sub tracks`() {
        val d = RecordDuration.estimate(
            listOf(
                track("A1", "5:00"),
                track("", "15:00", TrackType.Index),
                track("B1-i", null), track("B1-ii", null),
                track("B2", "5:00"),
            ),
            FormatCategory.SingleLp, 1,
        )
        assertEquals(25 * minute, d.totalMs)
        assertFalse(d.estimated)
    }

    @Test
    fun `no durations falls back to the format`() {
        val d = RecordDuration.estimate(List(10) { track("A$it", null) }, FormatCategory.DoubleLp, 2)
        assertEquals(80 * minute, d.totalMs)
        assertEquals(8 * minute, d.firstTrackMs)
        assertTrue(d.estimated)
    }

    @Test
    fun `no durations on a single splits the format default over its tracks`() {
        val d = RecordDuration.estimate(listOf(track("A", null), track("B", null)), FormatCategory.SevenInch, 1)
        assertEquals(8 * minute, d.totalMs)
        assertEquals(4 * minute, d.firstTrackMs)
    }

    @Test
    fun `listen weight thresholds`() {
        val d = RecordDuration(40 * minute, 4 * minute, estimated = false)
        assertEquals(ListenWeight.FULL, ListenWeight.of(20 * minute, d))
        assertEquals(ListenWeight.HALF, ListenWeight.of(5 * minute, d))
        assertNull(ListenWeight.of(3 * minute, d))
    }
}
