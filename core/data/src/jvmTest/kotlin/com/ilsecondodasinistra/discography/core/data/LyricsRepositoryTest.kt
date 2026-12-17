package com.ilsecondodasinistra.discography.core.data

import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LyricsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun repository(): LyricsRepository {
        val dir = File(folder.root, "lyrics").apply { mkdirs() }
        File(dir, "10.json").writeText("""{"A1":{"lrc":"[00:01.00] Sapore di sale\n[00:05.50] sapore di mare","source":1},"A2":{"instrumental":true},"B1":{"text":"solo testo"}}""")
        File(dir, "11.json").writeText("""{"A1":{"text":"Ticking away\nthe moments"}}""")
        File(dir, "index.txt").writeText("10\n11\n")
        return LyricsRepository(FolderCatalog(folder.root), fakeSongTextDao())
    }

    @Test
    fun theLyricsOfARecordAreReadPerTrack() = runBlocking {
        val lyrics = repository().of(10)
        assertEquals(setOf("A1", "A2", "B1"), lyrics.keys)
        assertTrue(lyrics.getValue("A1").synced)
        assertEquals(listOf(1000L, 5500L), lyrics.getValue("A1").lines.map { it.timeMs })
        assertTrue(lyrics.getValue("A2").instrumental)
        assertEquals(false, lyrics.getValue("B1").synced)
    }

    @Test
    fun aRecordWithoutLyricsHasNone() = runBlocking {
        assertTrue(repository().of(999).isEmpty())
    }

    @Test
    fun searchFindsTheTrackAndTheLine() = runBlocking {
        val hit = repository().search("sapore di mare").single()
        assertEquals(10L, hit.releaseId)
        assertEquals("A1", hit.position)
        assertEquals(1, hit.line) // the phrase is all in the second line: that is the line reported, not the one before
        assertNull(repository().search("zzzzzz").firstOrNull())
    }
}
