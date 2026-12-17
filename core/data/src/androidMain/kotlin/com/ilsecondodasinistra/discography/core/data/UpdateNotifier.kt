package com.ilsecondodasinistra.discography.core.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import com.ilsecondodasinistra.discography.core.data.sync.SyncChange
import com.ilsecondodasinistra.discography.core.data.sync.SyncKinds
import com.ilsecondodasinistra.discography.core.model.formatEuro
import kotlin.math.abs

/**
 * The local notifications about news: what other devices changed (sync), what MusicBrainz and Discogs added to the records, the
 * result of a prices refresh, a sync that doesn't work. Each one has its own channel and its own switch in Settings (all off by default):
 * the callers check the switch, this class only posts, and only when the system lets the app notify (the permission may be missing).
 * Nothing here is ongoing or loud: the news can wait in the shade.
 */
internal class AndroidUpdateNotifier constructor(private val context: Context) : UpdateNotifier {
    private val manager = context.getSystemService(NotificationManager::class.java)

    /** One notification per device that changed something, plus a summary of the group (a newer one of the same device replaces the old). */
    override fun syncChanges(changes: List<SyncChange>) {
        if (changes.isEmpty() || !canNotify()) return
        ensureChannel(CHANNEL_SYNC, R.string.core_data_channel_sync_changes, R.string.core_data_channel_sync_changes_description, NotificationManager.IMPORTANCE_DEFAULT)
        val byDevice = changes.groupBy { it.deviceId }
        for ((deviceId, own) in byDevice) {
            val name = own.first().deviceName.ifBlank { context.getString(R.string.core_data_notif_sync_unknown_device) }
            val lines = syncLines(own)
            val style = NotificationCompat.InboxStyle()
            lines.forEach { style.addLine(it) }
            val title = context.resources.getQuantityString(R.plurals.core_data_notif_sync_title, own.size, name, own.size)
            manager.notify(
                deviceId, ID_SYNC,
                base(CHANNEL_SYNC).setContentTitle(title).setContentText(lines.joinToString(" · ")).setStyle(style)
                    .setSmallIcon(android.R.drawable.stat_notify_sync).setGroup(GROUP_SYNC).build(),
            )
        }
        val summary = context.resources.getQuantityString(R.plurals.core_data_notif_sync_summary, changes.size, changes.size)
        manager.notify(
            ID_SYNC_SUMMARY,
            base(CHANNEL_SYNC).setContentTitle(summary).setSmallIcon(android.R.drawable.stat_notify_sync)
                .setGroup(GROUP_SYNC).setGroupSummary(true).build(),
        )
    }

    /** One line per kind of data: "3 ascolti", "1 disco aggiunto" (what an incoming deletion means depends on the kind). */
    private fun syncLines(changes: List<SyncChange>): List<String> {
        fun count(kind: String, deleted: Boolean? = null) = changes.count { it.kind == kind && (deleted == null || it.deleted == deleted) }
        fun line(@PluralsRes plural: Int, n: Int) = n.takeIf { it > 0 }?.let { context.resources.getQuantityString(plural, it, it) }
        return listOfNotNull(
            line(R.plurals.core_data_notif_listens, count(SyncKinds.LISTEN)),
            line(R.plurals.core_data_notif_wishlist, count(SyncKinds.WISHLIST)),
            line(R.plurals.core_data_notif_purchases, count(SyncKinds.PURCHASE)),
            // A record that was already here and got its images or data from the other device is not a new one.
            line(R.plurals.core_data_notif_added, changes.count { it.kind == SyncKinds.ADDED && !it.deleted && !it.update }),
            line(R.plurals.core_data_notif_added_removed, count(SyncKinds.ADDED, deleted = true)),
            line(R.plurals.core_data_notif_removed, count(SyncKinds.REMOVED, deleted = false)),
            line(R.plurals.core_data_notif_restored, count(SyncKinds.REMOVED, deleted = true)),
            line(R.plurals.core_data_notif_quiz, count(SyncKinds.QUIZ)),
            line(R.plurals.core_data_notif_market, count(SyncKinds.MARKET)),
            line(R.plurals.core_data_notif_settings, count(SyncKinds.SETTING)),
        )
    }

    /** What the job that completes the added records found. Nothing is posted when it found nothing. */
    override fun dataUpdated(update: DataUpdate) {
        if (update.total == 0 || !canNotify()) return
        ensureChannel(CHANNEL_DATA, R.string.core_data_channel_data_updates, R.string.core_data_channel_data_updates_description, NotificationManager.IMPORTANCE_LOW)
        fun line(@PluralsRes plural: Int, n: Int) = n.takeIf { it > 0 }?.let { context.resources.getQuantityString(plural, it, it) }
        val lines = listOfNotNull(
            line(R.plurals.core_data_notif_data_artists, update.artists),
            line(R.plurals.core_data_notif_data_dates, update.originalDates),
            line(R.plurals.core_data_notif_data_credits, update.credits),
            line(R.plurals.core_data_notif_data_main_credits, update.mainCredits),
            line(R.plurals.core_data_notif_data_images, update.images),
        )
        val style = NotificationCompat.InboxStyle()
        lines.forEach { style.addLine(it) }
        manager.notify(
            ID_DATA,
            base(CHANNEL_DATA).setContentTitle(context.getString(R.string.core_data_notif_data_title))
                .setContentText(lines.joinToString(" · ")).setStyle(style)
                .setSmallIcon(android.R.drawable.stat_notify_sync_noanim).build(),
        )
    }

    /** The end of a prices refresh: how many records changed value and by how much the collection did (euro cents, signed). */
    override fun pricesUpdated(changed: Int, collectionDeltaCents: Long) {
        if (!canNotify()) return
        ensureChannel(CHANNEL_PRICES, R.string.core_data_channel_price_updates, R.string.core_data_channel_price_updates_description, NotificationManager.IMPORTANCE_LOW)
        val text = if (changed == 0) {
            context.getString(R.string.core_data_notif_prices_none)
        } else {
            val sign = if (collectionDeltaCents >= 0) "+" else "−"
            val delta = sign + formatEuro(abs(collectionDeltaCents).coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
            context.resources.getQuantityString(R.plurals.core_data_notif_prices_text, changed, changed, delta)
        }
        manager.notify(
            ID_PRICES,
            base(CHANNEL_PRICES).setContentTitle(context.getString(R.string.core_data_notif_prices_title)).setContentText(text)
                .setSmallIcon(android.R.drawable.stat_notify_sync_noanim).build(),
        )
    }

    /** The sync doesn't work: the folder is out of reach, or it failed again and again. */
    override fun syncError(folderUnavailable: Boolean) {
        if (!canNotify()) return
        ensureChannel(CHANNEL_ERRORS, R.string.core_data_channel_sync_errors, R.string.core_data_channel_sync_errors_description, NotificationManager.IMPORTANCE_DEFAULT)
        val text = context.getString(if (folderUnavailable) R.string.core_data_notif_error_folder else R.string.core_data_notif_error_failed)
        manager.notify(
            ID_ERROR,
            base(CHANNEL_ERRORS).setContentTitle(context.getString(R.string.core_data_notif_error_title)).setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text)).setSmallIcon(android.R.drawable.stat_notify_error).build(),
        )
    }

    /** The folder holds conflict copies (two devices wrote the same file): how many. The files stay where they are. */
    override fun syncConflicts(count: Int) {
        if (!canNotify()) return
        ensureChannel(CHANNEL_ERRORS, R.string.core_data_channel_sync_errors, R.string.core_data_channel_sync_errors_description, NotificationManager.IMPORTANCE_DEFAULT)
        val text = context.resources.getQuantityString(R.plurals.core_data_notif_conflicts_text, count, count)
        manager.notify(
            ID_CONFLICTS,
            base(CHANNEL_ERRORS).setContentTitle(context.getString(R.string.core_data_notif_conflicts_title)).setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text)).setSmallIcon(android.R.drawable.stat_notify_error).build(),
        )
    }

    /** No conflict copy is left: the notice goes away. */
    override fun clearSyncConflicts() = manager.cancel(ID_CONFLICTS)

    private fun canNotify() = manager.areNotificationsEnabled()

    private fun base(channel: String): NotificationCompat.Builder {
        val builder = NotificationCompat.Builder(context, channel).setAutoCancel(true).setOnlyAlertOnce(true).setShowWhen(true)
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
            builder.setContentIntent(
                PendingIntent.getActivity(context, 0, launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            )
        }
        return builder
    }

    private fun ensureChannel(id: String, @StringRes name: Int, @StringRes description: Int, importance: Int) {
        if (manager.getNotificationChannel(id) != null) return
        manager.createNotificationChannel(
            NotificationChannel(id, context.getString(name), importance).apply { this.description = context.getString(description) },
        )
    }

    private companion object {
        const val CHANNEL_SYNC = "sync_changes"
        const val CHANNEL_DATA = "data_updates"
        const val CHANNEL_PRICES = "price_updates"
        const val CHANNEL_ERRORS = "sync_errors"
        const val GROUP_SYNC = "sync_changes_group"
        const val ID_SYNC = 4201
        const val ID_SYNC_SUMMARY = 4202
        const val ID_DATA = 4203
        const val ID_PRICES = 4204
        const val ID_ERROR = 4205
        const val ID_CONFLICTS = 4206
    }
}
