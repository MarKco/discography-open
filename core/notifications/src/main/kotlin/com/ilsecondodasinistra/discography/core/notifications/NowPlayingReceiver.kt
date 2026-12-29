package com.ilsecondodasinistra.discography.core.notifications

import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.PowerManager
import android.util.Log
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingController
import com.ilsecondodasinistra.discography.core.data.paths.PathRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Notification "Interrompi ascolto" and swipe-away, end of record alarm and the once-a-minute refresh. */
class NowPlayingReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val entryPoint = NotificationsEntryPoint
        val controller = entryPoint.nowPlayingController()
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                when (intent.action) {
                    ACTION_STOP -> controller.stop()
                    ACTION_FINISH -> controller.finishIfElapsed()
                    ACTION_PLAY_NEXT -> {
                        val key = intent.getStringExtra(EXTRA_RECORD_KEY)
                        val record = key?.let { entryPoint.collection().observeRecord(it).first() }
                        if (record != null) {
                            controller.play(record)
                            entryPoint.paths().markPlayed(intent.getLongExtra(EXTRA_PATH, 0L), intent.getIntExtra(EXTRA_INDEX, -1), System.currentTimeMillis())
                        }
                        entryPoint.nowPlayingNotifier().cancelNext()
                    }
                    ACTION_DISMISSED -> entryPoint.nowPlayingNotifier().dismiss(intent.getLongExtra(EXTRA_STARTED_AT, 0L))
                    // The notifier posts the reminder and schedules the one after it.
                    ACTION_CHANGE -> entryPoint.nowPlayingNotifier().refresh(controller.current())
                    ACTION_CHANGE_DONE -> {
                        entryPoint.nowPlayingNotifier().cancelChange()
                        // Another record (or the same one put on again) may have taken the place of the one the notification was about.
                        if (controller.current()?.startedAt == intent.getLongExtra(EXTRA_STARTED_AT, 0L)) {
                            controller.confirmChange(next = intent.getIntExtra(EXTRA_INDEX, -1))
                        }
                    }
                    ACTION_TICK -> {
                        logTick(context, intent)
                        controller.finishIfElapsed()
                        entryPoint.nowPlayingNotifier().refresh(controller.current())
                        controller.tick()
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    /** Debug builds only: how late the minute tick fired, to see when updates really happen on a device. */
    private fun logTick(context: Context, intent: Intent) {
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        val scheduled = intent.getLongExtra(EXTRA_SCHEDULED_AT, 0L)
        val late = if (scheduled > 0) System.currentTimeMillis() - scheduled else -1L
        Log.d("NowPlaying", "tick fired ${late}ms after its time (device idle: ${context.getSystemService(PowerManager::class.java).isDeviceIdleMode})")
    }

    internal companion object {
        const val EXTRA_SCHEDULED_AT = "scheduled_at"
        const val EXTRA_STARTED_AT = "started_at"
        const val EXTRA_RECORD_KEY = "record_key"
        const val EXTRA_PATH = "path_created_at"
        const val EXTRA_INDEX = "path_index"
        const val ACTION_PLAY_NEXT = "com.ilsecondodasinistra.discography.action.PLAY_NEXT_STOP"

        const val ACTION_STOP = "com.ilsecondodasinistra.discography.action.STOP_LISTENING"
        const val ACTION_FINISH = "com.ilsecondodasinistra.discography.action.FINISH_LISTENING"
        const val ACTION_TICK = "com.ilsecondodasinistra.discography.action.REFRESH_LISTENING"

        /** A side ends now / the user turned the record over. */
        const val ACTION_CHANGE = "com.ilsecondodasinistra.discography.action.SIDE_ENDED"
        const val ACTION_CHANGE_DONE = "com.ilsecondodasinistra.discography.action.SIDE_CHANGED"

        /** The notification was swiped away (Android 14+ lets the user dismiss ongoing ones). */
        const val ACTION_DISMISSED = "com.ilsecondodasinistra.discography.action.NOTIFICATION_DISMISSED"
    }
}

internal object NotificationsEntryPoint : KoinComponent {
    fun nowPlayingController(): NowPlayingController = get()
    fun nowPlayingNotifier(): NowPlayingNotifier = get()
    fun collection(): CollectionRepository = get()
    fun paths(): PathRepository = get()
}
