package com.ilsecondodasinistra.discography.feature.collection

import com.ilsecondodasinistra.discography.core.ui.rememberScrollHide
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wishlist
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wall
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_color
import com.ilsecondodasinistra.discography.core.ui.rememberToneMeasuring
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_view_grid
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_view_crate
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_view_coverflow
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_view_compact
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_view_card
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_title
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_year
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_value
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_title
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_saving
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_rating
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_random
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_purchase_date
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_price
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_label
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_folder
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_date_added
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort_artist
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_sort
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_settings
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_search
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_search_lyrics
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_reshuffle
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_quiz
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_now_playing
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_filters
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_empty_hint
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_empty
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_count_filtered
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_count
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_clear_search
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_add
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.Res
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.ExtendedFloatingActionButton
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_path_genre
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_path_mood
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_path_selection
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.designsystem.component.LocalHazeState
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.designsystem.component.consumeTouches
import com.ilsecondodasinistra.discography.core.designsystem.component.glass
import com.ilsecondodasinistra.discography.core.model.SortField
import com.ilsecondodasinistra.discography.core.model.SortOrder
import com.ilsecondodasinistra.discography.core.model.ViewMode
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.NowPlayingLogo
import com.ilsecondodasinistra.discography.core.ui.RecognizeFab
import com.ilsecondodasinistra.discography.core.ui.slideAwayWhenScrolled
import com.ilsecondodasinistra.discography.core.ui.shortcut
import com.ilsecondodasinistra.discography.core.ui.LocalWishlist
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** A path needs a few records to wander through: under this many the button is not offered. */
private const val PATH_MIN_RECORDS = 3

@Composable
fun CollectionScreen(
    viewModel: CollectionViewModel,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    onAddClick: () -> Unit,
    onWishlistClick: () -> Unit,
    onQuizClick: () -> Unit,
    onLyricsSearchClick: () -> Unit,
    /** The wall of covers with these records (empty = the whole collection). */
    onWallClick: (keys: List<String>) -> Unit,
    contentPadding: PaddingValues,
    scrollToTop: Flow<Unit> = emptyFlow(),
    /** A genre or style chip of the detail asked for the list filtered on it; [onGenreRequestHandled] clears the request. */
    /** "Percorso in questo genere": a listening path that stays inside the genres/styles and moods the list is filtered on. */
    onPathClick: (genres: List<String>, moods: List<com.ilsecondodasinistra.discography.core.model.Mood>) -> Unit = { _, _ -> },
    requestedGenre: String? = null,
    onGenreRequestHandled: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toneProgress = rememberToneMeasuring(state.untoned, viewModel::onTonesMeasured)
    val openWall = { onWallClick(if (state.items.size == state.total) emptyList() else state.items.map { it.record.key }) }
    LaunchedEffect(requestedGenre) {
        val genre = requestedGenre ?: return@LaunchedEffect
        viewModel.showOnlyGenre(genre)
        onGenreRequestHandled()
    }
    // First visible record, shared by all view modes so switching mode keeps the place.
    val anchor = rememberSaveable { mutableStateOf<String?>(null) }
    val position = remember(scrollToTop, state.seed) { ListPosition(anchor, scrollToTop, state.seed) }
    // Saved: when the list comes back (back from a detail) the grid must start with the header's padding, not without it for a
    // frame, or the cover's shared transition aims at a place 600 px too high.
    var headerHeightDp by rememberSaveable { mutableFloatStateOf(0f) }
    val headerHeight = headerHeightDp.dp
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val density = LocalDensity.current
    val haze = LocalHazeState.current
    val focusManager = LocalFocusManager.current
    // Scrolling the results means the user is done typing: hide the keyboard.
    val hideKeyboardOnScroll = remember(focusManager) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) focusManager.clearFocus()
                return Offset.Zero
            }
        }
    }

    // "Riconosci il disco" slips away while the list is scrolled down and peeks back when it is scrolled up.
    val fabHide = rememberScrollHide()
    Box(Modifier.fillMaxSize().nestedScroll(hideKeyboardOnScroll).nestedScroll(fabHide.connection)) {
        val listPadding = PaddingValues(
            top = headerHeight + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        )
        Box(Modifier.fillMaxSize().then(if (haze != null) Modifier.hazeSource(haze) else Modifier)) {
            when {
                state.loading -> Unit
                state.items.isEmpty() -> EmptyState(Modifier.padding(listPadding))
                else -> AnimatedContent(
                    targetState = state.preferences.viewMode,
                    transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith fadeOut() },
                    label = "viewMode",
                ) { mode ->
                    RecordsView(mode, state.items, state.preferences.sortOrder, state.filter, listPadding, position, state.preferences.crateHaptics, onRecordClick, onArtistClick, viewModel::mainArtistsOf)
                }
            }
        }
        CollectionHeader(
            state = state,
            query = viewModel.query,
            onClearQuery = viewModel::clearQuery,
            onSortSelected = viewModel::onSortSelected,
            onWallClick = openWall,
            toneProgress = toneProgress,
            onViewModeSelected = {
                focusManager.clearFocus()
                viewModel.onViewModeSelected(it)
            },
            onFiltersClick = { showFilters = true },
            onSettingsClick = onSettingsClick,
            onAddClick = onAddClick,
            onWishlistClick = onWishlistClick,
            onQuizClick = onQuizClick,
            onLyricsSearchClick = onLyricsSearchClick,
            onNowPlayingClick = onRecordClick,
            modifier = Modifier.onSizeChanged { headerHeightDp = with(density) { it.height.toDp() }.value },
        )
        // Filtered on a genre, a style or a mood: a listening path that stays inside it is one tap away (bottom start, away from the FABs).
        val pathFilter = state.filter
        AnimatedVisibility(
            visible = (pathFilter.genres.isNotEmpty() || pathFilter.moods.isNotEmpty()) && state.items.size >= PATH_MIN_RECORDS,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
        ) {
            ExtendedFloatingActionButton(
                onClick = { onPathClick(pathFilter.genres.toList(), pathFilter.moods.toList()) },
                modifier = Modifier.slideAwayWhenScrolled(fabHide.visible),
                icon = { Icon(Icons.Rounded.Route, null) },
                text = {
                    Text(
                        stringResource(
                            when {
                                pathFilter.genres.isNotEmpty() && pathFilter.moods.isNotEmpty() -> Res.string.feature_collection_path_selection
                                pathFilter.moods.isNotEmpty() -> Res.string.feature_collection_path_mood
                                else -> Res.string.feature_collection_path_genre
                            },
                        ),
                    )
                },
            )
        }
        // "Riconosci il disco" (unless the setting is off) sits above "Rimescola" (only with the random order); on a scroll down both slip away together.
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End,
        ) {
            RecognizeFab(visible = fabHide.visible)
            AnimatedVisibility(
                visible = state.preferences.sortOrder.field == SortField.Random && state.items.isNotEmpty(),
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                FloatingActionButton(onClick = viewModel::reshuffle, modifier = Modifier.slideAwayWhenScrolled(fabHide.visible)) {
                    Icon(Icons.Rounded.Shuffle, stringResource(Res.string.feature_collection_reshuffle))
                }
            }
            AnimatedVisibility(
                visible = state.preferences.sortOrder.field == SortField.Color && state.items.isNotEmpty(),
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                FloatingActionButton(onClick = openWall, modifier = Modifier.slideAwayWhenScrolled(fabHide.visible)) {
                    Icon(Icons.Rounded.Palette, stringResource(Res.string.feature_collection_wall))
                }
            }
        }
    }
    if (showFilters) {
        FilterSheet(
            filter = state.filter,
            options = state.options,
            onDismiss = { showFilters = false },
            onToggleFolder = viewModel::toggleFolder,
            onToggleGenre = viewModel::toggleGenre,
            onToggleDecade = viewModel::toggleDecade,
            onToggleFormat = viewModel::toggleFormat,
            onToggleShop = viewModel::toggleShop,
            onToggleKind = viewModel::togglePurchaseKind,
            onToggleNationality = viewModel::toggleNationality,
            onToggleLive = viewModel::toggleLive,
            onToggleCountry = viewModel::toggleArtistCountry,
            onToggleReview = viewModel::toggleToReview,
            onToggleNoPrice = viewModel::toggleWithoutPrice,
            onToggleLyrics = viewModel::toggleWithLyrics,
            onToggleTranslations = viewModel::toggleWithTranslations,
            onToggleMood = viewModel::toggleMood,
            onClear = viewModel::clearFilters,
        )
    }
}

@Composable
private fun CollectionHeader(
    state: CollectionUiState,
    query: TextFieldState,
    onClearQuery: () -> Unit,
    onSortSelected: (SortField) -> Unit,
    onWallClick: () -> Unit,
    /** How far the reading of the covers' colours is, null when there is nothing to read. */
    toneProgress: Float?,
    onViewModeSelected: (ViewMode) -> Unit,
    onFiltersClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAddClick: () -> Unit,
    onWishlistClick: () -> Unit,
    onQuizClick: () -> Unit,
    onLyricsSearchClick: () -> Unit,
    onNowPlayingClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    Column(
        modifier
            .fillMaxWidth()
            // No blur while a record is on: its spinning cover would make the blur be drawn again every frame.
            .glass(blur = LocalNowPlaying.current.nowPlaying == null)
            .consumeTouches()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NowPlayingLogo(onOpen = onNowPlayingClick, size = 34.dp)
            Spacer(Modifier.width(10.dp))
            // While a record plays the title and the "in ascolto" line open it too, not just the turning logo.
            val playingKey = LocalNowPlaying.current.shortcut?.instanceKey
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                    .then(if (playingKey != null) Modifier.clickable { onNowPlayingClick(playingKey) } else Modifier),
            ) {
                Text(stringResource(Res.string.feature_collection_title), style = MaterialTheme.typography.headlineSmall)
                val count = if (state.items.size == state.total) {
                    pluralStringResource(Res.plurals.feature_collection_count, state.total, state.total)
                } else {
                    stringResource(Res.string.feature_collection_count_filtered, state.items.size, state.total)
                }
                Row {
                    AnimatedContent(count, label = "count") {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                    }
                    // What is on the turntable; the count keeps its room and the title is cut with "…" when it doesn't fit.
                    LocalNowPlaying.current.shortcut?.let { playing ->
                        Text(
                            stringResource(Res.string.feature_collection_now_playing, playing.title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
            SortMenu(state.preferences.sortOrder, onSortSelected, onWallClick = onWallClick.takeIf { state.items.isNotEmpty() })
            BadgedBox(
                badge = {
                    if (state.filter.activeCount > 0) Badge { Text("${state.filter.activeCount}") }
                },
            ) {
                IconButton(onClick = onFiltersClick) {
                    Icon(Icons.Rounded.FilterList, stringResource(Res.string.feature_collection_filters))
                }
            }
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Rounded.Settings, stringResource(Res.string.feature_collection_settings))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextField(
                state = query,
                modifier = Modifier.weight(1f).height(52.dp),
                placeholder = { Text(stringResource(Res.string.feature_collection_search), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    // Empty field: chip that opens the lyrics search; it goes away with the first letter, where the clear button takes its place.
                    AnimatedVisibility(state.filter.query.isEmpty(), enter = fadeIn(), exit = fadeOut()) {
                        AssistChip(
                            onClick = onLyricsSearchClick,
                            label = { Text(stringResource(Res.string.feature_collection_search_lyrics), maxLines = 1) },
                            leadingIcon = { Icon(Icons.Rounded.Lyrics, null, Modifier.size(AssistChipDefaults.IconSize)) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                    AnimatedVisibility(state.filter.query.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                        IconButton(onClick = onClearQuery) {
                            Icon(Icons.Rounded.Close, stringResource(Res.string.feature_collection_clear_search))
                        }
                    }
                },
                lineLimits = TextFieldLineLimits.SingleLine,
                onKeyboardAction = { focus.clearFocus() },
                shape = RoundedCornerShape(26.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ViewModeSelector(state.preferences.viewMode, onViewModeSelected)
            Spacer(Modifier.weight(1f))
            val wishlist = LocalWishlist.current
            // All icons, so that everything fits next to the view selector: quiz, Wish-listening (when on), add.
            IconButton(onClick = onQuizClick) {
                Icon(Icons.Rounded.Quiz, stringResource(Res.string.feature_collection_quiz))
            }
            if (wishlist.enabled) {
                IconButton(onClick = onWishlistClick) {
                    BadgedBox(
                        badge = {
                            if (wishlist.releaseIds.isNotEmpty()) Badge { Text("${wishlist.releaseIds.size}") }
                        },
                    ) {
                        Icon(Icons.Rounded.Bookmarks, stringResource(Res.string.feature_collection_wishlist))
                    }
                }
            }
            IconButton(onClick = onAddClick) {
                Icon(Icons.Rounded.Add, stringResource(Res.string.feature_collection_add))
            }
        }
        toneProgress?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun ViewModeSelector(selected: ViewMode, onSelected: (ViewMode) -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(20.dp)),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        ViewMode.entries.forEach { mode ->
            val (icon, label) = mode.iconAndLabel()
            IconToggleButton(
                checked = mode == selected,
                onCheckedChange = { onSelected(mode) },
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    icon,
                    contentDescription = label,
                    tint = if (mode == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ViewMode.iconAndLabel(): Pair<ImageVector, String> = when (this) {
    ViewMode.Grid -> Icons.Rounded.GridView to stringResource(Res.string.feature_collection_view_grid)
    ViewMode.Card -> Icons.Rounded.ViewAgenda to stringResource(Res.string.feature_collection_view_card)
    ViewMode.Compact -> Icons.Rounded.ViewList to stringResource(Res.string.feature_collection_view_compact)
    ViewMode.CoverFlow -> Icons.Rounded.ViewCarousel to stringResource(Res.string.feature_collection_view_coverflow)
    ViewMode.Crate -> Icons.Rounded.Inventory2 to stringResource(Res.string.feature_collection_view_crate)
}

@Composable
private fun SortMenu(order: SortOrder, onSortSelected: (SortField) -> Unit, onWallClick: (() -> Unit)?) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Rounded.SwapVert, stringResource(Res.string.feature_collection_sort))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, shape = MaterialTheme.shapes.large) {
            SortField.entries.forEach { field ->
                val selected = field == order.field
                DropdownMenuItem(
                    text = {
                        Text(
                            field.label(),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    trailingIcon = {
                        if (selected && field != SortField.Random) {
                            Icon(
                                if (order.ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = {
                        onSortSelected(field)
                        expanded = false
                    },
                )
            }
            onWallClick?.let { open ->
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.feature_collection_wall)) },
                    leadingIcon = { Icon(Icons.Rounded.Palette, null) },
                    onClick = {
                        expanded = false
                        open()
                    },
                )
            }
        }
    }
}

@Composable
internal fun SortField.label(): String = stringResource(
    when (this) {
        SortField.Artist -> Res.string.feature_collection_sort_artist
        SortField.Title -> Res.string.feature_collection_sort_title
        SortField.Year -> Res.string.feature_collection_sort_year
        SortField.DateAdded -> Res.string.feature_collection_sort_date_added
        SortField.Rating -> Res.string.feature_collection_sort_rating
        SortField.Label -> Res.string.feature_collection_sort_label
        SortField.Folder -> Res.string.feature_collection_sort_folder
        SortField.Price -> Res.string.feature_collection_sort_price
        SortField.PurchaseDate -> Res.string.feature_collection_sort_purchase_date
        SortField.MarketValue -> Res.string.feature_collection_sort_value
        SortField.Saving -> Res.string.feature_collection_sort_saving
        SortField.Color -> Res.string.feature_collection_sort_color
        SortField.Random -> Res.string.feature_collection_sort_random
    },
)

@Composable
private fun EmptyState(modifier: Modifier) {
    Column(
        modifier.fillMaxSize().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        VinylDisc(Modifier.size(140.dp), spinning = true)
        Spacer(Modifier.height(24.dp))
        Text(stringResource(Res.string.feature_collection_empty), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(Res.string.feature_collection_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
