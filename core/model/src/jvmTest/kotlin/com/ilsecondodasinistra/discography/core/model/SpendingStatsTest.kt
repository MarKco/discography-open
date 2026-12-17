package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpendingStatsTest {
    private val today = LocalDate.of(2026, 10, 5)
    private val shopA = Shop(1, "Amazon")
    private val shopB = Shop(2, "Dischi del Borgo")

    private fun record(id: Long, condition: String? = "Near Mint (NM or M-)") = RecordSummary(
        key = "$id", releaseId = id, title = "T$id", artist = "A", year = 2000, originalYear = null, label = "", catalogNumber = "",
        formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(),
        styles = emptyList(), dateAdded = "2020-01-01", cover = null, searchText = "", mediaCondition = condition,
    )

    private fun value(cents: Int, source: MarketSource = MarketSource.Suggested) =
        MarketValue(cents, source, MediaCondition.NearMint.takeIf { source == MarketSource.Suggested }, today)

    private fun purchase(
        id: Long,
        price: Int? = null,
        date: String? = null,
        shop: Shop? = null,
        kind: PurchaseKind = PurchaseKind.Purchased,
        review: Set<ReviewFlag> = emptySet(),
    ) = Purchase("$id", id, kind, shop, date?.let(PartialDate::parse), price, review)

    private fun item(
        id: Long,
        price: Int? = null,
        date: String? = null,
        shop: Shop? = null,
        value: Int? = null,
        previous: Int? = null,
        kind: PurchaseKind = PurchaseKind.Purchased,
        purchase: Boolean = true,
        review: Set<ReviewFlag> = emptySet(),
    ) = SpendingItem(
        record(id),
        if (purchase) purchase(id, price, date, shop, kind, review) else null,
        value?.let(::value),
        previous?.let(::value),
    )

    private fun stats(vararg items: SpendingItem) = SpendingStats(items.toList(), today)
    private val all = SpendingPeriod.All

    @Test
    fun aDateKnownByYearIsInTheLast12MonthsWhenTheYearOverlaps() {
        val last = SpendingPeriod.Last12Months
        assertTrue(last.includes(PartialDate(2026), today))
        assertTrue(last.includes(PartialDate(2025, 11), today))
        assertTrue(last.includes(PartialDate(2025, 10, 6), today))
        assertTrue(!last.includes(PartialDate(2025, 10, 4), today))
        assertTrue(!last.includes(PartialDate(2024), today))
        assertTrue(!last.includes(null, today))
        assertTrue(all.includes(null, today))
    }

    @Test
    fun aYearPeriodNeedsThatYear() {
        assertTrue(SpendingPeriod.Year(2019).includes(PartialDate(2019, 5), today))
        assertTrue(!SpendingPeriod.Year(2019).includes(PartialDate(2020), today))
        assertTrue(!SpendingPeriod.Year(2019).includes(null, today))
    }

    @Test
    fun kpisCountPricedPurchasesAndAverageTheOnesThatCostSomething() {
        val k = stats(
            item(1, 1000, "2020"), item(2, 2000, "2021"), item(3, 0, "2021"),
            item(4, null, "2021"), item(5, 999, kind = PurchaseKind.Gift),
        ).kpis(all)
        assertEquals(3000, k.spentCents)
        assertEquals(3, k.purchases)
        assertEquals(1500, k.averageCents)
    }

    @Test
    fun withoutPurchasesThereIsNoAverage() {
        assertNull(stats(item(1, null, "2020")).kpis(all).averageCents)
    }

    @Test
    fun bargainsAreSortedByEurosOrByPercent() {
        val s = stats(
            item(1, price = 700, value = 24300),
            item(2, price = 100, value = 300),
            item(3, price = 1000, value = 1000),
            item(4, price = 1500, value = 1000),
        )
        assertEquals(listOf(1L, 2L), s.bargains(all).map { it.record.releaseId })
        assertEquals(listOf(1L, 2L), s.bargains(all, SpendingSort.Percent).map { it.record.releaseId })
        val first = s.bargains(all).first()
        assertEquals(23600, first.savedCents)
        assertEquals(97, first.percent)
    }

    @Test
    fun percentAndEurosCanDisagree() {
        val s = stats(item(1, price = 500, value = 10000), item(2, price = 100, value = 400))
        assertEquals(1L, s.bargains(all, SpendingSort.Euro).first().record.releaseId)
        assertEquals(1L, s.bargains(all, SpendingSort.Percent).first().record.releaseId)
        val t = stats(item(1, price = 5000, value = 10000), item(2, price = 100, value = 900))
        assertEquals(1L, t.bargains(all, SpendingSort.Euro).first().record.releaseId)
        assertEquals(2L, t.bargains(all, SpendingSort.Percent).first().record.releaseId)
    }

    @Test
    fun ripOffsAreThePricesAboveTheMarketMostFirst() {
        val s = stats(item(1, price = 2200, value = 845), item(2, price = 2000, value = 655), item(3, price = 500, value = 400), item(4, price = 500, value = 900))
        assertEquals(listOf(1L, 2L, 3L), s.ripOffs(all).map { it.record.releaseId })
        assertEquals(-1355, s.ripOffs(all).first().savedCents)
    }

    @Test
    fun freeCopiesAreNeverRankedButAreCounted() {
        val s = stats(item(1, price = 0, value = 24000), item(2, price = 400, value = 500), item(3, price = 100))
        assertEquals(listOf(3L, 2L), s.leastPaid(all).map { it.record.releaseId })
        assertEquals(listOf(2L, 3L), s.mostPaid(all).map { it.record.releaseId })
        assertEquals(listOf(2L), s.bargains(all).map { it.record.releaseId })
        assertEquals(1, s.free(all).size)
    }

    @Test
    fun rankingsWithoutAMarketValueStillListThePrice() {
        val r = stats(item(1, price = 400)).mostPaid(all).single()
        assertNull(r.valueCents)
        assertNull(r.savedCents)
    }

    @Test
    fun byYearFillsTheEmptyYearsAndCountsWhatItCannotPlace() {
        val series = stats(item(1, 1000, "2019-03"), item(2, 500, "2019"), item(3, 700, "2022-06-01"), item(4, 300)).byYear(all)
        assertEquals(listOf(2019, 2020, 2021, 2022), series.points.map { it.year })
        assertEquals(listOf(1500, 0, 0, 700), series.points.map { it.spentCents })
        assertEquals(listOf(2, 0, 0, 1), series.points.map { it.purchases })
        assertEquals(1, series.unplaced)
    }

    @Test
    fun byMonthOnlyPlacesDatesThatKnowTheMonth() {
        val series = stats(
            item(1, 1000, "2019-03-04"), item(2, 500, "2019-03"), item(3, 700, "2019-05"),
            item(4, 300, "2019"), item(5, 100),
        ).byMonth(all)
        assertEquals(listOf(3, 4, 5), series.points.map { it.month })
        assertEquals(listOf(1500, 0, 700), series.points.map { it.spentCents })
        assertEquals(2, series.unplaced)
    }

    @Test
    fun theYearsOfThePeriodChipsAreTheOnesWithPricedPurchases() {
        val s = stats(item(1, 100, "2019"), item(2, 100, "2022-03"), item(3, null, "2024"), item(4, 100), item(5, 100, "2022"))
        assertEquals(listOf(2022, 2019), s.years)
    }

    @Test
    fun aYearPeriodFiltersEveryFigure() {
        val s = stats(item(1, 1000, "2019"), item(2, 500, "2020"))
        assertEquals(1000, s.kpis(SpendingPeriod.Year(2019)).spentCents)
        assertEquals(500, s.kpis(SpendingPeriod.Year(2020)).spentCents)
        assertEquals(1500, s.kpis(all).spentCents)
    }

    @Test
    fun shopsGroupThePurchasedCopiesAndFoldTheSmallOnes() {
        val s = stats(
            item(1, 500, shop = shopA), item(2, 500, shop = shopA), item(3, 500, shop = shopA),
            item(4, 1000, shop = shopB), item(5, 200, shop = Shop(3, "Comet")),
            item(6, null, shop = shopB), item(7, 100, shop = shopA, kind = PurchaseKind.Gift),
        )
        val ranking = s.shops(all).ranked(ShopMeasure.Records)
        assertEquals(listOf("Amazon"), ranking.shops.map { it.name })
        assertEquals(3, ranking.shops.single().records)
        assertEquals(3, ranking.others.orFail().records)
        assertEquals(1200, ranking.others.orFail().spentCents)
        assertEquals(2, ranking.otherShops)
    }

    @Test
    fun shopsCanBeRankedBySpentEuros() {
        val s = stats(
            item(1, 100, shop = shopA), item(2, 100, shop = shopA), item(3, 100, shop = shopA),
            item(4, 5000, shop = shopB), item(5, 5000, shop = shopB), item(6, 5000, shop = shopB),
        )
        assertEquals(listOf("Dischi del Borgo", "Amazon"), s.shops(all).ranked(ShopMeasure.Spent).shops.map { it.name })
    }

    @Test
    fun pricesFallInTheirBandsWithTheLowerLimitIncluded() {
        val s = stats(
            item(1, 0), item(2, 1), item(3, 499), item(4, 500), item(5, 999), item(6, 1000),
            item(7, 2999), item(8, 3000), item(9, 4999), item(10, 5000), item(11, 99999), item(12, null),
        )
        val counts = s.bands(all).map { it.items.size }
        assertEquals(listOf(1, 2, 2, 1, 1, 2, 2), counts)
        assertTrue(s.bands(all).first().isFree)
        assertEquals(5000, s.bands(all).last().lowerCents)
        assertNull(s.bands(all).last().upperCents)
    }

    @Test
    fun valueAgainstSpendUsesTheSameCopies() {
        val s = stats(
            item(1, 1000, value = 5000), item(2, 2000, value = 1500),
            item(3, 700), item(4, kind = PurchaseKind.Gift, value = 99999), item(5, null, value = 777),
        )
        val v = s.valueVsSpend(all)
        assertEquals(3000, v.spentCents)
        assertEquals(6500, v.valueCents)
        assertEquals(2, v.records)
    }

    @Test
    fun collectionValueCoversEveryCopyWithAValue() {
        val s = stats(item(1, 100, value = 500), item(2, kind = PurchaseKind.Gift, value = 1500), item(3, purchase = false, value = 200), item(4, 300))
        val c = s.collectionValue
        assertEquals(2200, c.valueCents)
        assertEquals(3, c.valued)
        assertEquals(1, c.withoutValue)
    }

    @Test
    fun otherCountsSeparateGiftsFamilyUnknownAndMissingData() {
        val s = stats(
            item(1, 100), item(2, kind = PurchaseKind.Gift), item(3, kind = PurchaseKind.Inherited), item(4, kind = PurchaseKind.Unknown),
            item(5, purchase = false), item(6, null), item(7, 100, review = setOf(ReviewFlag.Discount)),
        )
        val o = s.other
        assertEquals(1, o.gifts)
        assertEquals(1, o.inherited)
        assertEquals(2, o.unknown)
        assertEquals(1, o.purchasedWithoutPrice)
        assertEquals(1, o.toReview)
        assertEquals(7, o.withoutValue)
    }

    @Test
    fun moversAreTheCopiesWhoseValueChangedWithTheSameSource() {
        val moved = item(1, value = 1500, previous = 1000)
        val fell = item(2, value = 400, previous = 900)
        val same = item(3, value = 500, previous = 500)
        val noHistory = item(4, value = 500)
        val sourceChanged = item(5, value = 500).copy(previousValue = value(100, MarketSource.LowestForSale))
        val m = stats(moved, fell, same, noHistory, sourceChanged).movers
        assertEquals(listOf(1L, 2L), m.map { it.record.releaseId })
        assertEquals(500, m.first().deltaCents)
        assertEquals(-500, m.last().deltaCents)
    }

    private fun snapshot(release: Long, date: String, nm: Int) =
        MarketSnapshot(release, LocalDate.parse(date), mapOf(MediaCondition.NearMint to nm), null, null)

    @Test
    fun valueOverTimeCarriesForwardTheReleasesNotRefreshedOnADate() {
        val history = mapOf(
            1L to listOf(snapshot(1, "2026-01-01", 1000), snapshot(1, "2026-06-01", 1200)),
            2L to listOf(snapshot(2, "2026-01-01", 500)),
        )
        val points = valueOverTime(history, listOf(record(1), record(2)))
        assertEquals(listOf(1500, 1700), points.map { it.valueCents })
        assertEquals(LocalDate.of(2026, 6, 1), points.last().date)
    }

    @Test
    fun valueOverTimeNeedsTwoDates() {
        assertTrue(valueOverTime(mapOf(1L to listOf(snapshot(1, "2026-01-01", 1000))), listOf(record(1))).isEmpty())
    }

    @Test
    fun theLast12MonthsAreTheSameDaysAsInAscolti() {
        val today = LocalDate.of(2026, 10, 9)
        val last = SpendingPeriod.Last12Months
        assertTrue(last.includes(PartialDate.parse("2025-10-10"), today))
        assertEquals(false, last.includes(PartialDate.parse("2025-10-09"), today))
    }
}
