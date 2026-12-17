package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsSearchTest {
    private fun lines(vararg l: String) = l.map { LyricLine(null, it) }

    private val index = LyricsIndex().apply {
        add(1, "A1", lines("Sapore di sale,", "sapore di mare", "che hai sulla pelle"))
        add(2, "B2", lines("Ticking away the moments", "that make up a dull day"))
        add(3, "A1", lines("È l'amore che muove il sole", "e l'altre stelle"))
    }

    @Test
    fun aPhraseIsFoundWhateverTheCaseAccentsAndPunctuation() {
        val hits = index.search("SAPORE DI SALE")
        assertEquals(listOf(LyricsHit(1, "A1", 0, true)), hits)
        assertEquals(3L, index.search("e l'amore che muove").first().releaseId)
        assertEquals(3L, index.search("è l’amore").first().releaseId)
    }

    @Test
    fun aPhraseBrokenOverTwoLinesIsFound() {
        val hit = index.search("sale sapore di mare").single()
        assertEquals(1L, hit.releaseId)
        assertTrue(hit.exact)
    }

    @Test
    fun wordsOutOfOrderAreFoundAfterTheExactOnes() {
        val hits = index.search("dull moments")
        assertEquals(listOf(2L), hits.map { it.releaseId })
        assertEquals(false, hits.single().exact)
        // a word is matched at its beginning only
        assertTrue(index.search("ale sapore").isEmpty())
    }

    @Test
    fun tooShortOrAbsentFindsNothing() {
        assertTrue(index.search("a").isEmpty())
        assertTrue(index.search("zzzz").isEmpty())
    }

    @Test
    fun theLimitHoldsAndExactComeFirst() {
        val many = LyricsIndex().apply { repeat(10) { add(it.toLong(), "A1", lines("love me do")) }; add(99, "A1", lines("do me", "love")) }
        val hits = many.search("love me", limit = 5)
        assertEquals(5, hits.size)
        assertTrue(hits.all { it.exact })
    }

    // Invented verses.
    private val verses = LyricsIndex().apply {
        add(7, "A1", lines("blue lanterns hang", "above the quiet harbor", "while seven gulls circle"))
    }

    @Test
    fun theResultIsTheLineWhereThePhraseBegins() {
        // whole phrase in the second line: not the one before
        assertEquals(1, verses.search("above the quiet").single().line)
        // whole phrase in the first line, and in the third
        assertEquals(0, verses.search("blue lanterns").single().line)
        assertEquals(2, verses.search("seven gulls").single().line)
        // broken over two lines: the line where it starts
        assertEquals(0, verses.search("lanterns hang above").single().line)
        assertEquals(1, verses.search("harbor while seven").single().line)
    }

    @Test
    fun wordsOutOfOrderPointToTheLineWithTheirWords() {
        // "gulls" and "harbor" are on two lines, the loose match starts at the first that holds one of them
        val hit = verses.search("gulls harbor").single()
        assertEquals(false, hit.exact)
        assertEquals(1, hit.line)
    }
}
