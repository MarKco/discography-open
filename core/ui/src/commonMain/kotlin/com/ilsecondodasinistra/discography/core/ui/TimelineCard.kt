package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.charts.listIndexOfYear
import com.ilsecondodasinistra.discography.core.ui.charts.timelineListThumbFor
import com.ilsecondodasinistra.discography.core.ui.charts.TimelineList
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_menu_wish_remove
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_menu_wish_add
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_menu_lastfm
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_menu_play
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_menu_open
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_removed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.ColumnScope
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_close
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_by_added
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_by_released
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_empty
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_full
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_gap_added
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_filter_all
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_filter_purchased
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_filter_gift
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_filter_inherited
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_gap_listens
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_gap_purchases
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_gap_released
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_span_days
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_span_months
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_span_weeks
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_span_years
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_title_added
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_title_listens
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_title_purchases
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_title_released
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_undated
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_times
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_undated_title
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_ranking_items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.Timeline
import com.ilsecondodasinistra.discography.core.model.TimelineColumn
import com.ilsecondodasinistra.discography.core.model.TimelineEvent
import com.ilsecondodasinistra.discography.core.model.TimelineGap
import com.ilsecondodasinistra.discography.core.model.LastfmFusion
import com.ilsecondodasinistra.discography.core.model.TimelineItem
import com.ilsecondodasinistra.discography.core.model.format
import com.ilsecondodasinistra.discography.core.ui.charts.TimelineStrip
import com.ilsecondodasinistra.discography.core.ui.charts.scrubLabels
import com.ilsecondodasinistra.discography.core.ui.charts.TimelineThumb
import com.ilsecondodasinistra.discography.core.ui.charts.stripIndexOfYear
import com.ilsecondodasinistra.discography.core.ui.charts.timelineMaxStackFor
import com.ilsecondodasinistra.discography.core.ui.charts.timelineStripHeight
import com.ilsecondodasinistra.discography.core.ui.charts.timelineThumbFor
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What a timeline is about: its title, the words for a long time without anything and how long that is. */
enum class TimelineStyle(val title: StringResource, val gap: StringResource, val minGapDays: Int) {
    /** Records by the day they joined the collection. */
    Added(Res.string.core_ui_timeline_title_added, Res.string.core_ui_timeline_gap_added, 90),

    /** Records by their first release. */
    Released(Res.string.core_ui_timeline_title_released, Res.string.core_ui_timeline_gap_released, 365),

    /** Copies by the day they were bought. */
    Purchases(Res.string.core_ui_timeline_title_purchases, Res.string.core_ui_timeline_gap_purchases, 90),

    /** One record per day it was listened to. */
    Listens(Res.string.core_ui_timeline_title_listens, Res.string.core_ui_timeline_gap_listens, 14),
}

private const val PREVIEW_STACK = 2
private const val FULL_STACK = 4
private const val MAX_FULL_STACK = 8

/** What the full screen opens on: [kind] says which page it came from ([TimelineKind]). The chip selected is the same in both ([rememberTimelineChoice]). */
data class TimelineFull(val kind: String)

/** Where the full screen timeline of each page gets its events (the strings travel in a navigation key). */
object TimelineKind {
    const val Collection = "collection"
    const val Spending = "spending"
    const val Listening = "listening"
}

/** Opens the full screen timeline: a page of its own in the back stack, so a record opened from it comes back to it. */
fun interface TimelineLinks {
    fun open(full: TimelineFull)
}

val LocalTimelineLinks = staticCompositionLocalOf<TimelineLinks?> { null }

/** Which purchases the Schei timeline shows. */
enum class TimelineKindFilter(val kinds: Set<PurchaseKind>?, val label: StringResource) {
    All(null, Res.string.core_ui_timeline_filter_all),
    Purchased(setOf(PurchaseKind.Purchased), Res.string.core_ui_timeline_filter_purchased),
    Gift(setOf(PurchaseKind.Gift), Res.string.core_ui_timeline_filter_gift),
    Inherited(setOf(PurchaseKind.Inherited), Res.string.core_ui_timeline_filter_inherited),
    ;

    fun keeps(item: TimelineItem): Boolean = kinds?.let { item.kind in it } ?: true
}

/**
 * A choice of the timeline's chips, kept with the card's other settings (`radarCards`, per device, in backups) so the card and its full
 * screen always agree and it survives a restart. The first of [options] is the default and saves nothing.
 */
@Composable
fun <T> rememberTimelineChoice(card: String, options: List<T>, name: (T) -> String): Pair<T, (T) -> Unit> {
    val ui = LocalNowPlaying.current
    fun id(option: T) = "tl:$card:${name(option)}"
    val selected = options.firstOrNull { id(it) in ui.radarCards } ?: options.first()
    return selected to { chosen ->
        options.forEach { option -> ui.actions.setCardRadar(id(option), option == chosen && option != options.first()) }
    }
}

/** What a long press on a cover offers: the page of the record, "Metti su" and the wish-listening bookmark. */
@Composable
internal fun ColumnScope.TimelineItemMenu(item: TimelineItem, dismiss: () -> Unit, onOpen: (TimelineItem) -> Unit, play: (String) -> Unit) {
    // An album only streamed is no record of the collection: it can be looked up on Last.fm, nothing else (no turntable, no Wish-listening entry for a release that is not there).
    if (LastfmFusion.isStreamKey(item.recordKey)) {
        DropdownMenuItem(text = { Text(stringResource(Res.string.core_ui_timeline_menu_lastfm)) }, onClick = { dismiss(); onOpen(item) })
        return
    }
    DropdownMenuItem(text = { Text(stringResource(Res.string.core_ui_timeline_menu_open)) }, onClick = { dismiss(); onOpen(item) })
    DropdownMenuItem(text = { Text(stringResource(Res.string.core_ui_timeline_menu_play)) }, onClick = { dismiss(); play(item.recordKey) })
    val wishlist = LocalWishlist.current
    if (wishlist.enabled && item.releaseId != 0L) {
        val toggle = rememberWishlistToggle(item.releaseId)
        val inList = item.releaseId in wishlist
        DropdownMenuItem(
            text = { Text(stringResource(if (inList) Res.string.core_ui_timeline_menu_wish_remove else Res.string.core_ui_timeline_menu_wish_add)) },
            onClick = { toggle(); dismiss() },
        )
    }
}

/** Chips of the Collezione timeline: by the day a record joined the collection or by its first release. */
@Composable
fun TimelineCollectionChips(released: Boolean, onChange: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(!released, { onChange(false) }, { Text(stringResource(Res.string.core_ui_timeline_by_added)) })
        FilterChip(released, { onChange(true) }, { Text(stringResource(Res.string.core_ui_timeline_by_released)) })
    }
}

/** Chips of the Schei timeline: which kinds of copy are shown. */
@Composable
fun TimelineKindChips(filter: TimelineKindFilter, onChange: (TimelineKindFilter) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TimelineKindFilter.entries.forEach { option -> FilterChip(filter == option, { onChange(option) }, { Text(stringResource(option.label)) }) }
    }
}

/**
 * A card with a timeline of covers, scrollable sideways, and a button that opens it full screen ([full] says what it opens on; no
 * button without it or without [LocalTimelineLinks]). [id] is the collapsible card's id. A tap on a cover goes to [onRecordClick]; a
 * tap on a column that holds more covers than fit opens a sheet with all of them. [controls] (chips that change what [events] hold)
 * is drawn above the strip. [undated] are the items that have no date: they are not on the strip, a line under it opens the list.
 */
@Composable
fun TimelineCard(
    id: String,
    style: TimelineStyle,
    events: List<TimelineEvent>,
    onRecordClick: (String) -> Unit,
    undated: List<TimelineItem> = emptyList(),
    full: TimelineFull? = null,
    controls: (@Composable () -> Unit)? = null,
    /** Next to the title (the mark of the Last.fm listens). */
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val timeline = remember(events, style, undated) { Timeline.build(events, style.minGapDays, undated) }
    var sheet by remember { mutableStateOf<TimelineSheetData?>(null) }
    val links = LocalTimelineLinks.current
    val play = rememberPlayAction()
    val gapLabel: @Composable (TimelineGap) -> String = { stringResource(style.gap, spanText(it.days)) }

    CollapsibleCard(id, stringResource(style.title), trailing = trailing) {
        Column(Modifier.padding(bottom = 12.dp)) {
            controls?.let { Row(Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp)) { it() } }
            if (timeline.isEmpty) {
                Text(
                    stringResource(Res.string.core_ui_timeline_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            } else {
                val thumb = 44.dp
                TimelineStrip(
                    timeline, thumb, PREVIEW_STACK, gapLabel,
                    onItemClick = { _, item -> onRecordClick(item.recordKey) },
                    onColumnClick = { sheet = TimelineSheetData(Title.Date(it.date), it.items) },
                    modifier = Modifier.fillMaxWidth().height(timelineStripHeight(thumb, PREVIEW_STACK)),
                    itemMenu = { item, dismiss -> TimelineItemMenu(item, dismiss, { onRecordClick(it.recordKey) }, play) },
                )
            }
            if (undated.isNotEmpty()) {
                TextButton(onClick = { sheet = TimelineSheetData(Title.Undated, undated) }, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(pluralStringResource(Res.plurals.core_ui_timeline_undated, undated.size, undated.size))
                }
            }
            if (!timeline.isEmpty && full != null && links != null) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { links.open(full) }) {
                        Icon(Icons.Rounded.Fullscreen, null, Modifier.size(18.dp))
                        androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
                        Text(stringResource(Res.string.core_ui_timeline_full), maxLines = 1)
                    }
                }
            }
        }
    }
    sheet?.let { data -> TimelineSheet(data, { sheet = null; onRecordClick(it.recordKey) }, { sheet = null }) }
}

/**
 * The timeline filling the page (a destination of the back stack; the caller decides whether the screen is locked in landscape): back arrow, [controls],
 * year chips that jump, and the strip with bigger covers. A cover that is tapped becomes the shared element that flies to the detail
 * and back: only that one carries it, so a record listened to on several days doesn't clash with itself.
 */
@Composable
fun TimelineFullScreen(
    style: TimelineStyle,
    events: List<TimelineEvent>,
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
    undated: List<TimelineItem> = emptyList(),
    controls: (@Composable () -> Unit)? = null,
) {
    val timeline = remember(events, style, undated) { Timeline.build(events, style.minGapDays, undated) }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var armed by rememberSaveable { mutableStateOf<String?>(null) }
    var sheet by remember { mutableStateOf<TimelineSheetData?>(null) }
    val years = remember(timeline) { timeline.columns.map { it.date.year }.distinct().asReversed() }
    val play = rememberPlayAction()
    val gapLabel: @Composable (TimelineGap) -> String = { stringResource(style.gap, spanText(it.days)) }
    var upright by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize().onSizeChanged { upright = it.height > it.width }, color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(top = 4.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.core_ui_timeline_close)) }
                Text(stringResource(style.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 16.dp))
            }
            // Under the title and scrolling sideways: on an upright phone the chips (and the undated button) don't fit next to it.
            if (controls != null || undated.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    controls?.invoke()
                    if (undated.isNotEmpty()) {
                        TextButton(onClick = { sheet = TimelineSheetData(Title.Undated, undated) }) {
                            Text(pluralStringResource(Res.plurals.core_ui_timeline_undated, undated.size, undated.size), maxLines = 1)
                        }
                    }
                }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(years) { year ->
                    AssistChip(
                        onClick = { (if (upright) timeline.listIndexOfYear(year) else timeline.stripIndexOfYear(year))?.let { scope.launch { state.animateScrollToItem(it) } } },
                        label = { Text(year.toString()) },
                    )
                }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
                val onItem: (TimelineColumn, TimelineItem) -> Unit = { column, item ->
                    armed = thumbId(column, item)
                    // The cover must be on screen as a shared element before the page changes.
                    scope.launch {
                        withFrameNanos { }
                        withFrameNanos { }
                        onRecordClick(item.recordKey)
                    }
                }
                val shared: @Composable (TimelineColumn, TimelineItem) -> Modifier =
                    { column, item -> if (thumbId(column, item) == armed) Modifier.sharedCover(item.recordKey) else Modifier }
                val menu: @Composable ColumnScope.(TimelineItem, () -> Unit) -> Unit = { item, dismiss -> TimelineItemMenu(item, dismiss, { onRecordClick(it.recordKey) }, play) }
                val labels = remember(timeline, maxHeight > maxWidth) { timeline.scrubLabels(maxHeight > maxWidth) }
                if (maxHeight > maxWidth) {
                    // Upright: the timeline runs down the page, all the covers of a date beside it, so the page is filled.
                    FastScroller(
                        movement = { state.firstVisibleItemIndex to state.isScrollInProgress },
                        fraction = { state.scrollFraction() },
                        label = { labels.getOrNull(state.firstVisibleItemIndex) },
                        onScrub = { scope.launch { state.scrollToFraction(it) } },
                        enabled = { state.canScroll },
                    ) {
                        TimelineList(
                            timeline, timelineListThumbFor(maxWidth), gapLabel, onItem,
                            modifier = Modifier.fillMaxSize(), state = state, thumbModifier = shared, itemMenu = menu,
                        )
                    }
                } else {
                    val thumb = timelineThumbFor(maxHeight, FULL_STACK)
                    // No taller than the highest column needs, and the strip sits in the middle of what is left.
                    val tallest = remember(timeline) { timeline.columns.maxOfOrNull { it.items.size } ?: 1 }
                    val stack = maxOf(FULL_STACK, timelineMaxStackFor(maxHeight, thumb)).coerceAtMost(MAX_FULL_STACK).coerceAtMost(maxOf(tallest, 2))
                    // The strip is laid out newest first (reversed): the bar runs oldest on the left to newest on the right, so its position is mirrored.
                    FastScroller(
                        horizontal = true,
                        movement = { state.firstVisibleItemIndex to state.isScrollInProgress },
                        fraction = { 1f - state.scrollFraction() },
                        label = { labels.getOrNull(state.firstVisibleItemIndex) },
                        onScrub = { scope.launch { state.scrollToFraction(1f - it) } },
                        enabled = { state.canScroll },
                    ) {
                        TimelineStrip(
                            timeline, thumb, stack, gapLabel, onItem,
                            onColumnClick = { sheet = TimelineSheetData(Title.Date(it.date), it.items) },
                            modifier = Modifier.align(Alignment.Center).fillMaxWidth().height(minOf(maxHeight, timelineStripHeight(thumb, stack))),
                            state = state, thumbModifier = shared, itemMenu = menu,
                        )
                    }
                }
            }
        }
    }
    sheet?.let { data -> TimelineSheet(data, { sheet = null; onRecordClick(it.recordKey) }, { sheet = null }) }
}

private fun thumbId(column: TimelineColumn, item: TimelineItem) = "${column.date}|${item.recordKey}"

private sealed interface Title {
    data class Date(val date: PartialDate) : Title
    data object Undated : Title
}

private data class TimelineSheetData(val title: Title, val items: List<TimelineItem>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimelineSheet(data: TimelineSheetData, onItemClick: (TimelineItem) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        val title = when (val t = data.title) {
            is Title.Date -> t.date.format()
            Title.Undated -> stringResource(Res.string.core_ui_timeline_undated_title)
        }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
        Text(
            pluralStringResource(Res.plurals.core_ui_ranking_items, data.items.size, data.items.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        LazyColumn(Modifier.navigationBarsPadding(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
            itemsIndexed(data.items, key = { index, item -> "$index-${item.recordKey}" }) { _, item ->
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !item.removed) { onItemClick(item) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TimelineThumb(item, 48.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(if (item.removed) stringResource(Res.string.core_ui_timeline_removed) else item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(item.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                    if (item.count > 1) Text(stringResource(Res.string.core_ui_timeline_times, item.count), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** "5 mesi", "3 settimane", "20 giorni", "2 anni": how long a gap is, in the largest unit that fits. */
@Composable
private fun spanText(days: Long): String = when {
    days >= 730 -> pluralStringResource(Res.plurals.core_ui_timeline_span_years, (days / 365).toInt(), (days / 365).toInt())
    days >= 60 -> pluralStringResource(Res.plurals.core_ui_timeline_span_months, (days / 30.4).toInt(), (days / 30.4).toInt())
    days >= 14 -> pluralStringResource(Res.plurals.core_ui_timeline_span_weeks, (days / 7).toInt(), (days / 7).toInt())
    else -> pluralStringResource(Res.plurals.core_ui_timeline_span_days, days.toInt(), days.toInt())
}
