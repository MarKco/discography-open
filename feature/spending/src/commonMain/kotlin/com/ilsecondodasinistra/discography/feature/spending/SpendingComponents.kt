package com.ilsecondodasinistra.discography.feature.spending

import kotlin.math.roundToInt
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_show_all
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_row_worth
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_row_paid_value
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_row_move
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_row_more
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_row_less
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_records
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_shop_share
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_period_this_year
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_period_all
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_period_12
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_value
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_this_year
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_this_month
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_spent
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_shops
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_review
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_purchases
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_profit_note
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_profit_none
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_profit
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_no_value
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_no_price
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_most_paid
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_least_paid
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_inherited
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_gifts
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_free_tile
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_free
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_bargain
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_average_note
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_kpi_average
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_band_range
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_band_open
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.feature_spending_band_free
import com.ilsecondodasinistra.discography.feature.spending.generated.resources.Res
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.PriceBand
import com.ilsecondodasinistra.discography.core.model.PriceMover
import com.ilsecondodasinistra.discography.core.model.RankedRecord
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.ShopMeasure
import com.ilsecondodasinistra.discography.core.model.ShopStat
import com.ilsecondodasinistra.discography.core.model.SpendingKpi
import com.ilsecondodasinistra.discography.core.model.SpendingKpis
import com.ilsecondodasinistra.discography.core.model.SpendingPeriod
import com.ilsecondodasinistra.discography.core.model.SpendingPoint
import com.ilsecondodasinistra.discography.core.model.format
import com.ilsecondodasinistra.discography.core.model.formatEuro
import com.ilsecondodasinistra.discography.core.ui.CollapsibleCard
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.StatTileGrid
import com.ilsecondodasinistra.discography.core.ui.TileData
import java.time.Month
import java.time.format.TextStyle
import kotlin.math.abs

/** A card of the page; [id] is its key in the list: it names the card in the remembered "folded" state. */
@Composable
internal fun Card(id: String, title: String, content: @Composable ColumnScope.() -> Unit) =
    CollapsibleCard("spending.$id", title, content = content)

@Composable
internal fun SubTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier.padding(bottom = 4.dp))
}

@Composable
internal fun PeriodChips(selected: SpendingPeriod, years: List<Int>, thisYear: Int, onSelected: (SpendingPeriod) -> Unit) {
    val options = listOf(SpendingPeriod.All, SpendingPeriod.Last12Months) + years.map { SpendingPeriod.Year(it) }
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { period ->
            FilterChip(
                selected = period == selected,
                onClick = { onSelected(period) },
                label = {
                    Text(
                        when (period) {
                            SpendingPeriod.All -> stringResource(Res.string.feature_spending_period_all)
                            SpendingPeriod.Last12Months -> stringResource(Res.string.feature_spending_period_12)
                            is SpendingPeriod.Year ->
                                if (period.year == thisYear) stringResource(Res.string.feature_spending_period_this_year) else "${period.year}"
                        },
                    )
                },
            )
        }
    }
}

@Composable
internal fun Kpis(state: SpendingUiState, tiles: List<SpendingKpi>) {
    val kpis = state.kpis ?: return
    StatTileGrid(tiles.map { it.tile(state, kpis) })
}

@Composable
private fun SpendingKpi.tile(state: SpendingUiState, kpis: SpendingKpis): TileData {
    val value = state.collectionValue
    val other = state.other
    @Composable fun label(id: StringResource) = stringResource(id)
    @Composable fun count(id: PluralStringResource, n: Int) = pluralStringResource(id, n, n)
    fun euro(cents: Int?) = cents?.let(::formatEuro) ?: "—"
    return when (this) {
        SpendingKpi.Spent -> TileData(label(Res.string.feature_spending_kpi_spent), euro(kpis.spentCents))
        SpendingKpi.Purchases -> TileData(
            label(Res.string.feature_spending_kpi_purchases),
            "${kpis.purchases}",
            state.free.size.takeIf { it > 0 }?.let { count(Res.plurals.feature_spending_kpi_free, it) },
        )
        SpendingKpi.Average -> TileData(
            label(Res.string.feature_spending_kpi_average),
            euro(kpis.averageCents),
            label(Res.string.feature_spending_kpi_average_note),
        )
        SpendingKpi.CollectionValue -> TileData(
            label(Res.string.feature_spending_kpi_value),
            euro(value?.valueCents),
            value?.withoutValue?.takeIf { it > 0 }?.let { count(Res.plurals.feature_spending_kpi_no_value, it) },
        )
        SpendingKpi.Profit -> state.valueVsSpend?.takeIf { it.records > 0 }?.let {
            val delta = it.valueCents - it.spentCents
            TileData(
                label(Res.string.feature_spending_kpi_profit),
                (if (delta < 0) "−" else "+") + formatEuro(abs(delta)),
                count(Res.plurals.feature_spending_kpi_profit_note, it.records),
            )
        } ?: TileData(label(Res.string.feature_spending_kpi_profit), "—", label(Res.string.feature_spending_kpi_profit_none))
        SpendingKpi.Gifts -> TileData(label(Res.string.feature_spending_kpi_gifts), "${other?.gifts ?: 0}")
        SpendingKpi.Inherited -> TileData(label(Res.string.feature_spending_kpi_inherited), "${other?.inherited ?: 0}")
        SpendingKpi.Free -> TileData(label(Res.string.feature_spending_kpi_free_tile), "${state.free.size}")
        SpendingKpi.MostPaid -> state.mostPaid.firstOrNull().let {
            TileData(label(Res.string.feature_spending_kpi_most_paid), euro(it?.paidCents), it?.record?.title)
        }
        SpendingKpi.LeastPaid -> state.leastPaid.firstOrNull().let {
            TileData(label(Res.string.feature_spending_kpi_least_paid), euro(it?.paidCents), it?.record?.title)
        }
        SpendingKpi.BestBargain -> state.bargains.firstOrNull().let {
            TileData(label(Res.string.feature_spending_kpi_bargain), euro(it?.savedCents), it?.record?.title)
        }
        SpendingKpi.ToReview -> TileData(label(Res.string.feature_spending_kpi_review), "${other?.toReview ?: 0}")
        SpendingKpi.NoPrice -> TileData(label(Res.string.feature_spending_kpi_no_price), "${other?.purchasedWithoutPrice ?: 0}")
        SpendingKpi.Shops -> TileData(label(Res.string.feature_spending_kpi_shops), "${state.shopCount}")
        SpendingKpi.SpentThisYear -> TileData(label(Res.string.feature_spending_kpi_this_year), euro(state.spentThisYear))
        SpendingKpi.SpentThisMonth -> TileData(label(Res.string.feature_spending_kpi_this_month), euro(state.spentThisMonth))
    }
}

@Composable
internal fun pointTitle(point: SpendingPoint): String =
    point.month?.let { "${Month.of(it).getDisplayName(TextStyle.FULL, italian)} ${point.year}" } ?: "${point.year}"

internal fun monthShort(month: Int): String = Month.of(month).getDisplayName(TextStyle.SHORT, italian).removeSuffix(".")

@Composable
internal fun shopValue(shop: ShopStat, measure: ShopMeasure, totalRecords: Int): String =
    if (measure == ShopMeasure.Records) {
        val count = pluralStringResource(Res.plurals.feature_spending_records, shop.records, shop.records)
        val percent = if (totalRecords > 0) shop.records * 100.0 / totalRecords else 0.0
        val text = if (percent > 0 && percent < 1) "<1%" else "${percent.roundToInt()}%"
        stringResource(Res.string.feature_spending_shop_share, count, text)
    } else formatEuro(shop.spentCents)

@Composable
internal fun bandLabel(band: PriceBand): String {
    val upper = band.upperCents
    return when {
        band.isFree -> stringResource(Res.string.feature_spending_band_free)
        upper == null -> stringResource(Res.string.feature_spending_band_open, band.lowerCents / 100)
        else -> stringResource(Res.string.feature_spending_band_range, band.lowerCents / 100, upper / 100)
    }
}

@Composable
internal fun Ranking(
    rows: List<RankedRecord>,
    kind: RankKind,
    title: String,
    onOpen: (SpendingSheet) -> Unit,
    onRecordClick: (String) -> Unit,
) {
    rows.take(TOP).forEachIndexed { index, row -> RankedRow(index + 1, row, kind) { onRecordClick(row.record.key) } }
    if (rows.size > TOP) {
        TextButton(onClick = { onOpen(SpendingSheet.Ranked(title, rows, kind)) }) {
            Text(stringResource(Res.string.feature_spending_show_all, rows.size))
        }
    }
}

@Composable
internal fun RankedRow(position: Int?, row: RankedRecord, kind: RankKind, onClick: () -> Unit) {
    val saved = row.savedCents
    val main: String
    val detail: String
    var sub: String? = null
    val color: Color
    when {
        kind == RankKind.Paid || saved == null -> {
            main = formatEuro(row.paidCents)
            detail = row.valueCents?.let { stringResource(Res.string.feature_spending_row_worth, formatEuro(it)) }.orEmpty()
            color = MaterialTheme.colorScheme.primary
        }
        else -> {
            main = (if (saved > 0) "+" else "−") + formatEuro(Math.abs(saved))
            detail = stringResource(Res.string.feature_spending_row_paid_value, formatEuro(row.paidCents), formatEuro(row.valueCents ?: 0))
            // "89% in meno" / "160% in più" than the market value (no signs: they would run against the € figure).
            sub = stringResource(
                if (saved > 0) Res.string.feature_spending_row_less else Res.string.feature_spending_row_more,
                Math.abs(row.percent ?: 0),
            )
            color = if (saved > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        }
    }
    RecordLine(position, row.record, main, detail, color, sub, onClick)
}

@Composable
internal fun MoverRow(mover: PriceMover, rising: Boolean, onClick: () -> Unit) {
    RecordLine(
        null, mover.record,
        (if (rising) "+" else "−") + formatEuro(Math.abs(mover.deltaCents)),
        stringResource(Res.string.feature_spending_row_move, formatEuro(mover.fromCents), formatEuro(mover.toCents)),
        if (rising) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        onClick = onClick,
    )
}

@Composable
internal fun RecordLine(position: Int?, record: RecordSummary, main: String, detail: String, color: Color, sub: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (position != null) {
            Text("$position", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(28.dp))
        }
        RecordCover(record.cover, null, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)), thumbnail = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(record.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                record.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (detail.isNotEmpty()) {
                Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(main, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = color)
            sub?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = color) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpendingSheetView(sheet: SpendingSheet, onDismiss: () -> Unit, onRecordClick: (String) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            sheet.title.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        LazyColumn(Modifier.navigationBarsPadding(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
            when (sheet) {
                is SpendingSheet.Ranked -> items(sheet.rows, key = { it.record.key }) { row ->
                    RankedRow(null, row, sheet.kind) { onRecordClick(row.record.key) }
                }
                is SpendingSheet.Items -> items(sheet.items, key = { it.record.key }) { item ->
                    val paid = item.paidCents
                    RecordLine(
                        null, item.record, paid?.let(::formatEuro) ?: "—",
                        item.purchase?.date?.format().orEmpty(),
                        MaterialTheme.colorScheme.primary,
                    ) { onRecordClick(item.record.key) }
                }
            }
        }
    }
}
