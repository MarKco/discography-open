package com.ilsecondodasinistra.discography.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.data.sync.SyncDevice
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_cancel
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_back
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_done
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_last
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_layout_from
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_layout_text
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_layout_title
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_layout_zero
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_none
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_replace_confirm
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_replace_text
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_replace_title
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_text
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_pair_title
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_sync_next
import org.jetbrains.compose.resources.stringResource

private const val NEW_DEVICE = ""
private const val FROM_ZERO = ""

/**
 * The first connection to a folder that already has other devices' files: "is this device one of these?". Three steps in one dialog: pick the
 * device this one was (or "new"), confirm that it takes its place (its name, data and own settings replace what is here), or for a new device
 * choose whether to start from another's layout.
 */
@Composable
internal fun SyncPairingDialog(
    pairing: SyncPairing,
    onAdopt: (deviceId: String) -> Unit,
    onNew: (copyLayoutOf: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var step by rememberSaveable { mutableStateOf(Step.Pick) }
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var layoutOf by rememberSaveable { mutableStateOf(FROM_ZERO) }
    val withLayout = pairing.devices.filter { it.hasLayout }
    val device = pairing.devices.firstOrNull { it.id == picked }

    when (step) {
        Step.Pick -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(Res.string.feature_settings_pair_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(Res.string.feature_settings_pair_text), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    pairing.devices.forEach { d ->
                        ChoiceRow(
                            selected = picked == d.id,
                            onClick = { picked = d.id },
                            title = d.name,
                            subtitle = stringResource(Res.string.feature_settings_pair_last, agoText(System.currentTimeMillis() - d.lastActivity)),
                        )
                    }
                    ChoiceRow(selected = picked == NEW_DEVICE, onClick = { picked = NEW_DEVICE }, title = stringResource(Res.string.feature_settings_pair_none))
                }
            },
            confirmButton = {
                TextButton(
                    enabled = picked != null,
                    onClick = {
                        when {
                            picked == null -> Unit
                            picked == NEW_DEVICE -> if (withLayout.isEmpty()) onNew(null) else step = Step.Layout
                            else -> step = Step.Replace
                        }
                    },
                ) { Text(stringResource(Res.string.feature_settings_sync_next)) }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.feature_settings_cancel)) } },
        )

        Step.Replace -> if (device == null) step = Step.Pick else AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(Res.string.feature_settings_pair_replace_title, device.name)) },
            text = { Text(stringResource(Res.string.feature_settings_pair_replace_text, device.name), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { onAdopt(device.id) }) { Text(stringResource(Res.string.feature_settings_pair_replace_confirm)) } },
            dismissButton = { TextButton(onClick = { step = Step.Pick }) { Text(stringResource(Res.string.feature_settings_pair_back)) } },
        )

        Step.Layout -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(Res.string.feature_settings_pair_layout_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(Res.string.feature_settings_pair_layout_text), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    ChoiceRow(selected = layoutOf == FROM_ZERO, onClick = { layoutOf = FROM_ZERO }, title = stringResource(Res.string.feature_settings_pair_layout_zero))
                    withLayout.forEach { d ->
                        ChoiceRow(selected = layoutOf == d.id, onClick = { layoutOf = d.id }, title = stringResource(Res.string.feature_settings_pair_layout_from, d.name))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { onNew(layoutOf.takeIf { it != FROM_ZERO }) }) { Text(stringResource(Res.string.feature_settings_pair_done)) } },
            dismissButton = { TextButton(onClick = { step = Step.Pick }) { Text(stringResource(Res.string.feature_settings_pair_back)) } },
        )
    }
}

private enum class Step { Pick, Replace, Layout }

@Composable
private fun ChoiceRow(selected: Boolean, onClick: () -> Unit, title: String, subtitle: String? = null) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
