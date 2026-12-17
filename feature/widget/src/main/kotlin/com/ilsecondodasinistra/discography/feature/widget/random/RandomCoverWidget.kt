package com.ilsecondodasinistra.discography.feature.widget.random

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.compose.ui.unit.sp
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.feature.widget.CoverImage
import com.ilsecondodasinistra.discography.feature.widget.EmptyWidget
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.White
import com.ilsecondodasinistra.discography.feature.widget.WhiteSoft
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import com.ilsecondodasinistra.discography.feature.widget.allRecords

/** A random cover, full bleed. Changes every 3 hours (worker) or with the shuffle button. */
class RandomCoverWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val records = context.allRecords()
        provideContent {
            val key = currentState<Preferences>()[RECORD_KEY]
            // No (or a removed) saved record: pick one once for this session, not at every recomposition.
            val fallback = remember(key) { records.randomOrNull() }
            val record = records.firstOrNull { it.key == key } ?: fallback
            GlanceTheme {
                if (record == null) EmptyWidget(LocalContext.current.getString(R.string.widget_empty)) else Content(record)
            }
        }
    }

    @Composable
    private fun Content(record: RecordSummary) {
        val context = LocalContext.current
        val size = LocalSize.current
        val showText = size.height >= 140.dp && size.width >= 120.dp
        Box(
            GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(22.dp)
                .background(GlanceTheme.colors.surfaceVariant)
                .clickable(actionStartActivity(WidgetDeepLink.record(context, record.key))),
        ) {
            CoverImage(record.cover?.path, GlanceModifier.fillMaxSize())
            if (showText) {
                Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
                    Column(
                        GlanceModifier
                            .fillMaxWidth()
                            .background(ImageProvider(R.drawable.widget_scrim))
                            .padding(start = 14.dp, end = 14.dp, top = 28.dp, bottom = 12.dp),
                    ) {
                        WidgetText(record.title, size = 15.sp, color = White, bold = true, maxLines = 2)
                        WidgetText(record.artist, size = 12.sp, color = WhiteSoft)
                    }
                }
            }
            Box(GlanceModifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.TopEnd) {
                Box(
                    GlanceModifier
                        .size(34.dp)
                        .background(ImageProvider(R.drawable.widget_round_button))
                        .cornerRadius(17.dp)
                        .clickable(actionRunCallback<ShuffleCoverAction>()),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        ImageProvider(R.drawable.ic_widget_shuffle),
                        context.getString(R.string.widget_random_shuffle),
                        GlanceModifier.size(18.dp),
                    )
                }
            }
        }
    }

    companion object {
        internal val RECORD_KEY = stringPreferencesKey("record_key")

        /** Picks a new record for every instance (or just [only]) and redraws. */
        suspend fun shuffle(context: Context, only: GlanceId? = null) {
            // No widget on the home screen: nothing to load (the worker runs every 3 hours anyway).
            val ids = only?.let(::listOf) ?: GlanceAppWidgetManager(context).getGlanceIds(RandomCoverWidget::class.java)
            if (ids.isEmpty()) return
            val keys = context.allRecords().map { it.key }
            if (keys.isEmpty()) return
            ids.forEach { id ->
                updateAppWidgetState(context, id) { prefs ->
                    val current = prefs[RECORD_KEY]
                    prefs[RECORD_KEY] = keys.filter { it != current }.randomOrNull() ?: keys.random()
                }
                RandomCoverWidget().update(context, id)
            }
        }
    }
}

class ShuffleCoverAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        RandomCoverWidget.shuffle(context, glanceId)
    }
}

class RandomCoverWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RandomCoverWidget()
}
