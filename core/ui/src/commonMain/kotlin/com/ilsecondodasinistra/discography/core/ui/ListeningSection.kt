package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_playing_now
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_never_listened
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_month_detail
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mark_listened
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_mark_half_listened
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listens_show_less
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listens_show_all
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listens_one
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listens_many
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listens_last
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listens
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listen_half
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_listen_full
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_delete_listen
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import com.ilsecondodasinistra.discography.core.model.startTime
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.designsystem.theme.OverlineStyle
import com.ilsecondodasinistra.discography.core.model.Listen
import com.ilsecondodasinistra.discography.core.model.MonthValue
import com.ilsecondodasinistra.discography.core.model.chartWorthy
import com.ilsecondodasinistra.discography.core.model.monthlySeries
import com.ilsecondodasinistra.discography.core.model.totalWeight
import com.ilsecondodasinistra.discography.core.ui.charts.ColumnChart
import com.ilsecondodasinistra.discography.core.ui.charts.ChartColumn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val italian = Locale.ITALIAN
private val rowDate = DateTimeFormatter.ofPattern("EEE d MMM yyyy · HH:mm", italian)
private val shortDate = DateTimeFormatter.ofPattern("d MMM", italian)
private val shortDateYear = DateTimeFormatter.ofPattern("d MMM yyyy", italian)
private val monthLabel = DateTimeFormatter.ofPattern("MMM", italian)
private val monthDetail = DateTimeFormatter.ofPattern("MMM yyyy", italian)

/** "3", "3½", "½". */
fun formatListenWeight(value: Float): String {
    val whole = value.toInt()
    val half = value - whole >= 0.5f
    return when {
        whole == 0 && half -> "½"
        half -> "$whole½"
        else -> "$whole"
    }
}

/** "45 min", "2,5 h", "12 h". */
fun formatHours(hours: Float): String = when {
    hours < 1f -> "${(hours * 60).toInt()} min"
    hours < 10f -> String.format(italian, "%.1f h", hours).replace(",0 h", " h")
    else -> "${hours.toInt()} h"
}

/** "1 ascolto", "3½ ascolti". */
@Composable
fun listenCountText(value: Float): String = stringResource(
    if (value > 0f && value <= 1f) Res.string.core_ui_listens_one else Res.string.core_ui_listens_many,
    formatListenWeight(value),
)

/** "12 ascolti · ultimo 12 set" under the title block; null without listens. */
@Composable
internal fun ListenCounter(listens: List<Listen>, color: Color, onClick: () -> Unit) {
    val last = listens.maxOfOrNull { it.startedAt } ?: return
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(last).atZone(zone).toLocalDate()
    val formatted = date.format(if (date.year == LocalDate.now(zone).year) shortDate else shortDateYear)
    Row(
        Modifier.padding(top = 10.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VinylDisc(Modifier.size(16.dp), labelColor = color)
        Spacer(Modifier.width(6.dp))
        Text(
            "${listenCountText(listens.totalWeight())} · ${stringResource(Res.string.core_ui_listens_last, formatted)}",
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}

/** The "Ascolti" card of the record detail: chart, history (edit / delete with undo), mark as listened. */
@Composable
internal fun ListeningCard(
    recordKey: String,
    releaseId: Long,
    listens: List<Listen>,
    loaded: Boolean,
    colors: CoverColors,
    onDelete: (Listen) -> Unit,
) {
    val actions = LocalNowPlaying.current.actions
    val zone = ZoneId.systemDefault()
    var showAll by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Listen?>(null) }
    // Listens are per release: any copy of it on the turntable counts.
    val playing = LocalNowPlaying.current.nowPlaying?.takeIf { it.releaseId == releaseId }
    CollapsibleCard(
        id = "detail.listening",
        title = stringResource(Res.string.core_ui_listens),
        titleColor = colors.accent,
        trailing = if (listens.isEmpty()) null else {
            { Text(listenCountText(listens.totalWeight()), style = MaterialTheme.typography.labelLarge) }
        },
    ) {
        if (playing != null) {
            val remaining by rememberRemainingMs(playing)
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                VinylDisc(Modifier.size(18.dp), labelColor = colors.accent, spinning = true)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(Res.string.core_ui_playing_now, formatRemaining(remaining)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.accent,
                )
            }
        } else if (loaded && listens.isEmpty()) {
            Text(
                stringResource(Res.string.core_ui_never_listened),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        // Remembered: the cover colors animate, and this section recomposes with them.
        val chartWorthy = remember(listens) { listens.chartWorthy(zone) }
        if (chartWorthy) {
            Spacer(Modifier.height(16.dp))
            MonthlyListensChart(listens, colors.accent)
        }
        if (listens.isNotEmpty()) Spacer(Modifier.height(8.dp))
        val shown = if (showAll) listens else listens.take(VISIBLE_LISTENS)
        shown.forEach { listen ->
            ListenRow(listen, zone, colors.accent, onClick = { editing = listen }, onDelete = { onDelete(listen) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Aligned with the card text despite the buttons' own padding; the buttons wrap when "Mostra tutti" leaves little room.
            FlowRow(
                Modifier.weight(1f).offset(x = (-12).dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { actions.markListened(recordKey) }) {
                    Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.core_ui_mark_listened))
                }
                TextButton(onClick = { actions.markListened(recordKey, half = true) }) {
                    Icon(Icons.Rounded.Contrast, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.core_ui_mark_half_listened))
                }
            }
            if (listens.size > VISIBLE_LISTENS) {
                TextButton(onClick = { showAll = !showAll }) {
                    Text(
                        if (showAll) stringResource(Res.string.core_ui_listens_show_less)
                        else stringResource(Res.string.core_ui_listens_show_all, listens.size),
                    )
                }
            }
        }
    }

    editing?.let { listen ->
        ListenEditSheet(
            listen = listen,
            onDismiss = { editing = null },
            onSave = { actions.update(it); editing = null },
            onDelete = { onDelete(listen); editing = null },
        )
    }
}

@Composable
private fun ListenRow(listen: Listen, zone: ZoneId, accent: Color, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(
                listen.startTime(zone).format(rowDate).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(if (listen.weight >= 1f) Res.string.core_ui_listen_full else Res.string.core_ui_listen_half),
                style = MaterialTheme.typography.labelMedium,
                color = if (listen.weight >= 1f) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(Res.string.core_ui_delete_listen),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Listens per month from the first one to today (record detail, artist page). */
@Composable
fun MonthlyListensChart(listens: List<Listen>, color: Color, modifier: Modifier = Modifier) {
    val zone = ZoneId.systemDefault()
    val series = remember(listens) { listens.monthlySeries(zone, LocalDate.now(zone)) }
    ColumnChart(columns = monthColumns(series), color = color, modifier = modifier)
}

@Composable
private fun monthColumns(series: List<MonthValue>): List<ChartColumn> = series.mapIndexed { index, month ->
    ChartColumn(
        label = month.month.format(monthLabel),
        value = month.value,
        detail = stringResource(Res.string.core_ui_month_detail, month.month.format(monthDetail), listenCountText(month.value)),
        marker = if (index == 0 || month.month.monthValue == 1) "${month.month.year}" else null,
    )
}

private const val VISIBLE_LISTENS = 3
