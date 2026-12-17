package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_compare_records_count
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_compare_listened
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_compare_collection
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.RecordStat
import com.ilsecondodasinistra.discography.core.ui.charts.PieChart
import com.ilsecondodasinistra.discography.core.ui.charts.PieSlice
import com.ilsecondodasinistra.discography.core.ui.formatListenWeight
import com.ilsecondodasinistra.discography.core.ui.listenCountText
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private val DONUT = 140.dp
private val VALUE_COLUMN = 92.dp

/** One category of a comparison: what the whole collection and what the listens of the period have in it. */
internal class ComparisonRow(
    val label: String,
    val color: Color,
    val collection: Float,
    val listened: Float,
    val collectionRecords: List<RecordStat>,
    val listenedRecords: List<RecordStat>,
)

/**
 * Two donuts side by side, the whole collection and the listens of the period ([byListens]: weighted listens, otherwise records
 * listened), and one legend with both counts and shares. A tap on a slice lists its records through [open].
 */
@Composable
internal fun ShareComparison(rows: List<ComparisonRow>, byListens: Boolean, open: (String, List<RecordStat>) -> Unit) {
    val collectionTitle = stringResource(Res.string.feature_listeningstats_compare_collection)
    val listenedTitle = stringResource(Res.string.feature_listeningstats_compare_listened)
    Row(Modifier.padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Donut(collectionTitle, rows, listens = false, value = { it.collection }, records = { it.collectionRecords }, open = open, modifier = Modifier.weight(1f))
        Donut(listenedTitle, rows, listens = byListens, value = { it.listened }, records = { it.listenedRecords }, open = open, modifier = Modifier.weight(1f))
    }
    Legend(rows, byListens, collectionTitle, listenedTitle)
}

@Composable
private fun Donut(
    title: String,
    rows: List<ComparisonRow>,
    listens: Boolean,
    value: (ComparisonRow) -> Float,
    records: (ComparisonRow) -> List<RecordStat>,
    open: (String, List<RecordStat>) -> Unit,
    modifier: Modifier,
) {
    val number = NumberFormat.getIntegerInstance(Locale.ITALIAN)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 8.dp))
        @Composable fun text(value: Float) =
            if (listens) listenCountText(value)
            else pluralStringResource(Res.plurals.feature_listeningstats_compare_records_count, value.toInt(), value.toInt())
        val slices = rows.map { row -> PieSlice(row.label, value(row), row.color, "${row.label}: ${text(value(row))}", text(value(row))) }
        val total = rows.sumOf { value(it).toDouble() }.toFloat()
        PieChart(
            slices = slices,
            centerText = if (listens) formatListenWeight(total) else number.format(total.toInt()),
            size = DONUT,
            legend = false,
            onSliceClick = { index -> open("$title · ${rows[index].label}", records(rows[index])) },
        )
    }
}

/** One legend for both donuts: what each category is, and its count and share in the collection and in what you listened to. */
@Composable
private fun Legend(rows: List<ComparisonRow>, byListens: Boolean, collectionTitle: String, listenedTitle: String) {
    val scheme = MaterialTheme.colorScheme
    val collectionTotal = rows.sumOf { it.collection.toDouble() }.toFloat()
    val listenedTotal = rows.sumOf { it.listened.toDouble() }.toFloat()
    fun text(value: Float, total: Float, listens: Boolean): String {
        val count = if (listens) formatListenWeight(value) else value.toInt().toString()
        return "$count · ${if (total > 0f) (value / total * 100).roundToInt() else 0}%"
    }
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            Text(collectionTitle, Modifier.width(VALUE_COLUMN), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, textAlign = TextAlign.End)
            Text(listenedTitle, Modifier.width(VALUE_COLUMN), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, textAlign = TextAlign.End)
        }
        rows.filter { it.collection > 0f || it.listened > 0f }.forEach { row ->
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(row.color))
                Text(row.label, Modifier.padding(start = 10.dp).weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text(text(row.collection, collectionTotal, listens = false), Modifier.width(VALUE_COLUMN), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, textAlign = TextAlign.End)
                Text(text(row.listened, listenedTotal, byListens), Modifier.width(VALUE_COLUMN), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, textAlign = TextAlign.End)
            }
        }
    }
}

/** "+9", "−3", "0": a difference in points of share. */
internal fun signedPoints(delta: Int): String = when {
    delta > 0 -> "+$delta"
    delta < 0 -> "−${-delta}"
    else -> "0"
}
