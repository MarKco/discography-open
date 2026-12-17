package com.ilsecondodasinistra.discography.core.ui.charts

import com.ilsecondodasinistra.discography.core.model.formatShort
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_half
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_removed
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_today
import java.time.LocalDate
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_kind_gift
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_kind_inherited
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_more
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_playing
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_times
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.Timeline
import com.ilsecondodasinistra.discography.core.model.TimelineColumn
import com.ilsecondodasinistra.discography.core.model.TimelineGap
import com.ilsecondodasinistra.discography.core.model.TimelineItem
import com.ilsecondodasinistra.discography.core.model.TimelineMarker
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.core.ui.LastfmBadge
import com.ilsecondodasinistra.discography.core.ui.fadingEdges
import org.jetbrains.compose.resources.stringResource
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private val STACK_GAP = 4.dp
private val MORE_HEIGHT = 24.dp
private val AXIS_HEIGHT = 14.dp
private val LABEL_HEIGHT = 16.dp
private val MARKER_HEIGHT = 13.dp
private val GAP_WIDTH = 96.dp

/** Height of the strip for covers of [thumb] with at most [maxStack] one above the other. */
fun timelineStripHeight(thumb: Dp, maxStack: Int): Dp = (thumb + STACK_GAP) * maxStack + MORE_HEIGHT + AXIS_HEIGHT + LABEL_HEIGHT + MARKER_HEIGHT

/** Size of the covers that fill a strip [height] tall with [maxStack] of them one above the other. */
fun timelineThumbFor(height: Dp, maxStack: Int): Dp =
    ((height - MORE_HEIGHT - AXIS_HEIGHT - LABEL_HEIGHT * 2) / maxStack - STACK_GAP).coerceIn(32.dp, 72.dp)

/** How many covers of [thumb] fit one above the other in a strip [height] tall (at least one). */
fun timelineMaxStackFor(height: Dp, thumb: Dp): Int =
    ((height - MORE_HEIGHT - AXIS_HEIGHT - LABEL_HEIGHT * 2) / (thumb + STACK_GAP)).toInt().coerceAtLeast(1)

/**
 * The timeline as a horizontal strip: oldest on the left, newest on the right, where it opens. One column per date with the covers
 * piled one above the other on the axis (at most [maxStack], then a "+N" that opens the whole column), a label of the date under
 * the axis and, when the month or the year changes, the name of it; long empty times are a dashed stretch saying how long
 * ([gapLabel]). A tap on a cover = [onItemClick], on "+N" or on the date = [onColumnClick].
 */
@Composable
fun TimelineStrip(
    timeline: Timeline,
    thumb: Dp,
    maxStack: Int,
    gapLabel: @Composable (TimelineGap) -> String,
    onItemClick: (TimelineColumn, TimelineItem) -> Unit,
    onColumnClick: (TimelineColumn) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    /** Extra modifier of a cover (the shared element that flies to the detail), given the column it is in. */
    thumbModifier: @Composable (TimelineColumn, TimelineItem) -> Modifier = { _, _ -> Modifier },
    /** What a long press on a cover offers (a drop-down menu items); null = no long press. */
    itemMenu: (@Composable ColumnScope.(TimelineItem, dismiss: () -> Unit) -> Unit)? = null,
    /** The column of this day says "oggi" instead of its number. */
    today: LocalDate = LocalDate.now(),
) {
    // Newest first with reverseLayout: the newest sits at the right edge when it opens, and scrolling goes back in time.
    val entries = remember(timeline) { timeline.entries.mapIndexed { index, entry -> index to entry }.asReversed() }
    val stackHeight = (thumb + STACK_GAP) * maxStack + MORE_HEIGHT
    // The strip fades out where there is more to scroll to (the past on the left, and the present again when it was scrolled back).
    LazyRow(modifier.fadingEdges(state, vertical = false, reverseLayout = true), state = state, reverseLayout = true, contentPadding = PaddingValues(horizontal = 12.dp)) {
        items(entries, key = { (index, entry) -> if (entry is TimelineColumn) entry.date.toString() else "gap-$index" }) { (index, entry) ->
            when (entry) {
                // The axis does not stop short at the ends: it fades out after the newest column ("oggi") and before the oldest.
                is TimelineColumn -> ColumnCell(entry, thumb, maxStack, stackHeight, onItemClick, onColumnClick, thumbModifier, itemMenu, today, fadeStart = index == 0, fadeEnd = index == timeline.entries.lastIndex)
                is TimelineGap -> GapCell(gapLabel(entry), stackHeight)
            }
        }
    }
}

/** Position in the strip (newest = 0, as it lays them out) of the newest column of [year]; null when there is none. */
fun Timeline.stripIndexOfYear(year: Int): Int? {
    val reversed = entries.asReversed()
    return reversed.indexOfFirst { it is TimelineColumn && it.date.year == year }.takeIf { it >= 0 }
}

@Composable
private fun ColumnCell(
    column: TimelineColumn,
    thumb: Dp,
    maxStack: Int,
    stackHeight: Dp,
    onItemClick: (TimelineColumn, TimelineItem) -> Unit,
    onColumnClick: (TimelineColumn) -> Unit,
    thumbModifier: @Composable (TimelineColumn, TimelineItem) -> Modifier,
    itemMenu: (@Composable ColumnScope.(TimelineItem, dismiss: () -> Unit) -> Unit)?,
    today: LocalDate,
    fadeStart: Boolean = false,
    fadeEnd: Boolean = false,
) {
    val shown = column.items.take(maxStack)
    val extra = column.items.size - shown.size
    Column(Modifier.width(thumb + 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.height(stackHeight), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
            if (extra > 0) MoreChip(extra) { onColumnClick(column) }
            shown.forEach { item ->
                Thumb(item, thumb, Modifier.padding(top = STACK_GAP), { onItemClick(column, item) }, thumbModifier(column, item), itemMenu)
            }
        }
        Axis(dashed = false, fadeStart = fadeStart, fadeEnd = fadeEnd)
        Label(if (column.date == PartialDate.of(today)) stringResource(Res.string.core_ui_timeline_today) else column.date.axisLabel(), bold = false, onClick = { onColumnClick(column) })
        Label(column.markerText(), bold = true, height = MARKER_HEIGHT)
    }
}

@Composable
private fun GapCell(text: String, stackHeight: Dp) {
    Column(Modifier.width(GAP_WIDTH), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(stackHeight).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            Text(
                text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
        Axis(dashed = true)
        Box(Modifier.height(LABEL_HEIGHT + MARKER_HEIGHT))
    }
}

/** [fadeStart]/[fadeEnd]: the line of this cell ends the axis, so it thins out to nothing over the half of the cell beyond the dot instead of stopping at its edge. */
@Composable
private fun Axis(dashed: Boolean, fadeStart: Boolean = false, fadeEnd: Boolean = false) {
    val line = MaterialTheme.colorScheme.outlineVariant
    val dot = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth().height(AXIS_HEIGHT), contentAlignment = Alignment.Center) {
        if (dashed) {
            Canvas(Modifier.fillMaxWidth().height(2.dp)) {
                drawLine(line, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = size.height, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
            }
        } else {
            if (fadeStart || fadeEnd) {
                Canvas(Modifier.fillMaxWidth().height(2.dp)) {
                    val clear = line.copy(alpha = 0f)
                    drawRect(Brush.horizontalGradient(0f to (if (fadeStart) clear else line), 0.5f to line, 1f to (if (fadeEnd) clear else line)))
                }
            } else {
                Box(Modifier.fillMaxWidth().height(2.dp).background(line))
            }
            Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        }
    }
}

@Composable
private fun Label(text: String, bold: Boolean, onClick: (() -> Unit)? = null, height: Dp = LABEL_HEIGHT) {
    Box(Modifier.height(height).fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }, contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            modifier = Modifier.wrapContentWidth(Alignment.CenterHorizontally, unbounded = true),
        )
    }
}

@Composable
private fun MoreChip(extra: Int, onClick: () -> Unit) {
    Box(
        Modifier.height(MORE_HEIGHT).padding(top = 2.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer).clickable(onClick = onClick).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(Res.string.core_ui_timeline_more, extra), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

/** A cover on the timeline, with the small marks of what it is: ×N listens, gift, inherited, on the turntable. */
@Composable
fun TimelineThumb(item: TimelineItem, size: Dp, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) =
    Thumb(item, size, modifier, onClick, Modifier, null)

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun Thumb(
    item: TimelineItem,
    size: Dp,
    modifier: Modifier,
    onClick: (() -> Unit)?,
    shared: Modifier = Modifier,
    menu: (@Composable ColumnScope.(TimelineItem, dismiss: () -> Unit) -> Unit)? = null,
) {
    val shape = RoundedCornerShape(6.dp)
    val removedText = stringResource(Res.string.core_ui_timeline_removed)
    val description = if (item.removed) removedText else "${item.artist} – ${item.title}"
    var menuOpen by remember { mutableStateOf(false) }
    val tap = if (item.removed) null else onClick
    val longPress = if (item.removed || menu == null) null else ({ menuOpen = true })
    Box(
        modifier.size(size).then(shared).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)
            // A half listen is paler; a record that left the collection is greyed out and opens nothing.
            .alpha(if (item.removed) 0.4f else if (item.half) 0.6f else 1f)
            .let { if (tap != null || longPress != null) it.combinedClickable(onClick = { tap?.invoke() }, onLongClick = longPress) else it }
            .semantics { contentDescription = description },
    ) {
        CatalogImage(item.thumbPath, null, Modifier.size(size))
        if (menu != null) DropdownMenu(menuOpen, { menuOpen = false }) { menu(item) { menuOpen = false } }
        val kindIcon = when (item.kind) {
            PurchaseKind.Gift -> Icons.Rounded.CardGiftcard to stringResource(Res.string.core_ui_timeline_kind_gift)
            PurchaseKind.Inherited -> Icons.Rounded.Weekend to stringResource(Res.string.core_ui_timeline_kind_inherited)
            else -> null
        }
        if (kindIcon != null) Mark(kindIcon.first, kindIcon.second, Modifier.align(Alignment.TopStart))
        if (item.playing) Mark(Icons.Rounded.PlayArrow, stringResource(Res.string.core_ui_timeline_playing), Modifier.align(Alignment.TopEnd))
        if (item.streamed) LastfmBadge(Modifier.align(Alignment.TopStart).padding(2.dp))
        if (item.count > 1 || item.half) {
            Text(
                if (item.count > 1) stringResource(Res.string.core_ui_timeline_times, item.count) else stringResource(Res.string.core_ui_timeline_half),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primary).padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun Mark(icon: ImageVector, description: String, modifier: Modifier) {
    Box(modifier.padding(2.dp).size(16.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
        Icon(icon, description, Modifier.size(11.dp), tint = MaterialTheme.colorScheme.onPrimary)
    }
}

private fun shortMonth(month: Int): String = Month.of(month).getDisplayName(TextStyle.SHORT, Locale.ITALIAN).removeSuffix(".")

/** The day number, the month or the year: what the column's date knows. */
private fun PartialDate.axisLabel(): String {
    val month = month
    return when {
        day != null -> day.toString()
        month != null -> shortMonth(month)
        else -> year.toString()
    }
}

/** The month or the year to write under a column where it changes; blank where the label already says it. */
private fun TimelineColumn.markerText(): String {
    val month = date.month
    return when {
        marker == TimelineMarker.Year && month != null -> date.year.toString()
        marker == TimelineMarker.Month && date.day != null && month != null -> shortMonth(month)
        else -> ""
    }
}


// ---------------------------------------------------------------------------------------------------------------------------------------
// The same timeline for an upright screen: it runs down the page, newest first.

/** A row of [TimelineList]: the year over its first (newest) column, a column with all its covers, or a long time without anything. */
private sealed interface ListRow {
    data class Year(val year: Int) : ListRow
    data class Column(val column: TimelineColumn) : ListRow
    data class Gap(val gap: TimelineGap, val index: Int) : ListRow
}

private fun listRows(timeline: Timeline): List<ListRow> {
    val rows = ArrayList<ListRow>()
    var lastYear: Int? = null
    timeline.entries.withIndex().reversed().forEach { (index, entry) ->
        when (entry) {
            is TimelineColumn -> {
                if (entry.date.year != lastYear) rows += ListRow.Year(entry.date.year)
                lastYear = entry.date.year
                rows += ListRow.Column(entry)
            }
            is TimelineGap -> rows += ListRow.Gap(entry, index)
        }
    }
    return rows
}

/**
 * What the side scroller's bubble says for each position of the page: the month and year (or just the year) of the column there, in the order
 * [TimelineList] ([upright]) or [TimelineStrip] lays its items out (newest first both). A gap says the date of the column before it.
 */
fun Timeline.scrubLabels(upright: Boolean): List<String> {
    fun PartialDate.scrub(): String = month?.let { "${shortMonth(it)} $year" } ?: year.toString()
    val newestFirst = entries.asReversed()
    if (!upright) {
        var last = ""
        return newestFirst.map { entry -> if (entry is TimelineColumn) entry.date.scrub().also { last = it } else last }
    }
    var last = ""
    return listRows(this).map { row ->
        when (row) {
            is ListRow.Year -> row.year.toString().also { last = it }
            is ListRow.Column -> row.column.date.scrub().also { last = it }
            is ListRow.Gap -> last
        }
    }
}

/** Position in [TimelineList] of the heading of [year]; null when there is none. */
fun Timeline.listIndexOfYear(year: Int): Int? = listRows(this).indexOfFirst { it is ListRow.Year && it.year == year }.takeIf { it >= 0 }

private val LIST_DATE_WIDTH = 76.dp
private val LIST_RAIL_WIDTH = 28.dp

/** Size of the covers of [TimelineList] so that three fit across a page [width] wide. */
fun timelineListThumbFor(width: Dp): Dp = ((width - 32.dp - LIST_DATE_WIDTH - LIST_RAIL_WIDTH - 12.dp) / 3).coerceIn(60.dp, 110.dp)

/**
 * The timeline running down an upright page, newest first: the date on the left, the axis with a dot, and all the covers of that date beside it in as many
 * rows as they need (nothing is hidden behind a "+N" here). Years have a heading; a long time without anything is a dashed stretch saying how long.
 * Taps, menu and the shared element work as in [TimelineStrip].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimelineList(
    timeline: Timeline,
    thumb: Dp,
    gapLabel: @Composable (TimelineGap) -> String,
    onItemClick: (TimelineColumn, TimelineItem) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    thumbModifier: @Composable (TimelineColumn, TimelineItem) -> Modifier = { _, _ -> Modifier },
    itemMenu: (@Composable ColumnScope.(TimelineItem, dismiss: () -> Unit) -> Unit)? = null,
    today: LocalDate = LocalDate.now(),
) {
    val rows = remember(timeline) { listRows(timeline) }
    val rail = MaterialTheme.colorScheme.outlineVariant
    val dot = MaterialTheme.colorScheme.primary
    val todayText = stringResource(Res.string.core_ui_timeline_today)
    // From the left edge of the page: the margin, the dates, then the middle of the rail.
    val railX = 16.dp + LIST_DATE_WIDTH + LIST_RAIL_WIDTH / 2
    LazyColumn(modifier.fadingEdges(state, vertical = true), state = state, contentPadding = PaddingValues(vertical = 12.dp)) {
        items(rows, key = { row ->
            when (row) {
                is ListRow.Year -> "y${row.year}"
                is ListRow.Column -> row.column.date.toString()
                is ListRow.Gap -> "gap-${row.index}"
            }
        }) { row ->
            when (row) {
                is ListRow.Year -> Text(
                    row.year.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().drawListRail(rail, null, dashed = false, railX, fadeTop = row === rows.first(), fadeBottom = row === rows.last()).padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                )
                is ListRow.Column -> {
                    val column = row.column
                    Row(Modifier.fillMaxWidth().drawListRail(rail, dot, dashed = false, railX, fadeTop = row === rows.first(), fadeBottom = row === rows.last()).padding(horizontal = 16.dp)) {
                        Text(
                            if (column.date == PartialDate.of(today)) todayText else column.date.formatShort(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(LIST_DATE_WIDTH).padding(top = 8.dp, end = 4.dp),
                        )
                        Spacer(Modifier.width(LIST_RAIL_WIDTH))
                        FlowRow(Modifier.weight(1f).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            column.items.forEach { item -> Thumb(item, thumb, Modifier, { onItemClick(column, item) }, thumbModifier(column, item), itemMenu) }
                        }
                    }
                }
                is ListRow.Gap -> Row(
                    Modifier.fillMaxWidth().height(48.dp).drawListRail(rail, null, dashed = true, railX, fadeTop = row === rows.first(), fadeBottom = row === rows.last()).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.width(LIST_DATE_WIDTH + LIST_RAIL_WIDTH))
                    Text(gapLabel(row.gap), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * The vertical axis of the list: a line over the row's whole height (dashed for a gap), with a dot near the top when [dot] is given. [fadeTop]/[fadeBottom]: this row holds
 * an end of the axis (the newest, "oggi", at the top; the oldest at the bottom), which thins out to nothing there instead of stopping short.
 */
private fun Modifier.drawListRail(line: Color, dot: Color?, dashed: Boolean, railX: Dp, fadeTop: Boolean = false, fadeBottom: Boolean = false): Modifier = drawBehind {
    val x = railX.toPx()
    val h = size.height
    val fade = minOf(40.dp.toPx(), h)
    val clear = line.copy(alpha = 0f)
    val top = if (fadeTop) clear else line
    val bottom = if (fadeBottom) clear else line
    // Fully drawn from the end of the fade at the top to the start of the one at the bottom; in a row shorter than the two fades the stops are put in order.
    val stops = buildList {
        add(0f to top)
        if (fadeTop) add(fade / h to line)
        if (fadeBottom) add((h - fade) / h to line)
        add(1f to bottom)
    }.sortedBy { it.first }.toTypedArray()
    drawLine(
        Brush.verticalGradient(*stops, startY = 0f, endY = size.height), Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx(),
        pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 10f)) else null,
    )
    if (dot != null) drawCircle(dot, radius = 4.dp.toPx(), center = Offset(x, 14.dp.toPx()))
}
