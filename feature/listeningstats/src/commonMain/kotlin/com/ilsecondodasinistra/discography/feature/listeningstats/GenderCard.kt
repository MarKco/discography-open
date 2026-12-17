package com.ilsecondodasinistra.discography.feature.listeningstats

import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_gender_unknown
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_gender_records
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_gender_note
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_gender_male
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_gender_listens
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_gender_female
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_gender_compare
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_gender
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
import com.ilsecondodasinistra.discography.core.model.GenderSlice
import com.ilsecondodasinistra.discography.core.model.GenderVerdict
import com.ilsecondodasinistra.discography.core.model.RecordStat
import com.ilsecondodasinistra.discography.core.model.femaleShare
import com.ilsecondodasinistra.discography.core.ui.SegmentedChoice
import kotlin.math.roundToInt

/**
 * The records listened to in the period by the gender of their artists (counted one each or by their listens) next to the whole
 * [collection], as two donuts with one legend. A tap on a slice lists its records.
 */
@Composable
internal fun GenderCard(
    collection: List<GenderSlice>,
    records: List<GenderSlice>,
    listens: List<GenderSlice>,
    open: (String, List<RecordStat>) -> Unit,
) {
    if (records.isEmpty()) return
    var byListens by rememberSaveable { mutableStateOf(false) }
    val shown = if (byListens) listens else records
    val scheme = MaterialTheme.colorScheme
    val rows = GenderVerdict.entries.map { verdict ->
        val inCollection = collection.firstOrNull { it.verdict == verdict }
        val listened = shown.firstOrNull { it.verdict == verdict }
        ComparisonRow(
            label = stringResource(
                when (verdict) {
                    GenderVerdict.Male -> Res.string.feature_listeningstats_gender_male
                    GenderVerdict.Female -> Res.string.feature_listeningstats_gender_female
                    GenderVerdict.Unknown -> Res.string.feature_listeningstats_gender_unknown
                },
            ),
            color = when (verdict) {
                GenderVerdict.Male -> scheme.primary
                GenderVerdict.Female -> scheme.tertiary
                GenderVerdict.Unknown -> scheme.outlineVariant
            },
            collection = inCollection?.value ?: 0f,
            listened = listened?.value ?: 0f,
            collectionRecords = inCollection?.records.orEmpty(),
            listenedRecords = listened?.records.orEmpty(),
        )
    }
    Card("gender", stringResource(Res.string.feature_listeningstats_gender), defaultCollapsed = false) {
        SegmentedChoice(
            listOf(false to Res.string.feature_listeningstats_gender_records, true to Res.string.feature_listeningstats_gender_listens),
            byListens,
        ) { byListens = it }
        Spacer(Modifier.height(16.dp))
        ShareComparison(rows, byListens, open)
        val mine = femaleShare(shown)
        val all = femaleShare(collection)
        if (mine != null && all != null) {
            Text(
                stringResource(
                    Res.string.feature_listeningstats_gender_compare,
                    (mine * 100).roundToInt(), (all * 100).roundToInt(), signedPoints(((mine - all) * 100).roundToInt()),
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Text(
            stringResource(Res.string.feature_listeningstats_gender_note),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
