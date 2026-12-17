package com.ilsecondodasinistra.discography.core.data.lastfm

import com.ilsecondodasinistra.discography.core.data.BackgroundWork
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.model.StreamingCards
import com.ilsecondodasinistra.discography.core.model.lastfmActive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Keeps the Last.fm history fresh by itself: while the user is set and the statistics include Last.fm, a quiet update is scheduled (see [BackgroundWork.keepLastfmScheduled])
 * and one is run when the app starts or the switch is turned on, if the last one is more than an hour old. It never starts the first download: that is the user's to ask.
 */
class LastfmAutoUpdate(
    private val prefs: UserPreferencesRepository,
    private val manager: LastfmManager,
    private val background: BackgroundWork,
) {
    private var watching: Job? = null
    private var warming: Job? = null

    fun start(scope: CoroutineScope) {
        watching?.cancel()
        watching = scope.launch {
            // The switch of Ascolti, or at least one card that counts Last.fm on its own while the switch is off.
            prefs.preferences.map { it.lastfmActive && (it.lastfmInStats || StreamingCards.anyOn(it.radarCards)) }.distinctUntilChanged().collect { enabled ->
                background.keepLastfmScheduled(enabled)
                val ready = enabled && manager.isReady()
                if (ready) {
                    warming?.cancel()
                    warming = scope.launch { manager.warmUp() }
                }
                if (ready && manager.isStale(FRESH_FOR_MS)) background.enqueueLastfm(manual = false)
            }
        }
    }

    /** Stops watching and computing (the desktop does this before it closes the databases: SQLite there is native code and must not be read while it closes). */
    suspend fun stop() {
        watching?.cancelAndJoin()
        warming?.cancelAndJoin()
    }

    private companion object {
        const val FRESH_FOR_MS = 60 * 60_000L
    }
}
