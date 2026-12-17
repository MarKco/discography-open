package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsTest {
    private val lrc = "[ar:Pink Floyd]\n[00:12.50] Ticking away\n\n[00:20.5]the moments\n[01:02.000] [01:30.25] chorus\n[x] nope"

    @Test
    fun lrcIsParsedWithTagsDroppedAndRepeatedStamps() {
        val lines = parseLrc(lrc)
        assertEquals(listOf(12_500L, 20_500L, 62_000L, 90_250L), lines.map { it.timeMs })
        assertEquals(listOf("Ticking away", "the moments", "chorus", "chorus"), lines.map { it.text })
    }

    @Test
    fun anEmptyTimedLineIsAPause() {
        assertEquals(listOf(LyricLine(5_000, "")), parseLrc("[00:05.00]"))
    }

    @Test
    fun currentLineFollowsPositionAndOffset() {
        val lines = parseLrc(lrc)
        assertEquals(-1, currentLineIndex(lines, 10_000))
        assertEquals(0, currentLineIndex(lines, 12_500))
        assertEquals(1, currentLineIndex(lines, 30_000))
        assertEquals(3, currentLineIndex(lines, 999_000))
        // Lyrics 2 s late: at 14.5 s the first line only now begins
        assertEquals(0, currentLineIndex(lines, 14_500, offsetMs = 2_000))
        assertEquals(-1, currentLineIndex(lines, 14_400, offsetMs = 2_000))
    }

    @Test
    fun plainTextKeepsStanzaBreaks() {
        assertEquals(listOf("a", "", "b"), plainLines("\n a\r\n\r\nb \n").map { it.text.trim() })
        assertTrue(plainLines("a").all { it.timeMs == null })
        assertEquals(-1, currentLineIndex(plainLines("a\nb"), 5_000))
    }

    @Test
    fun songLyricsPicksSyncedThenPlainThenInstrumental() {
        assertTrue(SongLyrics.of("[00:01.00] a", "b", false).orFail().synced)
        assertEquals(false, SongLyrics.of(null, "b", false).orFail().synced)
        assertTrue(SongLyrics.of(null, null, true).orFail().instrumental)
        assertNull(SongLyrics.of(null, null, false))
        assertNull(SongLyrics.of("garbage", null, false))
    }

    @Test
    fun offsetsRoundTripAndDropZeros() {
        val map = mapOf(lyricsOffsetKey(1, "A1") to 500, lyricsOffsetKey(2, "B3") to -1500, lyricsOffsetKey(3, "A1") to 0)
        val text = map.encodeLyricsOffsets()
        assertEquals("1|A1=500;2|B3=-1500", text)
        assertEquals(map.filterValues { it != 0 }, decodeLyricsOffsets(text))
        assertEquals(emptyMap<String, Int>(), decodeLyricsOffsets(null))
        assertEquals(emptyMap<String, Int>(), decodeLyricsOffsets("junk;=5;1|A=x"))
    }

    @Test
    fun fontStepIsClamped() {
        assertEquals(0, clampLyricsFontStep(-3))
        assertEquals(LYRICS_FONT_SIZES.lastIndex, clampLyricsFontStep(99))
    }
}
