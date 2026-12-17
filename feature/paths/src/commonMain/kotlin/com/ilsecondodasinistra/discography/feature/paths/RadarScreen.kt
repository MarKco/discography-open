package com.ilsecondodasinistra.discography.feature.paths

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.model.RadarLink
import com.ilsecondodasinistra.discography.core.model.RadarSector
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.core.ui.RadarCanvas
import com.ilsecondodasinistra.discography.core.ui.RadarLabels
import com.ilsecondodasinistra.discography.core.ui.RadarLegend
import com.ilsecondodasinistra.discography.core.ui.radarKindColor
import com.ilsecondodasinistra.discography.core.ui.radarKindLabel
import com.ilsecondodasinistra.discography.feature.paths.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** The radar of one record full screen: look around, tap a record to see what links it, long press to move the center, start a path from here. */
@Composable
internal fun RadarScreen(
    viewModel: RadarViewModel,
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
    onStartPath: (release: Long, orbit: Int) -> Unit,
    onOpenPath: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var covers by rememberSaveable { mutableStateOf(false) }
    val center = state.trail.lastOrNull()?.let { state.records[it] }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp)
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp),
        ) {
            Text(stringResource(Res.string.feature_paths_radar), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 20.dp))
            center?.let {
                Text(
                    stringResource(Res.string.feature_paths_radar_around, it.title, it.artist),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            val radar = state.radar
            if (state.loading || radar == null) {
                Row(Modifier.fillMaxWidth().padding(32.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(stringResource(Res.string.feature_paths_loading), Modifier.padding(start = 12.dp))
                }
            } else {
                if (state.trail.size > 1) Trail(state.trail, state.records, viewModel::goTo)
                RadarLabelsChips(covers) { covers = it }
                RadarCanvas(
                    radar, state.records, Modifier.padding(horizontal = 12.dp),
                    labels = if (covers) RadarLabels.Covers else RadarLabels.Titles,
                    selected = state.selected, onSelect = viewModel::select, onLongPress = viewModel::recenter,
                )
                RadarLegend(Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
                Text(
                    stringResource(Res.string.feature_paths_radar_full_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                OrbitSlider(radar, state.orbit, viewModel::setOrbit, viewModel::setOrbit)
                val picked = state.selected?.let { state.records[it] }
                if (picked != null) {
                    PickedCard(picked, state.link, state.closeness, center, onOpen = { onRecordClick(picked.key) }, onRecenter = { viewModel.recenter(picked.releaseId) })
                } else if (radar.ships.isEmpty()) {
                    Text(stringResource(Res.string.feature_paths_radar_nothing), Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { state.trail.lastOrNull()?.let { onStartPath(it, state.orbit) } }) {
                        Icon(Icons.Rounded.Route, null, Modifier.size(18.dp))
                        Text(stringResource(Res.string.feature_paths_radar_path_here), Modifier.padding(start = 8.dp))
                    }
                    if (state.trail.size > 1) {
                        OutlinedButton(onClick = { viewModel.saveTrail(onOpenPath) }) { Text(stringResource(Res.string.feature_paths_radar_save_trail, state.trail.size)) }
                    }
                }
            }
        }
        IconButton(
            onClick = onBack,
            modifier = Modifier.padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp, start = 8.dp),
        ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_paths_back)) }
    }
}

/** The records the radar has been centered on: tap one to go back to it. */
@Composable
private fun Trail(trail: List<Long>, records: Map<Long, RecordSummary>, onGoTo: (Int) -> Unit) {
    Text(stringResource(Res.string.feature_paths_radar_trail), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 20.dp, top = 8.dp))
    LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(trail) { i, id ->
            val last = i == trail.lastIndex
            CatalogImage(
                records[id]?.cover?.thumbPath, null,
                Modifier.size(if (last) 48.dp else 40.dp).clip(CircleShape)
                    .border(if (last) 2.5.dp else 1.dp, if (last) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clickable(enabled = !last) { onGoTo(i) },
            )
        }
    }
}

/** What links the tapped record to the center: how near it is, the kinds of closeness and the links a path could follow. */
@Composable
private fun PickedCard(record: RecordSummary, link: RadarLink?, closeness: Double, center: RecordSummary?, onOpen: () -> Unit, onRecenter: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CatalogImage(record.cover?.thumbPath, null, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(record.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(record.artist, record.originalYear?.toString()).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(stringResource(Res.string.feature_paths_radar_closeness, (closeness * 100).roundToInt()), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            if (link != null) {
                val top = link.parts.values.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    RadarSector.entries.filter { (link.parts[it] ?: 0.0) > 0.0 }.forEach { kind ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(radarKindLabel(kind), Modifier.padding(end = 8.dp).size(width = 72.dp, height = 18.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                Box(Modifier.fillMaxWidth(((link.parts.getValue(kind)) / top).toFloat().coerceIn(0.04f, 1f)).height(6.dp).clip(CircleShape).background(radarKindColor(kind)))
                            }
                        }
                    }
                }
                if (link.reasons.isEmpty()) {
                    Text(stringResource(Res.string.feature_paths_radar_no_link), Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        link.reasons.take(4).forEach { reason -> Text(reasonText(reason, center?.title, record.title), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onOpen) { Text(stringResource(Res.string.feature_paths_radar_open)) }
                OutlinedButton(onClick = onRecenter) { Text(stringResource(Res.string.feature_paths_radar_recenter)) }
            }
        }
    }
}
