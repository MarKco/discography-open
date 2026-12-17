package com.ilsecondodasinistra.discography.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.AddedRecordsRepository
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingController
import com.ilsecondodasinistra.discography.core.model.Record
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data object NotFound : DetailUiState
    data class Success(val record: Record) : DetailUiState
}

class DetailViewModel constructor(
    private val recordKey: String,
    repository: CollectionRepository,
    private val added: AddedRecordsRepository,
    private val nowPlaying: NowPlayingController,
) : ViewModel() {

    val uiState: StateFlow<DetailUiState> = repository.observeRecord(recordKey)
        .map { record -> record?.let(DetailUiState::Success) ?: DetailUiState.NotFound }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState.Loading)

    /** True for a record added from the app: removing it also deletes its images, the catalog ones stay in the APK. */
    val addedByUser: StateFlow<Boolean> = added.observeKeys()
        .map { recordKey in it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun remove() {
        viewModelScope.launch {
            // On the turntable: count what was listened so far before the record disappears.
            if (nowPlaying.current()?.instanceKey == recordKey) nowPlaying.stop()
            added.remove(recordKey)
        }
    }
}
