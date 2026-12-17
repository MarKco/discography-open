package com.ilsecondodasinistra.discography.core.data

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.CollectionId
import com.ilsecondodasinistra.discography.core.catalog.ArtistDto
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.database.AddedRecordDao
import com.ilsecondodasinistra.discography.core.database.CollectionDao
import com.ilsecondodasinistra.discography.core.database.DeletedRecordDao
import com.ilsecondodasinistra.discography.core.database.DeletedRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Copies the catalog bundled in the APK assets into Room, once per catalog version:
 * after the first launch the app only reads the database.
 */
class CatalogSeeder internal constructor(
    private val stores: AppDataStores,
    private val assets: CatalogAssets,
    private val dao: CollectionDao,
    private val added: AddedRecordDao,
    private val deleted: DeletedRecordDao,
    private val purchases: PurchaseRepository,
    private val market: MarketRepository,
) {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    /** Returns true when the database was (re)built from a new catalog. */
    suspend fun ensureSeeded(): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val seeded = stores.state.data.first()[SEEDED_CATALOG]
            val version = runCatching { assets.version() }.getOrNull()
            if (version != null && version == seeded && dao.recordCount() > 0) {
                // Seeded by a version that didn't know whose collection this is: the catalog is read once to find out.
                if (stores.state.data.first()[COLLECTION_ID] == null) rememberCollection(loadBundle())
                return@withContext false
            }
            val bundle = loadBundle()
            if (seeded == bundle.generatedAt && dao.recordCount() > 0) {
                rememberCollection(bundle)
                return@withContext false
            }
            seed(bundle)
            stores.state.edit {
                it[SEEDED_CATALOG] = bundle.generatedAt
                CollectionId.of(bundle.records)?.let { id -> it[COLLECTION_ID] = id }
            }
            true
        }
    }

    /** Rebuilds the database now (after the removed records changed), whatever the catalog version. */
    suspend fun reseed() = mutex.withLock {
        withContext(Dispatchers.IO) { seed(loadBundle()) }
    }

    private suspend fun rememberCollection(bundle: CatalogBundle) {
        CollectionId.of(bundle.records)?.let { id -> stores.state.edit { it[COLLECTION_ID] = id } }
    }

    private suspend fun loadBundle(): CatalogBundle = json.decodeFromString(assets.catalogJson())

    private suspend fun seed(bundle: CatalogBundle) {
        // Releases added from the app survive reseeds: the user database is their source of truth.
        val catalogKeys = bundle.records.mapTo(HashSet()) { it.instanceKey }
        val (owned, userAdded) = added.all().partition { it.key in catalogKeys }
        // The new catalog now has this release under the same key: it owns it, so it must not stay
        // "removable" (the delete button would hit the catalog record).
        owned.forEach { added.delete(it.key) }
        val visible = withoutDeleted(bundle.records, deleted.all())
        val rows = CatalogRows.build(
            records = visible + userAdded.map { json.decodeFromString<RecordDto>(it.recordJson) },
            artistDetails = bundle.artists + userAdded.flatMap { json.decodeFromString<List<ArtistDto>>(it.artistsJson) },
            json = json,
        )
        dao.replaceAll(rows.records, rows.artists, rows.links)
        purchases.seedFrom(visible, owned.mapTo(HashSet()) { it.key })
        market.seedFrom(bundle.market)
    }

    internal companion object {
        private val SEEDED_CATALOG = stringPreferencesKey("seeded_catalog")

        /** [CollectionId] of the catalog in use: the folder sync refuses the files of any other collection. */
        val COLLECTION_ID = stringPreferencesKey("collection_id")
    }
}
