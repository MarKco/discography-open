package com.ilsecondodasinistra.discography.feature.widget

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import android.content.Context
import androidx.glance.appwidget.updateAll
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingListener
import com.ilsecondodasinistra.discography.core.model.NowPlaying
import com.ilsecondodasinistra.discography.feature.widget.nowplaying.NowPlayingWidget

/**
 * Redraws "In ascolto ora" when a record is put on or taken off, and every minute. The other listening widgets
 * only show listens: the history collector in the app redraws them when a session becomes a listen.
 */
internal class WidgetNowPlayingListener constructor(
    private val context: Context,
) : NowPlayingListener {

    override suspend fun onNowPlayingChanged(nowPlaying: NowPlaying?) = NowPlayingWidget().updateAll(context)

    override suspend fun onTick(nowPlaying: NowPlaying) = NowPlayingWidget().updateAll(context)
}

/** The widgets redraw when the turntable changes. */
fun widgetModule() = module {
    singleOf(::WidgetNowPlayingListener) bind NowPlayingListener::class
}
