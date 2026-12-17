package com.ilsecondodasinistra.discography.feature.widget.listening

import com.ilsecondodasinistra.discography.feature.widget.widgetSurface
import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import com.ilsecondodasinistra.discography.core.model.StatsPeriod
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetHeader
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import androidx.compose.runtime.remember
import com.ilsecondodasinistra.discography.feature.widget.allListens
import com.ilsecondodasinistra.discography.feature.widget.collectListens
import com.ilsecondodasinistra.discography.feature.widget.statsSource
import java.time.LocalDate

/** The last weeks as a GitHub-style calendar, with the current and best streak. Tap → listening stats. */
class CalendarWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val source = context.statsSource()
        val initial = context.allListens()
        val days = { n: Int -> context.resources.getQuantityString(R.plurals.widget_days, n, n) }
        provideContent {
            val listens = context.collectListens(initial)
            val stats = remember(listens) { source.stats(listens) }
            val daily = stats.daily()
            val kpis = stats.kpis(StatsPeriod.All)
            val streak = context.getString(R.string.widget_calendar_streak, days(kpis.currentStreak), days(kpis.bestStreak))
            GlanceTheme {
                val context = LocalContext.current
                val size = LocalSize.current
                // 7 rows of cells under the header and the streak line.
                val cell = ((size.height - 76.dp) / 7 - 2.dp).coerceIn(6.dp, 16.dp)
                val weeks = ((size.width - 24.dp) / (cell + 2.dp)).toInt().coerceIn(4, 53)
                // Drawn again only when the data or the size changes, not at every recomposition.
                val bitmap = remember(daily, weeks, cell) { calendarBitmap(context, daily, LocalDate.now(), weeks, cell) }
                Column(
                    GlanceModifier
                        .widgetSurface(12.dp)
                        .clickable(actionStartActivity(WidgetDeepLink.stats(context))),
                ) {
                    WidgetHeader(context.getString(R.string.widget_calendar_name))
                    WidgetText(streak, size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant, modifier = GlanceModifier.padding(bottom = 6.dp))
                    Image(
                        ImageProvider(bitmap),
                        context.getString(R.string.widget_calendar_name),
                    )
                }
            }
        }
    }
}

class CalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarWidget()
}
