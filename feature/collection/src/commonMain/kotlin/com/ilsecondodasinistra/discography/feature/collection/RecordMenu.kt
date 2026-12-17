package com.ilsecondodasinistra.discography.feature.collection

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_wishlist_remove
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_wishlist_add
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_stop
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_purchase_edit
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_play_record
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_marked_listened
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_marked_half_listened
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mark_listened
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mark_half_listened_menu
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live_menu
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_path_from_here
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res as CoreUiRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.EditPurchaseSheet
import com.ilsecondodasinistra.discography.core.ui.LiveDialog
import com.ilsecondodasinistra.discography.core.ui.rememberMessageShower
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.LocalWishlist
import com.ilsecondodasinistra.discography.core.ui.LocalPathLinks
import androidx.compose.material.icons.rounded.Route
import com.ilsecondodasinistra.discography.core.ui.rememberWishlistToggle

/** One "Metti su" (with permission request) for the whole list, see [RecordsView]. */
internal val LocalPlayAction = staticCompositionLocalOf<(String) -> Unit> { {} }

/**
 * Tap opens the record, long press shows the record menu: "Metti su il disco" (or
 * "Interrompi ascolto" when it is the one playing), "Segna come ascoltato" and "Modifica acquisto".
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RecordMenuAnchor(
    record: RecordSummary,
    onClick: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var editingPurchase by remember { mutableStateOf(false) }
    var editingLive by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    Box {
        content(
            Modifier.combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    expanded = true
                },
            ),
        )
        RecordMenu(record, expanded, onEditPurchase = { editingPurchase = true }, onEditLive = { editingLive = true }) { expanded = false }
        if (editingPurchase) EditPurchaseSheet(record) { editingPurchase = false }
        if (editingLive) LiveDialog(record) { editingLive = false }
    }
}

@Composable
private fun RecordMenu(record: RecordSummary, expanded: Boolean, onEditPurchase: () -> Unit, onEditLive: () -> Unit, onDismiss: () -> Unit) {
    val ui = LocalNowPlaying.current
    val play = LocalPlayAction.current
    val show = rememberMessageShower()
    val markedListened = stringResource(CoreUiRes.string.core_ui_marked_listened)
    val markedHalfListened = stringResource(CoreUiRes.string.core_ui_marked_half_listened)
    val playing = ui.nowPlaying?.releaseId == record.releaseId
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(if (playing) CoreUiRes.string.core_ui_stop else CoreUiRes.string.core_ui_play_record)) },
            leadingIcon = { Icon(if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null) },
            onClick = {
                if (playing) ui.actions.stop() else play(record.key)
                onDismiss()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(CoreUiRes.string.core_ui_mark_listened)) },
            leadingIcon = { Icon(Icons.Rounded.CheckCircle, null) },
            onClick = {
                ui.actions.markListened(record.key)
                show(markedListened)
                onDismiss()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(CoreUiRes.string.core_ui_mark_half_listened_menu)) },
            leadingIcon = { Icon(Icons.Rounded.Contrast, null) },
            onClick = {
                ui.actions.markListened(record.key, half = true)
                show(markedHalfListened)
                onDismiss()
            },
        )
        val wishlist = LocalWishlist.current
        if (wishlist.enabled) {
            val onList = record.releaseId in wishlist
            val toggle = rememberWishlistToggle(record.releaseId)
            DropdownMenuItem(
                text = { Text(stringResource(if (onList) CoreUiRes.string.core_ui_wishlist_remove else CoreUiRes.string.core_ui_wishlist_add)) },
                leadingIcon = { Icon(if (onList) Icons.Rounded.BookmarkRemove else Icons.Rounded.BookmarkBorder, null) },
                onClick = {
                    toggle()
                    onDismiss()
                },
            )
        }
        val pathLinks = LocalPathLinks.current
        if (pathLinks != null) {
            DropdownMenuItem(
                text = { Text(stringResource(CoreUiRes.string.core_ui_path_from_here)) },
                leadingIcon = { Icon(Icons.Rounded.Route, null) },
                onClick = {
                    pathLinks.startFrom(record.releaseId)
                    onDismiss()
                },
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(CoreUiRes.string.core_ui_live_menu)) },
            leadingIcon = { Icon(Icons.Rounded.Mic, null) },
            onClick = {
                onEditLive()
                onDismiss()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(CoreUiRes.string.core_ui_purchase_edit)) },
            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
            onClick = {
                onEditPurchase()
                onDismiss()
            },
        )
    }
}
