package com.ilsecondodasinistra.discography.feature.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.CoverToneRepository
import com.ilsecondodasinistra.discography.core.model.CoverTone
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class WallUiState(
    val loading: Boolean = true,
    val records: List<RecordSummary> = emptyList(),
    val tones: Map<String, CoverTone> = emptyMap(),
    /** Covers still to be measured: the wall is hung when there are none left. */
    val untoned: List<String> = emptyList(),
)

/** [keys]: the records on the wall, empty = all of them. */
internal class WallViewModel(keys: List<String>, collection: CollectionRepository, private val coverTones: CoverToneRepository) : ViewModel() {
    private val wanted = keys.toHashSet()

    val uiState: StateFlow<WallUiState> = combine(collection.observeSummaries(), coverTones.tones) { all, tones ->
        val records = if (wanted.isEmpty()) all else all.filter { it.key in wanted }
        WallUiState(false, records, tones, records.untoned(tones))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WallUiState())

    fun onTonesMeasured(tones: Map<String, CoverTone>) {
        viewModelScope.launch { coverTones.add(tones) }
    }
}
