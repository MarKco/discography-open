package com.ilsecondodasinistra.discography.core.data.moods

import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.discogs.MusicBrainzApi
import com.ilsecondodasinistra.discography.core.database.AlbumMoodEntity
import com.ilsecondodasinistra.discography.core.database.MoodDao
import com.ilsecondodasinistra.discography.core.database.MoodOverrideDao
import com.ilsecondodasinistra.discography.core.database.MoodOverrideEntity
import com.ilsecondodasinistra.discography.core.data.backup.BackupMoodOverride
import com.ilsecondodasinistra.discography.core.model.Mood
import com.ilsecondodasinistra.discography.core.model.MoodTag
import com.ilsecondodasinistra.discography.core.model.MoodTags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** What the settings row shows: how many releases MusicBrainz was asked about, how many have a mood, and whether a run is going on. */
data class MoodStatus(val total: Int = 0, val done: Int = 0, val withMood: Int = 0, val running: Boolean = false, val unreachable: Boolean = false)

/** How a run ended: everything asked, or MusicBrainz did not answer (the next run goes on from there). */
enum class MoodOutcome { Done, Unreachable }

@Serializable
internal data class StoredTag(val n: String, val c: Int)

/**
 * The mood of each release (Calm, Party, Melancholy, Energetic). Two sources: the genres and styles Discogs gives (already in the catalog, so every record has an
 * answer at once, offline) and the community tags of MusicBrainz's release group of the master (asked in the background, one request a second, resumable: a row per release
 * asked). The rows keep the tags, so a better word table works again without asking. Moods are by release (copies share them) and, being a cache, are neither in
 * backups nor in the sync.
 */
class MoodManager internal constructor(
    private val dao: MoodDao,
    private val overrides: MoodOverrideDao,
    private val collection: CollectionRepository,
    private val musicBrainz: MusicBrainzApi,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json = Json { ignoreUnknownKeys = true }
    private val tagList = ListSerializer(StoredTag.serializer())
    private var job: Job? = null
    private val running = MutableStateFlow(false)
    private val unreachable = MutableStateFlow(false)
    private val runLock = Mutex()

    /** Release id → its moods, strongest first; releases without any are not in it. */
    val moods: StateFlow<Map<Long, List<Mood>>> = combine(collection.observeSummaries(), dao.observeAll(), overrides.observeAll()) { summaries, rows, set -> classify(summaries, rows, set) }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val status: StateFlow<MoodStatus> = combine(
        collection.observeSummaries(), dao.observeAll(), moods, running, unreachable,
    ) { summaries, rows, moods, running, unreachable ->
        MoodStatus(summaries.distinctBy { it.releaseId }.size, rows.size, moods.size, running, unreachable)
    }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.WhileSubscribed(5_000), MoodStatus())

    /** The moods as they are now, worked out at once (the [moods] flow starts empty until someone listens). */
    suspend fun current(): Map<Long, List<Mood>> = classify(collection.observeSummaries().first(), dao.all(), overrides.all())

    private fun classify(summaries: List<com.ilsecondodasinistra.discography.core.model.RecordSummary>, rows: List<AlbumMoodEntity>, set: List<MoodOverrideEntity>): Map<Long, List<Mood>> {
        val fromBrainz = rows.associate { it.releaseId to decode(it.tagsJson) }
        val byHand = set.associate { it.releaseId to MoodTags.decode(it.moods) }
        return summaries.distinctBy { it.releaseId }.mapNotNull { record ->
            byHand[record.releaseId]?.let { chosen -> return@mapNotNull chosen.takeIf { it.isNotEmpty() }?.let { record.releaseId to it } }
            val tags = MoodTags.discogsTags(record.genres, record.styles) + fromBrainz[record.releaseId].orEmpty()
            MoodTags.classify(tags).takeIf { it.isNotEmpty() }?.let { record.releaseId to it }
        }.toMap()
    }

    /** Asks MusicBrainz about the releases not asked yet (desktop and tests: a plain coroutine); a run already going on is left alone. */
    fun start() {
        if (job?.isActive == true) return
        job = scope.launch { refresh() }
    }

    /** Quietly asks about the releases still missing a while after the app opened (resumable, nothing else waits for it). */
    fun startLater(delayMs: Long = START_DELAY_MS) {
        scope.launch {
            delay(delayMs)
            start()
        }
    }

    fun stop() {
        job?.cancel()
    }

    /** How many releases still have to be asked about. */
    suspend fun pending(): Int {
        val known = dao.all().mapTo(HashSet()) { it.releaseId }
        return collection.observeSummaries().first().distinctBy { it.releaseId }.count { it.releaseId !in known }
    }

    /**
     * Asks MusicBrainz about every release not asked yet, one after the other, and goes over the collection once more at the end (a record added meanwhile is caught).
     * One run at a time: a second call waits for the first and then finds nothing to do. Cancelling it keeps what was stored.
     */
    suspend fun refresh(): MoodOutcome = runLock.withLock {
        running.value = true
        unreachable.value = false
        try {
            while (true) {
                val known = dao.all().mapTo(HashSet()) { it.releaseId }
                val todo = collection.observeSummaries().first().distinctBy { it.releaseId }.filter { it.releaseId !in known }
                if (todo.isEmpty()) break
                for (record in todo) {
                    val masterId = collection.observeRecord(record.key).first()?.masterId
                    val tags = if (masterId == null || masterId <= 0) {
                        emptyList()
                    } else when (val answer = lookUp(masterId)) {
                        MusicBrainzApi.TagsLookup.Unreachable -> {
                            unreachable.value = true
                            return@withLock MoodOutcome.Unreachable
                        }
                        is MusicBrainzApi.TagsLookup.Found -> answer.tags.orEmpty()
                    }
                    // A tag's votes are small numbers (1..10); Discogs' own tags weigh 40 and 100, so they are scaled to be heard.
                    val scaled = tags.filter { it.count > 0 }.groupBy { it.name.lowercase() }.map { (_, same) -> same.maxBy { it.count } }.sortedByDescending { it.count }.take(MAX_TAGS).map { StoredTag(it.name, (it.count * VOTE_SCALE).coerceIn(VOTE_SCALE, 100)) }
                    dao.upsert(AlbumMoodEntity(record.releaseId, json.encodeToString(tagList, scaled), MoodTags.encode(MoodTags.classify(scaled.map { MoodTag(it.n, it.c) })), System.currentTimeMillis()))
                }
            }
            MoodOutcome.Done
        } finally {
            running.value = false
        }
    }

    /** MusicBrainz is slow and sometimes says "later" (503/429): a few tries a few seconds apart before giving up. */
    private suspend fun lookUp(masterId: Long): MusicBrainzApi.TagsLookup {
        var answer: MusicBrainzApi.TagsLookup = MusicBrainzApi.TagsLookup.Unreachable
        repeat(TRIES) { attempt ->
            answer = musicBrainz.releaseGroupTags(masterId)
            if (answer !is MusicBrainzApi.TagsLookup.Unreachable) return answer
            if (attempt < TRIES - 1) delay(RETRY_DELAY_MS * (attempt + 1))
        }
        return answer
    }

    private fun decode(text: String): List<MoodTag> =
        runCatching { json.decodeFromString(tagList, text) }.getOrNull().orEmpty().map { MoodTag(it.n, it.c) }

    /** The releases whose moods a person set by hand. */
    val corrected: kotlinx.coroutines.flow.Flow<Set<Long>> = overrides.observeAll().map { rows -> rows.mapTo(HashSet()) { it.releaseId } }

    /** The moods of a release as the automatic sources give them (what "Automatico" goes back to). */
    suspend fun automatic(releaseId: Long): List<Mood> {
        val record = collection.observeSummaries().first().firstOrNull { it.releaseId == releaseId } ?: return emptyList()
        val tags = MoodTags.discogsTags(record.genres, record.styles) + dao.all().firstOrNull { it.releaseId == releaseId }?.let { decode(it.tagsJson) }.orEmpty()
        return MoodTags.classify(tags)
    }

    /** [moods] = what the person chose (empty = no mood on purpose); null = automatic again. */
    suspend fun setMoods(releaseId: Long, moods: List<Mood>?) {
        if (moods == null) overrides.delete(releaseId) else overrides.upsert(MoodOverrideEntity(releaseId, MoodTags.encode(moods), System.currentTimeMillis()))
    }

    suspend fun backup(): List<BackupMoodOverride> = overrides.all().map { BackupMoodOverride(it.releaseId, it.moods, it.updatedAt) }

    /** "Unisci" keeps the most recently edited choice of each release; "Sostituisci" swaps the whole list. */
    suspend fun restore(items: List<BackupMoodOverride>, replace: Boolean) {
        if (replace) overrides.deleteAll()
        val current = if (replace) emptyMap() else overrides.all().associateBy { it.releaseId }
        overrides.upsertAll(items.filter { (current[it.releaseId]?.updatedAt ?: Long.MIN_VALUE) < it.updatedAt }.map { MoodOverrideEntity(it.releaseId, it.moods, it.updatedAt) })
    }

    /** Forgets what MusicBrainz said (it is asked again); Discogs' moods stay. */
    suspend fun clear() {
        job?.cancel()
        dao.clear()
        running.value = false
    }

    private companion object {
        const val START_DELAY_MS = 60_000L
        const val TRIES = 4
        const val RETRY_DELAY_MS = 5_000L
        const val MAX_TAGS = 20
        const val VOTE_SCALE = 20
    }
}
