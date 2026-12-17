package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.LyricsMatch
import com.ilsecondodasinistra.discography.core.catalog.TrackLyrics
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.text.Normalizer
import java.time.Duration
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

private val sofaSerializer = MapSerializer(Long.serializer(), MapSerializer(String.serializer(), TrackLyrics.serializer()))
private const val SOFA = "https://www.sofasound.com/"

private class SofaClient(private val dir: File) {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).followRedirects(HttpClient.Redirect.NORMAL).build()
    private var last = 0L

    fun get(name: String, path: String): String? {
        val file = File(dir, name)
        if (file.exists()) return file.readText()
        repeat(3) { attempt ->
            val wait = 1_500 - (System.currentTimeMillis() - last)
            if (wait > 0) Thread.sleep(wait)
            last = System.currentTimeMillis()
            try {
                val r = http.send(
                    HttpRequest.newBuilder(URI(SOFA + path)).header("User-Agent", "DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)").timeout(Duration.ofSeconds(40)).GET().build(),
                    HttpResponse.BodyHandlers.ofByteArray(),
                )
                when (r.statusCode()) {
                    200 -> return decodeHtml(r.body()).also { file.writeAtomically(it) }
                    404 -> return "".also { file.writeAtomically(it) }
                    429, in 500..599 -> Thread.sleep(5_000L * (attempt + 1))
                    else -> { log("  ! $path -> HTTP ${r.statusCode()}"); return null }
                }
            } catch (e: Exception) {
                Thread.sleep(3_000L * (attempt + 1))
            }
        }
        return null
    }
}

/** The pages are old (1999) HTML: UTF-8 when it is valid, else Latin-1. */
private fun decodeHtml(bytes: ByteArray): String = try {
    Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
} catch (_: CharacterCodingException) {
    String(bytes, Charsets.ISO_8859_1)
}

private fun unescapeHtml(s: String): String =
    s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#039;", "'").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ").replace("&eacute;", "é").replace("&egrave;", "è").replace("&agrave;", "à")
        .replace(Regex("&#(\\d+);")) { it.groupValues[1].toInt().toChar().toString() }

private fun exactTitle(s: String) =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "").lowercase().replace(Regex("['’`]"), "").replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()

private val INDEX_LINK = Regex("""<a href="([^"#]+\.htm)#([^"]+)"><font[^>]*>(.*?)</font></a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

/** The text of song [anchor] of an album page: everything between its anchor and the next song's, without the page's navigation lines and the song's own title. */
internal fun parseSofasoundSong(html: String, anchor: String, title: String = ""): String? {
    val start = Regex("""<A\s+NAME=["']?${Regex.escape(anchor)}["']?\s*>""", RegexOption.IGNORE_CASE).find(html)?.range?.last ?: return null
    val next = Regex("""<A\s+NAME=["']?\d+["']?\s*>""", RegexOption.IGNORE_CASE).find(html, start + 1)?.range?.first ?: html.length
    val nav = setOf("home", "back to lyrics", "back to cd", "top of page", "back to top")
    val lines = unescapeHtml(html.substring(start, next).replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n").replace(Regex("</(p|tr|td|pre|div)>", RegexOption.IGNORE_CASE), "\n").replace(Regex("<[^>]+>"), ""))
        .lines().map { it.replace(Regex("[ \\t\\u00a0]+"), " ").trimEnd() }
    // "Top of Page" is a link the page breaks over two lines ("Top", "of Page"): at the start of a song both are navigation too.
    val navStart = nav + setOf("top", "of page")
    val body = lines.dropWhile { it.isBlank() || it.trim().lowercase() in navStart || exactTitle(it) == exactTitle(title) || it.trim().lowercase().removePrefix("a ").isEmpty() }.filterNot { it.trim().lowercase() in nav }
    val text = body.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    return text.takeIf { it.length >= 40 }
}

/**
 * The parts of a suite, divided by the titles of the record's own tracks: a line that is a title (in brackets, nested brackets or not, or alone on its line) starts a part, which runs
 * to the next such line; a line "A / B" names two parts that share the words (both get them). Only when at least two parts are found (a lone title is just a word of the song).
 */
internal fun sofasoundParts(text: String, titles: Set<String>): Map<String, String> {
    val out = linkedMapOf<String, String>(); var keys = emptyList<String>(); val buf = StringBuilder(); var found = 0
    fun flush() { if (keys.isNotEmpty() && buf.isNotBlank()) keys.forEach { out[it] = buf.toString().trim() }; buf.clear() }
    text.lines().forEach { line ->
        val parts = line.trim().trim('(', ')').split(" / ").map { exactTitle(it) }
        val heading = line.isNotBlank() && line.trim().length < 70 && parts.all { it in titles }
        if (heading) { flush(); keys = parts; found++ } else if (keys.isNotEmpty()) buf.appendLine(line)
    }
    flush()
    return if (found >= 2) out else emptyMap()
}

/**
 * Lyrics from sofasound.com, "an official Peter Hammill website" (the artist's own pages; no `robots.txt`, no notice against reading them),
 * for the tracks of Peter Hammill and Van Der Graaf (Generator) records that are still without lyrics. `lyrics.htm` lists every song with the album page and
 * anchor it is on; a request every 1.5 s, cached under `tools/cache/sofasound/`. Plain text; a title that matches exactly and sits on the page of the record's own
 * album is the same song (`other = false`), any other match (a song re-recorded or live) is flagged `other`. Decisions in `tools/cache/sofasound/matches.json`.
 */
internal fun fetchSofasoundLyrics(output: File, cache: File) {
    val client = SofaClient(File(cache, "sofasound"))
    val index = client.get("lyrix.htm", "lyrix.htm") ?: error("sofasound.com: the lyrics index is not available")
    val pages = INDEX_LINK.findAll(index).map { it.groupValues[1] }.distinct().toList()
    // The index doesn't list every song (the 2017 album is missing): every album page lists its own songs, so all of them are read.
    val titleRegex = Regex("""<FONT SIZE="\+4">(.*?)</FONT>""", RegexOption.IGNORE_CASE)
    val ownList = Regex("""<A HREF="#(\d+)">(.*?)</A>""", RegexOption.IGNORE_CASE)
    class Song(val page: String, val anchor: String, val title: String, val album: String)
    val songs = pages.flatMap { page ->
        val html = client.get("page-${page.replace('/', '_')}", page).orEmpty()
        val album = titleRegex.find(html)?.groupValues?.get(1)?.let { unescapeHtml(it.replace(Regex("<[^>]+>"), "")).trim() }.orEmpty()
        ownList.findAll(html).map { Song(page, it.groupValues[1], unescapeHtml(it.groupValues[2].replace(Regex("<[^>]+>"), "")).replace(Regex("\\s+"), " ").trim(), album) }.distinctBy { it.anchor }.toList()
    }
    log("sofasound: ${pages.size} album pages, ${songs.size} songs")
    val records = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.distinctBy { it.releaseId }
    // What an earlier run found stays (those tracks are no longer "missing" once `lyrics` has merged them).
    val matches = sortedMapOf<Long, MutableMap<String, TrackLyrics>>().also { m -> readSofasoundMatches(cache).forEach { (id, p) -> m[id] = p.toMutableMap() } }
    var found = 0; var asked = 0
    records.filter { r -> r.artists.any { a -> a.name.contains("Hammill", true) || a.name.contains("Van Der Graaf", true) } }.forEach { r ->
        val have = File(output, "lyrics/${r.releaseId}.json").takeIf { it.exists() }?.let { (Json.parseToJsonElement(it.readText()) as? JsonObject)?.keys }.orEmpty()
        val sameAlbum = songs.filter { LyricsMatch.normalize(it.album) == LyricsMatch.normalize(r.title) && it.album.isNotBlank() }
        r.tracklist.filter { it.type == "track" && it.title.isNotBlank() && it.position !in have }.forEach { t ->
            asked++
            val wanted = exactTitle(t.title)
            val cleaned = LyricsMatch.cleanTitle(t.title).takeIf { it.length >= 3 }
            // Same title on the record's own album page = the very song; the same title elsewhere, or a cleaned title, is flagged as another version.
            val own = sameAlbum.firstOrNull { exactTitle(it.title) == wanted }
            val song = own ?: songs.firstOrNull { exactTitle(it.title) == wanted } ?: cleaned?.let { c -> songs.firstOrNull { LyricsMatch.cleanTitle(it.title) == c } }
            if (song == null) {
                // a part of a suite: "(Eyewitness)" inside "A Plague of Lighthouse-Keepers"
                val titles = r.tracklist.filter { it.type == "track" }.map { exactTitle(it.title) }.toSet()
                val part = (sameAlbum + songs).firstNotNullOfOrNull { sg ->
                    client.get("page-${sg.page.replace('/', '_')}", sg.page)?.let { parseSofasoundSong(it, sg.anchor, sg.title) }?.let { sofasoundParts(it, titles)[wanted] }
                } ?: return@forEach
                matches.getOrPut(r.releaseId) { linkedMapOf() }[t.position] = TrackLyrics(text = part, other = true, title = t.title, site = "sofasound")
                found++; return@forEach
            }
            val text = client.get("page-${song.page.replace('/', '_')}", song.page)?.let { parseSofasoundSong(it, song.anchor, song.title) } ?: return@forEach
            matches.getOrPut(r.releaseId) { linkedMapOf() }[t.position] = TrackLyrics(text = text, other = own == null, title = t.title, site = "sofasound")
            found++
        }
    }
    File(cache, "sofasound/matches.json").writeAtomically(Json { encodeDefaults = false; explicitNulls = false }.encodeToString(sofaSerializer, matches))
    log("sofasound: $found texts for $asked tracks of Hammill / Van Der Graaf records without lyrics. Now run `lyrics` to merge them.")
}

/** What [fetchSofasoundLyrics] decided, by release id and position (empty when it never ran). */
internal fun readSofasoundMatches(cache: File): Map<Long, Map<String, TrackLyrics>> {
    val file = File(cache, "sofasound/matches.json").takeIf { it.exists() } ?: return emptyMap()
    return Json { ignoreUnknownKeys = true }.decodeFromString(sofaSerializer, file.readText())
}
