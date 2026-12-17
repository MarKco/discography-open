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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** A person in a ranking: [note] (their roles) sits under the name, [linked] makes the name open their page. */
@Immutable
data class PersonBar(val name: String, val note: String, val value: Float, val valueText: String, val linked: Boolean)

/**
 * [HorizontalBars] for people: the name (underlined when [PersonBar.linked]) goes to [onNameClick], the rest of the row to
 * [onBarClick], and a line with the roles sits under the name.
 */
@Composable
fun PeopleBars(
    bars: List<PersonBar>,
    color: Color,
    modifier: Modifier = Modifier,
    onNameClick: (Int) -> Unit,
    onBarClick: (Int) -> Unit,
) {
    if (bars.isEmpty()) return
    val max = bars.maxOf { it.value }.coerceAtLeast(0.001f)
    val growth by rememberGrowth("peopleBarsGrowth")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        bars.forEachIndexed { index, bar ->
            PersonBarRow(bar, (bar.value / max * growth).coerceAtLeast(0.01f), index == 0, color, { onNameClick(index) }, { onBarClick(index) })
        }
    }
}

/** One person of [PeopleBars]; also the row of the full list. */
@Composable
internal fun PersonBarRow(bar: PersonBar, fraction: Float, highlighted: Boolean, color: Color, onNameClick: () -> Unit, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The name is only as wide as its text, so a tap beside it opens the records, not the page.
            Box(Modifier.weight(1f)) {
                Text(
                    bar.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (bar.linked) TextDecoration.Underline else null,
                    modifier = if (bar.linked) Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onNameClick) else Modifier,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(bar.valueText, style = MaterialTheme.typography.labelLarge, color = color)
        }
        if (bar.note.isNotEmpty()) {
            Text(
                bar.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
