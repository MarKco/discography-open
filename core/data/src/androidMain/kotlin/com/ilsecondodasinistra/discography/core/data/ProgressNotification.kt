package com.ilsecondodasinistra.discography.core.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.work.ForegroundInfo

/**
 * The silent "N di M dischi" progress notification of a long background job (images of restored records, Discogs
 * prices): one channel, one notification id, a title, and the bar. [total] 0 = not known yet (indeterminate bar).
 */
internal class ProgressNotification(
    private val context: Context,
    private val channelId: String,
    private val notificationId: Int,
    @StringRes private val channelName: Int,
    @StringRes private val channelDescription: Int,
    @StringRes private val title: Int,
    /** "%1$d di %2$d …" text of the bar. */
    @StringRes private val progressText: Int = R.string.core_data_images_progress,
    /** Text when only the count is known (no total yet). */
    @StringRes private val countText: Int? = null,
    /** A button that stops the job (WorkManager's cancel intent). */
    @StringRes private val cancelLabel: Int? = null,
) {
    /** Set by the worker: what the button does. */
    var cancelIntent: android.app.PendingIntent? = null

    private val manager = context.getSystemService(NotificationManager::class.java)

    fun ensureChannel() {
        if (manager.getNotificationChannel(channelId) != null) return
        manager.createNotificationChannel(
            NotificationChannel(channelId, context.getString(channelName), NotificationManager.IMPORTANCE_LOW)
                .apply { description = context.getString(channelDescription) },
        )
    }

    fun show(done: Int, total: Int) = manager.notify(notificationId, build(done, total))

    fun cancel() = manager.cancel(notificationId)

    /** For `setForeground`: a data-sync foreground service from Android 10. */
    fun foregroundInfo(done: Int, total: Int): ForegroundInfo {
        val notification = build(done, total)
        return if (Build.VERSION.SDK_INT >= 29) {
            ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    private fun build(done: Int, total: Int): Notification =
        NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(context.getString(title))
            .apply {
                if (total > 0) setContentText(context.getString(progressText, done, total))
                else if (done > 0 && countText != null) setContentText(context.getString(countText, done))
                val cancel = cancelIntent
                if (cancel != null && cancelLabel != null) addAction(android.R.drawable.ic_menu_close_clear_cancel, context.getString(cancelLabel), cancel)
            }
            .setProgress(total, done.coerceAtMost(total), total == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .build()
}
