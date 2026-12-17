package com.ilsecondodasinistra.discography.core.data.paths

import com.ilsecondodasinistra.discography.core.data.backup.BackupPath
import com.ilsecondodasinistra.discography.core.database.ListeningPathDao
import com.ilsecondodasinistra.discography.core.database.ListeningPathEntity
import com.ilsecondodasinistra.discography.core.model.Mood
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.model.PathFilter
import com.ilsecondodasinistra.discography.core.model.PathScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** A saved listening path: the rules it was drawn with, the releases in order and how far the user got. */
data class StoredPath(
    /** Epoch millis; identifies the path across devices. */
    val createdAt: Long,
    val updatedAt: Long,
    val filter: PathFilter,
    val releaseIds: List<Long>,
    /** Index of the last stop put on the turntable, -1 = none yet. */
    val playedUpTo: Int,
    val active: Boolean,
    /** A "storia a bivi": the road is chosen one fork at a time, so [releaseIds] only holds what was chosen so far. */
    val branching: Boolean = false,
)

@Serializable
internal data class StoredFilter(
    val scope: String = PathScope.Any.name,
    val nationalities: List<String> = emptyList(),
    val genres: List<String> = emptyList(),
    val notListenedDays: Int? = null,
    val branching: Boolean = false,
    val moods: List<String> = emptyList(),
    val orbit: Int = PathFilter.ORBIT_FULL,
)

internal fun PathFilter.toStored() = StoredFilter(scope.name, nationalities.map { it.name }.sorted(), genres.sorted(), notListenedDays, moods = moods.map { it.name }.sorted(), orbit = orbit)

internal fun StoredFilter.toModel() = PathFilter(
    scope = PathScope.entries.firstOrNull { it.name == scope } ?: PathScope.Any,
    nationalities = nationalities.mapNotNull { n -> Nationality.entries.firstOrNull { it.name == n } }.toSet(),
    genres = genres.toSet(),
    notListenedDays = notListenedDays,
    moods = moods.mapNotNull { m -> Mood.entries.firstOrNull { it.name == m } }.toSet(),
    orbit = orbit,
)

/**
 * The listening paths: the one in progress and the history (the latest [HISTORY_LIMIT]). User data (added.db, in backups); a path stores
 * only release ids, so a reseed keeps it and the reasons of each jump are worked out again when it is shown.
 */
class PathRepository internal constructor(private val dao: ListeningPathDao) {
    private val json = Json { ignoreUnknownKeys = true }
    private val ids: KSerializer<List<Long>> = ListSerializer(Long.serializer())

    /** Every path, the most recently changed first. */
    fun observeAll(): Flow<List<StoredPath>> = dao.observeAll().map { rows -> rows.map { it.toModel() } }

    /** The path in progress, if any. */
    fun observeActive(): Flow<StoredPath?> = observeAll().map { paths -> paths.firstOrNull { it.active } }

    suspend fun active(): StoredPath? = dao.active()?.toModel()

    /** Saves [path] (a new one when its time is unknown) and makes it the path in progress. */
    suspend fun save(path: StoredPath) {
        dao.activate(path.toEntity())
        dao.trim(HISTORY_LIMIT)
    }

    /** Puts [createdAt] aside without deleting it: no path is in progress any more. */
    suspend fun deactivate() = dao.deactivateAll()

    suspend fun delete(createdAt: Long) = dao.deleteAt(createdAt)

    /** Marks stop [index] as put on the turntable. */
    suspend fun markPlayed(createdAt: Long, index: Int, now: Long) {
        val row = dao.at(createdAt) ?: return
        dao.upsert(row.copy(playedUpTo = maxOf(row.playedUpTo, index), updatedAt = now))
    }

    suspend fun backup(): List<BackupPath> = dao.all().map {
        BackupPath(it.createdAt, it.updatedAt, it.filterJson, it.releaseIdsOf(), it.playedUpTo, it.active)
    }

    /** "Unisci" keeps the most recently changed version of each path (an imported one never takes the place of the one in progress); "Sostituisci" applies the file. */
    suspend fun restore(items: List<BackupPath>, replace: Boolean) {
        if (replace) {
            dao.replaceAll(items.map { it.toEntity(it.active) })
            return
        }
        val hasActive = dao.active() != null
        items.forEach { item ->
            val current = dao.at(item.createdAt)
            if (current == null) dao.upsert(item.toEntity(item.active && !hasActive))
            else if (item.updatedAt > current.updatedAt) dao.upsert(current.copy(updatedAt = item.updatedAt, filterJson = item.filter, releaseIdsJson = json.encodeToString(ids, item.releaseIds), playedUpTo = item.playedUpTo))
        }
        dao.trim(HISTORY_LIMIT)
    }

    /** Folder sync: paths come as they are; the one in progress on this device stays so. */
    suspend fun applySync(items: List<BackupPath>) {
        items.forEach { item ->
            val current = dao.at(item.createdAt)
            dao.upsert(item.toEntity(current?.active ?: false).copy(id = current?.id ?: 0))
        }
    }

    suspend fun deleteSync(createdAts: List<Long>) = createdAts.forEach { dao.deleteAt(it) }

    private fun ListeningPathEntity.releaseIdsOf(): List<Long> = runCatching { json.decodeFromString(ids, releaseIdsJson) }.getOrDefault(emptyList())

    private fun BackupPath.toEntity(active: Boolean) = ListeningPathEntity(
        createdAt = createdAt, updatedAt = updatedAt, filterJson = filter,
        releaseIdsJson = json.encodeToString(ids, releaseIds), playedUpTo = playedUpTo, active = active,
    )

    private fun StoredPath.toEntity() = ListeningPathEntity(
        createdAt = createdAt,
        updatedAt = updatedAt,
        filterJson = json.encodeToString(StoredFilter.serializer(), filter.toStored().copy(branching = branching)),
        releaseIdsJson = json.encodeToString(ids, releaseIds),
        playedUpTo = playedUpTo,
        active = active,
    )

    private fun ListeningPathEntity.toModel() = StoredPath(
        createdAt = createdAt,
        updatedAt = updatedAt,
        filter = runCatching { json.decodeFromString(StoredFilter.serializer(), filterJson).toModel() }.getOrDefault(PathFilter()),
        releaseIds = runCatching { json.decodeFromString(ids, releaseIdsJson) }.getOrDefault(emptyList()),
        playedUpTo = playedUpTo,
        active = active,
        branching = runCatching { json.decodeFromString(StoredFilter.serializer(), filterJson).branching }.getOrDefault(false),
    )

    companion object {
        const val HISTORY_LIMIT = 30
    }
}
