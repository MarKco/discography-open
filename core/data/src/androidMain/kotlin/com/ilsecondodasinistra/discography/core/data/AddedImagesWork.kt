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
 * Downloads the images of the records restored from a backup, one release at a time (paced for the
 * Discogs rate limit), with a progress notification. A plain worker, not a foreground service: when the
 * system stops it, the next run continues with what is still pending.
 */
object AddedImagesWork {
    private const val NAME = "added-images"

    /** [replace]: restart a running job (new records are pending); false keeps it. */
    fun enqueue(context: Context, replace: Boolean = true) {
        val request = OneTimeWorkRequestBuilder<AddedImagesWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(NAME, if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, request)
    }
}

internal object AddedImagesEntryPoint : KoinComponent {
    fun maintenance(): AddedRecordsMaintenance = get()
    fun addedRecords(): AddedRecordsRepository = get()}

class AddedImagesWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val entry = AddedImagesEntryPoint
        // Nothing to download: no notification either.
        if (entry.addedRecords().pendingKeys().isEmpty()) return Result.success()
        val progress = ProgressNotification(
            applicationContext, "added_images", 4107,
            R.string.core_data_channel_images, R.string.core_data_channel_images_description, R.string.core_data_images_title,
        )
        progress.ensureChannel()
        val outcome = entry.maintenance().restoreImages(runAttemptCount, object : JobProgress {
            override fun show(done: Int, total: Int) = progress.show(done, total)
            override fun cancel() = progress.cancel()
        })
        return if (outcome == JobOutcome.Retry) Result.retry() else Result.success()
    }
}
