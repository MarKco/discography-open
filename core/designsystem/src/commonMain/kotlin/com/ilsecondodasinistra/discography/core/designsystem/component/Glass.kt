package com.ilsecondodasinistra.discography.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/** Haze state of the screen content behind glass bars (set by the app scaffold). */
val LocalHazeState = compositionLocalOf<HazeState?> { null }

/**
 * Frosted glass effect over whatever is registered as haze source. Without [blur] it is an almost opaque surface instead:
 * Haze blurs a copy of the whole source, so any change in it (a disc spinning anywhere in the list) makes every glass
 * draw its blur again, every frame. The plain tint alone left the covers sharp under the bars.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun Modifier.glass(state: HazeState? = LocalHazeState.current, blur: Boolean = true): Modifier {
    state ?: return this
    if (!blur) return background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
    val style = HazeMaterials.thin(MaterialTheme.colorScheme.surface)
    return hazeEffect(state = state, style = style)
}

/** Stops taps and drags from reaching what is drawn under a translucent bar (the same trick `Surface` uses). */
fun Modifier.consumeTouches(): Modifier = pointerInput(Unit) {}
