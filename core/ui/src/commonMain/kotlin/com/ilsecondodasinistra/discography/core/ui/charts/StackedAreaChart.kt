package com.ilsecondodasinistra.discography.core.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

/** One band of [StackedAreaChart]: [shares] per column (0..1, all bands of a month add up to 1; all 0 = nothing that month). */
@Immutable
data class AreaBand(val label: String, val color: Color, val shares: List<Float>)

/** A label of the vertical axis at [fraction] (0 = bottom, 1 = top) of the chart's height. */
@Immutable
data class AreaAxisTick(val fraction: Float, val label: String)

private val AXIS_WIDTH = 40.dp
private val TOP_PAD = 8.dp
private val BOTTOM_AXIS = 24.dp
private val EDGE_PAD = 12.dp
private val MIN_LABEL_THICKNESS = 20.dp
private const val MAX_CONTENT_PX = 200_000

/**
 * Share chart ("market share over time"): the bands (bottom to top) always fill the whole height, so it shows how
 * the weight of each one changes column by column (a day, a week or a month). [ticks] = the axis text each column
 * would like to show (null = none); the ones that don't fit next to the previous label are dropped. With [columnWidth]
 * every column has that width and the chart scrolls (starting at the latest one); without it the whole history is
 * fitted in the width. [onSelect] (tap a column; tap it again to clear) is optional: without it the chart is not interactive.
 * Counts instead of shares: pass [AreaBand.shares] as count / top of the axis (bands add up to at most 1) and the labels in [yAxis].
 */
@Composable
fun StackedAreaChart(
    ticks: List<String?>,
    bands: List<AreaBand>,
    modifier: Modifier = Modifier,
    columnWidth: Dp? = null,
    selected: Int? = null,
    onSelect: ((Int?) -> Unit)? = null,
    yAxis: List<AreaAxisTick>? = null,
    /** Called with the first and last column on screen (all of them when the chart fits its width), each time scrolling moves them. */
    onVisibleColumns: ((IntRange) -> Unit)? = null,
) {
    if (ticks.size < 2) return
    val growth by rememberGrowth("trend")
    val measurer = rememberTextMeasurer()
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
    val lineColor = MaterialTheme.colorScheme.onSurface
    val labelStyle = MaterialTheme.typography.labelSmall
    val density = LocalDensity.current
    // Compose can't lay out a view wider than ~262 000 px (Constraints throws): with a long history of days the columns narrow to fit.
    val columnWidth = columnWidth?.let { wanted ->
        val limit = with(density) { MAX_CONTENT_PX.toDp() } - EDGE_PAD * 2
        minOf(wanted, limit / (ticks.size - 1))
    }
    Row(modifier) {
        Canvas(Modifier.width(AXIS_WIDTH).fillMaxHeight()) {
            val top = TOP_PAD.toPx()
            val height = size.height - top - BOTTOM_AXIS.toPx()
            (yAxis ?: listOf(0, 25, 50, 75, 100).map { AreaAxisTick(it / 100f, "$it%") }).forEach { tick ->
                val text = measurer.measure(tick.label, labelStyle)
                val y = (top + height * (1 - tick.fraction) - text.size.height / 2f).coerceIn(0f, size.height - text.size.height)
                drawText(text, axisColor, Offset(size.width - text.size.width - 6.dp.toPx(), y))
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            val content = if (columnWidth == null) maxWidth else maxOf(maxWidth, columnWidth * (ticks.size - 1) + EDGE_PAD * 2)
            val scroll = rememberScrollState()
            if (columnWidth != null) {
                LaunchedEffect(ticks.size) { scroll.scrollTo(snapshotFlow { scroll.maxValue }.first { it > 0 }) }
            }
            if (onVisibleColumns != null) {
                val report by rememberUpdatedState(onVisibleColumns)
                LaunchedEffect(ticks.size, columnWidth, maxWidth) {
                    snapshotFlow { scroll.value }.map { offset ->
                        if (columnWidth == null) return@map 0 until ticks.size
                        // The same geometry as the drawing: columns [columnWidth] apart, [EDGE_PAD] before the first one.
                        val pad = with(density) { EDGE_PAD.toPx() }
                        val step = with(density) { columnWidth.toPx() }
                        val viewport = with(density) { maxWidth.toPx() }
                        val first = ceil((offset - pad) / step).toInt().coerceIn(0, ticks.size - 1)
                        val last = floor((offset + viewport - pad) / step).toInt().coerceIn(first, ticks.size - 1)
                        first..last
                    }.distinctUntilChanged().collect { report(it) }
                }
            }
            val currentSelected by rememberUpdatedState(selected)
            val tap = if (onSelect == null) Modifier else Modifier.pointerInput(ticks.size, content) {
                detectTapGestures { offset ->
                    val pad = EDGE_PAD.toPx()
                    val step = (size.width - 2 * pad) / (ticks.size - 1)
                    val index = ((offset.x - pad) / step).roundToInt().coerceIn(0, ticks.size - 1)
                    onSelect(if (index == currentSelected) null else index)
                }
            }
            val scrolling = if (columnWidth == null) Modifier else Modifier.horizontalScroll(scroll)
            Canvas(Modifier.fillMaxSize().then(scrolling).width(content).then(tap)) {
                drawAreas(ticks, bands, growth, measurer, labelStyle, axisColor, lineColor, selected)
            }
        }
    }
}

private fun DrawScope.drawAreas(
    ticks: List<String?>,
    bands: List<AreaBand>,
    growth: Float,
    measurer: TextMeasurer,
    labelStyle: androidx.compose.ui.text.TextStyle,
    axisColor: Color,
    lineColor: Color,
    selected: Int?,
) {
    val n = ticks.size
    val pad = EDGE_PAD.toPx()
    val top = TOP_PAD.toPx()
    val bottom = size.height - BOTTOM_AXIS.toPx()
    val height = bottom - top
    val step = (size.width - 2 * pad) / (n - 1)
    fun x(i: Int) = pad + step * i

    // cumulative upper edge of each band, bottom to top
    val lower = FloatArray(n)
    val edges = bands.map { band ->
        val low = lower.copyOf()
        for (i in 0 until n) lower[i] += band.shares[i]
        low to lower.copyOf()
    }
    fun y(value: Float) = bottom - height * value * growth

    bands.forEachIndexed { k, band ->
        val (low, up) = edges[k]
        val path = Path().apply {
            moveTo(x(0), y(up[0]))
            for (i in 1 until n) {
                val mid = (x(i - 1) + x(i)) / 2
                cubicTo(mid, y(up[i - 1]), mid, y(up[i]), x(i), y(up[i]))
            }
            lineTo(x(n - 1), y(low[n - 1]))
            for (i in n - 2 downTo 0) {
                val mid = (x(i + 1) + x(i)) / 2
                cubicTo(mid, y(low[i + 1]), mid, y(low[i]), x(i), y(low[i]))
            }
            close()
        }
        drawPath(path, band.color)
        drawPath(path, band.color, style = Stroke(1.dp.toPx()))
    }

    if (growth > 0.95f) {
        bands.forEachIndexed { k, band ->
            val (low, up) = edges[k]
            // the longest stretch of columns where the band is thick enough to hold its name
            var bestStart = -1
            var bestEnd = -1
            var start = -1
            for (i in 0..n) {
                val thick = i < n && (up[i] - low[i]) * height >= MIN_LABEL_THICKNESS.toPx()
                if (thick && start < 0) start = i
                if (!thick && start >= 0) {
                    if (bestStart < 0 || i - start > bestEnd - bestStart + 1) { bestStart = start; bestEnd = i - 1 }
                    start = -1
                }
            }
            if (bestStart < 0) return@forEachIndexed
            val text = measurer.measure(band.label, labelStyle.copy(color = if (band.color.luminance() > 0.5f) Color.Black else Color.White), maxLines = 1, softWrap = false)
            val runWidth = (bestEnd - bestStart) * step
            if (text.size.width + 12.dp.toPx() > runWidth) return@forEachIndexed
            val center = (bestStart + bestEnd) / 2
            val cx = pad + step * (bestStart + bestEnd) / 2f
            val cy = bottom - height * (low[center] + up[center]) / 2
            drawText(text, topLeft = Offset(cx - text.size.width / 2f, cy - text.size.height / 2f))
        }
    }

    // time axis: the labels that fit next to the previous one
    var lastRight = -Float.MAX_VALUE
    ticks.forEachIndexed { i, tick ->
        if (tick == null) return@forEachIndexed
        val text = measurer.measure(tick, labelStyle)
        val left = (x(i) - text.size.width / 2f).coerceAtLeast(0f)
        if (left < lastRight + 4.dp.toPx()) return@forEachIndexed
        drawText(text, axisColor, Offset(left, bottom + 6.dp.toPx()))
        lastRight = left + text.size.width
    }

    if (selected != null) {
        drawLine(lineColor, Offset(x(selected), top), Offset(x(selected), bottom), strokeWidth = 2.dp.toPx())
    }
}
