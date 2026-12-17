package com.ilsecondodasinistra.discography.feature.widget.listening

import com.ilsecondodasinistra.discography.feature.widget.widgetSurface
import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.ilsecondodasinistra.discography.core.model.StatsMeasure
import com.ilsecondodasinistra.discography.core.model.StatsPeriod
import com.ilsecondodasinistra.discography.feature.widget.CoverImage
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import com.ilsecondodasinistra.discography.feature.widget.listensText
import androidx.compose.runtime.remember
import com.ilsecondodasinistra.discography.feature.widget.allListens
import com.ilsecondodasinistra.discography.feature.widget.collectListens
import com.ilsecondodasinistra.discography.feature.widget.statsSource

/** The most listened records as covers with rank and count; tapping the title changes the period. */
class MostPlayedWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val source = context.statsSource()
        val initial = context.allListens()
        provideContent {
            val listens = context.collectListens(initial)
            val period = StatsPeriod.entries[(currentState<Preferences>()[PERIOD] ?: 1) % StatsPeriod.entries.size]
            val top = remember(listens, period) { source.stats(listens).records(period, StatsMeasure.Listens).take(12) }
            GlanceTheme {
                val context = LocalContext.current
                val size = LocalSize.current
                val perRow = ((size.width - 16.dp) / 84.dp).toInt().coerceIn(2, 6)
                // Header ≈ 32dp, caption under each cover ≈ 22dp.
                val byWidth = (size.width - 24.dp) / perRow - 8.dp
                val rows = ((size.height - 44.dp) / (byWidth + 22.dp)).toInt().coerceIn(1, 2)
                val cover = minOf(byWidth, (size.height - 44.dp) / rows - 22.dp).coerceAtLeast(40.dp)
                Column(
                    GlanceModifier
                        .widgetSurface(12.dp),
                ) {
                    WidgetText(
                        context.getString(R.string.widget_mostplayed_title, context.periodText(period)),
                        size = 15.sp,
                        bold = true,
                        modifier = GlanceModifier.padding(bottom = 8.dp).clickable(actionRunCallback<NextPeriodAction>()),
                    )
                    if (top.isEmpty()) {
                        WidgetText(context.getString(R.string.widget_listening_empty), size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant, maxLines = 3)
                    }
                    top.take(perRow * rows).withIndex().chunked(perRow).forEach { row ->
                        Row(GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
                            row.forEach { (index, stat) ->
                                Column(
                                    GlanceModifier
                                        .padding(end = 8.dp)
                                        .clickable(actionStartActivity(WidgetDeepLink.record(context, stat.record.key))),
                                ) {
                                    Box(contentAlignment = Alignment.TopStart) {
                                        CoverImage(stat.record.cover?.thumbPath, GlanceModifier.size(cover).cornerRadius(10.dp))
                                        Box(
                                            GlanceModifier.padding(4.dp),
                                        ) {
                                            Box(
                                                GlanceModifier.size(20.dp).cornerRadius(10.dp).background(GlanceTheme.colors.primary),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                WidgetText("${index + 1}", size = 10.sp, bold = true, color = GlanceTheme.colors.onPrimary)
                                            }
                                        }
                                    }
                                    WidgetText(context.listensText(stat.listens), size = 10.sp, color = GlanceTheme.colors.onSurfaceVariant, modifier = GlanceModifier.size(cover, 16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        internal val PERIOD = intPreferencesKey("period")
    }
}

internal fun Context.periodText(period: StatsPeriod): String = getString(
    when (period) {
        StatsPeriod.Days30 -> R.string.widget_period_30
        StatsPeriod.Months12 -> R.string.widget_period_12
        StatsPeriod.All -> R.string.widget_period_all
    },
)

class NextPeriodAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        updateAppWidgetState(context, glanceId) { it[MostPlayedWidget.PERIOD] = ((it[MostPlayedWidget.PERIOD] ?: 1) + 1) % StatsPeriod.entries.size }
        MostPlayedWidget().update(context, glanceId)
    }
}

class MostPlayedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MostPlayedWidget()
}
