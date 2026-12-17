package com.ilsecondodasinistra.discography.core.data.discogs

import com.ilsecondodasinistra.discography.core.catalog.ArtistDto
import com.ilsecondodasinistra.discography.core.catalog.CollectionInfo
import com.ilsecondodasinistra.discography.core.catalog.CreditDto
import com.ilsecondodasinistra.discography.core.catalog.DiscogsMapper
import com.ilsecondodasinistra.discography.core.catalog.LiveDetector
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.TrackDto
import com.ilsecondodasinistra.discography.core.catalog.array
import com.ilsecondodasinistra.discography.core.catalog.int
import com.ilsecondodasinistra.discography.core.catalog.long
import com.ilsecondodasinistra.discography.core.catalog.obj
import com.ilsecondodasinistra.discography.core.catalog.str
import com.ilsecondodasinistra.discography.core.catalog.withOrigin
import com.ilsecondodasinistra.discography.core.database.CollectionDao
import kotlinx.serialization.json.JsonObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Dates of the first release of a master as the two sources give them (either may be null: see [ReleaseFetcher.firstRelease]). */
internal data class FirstRelease(val brainzDate: String?, val mainReleaseDate: String?)

/** The credits and tracks of the main release of a master ([releaseId] 0 = the master has none, or Discogs has nothing to give). */
internal data class MainReleaseData(val releaseId: Long, val credits: List<CreditDto>, val tracklist: List<TrackDto>) {
    companion object {
        val NONE = MainReleaseData(0, emptyList(), emptyList())
    }
}

/** A release fetched from Discogs, ready to be added. Images are remote until downloaded. */
internal data class FetchedRelease(
    val record: RecordDto,
    val artists: List<ArtistDto>,
    /** Image path (as in [record] and [artists]) → Discogs URL it comes from. */
    val imageUrls: Map<String, String>,
    /** Keys of the copies of this release already in the collection (empty when it's new). */
    val ownedKeys: List<String>,
)

internal class ReleaseFetcher internal constructor(
    private val api: DiscogsApi,
    private val musicBrainz: MusicBrainzApi,
    private val dao: CollectionDao,
) {
    val available: Boolean get() = api.hasToken

    /**
     * Fetches the release of [ref] (a master is resolved to its main release) and what's needed to show it.
     * [background]: paced requests, no master lookup (only the images matter).
     */
    suspend fun fetch(ref: DiscogsRef, background: Boolean = false): FetchedRelease {
        val releaseId = when (ref) {
            is DiscogsRef.Release -> ref.id
            is DiscogsRef.Master -> api.get("master", ref.id, background).long("main_release") ?: throw DiscogsException(DiscogsException.Reason.NotFound)
        }
        val release = api.get("release", releaseId, background)
        val master = release.long("master_id")?.takeIf { it > 0 && !background }?.let { runCatching { api.get("master", it) }.getOrNull() }

        val mapper = DiscogsMapper(DiscogsMapper().artistNames(release))
        val info = CollectionInfo.forNewRelease(release, LocalDateTime.now().format(DATE_ADDED))
        val images = mapper.images(releaseId, release, ADDED_RELEASE_IMAGES)
        // First release date: only when there is a master to look it up by; an unreachable source leaves it for the background job.
        val masterId = release.long("master_id")?.takeIf { it > 0 }
        val first = if (masterId != null && !background) firstRelease(masterId, master, background = false) else null
        val record = mapper.record(
            info, releaseId, "$releaseId", release, master, images,
            brainzDate = first?.brainzDate, mainReleaseDate = first?.mainReleaseDate,
            originalReleasedChecked = masterId == null || first != null,
        ).let { built ->
            // "Live": the guess from the words now (offline); the background job asks MusicBrainz and settles it.
            built.copy(live = LiveDetector.fromHeuristic(built.title, built.releaseNotes, built.tracklist.filter { it.type == "track" }.map { it.title }))
        }

        val urls = HashMap<String, String>()
        val rawImages = release.array("images")
        images.forEach { image ->
            val index = image.path.substringAfterLast('/').removeSuffix(".webp").toInt()
            rawImages.getOrNull(index)?.obj()?.str("uri")?.let { urls[image.path] = it }
        }

        val artists = record.artists.map { it.artistId }.distinct()
            .filter { it !in DiscogsMapper.IGNORED_ARTISTS && !hasDetails(it) }
            .mapNotNull { id ->
                // A failing artist page must not fail the whole release: the name is enough.
                val json = runCatching { api.get("artist", id, background) }.getOrNull() ?: return@mapNotNull null
                val photo = json.array("images").firstOrNull()?.obj()?.str("uri")
                val path = photo?.let { "$ADDED_ARTIST_IMAGES/$id.webp" }
                if (photo != null && path != null) urls[path] = photo
                // Nationality comes from MusicBrainz (not from Discogs); a failed lookup leaves it unknown.
                mapper.artist(id, json, path).let { dto ->
                    // An unreachable MusicBrainz leaves the artist unchecked: the background job asks again later.
                    when (val lookup = if (background) MusicBrainzApi.Lookup.Unreachable else musicBrainz.lookup(dto.name)) {
                        is MusicBrainzApi.Lookup.Found -> dto.withOrigin(lookup.match, memberGenders = lookup.memberGenders)
                        MusicBrainzApi.Lookup.None -> dto.withOrigin(null)
                        MusicBrainzApi.Lookup.Unreachable -> dto
                    }
                }
            }

        val owned = dao.recordKeys().filter { it == "$releaseId" || it.startsWith("$releaseId-") }
        return FetchedRelease(record, artists, urls, owned)
    }

    /**
     * The main release of [masterId] with its credits, for the credits a pressing lacks ([com.ilsecondodasinistra.discography.core.catalog.MainReleaseCredits]).
     * Null when Discogs couldn't be reached: ask again later. Paced like every background call.
     */
    internal suspend fun mainRelease(masterId: Long): MainReleaseData? = try {
        val mainId = api.get("master", masterId, true).long("main_release")?.takeIf { it > 0 }
        if (mainId == null) {
            MainReleaseData.NONE
        } else {
            val release = api.get("release", mainId, true)
            val mapper = DiscogsMapper(DiscogsMapper().artistNames(release))
            MainReleaseData(mainId, mapper.credits(release), mapper.tracklist(release))
        }
    } catch (e: DiscogsException) {
        when (e.reason) {
            DiscogsException.Reason.NotFound, DiscogsException.Reason.NoToken -> MainReleaseData.NONE
            else -> null
        }
    }

    /** Answer of [estimatedWeight]: Discogs' figure in grams (null = it has none), or it couldn't be reached. */
    internal sealed interface WeightLookup {
        data object Unreachable : WeightLookup
        data class Found(val grams: Int?) : WeightLookup
    }

    /** Discogs' `estimated_weight` of a release, for added records that were saved without it. Paced like every background call. */
    internal suspend fun estimatedWeight(releaseId: Long): WeightLookup = try {
        WeightLookup.Found(api.get("release", releaseId, true).int("estimated_weight")?.takeIf { it > 0 })
    } catch (e: DiscogsException) {
        when (e.reason) {
            DiscogsException.Reason.NotFound, DiscogsException.Reason.NoToken -> WeightLookup.Found(null)
            else -> WeightLookup.Unreachable
        }
    }

    /**
     * Where the first release of a master can be dated: MusicBrainz (release group linked to the master) and, when it gives
     * no day, `released` of the master's main release on Discogs. Null when a source couldn't be reached: ask again later.
     * [master] is the master JSON when the caller already has it.
     */
    internal suspend fun firstRelease(masterId: Long, master: JsonObject?, background: Boolean): FirstRelease? {
        val brainz = when (val answer = musicBrainz.firstReleaseDate(masterId)) {
            MusicBrainzApi.DateLookup.Unreachable -> return null
            is MusicBrainzApi.DateLookup.Found -> answer.date
        }
        if (brainz != null && brainz.length == FULL_DATE) return FirstRelease(brainz, null)
        val main = try {
            val mainId = (master ?: api.get("master", masterId, background)).long("main_release")?.takeIf { it > 0 }
            mainId?.let { api.get("release", it, background).str("released") }
        } catch (e: DiscogsException) {
            when (e.reason) {
                DiscogsException.Reason.NotFound, DiscogsException.Reason.NoToken -> null
                else -> return null
            }
        }
        return FirstRelease(brainz, main)
    }

    private suspend fun hasDetails(artistId: Long) =
        dao.artist(artistId)?.let { it.profile != null || it.imagePath != null || it.realName != null } == true

    companion object {
        /** Images of added releases live outside the APK assets, under these roots (see `catalogAssetUri`). */
        const val ADDED_RELEASE_IMAGES = "added/r"
        const val ADDED_ARTIST_IMAGES = "added/a"
        private const val FULL_DATE = 10
        private val DATE_ADDED = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    }
}
