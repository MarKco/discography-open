package com.ilsecondodasinistra.discography

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.LiveOverrideRepository
import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.ui.LiveActions
import com.ilsecondodasinistra.discography.core.ui.LiveUi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** App-wide corrections to "live", exposed to every screen through `LocalLive`. */
class LiveViewModel constructor(private val repository: LiveOverrideRepository) : ViewModel(), LiveActions {

    val ui: StateFlow<LiveUi> = repository.observe().map { LiveUi(it, this) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, LiveUi(actions = this))

    override fun set(releaseId: Long, state: LiveState?) {
        viewModelScope.launch { repository.set(releaseId, state) }
    }
}
