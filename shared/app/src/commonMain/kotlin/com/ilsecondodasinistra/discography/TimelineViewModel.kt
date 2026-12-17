package com.ilsecondodasinistra.discography

import com.ilsecondodasinistra.discography.core.model.lastfmActive
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmStats
import com.ilsecondodasinistra.discography.core.model.LastfmFusion
import com.ilsecondodasinistra.discography.core.model.StreamFusion
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.model.ListeningHistory
import com.ilsecondodasinistra.discography.core.model.TimelineEvent
import com.ilsecondodasinistra.discography.core.model.TimelineSources
import com.ilsecondodasinistra.discography.core.ui.TimelineKind
import com.ilsecondodasinistra.discography.core.model.StreamingCards
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.ZoneId

/** What the full screen timeline of one page shows; only the lists of that page are filled. */
class TimelineData(
    val added: List<TimelineEvent> = emptyList(),
    val released: List<TimelineEvent> = emptyList(),
    val purchases: TimelineSources.Purchases = TimelineSources.Purchases(emptyList(), emptyList()),
    val listens: List<TimelineEvent> = emptyList(),
)

/** Reads, for one [kind] of [TimelineKind], the same events the page's card is built from. */
class TimelineViewModel(
    kind: String,
    collection: CollectionRepository,
    purchases: PurchaseRepository,
    listening: ListeningRepository,
    preferences: UserPreferencesRepository,
    lastfm: LastfmStats,
) : ViewModel() {
    private val source: Flow<TimelineData> = when (kind) {
        TimelineKind.Spending -> combine(collection.observeSummaries(), purchases.observeAll()) { records, byKey ->
            TimelineData(purchases = TimelineSources.purchases(records, byKey))
        }
        // The same events as the card of Ascolti: with the Last.fm switch on, what was heard in streaming is on the timeline too.
        TimelineKind.Listening -> combine(
            listening.observeListens(),
            collection.observeSummaries(),
            // The card of Ascolti can leave the streaming out (its mark): the full screen follows it.
            lastfm.whileEnabled(preferences.preferences.map { it.lastfmActive && StreamingCards.enabledFor("timeline", it.lastfmInStats, it.radarCards) }),
        ) { listens, records, streaming ->
            val stream = streaming?.let { LastfmFusion.build(it, records, emptyMap()) } ?: StreamFusion.Empty
            TimelineData(listens = TimelineSources.listens(ListeningHistory.entries(listens + stream.listens, records + stream.streamOnly), ZoneId.systemDefault()))
        }
        else -> collection.observeSummaries().map { records -> TimelineData(added = TimelineSources.added(records), released = TimelineSources.released(records)) }
    }

    /** Null until the first read. */
    val data: StateFlow<TimelineData?> = source.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
