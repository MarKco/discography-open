package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize
import org.jetbrains.compose.resources.stringResource

/**
 * "Riconosci il disco": listens to the record that is turning, finds the song with Shazam and puts the record on the turntable (replacing the one that was playing).
 * [currentReleaseId] = the record whose page this is: when the song is on several records, that one wins. Hidden by the setting; [compact] is the small one that sits above another button. While [visible] is false (the page is being scrolled down, see [ScrollHide])
 * it slips off the right edge; when it comes back it peeks in and settles with a little bounce.
 */
@Composable
fun RecognizeFab(modifier: Modifier = Modifier, compact: Boolean = false, visible: Boolean = true, currentReleaseId: Long? = null) {
    if (!LocalNowPlaying.current.songRecognition) return
    val recognize = rememberRecognizeAction(currentReleaseId)
    val description = stringResource(Res.string.core_ui_recognize)
    val moving = Modifier.slideAwayWhenScrolled(visible)
        .then(modifier)
        .semantics { contentDescription = description }
    if (compact) {
        SmallFloatingActionButton(onClick = recognize, modifier = moving) { RecognizeIcon(26.dp) }
    } else {
        FloatingActionButton(onClick = recognize, modifier = moving) { RecognizeIcon(32.dp) }
    }
}

/**
 * What a floating button does while the page is scrolled down ([visible] false, see [ScrollHide]): it slips off the right edge (the button, its margin and its shadow)
 * and, when it comes back, peeks in and settles with a little bounce. Shared by every button of the column so they leave and return together.
 */
@Composable
fun Modifier.slideAwayWhenScrolled(visible: Boolean): Modifier {
    val away by animateDpAsState(
        if (visible) 0.dp else 96.dp,
        animationSpec = if (visible) spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow) else tween(180, easing = FastOutLinearInEasing),
        label = "fabOffset",
    )
    return offset { IntOffset(away.roundToPx(), 0) }
}

/** A record with a microphone on its corner: it listens to a record and finds which one it is. */
@Composable
fun RecognizeIcon(size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size)) {
        VinylDisc(Modifier.size(size))
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(size * 0.14f, size * 0.14f)
                .size(size * 0.52f)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(size * 0.34f))
        }
    }
}
