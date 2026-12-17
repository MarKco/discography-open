package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.core.model.lastfmActive
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmStats
import com.ilsecondodasinistra.discography.core.model.StreamingCards
import com.ilsecondodasinistra.discography.core.model.LastfmFusion
import com.ilsecondodasinistra.discography.core.model.StreamFusion
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.model.ListeningStats
import com.ilsecondodasinistra.discography.core.model.StatsMeasure
import com.ilsecondodasinistra.discography.core.model.Trend
import com.ilsecondodasinistra.discography.core.model.TrendBy
import com.ilsecondodasinistra.discography.core.model.TrendScale
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class TrendUiState(
    val loading: Boolean = true,
    val by: TrendBy = TrendBy.Artist,
    val topN: Int = 10,
    val measure: StatsMeasure = StatsMeasure.Listens,
    /** The column length chosen; null = automatic (see [TrendScale.auto]), the one in use is [trend].scale. */
    val scale: TrendScale? = null,
    /** What "automatic" would pick now. */
    val autoScale: TrendScale = TrendScale.Month,
    val trend: Trend = Trend(TrendScale.Month, emptyList(), emptyList(), null),
    /** The Last.fm switch is on and its history is part of the chart. */
    val streaming: Boolean = false,
)

/** "Andamento nel tempo": what is shown (artists / records, how many, listens / hours) lives in the [SavedStateHandle]. */
class TrendViewModel constructor(
    collection: CollectionRepository,
    listening: ListeningRepository,
    preferences: UserPreferencesRepository,
    lastfmStats: LastfmStats,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val by = savedState.getStateFlow(BY, TrendBy.Artist.name)
    private val topN = savedState.getStateFlow(TOP_N, DEFAULT_TOP)
    private val measure = savedState.getStateFlow(MEASURE, StatsMeasure.Listens.name)
    private val scale = savedState.getStateFlow(SCALE, AUTO)

    /** The statistics and whether they include the streaming: the same listens as the card of Ascolti (the Last.fm switch decides). */
    private class Source(val stats: ListeningStats, val streaming: Boolean)

    private val stats = combine(
        listening.observeListens(),
        collection.observeSummaries(),
        collection.observeRecordCount().distinctUntilChanged().map { collection.mainArtistsByRecord() },
        lastfmStats.whileEnabled(preferences.preferences.map { it.lastfmActive && StreamingCards.enabledFor("trendOverTime", it.lastfmInStats, it.radarCards) }),
    ) { vinyl, records, collectionArtists, streaming ->
        val fusion = streaming?.let { LastfmFusion.build(it, records, collectionArtists) } ?: StreamFusion.Empty
        Source(
            ListeningStats(vinyl + fusion.listens, records, collectionArtists + fusion.mainArtists, ZoneId.systemDefault(), LocalDate.now(), fusion.streamOnly),
            streaming != null,
        )
    }

    val uiState: StateFlow<TrendUiState> = combine(stats, by, topN, measure, scale) { source, byName, n, measureName, scaleName ->
        val stats = source.stats
        val by = TrendBy.entries.firstOrNull { it.name == byName } ?: TrendBy.Artist
        val measure = StatsMeasure.entries.firstOrNull { it.name == measureName } ?: StatsMeasure.Listens
        val scale = TrendScale.entries.firstOrNull { it.name == scaleName }
        TrendUiState(false, by, n, measure, scale, stats.trendAutoScale(), stats.trend(by, measure, n, scale), source.streaming)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrendUiState())

    fun setBy(value: TrendBy) { savedState[BY] = value.name }
    fun setTopN(value: Int) { savedState[TOP_N] = value }
    fun setMeasure(value: StatsMeasure) { savedState[MEASURE] = value.name }
    fun setScale(value: TrendScale?) { savedState[SCALE] = value?.name ?: AUTO }

    companion object {
        val TOP_OPTIONS = listOf(5, 10, 15, 20)
        private const val DEFAULT_TOP = 10
        private const val BY = "by"
        private const val TOP_N = "topN"
        private const val MEASURE = "measure"
        private const val SCALE = "scale"
        private const val AUTO = "auto"
    }
}
