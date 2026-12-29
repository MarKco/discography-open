package com.ilsecondodasinistra.discography.feature.widget.stats

import com.ilsecondodasinistra.discography.core.model.DeepLinkTarget
import com.ilsecondodasinistra.discography.feature.widget.CounterAction
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.ColorFilter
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
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import com.ilsecondodasinistra.discography.feature.widget.allListens
import com.ilsecondodasinistra.discography.feature.widget.allRecords
import com.ilsecondodasinistra.discography.feature.widget.collectListens
import com.ilsecondodasinistra.discography.feature.widget.statsSource
import com.ilsecondodasinistra.discography.feature.widget.widgetRepository
import java.time.LocalDate
import com.ilsecondodasinistra.discography.core.designsystem.R as DesignR

/**
 * The collection in numbers: one of [StatsChart] plus two curiosities. Both advance every day
 * (the daily worker redraws after midnight) and with the "next" button.
 */
class StatsWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val records = context.allRecords()
        val top = context.widgetRepository().topArtists()
        val source = context.statsSource()
        val initial = context.allListens()
        provideContent {
            // Listens collected here: a live session doesn't run provideGlance again on update.
            val listens = context.collectListens(initial)
            val stats = remember(listens) { CollectionStats.from(context, records, top, listening = source.stats(listens)) }
            val presses = currentState<Preferences>()[PRESSES] ?: 0
            val day = LocalDate.now().toEpochDay()
            GlanceTheme { Content(stats, stats.chartFor(day, presses), stats.curiositiesFor(day, presses)) }
        }
    }

    @Composable
    private fun Content(stats: CollectionStats, chart: StatsChart, curiosities: List<Curiosity>) {
        val context = LocalContext.current
        val size = LocalSize.current
        val inner = size.width - PADDING * 2
        val available = size.height - PADDING * 2 - HEADER - SUMMARY
        val showCuriosities = curiosities.isNotEmpty() && available - CURIOSITIES >= MIN_CHART
        val chartHeight = min(if (showCuriosities) available - CURIOSITIES else available, MAX_CHART)
        Column(
            GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(22.dp)
                .background(GlanceTheme.colors.widgetBackground)
                .padding(PADDING)
                .clickable(actionStartActivity(WidgetDeepLink.home(context))),
        ) {
            Header(chart, inner)
            WidgetText(stats.summary, size = 11.sp, color = GlanceTheme.colors.onSurfaceVariant, modifier = GlanceModifier.height(SUMMARY))
            val entries = stats.charts[chart].orEmpty()
            if (entries.isNotEmpty() && chartHeight > 0.dp) {
                Box(GlanceModifier.fillMaxWidth().height(chartHeight), contentAlignment = Alignment.BottomStart) {
                    if (chart.horizontal) Bars(entries, inner, chartHeight) else Columns(entries, inner, chartHeight)
                }
            }
            if (showCuriosities) {
                Spacer(GlanceModifier.height(6.dp))
                curiosities.forEach { curiosity ->
                    WidgetText(
                        curiosity.text,
                        size = 12.sp,
                        color = GlanceTheme.colors.onSurfaceVariant,
                        modifier = GlanceModifier.height(CURIOSITY_LINE).clickable(actionStartActivity(curiosity.target.intent(context))),
                    )
                }
            }
        }
    }

    @Composable
    private fun Header(chart: StatsChart, width: Dp) {
        val context = LocalContext.current
        val name = context.getString(chart.title)
        val title = if (width >= 230.dp) context.getString(R.string.widget_stats_title, name) else name
        Row(GlanceModifier.fillMaxWidth().height(HEADER), verticalAlignment = Alignment.CenterVertically) {
            Image(ImageProvider(DesignR.drawable.ic_vinyl), null, GlanceModifier.size(20.dp))
            Spacer(GlanceModifier.width(8.dp))
            WidgetText(title, size = 15.sp, bold = true, modifier = GlanceModifier.defaultWeight())
            Dots(StatsChart.entries.indexOf(chart))
            Spacer(GlanceModifier.width(8.dp))
            Box(
                GlanceModifier
                    .size(28.dp)
                    .cornerRadius(14.dp)
                    .background(GlanceTheme.colors.secondaryContainer)
                    .clickable(actionRunCallback<NextStatsAction>()),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    ImageProvider(R.drawable.ic_widget_next),
                    context.getString(R.string.widget_stats_next),
                    GlanceModifier.size(18.dp),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                )
            }
        }
    }

    /** Which of the charts is shown. */
    @Composable
    private fun Dots(selected: Int) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // No spacers between dots: 7 dots + 6 spacers would exceed Glance's 10 children per row.
            StatsChart.entries.indices.forEach { index ->
                Box(GlanceModifier.padding(start = if (index > 0) 3.dp else 0.dp)) {
                    Box(
                        GlanceModifier
                            .size(5.dp)
                            .cornerRadius(3.dp)
                            .background(if (index == selected) GlanceTheme.colors.primary else GlanceTheme.colors.secondaryContainer),
                    ) {}
                }
            }
        }
    }

    /** Vertical columns with the label below. Glance allows at most 10 children per row, hence the chunks. */
    @Composable
    private fun Columns(entries: List<ChartEntry>, width: Dp, height: Dp) {
        val max = entries.maxOf { it.value }.coerceAtLeast(1)
        val columnWidth = width / entries.size
        val barMax = height - LABEL
        // Thin out the labels when the columns are too narrow for "'18".
        val labelStep = ((18.dp / columnWidth).toInt() + 1).coerceAtLeast(1)
        Row(verticalAlignment = Alignment.Bottom) {
            entries.withIndex().chunked(8).forEach { chunk ->
                Row(verticalAlignment = Alignment.Bottom) {
                    chunk.forEach { (index, entry) ->
                        Column(GlanceModifier.width(columnWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                GlanceModifier
                                    .width(columnWidth - 4.dp)
                                    .height(barMax * (entry.value.toFloat() / max).coerceAtLeast(0.04f))
                                    .cornerRadius(4.dp)
                                    .background(GlanceTheme.colors.primary),
                            ) {}
                            WidgetText(
                                if (index % labelStep == 0) entry.label else "",
                                size = 9.sp,
                                color = GlanceTheme.colors.onSurfaceVariant,
                                modifier = GlanceModifier.height(LABEL),
                            )
                        }
                    }
                }
            }
        }
    }

    /** Horizontal bars: name, bar, count. As many rows as the height allows (max 6). */
    @Composable
    private fun Bars(entries: List<ChartEntry>, width: Dp, height: Dp) {
        val rows = entries.take((height / BAR_ROW).toInt().coerceIn(1, entries.size))
        val max = rows.maxOf { it.value }.coerceAtLeast(1)
        val nameWidth = min(width * 0.34f, 120.dp)
        val barMax = width - nameWidth - COUNT
        Column(GlanceModifier.fillMaxWidth()) {
            rows.forEach { entry ->
                Row(GlanceModifier.fillMaxWidth().height(BAR_ROW), verticalAlignment = Alignment.CenterVertically) {
                    WidgetText(entry.label, size = 10.sp, color = GlanceTheme.colors.onSurfaceVariant, modifier = GlanceModifier.width(nameWidth))
                    Box(
                        GlanceModifier
                            .width(barMax * (entry.value.toFloat() / max).coerceAtLeast(0.02f))
                            .height(8.dp)
                            .cornerRadius(4.dp)
                            .background(GlanceTheme.colors.primary),
                    ) {}
                    WidgetText(" ${entry.value}", size = 10.sp, color = GlanceTheme.colors.onSurfaceVariant)
                }
            }
        }
    }

    companion object {
        internal val PRESSES = intPreferencesKey("presses")

        private val PADDING = 12.dp
        private val HEADER = 28.dp
        private val SUMMARY = 16.dp
        private val CURIOSITY_LINE = 16.dp
        private val CURIOSITIES = CURIOSITY_LINE * 2 + 6.dp
        private val MIN_CHART = 56.dp
        private val MAX_CHART = 150.dp
        private val LABEL = 13.dp
        private val BAR_ROW = 15.dp
        private val COUNT = 34.dp
    }
}

private fun DeepLinkTarget.intent(context: Context) = when (this) {
    is DeepLinkTarget.Record -> WidgetDeepLink.record(context, key)
    is DeepLinkTarget.Artist -> WidgetDeepLink.artist(context, id)
    is DeepLinkTarget.Lyrics -> WidgetDeepLink.record(context, key)
    DeepLinkTarget.Home -> WidgetDeepLink.home(context)
    DeepLinkTarget.Stats -> WidgetDeepLink.stats(context)
    DeepLinkTarget.Trend -> WidgetDeepLink.trend(context)
    is DeepLinkTarget.VinylStory -> WidgetDeepLink.stats(context)
    DeepLinkTarget.Settings -> WidgetDeepLink.home(context)
    DeepLinkTarget.Wall -> WidgetDeepLink.home(context)
    is DeepLinkTarget.Path -> WidgetDeepLink.home(context)
    is DeepLinkTarget.Radar -> WidgetDeepLink.home(context)
    is DeepLinkTarget.Tab -> WidgetDeepLink.tab(context, tab)
    is DeepLinkTarget.Quiz -> WidgetDeepLink.quiz(context, start)
    DeepLinkTarget.Recognize -> WidgetDeepLink.recognize(context)
    is DeepLinkTarget.Timeline -> WidgetDeepLink.timeline(context, kind)
}

class NextStatsAction : CounterAction({ StatsWidget() }, StatsWidget.PRESSES)

class StatsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StatsWidget()
}
