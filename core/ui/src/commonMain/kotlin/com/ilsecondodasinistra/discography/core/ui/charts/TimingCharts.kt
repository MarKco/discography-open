package com.ilsecondodasinistra.discography.core.ui.charts

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.ListeningTiming
import java.time.DayOfWeek
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sqrt

/** How strongly a cell of [value] is drawn against the largest ([max]) one: 0 = empty, otherwise 0.18..1. */
private fun intensity(value: Float, max: Float): Float =
    if (value <= 0f || max <= 0f) 0f else 0.18f + 0.82f * sqrt(value / max)

/**
 * Weekday × hour grid: one row per day (Monday first), one column per hour, a cell as dark as its listens. The grid
 * fills the width. [detail] writes the text above the chart for the selected cell.
 */
@Composable
fun TimingHeatmap(
    timing: ListeningTiming,
    color: Color,
    dayLabel: (DayOfWeek) -> String,
    detail: @Composable (DayOfWeek, Int, Float) -> String,
    modifier: Modifier = Modifier,
    onCellClick: (DayOfWeek, Int) -> Unit = { _, _ -> },
) {
    val max = timing.max
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    val empty = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    Column(modifier) {
        val shown = selected.takeIf { it >= 0 }?.let { DayOfWeek.entries[it / 24] to it % 24 }
        AnimatedContent(
            shown?.let { (day, hour) -> detail(day, hour, timing.cell(day, hour)) }.orEmpty(),
            label = "timingCellDetail",
        ) { text ->
            Text(
                text.ifEmpty { " " },
                style = MaterialTheme.typography.labelLarge,
                color = color,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
        val labelWidth = 32.dp
        val gap = 2.dp
        val rowHeight = 16.dp
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cell = ((maxWidth - labelWidth - gap * 24) / 24).coerceAtLeast(8.dp)
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                DayOfWeek.entries.forEach { day ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            dayLabel(day),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.size(width = labelWidth - gap, height = rowHeight),
                        )
                        repeat(24) { hour ->
                            val value = timing.cell(day, hour)
                            val index = day.ordinal * 24 + hour
                            Box(
                                Modifier
                                    .size(cell, rowHeight)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (value <= 0f) empty else color.copy(alpha = intensity(value, max)))
                                    .then(
                                        if (value > 0f) Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            selected = index
                                            onCellClick(day, hour)
                                        } else Modifier,
                                    ),
                            ) {
                                if (index == selected) {
                                    Box(Modifier.size(cell, rowHeight).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)))
                                }
                            }
                        }
                    }
                }
                Row(Modifier.padding(start = labelWidth)) {
                    Box(Modifier.size(width = (cell + gap) * 24, height = 16.dp)) {
                        listOf(0, 6, 12, 18).forEach { hour ->
                            Text(
                                "$hour",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = (cell + gap) * hour),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The 24 hours as a clock: a bar per hour starting at 12 o'clock (midnight) and going clockwise, as long as its
 * listens. [hours] has 24 values. Tapping a bar selects it ([detail] writes the text above) and calls [onHourClick].
 */
@Composable
fun TimingClock(
    hours: List<Float>,
    color: Color,
    detail: @Composable (Int, Float) -> String,
    modifier: Modifier = Modifier,
    size: Dp = 260.dp,
    onHourClick: (Int) -> Unit = {},
) {
    require(hours.size == 24)
    val max = hours.max()
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    val growth by rememberGrowth("clockGrowth")
    val measurer = rememberTextMeasurer()
    val scheme = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = scheme.onSurfaceVariant)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(
            selected.takeIf { it >= 0 }?.let { detail(it, hours[it]) }.orEmpty(),
            label = "timingHourDetail",
            modifier = Modifier.fillMaxWidth(),
        ) { text ->
            Text(
                text.ifEmpty { " " },
                style = MaterialTheme.typography.labelLarge,
                color = color,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
        // The tap handler outlives recompositions with the same hours: it must call the current callback.
        val onHour by rememberUpdatedState(onHourClick)
        Canvas(
            Modifier
                .widthIn(max = size)
                .fillMaxWidth()
                .aspectRatio(1f)
                .pointerInput(hours) {
                    detectTapGestures { tap ->
                        val dx = tap.x - this.size.width / 2f
                        val dy = tap.y - this.size.height / 2f
                        val radius = this.size.width / 2f
                        if (hypot(dx, dy) < radius * 0.2f || hypot(dx, dy) > radius) return@detectTapGestures
                        // 0 at 12 o'clock, clockwise.
                        val turn = clockwiseTurn(dx, dy)
                        val hour = (turn * 24).toInt().coerceIn(0, 23)
                        selected = hour
                        if (hours[hour] > 0f) onHour(hour)
                    }
                },
        ) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outer = this.size.minDimension / 2f - 16.dp.toPx()
            val inner = outer * 0.28f
            val step = 360f / 24
            // Guide rings and the hour spokes of 0, 6, 12 and 18.
            listOf(0.5f, 1f).forEach { f ->
                drawCircle(scheme.onSurface.copy(alpha = 0.06f), inner + (outer - inner) * f, center, style = Stroke(1.dp.toPx()))
            }
            hours.forEachIndexed { hour, value ->
                val length = (outer - inner) * (if (max > 0f) sqrt(value / max) else 0f) * growth
                val bar = length.coerceAtLeast(3.dp.toPx())
                val middle = inner + bar / 2f
                drawArc(
                    color = when {
                        value <= 0f -> color.copy(alpha = 0.15f)
                        hour == selected -> color
                        else -> color.copy(alpha = 0.55f)
                    },
                    startAngle = -90f + hour * step + 1f,
                    sweepAngle = step - 2f,
                    useCenter = false,
                    topLeft = Offset(center.x - middle, center.y - middle),
                    size = Size(middle * 2, middle * 2),
                    style = Stroke(bar, cap = StrokeCap.Butt),
                )
            }
            listOf(0, 6, 12, 18).forEach { hour ->
                val layout = measurer.measure("$hour", labelStyle)
                val angle = -PI / 2 + 2 * PI * (hour + 0.5) / 24
                val r = outer + 4.dp.toPx() + maxOf(layout.size.width, layout.size.height) / 2f
                drawText(
                    layout,
                    topLeft = Offset(
                        center.x + (kotlin.math.cos(angle) * r).toFloat() - layout.size.width / 2f,
                        center.y + (kotlin.math.sin(angle) * r).toFloat() - layout.size.height / 2f,
                    ),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
