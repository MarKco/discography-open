package com.ilsecondodasinistra.discography.feature.listeningstats

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.model.HistoryDay
import com.ilsecondodasinistra.discography.core.model.HistoryPeriod
import com.ilsecondodasinistra.discography.core.model.HistoryWeight
import com.ilsecondodasinistra.discography.core.model.ListeningHistory
import com.ilsecondodasinistra.discography.core.model.totalWeight
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

data class HistoryUiState(
    val loading: Boolean = true,
    val period: HistoryPeriod = HistoryPeriod.All,
    val weight: HistoryWeight = HistoryWeight.All,
    val query: String = "",
    /** Years with listens, newest first (the chip of each). */
    val years: List<Int> = emptyList(),
    val days: List<HistoryDay> = emptyList(),
    /** Listens shown / listens in the whole log, and the sum of the weights of the first. */
    val shown: Int = 0,
    val total: Int = 0,
    val shownWeight: Float = 0f,
    val today: LocalDate = LocalDate.now(),
)

/** "Cronologia ascolti": the whole listening log, newest first. Period, weight and search live in the [SavedStateHandle]. */
class ListeningHistoryViewModel constructor(
    initialPeriod: String?,
    collection: CollectionRepository,
    listening: ListeningRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val period = savedState.getStateFlow(PERIOD, initialPeriod ?: HistoryPeriod.All.encode())
    private val weight = savedState.getStateFlow(WEIGHT, HistoryWeight.All.name)
    private val query = savedState.getStateFlow(QUERY, "")

    /** The search text as it was left (the field keeps its own copy while typing). */
    val savedQuery: String get() = savedState[QUERY] ?: ""

    private val entries = combine(listening.observeListens(), collection.observeSummaries(), ListeningHistory::entries)
        .flowOn(Dispatchers.Default)

    val uiState: StateFlow<HistoryUiState> = combine(entries, period, weight, query) { entries, periodText, weightName, text ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val period = HistoryPeriod.decode(periodText)
        val weight = HistoryWeight.entries.firstOrNull { it.name == weightName } ?: HistoryWeight.All
        val shown = ListeningHistory.filter(entries, period, weight, text, zone, today)
        HistoryUiState(
            loading = false,
            period = period,
            weight = weight,
            query = text.trim(),
            // The chosen year stays a chip even if its last listen was deleted meanwhile.
            years = (ListeningHistory.years(entries, zone) + listOfNotNull((period as? HistoryPeriod.Year)?.year)).distinct().sortedDescending(),
            days = ListeningHistory.days(shown, zone),
            shown = shown.size,
            total = entries.size,
            shownWeight = shown.map { it.listen }.totalWeight(),
            today = today,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun setPeriod(value: HistoryPeriod) { savedState[PERIOD] = value.encode() }
    fun setWeight(value: HistoryWeight) { savedState[WEIGHT] = value.name }
    fun setQuery(value: String) { savedState[QUERY] = value }

    private companion object {
        const val PERIOD = "period"
        const val WEIGHT = "weight"
        const val QUERY = "query"
    }
}
