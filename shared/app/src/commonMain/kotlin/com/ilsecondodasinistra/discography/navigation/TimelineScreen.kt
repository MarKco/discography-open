package com.ilsecondodasinistra.discography.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.ilsecondodasinistra.discography.TimelineViewModel
import com.ilsecondodasinistra.discography.core.model.TimelineSources
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.TimelineCollectionChips
import com.ilsecondodasinistra.discography.core.ui.TimelineFullScreen
import com.ilsecondodasinistra.discography.core.ui.TimelineKind
import com.ilsecondodasinistra.discography.core.ui.TimelineKindChips
import com.ilsecondodasinistra.discography.core.ui.TimelineKindFilter
import com.ilsecondodasinistra.discography.core.ui.TimelineStyle
import com.ilsecondodasinistra.discography.core.ui.rememberTimelineChoice
import kotlinx.serialization.Serializable
import java.time.LocalDate

/** A page's timeline full screen (landscape on a phone, except Ascolti): [kind] is a `TimelineKind`. */
@Serializable
data class TimelineKey(val kind: String) : NavKey

@Composable
internal fun TimelineScreen(key: TimelineKey, viewModel: TimelineViewModel, onBack: () -> Unit, onRecordClick: (String) -> Unit) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val loaded = data
    if (loaded == null) {
        Box(Modifier.fillMaxSize())
        return
    }
    when (key.kind) {
        TimelineKind.Spending -> {
            val (filter, setFilter) = rememberTimelineChoice("spending.timeline", TimelineKindFilter.entries) { it.name }
            val events = remember(loaded, filter) { loaded.purchases.events.filter { filter.keeps(it.item) } }
            val undated = remember(loaded, filter) { loaded.purchases.undated.filter(filter::keeps) }
            TimelineFullScreen(TimelineStyle.Purchases, events, onBack, onRecordClick, undated, controls = { TimelineKindChips(filter, setFilter) })
        }
        TimelineKind.Listening -> {
            val playing = LocalNowPlaying.current.nowPlaying
            val events = remember(loaded, playing?.instanceKey) { TimelineSources.withPlaying(loaded.listens, playing, LocalDate.now()) }
            TimelineFullScreen(TimelineStyle.Listens, events, onBack, onRecordClick)
        }
        else -> {
            val (released, setReleased) = rememberTimelineChoice("timeline", listOf(false, true)) { if (it) "released" else "added" }
            TimelineFullScreen(
                if (released) TimelineStyle.Released else TimelineStyle.Added,
                if (released) loaded.released else loaded.added,
                onBack, onRecordClick,
                controls = { TimelineCollectionChips(released, setReleased) },
            )
        }
    }
}
