package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recent_all
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_recent
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.HistoryEntry
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import java.time.LocalDate
import java.time.ZoneId

/** "Ultimi ascolti": the last few listens (and the record on the turntable), with the way to the whole log. */
@Composable
internal fun RecentListensCard(
    recent: List<HistoryEntry>,
    today: LocalDate,
    onShowAll: () -> Unit,
    onRecordClick: (String) -> Unit,
) {
    val playing = LocalNowPlaying.current.nowPlaying
    if (recent.isEmpty() && playing == null) return
    val zone = ZoneId.systemDefault()
    Card("recent", stringResource(Res.string.feature_listeningstats_recent)) {
        playing?.let { PlayingRow(it) { onRecordClick(it.instanceKey) } }
        recent.forEach { entry ->
            val record = entry.record ?: return@forEach
            HistoryRow(entry, entry.dayAndTimeText(zone, today), onClick = { onRecordClick(record.key) })
        }
        Row {
            // Aligned with the card text despite the button's own padding.
            TextButton(onClick = onShowAll, modifier = Modifier.offset(x = (-12).dp)) {
                Text(stringResource(Res.string.feature_listeningstats_recent_all))
            }
        }
    }
}
