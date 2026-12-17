package com.ilsecondodasinistra.discography.core.data.discogs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiscogsUrlTest {
    @Test
    fun releaseUrl() {
        assertEquals(DiscogsRef.Release(1793102), DiscogsRef.parse("https://www.discogs.com/release/1793102-The-Alan-Parsons-Project-Tales-Of-Mystery"))
    }

    @Test
    fun localizedUrlAndSharedMessage() {
        assertEquals(
            DiscogsRef.Release(32239494),
            DiscogsRef.parse("Guarda questo disco! https://www.discogs.com/it/release/32239494-Archive-You-All-Look-The-Same-To-Me?x=1"),
        )
    }

    @Test
    fun masterUrl() {
        assertEquals(DiscogsRef.Master(5555), DiscogsRef.parse("discogs.com/master/5555-Foo"))
    }

    @Test
    fun otherTextIsNotADiscogsUrl() {
        assertNull(DiscogsRef.parse("https://example.com/release/123"))
        assertNull(DiscogsRef.parse("https://www.discogs.com/artist/194-Various"))
    }
}
