package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recognized
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_removed
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_playing_now
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listen_half
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listen_full
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res as CoreUiRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.ilsecondodasinistra.discography.core.ui.LastfmBadge
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.model.HistoryEntry
import com.ilsecondodasinistra.discography.core.model.NowPlaying
import com.ilsecondodasinistra.discography.core.model.startTime
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.formatRemaining
import com.ilsecondodasinistra.discography.core.ui.rememberRemainingMs
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val italian = Locale.ITALIAN
private val timeOfDay = DateTimeFormatter.ofPattern("HH:mm", italian)
private val dayAndTime = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", italian)
private val dayAndTimeYear = DateTimeFormatter.ofPattern("EEE d MMM yyyy · HH:mm", italian)

/** "21:14" under a day header. */
internal fun HistoryEntry.timeText(zone: ZoneId): String = listen.startTime(zone).format(timeOfDay)

/** "ven 30 ott · 21:14", with the year when it isn't this one: for a list without day headers. */
internal fun HistoryEntry.dayAndTimeText(zone: ZoneId, today: LocalDate): String {
    val time = listen.startTime(zone)
    return time.format(if (time.year == today.year) dayAndTime else dayAndTimeYear)
}

/**
 * A listen: cover, title, artist and [whenText] with the weight. With [onClick] and [onLongClick] both null the row is inert (a record
 * that left the collection has no cover and no title: the log only keeps its release id).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HistoryRow(
    entry: HistoryEntry,
    whenText: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val record = entry.record
    val half = entry.listen.weight < 1f
    val clicks = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
    } else Modifier
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).then(clicks).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RecordCover(record?.cover, null, Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)), thumbnail = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                record?.title ?: stringResource(Res.string.feature_listeningstats_removed),
                style = MaterialTheme.typography.bodyLarge,
                color = if (record == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (record != null) {
                Text(
                    record.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val color = if (half) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                if (half) Icon(Icons.Rounded.Contrast, null, Modifier.size(13.dp), tint = color)
                // Heard in streaming (Last.fm), not on the turntable.
                if (entry.listen.streamed) LastfmBadge(size = 14.dp)
                // The record was found by "Riconosci il disco", not put on by hand.
                if (entry.listen.recognized) {
                    Icon(Icons.Rounded.Mic, stringResource(Res.string.feature_listeningstats_recognized), Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                }
                Text(
                    "$whenText · ${stringResource(if (half) CoreUiRes.string.core_ui_listen_half else CoreUiRes.string.core_ui_listen_full)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The record on the turntable right now: it becomes a listen when it ends or is stopped. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PlayingRow(playing: NowPlaying, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val remaining by rememberRemainingMs(playing)
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).combinedClickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CatalogImage(playing.coverPath, null, Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(playing.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                playing.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                VinylDisc(Modifier.size(14.dp), labelColor = MaterialTheme.colorScheme.primary, spinning = true)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(CoreUiRes.string.core_ui_playing_now, formatRemaining(remaining)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (playing.recognized) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.Mic, stringResource(Res.string.feature_listeningstats_recognized), Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
