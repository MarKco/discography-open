package com.ilsecondodasinistra.discography.feature.paths

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.paths.PathRepository
import com.ilsecondodasinistra.discography.core.data.paths.PathService
import com.ilsecondodasinistra.discography.core.data.paths.StoredPath
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.data.moods.MoodManager
import com.ilsecondodasinistra.discography.core.model.Mood
import com.ilsecondodasinistra.discography.core.model.MoodTiming
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A saved path with the records it holds that are still in the collection. */
data class SavedPath(val path: StoredPath, val records: List<RecordSummary>)

data class PathsHomeState(val loading: Boolean = true, val active: SavedPath? = null, val history: List<SavedPath> = emptyList())

/** The "Percorsi" page of Ascolti: the path in progress and the ones before. */
class PathsHomeViewModel(
    private val repository: PathRepository,
    collection: CollectionRepository,
    service: PathService,
    moods: MoodManager,
    listening: ListeningRepository,
) : ViewModel() {
    init {
        // The collection is read while the page is looked at, so "Nuovo percorso" finds it ready.
        viewModelScope.launch { service.engine() }
    }

    val uiState: StateFlow<PathsHomeState> = combine(repository.observeAll(), collection.observeSummaries()) { paths, summaries ->
        val byRelease = summaries.groupBy { it.releaseId }.mapValues { it.value.first() }
        val saved = paths.map { p -> SavedPath(p, p.releaseIds.mapNotNull { byRelease[it] }) }.filter { it.records.isNotEmpty() }
        PathsHomeState(false, saved.firstOrNull { it.path.active }, saved.filterNot { it.path.active })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PathsHomeState())

    /** The mood that fits this moment: what the hour usually asks for, corrected by what is listened to at this hour. */
    val suggestion: StateFlow<Mood?> = combine(moods.moods, listening.observeListens()) { byRelease, listens ->
        if (byRelease.isEmpty()) null else MoodTiming.rank(listens, byRelease, System.currentTimeMillis()).firstOrNull { m -> byRelease.values.count { m in it } >= MIN_RECORDS }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The genres and styles with most records: "a path inside…" starts from one of them. */
    val genres: StateFlow<List<String>> = collection.observeSummaries().map { summaries ->
        summaries.groupBy { it.releaseId }.values.map { it.first() }
            .flatMap { it.genres + it.styles }.groupingBy { it }.eachCount().entries
            .filter { it.value >= MIN_RECORDS }.sortedByDescending { it.value }.take(MAX_GENRES).map { it.key }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The moods with enough records to build a path inside them. */
    val moodOptions: StateFlow<List<Mood>> = moods.moods.map { byRelease ->
        Mood.entries.filter { m -> byRelease.values.count { m in it } >= MIN_RECORDS }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private companion object {
        const val MAX_GENRES = 16
        /** A mood is proposed only when the collection has enough records of it to build a path. */
        const val MIN_RECORDS = 12
    }

    fun delete(path: StoredPath) {
        viewModelScope.launch { repository.delete(path.createdAt) }
    }

    /** Deletes every past path; the one in progress stays. */
    fun clearHistory() {
        val past = uiState.value.history.map { it.path.createdAt }
        viewModelScope.launch { past.forEach { repository.delete(it) } }
    }
}
