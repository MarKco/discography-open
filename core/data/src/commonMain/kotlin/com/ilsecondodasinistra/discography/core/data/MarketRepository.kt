package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.MarketDto
import com.ilsecondodasinistra.discography.core.catalog.MarketParser
import com.ilsecondodasinistra.discography.core.data.backup.BackupMarket
import com.ilsecondodasinistra.discography.core.data.discogs.DiscogsApi
import com.ilsecondodasinistra.discography.core.data.discogs.DiscogsException
import com.ilsecondodasinistra.discography.core.database.CollectionDao
import com.ilsecondodasinistra.discography.core.database.MarketSnapshotDao
import com.ilsecondodasinistra.discography.core.database.MarketSnapshotEntity
import com.ilsecondodasinistra.discography.core.model.MarketSnapshot
import com.ilsecondodasinistra.discography.core.model.MediaCondition
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * What Discogs says the releases of the collection are worth, with the history of every refresh.
 * The catalog ships the first snapshot ([seedFrom]); [refresh] adds a new one from the Discogs API
 * (see `MarketPricesWorker`). Values are for the release: copies of it share them.
 */
class MarketRepository internal constructor(
    private val snapshots: MarketSnapshotDao,
    private val collection: CollectionDao,
    private val api: DiscogsApi,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val pricesSerializer = MapSerializer(String.serializer(), Int.serializer())

    /** False in a build without the Discogs token: prices can't be refreshed. */
    val available: Boolean get() = api.hasToken

    /** The newest snapshot of every release, by release id. */
    fun observeLatest(): Flow<Map<Long, MarketSnapshot>> =
        snapshots.observeLatest().map { rows -> rows.mapNotNull { it.toModel() }.associateBy { it.releaseId } }

    /** Every snapshot of every release (the price history), oldest first. */
    fun observeHistory(): Flow<Map<Long, List<MarketSnapshot>>> =
        snapshots.observeAll().map { rows -> rows.mapNotNull { it.toModel() }.groupBy { it.releaseId } }

    fun observeLatest(releaseId: Long): Flow<MarketSnapshot?> = snapshots.observeLatest(releaseId).map { it?.toModel() }

    /** Day of the newest snapshot, null before any. */
    fun observeLastUpdate(): Flow<LocalDate?> = snapshots.observeLastDate().map { it?.let(::dayOrNull) }

    /** The whole price history, for a `.discography` file. */
    suspend fun backup(): List<BackupMarket> = snapshots.all().map {
        BackupMarket(it.releaseId, it.takenAt, json.decodeFromString(pricesSerializer, it.pricesJson), it.lowestCents, it.forSale)
    }

    /** "Unisci" keeps the snapshot already stored for a release and day; "Sostituisci" replaces the whole history. */
    suspend fun restore(history: List<BackupMarket>, replace: Boolean): Int {
        val rows = history.map { MarketDto(it.releaseId, it.date, it.prices, it.lowestCents, it.forSale).toEntity() }
        if (replace) snapshots.replaceAll(rows) else snapshots.insertAllIgnoring(rows)
        return rows.size
    }

    /** Folder sync: the incoming snapshot of a release and day replaces the one stored (a refresh the same day can change it). */
    internal suspend fun applySync(items: List<BackupMarket>) {
        snapshots.upsertAll(items.map { MarketDto(it.releaseId, it.date, it.prices, it.lowestCents, it.forSale).toEntity() })
    }

    internal suspend fun deleteSync(ids: Collection<Pair<Long, String>>) = ids.forEach { (release, day) -> snapshots.delete(release, day) }

    /** Stores the snapshots shipped in the catalog; one already stored for that release and day stays. */
    internal suspend fun seedFrom(market: List<MarketDto>) {
        if (market.isNotEmpty()) snapshots.insertAllIgnoring(market.map { it.toEntity() })
    }

    /** Releases of the collection without a snapshot of [today]: what a refresh still has to do. */
    suspend fun pendingReleases(today: LocalDate): List<Long> {
        val done = snapshots.releasesOn(today.toString()).toSet()
        return collection.releaseIds().filter { it !in done }
    }

    /**
     * Asks Discogs what [releaseId] is worth today and stores it. The suggested prices come first; the
     * lowest price for sale is only asked when there are none. Nothing is stored for a release Discogs
     * can't price. Throws [DiscogsException] on network and rate limit problems.
     */
    suspend fun refresh(releaseId: Long, today: LocalDate): Boolean {
        val suggestions = optional("marketplace/price_suggestions/$releaseId")
        val stats = if (suggestions.isNullOrEmpty()) optional("marketplace/stats/$releaseId?curr_abbr=EUR") else null
        val dto = MarketParser.parse(releaseId, today, suggestions, stats) ?: return false
        snapshots.upsert(dto.toEntity())
        return true
    }

    private suspend fun optional(path: String): JsonObject? = try {
        api.getPath(path, throttled = true)
    } catch (e: DiscogsException) {
        if (e.reason == DiscogsException.Reason.NotFound) null else throw e
    }

    private fun MarketDto.toEntity() =
        MarketSnapshotEntity(releaseId, date, json.encodeToString(pricesSerializer, prices), lowestCents, forSale)

    /** Null for a day that can't be read (backups restored before they were checked, folder sync): skipped rather than failing every price. */
    private fun MarketSnapshotEntity.toModel(): MarketSnapshot? = MarketSnapshot(
        releaseId = releaseId,
        takenAt = dayOrNull(takenAt) ?: return null,
        prices = json.decodeFromString(pricesSerializer, pricesJson).mapNotNull { (code, cents) ->
            MediaCondition.fromCode(code)?.let { it to cents }
        }.toMap(),
        lowestCents = lowestCents,
        forSale = forSale,
    )

    private fun dayOrNull(text: String): LocalDate? = runCatching { LocalDate.parse(text) }.getOrNull()
}
