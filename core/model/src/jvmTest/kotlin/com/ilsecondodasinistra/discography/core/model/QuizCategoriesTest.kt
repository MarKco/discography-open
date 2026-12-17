package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class QuizCategoriesTest {
    @Test
    fun `categories are saved by name in a fixed order`() {
        assertEquals("Chronology,You,!Lyrics", setOf(QuizCategory.You, QuizCategory.Chronology).encodeQuizCategories())
        assertEquals("Chronology,Lyrics", setOf(QuizCategory.Lyrics, QuizCategory.Chronology).encodeQuizCategories())
        assertEquals(setOf(QuizCategory.Musicians, QuizCategory.You), decodeQuizCategories("You, Musicians, !Lyrics"))
    }

    @Test
    fun `the lyrics stay on for a save that predates them and off when switched off on purpose`() {
        assertEquals(setOf(QuizCategory.Musicians, QuizCategory.You, QuizCategory.Lyrics), decodeQuizCategories("Musicians,You"))
        assertEquals(setOf(QuizCategory.Musicians), decodeQuizCategories("Musicians,!Lyrics"))
        val every = QuizCategory.entries.toSet()
        assertEquals(every, decodeQuizCategories(every.encodeQuizCategories()))
        val noLyrics = every - QuizCategory.Lyrics
        assertEquals(noLyrics, decodeQuizCategories(noLyrics.encodeQuizCategories()))
    }

    @Test
    fun `nothing saved or nothing understood means every category`() {
        assertEquals(QuizCategory.entries.toSet(), decodeQuizCategories(null))
        assertEquals(QuizCategory.entries.toSet(), decodeQuizCategories(""))
        assertEquals(QuizCategory.entries.toSet(), decodeQuizCategories("Gone,Missing"))
    }

    @Test
    fun `the lyrics origins are saved with the categories`() {
        val every = QuizCategory.entries.toSet()
        // both origins: nothing extra is saved, so a save from before the origins reads as both
        assertEquals("Chronology,Musicians,Records,You,Lyrics", every.encodeQuizCategories())
        assertEquals(LyricsOrigin.entries.toSet(), decodeQuizLyricsOrigins("Chronology,Lyrics"))
        assertEquals(LyricsOrigin.entries.toSet(), decodeQuizLyricsOrigins(null))
        // one origin off
        val onlyItalian = every.encodeQuizCategories(setOf(LyricsOrigin.Italian))
        assertEquals("Chronology,Musicians,Records,You,Lyrics,!LyricsForeign", onlyItalian)
        assertEquals(setOf(LyricsOrigin.Italian), decodeQuizLyricsOrigins(onlyItalian))
        assertEquals(every, decodeQuizCategories(onlyItalian))
        val onlyForeign = every.encodeQuizCategories(setOf(LyricsOrigin.Foreign))
        assertEquals(setOf(LyricsOrigin.Foreign), decodeQuizLyricsOrigins(onlyForeign))
    }

    @Test
    fun `no origin means no lyric questions, and the other way round`() {
        val every = QuizCategory.entries.toSet()
        val none = every.encodeQuizCategories(emptySet())
        assertEquals("Chronology,Musicians,Records,You,!Lyrics", none)
        assertEquals(every - QuizCategory.Lyrics, decodeQuizCategories(none))
        assertEquals(emptySet<LyricsOrigin>(), decodeQuizLyricsOrigins(none))
        // lyrics switched off as a category: no origin either
        assertEquals(emptySet<LyricsOrigin>(), decodeQuizLyricsOrigins((every - QuizCategory.Lyrics).encodeQuizCategories()))
        // both origins marked off by hand: same as off
        assertEquals(setOf(QuizCategory.You), decodeQuizCategories("You,Lyrics,!LyricsItalian,!LyricsForeign"))
        assertEquals(emptySet<LyricsOrigin>(), decodeQuizLyricsOrigins("You,Lyrics,!LyricsItalian,!LyricsForeign"))
    }
}
