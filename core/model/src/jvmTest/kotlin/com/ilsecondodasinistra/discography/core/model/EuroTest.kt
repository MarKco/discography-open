package com.ilsecondodasinistra.discography.core.model

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EuroTest {
    @Test
    fun formatsWithTwoDecimalsAndTheEuroSign() {
        assertEquals("12,50 €", formatEuro(1250))
        assertEquals("0,00 €", formatEuro(0))
        assertEquals("0,74 €", formatEuro(74))
        assertEquals("1.234,00 €", formatEuro(123400))
    }

    @Test
    fun parsesWhatAPersonTypes() {
        assertEquals(1200, parseEuroCents("12"))
        assertEquals(1250, parseEuroCents("12,5"))
        assertEquals(1250, parseEuroCents("12.50"))
        assertEquals(1250, parseEuroCents("€ 12,50"))
        assertEquals(1250, parseEuroCents(" 12,50 € "))
        assertEquals(5, parseEuroCents("0,05"))
        assertEquals(0, parseEuroCents("0"))
    }

    @Test
    fun rejectsWhatIsNotAnAmount() {
        for (text in listOf("", "  ", "abc", "-5", "12,345", "12,", ",5", "1,2,3", "12 euro"))
            assertNull(text, parseEuroCents(text))
    }

    @Test
    fun partialDatesShowOnlyWhatTheyKnow() {
        assertEquals("17 aprile 2016", PartialDate(2016, 4, 17).format())
        assertEquals("aprile 2016", PartialDate(2016, 4).format())
        assertEquals("2016", PartialDate(2016).format())
        assertEquals("1 gennaio 2020", PartialDate(2020, 1, 1).format(Locale.ITALIAN))
    }
}
