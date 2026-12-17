package com.ilsecondodasinistra.discography.feature.listeningstats

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.RecordStat
import com.ilsecondodasinistra.discography.core.model.StatsMeasure
import com.ilsecondodasinistra.discography.core.model.StreamVersus
import com.ilsecondodasinistra.discography.core.model.StreamedFirst
import com.ilsecondodasinistra.discography.core.ui.charts.ChartBar
import com.ilsecondodasinistra.discography.core.ui.formatHours
import com.ilsecondodasinistra.discography.core.ui.listenCountText
import com.ilsecondodasinistra.discography.core.ui.charts.HorizontalBars
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_stream_estimated
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_stream_only
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_stream_only_hint
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_stream_streaming
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_stream_versus
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_stream_versus_listens
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_stream_versus_share
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_stream_vinyl
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_streamed_first
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_streamed_first_hint
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_streamed_first_row
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

private val day = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
}

/** The same period on the turntable and in Last.fm: time as two bars, listens under them, and the share of the time that was vinyl. */
@Composable
internal fun StreamVersusCard(versus: StreamVersus, accent: Color) {
    Card("streamVersus", stringResource(Res.string.feature_listeningstats_stream_versus), toggleable = false) {
        val vinyl = versus.vinylSeconds / 3600f
        val stream = versus.streamSeconds / 3600f
        val estimate = if (versus.estimated) "≈ " else ""
        HorizontalBars(
            bars = listOf(
                ChartBar(stringResource(Res.string.feature_listeningstats_stream_vinyl), vinyl, formatHours(vinyl)),
                ChartBar(stringResource(Res.string.feature_listeningstats_stream_streaming), stream, estimate + formatHours(stream)),
            ),
            color = accent,
        )
        Text(
            stringResource(Res.string.feature_listeningstats_stream_versus_listens, listenCountText(versus.vinylListens), listenCountText(versus.streamListens)),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
        versus.vinylShare?.let {
            Text(
                stringResource(Res.string.feature_listeningstats_stream_versus_share, (it * 100).roundToInt()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (versus.estimated) {
            Text(
                stringResource(Res.string.feature_listeningstats_stream_estimated),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** The albums of the period that are in Last.fm and not in the collection, most listened first. */
@Composable
internal fun StreamOnlyCard(records: List<RecordStat>, measure: StatsMeasure, onRecordClick: (String) -> Unit) {
    if (records.isEmpty()) return
    Card("streamOnly", stringResource(Res.string.feature_listeningstats_stream_only), toggleable = false) {
        Hint(stringResource(Res.string.feature_listeningstats_stream_only_hint))
        records.forEachIndexed { index, stat ->
            RecordRow(index + 1, stat, valueText(measure, stat.value(measure))) { onRecordClick(stat.record.key) }
        }
    }
}

/** Records of the collection that were already in the listening history long before they were added. */
@Composable
internal fun StreamedFirstCard(items: List<StreamedFirst>, onRecordClick: (String) -> Unit) {
    if (items.isEmpty()) return
    Card("streamedFirst", stringResource(Res.string.feature_listeningstats_streamed_first), toggleable = false) {
        Hint(stringResource(Res.string.feature_listeningstats_streamed_first_hint))
        items.forEach { item ->
            RecordRow(
                position = null,
                stat = RecordStat(item.record, 0f, 0f),
                value = "",
                caption = stringResource(Res.string.feature_listeningstats_streamed_first_row, day.format(item.firstStream), day.format(item.added)),
                onClick = { onRecordClick(item.record.key) },
            )
        }
    }
}
