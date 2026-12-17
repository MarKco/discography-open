package com.ilsecondodasinistra.discography.feature.settings

import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_save
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_restore_deleted_unknown
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_restore_deleted_none
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_restore_deleted_confirm
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_restore_deleted_all
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_restore_deleted
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_replace
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_merge
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_title
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_purchases
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_orphans
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_file_empty
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_file
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_explain
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_current_empty
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_current_added
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_current
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_import_added
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_cancel
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_birth_year_label
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_birth_year
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.Res
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.data.DeletedRecord
import com.ilsecondodasinistra.discography.core.data.backup.ImportPreview
import com.ilsecondodasinistra.discography.core.model.format
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import java.time.Instant
import java.time.ZoneId

/** The removed catalog records, with checkboxes: "Ripristina" brings back the selected ones. */
@Composable
internal fun RestoreDeletedDialog(records: List<DeletedRecord>, onRestore: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(emptySet<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.feature_settings_restore_deleted)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(records, key = { it.key }) { record ->
                    val checked = record.key in selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(checked, role = Role.Checkbox) { selected = if (it) selected + record.key else selected - record.key }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Checkbox(checked, onCheckedChange = null)
                        CatalogImage(
                            path = record.coverThumbPath,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                record.title.ifBlank { stringResource(Res.string.feature_settings_restore_deleted_unknown, record.releaseId) },
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (record.artist.isNotBlank()) {
                                Text(
                                    record.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { selected = if (selected.size == records.size) emptySet() else records.mapTo(HashSet()) { it.key } }) {
                    Text(stringResource(if (selected.size == records.size) Res.string.feature_settings_restore_deleted_none else Res.string.feature_settings_restore_deleted_all))
                }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.feature_settings_cancel)) }
                TextButton(onClick = { onRestore(selected) }, enabled = selected.isNotEmpty()) {
                    Text(stringResource(Res.string.feature_settings_restore_deleted_confirm))
                }
            }
        },
    )
}

@Composable
internal fun ImportDialog(preview: ImportPreview, onMerge: () -> Unit, onReplace: () -> Unit, onDismiss: () -> Unit) {
    val zone = ZoneId.systemDefault()
    fun date(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone).format(importDate)
    val fileTotal = preview.file.listens.sumOf { it.weight.toDouble() }.toFloat()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.feature_settings_import_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val first = preview.firstAt
                val last = preview.lastAt
                if (first != null && last != null) {
                    Text(stringResource(Res.string.feature_settings_import_file, listensText(fileTotal), date(first), date(last)))
                } else {
                    Text(stringResource(Res.string.feature_settings_import_file_empty))
                }
                if (preview.addedInFile > 0) {
                    Text(pluralStringResource(Res.plurals.feature_settings_import_added, preview.addedInFile, preview.addedInFile))
                }
                if (preview.purchasesInFile > 0 || preview.priceSnapshotsInFile > 0) {
                    Text(
                        stringResource(Res.string.feature_settings_import_purchases, preview.purchasesInFile, preview.priceSnapshotsInFile),
                    )
                }
                if (preview.orphanCount > 0) {
                    Text(
                        stringResource(Res.string.feature_settings_import_orphans, preview.orphanCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    if (preview.currentTotal == 0f) stringResource(Res.string.feature_settings_import_current_empty)
                    else stringResource(Res.string.feature_settings_import_current, listensText(preview.currentTotal)),
                )
                if (preview.currentAdded > 0) {
                    Text(pluralStringResource(Res.plurals.feature_settings_import_current_added, preview.currentAdded, preview.currentAdded))
                }
                Text(
                    stringResource(Res.string.feature_settings_import_explain),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.feature_settings_cancel)) }
                TextButton(onClick = onReplace) {
                    Text(stringResource(Res.string.feature_settings_replace), color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onMerge) { Text(stringResource(Res.string.feature_settings_merge)) }
            }
        },
    )
}

/** The year of birth, asked as four digits (the Collezione tab counts records by your age at their release). */
@Composable
internal fun BirthYearDialog(year: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(year.toString()) }
    val parsed = text.toIntOrNull()?.takeIf { it in 1900..java.time.Year.now().value }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.feature_settings_birth_year)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter(Char::isDigit).take(4) },
                singleLine = true,
                isError = parsed == null,
                label = { Text(stringResource(Res.string.feature_settings_birth_year_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = {
            TextButton(onClick = { parsed?.let(onConfirm) }, enabled = parsed != null) { Text(stringResource(Res.string.feature_settings_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.feature_settings_cancel)) } },
    )
}
