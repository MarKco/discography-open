package com.ilsecondodasinistra.discography.feature.listeningstats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.data.recognition.RecognitionEntry
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Timer
import com.ilsecondodasinistra.discography.core.data.recognition.RecognitionResult
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_rate_limited
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_unreachable
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_cancel
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_clear
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_clear_text
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_empty
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_missing_only
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_not_in_collection
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_not_recognized
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_played
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_remove
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognition_title
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.jetbrains.compose.resources.stringResource

private val WHEN = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ITALIAN)

/** Every "Riconosci il disco" of this device: what Shazam heard and what was put on, with the songs that are not in the collection easy to pick out. */
@Composable
fun RecognitionHistoryScreen(viewModel: RecognitionHistoryViewModel, onBack: () -> Unit, onRecordClick: (String) -> Unit) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    var missingOnly by rememberSaveable { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val shown = entries.orEmpty().filter { !missingOnly || it.result == RecognitionResult.NotInCollection }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null) }
            Text(stringResource(Res.string.feature_listeningstats_recognition_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (!entries.isNullOrEmpty()) {
                IconButton(onClick = { confirmClear = true }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(Res.string.feature_listeningstats_recognition_clear))
                }
            }
        }
        FilterChip(
            selected = missingOnly,
            onClick = { missingOnly = !missingOnly },
            label = { Text(stringResource(Res.string.feature_listeningstats_recognition_missing_only)) },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        if (entries?.isEmpty() == true) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(Res.string.feature_listeningstats_recognition_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().navigationBarsPadding(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(shown, key = { it.at }) { entry ->
                    EntryRow(entry, onOpen = { entry.recordKey?.let(onRecordClick) }, onRemove = { viewModel.remove(entry) })
                }
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(Res.string.feature_listeningstats_recognition_clear)) },
            text = { Text(stringResource(Res.string.feature_listeningstats_recognition_clear_text)) },
            confirmButton = { TextButton(onClick = { viewModel.clear(); confirmClear = false }) { Text(stringResource(Res.string.feature_listeningstats_recognition_clear)) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(Res.string.feature_listeningstats_recognition_cancel)) } },
        )
    }
}

@Composable
private fun EntryRow(entry: RecognitionEntry, onOpen: () -> Unit, onRemove: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val (icon, tint) = when (entry.result) {
        RecognitionResult.Played -> Icons.Rounded.CheckCircle to colors.primary
        RecognitionResult.NotInCollection -> Icons.Rounded.LibraryMusic to colors.tertiary
        RecognitionResult.NotRecognized -> Icons.Rounded.SearchOff to colors.onSurfaceVariant
        RecognitionResult.RateLimited -> Icons.Rounded.Timer to colors.error
        RecognitionResult.Unreachable -> Icons.Rounded.CloudOff to colors.error
    }
    val title = entry.title.ifBlank {
        stringResource(
            when (entry.result) {
                RecognitionResult.RateLimited -> Res.string.feature_listeningstats_recognition_rate_limited
                RecognitionResult.Unreachable -> Res.string.feature_listeningstats_recognition_unreachable
                else -> Res.string.feature_listeningstats_recognition_not_recognized
            },
        )
    }
    val clickable = entry.recordKey != null
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (entry.result == RecognitionResult.NotInCollection) colors.tertiaryContainer.copy(alpha = 0.45f) else colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().let { if (clickable) it.clickable(onClick = onOpen) else it },
    ) {
        Row(Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val line = listOfNotNull(entry.artist.takeIf { it.isNotBlank() }, entry.album?.takeIf { it.isNotBlank() }).joinToString(" · ")
                if (line.isNotEmpty()) Text(line, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val outcome = when (entry.result) {
                    RecognitionResult.Played -> stringResource(Res.string.feature_listeningstats_recognition_played, entry.recordTitle.orEmpty())
                    RecognitionResult.NotInCollection -> stringResource(Res.string.feature_listeningstats_recognition_not_in_collection)
                    RecognitionResult.NotRecognized, RecognitionResult.RateLimited, RecognitionResult.Unreachable -> entry.detail?.takeIf { it.isNotBlank() }
                }
                val whenText = WHEN.format(Instant.ofEpochMilli(entry.at).atZone(ZoneId.systemDefault()))
                Text(listOfNotNull(outcome, whenText).joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.feature_listeningstats_recognition_remove), modifier = Modifier.size(18.dp))
            }
        }
    }
}
