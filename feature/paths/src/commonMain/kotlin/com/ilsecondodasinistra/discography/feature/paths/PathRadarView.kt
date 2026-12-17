package com.ilsecondodasinistra.discography.feature.paths

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.PathFilter
import com.ilsecondodasinistra.discography.core.model.PathRadar
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.core.ui.RadarCanvas
import com.ilsecondodasinistra.discography.core.ui.RadarLabels
import com.ilsecondodasinistra.discography.core.ui.RadarLegend
import com.ilsecondodasinistra.discography.core.ui.radarKindLabel
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/** The slider that widens or narrows the orbit, with the count of records it holds. */
@Composable
internal fun OrbitSlider(radar: PathRadar, orbit: Int, onPreview: (Int) -> Unit, onSet: (Int) -> Unit) {
    Slider(
        value = orbit / PathFilter.ORBIT_FULL.toFloat(),
        onValueChange = { onPreview((it * PathFilter.ORBIT_FULL).toInt().coerceIn(0, PathFilter.ORBIT_FULL)) },
        onValueChangeFinished = { onSet(orbit) },
        modifier = Modifier.padding(horizontal = 20.dp),
    )
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Text(stringResource(Res.string.feature_paths_radar_narrow), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(stringResource(Res.string.feature_paths_radar_count, radar.insideCount, radar.ships.size), style = MaterialTheme.typography.labelMedium)
        Text(stringResource(Res.string.feature_paths_radar_wide), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

/** The titles / covers switch of the radar. */
@Composable
internal fun RadarLabelsChips(covers: Boolean, onCovers: (Boolean) -> Unit) {
    Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(!covers, { onCovers(false) }, { Text(stringResource(Res.string.feature_paths_radar_titles)) })
        FilterChip(covers, { onCovers(true) }, { Text(stringResource(Res.string.feature_paths_radar_covers)) })
    }
}

/** The small card under a tapped ship of the path screen's radar. */
@Composable
internal fun ShipCard(radar: PathRadar, id: Long, records: Map<Long, RecordSummary>) {
    val ship = radar.ships.firstOrNull { it.releaseId == id } ?: return
    val record = records[id] ?: return
    Surface(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            CatalogImage(record.cover?.thumbPath, null, Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)))
            Column(Modifier.padding(start = 12.dp)) {
                Text(record.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${record.artist} · ${radarKindLabel(ship.sector)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The radar of the path screen: the first record at the center and the orbit the whole path has to stay in. */
@Composable
internal fun RadarCard(radar: PathRadar?, orbit: Int, records: Map<Long, RecordSummary>, onPreview: (Int) -> Unit, onSet: (Int) -> Unit) {
    if (radar == null) return
    var covers by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    Text(stringResource(Res.string.feature_paths_radar), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp))
    Text(
        stringResource(Res.string.feature_paths_radar_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp),
    )
    RadarLabelsChips(covers) { covers = it }
    RadarCanvas(
        radar, records, Modifier.padding(horizontal = 12.dp),
        labels = if (covers) RadarLabels.Covers else RadarLabels.Titles,
        selected = selected, onSelect = { selected = it },
    )
    RadarLegend(Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
    Text(
        stringResource(Res.string.feature_paths_radar_zoom_hint),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp),
    )
    OrbitSlider(radar, orbit, onPreview, onSet)
    selected?.let { ShipCard(radar, it, records) }
}
