package com.ilsecondodasinistra.discography.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Share
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_share
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_share_title
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmManager
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmLogEntry
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_clear
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_counts
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_empty
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_hint
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_attempt
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_kind_auto
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_kind_first
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_kind_manual
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_skip_before_first
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_skip_no_user
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_skip_running
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_cancelled
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_problem_busy
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_problem_network
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_problem_nokey
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_problem_nouser
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.jetbrains.compose.resources.stringResource

private val day = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)
private val hour = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ITALIAN)

/** The last days of Last.fm updates, newest first, grouped by day: what ran, how long it took, what it brought and why a run failed or was skipped. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LastfmLogSheet(entries: List<LastfmLogEntry>, onClear: () -> Unit, onShare: (title: String, text: String) -> Unit, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val zone = ZoneId.systemDefault()
    val days = entries.groupBy { Instant.ofEpochMilli(it.at).atZone(zone).toLocalDate() }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding()) {
            Row(Modifier.padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.feature_settings_lastfm_log), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (entries.isNotEmpty()) {
                    TextButton(onClick = { scope.launch { onShare(getString(Res.string.feature_settings_lastfm_log_share_title), logAsText(entries)) } }) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.feature_settings_lastfm_log_share))
                    }
                    TextButton(onClick = onClear) { Text(stringResource(Res.string.feature_settings_lastfm_log_clear)) }
                }
            }
            Text(
                stringResource(Res.string.feature_settings_lastfm_log_hint, LastfmManager.LOG_DAYS.toInt()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
            if (entries.isEmpty()) {
                Text(
                    stringResource(Res.string.feature_settings_lastfm_log_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
            LazyColumn {
                days.forEach { (date, list) ->
                    item(key = "d$date") {
                        Text(
                            dayLabel(date),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 4.dp),
                        )
                    }
                    items(list, key = { it.id }) { LogRow(it, zone) }
                }
            }
        }
    }
}

@Composable
private fun dayLabel(date: LocalDate): String = date.format(day).replaceFirstChar { it.uppercase() }

@Composable
private fun LogRow(entry: LastfmLogEntry, zone: ZoneId) {
    val failed = entry.result == LastfmManager.LOG_FAILED
    val skipped = entry.result == LastfmManager.LOG_SKIPPED
    val color = when {
        failed -> MaterialTheme.colorScheme.error
        skipped -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> Color(0xFF2E7D32)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(
            when {
                failed -> Icons.Rounded.Error
                skipped -> Icons.Rounded.SkipNext
                else -> Icons.Rounded.CheckCircle
            },
            contentDescription = null,
            tint = color,
        )
        Column(Modifier.weight(1f)) {
            val kind = stringResource(
                when (entry.kind) {
                    LastfmManager.LOG_FIRST -> Res.string.feature_settings_lastfm_log_kind_first
                    LastfmManager.LOG_MANUAL -> Res.string.feature_settings_lastfm_log_kind_manual
                    else -> Res.string.feature_settings_lastfm_log_kind_auto
                },
            )
            val time = hour.format(Instant.ofEpochMilli(entry.at).atZone(zone))
            val attempt = if (entry.attempt > 0) " · " + stringResource(Res.string.feature_settings_lastfm_log_attempt, entry.attempt + 1) else ""
            Text("$time · $kind$attempt", style = MaterialTheme.typography.bodyLarge)
            val reason = reasonOf(entry)
            val summary = when {
                reason != null -> reason
                failed || skipped -> null
                else -> stringResource(Res.string.feature_settings_lastfm_log_counts, entry.added, entry.learned, seconds(entry.durationMs))
            }
            if (summary != null) Text(summary, style = MaterialTheme.typography.bodyMedium, color = color)
            // The raw text of the exception, for a failure: what to look at when something is wrong.
            val raw = if (failed) entry.detail?.substringAfter('|', "")?.takeIf { it.isNotBlank() } else null
            if (raw != null) Text(raw, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The whole log as plain text for a bug report: one block per run, newest first, with the full text of failures (HTTP status, request without the key, start of the answer). */
internal fun logAsText(entries: List<LastfmLogEntry>, zone: ZoneId = ZoneId.systemDefault()): String {
    val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    return entries.joinToString("\n\n") { e ->
        buildString {
            append(stamp.format(Instant.ofEpochMilli(e.at).atZone(zone))).append(" | ").append(e.kind).append(" | ").append(e.result)
            if (e.attempt > 0) append(" | attempt ").append(e.attempt + 1)
            append(" | ").append(e.durationMs).append(" ms")
            if (e.result == LastfmManager.LOG_DONE) append(" | new plays ").append(e.added).append(" | albums measured ").append(e.learned)
            e.detail?.let { append('\n').append(it.replace("|", ": ")) }
        }
    }
}

private fun seconds(ms: Long): String = if (ms < 1000) "${ms} ms" else "${ms / 1000} s"

/** The sentence for a skip or a failure; null for a run that went well. */
@Composable
private fun reasonOf(entry: LastfmLogEntry): String? {
    val code = entry.detail?.substringBefore('|') ?: return null
    return stringResource(
        when (code) {
            LastfmManager.SKIP_NO_USER -> Res.string.feature_settings_lastfm_log_skip_no_user
            LastfmManager.SKIP_RUNNING -> Res.string.feature_settings_lastfm_log_skip_running
            LastfmManager.SKIP_BEFORE_FIRST -> Res.string.feature_settings_lastfm_log_skip_before_first
            LastfmManager.CANCELLED -> Res.string.feature_settings_lastfm_log_cancelled
            "NoKey" -> Res.string.feature_settings_lastfm_problem_nokey
            "NoUser" -> Res.string.feature_settings_lastfm_problem_nouser
            "Network" -> Res.string.feature_settings_lastfm_problem_network
            "Busy" -> Res.string.feature_settings_lastfm_problem_busy
            else -> return code
        },
    )
}
