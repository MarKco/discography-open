package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_credited_players_note
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_credited_players
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_credited_others_note
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_credited_others
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_credited_empty
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.CreditedFilter
import com.ilsecondodasinistra.discography.core.model.CreditedKind
import com.ilsecondodasinistra.discography.core.model.CreditedStat
import com.ilsecondodasinistra.discography.core.model.StatsMeasure
import com.ilsecondodasinistra.discography.core.ui.ExcludeAuthorsChip
import com.ilsecondodasinistra.discography.core.ui.ExcludeMainChip
import com.ilsecondodasinistra.discography.core.ui.creditedAuthorsToggleId
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.SkeletonRows
import com.ilsecondodasinistra.discography.core.ui.charts.PeopleBars
import com.ilsecondodasinistra.discography.core.ui.charts.PersonBar
import com.ilsecondodasinistra.discography.core.ui.creditedFilterOf
import com.ilsecondodasinistra.discography.core.ui.creditedRolesText
import com.ilsecondodasinistra.discography.core.ui.creditedMainToggleId

/**
 * The credited people (not only the main artists) whose records were listened to most in the period, with the period and
 * measure of the page: those who played or produced, or everyone else (design, photos, mastering…). The switch of the first one
 * is remembered with the other per-card toggles; a name opens the artist's page, the rest of the row lists the records.
 */
@Composable
internal fun CreditedCard(
    kind: CreditedKind,
    /** Null while the rankings are being computed: they are shared with Collezione and may come after the rest of the page. */
    credited: Map<CreditedFilter, List<CreditedStat>>?,
    measure: StatsMeasure,
    open: (CreditedStat) -> Unit,
    onArtistClick: (Long) -> Unit,
) {
    if (credited != null && credited.values.all { it.isEmpty() }) return
    val players = kind == CreditedKind.Players
    val id = if (players) "creditedPlayers" else "creditedOthers"
    val ui = LocalNowPlaying.current
    val filter = creditedFilterOf("stats.$id", kind, ui.radarCards)
    val stats = credited?.get(filter).orEmpty()
    Card(id, stringResource(if (players) Res.string.feature_listeningstats_credited_players else Res.string.feature_listeningstats_credited_others)) {
        if (credited == null) {
            SkeletonRows()
            return@Card
        }
        if (players) {
            ExcludeMainChip(exclude = !filter.includeMain, onChange = { ui.actions.setCardRadar(creditedMainToggleId("stats.$id"), !it) })
        } else {
            ExcludeAuthorsChip(exclude = filter.excludeAuthors, onChange = { ui.actions.setCardRadar(creditedAuthorsToggleId("stats.$id"), it) })
        }
        Spacer(Modifier.height(12.dp))
        if (stats.isEmpty()) {
            Text(
                stringResource(Res.string.feature_listeningstats_credited_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Card
        }
        PeopleBars(
            bars = stats.map {
                val value = if (measure == StatsMeasure.Listens) it.listens else it.hours
                PersonBar(it.person.name, creditedRolesText(it.person.roles), value, valueText(measure, value), it.person.id > 0)
            },
            color = MaterialTheme.colorScheme.primary,
            onNameClick = { onArtistClick(stats[it].person.id) },
            onBarClick = { open(stats[it]) },
        )
        Text(
            stringResource(if (players) Res.string.feature_listeningstats_credited_players_note else Res.string.feature_listeningstats_credited_others_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
