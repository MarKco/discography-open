package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeTabTest {
    @Test
    fun missingValueGivesTheDefaultOrder() {
        assertEquals(HomeTab.entries, decodeTabOrder(null))
        assertEquals(HomeTab.entries, decodeTabOrder(""))
    }

    @Test
    fun savedOrderIsKept() {
        val order = listOf(HomeTab.Spending, HomeTab.Collection, HomeTab.Stats, HomeTab.Random, HomeTab.Overview, HomeTab.Statistics)
        assertEquals(order, decodeTabOrder(order.encodeTabOrder()))
    }

    @Test
    fun unknownDroppedRepeatsIgnoredMissingAppended() {
        assertEquals(
            listOf(HomeTab.Stats, HomeTab.Collection, HomeTab.Random, HomeTab.Spending, HomeTab.Overview, HomeTab.Statistics),
            decodeTabOrder("Stats,Nope,Collection,Stats"),
        )
    }
}
