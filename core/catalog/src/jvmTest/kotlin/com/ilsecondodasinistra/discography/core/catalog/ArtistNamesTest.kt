package com.ilsecondodasinistra.discography.core.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtistNamesTest {
    private fun record(display: String, vararg credits: ArtistCreditDto) = RecordDto(
        instanceKey = "1", releaseId = 1, title = "T", artistsDisplay = display, artists = credits.toList(),
        formatDisplay = "LP", catalogNumber = "", labelDisplay = "", folder = "Uncategorized", dateAdded = "a",
    )

    private fun credit(id: Long, name: String, anv: String? = null, join: String? = null) = ArtistCreditDto(id, name, anv, join)

    @Test
    fun theCoverNameGivesWayToTheMainName() {
        assertEquals("Franco Battiato", record("Battiato", credit(114390, "Franco Battiato", "Battiato")).canonicalArtists())
        assertEquals("Fabrizio De André", record("Fabrizio De Andre'", credit(660740, "Fabrizio De André", "Fabrizio De Andre'")).canonicalArtists())
    }

    @Test
    fun aCreditWithoutVariationIsUnchanged() {
        assertEquals("Francesco Guccini", record("Francesco Guccini", credit(490256, "Francesco Guccini")).canonicalArtists())
    }

    @Test
    fun severalArtistsKeepTheirJoins() {
        val r = record("Guccini, De Gregori & Dalla", credit(1, "Francesco Guccini", "Guccini", ","), credit(2, "Francesco De Gregori", "De Gregori", "&"), credit(3, "Lucio Dalla", "Dalla"))
        assertEquals("Francesco Guccini, Francesco De Gregori & Lucio Dalla", r.canonicalArtists())
    }

    @Test
    fun anIdCreditedSeveralTimesKeepsTheCoverNames() {
        val r = record(
            "Kevin Douglas, Claudio Rocchi",
            credit(7140136, "Dasanudasa", "Kevin Douglas", ","), credit(7140136, "Dasanudasa", "Claudio Rocchi"),
        )
        assertEquals("Kevin Douglas, Claudio Rocchi", r.canonicalArtists())
        assertEquals("Kevin Douglas", r.shownName(r.artists[0]))
    }

    @Test
    fun withoutCreditsTheCoverTextStays() {
        assertEquals("Various", record("Various").canonicalArtists())
    }

    @Test
    fun joinFormat() {
        assertEquals("A, B & C", joinArtistCredits(listOf("A" to ",", "B" to "&", "C" to null)))
    }
}
