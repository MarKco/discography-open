package com.ilsecondodasinistra.discography.core.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogRemovalTest {
    private fun record(key: String, release: Long, vararg artists: Long, credit: Long? = null) = RecordDto(
        instanceKey = key, releaseId = release, title = "T$release", artistsDisplay = "A", formatDisplay = "LP",
        artists = artists.map { ArtistCreditDto(it, "A$it") },
        tracklist = listOfNotNull(credit?.let { TrackDto("A1", "track", "x", credits = listOf(CreditDto(it, "C$it", null, "Guitar"))) }),
        catalogNumber = "", labelDisplay = "", folder = "", dateAdded = "",
    )

    private fun artist(id: Long) = ArtistDto(id, "A$id")

    private val bundle = CatalogBundle(
        1, "now",
        listOf(record("1", 1, 10), record("2", 2, 11, 12), record("2-2", 2, 11, 12), record("3", 3, 12, credit = 13)),
        listOf(10L, 11L, 12L, 13L).map(::artist),
        listOf(MarketDto(1, "2026-10-05", mapOf("NM" to 100)), MarketDto(3, "2026-10-05", mapOf("NM" to 200))),
    )

    @Test
    fun everyCopyOfTheReleaseGoesWithItsPricesAndTheArtistsNobodyElseUses() {
        val result = CatalogRemoval.remove(bundle, setOf(2))
        assertEquals(listOf("1", "3"), result.bundle.records.map { it.instanceKey })
        assertEquals(listOf("2", "2-2"), result.removedRecords.map { it.instanceKey })
        // 11 only on the removed release; 12 is still a main artist of release 3.
        assertEquals(listOf(11L), result.removedArtists.map { it.id })
        assertEquals(setOf(10L, 12L, 13L), result.bundle.artists.map { it.id }.toSet())
        assertEquals(listOf(1L, 3L), result.bundle.market.map { it.releaseId })
    }

    @Test
    fun creditsOnTracksCountAsUseAndPricesOfTheReleaseAreDropped() {
        val result = CatalogRemoval.remove(bundle, setOf(3, 1))
        assertEquals(setOf(11L, 12L), result.bundle.artists.map { it.id }.toSet())
        assertEquals(setOf(10L, 13L), result.removedArtists.map { it.id }.toSet())
        assertTrue(result.bundle.market.isEmpty())
    }

    @Test
    fun anUnknownReleaseChangesNothing() {
        val result = CatalogRemoval.remove(bundle, setOf(99))
        assertEquals(bundle, result.bundle)
        assertTrue(result.removedRecords.isEmpty())
    }
}
