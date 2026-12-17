package com.ilsecondodasinistra.discography.core.data.sync

import com.ilsecondodasinistra.discography.core.data.AppDataStores
import com.ilsecondodasinistra.discography.core.data.CatalogSeeder
import com.ilsecondodasinistra.discography.core.data.SyncFolderOpener
import com.ilsecondodasinistra.discography.core.data.BackgroundWork
import com.ilsecondodasinistra.discography.core.data.AddedRecordsRepository
import com.ilsecondodasinistra.discography.core.data.UpdateNotifier
import com.ilsecondodasinistra.discography.core.database.SyncStateDao
import com.ilsecondodasinistra.discography.core.database.SyncStateEntity
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A device that has files in the shared folder: [lastActivity] is the newest date of those files, [hasLayout] whether it saved the settings it keeps for itself. */
data class SyncDevice(val id: String, val name: String, val lastActivity: Long, val hasLayout: Boolean)

/** What a round did, for the caller that asked for it (the "Sincronizza ora" row). */
sealed interface SyncResult {
    /** The sync is off, or no folder was picked. */
    data object Disabled : SyncResult

    /** Nothing changed here, nothing new there. */
    data object NoChange : SyncResult

    /** Done; [changes] is how many things came from other devices. */
    data class Ok(val changes: Int) : SyncResult

    data class Failed(val error: SyncError) : SyncResult
}

internal enum class SyncTrigger { Open, AfterChange, Manual, Periodic }

/**
 * Runs the rounds of the folder sync one at a time and keeps what the Settings page shows about them: the last result, the failures
 * in a row, and the lists changed since the last round. All the logic lives in [SyncEngine]; this class connects it to the
 * folder, the databases, the settings and the notifications.
 */
class SyncManager internal constructor(
    private val folders: SyncFolderOpener,
    private val background: BackgroundWork,
    private val settings: SyncSettingsRepository,
    private val stateDao: SyncStateDao,
    private val notifier: UpdateNotifier,
    private val addedRecords: AddedRecordsRepository,
    private val stores: AppDataStores,
    private val deviceSettings: DeviceSettings,
    added: AddedSyncSource,
    removed: RemovedSyncSource,
    purchases: PurchaseSyncSource,
    listens: ListenSyncSource,
    wishlist: WishlistSyncSource,
    live: LiveOverrideSyncSource,
    moodOverrides: MoodOverrideSyncSource,
    quiz: QuizSyncSource,
    paths: PathSyncSource,
    market: MarketSyncSource,
    preferences: SettingsSyncSource,
) {
    /** In the order incoming changes are applied: added records before the purchases and listens that refer to them. */
    private val sources: List<SyncSource> = listOf(added, removed, purchases, listens, wishlist, live, moodOverrides, quiz, paths, market, preferences)

    private val store = object : SyncStore {
        override suspend fun meta() = settings.meta()

        override suspend fun rows(): Map<SyncKey, SyncRow> =
            stateDao.all().associate { SyncKey(it.kind, it.id) to SyncRow(it.hash, it.updatedAt, it.deleted) }

        override suspend fun save(upserts: Map<SyncKey, SyncRow>, deletes: Set<SyncKey>, replaceAll: Boolean, meta: SyncMeta) {
            val rows = upserts.map { (key, row) -> SyncStateEntity(key.kind, key.id, row.hash, row.updatedAt, row.deleted) }
            if (replaceAll) {
                stateDao.replaceAll(rows)
            } else {
                deletes.forEach { stateDao.delete(it.kind, it.id) }
                stateDao.upsertAll(rows)
            }
            settings.saveMeta(meta)
        }
    }

    private val mutex = Mutex()

    /** A round right now, whatever was said about intervals ("Sincronizza ora"): reads every list, not only the ones that changed. */
    suspend fun syncNow(): SyncResult = sync(SyncTrigger.Manual)

    internal suspend fun sync(trigger: SyncTrigger): SyncResult = mutex.withLock {
        val config = settings.current()
        val folderUri = config.folderUri
        if (!config.enabled || folderUri == null) return@withLock SyncResult.Disabled
        val now = System.currentTimeMillis()
        settings.setLastAttempt(now)
        val dirty = settings.dirty()
        val rename = settings.rewriteRequested()
        val firstRound = !settings.meta().everSynced
        val adopting = settings.adopting()
        // The lists that changed are known from the databases; once a day (and when asked) everything is read anyway, as a safety net.
        val fullScan = trigger == SyncTrigger.Manual || now - settings.lastFullScan() > FULL_SCAN_MILLIS
        try {
            val engine = SyncEngine(sources, folders.open(folderUri), store)
            val outcome = engine.run(
                deviceId = settings.deviceId(),
                deviceName = settings.deviceNameOrModel(),
                now = now,
                dirtySince = dirty.since,
                force = rename,
                dirtyKinds = if (fullScan) null else dirty.kinds,
                knownNames = settings.knownNames(),
                collection = stores.state.data.first()[CatalogSeeder.COLLECTION_ID].orEmpty(),
                foreignBefore = config.lastResult?.foreign.orEmpty().toSet(),
                deviceSettings = deviceSettings.snapshot(),
                readOwnFiles = adopting,
            )
            if (adopting) settings.clearAdopting()
            settings.clearDirty(dirty)
            if (rename) settings.clearRewrite()
            if (fullScan) settings.setLastFullScan(now)
            settings.resetFailures()
            when (outcome) {
                is SyncOutcome.NoChange -> {
                    settings.saveResult(SyncLastResult(now, SyncLastResult.Kind.NoChange, conflicts = outcome.conflicts.size, conflictDevices = outcome.conflictDevices(), foreign = outcome.foreign))
                    announceConflicts(config, outcome.conflicts)
                    SyncResult.NoChange
                }
                is SyncOutcome.Synced -> {
                    settings.saveResult(
                        SyncLastResult(
                            now, SyncLastResult.Kind.Ok, outcome.changes.size, conflicts = outcome.conflicts.size, conflictDevices = outcome.conflictDevices(),
                            resolved = outcome.conflictsResolved, foreign = outcome.foreign,
                        ),
                    )
                    // Another device uses this one's id (a copied data folder): this one takes a new id; the next round writes the files under it.
                    if (outcome.deviceIdClash) settings.regenerateDeviceId()
                    announceConflicts(config, outcome.conflicts)
                    if (config.notifyChanges) notifier.syncChanges(outcome.changes)
                    // Records that came from another device: its images, and what the other jobs add, are this device's to fetch.
                    // The very first round brings the whole history without telling about it (no changes), so it counts as news too.
                    if (firstRound || outcome.changes.any { it.kind == SyncKinds.ADDED && !it.deleted }) {
                        if (addedRecords.pendingImages() > 0) background.enqueueAddedImages(replace = false)
                        background.enqueueArtistOrigin()
                    }
                    SyncResult.Ok(outcome.changes.size)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val unavailable = e is SyncFolderUnavailableException
            val error = if (unavailable) SyncError.FolderUnavailable else SyncError.Failed
            settings.saveResult(SyncLastResult(now, SyncLastResult.Kind.Error, error = error))
            // A permission that is gone is told at once; anything else only when it goes on for a few rounds, and once per problem.
            val failures = settings.addFailure()
            if (config.notifyErrors && (unavailable || failures >= FAILURES_BEFORE_NOTIFYING) && !settings.errorNotified()) {
                notifier.syncError(unavailable)
                settings.setErrorNotified(true)
            }
            SyncResult.Failed(error)
        }
    }

    // -- the first connection to a folder: is this device one of those already there?

    /**
     * The other devices that have files in [folderUri] and the same collection as this one (the names and dates the user picks from when asking
     * "is this device one of these?"), most recently active first. Empty for a new folder.
     */
    suspend fun otherDevices(folderUri: String): List<SyncDevice> {
        val folder = folders.open(folderUri)
        val files = folder.list()
        val mine = stores.state.data.first()[CatalogSeeder.COLLECTION_ID].orEmpty()
        val own = settings.deviceId()
        val byDevice = files.filter { SyncFile.conflictDeviceIdOf(it.name) == null }.groupBy { SyncFile.deviceIdOf(it.name) }
        return byDevice.mapNotNull { (id, deviceFiles) ->
            if (id == null || id == own) return@mapNotNull null
            val main = SyncFile.decode(folder.read(SyncFile.fileName(id)) ?: return@mapNotNull null) ?: return@mapNotNull null
            if (SyncFile.isForeign(main, mine)) return@mapNotNull null
            SyncDevice(
                id = id,
                name = main.deviceName.ifBlank { id.take(8) },
                lastActivity = deviceFiles.maxOf { it.modified },
                hasLayout = deviceFiles.any { SyncFile.isDeviceFile(it.name) },
            )
        }.sortedByDescending { it.lastActivity }
    }

    /** The folder, listed once: some providers (the system file picker's) only read the files they have seen in a listing. */
    private suspend fun openListed(folderUri: String): SyncFolder = folders.open(folderUri).also { it.list() }

    /**
     * This install takes the place of [deviceId]: its id and name, what it kept for itself (replacing what is set here, its sync choices too) and,
     * at the first round, its own files as the source of its data.
     */
    suspend fun adopt(folderUri: String, deviceId: String) {
        val folder = openListed(folderUri)
        val main = SyncFile.decode(folder.read(SyncFile.fileName(deviceId)) ?: return) ?: return
        settings.adoptIdentity(deviceId, main.deviceName)
        folder.read(SyncFile.fileName(deviceId, SyncFile.DEVICE))?.let(SyncFile::decode)?.let { deviceSettings.apply(it.settings, withSync = true) }
    }

    /** This install is a new device; with [copyLayoutOf] it starts from the settings another device keeps for itself (its sync choices stay as they are). */
    suspend fun startNew(folderUri: String, copyLayoutOf: String? = null) {
        settings.markPaired()
        if (copyLayoutOf == null) return
        openListed(folderUri).read(SyncFile.fileName(copyLayoutOf, SyncFile.DEVICE))?.let(SyncFile::decode)?.let { deviceSettings.apply(it.settings, withSync = false) }
    }

    /** Whether this install still has to ask who it is when it meets a folder with other devices. */
    suspend fun needsPairing(): Boolean = !settings.isPaired()

    /** The devices that wrote the originals of the conflict copies, once each. */
    private fun SyncOutcome.conflictDevices() = conflicts.map { it.device }.distinct()

    /**
     * Tells how many conflict copies are in the folder (the switch of the errors), once for each set of files: a copy that is new
     * tells again, one that stays doesn't, and when none is left the notice goes away and the next one is told again.
     */
    private suspend fun announceConflicts(config: SyncConfig, conflicts: List<SyncConflict>) {
        val names = conflicts.mapTo(HashSet()) { it.file }
        if (names.isEmpty()) {
            notifier.clearSyncConflicts()
            settings.setConflictsNotified(emptySet())
            return
        }
        val told = settings.conflictsNotified()
        if (config.notifyErrors && names.any { it !in told }) {
            notifier.syncConflicts(names.size)
            settings.setConflictsNotified(names)
        } else {
            settings.setConflictsNotified(told intersect names)
        }
    }

    private companion object {
        const val FULL_SCAN_MILLIS = 24L * 60 * 60 * 1000
        const val FAILURES_BEFORE_NOTIFYING = 3
    }
}
