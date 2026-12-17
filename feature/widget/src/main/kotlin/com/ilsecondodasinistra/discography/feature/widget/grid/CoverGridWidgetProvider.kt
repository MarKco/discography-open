package com.ilsecondodasinistra.discography.feature.widget.grid

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink

/**
 * Cover grid on classic RemoteViews + [CoverGridWidgetService]: the launcher asks for items
 * while scrolling, so the whole collection fits (Glance would send every item at once and
 * overflow the binder transaction).
 */
class CoverGridWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { update(context, manager, it) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { GridConfig.delete(context, it) }
    }

    companion object {

        fun update(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_grid).apply {
                val service = Intent(context, CoverGridWidgetService::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    .setData(Uri.parse("discography-grid://$widgetId"))
                @Suppress("DEPRECATION")
                setRemoteAdapter(R.id.grid, service)
                setEmptyView(R.id.grid, R.id.grid_empty)
                // Items only fill in the deep link data URI.
                val template = WidgetDeepLink.home(context).setData(null)
                setPendingIntentTemplate(
                    R.id.grid,
                    PendingIntent.getActivity(
                        context, widgetId, template,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                    ),
                )
                setOnClickPendingIntent(
                    R.id.grid_header,
                    PendingIntent.getActivity(
                        context, -widgetId - 1, WidgetDeepLink.home(context),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
            }
            manager.updateAppWidget(widgetId, views)
            manager.notifyAppWidgetViewDataChanged(widgetId, R.id.grid)
        }

        /** Redraws every grid (e.g. after the catalog was reseeded). */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, CoverGridWidgetProvider::class.java))
                .forEach { update(context, manager, it) }
        }
    }
}
