package com.ilsecondodasinistra.discography.feature.paths

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.core.ui.icon
import com.ilsecondodasinistra.discography.core.ui.label
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The "Percorsi" page of Ascolti: start a new path, pick up the one in progress or reopen an older one.
 * [onOpen] gets the time of the saved path to open, or [PathViewModel.NONE] for a new one.
 */
@Composable
fun PathsTab(onOpen: (resume: Long, genre: String) -> Unit, contentPadding: PaddingValues, viewModel: PathsHomeViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val suggestion by viewModel.suggestion.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val moodOptions by viewModel.moodOptions.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(Res.string.feature_paths_clear_title)) },
            text = { Text(stringResource(Res.string.feature_paths_clear_text)) },
            confirmButton = { TextButton(onClick = { confirmClear = false; viewModel.clearHistory() }) { Text(stringResource(Res.string.feature_paths_clear_confirm)) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(Res.string.feature_paths_clear_cancel)) } },
        )
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = contentPadding.calculateBottomPadding() + 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(stringResource(Res.string.feature_paths_tab_title), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 20.dp))
        }
        item(key = "new") {
            Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Route, null, Modifier.size(24.dp))
                        Text(stringResource(Res.string.feature_paths_new), Modifier.padding(start = 12.dp), style = MaterialTheme.typography.titleMedium)
                    }
                    Text(stringResource(Res.string.feature_paths_new_summary), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onOpen(PathViewModel.NONE, "") }) { Text(stringResource(Res.string.feature_paths_new)) }
                        OutlinedButton(onClick = { onOpen(PathViewModel.NEW_BRANCHING, "") }) { Text(stringResource(Res.string.feature_paths_new_branching)) }
                    }
                }
            }
        }
        if (genres.isNotEmpty() || moodOptions.isNotEmpty()) {
            item(key = "inside") {
                Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(Res.string.feature_paths_inside), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(Res.string.feature_paths_inside_summary),
                            Modifier.padding(horizontal = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (moodOptions.isNotEmpty()) {
                            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(moodOptions, key = { it.name }) { mood ->
                                    AssistChip(
                                        onClick = { onOpen(PathViewModel.newWithMood(mood), "") },
                                        label = { Text(mood.label()) },
                                        leadingIcon = { Icon(mood.icon, null, Modifier.size(18.dp)) },
                                    )
                                }
                            }
                        }
                        if (genres.isNotEmpty()) {
                            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(genres, key = { it }) { genre ->
                                    AssistChip(onClick = { onOpen(PathViewModel.NONE, genre) }, label = { Text(genre) })
                                }
                            }
                        }
                    }
                }
            }
        }
        suggestion?.let { mood ->
            item(key = "suggestion") {
                Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(mood.icon, null, Modifier.size(32.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                            Text(stringResource(Res.string.feature_paths_suggest_title, mood.label()), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(Res.string.feature_paths_suggest_summary, mood.label().lowercase()), style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = { onOpen(PathViewModel.newWithMood(mood), "") }) { Text(stringResource(Res.string.feature_paths_suggest_go)) }
                    }
                }
            }
        }
        state.active?.let { active ->
            item(key = "active") {
                Text(stringResource(Res.string.feature_paths_in_progress), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp))
            }
            item(key = "active-row") { PathRow(active, onOpen = { onOpen(active.path.createdAt, "") }, onDelete = null) }
        }
        if (state.history.isNotEmpty()) {
            item(key = "history") {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.feature_paths_history), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(vertical = 4.dp))
                    TextButton(onClick = { confirmClear = true }) { Text(stringResource(Res.string.feature_paths_clear)) }
                }
            }
            items(state.history, key = { it.path.createdAt }) { saved ->
                PathRow(saved, onOpen = { onOpen(saved.path.createdAt, "") }, onDelete = { viewModel.delete(saved.path) })
            }
        }
        if (state.active == null && state.history.isEmpty() && !state.loading) {
            item(key = "nothing") {
                Text(stringResource(Res.string.feature_paths_nothing), Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PathRow(saved: SavedPath, onOpen: () -> Unit, onDelete: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        MiniRoute(saved)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(
                saved.records.take(3).joinToString(" → ") { it.artist },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(Res.string.feature_paths_progress, saved.path.playedUpTo + 1, saved.records.size) +
                    if (saved.path.branching) " · " + stringResource(Res.string.feature_paths_mode_branching) else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        onDelete?.let { IconButton(onClick = it) { Icon(Icons.Rounded.Close, stringResource(Res.string.feature_paths_delete)) } }
    }
}

/** A few covers joined by a line, so a saved path looks like a route and not like a pile of records. */
@Composable
private fun MiniRoute(saved: SavedPath) {
    val shown = saved.records.take(4)
    val line = MaterialTheme.colorScheme.outline
    Row(verticalAlignment = Alignment.CenterVertically) {
        shown.forEachIndexed { i, record ->
            if (i > 0) Box(Modifier.width(8.dp).height(2.dp).background(if (i <= saved.path.playedUpTo) MaterialTheme.colorScheme.primary else line))
            CatalogImage(record.cover?.thumbPath, null, Modifier.size(40.dp).clip(RoundedCornerShape(6.dp)))
        }
        if (saved.records.size > shown.size) {
            Box(Modifier.width(8.dp).height(2.dp).background(line))
            Text("+${saved.records.size - shown.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
