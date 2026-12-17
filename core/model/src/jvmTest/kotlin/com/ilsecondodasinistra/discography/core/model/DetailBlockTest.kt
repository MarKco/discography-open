package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DetailBlockTest {
    @Test
    fun defaultOrderIsTheOneAgreedWithTheOwner() {
        assertEquals(
            listOf(
                DetailBlock.MyCopy, DetailBlock.Tracklist, DetailBlock.Purchase, DetailBlock.Listening,
                DetailBlock.Timing, DetailBlock.Radar, DetailBlock.Credits, DetailBlock.Edition,
            ),
            decodeDetailOrder(null),
        )
        assertEquals(DetailBlock.entries, decodeDetailOrder(""))
    }

    @Test
    fun savedOrderIsKept() {
        val order = DetailBlock.entries.reversed()
        assertEquals(order, decodeDetailOrder(order.encodeDetailOrder()))
    }

    @Test
    fun unknownDroppedRepeatsIgnoredMissingAppended() {
        assertEquals(
            listOf(DetailBlock.Listening, DetailBlock.MyCopy, DetailBlock.Tracklist, DetailBlock.Purchase, DetailBlock.Timing, DetailBlock.Radar, DetailBlock.Credits, DetailBlock.Edition),
            decodeDetailOrder("Listening,Nope,MyCopy,Listening"),
        )
    }
}
