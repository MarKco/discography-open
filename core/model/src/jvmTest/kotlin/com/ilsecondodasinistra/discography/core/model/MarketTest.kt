package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketTest {
    private val day = LocalDate.of(2026, 10, 5)

    private fun snapshot(prices: Map<MediaCondition, Int> = emptyMap(), lowest: Int? = null) =
        MarketSnapshot(1, day, prices, lowest, forSale = 3)

    @Test
    fun conditionsAreReadFromTheDiscogsNames() {
        assertEquals(MediaCondition.Mint, MediaCondition.fromDiscogs("Mint (M)"))
        assertEquals(MediaCondition.NearMint, MediaCondition.fromDiscogs("Near Mint (NM or M-)"))
        assertEquals(MediaCondition.VeryGoodPlus, MediaCondition.fromDiscogs("Very Good Plus (VG+)"))
        assertEquals(MediaCondition.VeryGood, MediaCondition.fromDiscogs("Very Good (VG)"))
        assertEquals(MediaCondition.GoodPlus, MediaCondition.fromDiscogs("Good Plus (G+)"))
        assertEquals(MediaCondition.Good, MediaCondition.fromDiscogs("Good (G)"))
        assertEquals(MediaCondition.Fair, MediaCondition.fromDiscogs("Fair (F)"))
        assertEquals(MediaCondition.Poor, MediaCondition.fromDiscogs("Poor (P)"))
        assertNull(MediaCondition.fromDiscogs(null))
        assertNull(MediaCondition.fromDiscogs("Generic"))
    }

    @Test
    fun theSuggestedPriceOfTheCopyConditionWins() {
        val value = snapshot(mapOf(MediaCondition.VeryGood to 392, MediaCondition.NearMint to 741), lowest = 586)
            .valueFor(MediaCondition.NearMint).orFail()
        assertEquals(741, value.cents)
        assertEquals(MarketSource.Suggested, value.source)
        assertEquals(MediaCondition.NearMint, value.condition)
    }

    @Test
    fun aCopyWithoutConditionIsPricedAsVeryGoodPlus() {
        val value = snapshot(mapOf(MediaCondition.VeryGoodPlus to 567, MediaCondition.NearMint to 741)).valueFor(null).orFail()
        assertEquals(567, value.cents)
        assertEquals(MediaCondition.VeryGoodPlus, value.condition)
    }

    @Test
    fun theLowestPriceIsTheFallbackWithoutASuggestion() {
        val value = snapshot(emptyMap(), lowest = 586).valueFor(MediaCondition.VeryGood).orFail()
        assertEquals(586, value.cents)
        assertEquals(MarketSource.LowestForSale, value.source)
        assertNull(value.condition)
    }

    @Test
    fun noValueWithoutSuggestionsAndWithoutAPriceForSale() {
        assertNull(snapshot().valueFor(MediaCondition.NearMint))
    }

    @Test
    fun aBargainSavesTheDifferenceWithAPercentage() {
        val bargain = comparePrice(paidCents = 500, valueCents = 1000).orFail()
        assertEquals(500, bargain.savedCents)
        assertEquals(50, bargain.percent)
        assertTrue(bargain.isBargain)
        assertFalse(bargain.isRipOff)
    }

    @Test
    fun payingMoreThanTheMarketIsARipOff() {
        val ripOff = comparePrice(paidCents = 2500, valueCents = 2000).orFail()
        assertEquals(-500, ripOff.savedCents)
        assertEquals(-25, ripOff.percent)
        assertTrue(ripOff.isRipOff)
    }

    @Test
    fun payingTheMarketPriceIsNeither() {
        val even = comparePrice(1000, 1000).orFail()
        assertFalse(even.isBargain)
        assertFalse(even.isRipOff)
        assertNull(comparePrice(100, 0))
    }
}
