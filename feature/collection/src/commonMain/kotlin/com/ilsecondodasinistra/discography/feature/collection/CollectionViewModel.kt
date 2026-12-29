package com.ilsecondodasinistra.discography.feature.collection

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.LyricsRepository
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.data.RecordQuery
import com.ilsecondodasinistra.discography.core.data.TextAvailability
import com.ilsecondodasinistra.discography.core.data.moods.MoodManager
import com.ilsecondodasinistra.discography.core.model.Mood
import com.ilsecondodasinistra.discography.core.data.TranslationRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.model.ArtistCredit
import com.ilsecondodasinistra.discography.core.model.CollectionFilter
import com.ilsecondodasinistra.discography.core.model.CopyMoney
import com.ilsecondodasinistra.discography.core.model.CoverTone
import com.ilsecondodasinistra.discography.core.model.ColorFamily
import com.ilsecondodasinistra.discography.core.data.CoverToneRepository
import kotlinx.coroutines.flow.flow
import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.model.recordNationality
import com.ilsecondodasinistra.discography.core.model.MediaCondition
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.SearchHint
import com.ilsecondodasinistra.discography.core.model.SortField
import com.ilsecondodasinistra.discography.core.model.ShopWithCount
import com.ilsecondodasinistra.discography.core.model.SortOrder
import com.ilsecondodasinistra.discography.core.model.UserPreferences
import com.ilsecondodasinistra.discography.core.model.ViewMode
import com.ilsecondodasinistra.discography.core.model.formatEuro
import com.ilsecondodasinistra.discography.core.model.formatShort
import com.ilsecondodasinistra.discography.core.model.formatSignedEuro
import com.ilsecondodasinistra.discography.core.model.valueFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.Dispatchers
import java.time.LocalDate
import kotlin.random.Random
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * [badge]: the figure the list is sorted by (price, date of purchase, value, saving) shown instead of the year.
 * [scrub]: what the side scroller's bubble says at this record, for the current sort (see [scrubLabel]).
 */
data class RecordItem(val record: RecordSummary, val hint: SearchHint?, val badge: String? = null, val scrub: String = "")

data class FilterOptions(
    val folders: List<String> = emptyList(),
    val genres: List<String> = emptyList(),
    val decades: List<Int> = emptyList(),
    val formats: List<FormatCategory> = emptyList(),
    /** Shops, the most used first. */
    val shops: List<ShopWithCount> = emptyList(),
    /** Italian and foreign always, mixed and undecidable only when some record is. */
    val nationalities: List<Nationality> = emptyList(),
    /** ISO codes of the artists' countries, the most present first. */
    val countries: List<String> = emptyList(),
)

data class CollectionUiState(
    val loading: Boolean = true,
    val items: List<RecordItem> = emptyList(),
    val total: Int = 0,
    val filter: CollectionFilter = CollectionFilter(),
    val options: FilterOptions = FilterOptions(),
    val preferences: UserPreferences = UserPreferences(),
    /** Seed of the Casuale order: a reshuffle changes it, so the views take it as a reason to go back to the top. */
    val seed: Long = 0,
    /** Covers whose colour is not known yet, while the list is by colour: the screen measures them. */
    val untoned: List<String> = emptyList(),
)

class CollectionViewModel constructor(
    private val repository: CollectionRepository,
    purchaseRepository: PurchaseRepository,
    marketRepository: MarketRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val lyricsRepository: LyricsRepository,
    private val translationRepository: TranslationRepository,
    private val moodManager: MoodManager,
    private val coverTones: CoverToneRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** Search field state: every keystroke filters the list live. */
    val query = TextFieldState(savedStateHandle[QUERY] ?: "")

    private val filter = MutableStateFlow(CollectionFilter(query = query.text.toString()))

    init {
        viewModelScope.launch {
            snapshotFlow { query.text.toString() }.collect { text ->
                savedStateHandle[QUERY] = text
                filter.update { it.copy(query = text) }
            }
        }
    }

    // One Room query and one mapping for the three flows that need the records.
    private val records = repository.observeSummaries()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /** Country of each main artist of each copy: it changes when MusicBrainz answers about an artist of an added record. */
    private val origins = repository.observeArtistCountries()

    private val options = combine(records, purchaseRepository.observeShopsWithCount(), origins) { all, shops, origins ->
        filterOptions(all).copy(shops = shops, nationalities = nationalityOptions(all, origins), countries = countryOptions(all, origins))
    }

    /** What each copy cost and is worth: for the purchase filters, the price sorts and the search by shop. */
    private val money = combine(
        records, purchaseRepository.observeAll(), marketRepository.observeLatest(),
        preferencesRepository.preferences.map { it.hideRipOffs }.distinctUntilChanged(),
    ) { all, purchases, market, hideRipOffs ->
        all.associate { record ->
            val value = market[record.releaseId]?.valueFor(MediaCondition.fromDiscogs(record.mediaCondition))
            record.key to CopyMoney(purchases[record.key], value, hideRipOffs)
        }
    }

    /** Seed of the Casuale order: new at every start, kept over rotation and process death, changed only by [reshuffle]. */
    private val seed = MutableStateFlow(savedStateHandle[SEED] ?: Random.nextLong().also { savedStateHandle[SEED] = it })

    private val preferencesAndSeed = combine(preferencesRepository.preferences, seed, ::Pair)

    /** Which releases have lyrics and translations: read again when the records change (an added record gets its texts in the background). */
    private val texts = combine(records.map {
        val translations = translationRepository.releasesWithTranslations()
        lyricsRepository.releasesWithLyrics() + translations to translations
    }.distinctUntilChanged(), moodManager.moods) { (lyrics, translations), moods -> TextAvailability(lyrics, translations, moods) }

    private class Lookups(
        val money: Map<String, CopyMoney>,
        val origins: Map<String, List<String>>,
        val texts: TextAvailability,
        val tones: Map<String, CoverTone>,
        val colorNames: Map<ColorFamily, String>,
    )

    private val lookups = combine(money, origins, texts, coverTones.tones, flow { emit(colorNames()) }, ::Lookups)

    val uiState: StateFlow<CollectionUiState> =
        combine(records, filter, preferencesAndSeed, options, lookups) { all, filter, (prefs, seed), options, lookups ->
            val money = lookups.money
            val filtered = RecordQuery.apply(all, filter, prefs.sortOrder, money, seed, lookups.origins, lookups.texts, lookups.tones)
            CollectionUiState(
                loading = false,
                items = filtered.map {
                    val copy = money[it.key]
                    RecordItem(
                        it,
                        RecordQuery.searchHint(it, filter.query, copy?.purchase?.shop?.name),
                        badge(copy, prefs.sortOrder.field),
                        if (prefs.sortOrder.field == SortField.Color) it.cover?.let { c -> lookups.tones[c.thumbPath] }?.let { t -> lookups.colorNames[t.family] } ?: NONE
                        else scrubLabel(it, copy, prefs.sortOrder.field),
                    )
                },
                total = all.size,
                filter = filter,
                options = options,
                preferences = prefs,
                seed = seed,
                untoned = if (prefs.sortOrder.field == SortField.Color) all.untoned(lookups.tones) else emptyList(),
            )
        }.flowOn(Dispatchers.Default) // search and sort run at every keystroke: not on the main thread
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionUiState())

    fun onTonesMeasured(tones: Map<String, CoverTone>) {
        viewModelScope.launch { coverTones.add(tones) }
    }

    fun clearQuery() = query.clearText()

    fun toggleFolder(folder: String) = filter.update { it.copy(folders = it.folders.toggle(folder)) }

    fun toggleGenre(genre: String) = filter.update { it.copy(genres = it.genres.toggle(genre)) }

    fun toggleDecade(decade: Int) = filter.update { it.copy(decades = it.decades.toggle(decade)) }

    fun toggleFormat(format: FormatCategory) = filter.update { it.copy(formats = it.formats.toggle(format)) }

    fun toggleShop(id: Long) = filter.update { it.copy(shops = it.shops.toggle(id)) }

    fun togglePurchaseKind(kind: PurchaseKind) = filter.update { it.copy(purchaseKinds = it.purchaseKinds.toggle(kind)) }

    fun toggleLive(state: LiveState) = filter.update { it.copy(live = it.live.toggle(state)) }
    fun toggleNationality(nationality: Nationality) = filter.update { it.copy(nationalities = it.nationalities.toggle(nationality)) }

    fun toggleArtistCountry(code: String) = filter.update { it.copy(artistCountries = it.artistCountries.toggle(code)) }

    fun toggleToReview() = filter.update { it.copy(toReview = !it.toReview) }

    fun toggleMood(mood: Mood) = filter.update { it.copy(moods = it.moods.toggle(mood)) }
    fun toggleWithLyrics() = filter.update { it.copy(withLyrics = !it.withLyrics) }

    fun toggleWithTranslations() = filter.update { it.copy(withTranslations = !it.withTranslations) }

    fun toggleWithoutPrice() = filter.update { it.copy(withoutPrice = !it.withoutPrice) }

    fun clearFilters() = filter.update { CollectionFilter(query = it.query) }

    /** The list shows only this genre or style: the other filters and the search are cleared, so the result is what the chip promised. */
    fun showOnlyGenre(genre: String) {
        query.edit { replace(0, length, "") }
        filter.value = CollectionFilter(genres = setOf(genre))
    }

    fun reshuffle() {
        seed.value = Random.nextLong().also { savedStateHandle[SEED] = it }
    }

    /** Selecting the current field again flips the direction; Casuale has none, it reshuffles. */
    fun onSortSelected(field: SortField) {
        val current = uiState.value.preferences.sortOrder
        if (current.field == field && field == SortField.Random) {
            reshuffle()
            return
        }
        val order = if (current.field == field) {
            current.copy(ascending = !current.ascending)
        } else {
            SortOrder(field, ascending = field !in DESCENDING_BY_DEFAULT)
        }
        viewModelScope.launch { preferencesRepository.setSortOrder(order) }
    }

    /** The credited artists of a record (the Crate view opens their page); credits without a Discogs id are left to the caller. */
    suspend fun mainArtistsOf(key: String): List<ArtistCredit> = repository.observeRecord(key).first()?.artists.orEmpty()

    fun onViewModeSelected(mode: ViewMode) {
        viewModelScope.launch { preferencesRepository.setViewMode(mode) }
    }

    private fun nationalityOptions(all: List<RecordSummary>, origins: Map<String, List<String>>): List<Nationality> {
        val present = all.mapTo(HashSet()) { recordNationality(origins[it.key].orEmpty()) }
        if (all.isEmpty()) return emptyList()
        return Nationality.entries.filter { it == Nationality.Italian || it == Nationality.Foreign || it in present }
    }

    /** Countries of the main artists of the records still in the collection, one count per record. */
    private fun countryOptions(all: List<RecordSummary>, origins: Map<String, List<String>>): List<String> =
        all.flatMap { origins[it.key].orEmpty().filter(String::isNotEmpty).distinct() }
            .groupingBy { it }.eachCount()
            .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).map { it.key }

    private fun filterOptions(all: List<RecordSummary>) = FilterOptions(
        folders = all.map { it.folder }.filter { it.isNotBlank() }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.map { it.key },
        genres = all.flatMap { it.genres + it.styles }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(MAX_GENRES).map { it.key },
        decades = all.mapNotNull { it.decade }.distinct().sorted(),
        formats = all.map { it.formatCategory }.distinct().sortedBy { it.ordinal },
    )

    private fun badge(money: CopyMoney?, field: SortField): String? = when (field) {
        SortField.Price -> money?.paidCents?.let(::formatEuro)
        SortField.PurchaseDate -> money?.purchase?.date?.formatShort()
        SortField.MarketValue -> money?.value?.cents?.let(::formatEuro)
        SortField.Saving -> money?.savedCents?.let(::formatSignedEuro)
        else -> null
    }

    /**
     * The side scroller's bubble: the letter, the date (month and year; only the year for the release), the stars or the figure
     * the list is sorted by, "—" when this record has none.
     */
    private fun scrubLabel(record: RecordSummary, money: CopyMoney?, field: SortField): String = when (field) {
        SortField.Artist, SortField.Title, SortField.Folder -> sectionOf(record, field)
        SortField.Year -> (record.originalYear ?: record.year)?.toString() ?: NONE
        SortField.DateAdded -> runCatching { LocalDate.parse(record.dateAdded.take(10)) }.getOrNull()
            ?.let { PartialDate(it.year, it.monthValue).formatShort() } ?: NONE
        SortField.PurchaseDate -> money?.purchase?.date?.let { PartialDate(it.year, it.month).formatShort() } ?: NONE
        SortField.Rating -> record.rating?.takeIf { it > 0 }?.let { "★".repeat(it) } ?: NONE
        SortField.Label -> record.label.firstOrNull()?.takeIf { it.isLetter() }?.uppercase() ?: if (record.label.isBlank()) NONE else "#"
        SortField.Price, SortField.MarketValue, SortField.Saving -> badge(money, field) ?: NONE
        SortField.Color, SortField.Random -> ""
    }

    private fun <T> Set<T>.toggle(value: T) = if (value in this) this - value else this + value

    private companion object {
        const val QUERY = "query"
        const val SEED = "seed"
        const val MAX_GENRES = 30
        const val NONE = "—"
        val DESCENDING_BY_DEFAULT = setOf(
            SortField.DateAdded, SortField.Rating, SortField.Price, SortField.PurchaseDate, SortField.MarketValue, SortField.Saving,
        )
    }
}

/** The thumbnails whose colour is not among [tones] yet. */
internal fun List<RecordSummary>.untoned(tones: Map<String, CoverTone>): List<String> = mapNotNull { it.cover?.thumbPath }.distinct().filterNot { it in tones }
