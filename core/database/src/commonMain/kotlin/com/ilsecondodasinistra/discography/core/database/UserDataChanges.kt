package com.ilsecondodasinistra.discography.core.database

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.merge

/**
 * Tells when the user data (listens, added records, purchases, price history, Wish-listening, quiz) is written, without reading it:
 * the folder sync uses it to know which lists to look at. `sync_state`, the sync's own cache, is deliberately not watched.
 */
class UserDataChanges(
    private val userCatalog: UserCatalogDatabase,
    private val listening: ListeningDatabase,
) {
    /** The names of the tables written since the previous emission (nothing is emitted at the start). */
    fun tables(): Flow<Set<String>> = merge(
        userCatalog.invalidationTracker.createFlow(
            "added_records", "deleted_records", "purchases", "shops", "market_snapshots", "wishlist", "live_overrides", "mood_overrides", "quiz_answers", "listening_paths",
            emitInitialState = false,
        ),
        listening.invalidationTracker.createFlow("listens", emitInitialState = false),
    )
}
