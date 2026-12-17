package com.ilsecondodasinistra.discography.feature.widget.latest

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
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import com.ilsecondodasinistra.discography.feature.widget.CoverImage
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetHeader
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import com.ilsecondodasinistra.discography.feature.widget.allRecords
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The latest arrivals: a row of covers with the date they joined the collection. */
class LatestWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val latest = context.allRecords().sortedByDescending { it.dateAdded }.take(6)
        provideContent {
            GlanceTheme {
                val context = LocalContext.current
                val size = LocalSize.current
                val count = ((size.width - 16.dp) / 76.dp).toInt().coerceIn(2, 6)
                val cover = (size.width - 24.dp) / count - 8.dp
                Column(
                    GlanceModifier
                        .widgetSurface(12.dp),
                ) {
                    WidgetHeader(context.getString(R.string.widget_latest_name), GlanceModifier.padding(bottom = 8.dp))
                    Row(GlanceModifier.fillMaxWidth()) {
                        latest.take(count).forEach { record ->
                            Column(
                                GlanceModifier
                                    .padding(end = 8.dp)
                                    .clickable(actionStartActivity(WidgetDeepLink.record(context, record.key))),
                            ) {
                                CoverImage(record.cover?.thumbPath, GlanceModifier.size(cover).cornerRadius(10.dp))
                                if (size.height >= 150.dp) {
                                    WidgetText(record.title, size = 11.sp, bold = true, modifier = GlanceModifier.size(cover, 16.dp))
                                    WidgetText(formatAdded(record.dateAdded), size = 10.sp, color = GlanceTheme.colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun formatAdded(value: String) =
        runCatching { LocalDate.parse(value.take(10)).format(FORMAT) }.getOrDefault(value.take(10))

    private companion object {
        val FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)
    }
}

class LatestWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LatestWidget()
}
