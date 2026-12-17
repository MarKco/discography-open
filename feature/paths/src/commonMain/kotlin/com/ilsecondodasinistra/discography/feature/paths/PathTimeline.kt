package com.ilsecondodasinistra.discography.feature.paths

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.PathReason
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_branch_end
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_branch_pick
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_change
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_header_route
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_header_stops
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_header_progress
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_now_playing
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_play
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_played
import org.jetbrains.compose.resources.stringResource

private val RAIL_WIDTH = 44.dp
private val NODE_TOP = 30.dp
private val NODE_SIZE = 22.dp

/** What the user can do on the path; the screen turns each into view-model calls. */
internal class PathActions(
    val open: (RecordSummary) -> Unit,
    val play: (index: Int, RecordSummary) -> Unit,
    val change: (Int) -> Unit,
    val choose: (Int) -> Unit,
    val reroll: () -> Unit,
)

/** The mark of the path: first and last record, the route in words and how far the user got. */
@Composable
internal fun PathHeader(stops: List<PathStop>, playedUpTo: Int, branching: Boolean) {
    if (stops.size < 2 && !branching) return
    val first = stops.first().record
    val last = stops.last().record
    Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CatalogImage(first.cover?.thumbPath, null, Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)))
                // A dotted route between the first record and the last one.
                Box(
                    Modifier.weight(1f).height(24.dp).padding(horizontal = 8.dp).drawBehind {
                        val y = size.height / 2
                        drawLine(
                            Color.Gray.copy(alpha = 0.6f), Offset(0f, y), Offset(size.width, y),
                            strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 8.dp.toPx())),
                        )
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape).padding(2.dp), tint = MaterialTheme.colorScheme.primary)
                }
                if (stops.size > 1) CatalogImage(last.cover?.thumbPath, null, Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)))
                else Box(Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest))
            }
            Text(
                if (stops.size > 1) stringResource(Res.string.feature_paths_header_route, first.artist, last.artist) else first.artist,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(Res.string.feature_paths_header_stops, stops.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (playedUpTo >= 0) {
                LinearProgressIndicator(progress = { (playedUpTo + 1).toFloat() / stops.size }, Modifier.fillMaxWidth().height(6.dp).clip(CircleShape))
                Text(stringResource(Res.string.feature_paths_header_progress, playedUpTo + 1, stops.size), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** The path as a line: a node for each stop, the reason of each jump on the line between two nodes, what is done solid and what is to come dashed. */
@Composable
internal fun PathTimeline(state: PathUiState, playingRelease: Long?, actions: PathActions) {
    val stops = state.stops
    stops.forEachIndexed { index, stop ->
        if (index > 0) LinkRow(stop.reasons, done = index <= state.playedUpTo, fromTitle = stops[index - 1].record.title, toTitle = stop.record.title)
        StopNode(
            index = index,
            record = stop.record,
            done = index <= state.playedUpTo,
            playing = playingRelease == stop.record.releaseId,
            continues = index < stops.lastIndex || state.branching,
            nextDone = index + 1 <= state.playedUpTo,
            canChange = !state.branching,
            actions = actions,
        )
    }
    if (state.branching && stops.isNotEmpty()) Fork(state, actions)
}

@Composable
private fun railColor(done: Boolean): Color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

/** A line through the whole height of its box, solid or dashed. */
private fun Modifier.railLine(color: Color, dashed: Boolean, from: Dp? = null, to: Dp? = null): Modifier = drawBehind {
    val x = size.width / 2
    drawLine(
        color,
        Offset(x, from?.toPx() ?: 0f),
        Offset(x, to?.toPx() ?: size.height),
        strokeWidth = 4.dp.toPx(),
        cap = StrokeCap.Round,
        pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 10.dp.toPx())) else null,
    )
}

@Composable
private fun LinkRow(reasons: List<PathReason>, done: Boolean, fromTitle: String, toTitle: String) {
    if (reasons.isEmpty()) return
    var open by rememberSaveable(reasons.firstOrNull().toString()) { mutableStateOf(false) }
    val main = reasons.first()
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 20.dp)) {
        Box(Modifier.width(RAIL_WIDTH).fillMaxHeight().railLine(railColor(done), dashed = !done), contentAlignment = Alignment.Center) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(28.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(iconOf(main), null, Modifier.size(16.dp)) }
            }
        }
        Column(Modifier.weight(1f).clickable { open = !open }.padding(start = 8.dp, top = 10.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (open) {
                reasons.take(4).forEach { Text(reasonText(it, fromTitle, toTitle), style = MaterialTheme.typography.bodyMedium) }
            } else {
                Text(reasonShort(main), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun iconOf(reason: PathReason): ImageVector = when (reason) {
    is PathReason.Person -> Icons.Rounded.Person
    is PathReason.SameDate -> Icons.Rounded.CalendarMonth
    is PathReason.SameSong -> Icons.Rounded.MusicNote
    is PathReason.SameWriter -> Icons.Rounded.Create
}

@Composable
private fun StopNode(
    index: Int,
    record: RecordSummary,
    done: Boolean,
    playing: Boolean,
    continues: Boolean,
    nextDone: Boolean,
    canChange: Boolean,
    actions: PathActions,
) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 20.dp)) {
        Box(
            Modifier.width(RAIL_WIDTH).fillMaxHeight()
                // Above the node the line belongs to the jump that led here, below it to the next one.
                .railLine(railColor(done), dashed = !done, from = if (index == 0) NODE_TOP + NODE_SIZE / 2 else null, to = NODE_TOP + NODE_SIZE / 2)
                .let { if (continues) it.railLine(railColor(nextDone), dashed = !nextDone, from = NODE_TOP + NODE_SIZE / 2) else it },
            contentAlignment = Alignment.TopCenter,
        ) {
            Node(Modifier.padding(top = NODE_TOP), index, done, playing)
        }
        Column(Modifier.weight(1f).padding(start = 8.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CatalogImage(record.cover?.thumbPath, null, Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).clickable { actions.open(record) })
                Column(Modifier.weight(1f).padding(horizontal = 12.dp).clickable { actions.open(record) }) {
                    if (playing) Text(stringResource(Res.string.feature_paths_now_playing), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(record.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(record.artist, record.originalYear?.toString()).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { actions.play(index, record) }) { Icon(Icons.Rounded.PlayArrow, stringResource(Res.string.feature_paths_play)) }
            }
            if (!done && canChange) {
                TextButton(onClick = { actions.change(index) }) { Text(stringResource(Res.string.feature_paths_change)) }
            }
        }
    }
}

/** The dot of a stop: full when heard, an outline while to come, with a pulsing ring on the record that is playing. */
@Composable
private fun Node(modifier: Modifier, index: Int, done: Boolean, playing: Boolean) {
    val pulse by rememberInfiniteTransition().animateFloat(0.15f, 0.5f, infiniteRepeatable(tween(900), RepeatMode.Reverse))
    Box(modifier.size(NODE_SIZE + 14.dp), contentAlignment = Alignment.Center) {
        if (playing) Box(Modifier.size(NODE_SIZE + 14.dp).alpha(pulse).background(MaterialTheme.colorScheme.primary, CircleShape))
        Surface(
            shape = CircleShape,
            color = if (done || playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            border = if (done || playing) null else BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.size(NODE_SIZE),
        ) {
            Box(contentAlignment = Alignment.Center) {
                when {
                    playing -> Icon(Icons.Rounded.PlayArrow, stringResource(Res.string.feature_paths_now_playing), Modifier.size(14.dp))
                    done -> Icon(Icons.Rounded.Check, stringResource(Res.string.feature_paths_played), Modifier.size(14.dp))
                    else -> Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

/** The fork of a story: the road made so far ends in a split, and each way is a hollow stop on a dashed line. */
@Composable
private fun Fork(state: PathUiState, actions: PathActions) {
    val last = state.stops.last().record
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 20.dp)) {
        Box(Modifier.width(RAIL_WIDTH).fillMaxHeight().railLine(railColor(false), dashed = true), contentAlignment = Alignment.Center) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(28.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.CallSplit, null, Modifier.size(16.dp)) }
            }
        }
        Text(
            stringResource(Res.string.feature_paths_branch_pick),
            Modifier.weight(1f).padding(start = 8.dp, top = 10.dp, bottom = 10.dp),
            style = MaterialTheme.typography.titleMedium,
        )
    }
    if (state.options.isEmpty()) {
        Text(stringResource(Res.string.feature_paths_branch_end), Modifier.padding(start = 20.dp + RAIL_WIDTH + 8.dp, end = 20.dp, bottom = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    state.options.forEachIndexed { index, option ->
        val lastOne = index == state.options.lastIndex
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 20.dp)) {
            Box(
                Modifier.width(RAIL_WIDTH).fillMaxHeight().railLine(railColor(false), dashed = true, to = if (lastOne) NODE_TOP + NODE_SIZE / 2 else null),
                contentAlignment = Alignment.TopCenter,
            ) {
                Node(Modifier.padding(top = NODE_TOP), state.stops.size + index, done = false, playing = false)
            }
            Card(
                onClick = { actions.choose(index) },
                Modifier.weight(1f).padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CatalogImage(option.record.cover?.thumbPath, null, Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)).clickable { actions.open(option.record) })
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(option.record.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull(option.record.artist, option.record.originalYear?.toString()).joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    option.reasons.take(3).forEach { reason ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(iconOf(reason), null, Modifier.size(18.dp).padding(top = 2.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(reasonText(reason, last.title, option.record.title), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
    if (state.options.isNotEmpty()) {
        TextButton(onClick = actions.reroll, Modifier.padding(start = 20.dp + RAIL_WIDTH)) {
            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
            Text(stringResource(Res.string.feature_paths_change), Modifier.padding(start = 8.dp))
        }
    }
}
