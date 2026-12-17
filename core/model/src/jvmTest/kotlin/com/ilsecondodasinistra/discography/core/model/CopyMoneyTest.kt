package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CopyMoneyTest {
    private fun copy(paidCents: Int, valueCents: Int, hideRipOffs: Boolean) = CopyMoney(
        Purchase("1", 1, PurchaseKind.Purchased, null, null, paidCents, emptySet()),
        MarketValue(valueCents, MarketSource.Suggested, MediaCondition.VeryGoodPlus, LocalDate.of(2026, 10, 1)),
        hideRipOffs,
    )

    @Test
    fun savingIsValueMinusPrice() {
        assertEquals(500, copy(1000, 1500, false).savedCents)
        assertEquals(-500, copy(2000, 1500, false).savedCents)
    }

    @Test
    fun hiddenRipOffHasNoSaving() {
        assertNull(copy(2000, 1500, true).savedCents)
    }

    @Test
    fun hidingKeepsBargainsAndEvenCopies() {
        assertEquals(500, copy(1000, 1500, true).savedCents)
        assertEquals(0, copy(1500, 1500, true).savedCents)
    }
}
