package com.ilsecondodasinistra.discography.feature.spending

import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_worth_label
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_valued_note
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_value_vs_spend
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_value_time
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_value_detail
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_unplaced_year
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_unplaced_month
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_trend_empty
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_trend
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_total_value
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_title
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_spent_label
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_sort_percent
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_sort_euro
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_shops
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_shop_others
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_shop_none
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_same_records
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_ripoffs
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_records
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_percent_note_ripoffs
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_percent_note_bargains
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_other_unknown
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_other_review
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_other_no_value
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_other_no_price
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_other_inherited
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_other_gifts
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_other
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_movers_up
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_movers_down
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_movers
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_most_paid
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_measure_spent
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_measure_records
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_least_paid
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_free
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_empty
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_diff_label
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_detail
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_by_year
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_by_month
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_bargains
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_bands
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_summary
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res as CoreUiRes
import com.ilsecondodasinistra.discography.core.ui.StatValueRow
import com.ilsecondodasinistra.discography.core.ui.SegmentedChoice
import com.ilsecondodasinistra.discography.core.ui.MutedText
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import com.ilsecondodasinistra.discography.core.ui.TimelineCard
import com.ilsecondodasinistra.discography.core.ui.rememberTimelineChoice
import com.ilsecondodasinistra.discography.core.ui.TimelineKindChips
import com.ilsecondodasinistra.discography.core.ui.TimelineFull
import com.ilsecondodasinistra.discography.core.ui.TimelineKind
import com.ilsecondodasinistra.discography.core.ui.TimelineKindFilter
import com.ilsecondodasinistra.discography.core.ui.TimelineStyle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.ilsecondodasinistra.discography.core.ui.NowPlayingLogo
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.designsystem.component.LocalHazeState
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.ShopMeasure
import com.ilsecondodasinistra.discography.core.model.SpendingSort
import com.ilsecondodasinistra.discography.core.model.format
import com.ilsecondodasinistra.discography.core.model.formatEuro
import com.ilsecondodasinistra.discography.core.ui.CollapsibleSection
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.StatusBarScrim
import com.ilsecondodasinistra.discography.core.ui.charts.ChartBar
import com.ilsecondodasinistra.discography.core.ui.charts.ChartColumn
import com.ilsecondodasinistra.discography.core.ui.charts.ColumnChart
import com.ilsecondodasinistra.discography.core.ui.charts.HorizontalBars
import dev.chrisbanes.haze.hazeSource
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val italian = Locale.ITALIAN
private val dayShort = DateTimeFormatter.ofPattern("d MMM", italian)
internal const val TOP = 5

@Composable
internal fun SpendingScreen(
    viewModel: SpendingViewModel,
    onRecordClick: (String) -> Unit,
    onKpiSettings: () -> Unit,
    tabBarPadding: Dp,
    embedded: Boolean = false,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Embedded in the "Statistiche" page, whose tab row already covers the status bar and names the page.
    val top = if (embedded) 0.dp else WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val accent = MaterialTheme.colorScheme.primary
    val haze = LocalHazeState.current
    Box(Modifier.fillMaxSize().then(if (haze != null) Modifier.hazeSource(haze) else Modifier)) {
        LazyColumn(contentPadding = PaddingValues(top = top + 16.dp, bottom = tabBarPadding + 32.dp)) {
            if (!embedded) {
                item(key = "title") {
                    Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.feature_spending_title),
                            style = MaterialTheme.typography.displaySmall,
                            modifier = Modifier.weight(1f),
                        )
                        NowPlayingLogo(onOpen = onRecordClick, hideWhenIdle = true)
                    }
                }
            }
            if (!state.loading && state.empty) {
                item(key = "empty") {
                    Text(
                        stringResource(Res.string.feature_spending_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
            if (state.loading || state.empty) return@LazyColumn

            item(key = "period") { PeriodChips(state.period, state.years, state.today.year, viewModel::setPeriod) }
            item(key = "kpis") {
                CollapsibleSection("spending.kpis", stringResource(CoreUiRes.string.core_ui_summary), onKpiSettings) {
                    Kpis(state, LocalNowPlaying.current.spendingKpis.visible)
                }
            }

            item(key = "timeline") { SpendingTimeline(state, onRecordClick) }
            item(key = "trend") {
                val series = state.series
                if (series != null) {
                    Card("trend", stringResource(Res.string.feature_spending_trend)) {
                        SegmentedChoice(
                            listOf(false to Res.string.feature_spending_by_year, true to Res.string.feature_spending_by_month),
                            state.monthly,
                            viewModel::setMonthly,
                        )
                        Spacer(Modifier.height(16.dp))
                        if (series.points.isEmpty()) {
                            MutedText(stringResource(Res.string.feature_spending_trend_empty))
                        } else {
                            val titles = series.points.map { pointTitle(it) }
                            ColumnChart(
                                columns = series.points.mapIndexed { index, point ->
                                    ChartColumn(
                                        label = point.month?.let { monthShort(it) } ?: "${point.year}",
                                        value = point.spentCents / 100f,
                                        detail = stringResource(
                                            Res.string.feature_spending_detail, titles[index], formatEuro(point.spentCents),
                                            pluralStringResource(Res.plurals.feature_spending_records, point.purchases, point.purchases),
                                        ),
                                        marker = if (point.month != null && (point.month == 1 || index == 0)) "${point.year}" else null,
                                    )
                                },
                                color = accent,
                                columnWidth = if (state.monthly) 30.dp else 48.dp,
                                onColumnClick = { index ->
                                    series.points[index].takeIf { it.items.isNotEmpty() }
                                        ?.let { viewModel.open(SpendingSheet.Items(titles[index], it.items)) }
                                },
                            )
                        }
                        if (series.unplaced > 0) {
                            MutedText(
                                pluralStringResource(
                                    if (state.monthly) Res.plurals.feature_spending_unplaced_month else Res.plurals.feature_spending_unplaced_year,
                                    series.unplaced, series.unplaced,
                                ),
                                Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }

            item(key = "bargains") {
                if (state.bargains.isNotEmpty()) {
                    val title = stringResource(Res.string.feature_spending_bargains)
                    Card("bargains", title) {
                        SegmentedChoice(
                            listOf(SpendingSort.Euro to Res.string.feature_spending_sort_euro, SpendingSort.Percent to Res.string.feature_spending_sort_percent),
                            state.sort,
                            viewModel::setSort,
                        )
                        MutedText(stringResource(Res.string.feature_spending_percent_note_bargains), Modifier.padding(top = 10.dp, bottom = 6.dp))
                        Ranking(state.bargains, RankKind.Bargain, title, viewModel::open, onRecordClick)
                    }
                }
            }
            item(key = "ripoffs") {
                if (state.ripOffs.isNotEmpty() && !LocalNowPlaying.current.hideRipOffs) {
                    val title = stringResource(Res.string.feature_spending_ripoffs)
                    Card("ripoffs", title) {
                        MutedText(stringResource(Res.string.feature_spending_percent_note_ripoffs), Modifier.padding(bottom = 6.dp))
                        Ranking(state.ripOffs, RankKind.RipOff, title, viewModel::open, onRecordClick)
                    }
                }
            }
            item(key = "mostPaid") {
                if (state.mostPaid.isNotEmpty()) {
                    val title = stringResource(Res.string.feature_spending_most_paid)
                    Card("mostPaid", title) { Ranking(state.mostPaid, RankKind.Paid, title, viewModel::open, onRecordClick) }
                }
            }
            item(key = "leastPaid") {
                if (state.leastPaid.isNotEmpty() || state.free.isNotEmpty()) {
                    val title = stringResource(Res.string.feature_spending_least_paid)
                    Card("leastPaid", title) {
                        Ranking(state.leastPaid, RankKind.Paid, title, viewModel::open, onRecordClick)
                        if (state.free.isNotEmpty()) {
                            val freeTitle = pluralStringResource(Res.plurals.feature_spending_free, state.free.size, state.free.size)
                            TextButton(onClick = { viewModel.open(SpendingSheet.Items(freeTitle, state.free)) }) { Text(freeTitle) }
                        }
                    }
                }
            }

            item(key = "shops") {
                val ranking = state.shops
                if (ranking != null && (ranking.shops.isNotEmpty() || ranking.others != null)) {
                    Card("shops", stringResource(Res.string.feature_spending_shops)) {
                        SegmentedChoice(
                            listOf(ShopMeasure.Records to Res.string.feature_spending_measure_records, ShopMeasure.Spent to Res.string.feature_spending_measure_spent),
                            state.shopMeasure,
                            viewModel::setShopMeasure,
                        )
                        Spacer(Modifier.height(10.dp))
                        val none = stringResource(Res.string.feature_spending_shop_none)
                        val rows = ranking.shops.map { it to (it.name ?: none) } +
                            listOfNotNull(ranking.others?.let { it to stringResource(Res.string.feature_spending_shop_others, ranking.otherShops) })
                        val totalShopRecords = rows.sumOf { it.first.records }
                        HorizontalBars(
                            bars = rows.map { (shop, label) ->
                                ChartBar(
                                    label,
                                    if (state.shopMeasure == ShopMeasure.Records) shop.records.toFloat() else shop.spentCents / 100f,
                                    shopValue(shop, state.shopMeasure, totalShopRecords),
                                )
                            },
                            color = accent,
                            onBarClick = { index -> viewModel.open(SpendingSheet.Items(rows[index].second, rows[index].first.items)) },
                        )
                    }
                }
            }

            item(key = "bands") {
                if (state.bands.any { it.items.isNotEmpty() }) {
                    Card("bands", stringResource(Res.string.feature_spending_bands)) {
                        val labels = state.bands.map { bandLabel(it) }
                        HorizontalBars(
                            bars = state.bands.mapIndexed { index, band ->
                                ChartBar(
                                    labels[index], band.items.size.toFloat(),
                                    pluralStringResource(Res.plurals.feature_spending_records, band.items.size, band.items.size),
                                )
                            },
                            color = accent,
                            onBarClick = { index ->
                                state.bands[index].items.takeIf { it.isNotEmpty() }?.let { viewModel.open(SpendingSheet.Items(labels[index], it)) }
                            },
                        )
                    }
                }
            }

            item(key = "value") {
                val vs = state.valueVsSpend
                val all = state.collectionValue
                if (vs != null && all != null && (vs.records > 0 || all.valued > 0)) {
                    Card("value", stringResource(Res.string.feature_spending_value_vs_spend)) {
                        if (vs.records > 0) {
                            StatValueRow(stringResource(Res.string.feature_spending_spent_label), formatEuro(vs.spentCents), null)
                            StatValueRow(stringResource(Res.string.feature_spending_worth_label), formatEuro(vs.valueCents), null)
                            val diff = vs.valueCents - vs.spentCents
                            StatValueRow(
                                stringResource(Res.string.feature_spending_diff_label),
                                (if (diff > 0) "+" else "") + formatEuro(diff),
                                if (vs.spentCents > 0) "${if (diff > 0) "+" else ""}${Math.round(diff * 100.0 / vs.spentCents)}%" else null,
                                highlight = diff > 0,
                            )
                            MutedText(
                                pluralStringResource(Res.plurals.feature_spending_same_records, vs.records, vs.records),
                                Modifier.padding(top = 4.dp, bottom = 12.dp),
                            )
                        }
                        StatValueRow(stringResource(Res.string.feature_spending_total_value), formatEuro(all.valueCents), null)
                        MutedText(stringResource(Res.string.feature_spending_valued_note, all.valued, all.withoutValue))
                    }
                }
            }

            item(key = "valueTime") {
                if (state.valueSeries.size >= 2) {
                    Card("valueTime", stringResource(Res.string.feature_spending_value_time)) {
                        ColumnChart(
                            columns = state.valueSeries.mapIndexed { index, point ->
                                ChartColumn(
                                    label = point.date.format(dayShort),
                                    value = point.valueCents / 100f,
                                    detail = stringResource(
                                        Res.string.feature_spending_value_detail,
                                        PartialDate.of(point.date).format(), formatEuro(point.valueCents),
                                    ),
                                    marker = if (index == 0 || point.date.year != state.valueSeries[index - 1].date.year) "${point.date.year}" else null,
                                )
                            },
                            color = accent,
                            columnWidth = 56.dp,
                        )
                    }
                }
            }

            item(key = "movers") {
                if (state.risers.isNotEmpty() || state.fallers.isNotEmpty()) {
                    Card("movers", stringResource(Res.string.feature_spending_movers)) {
                        if (state.risers.isNotEmpty()) {
                            SubTitle(stringResource(Res.string.feature_spending_movers_up))
                            state.risers.take(TOP).forEach { MoverRow(it, true) { onRecordClick(it.record.key) } }
                        }
                        if (state.fallers.isNotEmpty()) {
                            SubTitle(stringResource(Res.string.feature_spending_movers_down), Modifier.padding(top = 12.dp))
                            state.fallers.take(TOP).forEach { MoverRow(it, false) { onRecordClick(it.record.key) } }
                        }
                    }
                }
            }

            item(key = "other") {
                state.other?.let { other ->
                    Card("other", stringResource(Res.string.feature_spending_other)) {
                        listOf(
                            Res.string.feature_spending_other_gifts to other.gifts,
                            Res.string.feature_spending_other_inherited to other.inherited,
                            Res.string.feature_spending_other_unknown to other.unknown,
                            Res.string.feature_spending_other_no_price to other.purchasedWithoutPrice,
                            Res.string.feature_spending_other_review to other.toReview,
                            Res.string.feature_spending_other_no_value to other.withoutValue,
                        ).filter { it.second > 0 }.forEach { (label, count) -> StatValueRow(stringResource(label), "$count", null) }
                    }
                }
            }
        }
        if (!embedded) StatusBarScrim()
    }
    state.sheet?.let { sheet ->
        SpendingSheetView(sheet, onDismiss = viewModel::closeSheet) {
            viewModel.closeSheet()
            onRecordClick(it)
        }
    }
}

// --- building blocks ------------------------------------------------------------------------

// --- rankings -------------------------------------------------------------------------------


/** "Cronologia degli acquisti": every copy with a purchase on the day it came in, whatever the period chip says. */
@Composable
private fun SpendingTimeline(state: SpendingUiState, onRecordClick: (String) -> Unit) {
    val (filter, setFilter) = rememberTimelineChoice("spending.timeline", TimelineKindFilter.entries) { it.name }
    val timeline = state.timeline
    if (timeline.events.isEmpty() && timeline.undated.isEmpty()) return
    val events = remember(timeline, filter) { timeline.events.filter { filter.keeps(it.item) } }
    val undated = remember(timeline, filter) { timeline.undated.filter(filter::keeps) }
    TimelineCard(
        id = "spending.timeline",
        style = TimelineStyle.Purchases,
        events = events,
        undated = undated,
        onRecordClick = onRecordClick,
        full = TimelineFull(TimelineKind.Spending),
        controls = { TimelineKindChips(filter, setFilter) },
    )
}
