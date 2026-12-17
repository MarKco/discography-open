package com.ilsecondodasinistra.discography.feature.settings

import com.ilsecondodasinistra.discography.core.ui.rememberNotificationPermission
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_running
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_resolved
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_foreign
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_periodic_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_periodic
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_open_interval
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_on_open_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_on_open
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_now
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_notifications
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_next
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_never
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_minutes
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_last_ok
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_last_nochange
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_last_folder
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_last_failed
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_last_changes
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_hours
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_folder_none
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_folder
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_device_title
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_device_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_device_label
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_device_explain
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_device
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_days
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_conflicts
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_always
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_ago_now
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_ago_minutes
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_ago_hours
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_ago_days
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_after_change_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_after_change
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_section_sync
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_save
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notify_prices_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notify_prices
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notify_errors_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notify_errors
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notify_data_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notify_data
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notify_changes_summary
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_notify_changes
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_cancel
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.Res
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.data.sync.SyncConfig
import com.ilsecondodasinistra.discography.core.data.sync.SyncError
import com.ilsecondodasinistra.discography.core.data.sync.SyncLastResult

/** Which of the interval dialogs is open. */
private enum class SyncDialog { Name, OpenInterval, Periodic }

/**
 * Settings → Sincronizzazione: the shared folder and the name of this device, when a round runs (when the app opens, after a
 * change, in the background, by hand) and which news are notified. Everything here belongs to this device: none of it is synced or
 * saved in a `.discography` file.
 */
@Composable
internal fun SyncSection(state: SettingsUiState, viewModel: SettingsViewModel, onNotificationSettings: () -> Unit) {
    val sync = state.sync
    var dialog by rememberSaveable { mutableStateOf<SyncDialog?>(null) }
    // Setting up: the name is asked first, then the folder; this keeps the name while the system picker is open.
    var pendingName by rememberSaveable { mutableStateOf<String?>(null) }
    val pickFolderDialog = rememberFolderPicker { location ->
        val name = pendingName
        pendingName = null
        if (name != null) viewModel.enableSync(location, name) else viewModel.changeSyncFolder(location)
    }
    val pickFolder = object { fun launch(@Suppress("UNUSED_PARAMETER") unused: Any?) = pickFolderDialog() }
    val pairing by viewModel.pairing.collectAsState()
    pairing?.let { found ->
        SyncPairingDialog(found, onAdopt = viewModel::adoptDevice, onNew = viewModel::startAsNewDevice, onDismiss = viewModel::cancelPairing)
    }
    val notificationPermission = rememberNotificationPermission { viewModel.refreshPermission() }
    // Turning a notification on asks the system for the permission the first time (Android 13+).
    fun notify(on: Boolean, set: (Boolean) -> Unit) {
        set(on)
        if (on && notificationPermission.needed) notificationPermission.request()
    }

    Section(stringResource(Res.string.feature_settings_section_sync)) {
        SettingRow(
            icon = Icons.Rounded.CloudSync,
            title = stringResource(Res.string.feature_settings_sync),
            summary = stringResource(Res.string.feature_settings_sync_summary),
            onClick = { toggleSync(!sync.enabled, sync, viewModel) { dialog = SyncDialog.Name } },
            trailing = { Switch(checked = sync.enabled, onCheckedChange = { toggleSync(it, sync, viewModel) { dialog = SyncDialog.Name } }) },
        )
        if (sync.enabled) {
            SettingRow(
                icon = Icons.Rounded.FolderOpen,
                title = stringResource(Res.string.feature_settings_sync_folder),
                summary = sync.folderUri?.let(viewModel::folderLabel) ?: stringResource(Res.string.feature_settings_sync_folder_none),
                onClick = { pickFolder.launch(null) },
            )
            SettingRow(
                icon = Icons.Rounded.Smartphone,
                title = stringResource(Res.string.feature_settings_sync_device),
                summary = stringResource(Res.string.feature_settings_sync_device_summary, sync.deviceName.ifBlank { state.deviceName }),
                onClick = { dialog = SyncDialog.Name },
            )
            SettingRow(
                icon = Icons.Rounded.OpenInNew,
                title = stringResource(Res.string.feature_settings_sync_on_open),
                summary = stringResource(Res.string.feature_settings_sync_on_open_summary),
                onClick = { viewModel.setSyncOnOpen(!sync.onOpen) },
                trailing = { Switch(checked = sync.onOpen, onCheckedChange = viewModel::setSyncOnOpen) },
            )
            SettingRow(
                icon = Icons.Rounded.Timer,
                title = stringResource(Res.string.feature_settings_sync_open_interval),
                summary = syncIntervalText(sync.openIntervalMs),
                onClick = { dialog = SyncDialog.OpenInterval },
                enabled = sync.onOpen,
            )
            SettingRow(
                icon = Icons.Rounded.SyncAlt,
                title = stringResource(Res.string.feature_settings_sync_after_change),
                summary = stringResource(Res.string.feature_settings_sync_after_change_summary),
                onClick = { viewModel.setSyncAfterChange(!sync.afterChange) },
                trailing = { Switch(checked = sync.afterChange, onCheckedChange = viewModel::setSyncAfterChange) },
            )
            SettingRow(
                icon = Icons.Rounded.Update,
                title = stringResource(Res.string.feature_settings_sync_periodic),
                summary = stringResource(Res.string.feature_settings_sync_periodic_summary, syncIntervalText(sync.periodicMs)),
                onClick = { dialog = SyncDialog.Periodic },
            )
            SettingRow(
                icon = if (sync.lastResult?.kind == SyncLastResult.Kind.Error) Icons.Rounded.ErrorOutline else Icons.Rounded.Sync,
                title = stringResource(Res.string.feature_settings_sync_now),
                summary = if (state.syncing) stringResource(Res.string.feature_settings_sync_running) else lastResultText(sync.lastResult),
                onClick = viewModel::syncNow,
                enabled = !state.syncing,
                trailing = if (state.syncing) ({ CircularProgressIndicator(Modifier.width(24.dp).padding(2.dp), strokeWidth = 2.dp) }) else null,
            )
        }
        if (state.hasNotifications) {
        Text(
            stringResource(Res.string.feature_settings_sync_notifications),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
        )
        SettingRow(
            icon = Icons.Rounded.Notifications,
            title = stringResource(Res.string.feature_settings_notify_changes),
            summary = stringResource(Res.string.feature_settings_notify_changes_summary),
            onClick = { notify(!sync.notifyChanges, viewModel::setNotifyChanges) },
            trailing = { Switch(checked = sync.notifyChanges, onCheckedChange = { notify(it, viewModel::setNotifyChanges) }) },
        )
        SettingRow(
            icon = Icons.Rounded.Public,
            title = stringResource(Res.string.feature_settings_notify_data),
            summary = stringResource(Res.string.feature_settings_notify_data_summary),
            onClick = { notify(!sync.notifyData, viewModel::setNotifyData) },
            trailing = { Switch(checked = sync.notifyData, onCheckedChange = { notify(it, viewModel::setNotifyData) }) },
        )
        SettingRow(
            icon = Icons.Rounded.Sell,
            title = stringResource(Res.string.feature_settings_notify_prices),
            summary = stringResource(Res.string.feature_settings_notify_prices_summary),
            onClick = { notify(!sync.notifyPrices, viewModel::setNotifyPrices) },
            trailing = { Switch(checked = sync.notifyPrices, onCheckedChange = { notify(it, viewModel::setNotifyPrices) }) },
        )
        SettingRow(
            icon = Icons.Rounded.ErrorOutline,
            title = stringResource(Res.string.feature_settings_notify_errors),
            summary = stringResource(Res.string.feature_settings_notify_errors_summary),
            onClick = { notify(!sync.notifyErrors, viewModel::setNotifyErrors) },
            trailing = { Switch(checked = sync.notifyErrors, onCheckedChange = { notify(it, viewModel::setNotifyErrors) }) },
        )
        NotificationBlockedRow(visible = sync.anyNotification && !state.canNotify, onClick = onNotificationSettings)
        }
    }

    when (dialog) {
        SyncDialog.Name -> DeviceNameDialog(
            initial = sync.deviceName.ifBlank { state.deviceName },
            // Already set up: renaming. First time: the folder is next.
            confirmLabel = stringResource(if (sync.enabled) Res.string.feature_settings_save else Res.string.feature_settings_sync_next),
            onConfirm = { name ->
                dialog = null
                if (sync.enabled) {
                    viewModel.setSyncDeviceName(name)
                } else {
                    pendingName = name
                    pickFolder.launch(null)
                }
            },
            onDismiss = { dialog = null },
        )
        SyncDialog.OpenInterval -> IntervalDialog(
            title = stringResource(Res.string.feature_settings_sync_open_interval),
            options = SyncConfig.OPEN_INTERVALS,
            selected = sync.openIntervalMs,
            onSelect = { dialog = null; viewModel.setSyncOpenInterval(it) },
            onDismiss = { dialog = null },
        )
        SyncDialog.Periodic -> IntervalDialog(
            title = stringResource(Res.string.feature_settings_sync_periodic),
            options = SyncConfig.PERIODIC_INTERVALS,
            selected = sync.periodicMs,
            onSelect = { dialog = null; viewModel.setSyncPeriodic(it) },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

/** On needs a folder: without one the name is asked and the system picker opens; off just stops. */
private inline fun toggleSync(on: Boolean, sync: SyncConfig, viewModel: SettingsViewModel, askName: () -> Unit) {
    when {
        !on -> viewModel.setSyncEnabled(false)
        sync.folderUri != null -> viewModel.setSyncEnabled(true)
        else -> askName()
    }
}

/** "Sync/Discografia" for a picked tree: the path the system picker shows, without the volume prefix. */

@Composable
private fun DeviceNameDialog(initial: String, confirmLabel: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.feature_settings_sync_device_title)) },
        text = {
            Column {
                Text(stringResource(Res.string.feature_settings_sync_device_explain), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    label = { Text(stringResource(Res.string.feature_settings_sync_device_label)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(name.trim()) }, enabled = name.isNotBlank()) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.feature_settings_cancel)) } },
    )
}

/** A choice among times, one radio per option; picking one closes the dialog. */
@Composable
private fun IntervalDialog(title: String, options: List<Long>, selected: Long, onSelect: (Long) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSelect(option) }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = { onSelect(option) })
                        Spacer(Modifier.width(8.dp))
                        Text(syncIntervalText(option), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.feature_settings_cancel)) } },
    )
}

/** "Sempre", "5 minuti", "6 ore", "2 giorni". */
@Composable
internal fun syncIntervalText(ms: Long): String = when {
    ms <= 0 -> stringResource(Res.string.feature_settings_sync_always)
    ms < SyncConfig.HOUR -> (ms / SyncConfig.MINUTE).toInt().let { pluralStringResource(Res.plurals.feature_settings_sync_minutes, it, it) }
    ms < SyncConfig.DAY -> (ms / SyncConfig.HOUR).toInt().let { pluralStringResource(Res.plurals.feature_settings_sync_hours, it, it) }
    else -> (ms / SyncConfig.DAY).toInt().let { pluralStringResource(Res.plurals.feature_settings_sync_days, it, it) }
}

/** The "Sincronizza ora" line: how the last round went, and how long ago. */
@Composable
private fun lastResultText(result: SyncLastResult?): String {
    if (result == null) return stringResource(Res.string.feature_settings_sync_never)
    val ago = agoText(System.currentTimeMillis() - result.at)
    val line = when (result.kind) {
        SyncLastResult.Kind.Ok ->
            if (result.changes > 0) pluralStringResource(Res.plurals.feature_settings_sync_last_changes, result.changes, ago, result.changes)
            else stringResource(Res.string.feature_settings_sync_last_ok, ago)
        SyncLastResult.Kind.NoChange -> stringResource(Res.string.feature_settings_sync_last_nochange, ago)
        SyncLastResult.Kind.Error ->
            if (result.error == SyncError.FolderUnavailable) stringResource(Res.string.feature_settings_sync_last_folder, ago)
            else stringResource(Res.string.feature_settings_sync_last_failed, ago)
    }
    val merged = if (result.resolved > 0) line + "\n" + pluralStringResource(Res.plurals.feature_settings_sync_resolved, result.resolved, result.resolved) else line
    val withForeign = if (result.foreign.isNotEmpty()) merged + "\n" + pluralStringResource(Res.plurals.feature_settings_sync_foreign, result.foreign.size, result.foreign.size) else merged
    if (result.conflicts == 0) return withForeign
    val devices = result.conflictDevices.joinToString(", ")
    return withForeign + "\n" + pluralStringResource(Res.plurals.feature_settings_sync_conflicts, result.conflicts, result.conflicts, devices)
}

/** "adesso", "5 minuti fa", "3 ore fa", "2 giorni fa". */
@Composable
internal fun agoText(elapsedMs: Long): String = when {
    elapsedMs < SyncConfig.MINUTE -> stringResource(Res.string.feature_settings_sync_ago_now)
    elapsedMs < SyncConfig.HOUR -> (elapsedMs / SyncConfig.MINUTE).toInt().let { pluralStringResource(Res.plurals.feature_settings_sync_ago_minutes, it, it) }
    elapsedMs < SyncConfig.DAY -> (elapsedMs / SyncConfig.HOUR).toInt().let { pluralStringResource(Res.plurals.feature_settings_sync_ago_hours, it, it) }
    else -> (elapsedMs / SyncConfig.DAY).toInt().let { pluralStringResource(Res.plurals.feature_settings_sync_ago_days, it, it) }
}
