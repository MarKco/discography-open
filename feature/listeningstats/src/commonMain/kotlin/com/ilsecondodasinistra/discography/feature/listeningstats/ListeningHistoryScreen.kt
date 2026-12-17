package com.ilsecondodasinistra.discography.feature.listeningstats

import org.jetbrains.compose.resources.StringResource
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_weight_half
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_weight_full
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_weight_all
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_period_week
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_period_today
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_period_all
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_period_30
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_period_12
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_history_title
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_history_search
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_history_rows
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_history_none
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_history_count_one
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_history_count_many
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_history_clear
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_empty
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_day_yesterday
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_day_today
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_back
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_undo
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listen_deleted
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res as CoreUiRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.model.HistoryDay
import com.ilsecondodasinistra.discography.core.model.HistoryEntry
import com.ilsecondodasinistra.discography.core.model.HistoryPeriod
import com.ilsecondodasinistra.discography.core.model.HistoryWeight
import com.ilsecondodasinistra.discography.core.model.Listen
import com.ilsecondodasinistra.discography.core.ui.ListenEditSheet
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.StatusBarScrim
import com.ilsecondodasinistra.discography.core.ui.listenCountText
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private val dayHeader = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)
private val dayHeaderYear = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN)

/** "Cronologia ascolti": every listen, newest first, by day; search, period and weight chips; swipe = delete (with undo), long press = edit. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListeningHistoryScreen(
    viewModel: ListeningHistoryViewModel,
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ui = LocalNowPlaying.current
    val actions = ui.actions
    val zone = ZoneId.systemDefault()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(CoreUiRes.string.core_ui_listen_deleted)
    val undoLabel = stringResource(CoreUiRes.string.core_ui_undo)
    var editing by remember { mutableStateOf<Listen?>(null) }
    val delete = { listen: Listen ->
        actions.delete(listen)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(deletedMessage, undoLabel, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) actions.restore(listen)
        }
        Unit
    }
    // The record on the turntable shows up while the filters would let a listen of right now through.
    val playing = ui.nowPlaying?.takeIf {
        state.query.isEmpty() && state.weight == HistoryWeight.All && state.period.contains(state.today, state.today)
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(top = 64.dp)) {
            Text(
                stringResource(Res.string.feature_listeningstats_history_title),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            var text by rememberSaveable { mutableStateOf(viewModel.savedQuery) }
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    viewModel.setQuery(it)
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp),
                singleLine = true,
                placeholder = { Text(stringResource(Res.string.feature_listeningstats_history_search)) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (text.isNotEmpty()) {
                        IconButton(onClick = { text = ""; viewModel.setQuery("") }) {
                            Icon(Icons.Rounded.Close, stringResource(Res.string.feature_listeningstats_history_clear))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = MaterialTheme.shapes.extraLarge,
            )
            PeriodChips(state, viewModel::setPeriod)
            WeightChips(state.weight, viewModel::setWeight)
            if (!state.loading && state.total > 0) {
                val rows = pluralStringResource(Res.plurals.feature_listeningstats_history_rows, state.shown, state.shown)
                Text(
                    // A half listen counts 0.5: say what the rows are worth when it isn't the same number.
                    if (state.shownWeight == state.shown.toFloat()) rows
                    else stringResource(
                        if (state.shownWeight <= 1f) Res.string.feature_listeningstats_history_count_one else Res.string.feature_listeningstats_history_count_many,
                        rows,
                        listenCountText(state.shownWeight),
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }
            when {
                state.loading -> Unit
                state.total == 0 && playing == null -> Message(Res.string.feature_listeningstats_empty)
                state.days.isEmpty() && playing == null -> Message(Res.string.feature_listeningstats_history_none)
                else -> LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp),
                ) {
                    if (playing != null) {
                        item(key = "playing") { PlayingRow(playing, Modifier.padding(horizontal = 16.dp)) { onRecordClick(playing.instanceKey) } }
                    }
                    state.days.forEach { day ->
                        item(key = "day-${day.date}") { DayHeader(day, state.today) }
                        items(day.entries, key = { it.listen.id }) { entry ->
                            SwipeRow(entry, zone, onRecordClick, onEdit = { editing = it }, onDelete = delete)
                        }
                    }
                }
            }
        }
        StatusBarScrim()
        FilledTonalIconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(12.dp).size(44.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_listeningstats_back))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    editing?.let { listen ->
        ListenEditSheet(
            listen = listen,
            onDismiss = { editing = null },
            onSave = { actions.update(it); editing = null },
            onDelete = { delete(listen); editing = null },
        )
    }
}

@Composable
private fun Message(text: StringResource) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(20.dp),
    )
}

@Composable
private fun PeriodChips(state: HistoryUiState, onSelected: (HistoryPeriod) -> Unit) {
    val fixed = listOf(
        HistoryPeriod.All to Res.string.feature_listeningstats_period_all,
        HistoryPeriod.Today to Res.string.feature_listeningstats_period_today,
        HistoryPeriod.Week to Res.string.feature_listeningstats_period_week,
        HistoryPeriod.Last30Days to Res.string.feature_listeningstats_period_30,
        HistoryPeriod.Last12Months to Res.string.feature_listeningstats_period_12,
    )
    val periods = fixed.map { it.first } + state.years.map { HistoryPeriod.Year(it) }
    val listState = rememberLazyListState()
    // When it opens with a period far to the right (a tile of the stats page), the chip of it is brought into view.
    LaunchedEffect(state.loading) { if (!state.loading) listState.scrollToItem(periods.indexOf(state.period).coerceAtLeast(0)) }
    LazyRow(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(periods, key = { it.encode() }) { period ->
            val label = fixed.firstOrNull { it.first == period }?.second?.let { stringResource(it) } ?: (period as HistoryPeriod.Year).year.toString()
            FilterChip(selected = state.period == period, onClick = { onSelected(period) }, label = { Text(label) })
        }
    }
}

@Composable
private fun WeightChips(selected: HistoryWeight, onSelected: (HistoryWeight) -> Unit) {
    val options = listOf(
        HistoryWeight.All to Res.string.feature_listeningstats_weight_all,
        HistoryWeight.Full to Res.string.feature_listeningstats_weight_full,
        HistoryWeight.Half to Res.string.feature_listeningstats_weight_half,
    )
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (weight, label) ->
            FilterChip(selected = selected == weight, onClick = { onSelected(weight) }, label = { Text(stringResource(label)) })
        }
    }
}

@Composable
private fun DayHeader(day: HistoryDay, today: LocalDate) {
    val text = when (day.date) {
        today -> stringResource(Res.string.feature_listeningstats_day_today)
        today.minusDays(1) -> stringResource(Res.string.feature_listeningstats_day_yesterday)
        else -> day.date.format(if (day.date.year == today.year) dayHeader else dayHeaderYear).replaceFirstChar { it.uppercase() }
    }
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 4.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun androidx.compose.foundation.lazy.LazyItemScope.SwipeRow(
    entry: HistoryEntry,
    zone: ZoneId,
    onRecordClick: (String) -> Unit,
    onEdit: (Listen) -> Unit,
    onDelete: (Listen) -> Unit,
) {
    val dismiss = rememberSwipeToDismissBoxState(
        // Never confirm the swipe: the row leaves when the data changes (a confirmed state would come back with the row on "Annulla").
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) onDelete(entry.listen)
            false
        },
    )
    SwipeToDismissBox(
        state = dismiss,
        modifier = Modifier.animateItem(),
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 24.dp),
                contentAlignment = if (dismiss.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Icon(Icons.Rounded.Close, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        },
    ) {
        HistoryRow(
            entry = entry,
            whenText = entry.timeText(zone),
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp),
            onClick = entry.record?.let { record -> { onRecordClick(record.key) } },
            onLongClick = { onEdit(entry.listen) },
        )
    }
}
