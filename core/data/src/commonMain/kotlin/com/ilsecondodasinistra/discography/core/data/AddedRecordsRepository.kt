package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.ArtistDto
import com.ilsecondodasinistra.discography.core.catalog.CreditMerge
import com.ilsecondodasinistra.discography.core.catalog.MainReleaseCredits
import com.ilsecondodasinistra.discography.core.catalog.MbFind
import com.ilsecondodasinistra.discography.core.catalog.LiveDetector
import com.ilsecondodasinistra.discography.core.catalog.OriginalRelease
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.withOrigin
import com.ilsecondodasinistra.discography.core.data.discogs.AddedImageStore
import com.ilsecondodasinistra.discography.core.data.discogs.DiscogsRef
import com.ilsecondodasinistra.discography.core.data.discogs.MainReleaseData
import com.ilsecondodasinistra.discography.core.data.discogs.MusicBrainzApi
import com.ilsecondodasinistra.discography.core.data.discogs.ReleaseFetcher
import com.ilsecondodasinistra.discography.core.data.backup.BackupAdded
import com.ilsecondodasinistra.discography.core.data.backup.BackupDeleted
import com.ilsecondodasinistra.discography.core.database.AddedRecordDao
import com.ilsecondodasinistra.discography.core.database.AddedRecordEntity
import com.ilsecondodasinistra.discography.core.database.CollectionDao
import com.ilsecondodasinistra.discography.core.database.DeletedRecordDao
import com.ilsecondodasinistra.discography.core.database.DeletedRecordEntity
import com.ilsecondodasinistra.discography.core.database.WishlistDao
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Releases added from the app. They are stored in the user database (kept across catalog
 * reseeds, see [CatalogSeeder]) and copied into the catalog database so that lists, artist
 * pages, stats and widgets see them like any other record. Records of the bundled catalog can be
 * removed too: the user database remembers them ([DeletedRecordEntity]) and the seeder skips them.
 */
class AddedRecordsRepository internal constructor(
    private val added: AddedRecordDao,
    private val deleted: DeletedRecordDao,
    private val dao: CollectionDao,
    private val wishlist: WishlistDao,
    private val seeder: CatalogSeeder,
    private val images: AddedImageStore,
    private val fetcher: ReleaseFetcher,
    private val musicBrainz: MusicBrainzApi,
) {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Background jobs (dates, artists, restored images) read a row of `added.db`, wait for the network and write it back.
     * They run at the same time (separate works): each one re-reads the row under this lock right before writing and
     * changes only its own fields, so none can undo what another just stored.
     */
    private val rowLock = Mutex()

    /** Keys of the records added from the app (the others come from the bundled catalog). */
    fun observeKeys(): Flow<Set<String>> = added.observeKeys().map { it.toSet() }

    /** Added records waiting for their images (imported from a backup). */
    fun observePendingImages(): Flow<Int> = added.observePendingCount()

    suspend fun pendingImages(): Int = added.pendingCount()

    /** Main artists of the added records MusicBrainz was never asked about (nationality, type and years are missing). */
    fun observeArtistsToLookUp(): Flow<Int> = dao.observeArtistsToLookUp()

    suspend fun artistsToLookUp(): Int = dao.artistsToLookUp().size

    /**
     * Asks MusicBrainz about the artists of the added records that have no answer yet (the bundled catalog has them all),
     * one per second, and keeps what it says: in the catalog database and in the user database, which survives a reseed and
     * goes into backups. Stops without giving up when MusicBrainz can't be reached (the next run continues). Returns the
     * number of artists it found something for (an artist MusicBrainz doesn't know is answered too, but is no news).
     */
    suspend fun lookUpArtistOrigins(): Int {
        seeder.ensureSeeded()
        var answered = 0
        for (candidate in dao.artistsToLookUp()) {
            val result = musicBrainz.lookup(candidate.name)
            if (result == MusicBrainzApi.Lookup.Unreachable) return answered
            val match = (result as? MusicBrainzApi.Lookup.Found)?.match
            withContext(NonCancellable) { storeOrigin(candidate.id, candidate.name, match, (result as? MusicBrainzApi.Lookup.Found)?.memberGenders.orEmpty()) }
            if (match != null) answered++
        }
        return answered
    }

    /** Added records with a master whose first release date was never asked (they have only what the pressing says). */
    suspend fun originalDatesToLookUp(): Int =
        added.all().count { row -> json.decodeFromString<RecordDto>(row.recordJson).let { it.masterId != null && !it.originalReleasedChecked } }

    /**
     * Dates the first release of the added records that were never asked (added before the date existed, restored from an
     * old backup, or MusicBrainz was unreachable): MusicBrainz, then Discogs' main release, ~1 request per second. Stops
     * without giving up when a source can't be reached. Returns the number of records whose date changed (the rest are answered too).
     */
    suspend fun lookUpOriginalDates(): Int {
        seeder.ensureSeeded()
        var answered = 0
        for (row in added.all()) {
            val record = json.decodeFromString<RecordDto>(row.recordJson)
            val masterId = record.masterId?.takeIf { !record.originalReleasedChecked } ?: continue
            val first = fetcher.firstRelease(masterId, null, background = true) ?: return answered
            var news = false
            withContext(NonCancellable) {
                rowLock.withLock {
                    // The row as it is now: images or artist data may have been stored while the network answered, and it may be gone.
                    val current = added.all().firstOrNull { it.key == row.key } ?: return@withLock
                    val now = json.decodeFromString<RecordDto>(current.recordJson)
                    val updated = now.copy(
                        originalReleased = OriginalRelease.resolve(now.originalYear ?: now.year, now.released, first.brainzDate, first.mainReleaseDate),
                        originalReleasedChecked = true,
                    )
                    added.updateRecordJson(row.key, json.encodeToString(updated))
                    dao.updateOriginalReleased(row.key, updated.originalReleased)
                    news = updated.originalReleased != now.originalReleased
                }
            }
            if (news) answered++
        }
        return answered
    }

    /** Added records whose "live" was never settled by MusicBrainz (new ones have only the guess from the words; older ones and restored backups nothing). */
    suspend fun liveToLookUp(): Int =
        added.all().count { row -> !json.decodeFromString<RecordDto>(row.recordJson).liveChecked }

    /**
     * Settles "live" for the added records that were never asked: the secondary types of the MusicBrainz release group of the master (one exact
     * lookup, ~2 requests per second budget), else the words of the title, notes and tracks ([LiveDetector.resolve]). A person's correction is
     * not touched here: it lives in `live_overrides` and wins whenever the record is handed out. Records without a master need no request.
     * Stops without giving up when MusicBrainz can't be reached. Returns the number of records whose value changed.
     */
    suspend fun lookUpLive(): Int {
        seeder.ensureSeeded()
        var changed = 0
        for (row in added.all()) {
            val record = json.decodeFromString<RecordDto>(row.recordJson)
            if (record.liveChecked) continue
            val types = when (val lookup = record.masterId?.let { musicBrainz.releaseGroupTypes(it) }) {
                null -> null
                MusicBrainzApi.TypesLookup.Unreachable -> return changed
                is MusicBrainzApi.TypesLookup.Found -> lookup.types
            }
            withContext(NonCancellable) {
                rowLock.withLock {
                    val current = added.all().firstOrNull { it.key == row.key } ?: return@withLock
                    val now = json.decodeFromString<RecordDto>(current.recordJson)
                    val words = LiveDetector.fromHeuristic(now.title, now.releaseNotes, now.tracklist.filter { it.type == "track" }.map { it.title })
                    val updated = now.copy(live = LiveDetector.resolve(null, types, words), liveChecked = true)
                    added.updateRecordJson(row.key, json.encodeToString(updated))
                    dao.updateLive(row.key, updated.live.name)
                    if (updated.live != now.live) changed++
                }
            }
        }
        return changed
    }

    /** Added records saved without Discogs' weight (older ones, restored from a backup) that Discogs was never asked about. */
    suspend fun weightsToLookUp(): Int =
        added.all().count { row -> json.decodeFromString<RecordDto>(row.recordJson).let { it.estimatedWeight == null && !it.weightChecked } }

    /**
     * Asks Discogs for the weight of the added records that have none (one request each, paced): until it answers the collection's weight uses a
     * guess from the format ([com.ilsecondodasinistra.discography.core.model.WeightEstimate]). The record is kept in the user database (it survives a reseed and
     * goes into backups) and rewritten in the catalog database. A release Discogs gives no weight for is marked as asked all the same. Stops without
     * giving up when Discogs can't be reached. Returns the number of records that got a weight.
     */
    suspend fun lookUpWeights(): Int {
        seeder.ensureSeeded()
        var found = 0
        for (row in added.all()) {
            val record = json.decodeFromString<RecordDto>(row.recordJson)
            if (record.estimatedWeight != null || record.weightChecked) continue
            val grams = when (val lookup = fetcher.estimatedWeight(record.releaseId)) {
                ReleaseFetcher.WeightLookup.Unreachable -> return found
                is ReleaseFetcher.WeightLookup.Found -> lookup.grams
            }
            withContext(NonCancellable) {
                rowLock.withLock {
                    // The row as it is now: images or credits may have been stored while the network answered, and it may be gone.
                    val current = added.all().firstOrNull { it.key == row.key } ?: return@withLock
                    val now = json.decodeFromString<RecordDto>(current.recordJson)
                    val updated = now.copy(estimatedWeight = now.estimatedWeight ?: grams, weightChecked = true)
                    added.updateRecordJson(row.key, json.encodeToString(updated))
                    val rows = CatalogRows.build(listOf(updated), json.decodeFromString<List<ArtistDto>>(current.artistsJson), json)
                    dao.upsertRecords(rows.records)
                    if (grams != null) found++
                }
            }
        }
        return found
    }

    /** Added records MusicBrainz was never asked for credits (older ones, restored from a backup, or MusicBrainz was unreachable). */
    suspend fun creditsToLookUp(): Int =
        added.all().count { row -> !json.decodeFromString<RecordDto>(row.recordJson).mbCreditsChecked }

    /**
     * Credits from MusicBrainz for the added records that were never asked, merged like the bundled catalog's ([CreditMerge]: Discogs wins
     * a duplicate, MusicBrainz adds what is missing). The merged record is kept in the user database (it survives a reseed and goes into
     * backups) and rewritten in the catalog database. A record with nothing on MusicBrainz is marked as asked all the same. Stops without
     * giving up when MusicBrainz can't be reached. Returns the number of records that got credits.
     */
    suspend fun lookUpCredits(): Int {
        seeder.ensureSeeded()
        var answered = 0
        for (row in added.all()) {
            val record = json.decodeFromString<RecordDto>(row.recordJson)
            if (record.mbCreditsChecked) continue
            val tracks = record.tracklist.count { it.type == "track" }
            val found = musicBrainz.releaseCredits(record.masterId, record.releaseId, record.year, record.country, tracks)
            if (found is MbFind.Unreachable) return answered
            val mb = (found as MbFind.Found).release
            val ids = if (mb != null) catalogIdsByName() else emptyMap()
            var news = false
            withContext(NonCancellable) {
                rowLock.withLock {
                    // The row as it is now: images or artist data may have been stored while the network answered, and it may be gone.
                    val current = added.all().firstOrNull { it.key == row.key } ?: return@withLock
                    val now = json.decodeFromString<RecordDto>(current.recordJson)
                    val merged = mb?.let { CreditMerge.merge(now, it, ids).record } ?: now
                    news = merged != now
                    val updated = merged.copy(mbCreditsChecked = true)
                    added.updateRecordJson(row.key, json.encodeToString(updated))
                    val rows = CatalogRows.build(listOf(updated), json.decodeFromString<List<ArtistDto>>(current.artistsJson), json)
                    dao.upsertRecords(rows.records)
                    dao.insertArtistsIfAbsent(rows.artists)
                    dao.deleteRecordArtists(row.key)
                    dao.insertRecordArtists(rows.links)
                }
            }
            if (news) answered++
        }
        return answered
    }

    /** Added records whose main release was never looked at for credits (after MusicBrainz, which goes first: the owned pressing's credits come before this). */
    suspend fun mainCreditsToLookUp(): Int =
        added.all().count { row -> json.decodeFromString<RecordDto>(row.recordJson).let { it.mbCreditsChecked && !it.mainCreditsChecked } }

    /**
     * Credits of the main release of the master (usually the original edition) that the pressing lacks, for the added records that were never
     * asked ([MainReleaseCredits]: the pressing and MusicBrainz win, only what is missing is added, flagged). Like the bundled catalog, which got the
     * same from the cache. Records without a master, or that are the main release, are marked as asked. The merged record is kept in the user
     * database (it survives a reseed and goes into backups) and rewritten in the catalog database. Stops without giving up when Discogs can't be
     * reached. Returns the number of records that got credits.
     */
    suspend fun lookUpMainCredits(): Int {
        seeder.ensureSeeded()
        var answered = 0
        for (row in added.all()) {
            val record = json.decodeFromString<RecordDto>(row.recordJson)
            if (record.mainCreditsChecked || !record.mbCreditsChecked) continue
            val masterId = record.masterId?.takeIf { it > 0 }
            val main = if (masterId == null) MainReleaseData.NONE else fetcher.mainRelease(masterId) ?: return answered
            var news = false
            withContext(NonCancellable) {
                rowLock.withLock {
                    val current = added.all().firstOrNull { it.key == row.key } ?: return@withLock
                    val now = json.decodeFromString<RecordDto>(current.recordJson)
                    val merged = if (main.releaseId == 0L || main.releaseId == now.releaseId) now else MainReleaseCredits.merge(now, main.credits, main.tracklist).record
                    news = merged != now
                    val updated = merged.copy(mainCreditsChecked = true)
                    added.updateRecordJson(row.key, json.encodeToString(updated))
                    val rows = CatalogRows.build(listOf(updated), json.decodeFromString<List<ArtistDto>>(current.artistsJson), json)
                    dao.upsertRecords(rows.records)
                    dao.insertArtistsIfAbsent(rows.artists)
                    dao.deleteRecordArtists(row.key)
                    dao.insertRecordArtists(rows.links)
                }
            }
            if (news) answered++
        }
        return answered
    }

    /** Discogs id of the people the catalog knows, by normalized name; names two people share are left out. */
    private suspend fun catalogIdsByName(): Map<String, Long> =
        dao.artistNames().groupBy({ CreditMerge.normalize(it.name) }, { it.id }).mapValues { it.value.distinct() }
            .filter { it.key.isNotEmpty() && it.value.size == 1 }.mapValues { it.value.single() }

    private suspend fun storeOrigin(
        artistId: Long,
        name: String,
        match: com.ilsecondodasinistra.discography.core.catalog.MusicBrainz.Match?,
        memberGenders: String,
    ) {
        dao.updateArtistOrigin(artistId, match?.country, match?.type, match?.beginYear, match?.endYear, match?.ended ?: false, match?.gender, memberGenders)
        // Every added record that names the artist keeps the answer, so that a reseed or a backup restore doesn't lose it.
        rowLock.withLock {
            added.all().forEach { row ->
                val record = json.decodeFromString<RecordDto>(row.recordJson)
                if (record.artists.none { it.artistId == artistId }) return@forEach
                val artists = json.decodeFromString<List<ArtistDto>>(row.artistsJson)
                val current = artists.firstOrNull { it.id == artistId } ?: ArtistDto(artistId, name)
                val updated = current.withOrigin(match, memberGenders = memberGenders)
                added.updateArtistsJson(row.key, json.encodeToString(artists.filter { it.id != artistId } + updated))
            }
        }
    }

    /**
     * Adds [record] (whatever its `instanceKey`: a free one is picked, `<id>`, `<id>-2`, ...)
     * and returns the key it was stored with.
     */
    internal suspend fun add(record: RecordDto, artists: List<ArtistDto>): String {
        seeder.ensureSeeded()
        val key = nextKey(record.releaseId, takenKeys())
        store(record.copy(instanceKey = key), artists, System.currentTimeMillis(), imagesPending = false)
        return key
    }

    /**
     * Keys no new record may take: the ones in use and the removed catalog ones (the catalog would
     * claim the key again at the next reseed and drop the added record).
     */
    private suspend fun takenKeys(): Set<String> = dao.recordKeys().toSet() + deleted.all().map { it.key }

    /** Catalog records the user removed, latest first. */
    fun observeDeleted(): Flow<List<DeletedRecord>> = deleted.observeAll().map { rows ->
        rows.map { DeletedRecord(it.key, it.releaseId, it.title, it.artist, it.coverThumbPath) }
    }

    private suspend fun store(record: RecordDto, artists: List<ArtistDto>, addedAt: Long, imagesPending: Boolean) {
        added.insert(AddedRecordEntity(record.instanceKey, record.releaseId, json.encodeToString(record), json.encodeToString(artists), addedAt, imagesPending))
        val rows = CatalogRows.build(listOf(record), artists, json)
        dao.insertRecords(rows.records)
        dao.insertArtistsIfAbsent(rows.artists)
        dao.insertRecordArtists(rows.links)
    }

    /**
     * Removes a record. One added from the app is deleted with its images; one of the bundled catalog
     * is remembered as removed, so that the next reseed doesn't bring it back (its images are in the APK).
     */
    suspend fun remove(key: String) = withContext(NonCancellable) {
        val releaseId = added.all().firstOrNull { it.key == key }?.releaseId
        var removedRelease = releaseId
        if (releaseId == null) {
            val record = dao.record(key) ?: return@withContext
            removedRelease = record.releaseId
            deleted.insert(
                DeletedRecordEntity(key, record.releaseId, record.dateAdded, System.currentTimeMillis(), record.title, record.artist, record.coverThumbPath),
            )
        }
        added.delete(key)
        dao.deleteRecordArtists(key)
        dao.deleteRecord(key)
        dao.deleteOrphanArtists()
        // Wish-listening is per release: its entry goes with the last copy.
        removedRelease?.let { if (dao.releaseIds().none { id -> id == it }) wishlist.delete(it) }
        // Copies of a release share its images: delete them with the last copy.
        if (releaseId != null && added.all().none { it.releaseId == releaseId }) images.deleteRelease(releaseId)
    }

    /** Brings back the removed catalog records with these [keys]. */
    suspend fun restoreDeleted(keys: Set<String>) = withContext(NonCancellable) {
        if (keys.isEmpty()) return@withContext
        deleted.delete(keys)
        seeder.reseed()
    }

    /** The removed catalog records, for the `.discography` export. */
    suspend fun backupDeleted(): List<BackupDeleted> =
        deleted.all().map { BackupDeleted(it.key, it.releaseId, it.dateAdded, it.deletedAt, it.title, it.artist, it.coverThumbPath) }

    /** Applies the removals of a backup: "Sostituisci" swaps the current ones, "Unisci" adds to them. */
    suspend fun restoreDeleted(items: List<BackupDeleted>, replace: Boolean) = withContext(NonCancellable) {
        val had = deleted.all().isNotEmpty()
        val records = items.map { DeletedRecordEntity(it.key, it.releaseId, it.dateAdded, it.deletedAt, it.title, it.artist, it.coverThumbPath) }
        if (replace) deleted.replaceAll(records) else deleted.insertAll(records)
        if (items.isNotEmpty() || (replace && had)) seeder.reseed()
    }

    /**
     * Folder sync, a record another device added that this one already has (same release and "date added"): takes its content
     * (credits, dates, artists' origin: what the background jobs found) and keeps this device's own images and key.
     * Returns false when there is no such record here.
     */
    internal suspend fun updateFromSync(item: BackupAdded): Boolean = withContext(NonCancellable) {
        rowLock.withLock {
            val current = added.all().firstOrNull { it.releaseId == item.record.releaseId && json.decodeFromString<RecordDto>(it.recordJson).dateAdded == item.record.dateAdded }
                ?: return@withLock false
            val local = json.decodeFromString<RecordDto>(current.recordJson)
            val localArtists = json.decodeFromString<List<ArtistDto>>(current.artistsJson).associateBy { it.id }
            val record = item.record.copy(instanceKey = current.key, images = local.images)
            val artists = item.artists.map { it.copy(imagePath = localArtists[it.id]?.imagePath) }
            added.updateContent(current.key, json.encodeToString(record), json.encodeToString(artists), current.imagesPending)
            val rows = CatalogRows.build(listOf(record), artists, json)
            dao.upsertRecords(rows.records)
            dao.insertArtistsIfAbsent(rows.artists)
            // An artist the other device has already asked MusicBrainz about: the answer is kept here too.
            artists.filter { it.brainzChecked && localArtists[it.id]?.brainzChecked != true }.forEach {
                dao.updateArtistOrigin(it.id, it.country, it.type, it.beginYear, it.endYear, it.ended, it.gender, it.memberGenders)
            }
            dao.deleteRecordArtists(current.key)
            dao.insertRecordArtists(rows.links)
            true
        }
    }

    /** Folder sync: removes the added record with this release and "date added" (nothing when it isn't here). */
    internal suspend fun removeAddedBySync(releaseId: Long, dateAdded: String) {
        val key = added.all().firstOrNull { it.releaseId == releaseId && json.decodeFromString<RecordDto>(it.recordJson).dateAdded == dateAdded }?.key
        if (key != null) remove(key)
    }

    /** Folder sync: the tombstones of removed catalog records are brought back (the record shows again) by release and "date added". */
    internal suspend fun restoreDeletedBySync(identities: Set<Pair<Long, String>>) {
        val keys = deleted.all().filter { (it.releaseId to it.dateAdded) in identities }.mapTo(HashSet()) { it.key }
        restoreDeleted(keys)
    }

    /** Drops what was downloaded for a release the user decided not to add. */
    internal suspend fun discard(releaseId: Long) {
        if (added.all().none { it.releaseId == releaseId }) images.deleteRelease(releaseId)
    }

    /** The added records, for the `.discography` export. */
    suspend fun backup(): List<BackupAdded> = added.all().map {
        BackupAdded(json.decodeFromString(it.recordJson), json.decodeFromString(it.artistsJson), it.addedAt)
    }

    /**
     * Restores added records from a backup, without images (those are downloaded afterwards, see
     * `AddedImagesWorker`). [replace] first removes every record added so far. Skipped: records the
     * catalog of this install already owns (same key) and those already added (same release and date).
     * Returns the number of records added.
     */
    suspend fun restore(items: List<BackupAdded>, replace: Boolean): Int = withContext(NonCancellable) {
        seeder.ensureSeeded()
        if (replace) added.all().forEach { remove(it.key) }
        val current = added.all()
        val inUse = dao.recordKeys().toSet()
        val taken = takenKeys()
        val catalogKeys = inUse - current.mapTo(HashSet()) { it.key }
        val known = current.map { json.decodeFromString<RecordDto>(it.recordJson) }
            .mapTo(HashSet()) { it.releaseId to it.dateAdded }
        val plan = planRestore(items, catalogKeys, taken, known)
        for ((item, key) in plan) {
            val record = item.record
            val wantsImages = record.images.isNotEmpty() || item.artists.any { it.imagePath != null }
            store(
                record.copy(instanceKey = key, images = emptyList()),
                item.artists.map { it.copy(imagePath = null) },
                item.addedAt,
                imagesPending = wantsImages,
            )
        }
        plan.size
    }

    /**
     * Downloads the images of a record restored from a backup: the release is fetched again
     * (Discogs image URLs are signed and expire, so they can't be stored). Throws `DiscogsException`.
     */
    suspend fun restoreImages(key: String) {
        // Writes into the catalog database below: it must be the seeded one (after a destructive upgrade the table is empty,
        // and one inserted record would make the seeder believe it is done).
        seeder.ensureSeeded()
        val row = added.pending().firstOrNull { it.key == key } ?: return
        // Retryable: a network problem must leave the record pending, not cover-less for good.
        val fetched = images.download(fetcher.fetch(DiscogsRef.Release(row.releaseId), background = true), retryable = true)
        withContext(NonCancellable) {
            rowLock.withLock {
                // The row as it is now (removed in the meantime: don't bring it back; the date job may have updated it).
                val current = added.all().firstOrNull { it.key == key } ?: return@withLock
                val record = json.decodeFromString<RecordDto>(current.recordJson).copy(images = fetched.record.images)
                val photos = fetched.artists.mapNotNull { a -> a.imagePath?.let { a.id to it } }.toMap()
                val artists = json.decodeFromString<List<ArtistDto>>(current.artistsJson)
                    .map { a -> photos[a.id]?.let { a.copy(imagePath = it) } ?: a }
                added.updateContent(key, json.encodeToString(record), json.encodeToString(artists), imagesPending = false)
                val rows = CatalogRows.build(listOf(record), artists, json)
                dao.upsertRecords(rows.records)
                dao.upsertArtists(rows.artists.filter { it.imagePath != null })
            }
        }
    }

    /** Pending records, oldest first: (key, releaseId). */
    suspend fun pendingKeys(): List<String> = added.pending().map { it.key }

    /** A release Discogs doesn't know (anymore): stop retrying its images. */
    suspend fun giveUpImages(key: String) {
        added.setImagesPending(key, false)
    }

    internal companion object {
        /**
         * Which backup items to restore, with the key each gets. Skipped: records the catalog already owns
         * (same key) and those already added (same release and date). A key that is taken goes to the next copy.
         */
        fun planRestore(
            items: List<BackupAdded>,
            catalogKeys: Set<String>,
            takenKeys: Set<String>,
            known: Set<Pair<Long, String>>,
        ): List<Pair<BackupAdded, String>> {
            val taken = takenKeys.toMutableSet()
            val seen = known.toMutableSet()
            val plan = mutableListOf<Pair<BackupAdded, String>>()
            for (item in items) {
                val record = item.record
                if (record.instanceKey in catalogKeys || (record.releaseId to record.dateAdded) in seen) continue
                val key = if (record.instanceKey !in taken) record.instanceKey else nextKey(record.releaseId, taken)
                taken += key
                seen += record.releaseId to record.dateAdded
                plan += item to key
            }
            return plan
        }

        /** `<releaseId>`, or `<releaseId>-N` for the next copy, like the importer does for duplicates. */
        fun nextKey(releaseId: Long, existing: Set<String>): String {
            val base = releaseId.toString()
            if (base !in existing) return base
            return generateSequence(2) { it + 1 }.map { "$base-$it" }.first { it !in existing }
        }
    }
}
