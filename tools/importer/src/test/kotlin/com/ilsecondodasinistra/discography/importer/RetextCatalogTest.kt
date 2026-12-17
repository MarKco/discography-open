package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.ArtistDto
import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame

class RetextCatalogTest {
    private fun record(id: Long, key: String, notes: String?) =
        RecordDto(instanceKey = key, releaseId = id, title = "T$id", artistsDisplay = "A", releaseNotes = notes, formatDisplay = "", catalogNumber = "", labelDisplay = "", folder = "", dateAdded = "")

    private val bundle = CatalogBundle(
        version = 1,
        generatedAt = "then",
        records = listOf(record(1, "1", "same as on 1349863 [url=http://x][i]Title[/i][/url]"), record(2, "2", "kept"), record(1, "1-2", "old")),
        artists = listOf(ArtistDto(10, "Zappa", profile = "[A=Neil Young] and [a=Area (6)]"), ArtistDto(11, "Nobody", profile = "[b]kept[/b]")),
    )

    private val releases = mapOf(1L to parse("""{"id":1,"notes":"same as on [r1349863] [url=http://x][i]Title[/i][/url]"}"""))
    private val artists = mapOf(10L to parse("""{"id":10,"profile":"[A=Neil Young] and [a=Area (6)]"}"""))

    @Test
    fun cleansTextsFromTheCacheAndNothingElse() {
        val out = retextBundle(bundle, { releases[it] }, { artists[it] })
        assertEquals("same as on Title", out.records[0].releaseNotes)
        assertEquals("Neil Young and Area", out.artists[0].profile)
        assertEquals(bundle.records[0].copy(releaseNotes = "same as on Title"), out.records[0])
        assertEquals(bundle.records[1], out.records[1])
        assertEquals(bundle.artists[1], out.artists[1])
        assertEquals("then", out.generatedAt)
    }

    @Test
    fun copiesOfTheSameReleaseGetTheSameText() {
        val out = retextBundle(bundle, { releases[it] }, { artists[it] })
        assertEquals(out.records[0].releaseNotes, out.records[2].releaseNotes)
    }

    @Test
    fun isIdempotent() {
        val once = retextBundle(bundle, { releases[it] }, { artists[it] })
        assertEquals(once, retextBundle(once, { releases[it] }, { artists[it] }))
    }

    @Test
    fun aReleaseWithoutNotesLosesThemLikeTheBuildWouldDo() {
        val out = retextBundle(bundle, { parse("""{"id":$it}""") }, { null })
        assertNull(out.records[0].releaseNotes)
    }

    @Test
    fun withoutCacheEverythingStaysAsIs() {
        val out = retextBundle(bundle, { null }, { null })
        assertSame(bundle.records[0], out.records[0])
        assertEquals(bundle, out)
    }
}
