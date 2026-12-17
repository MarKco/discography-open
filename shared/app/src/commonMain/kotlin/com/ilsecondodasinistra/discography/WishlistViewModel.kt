package com.ilsecondodasinistra.discography

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.WishlistRepository
import com.ilsecondodasinistra.discography.core.model.WishlistEntry
import com.ilsecondodasinistra.discography.core.ui.WishlistActions
import com.ilsecondodasinistra.discography.core.ui.WishlistUi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** App-wide Wish-listening list, exposed to every screen through `LocalWishlist`. */
class WishlistViewModel constructor(
    private val repository: WishlistRepository,
    preferences: UserPreferencesRepository,
) : ViewModel(), WishlistActions {

    val ui: StateFlow<WishlistUi> = combine(repository.observe(), preferences.preferences) { entries, prefs ->
        WishlistUi(enabled = prefs.wishlistEnabled, releaseIds = entries.mapTo(HashSet()) { it.releaseId }, actions = this)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, WishlistUi(actions = this))

    override fun add(releaseId: Long) {
        viewModelScope.launch { repository.add(releaseId) }
    }

    override fun remove(releaseId: Long) {
        viewModelScope.launch { repository.remove(releaseId) }
    }

    override fun restore(entries: List<WishlistEntry>) {
        viewModelScope.launch { entries.forEach { repository.add(it.releaseId, it.addedAt) } }
    }

    override fun clear() {
        viewModelScope.launch { repository.clear() }
    }
}
