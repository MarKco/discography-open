package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.PathRadar
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/** What the radar of a record is drawn from: the ships ([radar]) and the records they stand for. */
class RadarData(val radar: PathRadar, val records: Map<Long, RecordSummary>)

/**
 * The radar of a record for pages that can't know the paths feature: [load] works it out (null while the data isn't ready), [open] goes to the full-screen
 * radar of a record. Provided at the root, so no page threads a callback.
 */
class RadarLinks(val load: suspend (releaseId: Long) -> RadarData?, val open: (releaseId: Long) -> Unit)

val LocalRadarLinks = staticCompositionLocalOf<RadarLinks?> { null }

/** Ships shown in the small radar of the detail: enough to see how the neighbours are spread without drowning the picture. */
private const val MINI_SHIPS = 40

/** The detail's card "Dischi vicini": the radar of this record in small, a tap opens it full screen. Nothing is drawn without [LocalRadarLinks]. */
@Composable
internal fun RadarMiniCard(releaseId: Long, colors: CoverColors) {
    val links = LocalRadarLinks.current ?: return
    var data by remember(releaseId) { mutableStateOf<RadarData?>(null) }
    var loaded by remember(releaseId) { mutableStateOf(false) }
    LaunchedEffect(releaseId) {
        data = links.load(releaseId)
        loaded = true
    }
    CollapsibleCard("detail.radar", stringResource(Res.string.core_ui_radar_title), titleColor = colors.accent) {
        val ready = data
        when {
            ready != null && ready.radar.ships.isNotEmpty() -> {
                val small = remember(ready) { PathRadar(ready.radar.center, ready.radar.ships, PathRadar.orbitFor(ready.radar.ships.size, MINI_SHIPS)) }
                Column {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        RadarCanvas(
                            small, ready.records, Modifier.widthIn(max = 320.dp).clip(RoundedCornerShape(24.dp)).clickable { links.open(releaseId) },
                            labels = RadarLabels.None, interactive = false,
                        )
                    }
                    Text(
                        stringResource(Res.string.core_ui_radar_hint, ready.radar.ships.size),
                        Modifier.padding(top = 10.dp).clickable { links.open(releaseId) },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    RadarLegend(Modifier.padding(top = 8.dp))
                }
            }
            loaded -> Text(stringResource(Res.string.core_ui_radar_none), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.padding(4.dp), strokeWidth = 2.dp)
                Text(stringResource(Res.string.core_ui_radar_loading), Modifier.padding(top = 56.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
