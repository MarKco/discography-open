package com.ilsecondodasinistra.discography.feature.separation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.SeparationGraph
import com.ilsecondodasinistra.discography.core.model.SeparationLink
import com.ilsecondodasinistra.discography.core.model.SeparationPerson
import com.ilsecondodasinistra.discography.core.model.SeparationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** What the two chosen people give: nothing yet, no chain, or the shortest one. */
sealed interface SeparationOutcome {
    data object Incomplete : SeparationOutcome
    data object NotConnected : SeparationOutcome
    data class Found(val result: SeparationResult) : SeparationOutcome
}

data class SeparationUiState(
    val loading: Boolean = true,
    val from: SeparationPerson? = null,
    val to: SeparationPerson? = null,
    val onlyMusicians: Boolean = false,
    val outcome: SeparationOutcome = SeparationOutcome.Incomplete,
    /** One copy of each release, to show covers and titles. */
    val records: Map<Long, RecordSummary> = emptyMap(),
)

class SeparationViewModel constructor(
    initialFrom: Long,
    private val repository: CollectionRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val fromId = savedState.getStateFlow(FROM, initialFrom)
    private val toId = savedState.getStateFlow(TO, NONE)
    private val onlyMusicians = savedState.getStateFlow(ONLY_MUSICIANS, false)

    private val links: kotlinx.coroutines.flow.Flow<List<SeparationLink>> = flow { emit(repository.separationLinks()) }

    /** Rebuilt when the filter changes (it decides which credits count); null while the links load. */
    private val graph: StateFlow<SeparationGraph?> = combine(links, onlyMusicians) { all, musicians -> SeparationGraph(all, musicians) }
        .flowOn(Dispatchers.Default)
        .map<SeparationGraph, SeparationGraph?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val records = repository.observeSummaries()
        .map { all -> all.groupBy { it.releaseId }.mapValues { it.value.first() } }
        .flowOn(Dispatchers.Default)

    val uiState: StateFlow<SeparationUiState> = combine(graph, fromId, toId, onlyMusicians, records) { graph, from, to, musicians, records ->
        if (graph == null) return@combine SeparationUiState(onlyMusicians = musicians)
        val a = graph.person(from)
        val b = graph.person(to)
        val outcome = when {
            a == null || b == null -> SeparationOutcome.Incomplete
            else -> graph.find(a.id, b.id)?.let { SeparationOutcome.Found(it) } ?: SeparationOutcome.NotConnected
        }
        SeparationUiState(loading = false, from = a, to = b, onlyMusicians = musicians, outcome = outcome, records = records)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SeparationUiState())

    /** Suggestions for what is being typed; empty while the graph loads. */
    fun suggest(query: String): List<SeparationPerson> = graph.value?.suggest(query).orEmpty()

    fun selectFrom(person: SeparationPerson?) { savedState[FROM] = person?.id ?: NONE }

    fun selectTo(person: SeparationPerson?) { savedState[TO] = person?.id ?: NONE }

    fun swap() {
        val a = fromId.value
        savedState[FROM] = toId.value
        savedState[TO] = a
    }

    fun setOnlyMusicians(value: Boolean) { savedState[ONLY_MUSICIANS] = value }

    private companion object {
        const val FROM = "from"
        const val TO = "to"
        const val ONLY_MUSICIANS = "onlyMusicians"
        const val NONE = NO_PERSON
    }
}
