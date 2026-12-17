package com.ilsecondodasinistra.discography.core.catalog

import testsupport.orFail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TranslationPlacerTest {
    private fun st(vararg l: String) = l.map { SourceLine(it) }

    private val lyrics = listOf("one two three four", "five six seven eight", "", "nine ten eleven twelve", "thirteen fourteen fifteen sixteen")

    private val song = SourceSong(
        "Titolo",
        original = listOf(st("one two three four", "five six seven eight"), st("nine ten eleven twelve", "thirteen fourteen fifteen sixteen")),
        italian = listOf(st("uno", "due"), st("tre", "quattro")),
    )

    @Test fun placesLineByLine() {
        val p = TranslationPlacer.place(song, lyrics, allowReplace = false, label = "X").orFail()
        assertEquals(0, p.uncovered)
        assertEquals(TranslationPlacer.Tier.Strict, TranslationPlacer.tier(p))
        assertEquals(listOf(0, 1, 3, 4), p.version.chunks.map { it.from })
        assertEquals("X", p.version.label)
    }

    @Test fun wrongSongIsLeftAloneWithoutReplace() {
        val other = listOf("alpha beta gamma delta", "epsilon zeta eta theta", "iota kappa lambda mu", "nu xi omicron pi", "rho sigma tau upsilon", "phi chi psi omega", "a b c d", "e f g h", "i j k l", "m n o p")
        assertNull(TranslationPlacer.place(song, other, allowReplace = false, label = "X"))
    }

    @Test fun noLyricsUsesSiteText() {
        val p = TranslationPlacer.place(song, null, allowReplace = true, label = "X").orFail()
        assertNotNull(p.original)
    }

    @Test fun matchingBlocksLikeDifflib() {
        val b = TranslationPlacer.matchingBlocks("a b c d".split(' '), "a x c d".split(' '))
        assertEquals(listOf(Triple(0, 0, 1), Triple(2, 2, 2)), b)
    }
}
