package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PurchaseInputTest {
    @Test
    fun aMonthWithoutAYearIsAnError() {
        assertTrue(PurchaseInput(month = 3).dateError)
        assertTrue(PurchaseInput(month = 3, day = "5").dateError)
        assertTrue(PurchaseInput(day = "5").dateError)
        assertNull(PurchaseInput(month = 3).date)
    }

    @Test
    fun aValidDateKeepsItsPrecision() {
        assertEquals(PartialDate(2016), PurchaseInput(year = "2016").date)
        assertEquals(PartialDate(2016, 3), PurchaseInput(year = "2016", month = 3).date)
        assertEquals(PartialDate(2016, 3, 17), PurchaseInput(year = "2016", month = 3, day = "17").date)
        assertFalse(PurchaseInput(year = "2016", month = 3, day = "17").dateError)
    }

    @Test
    fun impossibleDatesAreErrors() {
        assertTrue(PurchaseInput(year = "2016", month = 2, day = "30").dateError)
        assertTrue(PurchaseInput(year = "2016", month = 2, day = "0").dateError)
        assertTrue(PurchaseInput(year = "20").dateError)
        assertTrue(PurchaseInput(year = "2016", month = 0, day = "5").dateError)
    }

    @Test
    fun noDateAtAllIsFine() {
        assertFalse(PurchaseInput().dateError)
        assertNull(PurchaseInput().date)
    }

    @Test
    fun aPriceMustBeAnAmountButOnlyForAPurchase() {
        assertTrue(PurchaseInput(price = "abc").priceError)
        assertFalse(PurchaseInput(price = "12,50").priceError)
        assertFalse(PurchaseInput(kind = PurchaseKind.Gift, price = "abc").priceError)
        assertNull(PurchaseInput(kind = PurchaseKind.Gift, price = "12").toEdit().priceCents)
        assertEquals(1250, PurchaseInput(price = "12,50").toEdit().priceCents)
    }

    @Test
    fun theDefaultFormIsUntouchedUntilSomethingChanges() {
        assertTrue(PurchaseInput().isUntouched)
        assertFalse(PurchaseInput(kind = PurchaseKind.Gift).isUntouched)
        assertFalse(PurchaseInput(shop = "Marte").isUntouched)
        assertFalse(PurchaseInput(price = "5").isUntouched)
    }

    @Test
    fun todayFillsTheWholeDate() {
        val input = PurchaseInput().withToday(LocalDate.of(2026, 10, 5))
        assertEquals(PartialDate(2026, 10, 5), input.date)
        assertFalse(input.isUntouched)
    }

    @Test
    fun theFormStartsFromAnExistingPurchase() {
        val purchase = Purchase("1", 1, PurchaseKind.Purchased, Shop(1, "Amazon"), PartialDate(2022, 1), 2804, emptySet())
        val input = PurchaseInput.from(purchase)
        assertEquals("Amazon", input.shop)
        assertEquals("2022", input.year)
        assertEquals(1, input.month)
        assertEquals("28,04", input.price)
        assertEquals(purchase.priceCents, input.toEdit().priceCents)
    }

    @Test
    fun `a day that is not a number is an error, spaces are fine`() {
        assertTrue(PurchaseInput(year = "2016", month = 3, day = "3a").dateError)
        val spaced = PurchaseInput(year = " 2016", month = 3, day = " 5 ")
        assertFalse(spaced.dateError)
        assertEquals(PartialDate(2016, 3, 5), spaced.date)
    }
}
