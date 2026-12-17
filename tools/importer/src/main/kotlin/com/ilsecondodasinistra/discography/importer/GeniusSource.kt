package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.GeniusNotes
import com.ilsecondodasinistra.discography.core.catalog.LyricsMatch
import com.ilsecondodasinistra.discography.core.catalog.TrackNote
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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Genius pushed back (401 token, 429, a challenge): the run stops, nothing is done to get around it. */
private class GeniusStop(message: String) : Exception(message)

private class GeniusClient(private val dir: File, private val token: String, private val intervalMs: Long = 2_000) {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build()
    private var last = 0L
    private var rateLimited = 0

    /** The JSON of [path] (cached as [name]); "" for a 404; null when it keeps failing. Throws [GeniusStop]. */
    fun get(name: String, path: String): String? {
        val file = File(dir, name)
        if (file.exists()) return file.readText()
        repeat(3) { attempt ->
            val wait = intervalMs - (System.currentTimeMillis() - last)
            if (wait > 0) Thread.sleep(wait)
            last = System.currentTimeMillis()
            try {
                val r = http.send(
                    HttpRequest.newBuilder(URI("https://api.genius.com$path")).header("Authorization", "Bearer $token")
                        .header("User-Agent", "DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)").timeout(Duration.ofSeconds(40)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
                when (r.statusCode()) {
                    200 -> { rateLimited = 0; return r.body().also { file.writeAtomically(it) } }
                    404 -> return "".also { file.writeAtomically(it) }
                    401, 403 -> throw GeniusStop("HTTP ${r.statusCode()}: the token is not accepted")
                    429 -> { if (++rateLimited >= 3) throw GeniusStop("HTTP 429 three times: rate limited"); Thread.sleep(30_000L * rateLimited) }
                    in 500..599 -> Thread.sleep(5_000L * (attempt + 1))
                    else -> { log("  ! $path -> HTTP ${r.statusCode()}"); return null }
                }
            } catch (e: GeniusStop) {
                throw e
            } catch (e: Exception) {
                log("  ! $path: ${e::class.simpleName} ${e.message}")
                Thread.sleep(3_000L * (attempt + 1))
            }
        }
        return null
    }
}

private fun hash(s: String) = MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(20)
private fun enc(s: String) = URLEncoder.encode(s, Charsets.UTF_8)

private val notesSerializer = MapSerializer(String.serializer(), ListSerializer(TrackNote.serializer()))

/**
 * Descriptions of the songs the notes step found with annotations, one request each (`/songs/<id>?text_format=plain`, cached `d-<id>.json`); run it after `genius-notes` and
 * then `genius-notes --build-only` to put them in the notes files. Same conditions and the same stop at 401/429 as [fetchGeniusNotes].
 */
internal fun fetchGeniusDescriptions(cache: File) {
    val token = (System.getenv("GENIUS_TOKEN") ?: File("tools/genius.token").takeIf { it.exists() }?.readLines()?.firstOrNull { it.isNotBlank() })?.trim()?.takeIf { it.isNotEmpty() } ?: error("Missing Genius token: tools/genius.token or \$GENIUS_TOKEN")
    val dir = File(cache, "genius")
    val client = GeniusClient(dir, token, 1_100)
    val ids = (dir.listFiles { f -> f.name.startsWith("s-") }.orEmpty()).mapNotNull { f ->
        // the search answers were written for (artist, title); the song id and its annotation count are inside
        runCatching { Json.parseToJsonElement(f.readText()).jsonObject["response"]?.jsonObject?.get("hits")?.jsonArray }.getOrNull()?.mapNotNull { (it.jsonObject["result"] as? JsonObject) }
    }.flatten().filter { (it["annotation_count"]?.jsonPrimitive?.intOrNull ?: 0) > 0 }.mapNotNull { (it["id"] as? JsonPrimitive)?.content?.toLongOrNull() }.distinct()
    val todo = ids.filter { !File(dir, "d-$it.json").exists() && File(dir, "r-$it-1.json").exists() }
    log("genius-descriptions: ${todo.size} songs to ask (${ids.size} with annotations)")
    try {
        todo.forEachIndexed { i, id ->
            client.get("d-$id.json", "/songs/$id?text_format=plain")
            if ((i + 1) % 200 == 0) log("  ${i + 1}/${todo.size}")
        }
    } catch (e: GeniusStop) {
        log("genius-descriptions: STOPPED (${e.message}). What was found is kept; nothing was done to get around it.")
    }
    log("genius-descriptions: done. Now run `genius-notes --build-only` to put them in the notes files.")
}

/**
 * Genius annotations ("notes") for the songs of the catalog, **for personal use only** (Genius' terms forbid data gathering; so this is a private copy only:
 * the files must not go in a shared build). Official API (`api.genius.com`, token in the git-ignored `tools/genius.token` or `$GENIUS_TOKEN`), one request
 * every 1.1 s, every answer cached under `tools/cache/genius/`; a 401, three 429s stop the run. Per track: a search, and when the song has annotations its referents. The output
 * (`catalog/notes/<releaseId>.json`: position → notes, `notes/index.txt`) is rebuilt from the caches at the end, so an interrupted run loses nothing: run it again.
 * [sample] = only that many tracks (to measure before the full run); [buildOnly] = no request, only the output from what the caches hold (a run cut by the time limit writes nothing).
 */
internal fun fetchGeniusNotes(output: File, cache: File, sample: Int?, buildOnly: Boolean = false) {
    val token = (System.getenv("GENIUS_TOKEN") ?: File("tools/genius.token").takeIf { it.exists() }?.readLines()?.firstOrNull { it.isNotBlank() })?.trim()?.takeIf { it.isNotEmpty() } ?: error("Missing Genius token: tools/genius.token or \$GENIUS_TOKEN")
    val client = GeniusClient(File(cache, "genius"), token)
    val records = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.distinctBy { it.releaseId }
    val tracks = records.flatMap(::lyricsLines).let { all -> if (sample == null) all else all.shuffled(java.util.Random(11)).take(sample) }
    val songs = tracks.distinctBy { hash("${LyricsMatch.normalizeArtist(it.artist)}|${LyricsMatch.normalize(it.title)}") }
    log("genius: ${tracks.size} tracks, ${songs.size} different songs${if (sample != null) " (sample)" else ""}")
    var searched = 0; var matched = 0; var annotated = 0
    try {
        if (!buildOnly) songs.forEachIndexed { i, line ->
            val key = hash("${LyricsMatch.normalizeArtist(line.artist)}|${LyricsMatch.normalize(line.title)}")
            val search = client.get("s-$key.json", "/search?q=${enc("${line.artist} ${line.title}")}&per_page=10") ?: return@forEachIndexed
            searched++
            val (id, count) = GeniusNotes.pickSong(search, line.artist, line.title) ?: return@forEachIndexed
            matched++
            if (count == 0) return@forEachIndexed
            annotated++
            var page = 1
            while (page <= 4) {
                val body = client.get("r-$id-$page.json", "/referents?song_id=$id&text_format=plain&per_page=50&page=$page") ?: break
                val next = runCatching { Json.parseToJsonElement(body).jsonObject["response"]?.jsonObject?.get("next_page")?.jsonPrimitive?.intOrNull }.getOrNull()
                if (next == null) break
                page = next
            }
            if ((i + 1) % 100 == 0) log("  ${i + 1}/${songs.size}: $matched found on Genius, $annotated with notes")
        }
    } catch (e: GeniusStop) {
        log("genius: STOPPED (${e.message}). What was found is kept; nothing was done to get around it.")
    }
    // The output, from the caches only.
    val dir = File(output, "notes"); dir.deleteRecursively(); dir.mkdirs()
    val perRelease = sortedMapOf<Long, MutableMap<String, List<TrackNote>>>()
    var notes = 0; var withNotes = 0
    val cacheDir = File(cache, "genius")
    records.forEach { r ->
        lyricsLines(r).forEach { line ->
            val key = hash("${LyricsMatch.normalizeArtist(line.artist)}|${LyricsMatch.normalize(line.title)}")
            val search = File(cacheDir, "s-$key.json").takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() } ?: return@forEach
            val (id, count) = GeniusNotes.pickSong(search, line.artist, line.title) ?: return@forEach
            if (count == 0) return@forEach
            val pages = generateSequence(1) { it + 1 }.take(4).map { File(cacheDir, "r-$id-$it.json") }.takeWhile { it.exists() }.map { it.readText() }.toList()
            val about = File(cacheDir, "d-$id.json").takeIf { it.exists() }?.readText()?.let(GeniusNotes::descriptionOf)
            val list = ((listOfNotNull(about) + GeniusNotes.notesOf(pages))).takeIf { it.isNotEmpty() } ?: return@forEach
            perRelease.getOrPut(r.releaseId) { linkedMapOf() }[line.position] = list
            notes += list.size; withNotes++
        }
    }
    val format = Json { encodeDefaults = false; explicitNulls = false }
    perRelease.forEach { (id, map) -> File(dir, "$id.json").writeText(format.encodeToString(notesSerializer, map)) }
    File(dir, "index.txt").writeText(perRelease.keys.joinToString("\n"))
    val bytes = dir.listFiles { f -> f.name.endsWith(".json") }.orEmpty().sumOf { it.length() }
    val report = "Genius notes: tracks asked $searched/${songs.size} songs, found on Genius $matched, with annotations $annotated; written: $withNotes tracks, $notes notes, ${perRelease.size} releases, $bytes bytes"
    File(cache, "genius/report.txt").writeText(report)
    log(report)
}
