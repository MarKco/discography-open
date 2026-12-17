package com.ilsecondodasinistra.discography.feature.kpis

import org.jetbrains.compose.resources.StringResource
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_title
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_this_year
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_this_month
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_spent
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_shops
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_review
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_purchases
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_profit
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_no_price
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_most_paid
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_least_paid
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_inherited
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_gifts
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_free
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_collection_value
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_bargain
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_spending_average
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_section_spending
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_section_overview
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_section_listening
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_section_artist
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_reset
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_weight
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_tracks
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_total_music
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_top_decade
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_top_artist
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_shortest
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_records
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_oldest
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_newest
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_never
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_longest
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_labels
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_genres
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_finish
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_countries
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_average_value
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_average_duration
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_average_age
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_artists
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_overview_added_year
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_week
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_top_record
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_top_decade
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_top_artist
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_today
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_streak
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_records
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_pace
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_never
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_listens
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_hours
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_listening_best_streak
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_hint
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_drag
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_back
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_value
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_top_record
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_spent
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_share
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_records
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_oldest
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_newest
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_listens
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_last
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_hours
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_first
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.feature_kpis_artist_credit_listens
import com.ilsecondodasinistra.discography.feature.kpis.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.model.ArtistKpi
import com.ilsecondodasinistra.discography.core.model.KpiId
import com.ilsecondodasinistra.discography.core.model.KpiLayout
import com.ilsecondodasinistra.discography.core.model.KpiScreen
import com.ilsecondodasinistra.discography.core.model.ListeningKpi
import com.ilsecondodasinistra.discography.core.model.OverviewKpi
import com.ilsecondodasinistra.discography.core.model.SpendingKpi
import com.ilsecondodasinistra.discography.core.ui.StatusBarScrim

private val RowHeight = 56.dp

@Composable
internal fun KpisScreen(viewModel: KpisViewModel, openOn: KpiScreen, onBack: () -> Unit) {
    val prefs by viewModel.uiState.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val current = prefs
        Column(
            Modifier
                .verticalScroll(scroll)
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp)
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp),
        ) {
            Text(stringResource(Res.string.feature_kpis_title), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                stringResource(Res.string.feature_kpis_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            // Only the tiles of the screen whose gear was tapped.
            if (current != null) {
                when (openOn) {
                    KpiScreen.Spending -> KpiSection(
                        Res.string.feature_kpis_section_spending, current.spendingKpis, SpendingKpi.entries, { it.label() },
                        { viewModel.save(KpiScreen.Spending, it) }, { viewModel.reset(KpiScreen.Spending) },
                    )
                    KpiScreen.Overview -> KpiSection(
                        Res.string.feature_kpis_section_overview, current.overviewKpis, OverviewKpi.entries, { it.label() },
                        { viewModel.save(KpiScreen.Overview, it) }, { viewModel.reset(KpiScreen.Overview) },
                    )
                    KpiScreen.Listening -> KpiSection(
                        Res.string.feature_kpis_section_listening, current.listeningKpis, ListeningKpi.entries, { it.label() },
                        { viewModel.save(KpiScreen.Listening, it) }, { viewModel.reset(KpiScreen.Listening) },
                    )
                    KpiScreen.Artist -> KpiSection(
                        Res.string.feature_kpis_section_artist, current.artistKpis, ArtistKpi.entries, { it.label() },
                        { viewModel.save(KpiScreen.Artist, it) }, { viewModel.reset(KpiScreen.Artist) },
                    )
                }
            }
        }
        StatusBarScrim()
        FilledTonalIconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(12.dp).size(44.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_kpis_back))
        }
    }
}

/**
 * The tiles of one screen: a switch each and a handle to drag it. [layout] comes from the saved preferences; the order
 * being dragged is kept here and saved when the finger lifts.
 */
@Composable
private fun <E> KpiSection(
    title: StringResource,
    layout: KpiLayout<E>,
    entries: List<E>,
    label: (E) -> StringResource,
    onChange: (KpiLayout<E>) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) where E : Enum<E>, E : KpiId {
    val items = remember { mutableStateListOf<E>().apply { addAll(layout.order) } }
    // A reset (or an import) changes the saved order under us.
    LaunchedEffect(layout.order) {
        if (items.toList() != layout.order) {
            items.clear()
            items.addAll(layout.order)
        }
    }
    // The drag gesture lives as long as its row: it must read the layout (hidden tiles) as it is when the finger lifts, not as it was composed.
    val currentLayout by rememberUpdatedState(layout)
    val currentOnChange by rememberUpdatedState(onChange)
    var dragging by remember { mutableStateOf<E?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val rowPx = with(LocalDensity.current) { RowHeight.toPx() }
    val visible = items.count { it !in layout.hidden }

    Column(modifier.padding(top = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onReset, enabled = layout != KpiLayout.default(entries)) { Text(stringResource(Res.string.feature_kpis_reset)) }
        }
        items.forEach { kpi -> key(kpi) {
            val isDragging = dragging == kpi
            val name = stringResource(label(kpi))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(RowHeight)
                    .zIndex(if (isDragging) 1f else 0f)
                    .graphicsLayer { translationY = if (isDragging) offset else 0f }
                    .then(if (isDragging) Modifier.shadow(6.dp) else Modifier)
                    .background(if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(
                    Icons.Rounded.DragHandle,
                    contentDescription = stringResource(Res.string.feature_kpis_drag, name),
                    modifier = Modifier
                        .size(28.dp)
                        .pointerInput(kpi) {
                            detectDragGestures(
                                onDragStart = { dragging = kpi; offset = 0f },
                                onDragEnd = { dragging = null; offset = 0f; currentOnChange(currentLayout.moved(items.toList())) },
                                onDragCancel = { dragging = null; offset = 0f; currentOnChange(currentLayout.moved(items.toList())) },
                            ) { change, amount ->
                                change.consume()
                                offset += amount.y
                                val index = items.indexOf(kpi)
                                val to = when {
                                    offset > rowPx / 2 && index < items.lastIndex -> index + 1
                                    offset < -rowPx / 2 && index > 0 -> index - 1
                                    else -> index
                                }
                                if (to != index) {
                                    items.add(to, items.removeAt(index))
                                    offset -= (to - index) * rowPx
                                }
                            }
                        },
                )
                Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(
                    checked = kpi !in layout.hidden,
                    onCheckedChange = { onChange(layout.moved(items.toList()).toggled(kpi)) },
                )
            }
        } }
    }
}

private fun SpendingKpi.label() = when (this) {
    SpendingKpi.Spent -> Res.string.feature_kpis_spending_spent
    SpendingKpi.Purchases -> Res.string.feature_kpis_spending_purchases
    SpendingKpi.Average -> Res.string.feature_kpis_spending_average
    SpendingKpi.CollectionValue -> Res.string.feature_kpis_spending_collection_value
    SpendingKpi.Profit -> Res.string.feature_kpis_spending_profit
    SpendingKpi.Gifts -> Res.string.feature_kpis_spending_gifts
    SpendingKpi.Inherited -> Res.string.feature_kpis_spending_inherited
    SpendingKpi.Free -> Res.string.feature_kpis_spending_free
    SpendingKpi.MostPaid -> Res.string.feature_kpis_spending_most_paid
    SpendingKpi.LeastPaid -> Res.string.feature_kpis_spending_least_paid
    SpendingKpi.BestBargain -> Res.string.feature_kpis_spending_bargain
    SpendingKpi.ToReview -> Res.string.feature_kpis_spending_review
    SpendingKpi.NoPrice -> Res.string.feature_kpis_spending_no_price
    SpendingKpi.Shops -> Res.string.feature_kpis_spending_shops
    SpendingKpi.SpentThisYear -> Res.string.feature_kpis_spending_this_year
    SpendingKpi.SpentThisMonth -> Res.string.feature_kpis_spending_this_month
}

private fun OverviewKpi.label() = when (this) {
    OverviewKpi.Records -> Res.string.feature_kpis_overview_records
    OverviewKpi.Artists -> Res.string.feature_kpis_overview_artists
    OverviewKpi.TotalMusic -> Res.string.feature_kpis_overview_total_music
    OverviewKpi.AverageDuration -> Res.string.feature_kpis_overview_average_duration
    OverviewKpi.Labels -> Res.string.feature_kpis_overview_labels
    OverviewKpi.Tracks -> Res.string.feature_kpis_overview_tracks
    OverviewKpi.AverageAge -> Res.string.feature_kpis_overview_average_age
    OverviewKpi.Longest -> Res.string.feature_kpis_overview_longest
    OverviewKpi.Shortest -> Res.string.feature_kpis_overview_shortest
    OverviewKpi.Oldest -> Res.string.feature_kpis_overview_oldest
    OverviewKpi.Newest -> Res.string.feature_kpis_overview_newest
    OverviewKpi.NeverListened -> Res.string.feature_kpis_overview_never
    OverviewKpi.DaysToFinish -> Res.string.feature_kpis_overview_finish
    OverviewKpi.AverageValue -> Res.string.feature_kpis_overview_average_value
    OverviewKpi.Genres -> Res.string.feature_kpis_overview_genres
    OverviewKpi.Countries -> Res.string.feature_kpis_overview_countries
    OverviewKpi.TopDecade -> Res.string.feature_kpis_overview_top_decade
    OverviewKpi.TopArtist -> Res.string.feature_kpis_overview_top_artist
    OverviewKpi.AddedThisYear -> Res.string.feature_kpis_overview_added_year
    OverviewKpi.Weight -> Res.string.feature_kpis_overview_weight
}

private fun ListeningKpi.label() = when (this) {
    ListeningKpi.Listens -> Res.string.feature_kpis_listening_listens
    ListeningKpi.Hours -> Res.string.feature_kpis_listening_hours
    ListeningKpi.DistinctRecords -> Res.string.feature_kpis_listening_records
    ListeningKpi.Streak -> Res.string.feature_kpis_listening_streak
    ListeningKpi.AveragePerDay -> Res.string.feature_kpis_listening_pace
    ListeningKpi.TopRecord -> Res.string.feature_kpis_listening_top_record
    ListeningKpi.TopArtist -> Res.string.feature_kpis_listening_top_artist
    ListeningKpi.TopDecade -> Res.string.feature_kpis_listening_top_decade
    ListeningKpi.NeverListened -> Res.string.feature_kpis_listening_never
    ListeningKpi.BestStreak -> Res.string.feature_kpis_listening_best_streak
    ListeningKpi.ListensToday -> Res.string.feature_kpis_listening_today
    ListeningKpi.ListensThisWeek -> Res.string.feature_kpis_listening_week
}

private fun ArtistKpi.label() = when (this) {
    ArtistKpi.Records -> Res.string.feature_kpis_artist_records
    ArtistKpi.Listens -> Res.string.feature_kpis_artist_listens
    ArtistKpi.Hours -> Res.string.feature_kpis_artist_hours
    ArtistKpi.CollectionShare -> Res.string.feature_kpis_artist_share
    ArtistKpi.LastListen -> Res.string.feature_kpis_artist_last
    ArtistKpi.FirstListen -> Res.string.feature_kpis_artist_first
    ArtistKpi.TopRecord -> Res.string.feature_kpis_artist_top_record
    ArtistKpi.DiscogsValue -> Res.string.feature_kpis_artist_value
    ArtistKpi.Spent -> Res.string.feature_kpis_artist_spent
    ArtistKpi.OldestYear -> Res.string.feature_kpis_artist_oldest
    ArtistKpi.NewestYear -> Res.string.feature_kpis_artist_newest
    ArtistKpi.CreditListens -> Res.string.feature_kpis_artist_credit_listens
}
