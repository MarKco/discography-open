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
import kotlinx.serialization.json.JsonObject

private val elSerializer = MapSerializer(Long.serializer(), MapSerializer(String.serializer(), TrackLyrics.serializer()))

/** The site pushed back (403, 429, a challenge page): the run stops, nothing is done to get around it. */
private class ElyricsBlocked(message: String) : Exception(message)

private class ElyricsClient(private val dir: File) {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).followRedirects(HttpClient.Redirect.NORMAL).build()
    private var last = 0L

    fun get(name: String, path: String): String? {
        val file = File(dir, name)
        if (file.exists()) return file.readText()
        repeat(3) { attempt ->
            val wait = 3_000 - (System.currentTimeMillis() - last)
            if (wait > 0) Thread.sleep(wait)
            last = System.currentTimeMillis()
            try {
                val r = http.send(
                    HttpRequest.newBuilder(URI("https://www.elyrics.net$path")).header("User-Agent", "DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)").timeout(Duration.ofSeconds(40)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
                when (r.statusCode()) {
                    200 -> {
                        if (r.body().contains("Just a moment", ignoreCase = true) && r.body().length < 20_000) throw ElyricsBlocked("challenge page at $path")
                        return r.body().also { file.writeAtomically(it) }
                    }
                    404 -> return "".also { file.writeAtomically(it) }
                    403, 429 -> throw ElyricsBlocked("HTTP ${r.statusCode()} at $path")
                    // 522 = Cloudflare can't reach the site for a moment: a pause and again
                    in 500..599 -> Thread.sleep(10_000L * (attempt + 1))
                    else -> { log("  ! $path -> HTTP ${r.statusCode()}"); return null }
                }
            } catch (e: ElyricsBlocked) {
                throw e
            } catch (e: Exception) {
                Thread.sleep(5_000L * (attempt + 1))
            }
        }
        return null
    }
}

private fun unescapeHtml(s: String): String =
    s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#039;", "'").replace("&#39;", "'").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
        .replace(Regex("&#(\\d+);")) { it.groupValues[1].toInt().toChar().toString() }

private fun exactTitle(s: String) =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "").lowercase().replace(Regex("['’`]"), "").replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()

/** eLyrics.net address part of an artist: lower case, no accents, letters and digits, words joined by "-". */
private fun slug(artist: String): String =
    Normalizer.normalize(artist.replace(Regex("""\s*\(\d+\)$"""), ""), Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "").lowercase().replace(Regex("['’`.]"), "")
        .replace(Regex("[^a-z0-9]+"), "-").trim('-')

private val SONG_LINK = Regex("""<a[^>]*href="(/read/[^"]+)"[^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val LYRICS_DIV = Regex("""<div id=['"]inlyr['"][^>]*>(.*?)</div>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

internal fun parseElyricsLyrics(html: String): String? {
    val block = LYRICS_DIV.find(html)?.groupValues?.get(1) ?: return null
    val text = unescapeHtml(block.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n").replace(Regex("<[^>]+>"), "")).replace(' ', ' ').lines().joinToString("\n") { it.trim() }
        .replace(Regex("\n{3,}"), "\n\n").trim()
    return text.takeIf { it.length >= 40 }
}

/**
 * Lyrics from eLyrics.net for the tracks still without, **for personal use only**: its home says the lyrics are "strictly for viewing/reading purposes only. Copying,
 * redistributing and printing is not allowed"; it is used here as one person's private copy only, like azlyrics.com (a copy that must go in no shared
 * build). `robots.txt` allows everything but its own search (never used). The artist page is guessed from the name (`/song/<initial>/<name>-lyrics.html`), it lists the songs,
 * a song page has the text in `<div id='inlyr'>`. One request every 3 s, cached under `tools/cache/elyrics/`; a 403, 429 or challenge stops the run. Plain text; a title
 * that is not exactly ours (cleaned) is flagged as another version. Decisions in `tools/cache/elyrics/matches.json`.
 */
internal fun fetchElyricsLyrics(output: File, cache: File) {
    val client = ElyricsClient(File(cache, "elyrics"))
    val records = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.distinctBy { it.releaseId }
    class Missing(val releaseId: Long, val position: String, val title: String)
    val byArtist = LinkedHashMap<String, MutableList<Missing>>()
    records.forEach { r ->
        val have = File(output, "lyrics/${r.releaseId}.json").takeIf { it.exists() }?.let { (Json.parseToJsonElement(it.readText()) as? JsonObject)?.keys }.orEmpty()
        val artists = r.artists.map { it.name }.filter { it.isNotBlank() && !it.startsWith("Various", true) }
        r.tracklist.filter { it.type == "track" && it.title.isNotBlank() && it.position !in have }.forEach { t -> artists.forEach { a -> byArtist.getOrPut(a) { mutableListOf() } += Missing(r.releaseId, t.position, t.title) } }
    }
    log("elyrics: ${byArtist.values.sumOf { it.size }} track/artist pairs without lyrics, ${byArtist.size} artists")
    val matches = sortedMapOf<Long, MutableMap<String, TrackLyrics>>().also { m -> readElyricsMatches(cache).forEach { (id, p) -> m[id] = p.toMutableMap() } }
    var onSite = 0; var texts = 0; var loose = 0
    try {
        byArtist.entries.sortedByDescending { it.value.size }.forEachIndexed { i, (artist, tracks) ->
            val s = slug(artist).takeIf { it.isNotEmpty() } ?: return@forEachIndexed
            val html = client.get("artist-$s.html", "/song/${s.first()}/$s-lyrics.html")?.takeIf { it.isNotBlank() } ?: return@forEachIndexed
            onSite++
            val songs = SONG_LINK.findAll(html).map { it.groupValues[1] to unescapeHtml(it.groupValues[2].replace(Regex("<[^>]+>"), "")).replace(Regex("(?i)\\s*lyrics\\s*$"), "").replace(Regex("\\s+"), " ").trim() }.distinctBy { it.first }.toList()
            val exact = songs.groupBy { exactTitle(it.second) }
            val cleaned = songs.groupBy { LyricsMatch.cleanTitle(it.second) }
            tracks.forEach { t ->
                if (matches[t.releaseId]?.containsKey(t.position) == true) return@forEach
                val strict = exact[exactTitle(t.title)]?.first()
                val key = LyricsMatch.cleanTitle(t.title).takeIf { it.length >= 3 && !LyricsMatch.hasPartNote(t.title) }
                val song = strict ?: key?.let { cleaned[it]?.firstOrNull() } ?: return@forEach
                val text = parseElyricsLyrics(client.get("song-${song.first.removePrefix("/read/").replace('/', '_')}", song.first) ?: return@forEach) ?: return@forEach
                matches.getOrPut(t.releaseId) { linkedMapOf() }[t.position] = TrackLyrics(text = text, other = strict == null, title = t.title, site = "elyrics")
                texts++; if (strict == null) loose++
            }
            if ((i + 1) % 20 == 0) log("  ${i + 1}/${byArtist.size} artists, $onSite on the site, $texts texts")
        }
    } catch (e: ElyricsBlocked) {
        log("elyrics: STOPPED, the site pushed back (${e.message}). What was found so far is kept; nothing was done to get around it.")
    }
    File(cache, "elyrics/matches.json").writeAtomically(Json { encodeDefaults = false; explicitNulls = false }.encodeToString(elSerializer, matches))
    log("elyrics: $onSite artists on the site, $texts texts ($loose with a cleaned title). Now run `lyrics` to merge them.")
}

/** What [fetchElyricsLyrics] decided, by release id and position (empty when it never ran). */
internal fun readElyricsMatches(cache: File): Map<Long, Map<String, TrackLyrics>> {
    val file = File(cache, "elyrics/matches.json").takeIf { it.exists() } ?: return emptyMap()
    return Json { ignoreUnknownKeys = true }.decodeFromString(elSerializer, file.readText())
}
