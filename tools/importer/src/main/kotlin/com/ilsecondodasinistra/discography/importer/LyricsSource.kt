package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.LrclibHit
import com.ilsecondodasinistra.discography.core.catalog.LyricsChoice
import com.ilsecondodasinistra.discography.core.catalog.LyricsMatch
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.TrackLyrics
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val lyricsJson = Json { ignoreUnknownKeys = true; explicitNulls = false }

/** LRCLIB search with an on-disk cache (`tools/cache/lyrics/<hash of artist+title>.json`, the raw answer, so a run killed halfway resumes). */
internal class LrclibClient(private val dir: File, private val intervalMs: Long = 250) {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build()
    private var last = 0L

    fun key(artist: String, title: String): String =
        MessageDigest.getInstance("SHA-1").digest("${LyricsMatch.normalizeArtist(artist)}|${LyricsMatch.normalize(title)}".toByteArray())
            .joinToString("") { "%02x".format(it) }.take(20)

    fun isCached(artist: String, title: String) = File(dir, "${key(artist, title)}.json").exists()

    /** Null = the request keeps failing (not cached, asked again next run). */
    fun search(artist: String, title: String): List<LrclibHit>? {
        val file = File(dir, "${key(artist, title)}.json")
        val body = if (file.exists()) file.readText() else request(artist, title)?.also { file.writeAtomically(it) } ?: return null
        return runCatching { lyricsJson.decodeFromString(ListSerializer(LrclibHit.serializer()), body) }.getOrDefault(emptyList())
    }

    /** A free text search (`q=`), cached by the text: for what the artist + title search can't find. */
    fun searchFree(text: String): List<LrclibHit>? {
        val key = MessageDigest.getInstance("SHA-1").digest("q|${LyricsMatch.normalize(text)}".toByteArray()).joinToString("") { "%02x".format(it) }.take(20)
        val file = File(dir, "$key.json")
        val body = if (file.exists()) file.readText() else fetch("https://lrclib.net/api/search?q=${URLEncoder.encode(text, Charsets.UTF_8)}")?.also { file.writeAtomically(it) } ?: return null
        return runCatching { lyricsJson.decodeFromString(ListSerializer(LrclibHit.serializer()), body) }.getOrDefault(emptyList())
    }

    private fun request(artist: String, title: String): String? {
        fun enc(s: String) = URLEncoder.encode(s, Charsets.UTF_8)
        return fetch("https://lrclib.net/api/search?track_name=${enc(title)}&artist_name=${enc(artist)}")
    }

    private fun fetch(url: String): String? {
        repeat(4) { attempt ->
            val wait = intervalMs - (System.currentTimeMillis() - last)
            if (wait > 0) Thread.sleep(wait)
            last = System.currentTimeMillis()
            try {
                val r = http.send(
                    HttpRequest.newBuilder(URI(url)).header("User-Agent", "DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)")
                        .timeout(Duration.ofSeconds(30)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
                when (r.statusCode()) {
                    200 -> return r.body()
                    404 -> return "[]"
                    429, in 500..599 -> Thread.sleep(5_000L * (attempt + 1))
                    else -> { log("  ! $url -> HTTP ${r.statusCode()}"); return null }
                }
            } catch (e: Exception) {
                log("  ! $url: ${e.message}")
                Thread.sleep(3_000L * (attempt + 1))
            }
        }
        return null
    }
}

internal class LyricsLine(val release: RecordDto, val position: String, val title: String, val artist: String, val seconds: Int?)

/** What is asked for each track of a record: the track's own artist (compilations), else the record's first main artist. */
internal fun lyricsLines(record: RecordDto): List<LyricsLine> {
    val mainArtist = record.artists.firstOrNull()?.name?.takeUnless { it.startsWith("Various", ignoreCase = true) }
    return record.tracklist.filter { it.type == "track" && it.title.isNotBlank() }.mapNotNull { t ->
        val artist = t.artists.firstOrNull()?.name ?: mainArtist ?: return@mapNotNull null
        LyricsLine(record, t.position, t.title, artist, LyricsMatch.seconds(t.duration))
    }
}

/**
 * Lyrics of every track of the catalog from LRCLIB (synced when it has them), strict matching (see [LyricsMatch]).
 * Writes `catalog/lyrics/<releaseId>.json` (position → [TrackLyrics]) for the releases that got any, `catalog/lyrics/index.txt` (their ids)
 * and `tools/cache/lyrics/report.txt` (counts, dubious ones, missing ones). Resumable: the raw answers are cached.
 */
internal fun fetchLyrics(output: File, cache: File) {
    val records = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.distinctBy { it.releaseId }
    val lines = records.flatMap(::lyricsLines)
    val client = LrclibClient(File(cache, "lyrics"))
    val unique = lines.map { it.artist to it.title }.distinctBy { client.key(it.first, it.second) }
    log("Lyrics: ${records.size} releases, ${lines.size} tracks, ${unique.size} different songs to ask (${unique.count { client.isCached(it.first, it.second) }} cached)")
    val started = System.currentTimeMillis()
    var failed = 0
    unique.forEachIndexed { i, (artist, title) ->
        if (!client.isCached(artist, title)) {
            if (client.search(artist, title) == null) failed++
            if (i % 200 == 0) log("  ${i + 1}/${unique.size} (${(System.currentTimeMillis() - started) / 1000}s)")
        }
    }

    val dir = File(output, "lyrics")
    dir.deleteRecursively(); dir.mkdirs()
    val perRelease = mutableMapOf<Long, MutableMap<String, TrackLyrics>>()
    var synced = 0; var plain = 0; var instrumental = 0; var none = 0; var other = 0
    val dubious = mutableListOf<String>(); val missing = mutableListOf<String>(); val noQuery = mutableListOf<String>()
    for (line in lines) {
        val label = "${line.release.releaseId} ${line.release.artistsDisplay} – ${line.release.title} · ${line.position} ${line.title}"
        val hits = client.search(line.artist, line.title)
        if (hits == null) { missing += "$label (LRCLIB unreachable)"; continue }
        when (val choice = LyricsMatch.choose(hits, line.artist, line.title, line.release.title, line.seconds)) {
            is LyricsChoice.Found -> { if (choice.synced) synced++ else plain++ }
            is LyricsChoice.Instrumental -> instrumental++
            is LyricsChoice.Dubious -> { dubious += "$label (${choice.reason}; kept #${choice.best.id} \"${choice.best.albumName}\" ${choice.best.duration?.toInt()}s as text without times)"; other++ }
            LyricsChoice.None -> { missing += label; none++ }
        }
        LyricsMatch.toLyrics(LyricsMatch.choose(hits, line.artist, line.title, line.release.title, line.seconds))?.let {
            perRelease.getOrPut(line.release.releaseId) { linkedMapOf() }[line.position] = it.copy(title = line.title)
        }
    }
    // Tracks LRCLIB left empty that another source (rockit.it, see RockitSource.kt) filled, from its cache.
    // Texts a person found wrong (taken out BEFORE the other sources, so that they can fill the place) (LRCLIB has some: words of another song under an instrumental): `tools/lyrics-overrides.json` = ["<releaseId>|<position>", …].
    val removed = File("tools/lyrics-overrides.json").takeIf { it.exists() }?.let { Json.decodeFromString<List<String>>(it.readText()) }.orEmpty()
    removed.forEach { key -> key.substringBefore('|').toLongOrNull()?.let { id -> perRelease[id]?.remove(key.substringAfter('|')) } }
    perRelease.entries.removeAll { it.value.isEmpty() }
    if (removed.isNotEmpty()) log("lyrics-overrides: ${removed.size} texts taken out by hand")
    // Tracks ticked by hand in proposte-testi.html: the words of the cover's original (tools/lyrics-covers.json, from covers_from_selection.py), plain text of another version.
    var fromCovers = 0
    File("tools/lyrics-covers.json").takeIf { it.exists() }?.let { Json.parseToJsonElement(it.readText()) as? kotlinx.serialization.json.JsonObject }?.forEach { (key, value) ->
        val releaseId = key.substringBefore('|').toLongOrNull() ?: return@forEach
        val position = key.substringAfter('|')
        val obj = value as? kotlinx.serialization.json.JsonObject ?: return@forEach
        val text = (obj["text"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: return@forEach
        val map = perRelease.getOrPut(releaseId) { linkedMapOf() }
        if (position !in map) {
            val title = records.firstOrNull { it.releaseId == releaseId }?.tracklist?.firstOrNull { it.position == position }?.title.orEmpty()
            map[position] = TrackLyrics(text = text, other = true, source = (obj["source"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toLongOrNull() ?: 0, title = title, site = "cover")
            fromCovers++
        }
    }
    var fromRetry = 0
    readRetryMatches(cache).forEach { (releaseId, byPosition) -> byPosition.forEach { (position, lyrics) ->
        val map = perRelease.getOrPut(releaseId) { linkedMapOf() }
        if (position !in map) { map[position] = lyrics; fromRetry++ }
    } }
    var fromStudio = 0
    readStudioMatches(cache).forEach { (releaseId, byPosition) -> byPosition.forEach { (position, lyrics) ->
        val map = perRelease.getOrPut(releaseId) { linkedMapOf() }
        if (position !in map) { map[position] = lyrics; fromStudio++ }
    } }
    var fromSofa = 0
    readSofasoundMatches(cache).forEach { (releaseId, byPosition) -> byPosition.forEach { (position, lyrics) ->
        val map = perRelease.getOrPut(releaseId) { linkedMapOf() }
        if (position !in map) { map[position] = lyrics; fromSofa++ }
    } }
    var fromAz = 0
    readAzMatches(cache).forEach { (releaseId, byPosition) -> byPosition.forEach { (position, lyrics) ->
        val map = perRelease.getOrPut(releaseId) { linkedMapOf() }
        if (position !in map) { map[position] = lyrics; fromAz++ }
    } }
    var fromEl = 0
    readElyricsMatches(cache).forEach { (releaseId, byPosition) -> byPosition.forEach { (position, lyrics) ->
        val map = perRelease.getOrPut(releaseId) { linkedMapOf() }
        if (position !in map) { map[position] = lyrics; fromEl++ }
    } }
    var fromOvh = 0
    readOvhMatches(cache).forEach { (releaseId, byPosition) -> byPosition.forEach { (position, lyrics) ->
        val map = perRelease.getOrPut(releaseId) { linkedMapOf() }
        if (position !in map) { map[position] = lyrics; fromOvh++ }
    } }
    var fromTopTesti = 0
    readTopTestiMatches(cache).forEach { (releaseId, byPosition) -> byPosition.forEach { (position, lyrics) ->
        val map = perRelease.getOrPut(releaseId) { linkedMapOf() }
        if (position !in map) { map[position] = lyrics; if (!lyrics.instrumental) fromTopTesti++ }
    } }
    val rockit = readRockitMatches(cache)
    var fromRockit = 0
    rockit.forEach { (releaseId, byPosition) -> byPosition.forEach { (position, lyrics) ->
        val map = perRelease.getOrPut(releaseId) { linkedMapOf() }
        if (position !in map) { map[position] = lyrics; if (!lyrics.instrumental) fromRockit++ }
    } }
    // The same removals again at the very end: the other steps read the folder to know what is missing, so a text taken out by hand looked "missing" to them and came back from a cache.
    // What was ticked by hand (site "cover") stays: that text replaces the wrong one on purpose.
    removed.forEach { key -> key.substringBefore('|').toLongOrNull()?.let { id -> perRelease[id]?.let { map -> key.substringAfter('|').let { pos -> if (map[pos]?.site != "cover") map.remove(pos) } } } }
    perRelease.entries.removeAll { it.value.isEmpty() }
    records.filter { it.tracklist.none { t -> t.type == "track" } || lyricsLines(it).isEmpty() }.forEach { noQuery += "${it.releaseId} ${it.artistsDisplay} – ${it.title}" }
    val serializer = MapSerializer(String.serializer(), TrackLyrics.serializer())
    val format = Json { explicitNulls = false; encodeDefaults = false }
    perRelease.toSortedMap().forEach { (id, map) -> File(dir, "$id.json").writeText(format.encodeToString(serializer, map)) }
    File(dir, "index.txt").writeText(perRelease.keys.sorted().joinToString("\n"))
    val withLyrics = synced + plain + other + fromCovers + fromRetry + fromRockit + fromTopTesti + fromOvh + fromAz + fromSofa + fromStudio + fromEl
    val report = buildString {
        appendLine("Releases: ${records.size} (with some lyrics: ${perRelease.size}), tracks: ${lines.size}, songs asked: ${unique.size}, requests failed now: $failed")
        appendLine("Lyrics found: $withLyrics (${100 * withLyrics / lines.size.coerceAtLeast(1)}%): synced $synced, plain only $plain, of another version (length differs, no times) $other, from covers ticked by hand $fromCovers, from a looser LRCLIB search $fromRetry, from rockit.it $fromRockit, from toptesti.it $fromTopTesti, from elyrics.net $fromEl, from lyrics.ovh $fromOvh, from azlyrics.com $fromAz, from sofasound.com $fromSofa, studio versions of live tracks $fromStudio; instrumental: $instrumental; not found: ${missing.size}")
        appendLine("Records without usable tracks or artist (${noQuery.size}):"); noQuery.forEach { appendLine("  $it") }
        appendLine("Kept as text without times, the length differs (${dubious.size}):"); dubious.forEach { appendLine("  $it") }
        appendLine("Not found (${missing.size}):"); missing.forEach { appendLine("  $it") }
    }
    File(cache, "lyrics/report.txt").writeText(report)
    log("Report in tools/cache/lyrics/report.txt\n${report.lineSequence().take(2).joinToString("\n")}")
}
