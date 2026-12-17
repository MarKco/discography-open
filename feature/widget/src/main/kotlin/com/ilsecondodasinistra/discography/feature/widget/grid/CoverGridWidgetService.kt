package com.ilsecondodasinistra.discography.feature.widget.grid

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.feature.widget.CatalogImageProvider
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.allRecords
import com.ilsecondodasinistra.discography.feature.widget.widgetRepository
import kotlinx.coroutines.runBlocking

class CoverGridWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        CoverGridFactory(applicationContext, intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0))
}

private class CoverGridFactory(private val context: Context, private val widgetId: Int) : RemoteViewsService.RemoteViewsFactory {

    private var records: List<RecordSummary> = emptyList()

    override fun onCreate() = Unit

    /** Runs on a binder thread: blocking is expected here. */
    override fun onDataSetChanged() {
        records = runBlocking {
            val config = GridConfig.load(context, widgetId)
            val mainArtists = if (config.artists.isEmpty()) emptyMap() else context.widgetRepository().mainArtistsByRecord()
            config.select(context.allRecords(), mainArtists)
        }
    }

    override fun getCount() = records.size

    override fun getViewAt(position: Int): RemoteViews {
        val record = records.getOrNull(position) ?: return RemoteViews(context.packageName, R.layout.widget_grid_item)
        return RemoteViews(context.packageName, R.layout.widget_grid_item).apply {
            val thumb = record.cover?.thumbPath
            if (thumb != null) {
                setImageViewUri(R.id.grid_cover, CatalogImageProvider.uri(context, thumb))
            } else {
                setImageViewResource(R.id.grid_cover, com.ilsecondodasinistra.discography.core.designsystem.R.drawable.ic_vinyl)
            }
            setContentDescription(R.id.grid_cover, "${record.artist} – ${record.title}")
            setOnClickFillInIntent(R.id.grid_cover, Intent().setData(WidgetDeepLink.record(context, record.key).data))
        }
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount() = 1
    override fun getItemId(position: Int) = records.getOrNull(position)?.key?.hashCode()?.toLong() ?: position.toLong()
    override fun hasStableIds() = true
    override fun onDestroy() = Unit
}
