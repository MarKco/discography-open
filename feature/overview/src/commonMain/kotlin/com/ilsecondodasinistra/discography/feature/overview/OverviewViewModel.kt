package com.ilsecondodasinistra.discography.feature.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.model.CollectionGrowth
import com.ilsecondodasinistra.discography.core.model.TimelineEvent
import com.ilsecondodasinistra.discography.core.model.TimelineSources
import com.ilsecondodasinistra.discography.core.model.CreditedFilter
import com.ilsecondodasinistra.discography.core.model.DecadeValues
import com.ilsecondodasinistra.discography.core.model.ListeningCoverage
import com.ilsecondodasinistra.discography.core.model.MediaCondition
import com.ilsecondodasinistra.discography.core.model.OverviewDimension
import com.ilsecondodasinistra.discography.core.model.OverviewGroup
import com.ilsecondodasinistra.discography.core.model.OverviewKpis
import com.ilsecondodasinistra.discography.core.model.OverviewRecords
import com.ilsecondodasinistra.discography.core.model.OverviewStats
import com.ilsecondodasinistra.discography.core.model.RarityMode
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.WeightEstimate
import com.ilsecondodasinistra.discography.core.model.valueFor
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Records behind a tapped bar, column or "mai ascoltati". */
/** [artistId]: the sheet lists the records of an artist (a ranking of people), who has a page of their own. */
data class OverviewSheet(val title: String, val records: List<RecordSummary>, val artistId: Long = 0)

data class OverviewUiState(
    val loading: Boolean = true,
    val empty: Boolean = false,
    /** Records on the day they joined the collection and on their first release, for the timeline card. */
    val timelineAdded: List<TimelineEvent> = emptyList(),
    val timelineReleased: List<TimelineEvent> = emptyList(),
    val kpis: OverviewKpis? = null,
    val records: OverviewRecords? = null,
    val coverage: ListeningCoverage? = null,
    val groups: Map<OverviewDimension, List<OverviewGroup>> = emptyMap(),
    val decadeValues: DecadeValues? = null,
    val weight: WeightEstimate.Total? = null,
    val growth: CollectionGrowth? = null,
    /** The rarity bands for each mode. */
    val rarity: Map<RarityMode, List<OverviewGroup>> = emptyMap(),
    /** The "Accreditati" ranking for each combination of the two switches; null while it is being computed (it comes after the rest). */
    val credited: Map<CreditedFilter, List<OverviewGroup>>? = null,
    val birthYear: Int = OverviewStats.DEFAULT_BIRTH_YEAR,
    val collapsed: Set<String> = emptySet(),
    val radar: Set<String> = emptySet(),
    val sheet: OverviewSheet? = null,
)

class OverviewViewModel constructor(
    collection: CollectionRepository,
    listening: ListeningRepository,
    market: MarketRepository,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {

    private val sheet = MutableStateFlow<OverviewSheet?>(null)

    /**
     * The statistics of the whole collection, computed when the data changes (off the main thread) and kept while the view model
     * lives: coming back to the page shows them at once and computes nothing.
     */
    private data class Snapshot(val stats: OverviewStats, val added: List<TimelineEvent>, val released: List<TimelineEvent>)

    private val snapshot = combine(
        collection.observeFacts(), listening.observeListens(), market.observeHistory(), preferences.preferences.map { it.birthYear }.distinctUntilChanged(),
    ) { facts, listens, history, birthYear ->
        // The latest Discogs price of each copy, for the grade of that copy.
        val values = buildMap {
            facts.forEach { f ->
                val snapshot = history[f.record.releaseId]?.lastOrNull() ?: return@forEach
                snapshot.valueFor(MediaCondition.fromDiscogs(f.record.mediaCondition))?.let { put(f.record.key, it.cents) }
            }
        }
        val records = facts.map { it.record }
        Snapshot(OverviewStats(facts, listens, LocalDate.now(), values = values, birthYear = birthYear), TimelineSources.added(records), TimelineSources.released(records))
    }.flowOn(Dispatchers.Default).shareIn(viewModelScope, SharingStarted.Lazily, replay = 1)

    /** Every card but the "Accreditati" ones: folding a card or opening a sheet doesn't compute them again. */
    private val content = snapshot.map { (stats, added, released) ->
        OverviewUiState(
            timelineAdded = added,
            timelineReleased = released,
            loading = false,
            empty = stats.isEmpty,
            kpis = stats.kpis(),
            records = stats.records(),
            coverage = stats.coverage(),
            groups = OverviewDimension.entries.associateWith { stats.groups(it) },
            decadeValues = stats.decadeValues(),
            weight = stats.weight(),
            growth = stats.growth(),
            rarity = RarityMode.entries.associateWith { stats.rarity(it) },
        )
    }.flowOn(Dispatchers.Default)

    /** The "Accreditati" cards: their rankings are shared with Ascolti and may arrive after the rest of the page. */
    private val credited: Flow<Map<CreditedFilter, List<OverviewGroup>>?> = combine(snapshot, collection.observeCreditedPeople()) { (stats), people ->
        people.mapValues { (_, list) -> stats.credited(list) }
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<OverviewUiState> = combine(content, credited.onStart { emit(null) }, preferences.preferences, sheet) { content, credited, prefs, sheet ->
        content.copy(credited = credited, birthYear = prefs.birthYear, collapsed = prefs.collapsedCards, radar = prefs.radarCards, sheet = sheet)
    }.stateIn(viewModelScope, SharingStarted.Lazily, OverviewUiState())

    fun setCollapsed(id: String, collapsed: Boolean) {
        viewModelScope.launch { preferences.setCardCollapsed(id, collapsed) }
    }

    fun setRadar(id: String, radar: Boolean) {
        viewModelScope.launch { preferences.setCardRadar(id, radar) }
    }

    /** Bars, pie or radar: the radar flag and the `.pie` flag of the card, never both. */
    internal fun setView(id: String, view: ChartView) {
        viewModelScope.launch {
            preferences.setCardRadar(id, view == ChartView.Radar)
            preferences.setCardRadar(pieToggleId(id), view == ChartView.Pie)
        }
    }

    fun open(value: OverviewSheet) { sheet.value = value }
    fun closeSheet() { sheet.value = null }
}
