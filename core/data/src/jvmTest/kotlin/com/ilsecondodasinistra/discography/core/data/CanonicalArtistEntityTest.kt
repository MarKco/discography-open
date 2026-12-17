package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.ArtistCreditDto
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CanonicalArtistEntityTest {
    private val battiato = RecordDto(
        instanceKey = "1", releaseId = 1, title = "L'era del cinghiale bianco", artistsDisplay = "Battiato",
        artists = listOf(ArtistCreditDto(114390, "Franco Battiato", "Battiato")),
        formatDisplay = "LP", catalogNumber = "", labelDisplay = "", folder = "Uncategorized", dateAdded = "a",
    )

    @Test
    fun theListShowsTheMainNameAndTheCoverNameIsStillSearchable() {
        val entity = battiato.toEntity("{}")
        assertEquals("Franco Battiato", entity.artist)
        assertTrue("battiato" in entity.searchText)
        assertTrue("franco battiato" in entity.searchText)
    }

    @Test
    fun theDetailKeepsTheCoverTextAndShowsMainNamesInTheChips() {
        val model = battiato.toEntity("{}").toModel(battiato)
        assertEquals("Battiato", model.coverArtist)
        assertEquals(listOf("Franco Battiato"), model.artists.map { it.name })
    }
}

class CatalogRowsArtistNameTest {
    private fun record(key: String, creditName: String) = RecordDto(
        instanceKey = key, releaseId = key.toLong(), title = "T", artistsDisplay = creditName,
        artists = listOf(ArtistCreditDto(283122, creditName, creditName)),
        formatDisplay = "LP", catalogNumber = "", labelDisplay = "", folder = "Uncategorized", dateAdded = "a",
    )

    @Test
    fun theArtistsOwnNameWinsOverTheSpellingOfEachRelease() {
        val rows = CatalogRows.build(
            records = listOf(record("1", "Herbert von Karajan"), record("2", "Herbert Von Karajan")),
            artistDetails = listOf(com.ilsecondodasinistra.discography.core.catalog.ArtistDto(283122, "Herbert von Karajan")),
            json = kotlinx.serialization.json.Json,
        )
        assertEquals(listOf("Herbert von Karajan", "Herbert von Karajan"), rows.records.map { it.artist })
    }
}

class CreditOverrideRowsTest {
    private fun record(releaseId: Long) = RecordDto(
        instanceKey = "$releaseId", releaseId = releaseId, title = "T", artistsDisplay = "The Mothers",
        artists = listOf(ArtistCreditDto(286086, "The Mothers")),
        formatDisplay = "LP", catalogNumber = "", labelDisplay = "", folder = "Uncategorized", dateAdded = "a",
    )

    @Test
    fun overNiteSensationIsCreditedToZappaAndTheMothers() {
        val rows = CatalogRows.build(listOf(record(8890266)), emptyList(), kotlinx.serialization.json.Json)
        val entity = rows.records.single()
        assertEquals("Frank Zappa And The Mothers", entity.artist)
        assertEquals(setOf(92623L, 286086L), rows.links.filter { it.isMain }.map { it.artistId }.toSet())
        // The cover text stays what Discogs says; the cover name of the band is searchable.
        assertEquals("The Mothers", entity.toModel(record(8890266)).coverArtist)
        assertTrue("mothers of invention" in entity.searchText)
    }

    @Test
    fun theGrandWazooGetsTheSameCredits() {
        val rows = CatalogRows.build(listOf(record(5002942)), emptyList(), kotlinx.serialization.json.Json)
        assertEquals("Frank Zappa And The Mothers", rows.records.single().artist)
        assertEquals(setOf(92623L, 286086L), rows.links.filter { it.isMain }.map { it.artistId }.toSet())
    }

    @Test
    fun otherReleasesOfTheBandAreUntouched() {
        val rows = CatalogRows.build(listOf(record(1)), emptyList(), kotlinx.serialization.json.Json)
        assertEquals("The Mothers", rows.records.single().artist)
        assertEquals(listOf(286086L), rows.links.filter { it.isMain }.map { it.artistId })
    }
}
