package com.ilsecondodasinistra.discography.feature.paths

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * A listening path: [startRelease] = record to start from (-1 = a random one), [resume] = the saved path to reopen (its time, -1 = a new one), [genre] = genres or styles the new path stays inside (joined with "|", "" = any), [moods] = [com.ilsecondodasinistra.discography.core.model.Mood] names joined with ",".
 */
@Serializable
data class PathKey(val startRelease: Long = PathViewModel.NONE, val resume: Long = PathViewModel.NONE, val genre: String = "", val moods: String = "", val showFilters: Boolean = false, val orbit: Int = com.ilsecondodasinistra.discography.core.model.PathFilter.ORBIT_FULL) : NavKey

/** The radar of a record full screen. */
@Serializable
data class RadarKey(val release: Long) : NavKey

fun EntryProviderScope<NavKey>.pathEntry(onBack: () -> Unit, onRecordClick: (String) -> Unit) {
    entry<PathKey> { key ->
        PathScreen(koinViewModel<PathViewModel>(parameters = { parametersOf(key.startRelease, key.resume, key.genre, key.moods, key.orbit) }), onBack, onRecordClick, key.showFilters)
    }
}

/** [onStartPath] starts a path from the record at the center inside the orbit being looked at; [onOpenPath] opens a saved path by its time. */
fun EntryProviderScope<NavKey>.radarEntry(onBack: () -> Unit, onRecordClick: (String) -> Unit, onStartPath: (release: Long, orbit: Int) -> Unit, onOpenPath: (Long) -> Unit) {
    entry<RadarKey> { key ->
        RadarScreen(koinViewModel<RadarViewModel>(parameters = { parametersOf(key.release) }), onBack, onRecordClick, onStartPath, onOpenPath)
    }
}
