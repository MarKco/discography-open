package com.ilsecondodasinistra.discography.feature.paths

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.paths.PathRepository
import com.ilsecondodasinistra.discography.core.data.paths.PathService
import com.ilsecondodasinistra.discography.core.data.paths.StoredPath
import com.ilsecondodasinistra.discography.core.model.PathEngine
import com.ilsecondodasinistra.discography.core.model.PathFilter
import com.ilsecondodasinistra.discography.core.model.PathRadar
import com.ilsecondodasinistra.discography.core.model.RadarLink
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RadarUiState(
    val loading: Boolean = true,
    /** The records the radar has been centered on, the first one the record it was opened from; the last one is the center now. */
    val trail: List<Long> = emptyList(),
    val radar: PathRadar? = null,
    val records: Map<Long, RecordSummary> = emptyMap(),
    /** The orbit of the slider, in thousandths. */
    val orbit: Int = PathFilter.ORBIT_FULL,
    val selected: Long? = null,
    /** How the selected record is linked to the center. */
    val link: RadarLink? = null,
    /** How near the selected record is, as a share of the nearest one (0..1). */
    val closeness: Double = 0.0,
)

/** The radar of a record full screen: explore the neighbours, recenter on one, keep the trail, start a path or save the trail as one. */
class RadarViewModel(
    private val release: Long,
    private val service: PathService,
    private val repository: PathRepository,
    private val collection: CollectionRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow(RadarUiState(orbit = savedState[ORBIT] ?: PathFilter.ORBIT_FULL))
    val uiState: StateFlow<RadarUiState> = _state.asStateFlow()
    private var engine: PathEngine? = null

    init {
        viewModelScope.launch {
            engine = service.engine()
            val records = collection.observeSummaries().first().groupBy { it.releaseId }.mapValues { it.value.first() }
            val trail = savedState.get<LongArray>(TRAIL)?.toList()?.filter { it in records }?.takeIf { it.isNotEmpty() } ?: listOf(release)
            _state.update { it.copy(records = records, trail = trail) }
            refresh(selected = savedState[SELECTED])
        }
    }

    private fun refresh(selected: Long? = null) {
        val e = engine ?: return
        val state = _state.value
        val center = state.trail.lastOrNull() ?: return
        val radar = e.radar(center, PathFilter(orbit = state.orbit), System.currentTimeMillis())
        val ship = selected?.let { id -> radar.ships.firstOrNull { it.releaseId == id } }
        savedState[TRAIL] = state.trail.toLongArray()
        savedState[SELECTED] = ship?.releaseId
        _state.value = state.copy(
            loading = false, radar = radar, selected = ship?.releaseId,
            link = ship?.let { e.link(center, it.releaseId) }, closeness = ship?.let { radar.relative(it) } ?: 0.0,
        )
    }

    /** A tap on a record: what links it to the center (a tap on the same one, or on nothing, clears it). */
    fun select(id: Long?) = refresh(selected = id?.takeIf { it != _state.value.selected })

    /** The record becomes the center; going back to one already on the trail drops what came after it. */
    fun recenter(id: Long) {
        _state.update { s ->
            val at = s.trail.indexOf(id)
            s.copy(trail = if (at >= 0) s.trail.take(at + 1) else s.trail + id)
        }
        refresh()
    }

    /** A record of the trail becomes the center again. */
    fun goTo(index: Int) {
        val id = _state.value.trail.getOrNull(index) ?: return
        recenter(id)
    }

    /** The slider while it moves; the radar is cheap to work out, so it follows live. */
    fun setOrbit(orbit: Int) {
        savedState[ORBIT] = orbit
        _state.update { it.copy(orbit = orbit) }
        refresh(selected = _state.value.selected)
    }

    /** Saves the trail as a listening path (the records in the order they were visited) and says its id. */
    fun saveTrail(onSaved: (createdAt: Long) -> Unit) {
        val ids = _state.value.trail
        if (ids.size < 2) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repository.save(StoredPath(now, now, PathFilter(), ids, -1, active = true))
            onSaved(now)
        }
    }

    private companion object {
        const val TRAIL = "trail"
        const val SELECTED = "selected"
        const val ORBIT = "orbit"
    }
}
