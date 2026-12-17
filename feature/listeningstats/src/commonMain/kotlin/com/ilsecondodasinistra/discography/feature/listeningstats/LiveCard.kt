package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_live_studio
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_live_partial
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_live_note
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_live_live
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_live_compare
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_live
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_by_records
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_by_listens
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.LiveSlice
import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.model.RecordStat
import com.ilsecondodasinistra.discography.core.model.liveShare
import com.ilsecondodasinistra.discography.core.ui.SegmentedChoice
import kotlin.math.roundToInt

/**
 * Live, partly live and studio records among the ones listened to in the period (counted one each or by their listens) next to the whole
 * [collection], with how far the share of live records is from it. A tap on a slice lists its records.
 */
@Composable
internal fun LiveCard(
    collection: List<LiveSlice>,
    records: List<LiveSlice>,
    listens: List<LiveSlice>,
    open: (String, List<RecordStat>) -> Unit,
) {
    if (records.isEmpty()) return
    var byListens by rememberSaveable { mutableStateOf(false) }
    val shown = if (byListens) listens else records
    val scheme = MaterialTheme.colorScheme
    val rows = LiveState.entries.map { live ->
        val inCollection = collection.firstOrNull { it.live == live }
        val listened = shown.firstOrNull { it.live == live }
        ComparisonRow(
            label = stringResource(
                when (live) {
                    LiveState.Live -> Res.string.feature_listeningstats_live_live
                    LiveState.Partial -> Res.string.feature_listeningstats_live_partial
                    LiveState.None -> Res.string.feature_listeningstats_live_studio
                },
            ),
            color = when (live) {
                LiveState.Live -> scheme.tertiary
                LiveState.Partial -> scheme.secondary
                LiveState.None -> scheme.outlineVariant
            },
            collection = inCollection?.value ?: 0f,
            listened = listened?.value ?: 0f,
            collectionRecords = inCollection?.records.orEmpty(),
            listenedRecords = listened?.records.orEmpty(),
        )
    }
    Card("live", stringResource(Res.string.feature_listeningstats_live), defaultCollapsed = false) {
        SegmentedChoice(
            listOf(false to Res.string.feature_listeningstats_by_records, true to Res.string.feature_listeningstats_by_listens),
            byListens,
        ) { byListens = it }
        Spacer(Modifier.height(16.dp))
        ShareComparison(rows, byListens, open)
        val mine = liveShare(shown)
        val all = liveShare(collection)
        if (mine != null && all != null) {
            Text(
                stringResource(
                    Res.string.feature_listeningstats_live_compare,
                    (mine * 100).roundToInt(), (all * 100).roundToInt(), signedPoints(((mine - all) * 100).roundToInt()),
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Text(
            stringResource(Res.string.feature_listeningstats_live_note),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
