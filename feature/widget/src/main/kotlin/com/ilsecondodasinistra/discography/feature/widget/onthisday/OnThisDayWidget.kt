package com.ilsecondodasinistra.discography.feature.widget.onthisday

import com.ilsecondodasinistra.discography.feature.widget.widgetSurface
import com.ilsecondodasinistra.discography.core.model.Anniversaries
import com.ilsecondodasinistra.discography.core.model.Anniversary
import com.ilsecondodasinistra.discography.core.model.AnniversaryFinder
import com.ilsecondodasinistra.discography.core.model.AnniversaryScope
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import com.ilsecondodasinistra.discography.feature.widget.CoverImage
import com.ilsecondodasinistra.discography.feature.widget.EmptyWidget
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetHeader
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import com.ilsecondodasinistra.discography.feature.widget.allListens
import com.ilsecondodasinistra.discography.feature.widget.allRecords
import com.ilsecondodasinistra.discography.feature.widget.collectListens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** "Accadde oggi": release and collection anniversaries, refreshed daily. */
class OnThisDayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val records = context.allRecords()
        val initial = context.allListens()
        provideContent {
            // Listens collected here: a live session doesn't run provideGlance again on update.
            val listens = context.collectListens(initial)
            val anniversaries = remember(listens) { AnniversaryFinder.find(records, LocalDate.now(), listens = listens) }
            GlanceTheme {
                Column(
                    GlanceModifier
                        .widgetSurface(12.dp),
                ) {
                    val context = LocalContext.current
                    val scope = when (anniversaries?.scope) {
                        AnniversaryScope.Week -> R.string.widget_scope_week
                        AnniversaryScope.Month -> R.string.widget_scope_month
                        else -> R.string.widget_scope_today
                    }
                    WidgetHeader(
                        "${context.getString(R.string.widget_on_this_day_name)} · ${context.getString(scope)}",
                        GlanceModifier.padding(bottom = 8.dp),
                    )
                    if (anniversaries == null) {
                        EmptyWidget(context.getString(R.string.widget_no_anniversaries))
                    } else {
                        LazyColumn {
                            items(anniversaries.items, itemId = { (it.record.key + it::class.simpleName).hashCode().toLong() }) {
                                AnniversaryRow(it)
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun AnniversaryRow(item: Anniversary) {
        val context = LocalContext.current
        val subtitle = when (item) {
            is Anniversary.Released -> {
                val date = item.date?.format(DAY)
                    ?: "${java.time.Month.of(item.month).getDisplayName(java.time.format.TextStyle.FULL, Locale.ITALIAN)} ${item.year}"
                context.resources.getQuantityString(R.plurals.widget_released_years_ago, item.yearsAgo, item.yearsAgo, date)
            }
            is Anniversary.Added -> context.resources.getQuantityString(R.plurals.widget_added_years_ago, item.yearsAgo, item.yearsAgo)
            is Anniversary.Listened -> context.resources.getQuantityString(R.plurals.widget_listened_years_ago, item.yearsAgo, item.yearsAgo)
            is Anniversary.FirstListen -> context.resources.getQuantityString(R.plurals.widget_first_listen_years_ago, item.yearsAgo, item.yearsAgo)
        }
        Row(
            GlanceModifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clickable(actionStartActivity(WidgetDeepLink.record(context, item.record.key))),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverImage(item.record.cover?.thumbPath, GlanceModifier.size(52.dp).cornerRadius(10.dp))
            Spacer(GlanceModifier.width(10.dp))
            Column(GlanceModifier.defaultWeight()) {
                WidgetText(item.record.title, size = 14.sp, bold = true)
                WidgetText(item.record.artist, size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
                WidgetText(subtitle, size = 12.sp, color = GlanceTheme.colors.primary)
            }
        }
    }

    private companion object {
        val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ITALIAN)
    }
}

class OnThisDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OnThisDayWidget()
}
