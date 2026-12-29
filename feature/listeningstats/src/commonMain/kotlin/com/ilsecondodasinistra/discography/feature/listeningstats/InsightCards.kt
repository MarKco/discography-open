package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_years
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_year_totals
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_year_title
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_year_records
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_year_record
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_year_previous
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_year_next
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_year_decade
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_year_artist
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_scope_week
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_scope_today
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_scope_month
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_never_listened
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_months
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_listened_years_ago
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_last_listen
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_forgotten_more
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_forgotten
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_first_listen_years_ago
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_decade_2000
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_decade
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_days
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_curiosity_streak
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_curiosity_share
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_curiosity_never
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_curiosity_most_listened
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_curiosity_hours
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_curiosity_hours_streaming
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_curiosity_decade
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_curiosity_artist
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_curiosities
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_anniversaries
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_open
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_story_other
import com.ilsecondodasinistra.discography.core.model.StorySpan
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.Anniversaries
import com.ilsecondodasinistra.discography.core.model.Anniversary
import com.ilsecondodasinistra.discography.core.model.AnniversaryScope
import com.ilsecondodasinistra.discography.core.model.ForgottenRecord
import com.ilsecondodasinistra.discography.core.model.ListeningCuriosity
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.formatHours
import com.ilsecondodasinistra.discography.core.ui.formatListenWeight
import com.ilsecondodasinistra.discography.core.ui.listenCountText
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Records never listened, or not for the longest time: a few covers, "Altri" shows others. */
@Composable
internal fun ForgottenCard(
    items: List<ForgottenRecord>,
    total: Int,
    today: LocalDate,
    onMore: () -> Unit,
    onRecordClick: (String) -> Unit,
) {
    if (items.isEmpty()) return
    Card("forgotten", stringResource(Res.string.feature_listeningstats_forgotten)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEach { item ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { onRecordClick(item.record.key) }) {
                    RecordCover(item.record.cover, item.record.title, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)), thumbnail = true)
                    Spacer(Modifier.height(6.dp))
                    Text(item.record.title, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        item.lastListen?.let { stringResource(Res.string.feature_listeningstats_last_listen, elapsedText(it, today)) }
                            ?: stringResource(Res.string.feature_listeningstats_never_listened),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
            // Keeps the covers the same size when fewer than a full row are left.
            repeat((FORGOTTEN_SLOTS - items.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
        }
        if (total > items.size) {
            TextButton(onClick = onMore, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(Res.string.feature_listeningstats_forgotten_more))
            }
        }
    }
}

private const val FORGOTTEN_SLOTS = 4

/** "Il tuo 2026 in vinile", with arrows to the years that have listens. */
@Composable
internal fun YearCard(year: YearInVinyl, onYear: (Int) -> Unit, onRecordClick: (String) -> Unit, onStory: (StorySpan) -> Unit, onOtherSpan: () -> Unit) {
    val older = year.years.filter { it < year.year }.maxOrNull()
    val newer = year.years.filter { it > year.year }.minOrNull()
    Card("year", stringResource(Res.string.feature_listeningstats_year_title, year.year)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { older?.let(onYear) }, enabled = older != null) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(Res.string.feature_listeningstats_year_previous))
            }
            Text("${year.year}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
            IconButton(onClick = { newer?.let(onYear) }, enabled = newer != null) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(Res.string.feature_listeningstats_year_next))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.feature_listeningstats_year_totals, listenCountText(year.kpis.listens), formatHours(year.kpis.hours)),
            style = MaterialTheme.typography.titleMedium,
        )
        Detail(stringResource(Res.string.feature_listeningstats_year_records, year.kpis.records))
        year.topArtist?.let { Detail(stringResource(Res.string.feature_listeningstats_year_artist, it)) }
        year.decade?.let { Detail(stringResource(Res.string.feature_listeningstats_year_decade, decadeText(it))) }
        if (year.hasStory) {
            Spacer(Modifier.height(12.dp))
            // The second button goes under the first where the two don't fit side by side.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onStory(StorySpan.Year(year.year)) }) {
                    Icon(Icons.Rounded.AutoStories, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.feature_listeningstats_story_open))
                }
                TextButton(onClick = onOtherSpan) { Text(stringResource(Res.string.feature_listeningstats_story_other)) }
            }
        }
        year.topRecord?.let { top ->
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(Res.string.feature_listeningstats_year_record),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            RecordRow(null, top, listenCountText(top.listens)) { onRecordClick(top.record.key) }
        }
    }
}

@Composable
private fun Detail(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
}

/** Facts about the whole history; the ones about a record or an artist open it. */
@Composable
internal fun CuriositiesCard(
    items: List<ListeningCuriosity>,
    today: LocalDate,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
) {
    if (items.isEmpty()) return
    val marks = LocalStreamingMarks.current
    val streaming = marks.shown && marks.isOn("curiosities")
    Card("curiosities", stringResource(Res.string.feature_listeningstats_curiosities)) {
        items.forEach { item ->
            val action: (() -> Unit)? = when (item) {
                is ListeningCuriosity.MostListened -> { { onRecordClick(item.record.key) } }
                is ListeningCuriosity.NeverListened -> { { onRecordClick(item.record.key) } }
                is ListeningCuriosity.TopArtist -> item.artist.id.takeIf { it != 0L }?.let { id -> { onArtistClick(id) } }
                else -> null
            }
            Text(
                curiosityText(item, today, streaming),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .then(if (action != null) Modifier.clickable(onClick = action) else Modifier)
                    .padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun curiosityText(item: ListeningCuriosity, today: LocalDate, streaming: Boolean): String = when (item) {
    is ListeningCuriosity.MostListened ->
        stringResource(Res.string.feature_listeningstats_curiosity_most_listened, item.record.title, listenCountText(item.listens))
    // The hours are those of the figures of the card: with Last.fm in them they are not only the vinyls'.
    is ListeningCuriosity.Hours -> stringResource(
        if (streaming) Res.string.feature_listeningstats_curiosity_hours_streaming else Res.string.feature_listeningstats_curiosity_hours,
        formatHours(item.hours),
    )
    is ListeningCuriosity.TopArtist ->
        stringResource(Res.string.feature_listeningstats_curiosity_artist, item.artist.name, listenCountText(item.listens))
    is ListeningCuriosity.TopDecade -> stringResource(Res.string.feature_listeningstats_curiosity_decade, decadeText(item.decade))
    is ListeningCuriosity.BestStreak -> pluralStringResource(Res.plurals.feature_listeningstats_curiosity_streak, item.days, item.days)
    is ListeningCuriosity.CollectionShare -> stringResource(Res.string.feature_listeningstats_curiosity_share, item.percent)
    is ListeningCuriosity.NeverListened ->
        stringResource(Res.string.feature_listeningstats_curiosity_never, item.record.title, elapsedText(item.since, today))
}

/** "Lo mettevi su N anni fa": listening anniversaries of today, this week or this month. */
@Composable
internal fun AnniversariesCard(anniversaries: Anniversaries, onRecordClick: (String) -> Unit) {
    val scope = stringResource(
        when (anniversaries.scope) {
            AnniversaryScope.Today -> Res.string.feature_listeningstats_scope_today
            AnniversaryScope.Week -> Res.string.feature_listeningstats_scope_week
            AnniversaryScope.Month -> Res.string.feature_listeningstats_scope_month
        },
    )
    // Only the turntable's listens: "Lo mettevi su N anni fa" is about records put on, not about what was streamed.
    Card("anniversaries", stringResource(Res.string.feature_listeningstats_anniversaries, scope), includesStreaming = false) {
        anniversaries.items.forEach { item ->
            val record: RecordSummary = item.record
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onRecordClick(record.key) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RecordCover(record.cover, null, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)), thumbnail = true)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(record.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        record.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    when (item) {
                        is Anniversary.FirstListen -> pluralStringResource(Res.plurals.feature_listeningstats_first_listen_years_ago, item.yearsAgo, item.yearsAgo)
                        else -> pluralStringResource(Res.plurals.feature_listeningstats_listened_years_ago, item.yearsAgo, item.yearsAgo)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** "3 giorni", "14 mesi", "2 anni". */
@Composable
private fun elapsedText(from: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(from, today).toInt()
    val months = ChronoUnit.MONTHS.between(from, today).toInt()
    return when {
        months < 1 -> pluralStringResource(Res.plurals.feature_listeningstats_days, days.coerceAtLeast(0), days.coerceAtLeast(0))
        months < 24 -> pluralStringResource(Res.plurals.feature_listeningstats_months, months, months)
        else -> ChronoUnit.YEARS.between(from, today).toInt().let { pluralStringResource(Res.plurals.feature_listeningstats_years, it, it) }
    }
}

@Composable
internal fun decadeText(decade: Int): String =
    if (decade >= 2000) stringResource(Res.string.feature_listeningstats_decade_2000, decade)
    else stringResource(Res.string.feature_listeningstats_decade, (decade % 100).toString().padStart(2, '0'))
