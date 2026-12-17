package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import kotlinx.coroutines.launch

private const val RETRACT_MILLIS = 450

/**
 * Pulls the record back into its sleeve when the detail screen is left; [CoverWithVinyl] draws it. Two sources, the larger wins:
 * [progress] (the arrow button: the disc goes first, then the screen leaves) and the exit of the screen's own navigation
 * transition (back key and gesture: the disc follows the system preview, whose progress NavDisplay drives).
 */
@Stable
class DiscRetractor internal constructor() {
    /** 0 = disc as shown, 1 = fully back in the sleeve. */
    internal val progress = Animatable(0f)

    /**
     * The disc is out of the sleeve (not on the turntable, entry animation under way or done): there is something to pull back.
     * Asked when the arrow is tapped: a function, so the cover doesn't read its animations while composing.
     */
    internal var discOut: () -> Boolean = { false }

    /** The screen's exit follows the disc only when it is a way back: opening an artist or the gallery leaves it alone. */
    var followExit by mutableStateOf(true)
}

@Composable
fun rememberDiscRetractor(): DiscRetractor = remember { DiscRetractor() }

/**
 * How far the navigation exit of this screen has got (0..1), driven by the back gesture while it is being dragged. Short on
 * purpose: the disc must be back in the sleeve before the cover (a shared element) has gone far. Read it while drawing: it
 * moves every frame of the exit.
 */
@Composable
internal fun rememberNavExitProgress(retractor: DiscRetractor?): () -> Float {
    if (retractor == null) return NoExit
    val transition = LocalNavAnimatedContentScope.current.transition
    val exit = transition.animateFloat(transitionSpec = { tween(120, easing = FastOutSlowInEasing) }, label = "discExit") {
        if (it == EnterExitState.PostExit) 1f else 0f
    }
    return remember(retractor, exit) { { if (retractor.followExit) exit.value else 0f } }
}

private val NoExit = { 0f }

/**
 * The arrow button of a detail screen: the disc slides back into the sleeve over [RETRACT_MILLIS], then [onBack] runs (the shared
 * cover transition to the list). Without a disc out of the sleeve (on the turntable, not shown yet) [onBack] runs at once.
 * The back key and gesture are not touched: they keep the system preview, with the disc following it.
 */
@Composable
fun rememberDiscBack(retractor: DiscRetractor, onBack: () -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val currentOnBack by rememberUpdatedState(onBack)
    return {
        if (!retractor.discOut()) {
            currentOnBack()
        } else if (!retractor.progress.isRunning) {
            scope.launch {
                val left = 1f - retractor.progress.value
                retractor.progress.animateTo(1f, tween((RETRACT_MILLIS * left).toInt(), easing = FastOutSlowInEasing))
                currentOnBack()
            }
        }
    }
}
