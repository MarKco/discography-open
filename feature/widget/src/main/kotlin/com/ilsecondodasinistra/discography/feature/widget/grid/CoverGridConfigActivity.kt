package com.ilsecondodasinistra.discography.feature.widget.grid

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.data.RecordQuery
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylLogo
import com.ilsecondodasinistra.discography.core.designsystem.theme.DiscographyTheme
import com.ilsecondodasinistra.discography.core.model.ArtistRef
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.SectionTitle
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.allRecords
import com.ilsecondodasinistra.discography.feature.widget.widgetRepository

/** Shown when the grid widget is added (or reconfigured): order, direction, folder and artists. */
class CoverGridConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_CANCELED, result)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setContent {
            DiscographyTheme {
                val current = remember { GridConfig.loadOrNull(this, appWidgetId) }
                var order by remember { mutableStateOf(current?.order ?: GridOrder.Artist) }
                var ascending by remember { mutableStateOf(current?.ascending ?: order.defaultAscending) }
                var folder by remember { mutableStateOf(current?.folder.orEmpty()) }
                var artists by remember { mutableStateOf(current?.artists.orEmpty()) }
                var artistQuery by remember { mutableStateOf("") }
                val selectOrder = { option: GridOrder ->
                    if (option != order) ascending = option.defaultAscending
                    order = option
                }
                val data by produceState<ConfigData?>(null) {
                    value = ConfigData(allRecords(), widgetRepository().mainArtistsByRecord())
                }
                val folders = remember(data) {
                    data?.records.orEmpty().map { it.folder }.filter { it.isNotBlank() }
                        .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
                }
                val folderArtists = remember(data, folder) { data?.artistsIn(folder).orEmpty() }
                // Artists missing from the chosen folder would leave the grid empty: deselect them.
                LaunchedEffect(folderArtists) {
                    if (data != null) artists = artists.filterTo(mutableSetOf()) { id -> folderArtists.any { it.artist.id == id } }
                }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
                        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                            VinylLogo(size = 36.dp)
                            Text(
                                stringResource(R.string.widget_grid_config_title),
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                        SectionTitle(stringResource(R.string.widget_grid_config_order))
                        GridOrder.entries.forEach { option ->
                            Row(
                                Modifier.fillMaxWidth().clickable { selectOrder(option) }.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = order == option, onClick = { selectOrder(option) })
                                Text(stringResource(option.label), style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        if (order.sortField != null) {
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                                listOf(true, false).forEachIndexed { index, value ->
                                    SegmentedButton(
                                        selected = ascending == value,
                                        onClick = { ascending = value },
                                        shape = SegmentedButtonDefaults.itemShape(index, count = 2),
                                    ) { Text(stringResource(if (value) order.ascending else order.descending), maxLines = 1) }
                                }
                            }
                        }
                        SectionTitle(stringResource(R.string.widget_grid_config_folder))
                        FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = folder.isEmpty(),
                                onClick = { folder = "" },
                                label = { Text(stringResource(R.string.widget_grid_config_all_folders)) },
                            )
                            folders.forEach { name ->
                                FilterChip(selected = folder == name, onClick = { folder = name }, label = { Text(name) })
                            }
                        }
                        SectionTitle(stringResource(R.string.widget_grid_config_artists))
                        OutlinedTextField(
                            value = artistQuery,
                            onValueChange = { artistQuery = it },
                            placeholder = { Text(stringResource(R.string.widget_grid_config_search_artist)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 8.dp),
                        )
                        FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = artists.isEmpty(),
                                onClick = { artists = emptySet() },
                                label = { Text(stringResource(R.string.widget_grid_config_all_artists)) },
                            )
                            // Selected artists stay on top, whatever the search.
                            val (selected, others) = folderArtists.partition { it.artist.id in artists }
                            (selected + others.filter { artistQuery.isBlank() || RecordQuery.matchesText(it.artist.name, artistQuery) })
                                .forEach { (artist, count) ->
                                    FilterChip(
                                        selected = artist.id in artists,
                                        onClick = { artists = if (artist.id in artists) artists - artist.id else artists + artist.id },
                                        label = { Text(stringResource(R.string.widget_grid_config_artist_count, artist.name, count)) },
                                    )
                                }
                        }
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = {
                                val context = this@CoverGridConfigActivity
                                GridConfig.save(context, appWidgetId, GridConfig(order, ascending, folder, artists, seed = System.currentTimeMillis()))
                                CoverGridWidgetProvider.update(context, AppWidgetManager.getInstance(context), appWidgetId)
                                setResult(RESULT_OK, result)
                                finish()
                            },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        ) {
                            Text(stringResource(if (current == null) R.string.widget_grid_config_save else R.string.widget_grid_config_update))
                        }
                    }
                }
            }
        }
    }
}

private data class ArtistCount(val artist: ArtistRef, val count: Int)

private class ConfigData(val records: List<RecordSummary>, private val mainArtists: Map<String, List<ArtistRef>>) {
    /** Main artists of the records in [folder] (all records if empty), alphabetical, "Various" excluded. */
    fun artistsIn(folder: String): List<ArtistCount> =
        records.filter { folder.isEmpty() || it.folder == folder }
            .flatMap { record -> mainArtists[record.key].orEmpty().distinct() }
            .filter { it.name != "Various" }
            .groupingBy { it }.eachCount()
            .map { (artist, count) -> ArtistCount(artist, count) }
            .sortedBy { RecordQuery.artistSortKey(it.artist.name).lowercase() }
}
