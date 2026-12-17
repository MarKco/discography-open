package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.LyricsMatch
import com.ilsecondodasinistra.discography.core.catalog.TrackLyrics
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.text.Normalizer
import java.time.Duration
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Lyrics from rockit.it for the tracks LRCLIB doesn't have (mostly Italian artists). rockit.it's `robots.txt` allows it (it only disallows a few
 * pages and names no AI crawler); one request a second, the answers cached under `tools/cache/rockit/`. Each band has a `/<band>/testi` page that lists
 * its songs, and a page per song with the text between `<h2>TESTO</h2>` and `<h2>ALBUM E INFORMAZIONI</h2>`. Plain text only (no times).
 * The decisions are kept in `tools/cache/rockit/matches.json` (release id → position → lyrics) and merged by [fetchLyrics] for the tracks LRCLIB left empty.
 */
private class RockitClient(private val dir: File) {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).followRedirects(HttpClient.Redirect.NORMAL).build()
    private var last = 0L

    /** The body of [url] cached as [name]; "" for a 404 (kept, so it isn't asked again); null when it keeps failing. */
    fun get(name: String, url: String): String? {
        val file = File(dir, name)
        if (file.exists()) return file.readText()
        repeat(3) { attempt ->
            val wait = 1_100 - (System.currentTimeMillis() - last)
            if (wait > 0) Thread.sleep(wait)
            last = System.currentTimeMillis()
            try {
                val r = http.send(
                    HttpRequest.newBuilder(URI(url)).header("User-Agent", "DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)").timeout(Duration.ofSeconds(40)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
                when (r.statusCode()) {
                    200 -> return r.body().also { file.writeAtomically(it) }
                    404 -> return "".also { file.writeAtomically(it) }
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

private fun slug(name: String): String =
    Normalizer.normalize(name, Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "").lowercase().replace(Regex("[^a-z0-9]"), "")

private fun unescapeHtml(s: String): String =
    s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#039;", "'").replace("&#39;", "'").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
        .replace(Regex("&#(\\d+);")) { it.groupValues[1].toInt().toChar().toString() }

/** The title with its notes kept: "Addio (Intro)" is not "Addio" (a short intro would get the words of the whole song). */
private fun exactTitle(title: String): String =
    Normalizer.normalize(title, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase().replace(Regex("['’`]"), "").replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

private class RockitSong(val url: String, val title: String, val album: String)

private val LIST_ITEM = Regex("""<a href="(https://www\.rockit\.it/[^/"]+/canzone/[^"]+)" class='list'><span class='tito'>(.*?) testo</span><span class='albo'>Album: (.*?)</span></a>""", RegexOption.DOT_MATCHES_ALL)
private val LYRICS_BLOCK = Regex("""<h2>TESTO</h2>(.*?)<h2>ALBUM E INFORMAZIONI</h2>""", RegexOption.DOT_MATCHES_ALL)

/** The words of a song page: null when there is no text block; "" for an instrumental. */
internal fun parseRockitLyrics(html: String): String? {
    val block = LYRICS_BLOCK.find(html)?.groupValues?.get(1) ?: return null
    // The page writes `<br />` followed by a real line break: one break, not two. Its apostrophes arrive as "?" ("it?s").
    val text = unescapeHtml(block.replace(Regex("<br\\s*/?>[ \\t]*\r?\n?"), "\n").replace("</p>", "\n\n").replace(Regex("<[^>]+>"), ""))
        .replace(Regex("(?<=\\p{L})\\?(?=\\p{L})"), "'").lines().joinToString("\n") { it.trim() }
        .replace(Regex("\n{3,}"), "\n\n").trim()
    return if (text.equals("(Instrumental)", ignoreCase = true)) "" else text
}

private class MissingTrack(val releaseId: Long, val position: String, val title: String, val album: String, val artist: String)

/** Tracks of the catalog with no entry in the lyrics already written (run `lyrics` first). */
private fun missingTracks(output: File): List<MissingTrack> {
    val records = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.distinctBy { it.releaseId }
    val serializer = MapSerializer(String.serializer(), TrackLyrics.serializer())
    val json = Json { ignoreUnknownKeys = true }
    return records.flatMap { r ->
        val artist = r.artists.firstOrNull()?.name?.takeUnless { it.startsWith("Various", ignoreCase = true) } ?: return@flatMap emptyList()
        val have = File(output, "lyrics/${r.releaseId}.json").takeIf { it.exists() }?.let { json.decodeFromString(serializer, it.readText()).keys }.orEmpty()
        r.tracklist.filter { it.type == "track" && it.title.isNotBlank() && it.position !in have }.map { MissingTrack(r.releaseId, it.position, it.title, r.title, artist) }
    }
}

internal fun fetchRockitLyrics(output: File, cache: File) {
    val client = RockitClient(File(cache, "rockit"))
    val sitemap = client.get("sitemap-band.xml", "https://www.rockit.it/sitemap-band.xml") ?: error("rockit.it: sitemap not available")
    val bands = Regex("<loc>https://www\\.rockit\\.it/([^/<]+)</loc>").findAll(sitemap).map { it.groupValues[1] }.associateBy(::slug)
    val missing = missingTracks(output)
    val byArtist = missing.groupBy { it.artist }.filterKeys { slug(it) in bands }
    log("rockit: ${missing.size} tracks without lyrics, ${byArtist.size} artists with a page on rockit.it (${byArtist.values.sumOf { it.size }} tracks)")
    // What an earlier run decided stays (those tracks are no longer "missing" once `lyrics` has merged them).
    val matches = sortedMapOf<Long, MutableMap<String, TrackLyrics>>().also { m -> readRockitMatches(cache).forEach { (id, byPosition) -> m[id] = byPosition.toMutableMap() } }
    var songs = 0; var instrumental = 0; var empty = 0
    byArtist.entries.forEachIndexed { i, (artist, tracks) ->
        val band = bands.getValue(slug(artist))
        val list = client.get("testi-$band.html", "https://www.rockit.it/$band/testi") ?: return@forEachIndexed
        val items = LIST_ITEM.findAll(list).map { RockitSong(it.groupValues[1], unescapeHtml(it.groupValues[2]).trim(), unescapeHtml(it.groupValues[3]).trim()) }.toList()
        if (items.isEmpty()) return@forEachIndexed
        val byTitle = items.groupBy { exactTitle(it.title) }
        tracks.forEach { t ->
            val candidates = byTitle[exactTitle(t.title)] ?: return@forEach
            val song = candidates.firstOrNull { LyricsMatch.normalize(it.album) == LyricsMatch.normalize(t.album) } ?: candidates.first()
            val page = client.get("song-${song.url.substringAfterLast('/')}.html", song.url) ?: return@forEach
            val text = parseRockitLyrics(page)
            when {
                text == null || (text.isNotEmpty() && text.length < 20) -> empty++
                text.isEmpty() -> { instrumental++; matches.getOrPut(t.releaseId) { linkedMapOf() }[t.position] = TrackLyrics(instrumental = true, title = t.title, site = "rockit") }
                else -> { songs++; matches.getOrPut(t.releaseId) { linkedMapOf() }[t.position] = TrackLyrics(text = text, title = t.title, site = "rockit") }
            }
        }
        if ((i + 1) % 10 == 0) log("  ${i + 1}/${byArtist.size} artists, $songs texts so far")
    }
    File(cache, "rockit/matches.json").writeAtomically(
        Json { encodeDefaults = false; explicitNulls = false; prettyPrint = false }.encodeToString(
            MapSerializer(Long.serializer(), MapSerializer(String.serializer(), TrackLyrics.serializer())), matches,
        ),
    )
    log("rockit: $songs texts, $instrumental instrumental, $empty pages without text, for ${matches.size} releases. Now run `lyrics` to merge them.")
}

/** What [fetchRockitLyrics] decided, by release id and position (empty when it never ran). */
internal fun readRockitMatches(cache: File): Map<Long, Map<String, TrackLyrics>> {
    val file = File(cache, "rockit/matches.json").takeIf { it.exists() } ?: return emptyMap()
    return Json { ignoreUnknownKeys = true }.decodeFromString(MapSerializer(Long.serializer(), MapSerializer(String.serializer(), TrackLyrics.serializer())), file.readText())
}
