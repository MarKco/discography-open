package com.ilsecondodasinistra.discography.feature.artist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.model.Listen
import com.ilsecondodasinistra.discography.core.model.MediaCondition
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.valueFor
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.totalWeight
import com.ilsecondodasinistra.discography.core.model.Artist
import com.ilsecondodasinistra.discography.core.model.ArtistAppearance
import com.ilsecondodasinistra.discography.core.model.Collaborator
import com.ilsecondodasinistra.discography.core.model.RoleStat
import com.ilsecondodasinistra.discography.core.model.artistRoleStats
import com.ilsecondodasinistra.discography.core.model.collaboratorsOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ArtistUiState(
    val loading: Boolean = true,
    val artist: Artist? = null,
    val asMainArtist: List<ArtistAppearance> = emptyList(),
    val inCredits: List<ArtistAppearance> = emptyList(),
    val listening: ArtistListening = ArtistListening(),
    /** Records of the whole collection, to show the artist's share. */
    val collectionSize: Int = 0,
    /** Discogs value and price paid for the copies where the artist is a main artist (null: no copy has the figure). */
    val valueCents: Int? = null,
    val spentCents: Int? = null,
    /** What the artist did on the records of the collection (main artist and credit roles), most records first. */
    val roles: List<RoleStat> = emptyList(),
    /** The people credited alongside them (see [collaboratorsOf]) with the copies they share. */
    val collaborators: List<CollaboratorStat> = emptyList(),
)

/** A [person] who shares the [records] (copies of the shared releases) with the artist. */
data class CollaboratorStat(val person: Collaborator, val records: List<RecordSummary>)

/** Listens of the records where the artist is a main artist; credits are only a total. */
data class ArtistListening(
    val listens: List<Listen> = emptyList(),
    val hours: Float = 0f,
    val top: List<Pair<RecordSummary, Float>> = emptyList(),
    val inCredits: Float = 0f,
)

class ArtistViewModel constructor(
    artistId: Long,
    repository: CollectionRepository,
    listening: ListeningRepository,
    market: MarketRepository,
    purchases: PurchaseRepository,
) : ViewModel() {

    val uiState: StateFlow<ArtistUiState> = combine(
        repository.observeArtist(artistId),
        repository.observeArtistAppearances(artistId),
        listening.observeListens(),
        repository.observeSummaries(),
        combine(
            market.observeHistory(),
            purchases.observeAll(),
            // Who is credited on what, read again when records come or go.
            repository.observeRecordCount().distinctUntilChanged().map { repository.separationLinks() },
        ) { history, byKey, links -> Triple(history, byKey, links) },
    ) { artist, appearances, listens, summaries, (history, byKey, links) ->
        val byRelease = summaries.groupBy { it.releaseId }
        val main = appearances.filter { it.isMainArtist }
        val credits = appearances.filter { !it.isMainArtist }
        ArtistUiState(
            loading = false,
            artist = artist,
            asMainArtist = main,
            inCredits = credits,
            listening = listeningOf(main, credits, listens),
            collectionSize = summaries.size,
            valueCents = main.mapNotNull { a ->
                history[a.record.releaseId]?.lastOrNull()?.valueFor(MediaCondition.fromDiscogs(a.record.mediaCondition))?.cents
            }.takeIf { it.isNotEmpty() }?.sum(),
            spentCents = main.mapNotNull { a ->
                byKey[a.record.key]?.takeIf { it.kind == PurchaseKind.Purchased }?.priceCents
            }.takeIf { it.isNotEmpty() }?.sum(),
            roles = artistRoleStats(appearances),
            collaborators = collaboratorsOf(artistId, links).map { c -> CollaboratorStat(c, c.releaseIds.flatMap { byRelease[it].orEmpty() }) },
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArtistUiState())

    private fun listeningOf(main: List<ArtistAppearance>, credits: List<ArtistAppearance>, listens: List<Listen>): ArtistListening {
        val mainReleases = main.associate { it.record.releaseId to it.record }
        val creditReleases = credits.mapTo(HashSet()) { it.record.releaseId } - mainReleases.keys
        val mainListens = listens.filter { it.releaseId in mainReleases }
        return ArtistListening(
            listens = mainListens,
            hours = mainListens.sumOf { it.listenedMs } / 3_600_000f,
            top = mainListens.groupBy { it.releaseId }
                .map { (id, items) -> mainReleases.getValue(id) to items.totalWeight() }
                .sortedByDescending { it.second }
                .take(3),
            inCredits = listens.filter { it.releaseId in creditReleases }.totalWeight(),
        )
    }
}
