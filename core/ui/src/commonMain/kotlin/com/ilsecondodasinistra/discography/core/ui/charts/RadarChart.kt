package com.ilsecondodasinistra.discography.core.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** One spoke of the radar: [value] is drawn against the largest of the chart. */
data class RadarAxis(val label: String, val value: Float)

/**
 * Radar (spider) chart of 3 or more [axes]: concentric rings, one spoke per axis starting at the top and going
 * clockwise, the values joined in a translucent filled polygon with a dot on every spoke. Labels sit outside the rings.
 */
@Composable
fun RadarChart(
    axes: List<RadarAxis>,
    color: Color,
    modifier: Modifier = Modifier,
    rings: Int = 4,
    /** Radii follow the square root of the values, so a few tiny ones stay visible next to a huge one. */
    sqrtScale: Boolean = false,
) {
    if (axes.size < 3) return
    fun scaled(value: Float) = if (sqrtScale) kotlin.math.sqrt(value.coerceAtLeast(0f)) else value
    val max = scaled(axes.maxOf { it.value }).coerceAtLeast(0.001f)
    val growth by rememberGrowth("radarGrowth")
    val measurer = rememberTextMeasurer()
    val scheme = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = scheme.onSurface, textAlign = TextAlign.Center)
    // The area, the line and the dots share one soft gradient that goes round the chart: the accent with its hue turned
    // step by step (the theme's own secondary colours are too close to it to look like a gradient).
    val palette = remember(color) { listOf(color, color.turnedHue(70f), color.turnedHue(150f), color.turnedHue(230f), color) }
    Canvas(modifier.fillMaxWidth().aspectRatio(1f)) {
        val labelWidth = (size.width * 0.3f).toInt()
        val labels = axes.map { measurer.measureLabel(it.label, labelStyle, labelWidth) }
        val labelBand = labels.maxOf { maxOf(it.size.width, it.size.height) }.toFloat()
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (size.minDimension / 2f - labelBand * 0.75f - 6.dp.toPx()).coerceAtLeast(16.dp.toPx())
        fun point(index: Int, fraction: Float): Offset {
            val angle = -PI / 2 + 2 * PI * index / axes.size
            return Offset(center.x + (cos(angle) * radius * fraction).toFloat(), center.y + (sin(angle) * radius * fraction).toFloat())
        }

        // Soft concentric discs instead of a web: each ring a shade darker than the one outside, no hard outlines.
        for (ring in rings downTo 1) {
            val fraction = ring / rings.toFloat()
            drawCircle(scheme.onSurface.copy(alpha = 0.035f + 0.02f * (rings - ring)), radius * fraction, center)
        }
        drawCircle(scheme.outlineVariant.copy(alpha = 0.35f), radius, center, style = Stroke(1.dp.toPx()))
        axes.indices.forEach { drawLine(scheme.surface.copy(alpha = 0.85f), center, point(it, 1f), 2.dp.toPx(), StrokeCap.Round) }

        val values = axes.map { (scaled(it.value) / max * growth).coerceIn(0f, 1f) }
        val points = values.mapIndexed { i, v -> point(i, v.coerceAtLeast(0.02f)) }
        val shape = smoothClosedPath(points)
        val sweep = Brush.sweepGradient(palette, center)
        drawPath(shape, Brush.sweepGradient(palette.map { it.copy(alpha = 0.30f) }, center))
        drawPath(shape, sweep, alpha = 0.16f, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(shape, sweep, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        points.forEachIndexed { i, p ->
            // The sweep gradient starts at 3 o'clock, the first axis is at 12: the dot takes the colour under it.
            val tint = paletteColor(palette, (i / axes.size.toFloat() + 0.75f) % 1f)
            drawCircle(scheme.surface, 6.dp.toPx(), p)
            drawCircle(tint, 4.dp.toPx(), p)
        }

        labels.forEachIndexed { i, layout ->
            val anchor = point(i, 1f)
            val angle = -PI / 2 + 2 * PI * i / axes.size
            // Push the label away from the rim along the spoke, by half of its own extent in that direction.
            val push = 8.dp.toPx()
            val x = anchor.x + (cos(angle) * (layout.size.width / 2f + push)).toFloat() - layout.size.width / 2f
            val y = anchor.y + (sin(angle) * (layout.size.height / 2f + push)).toFloat() - layout.size.height / 2f
            drawText(layout, topLeft = Offset(x.coerceIn(0f, size.width - layout.size.width), y.coerceIn(0f, size.height - layout.size.height)))
        }
    }
}

/** [this] with its hue turned by [degrees], kept lively enough to read on the card (saturation ≥ .55, value ≥ .75). */
internal fun Color.turnedHue(degrees: Float): Color {
    val hsv = rgbToHsv(red, green, blue)
    return Color.hsv((hsv[0] + degrees + 360f) % 360f, hsv[1].coerceAtLeast(0.55f), hsv[2].coerceAtLeast(0.75f))
}

/** A closed curve through [points] (Catmull-Rom turned into cubic Béziers): round, no corners. */
private fun smoothClosedPath(points: List<Offset>): Path {
    val path = Path()
    val n = points.size
    path.moveTo(points[0].x, points[0].y)
    for (i in 0 until n) {
        val p0 = points[(i - 1 + n) % n]
        val p1 = points[i]
        val p2 = points[(i + 1) % n]
        val p3 = points[(i + 2) % n]
        path.cubicTo(
            p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
            p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
            p2.x, p2.y,
        )
    }
    path.close()
    return path
}

/** The colour at [t] (0..1) along [palette], blended between its stops. */
private fun paletteColor(palette: List<Color>, t: Float): Color {
    val scaled = t.coerceIn(0f, 1f) * (palette.size - 1)
    val index = scaled.toInt().coerceAtMost(palette.size - 2)
    return lerp(palette[index], palette[index + 1], scaled - index)
}

private fun TextMeasurer.measureLabel(text: String, style: androidx.compose.ui.text.TextStyle, width: Int): TextLayoutResult =
    measure(text, style, TextOverflow.Ellipsis, softWrap = true, maxLines = 2, constraints = Constraints(maxWidth = width))

/** `[hue 0..360, saturation 0..1, value 0..1]` of an RGB color (components 0..1). */
private fun rgbToHsv(r: Float, g: Float, b: Float): FloatArray {
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val hue = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }
    return floatArrayOf(if (hue < 0f) hue + 360f else hue, if (max == 0f) 0f else delta / max, max)
}
