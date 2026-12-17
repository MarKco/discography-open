package com.ilsecondodasinistra.discography.core.data.listening

import com.ilsecondodasinistra.discography.core.model.Listen
import com.ilsecondodasinistra.discography.core.model.chartWorthy
import com.ilsecondodasinistra.discography.core.model.monthlySeries
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthlySeriesTest {

    private val zone = ZoneOffset.UTC

    private fun listen(date: String, weight: Float = 1f) = Listen(
        id = 0, releaseId = 1, instanceKey = "1",
        startedAt = LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli(),
        endedAt = 0, listenedMs = 0, durationMs = 0, weight = weight, manual = false,
    )

    @Test
    fun `months from first listen to today with gaps and half listens`() {
        val series = listOf(listen("2026-07-03"), listen("2026-07-20", 0.5f), listen("2026-09-01"))
            .monthlySeries(zone, LocalDate.parse("2026-10-02"))
        assertEquals((7..10).map { YearMonth.of(2026, it) }, series.map { it.month })
        assertEquals(listOf(1.5f, 0f, 1f, 0f), series.map { it.value })
    }

    @Test
    fun `chart needs three listens in two months`() {
        assertFalse(listOf(listen("2026-07-03"), listen("2026-07-04"), listen("2026-07-05")).chartWorthy(zone))
        assertTrue(listOf(listen("2026-07-03"), listen("2026-07-04"), listen("2026-08-05")).chartWorthy(zone))
    }
}
