package com.ilsecondodasinistra.discography.core.data.lastfm

import testsupport.orFail
import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.LastfmMatcher
import com.ilsecondodasinistra.discography.core.model.LastfmSessions
import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.Scrobble
import com.ilsecondodasinistra.discography.core.model.StreamWeight
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Measures the matcher on a real download: `LASTFM_JSONL=<file>` (one `[uts, artist, album, track, mbid]` per line, see `tools/lastfm-scripts`).
 * Not an assertion test: it prints what the rules do with the real data, and is skipped without the variable.
 */
class LastfmRealDataTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun measureTheMatcherOnTheRealHistory() {
        val path = System.getenv("LASTFM_JSONL")
        assumeTrue(path != null && File(path).isFile)
        val catalog = File("src/main/assets/catalog/catalog.json")
        assumeTrue(catalog.isFile)
        val records = json.decodeFromString<CatalogBundle>(catalog.readText()).records.map {
            RecordSummary(
                key = it.instanceKey, releaseId = it.releaseId, title = it.title, artist = it.artistsDisplay, year = it.year, originalYear = it.originalYear,
                label = "", catalogNumber = "", formatDisplay = "", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "",
                genres = emptyList(), styles = emptyList(), dateAdded = "", cover = null, searchText = "",
                trackTitles = it.tracklist.filter { t -> t.type == "track" }.map { t -> t.title }, live = it.live,
            )
        }
        val scrobbles = File(path.orFail()).readLines().filter { it.isNotBlank() }.map {
            val a = json.parseToJsonElement(it).jsonArray
            Scrobble(a[0].jsonPrimitive.content.toLong(), a[1].jsonPrimitive.content, a[2].jsonPrimitive.content, a[3].jsonPrimitive.content)
        }
        val started = System.nanoTime()
        val sessions = LastfmSessions.build(scrobbles, LastfmMatcher(records))
        val millis = (System.nanoTime() - started) / 1_000_000
        val owned = sessions.filter { it.releaseId != null }
        val seen = LastfmSessions.seenTracks(sessions)
        val unownedVerdicts = sessions.filter { it.releaseId == null }.map { StreamWeight.unowned(it.tracks.size, seen.getValue(it.albumKey), null) }
        // How well do the played tracks of owned records find their place in the tracklist (Last.fm writes "Time - 2011 Remaster", Discogs "Time")?
        val tracklists = json.decodeFromString<CatalogBundle>(catalog.readText()).records.associate { r ->
            r.releaseId to r.tracklist.filter { t -> t.type == "track" }.map { t -> com.ilsecondodasinistra.discography.core.model.OwnedTrack(t.title, null) }
        }
        val ownedSessions = owned.filter { it.tracks.size >= 2 }
        val zero = ownedSessions.count { s -> com.ilsecondodasinistra.discography.core.model.StreamWeight.owned(s.tracks, tracklists[s.releaseId].orEmpty()).weight == 0f }
        val playedTotal = owned.sumOf { it.tracks.size }
        val playedFound = owned.sumOf { s -> val keys = tracklists[s.releaseId].orEmpty().map { com.ilsecondodasinistra.discography.core.model.LastfmNames.trackKey(it.title) }.toSet(); s.tracks.count { it in keys } }
        val misses = ArrayList<String>()
        for (sess in owned) {
            val titles = tracklists[sess.releaseId].orEmpty().map { it.title }
            val keys = titles.map { com.ilsecondodasinistra.discography.core.model.LastfmNames.albumName(it) }.toSet()
            for (t in sess.tracks) if (t !in keys && misses.size < 4000) misses += "${sess.album} :: [$t]  vs  ${titles.take(4).joinToString(" | ")}"
        }
        misses.shuffled(kotlin.random.Random(3)).take(45).forEach { println("LASTFM miss $it") }
        println("LASTFM owned sessions with >=2 tracks=${ownedSessions.size}, weight 0 among them=$zero; played distinct tracks of owned sessions=$playedTotal, found in tracklist=$playedFound (${100 * playedFound / playedTotal}%)")
        println("LASTFM scrobbles=${scrobbles.size} sessions=${sessions.size} in ${millis} ms")
        println("LASTFM matched scrobbles=${owned.sumOf { it.scrobbles }} (${100 * owned.sumOf { it.scrobbles } / scrobbles.size}%) releases=${owned.mapNotNull { it.releaseId }.toSet().size}")
        println("LASTFM unowned sessions weight1=${unownedVerdicts.count { it.weight == 1f }} half=${unownedVerdicts.count { it.weight == 0.5f }} (needInfo=${unownedVerdicts.count { it.needsInfo }}, albums=${sessions.filter { it.releaseId == null }.zip(unownedVerdicts).filter { it.second.needsInfo }.map { it.first.albumKey }.toSet().size}) zero=${unownedVerdicts.count { it.weight == 0f }}")
    }
}
