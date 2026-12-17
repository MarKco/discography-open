package com.ilsecondodasinistra.discography.feature.widget.grid

import android.content.Context
import androidx.core.content.edit
import com.ilsecondodasinistra.discography.core.data.RecordQuery
import com.ilsecondodasinistra.discography.core.model.ArtistRef
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.SortField
import com.ilsecondodasinistra.discography.core.model.SortOrder
import com.ilsecondodasinistra.discography.feature.widget.R
import kotlin.random.Random

/** Grid orders; [ascending]/[descending] label the two directions in the config screen (0 = none). */
enum class GridOrder(
    val label: Int,
    val sortField: SortField?,
    val defaultAscending: Boolean = true,
    val ascending: Int = 0,
    val descending: Int = 0,
) {
    Artist(R.string.widget_grid_order_artist, SortField.Artist, ascending = R.string.widget_grid_dir_artist_asc, descending = R.string.widget_grid_dir_artist_desc),
    Year(R.string.widget_grid_order_year, SortField.Year, ascending = R.string.widget_grid_dir_year_asc, descending = R.string.widget_grid_dir_year_desc),
    Added(
        R.string.widget_grid_order_added, SortField.DateAdded, defaultAscending = false,
        ascending = R.string.widget_grid_dir_added_asc, descending = R.string.widget_grid_dir_added_desc,
    ),
    Random(R.string.widget_grid_order_random, sortField = null),
}

/** Per-widget configuration of the cover grid. Empty [artists] = every artist. */
internal data class GridConfig(
    val order: GridOrder = GridOrder.Artist,
    val ascending: Boolean = order.defaultAscending,
    val folder: String = "",
    val artists: Set<Long> = emptySet(),
    val seed: Long = 0,
) {

    /** [mainArtists]: main artists by record key, needed only when [artists] is not empty. */
    fun select(records: List<RecordSummary>, mainArtists: Map<String, List<ArtistRef>>): List<RecordSummary> {
        val selected = records.filter { record ->
            (folder.isEmpty() || record.folder == folder) &&
                (artists.isEmpty() || mainArtists[record.key].orEmpty().any { it.id in artists })
        }
        val field = order.sortField ?: return selected.shuffled(Random(seed))
        return RecordQuery.sort(selected, SortOrder(field, ascending))
    }

    companion object {
        private fun prefs(context: Context) = context.getSharedPreferences("cover_grid_widgets", Context.MODE_PRIVATE)

        /** Null for a widget that was never configured. */
        fun loadOrNull(context: Context, widgetId: Int): GridConfig? {
            val prefs = prefs(context)
            val order = GridOrder.entries.firstOrNull { it.name == prefs.getString("order_$widgetId", null) } ?: return null
            return GridConfig(
                order = order,
                // Widgets configured before the direction existed keep their old (default) order.
                ascending = if (prefs.contains("ascending_$widgetId")) prefs.getBoolean("ascending_$widgetId", true) else order.defaultAscending,
                folder = prefs.getString("folder_$widgetId", "").orEmpty(),
                artists = prefs.getStringSet("artists_$widgetId", null).orEmpty().mapNotNull { it.toLongOrNull() }.toSet(),
                seed = prefs.getLong("seed_$widgetId", 0),
            )
        }

        fun load(context: Context, widgetId: Int): GridConfig = loadOrNull(context, widgetId) ?: GridConfig()

        fun save(context: Context, widgetId: Int, config: GridConfig) = prefs(context).edit {
            putString("order_$widgetId", config.order.name)
            putBoolean("ascending_$widgetId", config.ascending)
            putString("folder_$widgetId", config.folder)
            putStringSet("artists_$widgetId", config.artists.map { it.toString() }.toSet())
            putLong("seed_$widgetId", config.seed)
        }

        fun delete(context: Context, widgetId: Int) = prefs(context).edit {
            remove("order_$widgetId")
            remove("ascending_$widgetId")
            remove("folder_$widgetId")
            remove("artists_$widgetId")
            remove("seed_$widgetId")
        }
    }
}
