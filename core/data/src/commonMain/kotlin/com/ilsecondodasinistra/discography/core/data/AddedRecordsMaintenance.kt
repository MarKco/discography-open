package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.data.discogs.DiscogsException
import com.ilsecondodasinistra.discography.core.data.songtexts.AddedSongTexts
import com.ilsecondodasinistra.discography.core.data.sync.SyncSettingsRepository
import kotlin.coroutines.cancellation.CancellationException

/** Progress of a job that takes a while (Android: a notification; desktop: nothing). */
internal interface JobProgress {
    fun show(done: Int, total: Int)
    fun cancel()
}

internal object NoJobProgress : JobProgress {
    override fun show(done: Int, total: Int) = Unit
    override fun cancel() = Unit
}

/** Whether a background job is done or wants to be run again later (the platform decides when: WorkManager backoff, a timer). */
internal enum class JobOutcome { Done, Retry }

/**
 * The background work on the records added from the app, shared by the Android workers and the desktop: what MusicBrainz and Discogs
 * can tell about them (artists, first release dates, credits, live, weight) and the images of the records that came from a backup or
 * another device. The platform only schedules these and passes in how many times a run was already attempted.
 */
internal class AddedRecordsMaintenance constructor(
    private val repository: AddedRecordsRepository,
    private val syncSettings: SyncSettingsRepository,
    private val notifier: UpdateNotifier,
    private val songTexts: AddedSongTexts,
) {
    /** Looks up everything not asked yet. Silent unless the user wants to know about news (Settings). */
    suspend fun lookUpAll(attempt: Int): JobOutcome {
        val artists = repository.lookUpArtistOrigins()
        val dates = repository.lookUpOriginalDates()
        val credits = repository.lookUpCredits()
        // After MusicBrainz: what the pressing and MusicBrainz say wins, the original edition fills the gaps.
        val mainCredits = repository.lookUpMainCredits()
        // "Live": silent (no notification), settled by MusicBrainz's type of the release group.
        repository.lookUpLive()
        // The weight Discogs estimates (silent): until it answers the format's usual weight is used.
        repository.lookUpWeights()
        // Lyrics (LRCLIB) and notes (Genius) of the songs, last: the slowest, silent.
        songTexts.lookUp()
        // What this run found (not the records it asked about and got nothing for): told only if the user wants to know.
        if (syncSettings.current().notifyData) notifier.dataUpdated(DataUpdate(artists, dates, credits, mainCredits))
        // Anything left means MusicBrainz (or Discogs) was unreachable: try again later.
        val pending = repository.artistsToLookUp() > 0 || repository.originalDatesToLookUp() > 0 || repository.creditsToLookUp() > 0 ||
            repository.mainCreditsToLookUp() > 0 || repository.liveToLookUp() > 0 || repository.weightsToLookUp() > 0 || songTexts.pending() > 0
        return if (pending && attempt < MAX_ATTEMPTS) JobOutcome.Retry else JobOutcome.Done
    }

    /** Downloads the images of the records waiting for them, one release at a time (paced for the Discogs rate limit). */
    suspend fun restoreImages(attempt: Int, progress: JobProgress): JobOutcome {
        val keys = repository.pendingKeys()
        if (keys.isEmpty()) return JobOutcome.Done
        // A release the server can't give right now is skipped, so that the records behind it still get their images.
        var skipped = false
        var downloaded = 0
        try {
            keys.forEachIndexed { done, key ->
                progress.show(done, keys.size)
                try {
                    repository.restoreImages(key)
                    downloaded++
                } catch (e: DiscogsException) {
                    when (e.reason) {
                        DiscogsException.Reason.NotFound -> repository.giveUpImages(key)
                        // Without a token there is nothing to wait for.
                        DiscogsException.Reason.NoToken -> return JobOutcome.Done
                        // No network, or Discogs asks to slow down: stop here. The records stay pending, and the next app start asks again.
                        DiscogsException.Reason.Network, DiscogsException.Reason.RateLimited ->
                            return if (attempt < MAX_ATTEMPTS) JobOutcome.Retry else JobOutcome.Done
                        DiscogsException.Reason.Server -> skipped = true
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (attempt >= MAX_ATTEMPTS) repository.giveUpImages(key) else return JobOutcome.Retry
                }
            }
        } finally {
            progress.cancel()
            if (downloaded > 0 && syncSettings.current().notifyData) notifier.dataUpdated(DataUpdate(images = downloaded))
        }
        return if (skipped && attempt < MAX_ATTEMPTS) JobOutcome.Retry else JobOutcome.Done
    }

    companion object {
        const val MAX_ATTEMPTS = 5
    }
}
