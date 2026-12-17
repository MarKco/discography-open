package com.ilsecondodasinistra.discography.feature.artist

import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_show_all
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_roles_note
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_roles
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_collaborators_note
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_collaborators
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credited_main_artist
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res as CoreUiRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.RoleStat
import com.ilsecondodasinistra.discography.core.ui.CollapsibleCard
import com.ilsecondodasinistra.discography.core.ui.charts.BarsSheet
import com.ilsecondodasinistra.discography.core.ui.charts.ChartBar
import com.ilsecondodasinistra.discography.core.ui.charts.HorizontalBars
import com.ilsecondodasinistra.discography.core.ui.charts.PeopleBars
import com.ilsecondodasinistra.discography.core.ui.charts.PeopleBarsSheet
import com.ilsecondodasinistra.discography.core.ui.charts.PersonBar
import java.text.NumberFormat
import java.util.Locale

private const val TOP = 8

/** What the artist did on the records of the collection: the main artist role and each credit role, with the records behind a tap. */
@Composable
internal fun ArtistRolesCard(roles: List<RoleStat>, onOpen: (title: String, records: List<RecordSummary>) -> Unit) {
    if (roles.isEmpty()) return
    var listOpen by rememberSaveable { mutableStateOf(false) }
    val shown = roles.take(TOP)
    val main = stringResource(CoreUiRes.string.core_ui_credited_main_artist)
    val number = NumberFormat.getIntegerInstance(Locale.ITALIAN)
    val title = stringResource(Res.string.feature_artist_roles)
    CollapsibleCard("artist.roles", title, horizontalMargin = 0.dp) {
        HorizontalBars(
            bars = shown.map { ChartBar(it.role.ifEmpty { main }, it.records.size.toFloat(), number.format(it.records.size)) },
            color = MaterialTheme.colorScheme.primary,
            onBarClick = { onOpen(shown[it].role.ifEmpty { main }, shown[it].records) },
        )
        if (roles.size > TOP) {
            TextButton(onClick = { listOpen = true }) { Text(stringResource(Res.string.feature_artist_show_all, roles.size)) }
        }
        if (listOpen) {
            BarsSheet(
                title = title,
                items = roles,
                maxValue = roles.maxOf { it.records.size.toFloat() },
                color = MaterialTheme.colorScheme.primary,
                onDismiss = { listOpen = false },
                onItemClick = { onOpen(it.role.ifEmpty { main }, it.records) },
            ) { ChartBar(it.role.ifEmpty { main }, it.records.size.toFloat(), number.format(it.records.size)) }
        }
        Text(
            stringResource(Res.string.feature_artist_roles_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** The people credited alongside the artist, most shared records first: the name opens their page, the row the records in common. */
@Composable
internal fun ArtistCollaboratorsCard(
    collaborators: List<CollaboratorStat>,
    onNameClick: (Long) -> Unit,
    onOpen: (CollaboratorStat) -> Unit,
) {
    if (collaborators.isEmpty()) return
    var listOpen by rememberSaveable { mutableStateOf(false) }
    val shown = collaborators.take(TOP)
    val number = NumberFormat.getIntegerInstance(Locale.ITALIAN)
    val title = stringResource(Res.string.feature_artist_collaborators)
    CollapsibleCard("artist.collaborators", title, horizontalMargin = 0.dp) {
        PeopleBars(
            bars = shown.map { PersonBar(it.person.name, "", it.records.size.toFloat(), number.format(it.records.size), it.person.id > 0) },
            color = MaterialTheme.colorScheme.primary,
            onNameClick = { onNameClick(shown[it].person.id) },
            onBarClick = { onOpen(shown[it]) },
        )
        if (collaborators.size > TOP) {
            TextButton(onClick = { listOpen = true }) { Text(stringResource(Res.string.feature_artist_show_all, collaborators.size)) }
        }
        if (listOpen) {
            PeopleBarsSheet(
                title = title,
                items = collaborators,
                maxValue = collaborators.maxOf { it.records.size.toFloat() },
                color = MaterialTheme.colorScheme.primary,
                onDismiss = { listOpen = false },
                onNameClick = { listOpen = false; onNameClick(it.person.id) },
                onItemClick = onOpen,
            ) { PersonBar(it.person.name, "", it.records.size.toFloat(), number.format(it.records.size), it.person.id > 0) }
        }
        Text(
            stringResource(Res.string.feature_artist_collaborators_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
