package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.database.ArtistLinkRow
import com.ilsecondodasinistra.discography.core.database.CollectionDao
import com.ilsecondodasinistra.discography.core.database.LiveOverrideDao
import com.ilsecondodasinistra.discography.core.model.Artist
import com.ilsecondodasinistra.discography.core.model.ArtistAppearance
import com.ilsecondodasinistra.discography.core.model.ArtistInfo
import com.ilsecondodasinistra.discography.core.model.ArtistMembers
import com.ilsecondodasinistra.discography.core.model.ArtistRef
import com.ilsecondodasinistra.discography.core.model.ArtistWithCount
import com.ilsecondodasinistra.discography.core.model.GenderVerdict
import com.ilsecondodasinistra.discography.core.model.allCredits
import com.ilsecondodasinistra.discography.core.model.recordGenderVerdict
import com.ilsecondodasinistra.discography.core.data.listening.RecordDuration
import com.ilsecondodasinistra.discography.core.model.Credit
import com.ilsecondodasinistra.discography.core.model.CreditRoles
import com.ilsecondodasinistra.discography.core.model.PathSong
import com.ilsecondodasinistra.discography.core.model.trackPositionsOf
import kotlinx.coroutines.flow.first
import com.ilsecondodasinistra.discography.core.model.CreditedFilter
import com.ilsecondodasinistra.discography.core.model.CreditedPeople
import com.ilsecondodasinistra.discography.core.model.CreditedPerson
import com.ilsecondodasinistra.discography.core.model.Record
import com.ilsecondodasinistra.discography.core.model.RecordFacts
import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.SeparationLink
import com.ilsecondodasinistra.discography.core.model.TopArtists
import com.ilsecondodasinistra.discography.core.model.TrackType
import com.ilsecondodasinistra.discography.core.model.WeightEstimate
import com.ilsecondodasinistra.discography.core.model.TurntableMedia
import com.ilsecondodasinistra.discography.core.database.RecordEntity
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

interface CollectionRepository {
    fun observeSummaries(): Flow<List<RecordSummary>>
    /** How many copies there are, without mapping the whole collection. */
    fun observeRecordCount(): Flow<Int>
    /** Releases of the collection (copies of one release count once). */
    fun observeReleaseIds(): Flow<Set<Long>>
    fun observeRecord(key: String): Flow<Record?>
    /** Every copy with what the collection statistics need (country, playing time, labels…): decodes every record. */
    fun observeFacts(): Flow<List<RecordFacts>>
    suspend fun recordKeys(): List<String>
    fun observeArtist(id: Long): Flow<Artist?>
    fun observeArtistAppearances(id: Long): Flow<List<ArtistAppearance>>
    suspend fun artistsWithPhoto(minRecords: Int): List<ArtistWithCount>
    suspend fun topArtists(): TopArtists
    /** Main artists of every record, keyed by record key. */
    suspend fun mainArtistsByRecord(): Map<String, List<ArtistRef>>
    /** The gender verdict of each release from its main artists (copies of a release share it). */
    fun observeGenderVerdicts(): Flow<Map<Long, GenderVerdict>>

    /** Country of each main artist of each copy by record key ("" = unknown); read again whenever MusicBrainz answers about an artist. */
    fun observeArtistCountries(): Flow<Map<String, List<String>>>

    /** Country of each main artist of each release ("" = unknown; copies share it): the nationality and countries cards of Ascolti read it. */
    fun observeReleaseCountries(): Flow<Map<Long, List<String>>>
    /** Who is credited on which release (main artists, credits, track credits): the "degrees of separation" graph is built from it. */
    suspend fun separationLinks(): List<SeparationLink>

    /** The songs of every release with who wrote each one (credits that name their tracks), for the listening paths. Decodes every record. */
    suspend fun pathSongs(): List<PathSong>

    /**
     * The "Accreditati" rankings for every filter ([CreditedFilter.ALL]), shared by Ascolti and Collezione: computed once, and again
     * only when the credits change. The rankings stay in memory for the life of the app, the credit rows behind them don't.
     */
    fun observeCreditedPeople(): Flow<Map<CreditedFilter, List<CreditedPerson>>>

    /** Bands (artists with members listed) by artist id, for the quiz. */
    suspend fun bandMembers(): Map<Long, ArtistMembers>
}

internal class OfflineCollectionRepository constructor(
    private val dao: CollectionDao,
    liveOverrides: LiveOverrideDao,
) : CollectionRepository {

    /** A person's corrections to "live" by release: they win over the catalog, wherever a record is handed out. */
    private val liveCorrections: Flow<Map<Long, LiveState>> =
        liveOverrides.observeAll().map { rows -> rows.associate { it.releaseId to LiveState.of(it.state) } }

    private fun RecordSummary.withLive(corrections: Map<Long, LiveState>) = corrections[releaseId]?.let { copy(live = it) } ?: this

    private val json = Json { ignoreUnknownKeys = true }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val creditedPeople = dao.observeCreditRows()
        .conflate()
        .mapLatest { CreditedPeople.of(separationLinks(), CreditedFilter.ALL) }
        .shareIn(scope, SharingStarted.Lazily, replay = 1)

    /**
     * What [observeFacts] reads from each record's `detailJson`, by key, with the hash of the JSON it came from:
     * any write to the records or artists tables (one MusicBrainz answer, an image) re-emits the whole table,
     * and decoding ~6 MB of JSON every time is what made Collezione slow.
     */
    private val decodedFacts = ConcurrentHashMap<String, Pair<Int, RecordFacts>>()

    override fun observeRecordCount(): Flow<Int> = dao.observeRecordCount()

    override fun observeReleaseIds(): Flow<Set<Long>> = dao.observeReleaseIds().map { it.toSet() }

    override fun observeSummaries(): Flow<List<RecordSummary>> =
        combine(dao.observeSummaries(), liveCorrections) { rows, corrections -> rows.map { it.toModel().withLive(corrections) } }.flowOn(Dispatchers.Default)

    override fun observeRecord(key: String): Flow<Record?> =
        combine(dao.observeRecord(key), liveCorrections) { entity, corrections ->
            entity?.toModel(json.decodeFromString<RecordDto>(entity.detailJson))?.let { it.copy(summary = it.summary.withLive(corrections)) }
        }.flowOn(Dispatchers.Default)

    override fun observeFacts(): Flow<List<RecordFacts>> =
        combine(dao.observeAllRecords(), dao.observeArtistFacts(), liveCorrections) { entities, facts, corrections ->
            val factsById = facts.associateBy { it.id }
            decodedFacts.keys.retainAll(entities.mapTo(HashSet()) { it.key })
            entities.map { entity ->
                val hash = entity.detailJson.hashCode()
                val cached = decodedFacts[entity.key]?.takeIf { it.first == hash }?.second
                    ?: decodeFacts(entity).also { decodedFacts[entity.key] = hash to it }
                cached.copy(
                    record = entity.toSummaryRow().toModel().withLive(corrections),
                    artistInfos = cached.artists.map {
                        factsById[it.id]?.let { f -> ArtistInfo(f.country.orEmpty(), f.type, f.beginYear, f.endYear, f.ended, f.gender, f.memberGenders) } ?: ArtistInfo()
                    },
                )
            }
        }.flowOn(Dispatchers.Default)

    /** The part of the facts that comes from the record's JSON (artist infos are added from the artists table). */
    private fun decodeFacts(entity: RecordEntity): RecordFacts {
                val record = entity.toModel(json.decodeFromString<RecordDto>(entity.detailJson))
                val duration = RecordDuration.of(record)
                return RecordFacts(
                    record = record.summary,
                    country = record.country?.takeIf { it.isNotBlank() },
                    durationMs = duration.totalMs,
                    durationEstimated = duration.estimated,
                    trackCount = TurntableMedia.tracks(record.tracklist, record.formats.map { it.name }).count { it.type == TrackType.Track },
                    labels = record.labels.map { it.name.replace(LABEL_SUFFIX, "") }.filter { it.isNotBlank() },
                    artists = record.artists.map { ArtistRef(it.artistId, it.name) },
                    credits = record.allCredits(),
                    community = record.community,
                    weightGrams = WeightEstimate.grams(record.estimatedWeight, record.summary.formatCategory),
                )
    }

    override fun observeGenderVerdicts(): Flow<Map<Long, GenderVerdict>> =
        dao.observeMainArtistGenders().map { rows ->
            rows.groupBy { it.recordKey }.values
                .associate { artists ->
                    artists.first().releaseId to recordGenderVerdict(artists.map { ArtistInfo(type = it.type, gender = it.gender, memberGenders = it.memberGenders.orEmpty()) })
                }
        }.flowOn(Dispatchers.Default)

    override fun observeArtistCountries(): Flow<Map<String, List<String>>> =
        dao.observeMainArtistCountries().map { rows ->
            rows.groupBy({ it.recordKey }, { it.country.orEmpty() })
        }.flowOn(Dispatchers.Default)

    override fun observeReleaseCountries(): Flow<Map<Long, List<String>>> =
        dao.observeMainArtistCountries().map { rows ->
            // Per copy first: two copies of a release would otherwise vote twice. Copies share their artists, the last one wins.
            rows.groupBy { it.recordKey }.values.associate { artists -> artists.first().releaseId to artists.map { it.country.orEmpty() } }
        }.flowOn(Dispatchers.Default)

    override suspend fun separationLinks(): List<SeparationLink> = withContext(Dispatchers.Default) {
        dao.separationLinks().map { SeparationLink(it.releaseId, it.artistId, it.name, it.role, it.isMain) }
    }

    override suspend fun pathSongs(): List<PathSong> = withContext(Dispatchers.Default) {
        dao.observeAllRecords().first().distinctBy { it.releaseId }.flatMap { entity ->
            val record = entity.toModel(json.decodeFromString<RecordDto>(entity.detailJson))
            val tracks = record.tracklist.filter { it.type == TrackType.Track && it.title.isNotBlank() }
            val positions = tracks.map { it.position }
            // Release credits that list their tracks ("A1, A3") and the credits on the tracks themselves.
            val byPosition = HashMap<String, MutableList<Credit>>()
            record.allCredits().filter { it.tracks != null }.forEach { credit ->
                trackPositionsOf(credit.tracks.orEmpty(), positions).forEach { byPosition.getOrPut(it) { mutableListOf() } += credit }
            }
            tracks.map { track ->
                val writers = (track.credits + byPosition[track.position].orEmpty())
                    .filter { it.artistId > 0 && CreditedPeople.roleParts(it.role).any(CreditedPeople::isAuthorRole) }
                    .distinctBy { it.artistId }
                    .map { it.artistId to it.name }
                PathSong(record.summary.releaseId, track.title, writers)
            }
        }
    }

    override fun observeCreditedPeople(): Flow<Map<CreditedFilter, List<CreditedPerson>>> = creditedPeople

    override suspend fun bandMembers(): Map<Long, ArtistMembers> = withContext(Dispatchers.Default) {
        dao.artistMembers().associate { it.id to ArtistMembers(it.name, it.members) }
    }

    override suspend fun recordKeys(): List<String> = dao.recordKeys()

    override fun observeArtist(id: Long): Flow<Artist?> = dao.observeArtist(id).map { it?.toModel() }

    override suspend fun artistsWithPhoto(minRecords: Int): List<ArtistWithCount> =
        dao.artistsWithPhoto(minRecords).map { ArtistWithCount(it.artist.toModel(), it.recordCount) }

    /**
     * Credited musicians don't count on records where they are (or belong to) the main artist,
     * so session players and producers surface instead of band members. Technical, graphic and
     * songwriting credits ([NON_MUSICIAN_ROLES]) are ignored.
     */
    override suspend fun topArtists(): TopArtists = withContext(Dispatchers.Default) {
        // artistId 0 = credits without a Discogs artist: many different people under one id.
        val links = dao.artistLinks().filter { it.artistId > 0 }
        val mainByRecord = links.filter { it.isMain }.groupBy { it.recordKey }
        val main = links.filter { it.isMain && !it.name.startsWith("Various") }
            .groupBy { it.artistId }
            .maxByOrNull { (_, rows) -> rows.distinctBy { it.recordKey }.size }
        val credited = links.filterNot { it.isMain }
            // Roles come joined ("Vocals, Written-By"): the credit counts when any of them is not a technical or writing one.
            .filter { link -> CreditedPeople.roleParts(link.role).any { part -> NON_MUSICIAN_ROLES.none { part.contains(it, ignoreCase = true) } } }
            .filter { link ->
                mainByRecord[link.recordKey].orEmpty().none { it.artistId == link.artistId || link.name in it.members }
            }
            .groupBy { it.artistId }
            .maxByOrNull { (_, rows) -> rows.distinctBy { it.recordKey }.size }
        suspend fun Map.Entry<Long, List<ArtistLinkRow>>.toCount() =
            dao.artist(key)?.let { ArtistWithCount(it.toModel(), value.distinctBy { row -> row.recordKey }.size) }
        TopArtists(main = main?.toCount(), credited = credited?.toCount())
    }

    override suspend fun mainArtistsByRecord(): Map<String, List<ArtistRef>> = withContext(Dispatchers.Default) {
        dao.artistLinks().filter { it.isMain && it.artistId > 0 }
            .groupBy({ it.recordKey }, { ArtistRef(it.artistId, it.name) })
    }

    override fun observeArtistAppearances(id: Long): Flow<List<ArtistAppearance>> =
        combine(dao.observeArtistLinks(id), observeSummaries()) { links, summaries ->
            val byKey = summaries.associateBy { it.key }
            links.groupBy { it.recordKey }.mapNotNull { (key, recordLinks) ->
                val record = byKey[key] ?: return@mapNotNull null
                ArtistAppearance(
                    record = record,
                    isMainArtist = recordLinks.any { it.isMain },
                    roles = recordLinks.filterNot { it.isMain }.map { it.role }.distinct(),
                )
            }.sortedWith(compareBy<ArtistAppearance> { it.record.originalYear ?: it.record.year ?: Int.MAX_VALUE }.thenBy { it.record.title })
        }.flowOn(Dispatchers.Default)
}

private val NON_MUSICIAN_ROLES = CreditRoles.NON_MUSICIAN

/** Discogs' " (2)" homonym suffix on label names; compiled once, not per record. */
private val LABEL_SUFFIX = Regex("""\s*\(\d+\)$""")
