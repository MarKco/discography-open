package com.ilsecondodasinistra.discography.feature.random

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.model.Record
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RandomUiState(
    val record: Record? = null,
    /** 1-based position in the current shuffle: no repeats until every record was shown. */
    val position: Int = 0,
    val total: Int = 0,
    /** +1 when moving forward, -1 when going back: drives the slide direction. */
    val direction: Int = 1,
)

/**
 * "Shuffle bag": the collection is shuffled once and walked in order, so a record never
 * shows up again before all the others did. Swiping back goes through the history.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RandomViewModel constructor(
    private val repository: CollectionRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val bag = MutableStateFlow<List<String>>(savedStateHandle[BAG] ?: emptyList())
    private val index = MutableStateFlow(savedStateHandle[INDEX] ?: 0)
    private var direction = 1

    val uiState: StateFlow<RandomUiState> = combine(bag, index) { keys, i -> keys to i }
        .flatMapLatest { (keys, i) ->
            val key = keys.getOrNull(i) ?: return@flatMapLatest kotlinx.coroutines.flow.emptyFlow()
            repository.observeRecord(key)
                // Removed after the bag was made: take it out, the next one moves into its place.
                .onEach { if (it == null) drop(key) }
                .filterNotNull()
                .map { RandomUiState(it, i + 1, keys.size, direction) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RandomUiState())

    init {
        if (bag.value.isEmpty()) viewModelScope.launch { reshuffle() }
    }

    fun next() {
        direction = 1
        if (index.value + 1 < bag.value.size) {
            setIndex(index.value + 1)
        } else {
            viewModelScope.launch { reshuffle(avoid = bag.value.getOrNull(index.value)) }
        }
    }

    fun previous() {
        if (index.value == 0) return
        direction = -1
        setIndex(index.value - 1)
    }

    private suspend fun reshuffle(avoid: String? = null) {
        val keys = repository.recordKeys().shuffled().let { shuffled ->
            // Never show the same record twice in a row across two bags.
            if (shuffled.size > 1 && shuffled.first() == avoid) shuffled.drop(1) + shuffled.first() else shuffled
        }
        savedStateHandle[BAG] = ArrayList(keys)
        bag.value = keys
        setIndex(0)
    }

    private fun drop(key: String) {
        val keys = bag.value - key
        if (keys.size == bag.value.size) return
        if (index.value >= keys.size) {
            viewModelScope.launch { reshuffle() }
            return
        }
        savedStateHandle[BAG] = ArrayList(keys)
        bag.value = keys
    }

    private fun setIndex(value: Int) {
        savedStateHandle[INDEX] = value
        index.value = value
    }

    private companion object {
        const val BAG = "bag"
        const val INDEX = "index"
    }
}
