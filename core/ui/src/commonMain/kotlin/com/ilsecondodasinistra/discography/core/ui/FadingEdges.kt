package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Fades the content of a scrolling list into transparency at the ends where there is more to scroll to, so it does not stop sharply at the edge of the card or of the screen.
 * An end with nothing beyond it (the list is at its start or its end, or it all fits) is left alone: the first or the last item is not dimmed for nothing.
 * [reverseLayout] must be the list's own: with it the start of the list is at the far end (the newest is at the right of a timeline strip).
 * Transparent, not painted in a colour: it works over any background and in both themes.
 */
fun Modifier.fadingEdges(state: LazyListState, vertical: Boolean, reverseLayout: Boolean = false, length: Dp = 16.dp): Modifier = composed {
    val before by animateFloatAsState(if (state.canScrollBackward) 1f else 0f, label = "fade-before")
    val after by animateFloatAsState(if (state.canScrollForward) 1f else 0f, label = "fade-after")
    // What lies before the first visible item is at the left/top, except in a reversed list where it is at the right/bottom.
    val leading = if (reverseLayout) after else before
    val trailing = if (reverseLayout) before else after
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fade = length.toPx()
            if (leading > 0.001f) fadeEnd(vertical, atStart = true, fade, leading)
            if (trailing > 0.001f) fadeEnd(vertical, atStart = false, fade, trailing)
        }
}

/** Multiplies the alpha of the pixels of one end by a ramp from (1 − [strength]) at the very edge to 1 [fade] pixels in. */
private fun DrawScope.fadeEnd(vertical: Boolean, atStart: Boolean, fade: Float, strength: Float) {
    val edge = Color.Black.copy(alpha = 1f - strength)
    val full = Color.Black
    val length = if (vertical) size.height else size.width
    val from = if (atStart) 0f else length - fade
    val colors = if (atStart) listOf(edge, full) else listOf(full, edge)
    val brush = if (vertical) Brush.verticalGradient(colors, startY = from, endY = from + fade) else Brush.horizontalGradient(colors, startX = from, endX = from + fade)
    val topLeft = if (vertical) Offset(0f, from) else Offset(from, 0f)
    val area = if (vertical) Size(size.width, fade) else Size(fade, size.height)
    drawRect(brush, topLeft, area, blendMode = BlendMode.DstIn)
}
