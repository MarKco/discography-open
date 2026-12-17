package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RarityTest {
    private fun community(have: Int?, want: Int? = 0) = Community(null, null, have, want)

    @Test
    fun casualFollowsHowManyOwnIt() {
        fun of(have: Int?) = RarityScale.of(community(have), RarityMode.Casual)
        assertEquals(Rarity.VeryRare, of(0))
        assertEquals(Rarity.VeryRare, of(29))
        assertEquals(Rarity.Rare, of(30))
        assertEquals(Rarity.Scarce, of(100))
        assertEquals(Rarity.Uncommon, of(250))
        assertEquals(Rarity.Common, of(1500))
        assertEquals(Rarity.Unknown, of(null))
        assertEquals(Rarity.Unknown, RarityScale.of(null, RarityMode.Casual))
    }

    @Test
    fun collectorFollowsWantForEachCopyOwned() {
        fun of(have: Int, want: Int) = RarityScale.of(community(have, want), RarityMode.Collector)
        assertEquals(Rarity.VeryRare, of(19, 301))
        assertEquals(Rarity.Rare, of(100, 60))
        assertEquals(Rarity.Scarce, of(100, 30))
        assertEquals(Rarity.Uncommon, of(100, 15))
        assertEquals(Rarity.Common, of(1000, 10))
        // nobody owns it: the ratio doesn't divide by zero
        assertEquals(Rarity.VeryRare, of(0, 2))
        assertEquals(Rarity.Unknown, RarityScale.of(community(10, null), RarityMode.Collector))
    }
}
