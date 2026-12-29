package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.model.CollectionFilter
import com.ilsecondodasinistra.discography.core.model.Mood
import com.ilsecondodasinistra.discography.core.model.CopyMoney
import com.ilsecondodasinistra.discography.core.model.CoverTone
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.SearchHint
import com.ilsecondodasinistra.discography.core.model.SortField
import com.ilsecondodasinistra.discography.core.model.SortOrder
import com.ilsecondodasinistra.discography.core.model.recordNationality
import java.text.Collator
import java.util.Locale

/** In-memory search, filtering and sorting: the whole collection is a few thousand rows at most. */
object RecordQuery {

    // Collator is not thread-safe and the list is sorted off the main thread: one per thread.
    private val collator = ThreadLocal.withInitial { Collator.getInstance(Locale.ITALIAN).apply { strength = Collator.PRIMARY } }

    /**
     * [money]: price and market value of each copy by key, for the purchase filters, sorts and the shop in the search.
     * [tones]: the colour of each cover by thumbnail path, for [SortField.Color].
     * [origins]: the country of each main artist of each copy by key ("" = unknown), for the nationality filters.
     */
    fun apply(
        records: List<RecordSummary>,
        filter: CollectionFilter,
        sort: SortOrder,
        money: Map<String, CopyMoney> = emptyMap(),
        seed: Long = 0,
        origins: Map<String, List<String>> = emptyMap(),
        texts: TextAvailability = TextAvailability.None,
        tones: Map<String, CoverTone> = emptyMap(),
    ): List<RecordSummary> {
        // Normalized once per query, not once per record.
        val tokens = SearchNormalizer.tokens(filter.query)
        return sort(records.filter { matches(it, filter, money[it.key], tokens, origins[it.key].orEmpty(), texts) }, sort, money, seed, tones)
    }

    fun matches(record: RecordSummary, filter: CollectionFilter, money: CopyMoney? = null, origin: List<String> = emptyList(), texts: TextAvailability = TextAvailability.None): Boolean =
        matches(record, filter, money, SearchNormalizer.tokens(filter.query), origin, texts)

    private fun matches(record: RecordSummary, filter: CollectionFilter, money: CopyMoney?, tokens: List<String>, origin: List<String>, texts: TextAvailability): Boolean {
        val purchase = money?.purchase
        val shop = purchase?.shop?.name
        val haystack = if (shop == null) record.searchText else record.searchText + SearchNormalizer.normalize(shop)
        return SearchNormalizer.matchesWordPrefixes(haystack, tokens) &&
            (filter.shops.isEmpty() || (purchase?.shop?.id ?: CollectionFilter.NO_SHOP) in filter.shops) &&
            (filter.purchaseKinds.isEmpty() || (purchase?.kind ?: PurchaseKind.Unknown) in filter.purchaseKinds) &&
            (!filter.toReview || purchase?.needsReview == true) &&
            (!filter.withoutPrice || (purchase?.kind == PurchaseKind.Purchased && purchase.priceCents == null)) &&
            (filter.folders.isEmpty() || record.folder in filter.folders) &&
            (filter.genres.isEmpty() || (record.genres + record.styles).any { it in filter.genres }) &&
            (filter.decades.isEmpty() || record.decade in filter.decades) &&
            (filter.formats.isEmpty() || record.formatCategory in filter.formats) &&
            (filter.nationalities.isEmpty() || recordNationality(origin) in filter.nationalities) &&
            (filter.artistCountries.isEmpty() || origin.any { it in filter.artistCountries }) &&
            (filter.live.isEmpty() || record.live in filter.live) &&
            (!filter.withLyrics || record.releaseId in texts.lyrics) &&
            (!filter.withTranslations || record.releaseId in texts.translations) &&
            (filter.moods.isEmpty() || texts.moods[record.releaseId].orEmpty().any { it in filter.moods })
    }

    /**
     * [seed] only matters for [SortField.Random]: each record gets a fixed rank from its key and the seed, so
     * searching or filtering removes records without reshuffling the ones left.
     */
    fun sort(records: List<RecordSummary>, sort: SortOrder, money: Map<String, CopyMoney> = emptyMap(), seed: Long = 0, tones: Map<String, CoverTone> = emptyMap()): List<RecordSummary> {
        if (sort.field == SortField.Random) {
            return records.sortedWith(compareBy<RecordSummary> { shuffleRank(it.key, seed) }.thenBy { it.key })
        }
        val byArtist = text { r: RecordSummary -> artistSortKey(r.artist) }
            .thenBy { it.originalYear ?: it.year ?: Int.MAX_VALUE }
            .then(text { it.title })
        val primary: Comparator<RecordSummary> = when (sort.field) {
            SortField.Artist -> byArtist.directed(sort.ascending)
            SortField.Title -> text { r: RecordSummary -> articleless(r.title) }.directed(sort.ascending)
            SortField.Year -> nullsLast(sort.ascending) { it.originalYear ?: it.year }
            SortField.DateAdded -> compareBy<RecordSummary> { it.dateAdded }.directed(sort.ascending)
            SortField.Rating -> nullsLast(sort.ascending) { it.rating }
            SortField.Label -> text { r: RecordSummary -> r.label }.directed(sort.ascending)
            SortField.Folder -> text { r: RecordSummary -> r.folder }.directed(sort.ascending)
            SortField.Price -> nullsLast(sort.ascending) { money[it.key]?.paidCents }
            SortField.PurchaseDate -> nullsLast(sort.ascending) { money[it.key]?.purchase?.date?.start?.toEpochDay() }
            SortField.MarketValue -> nullsLast(sort.ascending) { money[it.key]?.value?.cents }
            SortField.Saving -> nullsLast(sort.ascending) { money[it.key]?.savedCents }
            SortField.Color -> nullsLast(sort.ascending, CoverTone.ORDER) { it.cover?.let { cover -> tones[cover.thumbPath] } }
            SortField.Random -> byArtist
        }
        return records.sortedWith(primary.then(byArtist))
    }

    /** SplitMix64 finalizer over the key's hash and the seed: a well-spread, repeatable rank. */
    private fun shuffleRank(key: String, seed: Long): Long {
        var z = key.hashCode().toLong() xor seed
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    /**
     * When artist and title alone don't explain the match, the track title or credited
     * person that did (e.g. "Yes" -> track "Yes It Is").
     */
    fun searchHint(record: RecordSummary, query: String, shopName: String? = null): SearchHint? {
        val tokens = SearchNormalizer.tokens(query)
        if (tokens.isEmpty()) return null
        val primary = SearchNormalizer.normalize("${record.artist} ${record.title}")
        if (SearchNormalizer.matchesWordPrefixes(primary, tokens)) return null
        val missing = tokens.filterNot { primary.contains(" $it") }
        fun List<String>.firstMatch() = firstOrNull { SearchNormalizer.matchesWordPrefixes(SearchNormalizer.normalize(it), missing) }
            ?: firstOrNull { name -> missing.any { SearchNormalizer.normalize(name).contains(" $it") } }
        record.trackTitles.firstMatch()?.let { return SearchHint.Track(it) }
        record.creditNames.firstMatch()?.let { return SearchHint.Credit(it) }
        if (shopName != null && SearchNormalizer.matchesWordPrefixes(SearchNormalizer.normalize(shopName), missing)) return SearchHint.Shop(shopName)
        return null
    }

    /** "The Police" sorts under P. */
    fun artistSortKey(artist: String): String = articleless(artist)

    /** Same word-prefix matching as the collection search, for any text (e.g. an artist name). */
    fun matchesText(text: String, query: String): Boolean =
        SearchNormalizer.matchesWordPrefixes(SearchNormalizer.normalize(text), SearchNormalizer.tokens(query))

    private fun articleless(text: String) = text.removePrefix("The ").trim()

    private fun <T> text(selector: (T) -> String): Comparator<T> =
        collator.get().let { c -> Comparator { a, b -> c.compare(selector(a), selector(b)) } }

    private fun <T> Comparator<T>.directed(ascending: Boolean) = if (ascending) this else reversed()

    /** Missing values always go last, whatever the direction. */
    private fun <T : Comparable<T>> nullsLast(ascending: Boolean, selector: (RecordSummary) -> T?) = nullsLast(ascending, naturalOrder<T>(), selector)

    private fun <T : Any> nullsLast(ascending: Boolean, order: Comparator<T>, selector: (RecordSummary) -> T?) =
        Comparator<RecordSummary> { a, b ->
            val va = selector(a)
            val vb = selector(b)
            when {
                va == null && vb == null -> 0
                va == null -> 1
                vb == null -> -1
                ascending -> order.compare(va, vb)
                else -> order.compare(vb, va)
            }
        }
}

/** Which releases have lyrics and which have an Italian translation (the list's filters "album con testi" / "album con traduzioni"). */
data class TextAvailability(
    val lyrics: Set<Long> = emptySet(),
    val translations: Set<Long> = emptySet(),
    /** Moods by release (for the mood filter). */
    val moods: Map<Long, List<Mood>> = emptyMap(),
) {
    companion object {
        val None = TextAvailability()
    }
}
