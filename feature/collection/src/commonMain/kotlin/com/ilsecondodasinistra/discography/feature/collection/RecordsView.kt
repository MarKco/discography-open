package com.ilsecondodasinistra.discography.feature.collection

import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_hint_track
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_hint_shop
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_hint_credit
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.Res
import androidx.compose.runtime.CompositionLocalProvider
import com.ilsecondodasinistra.discography.core.ui.FastScroller
import com.ilsecondodasinistra.discography.core.ui.canScroll
import com.ilsecondodasinistra.discography.core.ui.scrollFraction
import com.ilsecondodasinistra.discography.core.ui.scrollToFraction
import com.ilsecondodasinistra.discography.core.ui.PlayingCover
import com.ilsecondodasinistra.discography.core.ui.PlayingCoverStyle
import com.ilsecondodasinistra.discography.core.ui.rememberPlayAction
import com.ilsecondodasinistra.discography.core.ui.rememberTurntableAmount
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.ilsecondodasinistra.discography.core.data.RecordQuery
import com.ilsecondodasinistra.discography.core.designsystem.component.RatingStars
import com.ilsecondodasinistra.discography.core.designsystem.theme.OverlineStyle
import com.ilsecondodasinistra.discography.core.model.ArtistCredit
import com.ilsecondodasinistra.discography.core.model.CollectionFilter
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.SearchHint
import com.ilsecondodasinistra.discography.core.model.SortField
import com.ilsecondodasinistra.discography.core.model.SortOrder
import com.ilsecondodasinistra.discography.core.model.ViewMode
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.sharedCover
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

@Composable
internal fun RecordsView(
    mode: ViewMode,
    items: List<RecordItem>,
    sort: SortOrder,
    filter: CollectionFilter,
    contentPadding: PaddingValues,
    position: ListPosition,
    crateHaptics: Boolean,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    artistsOf: suspend (String) -> List<ArtistCredit>,
) {
    CompositionLocalProvider(LocalPlayAction provides rememberPlayAction()) {
        when (mode) {
            ViewMode.Grid -> GridView(items, sort, filter, contentPadding, position, onRecordClick)
            ViewMode.Card -> CardView(items, sort, filter, contentPadding, position, onRecordClick)
            ViewMode.Compact -> CompactView(items, sort, filter, contentPadding, position, onRecordClick)
            ViewMode.CoverFlow -> CoverFlowView(items, sort, filter, contentPadding, position, onRecordClick)
            ViewMode.Crate -> CrateView(items, sort, filter, contentPadding, position, crateHaptics, onRecordClick, onArtistClick, artistsOf)
        }
    }
}

/**
 * Shared between view modes: [anchor] is the first visible record, so a newly selected mode
 * opens on the same record; [scrollToTop] fires when the "Lista" tab is tapped again; [seed] is the Casuale order's
 * seed, so a reshuffle sends every view back to the top like a change of sort does.
 */
internal class ListPosition(val anchor: MutableState<String?>, val scrollToTop: Flow<Unit>, val seed: Long = 0)

internal fun List<RecordItem>.indexOfKey(key: String?) = indexOfFirst { it.record.key == key }.coerceAtLeast(0)

@Composable
private fun GridView(
    items: List<RecordItem>,
    sort: SortOrder,
    filter: CollectionFilter,
    contentPadding: PaddingValues,
    position: ListPosition,
    onRecordClick: (String) -> Unit,
) {
    val state = rememberLazyGridState(remember { items.indexOfKey(position.anchor.value) })
    LaunchedEffect(state) {
        launch { position.scrollToTop.collect { state.animateScrollToItem(0) } }
        snapshotFlow { state.layoutInfo.visibleItemsInfo.firstOrNull { it.offset.y + it.size.height > 0 }?.key as? String }
            .filterNotNull()
            .collect { position.anchor.value = it }
    }
    ScrollToTopOnChange(sort, position.seed, filter) { state.scrollToItem(0) }
    val scope = rememberCoroutineScope()
    FastScroller(
        movement = { state.firstVisibleItemIndex to state.isScrollInProgress },
        fraction = { state.scrollFraction() },
        label = { items.getOrNull(items.indexOfKey(position.anchor.value))?.scrub },
        onScrub = { scope.launch { state.scrollToFraction(it) } },
        enabled = { state.canScroll },
        contentPadding = contentPadding,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(160.dp),
            state = state,
            contentPadding = PaddingValues(
                start = 14.dp, end = 14.dp,
                top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding(),
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(items, key = { it.record.key }) { item ->
                GridItem(item, Modifier.animateItem(), onRecordClick)
            }
        }
    }
}

@Composable
private fun GridItem(item: RecordItem, modifier: Modifier, onRecordClick: (String) -> Unit) {
    val record = item.record
    val shape = RoundedCornerShape(18.dp)
    RecordMenuAnchor(record, onClick = { onRecordClick(record.key) }) { actions ->
        Box(
            modifier
                .aspectRatio(1f)
                .shadow(10.dp, shape)
                .clip(shape)
                .then(actions),
        ) {
            PlayingCover(record, Modifier.fillMaxSize(), backdrop = true) {
                RecordCover(record.cover, null, it.sharedCover(record.key))
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.82f),
                        ),
                    ),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text(
                    record.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    record.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                HintText(item.hint, Color.White.copy(alpha = 0.9f))
            }
            (item.badge ?: (record.originalYear ?: record.year)?.toString())?.let { year ->
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                ) {
                    Text(
                        "$year",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CardView(
    items: List<RecordItem>,
    sort: SortOrder,
    filter: CollectionFilter,
    contentPadding: PaddingValues,
    position: ListPosition,
    onRecordClick: (String) -> Unit,
) {
    val state = rememberLazyListState(remember { items.indexOfKey(position.anchor.value) })
    TrackListPosition(state, position)
    ScrollToTopOnChange(sort, position.seed, filter) { state.scrollToItem(0) }
    val scope = rememberCoroutineScope()
    FastScroller(
        movement = { state.firstVisibleItemIndex to state.isScrollInProgress },
        fraction = { state.scrollFraction() },
        label = { items.getOrNull(items.indexOfKey(position.anchor.value))?.scrub },
        onScrub = { scope.launch { state.scrollToFraction(it) } },
        enabled = { state.canScroll },
        contentPadding = contentPadding,
    ) {
        LazyColumn(
            state = state,
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { it.record.key }) { item ->
                RecordCard(item, Modifier.animateItem(), onRecordClick)
            }
        }
    }
}

@Composable
private fun RecordCard(item: RecordItem, modifier: Modifier, onRecordClick: (String) -> Unit) {
    val record = item.record
    RecordMenuAnchor(record, onClick = { onRecordClick(record.key) }) { actions ->
        Surface(
            modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).then(actions),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                PlayingCover(record, Modifier.size(112.dp)) {
                    RecordCover(record.cover, null, it.sharedCover(record.key).clip(RoundedCornerShape(12.dp)))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(record.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        record.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOfNotNull(item.badge ?: (record.originalYear ?: record.year)?.toString(), record.label).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        record.formatDisplay,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    HintText(item.hint, MaterialTheme.colorScheme.tertiary)
                    record.rating?.let { RatingStars(it, Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.primary) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactView(
    items: List<RecordItem>,
    sort: SortOrder,
    filter: CollectionFilter,
    contentPadding: PaddingValues,
    position: ListPosition,
    onRecordClick: (String) -> Unit,
) {
    val sections = items.groupBy { sectionOf(it.record, sort.field) }.takeIf { sort.field in SECTIONED }
    val state = rememberLazyListState(
        remember {
            val key = position.anchor.value
            if (sections == null) items.indexOfKey(key) else sectionedIndexOf(sections, key)
        },
    )
    TrackListPosition(state, position)
    ScrollToTopOnChange(sort, position.seed, filter) { state.scrollToItem(0) }
    val scope = rememberCoroutineScope()
    FastScroller(
        movement = { state.firstVisibleItemIndex to state.isScrollInProgress },
        fraction = { state.scrollFraction() },
        label = { items.getOrNull(items.indexOfKey(position.anchor.value))?.scrub },
        onScrub = { scope.launch { state.scrollToFraction(it) } },
        enabled = { state.canScroll },
        contentPadding = contentPadding,
    ) {
        LazyColumn(state = state, contentPadding = contentPadding) {
            if (sections == null) {
                items(items, key = { it.record.key }) { CompactRow(it, Modifier.animateItem(), onRecordClick) }
            } else {
                sections.forEach { (section, sectionItems) ->
                    stickyHeader(key = "section-$section") {
                        Text(
                            section,
                            style = OverlineStyle,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.92f))
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }
                    items(sectionItems, key = { it.record.key }) { CompactRow(it, Modifier.animateItem(), onRecordClick) }
                }
            }
        }
    }
}

/** Lazy index of [key] counting one sticky header per section (the header itself if it opens the section). */
private fun sectionedIndexOf(sections: Map<String, List<RecordItem>>, key: String?): Int {
    var index = 0
    sections.values.forEach { section ->
        val i = section.indexOfFirst { it.record.key == key }
        if (i >= 0) return if (i == 0) index else index + 1 + i
        index += 1 + section.size
    }
    return 0
}

@Composable
private fun TrackListPosition(state: LazyListState, position: ListPosition) {
    LaunchedEffect(state) {
        launch { position.scrollToTop.collect { state.animateScrollToItem(0) } }
        snapshotFlow {
            state.layoutInfo.visibleItemsInfo
                .firstOrNull { it.offset + it.size > 0 && (it.key as? String)?.startsWith("section-") == false }
                ?.key as? String
        }.filterNotNull().collect { position.anchor.value = it }
    }
}

internal val SECTIONED = setOf(SortField.Artist, SortField.Title, SortField.Year, SortField.Folder)

internal fun sectionOf(record: RecordSummary, field: SortField): String = when (field) {
    SortField.Artist -> RecordQuery.artistSortKey(record.artist).firstOrNull()?.uppercaseChar()?.letterOrHash() ?: "#"
    SortField.Title -> record.title.removePrefix("The ").firstOrNull()?.uppercaseChar()?.letterOrHash() ?: "#"
    SortField.Year -> record.decade?.let { "$it" } ?: "—"
    SortField.Folder -> record.folder
    else -> ""
}

private fun Char.letterOrHash() = if (isLetter()) toString() else "#"

@Composable
private fun CompactRow(item: RecordItem, modifier: Modifier, onRecordClick: (String) -> Unit) {
    val record = item.record
    RecordMenuAnchor(record, onClick = { onRecordClick(record.key) }) { actions ->
        Row(
            modifier
                .fillMaxWidth()
                .then(actions)
                .padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayingCover(record, Modifier.size(52.dp), style = PlayingCoverStyle.Fade) {
                RecordCover(record.cover, null, it.sharedCover(record.key).clip(RoundedCornerShape(8.dp)), thumbnail = true)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(record.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    record.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                HintText(item.hint, MaterialTheme.colorScheme.tertiary)
            }
            (item.badge ?: (record.originalYear ?: record.year)?.toString())?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Horizontal "jukebox" carousel with 3D rotation and floor reflection. */
@Composable
private fun CoverFlowView(
    items: List<RecordItem>,
    sort: SortOrder,
    filter: CollectionFilter,
    contentPadding: PaddingValues,
    position: ListPosition,
    onRecordClick: (String) -> Unit,
) {
    val pager = rememberPagerState(remember { items.indexOfKey(position.anchor.value) }) { items.size }
    val currentItems by rememberUpdatedState(items)
    LaunchedEffect(pager) {
        launch { position.scrollToTop.collect { pager.animateScrollToPage(0) } }
        snapshotFlow { currentItems.getOrNull(pager.currentPage)?.record?.key }
            .filterNotNull()
            .collect { position.anchor.value = it }
    }
    val scope = rememberCoroutineScope()
    ScrollToTopOnChange(sort, position.seed, filter) { if (pager.pageCount > 0) pager.scrollToPage(0) }
    FastScroller(
        horizontal = true,
        movement = { pager.currentPage to pager.isScrollInProgress },
        fraction = { if (items.size > 1) (pager.currentPage + pager.currentPageOffsetFraction) / (items.size - 1) else 0f },
        label = { currentItems.getOrNull(pager.currentPage)?.scrub },
        onScrub = { scope.launch { pager.scrollToPage((it * (items.size - 1)).roundToInt()) } },
        enabled = { items.size > 1 },
        contentPadding = contentPadding,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(contentPadding)) {
            val itemSize = minOf(maxWidth * 0.62f, maxHeight * 0.5f)
            val sidePadding = (maxWidth - itemSize) / 2
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                HorizontalPager(
                    state = pager,
                    pageSize = PageSize.Fixed(itemSize),
                    contentPadding = PaddingValues(horizontal = sidePadding),
                    pageSpacing = -itemSize * 0.28f,
                    beyondViewportPageCount = 3,
                    key = { items[it].record.key },
                    modifier = Modifier.fillMaxWidth(),
                ) { page ->
                    val record = items[page].record
                    val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
                    val distance = offset.absoluteValue.coerceIn(0f, 2f)
                    Column(
                        Modifier
                            .graphicsLayer {
                                rotationY = (offset * 50f).coerceIn(-60f, 60f)
                                val scale = lerp(1f, 0.78f, distance.coerceAtMost(1f))
                                scaleX = scale
                                scaleY = scale
                                alpha = lerp(1f, 0.55f, (distance / 2f))
                                cameraDistance = 14f * density
                            }
                            .graphicsLayer { shadowElevation = 0f },
                    ) {
                        val shape = RoundedCornerShape(10.dp)
                        val turntable by rememberTurntableAmount(record.releaseId)
                        RecordMenuAnchor(
                            record,
                            onClick = {
                                if (page == pager.currentPage) onRecordClick(record.key) else scope.launch { pager.animateScrollToPage(page) }
                            },
                        ) { actions ->
                            PlayingCover(record, Modifier.size(itemSize).then(actions)) {
                                RecordCover(record.cover, null, it.shadow(18.dp, shape).clip(shape).sharedCover(record.key))
                            }
                        }
                        // Floor reflection
                        RecordCover(
                            record.cover,
                            null,
                            Modifier
                                .padding(top = 4.dp)
                                .size(itemSize, itemSize * 0.35f)
                                .graphicsLayer {
                                    scaleY = -1f
                                    alpha = 1f - turntable
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.35f)),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                                .clip(RoundedCornerShape(10.dp)),
                            thumbnail = true,
                        )
                    }
                }
                val current = items.getOrNull(pager.currentPage)
                AnimatedContent(
                    targetState = current,
                    transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith fadeOut() },
                    contentKey = { it?.record?.key },
                    label = "coverFlowTitle",
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                ) { item ->
                    if (item != null) RecordCaption(item)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Title, artist and year of the record in front, under the covers of CoverFlow and Crate. With [onTitleClick] and
 * [onArtistClick] (Crate) the title and the artist can be tapped; [artistMenu] is drawn next to the artist (a choice of artists).
 */
@Composable
internal fun RecordCaption(
    item: RecordItem,
    onTitleClick: (() -> Unit)? = null,
    onArtistClick: (() -> Unit)? = null,
    artistMenu: @Composable () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            item.record.title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.tappable(onTitleClick),
        )
        Box {
            Text(
                item.record.artist,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.tappable(onArtistClick),
            )
            artistMenu()
        }
        Text(
            listOfNotNull(item.badge ?: (item.record.originalYear ?: item.record.year)?.toString(), item.record.label).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HintText(item.hint, MaterialTheme.colorScheme.tertiary)
    }
}

private fun Modifier.tappable(onClick: (() -> Unit)?): Modifier =
    if (onClick == null) this else clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 2.dp)

/**
 * Runs [scroll] when sort/filter change, but not when the list merely re-enters composition
 * (e.g. back from Detail), so the restored scroll position survives. The last key is saved as
 * its `toString()` (stable across process death, unlike enum hash codes).
 */
@Composable
internal fun ScrollToTopOnChange(vararg keys: Any, scroll: suspend () -> Unit) {
    val current = keys.joinToString()
    var last by rememberSaveable { mutableStateOf(current) }
    LaunchedEffect(current) {
        if (current != last) {
            last = current
            scroll()
        }
    }
}

@Composable
internal fun HintText(hint: SearchHint?, color: Color) {
    hint ?: return
    val text = when (hint) {
        is SearchHint.Track -> stringResource(Res.string.feature_collection_hint_track, hint.title)
        is SearchHint.Credit -> stringResource(Res.string.feature_collection_hint_credit, hint.name)
        is SearchHint.Shop -> stringResource(Res.string.feature_collection_hint_shop, hint.name)
    }
    Text(text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
