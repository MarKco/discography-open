package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_cancel
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_now_playing_open
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_playing_card_label
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_playing_card_open
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** How long the card stays once the finger is off it. */
private const val CARD_MILLIS = 5_000

/**
 * Asks [PlayingCardHost] to show the card of what is on the turntable (a tap on the turning record of the home). Provided at the root; null where there is no host,
 * and then the logo opens the record as it did before.
 */
@Stable
class PlayingCardController {
    internal var shown by mutableStateOf<PlayingCardRequest?>(null)
    private var counter by mutableIntStateOf(0)

    /** The card of the record on the turntable now. */
    fun show() {
        counter += 1
        shown = PlayingCardRequest(counter, record = null, undoable = false, heardTitle = null)
    }

    internal fun show(record: RecordSummary, undoable: Boolean, heardTitle: String?) {
        counter += 1
        shown = PlayingCardRequest(counter, record, undoable, heardTitle)
    }

    /** Closes the card (it also closes by itself when the user goes to another screen or tab). */
    fun hide() { shown = null }
}

internal class PlayingCardRequest(val id: Int, val record: RecordSummary?, val undoable: Boolean, val heardTitle: String?)

val LocalPlayingCard = androidx.compose.runtime.staticCompositionLocalOf<PlayingCardController?> { null }

/**
 * The bottom card with the record that is on the turntable: its sleeve (with the record turning behind it), title, artist, year, the song when it is known, and the way to
 * open the record. It shows when "Riconosci il disco" put a record on (with "Annulla") and when the turning record of the home is tapped; it goes away when it is pulled down
 * or 5 seconds after the last touch, and it closes by itself as soon as the user goes somewhere else (another screen or tab: the host's caller calls [PlayingCardController.hide]).
 * It does not dim the app: it is a panel, not a modal sheet.
 *
 * [openRecord] opens the detail; [recordOnScreen] is the key of the record whose detail is the page now, because there the button would lead nowhere.
 */
@Composable
fun PlayingCardHost(controller: PlayingCardController, openRecord: (String) -> Unit, recordOnScreen: String?) {
    val recognition = LocalRecognition.current
    val state = recognition.state
    // A recognition that put a record on: the card replaces the old "Ora in ascolto" message.
    LaunchedEffect(state) {
        if (state is RecognitionState.Started) {
            controller.show(state.record, state.undoable, state.song?.title)
            recognition.actions.dismiss()
        }
    }
    val request = controller.shown
    val nowPlaying = LocalNowPlaying.current.nowPlaying
    // Nothing on the turntable (it ended, or was stopped): nothing to show.
    LaunchedEffect(nowPlaying == null) { if (nowPlaying == null) controller.hide() }
    AnimatedVisibility(
        visible = request != null && nowPlaying != null,
        enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(200)),
        exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180)),
    ) {
        // The last request stays in the layout while the card slides away.
        val shown = remember { mutableStateOf(request) }
        if (request != null) shown.value = request
        shown.value?.let { req ->
            PlayingCard(
                request = req,
                onOpen = { key -> controller.hide(); openRecord(key) },
                onUndo = { controller.hide(); recognition.actions.undo() },
                onDismiss = controller::hide,
                recordOnScreen = recordOnScreen,
            )
        }
    }
}

@Composable
private fun PlayingCard(request: PlayingCardRequest, onOpen: (String) -> Unit, onUndo: () -> Unit, onDismiss: () -> Unit, recordOnScreen: String?) {
    val nowPlaying = LocalNowPlaying.current.nowPlaying ?: return
    val actions = LocalRecognition.current.actions
    val summary = request.record ?: produceState<RecordSummary?>(null, nowPlaying.instanceKey) {
        value = actions.summaryOf(nowPlaying.instanceKey)
    }.value
    val coverPath = summary?.cover?.path ?: nowPlaying.coverPath
    val title = summary?.title ?: nowPlaying.title
    val artist = summary?.artist ?: nowPlaying.artist
    val details = listOfNotNull(summary?.year?.toString(), summary?.label?.takeIf { it.isNotBlank() }).joinToString(" · ")
    // The song: the one playing when the position is known, else what was heard at the recognition.
    val track by rememberCurrentTrack(nowPlaying.releaseId)
    val song = track?.title ?: request.heardTitle
    val colors = rememberCoverColors(coverPath)
    val surface = MaterialTheme.colorScheme.surface
    // The sleeve's colours tint the card (as in the picture to share); the text follows what is behind it.
    val top = lerp(colors.backdrop, colors.accent, 0.35f).compositeOver(surface)
    val bottom = lerp(top, Color.Black, 0.22f)
    val onCard = if (top.luminance() > 0.45f) Color(0xFF1B1B1F) else Color.White
    val canOpen = recordOnScreen != nowPlaying.instanceKey

    // Pulled down = gone; the timer waits while a finger is on the card and starts again (5 s) when it lets go.
    val drag = remember { Animatable(0f) }
    var touching by remember { mutableStateOf(false) }
    val progress = remember(request.id) { Animatable(1f) }
    val dismiss = rememberUpdatedState(onDismiss)
    LaunchedEffect(request.id, touching) {
        progress.snapTo(1f)
        if (!touching) {
            progress.animateTo(0f, tween(CARD_MILLIS, easing = LinearEasing))
            dismiss.value()
        }
    }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp)
                .padding(bottom = 8.dp)
                .offset { IntOffset(0, drag.value.roundToInt().coerceAtLeast(0)) }
                .shadow(18.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(top, bottom)))
                // Watches the touches without taking them (initial pass): the buttons and the sleeve still work.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        touching = true
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                        } while (event.changes.any { it.pressed })
                        touching = false
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (drag.value > 72.dp.toPx()) { drag.animateTo(size.height.toFloat(), tween(160)); dismiss.value() }
                                else drag.animateTo(0f, spring(dampingRatio = 0.75f))
                            }
                        },
                        onDragCancel = { scope.launch { drag.animateTo(0f, spring()) } },
                    ) { _, amount -> scope.launch { drag.snapTo((drag.value + amount).coerceAtLeast(0f)) } }
                },
        ) {
            Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 16.dp)) {
                // The grab handle: it says the card can be pulled down.
                Box(Modifier.align(Alignment.CenterHorizontally).size(36.dp, 4.dp).clip(CircleShape).background(onCard.copy(alpha = 0.3f)))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // The sleeve with its record turning out of the right side.
                    Box(Modifier.size(width = 150.dp, height = 112.dp)) {
                        VinylDisc(Modifier.size(112.dp).align(Alignment.CenterEnd), labelColor = colors.accent, spinning = true)
                        val sleeve = Modifier.size(112.dp).shadow(10.dp, RoundedCornerShape(6.dp)).clip(RoundedCornerShape(6.dp))
                        CatalogImage(
                            coverPath, null,
                            sleeve.then(if (canOpen) Modifier.clickable(role = Role.Button, onClickLabel = stringResource(Res.string.core_ui_playing_card_open)) { onOpen(nowPlaying.instanceKey) } else Modifier),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TrackEqualizer(colors.accent, stringResource(Res.string.core_ui_now_playing_open, title), size = 14.dp)
                            Text(
                                stringResource(Res.string.core_ui_playing_card_label).uppercase(),
                                color = onCard.copy(alpha = 0.75f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(title, color = onCard, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(artist, color = onCard.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (details.isNotEmpty()) {
                            Text(details, color = onCard.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (!song.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MusicNote, null, tint = onCard.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(song, color = onCard, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (canOpen || request.undoable) {
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (canOpen) {
                            Button(
                                onClick = { onOpen(nowPlaying.instanceKey) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = onCard, contentColor = top),
                            ) { Text(stringResource(Res.string.core_ui_playing_card_open)) }
                        }
                        if (request.undoable) {
                            TextButton(onClick = onUndo, colors = ButtonDefaults.textButtonColors(contentColor = onCard)) { Text(stringResource(Res.string.core_ui_cancel)) }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                // The time left before it goes away.
                Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(onCard.copy(alpha = 0.15f))) {
                    Box(Modifier.fillMaxWidth(progress.value).height(3.dp).clip(CircleShape).background(onCard.copy(alpha = 0.7f)))
                }
            }
        }
    }
}
