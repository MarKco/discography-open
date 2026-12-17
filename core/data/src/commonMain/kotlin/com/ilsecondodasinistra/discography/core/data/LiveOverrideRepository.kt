package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.data.backup.BackupLiveOverride
import com.ilsecondodasinistra.discography.core.database.LiveOverrideDao
import com.ilsecondodasinistra.discography.core.database.LiveOverrideEntity
import com.ilsecondodasinistra.discography.core.model.LiveState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * A person's corrections to "live" (None / Partial / Live), per release (copies share it). They win over what the catalog and MusicBrainz say;
 * "automatic" = no correction. [CollectionRepository] applies them to every record it hands out.
 */
class LiveOverrideRepository internal constructor(private val dao: LiveOverrideDao) {
    /** The corrections by release. */
    fun observe(): Flow<Map<Long, LiveState>> = dao.observeAll().map { rows -> rows.associate { it.releaseId to LiveState.of(it.state) } }

    /** [state] null = automatic again (the correction is removed). */
    suspend fun set(releaseId: Long, state: LiveState?) {
        if (state == null) dao.delete(releaseId) else dao.upsert(LiveOverrideEntity(releaseId, state.name, System.currentTimeMillis()))
    }

    /** All the corrections, for a `.discography` file. */
    suspend fun backup(): List<BackupLiveOverride> = dao.all().map { BackupLiveOverride(it.releaseId, it.state, it.updatedAt) }

    /** "Unisci" keeps the most recently edited correction of each release; "Sostituisci" swaps the whole list. */
    suspend fun restore(items: List<BackupLiveOverride>, replace: Boolean) {
        if (replace) dao.deleteAll()
        val current = if (replace) emptyMap() else dao.all().associateBy { it.releaseId }
        dao.upsertAll(items.filter { (current[it.releaseId]?.updatedAt ?: Long.MIN_VALUE) < it.updatedAt }.map { LiveOverrideEntity(it.releaseId, it.state, it.updatedAt) })
    }
}
