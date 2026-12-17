package com.ilsecondodasinistra.discography.feature.artist

import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_top_records
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_listens_summary
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_listens_credits
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_listens
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listens_last
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res as CoreUiRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.theme.OverlineStyle
import com.ilsecondodasinistra.discography.core.model.chartWorthy
import com.ilsecondodasinistra.discography.core.model.totalWeight
import com.ilsecondodasinistra.discography.core.ui.MonthlyListensChart
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.formatHours
import com.ilsecondodasinistra.discography.core.ui.listenCountText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val shortDate = DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)
private val shortDateYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)

/** "12 ascolti · 9,5 h · ultimo 12 set" under the record count (nothing without listens). */
@Composable
internal fun ArtistListeningSummary(listening: ArtistListening) {
    val last = listening.listens.maxOfOrNull { it.startedAt }
    if (last != null) {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(last).atZone(zone).toLocalDate()
        val formatted = date.format(if (date.year == LocalDate.now(zone).year) shortDate else shortDateYear)
        Text(
            stringResource(
                Res.string.feature_artist_listens_summary,
                listenCountText(listening.listens.totalWeight()),
                formatHours(listening.hours),
                stringResource(CoreUiRes.string.core_ui_listens_last, formatted),
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
    if (listening.inCredits > 0f) {
        Text(
            stringResource(Res.string.feature_artist_listens_credits, listenCountText(listening.inCredits)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Monthly chart (with enough data) and the 3 most listened records of the artist. */
@Composable
internal fun ArtistListeningCard(listening: ArtistListening, onRecordClick: (String) -> Unit) {
    if (listening.listens.isEmpty()) return
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(Res.string.feature_artist_listens).uppercase(), style = OverlineStyle, color = accent)
            if (listening.listens.chartWorthy(ZoneId.systemDefault())) {
                Spacer(Modifier.height(16.dp))
                MonthlyListensChart(listening.listens, accent)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(Res.string.feature_artist_top_records),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            listening.top.forEach { (record, listens) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onRecordClick(record.key) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RecordCover(record.cover, null, Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)), thumbnail = true)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        record.title,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(listenCountText(listens), style = MaterialTheme.typography.labelLarge, color = accent)
                }
            }
        }
    }
}
