package com.ilsecondodasinistra.discography.core.data

import org.koin.core.component.KoinComponent
import org.koin.core.component.get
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
import androidx.work.workDataOf
import com.ilsecondodasinistra.discography.core.data.discogs.DiscogsException
import com.ilsecondodasinistra.discography.core.data.sync.SyncSettingsRepository
import com.ilsecondodasinistra.discography.core.model.MediaCondition
import com.ilsecondodasinistra.discography.core.model.valueFor
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map


/**
 * Refreshes the Discogs prices of the whole collection, one release at a time (paced for the 60
 * requests/minute limit: ~17 minutes), with a progress notification. A plain worker, like
 * [AddedImagesWork]: when the system stops it the next run continues with the releases that still have
 * no snapshot of today. Runs as a data-sync foreground service (Doze and the 10 minute job limit would stall it). Started by hand from the settings.
 */
object MarketPricesWork {
    private const val NAME = "market-prices"
    internal const val KEY_DONE = "done"
    internal const val KEY_TOTAL = "total"

    /**
     * Starts a refresh. Replaces a job that is only queued or waiting out a retry backoff (it would otherwise
     * stay stuck); callers don't start it while it is making progress.
     */
    fun enqueue(context: Context) {
        val request = OneTimeWorkRequestBuilder<MarketPricesWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun observe(context: Context): Flow<MarketRefresh> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(NAME).map { infos ->
            val info = infos.firstOrNull { !it.state.isFinished }
            if (info == null) MarketRefresh() else MarketRefresh(
                running = true,
                done = info.progress.getInt(KEY_DONE, 0),
                total = info.progress.getInt(KEY_TOTAL, 0),
            )
        }
}

internal object MarketPricesEntryPoint : KoinComponent {
    fun market(): MarketRepository = get()
    fun collection(): CollectionRepository = get()
    fun syncSettings(): SyncSettingsRepository = get()
    fun notifier(): UpdateNotifier = get()}

/** What each release of the collection is worth now: its copies' values at their own media grade, added up (euro cents). */
private suspend fun valuePerRelease(collection: CollectionRepository, market: MarketRepository): Map<Long, Int> {
    val latest = market.observeLatest().first()
    return collection.observeSummaries().first().groupBy { it.releaseId }.mapValues { (releaseId, copies) ->
        val snapshot = latest[releaseId] ?: return@mapValues 0
        copies.sumOf { snapshot.valueFor(MediaCondition.fromDiscogs(it.mediaCondition))?.cents ?: 0 }
    }
}

class MarketPricesWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val entry = MarketPricesEntryPoint
        val repository = entry.market()
        if (!repository.available) return Result.success()
        val today = LocalDate.now()
        val pending = repository.pendingReleases(today)
        if (pending.isEmpty()) return Result.success()
        // Only read if the user wants the summary at the end.
        val notify = entry.syncSettings().current().notifyPrices
        val before = if (notify) valuePerRelease(entry.collection(), repository) else emptyMap()
        progress.ensureChannel()
        var serverErrorsInARow = 0
        // Once: a run retried after a backoff may start with the app in background, where Android 12+
        // refuses a foreground service. It then goes on as a plain job (the next run resumes if stopped).
        try {
            setForeground(progress.foregroundInfo(0, pending.size))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Not in foreground: ${e.message}")
        }
        try {
            pending.forEachIndexed { done, releaseId ->
                progress.show(done, pending.size)
                setProgress(workDataOf(MarketPricesWork.KEY_DONE to done, MarketPricesWork.KEY_TOTAL to pending.size))
                val reason = try {
                    repository.refresh(releaseId, today)
                    null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: DiscogsException) {
                    e.reason
                } catch (e: Exception) {
                    // An answer that can't be read: skip that release like a server error (several in a row = give up).
                    Log.w(TAG, "Release $releaseId skipped", e)
                    DiscogsException.Reason.Server
                }
                if (reason == DiscogsException.Reason.Server) serverErrorsInARow++ else serverErrorsInARow = 0
                if (reason != null) {
                    when (refreshFailureOutcome(reason, runAttemptCount, serverErrorsInARow)) {
                        RefreshOutcome.Stop -> return Result.success()
                        RefreshOutcome.Retry -> return Result.retry()
                        RefreshOutcome.GiveUp -> return Result.failure()
                        RefreshOutcome.Skip -> Unit
                    }
                }
            }
        } finally {
            progress.cancel()
        }
        if (notify) {
            val after = valuePerRelease(entry.collection(), repository)
            val changed = (before.keys + after.keys).count { before[it] != after[it] }
            entry.notifier().pricesUpdated(changed, after.values.sumOf { it.toLong() } - before.values.sumOf { it.toLong() })
        }
        return Result.success()
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        progress.ensureChannel()
        return progress.foregroundInfo(0, 0)
    }

    private val progress = ProgressNotification(
        applicationContext, "market_prices", 4108,
        R.string.core_data_channel_market, R.string.core_data_channel_market_description, R.string.core_data_market_title,
    )

    private companion object {
        const val TAG = "MarketPrices"
    }
}
