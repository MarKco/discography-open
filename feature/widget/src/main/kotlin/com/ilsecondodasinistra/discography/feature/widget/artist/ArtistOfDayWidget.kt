package com.ilsecondodasinistra.discography.feature.widget.artist

import com.ilsecondodasinistra.discography.feature.widget.widgetSurface
import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Box
import androidx.glance.layout.Spacer
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import com.ilsecondodasinistra.discography.feature.widget.CoverImage
import com.ilsecondodasinistra.discography.feature.widget.EmptyWidget
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import com.ilsecondodasinistra.discography.feature.widget.widgetRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** One artist per day (deterministic from the date), with photo and some covers. */
class ArtistOfDayWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = context.widgetRepository()
        val candidates = repository.artistsWithPhoto(minRecords = 2).ifEmpty { repository.artistsWithPhoto(minRecords = 1) }
        val pick = candidates.takeIf { it.isNotEmpty() }?.let {
            val day = LocalDate.now().toEpochDay()
            it[((day * 2_654_435_761L) and Long.MAX_VALUE).rem(it.size).toInt()]
        }
        val covers = pick?.let { p ->
            repository.observeArtistAppearances(p.artist.id).first().filter { it.isMainArtist }.map { it.record }
        }.orEmpty()
        provideContent {
            GlanceTheme {
                val context = LocalContext.current
                if (pick == null) {
                    EmptyWidget(context.getString(R.string.widget_empty))
                    return@GlanceTheme
                }
                val size = LocalSize.current
                val photo = (size.height - 24.dp).coerceAtMost(120.dp)
                Row(
                    GlanceModifier
                        .widgetSurface(12.dp)
                        .clickable(actionStartActivity(WidgetDeepLink.artist(context, pick.artist.id))),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoverImage(pick.artist.imagePath, GlanceModifier.size(photo).cornerRadius(photo / 2))
                    Spacer(GlanceModifier.width(14.dp))
                    Column(GlanceModifier.defaultWeight()) {
                        WidgetText(context.getString(R.string.widget_artist_name).uppercase(), size = 10.sp, color = GlanceTheme.colors.primary, bold = true)
                        WidgetText(pick.artist.name, size = 18.sp, bold = true, maxLines = 2)
                        WidgetText(
                            context.resources.getQuantityString(R.plurals.widget_artist_records, pick.recordCount, pick.recordCount),
                            size = 12.sp,
                            color = GlanceTheme.colors.onSurfaceVariant,
                        )
                        val thumbs = ((size.width - photo - 60.dp) / 42.dp).toInt().coerceIn(0, 5)
                        if (thumbs > 0 && size.height >= 110.dp) {
                            Spacer(GlanceModifier.height(8.dp))
                            // One child per cover (the gap is padding, not a Spacer): Glance allows 10 per Row.
                            Row {
                                covers.take(thumbs).forEach { record ->
                                    Box(GlanceModifier.padding(end = 6.dp)) {
                                        CoverImage(
                                            record.cover?.thumbPath,
                                            GlanceModifier.size(36.dp).cornerRadius(6.dp)
                                                .clickable(actionStartActivity(WidgetDeepLink.record(context, record.key))),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class ArtistOfDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ArtistOfDayWidget()
}
