package com.ilsecondodasinistra.discography.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.ilsecondodasinistra.discography.core.data.backup.ListeningBackupManager
import com.ilsecondodasinistra.discography.core.data.discogs.ReleaseAdder
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmAutoUpdate
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmManager
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingController
import com.ilsecondodasinistra.discography.core.data.sync.SyncController
import com.ilsecondodasinistra.discography.core.data.sync.SyncManager
import com.ilsecondodasinistra.discography.core.data.sync.SyncSettingsRepository
import com.ilsecondodasinistra.discography.core.data.sync.SyncTrigger
import com.ilsecondodasinistra.discography.core.database.CollectionDao
import com.ilsecondodasinistra.discography.core.database.DiscographyDatabase
import com.ilsecondodasinistra.discography.core.database.LastfmDatabase
import com.ilsecondodasinistra.discography.core.database.ListeningDatabase
import com.ilsecondodasinistra.discography.core.database.UserCatalogDatabase
import com.ilsecondodasinistra.discography.core.database.databaseDaosModule
import com.ilsecondodasinistra.discography.core.database.jvmDatabasesModule
import com.ilsecondodasinistra.discography.core.model.CatalogImages
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import com.ilsecondodasinistra.discography.core.data.recognition.AudioCapture
import com.ilsecondodasinistra.discography.core.data.recognition.JvmAudioCapture
import org.koin.dsl.module

/**
 * The data layer of the desktop app: the same Koin modules as Android ([dataModule], `databaseDaosModule`) plus what the desktop provides
 * itself (files for the databases and preferences, a folder for the catalog, a plain directory as sync folder, coroutine jobs, no notifications).
 * The container is private to this object (not the global one), so tests can run several "devices" in one process.
 *
 * @param dataDir where the app keeps its own files: the three databases, the preference files and the images of added records.
 * @param catalogDir the catalog folder: `catalog.json`, `version.txt` and `images/…` (the same files that ship in the Android assets).
 * @param transcoder converts downloaded images to WebP (needs a graphics library, so the app provides it).
 * @param scope the application's scope: background jobs and the sync run in it.
 */
class DesktopData(
    private val dataDir: File,
    catalogDir: File,
    deviceName: String,
    transcoder: ImageTranscoder,
    private val scope: CoroutineScope,
) {
    private fun store(name: String): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope) { File(dataDir, "prefs").apply { mkdirs() }.resolve("$name.preferences_pb") }

    /** The container, for the UI layer (ViewModels of the feature modules are loaded into it with [loadModules]). */
    val koinApp: org.koin.core.KoinApplication = koinApplication {
        modules(
            jvmDatabasesModule(File(dataDir, "db")),
            databaseDaosModule(),
            dataModule(),
            module {
                single { AppDataStores(state = store("discography"), settings = store("settings"), nowPlaying = store("now_playing"), sync = store("sync")) }
                single<CatalogAssets> { FolderCatalog(catalogDir) }
                single<ImageTranscoder> { transcoder }
                single<DeviceModel> { FixedDeviceName(deviceName) }
                single<SyncFolderOpener> { DirectoryFolderOpener() }
                single<UpdateNotifier> { NoUpdateNotifier }
                single<AudioCapture> { JvmAudioCapture() }
                single<BackgroundWork> { DesktopBackgroundWork(scope, get(), { get<LastfmManager>() }, { get<com.ilsecondodasinistra.discography.core.data.moods.MoodManager>() }) }
                single<PeriodicSync> { DesktopPeriodicSync(scope) { get<SyncManager>() } }
            },
        )
    }

    val koin: Koin get() = koinApp.koin

    init {
        // Images of the records added from the app live next to the app's own files, like Android's filesDir/added.
        CatalogImages.filesRoot = File(dataDir, "files")
        // The bundled images are read from the catalog folder (Android reads them from its assets).
        CatalogImages.catalogRoot = catalogDir
    }

    /** Adds Koin modules defined above this layer (the feature modules' ViewModels). */
    fun loadModules(vararg modules: org.koin.core.module.Module) = koin.loadModules(modules.toList())

    val collection: CollectionRepository get() = koin.get()
    val preferences: UserPreferencesRepository get() = koin.get()
    val listening: ListeningRepository get() = koin.get()
    val wishlist: WishlistRepository get() = koin.get()
    val purchases: PurchaseRepository get() = koin.get()
    val market: MarketRepository get() = koin.get()
    val quiz: QuizRepository get() = koin.get()
    val liveOverrides: LiveOverrideRepository get() = koin.get()
    val seeder: CatalogSeeder get() = koin.get()
    val addedRecords: AddedRecordsRepository get() = koin.get()
    val nowPlaying: NowPlayingController get() = koin.get()
    val syncSettings: SyncSettingsRepository get() = koin.get()
    val adder: ReleaseAdder get() = koin.get()
    val backup: ListeningBackupManager get() = koin.get()
    val sync: SyncController get() = koin.get()
    val syncManager: SyncManager get() = koin.get()

    private val maintenance: AddedRecordsMaintenance get() = koin.get()
    private val jobs: DesktopBackgroundWork get() = koin.get<BackgroundWork>() as DesktopBackgroundWork

    internal suspend fun runLookupsForTest(attempt: Int): String = maintenance.lookUpAll(attempt).name

    internal suspend fun pendingLookupsForTest(): Map<String, Int> = mapOf(
        "artists" to addedRecords.artistsToLookUp(), "dates" to addedRecords.originalDatesToLookUp(), "credits" to addedRecords.creditsToLookUp(),
        "mainCredits" to addedRecords.mainCreditsToLookUp(), "live" to addedRecords.liveToLookUp(), "weights" to addedRecords.weightsToLookUp(),
    ).filterValues { it > 0 }

    /** Seeds the catalog if needed, then starts the background work (sync watcher, lookups for the added records). */
    suspend fun start(): Boolean {
        val seeded = seeder.ensureSeeded()
        sync.start(scope)
        sync.onAppOpened()
        koin.get<LastfmAutoUpdate>().start(scope)
        koin.get<com.ilsecondodasinistra.discography.core.data.moods.MoodManager>().startLater()
        jobs.enqueueArtistOrigin()
        if (addedRecords.pendingImages() > 0) jobs.enqueueAddedImages(replace = false)
        return seeded
    }

    /** Stops every job (they would use the databases after they are closed: SQLite is native code) and closes the databases. */
    fun close() {
        runBlocking {
            jobs.stop()
            adder.stopBackground()
            koin.get<LastfmAutoUpdate>().stop()
            koin.get<com.ilsecondodasinistra.discography.core.data.moods.MoodManager>().stop()
        }
        koin.get<DiscographyDatabase>().close()
        koin.get<UserCatalogDatabase>().close()
        koin.get<ListeningDatabase>().close()
        koin.get<LastfmDatabase>().close()
    }
}

/** Runs the background jobs in the application's scope; a job that wants to try again waits and goes on (up to the same attempts as Android). */
internal class DesktopBackgroundWork(
    private val scope: CoroutineScope,
    private val maintenance: AddedRecordsMaintenance,
    private val lastfmManager: () -> LastfmManager,
    private val moodManager: () -> com.ilsecondodasinistra.discography.core.data.moods.MoodManager,
) : BackgroundWork {
    private var images: Job? = null
    private var origin: Job? = null
    private var lastfm: Job? = null
    private var lastfmLoop: Job? = null

    override fun enqueueAddedImages(replace: Boolean) {
        if (!replace && images?.isActive == true) return
        images?.cancel()
        images = scope.launch { retrying(1) { maintenance.restoreImages(it, NoJobProgress) } }
    }

    suspend fun stop() {
        images?.cancelAndJoin()
        origin?.cancelAndJoin()
        lastfmLoop?.cancelAndJoin()
        lastfm?.cancelAndJoin()
    }

    override fun enqueueLastfm(manual: Boolean) {
        if (lastfm?.isActive == true) return
        // No notification on the desktop: the Settings row shows the progress. A failed update is tried again by the next one.
        lastfm = scope.launch { lastfmManager().update(manual) }
    }

    override fun enqueueMoods(manual: Boolean) {
        moodManager().start()
    }

    override fun keepLastfmScheduled(enabled: Boolean) {
        lastfmLoop?.cancel()
        if (!enabled) {
            lastfm?.cancel()
            return
        }
        lastfmLoop = scope.launch {
            while (true) {
                delay(LASTFM_EVERY_MS)
                enqueueLastfm(manual = false)
            }
        }
    }

    override fun enqueueArtistOrigin(replace: Boolean) {
        if (origin?.isActive == true) {
            if (!replace) return
            origin?.cancel()
        }
        origin = scope.launch { retrying(5) { maintenance.lookUpAll(it) } }
    }

    private suspend fun retrying(delayMinutes: Long, run: suspend (attempt: Int) -> JobOutcome) {
        var attempt = 0
        while (run(attempt) == JobOutcome.Retry) {
            attempt++
            delay(delayMinutes * 60_000L * (1L shl minOf(attempt, 4)))
        }
    }

    private companion object {
        /** While the desktop app is open the Last.fm history is updated every hour (Android has WorkManager's 12 hours). */
        const val LASTFM_EVERY_MS = 60 * 60_000L
    }
}

/** The background sync round every so often (Android uses WorkManager for it). */
internal class DesktopPeriodicSync(private val scope: CoroutineScope, private val manager: () -> SyncManager) : PeriodicSync {
    private var job: Job? = null

    override fun keepScheduled(ready: Boolean, intervalMillis: Long) {
        job?.cancel()
        if (!ready) return
        job = scope.launch {
            while (true) {
                delay(intervalMillis)
                manager().sync(SyncTrigger.Periodic)
            }
        }
    }
}
