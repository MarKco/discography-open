package com.ilsecondodasinistra.discography.core.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class CleanMarkupTest {
    private val mapper = DiscogsMapper(mapOf(123L to "Brian Eno"))

    @Test
    fun linksByIdLeaveNoBareNumber() {
        assertEquals("Same as on but louder.", mapper.cleanMarkup("Same as on [r=1349863] but louder."))
        assertEquals("As opposed to.", mapper.cleanMarkup("As opposed to [m=13506544]."))
        assertEquals("A seminal album, the.", mapper.cleanMarkup("A seminal album, the [m406634]."))
        assertEquals("(printing credit, same as on)", mapper.cleanMarkup("(printing credit, same as on [r=1349863])"))
    }

    @Test
    fun artistsAreNamedAndHomonymsLoseTheirNumber() {
        assertEquals("With Brian Eno and Area.", mapper.cleanMarkup("With [a123] and [a=Area (6)]."))
        assertEquals("Split of and after.", mapper.cleanMarkup("Split of [a999] and after."))
    }

    @Test
    fun tagsAreCaseInsensitiveAndNest() {
        assertEquals("Neil Young and ELO", mapper.cleanMarkup("[A=Neil Young] and [L=ELO]"))
        assertEquals("See In The Court Of The Crimson King now", mapper.cleanMarkup("See [url=https://www.discogs.com/master/406634][i]In The Court Of The Crimson King[/i][/url] now"))
        assertEquals("bold and italic", mapper.cleanMarkup("[b]bold[/b] and [I]italic[/I]"))
    }
}
