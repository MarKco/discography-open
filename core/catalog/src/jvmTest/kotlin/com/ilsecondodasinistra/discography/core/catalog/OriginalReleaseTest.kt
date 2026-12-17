package com.ilsecondodasinistra.discography.core.catalog

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OriginalReleaseTest {
    @Test
    fun aReissueDateIsNeverTheOriginalOne() {
        // Battisti "Vol. 4": master 1971, pressing 2018-10-19.
        assertEquals("1971", OriginalRelease.resolve(1971, "2018-10-19"))
    }

    @Test
    fun theOwnPressingCountsWhenItIsFromTheFirstYear() {
        assertEquals("1973-03-28", OriginalRelease.resolve(1973, "1973-03-28"))
        assertEquals("1973-03", OriginalRelease.resolve(1973, "1973-03-00"))
    }

    @Test
    fun brainzWinsOverDiscogsAtTheSamePrecision() {
        assertEquals("1973-03-24", OriginalRelease.resolve(1973, "1973-03-28", brainzDate = "1973-03-24", mainReleaseDate = "1973-03-27"))
    }

    @Test
    fun aMorePreciseDateThatAgreesRefinesTheWinner() {
        assertEquals("1973-03-28", OriginalRelease.resolve(1973, "2014-01-01", brainzDate = "1973-03", mainReleaseDate = "1973-03-28"))
        assertEquals("1973-03-28", OriginalRelease.resolve(1973, null, brainzDate = "1973", mainReleaseDate = "1973-03-28"))
    }

    @Test
    fun aMorePreciseDateThatDisagreesDoesNot() {
        assertEquals("1973-03", OriginalRelease.resolve(1973, null, brainzDate = "1973-03", mainReleaseDate = "1973-05-28"))
    }

    @Test
    fun candidatesOfAnotherYearAreIgnored() {
        assertEquals("1975-09-12", OriginalRelease.resolve(1975, "2011-05-05", brainzDate = "1976-01-01", mainReleaseDate = "1975-09-12"))
        assertEquals("1975", OriginalRelease.resolve(1975, "2011-05-05", mainReleaseDate = "2011-05-05"))
    }

    @Test
    fun withoutMasterTheOwnReleaseIsTheOriginal() {
        assertEquals("1999-06-01", OriginalRelease.resolve(null, "1999-06-01"))
        assertEquals("1999", OriginalRelease.resolve(null, "1999"))
        assertNull(OriginalRelease.resolve(null, null))
    }

    @Test
    fun cleanReadsDiscogsAndMusicBrainzDates() {
        assertEquals("1976", OriginalRelease.clean("1976"))
        assertEquals("1976-06", OriginalRelease.clean("1976-06-00"))
        assertEquals("1976-06", OriginalRelease.clean("1976-06"))
        assertEquals("1976", OriginalRelease.clean("1976-00-00"))
        assertEquals("1976-06-12", OriginalRelease.clean("1976-06-12"))
        assertNull(OriginalRelease.clean(""))
        assertNull(OriginalRelease.clean("0000-00-00"))
        assertNull(OriginalRelease.clean(null))
    }

    @Test
    fun readsTheFirstReleaseDateOfTheLinkedReleaseGroup() {
        val response = Json.parseToJsonElement(
            """{"relations":[{"type":"discogs","release_group":{"first-release-date":"1973-03-24","title":"The Dark Side of the Moon"}}],"resource":"x"}""",
        ).jsonObject
        assertEquals("1973-03-24", MusicBrainz.firstReleaseDate(response))
        assertNull(MusicBrainz.firstReleaseDate(Json.parseToJsonElement("""{"relations":[{"release_group":{"first-release-date":""}}]}""").jsonObject))
        assertEquals(
            "https://musicbrainz.org/ws/2/url?resource=https%3A%2F%2Fwww.discogs.com%2Fmaster%2F10362&inc=release-group-rels&fmt=json",
            MusicBrainz.releaseGroupByMasterUrl(10362),
        )
    }
}
