package com.ilsecondodasinistra.discography.feature.paths

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.paths.PathRepository
import com.ilsecondodasinistra.discography.core.data.paths.PathService
import com.ilsecondodasinistra.discography.core.data.paths.StoredPath
import com.ilsecondodasinistra.discography.core.model.Mood
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.model.PathEngine
import com.ilsecondodasinistra.discography.core.model.PathFilter
import com.ilsecondodasinistra.discography.core.model.PathRadar
import com.ilsecondodasinistra.discography.core.model.PathReason
import com.ilsecondodasinistra.discography.core.model.PathScope
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/** One stop of the path with what joins it to the stop before (empty for the first one). */
data class PathStop(val record: RecordSummary, val reasons: List<PathReason>)

data class PathUiState(
    val loading: Boolean = true,
    val filter: PathFilter = PathFilter(),
    val stops: List<PathStop> = emptyList(),
    /** Index of the last stop put on the turntable, -1 = none. */
    val playedUpTo: Int = -1,
    /** Genres and styles of the collection, most frequent first. */
    val genres: List<String> = emptyList(),
    /** The path is saved (it was started, or opened from the history). */
    val saved: Boolean = false,
    /** The last "Cambia" found nothing else to go to. */
    val noAlternative: Boolean = false,
    /** Nothing in the collection passes the rules. */
    val empty: Boolean = false,
    /** A "storia a bivi": [stops] are the choices made, [options] the (up to two) ways to go on. */
    val branching: Boolean = false,
    val options: List<PathStop> = emptyList(),
    /** The radar around the first stop (null while there is none). */
    val radar: PathRadar? = null,
    /** Orbit shown by the slider while it is dragged, in thousandths (the path is redrawn when it is released). */
    val orbitPreview: Int = PathFilter.ORBIT_FULL,
    /** Records of the radar by release id, for the titles and covers. */
    val radarRecords: Map<Long, RecordSummary> = emptyMap(),
)

/**
 * A listening path being set up or followed: the rules, the stops with the reason of each jump, "Cambia" on any stop. Starts from
 * [startRelease] (a record already chosen, e.g. from the detail), resumes the saved path [resume], or picks a record at random.
 */
class PathViewModel(
    private val startRelease: Long,
    private val resume: Long,
    /** Genres or styles a new path stays inside, joined with "|" ("" = any). */
    private val genre: String,
    /** Moods a new path stays inside, [Mood] names joined with "," ("" = none). */
    private val moodNames: String,
    /** The orbit a new path stays in, in thousandths ([PathFilter.ORBIT_FULL] = no limit). */
    private val startOrbit: Int,
    private val service: PathService,
    private val repository: PathRepository,
    private val collection: CollectionRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow(PathUiState())
    val uiState: StateFlow<PathUiState> = _state.asStateFlow()

    private var engine: PathEngine? = null
    private var ids: List<Long> = emptyList()
    private var records: Map<Long, RecordSummary> = emptyMap()
    private var createdAt: Long = savedState[CREATED] ?: 0L
    private var branching: Boolean = savedState[BRANCHING] ?: (resume == NEW_BRANCHING)
    private val tried = HashMap<Int, Set<Long>>()

    /** Records already shown at the fork on screen, so "Cambia" brings others. */
    private var offered: Set<Long> = emptySet()
    private val random = Random.Default

    init {
        viewModelScope.launch {
            val e = service.engine()
            engine = e
            records = collection.observeSummaries().first().groupBy { it.releaseId }.mapValues { it.value.first() }
            val genres = records.values.flatMap { it.genres + it.styles }.groupingBy { it }.eachCount().entries
                .sortedByDescending { it.value }.map { it.key }
            val stored = (if (createdAt != 0L) createdAt else resume).takeIf { it > 0L }
                ?.let { id -> repository.observeAll().first().firstOrNull { it.createdAt == id } }
            if (stored != null) {
                createdAt = stored.createdAt
                branching = stored.branching
                ids = stored.releaseIds.filter { it in records }
                publish(stored.filter, stored.playedUpTo, genres, saved = true)
            } else {
                val filter = PathFilter(
                    moods = setOfNotNull(moodOf(resume)) + moodNames.split(',').mapNotNull { n -> Mood.entries.firstOrNull { it.name == n } },
                    genres = genre.split('|').filter { it.isNotBlank() }.toSet(),
                    orbit = startOrbit,
                )
                val first = startRelease.takeIf { it != NONE && it in records } ?: e.start(filter, random, now())
                ids = if (first == null) emptyList() else if (branching) listOf(first) else e.extend(listOf(first), PREVIEW, filter, random, now())
                publish(filter, -1, genres, saved = false)
            }
        }
    }

    private fun now() = System.currentTimeMillis()

    private fun publish(filter: PathFilter, playedUpTo: Int, genres: List<String> = _state.value.genres, saved: Boolean = _state.value.saved, noAlternative: Boolean = false) {
        val e = engine ?: return
        val stops = ids.mapIndexedNotNull { i, id ->
            val record = records[id] ?: return@mapIndexedNotNull null
            PathStop(record, if (i == 0) emptyList() else e.explain(ids[i - 1], id, filter.scope))
        }
        val options = if (branching && ids.isNotEmpty()) {
            e.options(ids, filter, random, now(), skip = offered).map { PathStop(records.getValue(it.releaseId), it.reasons) }
        } else emptyList()
        val radar = ids.firstOrNull()?.let { e.radar(it, filter, now()) }
        _state.value = PathUiState(
            false, filter, stops, playedUpTo, genres, saved, noAlternative, empty = stops.isEmpty(), branching = branching, options = options,
            radar = radar, orbitPreview = filter.orbit, radarRecords = records,
        )
        if (saved) persist(filter, playedUpTo)
    }

    private fun persist(filter: PathFilter, playedUpTo: Int) {
        val at = now()
        if (createdAt == 0L) createdAt = at
        savedState[CREATED] = createdAt
        val path = StoredPath(createdAt, at, filter, ids, playedUpTo, active = true, branching = branching)
        viewModelScope.launch { repository.save(path) }
    }

    /** Draws the rest again after the stops already played (everything when none was). */
    private fun redraw(filter: PathFilter) {
        val e = engine ?: return
        val played = _state.value.playedUpTo
        tried.clear()
        val kept = ids.take(played + 1)
        // A story already walked keeps its road: the new rules only shape the forks still to come.
        if (branching && ids.size > 1) return publish(filter, played)
        ids = when {
            branching -> {
                val first = ids.firstOrNull()?.takeIf { id -> e.accepted(filter, now()).any { it.releaseId == id } } ?: e.start(filter, random, now())
                listOfNotNull(first)
            }
            kept.isNotEmpty() -> e.extend(kept, PREVIEW + 1 - kept.size, filter, random, now())
            else -> {
                val first = ids.firstOrNull()?.takeIf { id -> e.accepted(filter, now()).any { it.releaseId == id } } ?: e.start(filter, random, now())
                if (first == null) emptyList() else e.extend(listOf(first), PREVIEW, filter, random, now())
            }
        }
        publish(filter, played)
    }

    /** The slider while it is dragged: only the radar follows, the path stays. */
    fun previewOrbit(orbit: Int) {
        val e = engine ?: return
        val first = ids.firstOrNull() ?: return
        val filter = _state.value.filter.copy(orbit = orbit)
        _state.update { it.copy(radar = e.radar(first, filter, now()), orbitPreview = orbit) }
    }

    /** The slider is released: the path is drawn again inside the orbit. */
    fun setOrbit(orbit: Int) = redraw(_state.value.filter.copy(orbit = orbit))

    fun setScope(scope: PathScope) = redraw(_state.value.filter.copy(scope = scope))

    fun toggleNationality(nationality: Nationality) {
        val current = _state.value.filter.nationalities
        redraw(_state.value.filter.copy(nationalities = if (nationality in current) current - nationality else current + nationality))
    }

    fun toggleMood(mood: Mood) {
        val current = _state.value.filter.moods
        redraw(_state.value.filter.copy(moods = if (mood in current) current - mood else current + mood))
    }

    fun toggleGenre(genre: String) {
        val current = _state.value.filter.genres
        redraw(_state.value.filter.copy(genres = if (genre in current) current - genre else current + genre))
    }

    /** null = any; 0 = only never listened to. */
    fun setRecent(days: Int?) = redraw(_state.value.filter.copy(notListenedDays = days))

    /** A different record to start from, then a new path. */
    fun newStart() {
        if (_state.value.playedUpTo >= 0) return
        val e = engine ?: return
        val filter = _state.value.filter
        val first = e.start(filter, random, now(), avoid = ids.take(1).toSet())
        ids = if (first == null) emptyList() else if (branching) listOf(first) else e.extend(listOf(first), PREVIEW, filter, random, now())
        tried.clear()
        offered = emptySet()
        publish(filter, -1)
    }

    /** Percorso (ten stops drawn ahead, "Cambia") or storia a bivi (two ways at each step); only before anything is saved. */
    fun setBranching(value: Boolean) {
        if (_state.value.saved || value == branching) return
        branching = value
        savedState[BRANCHING] = value
        val e = engine ?: return
        val filter = _state.value.filter
        val first = ids.firstOrNull()
        ids = when {
            first == null -> emptyList()
            value -> listOf(first)
            else -> e.extend(listOf(first), PREVIEW, filter, random, now())
        }
        tried.clear()
        publish(filter, -1)
    }

    /** "Cambia" at a fork: two other ways, different from the ones just shown (when there are no others, the same ones stay). */
    fun reroll() {
        val shown = _state.value.options.map { it.record.releaseId }
        val before = offered
        offered = offered + shown
        publish(_state.value.filter, _state.value.playedUpTo)
        if (_state.value.options.isEmpty()) {
            offered = before
            publish(_state.value.filter, _state.value.playedUpTo, noAlternative = true)
        }
    }

    /** Takes the way [index] of the fork: the road goes on from that record, and the fork after it is drawn. */
    fun choose(index: Int) {
        val option = _state.value.options.getOrNull(index) ?: return
        ids = ids + option.record.releaseId
        offered = emptySet()
        publish(_state.value.filter, _state.value.playedUpTo, saved = true)
    }

    /** "Cambia" on stop [index]: another record in its place and a new path from there on. */
    fun change(index: Int) {
        val e = engine ?: return
        val filter = _state.value.filter
        if (index <= _state.value.playedUpTo) return
        val already = (tried[index] ?: emptySet()) + ids[index]
        val changed = e.change(ids, index, filter, random, now(), tried = already, keep = ids.size - 1 - index)
        if (changed == null) {
            _state.update { it.copy(noAlternative = true) }
            return
        }
        tried[index] = already
        ids = changed
        publish(filter, _state.value.playedUpTo)
    }

    /** Ten more stops at the end. */
    fun extend() {
        val e = engine ?: return
        val filter = _state.value.filter
        ids = e.extend(ids, PREVIEW, filter, random, now())
        publish(filter, _state.value.playedUpTo)
    }

    /** Saves the path and keeps it in progress. */
    fun start() {
        publish(_state.value.filter, _state.value.playedUpTo, saved = true)
    }

    /** Stop [index] has been put on the turntable. */
    fun played(index: Int) {
        val played = maxOf(_state.value.playedUpTo, index)
        publish(_state.value.filter, played, saved = true)
    }

    fun clearNotice() = _state.update { it.copy(noAlternative = false) }

    companion object {
        const val NONE = -1L

        /** `resume` of a new "storia a bivi" (a saved path is identified by its time, always positive). */
        const val NEW_BRANCHING = -2L

        /** `resume` of a new path that starts filtered on [mood] (the mood is in the number, so no screen has to carry it). */
        fun newWithMood(mood: Mood): Long = -10L - mood.ordinal

        private fun moodOf(resume: Long): Mood? = if (resume <= -10L) Mood.entries.getOrNull((-10L - resume).toInt()) else null
        private const val CREATED = "createdAt"
        private const val BRANCHING = "branching"

        /** How many jumps are drawn at a time. */
        const val PREVIEW = 10
    }
}
