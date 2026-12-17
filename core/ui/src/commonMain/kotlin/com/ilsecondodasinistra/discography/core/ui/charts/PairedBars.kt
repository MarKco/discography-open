package com.ilsecondodasinistra.discography.core.ui.charts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.dp

/** A row of [PairedBars]: two values with their texts (shown only for the series that are on). */
@Immutable
data class PairedBar(val label: String, val first: Float, val firstText: String, val second: Float, val secondText: String)

/**
 * Horizontal bars, two per row ([firstColor] and [secondColor]); [showFirst]/[showSecond] hide a series. Both
 * share one scale, so the bars are comparable.
 */
@Composable
fun PairedBars(
    rows: List<PairedBar>,
    showFirst: Boolean,
    showSecond: Boolean,
    firstColor: Color,
    secondColor: Color,
    modifier: Modifier = Modifier,
) {
    if (rows.isEmpty()) return
    val max = rows.maxOf { row ->
        maxOf(if (showFirst) row.first else 0f, if (showSecond) row.second else 0f)
    }.coerceAtLeast(0.001f)
    val growth by rememberGrowth("pairedBarsGrowth")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    row.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(76.dp),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (showFirst) Bar(row.first, row.firstText, max, growth, firstColor)
                    if (showSecond) Bar(row.second, row.secondText, max, growth, secondColor)
                }
            }
        }
    }
}

@Composable
private fun Bar(value: Float, text: String, max: Float, growth: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Bars use 80 % of the width, the rest is for the value text.
        Box(Modifier.weight(0.78f)) {
            Box(
                Modifier
                    .fillMaxWidth((value / max * growth).coerceIn(0.01f, 1f))
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(color),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = color, modifier = Modifier.weight(0.22f))
    }
}

/** Colored dot + name, for the legend of a chart. */
@Composable
fun LegendDot(color: Color, label: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(10.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
