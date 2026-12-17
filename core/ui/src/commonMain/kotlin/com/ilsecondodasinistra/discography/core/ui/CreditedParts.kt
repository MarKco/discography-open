package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credited_main_artist
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credited_exclude_main
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credited_exclude_authors
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.model.CreditedFilter
import com.ilsecondodasinistra.discography.core.model.CreditedKind

/** The check mark a switch shows while it is on, so on and off read at a glance. */
private fun checkWhen(on: Boolean): (@Composable () -> Unit)? =
    if (on) { { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) } } else null

/** The switch of the "Musicisti e produttori" cards: leave a record's main artists out of their own records (on by default). */
@Composable
fun ExcludeMainChip(exclude: Boolean, onChange: (Boolean) -> Unit) {
    FilterChip(
        selected = exclude,
        onClick = { onChange(!exclude) },
        label = { Text(stringResource(Res.string.core_ui_credited_exclude_main)) },
        leadingIcon = checkWhen(exclude),
    )
}

/** The switch of the "Tecnici e creativi" cards: leave out whoever wrote the words, music or song (off by default). */
@Composable
fun ExcludeAuthorsChip(exclude: Boolean, onChange: (Boolean) -> Unit) {
    FilterChip(
        selected = exclude,
        onClick = { onChange(!exclude) },
        label = { Text(stringResource(Res.string.core_ui_credited_exclude_authors)) },
        leadingIcon = checkWhen(exclude),
    )
}

/** What a person did, as a line under their name: the three most frequent roles, "Artista principale" for the empty one. */
@Composable
fun creditedRolesText(roles: List<String>): String {
    val main = stringResource(Res.string.core_ui_credited_main_artist)
    return roles.take(3).joinToString(" · ") { it.ifEmpty { main } } + if (roles.size > 3) " …" else ""
}

/** Key of the switch of the "Musicisti e produttori" card [cardId] in the remembered toggles (`radarCards`): on = main artists included. */
fun creditedMainToggleId(cardId: String) = "$cardId.main"

/** Key of the switch of the "Tecnici e creativi" card [cardId] in the remembered toggles: on = authors left out. */
fun creditedAuthorsToggleId(cardId: String) = "$cardId.authors"

fun creditedFilterOf(cardId: String, kind: CreditedKind, toggles: Set<String>) = CreditedFilter(
    kind,
    includeMain = kind == CreditedKind.Players && creditedMainToggleId(cardId) in toggles,
    excludeAuthors = kind == CreditedKind.Others && creditedAuthorsToggleId(cardId) in toggles,
)
