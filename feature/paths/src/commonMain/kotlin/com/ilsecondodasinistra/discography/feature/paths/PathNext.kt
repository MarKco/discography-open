package com.ilsecondodasinistra.discography.feature.paths

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_next_sheet_after
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_next_sheet_why
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.paths.PathRepository
import com.ilsecondodasinistra.discography.core.data.paths.PathService
import com.ilsecondodasinistra.discography.core.model.PathReason
import com.ilsecondodasinistra.discography.core.model.PathScope
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.rememberPlayAction
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_next_dismiss
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_next_open
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_next_title
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.feature_paths_play
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The stop to propose after the one just heard. */
data class NextProposal(
    val createdAt: Long,
    val index: Int,
    val record: RecordSummary,
    val reason: PathReason?,
    val previousTitle: String? = null,
    internal val previous: Long? = null,
    internal val scope: PathScope = PathScope.Any,
)

/** Watches the path in progress and says which stop comes next. */
class PathNextViewModel(
    private val repository: PathRepository,
    collection: CollectionRepository,
    private val service: PathService,
) : ViewModel() {
    private val base: Flow<NextProposal?> = combine(repository.observeActive(), collection.observeSummaries()) { path, summaries ->
        if (path == null || path.playedUpTo < 0) return@combine null
        // A path left alone for half a day is not "in progress" any more.
        if (System.currentTimeMillis() - path.updatedAt > STALE_MS) return@combine null
        val index = path.playedUpTo + 1
        val byRelease = summaries.groupBy { it.releaseId }.mapValues { it.value.first() }
        val record = path.releaseIds.getOrNull(index)?.let { byRelease[it] } ?: return@combine null
        val previous = path.releaseIds.getOrNull(index - 1)
        NextProposal(path.createdAt, index, record, null, byRelease[previous]?.title, previous, path.filter.scope)
    }

    /** The bar shows at once; the reason follows when the links are ready (the first time that takes a few seconds). */
    val proposal: StateFlow<NextProposal?> = base.flatMapLatest { next ->
        flow {
            emit(next)
            val from = next?.previous ?: return@flow
            emit(next.copy(reason = service.engine().explain(from, next.record.releaseId, next.scope).maxByOrNull { it.weight }))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun played(proposal: NextProposal) {
        viewModelScope.launch { repository.markPlayed(proposal.createdAt, proposal.index, System.currentTimeMillis()) }
    }

    private companion object {
        const val STALE_MS = 12L * 60 * 60 * 1000
    }
}

/**
 * "Prossimo nel percorso": when nothing is on the turntable and a path in progress has a stop after the last one played, a bar offers it
 * with its reason. It never puts anything on by itself. [visible] = false hides it (the path's own page).
 */
@Composable
fun PathNextHost(visible: Boolean, onOpen: (resume: Long) -> Unit, viewModel: PathNextViewModel = org.koin.compose.viewmodel.koinViewModel()) {
    val proposal by viewModel.proposal.collectAsStateWithLifecycle()
    val playing = LocalNowPlaying.current.nowPlaying
    var dismissed by rememberSaveable { mutableStateOf("") }
    val next = proposal ?: return
    val id = "${next.createdAt}:${next.index}"
    if (!visible || playing != null || dismissed == id) return
    val play = rememberPlayAction { viewModel.played(next) }
    var open by rememberSaveable(id) { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 96.dp, start = 16.dp, end = 16.dp).widthIn(max = 480.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shadowElevation = 6.dp,
            onClick = { open = true },
        ) {
            Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                CatalogImage(next.record.cover?.thumbPath, null, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)))
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.feature_paths_next_title), style = MaterialTheme.typography.labelSmall)
                    Text(next.record.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    next.reason?.let { Text(reasonShort(it), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                Button(onClick = { play(next.record.key) }) { Text(stringResource(Res.string.feature_paths_play)) }
                IconButton(onClick = { dismissed = id }) { Icon(Icons.Rounded.Close, stringResource(Res.string.feature_paths_next_dismiss)) }
            }
        }
    }
    if (open) NextSheet(next, onClose = { open = false }, onPlay = { open = false; play(next.record.key) }, onOpenPath = { open = false; onOpen(next.createdAt) })
}

/** The whole story of the next stop, with room to read it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NextSheet(next: NextProposal, onClose: () -> Unit, onPlay: () -> Unit, onOpenPath: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CatalogImage(next.record.cover?.thumbPath, null, Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)))
                Spacer(Modifier.size(16.dp))
                Column {
                    Text(stringResource(Res.string.feature_paths_next_title), style = MaterialTheme.typography.labelMedium)
                    Text(next.record.title, style = MaterialTheme.typography.titleMedium)
                    Text(next.record.artist, style = MaterialTheme.typography.bodyMedium)
                }
            }
            next.previousTitle?.let {
                Text(stringResource(Res.string.feature_paths_next_sheet_after), style = MaterialTheme.typography.labelMedium)
                Text("«$it»", style = MaterialTheme.typography.bodyLarge)
            }
            next.reason?.let {
                Text(stringResource(Res.string.feature_paths_next_sheet_why), style = MaterialTheme.typography.labelMedium)
                Text(reasonText(it, next.previousTitle, next.record.title), style = MaterialTheme.typography.bodyLarge)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPlay) { Text(stringResource(Res.string.feature_paths_play)) }
                TextButton(onClick = onOpenPath) { Text(stringResource(Res.string.feature_paths_next_open)) }
            }
        }
    }
}
