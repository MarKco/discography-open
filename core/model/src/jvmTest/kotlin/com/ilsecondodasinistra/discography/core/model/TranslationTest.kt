package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationTest {
    private fun chunk(from: Int, count: Int, vararg italian: String) = TranslationChunk(from, count, italian.toList())

    @Test
    fun withoutTranslationEveryLineIsOneUntranslatedRow() {
        val rows = translationRows(4, null)
        assertEquals(1, rows.size)
        assertEquals(0, rows[0].from)
        assertEquals(4, rows[0].count)
        assertFalse(rows[0].isTranslated)
    }

    @Test
    fun gapsBetweenPassagesBecomeRowsWithoutTranslation() {
        val t = TrackTranslation("Titolo", listOf(chunk(1, 2, "a", "b"), chunk(5, 1, "c")))
        val rows = translationRows(7, t)
        assertEquals(listOf(0 to 1, 1 to 2, 3 to 2, 5 to 1, 6 to 1), rows.map { it.from to it.count })
        assertEquals(listOf(false, true, false, true, false), rows.map { it.isTranslated })
        // Together the rows cover every line exactly once.
        assertEquals((0 until 7).toList(), rows.flatMap { it.from..it.last })
    }

    @Test
    fun passagesOutsideTheLyricsOrOverlappingAreIgnored() {
        val t = TrackTranslation("", listOf(chunk(0, 2, "a"), chunk(1, 2, "overlaps"), chunk(9, 1, "too far"), chunk(2, 0, "empty")))
        val rows = translationRows(4, t)
        assertEquals(listOf(0 to 2, 2 to 2), rows.map { it.from to it.count })
        assertEquals(listOf("a"), rows[0].italian)
    }

    @Test
    fun aRowIsFoundFromAnyOfItsLines() {
        val rows = translationRows(7, TrackTranslation("", listOf(chunk(1, 2, "a", "b"), chunk(5, 1, "c"))))
        assertEquals(0, rowIndexOf(rows, 0))
        assertEquals(1, rowIndexOf(rows, 1))
        assertEquals(1, rowIndexOf(rows, 2))
        assertEquals(2, rowIndexOf(rows, 3))
        assertEquals(3, rowIndexOf(rows, 5))
        assertEquals(4, rowIndexOf(rows, 6))
        assertEquals(-1, rowIndexOf(rows, -1))
        assertEquals(-1, rowIndexOf(rows, 7))
        assertTrue(5 in rows[3])
    }

    @Test
    fun notesOfTheSongComeBeforeThoseOfThePassages() {
        val t = TrackTranslation("", listOf(TranslationChunk(0, 1, listOf("a"), listOf(TranslatorNote("a", "x")))), listOf(TranslatorNote("", "title")))
        assertEquals(listOf("title", "x"), t.allNotes.map { it.text })
    }

    @Test
    fun versionChipsAreNumberedInTheOrderShown() {
        val names = versionChipNames(listOf("Antiwarsongs", "Antiwarsongs 4", "Antiwarsongs 2", "Infinititesti", "Antiwarsongs 3", "Testi Rock"))
        assertEquals(
            listOf("Antiwarsongs", "Antiwarsongs 2", "Antiwarsongs 3", "Infinititesti", "Antiwarsongs 4", "Testi Rock"),
            listOf("Antiwarsongs", "Antiwarsongs 4", "Antiwarsongs 2", "Infinititesti", "Antiwarsongs 3", "Testi Rock").map { names[it] },
        )
        // A source whose first version is not the plain name still starts from the plain name.
        assertEquals("Antiwarsongs", versionChipNames(listOf("Antiwarsongs 3"))["Antiwarsongs 3"])
    }

    @Test
    fun titlesInCapitalsAreShownInSentenceCase() {
        assertEquals("I tempi stanno cambiando", tidyTranslatedTitle("I TEMPI STANNO CAMBIANDO"))
        assertEquals("«Spirito della strada»", tidyTranslatedTitle("«SPIRITO DELLA STRADA»"))
        assertEquals("La risposta è nel vento", tidyTranslatedTitle("La risposta è nel vento"))
        assertEquals("U2", tidyTranslatedTitle("U2"))
        assertEquals("", tidyTranslatedTitle(""))
    }

    @Test
    fun theCreditIsTheShortNoteWithoutItsSourceReference() {
        val t = TrackTranslation(
            "", emptyList(),
            listOf(TranslatorNote("", "Commento di infinititesti.com\n\nUn lungo saggio."), TranslatorNote("", "Traduzione di Stefano Rizzo (infinititesti.com, post 41064)")),
        )
        assertEquals("Traduzione di Stefano Rizzo", t.credit)
        assertEquals(null, TrackTranslation("", emptyList()).credit)
        assertEquals(null, TrackTranslation("", emptyList(), listOf(TranslatorNote("", "Saggio\n\nin due paragrafi"))).credit)
    }
}
