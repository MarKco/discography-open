package com.ilsecondodasinistra.discography.core.model

import java.io.File
import java.text.Normalizer
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

class FastNormalizerTest {
    /** The version this replaced, kept here as the reference. */
    private object Reference {
        private val NOTES = Regex("""\([^)]*\)|\[[^]]*]""")
        private val APOSTROPHES = Regex("['’`]")
        private val MARKS = Regex("""\p{Mn}+""")
        private val NON_ALNUM = Regex("""[^a-z0-9]+""")
        private val SPACES = Regex(""" {2,}""")
        fun normalize(title: String): String =
            Normalizer.normalize(title.replace(NOTES, " "), Normalizer.Form.NFD).replace(MARKS, "").lowercase().replace(APOSTROPHES, "")
                .replace(NON_ALNUM, " ").trim().replace(SPACES, " ")
    }

    private fun same(text: String) = assertEquals("for «$text»", Reference.normalize(text), FastNormalizer.normalize(text))

    @Test
    fun knownCases() {
        listOf(
            "", " ", "Lateralus", "  Wish You Were Here (Remastered 2011)  ", "Life's Rich Pageant - Deluxe Edition", "De-Loused in the Comatorium", "Café Tacvba", "Björk — Homogenic",
            "Mötley Crüe", "Sigur Rós ( )", "a (b (c) d) e", "(only note)", "no close ( paren", "no open ) paren", "[Live] At [Massey Hall", "L'Arte di Scomparire", "Don’t Stop `til",
            "ÆON FLUX", "straße", "日本語のタイトル", "Mix 日本 ABC", "éclair", "İstanbul", "ǅ", "1984", "Vol. 2", "A/B - C", "😀 emoji 😀 face", "́leading mark", "trailing marḱ",
        ).forEach(::same)
    }

    @Test
    fun randomText() {
        val random = Random(7)
        val alphabet = "abcXYZ019 -_.,;:!?'’`\"()[]{}/\\&+*é è ü ñ ç å ø ß ǅ İ 日本 한 😀 ́̈ \t\n".toList()
        repeat(200_000) {
            same(String(CharArray(random.nextInt(0, 40)) { alphabet[random.nextInt(alphabet.size)] }))
        }
    }

    @Test
    fun theRealHistory() {
        val path = System.getenv("LASTFM_JSONL")
        assumeTrue(path != null && File(path).isFile)
        File(path).useLines { lines ->
            lines.filter { it.isNotBlank() }.forEach { line ->
                // [uts, "artist", "album", "track", "mbid"]: the strings are between quotes; crude but enough to feed real names.
                Regex(""""((?:[^"\\]|\\.)*)"""").findAll(line).forEach { same(it.groupValues[1]) }
            }
        }
    }
}
