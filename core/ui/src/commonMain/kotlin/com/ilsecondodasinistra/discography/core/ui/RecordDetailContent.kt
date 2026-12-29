package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.interaction.DragInteraction
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import com.ilsecondodasinistra.discography.core.model.SideTrack
import com.ilsecondodasinistra.discography.core.model.Track
import androidx.compose.runtime.State
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_undo
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_on_the_cover
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listen_deleted
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_first_release
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import com.ilsecondodasinistra.discography.core.model.Listen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.ilsecondodasinistra.discography.core.model.LiveState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.component.consumeTouches
import com.ilsecondodasinistra.discography.core.designsystem.theme.OverlineStyle
import com.ilsecondodasinistra.discography.core.model.DetailBlock
import com.ilsecondodasinistra.discography.core.model.Record
import com.ilsecondodasinistra.discography.core.model.allCredits
import com.ilsecondodasinistra.discography.core.model.creditsOfTrack

/**
 * Full record page: big cover with a vinyl sliding out of the sleeve, gallery strip,
 * personal copy data, tracklist, credits and edition info. Shared by Detail and Random.
 *
 * [coverSharedKey] enables the list → detail shared element transition.
 */
@Composable
fun RecordDetailContent(
    record: Record,
    onArtistClick: (Long) -> Unit,
    onRecordClick: (String) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onImageClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    coverSharedKey: String? = record.summary.key,
    discRetractor: DiscRetractor? = null,
) {
    val colors = rememberCoverColors(record.summary.cover?.path)
    val actions = LocalNowPlaying.current.actions
    // Null until the first emission: "never listened" must not flash on a record that was.
    val listens by remember(actions, record.summary.releaseId) { actions.listens(record.summary.releaseId) }
        .collectAsState<List<Listen>, List<Listen>?>(initial = null)
    val listState = rememberLazyListState()
    // Where the Ascolti card is in the list: written by DetailList while it emits the items.
    val listeningIndex = remember { ItemIndex() }
    // How far the disc has come out of the sleeve: kept here, the cover's lazy item forgets it when it scrolls away. Already
    // on the turntable: the disc is in the middle and nothing comes out (its 200° turn on top of the spinning looked like the
    // turntable speeding up).
    val playing = rememberIsPlaying(record.summary.releaseId)
    val discSlide = remember(record.summary.key) { Animatable(if (playing) 1f else 0f) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(Res.string.core_ui_listen_deleted)
    val undoLabel = stringResource(Res.string.core_ui_undo)
    val listening = DetailListening(
        listens = listens.orEmpty(),
        loaded = listens != null,
        onDelete = { listen ->
            actions.delete(listen)
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar(deletedMessage, undoLabel, duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) actions.restore(listen)
            }
        },
        onCounterClick = { scope.launch { listState.animateScrollToItem(listeningIndex.value) } },
    )
    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val wide = maxWidth > maxHeight && maxWidth >= 600.dp
        val screenWidth = maxWidth
        Backdrop(record, colors)
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                Box(
                    Modifier.weight(0.45f).fillMaxHeight().padding(contentPadding).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CoverWithVinyl(record, colors, coverSharedKey, onImageClick, discSlide, Modifier.fillMaxHeight(0.9f), retractor = discRetractor)
                }
                DetailList(
                    record, colors, listening, listeningIndex, listState, onArtistClick, onRecordClick, onSeparationClick, onImageClick,
                    Modifier.weight(0.55f),
                    contentPadding,
                    header = { TitleBlock(record, colors, listening, onArtistClick, onRecordClick) },
                )
            }
        } else {
            DetailList(
                record, colors, listening, listeningIndex, listState, onArtistClick, onRecordClick, onSeparationClick, onImageClick,
                Modifier.fillMaxSize(),
                contentPadding,
                header = {
                    Column {
                        CoverWithVinyl(
                            record, colors, coverSharedKey, onImageClick, discSlide,
                            Modifier.fillMaxWidth(0.8f).padding(start = 20.dp, top = 8.dp),
                            // The sleeve sits left to leave room for the pulled out disc: once
                            // playing, the disc moves to the horizontal center of the screen.
                            playingShift = screenWidth * 0.1f - 10.dp,
                            retractor = discRetractor,
                        )
                        Spacer(Modifier.height(24.dp))
                        TitleBlock(record, colors, listening, onArtistClick, onRecordClick)
                    }
                },
            )
        }
        StatusBarScrim()
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).padding(bottom = contentPadding.calculateBottomPadding()),
        )
    }
}

private class DetailListening(
    val listens: List<Listen>,
    val loaded: Boolean,
    val onDelete: (Listen) -> Unit,
    val onCounterClick: () -> Unit,
)

/** Keeps the status bar readable when the content scrolls under it. */
@Composable
fun StatusBarScrim() {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val background = MaterialTheme.colorScheme.background
    Box(
        Modifier.fillMaxWidth().height(top + 16.dp).consumeTouches().background(
            Brush.verticalGradient(0f to background.copy(alpha = 0.9f), 1f to Color.Transparent),
        ),
    )
}

@Composable
private fun TitleBlock(record: Record, colors: CoverColors, listening: DetailListening, onArtistClick: (Long) -> Unit, onRecordClick: (String) -> Unit) {
    val summary = record.summary
    Column(Modifier.padding(horizontal = 20.dp)) {
        var choosingLive by remember { mutableStateOf(false) }
        // The "LIVE" tag sits right of the title, level with its first line: it costs some width instead of a whole row.
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(summary.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f, fill = true))
            LiveTag(summary.live, onClick = { choosingLive = true }, modifier = Modifier.padding(top = 9.dp))
        }
        if (choosingLive) LiveDialog(summary) { choosingLive = false }
        Spacer(Modifier.height(4.dp))
        val artists = record.artists
        if (artists.isEmpty()) {
            Text(summary.artist, style = MaterialTheme.typography.titleLarge, color = colors.accent)
        } else {
            FlowRow(verticalArrangement = Arrangement.Center) {
                artists.forEach { artist ->
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.accent,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onArtistClick(artist.artistId) },
                    )
                    artist.join?.takeIf { it.isNotBlank() }?.let { join ->
                        Text(
                            text = if (join == ",") ", " else " $join ",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.accent.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
        if (record.coverArtist.isNotBlank() && record.coverArtist != summary.artist) {
            Text(
                stringResource(Res.string.core_ui_on_the_cover, record.coverArtist),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        MoodChips(summary.releaseId, colors.accent, onRecordClick)
        Spacer(Modifier.height(10.dp))
        val meta = listOfNotNull(summary.year?.toString(), record.country?.takeIf { it.isNotBlank() }, summary.label.takeIf { it.isNotBlank() }, summary.formatDisplay)
        Text(
            meta.joinToString("  ·  "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (summary.originalYear != null && summary.originalYear != summary.year) {
            Text(
                "${stringResource(Res.string.core_ui_first_release)} ${summary.originalYear}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ListenCounter(listening.listens, colors.accent, listening.onCounterClick)
    }
}

@Composable
private fun DetailList(
    record: Record,
    colors: CoverColors,
    listening: DetailListening,
    listeningIndex: ItemIndex,
    state: LazyListState,
    onArtistClick: (Long) -> Unit,
    onRecordClick: (String) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onImageClick: (Int) -> Unit,
    modifier: Modifier,
    contentPadding: PaddingValues,
    header: @Composable () -> Unit,
) {
    val order = LocalNowPlaying.current.detailOrder
    val lookup = LocalCreditLookup.current
    val lyricsLinks = LocalLyrics.current
    val lyricsInfo by produceState(emptyMap<String, TrackLyricsInfo>(), record.summary.releaseId, lyricsLinks) {
        value = lyricsLinks?.info(record.summary.releaseId).orEmpty()
    }
    val scope = rememberCoroutineScope()
    // The song playing now, when the record was put on by "Riconosci": its row is highlighted and the list follows it.
    val current = rememberCurrentTrack(record.summary.releaseId)
    // A long press on a track of that session = "the record is here": the track starts now.
    val nowPlayingUi = LocalNowPlaying.current
    val haptic = LocalHapticFeedback.current
    val session = nowPlayingUi.nowPlaying?.takeIf { it.releaseId == record.summary.releaseId && it.recognized && it.side.isNotEmpty() }
    val onTrackLongClick: ((Track) -> Unit)? = session?.let { playing ->
        { track ->
            if (playing.side.any { it.position == track.position && it.title == track.title }) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                nowPlayingUi.actions.startTrack(track.position, track.title)
            }
        }
    }
    val trackListIndex = remember { ItemIndex() }
    FollowCurrentTrack(current, record.tracklist, trackListIndex, state)
    // A tapped person in the credits who is on more than one disc: the records of the collection they appear on.
    var picked by remember { mutableStateOf<PickedPerson?>(null) }
    // The track whose row was tapped: who plays on it.
    var openTrack by rememberSaveable { mutableStateOf<Int?>(null) }
    val openPerson: (Long, String) -> Unit = { id, name ->
        scope.launch {
            // Someone who is on this disc only has nothing to list: straight to their page. Copies of one release count once.
            val discs = lookup.recordsOf(id).first().distinctBy { it.releaseId }.size
            if (discs <= 1) onArtistClick(id) else picked = PickedPerson(id, name)
        }
    }
    LazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
    ) {
        // Counted, so that the Ascolti card's index is known whatever the blocks above it add.
        val items = CountingScope(this)
        items.item(key = "header") { header() }
        if (record.images.size > 1) {
            items.item(key = "gallery") { GalleryStrip(record, onImageClick) }
        }
        // The blocks follow the order chosen in Settings.
        order.forEach { block ->
            when (block) {
                DetailBlock.MyCopy -> items.item(key = "copy") { MyCopyCard(record, colors) }
                DetailBlock.Tracklist -> {
                    trackListIndex.value = items.count
                    items.tracklist(
                        record.tracklist, colors, record.credits,
                        lyrics = lyricsInfo,
                        onLyricsClick = { position -> lyricsLinks?.open(record.summary.key, position) },
                        current = current,
                        onTrackLongClick = onTrackLongClick,
                    ) { openTrack = it }
                }
                DetailBlock.Purchase -> items.item(key = "purchase") { PurchaseCard(record.summary, record.mediaCondition, colors) }
                DetailBlock.Listening -> {
                    listeningIndex.value = items.count
                    items.item(key = "listening") { ListeningCard(record.summary.key, record.summary.releaseId, listening.listens, listening.loaded, colors, listening.onDelete) }
                }
                DetailBlock.Timing -> items.item(key = "timing") { RecordTimingCard(listening.listens, colors) }
                DetailBlock.Radar -> items.item(key = "radar") { RadarMiniCard(record.summary.releaseId, colors) }
DetailBlock.Credits -> items.credits(record.allCredits(), openPerson)
                DetailBlock.Edition -> items.edition(record)
            }
        }
        items.item(key = "bottom") { Spacer(Modifier.height(32.dp)) }
    }
    openTrack?.let { index ->
        record.tracklist.getOrNull(index)?.let { track ->
            TrackCreditsSheet(
                title = track.title,
                credits = remember(record, index) { record.creditsOfTrack(index) },
                onDismiss = { openTrack = null },
                onPersonClick = { id, name -> openTrack = null; openPerson(id, name) },
                notesOnly = lyricsInfo[track.position]?.text == false,
                onLyrics = track.position.takeIf { it in lyricsInfo }?.let { position -> { openTrack = null; lyricsLinks?.open(record.summary.key, position) } },
            )
        }
    }
    picked?.let { pick ->
        val records by remember(pick) { lookup.recordsOf(pick.artistId) }.collectAsState(initial = emptyList())
        CreditRecordsSheet(
            title = pick.name,
            records = records,
            artistId = pick.artistId,
            onDismiss = { picked = null },
            onArtistClick = { picked = null; onArtistClick(it) },
            onSeparationClick = { picked = null; onSeparationClick(it) },
            onRecordClick = { picked = null; onRecordClick(it) },
        )
    }
}

/**
 * Scrolls the list to the song playing when the screen opens and each time the song changes, unless the user has been dragging the
 * list in the last [USER_SCROLL_QUIET_MS]: someone reading the credits must not be pulled away.
 */
@Composable
private fun FollowCurrentTrack(current: State<SideTrack?>, tracks: List<Track>, tracklistStart: ItemIndex, state: LazyListState) {
    var lastDrag by remember { mutableStateOf(0L) }
    LaunchedEffect(state) {
        state.interactionSource.interactions.collect { if (it is DragInteraction.Start) lastDrag = System.currentTimeMillis() }
    }
    val offsets = remember(tracks) { tracklistOffsets(tracks) }
    val position = current.value
    LaunchedEffect(position?.position, position?.title) {
        val playing = position ?: return@LaunchedEffect
        val index = tracks.indexOfFirst { it.position == playing.position && it.title == playing.title }.takeIf { it >= 0 } ?: return@LaunchedEffect
        if (System.currentTimeMillis() - lastDrag < USER_SCROLL_QUIET_MS) return@LaunchedEffect
        // Let the screen finish arriving (the cover flies in) before the list moves under it.
        delay(400)
        val target = tracklistStart.value + (offsets[index] ?: return@LaunchedEffect)
        // A third of the way down, like the lyrics.
        state.animateScrollToItem(target, scrollOffset = -(state.layoutInfo.viewportSize.height / 3))
    }
}

private const val USER_SCROLL_QUIET_MS = 10_000L

/** The person whose row was tapped in the credits. */
private data class PickedPerson(val artistId: Long, val name: String)

/** A list position written while the list is built (not a State: reading it must not recompose). */
private class ItemIndex {
    var value = 0
}

/** Counts the items emitted through it. */
private class CountingScope(private val scope: LazyListScope) : LazyListScope by scope {
    var count = 0
        private set

    override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
        count++
        scope.item(key, contentType, content)
    }

    override fun items(
        count: Int,
        key: ((index: Int) -> Any)?,
        contentType: (index: Int) -> Any?,
        itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
    ) {
        this.count += count
        scope.items(count, key, contentType, itemContent)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, top: androidx.compose.ui.unit.Dp = 24.dp) {
    Text(
        text.uppercase(),
        style = OverlineStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = top, bottom = 8.dp),
    )
}

@Composable
internal fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(120.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
    }
}

