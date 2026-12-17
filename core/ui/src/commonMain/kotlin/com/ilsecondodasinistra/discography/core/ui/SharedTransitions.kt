package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.navigation3.ui.LocalNavAnimatedContentScope

val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

private val CoverSpring = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = Rect.VisibilityThreshold)

/**
 * While the back gesture is dragging the transition the cover waits: the disc goes back into the sleeve first (see `DiscRetractor`),
 * then the cover leaves for its place in the list. Back key and arrow play the normal spring.
 */
private val CoverAfterDisc = tween<Rect>(durationMillis = 400, delayMillis = 170, easing = FastOutSlowInEasing)

/**
 * Whether the pop in progress is dragged by the back gesture (its cover waits for the disc, see [CoverAfterDisc]). NavDisplay asks for a
 * different transition spec for the gesture (`predictivePopTransitionSpec`), which is where the app says so: `isSeeking` is not yet true
 * when the cover chooses how to move.
 */
object BackGesture {
    @Volatile
    var dragging = false
}

/** Shared element between the cover in the list and the big cover in the detail. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCover(recordKey: String): Modifier = sharedElementOrSelf("cover-$recordKey")

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedElementOrSelf(key: String): Modifier {
    val scope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalNavAnimatedContentScope.current
    val boundsTransform = remember { BoundsTransform { _, _ -> if (BackGesture.dragging) CoverAfterDisc else CoverSpring } }
    return with(scope) {
        this@sharedElementOrSelf.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animatedScope,
            boundsTransform = boundsTransform,
        )
    }
}
