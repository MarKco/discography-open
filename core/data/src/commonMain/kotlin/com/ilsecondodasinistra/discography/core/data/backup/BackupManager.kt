package com.ilsecondodasinistra.discography.core.data.backup

import com.ilsecondodasinistra.discography.core.data.BackgroundWork
import com.ilsecondodasinistra.discography.core.data.AddedRecordsRepository
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.LiveOverrideRepository
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.data.QuizRepository
import com.ilsecondodasinistra.discography.core.data.paths.PathRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.WishlistRepository
import com.ilsecondodasinistra.discography.core.database.ListenDao
import com.ilsecondodasinistra.discography.core.database.ListenEntity
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** What an import would do, shown to the user before choosing "Unisci" or "Sostituisci". */
data class ImportPreview(
    val file: BackupFile,
    /** Weight sum of the current history (a half listen counts 0.5). */
    val currentTotal: Float,
    /** Listens of releases that are not in the collection (they are imported anyway). */
    val orphanCount: Int,
    val firstAt: Long?,
    val lastAt: Long?,
    /** Records added from the app that the file would bring (images come later, from Discogs). */
    val addedInFile: Int = 0,
    val currentAdded: Int = 0,
    /** Purchases and price snapshots the file brings (version 4). */
    val purchasesInFile: Int = 0,
    val priceSnapshotsInFile: Int = 0,
)

/** What an import did. */
data class ImportResult(val listens: Int, val records: Int, val purchases: Int = 0)

class ListeningBackupManager internal constructor(
    private val dao: ListenDao,
    private val collection: CollectionRepository,
    private val preferences: UserPreferencesRepository,
    private val addedRecords: AddedRecordsRepository,
    private val purchases: PurchaseRepository,
    private val market: MarketRepository,
    private val wishlist: WishlistRepository,
    private val liveOverrides: LiveOverrideRepository,
    private val quiz: QuizRepository,
    private val paths: PathRepository,
    private val moods: com.ilsecondodasinistra.discography.core.data.moods.MoodManager,
    private val background: BackgroundWork,
) {
    suspend fun export(out: OutputStream) = withContext(Dispatchers.IO) {
        val records = collection.observeSummaries().first().associateBy { it.releaseId }
        val prefs = preferences.preferences.first()
        val (shopNames, purchaseRows) = purchases.backup()
        val file = BackupFile(
            exportedAt = Instant.now().toString(),
            settings = prefs.toBackupSettings(),
            listens = dao.all().sortedBy { it.startedAt }.map {
                BackupListen(
                    releaseId = it.releaseId,
                    instanceKey = it.instanceKey,
                    artist = records[it.releaseId]?.artist,
                    title = records[it.releaseId]?.title,
                    startedAt = it.startedAt,
                    endedAt = it.endedAt,
                    listenedMs = it.listenedMs,
                    durationMs = it.durationMs,
                    weight = it.weight,
                    source = it.source,
                )
            },
            added = addedRecords.backup(),
            deleted = addedRecords.backupDeleted(),
            purchases = purchaseRows,
            shops = shopNames,
            market = market.backup(),
            wishlist = wishlist.backup(),
            liveOverrides = liveOverrides.backup(),
            quiz = quiz.backup(),
            paths = paths.backup(),
            moodOverrides = moods.backup(),
        )
        out.bufferedWriter().use { it.write(BackupCodec.encode(file)) }
    }

    /** Reads [input]; throws [InvalidBackupException] when it isn't a valid `.discography` file. */
    suspend fun preview(input: InputStream): ImportPreview = withContext(Dispatchers.IO) {
        val file = BackupCodec.decode(input.bufferedReader().use { it.readText() })
        val known = collection.observeSummaries().first().mapTo(HashSet()) { it.releaseId } +
            file.added.map { it.record.releaseId }
        ImportPreview(
            file = file,
            currentTotal = dao.all().sumOf { it.weight.toDouble() }.toFloat(),
            orphanCount = file.listens.count { it.releaseId !in known },
            firstAt = file.listens.minOfOrNull { it.startedAt },
            lastAt = file.listens.maxOfOrNull { it.startedAt },
            addedInFile = file.added.size,
            currentAdded = addedRecords.backup().size,
            purchasesInFile = file.purchases.size,
            priceSnapshotsInFile = file.market.size,
        )
    }

    /**
     * "Unisci" adds the listens that aren't there yet (same release and start = same listen).
     * "Sostituisci" replaces the whole history and applies the file's settings.
     * Added records follow the same choice; their images are downloaded in the background.
     * Not cancellable: leaving Settings halfway must not leave the history replaced and the purchases gone.
     */
    suspend fun import(preview: ImportPreview, replace: Boolean): ImportResult = withContext(Dispatchers.IO + NonCancellable) {
        val entities = preview.file.listens.map {
            ListenEntity(
                releaseId = it.releaseId,
                instanceKey = it.instanceKey,
                startedAt = it.startedAt,
                endedAt = it.endedAt,
                listenedMs = it.listenedMs,
                durationMs = it.durationMs,
                weight = it.weight,
                source = it.source,
            )
        }
        val listens = if (replace) {
            dao.replaceAll(entities)
            preview.file.settings?.let { applySettings(it) }
            entities.distinctBy { it.releaseId to it.startedAt }.size
        } else {
            dao.insertAll(entities).count { it != -1L }
        }
        // A version 1 file knows nothing about added records: leave them alone, even on "Sostituisci".
        val records = if (preview.file.version >= 2) addedRecords.restore(preview.file.added, replace) else 0
        if (preview.file.version >= 3) addedRecords.restoreDeleted(preview.file.deleted, replace)
        // Purchases need the catalog rows of this device (copies are matched by release and "date added").
        val restoredPurchases = if (preview.file.version >= 4) {
            market.restore(preview.file.market, replace)
            purchases.restore(preview.file.shops, preview.file.purchases, replace)
        } else 0
        if (preview.file.version >= 5) wishlist.restore(preview.file.wishlist, replace)
        if (preview.file.version >= 6) quiz.restore(preview.file.quiz, replace)
        if (preview.file.version >= 7) liveOverrides.restore(preview.file.liveOverrides, replace)
        if (preview.file.version >= 8) paths.restore(preview.file.paths, replace)
        if (preview.file.version >= 9) moods.restore(preview.file.moodOverrides, replace)
        if (addedRecords.pendingImages() > 0) background.enqueueAddedImages()
        if (records > 0) background.enqueueArtistOrigin()
        ImportResult(listens, records, restoredPurchases)
    }

    private suspend fun applySettings(settings: BackupSettings) {
        val current = preferences.preferences.first()
        preferences.restore(settings.applyTo(current))
    }
}
