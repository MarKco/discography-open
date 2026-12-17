package com.ilsecondodasinistra.discography

import android.app.Application
import android.util.Log
import android.widget.Toast
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.context.startKoin
import com.ilsecondodasinistra.discography.core.data.AddedImagesWork
import com.ilsecondodasinistra.discography.core.data.ArtistOriginWork
import com.ilsecondodasinistra.discography.core.data.AddedRecordsRepository
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.WishlistRepository
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmAutoUpdate
import com.ilsecondodasinistra.discography.core.data.sync.SyncController
import com.ilsecondodasinistra.discography.feature.widget.WidgetUpdates
import com.ilsecondodasinistra.discography.core.model.CatalogImages
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DiscographyApplication : Application(), KoinComponent {

    val listening: ListeningRepository by inject()

    val collection: CollectionRepository by inject()

    val addedRecords: AddedRecordsRepository by inject()

    val wishlist: WishlistRepository by inject()

    val preferences: UserPreferencesRepository by inject()

    val sync: SyncController by inject()

    val lastfmAutoUpdate: LastfmAutoUpdate by inject()

    val background: com.ilsecondodasinistra.discography.core.data.BackgroundWork by inject()

    /**
     * Background work of the process. An error here (a database that can't be opened…) is logged:
     * crashing would hit every start, widgets and workers included.
     */
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main + CoroutineExceptionHandler { _, e -> Log.e(TAG, "Background work failed", e) },
    )

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@DiscographyApplication)
            modules(appModules())
        }
        CatalogImages.filesRoot = filesDir
        WidgetUpdates.schedule(this)
        // Watches the user data for the folder sync (does nothing while the sync is off).
        sync.start(scope)
        // The Last.fm history stays up to date by itself while the statistics include it (never starts the first download).
        lastfmAutoUpdate.start(scope)
        // Moods of the records: Discogs gives them at once, MusicBrainz's tags refine them in the background.
        scope.launch {
            kotlinx.coroutines.delay(60_000)
            background.enqueueMoods(manual = false)
        }
        // Images of records restored from a backup that couldn't be downloaded yet.
        scope.launch {
            if (addedRecords.pendingImages() > 0) AddedImagesWork.enqueue(this@DiscographyApplication, replace = false)
            // Nationality, type and years of the artists of added records (nothing to do once all were asked).
            ArtistOriginWork.enqueue(this@DiscographyApplication)
        }
        // Listening history edited in the app (mark as listened, delete, import): redraw the widgets.
        scope.launch {
            listening.observeListens().drop(1).debounce(1_500).collect { WidgetUpdates.refreshListening(this@DiscographyApplication) }
        }
        // Records removed or brought back (the catalog seed included): redraw the widgets.
        scope.launch {
            collection.observeRecordCount().distinctUntilChanged().drop(1).debounce(1_500)
                .collect { WidgetUpdates.refreshAll(this@DiscographyApplication) }
        }
        // A record on the turntable (also from a widget or the notification) or marked as listened leaves Wish-listening: say so.
        scope.launch {
            wishlist.granted.collect { title ->
                if (preferences.preferences.first().wishlistEnabled) {
                    Toast.makeText(this@DiscographyApplication, getString(R.string.wishlist_granted, title), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private companion object {
        const val TAG = "Discography"
    }
}
