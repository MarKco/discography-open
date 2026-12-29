package com.ilsecondodasinistra.discography.core.notifications

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.util.Log
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.paths.PathRepository
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingListener
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingRefresher
import com.ilsecondodasinistra.discography.core.model.CatalogImages
import com.ilsecondodasinistra.discography.core.model.NowPlaying
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Persistent "now playing" notification (a Live Update on Android 16+) and the alarms that
 * close the session when the record ends. No foreground service: the controller only stores
 * the start time, the notification is refreshed by a non-waking alarm once a minute and whenever the
 * screen comes back on (the alarm is deferred while the device sleeps).
 */
class NowPlayingNotifier internal constructor(
    private val context: Context,
    private val preferences: UserPreferencesRepository,
    private val paths: PathRepository,
    private val collection: CollectionRepository,
) : NowPlayingListener, NowPlayingRefresher {

    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val power = context.getSystemService(PowerManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Start of the session whose notification the user swiped away (Android 14+): it stays hidden until that record ends. */
    private val dismissed = context.getSharedPreferences("now_playing_notification", Context.MODE_PRIVATE)

    /** Updates one at a time: a refresh started before a stop must not post the stopped record again. */
    private val lock = Mutex()

    /** What is on the turntable as far as this process knows (valid once [known]). */
    @Volatile
    private var current: NowPlaying? = null

    /** The controller told this process what is playing: from then on [current] is the truth. */
    @Volatile
    private var known = false

    init {
        // The minute tick doesn't wake the device, so the progress bar can be behind when the screen
        // comes back on: refresh right then. (If the process was killed, the overdue tick does it.)
        context.registerReceiver(
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    // Unknown state (fresh process): leave the notification alone, the tick will sync it.
                    if (current == null) return
                    Log.d(TAG, "${intent.action}: refreshing the progress")
                    scope.launch { refresh(current) }
                }
            },
            IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_USER_PRESENT) },
            Context.RECEIVER_NOT_EXPORTED,
        )
    }

    override suspend fun onNowPlayingChanged(nowPlaying: NowPlaying?) = lock.withLock {
        current = nowPlaying
        known = true
        // Whatever changed (another record, the side already turned, the end), the reminder on screen is about the past.
        cancelChange()
        if (nowPlaying == null) {
            alarms.cancel(receiverIntent(NowPlayingReceiver.ACTION_CHANGE))
            alarms.cancel(receiverIntent(NowPlayingReceiver.ACTION_FINISH))
            alarms.cancel(receiverIntent(NowPlayingReceiver.ACTION_TICK))
            notifications.cancel(NOTIFICATION_ID)
            // The record ran to its end (not a stop by hand): offer the next stop of the path in progress.
            val endsAt = dismissed.getLong(KEY_ENDS_AT, 0L)
            val releaseId = dismissed.getLong(KEY_RELEASE, 0L)
            dismissed.edit().remove(KEY_ENDS_AT).remove(KEY_RELEASE).apply()
            if (endsAt > 0 && System.currentTimeMillis() >= endsAt - ENDED_SLACK_MS) offerNext(releaseId)
        } else {
            notifications.cancel(NEXT_ID)
            dismissed.edit().putLong(KEY_ENDS_AT, nowPlaying.endsAt).putLong(KEY_RELEASE, nowPlaying.releaseId).apply()
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nowPlaying.endsAt, receiverIntent(NowPlayingReceiver.ACTION_FINISH))
            show(nowPlaying, System.currentTimeMillis())
        }
    }

    /**
     * Shows or updates the notification for [nowPlaying], honoring the setting and permission.
     * While a record is on, a once-a-minute refresh is kept scheduled anyway (widgets use it too).
     * Once the controller has spoken in this process its word wins over [nowPlaying], which the caller
     * may have read before a stop.
     */
    override suspend fun refresh(nowPlaying: NowPlaying?) = refresh(nowPlaying, System.currentTimeMillis())

    suspend fun refresh(nowPlaying: NowPlaying?, now: Long) = lock.withLock {
        val playing = if (known) current else nowPlaying
        current = playing
        known = true
        show(playing, now)
    }

    private suspend fun show(nowPlaying: NowPlaying?, now: Long) {
        if (nowPlaying == null || now >= nowPlaying.endsAt) {
            alarms.cancel(receiverIntent(NowPlayingReceiver.ACTION_TICK))
            alarms.cancel(receiverIntent(NowPlayingReceiver.ACTION_CHANGE))
            notifications.cancel(NOTIFICATION_ID)
            return
        }
        alarms.set(AlarmManager.RTC, now + TICK_MS, receiverIntent(NowPlayingReceiver.ACTION_TICK, scheduledAt = now + TICK_MS))
        val prefs = preferences.preferences.first()
        remindChange(nowPlaying, now, prefs.flipReminder)
        val enabled = prefs.listeningNotification
        if (!enabled || !canNotify()) {
            notifications.cancel(NOTIFICATION_ID)
            return
        }
        if (dismissed.getLong(KEY_DISMISSED, 0L) == nowPlaying.startedAt) return
        // Screen off and already shown: reposting could wake the screen, and the SCREEN_ON receiver refreshes it anyway.
        if (!power.isInteractive && notifications.activeNotifications.any { it.id == NOTIFICATION_ID }) return
        ensureChannel()
        notifications.notify(NOTIFICATION_ID, build(nowPlaying, now, prefs.notificationCountdown))
    }

    /**
     * Posts "Gira il disco" when a side has just ended, once per change, and sets the alarm for the next one. Called at every refresh too, so a tick that comes
     * right before a late alarm doesn't lose the reminder. With the app on screen its own bar asks, no notification is needed.
     */
    private suspend fun remindChange(playing: NowPlaying, now: Long, enabled: Boolean) {
        val alarm = receiverIntent(NowPlayingReceiver.ACTION_CHANGE)
        val next = playing.nextChangeStart(now)
        when {
            !enabled || next == null -> alarms.cancel(alarm)
            alarms.canScheduleExactAlarms() ->
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, alarm)
            else -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, alarm)
        }
        if (!enabled) {
            cancelChange()
            return
        }
        val index = playing.recentChangeIndex(now, CHANGE_RECENT_MS) ?: return
        val id = "${playing.startedAt}:$index"
        if (dismissed.getString(KEY_REMINDED, null) == id) return
        dismissed.edit().putString(KEY_REMINDED, id).apply()
        if (appOnScreen() || !canNotify()) return
        ensureChangeChannel()
        notifications.notify(CHANGE_ID, buildChange(playing, index))
    }

    private suspend fun buildChange(playing: NowPlaying, index: Int): Notification {
        val track = playing.side[index]
        val done = PendingIntent.getBroadcast(
            context,
            CHANGE_ID,
            Intent(context, NowPlayingReceiver::class.java).setAction(NowPlayingReceiver.ACTION_CHANGE_DONE)
                .putExtra(NowPlayingReceiver.EXTRA_STARTED_AT, playing.startedAt)
                .putExtra(NowPlayingReceiver.EXTRA_INDEX, index),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(context, CHANGE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_vinyl)
            .setContentTitle(context.getString(if (playing.isDiscChange(index)) R.string.core_notifications_flip_disc else R.string.core_notifications_flip_side))
            .setContentText(context.getString(R.string.core_notifications_flip_text, playing.title, track.position, track.title))
            .setLargeIcon(cover(playing.coverPath))
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setTimeoutAfter(CHANGE_TIMEOUT_MS)
            .setContentIntent(openRecord(playing.instanceKey))
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_notification_vinyl),
                    context.getString(R.string.core_notifications_action_flipped),
                    done,
                ).build(),
            )
            .build()
    }

    fun cancelChange() = notifications.cancel(CHANGE_ID)

    /** The app is what the user is looking at (a process that only runs a receiver has a lower importance). */
    private fun appOnScreen(): Boolean {
        val state = ActivityManager.RunningAppProcessInfo().also(ActivityManager::getMyMemoryState)
        return power.isInteractive && state.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    /** A channel of its own, with sound: unlike "In ascolto" this one is meant to be noticed, and can be silenced alone. */
    private fun ensureChangeChannel() {
        if (notifications.getNotificationChannel(CHANGE_CHANNEL_ID) != null) return
        notifications.createNotificationChannel(
            NotificationChannel(CHANGE_CHANNEL_ID, context.getString(R.string.core_notifications_channel_flip), NotificationManager.IMPORTANCE_HIGH).apply {
                description = context.getString(R.string.core_notifications_channel_flip_description)
                enableVibration(true)
                setShowBadge(false)
            },
        )
    }

    /** "Prossimo nel percorso: X" with a Metti su button, when the record that just ended is the last one played of the path in progress. */
    private suspend fun offerNext(endedReleaseId: Long) {
        val prefs = preferences.preferences.first()
        if (!prefs.listeningNotification || !canNotify()) return
        val path = paths.active() ?: return
        if (path.playedUpTo < 0 || path.releaseIds.getOrNull(path.playedUpTo) != endedReleaseId) return
        val index = path.playedUpTo + 1
        val nextId = path.releaseIds.getOrNull(index) ?: return
        val next = collection.observeSummaries().first().firstOrNull { it.releaseId == nextId } ?: return
        ensureChannel()
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_vinyl)
            .setContentTitle(context.getString(R.string.core_notifications_next_title, next.title))
            .setContentText(context.getString(R.string.core_notifications_next_text, next.artist))
            .setLargeIcon(cover(next.cover?.thumbPath))
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_RECOMMENDATION)
            .setContentIntent(openRecord(next.key))
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_notification_vinyl),
                    context.getString(R.string.core_notifications_action_play_next),
                    PendingIntent.getBroadcast(
                        context,
                        NEXT_ID,
                        Intent(context, NowPlayingReceiver::class.java).setAction(NowPlayingReceiver.ACTION_PLAY_NEXT)
                            .putExtra(NowPlayingReceiver.EXTRA_RECORD_KEY, next.key)
                            .putExtra(NowPlayingReceiver.EXTRA_PATH, path.createdAt)
                            .putExtra(NowPlayingReceiver.EXTRA_INDEX, index),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                ).build(),
            )
            .build()
        notifications.notify(NEXT_ID, notification)
    }

    fun cancelNext() = notifications.cancel(NEXT_ID)

    /** The user swiped the notification of the session started at [startedAt] away: no more of it until the next record. */
    suspend fun dismiss(startedAt: Long) = lock.withLock {
        dismissed.edit().putLong(KEY_DISMISSED, startedAt).apply()
    }

    /** POST_NOTIFICATIONS exists from Android 13: before, the app-level switch is all there is. */
    fun canNotify(): Boolean =
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            notifications.areNotificationsEnabled()

    private suspend fun build(playing: NowPlaying, now: Long, countdown: Boolean): Notification {
        val progress = (playing.progress(now) * PROGRESS_MAX).toInt()
        val minutesLeft = ((playing.remainingMs(now) + 59_999) / 60_000).toInt()
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_vinyl)
            .setContentTitle(playing.title)
            // A record put on by "Riconosci il disco" knows its tracks: "B2 · Title — Artist", moved on by the minute tick.
            .setContentText(
                playing.trackAt(now)?.let { context.getString(R.string.core_notifications_now_playing_track, it.title, playing.artist) }
                    ?: context.getString(R.string.core_notifications_now_playing_text, playing.artist),
            )
            .setLargeIcon(cover(playing.coverPath))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setWhen(playing.endsAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setContentIntent(openRecord(playing.instanceKey))
            .setDeleteIntent(receiverIntent(NowPlayingReceiver.ACTION_DISMISSED, startedAt = playing.startedAt))
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_notification_vinyl),
                    context.getString(R.string.core_notifications_action_stop),
                    receiverIntent(NowPlayingReceiver.ACTION_STOP),
                ).build(),
            )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            builder
                .setStyle(
                    Notification.ProgressStyle()
                        .setProgressSegments(listOf(Notification.ProgressStyle.Segment(PROGRESS_MAX)))
                        .setStyledByProgress(true)
                        .setProgress(progress),
                )
            // The chip shows this text as it is (refreshed by the minute tick); without it the system counts down by itself.
            if (!countdown) builder.setShortCriticalText(context.getString(R.string.core_notifications_minutes_left, minutesLeft))
            builder.extras.putBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING, true)
        } else {
            builder.setProgress(PROGRESS_MAX, progress, false)
        }
        return builder.build()
    }

    private suspend fun cover(path: String?): Icon? = path?.let {
        withContext(Dispatchers.IO) {
            runCatching {
                (CatalogImages.addedFile(it)?.inputStream() ?: context.assets.open("catalog/$it")).use { stream -> BitmapFactory.decodeStream(stream) }
            }.getOrNull()?.let(Icon::createWithBitmap)
        }
    }

    private fun ensureChannel() {
        if (notifications.getNotificationChannel(CHANNEL_ID) != null) return
        notifications.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.core_notifications_channel_now_playing),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.core_notifications_channel_now_playing_description)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            },
        )
    }

    private fun receiverIntent(action: String, scheduledAt: Long = 0L, startedAt: Long = 0L): PendingIntent = PendingIntent.getBroadcast(
        context,
        action.hashCode(),
        Intent(context, NowPlayingReceiver::class.java).setAction(action)
            .putExtra(NowPlayingReceiver.EXTRA_SCHEDULED_AT, scheduledAt)
            .putExtra(NowPlayingReceiver.EXTRA_STARTED_AT, startedAt),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Same deep link used by the widgets: `discography://record/<key>` to MainActivity. */
    private fun openRecord(key: String): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(Intent.ACTION_VIEW, Uri.parse("discography://record/${Uri.encode(key)}"))
            .setClassName(context.packageName, "com.ilsecondodasinistra.discography.MainActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private companion object {
        const val TAG = "NowPlaying"
        const val CHANNEL_ID = "now_playing"
        const val NOTIFICATION_ID = 33
        const val NEXT_ID = 34
        const val CHANGE_ID = 35
        const val CHANGE_CHANNEL_ID = "flip_record"

        /** A reminder that comes later than this after the side ended is not worth posting. */
        const val CHANGE_RECENT_MS = 120_000L
        const val CHANGE_TIMEOUT_MS = 10 * 60_000L
        const val KEY_REMINDED = "reminded_change"
        const val ENDED_SLACK_MS = 120_000L
        const val KEY_ENDS_AT = "ends_at"
        const val KEY_RELEASE = "release_id"
        const val PROGRESS_MAX = 1000
        const val TICK_MS = 60_000L
        const val KEY_DISMISSED = "dismissed_started_at"
    }
}
