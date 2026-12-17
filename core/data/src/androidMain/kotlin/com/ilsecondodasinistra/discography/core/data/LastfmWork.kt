package com.ilsecondodasinistra.discography.core.data

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmManager
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmOutcome
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmProblem
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * The Last.fm history: the first download (long: a progress notification that stays, a data-sync foreground service like the Discogs prices) and the quiet updates
 * after it (a page or two, no notification), by hand from Settings or every ~12 hours when the statistics include Last.fm.
 */
object LastfmWork {
    private const val NAME = "lastfm-update"
    private const val PERIODIC = "lastfm-periodic"
    internal const val KEY_MANUAL = "manual"

    /**
     * Starts an update. By hand it replaces one that is only queued or waiting out a retry backoff (the tap would otherwise do nothing for minutes) and, if one is running,
     * starts again from where it got (the download goes on from what is stored); a quiet one never disturbs a running update.
     */
    fun enqueue(context: Context, manual: Boolean) {
        val request = OneTimeWorkRequestBuilder<LastfmWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .setInputData(workDataOf(KEY_MANUAL to manual))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(NAME, if (manual) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, request)
    }

    fun keepScheduled(context: Context, enabled: Boolean) {
        val manager = WorkManager.getInstance(context)
        if (!enabled) {
            // Switched off: the periodic job and a download in progress both stop.
            manager.cancelUniqueWork(PERIODIC)
            manager.cancelUniqueWork(NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<LastfmWorker>(12, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build())
            .setInputData(workDataOf(KEY_MANUAL to false))
            .build()
        manager.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** The notification of the Settings button's job can be cancelled from the shade. */
    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(NAME)
    }
}

internal object LastfmEntryPoint : KoinComponent {
    fun manager(): LastfmManager = get()
}

class LastfmWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val manager = LastfmEntryPoint.manager()
        val manual = inputData.getBoolean(LastfmWork.KEY_MANUAL, false)
        // Only the first download is long enough to ask for a notification; a quiet update is a page or two.
        val firstDownload = manual && !manager.isReady()
        if (firstDownload) {
            progress.ensureChannel()
            progress.cancelIntent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
            // Once: a retry may start with the app in the background, where Android 12+ refuses a foreground service; it then goes on as a plain job.
            try {
                setForeground(progress.foregroundInfo(0, 0))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Not in foreground: ${e.message}")
            }
        }
        return try {
            val outcome = coroutineScope {
                val watcher = if (firstDownload) launch {
                    manager.status.collect { status -> status.progress?.let { progress.show(it.done, it.total ?: 0) } }
                } else null
                try {
                    manager.update(manual, attempt = runAttemptCount)
                } finally {
                    watcher?.cancel()
                }
            }
            when (outcome) {
                is LastfmOutcome.Done, LastfmOutcome.Skipped -> Result.success()
                is LastfmOutcome.Failed -> when (outcome.problem) {
                    // Last.fm busy or no network: the next run goes on from where this one got (up to a few tries).
                    LastfmProblem.Busy, LastfmProblem.Network -> if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
                    LastfmProblem.NoKey, LastfmProblem.NoUser -> Result.failure()
                }
            }
        } finally {
            if (firstDownload) progress.cancel()
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        progress.ensureChannel()
        return progress.foregroundInfo(0, 0)
    }

    private val progress = ProgressNotification(
        applicationContext, "lastfm", 4109,
        R.string.core_data_channel_lastfm, R.string.core_data_channel_lastfm_description, R.string.core_data_lastfm_title,
        progressText = R.string.core_data_lastfm_progress, countText = R.string.core_data_lastfm_count, cancelLabel = R.string.core_data_lastfm_cancel,
    )

    private companion object {
        const val TAG = "LastfmWork"
        const val MAX_ATTEMPTS = 5
    }
}
