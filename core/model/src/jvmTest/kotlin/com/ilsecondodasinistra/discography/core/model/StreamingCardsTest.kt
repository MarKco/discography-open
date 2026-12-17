package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamingCardsTest {
    private val toggles = setOf(StreamingCards.offId("trend"), StreamingCards.onId("calendar"), "stats.timing", "tl:stats.timeline:x")

    @Test
    fun withTheSwitchOnACardCountsLastfmUnlessItLeftItOut() {
        assertFalse(StreamingCards.enabledFor("trend", global = true, toggles = toggles))
        assertTrue(StreamingCards.enabledFor("calendar", global = true, toggles = toggles))
        assertTrue(StreamingCards.enabledFor("gender", global = true, toggles = toggles))
    }

    @Test
    fun withTheSwitchOffOnlyTheCardsThatAskedForItCountLastfm() {
        assertTrue(StreamingCards.enabledFor("calendar", global = false, toggles = toggles))
        assertFalse(StreamingCards.enabledFor("trend", global = false, toggles = toggles))
        assertFalse(StreamingCards.enabledFor("gender", global = false, toggles = toggles))
    }

    @Test
    fun theCardsThatDifferFromTheSwitchDependOnItsState() {
        assertEquals(setOf("trend"), StreamingCards.differing(global = true, toggles = toggles))
        assertEquals(setOf("calendar"), StreamingCards.differing(global = false, toggles = toggles))
    }

    @Test
    fun onlyAnIdOfACardCountingWithTheSwitchOffMakesTheHistoryNeeded() {
        assertTrue(StreamingCards.anyOn(toggles))
        assertFalse(StreamingCards.anyOn(setOf(StreamingCards.offId("trend"), "stats.timing")))
    }

    @Test
    fun clearingTakesOnlyTheseIds() {
        assertEquals(setOf("stats.trend.nostream", "stats.calendar.stream"), StreamingCards.ids(toggles))
    }
}
