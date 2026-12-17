package com.ilsecondodasinistra.discography.feature.artist

import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_share_small
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_share_percent
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_share_of
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_collection_share
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.Res
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.theme.OverlineStyle
import com.ilsecondodasinistra.discography.core.ui.charts.WaffleChart
import kotlin.math.roundToInt

/** How much of the collection the artist takes: a 10 × 10 waffle, one square per 1 % of the records. */
@Composable
internal fun ArtistCollectionCard(records: Int, collectionSize: Int) {
    if (records == 0 || collectionSize == 0) return
    val share = records.toFloat() / collectionSize
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(Res.string.feature_artist_collection_share).uppercase(), style = OverlineStyle, color = accent)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                WaffleChart(
                    share = share,
                    color = accent,
                    emptyColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (share < 0.01f) stringResource(Res.string.feature_artist_share_small)
                        else stringResource(Res.string.feature_artist_share_percent, (share * 100).roundToInt()),
                        style = MaterialTheme.typography.displaySmall,
                        color = accent,
                    )
                    Text(
                        pluralStringResource(Res.plurals.feature_artist_share_of, records, records, collectionSize),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
