package com.ilsecondodasinistra.discography.feature.widget.nowplaying

import com.ilsecondodasinistra.discography.feature.widget.CounterAction
import com.ilsecondodasinistra.discography.feature.widget.widgetSurface
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.ilsecondodasinistra.discography.feature.widget.collectListens
import androidx.compose.ui.unit.Dp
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
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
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
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.ilsecondodasinistra.discography.core.model.NowPlaying
import com.ilsecondodasinistra.discography.feature.widget.CoverImage
import com.ilsecondodasinistra.discography.core.model.ForgottenRecord
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import com.ilsecondodasinistra.discography.feature.widget.allListens
import com.ilsecondodasinistra.discography.feature.widget.allRecords
import com.ilsecondodasinistra.discography.feature.widget.forgottenLine
import com.ilsecondodasinistra.discography.core.model.forgottenRecords
import com.ilsecondodasinistra.discography.feature.widget.nowPlayingController
import com.ilsecondodasinistra.discography.core.model.rotating
import com.ilsecondodasinistra.discography.feature.widget.widgetRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/**
 * The record on the turntable (cover on a disc, progress, minutes left, "Interrompi"); when idle,
 * a record to rediscover with "Metti su" and "Un altro". Redrawn once a minute while playing.
 */
class NowPlayingWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val records = context.allRecords()
        val initialListens = context.allListens()
        val controller = context.nowPlayingController()
        val initialPlaying = controller.current()
        provideContent {
            val presses = currentState<Preferences>()[PRESSES] ?: 0
            val listens = context.collectListens(initialListens)
            val nowPlaying by remember { controller.nowPlaying }.collectAsState(initialPlaying)
            val playing = nowPlaying?.takeIf { System.currentTimeMillis() < it.endsAt }
            val forgotten = remember(listens) { forgottenRecords(records, listens) }
            GlanceTheme {
                Box(
                    GlanceModifier
                        .widgetSurface(12.dp),
                ) {
                    if (playing != null) {
                        Playing(playing)
                    } else {
                        forgotten.rotating(LocalDate.now().toEpochDay(), presses, 1).firstOrNull()?.let { Idle(it) }
                    }
                }
            }
        }
    }

    @Composable
    private fun Playing(playing: NowPlaying) {
        val context = LocalContext.current
        val now = System.currentTimeMillis()
        val minutes = ((playing.remainingMs(now) + 59_999) / 60_000).toInt()
        val disc = discSize()
        Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                GlanceModifier.size(disc).clickable(actionStartActivity(WidgetDeepLink.record(context, playing.instanceKey))),
                contentAlignment = Alignment.Center,
            ) {
                Image(ImageProvider(R.drawable.widget_disc), null, GlanceModifier.size(disc))
                CoverImage(playing.coverPath, GlanceModifier.size(disc * 0.42f).cornerRadius(disc * 0.21f))
            }
            Spacer(GlanceModifier.width(12.dp))
            Column(GlanceModifier.defaultWeight()) {
                WidgetText(context.getString(R.string.widget_on_turntable).uppercase(), size = 10.sp, color = GlanceTheme.colors.primary, bold = true)
                WidgetText(playing.title, size = 14.sp, bold = true, maxLines = 2)
                WidgetText(playing.artist, size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
                Spacer(GlanceModifier.height(6.dp))
                LinearProgressIndicator(
                    progress = playing.progress(now),
                    modifier = GlanceModifier.fillMaxWidth().height(4.dp),
                    color = GlanceTheme.colors.primary,
                    backgroundColor = GlanceTheme.colors.secondaryContainer,
                )
                Spacer(GlanceModifier.height(6.dp))
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    WidgetText(context.getString(R.string.widget_minutes_left, minutes), size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant, modifier = GlanceModifier.defaultWeight())
                    Pill(context.getString(R.string.widget_stop), actionRunCallback<StopListeningAction>())
                }
            }
        }
    }

    @Composable
    private fun Idle(item: ForgottenRecord) {
        val context = LocalContext.current
        val record = item.record
        val cover = discSize()
        Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            CoverImage(
                record.cover?.thumbPath,
                GlanceModifier.size(cover).cornerRadius(12.dp).clickable(actionStartActivity(WidgetDeepLink.record(context, record.key))),
            )
            Spacer(GlanceModifier.width(12.dp))
            Column(GlanceModifier.defaultWeight()) {
                WidgetText(context.getString(R.string.widget_rediscover).uppercase(), size = 10.sp, color = GlanceTheme.colors.primary, bold = true)
                WidgetText(record.title, size = 14.sp, bold = true, maxLines = 2)
                WidgetText(record.artist, size = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
                WidgetText(context.forgottenLine(item), size = 11.sp, color = GlanceTheme.colors.onSurfaceVariant)
                Spacer(GlanceModifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(context.getString(R.string.widget_play), actionRunCallback<PlayRecordAction>(actionParametersOf(RECORD to record.key)))
                    Spacer(GlanceModifier.width(8.dp))
                    Pill(context.getString(R.string.widget_another), actionRunCallback<NextSuggestionAction>(), filled = false)
                }
            }
        }
    }

    @Composable
    private fun discSize(): Dp {
        val size = LocalSize.current
        return minOf(size.height - 24.dp, size.width * 0.4f).coerceAtLeast(48.dp)
    }

    @Composable
    private fun Pill(text: String, action: androidx.glance.action.Action, filled: Boolean = true) {
        Box(
            GlanceModifier
                .cornerRadius(16.dp)
                .background(if (filled) GlanceTheme.colors.primary else GlanceTheme.colors.secondaryContainer)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clickable(action),
        ) {
            WidgetText(
                text,
                size = 12.sp,
                bold = true,
                color = if (filled) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSecondaryContainer,
            )
        }
    }

    companion object {
        internal val PRESSES = intPreferencesKey("presses")
        internal val RECORD = ActionParameters.Key<String>("record")
    }
}

class PlayRecordAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val key = parameters[NowPlayingWidget.RECORD] ?: return
        val record = context.widgetRepository().observeRecord(key).first() ?: return
        // The listener redraws the widgets.
        context.nowPlayingController().play(record)
    }
}

class StopListeningAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        context.nowPlayingController().stop()
    }
}

class NextSuggestionAction : CounterAction({ NowPlayingWidget() }, NowPlayingWidget.PRESSES)

class NowPlayingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NowPlayingWidget()
}
