package com.ilsecondodasinistra.discography.feature.spending

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.model.CollectionValue
import com.ilsecondodasinistra.discography.core.model.MarketSnapshot
import com.ilsecondodasinistra.discography.core.model.MediaCondition
import com.ilsecondodasinistra.discography.core.model.OtherCounts
import com.ilsecondodasinistra.discography.core.model.PriceBand
import com.ilsecondodasinistra.discography.core.model.PriceMover
import com.ilsecondodasinistra.discography.core.model.RankedRecord
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.ShopMeasure
import com.ilsecondodasinistra.discography.core.model.ShopRanking
import com.ilsecondodasinistra.discography.core.model.SpendingItem
import com.ilsecondodasinistra.discography.core.model.SpendingKpis
import com.ilsecondodasinistra.discography.core.model.SpendingPeriod
import com.ilsecondodasinistra.discography.core.model.SpendingSeries
import com.ilsecondodasinistra.discography.core.model.SpendingSort
import com.ilsecondodasinistra.discography.core.model.SpendingStats
import com.ilsecondodasinistra.discography.core.model.TimelineSources
import com.ilsecondodasinistra.discography.core.model.ValuePoint
import com.ilsecondodasinistra.discography.core.model.ValueVsSpend
import com.ilsecondodasinistra.discography.core.model.ranked
import com.ilsecondodasinistra.discography.core.model.valueFor
import com.ilsecondodasinistra.discography.core.model.valueOverTime
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** Records behind a tapped column, bar or "Mostra tutti". */
sealed interface SpendingSheet {
    val title: String

    /** A ranking with the whole list. */
    data class Ranked(override val title: String, val rows: List<RankedRecord>, val kind: RankKind) : SpendingSheet

    /** The copies of a column, shop or price band. */
    data class Items(override val title: String, val items: List<SpendingItem>) : SpendingSheet
}

enum class RankKind { Bargain, RipOff, Paid }

data class SpendingUiState(
    val loading: Boolean = true,
    /** No copy has any purchase data at all. */
    val empty: Boolean = false,
    val period: SpendingPeriod = SpendingPeriod.All,
    val years: List<Int> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val kpis: SpendingKpis? = null,
    val collectionValue: CollectionValue? = null,
    val monthly: Boolean = false,
    val series: SpendingSeries? = null,
    val sort: SpendingSort = SpendingSort.Euro,
    val bargains: List<RankedRecord> = emptyList(),
    val ripOffs: List<RankedRecord> = emptyList(),
    val mostPaid: List<RankedRecord> = emptyList(),
    val leastPaid: List<RankedRecord> = emptyList(),
    val free: List<SpendingItem> = emptyList(),
    val shopMeasure: ShopMeasure = ShopMeasure.Records,
    val shops: ShopRanking? = null,
    val bands: List<PriceBand> = emptyList(),
    val valueVsSpend: ValueVsSpend? = null,
    val other: OtherCounts? = null,
    /** Named shops of the purchases in the period. */
    val shopCount: Int = 0,
    /** Spent this calendar year and this month, whatever the period. */
    val spentThisYear: Int = 0,
    val spentThisMonth: Int = 0,
    val valueSeries: List<ValuePoint> = emptyList(),
    val risers: List<PriceMover> = emptyList(),
    val fallers: List<PriceMover> = emptyList(),
    val sheet: SpendingSheet? = null,
    /** Every copy with a purchase row on the day it was bought (whatever the period), for the timeline card. */
    val timeline: TimelineSources.Purchases = TimelineSources.Purchases(emptyList(), emptyList()),
)

class SpendingViewModel constructor(
    collection: CollectionRepository,
    purchases: PurchaseRepository,
    market: MarketRepository,
) : ViewModel() {

    private val period = MutableStateFlow<SpendingPeriod>(SpendingPeriod.All)
    private val monthly = MutableStateFlow(false)
    private val sort = MutableStateFlow(SpendingSort.Euro)
    private val shopMeasure = MutableStateFlow(ShopMeasure.Records)
    private val sheet = MutableStateFlow<SpendingSheet?>(null)

    /** What depends only on the data: computed again when copies, purchases or prices change, not on a tap. */
    private class Data(val stats: SpendingStats, val valueSeries: List<ValuePoint>, val timeline: TimelineSources.Purchases)

    /** Copies joined with their purchase and the newest two prices of their release. */
    private val data = combine(collection.observeSummaries(), purchases.observeAll(), market.observeHistory()) { records, byKey, history ->
        val items = records.map { record ->
            val snapshots = history[record.releaseId].orEmpty()
            val condition = MediaCondition.fromDiscogs(record.mediaCondition)
            SpendingItem(
                record = record,
                purchase = byKey[record.key],
                value = snapshots.lastOrNull()?.valueFor(condition),
                previousValue = snapshots.getOrNull(snapshots.size - 2)?.valueFor(condition),
            )
        }
        Data(SpendingStats(items, LocalDate.now()), valueOverTime(history, records), TimelineSources.purchases(records, byKey))
    }.flowOn(Dispatchers.Default)

    private val selection = combine(period, monthly, sort, shopMeasure, ::Selection)

    private class Selection(val period: SpendingPeriod, val monthly: Boolean, val sort: SpendingSort, val shopMeasure: ShopMeasure)

    // Off the main thread; the sheet is not part of it, so opening one doesn't recompute every card.
    private val content = combine(data, selection) { data, selection ->
        val stats = data.stats
        val p = selection.period
        val empty = stats.years.isEmpty() && stats.other.let { it.gifts + it.inherited + it.purchasedWithoutPrice == 0 }
        val movers = stats.movers
        SpendingUiState(
            loading = false,
            empty = empty,
            period = p,
            years = stats.years,
            today = stats.today,
            kpis = stats.kpis(p),
            collectionValue = stats.collectionValue,
            monthly = selection.monthly,
            series = if (selection.monthly) stats.byMonth(p) else stats.byYear(p),
            sort = selection.sort,
            bargains = stats.bargains(p, selection.sort),
            ripOffs = stats.ripOffs(p, selection.sort),
            mostPaid = stats.mostPaid(p),
            leastPaid = stats.leastPaid(p),
            free = stats.free(p),
            shopMeasure = selection.shopMeasure,
            shops = stats.shops(p).ranked(selection.shopMeasure),
            bands = stats.bands(p),
            valueVsSpend = stats.valueVsSpend(p),
            other = stats.other,
            shopCount = stats.shops(p).count { it.name != null },
            spentThisYear = stats.kpis(SpendingPeriod.Year(stats.today.year)).spentCents,
            spentThisMonth = stats.byMonth(SpendingPeriod.Year(stats.today.year)).points
                .firstOrNull { it.month == stats.today.monthValue }?.spentCents ?: 0,
            valueSeries = data.valueSeries,
            timeline = data.timeline,
            risers = movers.filter { it.deltaCents > 0 },
            fallers = movers.filter { it.deltaCents < 0 }.sortedBy { it.deltaCents },
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<SpendingUiState> = combine(content, sheet) { content, sheet -> content.copy(sheet = sheet) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpendingUiState())

    fun setPeriod(value: SpendingPeriod) { period.value = value }
    fun setMonthly(value: Boolean) { monthly.value = value }
    fun setSort(value: SpendingSort) { sort.value = value }
    fun setShopMeasure(value: ShopMeasure) { shopMeasure.value = value }
    fun open(value: SpendingSheet) { sheet.value = value }
    fun closeSheet() { sheet.value = null }
}
