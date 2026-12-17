package com.ilsecondodasinistra.discography.core.data.sync

import com.ilsecondodasinistra.discography.core.data.AppDataStores
import com.ilsecondodasinistra.discography.core.data.PeriodicSync
import com.ilsecondodasinistra.discography.core.database.UserDataChanges
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * When the folder sync runs: a few seconds after something changed here (if the user wants it), when the app opens (at most once per the
 * chosen interval), in the background every so often, and by hand. The databases are only *watched* ([UserDataChanges] says which table was
 * written): reading them is the engine's job, and only for the lists that changed.
 */
class SyncController internal constructor(
    private val stores: AppDataStores,
    private val periodic: PeriodicSync,
    private val manager: SyncManager,
    private val settings: SyncSettingsRepository,
    private val changes: UserDataChanges,
) {
    private lateinit var scope: CoroutineScope

    /** Starts watching; called once by the application. */
    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope) {
        this.scope = scope
        val kinds = merge(
            changes.tables().map { tables -> tables.mapNotNull(TABLE_KINDS::get).toSet() },
            stores.settings.data.drop(1).map { setOf(SyncKinds.SETTING) },
        )
        scope.launch {
            kinds
                .filter { it.isNotEmpty() }
                // Remembered at once (what was edited and since when), the round itself waits for the changes to settle.
                .onEach { if (settings.current().enabled) settings.markDirty(it, System.currentTimeMillis()) }
                .debounce(AFTER_CHANGE_DELAY_MILLIS)
                .collect {
                    val config = settings.current()
                    if (config.ready && config.afterChange) manager.sync(SyncTrigger.AfterChange)
                }
        }
        // The background job follows the settings (on/off and interval).
        scope.launch {
            settings.config.map { it.ready to it.periodicMs }.distinctUntilChanged().collect { (ready, interval) ->
                periodic.keepScheduled(ready, interval)
            }
        }
    }

    /**
     * A round right now ("Sincronizza ora", or just after the sync was set up). It runs in the application's scope: leaving the screen
     * that asked doesn't cut it halfway.
     */
    fun syncNow(): Deferred<SyncResult> = scope.async { manager.syncNow() }

    /** The app came to the foreground. */
    fun onAppOpened() {
        scope.launch {
            // Let the screen draw first.
            delay(OPEN_DELAY_MILLIS)
            val config = settings.current()
            if (!config.ready || !config.onOpen) return@launch
            if (System.currentTimeMillis() - settings.lastAttempt() >= config.openIntervalMs) manager.sync(SyncTrigger.Open)
        }
    }

    private companion object {
        const val AFTER_CHANGE_DELAY_MILLIS = 5_000L
        const val OPEN_DELAY_MILLIS = 1_500L
        val TABLE_KINDS = mapOf(
            "live_overrides" to SyncKinds.LIVE,
            "mood_overrides" to SyncKinds.MOOD,
            "listens" to SyncKinds.LISTEN,
            "added_records" to SyncKinds.ADDED,
            "deleted_records" to SyncKinds.REMOVED,
            "purchases" to SyncKinds.PURCHASE,
            "shops" to SyncKinds.PURCHASE,
            "market_snapshots" to SyncKinds.MARKET,
            "wishlist" to SyncKinds.WISHLIST,
            "quiz_answers" to SyncKinds.QUIZ,
            "listening_paths" to SyncKinds.PATH,
        )
    }
}
