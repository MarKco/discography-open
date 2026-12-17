package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PartialDateTest {
    @Test
    fun roundTripsAtEveryPrecision() {
        for (text in listOf("2016", "2016-03", "2016-03-17")) assertEquals(text, PartialDate.parse(text)?.toString())
    }

    @Test
    fun rejectsInvalidDates() {
        for (text in listOf("", "16", "2016-13", "2016-02-30", "2016-3", "2016-03-1", "abcd", "2016-00"))
            assertNull(text, PartialDate.parse(text))
    }

    @Test
    fun coversTheWholePeriod() {
        assertEquals(LocalDate.of(2016, 1, 1), PartialDate(2016).start)
        assertEquals(LocalDate.of(2016, 12, 31), PartialDate(2016).end)
        assertEquals(LocalDate.of(2016, 2, 29), PartialDate(2016, 2).end)
        assertEquals(LocalDate.of(2016, 3, 17), PartialDate(2016, 3, 17).end)
    }

    @Test
    fun sortsByTimeThenPrecision() {
        val sorted = listOf(PartialDate(2016, 3, 1), PartialDate(2015), PartialDate(2016, 3), PartialDate(2016)).sorted()
        assertEquals(listOf("2015", "2016", "2016-03", "2016-03-01"), sorted.map { it.toString() })
    }

    @Test
    fun onlyAFullDateIsExact() {
        assertTrue(PartialDate(2016, 3, 17).isExact)
        assertTrue(!PartialDate(2016, 3).isExact)
    }
}
