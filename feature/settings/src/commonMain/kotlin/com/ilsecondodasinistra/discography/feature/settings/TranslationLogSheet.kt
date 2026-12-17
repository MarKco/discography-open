package com.ilsecondodasinistra.discography.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.data.songtexts.TranslationLog
import com.ilsecondodasinistra.discography.core.data.songtexts.TranslationLogEntry
import com.ilsecondodasinistra.discography.core.data.songtexts.TranslationLogKind
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_clear
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_share
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_translation_log
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_translation_log_empty
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_translation_log_hint
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_translation_log_share_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)
private val hourFormat = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ITALIAN)

/** The recent search for translations of the added records, newest first, grouped by day: what went in, what did not fit and which source could not answer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TranslationLogSheet(entries: List<TranslationLogEntry>, onClear: () -> Unit, onShare: (title: String, text: String) -> Unit, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val zone = ZoneId.systemDefault()
    val days = entries.groupBy { Instant.ofEpochMilli(it.at).atZone(zone).toLocalDate() }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding()) {
            Row(Modifier.padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.feature_settings_translation_log), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (entries.isNotEmpty()) {
                    TextButton(onClick = { scope.launch { onShare(getString(Res.string.feature_settings_translation_log_share_title), translationLogAsText(entries)) } }) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.feature_settings_lastfm_log_share))
                    }
                    TextButton(onClick = onClear) { Text(stringResource(Res.string.feature_settings_lastfm_log_clear)) }
                }
            }
            Text(
                stringResource(Res.string.feature_settings_translation_log_hint, TranslationLog.LIMIT, TranslationLog.DAYS),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
            if (entries.isEmpty()) {
                Text(
                    stringResource(Res.string.feature_settings_translation_log_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
            LazyColumn {
                days.forEach { (date, list) ->
                    item(key = "d$date") {
                        Text(
                            date.format(dayFormat).replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 4.dp),
                        )
                    }
                    itemsIndexed(list, key = { i, e -> "$date-$i-${e.at}-${e.source}-${e.track}" }) { _, e -> LogRow(e, zone) }
                }
            }
        }
    }
}

@Composable
private fun LogRow(entry: TranslationLogEntry, zone: ZoneId) {
    val color = when (entry.kind) {
        TranslationLogKind.Failed -> MaterialTheme.colorScheme.error
        TranslationLogKind.Placed -> Color(0xFF2E7D32)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(
            when (entry.kind) {
                TranslationLogKind.Failed -> Icons.Rounded.Error
                TranslationLogKind.Placed -> Icons.Rounded.CheckCircle
                TranslationLogKind.Rejected -> Icons.Rounded.RemoveCircle
                TranslationLogKind.Summary -> Icons.Rounded.Info
            },
            contentDescription = null,
            tint = color,
        )
        Column(Modifier.weight(1f)) {
            val time = hourFormat.format(Instant.ofEpochMilli(entry.at).atZone(zone))
            val where = listOf(entry.source, entry.track).filter { it.isNotBlank() }.joinToString(" · ")
            Text("$time · ${entry.record}", style = MaterialTheme.typography.bodyLarge)
            if (where.isNotEmpty()) Text(where, style = MaterialTheme.typography.bodyMedium)
            if (entry.detail.isNotBlank()) Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = color)
        }
    }
}

/** The whole log as plain text for a bug report: one line per event, newest first. */
internal fun translationLogAsText(entries: List<TranslationLogEntry>, zone: ZoneId = ZoneId.systemDefault()): String {
    val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    return entries.joinToString("\n") { e ->
        listOf(stamp.format(Instant.ofEpochMilli(e.at).atZone(zone)), e.kind.name, e.record, e.source, e.track, e.detail)
            .filter { it.isNotBlank() }.joinToString(" | ")
    }
}
