package com.ilsecondodasinistra.discography.feature.listeningstats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmStats
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.model.MediaCondition
import com.ilsecondodasinistra.discography.core.model.SpendingItem
import com.ilsecondodasinistra.discography.core.model.StorySlide
import com.ilsecondodasinistra.discography.core.model.VinylStory
import com.ilsecondodasinistra.discography.core.model.StorySpan
import com.ilsecondodasinistra.discography.core.model.lastfmActive
import com.ilsecondodasinistra.discography.core.model.valueFor
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/** [slides] is null while the story is being put together, empty when nothing was listened to in that time. */
data class VinylStoryUiState(val span: StorySpan, val slides: List<StorySlide>? = null)

/** The story is read once: its screens must not change under the user's eyes while it plays. */
class VinylStoryViewModel(
    encoded: String,
    collection: CollectionRepository,
    listening: ListeningRepository,
    purchases: PurchaseRepository,
    market: MarketRepository,
    preferences: UserPreferencesRepository,
    lastfmStats: LastfmStats,
) : ViewModel() {
    private val span = StorySpan.decode(encoded) ?: StorySpan.Everything
    private val state = MutableStateFlow(VinylStoryUiState(span))
    val uiState: StateFlow<VinylStoryUiState> = state

    init {
        viewModelScope.launch(Dispatchers.Default) {
            val prefs = preferences.preferences.first()
            val records = collection.observeSummaries().first()
            // Who hides "Schei" doesn't want to read about money here either.
            val items = if (!prefs.spendingTab && !prefs.groupStats) emptyList() else {
                val bought = purchases.observeAll().first()
                val values = market.observeLatest().first()
                records.map { SpendingItem(it, bought[it.key], values[it.releaseId]?.valueFor(MediaCondition.fromDiscogs(it.mediaCondition))) }
            }
            // Usually in memory already; the first time it takes a few seconds, and the story waits for it rather than losing a screen.
            val streaming = if (prefs.lastfmActive && prefs.lastfmInStats) lastfmStats.whileEnabled(flowOf(true)).filterNotNull().first() else null
            val slides = VinylStory.build(
                span, listening.observeListens().first(), records, collection.mainArtistsByRecord(), items, streaming, ZoneId.systemDefault(), LocalDate.now(),
            )
            state.value = VinylStoryUiState(span, slides)
        }
    }
}
