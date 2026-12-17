package com.ilsecondodasinistra.discography.feature.widget.listening

import com.ilsecondodasinistra.discography.feature.widget.widgetSurface
import com.ilsecondodasinistra.discography.core.model.startTime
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
import androidx.glance.layout.Spacer
import androidx.glance.layout.size
import androidx.glance.layout.width
import com.ilsecondodasinistra.discography.core.model.StatsGrouping
import com.ilsecondodasinistra.discography.core.model.yearInFocus
import com.ilsecondodasinistra.discography.core.model.StatsMeasure
import com.ilsecondodasinistra.discography.core.model.StatsPeriod
import com.ilsecondodasinistra.discography.core.ui.formatHours
import com.ilsecondodasinistra.discography.feature.widget.CoverImage
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import com.ilsecondodasinistra.discography.feature.widget.allListens
import com.ilsecondodasinistra.discography.feature.widget.decadeText
import com.ilsecondodasinistra.discography.feature.widget.listensText
import androidx.compose.runtime.remember
import com.ilsecondodasinistra.discography.feature.widget.collectListens
import com.ilsecondodasinistra.discography.feature.widget.statsSource
import java.time.LocalDate
import java.time.ZoneId

/**
 * The current calendar year in listens: totals, record of the year, artist and decade. Early in
 * January (fewer than 5 listens) it still shows the previous year.
 */
class YearWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val source = context.statsSource()
        val initial = context.allListens()
        provideContent {
            val listens = context.collectListens(initial)
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val year = yearInFocus(listens, today, zone)
            val stats = remember(listens, year) {
                source.stats(listens.filter { it.startTime(zone).year == year }, today)
            }
            val kpis = stats.kpis(StatsPeriod.All)
            val top = stats.records(StatsPeriod.All, StatsMeasure.Listens).firstOrNull()
            val artist = stats.topArtists(StatsPeriod.All, StatsMeasure.Listens, 1).firstOrNull()?.artist?.name
            val decade = stats.groups(StatsGrouping.Decade, StatsMeasure.Listens, StatsPeriod.All).firstOrNull()?.key?.toIntOrNull()
            GlanceTheme {
                val context = LocalContext.current
                val size = LocalSize.current
                Row(
                    GlanceModifier
                        .widgetSurface(12.dp)
                        .clickable(actionStartActivity(WidgetDeepLink.stats(context))),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (top != null && size.width >= 220.dp) {
                        val cover = (size.height - 24.dp).coerceAtMost(size.width * 0.4f)
                        CoverImage(
                            top.record.cover?.thumbPath,
                            GlanceModifier.size(cover).cornerRadius(12.dp).clickable(actionStartActivity(WidgetDeepLink.record(context, top.record.key))),
                        )
                        Spacer(GlanceModifier.width(12.dp))
                    }
                    Column(GlanceModifier.defaultWeight()) {
                        WidgetText(context.getString(R.string.widget_year_title, year), size = 15.sp, bold = true)
                        if (kpis.listens == 0f) {
                            WidgetText(context.getString(R.string.widget_listening_empty), size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant, maxLines = 3)
                        } else {
                            WidgetText(
                                context.getString(R.string.widget_year_totals, context.listensText(kpis.listens), formatHours(kpis.hours)),
                                size = 13.sp,
                                color = GlanceTheme.colors.primary,
                                bold = true,
                            )
                            WidgetText(context.getString(R.string.widget_year_records, kpis.records), size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
                            artist?.let { WidgetText(context.getString(R.string.widget_year_artist, it), size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant) }
                            decade?.let { WidgetText(context.getString(R.string.widget_year_decade, context.decadeText(it)), size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant) }
                            top?.let {
                                WidgetText(
                                    "${context.getString(R.string.widget_year_record)}: ${it.record.title}",
                                    size = 12.sp,
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class YearWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = YearWidget()
}
