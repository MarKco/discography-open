package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import com.ilsecondodasinistra.discography.core.model.DetailBlock
import com.ilsecondodasinistra.discography.core.model.ArtistKpi
import com.ilsecondodasinistra.discography.core.model.KpiLayout
import com.ilsecondodasinistra.discography.core.model.ListeningKpi
import com.ilsecondodasinistra.discography.core.model.OverviewKpi
import com.ilsecondodasinistra.discography.core.model.SpendingKpi
import com.ilsecondodasinistra.discography.core.model.HomeTab
import com.ilsecondodasinistra.discography.core.model.Listen
import com.ilsecondodasinistra.discography.core.model.NowPlaying
import com.ilsecondodasinistra.discography.core.model.SideTrack
import com.ilsecondodasinistra.discography.core.model.TurntableChange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope

/** What the app needs to know about the turntable, provided once at the app root. */
@Immutable
data class NowPlayingUi(
    val nowPlaying: NowPlaying? = null,
    /** The persistent notification setting (the permission is asked on the first "Metti su"). */
    val notificationEnabled: Boolean = false,
    /** Show the "Apri su Spotify" button in the record detail. */
    val spotifyButton: Boolean = false,
    /** Opening on Spotify also does "Metti su". */
    val spotifyAutoPlay: Boolean = false,
    /** Show the "Ascolti" tab in the home. */
    val statsTab: Boolean = true,
    /** Show the "Schei" tab in the home. */
    val spendingTab: Boolean = true,
    /** Show the "Collezione" tab in the home. */
    val overviewTab: Boolean = true,
    /** Show "Percorsi" in the "Ascolti" tab. */
    val pathsTab: Boolean = true,
    /** One "Statistiche" tab instead of Schei and Collezione. */
    val groupStats: Boolean = false,
    /** Ids of the cards folded away (see [CollapsibleCard]). */
    val collapsedCards: Set<String> = emptySet(),
    /** Order of the home tabs. */
    val tabOrder: List<HomeTab> = HomeTab.entries,
    /** Hide what was paid above the Discogs value. */
    val hideRipOffs: Boolean = false,
    /** The turning logo with notes (and its shortcut to the playing record) is on; see [shortcut]. */
    val nowPlayingLogo: Boolean = true,
    /** Show the "LIVE" label on the covers of live records in the home list. */
    val liveBadge: Boolean = true,
    /** Show the curiosity line on top of the "when do you listen" charts. */
    val timingHints: Boolean = true,
    /** Order of the blocks of the record detail. */
    val detailOrder: List<DetailBlock> = DetailBlock.entries,
    /** The summary tiles of each screen. */
    val spendingKpis: KpiLayout<SpendingKpi> = KpiLayout.default(SpendingKpi.entries),
    val overviewKpis: KpiLayout<OverviewKpi> = KpiLayout.default(OverviewKpi.entries),
    val listeningKpis: KpiLayout<ListeningKpi> = KpiLayout.default(ListeningKpi.entries),
    val artistKpis: KpiLayout<ArtistKpi> = KpiLayout.default(ArtistKpi.entries),
    /** Ids of the charts shown in their alternative form (the clock instead of the heatmap). */
    val radarCards: Set<String> = emptySet(),
    val actions: NowPlayingActions = NowPlayingActions.None,
    /** Show the "Riconosci il disco" buttons (list, detail, Random). */
    val songRecognition: Boolean = true,
    /** Title of the track the user just said the record is at ("Siamo qui"): the message with "Annulla" is up until it is cleared. */
    val movedTo: String? = null,
)

interface NowPlayingActions {
    fun play(recordKey: String)
    fun stop()

    /** "Segna come ascoltato" / "Mezzo ascolto": a full (or [half]) listen, now. */
    fun markListened(recordKey: String, half: Boolean = false)

    /** Listening history of a release, newest first. */
    fun listens(releaseId: Long): Flow<List<Listen>>
    fun update(listen: Listen)
    fun delete(listen: Listen)
    fun restore(listen: Listen)

    /** Folds or unfolds a card (the choice is remembered). */
    fun setCardCollapsed(id: String, collapsed: Boolean)

    /** Switches a chart to its alternative form (the choice is remembered). */
    fun setCardRadar(id: String, radar: Boolean)

    /** "Ho girato il disco" / "ho cambiato disco": the next side starts now instead of when the session had planned it. */
    fun confirmChange()

    /** "Siamo qui": the track starts now (a record put on by "Riconosci"); [NowPlayingUi.movedTo] says which, and [undoTrackMove] puts it back. */
    fun startTrack(position: String, title: String)
    fun undoTrackMove()

    /** The message about the move has been shown. */
    fun clearTrackMove()

    object None : NowPlayingActions {
        override fun play(recordKey: String) = Unit
        override fun stop() = Unit
        override fun markListened(recordKey: String, half: Boolean) = Unit
        override fun listens(releaseId: Long): Flow<List<Listen>> = emptyFlow()
        override fun update(listen: Listen) = Unit
        override fun delete(listen: Listen) = Unit
        override fun restore(listen: Listen) = Unit
        override fun setCardCollapsed(id: String, collapsed: Boolean) = Unit
        override fun setCardRadar(id: String, radar: Boolean) = Unit
        override fun confirmChange() = Unit
        override fun startTrack(position: String, title: String) = Unit
        override fun undoTrackMove() = Unit
        override fun clearTrackMove() = Unit
    }
}

/**
 * Not static: it changes often (a card folded, the radar toggle, a record put on), and only the composables
 * that read it should recompose, not the whole app below the root.
 */
val LocalNowPlaying = compositionLocalOf { NowPlayingUi() }

/**
 * One clock for everything that shows the turntable (the cover, the disc ring, the "Interrompi · −23:10" button, the
 * Spotify button…): it ticks once a second, only while something reads it, and all readers move in the same frame.
 */
private val playbackClock: SharedFlow<Long> = flow {
    while (true) {
        emit(System.currentTimeMillis())
        delay(1_000)
    }
}.shareIn(CoroutineScope(SupervisorJob() + Dispatchers.Default), SharingStarted.WhileSubscribed(), replay = 0)

private val NotPlaying: State<Float?> = mutableStateOf(null)
private val NoTimeLeft: State<Long> = mutableStateOf(0L)

/** Progress (0..1) of [releaseId] on the turntable, null when it isn't playing. Moves every second. */
@Composable
fun rememberPlaybackProgress(releaseId: Long): State<Float?> {
    val nowPlaying = LocalNowPlaying.current.nowPlaying?.takeIf { it.releaseId == releaseId } ?: return NotPlaying
    val clock = playbackClock.collectAsState(System.currentTimeMillis())
    return remember(nowPlaying) {
        derivedStateOf {
            val now = clock.value
            nowPlaying.progress(now).takeIf { now < nowPlaying.endsAt }
        }
    }
}

private val NoTrack: State<SideTrack?> = mutableStateOf(null)

/**
 * The track of [releaseId] playing now, when the record was put on by "Riconosci" (only then is the position known); null otherwise,
 * also after the session's end. The state changes only when the song does, so reading it recomposes only what shows the track.
 */
@Composable
fun rememberCurrentTrack(releaseId: Long): State<SideTrack?> {
    val nowPlaying = LocalNowPlaying.current.nowPlaying?.takeIf { it.releaseId == releaseId && it.recognized && it.side.isNotEmpty() } ?: return NoTrack
    val clock = playbackClock.collectAsState(System.currentTimeMillis())
    return remember(nowPlaying) {
        derivedStateOf {
            val now = clock.value
            if (now >= nowPlaying.endsAt) null else nowPlaying.trackAt(now)
        }
    }
}

/**
 * The change of side or disc going on (the record is being turned over, a record put on by "Riconosci"), with the time left before the next track starts by
 * itself. Null the rest of the time, so only what shows it recomposes each second, and only during the change.
 */
@Composable
fun rememberTurntableChange(): State<TurntableChange?> {
    val nowPlaying = LocalNowPlaying.current.nowPlaying?.takeIf { it.side.isNotEmpty() } ?: return NoChange
    val clock = playbackClock.collectAsState(System.currentTimeMillis())
    return remember(nowPlaying) { derivedStateOf { nowPlaying.changeAt(clock.value) } }
}

private val NoChange: State<TurntableChange?> = mutableStateOf(null)

/** Whether [releaseId] is on the turntable. Unlike [rememberPlaybackProgress] it doesn't recompose the caller every second. */
@Composable
fun rememberIsPlaying(releaseId: Long): Boolean {
    val progress = rememberPlaybackProgress(releaseId)
    val playing by remember(progress) { derivedStateOf { progress.value != null } }
    return playing
}

/** Remaining time of [nowPlaying], moving every second. */
@Composable
fun rememberRemainingMs(nowPlaying: NowPlaying?): State<Long> {
    if (nowPlaying == null) return NoTimeLeft
    val clock = playbackClock.collectAsState(System.currentTimeMillis())
    return remember(nowPlaying) { derivedStateOf { nowPlaying.remainingMs(clock.value) } }
}

/**
 * "Metti su" that first asks for the notification permission (once per screen) when the
 * persistent notification is enabled and not yet allowed; the record starts either way.
 * [onStarted] runs right after, once the permission dialog (if any) is gone.
 */
@Composable
fun rememberPlayAction(onStarted: (() -> Unit)? = null): (recordKey: String) -> Unit {
    val ui = LocalNowPlaying.current
    // Saved: the activity can be recreated while the permission dialog is up, and the record must still start.
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var asked by rememberSaveable { mutableStateOf(false) }
    val permission = rememberNotificationPermission {
        pending?.let(ui.actions::play)
        pending = null
        onStarted?.invoke()
    }
    return { key ->
        if (ui.notificationEnabled && permission.needed && !asked) {
            asked = true
            pending = key
            permission.request()
        } else {
            ui.actions.play(key)
            onStarted?.invoke()
        }
    }
}

/** "23:10" style countdown. */
fun formatRemaining(ms: Long): String {
    val total = (ms + 999) / 1000
    val h = total / 3600
    val m = total % 3600 / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
