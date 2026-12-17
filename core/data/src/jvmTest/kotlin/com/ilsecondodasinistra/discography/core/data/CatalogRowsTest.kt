package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.ArtistCreditDto
import com.ilsecondodasinistra.discography.core.catalog.ArtistDto
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogRowsTest {
    private val record = RecordDto(
        instanceKey = "1", releaseId = 1, title = "T", artistsDisplay = "A", artists = listOf(ArtistCreditDto(7, "A")),
        formatDisplay = "LP", catalogNumber = "", labelDisplay = "", folder = "", dateAdded = "2020-01-01",
    )

    @Test
    fun theArtistMusicBrainzWasAskedAboutWinsOverTheOneThatWasNot() {
        val fromCatalog = ArtistDto(7, "A", country = "GB", type = "Group", beginYear = 1965, brainzChecked = true)
        val fromAddedRecord = ArtistDto(7, "A", profile = "bio")
        listOf(listOf(fromCatalog, fromAddedRecord), listOf(fromAddedRecord, fromCatalog)).forEach { details ->
            val artist = CatalogRows.build(listOf(record), details, Json).artists.single()
            assertEquals("GB", artist.country)
            assertTrue(artist.brainzChecked)
        }
    }

    @Test
    fun anArtistWithoutDetailsIsNotChecked() {
        val artist = CatalogRows.build(listOf(record), emptyList(), Json).artists.single()
        assertEquals(false, artist.brainzChecked)
    }
}
