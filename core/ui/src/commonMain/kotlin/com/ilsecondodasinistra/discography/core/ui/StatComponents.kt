package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Building blocks shared by the statistics pages (Ascolti, Schei, Collezione).
 */

/** A KPI tile: label, big value, a note under it. [large] values (Ascolti) may wrap; the others stay on one line. */
@Composable
fun StatTile(label: String, value: String, note: String?, modifier: Modifier = Modifier, large: Boolean = false, onClick: (() -> Unit)? = null) {
    val shape = MaterialTheme.shapes.large
    val color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
    val content: @Composable () -> Unit = {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (large) {
                Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            } else {
                Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
            }
            Text(note.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (onClick != null) Surface(onClick = onClick, modifier = modifier, shape = shape, color = color, content = content)
    else Surface(modifier = modifier, shape = shape, color = color, content = content)
}

/** What a [StatTile] shows; [onClick] makes the tile a button. */
data class TileData(val label: String, val value: String, val note: String? = null, val onClick: (() -> Unit)? = null)

/** The summary tiles two by two, with the free half of an odd last row left empty. */
@Composable
fun StatTileGrid(tiles: List<TileData>, large: Boolean = false, horizontalPadding: Dp = 16.dp) {
    Column(Modifier.padding(horizontal = horizontalPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { StatTile(it.label, it.value, it.note, Modifier.weight(1f), large, it.onClick) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Small secondary text (notes under a chart, "nothing here yet"). */
@Composable
fun MutedText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

/** [SegmentedChoice] whose labels are string resources. */
@JvmName("SegmentedChoiceStringResource")
@Composable
fun <T> SegmentedChoice(options: List<Pair<T, StringResource>>, selected: T, onSelected: (T) -> Unit) {
    SegmentedChoice(options.map { (value, label) -> value to stringResource(label) }, selected, onSelected)
}

/** A full-width segmented choice; [options] pair each value with its label. */
@Composable
fun <T> SegmentedChoice(options: List<Pair<T, String>>, selected: T, onSelected: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelected(value) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
            ) { Text(label) }
        }
    }
}

/** "Label ........ value  note" row; [highlight] colors the value. */
@Composable
fun StatValueRow(label: String, value: String, note: String?, highlight: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        note?.let { Text("  $it", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
    }
}
