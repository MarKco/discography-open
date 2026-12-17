package com.ilsecondodasinistra.discography.feature.collection

import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_yesterday
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_view_list
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_view_crate
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_undo
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_removed
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_remove
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_play
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_now
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_minutes_ago
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_hours_ago
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_empty_title
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_empty_message
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_days_ago
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_count
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_cleared
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_clear_title
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_clear_message
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_clear_confirm
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_clear_cancel
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_clear
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_back
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist_added_ago
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.Res
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.model.CollectionFilter
import com.ilsecondodasinistra.discography.core.model.SortOrder
import com.ilsecondodasinistra.discography.core.model.WishlistEntry
import com.ilsecondodasinistra.discography.core.model.WishlistView
import com.ilsecondodasinistra.discography.core.ui.LocalWishlist
import com.ilsecondodasinistra.discography.core.ui.PlayingCover
import com.ilsecondodasinistra.discography.core.ui.PlayingCoverStyle
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.rememberPlayAction
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

/**
 * Wish-listening: the records the user wants to put on, most recently added first. A list (swipe or X to remove, a play
 * button on each row) or the crate of the home with the same two buttons beside the front record.
 */
@Composable
internal fun WishlistScreen(
    viewModel: WishlistListViewModel,
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val wishlist = LocalWishlist.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val removedMessage = stringResource(Res.string.feature_collection_wishlist_removed)
    val clearedMessage = stringResource(Res.string.feature_collection_wishlist_cleared)
    val undoLabel = stringResource(Res.string.feature_collection_wishlist_undo)

    fun offerUndo(message: String, entries: List<WishlistEntry>) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(message, undoLabel, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) wishlist.actions.restore(entries)
        }
    }

    val remove: (WishlistItem) -> Unit = { item ->
        wishlist.actions.remove(item.record.releaseId)
        offerUndo(removedMessage, listOf(WishlistEntry(item.record.releaseId, item.addedAt)))
    }

    // The covers here already say "on the list": no bookmark on them.
    CompositionLocalProvider(
        LocalWishlist provides wishlist.copy(badges = false),
        LocalPlayAction provides rememberPlayAction(),
    ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Column(Modifier.fillMaxSize()) {
                WishlistHeader(
                    count = state.items.size,
                    view = state.view,
                    onViewSelected = viewModel::setView,
                    onBack = onBack,
                    onClear = { confirmClear = true },
                )
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        state.loading -> Unit
                        state.items.isEmpty() -> WishlistEmpty()
                        else -> AnimatedContent(
                            targetState = state.view,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "wishlistView",
                        ) { view ->
                            when (view) {
                                WishlistView.List -> WishlistList(state.items, onRecordClick, remove)
                                WishlistView.Crate -> WishlistCrate(state, viewModel, onRecordClick, onArtistClick, remove)
                            }
                        }
                    }
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(Res.string.feature_collection_wishlist_clear_title)) },
            text = { Text(stringResource(Res.string.feature_collection_wishlist_clear_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    val entries = state.items.map { WishlistEntry(it.record.releaseId, it.addedAt) }
                    wishlist.actions.clear()
                    offerUndo(clearedMessage, entries)
                }) { Text(stringResource(Res.string.feature_collection_wishlist_clear_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(Res.string.feature_collection_wishlist_clear_cancel)) }
            },
        )
    }
}

@Composable
private fun WishlistHeader(
    count: Int,
    view: WishlistView,
    onViewSelected: (WishlistView) -> Unit,
    onBack: () -> Unit,
    onClear: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_collection_wishlist_back))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.feature_collection_wishlist), style = MaterialTheme.typography.headlineSmall)
            Text(
                pluralStringResource(Res.plurals.feature_collection_wishlist_count, count, count),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FilledTonalIconToggleButton(checked = view == WishlistView.List, onCheckedChange = { onViewSelected(WishlistView.List) }) {
            Icon(Icons.Rounded.ViewList, stringResource(Res.string.feature_collection_wishlist_view_list))
        }
        FilledTonalIconToggleButton(checked = view == WishlistView.Crate, onCheckedChange = { onViewSelected(WishlistView.Crate) }) {
            Icon(Icons.Rounded.Inventory2, stringResource(Res.string.feature_collection_wishlist_view_crate))
        }
        IconButton(onClick = onClear, enabled = count > 0) {
            Icon(Icons.Rounded.DeleteSweep, stringResource(Res.string.feature_collection_wishlist_clear))
        }
    }
}

@Composable
private fun WishlistEmpty() {
    Column(
        Modifier.fillMaxSize().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(Res.string.feature_collection_wishlist_empty_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.feature_collection_wishlist_empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WishlistList(items: List<WishlistItem>, onRecordClick: (String) -> Unit, onRemove: (WishlistItem) -> Unit) {
    LazyColumn(
        state = rememberLazyListState(),
        contentPadding = PaddingValues(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp),
    ) {
        items(items, key = { it.record.releaseId }) { item ->
            WishlistRow(item, onRecordClick, onRemove, Modifier.animateItem())
        }
    }
}

@Composable
private fun WishlistRow(item: WishlistItem, onRecordClick: (String) -> Unit, onRemove: (WishlistItem) -> Unit, modifier: Modifier) {
    val record = item.record
    val play = LocalPlayAction.current
    val dismiss = rememberSwipeToDismissBoxState(
        // Never confirm the swipe: the row leaves the list when the data changes. A confirmed state is saved with the row (the
        // saveable holder keeps it) and "Annulla" would bring the same row back already swiped away, with the red bar and no content.
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) onRemove(item)
            false
        },
    )
    SwipeToDismissBox(
        state = dismiss,
        modifier = modifier,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 24.dp),
                contentAlignment = if (dismiss.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Icon(Icons.Rounded.Close, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        },
    ) {
        RecordMenuAnchor(record, onClick = { onRecordClick(record.key) }) { actions ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .then(actions)
                    .padding(start = 16.dp, top = 7.dp, bottom = 7.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayingCover(record, Modifier.size(52.dp), style = PlayingCoverStyle.Fade) {
                    RecordCover(record.cover, null, it.clip(RoundedCornerShape(8.dp)), thumbnail = true)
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
                    Text(
                        stringResource(Res.string.feature_collection_wishlist_added_ago, addedAgo(item.addedAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                IconButton(onClick = { play(record.key) }) {
                    Icon(Icons.Rounded.PlayArrow, stringResource(Res.string.feature_collection_wishlist_play))
                }
                IconButton(onClick = { onRemove(item) }) {
                    Icon(Icons.Rounded.Close, stringResource(Res.string.feature_collection_wishlist_remove))
                }
            }
        }
    }
}

@Composable
private fun WishlistCrate(
    state: WishlistUiState,
    viewModel: WishlistListViewModel,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onRemove: (WishlistItem) -> Unit,
) {
    val play = LocalPlayAction.current
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault()) }
    val crateItems = remember(state.items) {
        state.items.map { RecordItem(it.record, hint = null, scrub = dateFormat.format(Instant.ofEpochMilli(it.addedAt))) }
    }
    val byKey = remember(state.items) { state.items.associateBy { it.record.key } }
    val anchor = rememberSaveable { mutableStateOf<String?>(null) }
    val position = remember { ListPosition(anchor, emptyFlow()) }
    val sideActions = remember(byKey) {
        CrateSideActions(
            start = { item ->
                FilledTonalIconButton(onClick = { play(item.record.key) }) {
                    Icon(Icons.Rounded.PlayArrow, stringResource(Res.string.feature_collection_wishlist_play))
                }
            },
            end = { item ->
                FilledTonalIconButton(onClick = { byKey[item.record.key]?.let(onRemove) }) {
                    Icon(Icons.Rounded.Close, stringResource(Res.string.feature_collection_wishlist_remove))
                }
            },
        )
    }
    CrateView(
        items = crateItems,
        sort = SortOrder(),
        filter = CollectionFilter(),
        contentPadding = PaddingValues(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
        position = position,
        haptics = state.crateHaptics,
        onRecordClick = onRecordClick,
        onArtistClick = onArtistClick,
        artistsOf = viewModel::mainArtistsOf,
        sideActions = sideActions,
        sharedCovers = false,
    )
}

/** "adesso", "5 minuti fa", "3 ore fa", "ieri", "4 giorni fa", then the date: the UI is Italian whatever the system language. */
@Composable
private fun addedAgo(addedAt: Long): String {
    val elapsed = (System.currentTimeMillis() - addedAt).coerceAtLeast(0)
    val minutes = (elapsed / 60_000L).toInt()
    val hours = (elapsed / 3_600_000L).toInt()
    val days = (elapsed / 86_400_000L).toInt()
    return when {
        minutes < 1 -> stringResource(Res.string.feature_collection_wishlist_now)
        hours < 1 -> pluralStringResource(Res.plurals.feature_collection_wishlist_minutes_ago, minutes, minutes)
        days < 1 -> pluralStringResource(Res.plurals.feature_collection_wishlist_hours_ago, hours, hours)
        days == 1 -> stringResource(Res.string.feature_collection_wishlist_yesterday)
        days < 7 -> stringResource(Res.string.feature_collection_wishlist_days_ago, days)
        else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(addedAt))
    }
}
