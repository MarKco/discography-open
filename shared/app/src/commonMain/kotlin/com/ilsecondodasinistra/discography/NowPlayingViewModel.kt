package com.ilsecondodasinistra.discography

import com.ilsecondodasinistra.discography.core.model.NowPlaying
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.WishlistRepository
import com.ilsecondodasinistra.discography.core.data.listening.ListenWeight
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingController
import com.ilsecondodasinistra.discography.core.model.Listen
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingRefresher
import com.ilsecondodasinistra.discography.core.ui.NowPlayingActions
import com.ilsecondodasinistra.discography.core.ui.NowPlayingUi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** App-wide turntable state, exposed to every screen through `LocalNowPlaying`. */
class NowPlayingViewModel constructor(
    private val controller: NowPlayingController,
    private val notifier: NowPlayingRefresher?,
    private val repository: CollectionRepository,
    private val listening: ListeningRepository,
    private val preferences: UserPreferencesRepository,
    private val wishlist: WishlistRepository,
) : ViewModel(), NowPlayingActions {

    /** The track the user just said the record is at: the message with "Annulla" is up while it is set. */
    private val moved = MutableStateFlow<String?>(null)
    private var undoMove: NowPlaying? = null

    val ui: StateFlow<NowPlayingUi> = combine(controller.nowPlaying, preferences.preferences, moved) { playing, prefs, movedTo ->
        NowPlayingUi(
            playing, prefs.listeningNotification, prefs.spotifyButton, prefs.spotifyAutoPlay, prefs.statsTab, prefs.spendingTab, prefs.overviewTab,
            pathsTab = prefs.pathsTab, groupStats = prefs.groupStats, collapsedCards = prefs.collapsedCards, tabOrder = prefs.tabOrder, hideRipOffs = prefs.hideRipOffs, nowPlayingLogo = prefs.nowPlayingLogo, liveBadge = prefs.liveBadge, songRecognition = prefs.songRecognition, timingHints = prefs.timingHints, radarCards = prefs.radarCards, detailOrder = prefs.detailOrder,
            spendingKpis = prefs.spendingKpis, overviewKpis = prefs.overviewKpis, listeningKpis = prefs.listeningKpis, artistKpis = prefs.artistKpis,
            actions = this,
            movedTo = movedTo,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, NowPlayingUi(actions = this))

    init {
        // The notification and its refresh alarm don't survive an app update or a reboot.
        viewModelScope.launch { notifier?.refresh(controller.current()) }
        // Closes the session on time while the app is open (the alarm covers the background).
        viewModelScope.launch {
            controller.nowPlaying.collectLatest { playing ->
                if (playing == null) return@collectLatest
                delay((playing.endsAt - System.currentTimeMillis()).coerceAtLeast(0))
                controller.finishIfElapsed()
            }
        }
    }

    override fun play(recordKey: String) {
        viewModelScope.launch {
            repository.observeRecord(recordKey).first()?.let { controller.play(it) }
        }
    }

    override fun markListened(recordKey: String, half: Boolean) {
        viewModelScope.launch {
            repository.observeRecord(recordKey).first()?.let {
                listening.addManual(it, System.currentTimeMillis(), if (half) ListenWeight.HALF else ListenWeight.FULL)
                wishlist.grant(it.summary.releaseId, it.summary.title)
            }
        }
    }

    override fun stop() {
        viewModelScope.launch { controller.stop() }
    }

    override fun listens(releaseId: Long): Flow<List<Listen>> = listening.observeReleaseListens(releaseId)

    override fun update(listen: Listen) {
        viewModelScope.launch { listening.update(listen) }
    }

    override fun delete(listen: Listen) {
        viewModelScope.launch { listening.delete(listen.id) }
    }

    override fun restore(listen: Listen) {
        viewModelScope.launch { listening.restore(listen) }
    }

    override fun setCardCollapsed(id: String, collapsed: Boolean) {
        viewModelScope.launch { preferences.setCardCollapsed(id, collapsed) }
    }

    override fun setCardRadar(id: String, radar: Boolean) {
        viewModelScope.launch { preferences.setCardRadar(id, radar) }
    }

    override fun confirmChange() {
        viewModelScope.launch { controller.confirmChange() }
    }

    override fun startTrack(position: String, title: String) {
        viewModelScope.launch {
            controller.startTrack(position, title)?.let {
                undoMove = it
                moved.value = title
            }
        }
    }

    override fun undoTrackMove() {
        viewModelScope.launch {
            undoMove?.let { controller.restore(it) }
            undoMove = null
            moved.value = null
        }
    }

    override fun clearTrackMove() {
        moved.value = null
    }
}
