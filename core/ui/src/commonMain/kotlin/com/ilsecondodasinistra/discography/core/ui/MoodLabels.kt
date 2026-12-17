package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mood_edit
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mood_edit_automatic
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mood_edit_cancel
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mood_edit_corrected
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mood_edit_hint
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mood_edit_save
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mood_edit_title
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.WaterDrop
import com.ilsecondodasinistra.discography.core.model.Mood
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mood_calm
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mood_energetic
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mood_melancholy
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mood_party
import org.jetbrains.compose.resources.stringResource

/** The name of a mood, in Italian. */
@Composable
fun Mood.label(): String = stringResource(
    when (this) {
        Mood.Calm -> Res.string.core_ui_mood_calm
        Mood.Party -> Res.string.core_ui_mood_party
        Mood.Melancholy -> Res.string.core_ui_mood_melancholy
        Mood.Energetic -> Res.string.core_ui_mood_energetic
    },
)

val Mood.icon: ImageVector
    get() = when (this) {
        Mood.Calm -> Icons.Rounded.Bedtime
        Mood.Party -> Icons.Rounded.Celebration
        Mood.Melancholy -> Icons.Rounded.WaterDrop
        Mood.Energetic -> Icons.Rounded.Bolt
    }


/** The moods of the records as the screens see them, provided once at the app root. */
@Immutable
data class MoodUi(
    /** Release id → its moods, strongest first; releases without any are not in it. */
    val moods: Map<Long, List<Mood>> = emptyMap(),
    /** Releases whose moods a person chose by hand. */
    val corrected: Set<Long> = emptySet(),
    /** The records of each mood (one per release, sorted by artist and title). */
    val records: Map<Mood, List<RecordSummary>> = emptyMap(),
    val actions: MoodActions = MoodActions.None,
)

interface MoodActions {
    /** [moods] = the person's choice (empty = none on purpose); null = automatic again. */
    fun set(releaseId: Long, moods: List<Mood>?)

    object None : MoodActions {
        override fun set(releaseId: Long, moods: List<Mood>?) = Unit
    }
}

val LocalMoods = compositionLocalOf { MoodUi() }

/** The chips under the title of a record: a tap lists the records with that mood, the pencil changes the moods of this release. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodChips(releaseId: Long, accent: Color, onRecordClick: (String) -> Unit, modifier: Modifier = Modifier) {
    val ui = LocalMoods.current
    val moods = ui.moods[releaseId].orEmpty()
    var listing by remember { mutableStateOf<Mood?>(null) }
    var editing by remember { mutableStateOf(false) }
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        moods.forEach { mood ->
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable { listing = mood }.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(mood.icon, null, Modifier.size(14.dp), tint = accent)
                Text(mood.label(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Box(
            Modifier.clip(RoundedCornerShape(50)).clickable { editing = true }.padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Edit, stringResource(Res.string.core_ui_mood_edit), Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    listing?.let { mood ->
        CreditRecordsSheet(
            title = mood.label(),
            records = ui.records[mood].orEmpty(),
            artistId = 0,
            onDismiss = { listing = null },
            onArtistClick = {},
            onSeparationClick = {},
            onRecordClick = { listing = null; onRecordClick(it) },
        )
    }
    if (editing) MoodEditDialog(moods, releaseId in ui.corrected, onDismiss = { editing = false }) { chosen ->
        ui.actions.set(releaseId, chosen)
        editing = false
    }
}

/** Four chips to switch on and off; "Automatica" goes back to what Discogs and MusicBrainz say. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoodEditDialog(current: List<Mood>, corrected: Boolean, onDismiss: () -> Unit, onChoose: (List<Mood>?) -> Unit) {
    var chosen by remember { mutableStateOf(current.toSet()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.core_ui_mood_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(if (corrected) Res.string.core_ui_mood_edit_corrected else Res.string.core_ui_mood_edit_hint),
                    style = MaterialTheme.typography.bodyMedium,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Mood.entries.forEach { mood ->
                        FilterChip(
                            selected = mood in chosen,
                            onClick = { chosen = if (mood in chosen) chosen - mood else chosen + mood },
                            label = { Text(mood.label()) },
                            leadingIcon = { Icon(mood.icon, null, Modifier.size(18.dp)) },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onChoose(Mood.entries.filter { it in chosen }) }) { Text(stringResource(Res.string.core_ui_mood_edit_save)) } },
        dismissButton = {
            Row {
                if (corrected) TextButton(onClick = { onChoose(null) }) { Text(stringResource(Res.string.core_ui_mood_edit_automatic)) }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.core_ui_mood_edit_cancel)) }
            }
        },
    )
}
