package com.ilsecondodasinistra.discography.feature.paths

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.model.CreditedPeople
import com.ilsecondodasinistra.discography.core.model.Mood
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.ui.icon
import com.ilsecondodasinistra.discography.core.ui.label
import com.ilsecondodasinistra.discography.core.model.PathFilter
import com.ilsecondodasinistra.discography.core.model.PathReason
import com.ilsecondodasinistra.discography.core.model.PathScope
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.format
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.rememberPlayAction
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PathScreen(viewModel: PathViewModel, onBack: () -> Unit, onRecordClick: (String) -> Unit, showFilters: Boolean = false) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var playing by remember { mutableIntStateOf(-1) }
    val play = rememberPlayAction { if (playing >= 0) viewModel.played(playing) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp)
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp),
        ) {
            Text(stringResource(Res.string.feature_paths_title), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                stringResource(Res.string.feature_paths_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            if (state.loading) {
                Row(Modifier.fillMaxWidth().padding(32.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(stringResource(Res.string.feature_paths_loading), Modifier.padding(start = 12.dp))
                }
            } else {
                val activeFilters = state.filter.nationalities.size + state.filter.genres.size +
                    (if (state.filter.scope != PathScope.Any) 1 else 0) + (if (state.filter.notListenedDays != null) 1 else 0) + state.filter.moods.size +
                    (if (state.filter.orbit < PathFilter.ORBIT_FULL) 1 else 0)
                var editing by rememberSaveable { mutableStateOf(showFilters) }
                ChipRow {
                    FilterChip(
                        selected = editing || activeFilters > 0,
                        onClick = { editing = !editing },
                        label = {
                            Text(if (activeFilters > 0) stringResource(Res.string.feature_paths_filter_count, activeFilters) else stringResource(Res.string.feature_paths_filter))
                        },
                        leadingIcon = { Icon(Icons.Rounded.Tune, null, Modifier.size(18.dp)) },
                    )
                }
                if (!state.saved) {
                    ChipRow {
                        FilterChip(!state.branching, { viewModel.setBranching(false) }, { Text(stringResource(Res.string.feature_paths_mode_path)) })
                        FilterChip(state.branching, { viewModel.setBranching(true) }, { Text(stringResource(Res.string.feature_paths_mode_branching)) })
                    }
                }
                AnimatedVisibility(editing) { Column { Criteria(state, viewModel) } }
                if (state.empty) {
                    Text(stringResource(Res.string.feature_paths_empty), Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (state.stops.isNotEmpty()) {
                    PathHeader(state.stops, state.playedUpTo, state.branching)
                    val playingRelease = LocalNowPlaying.current.nowPlaying?.releaseId
                    PathTimeline(
                        state,
                        playingRelease,
                        PathActions(
                            open = { onRecordClick(it.key) },
                            play = { index, record -> playing = index; play(record.key) },
                            change = viewModel::change,
                            choose = viewModel::choose,
                            reroll = viewModel::reroll,
                        ),
                    )
                }
                if (state.noAlternative) {
                    Text(
                        stringResource(Res.string.feature_paths_no_alternative),
                        Modifier.padding(horizontal = 20.dp, vertical = 8.dp).clickable { viewModel.clearNotice() },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (state.stops.isNotEmpty() && !state.branching) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = viewModel::extend) { Text(stringResource(Res.string.feature_paths_more)) }
                        if (!state.saved) Button(onClick = viewModel::start) { Text(stringResource(Res.string.feature_paths_start)) }
                    }
                }
            }
        }
        IconButton(
            onClick = onBack,
            modifier = Modifier.padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp, start = 8.dp),
        ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_paths_back)) }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp))
}

@Composable
private fun Criteria(state: PathUiState, vm: PathViewModel) {
    val filter = state.filter
    RadarCard(state.radar, state.orbitPreview, state.radarRecords, vm::previewOrbit, vm::setOrbit)
    Label(stringResource(Res.string.feature_paths_links))
    ChipRow {
        listOf(
            PathScope.Any to Res.string.feature_paths_scope_any,
            PathScope.People to Res.string.feature_paths_scope_people,
            PathScope.Musicians to Res.string.feature_paths_scope_musicians,
        ).forEach { (scope, label) ->
            FilterChip(filter.scope == scope, { vm.setScope(scope) }, { Text(stringResource(label)) })
        }
    }
    Label(stringResource(Res.string.feature_paths_records))
    ChipRow {
        FilterChip(Nationality.Italian in filter.nationalities, { vm.toggleNationality(Nationality.Italian) }, { Text(stringResource(Res.string.feature_paths_italian)) })
        FilterChip(Nationality.Foreign in filter.nationalities, { vm.toggleNationality(Nationality.Foreign) }, { Text(stringResource(Res.string.feature_paths_foreign)) })
    }
    Label(stringResource(Res.string.feature_paths_mood))
    ChipRow {
        Mood.entries.forEach { mood ->
            FilterChip(mood in filter.moods, { vm.toggleMood(mood) }, { Text(mood.label()) }, leadingIcon = { Icon(mood.icon, null, Modifier.size(18.dp)) })
        }
    }
    Label(stringResource(Res.string.feature_paths_genres))
    ChipRow {
        // The chosen ones first, then the most frequent.
        (filter.genres.toList() + state.genres.filter { it !in filter.genres }.take(14)).forEach { genre ->
            FilterChip(genre in filter.genres, { vm.toggleGenre(genre) }, { Text(genre) })
        }
    }
    Label(stringResource(Res.string.feature_paths_recent))
    ChipRow {
        FilterChip(filter.notListenedDays == null, { vm.setRecent(null) }, { Text(stringResource(Res.string.feature_paths_recent_off)) })
        listOf(7, 30, 90).forEach { days ->
            FilterChip(filter.notListenedDays == days, { vm.setRecent(days) }, { Text(stringResource(Res.string.feature_paths_recent_days, days)) })
        }
        FilterChip(filter.notListenedDays == 0, { vm.setRecent(0) }, { Text(stringResource(Res.string.feature_paths_recent_never)) })
    }
    if (state.playedUpTo < 0 && state.stops.isNotEmpty()) {
        TextButton(onClick = vm::newStart, Modifier.padding(start = 12.dp, top = 8.dp)) {
            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
            Text(stringResource(Res.string.feature_paths_other_start), Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/** What a jump says, in words. */
@Composable
internal fun reasonText(reason: PathReason, fromTitle: String? = null, toTitle: String? = null): String = when (reason) {
    is PathReason.Person -> {
        val main = stringResource(Res.string.feature_paths_main_artist)
        fun roles(list: List<String>): String {
            val all = list.map { CreditedPeople.baseRole(it).ifEmpty { main } }.distinct()
            return all.take(3).joinToString(", ") + if (all.size > 3) "…" else ""
        }
        if (fromTitle != null && toTitle != null) {
            if (reason.fromRoles == reason.toRoles) stringResource(Res.string.feature_paths_reason_person_same_named, reason.name, roles(reason.fromRoles), fromTitle, toTitle)
            else stringResource(Res.string.feature_paths_reason_person_named, reason.name, roles(reason.fromRoles), roles(reason.toRoles), fromTitle, toTitle)
        } else if (reason.fromRoles == reason.toRoles) stringResource(Res.string.feature_paths_reason_person_same, reason.name, roles(reason.fromRoles))
        else stringResource(Res.string.feature_paths_reason_person, reason.name, roles(reason.fromRoles), roles(reason.toRoles))
    }
    is PathReason.SameDate -> {
        val date = PartialDate.parse(reason.date)?.format() ?: reason.date
        when (reason.date.length) {
            10 -> stringResource(Res.string.feature_paths_reason_day, date)
            7 -> stringResource(Res.string.feature_paths_reason_month, date)
            else -> stringResource(Res.string.feature_paths_reason_year, date)
        }
    }
    is PathReason.SameSong ->
        if (reason.fromTitle.equals(reason.toTitle, ignoreCase = true)) stringResource(Res.string.feature_paths_reason_song_same, reason.fromTitle)
        else stringResource(Res.string.feature_paths_reason_song, reason.fromTitle, reason.toTitle)
    is PathReason.SameWriter -> stringResource(Res.string.feature_paths_reason_writer, reason.name, reason.fromSong, reason.toSong)
}

/** The reason in a few words, for a one-line preview; [reasonText] says all of it. */
@Composable
internal fun reasonShort(reason: PathReason): String = when (reason) {
    is PathReason.Person -> stringResource(Res.string.feature_paths_short_person, reason.name)
    is PathReason.SameWriter -> stringResource(Res.string.feature_paths_short_writer, reason.name)
    else -> reasonText(reason)
}
