package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilsecondodasinistra.discography.core.model.PathRadar
import com.ilsecondodasinistra.discography.core.model.RadarSector
import com.ilsecondodasinistra.discography.core.model.RadarShip
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** What the radar writes next to the nearest records. */
enum class RadarLabels { None, Titles, Covers }

/** Records drawn with a title or a cover: the nearest ones; every other one inside the orbit is a dot. */
private const val NAMED = 10
private const val DOTS_MAX = 220

/** Most records named at once however far the user zooms in. */
private const val MAX_NAMED = 40
private const val MAX_ZOOM = 6f
private const val GOLDEN_ANGLE = 2.399963

/** The widest a title pill gets. */
private val LABEL_MAX_WIDTH = 96.dp

/**
 * Greedy placement of title pills (nearest record first): each goes right, left, below or above its dot, the first spot that stays inside [bounds],
 * clear of [avoid] and of the pills already placed. Items that fit nowhere are left out.
 */
internal fun placeLabels(items: List<Triple<Long, Offset, Size>>, bounds: Size, avoid: Rect, gap: Float): Map<Long, Offset> {
    val placed = ArrayList<Rect>()
    val out = LinkedHashMap<Long, Offset>()
    val margin = 3f
    items.forEach { (id, dot, size) ->
        val spots = listOf(
            Offset(dot.x + gap, dot.y - size.height / 2),
            Offset(dot.x - gap - size.width, dot.y - size.height / 2),
            Offset(dot.x - size.width / 2, dot.y + gap),
            Offset(dot.x - size.width / 2, dot.y - gap - size.height),
        )
        val spot = spots.firstOrNull { at ->
            val rect = Rect(at, size)
            rect.left >= 2f && rect.top >= 2f && rect.right <= bounds.width - 2f && rect.bottom <= bounds.height - 2f &&
                !rect.overlaps(avoid) && placed.none { it.inflate(margin).overlaps(rect) }
        }
        if (spot != null) {
            placed += Rect(spot, size)
            out[id] = spot
        }
    }
    return out
}

/** Where a ship sits, in the unit circle: the distance from its rank (so the records spread evenly), the angle by the golden angle (so neighbours in rank are never next to each other). */
fun radarPosition(ship: RadarShip, total: Int, center: Long): Offset {
    val turn = (((center * 2654435761L) and 0xFFFFL) / 65535.0) * 2 * PI
    // A stable "random" pair per record breaks the spiral the golden angle would draw with a steadily growing distance.
    val h1 = ((ship.releaseId * 2246822519L + 374761393L) and 0xFFFFL) / 65535.0 - 0.5
    val h2 = ((ship.releaseId * 3266489917L + 668265263L) and 0xFFFFL) / 65535.0 - 0.5
    val angle = turn + ship.rank * GOLDEN_ANGLE + h1 * 0.5
    val r = ringAt(ship.rank + 1, total) + h2 * 0.10
    return Offset((r * cos(angle)).toFloat(), (r * sin(angle)).toFloat())
}

private fun ringAt(rank: Int, total: Int): Double = 0.32 + 0.64 * sqrt(rank.toDouble() / total.coerceAtLeast(1))

@Composable
fun radarKindLabel(sector: RadarSector): String = stringResource(
    when (sector) {
        RadarSector.Players -> Res.string.core_ui_radar_kind_players
        RadarSector.Technicians -> Res.string.core_ui_radar_kind_technicians
        RadarSector.Songs -> Res.string.core_ui_radar_kind_songs
        RadarSector.Time -> Res.string.core_ui_radar_kind_time
        RadarSector.Genre -> Res.string.core_ui_radar_kind_genre
    },
)

/** The colour of a kind of closeness. */
@Composable
fun radarKindColor(sector: RadarSector): Color = when (sector) {
    RadarSector.Players -> MaterialTheme.colorScheme.primary
    RadarSector.Technicians -> MaterialTheme.colorScheme.secondary
    RadarSector.Songs -> MaterialTheme.colorScheme.tertiary
    RadarSector.Time -> Color(0xFFD9930D)
    RadarSector.Genre -> Color(0xFF2E9C8F)
}

/** What each colour of the radar stands for. */
@Composable
fun RadarLegend(modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        RadarSector.entries.forEach { kind ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(radarKindColor(kind)))
                Text(radarKindLabel(kind), Modifier.padding(start = 5.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * The radar: the record at the center, the records near it around it (colour = what links them, distance = how near), the orbit of [radar] as a ring.
 * [interactive] adds pinch/drag zoom, a tap to select, a long press, and names for the nearest records; without it the picture is still.
 */
@Composable
fun RadarCanvas(
    radar: PathRadar,
    records: Map<Long, RecordSummary>,
    modifier: Modifier = Modifier,
    labels: RadarLabels = RadarLabels.Titles,
    interactive: Boolean = true,
    selected: Long? = null,
    onSelect: (Long?) -> Unit = {},
    onLongPress: (Long) -> Unit = {},
) {
    val total = radar.ships.size
    val inside = radar.insideCount
    val primary = MaterialTheme.colorScheme.primary
    val line = MaterialTheme.colorScheme.outlineVariant
    val surface = MaterialTheme.colorScheme.surface
    val bgInner = MaterialTheme.colorScheme.surfaceContainerHighest
    val bgOuter = MaterialTheme.colorScheme.surfaceContainerLow
    val colors = RadarSector.entries.associateWith { radarKindColor(it) }
    // The user's own zoom and pan (pinch, drag, double tap = back to the whole radar), on top of the zoom that keeps the orbit filling the circle.
    var userZoom by remember(radar.center) { mutableFloatStateOf(1f) }
    var pan by remember(radar.center) { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(1f).clipToBounds()) {
        val members = radar.ships.take(inside)
        val zoomTarget = if (inside < total) (0.85f / (ringAt(inside, total) + 0.06).toFloat()).coerceAtLeast(1f) else 1f
        val autoZoom = animateFloatAsState(zoomTarget, tween(250))
        val step = ((members.size + DOTS_MAX - 1) / DOTS_MAX).coerceAtLeast(1)
        val dots = members.filterIndexed { i, _ -> i < NAMED || i % step == 0 }
        val sizePx = with(density) { maxWidth.toPx() }
        val half = sizePx / 2f
        fun at(ship: RadarShip): Offset {
            val p = radarPosition(ship, total, radar.center)
            val k = autoZoom.value * userZoom * half
            return Offset(half + pan.x + p.x * k, half + pan.y + p.y * k)
        }
        val labelCount = if (labels == RadarLabels.None) 0 else (NAMED * userZoom * userZoom).toInt().coerceAtMost(MAX_NAMED)
        val named = members.take(labelCount).filter { s -> at(s).let { it.x in 0f..sizePx && it.y in 0f..sizePx } }
        val textSize = (10f + 2f * (userZoom - 1f).coerceIn(0f, 2f)).sp
        // Where each title goes: next to its dot, on the side where it touches nothing already placed, the centre cover or the edge; none fits = no title (the dot stays).
        val measurer = rememberTextMeasurer()
        val titleStyle = MaterialTheme.typography.labelSmall.copy(fontSize = textSize)
        val titlePlaces: Map<Long, Offset> = if (labels != RadarLabels.Titles) emptyMap() else {
            val maxText = with(density) { (LABEL_MAX_WIDTH - 10.dp).roundToPx() }
            val padW = with(density) { 10.dp.toPx() + 2f }
            val padH = with(density) { 2.dp.toPx() + 2f }
            val gap = with(density) { 8.dp.toPx() }
            val items = named.mapNotNull { ship ->
                val title = records[ship.releaseId]?.title ?: return@mapNotNull null
                val measured = measurer.measure(title, titleStyle, overflow = TextOverflow.Ellipsis, maxLines = 1, constraints = Constraints(maxWidth = maxText))
                Triple(ship.releaseId, at(ship), Size(measured.size.width + padW, measured.size.height + padH))
            }
            val cover = with(density) { 34.dp.toPx() }
            placeLabels(items, Size(sizePx, sizePx), Rect(Offset(half + pan.x - cover, half + pan.y - cover), Size(cover * 2, cover * 2)), gap)
        }
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).then(
                if (!interactive) Modifier else Modifier
                    .pointerInput(radar.center) {
                        // Two fingers always move the radar; one finger only when it is already zoomed, so at rest the page still scrolls over it.
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val fingers = event.changes.count { it.pressed }
                                if (fingers >= 2 || userZoom > 1.001f) {
                                    val zoomDelta = event.calculateZoom()
                                    val panDelta = event.calculatePan()
                                    if (zoomDelta != 1f || panDelta != Offset.Zero) {
                                        val old = userZoom
                                        val new = (old * zoomDelta).coerceIn(1f, MAX_ZOOM)
                                        val c = Offset(size.width / 2f, size.height / 2f)
                                        val centroid = event.calculateCentroid(useCurrent = false)
                                        // The point under the fingers stays under them.
                                        val moved = (centroid - c - pan) * (new / old)
                                        val limit = size.width / 2f * new
                                        pan = if (new <= 1.001f) Offset.Zero else Offset((centroid.x - c.x - moved.x + panDelta.x).coerceIn(-limit, limit), (centroid.y - c.y - moved.y + panDelta.y).coerceIn(-limit, limit))
                                        userZoom = new
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                    .pointerInput(radar, inside) {
                        fun hit(tap: Offset) = dots.minByOrNull { (at(it) - tap).getDistance() }?.takeIf { (at(it) - tap).getDistance() < 56f }
                        detectTapGestures(
                            onDoubleTap = { userZoom = 1f; pan = Offset.Zero },
                            onLongPress = { tap -> hit(tap)?.let { onLongPress(it.releaseId) } },
                            onTap = { tap -> onSelect(hit(tap)?.releaseId) },
                        )
                    },
            ),
        ) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                val c = Offset(size.width / 2f, size.height / 2f) + pan
                val radius = size.width / 2f * userZoom
                val orbitR = radius * (ringAt(inside, total) + 0.06).toFloat() * autoZoom.value
                // The field: a soft disc with faint rings.
                drawCircle(Brush.radialGradient(listOf(bgInner.copy(alpha = 0.95f), bgOuter.copy(alpha = 0.55f)), c, radius), radius * 0.98f, c)
                listOf(0.33f, 0.66f).forEach { f -> drawCircle(line.copy(alpha = 0.45f), radius * f, c, style = Stroke(1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 8f)))) }
                drawCircle(line.copy(alpha = 0.7f), radius * 0.98f, c, style = Stroke(1.5f))
                if (inside in 1 until total) {
                    drawCircle(primary.copy(alpha = 0.07f), orbitR, c)
                    drawCircle(primary.copy(alpha = 0.75f), orbitR, c, style = Stroke(2.5f))
                }
                // Threads from the center to the records that have a name.
                named.forEach { s -> drawLine(colors.getValue(s.sector).copy(alpha = 0.28f), c, at(s), 1.5f) }
                val k = if (dots.size > 120) 0.8f else 1f
                dots.forEach { s ->
                    val p = at(s)
                    val near = s.rank < NAMED
                    val color = colors.getValue(s.sector)
                    drawCircle(color.copy(alpha = 0.22f), (if (near) 13f else 9f) * k, p)
                    drawCircle(surface, (if (near) 7.5f else 5.5f) * k, p)
                    drawCircle(color, (if (near) 6f else 4f) * k, p)
                    if (s.releaseId == selected) drawCircle(primary, 17f, p, style = Stroke(3.5f))
                }
                drawCircle(primary.copy(alpha = 0.18f), 46.dp.toPx(), c)
            }
            // The nearest records, with a title or a cover.
            named.forEach { s ->
                val record = records[s.releaseId] ?: return@forEach
                val place = at(s)
                when (labels) {
                    RadarLabels.Covers -> {
                        val cover = (34f + 14f * (userZoom - 1f).coerceIn(0f, 2f)).dp
                        CatalogImage(
                            record.cover?.thumbPath, null,
                            Modifier.offset { IntOffset((place.x - cover.toPx() / 2).roundToInt(), (place.y - cover.toPx() / 2).roundToInt()) }.size(cover)
                                .clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                    }
                    RadarLabels.Titles -> titlePlaces[s.releaseId]?.let { at ->
                      Surface(
                        Modifier.offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) },
                        shape = RoundedCornerShape(7.dp),
                        color = surface.copy(alpha = 0.86f),
                        border = BorderStroke(0.5.dp, colors.getValue(s.sector).copy(alpha = 0.5f)),
                    ) {
                        Text(
                            record.title,
                            Modifier.padding(horizontal = 5.dp, vertical = 1.dp).widthIn(max = LABEL_MAX_WIDTH),
                            style = titleStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                      }
                    } ?: Unit
                    RadarLabels.None -> Unit
                }
            }
            // The record the center of the radar is about.
            records[radar.center]?.let { start ->
                Surface(
                    Modifier.offset { IntOffset((half + pan.x - 28.dp.toPx()).roundToInt(), (half + pan.y - 28.dp.toPx()).roundToInt()) }.size(56.dp),
                    shape = CircleShape, border = BorderStroke(2.5.dp, primary), shadowElevation = 4.dp,
                ) {
                    CatalogImage(start.cover?.thumbPath, null, Modifier.size(56.dp).clip(CircleShape))
                }
            }
        }
    }
}
