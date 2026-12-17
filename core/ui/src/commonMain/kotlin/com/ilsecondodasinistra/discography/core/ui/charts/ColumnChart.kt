package com.ilsecondodasinistra.discography.core.ui.charts

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One column: [label] under it, [marker] below the label (e.g. the year when it changes). */
@Immutable
data class ChartColumn(val label: String, val value: Float, val detail: String, val marker: String? = null)

/**
 * Horizontally scrollable column chart. It opens scrolled to the end (most recent columns on
 * the right); tapping a column shows its [ChartColumn.detail] above the chart.
 */
@Composable
fun ColumnChart(
    columns: List<ChartColumn>,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 110.dp,
    columnWidth: Dp = 24.dp,
    /** Called after a column is selected by a tap (e.g. to show what's behind it). */
    onColumnClick: ((Int) -> Unit)? = null,
    /** Open scrolled to the newest (last) column; when false, at the start with the tallest column selected. */
    startAtEnd: Boolean = true,
) {
    if (columns.isEmpty()) return
    // Not 1: weighted listens can all be below it (a single half listen is still the tallest column).
    val max = columns.maxOf { it.value }.coerceAtLeast(0.001f)
    var selected by rememberSaveable(columns.size) { mutableIntStateOf(if (startAtEnd) columns.lastIndex else columns.indices.maxBy { columns[it].value }) }
    val scroll = rememberScrollState()
    // Also when the columns change (year/month toggle, another period): the chart always shows the latest ones.
    LaunchedEffect(columns.size, scroll.maxValue) { if (startAtEnd) scroll.scrollTo(scroll.maxValue) }
    val growth by rememberGrowth("columnsGrowth")
    Column(modifier) {
        AnimatedContent(columns.getOrNull(selected)?.detail.orEmpty(), label = "columnDetail") { detail ->
            Text(
                detail,
                style = MaterialTheme.typography.labelLarge,
                color = color,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(scroll),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            columns.forEachIndexed { index, column ->
                Column(
                    Modifier
                        .width(columnWidth)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            selected = index
                            onColumnClick?.invoke(index)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(height).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(fraction = (column.value / max * growth).coerceAtLeast(0.015f))
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                .background(
                                    when {
                                        column.value == 0f -> color.copy(alpha = 0.15f)
                                        index == selected -> color
                                        else -> color.copy(alpha = 0.5f)
                                    },
                                ),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        column.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (index == selected) color else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                    )
                    // The year may be wider than a column: let it overflow to the right.
                    Text(
                        column.marker.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.Start, unbounded = true),
                    )
                }
            }
        }
    }
}
