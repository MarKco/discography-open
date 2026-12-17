package com.ilsecondodasinistra.discography.feature.separation

import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_to
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_title
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_swap
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_shared_title
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_shared_none
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_search
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_same_release
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_same_person
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_role_line
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_releases
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_path_title
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_only_musicians_summary
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_only_musicians
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_not_connected_body
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_not_connected
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_no_match
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_more
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_main_artist
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_loading
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_hint
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_from
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_degrees
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_clear
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.feature_separation_back
import com.ilsecondodasinistra.discography.feature.separation.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.SeparationHop
import com.ilsecondodasinistra.discography.core.model.SeparationPerson
import com.ilsecondodasinistra.discography.core.model.SeparationResult
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.SectionTitle
import com.ilsecondodasinistra.discography.core.ui.StatusBarScrim

private val AvatarSize = 40.dp
private val HopIndent = 48.dp

@Composable
internal fun SeparationScreen(
    viewModel: SeparationViewModel,
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp)
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp),
        ) {
            Text(stringResource(Res.string.feature_separation_title), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                stringResource(Res.string.feature_separation_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(8.dp))
            PersonField(stringResource(Res.string.feature_separation_from), state.from, state, viewModel::suggest, viewModel::selectFrom)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                IconButton(onClick = viewModel::swap, enabled = state.from != null || state.to != null) {
                    Icon(Icons.Rounded.SwapVert, stringResource(Res.string.feature_separation_swap))
                }
            }
            PersonField(stringResource(Res.string.feature_separation_to), state.to, state, viewModel::suggest, viewModel::selectTo)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.setOnlyMusicians(!state.onlyMusicians) }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.feature_separation_only_musicians), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(Res.string.feature_separation_only_musicians_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = state.onlyMusicians, onCheckedChange = viewModel::setOnlyMusicians)
            }
            when {
                state.loading -> Row(Modifier.fillMaxWidth().padding(32.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    Text(stringResource(Res.string.feature_separation_loading), Modifier.padding(start = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> when (val outcome = state.outcome) {
                    SeparationOutcome.Incomplete -> Unit
                    SeparationOutcome.NotConnected -> NotConnected(state.from?.name.orEmpty(), state.to?.name.orEmpty())
                    is SeparationOutcome.Found -> Found(outcome.result, state.records, onRecordClick, onArtistClick)
                }
            }
        }
        StatusBarScrim()
        FilledTonalIconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(12.dp).size(44.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_separation_back))
        }
    }
}

/** The chosen person, or a search field with its suggestions right below (a popup would fight the keyboard). */
@Composable
private fun PersonField(
    label: String,
    selected: SeparationPerson?,
    state: SeparationUiState,
    suggest: (String) -> List<SeparationPerson>,
    onSelect: (SeparationPerson?) -> Unit,
) {
    var query by rememberSaveable(label) { mutableStateOf("") }
    Column(Modifier.padding(horizontal = 20.dp)) {
        if (selected != null) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(selected.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            pluralStringResource(Res.plurals.feature_separation_releases, selected.releaseCount, selected.releaseCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { query = ""; onSelect(null) }) { Icon(Icons.Rounded.Close, stringResource(Res.string.feature_separation_clear)) }
                }
            }
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(label) },
                placeholder = { Text(stringResource(Res.string.feature_separation_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            // The graph changes with the filter: suggestions are asked again then.
            val matches = remember(query, state.loading, state.onlyMusicians) { suggest(query) }
            if (query.isNotBlank() && !state.loading) {
                if (matches.isEmpty()) {
                    Text(
                        stringResource(Res.string.feature_separation_no_match),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    )
                }
                matches.forEach { person ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { query = ""; onSelect(person) }
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(person.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            pluralStringResource(Res.plurals.feature_separation_releases, person.releaseCount, person.releaseCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotConnected(from: String, to: String) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
        Text(stringResource(Res.string.feature_separation_not_connected), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(Res.string.feature_separation_not_connected_body, from, to),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun Found(
    result: SeparationResult,
    records: Map<Long, RecordSummary>,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
) {
    Column(Modifier.padding(top = 16.dp)) {
        if (result.degrees == 0) {
            Text(
                stringResource(Res.string.feature_separation_same_person),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
        } else {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.Bottom) {
                Text(result.degrees.toString(), style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                    pluralStringResource(Res.plurals.feature_separation_degrees, result.degrees),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 12.dp, bottom = 12.dp),
                )
            }
            if (result.degrees == 1) {
                Text(
                    stringResource(Res.string.feature_separation_same_release),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
            SectionTitle(stringResource(Res.string.feature_separation_path_title))
            PathGraph(result, records, onRecordClick, onArtistClick)
        }
        SectionTitle(stringResource(Res.string.feature_separation_shared_title), top = 32.dp)
        if (result.shared.isEmpty()) {
            Text(
                stringResource(Res.string.feature_separation_shared_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        result.shared.mapNotNull { records[it] }.forEach { RecordRow(it, onRecordClick) }
    }
}

/** The chain as a vertical graph: people are the nodes, the record that links two of them sits on the edge between. */
@Composable
private fun PathGraph(
    result: SeparationResult,
    records: Map<Long, RecordSummary>,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        result.people.forEachIndexed { index, person ->
            PersonNode(person) { onArtistClick(person.id) }
            result.hops.getOrNull(index)?.let { hop ->
                HopEdge(hop, person.name, result.people[index + 1].name, records[hop.releaseId], onRecordClick)
            }
        }
    }
}

@Composable
private fun PersonNode(person: SeparationPerson, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(AvatarSize).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(initials(person.name), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(
            person.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp).weight(1f),
        )
    }
}

@Composable
private fun HopEdge(hop: SeparationHop, from: String, to: String, record: RecordSummary?, onRecordClick: (String) -> Unit) {
    val line = MaterialTheme.colorScheme.outline
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            Modifier
                .width(AvatarSize)
                .fillMaxHeight()
                .drawBehind {
                    val x = size.width / 2
                    drawLine(line, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
                },
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .padding(start = HopIndent - AvatarSize, top = 8.dp, bottom = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = record != null) { record?.let { onRecordClick(it.key) } },
        ) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                if (record != null) {
                    RecordCover(record.cover, null, Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)), thumbnail = true)
                }
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    record?.let {
                        Text(it.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(it.artist, (it.originalYear ?: it.year)?.toString()).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    RoleLine(from, hop.fromRoles)
                    RoleLine(to, hop.toRoles)
                    if (hop.otherReleases > 0) {
                        Text(
                            pluralStringResource(Res.plurals.feature_separation_more, hop.otherReleases, hop.otherReleases),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleLine(name: String, roles: List<String>) {
    val main = stringResource(Res.string.feature_separation_main_artist)
    Text(
        stringResource(Res.string.feature_separation_role_line, name, roles.joinToString(", ") { it.ifEmpty { main } }),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 2.dp),
    )
}

@Composable
private fun RecordRow(record: RecordSummary, onRecordClick: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onRecordClick(record.key) }.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RecordCover(record.cover, null, Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)), thumbnail = true)
        Column(Modifier.padding(start = 12.dp)) {
            Text(record.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(record.artist, (record.originalYear ?: record.year)?.toString()).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** "Aldo Banfi" → "AB"; one word → its first two letters. */
private fun initials(name: String): String {
    val words = name.split(' ').filter { it.isNotBlank() }
    return when {
        words.size >= 2 -> "${words.first().first()}${words.last().first()}"
        else -> name.take(2)
    }.uppercase()
}
