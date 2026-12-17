package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_track_credits_whole_note
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_track_credits_whole
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_track_credits_others
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_track_credits_none
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_track_credits_musicians
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_lyrics
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_lyrics_notes
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.TrackCreditGroup
import com.ilsecondodasinistra.discography.core.model.TrackCredits
import com.ilsecondodasinistra.discography.core.model.TrackPerson

/**
 * Who plays on a track: the musicians (and producers) and the other credits that Discogs gives for this track, then the ones it gives for the
 * whole record without saying which tracks. A tap on a person (with a Discogs id) goes where the Credits block goes, through [onPersonClick].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrackCreditsSheet(
    title: String,
    credits: TrackCredits,
    onDismiss: () -> Unit,
    onPersonClick: (artistId: Long, name: String) -> Unit,
    /** Opens the lyrics of this track (null = it has none). */
    onLyrics: (() -> Unit)? = null,
    /** The track has Genius notes but no lyrics: the button says "Note". */
    notesOnly: Boolean = false,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
            onLyrics?.let {
                androidx.compose.material3.FilledTonalButton(onClick = it, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                    Icon(androidx.compose.material.icons.Icons.Rounded.Lyrics, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (notesOnly) Res.string.core_ui_lyrics_notes else Res.string.core_ui_lyrics))
                }
            }
            if (credits.onTrack.isEmpty) {
                Text(
                    stringResource(Res.string.core_ui_track_credits_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
            People(stringResource(Res.string.core_ui_track_credits_musicians), credits.onTrack.musicians, onPersonClick)
            People(stringResource(Res.string.core_ui_track_credits_others), credits.onTrack.others, onPersonClick)
            if (!credits.wholeRecord.isEmpty) {
                SectionTitle(stringResource(Res.string.core_ui_track_credits_whole), top = 24.dp)
                Text(
                    stringResource(Res.string.core_ui_track_credits_whole_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                PersonRows(credits.wholeRecord.all(), onPersonClick)
            }
            val shown = credits.onTrack.musicians + credits.onTrack.others + credits.wholeRecord.all()
            if (shown.any { it.fromMusicBrainz || it.fromMainRelease }) {
                Text(
                    creditsLegend(shown.any { it.fromMusicBrainz }, shown.any { it.fromMainRelease }),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
        }
    }
}

private fun TrackCreditGroup.all(): List<TrackPerson> = musicians + others

@Composable
private fun People(title: String, people: List<TrackPerson>, onPersonClick: (Long, String) -> Unit) {
    if (people.isEmpty()) return
    SectionTitle(title, top = 16.dp)
    PersonRows(people, onPersonClick)
}

@Composable
private fun PersonRows(people: List<TrackPerson>, onPersonClick: (Long, String) -> Unit) {
    people.forEach { person ->
        // A person without a Discogs id has no records to look up: the row is not a button.
        val known = person.artistId > 0
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = known) { onPersonClick(person.artistId, person.name) }
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(person.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    buildAnnotatedString {
                        person.roles.forEachIndexed { index, role ->
                            if (index > 0) append(", ")
                            append(role)
                        }
                        appendBadges(person.fromMusicBrainz, person.fromMainRelease)
                    },
                    inlineContent = MbInline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (known) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
