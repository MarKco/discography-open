package com.ilsecondodasinistra.discography.feature.overview

import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_growth_summary
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_growth_records
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_growth_others
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.CollectionGrowth
import com.ilsecondodasinistra.discography.core.ui.charts.AreaAxisTick
import com.ilsecondodasinistra.discography.core.ui.charts.AreaBand
import com.ilsecondodasinistra.discography.core.ui.charts.StackedAreaChart
import com.ilsecondodasinistra.discography.core.ui.charts.pieColors
import java.text.NumberFormat
import java.time.LocalDate

/**
 * "Crescita della collezione": records added per year, stacked by genre. Tap a year to see its figures in the legend and to open its records
 * through [onYearRecords] (the year as text, like the "Dischi aggiunti per anno" bars).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GrowthBody(growth: CollectionGrowth, onYearRecords: (String) -> Unit) {
    val number = NumberFormat.getIntegerInstance(italian)
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val (axisTop, axisValues) = growth.axis
    val primary = MaterialTheme.colorScheme.primary
    val others = MaterialTheme.colorScheme.outlineVariant
    val othersLabel = stringResource(Res.string.feature_overview_growth_others)
    val colors = remember(primary, growth.series.size) { pieColors(primary, growth.series.size) }
    val bands = growth.series.mapIndexed { k, s ->
        AreaBand(s.genre ?: othersLabel, if (s.genre == null) others else colors[k], s.counts.map { it.toFloat() / axisTop })
    }
    val thisYear = growth.totals.getOrNull(growth.years.indexOf(LocalDate.now().year)) ?: 0
    growth.peak?.let { (year, count) ->
        Text(
            stringResource(Res.string.feature_overview_growth_summary, thisYear, year, count),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    StackedAreaChart(
        ticks = growth.years.map { it.toString() },
        bands = bands,
        modifier = Modifier.fillMaxWidth().height(220.dp).padding(top = 12.dp),
        selected = selected,
        onSelect = { selected = it },
        yAxis = axisValues.map { AreaAxisTick(it.toFloat() / axisTop, number.format(it)) },
    )
    val index = selected?.takeIf { it in growth.years.indices }
    FlowRow(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // The selected year's figures; with none selected, the whole history.
        growth.series.forEachIndexed { k, s ->
            val count = if (index == null) s.counts.sum() else s.counts[index]
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(bands[k].color)) {}
                Text("${bands[k].label} · ${number.format(count)}", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    if (index != null) {
        val year = growth.years[index]
        TextButton(onClick = { onYearRecords(year.toString()) }) {
            Text(stringResource(Res.string.feature_overview_growth_records, year, number.format(growth.totals[index])))
        }
    }
}
