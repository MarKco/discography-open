package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate
import java.time.YearMonth

/**
 * One copy of the collection with what the "Schei" tab needs: where, when and for how much it was
 * bought ([purchase]) and what Discogs says it is worth now ([value]) and before the last refresh
 * ([previousValue], null with a single snapshot or when the source of the value changed).
 */
data class SpendingItem(
    val record: RecordSummary,
    val purchase: Purchase?,
    val value: MarketValue?,
    val previousValue: MarketValue? = null,
) {
    /** Euro cents of a purchase that has a price (a free copy is 0); null for gifts and unknown prices. */
    val paidCents: Int? get() = purchase?.takeIf { it.kind == PurchaseKind.Purchased }?.priceCents
}

/** Which purchases a figure covers, by purchase date (see [includes]). */
sealed interface SpendingPeriod {
    /** Everything, also the purchases without a date. */
    data object All : SpendingPeriod

    data object Last12Months : SpendingPeriod

    data class Year(val year: Int) : SpendingPeriod

    /**
     * A purchase counts when any day of the period its date knows falls in the period ("2026" is in the last 12
     * months while we are in 2026), so a date known only by year or month is never lost. Without a date it only
     * counts for [All].
     */
    fun includes(date: PartialDate?, today: LocalDate): Boolean = when (this) {
        All -> true
        Last12Months -> date != null && date.end >= lastTwelveMonthsStart(today) && date.start <= today
        is Year -> date?.year == year
    }
}

data class SpendingKpis(
    val spentCents: Int,
    /** Purchases with a price (a 0 € one included). */
    val purchases: Int,
    /** Spent over the purchases that cost something; null when none did. */
    val averageCents: Int?,
)

/** A purchase placed against the market: [savedCents] > 0 is a bargain, < 0 paying more than it is worth. */
data class RankedRecord(
    val record: RecordSummary,
    val paidCents: Int,
    val valueCents: Int?,
    val savedCents: Int?,
    val percent: Int?,
)

enum class SpendingSort { Euro, Percent }

/** One column of the spending chart: a year, or a month for [SpendingStats.byMonth]. */
data class SpendingPoint(val year: Int, val month: Int?, val spentCents: Int, val purchases: Int, val items: List<SpendingItem>)

data class SpendingSeries(
    val points: List<SpendingPoint>,
    /** Purchases in the period that the series can't place (no date, or only a year for the monthly one). */
    val unplaced: Int,
)

/** A shop with its copies; [name] is null for purchases without a shop. */
data class ShopStat(val name: String?, val records: Int, val spentCents: Int, val items: List<SpendingItem>)

enum class ShopMeasure { Records, Spent }

data class ShopRanking(
    val shops: List<ShopStat>,
    /** Shops with few purchases folded together (null when there are none). */
    val others: ShopStat?,
    val otherShops: Int,
)

/** A price range: [lowerCents] inclusive, [upperCents] exclusive (null = no limit); the free band is exactly 0. */
data class PriceBand(val lowerCents: Int, val upperCents: Int?, val isFree: Boolean, val items: List<SpendingItem>)

data class ValueVsSpend(val spentCents: Int, val valueCents: Int, val records: Int)

data class CollectionValue(val valueCents: Int, val valued: Int, val withoutValue: Int)

/** Copies that are not (or not clearly) a priced purchase. */
data class OtherCounts(
    val gifts: Int,
    val inherited: Int,
    val unknown: Int,
    val purchasedWithoutPrice: Int,
    val toReview: Int,
    val withoutValue: Int,
)

data class PriceMover(val record: RecordSummary, val fromCents: Int, val toCents: Int) {
    val deltaCents: Int get() = toCents - fromCents
}

data class ValuePoint(val date: LocalDate, val valueCents: Int)

/**
 * The figures of the "Schei" tab, pure: every one takes the [SpendingPeriod] it covers. Collection value,
 * "other" counts and price movements are about today and ignore it.
 */
class SpendingStats(private val items: List<SpendingItem>, val today: LocalDate) {

    private fun inPeriod(period: SpendingPeriod) = items.filter { period.includes(it.purchase?.date, today) }

    /** Purchases with a price, in the period. */
    private fun priced(period: SpendingPeriod) = inPeriod(period).filter { it.paidCents != null }

    /** Years that have a dated purchase with a price, newest first (for the period chips). */
    val years: List<Int> = items.filter { it.paidCents != null }.mapNotNull { it.purchase?.date?.year }.distinct().sortedDescending()

    fun kpis(period: SpendingPeriod): SpendingKpis {
        val paid = priced(period).mapNotNull { it.paidCents }
        val costing = paid.filter { it > 0 }
        return SpendingKpis(paid.sum(), paid.size, costing.takeIf { it.isNotEmpty() }?.let { Math.round(paid.sum().toDouble() / it.size).toInt() })
    }

    val collectionValue: CollectionValue
        get() = CollectionValue(items.sumOf { it.value?.cents ?: 0 }, items.count { it.value != null }, items.count { it.value == null })

    private fun ranked(period: SpendingPeriod) = priced(period).mapNotNull { item ->
        val paid = item.paidCents?.takeIf { it > 0 } ?: return@mapNotNull null
        val comparison = item.value?.let { comparePrice(paid, it.cents) }
        RankedRecord(item.record, paid, item.value?.cents, comparison?.savedCents, comparison?.percent)
    }

    /** Biggest savings against the market first; only copies that cost something and have a value. */
    fun bargains(period: SpendingPeriod, sort: SpendingSort = SpendingSort.Euro): List<RankedRecord> =
        ranked(period).filter { (it.savedCents ?: 0) > 0 }.sortedByDescending { if (sort == SpendingSort.Euro) it.savedCents else it.percent }

    /** Most paid above the market first. */
    fun ripOffs(period: SpendingPeriod, sort: SpendingSort = SpendingSort.Euro): List<RankedRecord> =
        ranked(period).filter { (it.savedCents ?: 0) < 0 }.sortedBy { if (sort == SpendingSort.Euro) it.savedCents else it.percent }

    fun mostPaid(period: SpendingPeriod): List<RankedRecord> = ranked(period).sortedByDescending { it.paidCents }

    /** Cheapest first; the free copies are not here, see [free]. */
    fun leastPaid(period: SpendingPeriod): List<RankedRecord> = ranked(period).sortedBy { it.paidCents }

    /** Purchases with a price of exactly 0 €. */
    fun free(period: SpendingPeriod): List<SpendingItem> = priced(period).filter { it.paidCents == 0 }

    /** Spending per year (every year between the first and the last, empty ones included). */
    fun byYear(period: SpendingPeriod): SpendingSeries {
        val purchases = priced(period)
        val dated = purchases.filter { it.purchase?.date != null }
        val byYear = dated.mapNotNull { item -> item.purchase?.date?.year?.let { it to item } }.groupBy({ it.first }, { it.second })
        val points = if (byYear.isEmpty()) emptyList() else (byYear.keys.min()..byYear.keys.max()).map { year ->
            val group = byYear[year].orEmpty()
            SpendingPoint(year, null, group.sumOf { it.paidCents ?: 0 }, group.size, group)
        }
        return SpendingSeries(points, purchases.size - dated.size)
    }

    /** Spending per month, only for the purchases whose date knows the month. */
    fun byMonth(period: SpendingPeriod): SpendingSeries {
        val purchases = priced(period)
        val placed = purchases.filter { it.purchase?.date?.month != null }
        val byMonth = placed.mapNotNull { item ->
            val date = item.purchase?.date
            val month = date?.month
            if (date != null && month != null) YearMonth.of(date.year, month) to item else null
        }.groupBy({ it.first }, { it.second })
        val points = if (byMonth.isEmpty()) emptyList() else {
            val first = byMonth.keys.min()
            val last = byMonth.keys.max()
            generateSequence(first) { it.plusMonths(1) }.takeWhile { it <= last }.map { month ->
                val group = byMonth[month].orEmpty()
                SpendingPoint(month.year, month.monthValue, group.sumOf { it.paidCents ?: 0 }, group.size, group)
            }.toList()
        }
        return SpendingSeries(points, purchases.size - placed.size)
    }

    /** Shops of the purchased copies (price or not), by number of copies. */
    fun shops(period: SpendingPeriod): List<ShopStat> =
        inPeriod(period).filter { it.purchase?.kind == PurchaseKind.Purchased }
            .groupBy { it.purchase?.shop?.name }
            .map { (name, group) -> ShopStat(name, group.size, group.sumOf { it.paidCents ?: 0 }, group) }

    private val priceBandEdges = listOf(1, 500, 1000, 2000, 3000, 5000)

    /** Purchases with a price in the fixed ranges: free, <5, 5–10, 10–20, 20–30, 30–50, 50+ euros. */
    fun bands(period: SpendingPeriod): List<PriceBand> {
        val purchases = priced(period)
        val free = PriceBand(0, 1, true, purchases.filter { it.paidCents == 0 })
        val rest = priceBandEdges.mapIndexed { index, lower ->
            val upper = priceBandEdges.getOrNull(index + 1)
            PriceBand(
                lowerCents = if (index == 0) 0 else lower,
                upperCents = upper,
                isFree = false,
                items = purchases.filter { val p = it.paidCents ?: 0; p >= lower && (upper == null || p < upper) },
            )
        }
        return listOf(free) + rest
    }

    /** Spent and today's value of the same copies: purchases with a price and a value. */
    fun valueVsSpend(period: SpendingPeriod): ValueVsSpend {
        val both = priced(period).filter { it.value != null }
        return ValueVsSpend(both.sumOf { it.paidCents ?: 0 }, both.sumOf { it.value?.cents ?: 0 }, both.size)
    }

    val other: OtherCounts
        get() = OtherCounts(
            gifts = items.count { it.purchase?.kind == PurchaseKind.Gift },
            inherited = items.count { it.purchase?.kind == PurchaseKind.Inherited },
            unknown = items.count { it.purchase == null || it.purchase.kind == PurchaseKind.Unknown },
            purchasedWithoutPrice = items.count { it.purchase?.kind == PurchaseKind.Purchased && it.purchase.priceCents == null },
            toReview = items.count { it.purchase?.needsReview == true },
            withoutValue = items.count { it.value == null },
        )

    /** Copies whose value moved since the previous refresh (same source), the biggest rise first. */
    val movers: List<PriceMover>
        get() = items.mapNotNull { item ->
            val now = item.value ?: return@mapNotNull null
            val before = item.previousValue ?: return@mapNotNull null
            if (now.source != before.source || now.cents == before.cents) return@mapNotNull null
            PriceMover(item.record, before.cents, now.cents)
        }.sortedByDescending { it.deltaCents }
}

/** Shops by [measure], largest first; those with fewer than [minRecords] purchases are folded into [ShopRanking.others]. */
fun List<ShopStat>.ranked(measure: ShopMeasure, minRecords: Int = 3): ShopRanking {
    val (big, small) = partition { it.records >= minRecords }
    val order = compareByDescending<ShopStat> { if (measure == ShopMeasure.Records) it.records else it.spentCents }
        .thenByDescending { it.records }.thenBy { it.name.orEmpty().lowercase() }
    val others = small.takeIf { it.isNotEmpty() }?.let { group ->
        ShopStat(null, group.sumOf { it.records }, group.sumOf { it.spentCents }, group.flatMap { it.items })
    }
    return ShopRanking(big.sortedWith(order), others, small.size)
}

/**
 * Total value of the copies at each date a refresh happened: every copy is valued with the newest snapshot of its
 * release up to that date, so a refresh that covered only some releases doesn't make the total drop. Needs at least
 * two dates, otherwise empty.
 */
fun valueOverTime(history: Map<Long, List<MarketSnapshot>>, records: List<RecordSummary>): List<ValuePoint> {
    val dates = history.values.flatten().map { it.takenAt }.distinct().sorted()
    if (dates.size < 2) return emptyList()
    val byRelease = history.mapValues { (_, snapshots) -> snapshots.sortedBy { it.takenAt } }
    val totals = IntArray(dates.size)
    // One walk per copy over dates and snapshots together (both sorted): the newest snapshot up to each date.
    records.forEach { record ->
        val snapshots = byRelease[record.releaseId] ?: return@forEach
        val condition = MediaCondition.fromDiscogs(record.mediaCondition)
        var next = 0
        var cents = 0
        dates.forEachIndexed { i, date ->
            while (next < snapshots.size && snapshots[next].takenAt <= date) {
                cents = snapshots[next].valueFor(condition)?.cents ?: 0
                next++
            }
            totals[i] += cents
        }
    }
    return dates.mapIndexed { i, date -> ValuePoint(date, totals[i]) }
}
