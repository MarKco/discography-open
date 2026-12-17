package com.ilsecondodasinistra.discography.feature.artist

import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_decades
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_decade_short
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_decade_records
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_decade_2000
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.feature_artist_decade
import com.ilsecondodasinistra.discography.feature.artist.generated.resources.Res
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.designsystem.theme.OverlineStyle
import com.ilsecondodasinistra.discography.core.model.ArtistAppearance
import com.ilsecondodasinistra.discography.core.ui.charts.ChartColumn
import com.ilsecondodasinistra.discography.core.ui.charts.ColumnChart

/** Records of the artist (as main artist) per decade, with the empty decades in between; nothing without years. */
@Composable
internal fun ArtistDecadesCard(asMainArtist: List<ArtistAppearance>) {
    val counts = asMainArtist.distinctBy { it.record.key }.mapNotNull { it.record.decade }.groupingBy { it }.eachCount()
    if (counts.isEmpty()) return
    val accent = MaterialTheme.colorScheme.primary
    val columns = (counts.keys.min()..counts.keys.max() step 10).map { decade ->
        val count = counts[decade] ?: 0
        val name = if (decade >= 2000) stringResource(Res.string.feature_artist_decade_2000, decade)
        else stringResource(Res.string.feature_artist_decade, (decade % 100).toString().padStart(2, '0'))
        ChartColumn(
            label = stringResource(Res.string.feature_artist_decade_short, (decade % 100).toString().padStart(2, '0')),
            value = count.toFloat(),
            detail = name + " · " + pluralStringResource(Res.plurals.feature_artist_decade_records, count, count),
        )
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(Res.string.feature_artist_decades).uppercase(), style = OverlineStyle, color = accent)
            Spacer(Modifier.height(16.dp))
            ColumnChart(columns = columns, color = accent, columnWidth = 40.dp)
        }
    }
}
