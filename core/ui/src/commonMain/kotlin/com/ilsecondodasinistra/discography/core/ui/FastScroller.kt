package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

private const val HIDE_AFTER_MS = 1_500L

/**
 * A thin bar on the edge of a view: it shows while the content moves, carries a thumb you can drag to jump, and a bubble
 * ([label]) tells where you would land. [horizontal] = along the bottom (Cover flow), else on the right.
 *
 * The container takes the touch before its children see it (initial pass), but only on the thumb and only while the bar is
 * visible: anywhere else the touch goes to the content, so scrolling and tapping at the edge still work.
 * [movement] is any value that changes while the content moves (read as snapshot state), [fraction] is the position 0..1
 * (read while drawing), [onScrub] gets the wanted position while dragging. [contentPadding] is the room taken by the
 * header and the bottom bar: the track runs inside it.
 */
@Composable
fun FastScroller(
    movement: () -> Any?,
    fraction: () -> Float,
    label: () -> String?,
    onScrub: (Float) -> Unit,
    modifier: Modifier = Modifier,
    horizontal: Boolean = false,
    enabled: () -> Boolean = { true },
    contentPadding: PaddingValues = PaddingValues(),
    content: @Composable () -> Unit,
) {
    var active by remember { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // The first value is where the content already is; every change after it is the content moving.
        snapshotFlow { movement() }.drop(1).collectLatest {
            active = true
            delay(HIDE_AFTER_MS)
            active = false
        }
    }
    val visible by animateFloatAsState(if (active || scrubbing) 1f else 0f, label = "fastScroller")
    val currentFraction by rememberUpdatedState(fraction)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentScrub by rememberUpdatedState(onScrub)
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    val thumbColor = MaterialTheme.colorScheme.primary

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(horizontal, contentPadding) {
                val track = Track(horizontal, density, contentPadding.calculateTopPadding().toPx(), contentPadding.calculateBottomPadding().toPx())
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val bounds = Size(size.width.toFloat(), size.height.toFloat())
                    if (visible < 0.3f || !currentEnabled() || !track.hit(bounds, down.position, currentFraction())) return@awaitEachGesture
                    // Keep the finger where it grabbed the thumb: the thumb doesn't jump under it.
                    val grab = track.along(down.position) - track.thumbCentre(bounds, currentFraction())
                    down.consume()
                    scrubbing = true
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (!change.pressed) break
                            currentScrub(track.fractionAt(bounds, track.along(change.position) - grab))
                        }
                    } finally {
                        scrubbing = false
                    }
                }
            },
    ) {
        content()
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = visible }) {
            if (!enabled()) return@Canvas
            val track = Track(horizontal, density, contentPadding.calculateTopPadding().toPx(), contentPadding.calculateBottomPadding().toPx())
            val start = track.start(size)
            val end = track.end(size)
            val line = track.line(size)
            val thumb = track.thumbStart(size, fraction())
            val width = 3.dp.toPx()
            val radius = CornerRadius(3.dp.toPx())
            if (horizontal) {
                drawLine(trackColor, Offset(start, line), Offset(end, line), strokeWidth = width, cap = StrokeCap.Round)
                drawRoundRect(thumbColor, Offset(thumb, line - 3.dp.toPx()), Size(track.thumbLength, 6.dp.toPx()), radius)
            } else {
                drawLine(trackColor, Offset(line, start), Offset(line, end), strokeWidth = width, cap = StrokeCap.Round)
                drawRoundRect(thumbColor, Offset(line - 3.dp.toPx(), thumb), Size(6.dp.toPx(), track.thumbLength), radius)
            }
        }
        if (scrubbing) {
            val text = label()
            if (!text.isNullOrEmpty()) {
                // Placed well away from the bar: the finger on the thumb must not cover it.
                Box(
                    Modifier.layout { measurable, constraints ->
                        val bubble = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            val track = Track(horizontal, density, contentPadding.calculateTopPadding().toPx(), contentPadding.calculateBottomPadding().toPx())
                            val bounds = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
                            val centre = track.thumbCentre(bounds, fraction())
                            if (horizontal) {
                                val margin = 8.dp.roundToPx()
                                val x = (centre - bubble.width / 2f).roundToInt().coerceIn(margin, (constraints.maxWidth - bubble.width - margin).coerceAtLeast(margin))
                                bubble.place(x, (track.line(bounds) - BUBBLE_GAP.toPx() - bubble.height).roundToInt())
                            } else {
                                bubble.place((bounds.width - BUBBLE_GAP.toPx() - bubble.width).roundToInt(), (centre - bubble.height / 2f).roundToInt())
                            }
                        }
                    },
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
        }
    }
}

/** Distance between the bar and the bubble: wider than a finger, which would cover the bubble. */
private val BUBBLE_GAP = 72.dp

/** Where the bar lies, in pixels of the container. */
private class Track(val horizontal: Boolean, private val density: Float, private val padTop: Float, private val padBottom: Float) {
    private fun dp(value: Float) = value * density

    val thumbLength = dp(36f)

    /** Position along the bar of a touch. */
    fun along(position: Offset) = if (horizontal) position.x else position.y

    fun start(bounds: Size) = if (horizontal) dp(24f) else padTop + dp(12f)

    fun end(bounds: Size) = if (horizontal) bounds.width - dp(24f) else bounds.height - padBottom - dp(12f)

    /** The line of the bar, across it. */
    fun line(bounds: Size) = if (horizontal) bounds.height - padBottom - dp(10f) else bounds.width - dp(8f)

    private fun range(bounds: Size) = (end(bounds) - start(bounds) - thumbLength).coerceAtLeast(1f)

    fun thumbStart(bounds: Size, fraction: Float) = start(bounds) + range(bounds) * fraction.coerceIn(0f, 1f)

    fun thumbCentre(bounds: Size, fraction: Float) = thumbStart(bounds, fraction) + thumbLength / 2

    fun hit(bounds: Size, position: Offset, fraction: Float): Boolean {
        val near = if (horizontal) (position.y - line(bounds)).absoluteValue <= dp(28f) else position.x >= bounds.width - dp(44f)
        return near && (along(position) - thumbCentre(bounds, fraction)).absoluteValue <= dp(40f)
    }

    /** The position 0..1 of a thumb whose centre is at [centre]. */
    fun fractionAt(bounds: Size, centre: Float) = ((centre - start(bounds) - thumbLength / 2) / range(bounds)).coerceIn(0f, 1f)
}

/** How far down a lazy list is: 0 at the top, 1 when the last item shows. */
fun LazyListState.scrollFraction(): Float = layoutInfo.run {
    val range = totalItemsCount - visibleItemsInfo.size
    if (range <= 0) 0f else (firstVisibleItemIndex.toFloat() / range).coerceIn(0f, 1f)
}

suspend fun LazyListState.scrollToFraction(fraction: Float) {
    val range = layoutInfo.run { totalItemsCount - visibleItemsInfo.size }
    scrollToItem((fraction * range.coerceAtLeast(0)).roundToInt())
}

val LazyListState.canScroll: Boolean get() = layoutInfo.run { totalItemsCount > visibleItemsInfo.size }

fun LazyGridState.scrollFraction(): Float = layoutInfo.run {
    val range = totalItemsCount - visibleItemsInfo.size
    if (range <= 0) 0f else (firstVisibleItemIndex.toFloat() / range).coerceIn(0f, 1f)
}

suspend fun LazyGridState.scrollToFraction(fraction: Float) {
    val range = layoutInfo.run { totalItemsCount - visibleItemsInfo.size }
    scrollToItem((fraction * range.coerceAtLeast(0)).roundToInt())
}

val LazyGridState.canScroll: Boolean get() = layoutInfo.run { totalItemsCount > visibleItemsInfo.size }
