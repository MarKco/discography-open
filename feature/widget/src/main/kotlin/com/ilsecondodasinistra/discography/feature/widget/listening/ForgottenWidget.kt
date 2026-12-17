package com.ilsecondodasinistra.discography.feature.widget.listening

import com.ilsecondodasinistra.discography.feature.widget.CounterAction
import com.ilsecondodasinistra.discography.feature.widget.widgetSurface
import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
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
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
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
import com.ilsecondodasinistra.discography.feature.widget.CoverImage
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import androidx.compose.runtime.remember
import com.ilsecondodasinistra.discography.feature.widget.allListens
import com.ilsecondodasinistra.discography.feature.widget.collectListens
import com.ilsecondodasinistra.discography.feature.widget.allRecords
import com.ilsecondodasinistra.discography.feature.widget.elapsedText
import com.ilsecondodasinistra.discography.core.model.forgottenRecords
import com.ilsecondodasinistra.discography.core.model.rotating
import java.time.LocalDate

/** Never (or long not) listened records, a different handful every day; "Altri" shows more. */
class ForgottenWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val records = context.allRecords()
        val initial = context.allListens()
        provideContent {
            val listens = context.collectListens(initial)
            val forgotten = remember(listens) { forgottenRecords(records, listens) }
            val presses = currentState<Preferences>()[PRESSES] ?: 0
            GlanceTheme {
                val context = LocalContext.current
                val size = LocalSize.current
                val count = ((size.width - 16.dp) / 84.dp).toInt().coerceIn(2, 6)
                val cover = (size.width - 24.dp) / count - 8.dp
                val today = LocalDate.now()
                Column(
                    GlanceModifier
                        .widgetSurface(12.dp),
                ) {
                    Row(GlanceModifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        WidgetText(context.getString(R.string.widget_forgotten_name), size = 15.sp, bold = true, modifier = GlanceModifier.defaultWeight())
                        Box(
                            GlanceModifier
                                .size(28.dp)
                                .cornerRadius(14.dp)
                                .background(GlanceTheme.colors.secondaryContainer)
                                .clickable(actionRunCallback<MoreForgottenAction>()),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                ImageProvider(R.drawable.ic_widget_next),
                                context.getString(R.string.widget_others),
                                GlanceModifier.size(18.dp),
                                colorFilter = androidx.glance.ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                            )
                        }
                    }
                    Row(GlanceModifier.fillMaxWidth()) {
                        forgotten.rotating(today.toEpochDay(), presses, count).forEach { item ->
                            Column(
                                GlanceModifier
                                    .padding(end = 8.dp)
                                    .clickable(actionStartActivity(WidgetDeepLink.record(context, item.record.key))),
                            ) {
                                CoverImage(item.record.cover?.thumbPath, GlanceModifier.size(cover).cornerRadius(10.dp))
                                if (size.height >= 150.dp) {
                                    WidgetText(item.record.title, size = 11.sp, bold = true, modifier = GlanceModifier.size(cover, 16.dp))
                                    WidgetText(
                                        item.lastListen?.let { context.elapsedText(it, today) } ?: context.getString(R.string.widget_never_listened),
                                        size = 10.sp,
                                        color = GlanceTheme.colors.onSurfaceVariant,
                                        modifier = GlanceModifier.size(cover, 14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        internal val PRESSES = intPreferencesKey("presses")
    }
}

class MoreForgottenAction : CounterAction({ ForgottenWidget() }, ForgottenWidget.PRESSES)

class ForgottenWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ForgottenWidget()
}
