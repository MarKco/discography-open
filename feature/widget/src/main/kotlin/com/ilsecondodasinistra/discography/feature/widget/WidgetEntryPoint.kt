package com.ilsecondodasinistra.discography.feature.widget

import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import android.content.Context
import com.ilsecondodasinistra.discography.core.data.CatalogSeeder
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingController
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.ilsecondodasinistra.discography.core.model.ArtistRef
import com.ilsecondodasinistra.discography.core.model.Listen
import kotlinx.coroutines.flow.Flow
import com.ilsecondodasinistra.discography.core.model.ListeningStats
import java.time.LocalDate
import java.time.ZoneId
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import kotlinx.coroutines.flow.first

/** Widgets and workers are not Hilt-injectable: they reach the graph through this entry point. */
internal object WidgetEntryPoint : KoinComponent {
    fun collectionRepository(): CollectionRepository = get()
    fun catalogSeeder(): CatalogSeeder = get()
    fun listeningRepository(): ListeningRepository = get()
    fun nowPlayingController(): NowPlayingController = get()}

private fun Context.entryPoint() = WidgetEntryPoint

internal fun Context.listensFlow(): Flow<List<Listen>> = entryPoint().listeningRepository().observeListens()

internal suspend fun Context.allListens(): List<Listen> = listensFlow().first()

internal fun Context.nowPlayingController(): NowPlayingController = entryPoint().nowPlayingController()

/** Collection data needed to compute listening statistics (loaded once per widget session). */
internal class StatsSource(val records: List<RecordSummary>, val mainArtists: Map<String, List<ArtistRef>>) {
    fun stats(listens: List<Listen>, today: LocalDate = LocalDate.now()) =
        ListeningStats(listens, records, mainArtists, ZoneId.systemDefault(), today)
}

internal suspend fun Context.statsSource(): StatsSource {
    val repository = widgetRepository()
    return StatsSource(repository.observeSummaries().first(), repository.mainArtistsByRecord())
}

/**
 * Listens observed while the widget session is alive: a Glance session doesn't run
 * provideGlance again on update, so data that changes must be collected in the composition.
 */
@Composable
internal fun Context.collectListens(initial: List<Listen>): List<Listen> {
    val listens by remember { listensFlow() }.collectAsState(initial)
    return listens
}

internal suspend fun Context.widgetRepository(): CollectionRepository {
    val entryPoint = WidgetEntryPoint
    // A widget can be added before the app was ever opened.
    entryPoint.catalogSeeder().ensureSeeded()
    return entryPoint.collectionRepository()
}

internal suspend fun Context.allRecords(): List<RecordSummary> = widgetRepository().observeSummaries().first()
