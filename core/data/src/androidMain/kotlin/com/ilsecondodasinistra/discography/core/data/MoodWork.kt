package com.ilsecondodasinistra.discography.core.data

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ilsecondodasinistra.discography.core.data.moods.MoodManager
import com.ilsecondodasinistra.discography.core.data.moods.MoodOutcome
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * The moods of the records (MusicBrainz tags): a long job (about a second and a half a release), so it runs as a data-sync foreground service with the
 * persistent "N di M dischi" notification and a cancel button, like the Discogs prices. Resumable: a run asks only the releases not asked yet.
 */
object MoodWork {
    private const val NAME = "moods"

    /** [manual] (the Settings button) replaces a queued job and starts at once; the quiet one never disturbs a running job. */
    fun enqueue(context: Context, manual: Boolean) {
        val request = OneTimeWorkRequestBuilder<MoodWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(NAME, if (manual) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, request)
    }
}

internal object MoodEntryPoint : KoinComponent {
    fun manager(): MoodManager = get()
}

class MoodWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val manager = MoodEntryPoint.manager()
        val pending = manager.pending()
        if (pending == 0) return Result.success()
        progress.ensureChannel()
        progress.cancelIntent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
        // A retry may start with the app in the background, where Android 12+ refuses a foreground service: it then goes on as a plain job.
        try {
            setForeground(progress.foregroundInfo(0, pending))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Not in foreground: ${e.message}")
        }
        return try {
            val outcome = coroutineScope {
                val watcher = launch {
                    manager.status.collect { status ->
                        val total = status.total.coerceAtLeast(1)
                        progress.show(status.done.coerceAtMost(total), total)
                    }
                }
                try {
                    manager.refresh()
                } finally {
                    watcher.cancel()
                }
            }
            when (outcome) {
                MoodOutcome.Done -> Result.success()
                // MusicBrainz said "later": the run goes on from where it got.
                MoodOutcome.Unreachable -> if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
            }
        } finally {
            progress.cancel()
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        progress.ensureChannel()
        return progress.foregroundInfo(0, 0)
    }

    private val progress = ProgressNotification(
        applicationContext, "moods", 4110,
        R.string.core_data_channel_moods, R.string.core_data_channel_moods_description, R.string.core_data_moods_title,
        progressText = R.string.core_data_moods_progress, cancelLabel = R.string.core_data_moods_cancel,
    )

    private companion object {
        const val TAG = "MoodWork"
        const val MAX_ATTEMPTS = 6
    }
}
