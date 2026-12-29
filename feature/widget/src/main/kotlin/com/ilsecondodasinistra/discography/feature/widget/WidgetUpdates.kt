package com.ilsecondodasinistra.discography.feature.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ilsecondodasinistra.discography.feature.widget.artist.ArtistOfDayWidget
import com.ilsecondodasinistra.discography.feature.widget.grid.CoverGridWidgetProvider
import com.ilsecondodasinistra.discography.feature.widget.latest.LatestWidget
import com.ilsecondodasinistra.discography.feature.widget.listening.CalendarWidget
import com.ilsecondodasinistra.discography.feature.widget.listening.ForgottenWidget
import com.ilsecondodasinistra.discography.feature.widget.listening.MostPlayedWidget
import com.ilsecondodasinistra.discography.feature.widget.listening.TrendWidget
import com.ilsecondodasinistra.discography.feature.widget.listening.YearWidget
import com.ilsecondodasinistra.discography.feature.widget.nowplaying.NowPlayingWidget
import com.ilsecondodasinistra.discography.feature.widget.onthisday.OnThisDayWidget
import com.ilsecondodasinistra.discography.feature.widget.random.RandomCoverWidget
import com.ilsecondodasinistra.discography.feature.widget.stats.StatsWidget
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/** New random cover on every "Copertina a caso" widget. */
class RandomCoverWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        RandomCoverWidget.shuffle(applicationContext)
        return Result.success()
    }
}

/** Date-based widgets (on this day, artist of the day…) right after midnight. */
class DailyWidgetsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // One widget that can't be drawn must not break the chain: without the next job the dated widgets stop until the app is opened.
        try {
            WidgetUpdates.refreshAll(applicationContext)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("DailyWidgets", "Refresh failed", e)
        }
        // Aimed at the next midnight again: a periodic job would drift by every late run.
        WidgetUpdates.scheduleDaily(applicationContext, replace = true)
        return Result.success()
    }
}

/** The clock or the time zone changed: the midnight job in the queue aims at the old one, and the date may be another. */
class TimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_TIMEZONE_CHANGED || intent.action == Intent.ACTION_TIME_CHANGED) WidgetUpdates.dailyNow(context)
    }
}

object WidgetUpdates {

    /** Idempotent: call on every app start. */
    fun schedule(context: Context) {
        val workManager = WorkManager.getInstance(context)
        workManager.enqueueUniquePeriodicWork(
            "random-cover",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RandomCoverWorker>(3, TimeUnit.HOURS)
                .setInitialDelay(3, TimeUnit.HOURS)
                .build(),
        )
        // The old periodic job drifted towards the early morning: replaced by the one-time job below.
        workManager.cancelUniqueWork("daily-widgets")
        scheduleDaily(context, replace = false)
    }

    /** The date-based widgets just after the next midnight; each run schedules the following one. */
    internal fun scheduleDaily(context: Context, replace: Boolean) =
        enqueueDaily(context, Duration.between(LocalDateTime.now(), LocalDate.now().plusDays(1).atStartOfDay().plusMinutes(1)), replace)

    /** The date-based widgets now; the run aims at the next midnight by itself. */
    internal fun dailyNow(context: Context) = enqueueDaily(context, Duration.ZERO, replace = true)

    private fun enqueueDaily(context: Context, delay: Duration, replace: Boolean) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            DAILY,
            if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<DailyWidgetsWorker>()
                .setInitialDelay(delay.toMinutes(), TimeUnit.MINUTES)
                .build(),
        )
    }

    private const val DAILY = "daily-widgets-midnight"

    /** Redraws every widget, e.g. after the catalog was reseeded. */
    suspend fun refreshAll(context: Context) {
        ArtistOfDayWidget().updateAll(context)
        LatestWidget().updateAll(context)
        CoverGridWidgetProvider.updateAll(context)
        refreshListening(context) // Stats and Accadde oggi included
    }

    /** Widgets that show listening data: after a record is put on/off or the history changes. */
    suspend fun refreshListening(context: Context) {
        NowPlayingWidget().updateAll(context)
        MostPlayedWidget().updateAll(context)
        TrendWidget().updateAll(context)
        ForgottenWidget().updateAll(context)
        CalendarWidget().updateAll(context)
        YearWidget().updateAll(context)
        StatsWidget().updateAll(context)
        OnThisDayWidget().updateAll(context)
    }
}
