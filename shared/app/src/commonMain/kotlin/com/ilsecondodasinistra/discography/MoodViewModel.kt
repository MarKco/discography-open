package com.ilsecondodasinistra.discography

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.moods.MoodManager
import com.ilsecondodasinistra.discography.core.model.Mood
import com.ilsecondodasinistra.discography.core.ui.MoodActions
import com.ilsecondodasinistra.discography.core.ui.MoodUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** App-wide moods of the records, exposed to every screen through `LocalMoods`. */
class MoodViewModel constructor(private val manager: MoodManager, collection: CollectionRepository) : ViewModel(), MoodActions {

    val ui: StateFlow<MoodUi> = combine(manager.moods, manager.corrected, collection.observeSummaries()) { moods, corrected, summaries ->
        val byRelease = summaries.distinctBy { it.releaseId }.associateBy { it.releaseId }
        val records = Mood.entries.associateWith { mood ->
            moods.filterValues { mood in it }.keys.mapNotNull { byRelease[it] }.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
        }
        MoodUi(moods, corrected, records, this)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MoodUi(actions = this))

    override fun set(releaseId: Long, moods: List<Mood>?) {
        viewModelScope.launch { manager.setMoods(releaseId, moods) }
    }
}
