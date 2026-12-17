package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RadarLabelsTest {
    private val bounds = Size(400f, 400f)
    private val nothing = Rect(Offset(-100f, -100f), Size(1f, 1f))
    private val pill = Size(80f, 20f)

    private fun rects(places: Map<Long, Offset>) = places.values.map { Rect(it, pill) }

    @Test
    fun aTitleGoesRightOfItsDotWhenThereIsRoom() {
        val places = placeLabels(listOf(Triple(1L, Offset(100f, 100f), pill)), bounds, nothing, gap = 8f)
        assertEquals(Offset(108f, 90f), places.getValue(1L))
    }

    @Test
    fun aTitleThatWouldLeaveTheRadarGoesToTheOtherSide() {
        val places = placeLabels(listOf(Triple(1L, Offset(380f, 200f), pill)), bounds, nothing, gap = 8f)
        val rect = Rect(places.getValue(1L), pill)
        assertTrue(rect.right <= bounds.width && rect.right <= 380f - 8f + 0.1f)
    }

    @Test
    fun titlesNeverOverlapEachOtherNorTheCenter() {
        val center = Rect(Offset(170f, 170f), Size(60f, 60f))
        val items = (0 until 12).map { i -> Triple(i.toLong(), Offset(150f + (i % 4) * 25f, 150f + (i / 4) * 25f), pill) }
        val places = placeLabels(items, bounds, center, gap = 8f)
        val rects = rects(places)
        rects.forEachIndexed { i, a ->
            assertFalse("pill $i touches the center", a.overlaps(center))
            rects.drop(i + 1).forEach { b -> assertFalse("two pills overlap", a.overlaps(b)) }
            assertTrue(a.left >= 0f && a.top >= 0f && a.right <= bounds.width && a.bottom <= bounds.height)
        }
    }

    @Test
    fun aTitleThatFitsNowhereIsLeftOut() {
        // A dot in a tiny field: the pill is wider than the field, so no side works.
        val places = placeLabels(listOf(Triple(1L, Offset(30f, 30f), Size(80f, 20f))), Size(60f, 60f), nothing, gap = 8f)
        assertTrue(places.isEmpty())
    }

    @Test
    fun theNearestRecordKeepsItsPlaceWhenAFurtherOneWantsTheSame() {
        val items = listOf(Triple(1L, Offset(100f, 100f), pill), Triple(2L, Offset(104f, 104f), pill))
        val places = placeLabels(items, bounds, nothing, gap = 8f)
        assertEquals(Offset(108f, 90f), places.getValue(1L))
        assertTrue(places[2L] != Offset(112f, 94f))
    }
}
