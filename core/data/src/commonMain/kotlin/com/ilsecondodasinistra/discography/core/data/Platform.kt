package com.ilsecondodasinistra.discography.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.ilsecondodasinistra.discography.core.data.sync.SyncFolder
import java.io.File

/*
 * What the shared data layer needs from the platform. Android implements these in `androidMain` (Context, assets, WorkManager, SAF,
 * notifications, Bitmap) and Hilt provides them; the desktop implements them in `jvmMain` (files, folders, coroutines).
 */

/** The four preference files of the app: seeding state (not backed up), settings, the record on the turntable, folder sync state. */
internal class AppDataStores(
    val state: DataStore<Preferences>,
    val settings: DataStore<Preferences>,
    val nowPlaying: DataStore<Preferences>,
    val sync: DataStore<Preferences>,
)

/** The catalog shipped with the app: Android assets or a folder on disk (same layout: `catalog.json`, `version.txt`, `images/…`). */
internal interface CatalogAssets {
    /** Content of `version.txt`, null when missing. */
    suspend fun version(): String?
    suspend fun catalogJson(): String
    /** Content of `lyrics/<releaseId>.json` (position → lyrics, see `TrackLyrics`), null when the release has none. */
    suspend fun lyricsJson(releaseId: Long): String?
    /** Content of `lyrics/index.txt`: the releases that have lyrics, one id per line (empty when the catalog has none). */
    suspend fun lyricsReleaseIds(): List<Long>
    /** Content of `notes/<releaseId>.json` (position → notes, see `TrackNote`), null when the release has none. */
    suspend fun notesJson(releaseId: Long): String?
    /** Content of `notes-it/<releaseId>.json` (position → Italian texts aligned by index with the notes of `notes/<releaseId>.json`, "" = not translated), null when none. */
    suspend fun notesItJson(releaseId: Long): String?
    /** Content of `book-notes/<releaseId>.json` (position → comments from the books about that song, see `BookNote`), null when the release has none. */
    suspend fun bookNotesJson(releaseId: Long): String?
    /** Content of `translations/<releaseId>.json` (position → Italian translation laid over the lyrics, see `TrackTranslationDto`), null when the release has none. */
    suspend fun translationJson(releaseId: Long): String?

    /** Content of `books/books.json` (the commented-lyrics books, keyed by artist + title), null when the catalog has none. */
    suspend fun booksJson(): String?

    /** Releases that have a translation file. */
    suspend fun translationReleaseIds(): List<Long>
}

/** Background jobs the data layer asks for: Android = WorkManager, desktop = coroutines in the application. */
interface BackgroundWork {
    /** [replace]: restart a running job (new records are pending); false keeps it. */
    fun enqueueAddedImages(replace: Boolean = true)
    /** [replace]: ask again now even if a lookup is running (the Settings button). */
    fun enqueueArtistOrigin(replace: Boolean = false)
    /** Updates the Last.fm history now: [manual] = the Settings button (it also does the first download, with a notification on Android); otherwise a quiet update. */
    fun enqueueLastfm(manual: Boolean)
    /** Asks MusicBrainz about the releases still without mood tags ([manual] = the Settings button; Android shows a progress notification while it runs). */
    fun enqueueMoods(manual: Boolean)
    /** Keeps the quiet Last.fm update going every so often (about 12 hours on Android, hourly while the desktop app is open) while [enabled]; stops it otherwise. */
    fun keepLastfmScheduled(enabled: Boolean)
}

/** Opens the shared sync folder from the address the user picked ([SyncSettingsRepository] keeps it as plain text). */
internal fun interface SyncFolderOpener {
    fun open(location: String): SyncFolder
}

/** Keeps the periodic background sync scheduled (Android WorkManager); the desktop has none. */
internal interface PeriodicSync {
    fun keepScheduled(ready: Boolean, intervalMillis: Long)
}

/** Default name of this device in the sync folder. */
internal fun interface DeviceModel {
    fun name(): String
}

/** Converts a downloaded image to the WebP files of the added records (full image q82, thumbnail q72). */
interface ImageTranscoder {
    /** Writes [target] (quality 82) and, when [thumb] is given, a copy [thumbWidth] px wide (quality 72). Throws when [source] can't be decoded. */
    fun toWebp(source: File, target: File, thumb: File?, thumbWidth: Int)
}

/** Local notifications about news (what other devices changed, what the background lookups found, prices, sync problems). */
internal interface UpdateNotifier {
    fun syncChanges(changes: List<com.ilsecondodasinistra.discography.core.data.sync.SyncChange>)
    fun dataUpdated(update: DataUpdate)
    fun pricesUpdated(changed: Int, collectionDeltaCents: Long)
    fun syncError(folderUnavailable: Boolean)
    fun syncConflicts(count: Int)
    fun clearSyncConflicts()
}

/** What the background job that asks MusicBrainz and Discogs about the added records found, by kind of data. */
internal data class DataUpdate(
    val artists: Int = 0,
    val originalDates: Int = 0,
    val credits: Int = 0,
    val mainCredits: Int = 0,
    val images: Int = 0,
) {
    val total: Int get() = artists + originalDates + credits + mainCredits + images
}
