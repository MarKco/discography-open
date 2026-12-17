package com.ilsecondodasinistra.discography.core.ui.charts

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlin.math.roundToInt

/** One slice: [label] and [value] go in the legend, [detail] above the chart when it is selected. */
data class PieSlice(val label: String, val value: Float, val color: Color, val detail: String, val valueText: String)

/**
 * A donut: one arc per slice from 12 o'clock clockwise, as long as its share, with [centerText] (the total) in the hole and
 * the legend below (unless [legend] is off: a caller that draws its own, e.g. for two donuts side by side). Tapping a slice (or its
 * legend row) selects it and calls [onSliceClick] with its index in [slices].
 */
@Composable
fun PieChart(
    slices: List<PieSlice>,
    centerText: String,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    legend: Boolean = true,
    onSliceClick: ((Int) -> Unit)? = null,
) {
    val shown = slices.withIndex().filter { it.value.value > 0f }
    val total = shown.sumOf { it.value.value.toDouble() }.toFloat()
    if (shown.isEmpty() || total <= 0f) return
    var tapped by rememberSaveable { mutableIntStateOf(-1) }
    // A slice that dropped to zero (another period) is no longer drawn: neither is its detail.
    val selected = tapped.takeIf { i -> shown.any { it.index == i } } ?: -1
    // The tap handler outlives recompositions with the same values: it must call the current callback.
    val onClick by rememberUpdatedState(onSliceClick)
    val growth by rememberGrowth("pieGrowth")
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(slices.getOrNull(selected)?.detail.orEmpty(), label = "pieDetail", modifier = Modifier.fillMaxWidth()) { text ->
            Text(
                text.ifEmpty { " " },
                style = MaterialTheme.typography.labelLarge,
                color = scheme.primary,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
        Box(Modifier.widthIn(max = size).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .pointerInput(shown.map { it.value.value }) {
                        detectTapGestures { tap ->
                            val dx = tap.x - this.size.width / 2f
                            val dy = tap.y - this.size.height / 2f
                            val radius = this.size.width / 2f
                            if (hypot(dx, dy) < radius * 0.45f || hypot(dx, dy) > radius) return@detectTapGestures
                            val turn = clockwiseTurn(dx, dy) * total
                            var end = 0f
                            val hit = shown.firstOrNull { entry -> end += entry.value.value; turn < end } ?: shown.last()
                            tapped = hit.index
                            onClick?.invoke(hit.index)
                        }
                    },
            ) {
                val stroke = this.size.minDimension * 0.22f
                val diameter = this.size.minDimension - stroke - 8.dp.toPx()
                val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
                var start = -90f
                shown.forEach { (index, slice) ->
                    val sweep = slice.value / total * 360f * growth
                    val gap = if (shown.size > 1) 2f else 0f
                    drawArc(
                        color = if (selected < 0 || selected == index) slice.color else slice.color.copy(alpha = 0.45f),
                        startAngle = start + gap / 2f,
                        sweepAngle = (sweep - gap).coerceAtLeast(0.5f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(if (selected == index) stroke * 1.12f else stroke, cap = StrokeCap.Butt),
                    )
                    start += sweep
                }
            }
            Text(centerText, style = MaterialTheme.typography.headlineMedium, color = scheme.onSurface, textAlign = TextAlign.Center)
        }
        if (legend) Spacer(Modifier.size(16.dp))
        if (legend) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            slices.forEachIndexed { index, slice ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = slice.value > 0f) {
                            tapped = index
                            onSliceClick?.invoke(index)
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(slice.color))
                    Text(slice.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 10.dp).weight(1f))
                    Text(
                        "${slice.valueText} · ${(slice.value / total * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
