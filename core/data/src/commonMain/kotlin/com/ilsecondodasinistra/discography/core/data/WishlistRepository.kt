package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.data.backup.BackupWishlist
import com.ilsecondodasinistra.discography.core.database.CollectionDao
import com.ilsecondodasinistra.discography.core.database.WishlistDao
import com.ilsecondodasinistra.discography.core.database.WishlistEntity
import com.ilsecondodasinistra.discography.core.model.WishlistEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine

/**
 * Wish-listening: the releases the user wants to put on the turntable later. Per release (copies share the entry),
 * most recent first. Entries of releases that left the collection are not shown (and not counted).
 */
class WishlistRepository internal constructor(
    private val dao: WishlistDao,
    private val collection: CollectionDao,
) {
    /** The list, most recently added first. */
    fun observe(): Flow<List<WishlistEntry>> =
        combine(dao.observeAll(), collection.observeReleaseIds()) { entries, present ->
            val inCollection = present.toSet()
            entries.filter { it.releaseId in inCollection }.map { WishlistEntry(it.releaseId, it.addedAt) }
        }

    /** Adding a release already in the list keeps its date; [addedAt] restores the place of an entry removed by mistake. */
    suspend fun add(releaseId: Long, addedAt: Long = System.currentTimeMillis()) {
        dao.insert(WishlistEntity(releaseId, addedAt))
    }

    suspend fun remove(releaseId: Long) {
        dao.delete(releaseId)
    }

    private val _granted = MutableSharedFlow<String>(extraBufferCapacity = 8)

    /** Titles of the records that left the list because they were listened to (for the toast); nothing for plain removals. */
    val granted: SharedFlow<String> = _granted.asSharedFlow()

    /** The wish is granted: [title] was put on or marked as listened. Leaves the list and tells [granted] if it was there. */
    suspend fun grant(releaseId: Long, title: String) {
        if (dao.delete(releaseId) > 0) _granted.emit(title)
    }

    suspend fun clear() = dao.deleteAll()

    /** The whole list, for a `.discography` file. */
    suspend fun backup(): List<BackupWishlist> = dao.all().map { BackupWishlist(it.releaseId, it.addedAt) }

    /** "Unisci" keeps the date of the entries already there; "Sostituisci" swaps the whole list. */
    suspend fun restore(items: List<BackupWishlist>, replace: Boolean) {
        val entries = items.map { WishlistEntity(it.releaseId, it.addedAt) }
        if (replace) dao.replaceAll(entries) else dao.insertAll(entries)
    }
}
