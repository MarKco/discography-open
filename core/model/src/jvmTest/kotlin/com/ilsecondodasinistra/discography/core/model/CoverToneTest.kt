package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import testsupport.orFail

class CoverToneTest {
    private fun plain(rgb: Int, side: Int = 48) = CoverTone.measure(side, side, IntArray(side * side) { rgb or (0xFF shl 24) }).orFail()

    @Test
    fun plainCoversAreCalledByTheirColour() {
        val expected = mapOf(
            0xE91E63 to ColorFamily.Pink, 0xD01010 to ColorFamily.Red, 0xF08020 to ColorFamily.Orange, 0xF5D800 to ColorFamily.Yellow, 0x209040 to ColorFamily.Green,
            0x40B8E0 to ColorFamily.LightBlue, 0x1030C0 to ColorFamily.Blue, 0x8030B0 to ColorFamily.Violet,
            0xFFFFFF to ColorFamily.White, 0x808080 to ColorFamily.Grey, 0x101010 to ColorFamily.Black,
        )
        assertEquals(expected.values.toList(), expected.keys.map { plain(it).family })
    }

    @Test
    fun theOrderIsTheRainbowThenBlackToWhite() {
        val families = listOf(0x101010, 0x1030C0, 0xFFFFFF, 0xF5D800, 0x808080, 0xD01010, 0x209040, 0xE91E63).map(::plain).sortedWith(CoverTone.ORDER).map { it.family }
        assertEquals(
            listOf(ColorFamily.Pink, ColorFamily.Red, ColorFamily.Yellow, ColorFamily.Green, ColorFamily.Blue, ColorFamily.Black, ColorFamily.Grey, ColorFamily.White), families,
        )
    }

    @Test
    fun theColourThatPrevailsWinsOverTheAverage() {
        // two thirds blue, one third yellow: blue, not the grey-green in the middle
        val side = 48
        val tone = CoverTone.measure(side, side, IntArray(side * side) { if (it / side < 32) 0xFF1030C0.toInt() else 0xFFF5D800.toInt() }).orFail()
        assertEquals(ColorFamily.Blue, tone.family)
    }

    @Test
    fun aSmallColouredLabelDoesNotColourAWhiteCover() {
        val side = 48
        val tone = CoverTone.measure(side, side, IntArray(side * side) { if (it / side < 6 && it % side < 6) 0xFFD01010.toInt() else -1 }).orFail()
        assertFalse(tone.isColored)
        assertEquals(ColorFamily.White, tone.family)
    }

    @Test
    fun imagesSmallerThanTheGridOrEmptyAreFine() {
        assertEquals(ColorFamily.Red, plain(0xD01010, side = 5).family)
        assertNull(CoverTone.measure(0, 0, IntArray(0)))
        assertNull(CoverTone.measure(10, 10, IntArray(3)))
    }

    private fun wall(count: Int, aspect: Float, tone: (Int) -> CoverTone?) = CoverWall.of((0 until count).toList(), aspect, tone)

    @Test
    fun everyCoverHangsOnceAndTheWallFollowsTheShape() {
        for (count in listOf(1, 2, 7, 100, 928)) for (aspect in listOf(0.45f, 1f, 2.2f)) {
            val wall = wall(count, aspect) { CoverTone(it % 360, if (it % 3 == 0) 0.1f else 0f, it / 1000f) }
            assertEquals((0 until count).toList(), wall.tiles.map { it.item }.sorted())
            assertTrue(wall.columns * wall.rows >= count)
            wall.tiles.forEach { assertEquals(it.item, wall.at(it.column, it.row)) }
        }
        assertTrue(wall(928, 0.45f) { null }.let { it.rows > it.columns })
        assertTrue(wall(928, 2.2f) { null }.let { it.columns > it.rows })
        assertTrue(wall(0, 1f) { null }.tiles.isEmpty())
        assertNull(wall(4, 1f) { null }.at(5, -1))
    }

    @Test
    fun lanesFollowTheHueAndGoFromLightToDark() {
        // 4 reds and 3 blues (one place left in their lane, taken by the darkest grey), the other greys after, darkest lane first
        val tones = List(4) { CoverTone(30, 0.1f, 0.2f + it / 10f) } + List(3) { CoverTone(265, 0.1f, 0.3f + it / 10f) } + List(9) { CoverTone(0, 0f, 0.1f * it) }
        val wall = wall(16, 1f) { tones[it] }
        assertEquals(4, wall.columns)
        assertEquals(listOf(3, 2, 1, 0), (0..3).map { wall.at(it, 0) })
        assertEquals(listOf(6, 5, 4, 7), (0..3).map { wall.at(it, 1) })
        assertEquals(listOf(11, 10, 9, 8), (0..3).map { wall.at(it, 2) })
        assertEquals(listOf(15, 14, 13, 12), (0..3).map { wall.at(it, 3) })
    }
}
