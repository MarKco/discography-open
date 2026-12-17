package com.ilsecondodasinistra.discography.core.data.paths

import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.data.moods.MoodManager
import com.ilsecondodasinistra.discography.core.model.PathData
import com.ilsecondodasinistra.discography.core.model.PathEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Builds the [PathEngine] from the collection as it is now. The heavy part (credits, songs) is read once and kept while the number of
 * releases stays the same; what was listened to is refreshed at each call, since the filter "not listened lately" depends on it.
 */
class PathService internal constructor(
    private val collection: CollectionRepository,
    private val listening: ListeningRepository,
    private val moodManager: MoodManager,
) {
    private val lock = Mutex()
    private var cached: Pair<Set<Long>, PathData>? = null

    suspend fun engine(): PathEngine = lock.withLock {
        withContext(Dispatchers.Default) {
            val releases = collection.observeReleaseIds().first()
            val data = cached?.takeIf { it.first == releases }?.second ?: load().also { cached = releases to it }
            val last = HashMap<Long, Long>()
            listening.observeListens().first().forEach { if (it.startedAt > (last[it.releaseId] ?: 0L)) last[it.releaseId] = it.startedAt }
            data.lastListened = last
            data.moods = moodManager.current()
            PathEngine(data)
        }
    }

    private suspend fun load(): PathData {
        val records = collection.observeSummaries().first()
        val links = collection.separationLinks()
        val songs = collection.pathSongs()
        val countries = collection.observeReleaseCountries().first()
        return PathData(records, links, songs, countries)
    }
}
