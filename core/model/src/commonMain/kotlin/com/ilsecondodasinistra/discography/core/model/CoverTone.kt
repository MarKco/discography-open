package com.ilsecondodasinistra.discography.core.model

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.hypot
import kotlin.math.pow

/**
 * The colour of a cover as the eye sorts it: the [hue] that prevails (degrees of OKLab, where equal steps look equal), how much of the cover has it ([strength])
 * and how light the whole cover is ([lightness], 0–1).
 */
data class CoverTone(val hue: Int, val strength: Float, val lightness: Float) {
    /** Enough of one colour to be called by it; otherwise the cover is white, grey or black. */
    val isColored: Boolean get() = strength >= MIN_STRENGTH

    val family: ColorFamily
        get() = when {
            !isColored -> if (lightness >= 0.72f) ColorFamily.White else if (lightness >= 0.4f) ColorFamily.Grey else ColorFamily.Black
            else -> when (fromStart(hue)) {
                in 0 until 40 -> ColorFamily.Pink
                in 40 until 70 -> ColorFamily.Red
                in 70 until 100 -> ColorFamily.Orange
                in 100 until 140 -> ColorFamily.Yellow
                in 140 until 195 -> ColorFamily.Green
                in 195 until 262 -> ColorFamily.LightBlue
                in 262 until 310 -> ColorFamily.Blue
                else -> ColorFamily.Violet
            }
        }

    companion object {
        /** Tried on a collection of about nine hundred covers: lower, and grey covers with a colour cast end up among the coloured ones. */
        private const val MIN_STRENGTH = 0.03f

        /** The rainbow begins here, between violet and pink, where covers are fewest. */
        private const val START_HUE = 335

        private fun fromStart(hue: Int) = Math.floorMod(hue - START_HUE, 360)

        /** Pink, red, orange… violet, then what has no colour from black to white: blue and violet covers are dark, white next to them would be a jump. */
        val ORDER: Comparator<CoverTone> = Comparator { a, b ->
            when {
                a.isColored != b.isColored -> if (a.isColored) -1 else 1
                a.isColored -> compareValuesBy(a, b, { fromStart(it.hue) }, { -it.lightness })
                else -> a.lightness.compareTo(b.lightness)
            }
        }

        private const val GRID = 24
        private const val BINS = 36

        /** Under this chroma a spot is grey: its hue means nothing. */
        private const val MIN_CHROMA = 0.03

        /** Reads the tone of an image of [width] × [height] ARGB pixels; null when there are none. */
        fun measure(width: Int, height: Int, argb: IntArray): CoverTone? {
            if (width <= 0 || height <= 0 || argb.size < width * height) return null
            val a = DoubleArray(BINS)
            val b = DoubleArray(BINS)
            val weight = DoubleArray(BINS)
            var light = 0.0
            // The averages of a coarse grid: grain and small print don't vote.
            for (gy in 0 until GRID) for (gx in 0 until GRID) {
                val x0 = gx * width / GRID
                val y0 = gy * height / GRID
                val x1 = ((gx + 1) * width / GRID).coerceIn(x0 + 1, maxOf(width, x0 + 1))
                val y1 = ((gy + 1) * height / GRID).coerceIn(y0 + 1, maxOf(height, y0 + 1))
                var red = 0
                var green = 0
                var blue = 0
                for (y in y0 until y1) for (x in x0 until x1) {
                    val p = argb[y * width + x]
                    red += (p shr 16) and 0xFF
                    green += (p shr 8) and 0xFF
                    blue += p and 0xFF
                }
                val n = (x1 - x0) * (y1 - y0) * 255.0
                val lab = okLab(red / n, green / n, blue / n)
                light += lab[0]
                val chroma = hypot(lab[1], lab[2])
                if (chroma < MIN_CHROMA) continue
                val bin = (degrees(lab[1], lab[2]) / (360.0 / BINS)).toInt() % BINS
                a[bin] += lab[1]
                b[bin] += lab[2]
                weight[bin] += chroma
            }
            val cells = (GRID * GRID).toDouble()
            // The strongest stretch of 50 degrees, not the average of everything: blue and yellow together don't make a green cover.
            val best = (0 until BINS).maxBy { i -> around(i).sumOf { weight[it] } }
            val hue = degrees(around(best).sumOf { a[it] }, around(best).sumOf { b[it] })
            return CoverTone(hue.toInt() % 360, (around(best).sumOf { weight[it] } / cells).toFloat(), (light / cells).toFloat())
        }

        private fun around(bin: Int) = (-2..2).map { Math.floorMod(bin + it, BINS) }

        private fun degrees(a: Double, b: Double) = (atan2(b, a) * 180 / PI + 360) % 360

        private fun okLab(r: Double, g: Double, b: Double): DoubleArray {
            val lr = linear(r)
            val lg = linear(g)
            val lb = linear(b)
            val l = cbrt(0.4122214708 * lr + 0.5363325363 * lg + 0.0514459929 * lb)
            val m = cbrt(0.2119034982 * lr + 0.6806995451 * lg + 0.1073969566 * lb)
            val s = cbrt(0.0883024619 * lr + 0.2817188376 * lg + 0.6299787005 * lb)
            return doubleArrayOf(
                0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s,
            )
        }

        private fun linear(c: Double) = if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
}

/** What a [CoverTone] is called, in the order of the rainbow, then without colour. */
enum class ColorFamily { Pink, Red, Orange, Yellow, Green, LightBlue, Blue, Violet, Black, Grey, White }
