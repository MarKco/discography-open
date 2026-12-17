package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_now_playing_open
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.model.NowPlaying
import kotlin.math.PI
import kotlin.math.sin

private const val NOTES = 3
private const val NOTE_CYCLE_MS = 3_600

/**
 * The app's record as a shortcut to what is on the turntable: while a record plays it turns at 33⅓ rpm, lets notes float
 * up and a tap calls [onOpen] with the key of the playing copy. Idle it is a still record (not tappable), or with
 * [hideWhenIdle] it isn't there at all.
 */
@Composable
fun NowPlayingLogo(
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    hideWhenIdle: Boolean = false,
) {
    val nowPlaying = LocalNowPlaying.current.shortcut
    // A tap shows the card of the record on the turntable (with the way to open it); where there is none, it opens the record.
    val card = LocalPlayingCard.current
    val playing = nowPlaying != null
    AnimatedVisibility(
        visible = playing || !hideWhenIdle,
        modifier = modifier,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
    ) {
        Box(Modifier.size(size)) {
            VinylDisc(Modifier.fillMaxSize(), spinning = playing)
            if (nowPlaying != null) {
                val label = stringResource(Res.string.core_ui_now_playing_open, nowPlaying.title)
                Box(
                    Modifier.fillMaxSize().clip(CircleShape)
                        .clickable(onClickLabel = label, role = Role.Button) { if (card != null) card.show() else onOpen(nowPlaying.instanceKey) },
                )
            }
            FloatingNotes(playing, size)
        }
    }
}

/** Notes rising from the top-right of the record, one every 1.2 s; they fade in and out and stop when [playing] ends. */
@Composable
private fun FloatingNotes(playing: Boolean, size: Dp) {
    val gain by animateFloatAsState(if (playing) 1f else 0f, tween(600), label = "notesGain")
    if (gain == 0f) return
    val phase by rememberInfiniteTransition(label = "notes").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(NOTE_CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "notePhase",
    )
    val colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.secondary)
    Box(Modifier.size(size)) {
        repeat(NOTES) { k ->
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = colors[k],
                // Read while drawing: the three notes move every frame without recomposing anything.
                modifier = Modifier.align(Alignment.TopEnd).size(size * 0.42f).graphicsLayer {
                    val p = (phase + k / NOTES.toFloat()) % 1f
                    val unit = size.toPx()
                    alpha = sin(p * PI).toFloat() * gain
                    translationY = -p * unit * 0.95f
                    translationX = (p * 0.55f + sin(p * 2 * PI + k * 2.1).toFloat() * 0.12f) * unit
                    scaleX = 0.7f + 0.3f * p
                    scaleY = scaleX
                },
            )
        }
    }
}

/** The record on the turntable when the turning logo and its shortcuts are on (setting "Icona che gira"), else null. */
val NowPlayingUi.shortcut: NowPlaying? get() = nowPlaying.takeIf { nowPlayingLogo }
