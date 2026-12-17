package com.ilsecondodasinistra.discography.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mood
import com.ilsecondodasinistra.discography.core.data.moods.MoodStatus
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Switch
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_moods
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_section_moods
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_moods_never
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_moods_running
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_moods_done
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_moods_partial
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_moods_problem
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_moods_clear
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_moods_clear_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_enabled
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_enabled_off
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_enabled_on
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmPhase
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmProblem
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmStatus
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_cancel
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_clear
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_clear_action
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_clear_confirm
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_clear_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_downloading
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_downloading_count
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_history
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_learning
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_log_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_never
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_problem_busy
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_problem_network
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_problem_nokey
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_problem_nouser
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_starting
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_user
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_user_hint
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_user_label
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_lastfm_user_none
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_save
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_section_lastfm
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.jetbrains.compose.resources.stringResource

/** What the Last.fm rows show: the user, whether the build can talk to Last.fm, and how the download is going. */
data class LastfmUi(
    val hasKey: Boolean = false,
    val user: String = "",
    val status: LastfmStatus = LastfmStatus(),
    val enabled: Boolean = false,
    val moods: MoodStatus = MoodStatus(),
)

private val count = NumberFormat.getIntegerInstance(Locale.ITALIAN)
private val stamp = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ITALIAN)

/** The listening history of Last.fm: who, what was downloaded and when, and a way to forget it. */
@Composable
internal fun LastfmSection(lastfm: LastfmUi, onSetEnabled: (Boolean) -> Unit, onSetUser: (String) -> Unit, onUpdate: () -> Unit, onClear: () -> Unit, onShowLog: () -> Unit) {
    var editUser by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val status = lastfm.status
    Section(stringResource(Res.string.feature_settings_section_lastfm)) {
        SettingRow(
            icon = Icons.Rounded.Sync,
            title = stringResource(Res.string.feature_settings_lastfm_enabled),
            summary = stringResource(if (lastfm.enabled) Res.string.feature_settings_lastfm_enabled_on else Res.string.feature_settings_lastfm_enabled_off),
            onClick = { onSetEnabled(!lastfm.enabled) },
            trailing = { Switch(checked = lastfm.enabled, onCheckedChange = onSetEnabled) },
        )
        if (lastfm.enabled) SettingRow(
            icon = Icons.Rounded.Headphones,
            title = stringResource(Res.string.feature_settings_lastfm_user),
            summary = lastfm.user.ifBlank { stringResource(Res.string.feature_settings_lastfm_user_none) },
            onClick = { editUser = true },
        )
        if (lastfm.enabled && lastfm.user.isNotBlank()) {
            val progress = status.progress
            SettingRow(
                icon = Icons.Rounded.CloudDownload,
                title = stringResource(Res.string.feature_settings_lastfm_history),
                summary = when {
                    status.phase == LastfmPhase.Learning -> stringResource(Res.string.feature_settings_lastfm_learning)
                    status.running && progress != null && (progress.total ?: 0) > 0 ->
                        stringResource(Res.string.feature_settings_lastfm_downloading, count.format(progress.done), count.format(progress.total ?: 0))
                    status.running && progress != null && progress.done > 0 -> stringResource(Res.string.feature_settings_lastfm_downloading_count, count.format(progress.done))
                    status.running -> stringResource(Res.string.feature_settings_lastfm_starting)
                    status.problem != null -> stringResource(
                        when (status.problem) {
                            LastfmProblem.NoKey -> Res.string.feature_settings_lastfm_problem_nokey
                            LastfmProblem.NoUser -> Res.string.feature_settings_lastfm_problem_nouser
                            LastfmProblem.Network -> Res.string.feature_settings_lastfm_problem_network
                            else -> Res.string.feature_settings_lastfm_problem_busy
                        },
                    )
                    status.plays > 0 -> stringResource(
                        Res.string.feature_settings_lastfm_summary, count.format(status.plays),
                        status.lastRunAt?.let { stamp.format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())) }.orEmpty(),
                    )
                    else -> stringResource(Res.string.feature_settings_lastfm_never)
                },
                onClick = { if (!status.running) onUpdate() },
                enabled = lastfm.hasKey,
            )
            SettingRow(
                icon = Icons.Rounded.History,
                title = stringResource(Res.string.feature_settings_lastfm_log),
                summary = stringResource(Res.string.feature_settings_lastfm_log_summary),
                onClick = onShowLog,
            )
            if (status.plays > 0 && !status.running) {
                SettingRow(
                    icon = Icons.Rounded.Delete,
                    title = stringResource(Res.string.feature_settings_lastfm_clear),
                    summary = stringResource(Res.string.feature_settings_lastfm_clear_summary),
                    onClick = { confirmClear = true },
                )
            }
        }
    }
    if (editUser) {
        LastfmUserDialog(
            user = lastfm.user,
            onConfirm = { onSetUser(it); editUser = false },
            onDismiss = { editUser = false },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(Res.string.feature_settings_lastfm_clear)) },
            text = { Text(stringResource(Res.string.feature_settings_lastfm_clear_confirm)) },
            confirmButton = { TextButton(onClick = { onClear(); confirmClear = false }) { Text(stringResource(Res.string.feature_settings_lastfm_clear_action)) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(Res.string.feature_settings_cancel)) } },
        )
    }
}

@Composable
private fun LastfmUserDialog(user: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(user) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.feature_settings_lastfm_user)) },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filterNot(Char::isWhitespace).take(40) },
                    singleLine = true,
                    label = { Text(stringResource(Res.string.feature_settings_lastfm_user_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                Text(stringResource(Res.string.feature_settings_lastfm_user_hint), modifier = Modifier.padding(top = 12.dp))
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(text) }, enabled = text != user) { Text(stringResource(Res.string.feature_settings_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.feature_settings_cancel)) } },
    )
}

/** The mood of the records (from Discogs' styles and MusicBrainz's tags). */
@Composable
internal fun MoodsSection(moods: MoodStatus, onUpdate: () -> Unit, onClear: () -> Unit) {
    Section(stringResource(Res.string.feature_settings_section_moods)) {
        SettingRow(
            icon = Icons.Rounded.Mood,
            title = stringResource(Res.string.feature_settings_moods),
            summary = when {
                moods.running -> stringResource(Res.string.feature_settings_moods_running, count.format(moods.done), count.format(moods.total))
                moods.unreachable -> stringResource(Res.string.feature_settings_moods_problem)
                moods.done >= moods.total && moods.total > 0 -> stringResource(Res.string.feature_settings_moods_done, count.format(moods.withMood), count.format(moods.total))
                moods.done > 0 -> stringResource(Res.string.feature_settings_moods_partial, count.format(moods.done), count.format(moods.total))
                else -> stringResource(Res.string.feature_settings_moods_never, count.format(moods.withMood), count.format(moods.total))
            },
            onClick = { if (!moods.running) onUpdate() },
        )
        if (moods.done > 0 && !moods.running) SettingRow(
            icon = Icons.Rounded.Delete,
            title = stringResource(Res.string.feature_settings_moods_clear),
            summary = stringResource(Res.string.feature_settings_moods_clear_summary),
            onClick = onClear,
        )
    }
}
