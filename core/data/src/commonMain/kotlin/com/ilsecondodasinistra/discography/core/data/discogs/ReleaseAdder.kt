package com.ilsecondodasinistra.discography.core.data.discogs

import com.ilsecondodasinistra.discography.core.data.BackgroundWork
import com.ilsecondodasinistra.discography.core.catalog.canonicalArtists
import com.ilsecondodasinistra.discography.core.data.AddedRecordsRepository
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.model.PurchaseEdit
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.withContext

/** A release fetched from Discogs (images already stored), waiting for the user's confirmation. */
class PreparedRelease internal constructor(internal val fetched: FetchedRelease) {
    val releaseId: Long get() = fetched.record.releaseId
    val title: String get() = fetched.record.title
    val artist: String get() = fetched.record.canonicalArtists()
    val year: Int? get() = fetched.record.originalYear ?: fetched.record.year
    val formatDisplay: String get() = fetched.record.formatDisplay
    val label: String get() = fetched.record.labelDisplay
    val catalogNumber: String get() = fetched.record.catalogNumber
    val trackCount: Int get() = fetched.record.tracklist.count { it.type == "track" }
    val coverPath: String? get() = fetched.record.images.firstOrNull()?.path

    /** Copies of this release already in the collection. */
    val ownedCount: Int get() = fetched.ownedKeys.size
}

/** Adds a release from a Discogs URL to the collection: parse, fetch + preview, then confirm or discard. */
class ReleaseAdder internal constructor(
    private val fetcher: ReleaseFetcher,
    private val images: AddedImageStore,
    private val repository: AddedRecordsRepository,
    private val purchases: PurchaseRepository,
    private val market: MarketRepository,
    private val workers: BackgroundWork,
) {
    /** Work that outlives the add screen (the first market value of a new record). */
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Stops the background work that outlived an add and waits until it is out of the databases (the desktop closes them at exit). */
    suspend fun stopBackground() {
        background.coroutineContext[kotlinx.coroutines.Job]?.cancelAndJoin()
    }

    /** False in a build without Discogs token. */
    val available: Boolean get() = fetcher.available

    fun parse(text: String): DiscogsRef? = DiscogsRef.parse(text)

    /** Throws [DiscogsException] when Discogs can't be reached or doesn't know the release. */
    suspend fun prepare(ref: DiscogsRef): PreparedRelease {
        val fetched = fetcher.fetch(ref)
        return try {
            PreparedRelease(images.download(fetched))
        } catch (e: CancellationException) {
            // Left while the images were downloading: don't leave them behind.
            withContext(NonCancellable) { repository.discard(fetched.record.releaseId) }
            throw e
        }
    }

    /**
     * Adds the release and returns the key of the new record. [purchase] (where, when and for how much it was
     * bought) is saved with it when given. What Discogs says the release is worth is asked right away, in the
     * background (a slow network must not keep "Aggiungi" spinning), so that the record has a market value without
     * waiting for the next refresh; if Discogs doesn't answer it comes later.
     */
    suspend fun add(release: PreparedRelease, purchase: PurchaseEdit? = null): String = withContext(NonCancellable) {
        val record = release.fetched.record
        val key = repository.add(record, release.fetched.artists)
        if (purchase != null) purchases.save(key, record.releaseId, record.dateAdded, purchase)
        background.launch { runCatching { market.refresh(record.releaseId, LocalDate.now()) } }
        // An artist MusicBrainz couldn't be asked about right now is retried in the background.
        workers.enqueueArtistOrigin()
        workers.enqueueMoods(manual = false)
        key
    }

    /** The user changed their mind: drops the downloaded images. */
    suspend fun discard(release: PreparedRelease) = withContext(NonCancellable) { repository.discard(release.releaseId) }
}
