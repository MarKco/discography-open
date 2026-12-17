package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricNotesTest {
    private val lines = listOf("Ticking away the moments", "that make up a dull day", "You fritter and waste the hours", "in an off-hand way", "", "Ticking away the moments").map { LyricLine(null, it) }

    private fun note(fragment: String, votes: Int = 1) = SongNote(fragment, "nota", votes)

    @Test
    fun aFragmentIsFoundWhateverTheLineBreaksAndPunctuation() {
        val layout = layoutNotes(lines, listOf(note("The moments that make up a dull day,\n You fritter and waste")))
        val a = layout.anchored.single()
        assertEquals(0, a.firstLine); assertEquals(2, a.lastLine)
        assertTrue(layout.general.isEmpty())
    }

    @Test
    fun aRepeatedLineIsAnchoredOnItsFirstOccurrence() {
        assertEquals(0, layoutNotes(lines, listOf(note("Ticking away the moments"))).anchored.single().firstLine)
    }

    @Test
    fun wordsNotInTheTextOrNoFragmentGoToTheGeneralNotes() {
        val layout = layoutNotes(lines, listOf(note("Something else entirely"), note(""), note("up")))
        assertEquals(3, layout.general.size)
        assertTrue(layout.anchored.isEmpty())
    }

    @Test
    fun aWordIsMatchedWholeAtItsStartOnly() {
        // "tick" is the start of a word of the text ("ticking"); "king away" is the middle of one
        assertEquals(1, layoutNotes(lines, listOf(note("Ticking away"))).anchored.size)
        assertEquals(1, layoutNotes(lines, listOf(note("king away the"))).general.size)
    }

    @Test
    fun theMostVotedComesFirstAndNotesAtALineAreFound() {
        val layout = layoutNotes(lines, listOf(note("dull day", votes = 3), note("the moments that make up", votes = 9)))
        assertEquals(listOf(9, 3), layout.notesAt(1).map { it.note.votes })
        assertTrue(layout.notesAt(3).isEmpty())
    }

    @Test
    fun noNotesIsEmpty() {
        assertTrue(layoutNotes(lines, emptyList()).isEmpty)
    }

    @Test
    fun theDescriptionIsGeneralAndComesFirst() {
        val about = SongNote("", "Una canzone sul tempo.", votes = 0, description = true)
        val layout = layoutNotes(lines, listOf(note("dull day", votes = 9), SongNote("Something else entirely", "generale", votes = 5), about))
        assertEquals(about, layout.description)
        assertEquals(listOf("Una canzone sul tempo.", "generale", "nota"), layout.all.map { it.text })
        assertEquals(1, layout.anchored.size)
    }

    @Test
    fun noDescriptionIsNull() {
        assertEquals(null, layoutNotes(lines, listOf(note("dull day"))).description)
    }

    // Invented verses: nothing of a real song.
    private val verses = listOf(
        "Blue lanterns hang above the quiet harbor", "while seven gulls circle the empty pier",
        "a wooden boat remembers every storm", "and carries them back in the morning light",
        "", "Blue lanterns hang above the quiet harbor", "and nobody is left to count the waves",
        "the ferryman sings a song nobody knows", "about the tide and the copper moon rising",
    ).map { LyricLine(null, it) }

    @Test
    fun aFragmentWithOneWordSpeltDifferentlyIsFoundByItsEnds() {
        // the note has an extra word in the middle: the whole phrase isn't there, its beginning and its end are
        val layout = layoutNotes(verses, listOf(note("a wooden boat remembers every violent storm and carries them back in the morning light")))
        val a = layout.anchored.single()
        assertEquals(2, a.firstLine); assertEquals(3, a.lastLine)
    }

    @Test
    fun aLeadingWordNotInTheTextIsSkipped() {
        val layout = layoutNotes(verses, listOf(note("Outro: the ferryman sings a song nobody knows about the tide")))
        assertEquals(7, layout.anchored.single().firstLine)
    }

    @Test
    fun aBeginningThatComesTwiceIsNeverGuessed() {
        // "Blue lanterns hang above" opens two lines: with one word changed after it nobody can tell which one is meant
        val layout = layoutNotes(verses, listOf(note("Blue lanterns hang above the silent harbor and nothing else at all")))
        assertTrue(layout.anchored.isEmpty())
        assertEquals(1, layout.general.size)
    }

    @Test
    fun aBeginningFoundOnlyIsAnchoredOnItsLine() {
        val layout = layoutNotes(verses, listOf(note("while seven gulls circle some other place that is not in the text at all")))
        val a = layout.anchored.single()
        assertEquals(1, a.firstLine)
    }

    @Test
    fun aShortFragmentOrOneWithoutAnyRecognizableEdgeStaysGeneral() {
        val layout = layoutNotes(verses, listOf(note("the tide and moon"), note("nothing here appears in these verses at all today")))
        assertEquals(2, layout.general.size)
        assertTrue(layout.anchored.isEmpty())
    }
}
