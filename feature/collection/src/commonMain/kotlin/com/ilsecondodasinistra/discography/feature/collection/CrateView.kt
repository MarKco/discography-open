package com.ilsecondodasinistra.discography.feature.collection

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.ArtistCredit
import com.ilsecondodasinistra.discography.core.model.CollectionFilter
import com.ilsecondodasinistra.discography.core.model.SortOrder
import com.ilsecondodasinistra.discography.core.ui.FastScroller
import com.ilsecondodasinistra.discography.core.ui.PlayingCover
import com.ilsecondodasinistra.discography.core.ui.PlayingCoverStyle
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.sharedCover
import kotlin.math.absoluteValue
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Records seen behind the one in front, each showing a strip of its top edge. */
private const val DEPTH = 4

/**
 * Visible strip of each record behind the next one, as a fraction of the cover. A record behind is also scaled down
 * (about its bottom edge) by [SHRINK] per step, which lowers its top, so it is lifted by [LIFT] to make up for it.
 */
private const val STRIP = 0.09f
private const val SHRINK = 0.04f
private const val LIFT = STRIP + SHRINK

/** Distance a finger drags to flip one record, as a fraction of the cover. */
private const val FLIP_DRAG = 0.55f

/** A release faster than this (px/s) decides the direction; a slower one follows where the finger went. */
private const val FLICK_VELOCITY = 500f

/** Dragged less than this much of a flip and let go slowly: the record goes back instead of falling. */
private const val MIN_FLIP = 0.1f

private val CaptionHeight = 120.dp
private val CaptionGap = 20.dp
private val PileMargin = 8.dp

/** Width kept free on each side of the pile for [CrateSideActions]: a 48 dp button and a gap. */
private val SideInset = 56.dp

/** Buttons beside the front record (the Wish-listening screen: "Metti su" on one side, remove on the other). */
internal class CrateSideActions(
    val start: @Composable (RecordItem) -> Unit,
    val end: @Composable (RecordItem) -> Unit,
)

/**
 * "Crate digging": the records stand in a pile, only the front one in full, the others as strips of their top edge.
 * Dragging down tips the front record forward and down, out of the pile, to show the next one; dragging up brings it back.
 * It follows the finger but never stays half way and never moves more than one record per gesture: on release it
 * always falls (or comes back) completely. Tapping a strip, or the scrubber, jumps further.
 *
 * [CratePosition] is the whole state: the integer part is the record in front, the fraction how far it has tipped. Everything is drawn
 * from it in graphics layers, so a drag or a fling recomposes only when the window of drawn records moves.
 */
@Composable
internal fun CrateView(
    items: List<RecordItem>,
    sort: SortOrder,
    filter: CollectionFilter,
    contentPadding: PaddingValues,
    position: ListPosition,
    haptics: Boolean,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    artistsOf: suspend (String) -> List<ArtistCredit>,
    sideActions: CrateSideActions? = null,
    /** The front cover is a shared element for the detail's transition; not where another screen (the home list) holds the same records. */
    sharedCovers: Boolean = true,
) {
    val last = items.lastIndex
    val scope = rememberCoroutineScope()
    val pos = remember { CratePosition(items.indexOfKey(position.anchor.value).toFloat(), scope) }
    val currentItems by rememberUpdatedState(items)
    val tick by rememberUpdatedState(haptics)
    val haptic = LocalHapticFeedback.current
    val front by remember { derivedStateOf { pos.value.roundToInt().coerceIn(0, currentItems.lastIndex.coerceAtLeast(0)) } }

    LaunchedEffect(pos) {
        launch { position.scrollToTop.collect { pos.animateTo(0f) } }
        launch {
            snapshotFlow { front }.collect { index -> currentItems.getOrNull(index)?.let { position.anchor.value = it.record.key } }
        }
        launch {
            snapshotFlow { front }.drop(1).collect { if (tick) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick) }
        }
    }
    ScrollToTopOnChange(sort, position.seed, filter) { pos.snapTo(0f) }
    LaunchedEffect(last) { if (pos.value > last) pos.snapTo(last.coerceAtLeast(0).toFloat()) }
    // Safety net: a pile that stopped between two records (nothing dragging it, nothing animating it) is brought to the nearest one.
    LaunchedEffect(pos) {
        snapshotFlow { pos.value }.collectLatest { value ->
            delay(400)
            if (pos.resting && (value - value.roundToInt()).absoluteValue > 0.001f) pos.animateTo(value.roundToInt().toFloat())
        }
    }

    FastScroller(
        movement = { pos.value },
        fraction = { if (last > 0) pos.value / last else 0f },
        label = { items.getOrNull(front)?.scrub },
        onScrub = { pos.snapTo((it * last).roundToInt().toFloat()) },
        enabled = { last > 0 },
        contentPadding = contentPadding,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(contentPadding)) {
            val inset = if (sideActions != null) SideInset else 0.dp
            val coverSize = minOf(
                maxWidth * 0.92f - inset * 2,
                (maxHeight - CaptionHeight - CaptionGap - PileMargin * 2) / (1f + DEPTH * STRIP),
            ).coerceAtLeast(120.dp)
            val pileHeight = coverSize * (1f + DEPTH * STRIP)
            val flipPx = with(LocalDensity.current) { coverSize.toPx() } * FLIP_DRAG
            // The record in front when the finger went down (or the one a fall in progress was heading to): this gesture can
            // only move it to the previous or the next one. Everything below is synchronous: a queued write could land after
            // the release and leave the pile half way.
            var grabbed by remember { mutableIntStateOf(0) }
            var grabbedAt by remember { mutableFloatStateOf(0f) }
            val drag = rememberDraggableState { delta ->
                val from = (grabbed - 1).coerceAtLeast(0).toFloat()
                val to = (grabbed + 1).coerceAtMost(last).toFloat()
                pos.snapTo((pos.value + delta / flipPx).coerceIn(from, to))
            }
            var chooseArtist by remember { mutableStateOf<List<ArtistCredit>>(emptyList()) }
            Column(
                Modifier
                    .fillMaxSize()
                    .draggable(
                        state = drag,
                        orientation = Orientation.Vertical,
                        onDragStarted = {
                            grabbed = pos.heading.coerceIn(0, last)
                            grabbedAt = pos.value
                            pos.grab()
                        },
                        onDragStopped = { velocity ->
                            val moved = pos.value - grabbedAt
                            val direction = when {
                                velocity.absoluteValue >= FLICK_VELOCITY -> sign(velocity).toInt()
                                moved.absoluteValue >= MIN_FLIP -> sign(moved).toInt()
                                else -> 0
                            }
                            val target = (grabbed + direction).coerceIn(0, last)
                            pos.release()
                            pos.animateTo(target.toFloat())
                        },
                    ),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().height(pileHeight)) {
                    val first by remember { derivedStateOf { floor(pos.value).toInt() } }
                    // Far records first: the nearest one, tipping forward, is drawn last and so on top.
                    for (index in (first + DEPTH + 1) downTo first) {
                        val item = items.getOrNull(index) ?: continue
                        key(item.record.key) {
                            CrateRecord(
                                item = item,
                                index = index,
                                pos = pos,
                                size = coverSize,
                                inFront = index == front,
                                shared = sharedCovers,
                                onClick = {
                                    if (index == front) onRecordClick(item.record.key) else pos.animateTo(index.toFloat())
                                },
                            )
                        }
                    }
                    if (sideActions != null) {
                        val frontItem = items.getOrNull(front)
                        if (frontItem != null) {
                            // The front record is the bottom `coverSize` of the pile.
                            Box(Modifier.align(Alignment.BottomStart).height(coverSize).width(SideInset), contentAlignment = Alignment.Center) {
                                sideActions.start(frontItem)
                            }
                            Box(Modifier.align(Alignment.BottomEnd).height(coverSize).width(SideInset), contentAlignment = Alignment.Center) {
                                sideActions.end(frontItem)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(CaptionGap))
                AnimatedContent(
                    targetState = items.getOrNull(front),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    contentKey = { it?.record?.key },
                    label = "crateCaption",
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxWidth().height(CaptionHeight).padding(horizontal = 24.dp),
                ) { item ->
                    if (item != null) {
                        RecordCaption(
                            item,
                            onTitleClick = { onRecordClick(item.record.key) },
                            onArtistClick = {
                                scope.launch {
                                    val artists = artistsOf(item.record.key).filter { it.artistId > 0 }
                                    if (artists.size == 1) onArtistClick(artists.single().artistId) else chooseArtist = artists
                                }
                            },
                            artistMenu = {
                                DropdownMenu(expanded = chooseArtist.isNotEmpty(), onDismissRequest = { chooseArtist = emptyList() }) {
                                    chooseArtist.forEach { artist ->
                                        DropdownMenuItem(
                                            text = { Text(artist.name) },
                                            onClick = {
                                                chooseArtist = emptyList()
                                                onArtistClick(artist.artistId)
                                            },
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

private const val MIN_FALL_MS = 220
private const val FALL_MS_PER_RECORD = 90

/**
 * Where the pile is: the integer part is the record in front, the fraction how far it has tipped. Plain state written
 * synchronously (an `Animatable` suspends to stop an animation, so a drag's last moves could land after its release).
 */
private class CratePosition(initial: Float, private val scope: CoroutineScope) {
    var value by mutableFloatStateOf(initial)
        private set

    /** The record the pile rests on or is falling towards. */
    var heading = initial.roundToInt()
        private set

    private var animation: Job? = null
    private var dragging = false

    /** Not held by a finger and not moving. */
    val resting: Boolean get() = !dragging && animation?.isActive != true

    fun snapTo(to: Float) {
        animation?.cancel()
        animation = null
        heading = to.roundToInt()
        value = to
    }

    /** A tween, not a spring: a spring with a fast start overshoots, and the next record would pop past the front and back. */
    fun animateTo(to: Float) {
        animation?.cancel()
        heading = to.roundToInt()
        val duration = (MIN_FALL_MS + FALL_MS_PER_RECORD * sqrt((to - value).absoluteValue)).roundToInt()
        animation = scope.launch { animate(value, to, animationSpec = tween(duration, easing = FastOutSlowInEasing)) { v, _ -> value = v } }
    }

    /** A finger takes the pile: whatever was moving it stops where it is. */
    fun grab() {
        dragging = true
        snapTo(value)
    }

    fun release() {
        dragging = false
    }
}

/** One record of the pile, at [index] of the list: its pose follows `index - pos` (≥ 0 = in the pile, < 0 = tipping out of it). */
@Composable
private fun BoxScope.CrateRecord(
    item: RecordItem,
    index: Int,
    pos: CratePosition,
    size: Dp,
    inFront: Boolean,
    shared: Boolean,
    onClick: () -> Unit,
) {
    val record = item.record
    val shape = RoundedCornerShape(4.dp)
    // The pose is on the outer box: touches are mapped through it, so a strip sticking out of the layout still hits its record.
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .size(size)
            .graphicsLayer {
                val d = index - pos.value
                transformOrigin = TransformOrigin(0.5f, 1f)
                cameraDistance = 14f * density
                shadowElevation = 6.dp.toPx()
                this.shape = shape
                if (d >= 0f) {
                    val scale = 1f - SHRINK * d
                    scaleX = scale
                    scaleY = scale
                    translationY = -LIFT * size.toPx() * d
                    alpha = (DEPTH + 1 - d).coerceIn(0f, 1f)
                } else {
                    val p = (-d).coerceIn(0f, 1f)
                    rotationX = -78f * p
                    translationY = p * p * size.toPx() * 1.1f
                    val scale = 1f + 0.12f * p
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - ((p - 0.5f) / 0.5f).coerceIn(0f, 1f)
                }
            }
            .clip(shape)
            .drawWithContent {
                drawContent()
                val shade = (index - pos.value).coerceIn(0f, DEPTH.toFloat()) * 0.12f
                if (shade > 0f) drawRect(Color.Black.copy(alpha = shade))
            }
            .border(0.5.dp, Color.Black.copy(alpha = 0.3f), shape),
    ) {
        RecordMenuAnchor(record, onClick = onClick) { actions ->
            PlayingCover(record, Modifier.fillMaxSize().then(actions), style = PlayingCoverStyle.Fade) {
                RecordCover(record.cover, null, if (inFront && shared) it.sharedCover(record.key) else it)
            }
        }
    }
}
