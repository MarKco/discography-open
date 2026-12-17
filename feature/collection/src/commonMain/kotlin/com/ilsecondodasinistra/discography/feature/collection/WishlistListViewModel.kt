package com.ilsecondodasinistra.discography.feature.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.WishlistRepository
import com.ilsecondodasinistra.discography.core.model.ArtistCredit
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.WishlistView
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A release on the Wish-listening list: [record] is its first copy in the collection, [addedAt] epoch millis. */
data class WishlistItem(val record: RecordSummary, val addedAt: Long)

data class WishlistUiState(
    val loading: Boolean = true,
    /** Most recently added first. */
    val items: List<WishlistItem> = emptyList(),
    val view: WishlistView = WishlistView.List,
    val crateHaptics: Boolean = true,
)

class WishlistListViewModel constructor(
    wishlist: WishlistRepository,
    private val repository: CollectionRepository,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<WishlistUiState> = combine(
        wishlist.observe(),
        repository.observeSummaries(),
        preferences.preferences,
    ) { entries, summaries, prefs ->
        val firstCopy = HashMap<Long, RecordSummary>()
        summaries.forEach { firstCopy.putIfAbsent(it.releaseId, it) }
        WishlistUiState(
            loading = false,
            items = entries.mapNotNull { entry -> firstCopy[entry.releaseId]?.let { WishlistItem(it, entry.addedAt) } },
            view = prefs.wishlistView,
            crateHaptics = prefs.crateHaptics,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WishlistUiState())

    fun setView(view: WishlistView) {
        viewModelScope.launch { preferences.setWishlistView(view) }
    }

    /** The credited artists of a record (the Crate view opens their page). */
    suspend fun mainArtistsOf(key: String): List<ArtistCredit> = repository.observeRecord(key).first()?.artists.orEmpty()
}
