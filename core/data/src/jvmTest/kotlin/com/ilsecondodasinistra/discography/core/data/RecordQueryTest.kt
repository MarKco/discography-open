package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.model.CollectionFilter
import com.ilsecondodasinistra.discography.core.model.Mood
import com.ilsecondodasinistra.discography.core.model.CopyMoney
import com.ilsecondodasinistra.discography.core.model.MarketSource
import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.model.MarketValue
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.Purchase
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.ReviewFlag
import com.ilsecondodasinistra.discography.core.model.Shop
import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.SearchHint
import com.ilsecondodasinistra.discography.core.model.SortField
import com.ilsecondodasinistra.discography.core.model.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecordQueryTest {

    private fun record(
        key: String,
        artist: String,
        title: String,
        year: Int? = null,
        rating: Int? = null,
        tracks: List<String> = emptyList(),
        credits: List<String> = emptyList(),
    ) = RecordSummary(
        key = key, releaseId = 1, title = title, artist = artist, year = year, originalYear = null,
        label = "", catalogNumber = "", formatDisplay = "LP", formatCategory = FormatCategory.SingleLp,
        discCount = 1, rating = rating, folder = "", genres = emptyList(), styles = emptyList(),
        dateAdded = "2020-01-01 00:00:00", cover = null,
        searchText = SearchNormalizer.normalize((listOf(artist, title) + tracks + credits).joinToString(" ")),
        trackTitles = tracks, creditNames = credits,
    )

    private val yes = record("1", "Yes", "Fragile", 1971)
    private val beatles = record("2", "The Beatles", "Help!", 1965, rating = 5, tracks = listOf("Yes It Is", "Ticket To Ride"))
    private val police = record("3", "The Police", "Synchronicity", 1983, credits = listOf("Hugh Padgham"))
    private val eyes = record("4", "Alan Parsons", "Eye In The Sky", null, tracks = listOf("Sirius", "Eyes Of Fire"))
    private val all = listOf(yes, beatles, police, eyes)

    // yes = Yes (GB), beatles = The Beatles (GB), police = The Police (GB + IT: a tie), eyes = Alan Parsons (unknown).
    private val origins = mapOf("1" to listOf("GB"), "2" to listOf("GB"), "3" to listOf("GB", "IT"), "4" to listOf(""), "5" to listOf("IT"))

    @Test
    fun `nationality filter follows the majority of the main artists' countries`() {
        val italian = record("5", "Fabrizio De André", "Anime salve", 1996)
        val records = all + italian
        fun keys(vararg n: Nationality) = RecordQuery.apply(records, CollectionFilter(nationalities = n.toSet()), SortOrder(), origins = origins).map { it.key }.toSet()
        assertEquals(setOf("5"), keys(Nationality.Italian))
        assertEquals(setOf("1", "2"), keys(Nationality.Foreign))
        assertEquals(setOf("3"), keys(Nationality.Mixed))
        assertEquals(setOf("4"), keys(Nationality.Unknown))
        assertEquals(setOf("1", "2", "5"), keys(Nationality.Italian, Nationality.Foreign))
    }

    @Test
    fun `artist country filter keeps records with a main artist from that country`() {
        val italian = record("5", "Fabrizio De André", "Anime salve", 1996)
        fun keys(vararg c: String) = RecordQuery.apply(all + italian, CollectionFilter(artistCountries = c.toSet()), SortOrder(), origins = origins).map { it.key }.toSet()
        assertEquals(setOf("3", "5"), keys("IT"))
        assertEquals(setOf("1", "2", "3"), keys("GB"))
        assertEquals(setOf("1", "2", "3", "5"), keys("GB", "IT"))
    }

    @Test
    fun `without origins the nationality filters leave only the unknown ones`() {
        assertEquals(4, RecordQuery.apply(all, CollectionFilter(nationalities = setOf(Nationality.Unknown)), SortOrder()).size)
        assertEquals(0, RecordQuery.apply(all, CollectionFilter(artistCountries = setOf("IT")), SortOrder()).size)
    }

    @Test
    fun `nationality filters count as active filters`() {
        assertEquals(3, CollectionFilter(nationalities = setOf(Nationality.Italian), artistCountries = setOf("IT", "GB")).activeCount)
    }

    @Test
    fun `live filter keeps live, partly live or studio records and counts as an active filter`() {
        val live = yes.copy(key = "6", live = LiveState.Live)
        val partly = beatles.copy(key = "7", live = LiveState.Partial)
        val records = all + live + partly
        fun keys(vararg s: LiveState) = RecordQuery.apply(records, CollectionFilter(live = s.toSet()), SortOrder()).map { it.key }.toSet()
        assertEquals(setOf("6"), keys(LiveState.Live))
        assertEquals(setOf("7"), keys(LiveState.Partial))
        assertEquals(setOf("1", "2", "3", "4"), keys(LiveState.None))
        assertEquals(setOf("6", "7"), keys(LiveState.Live, LiveState.Partial))
        assertEquals(6, RecordQuery.apply(records, CollectionFilter(), SortOrder()).size)
        assertEquals(2, CollectionFilter(live = setOf(LiveState.Live, LiveState.Partial)).activeCount)
    }

    @Test
    fun `lyrics and translation filters keep the releases that have them`() {
        val records = listOf(yes.copy(key = "a", releaseId = 10), yes.copy(key = "b", releaseId = 20), yes.copy(key = "c", releaseId = 30))
        val texts = TextAvailability(lyrics = setOf(10L, 20L), translations = setOf(20L))
        fun keys(f: CollectionFilter) = RecordQuery.apply(records, f, SortOrder(), texts = texts).map { it.key }.toSet()
        assertEquals(setOf("a", "b"), keys(CollectionFilter(withLyrics = true)))
        assertEquals(setOf("b"), keys(CollectionFilter(withTranslations = true)))
        assertEquals(setOf("a", "b", "c"), keys(CollectionFilter()))
        assertEquals(2, CollectionFilter(withLyrics = true, withTranslations = true).activeCount)
    }

    @Test
    fun `mood filter keeps the releases with any of the moods`() {
        val records = listOf(yes.copy(key = "a", releaseId = 10), yes.copy(key = "b", releaseId = 20), yes.copy(key = "c", releaseId = 30))
        val texts = TextAvailability(moods = mapOf(10L to listOf(Mood.Calm), 20L to listOf(Mood.Party, Mood.Energetic)))
        fun keys(f: CollectionFilter) = RecordQuery.apply(records, f, SortOrder(), texts = texts).map { it.key }.toSet()
        assertEquals(setOf("a"), keys(CollectionFilter(moods = setOf(Mood.Calm))))
        assertEquals(setOf("a", "b"), keys(CollectionFilter(moods = setOf(Mood.Calm, Mood.Energetic))))
        assertEquals(2, CollectionFilter(moods = setOf(Mood.Calm, Mood.Party)).activeCount)
    }

    @Test
    fun `search matches artist, track titles and credits by word prefix`() {
        val result = RecordQuery.apply(all, CollectionFilter(query = "yes"), SortOrder())
        assertEquals(listOf("2", "1"), result.map { it.key })
        assertEquals(listOf("3"), RecordQuery.apply(all, CollectionFilter(query = "padg"), SortOrder()).map { it.key })
    }

    @Test
    fun `search hint explains track matches`() {
        assertEquals(SearchHint.Track("Yes It Is"), RecordQuery.searchHint(beatles, "yes"))
        assertEquals(SearchHint.Credit("Hugh Padgham"), RecordQuery.searchHint(police, "hugh"))
        assertNull(RecordQuery.searchHint(yes, "yes"))
    }

    @Test
    fun `artist sort ignores leading article`() {
        val sorted = RecordQuery.sort(all, SortOrder(SortField.Artist)).map { it.artist }
        assertEquals(listOf("Alan Parsons", "The Beatles", "The Police", "Yes"), sorted)
    }

    @Test
    fun `missing years go last in both directions`() {
        assertEquals("4", RecordQuery.sort(all, SortOrder(SortField.Year, ascending = true)).last().key)
        val descending = RecordQuery.sort(all, SortOrder(SortField.Year, ascending = false))
        assertEquals(listOf("3", "1", "2", "4"), descending.map { it.key })
    }

    @Test
    fun `random order depends only on the seed`() {
        val many = (1..40).map { all[0].copy(key = "k$it") }
        val random = SortOrder(SortField.Random)
        val first = RecordQuery.sort(many, random, seed = 7).map { it.key }
        assertEquals(first, RecordQuery.sort(many.reversed(), random, seed = 7).map { it.key })
        assertEquals(many.map { it.key }.sorted(), first.sorted())
        assertNotEquals(first, RecordQuery.sort(many, random, seed = 8).map { it.key })
        assertNotEquals(many.map { it.key }, first)
    }

    @Test
    fun `random order of the records left is kept when others are filtered out`() {
        val many = (1..40).map { all[0].copy(key = "k$it") }
        val random = SortOrder(SortField.Random)
        val full = RecordQuery.sort(many, random, seed = 3).map { it.key }
        val kept = many.filter { it.key.length == 3 } // k10..k40
        val keptKeys = kept.map { it.key }.toSet()
        assertEquals(full.filter { it in keptKeys }, RecordQuery.sort(kept, random, seed = 3).map { it.key })
    }

    @Test
    fun `format category from discogs format`() {
        assertEquals(FormatCategory.DoubleLp, FormatCategory.fromFormat("2xLP, Album, RE, RM, Gat", 2))
        assertEquals(FormatCategory.BoxSet, FormatCategory.fromFormat("4xLP, Box", 4))
        assertEquals(FormatCategory.SevenInch, FormatCategory.fromFormat("7\", Single", 1))
        assertEquals(FormatCategory.SingleLp, FormatCategory.fromFormat("LP, Album", 1))
    }

    // --- money: purchases, price sorts, shop search ------------------------------------------

    private val borgo = Shop(1, "Dischi del Borgo")
    private val amazon = Shop(2, "Amazon")

    private fun purchase(
        key: String,
        price: Int? = null,
        shop: Shop? = null,
        date: String? = null,
        kind: PurchaseKind = PurchaseKind.Purchased,
        review: Set<ReviewFlag> = emptySet(),
    ) = Purchase(key, 1, kind, shop, date?.let(PartialDate::parse), price, review)

    private fun value(cents: Int) = MarketValue(cents, MarketSource.Suggested, null, java.time.LocalDate.of(2026, 10, 5))

    private val money = mapOf(
        "1" to CopyMoney(purchase("1", 700, borgo, "2013-09"), value(24300)),
        "2" to CopyMoney(purchase("2", 2500, amazon, "2020"), value(1000)),
        "3" to CopyMoney(purchase("3", null, amazon, "2019-05-01"), null),
        "4" to CopyMoney(purchase("4", kind = PurchaseKind.Gift, shop = null, review = setOf(ReviewFlag.Discount)), value(500)),
    )

    private fun keys(filter: CollectionFilter = CollectionFilter(), sort: SortOrder = SortOrder()) =
        RecordQuery.apply(all, filter, sort, money).map { it.key }

    @Test
    fun `sort by price puts the most expensive first and copies without a price last`() {
        // "3" (no price) and "4" (a gift) come last whatever the direction, ordered by artist.
        assertEquals(listOf("2", "1", "4", "3"), keys(sort = SortOrder(SortField.Price, ascending = false)))
        assertEquals(listOf("1", "2", "4", "3"), keys(sort = SortOrder(SortField.Price, ascending = true)))
    }

    @Test
    fun `sort by purchase date uses the start of a partial date`() {
        assertEquals(listOf("1", "3", "2", "4"), keys(sort = SortOrder(SortField.PurchaseDate, ascending = true)))
    }

    @Test
    fun `sort by value and by saving`() {
        assertEquals(listOf("1", "2", "4", "3"), keys(sort = SortOrder(SortField.MarketValue, ascending = false)))
        // Saving: 1 -> +23600, 2 -> -1500; copies that were not paid for or have no value come last.
        assertEquals(listOf("1", "2", "4", "3"), keys(sort = SortOrder(SortField.Saving, ascending = false)))
        assertEquals(listOf("2", "1", "4", "3"), keys(sort = SortOrder(SortField.Saving, ascending = true)))
    }

    @Test
    fun `filter by shop, with copies without a shop as 0`() {
        assertEquals(setOf("2", "3"), keys(CollectionFilter(shops = setOf(2L))).toSet())
        // "1" has Marte; "4" (gift) has no shop; the records without any purchase data have none either.
        assertEquals(setOf("4"), keys(CollectionFilter(shops = setOf(CollectionFilter.NO_SHOP))).toSet())
    }

    @Test
    fun `filter by kind, review and missing price`() {
        assertEquals(setOf("4"), keys(CollectionFilter(purchaseKinds = setOf(PurchaseKind.Gift))).toSet())
        assertEquals(setOf("4"), keys(CollectionFilter(toReview = true)).toSet())
        assertEquals(setOf("3"), keys(CollectionFilter(withoutPrice = true)).toSet())
    }

    @Test
    fun `a record without purchase data counts as unknown`() {
        val noData = record("9", "Zappa", "Hot Rats", 1969)
        val result = RecordQuery.apply(listOf(noData), CollectionFilter(purchaseKinds = setOf(PurchaseKind.Unknown)), SortOrder(), emptyMap())
        assertEquals(listOf("9"), result.map { it.key })
    }

    @Test
    fun `search finds a copy by the shop it was bought in`() {
        assertEquals(setOf("1"), keys(CollectionFilter(query = "borgo")).toSet())
        assertEquals(setOf("2", "3"), keys(CollectionFilter(query = "amaz")).toSet())
    }

    @Test
    fun `the search hint names the shop when it is the reason`() {
        assertEquals(SearchHint.Shop("Dischi del Borgo"), RecordQuery.searchHint(yes, "borgo", "Dischi del Borgo"))
        assertNull(RecordQuery.searchHint(yes, "yes", "Dischi del Borgo"))
    }
}
