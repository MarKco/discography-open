package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_nationality_unknown
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_nationality_note
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_nationality_mixed
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_nationality_italian
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_nationality_foreign
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_nationality_compare
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_nationality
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
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.model.NationalitySlice
import com.ilsecondodasinistra.discography.core.model.RecordStat
import com.ilsecondodasinistra.discography.core.model.italianShare
import com.ilsecondodasinistra.discography.core.ui.SegmentedChoice
import com.ilsecondodasinistra.discography.core.ui.charts.nationalityColor
import kotlin.math.roundToInt

/**
 * Italians and foreigners among the records listened to in the period (counted one each or by their listens) next to the whole
 * [collection], with how far the share of Italian records is from it. A tap on a slice lists its records.
 */
@Composable
internal fun NationalityCard(
    collection: List<NationalitySlice>,
    records: List<NationalitySlice>,
    listens: List<NationalitySlice>,
    open: (String, List<RecordStat>) -> Unit,
) {
    if (records.isEmpty()) return
    var byListens by rememberSaveable { mutableStateOf(false) }
    val shown = if (byListens) listens else records
    val scheme = MaterialTheme.colorScheme
    val rows = Nationality.entries.map { nationality ->
        val inCollection = collection.firstOrNull { it.nationality == nationality }
        val listened = shown.firstOrNull { it.nationality == nationality }
        ComparisonRow(
            label = stringResource(
                when (nationality) {
                    Nationality.Italian -> Res.string.feature_listeningstats_nationality_italian
                    Nationality.Foreign -> Res.string.feature_listeningstats_nationality_foreign
                    Nationality.Mixed -> Res.string.feature_listeningstats_nationality_mixed
                    Nationality.Unknown -> Res.string.feature_listeningstats_nationality_unknown
                },
            ),
            color = nationalityColor(nationality, scheme),
            collection = inCollection?.value ?: 0f,
            listened = listened?.value ?: 0f,
            collectionRecords = inCollection?.records.orEmpty(),
            listenedRecords = listened?.records.orEmpty(),
        )
    }
    Card("nationality", stringResource(Res.string.feature_listeningstats_nationality), defaultCollapsed = false) {
        SegmentedChoice(
            listOf(false to Res.string.feature_listeningstats_by_records, true to Res.string.feature_listeningstats_by_listens),
            byListens,
        ) { byListens = it }
        Spacer(Modifier.height(16.dp))
        ShareComparison(rows, byListens, open)
        val mine = italianShare(shown)
        val all = italianShare(collection)
        if (mine != null && all != null) {
            Text(
                stringResource(
                    Res.string.feature_listeningstats_nationality_compare,
                    (mine * 100).roundToInt(), (all * 100).roundToInt(), signedPoints(((mine - all) * 100).roundToInt()),
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Text(
            stringResource(Res.string.feature_listeningstats_nationality_note),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
