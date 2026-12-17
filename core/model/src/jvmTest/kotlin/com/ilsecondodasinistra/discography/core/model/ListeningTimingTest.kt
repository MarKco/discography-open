package com.ilsecondodasinistra.discography.core.model

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningTimingTest {
    private val zone = ZoneId.of("Europe/Rome")

    private fun listen(at: LocalDateTime, weight: Float = 1f) = Listen(
        id = 0, releaseId = 1, instanceKey = "1",
        startedAt = at.atZone(zone).toInstant().toEpochMilli(),
        endedAt = 0, listenedMs = 0, durationMs = 0, weight = weight, manual = false,
    )

    // 2026-10-04 is a Sunday.
    private val sundayEvening = LocalDateTime.of(2026, 10, 4, 21, 30)

    @Test
    fun listensLandInTheirWeekdayAndHour() {
        val timing = ListeningTiming.of(listOf(listen(sundayEvening), listen(sundayEvening, 0.5f)), zone)
        assertEquals(1.5f, timing.cell(DayOfWeek.SUNDAY, 21), 0f)
        assertEquals(0f, timing.cell(DayOfWeek.MONDAY, 21), 0f)
        assertEquals(1.5f, timing.day(DayOfWeek.SUNDAY), 0f)
        assertEquals(1.5f, timing.hour(21), 0f)
        assertEquals(1.5f, timing.total, 0f)
    }

    @Test
    fun partsCoverTheWholeDay() {
        assertEquals(DayPart.Night, DayPart.of(0))
        assertEquals(DayPart.Night, DayPart.of(4))
        assertEquals(DayPart.Morning, DayPart.of(5))
        assertEquals(DayPart.Afternoon, DayPart.of(12))
        assertEquals(DayPart.Evening, DayPart.of(21))
        assertEquals(DayPart.LateEvening, DayPart.of(22))
        assertEquals(DayPart.LateEvening, DayPart.of(23))
        assertEquals(24, DayPart.entries.sumOf { it.hours.count() })
    }

    @Test
    fun busiestDayAndPart() {
        val timing = ListeningTiming.of(
            listOf(listen(sundayEvening), listen(sundayEvening.plusMinutes(10)), listen(sundayEvening.minusDays(1).withHour(9))),
            zone,
        )
        assertEquals(DayOfWeek.SUNDAY, timing.busiestDay)
        assertEquals(DayPart.Evening, timing.busiestPart())
        assertEquals(DayPart.Morning, timing.busiestPart(DayOfWeek.SATURDAY))
        assertNull(ListeningTiming.of(emptyList(), zone).busiestDay)
        assertNull(ListeningTiming.of(emptyList(), zone).busiestPart())
    }

    @Test
    fun startedAtFiltersByDayAndHours() {
        val listen = listen(sundayEvening)
        assertTrue(listen.startedAt(zone, DayOfWeek.SUNDAY, DayPart.Evening.hours))
        assertTrue(listen.startedAt(zone, null, null))
        assertTrue(!listen.startedAt(zone, DayOfWeek.MONDAY, null))
        assertTrue(!listen.startedAt(zone, null, DayPart.Morning.hours))
    }

    @Test
    fun shorterPeriodsAskForFewerListens() {
        assertTrue(StatsPeriod.Days30.timingThreshold() < StatsPeriod.Months12.timingThreshold())
        assertTrue(StatsPeriod.Months12.timingThreshold() < StatsPeriod.All.timingThreshold())
    }
}
