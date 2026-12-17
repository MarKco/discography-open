package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.model.translationRows
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TranslationRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val catalogDir = File("src/main/assets/catalog")

    private fun write(path: String, text: String) = File(folder.root, path).apply { parentFile.mkdirs() }.writeText(text)

    @Test
    fun aTranslationIsReadPerTrack() = runBlocking {
        write("translations/10.json", """{"A1":{"versions":[{"label":"Documento","title":"In alto","chunks":[{"from":0,"n":2,"it":["uno","due"],"notes":[{"on":"uno","text":"nota"}]},{"from":3,"it":["tre"]}],"notes":[{"text":"del titolo"}]},{"label":"Blog","title":"Su","chunks":[{"from":0,"it":["x"]}]}]}}""")
        val versions = TranslationRepository(FolderCatalog(folder.root), fakeSongTextDao()).of(10).getValue("A1")
        assertEquals(listOf("Documento", "Blog"), versions.map { it.label })
        val t = versions.first()
        assertEquals("In alto", t.title)
        assertEquals(listOf(0 to 2, 3 to 1), t.chunks.map { it.from to it.count })
        assertEquals(listOf("del titolo", "nota"), t.allNotes.map { it.text })
        assertTrue(TranslationRepository(FolderCatalog(folder.root), fakeSongTextDao()).of(999).isEmpty())
    }

    @Test
    fun aReleaseWithoutTranslationOrWithABrokenFileHasNone() = runBlocking {
        write("translations/11.json", "not json")
        assertTrue(TranslationRepository(FolderCatalog(folder.root), fakeSongTextDao()).of(11).isEmpty())
    }

    @Test
    fun theTextOfTheDocumentReplacesTheCatalogsLyrics() = runBlocking {
        write("lyrics/10.json", """{"A1":{"text":"wrong\nsong"},"A2":{"text":"kept"}}""")
        write("lyrics/index.txt", "10\n")
        write("translations/10.json", """{"A1":{"original":"right\nwords","versions":[{"label":"x","title":"x","chunks":[{"from":0,"n":2,"it":["giuste"]}]}]}}""")
        val lyrics = LyricsRepository(FolderCatalog(folder.root), fakeSongTextDao()).of(10)
        assertEquals(listOf("right", "words"), lyrics.getValue("A1").lines.map { it.text })
        assertEquals(listOf("kept"), lyrics.getValue("A2").lines.map { it.text })
    }

    /** Every translation that ships with the catalog fits the lyrics it is laid over: passages inside the text, in order, none on a blank line only. */
    @Test
    fun theShippedTranslationsFitTheirLyrics() = runBlocking {
        val dir = File(catalogDir, "translations")
        org.junit.Assume.assumeTrue(dir.isDirectory)
        val catalog = FolderCatalog(catalogDir)
        val translations = TranslationRepository(catalog, fakeSongTextDao())
        val lyrics = LyricsRepository(catalog, fakeSongTextDao())
        val files = dir.listFiles { f -> f.name.endsWith(".json") }.orEmpty()
        assertTrue(files.isNotEmpty())
        for (file in files) {
            val releaseId = file.nameWithoutExtension.toLong()
            val byPosition = translations.of(releaseId)
            val texts = lyrics.of(releaseId)
            assertTrue("no translation read from ${file.name}", byPosition.isNotEmpty())
            for ((position, versions) in byPosition) {
                val song = texts[position] ?: error("$releaseId $position has a translation but no lyrics")
                for (t in versions) {
                var next = 0
                for (c in t.chunks) {
                    assertTrue("$releaseId $position: passage at ${c.from} overlaps or is out of order", c.from >= next)
                    assertTrue("$releaseId $position: passage ${c.from}+${c.count} runs past the ${song.lines.size} lines", c.from + c.count <= song.lines.size)
                    assertTrue("$releaseId $position: passage at ${c.from} translates nothing", c.italian.isNotEmpty() && c.italian.all { it.isNotBlank() })
                    assertTrue("$releaseId $position: passage at ${c.from} covers only blank lines", (c.from until c.from + c.count).any { song.lines[it].text.isNotBlank() })
                    next = c.from + c.count
                }
                // The rows tile the whole text.
                val rows = translationRows(song.lines.size, t)
                assertEquals((0 until song.lines.size).toList(), rows.flatMap { it.from..it.last })
                assertFalse("$releaseId $position: nothing is translated", t.chunks.isEmpty())
                }
            }
        }
    }
}
