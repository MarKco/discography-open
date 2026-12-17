package com.ilsecondodasinistra.discography.core.ui.charts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Immutable
data class ChartBar(val label: String, val value: Float, val valueText: String)

/** Ranked horizontal bars: label above a bar proportional to the largest value, value on the right. */
@Composable
fun HorizontalBars(
    bars: List<ChartBar>,
    color: Color,
    modifier: Modifier = Modifier,
    onBarClick: ((Int) -> Unit)? = null,
    /** Bar lengths follow the square root of the values, so a few tiny ones stay visible next to a huge one. */
    sqrtScale: Boolean = false,
) {
    if (bars.isEmpty()) return
    fun scaled(value: Float) = if (sqrtScale) kotlin.math.sqrt(value.coerceAtLeast(0f)) else value
    val max = scaled(bars.maxOf { it.value }).coerceAtLeast(0.001f)
    val growth by rememberGrowth("barsGrowth")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        bars.forEachIndexed { index, bar ->
            BarRow(bar, (scaled(bar.value) / max * growth).coerceAtLeast(0.01f), index == 0, color, onBarClick?.let { { it(index) } })
        }
    }
}

/** One bar of [HorizontalBars]: label and value on a line, the bar under it ([fraction] of the width). Also the row of the full lists. */
@Composable
internal fun BarRow(bar: ChartBar, fraction: Float, highlighted: Boolean, color: Color, onClick: (() -> Unit)?) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                bar.label,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(bar.valueText, style = MaterialTheme.typography.labelLarge, color = color)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (highlighted) color else color.copy(alpha = 0.55f)),
        )
    }
}
