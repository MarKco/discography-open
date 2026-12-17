package com.ilsecondodasinistra.discography.core.data

import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NotesRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun repository(): NotesRepository {
        File(folder.root, "notes").mkdirs()
        File(folder.root, "book-notes").mkdirs()
        File(folder.root, "notes/10.json").writeText("""{"A1":[{"fragment":"hello","text":"A greeting","votes":3}]}""")
        File(folder.root, "book-notes/10.json").writeText("""{"A1":[{"source":"Commento di un libro","text":"Un commento."}],"B2":[{"source":"Commento di un libro","text":"Solo il libro."}]}""")
        return NotesRepository(FolderCatalog(folder.root), fakeSongTextDao())
    }

    @Test
    fun bookCommentsComeAfterTheGeniusNotesAsGeneralNotesWithTheirSource() = runBlocking {
        val notes = repository().of(10)
        assertEquals(setOf("A1", "B2"), notes.keys)
        val a1 = notes.getValue("A1")
        assertEquals(listOf("hello", ""), a1.map { it.fragment })
        assertNull(a1[0].source)
        assertEquals("Commento di un libro", a1[1].source)
        assertEquals("Un commento.", a1[1].text)
    }

    @Test
    fun aSongWithOnlyABookCommentHasNotes() = runBlocking {
        assertEquals("Solo il libro.", repository().of(10).getValue("B2").single().text)
    }

    @Test
    fun aReleaseWithoutNotesHasNone() = runBlocking {
        assertEquals(emptyMap<String, Any>(), repository().of(99))
    }
}
