package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.foundation.combinedClickable
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_tracklist
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_sleeve_condition
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_side
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_show_less
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_show_all
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_released
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_release_notes
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_no_rating
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_my_copy
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_media_condition
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live_row_corrected
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live_row
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_label
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_images_count
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_identifiers
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_genres
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_format
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_folder
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_first_release
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_edition
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credits_mb_legend
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credits_main_legend
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credits_both_legend
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credits
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_country
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_companies
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_community_value
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_community
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_added_on
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.Placeholder
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import com.ilsecondodasinistra.discography.core.model.SideTrack
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_timeline_playing
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Spacer
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_lyrics
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_lyrics_album
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Translate
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_lyrics_synced
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_lyrics_notes
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_lyrics_translated
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.component.RatingStars
import com.ilsecondodasinistra.discography.core.designsystem.theme.OverlineStyle
import com.ilsecondodasinistra.discography.core.model.Credit
import com.ilsecondodasinistra.discography.core.model.CreditedPeople
import com.ilsecondodasinistra.discography.core.model.Record
import com.ilsecondodasinistra.discography.core.model.Track
import com.ilsecondodasinistra.discography.core.model.creditsOfTrack
import com.ilsecondodasinistra.discography.core.model.TrackType

@Composable
internal fun GalleryStrip(record: Record, onImageClick: (Int) -> Unit) {
    Column(Modifier.padding(top = 24.dp)) {
        SectionTitle(stringResource(Res.string.core_ui_images_count, record.images.size))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(record.images, key = { _, image -> image.path }) { index, image ->
                CatalogImage(
                    path = image.thumbPath,
                    contentDescription = null,
                    modifier = Modifier
                        .height(96.dp)
                        .aspectRatio(image.aspectRatio.coerceIn(0.5f, 2f))
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onImageClick(index) },
                )
            }
        }
    }
}

@Composable
internal fun MyCopyCard(record: Record, colors: CoverColors) {
    val summary = record.summary
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 24.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.core_ui_my_copy).uppercase(),
                    style = OverlineStyle,
                    color = colors.accent,
                    modifier = Modifier.weight(1f),
                )
                val rating = summary.rating
                if (rating != null) {
                    RatingStars(rating, size = 18.dp, color = colors.accent)
                } else {
                    Text(stringResource(Res.string.core_ui_no_rating), style = MaterialTheme.typography.labelMedium)
                }
            }
            InfoRow(stringResource(Res.string.core_ui_folder), summary.folder)
            InfoRow(stringResource(Res.string.core_ui_added_on), formatDateAdded(summary.dateAdded))
            record.mediaCondition?.let { InfoRow(stringResource(Res.string.core_ui_media_condition), it) }
            record.sleeveCondition?.let { InfoRow(stringResource(Res.string.core_ui_sleeve_condition), it) }
            record.collectionNotes?.let { notes ->
                Text(
                    "“$notes”",
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = MaterialTheme.typography.titleMedium.fontFamily),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/** [onTrackClick] gets the index of a tapped track. A track is a button only when it has something to list ([creditsOfTrack] of [releaseCredits] and its own). */
internal fun LazyListScope.tracklist(
    tracks: List<Track>,
    colors: CoverColors,
    releaseCredits: List<Credit>,
    /** Positions of the tracks that have lyrics; a track with one gets the lyrics icon, and the title a button for the whole album. */
    lyrics: Map<String, TrackLyricsInfo> = emptyMap(),
    onLyricsClick: (position: String?) -> Unit = {},
    /** The song playing now (a record put on by "Riconosci"): its row is highlighted. Read inside the rows, so only the one that changes recomposes. */
    current: State<SideTrack?>? = null,
    /** A long press on a track ("siamo qui": the record on the turntable is at this song); null = tracks have no long press. */
    onTrackLongClick: ((Track) -> Unit)? = null,
    onTrackClick: (Int) -> Unit,
) {
    if (tracks.isEmpty()) return
    item(key = "tracklist-title") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Box(Modifier.weight(1f)) { SectionTitle(stringResource(Res.string.core_ui_tracklist), top = 32.dp) }
            if (lyrics.values.any { it.text }) {
                TextButton(onClick = { onLyricsClick(null) }, modifier = Modifier.padding(end = 8.dp)) {
                    Icon(Icons.Rounded.Lyrics, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.core_ui_lyrics_album))
                }
            }
        }
    }
    var lastSide: String? = null
    tracks.forEachIndexed { index, track ->
        val side = track.position.takeWhile { it.isLetter() }.takeIf { it.isNotEmpty() && track.type == TrackType.Track }
        if (side != null && side != lastSide) {
            lastSide = side
            item(key = "side-$index") {
                Text(
                    stringResource(Res.string.core_ui_side, side),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.accent,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                )
            }
        }
        item(key = "track-$index") {
            val hasCredits = remember(track, releaseCredits) { !creditsOfTrack(releaseCredits, tracks, index).isEmpty }
            val playing = current?.value?.let { it.position == track.position && it.title == track.title } == true
            TrackRow(track, if (hasCredits) ({ onTrackClick(index) }) else null, info = lyrics[track.position], onLyrics = { onLyricsClick(track.position) }, playing = playing, accent = colors.accent,
                onLongClick = onTrackLongClick?.let { handler -> { handler(track) } })
        }
    }
}

/**
 * Where each track's row sits among the items [tracklist] emits, counted from its first item (the title): the side headings take
 * an item too. Keeps the auto scroll to the song playing right if the layout above changes.
 */
internal fun tracklistOffsets(tracks: List<Track>): Map<Int, Int> {
    if (tracks.isEmpty()) return emptyMap()
    val offsets = HashMap<Int, Int>()
    var offset = 1
    var lastSide: String? = null
    tracks.forEachIndexed { index, track ->
        val side = track.position.takeWhile { it.isLetter() }.takeIf { it.isNotEmpty() && track.type == TrackType.Track }
        if (side != null && side != lastSide) {
            lastSide = side
            offset++
        }
        offsets[index] = offset++
    }
    return offsets
}

@Composable
internal fun TrackRow(
    track: Track,
    onClick: (() -> Unit)?,
    info: TrackLyricsInfo? = null,
    onLyrics: () -> Unit = {},
    /** The song playing now: tinted row, bold title, and dancing bars in place of the position. */
    playing: Boolean = false,
    accent: Color = Color.Unspecified,
    onLongClick: (() -> Unit)? = null,
) {
    if (track.type != TrackType.Track) {
        Text(
            track.title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )
        return
    }
    val tint by animateColorAsState(if (playing && accent.isSpecified) accent.copy(alpha = 0.16f) else Color.Transparent, label = "trackTint")
    Row(
        Modifier.fillMaxWidth().background(tint)
            .combinedClickable(enabled = onClick != null || onLongClick != null, onClick = { onClick?.invoke() }, onLongClick = onLongClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Box(Modifier.width(40.dp).height(24.dp), contentAlignment = Alignment.CenterStart) {
            if (playing) {
                TrackEqualizer(accent.takeIf { it.isSpecified } ?: MaterialTheme.colorScheme.primary, stringResource(Res.string.core_ui_timeline_playing))
            } else {
                Text(track.position, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (playing) FontWeight.Bold else null,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (info != null) LyricsBadges(info, onLyrics)
            }
            if (track.artists.isNotEmpty()) {
                Text(
                    track.artists.joinToString(" ") { it.name + (it.join?.let { j -> " $j" } ?: "") },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // A preview: the sheet that a tap on the row opens has the whole list.
            if (track.credits.isNotEmpty()) {
                Text(
                    track.credits.joinToString(" · ") { "${it.role}: ${it.name}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        track.duration?.let {
            Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A role as shown, with the tracks it covers ("Guitar (A1–A4)"); the flags put the small "MB" / "OR" badges after it. */
internal data class RoleLabel(val text: String, val fromMusicBrainz: Boolean, val fromMainRelease: Boolean = false)

internal data class PersonCredits(val artistId: Long, val name: String, val roles: List<RoleLabel>)

private fun badge(text: String) = InlineTextContent(Placeholder(width = 2.0.em, height = 1.3.em, placeholderVerticalAlign = PlaceholderVerticalAlign.Center)) {
    Box(
        Modifier.fillMaxSize().padding(vertical = 2.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 8.sp, lineHeight = 8.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The "MB" (MusicBrainz) and "OR" (original edition) badges of a credit, drawn inline in the roles line. */
internal val MbInline = mapOf("mb" to badge("MB"), "or" to badge("OR"))

/** The badges after a role: [AnnotatedString.Builder.appendInlineContent] for each source the credit comes from. */
internal fun androidx.compose.ui.text.AnnotatedString.Builder.appendBadges(fromMusicBrainz: Boolean, fromMainRelease: Boolean) {
    if (fromMusicBrainz) { append(" "); appendInlineContent("mb", "MB") }
    if (fromMainRelease) { append(" "); appendInlineContent("or", "OR") }
}

/** A person's credits: tapping anywhere on the row opens the sheet with every record of the collection they appear on ([onPersonClick]). */
internal fun LazyListScope.credits(credits: List<Credit>, onPersonClick: (artistId: Long, name: String) -> Unit) {
    if (credits.isEmpty()) return
    // Credits without a Discogs id all share id 0: those are told apart by name (see allCredits).
    val people = credits.groupBy { if (it.artistId > 0) "#${it.artistId}" else it.name }.map { (_, list) ->
        // One credit can hold several roles ("Vocals, Guitar").
        val roles = list.flatMap { c ->
            CreditedPeople.roleParts(c.role).map { RoleLabel(it + (c.tracks?.let { t -> " ($t)" } ?: ""), c.fromMusicBrainz, c.fromMainRelease) }
        }.distinct()
        PersonCredits(list.first().artistId, list.first().name, roles)
    }
    item(key = "credits-title") { SectionTitle(stringResource(Res.string.core_ui_credits), top = 32.dp) }
    item(key = "credits") {
        var expanded by rememberSaveable { mutableStateOf(false) }
        Column(Modifier.animateContentSize()) {
            val visible = if (expanded) people else people.take(COLLAPSED_CREDITS)
            visible.forEach { person ->
                // A person without a Discogs id has no records to look up: the row is not a button.
                val known = person.artistId > 0
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = known) { onPersonClick(person.artistId, person.name) }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(person.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            buildAnnotatedString {
                                person.roles.forEachIndexed { index, role ->
                                    if (index > 0) append(", ")
                                    append(role.text)
                                    appendBadges(role.fromMusicBrainz, role.fromMainRelease)
                                }
                            },
                            inlineContent = MbInline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (known) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (people.size > COLLAPSED_CREDITS) ExpandToggle(expanded) { expanded = !expanded }
            if (people.any { p -> p.roles.any { it.fromMusicBrainz || it.fromMainRelease } }) {
                Text(
                    creditsLegend(people.any { p -> p.roles.any { it.fromMusicBrainz } }, people.any { p -> p.roles.any { it.fromMainRelease } }),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
    }
}

internal fun LazyListScope.edition(record: Record) {
    item(key = "edition") {
        Column {
            SectionTitle(stringResource(Res.string.core_ui_edition), top = 32.dp)
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                record.labels.forEach { label ->
                    InfoRow(stringResource(Res.string.core_ui_label), listOfNotNull(label.name, label.catalogNumber).joinToString(" – "))
                }
                record.country?.let { InfoRow(stringResource(Res.string.core_ui_country), it) }
                var choosing by remember { mutableStateOf(false) }
                val corrected = record.summary.releaseId in LocalLive.current.corrections
                val live = record.summary.live.label()
                androidx.compose.foundation.layout.Box(Modifier.clickable { choosing = true }) {
                    InfoRow(stringResource(Res.string.core_ui_live_row), if (corrected) stringResource(Res.string.core_ui_live_row_corrected, live) else live)
                }
                if (choosing) LiveDialog(record.summary) { choosing = false }
                // First release, when it isn't the date of this pressing (a reissue).
                record.summary.originalReleased?.let(::formatReleased)?.takeIf { it != record.released?.let(::formatReleased) }
                    ?.let { InfoRow(stringResource(Res.string.core_ui_first_release), it) }
                record.released?.let { InfoRow(stringResource(Res.string.core_ui_released), formatReleased(it)) }
                record.formats.forEach { format ->
                    val qty = if (format.quantity > 1) "${format.quantity} × " else ""
                    val text = (listOf(qty + format.name) + format.descriptions + listOfNotNull(format.text)).joinToString(", ")
                    InfoRow(stringResource(Res.string.core_ui_format), text)
                }
                record.community?.takeIf { it.rating != null }?.let { c ->
                    InfoRow(
                        stringResource(Res.string.core_ui_community),
                        // Compose resources only know numbered %s and %d: the rating is written here (Italian decimal comma).
                        stringResource(Res.string.core_ui_community_value, "%.2f".format(java.util.Locale.ITALIAN, c.rating ?: 0.0), c.ratingCount ?: 0, c.have ?: 0, c.want ?: 0),
                    )
                }
            }
            val tags = record.summary.genres + record.summary.styles
            if (tags.isNotEmpty()) {
                SectionTitle(stringResource(Res.string.core_ui_genres), top = 20.dp)
                Tags(tags)
            }
        }
    }
    if (record.companies.isNotEmpty()) {
        item(key = "companies") {
            ExpandableSection(stringResource(Res.string.core_ui_companies)) {
                record.companies.groupBy { it.role }.forEach { (role, companies) ->
                    InfoRow(role, companies.joinToString("\n") { c -> c.name + (c.catalogNumber?.let { " – $it" } ?: "") })
                }
            }
        }
    }
    if (record.identifiers.isNotEmpty()) {
        item(key = "identifiers") {
            ExpandableSection(stringResource(Res.string.core_ui_identifiers)) {
                record.identifiers.forEach { id ->
                    InfoRow(id.type + (id.description?.let { " ($it)" } ?: ""), id.value)
                }
            }
        }
    }
    record.releaseNotes?.let { notes ->
        item(key = "notes") {
            ExpandableSection(stringResource(Res.string.core_ui_release_notes)) {
                Text(notes, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Tags(tags: List<String>) {
    // A tap shows the list filtered on that genre or style; without the link the chips stay as they were.
    val links = LocalGenreLinks.current
    FlowRow(
        modifier = Modifier.padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tags.distinct().forEach { tag ->
            SuggestionChip(
                onClick = { links?.show(tag) },
                label = { Text(tag) },
                colors = SuggestionChipDefaults.suggestionChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                ),
                border = null,
            )
        }
    }
}

@Composable
internal fun ExpandableSection(title: String, content: @Composable () -> Unit) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    Column(Modifier.padding(top = 16.dp).animateContentSize()) {
        HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
        }
        if (expanded) {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
        }
    }
}

@Composable
internal fun ExpandToggle(expanded: Boolean, onToggle: () -> Unit) {
    Text(
        stringResource(if (expanded) Res.string.core_ui_show_less else Res.string.core_ui_show_all),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onToggle).padding(horizontal = 20.dp, vertical = 12.dp),
    )
}

internal const val COLLAPSED_CREDITS = 8

/** The legend of the badges present in a list of credits. */
@Composable
internal fun creditsLegend(musicBrainz: Boolean, mainRelease: Boolean): String = stringResource(
    when {
        musicBrainz && mainRelease -> Res.string.core_ui_credits_both_legend
        mainRelease -> Res.string.core_ui_credits_main_legend
        else -> Res.string.core_ui_credits_mb_legend
    },
)


/**
 * What a track has, next to its title: the lyrics icon, a clock when the lyrics are synced, a speech bubble when it has Genius notes (alone for a track without lyrics).
 * All of them are one button that opens the lyrics screen.
 */
@Composable
internal fun LyricsBadges(info: TrackLyricsInfo, onClick: () -> Unit) {
    Row(Modifier.clickable(onClick = onClick).padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        val tint = MaterialTheme.colorScheme.primary
        if (info.text) Icon(Icons.Rounded.Lyrics, contentDescription = stringResource(Res.string.core_ui_lyrics), tint = tint, modifier = Modifier.size(18.dp))
        if (info.synced) Icon(Icons.Rounded.Schedule, contentDescription = stringResource(Res.string.core_ui_lyrics_synced), tint = tint, modifier = Modifier.size(15.dp))
        if (info.translated) Icon(Icons.Rounded.Translate, contentDescription = stringResource(Res.string.core_ui_lyrics_translated), tint = tint, modifier = Modifier.size(16.dp))
        if (info.notes) Icon(Icons.Rounded.Lightbulb, contentDescription = stringResource(Res.string.core_ui_lyrics_notes), tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(17.dp))
    }
}
