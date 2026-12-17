package com.ilsecondodasinistra.discography.core.ui.charts

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_ranking_items
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.ui.unit.dp

/**
 * The whole ranking in a sheet ("Mostra tutte"): a lazy list, so only the rows on screen are built (thousands of rows in a plain
 * column froze the app). [bar] turns an item into its bar and is composed per visible row; [maxValue] is the largest value,
 * which sets the length of the bars (square root with [sqrtScale]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> BarsSheet(
    title: String,
    items: List<T>,
    maxValue: Float,
    color: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sqrtScale: Boolean = false,
    onItemClick: ((T) -> Unit)? = null,
    bar: @Composable (T) -> ChartBar,
) {
    fun scaled(value: Float) = if (sqrtScale) kotlin.math.sqrt(value.coerceAtLeast(0f)) else value
    val max = scaled(maxValue).coerceAtLeast(0.001f)
    RankingSheet(title, items.size, onDismiss, modifier) {
        itemsIndexed(items) { index, item ->
            val b = bar(item)
            BarRow(b, (scaled(b.value) / max).coerceAtLeast(0.01f), index == 0, color, onItemClick?.let { { it(item) } })
        }
    }
}

/** [BarsSheet] for people: the name opens their page ([onNameClick]), the rest of the row [onItemClick]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> PeopleBarsSheet(
    title: String,
    items: List<T>,
    maxValue: Float,
    color: Color,
    onDismiss: () -> Unit,
    onNameClick: (T) -> Unit,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    bar: @Composable (T) -> PersonBar,
) {
    val max = maxValue.coerceAtLeast(0.001f)
    RankingSheet(title, items.size, onDismiss, modifier) {
        itemsIndexed(items) { index, item ->
            val b = bar(item)
            PersonBarRow(b, (b.value / max).coerceAtLeast(0.01f), index == 0, color, { onNameClick(item) }, { onItemClick(item) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RankingSheet(title: String, count: Int, onDismiss: () -> Unit, modifier: Modifier, rows: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
        Text(
            pluralStringResource(Res.plurals.core_ui_ranking_items, count, count),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        LazyColumn(Modifier.navigationBarsPadding(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), content = rows)
    }
}
