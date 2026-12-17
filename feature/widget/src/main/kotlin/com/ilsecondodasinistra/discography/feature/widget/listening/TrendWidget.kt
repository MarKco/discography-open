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
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Column
import androidx.glance.layout.padding
import com.ilsecondodasinistra.discography.core.model.StatsGrouping
import com.ilsecondodasinistra.discography.core.model.StatsMeasure
import com.ilsecondodasinistra.discography.core.model.StatsPeriod
import com.ilsecondodasinistra.discography.core.ui.formatHours
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetHeader
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import com.ilsecondodasinistra.discography.feature.widget.allListens
import com.ilsecondodasinistra.discography.feature.widget.listensText
import androidx.compose.runtime.remember
import com.ilsecondodasinistra.discography.feature.widget.collectListens
import com.ilsecondodasinistra.discography.feature.widget.statsSource
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Listens per month over the last 12 months and this year's totals. Tap → listening stats. */
class TrendWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val source = context.statsSource()
        val initial = context.allListens()
        provideContent {
            val listens = context.collectListens(initial)
            val months = remember(listens) {
                source.stats(listens).groups(StatsGrouping.Month, StatsMeasure.Listens, StatsPeriod.Months12)
                    .map { YearMonth.parse(it.key).format(MONTH).take(3) to it.value }
            }
            val year = LocalDate.now().year
            val zone = ZoneId.systemDefault()
            val thisYear = listens.filter { it.startTime(zone).year == year }
            val summary = context.getString(
                R.string.widget_trend_summary,
                year,
                context.listensText(thisYear.sumOf { it.weight.toDouble() }.toFloat()),
                formatHours(thisYear.sumOf { it.listenedMs } / 3_600_000f),
            )
            GlanceTheme {
                val context = LocalContext.current
                val size = LocalSize.current
                Column(
                    GlanceModifier
                        .widgetSurface(12.dp)
                        .clickable(actionStartActivity(WidgetDeepLink.stats(context))),
                ) {
                    WidgetHeader(context.getString(R.string.widget_trend_name))
                    if (months.all { it.second == 0f }) {
                        WidgetText(context.getString(R.string.widget_listening_empty), size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant, maxLines = 3)
                    } else {
                        WidgetText(summary, size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant, modifier = GlanceModifier.padding(bottom = 6.dp))
                        GlanceColumns(months, months.lastIndex, size.width - 24.dp, (size.height - 80.dp).coerceIn(40.dp, 160.dp))
                    }
                }
            }
        }
    }

    private companion object {
        val MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", Locale.ITALIAN)
    }
}

class TrendWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TrendWidget()
}
