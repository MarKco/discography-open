package com.ilsecondodasinistra.discography.feature.settings

import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shops_new
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shops_empty
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shops
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shop_save
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shop_name
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shop_merge_into
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shop_exists
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shop_edit
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shop_delete_title
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shop_delete_message
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shop_delete
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_shop_copies
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_merge
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.feature_settings_cancel
import com.ilsecondodasinistra.discography.feature.settings.generated.resources.Res
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.ShopWithCount

/**
 * The shops (where records are bought): tap one to rename it, to merge it into another (give it that
 * name) or to delete it; "+" creates one. Copies of a deleted shop keep their date and price.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShopsSheet(
    shops: List<ShopWithCount>,
    onRename: (id: Long, name: String) -> Unit,
    onCreate: (String) -> Unit,
    onDelete: (id: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    val editing = shops.firstOrNull { it.shop.id == editingId }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding()) {
            Row(Modifier.padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.feature_settings_shops), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { creating = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.feature_settings_shops_new))
                }
            }
            if (shops.isEmpty()) {
                Text(
                    stringResource(Res.string.feature_settings_shops_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
            LazyColumn {
                items(shops, key = { it.shop.id }) { item ->
                    Row(
                        Modifier.fillMaxWidth().clickable { editingId = item.shop.id }.padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(item.shop.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            pluralStringResource(Res.plurals.feature_settings_shop_copies, item.copies, item.copies),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (creating) {
        ShopNameDialog(
            initial = "",
            current = null,
            shops = shops,
            onSave = { name ->
                onCreate(name)
                creating = false
            },
            onDelete = null,
            onDismiss = { creating = false },
        )
    }
    editing?.let { item ->
        ShopNameDialog(
            initial = item.shop.name,
            current = item,
            shops = shops,
            onSave = { name ->
                onRename(item.shop.id, name)
                editingId = null
            },
            onDelete = {
                onDelete(item.shop.id)
                editingId = null
            },
            onDismiss = { editingId = null },
        )
    }
}

/** Name of a new or existing shop; a name that another shop already has turns "Salva" into "Unisci". */
@Composable
private fun ShopNameDialog(
    initial: String,
    current: ShopWithCount?,
    shops: List<ShopWithCount>,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val clean = name.trim().replace(Regex("""\s+"""), " ")
    val other = shops.firstOrNull { it.shop.id != current?.shop?.id && it.shop.name.equals(clean, ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (current == null) Res.string.feature_settings_shops_new else Res.string.feature_settings_shop_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(Res.string.feature_settings_shop_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (other != null) {
                    Text(
                        stringResource(if (current == null) Res.string.feature_settings_shop_exists else Res.string.feature_settings_shop_merge_into, other.shop.name),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text(stringResource(Res.string.feature_settings_shop_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.feature_settings_cancel)) }
                TextButton(onClick = { onSave(clean) }, enabled = clean.isNotEmpty() && !(current == null && other != null)) {
                    Text(stringResource(if (other != null) Res.string.feature_settings_merge else Res.string.feature_settings_shop_save))
                }
            }
        },
    )
    if (confirmDelete && current != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(Res.string.feature_settings_shop_delete_title, current.shop.name)) },
            text = { Text(stringResource(Res.string.feature_settings_shop_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(Res.string.feature_settings_shop_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(Res.string.feature_settings_cancel)) } },
        )
    }
}
