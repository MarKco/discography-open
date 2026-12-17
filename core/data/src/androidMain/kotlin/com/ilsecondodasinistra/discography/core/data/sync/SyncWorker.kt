package com.ilsecondodasinistra.discography.core.data.sync

import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ilsecondodasinistra.discography.core.data.PeriodicSync
import java.util.concurrent.TimeUnit

/** The background round: WorkManager `folder-sync`, periodic, no network needed (the folder is on the phone). */
internal class SyncWork constructor(private val context: Context) : PeriodicSync {
    private companion object { const val NAME = "folder-sync" }

    override fun keepScheduled(ready: Boolean, intervalMillis: Long) {
        val work = WorkManager.getInstance(context)
        if (!ready) {
            work.cancelUniqueWork(NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<SyncWorker>(intervalMillis, TimeUnit.MILLISECONDS).build()
        // UPDATE keeps the schedule when nothing changed and applies a new interval without waiting for the old one.
        work.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

internal object SyncEntryPoint : KoinComponent {
    fun manager(): SyncManager = get()}

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        SyncEntryPoint.manager().sync(SyncTrigger.Periodic)
        // A failed round is already told in the settings (and the notification): the schedule goes on.
        return Result.success()
    }
}
