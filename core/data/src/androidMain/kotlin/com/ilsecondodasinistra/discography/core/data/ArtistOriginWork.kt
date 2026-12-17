package com.ilsecondodasinistra.discography.core.data

import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Looks the artists of the added records up on MusicBrainz (nationality, type, years) once the network is there, and dates
 * the first release of the added records that don't have it yet ([AddedRecordsRepository.lookUpOriginalDates]) and their MusicBrainz
 * credits ([AddedRecordsRepository.lookUpCredits]), then the credits of the main release of the master the pressing lacks
 * ([AddedRecordsRepository.lookUpMainCredits]).
 * Silent: it is a handful of requests, one per second. Started at every app start and after an add (it does nothing
 * when every artist has been asked), and by hand from Settings.
 */
object ArtistOriginWork {
    private const val NAME = "artist-origin"

    fun enqueue(context: Context, replace: Boolean = false) {
        val request = OneTimeWorkRequestBuilder<ArtistOriginWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(NAME, if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, request)
    }
}

internal object ArtistOriginEntryPoint : KoinComponent {
    fun maintenance(): AddedRecordsMaintenance = get()}

class ArtistOriginWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val entry = ArtistOriginEntryPoint
        return if (entry.maintenance().lookUpAll(runAttemptCount) == JobOutcome.Retry) Result.retry() else Result.success()
    }
}
