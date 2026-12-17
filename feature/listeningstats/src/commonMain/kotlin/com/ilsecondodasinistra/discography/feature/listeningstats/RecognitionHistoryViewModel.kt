package com.ilsecondodasinistra.discography.feature.listeningstats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.recognition.RecognitionEntry
import com.ilsecondodasinistra.discography.core.data.recognition.RecognitionHistory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The recognitions of this device ("Riconosci il disco"), newest first. */
class RecognitionHistoryViewModel(private val history: RecognitionHistory) : ViewModel() {
    val entries: StateFlow<List<RecognitionEntry>?> = history.entries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun remove(entry: RecognitionEntry) {
        viewModelScope.launch { history.remove(entry.at) }
    }

    fun clear() {
        viewModelScope.launch { history.clear() }
    }
}
