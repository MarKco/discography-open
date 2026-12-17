package com.ilsecondodasinistra.discography.feature.listeningstats

import org.jetbrains.compose.resources.StringResource
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_week_from
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_top
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_title
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_tap
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_share_note
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_scale_week
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_scale_month
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_scale_day
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_scale_auto
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_others
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_month_total
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_isolated_hint
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_few
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_day_until
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_by_record
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_by_artist
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_all_time
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_measure_listens
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_measure_hours
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_back
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.ilsecondodasinistra.discography.core.ui.LastfmBadge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.remember
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_trend_visible
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.model.StatsMeasure
import com.ilsecondodasinistra.discography.core.model.Trend
import com.ilsecondodasinistra.discography.core.model.TREND_WINDOW_DAYS
import com.ilsecondodasinistra.discography.core.model.TrendBy
import com.ilsecondodasinistra.discography.core.model.TrendScale
import com.ilsecondodasinistra.discography.core.ui.charts.AreaBand
import com.ilsecondodasinistra.discography.core.ui.charts.StackedAreaChart
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MONTH_TITLE = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.ITALIAN)
private val DAY_TITLE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)
private val MONTH_SHORT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ITALIAN)

/**
 * Full screen: the share of each artist / record over the whole history, month by month. It follows the phone's rotation (no lock): upright the chart is on top
 * and the legend under it, with the chips in a row of their own; sideways the chart has the legend at its side and the chips sit next to the title.
 */
@Composable
internal fun TrendScreen(viewModel: TrendViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    // key of the series shown alone (tap on its legend row); gone from the top N = back to all
    var isolated by rememberSaveable { mutableStateOf<String?>(null) }
    val trend = state.trend
    val bands = trend.bands(stringResource(Res.string.feature_listeningstats_trend_others))
    val isolatedIndex = trend.series.indexOfFirst { it.key == isolated }
    // The columns on screen (the chart scrolls sideways): the legend only lists what is in them. Starts again when the chart is made of other columns.
    var visible by remember(trend.starts.size, trend.scale) { mutableStateOf<IntRange?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        val sideways = maxWidth > maxHeight
        val chartHeight = (maxHeight * UPRIGHT_CHART_SHARE).coerceAtLeast(UPRIGHT_CHART_MIN)
        Column(Modifier.fillMaxSize().padding(end = 12.dp)) {
            val title = @Composable {
                Text(stringResource(Res.string.feature_listeningstats_trend_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(end = 12.dp))
                // With the Last.fm switch on its history is in the chart too: the mark says so.
                if (state.streaming) LastfmBadge(Modifier.padding(end = 12.dp), size = 20.dp)
            }
            val chips = @Composable {
                TrendChips(state, onBy = { selected = null; isolated = null; viewModel.setBy(it) }, onTop = { selected = null; isolated = null; viewModel.setTopN(it) },
                    onScale = { selected = null; viewModel.setScale(it) }, onMeasure = viewModel::setMeasure)
            }
            if (sideways) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BackButton(onBack)
                    title()
                    chips()
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BackButton(onBack)
                    title()
                }
                Row(Modifier.padding(start = 12.dp, bottom = 4.dp)) { chips() }
            }
            when {
                state.loading -> Unit
                trend.starts.size < 2 -> Text(
                    stringResource(Res.string.feature_listeningstats_trend_few),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
                else -> {
                    val chart = @Composable { modifier: Modifier ->
                        StackedAreaChart(
                            ticks = trend.ticks(detailed = true),
                            bands = if (isolatedIndex >= 0) listOf(bands[isolatedIndex]) else bands,
                            modifier = modifier,
                            columnWidth = if (trend.scale == TrendScale.Day) 18.dp else 28.dp,
                            selected = selected,
                            onSelect = { selected = it },
                            onVisibleColumns = { visible = it },
                        )
                    }
                    val legend = @Composable { modifier: Modifier ->
                        Legend(
                            trend, bands, state.measure, state.by, selected, isolatedIndex, visible,
                            onIsolate = { index -> isolated = trend.series[index].key.takeIf { index != isolatedIndex } },
                            lazy = sideways,
                            modifier = modifier,
                        )
                    }
                    if (sideways) {
                        Row(Modifier.fillMaxSize().padding(start = 8.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            chart(Modifier.weight(1f).fillMaxSize())
                            legend(Modifier.width(210.dp).fillMaxSize())
                        }
                    } else {
                        // Upright the page scrolls: the chart keeps most of the screen (it is not squeezed to leave room for the legend) and the legend is under it.
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            chart(Modifier.fillMaxWidth().height(chartHeight))
                            legend(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

/** The chart of the upright screen: this share of the height of the screen, never less than the minimum (a short window); the legend is under it, the page scrolls. */
private const val UPRIGHT_CHART_SHARE = 0.72f
private val UPRIGHT_CHART_MIN = 360.dp

@Composable
private fun BackButton(onBack: () -> Unit) {
    FilledTonalIconButton(onClick = onBack, modifier = Modifier.padding(12.dp).size(44.dp)) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_listeningstats_back))
    }
}

/** Artists / records, how many, the column length and listens / hours: one row that scrolls sideways when it does not fit. */
@Composable
private fun TrendChips(state: TrendUiState, onBy: (TrendBy) -> Unit, onTop: (Int) -> Unit, onScale: (TrendScale?) -> Unit, onMeasure: (StatsMeasure) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TrendBy.entries.forEach { by ->
            FilterChip(
                selected = state.by == by,
                onClick = { onBy(by) },
                label = { Text(stringResource(if (by == TrendBy.Artist) Res.string.feature_listeningstats_trend_by_artist else Res.string.feature_listeningstats_trend_by_record)) },
            )
        }
        TrendViewModel.TOP_OPTIONS.forEach { n ->
            FilterChip(
                selected = state.topN == n,
                onClick = { onTop(n) },
                label = { Text(stringResource(Res.string.feature_listeningstats_trend_top, n)) },
            )
        }
        ScaleChip(null, state.scale, state.autoScale, onScale)
        TrendScale.entries.forEach { scale -> ScaleChip(scale, state.scale, state.autoScale, onScale) }
        StatsMeasure.entries.forEach { measure ->
            FilterChip(
                selected = state.measure == measure,
                onClick = { onMeasure(measure) },
                label = { Text(stringResource(if (measure == StatsMeasure.Listens) Res.string.feature_listeningstats_measure_listens else Res.string.feature_listeningstats_measure_hours)) },
            )
        }
    }
}

/** "Auto" ([scale] null) or one of the scales; the automatic one says which scale it is using. */
@Composable
private fun ScaleChip(scale: TrendScale?, chosen: TrendScale?, used: TrendScale, onClick: (TrendScale?) -> Unit) {
    FilterChip(
        selected = chosen == scale,
        onClick = { onClick(scale) },
        label = {
            Text(
                when (scale) {
                    null -> stringResource(Res.string.feature_listeningstats_trend_scale_auto, stringResource(used.label()))
                    else -> stringResource(scale.label())
                },
            )
        },
    )
}

private fun TrendScale.label(): StringResource = when (this) {
    TrendScale.Day -> Res.string.feature_listeningstats_trend_scale_day
    TrendScale.Week -> Res.string.feature_listeningstats_trend_scale_week
    TrendScale.Month -> Res.string.feature_listeningstats_trend_scale_month
}

@Composable
private fun columnTitle(trend: Trend, index: Int): String {
    val day = trend.starts[index]
    return when (trend.scale) {
        TrendScale.Month -> day.format(MONTH_TITLE).replaceFirstChar { it.uppercase() }
        TrendScale.Week -> stringResource(Res.string.feature_listeningstats_trend_week_from, day.format(DAY_TITLE))
        TrendScale.Day -> stringResource(Res.string.feature_listeningstats_trend_day_until, TREND_WINDOW_DAYS, day.format(DAY_TITLE))
    }
}

/**
 * Names and shares, top to bottom like the chart: at the selected month, or over the part of the chart that is on screen (the whole history when it all is). Only what is in
 * that part is listed. [lazy] = a list of its own that scrolls (the side legend); otherwise plain rows for a page that scrolls (the upright screen).
 */
@Composable
private fun Legend(
    trend: Trend,
    bands: List<AreaBand>,
    measure: StatsMeasure,
    by: TrendBy,
    selected: Int?,
    isolatedIndex: Int,
    visible: IntRange?,
    onIsolate: (Int) -> Unit,
    lazy: Boolean,
    modifier: Modifier,
) {
    val totals = trend.totals
    val values = trend.series.map { it.values } + listOfNotNull(trend.others)
    val last = trend.starts.size - 1
    val range = visible?.let { it.first.coerceIn(0, last)..it.last.coerceIn(0, last) } ?: 0..last
    val partial = range.first > 0 || range.last < last
    fun inRange(v: List<Float>) = range.sumOf { v[it].toDouble() }.toFloat()
    val rangeTotal = inRange(totals)
    val shares = values.map { v ->
        if (selected != null) v[selected] / totals[selected].coerceAtLeast(Float.MIN_VALUE)
        else inRange(v) / rangeTotal.coerceAtLeast(Float.MIN_VALUE)
    }
    // Top to bottom like the bands; a series with nothing in the part on screen is not there (the one shown alone stays, so it can be put back).
    val rows = bands.indices.reversed().filter { i -> i == isolatedIndex || (if (selected != null) values[i][selected] > 0f else inRange(values[i]) > 0f) }
    val header = @Composable {
        Text(
            when {
                selected != null -> stringResource(Res.string.feature_listeningstats_trend_month_total, columnTitle(trend, selected), valueText(measure, totals[selected]))
                partial -> stringResource(Res.string.feature_listeningstats_trend_visible, rangeLabel(trend, range))
                else -> stringResource(Res.string.feature_listeningstats_trend_all_time)
            },
            style = MaterialTheme.typography.titleSmall,
        )
        if (selected == null || isolatedIndex >= 0) {
            Text(
                stringResource(if (isolatedIndex >= 0) Res.string.feature_listeningstats_trend_isolated_hint else Res.string.feature_listeningstats_trend_tap),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val row = @Composable { i: Int ->
        // "Altri" (after the series) can't be shown alone; while one series is isolated the others are dimmed
        val isolatable = i < trend.series.size
        val dimmed = isolatedIndex >= 0 && i != isolatedIndex
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                .background(if (i == isolatedIndex) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                .then(if (isolatable) Modifier.clickable { onIsolate(i) } else Modifier)
                .alpha(if (dimmed) 0.45f else 1f)
                .padding(vertical = 3.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(bands[i].color))
            Text(
                bands[i].label,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Text("${(shares[i] * 100).let { if (it > 0f && it < 1f) "<1" else "${it.toInt()}" }}%", style = MaterialTheme.typography.labelMedium)
        }
    }
    val note = @Composable {
        if (by == TrendBy.Artist) {
            Text(
                stringResource(Res.string.feature_listeningstats_trend_share_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
    Column(modifier) {
        header()
        if (lazy) {
            LazyColumn(Modifier.weight(1f).padding(top = 8.dp)) {
                items(rows) { i -> row(i) }
                item { note() }
            }
        } else {
            Column(Modifier.padding(top = 8.dp)) {
                rows.forEach { i -> row(i) }
                note()
            }
        }
    }
}

/** "mar 2024 – nov 2026": the first and last column on screen (months for a monthly chart, days otherwise). */
private fun rangeLabel(trend: Trend, range: IntRange): String {
    val format = if (trend.scale == TrendScale.Month) MONTH_SHORT else DAY_TITLE
    return "${trend.starts[range.first].format(format)} – ${trend.starts[range.last].format(format)}"
}
