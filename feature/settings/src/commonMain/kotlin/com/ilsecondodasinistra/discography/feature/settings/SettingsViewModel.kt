package com.ilsecondodasinistra.discography.feature.settings

import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.Dispatchers
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingRefresher
import com.ilsecondodasinistra.discography.core.data.BackgroundWork
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.DeletedRecord
import com.ilsecondodasinistra.discography.core.data.MarketRefresh
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.data.AddedRecordsRepository
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmManager
import com.ilsecondodasinistra.discography.core.data.moods.MoodManager
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmLogEntry
import com.ilsecondodasinistra.discography.core.data.songtexts.TranslationLog
import com.ilsecondodasinistra.discography.core.data.songtexts.TranslationLogEntry
import com.ilsecondodasinistra.discography.core.data.backup.BackupFile
import com.ilsecondodasinistra.discography.core.data.backup.ImportPreview
import com.ilsecondodasinistra.discography.core.data.backup.ListeningBackupManager
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingController
import com.ilsecondodasinistra.discography.core.data.sync.SyncConfig
import com.ilsecondodasinistra.discography.core.data.sync.SyncController
import com.ilsecondodasinistra.discography.core.data.sync.SyncDevice
import com.ilsecondodasinistra.discography.core.data.sync.SyncManager
import com.ilsecondodasinistra.discography.core.data.sync.SyncResult
import com.ilsecondodasinistra.discography.core.data.sync.SyncSettingsRepository
import com.ilsecondodasinistra.discography.core.model.OverviewStats
import com.ilsecondodasinistra.discography.core.model.DetailBlock
import com.ilsecondodasinistra.discography.core.model.HomeTab
import com.ilsecondodasinistra.discography.core.model.ShopWithCount
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val notificationEnabled: Boolean = true,
    val notificationCountdown: Boolean = false,
    val spotifyButton: Boolean = false,
    val spotifyAutoPlay: Boolean = true,
    val statsTab: Boolean = true,
    val spendingTab: Boolean = true,
    val overviewTab: Boolean = true,
    val groupStats: Boolean = false,
    val birthYear: Int = OverviewStats.DEFAULT_BIRTH_YEAR,
    val tabOrder: List<HomeTab> = HomeTab.entries,
    val hideRipOffs: Boolean = false,
    val timingHints: Boolean = true,
    val crateHaptics: Boolean = true,
    val detailOrder: List<DetailBlock> = DetailBlock.entries,
    val canNotify: Boolean = true,
    val recordCount: Int = 0,
    val listenTotal: Float = 0f,
    val importPreview: ImportPreview? = null,
    /** Added records still without images (restored from a backup, waiting for Discogs). */
    val pendingImages: Int = 0,
    /** Artists of added records MusicBrainz was never asked about. */
    val artistsToLookUp: Int = 0,
    /** Catalog records the user removed (they can be brought back). */
    val deleted: List<DeletedRecord> = emptyList(),
    /** Where records are bought, the most used first. */
    val shops: List<ShopWithCount> = emptyList(),
    val market: MarketUi = MarketUi(),
    val wishlistEnabled: Boolean = true,
    val nowPlayingLogo: Boolean = true,
    val liveBadge: Boolean = true,
    /** The folder sync (this device's own choices) and whether a round is running. */
    val sync: SyncConfig = SyncConfig(),
    val syncing: Boolean = false,
    /** What the platform says about itself: the default device name, the app version, whether sharing and notifications exist. */
    val deviceName: String = "",
    val appVersion: String? = null,
    val canShareBackup: Boolean = false,
    val hasNotifications: Boolean = true,
    val songRecognition: Boolean = true,
    val pathsTab: Boolean = true,
    val lastfm: LastfmUi = LastfmUi(),
    val flipReminder: Boolean = true,
)

/** The Discogs prices: when they were last refreshed, for how many releases, and a refresh in progress. */
data class MarketUi(
    /** False in a build without the Discogs token. */
    val available: Boolean = false,
    val lastUpdate: LocalDate? = null,
    val withValue: Int = 0,
    val refresh: MarketRefresh = MarketRefresh(),
)

sealed interface SettingsEvent {
    data object Exported : SettingsEvent
    data object ExportFailed : SettingsEvent
    data object InvalidFile : SettingsEvent
    data object ImportFailed : SettingsEvent
    data class Imported(val listens: Int, val records: Int, val purchases: Int = 0) : SettingsEvent
    data class Synced(val result: SyncResult) : SettingsEvent
}

/** The first connection to [folder], which already has the files of [devices]: waiting for the answer to "is this device one of these?". */
data class SyncPairing(val folder: String, val devices: List<SyncDevice>)

class SettingsViewModel constructor(
    importUri: String?,
    savedState: SavedStateHandle,
    private val platform: SettingsPlatform,
    private val background: BackgroundWork,
    private val preferences: UserPreferencesRepository,
    private val backup: ListeningBackupManager,
    private val controller: NowPlayingController,
    private val notifier: NowPlayingRefresher?,
    private val addedRecords: AddedRecordsRepository,
    private val purchases: PurchaseRepository,
    private val market: MarketRepository,
    private val collection: CollectionRepository,
    private val syncSettings: SyncSettingsRepository,
    private val syncController: SyncController,
    private val syncManager: SyncManager,
    private val lastfm: LastfmManager,
    private val translationLog: TranslationLog,
    private val moodManager: MoodManager,
    listening: ListeningRepository,
) : ViewModel() {

    private val syncing = MutableStateFlow(false)

    private val _pairing = MutableStateFlow<SyncPairing?>(null)

    /** Set while the first connection to a folder with other devices waits for the answer; null otherwise. */
    val pairing: StateFlow<SyncPairing?> = _pairing

    private val canNotify = MutableStateFlow(platform.canNotify())
    private val preview = MutableStateFlow<ImportPreview?>(null)
    private val events = Channel<SettingsEvent>(Channel.BUFFERED)
    val eventFlow = events.receiveAsFlow()

    private val importState = combine(
        preview,
        combine(addedRecords.observePendingImages(), addedRecords.observeArtistsToLookUp()) { images, artists -> images to artists },
        addedRecords.observeDeleted(),
        purchases.observeShopsWithCount(),
        marketUi(),
    ) { preview, pending, deleted, shops, market -> ImportState(preview, pending.first, pending.second, deleted, shops, market) }

    private fun marketUi() = combine(
        market.observeLastUpdate(),
        // Only the releases still in the collection: a removed record keeps its price history.
        combine(market.observeLatest(), collection.observeReleaseIds()) { latest, present ->
            latest.values.count { it.releaseId in present && (it.prices.isNotEmpty() || it.lowestCents != null) }
        },
        platform.marketRefresh?.observe() ?: flowOf(MarketRefresh()),
    ) { lastUpdate, withValue, refresh -> MarketUi(market.available && platform.marketRefresh != null, lastUpdate, withValue, refresh) }

    private data class ImportState(
        val preview: ImportPreview?,
        val pendingImages: Int,
        val artistsToLookUp: Int,
        val deleted: List<DeletedRecord>,
        val shops: List<ShopWithCount>,
        val market: MarketUi,
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        baseState(listening),
        syncSettings.config,
        syncing,
        combine(lastfm.status, preferences.preferences, moodManager.status) { status, prefs, moods -> LastfmUi(lastfm.hasKey, prefs.lastfmUser, status, prefs.lastfmEnabled, moods) },
    ) { base, sync, running, lastfmUi -> base.copy(lastfm = lastfmUi, sync = sync, syncing = running, deviceName = platform.deviceName, appVersion = platform.appVersion, canShareBackup = platform.canShareBackup, hasNotifications = notifier != null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private fun baseState(listening: ListeningRepository) = combine(
        preferences.preferences,
        canNotify,
        collection.observeRecordCount(),
        listening.observeTotalWeight(),
        importState,
    ) { prefs, notify, recordCount, totalWeight, import ->
        SettingsUiState(
            prefs.listeningNotification, prefs.notificationCountdown, prefs.spotifyButton, prefs.spotifyAutoPlay, prefs.statsTab, prefs.spendingTab, prefs.overviewTab, prefs.groupStats, prefs.birthYear, prefs.tabOrder, prefs.hideRipOffs, prefs.timingHints, prefs.crateHaptics, prefs.detailOrder, notify, recordCount,
            totalWeight, import.preview, import.pendingImages, import.artistsToLookUp, import.deleted, import.shops, import.market,
            wishlistEnabled = prefs.wishlistEnabled,
            pathsTab = prefs.pathsTab,
            nowPlayingLogo = prefs.nowPlayingLogo,
            liveBadge = prefs.liveBadge,
            songRecognition = prefs.songRecognition,
            flipReminder = prefs.flipReminder,
        )
    }

    init {
        // The uri stays in the saved back stack: read it once, not again after a process death.
        if (importUri != null && savedState.get<Boolean>(IMPORT_READ) != true) {
            savedState[IMPORT_READ] = true
            readImport(importUri)
        }
    }

    /** Back from the system settings: the permission may have changed. */
    fun refreshPermission() {
        canNotify.value = platform.canNotify()
        viewModelScope.launch { notifier?.refresh(controller.current()) }
    }

    fun setNotification(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setListeningNotification(enabled)
            notifier?.refresh(controller.current())
        }
    }

    fun setFlipReminder(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setFlipReminder(enabled)
            notifier?.refresh(controller.current())
        }
    }

    fun setNotificationCountdown(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setNotificationCountdown(enabled)
            notifier?.refresh(controller.current())
        }
    }

    fun setSpotifyButton(enabled: Boolean) {
        viewModelScope.launch { preferences.setSpotifyButton(enabled) }
    }

    fun setSongRecognition(enabled: Boolean) {
        viewModelScope.launch { preferences.setSongRecognition(enabled) }
    }

    fun setSpotifyAutoPlay(enabled: Boolean) {
        viewModelScope.launch { preferences.setSpotifyAutoPlay(enabled) }
    }

    fun setOverviewTab(enabled: Boolean) {
        viewModelScope.launch { preferences.setOverviewTab(enabled) }
    }

    fun setGroupStats(enabled: Boolean) {
        viewModelScope.launch { preferences.setGroupStats(enabled) }
    }

    /** Another Last.fm user: what was downloaded for the old one goes (the statistics are read again). */
    /** The master switch: off stops the background downloads (the history already downloaded stays). */
    fun setLastfmEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setLastfmEnabled(enabled) }
    }

    fun setLastfmUser(user: String) {
        viewModelScope.launch {
            val old = preferences.preferences.first().lastfmUser
            preferences.setLastfmUser(user)
            if (!old.equals(user.trim(), ignoreCase = true)) lastfm.clear()
        }
    }

    /** The first download (a notification stays on Android while it runs) or an update. */
    fun updateLastfm() { background.enqueueLastfm(manual = true) }

    fun updateMoods() = background.enqueueMoods(manual = true)

    fun clearMoods() { viewModelScope.launch { moodManager.clear() } }

    fun clearLastfm() { viewModelScope.launch { lastfm.clear() } }

    /** The log of the Last.fm updates, newest first (read only while its sheet is open). */
    val lastfmLog: StateFlow<List<LastfmLogEntry>> = lastfm.logEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Hands the log text to other apps (the clipboard on the desktop); false when that failed. */
    fun shareText(title: String, text: String): Boolean = platform.shareText(title, text)

    fun clearLastfmLog() { viewModelScope.launch { lastfm.clearLog() } }

    /** The log of the search for translations of added records, newest first (read only while its sheet is open). */
    val translationLogEntries: StateFlow<List<TranslationLogEntry>> = translationLog.entries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clearTranslationLog() { viewModelScope.launch { translationLog.clear() } }

    fun setBirthYear(year: Int) {
        viewModelScope.launch { preferences.setBirthYear(year) }
    }

    fun setPathsTab(enabled: Boolean) {
        viewModelScope.launch { preferences.setPathsTab(enabled) }
    }

    fun setStatsTab(enabled: Boolean) {
        viewModelScope.launch { preferences.setStatsTab(enabled) }
    }

    fun setSpendingTab(enabled: Boolean) {
        viewModelScope.launch { preferences.setSpendingTab(enabled) }
    }

    fun setDetailOrder(order: List<DetailBlock>) {
        viewModelScope.launch { preferences.setDetailOrder(order) }
    }

    fun setWishlistEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setWishlistEnabled(enabled) }
    }

    fun setCrateHaptics(enabled: Boolean) {
        viewModelScope.launch { preferences.setCrateHaptics(enabled) }
    }

    fun setTimingHints(enabled: Boolean) {
        viewModelScope.launch { preferences.setTimingHints(enabled) }
    }

    fun setLiveBadge(enabled: Boolean) {
        viewModelScope.launch { preferences.setLiveBadge(enabled) }
    }

    fun setNowPlayingLogo(enabled: Boolean) {
        viewModelScope.launch { preferences.setNowPlayingLogo(enabled) }
    }

    fun setHideRipOffs(enabled: Boolean) {
        viewModelScope.launch { preferences.setHideRipOffs(enabled) }
    }

    fun setTabOrder(order: List<HomeTab>) {
        viewModelScope.launch { preferences.setTabOrder(order) }
    }

    /** Brings back the catalog records removed from the collection that have these [keys]. */
    fun restoreDeleted(keys: Set<String>) {
        viewModelScope.launch { addedRecords.restoreDeleted(keys) }
    }

    /** Asks Discogs for the price of every release (~17 minutes in the background, progress in the notification). */
    fun refreshMarket() { platform.marketRefresh?.start() }

    fun createShop(name: String) {
        viewModelScope.launch { purchases.createShop(name) }
    }

    /** With the name of another shop the two are merged. */
    fun renameShop(id: Long, name: String) {
        viewModelScope.launch { purchases.renameShop(id, name) }
    }

    fun deleteShop(id: Long) {
        viewModelScope.launch { purchases.deleteShop(id) }
    }

    // -- Sincronizzazione

    /** The sync is set up: [folder] was picked with the system picker, [name] is how the other devices will call this one. */
    fun enableSync(folder: String, name: String) {
        viewModelScope.launch {
            platform.keepFolderAccess(folder)
            syncSettings.setFolder(folder)
            syncSettings.setDeviceName(name)
            // The first time, a folder with other devices in it asks who this device is (a reinstalled app takes the place of the one it was).
            val devices = if (syncManager.needsPairing()) runCatching { syncManager.otherDevices(folder) }.getOrDefault(emptyList()) else emptyList()
            if (devices.isNotEmpty()) {
                _pairing.value = SyncPairing(folder, devices)
                return@launch
            }
            syncManager.startNew(folder)
            syncSettings.setEnabled(true)
            runSync()
        }
    }

    /** "This device is [deviceId]": it takes its name, its data and its own settings (replacing the ones here). */
    fun adoptDevice(deviceId: String) {
        val found = _pairing.value ?: return
        _pairing.value = null
        viewModelScope.launch {
            syncManager.adopt(found.folder, deviceId)
            syncSettings.setEnabled(true)
            runSync()
        }
    }

    /** A new device, from scratch or with the layout of [copyLayoutOf]. */
    fun startAsNewDevice(copyLayoutOf: String?) {
        val found = _pairing.value ?: return
        _pairing.value = null
        viewModelScope.launch {
            syncManager.startNew(found.folder, copyLayoutOf)
            syncSettings.setEnabled(true)
            runSync()
        }
    }

    /** The question was dismissed: the sync stays off. */
    fun cancelPairing() {
        _pairing.value = null
    }

    /** On with a folder already chosen: one round at once (it also says whether the folder still works). */
    fun setSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            syncSettings.setEnabled(enabled)
            if (enabled) runSync()
        }
    }

    /** Another folder is another group of devices: the first round there brings its history in. */
    fun changeSyncFolder(folder: String) {
        viewModelScope.launch {
            platform.keepFolderAccess(folder)
            syncSettings.setFolder(folder)
            runSync()
        }
    }

    fun setSyncDeviceName(name: String) {
        viewModelScope.launch {
            syncSettings.setDeviceName(name)
            runSync()
        }
    }

    fun setSyncOnOpen(value: Boolean) {
        viewModelScope.launch { syncSettings.setOnOpen(value) }
    }

    fun setSyncOpenInterval(ms: Long) {
        viewModelScope.launch { syncSettings.setOpenInterval(ms) }
    }

    fun setSyncAfterChange(value: Boolean) {
        viewModelScope.launch { syncSettings.setAfterChange(value) }
    }

    fun setSyncPeriodic(ms: Long) {
        viewModelScope.launch { syncSettings.setPeriodic(ms) }
    }

    fun setNotifyChanges(value: Boolean) {
        viewModelScope.launch { syncSettings.setNotifyChanges(value) }
    }

    fun setNotifyData(value: Boolean) {
        viewModelScope.launch { syncSettings.setNotifyData(value) }
    }

    fun setNotifyPrices(value: Boolean) {
        viewModelScope.launch { syncSettings.setNotifyPrices(value) }
    }

    fun setNotifyErrors(value: Boolean) {
        viewModelScope.launch { syncSettings.setNotifyErrors(value) }
    }

    fun syncNow() {
        if (syncing.value) return
        viewModelScope.launch { runSync() }
    }

    private suspend fun runSync() {
        syncing.value = true
        try {
            // The round runs in the application's scope: leaving Settings doesn't cut it, this only waits for the outcome.
            events.send(SettingsEvent.Synced(syncController.syncNow().await()))
        } finally {
            syncing.value = false
        }
    }

    fun exportFileName() = "discography-${LocalDate.now()}.${BackupFile.EXTENSION}"

    /** Download the images of restored records now (also retried at every app start). */
    fun downloadImages() = background.enqueueAddedImages()

    /** Ask MusicBrainz now about the artists of added records that have no answer yet. */
    fun lookUpArtists() = background.enqueueArtistOrigin(replace = true)

    fun exportTo(location: String) {
        viewModelScope.launch {
            val ok = runCatching {
                withContext(Dispatchers.IO) { platform.openOutput(location).use { backup.export(it) } }
            }.isSuccess
            events.send(if (ok) SettingsEvent.Exported else SettingsEvent.ExportFailed)
        }
    }

    /** Hands the backup to other apps (Android's share sheet); only offered where [SettingsPlatform.canShareBackup]. */
    fun share(title: String) {
        viewModelScope.launch {
            val ok = platform.shareBackup(exportFileName(), title) { out -> backup.export(out) }
            if (!ok) events.send(SettingsEvent.ExportFailed)
        }
    }

    fun openNotificationSettings() = platform.openNotificationSettings()

    fun folderLabel(location: String): String = platform.folderLabel(location)

    fun readImport(location: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { platform.openInput(location).use { backup.preview(it) } }
            }.onSuccess { preview.value = it }
                .onFailure { events.send(SettingsEvent.InvalidFile) }
        }
    }

    fun confirmImport(replace: Boolean) {
        val pending = preview.value ?: return
        preview.value = null
        viewModelScope.launch {
            // The import itself can't be cancelled (see ListeningBackup.import): only its outcome is reported here.
            runCatching { backup.import(pending, replace) }
                .onSuccess { result ->
                    notifier?.refresh(controller.current())
                    events.send(SettingsEvent.Imported(result.listens, result.records, result.purchases))
                }
                .onFailure { if (it is CancellationException) throw it else events.send(SettingsEvent.ImportFailed) }
        }
    }

    fun cancelImport() {
        preview.value = null
    }

    private companion object {
        const val IMPORT_READ = "importRead"
    }
}
