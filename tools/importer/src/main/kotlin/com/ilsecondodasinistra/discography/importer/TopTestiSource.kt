package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.LyricsMatch
import com.ilsecondodasinistra.discography.core.catalog.TrackLyrics
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.text.Normalizer
import java.time.Duration
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private val topTestiSerializer = MapSerializer(Long.serializer(), MapSerializer(String.serializer(), TrackLyrics.serializer()))

/** toptesti.it answers with Latin-1 in places (its JSON): UTF-8 when the bytes are valid UTF-8, else Latin-1. */
private fun decode(bytes: ByteArray): String = try {
    Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
} catch (_: CharacterCodingException) {
    String(bytes, Charsets.ISO_8859_1)
}

private class TopTestiClient(private val dir: File) {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).followRedirects(HttpClient.Redirect.NORMAL).build()
    private var last = 0L

    fun get(name: String, url: String, form: String? = null): String? {
        val file = File(dir, name)
        if (file.exists()) return file.readText()
        repeat(3) { attempt ->
            val wait = 1_100 - (System.currentTimeMillis() - last)
            if (wait > 0) Thread.sleep(wait)
            last = System.currentTimeMillis()
            try {
                val builder = HttpRequest.newBuilder(URI(url)).header("User-Agent", "DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)").timeout(Duration.ofSeconds(40))
                val request = if (form == null) builder.GET().build()
                else builder.header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(form)).build()
                val r = http.send(request, HttpResponse.BodyHandlers.ofByteArray())
                when (r.statusCode()) {
                    200 -> return decode(r.body()).also { file.writeAtomically(it) }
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

private fun nameKey(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "").lowercase().replace(Regex("['’`]"), "").replace(Regex("""[^\p{L}\p{N}_]+"""), " ").trim()

private fun hash(s: String) = MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)

private fun unescapeHtml(s: String): String =
    s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#039;", "'").replace("&#39;", "'").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
        .replace(Regex("&#(\\d+);")) { it.groupValues[1].toInt().toChar().toString() }

private val SONG_LINK = Regex("""<a[^>]*href="(/testo_[^"]+)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
private val LYRICS_P = Regex("""<p class="testo" id="testoOriginale">(.*?)</p>""", RegexOption.DOT_MATCHES_ALL)

/** The words of a song page; the line of authors in brackets that often opens them is dropped. Null when there is no text block. */
internal fun parseTopTestiLyrics(html: String): String? {
    val raw = LYRICS_P.find(html)?.groupValues?.get(1) ?: return null
    val lines = unescapeHtml(raw.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n").replace(Regex("<[^>]+>"), "")).lines().map { it.trim() }.toMutableList()
    if (lines.firstOrNull()?.let { it.startsWith("(") && it.endsWith(")") } == true) lines.removeAt(0)
    return lines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim().takeIf { it.isNotEmpty() }
}

/** Exact title, notes kept ("Addio (Intro)" is not "Addio"). */
private fun exactTitle(title: String): String =
    Normalizer.normalize(title, Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "").lowercase().replace(Regex("['’`]"), "").replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()

/**
 * Lyrics from toptesti.it for the tracks the other sources left empty. Its `robots.txt` allows everything; one request a second, cached under
 * `tools/cache/toptesti/`. The site's own search (`SrvRicerca`, azione=1, a JSON the page uses for its autocomplete) finds an artist by exact name;
 * the artist page lists every song with a link; a song page has the text in `<p id="testoOriginale">`. A title equal to ours (notes kept) gives a plain
 * text; one equal only after [LyricsMatch.cleanTitle] gives a plain text flagged as another version. Decisions in `tools/cache/toptesti/matches.json`,
 * merged by [fetchLyrics] where the other sources are empty.
 */
internal fun fetchTopTestiLyrics(output: File, cache: File) {
    val client = TopTestiClient(File(cache, "toptesti"))
    val records = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.distinctBy { it.releaseId }
    val have = records.associate { r ->
        r.releaseId to (File(output, "lyrics/${r.releaseId}.json").takeIf { it.exists() }?.let { (Json.parseToJsonElement(it.readText()) as? JsonObject)?.keys }.orEmpty())
    }
    class Missing(val releaseId: Long, val position: String, val title: String, val album: String)
    val byArtist = records.flatMap { r ->
        val artist = r.artists.firstOrNull()?.name?.takeUnless { it.startsWith("Various", ignoreCase = true) } ?: return@flatMap emptyList()
        r.tracklist.filter { it.type == "track" && it.title.isNotBlank() && it.position !in have.getValue(r.releaseId) }.map { artist to Missing(r.releaseId, it.position, it.title, r.title) }
    }.groupBy({ it.first }, { it.second })
    log("toptesti: ${byArtist.values.sumOf { it.size }} tracks without lyrics, ${byArtist.size} artists")
    val matches = sortedMapOf<Long, MutableMap<String, TrackLyrics>>().also { m -> readTopTestiMatches(cache).forEach { (id, p) -> m[id] = p.toMutableMap() } }
    var onSite = 0; var texts = 0; var loose = 0
    byArtist.entries.sortedByDescending { it.value.size }.forEachIndexed { i, (artist, tracks) ->
        val json = client.get("search-${hash(nameKey(artist))}.json", "https://www.toptesti.it/SrvRicerca", "parola=${URLEncoder.encode(artist, Charsets.UTF_8)}&azione=1") ?: return@forEachIndexed
        val page = (runCatching { Json.parseToJsonElement(json) as? JsonArray }.getOrNull() ?: JsonArray(emptyList()))
            .mapNotNull { it as? JsonObject }
            .firstOrNull { it["idTesto"]?.jsonPrimitive?.contentOrNull == "-1" && nameKey(it["artista"]?.jsonPrimitive?.contentOrNull.orEmpty()) == nameKey(artist) }
            ?.get("urlPagina")?.jsonPrimitive?.contentOrNull ?: return@forEachIndexed
        onSite++
        val html = client.get("artist-${page.trim('/')}.html", "https://www.toptesti.it$page") ?: return@forEachIndexed
        val songs = SONG_LINK.findAll(html).map { it.groupValues[1] to unescapeHtml(it.groupValues[2].replace(Regex("<[^>]+>"), "")).replace(Regex("\\s+"), " ").trim() }.distinctBy { it.first }.toList()
        val exact = songs.groupBy { exactTitle(it.second) }
        val cleaned = songs.groupBy { LyricsMatch.cleanTitle(it.second) }
        tracks.forEach { t ->
            val strict = exact[exactTitle(t.title)]?.first()
            val relaxedKey = LyricsMatch.cleanTitle(t.title).takeIf { it.length >= 3 }
            val song = strict ?: relaxedKey?.let { cleaned[it]?.firstOrNull() } ?: return@forEach
            val text = parseTopTestiLyrics(client.get("song-${song.first.trim('/')}.html", "https://www.toptesti.it${song.first}") ?: return@forEach)
            if (text == null || text.length < 40) return@forEach
            matches.getOrPut(t.releaseId) { linkedMapOf() }[t.position] = TrackLyrics(text = text, other = strict == null, title = t.title, site = "toptesti")
            texts++; if (strict == null) loose++
        }
        if ((i + 1) % 25 == 0) log("  ${i + 1}/${byArtist.size} artists, $onSite on the site, $texts texts ($loose loose)")
    }
    File(cache, "toptesti/matches.json").writeAtomically(Json { encodeDefaults = false; explicitNulls = false }.encodeToString(topTestiSerializer, matches))
    log("toptesti: $onSite artists on the site, $texts texts ($loose with a cleaned title, flagged as another version) for ${matches.size} releases. Now run `lyrics` to merge them.")
}

/** What [fetchTopTestiLyrics] decided, by release id and position (empty when it never ran). */
internal fun readTopTestiMatches(cache: File): Map<Long, Map<String, TrackLyrics>> {
    val file = File(cache, "toptesti/matches.json").takeIf { it.exists() } ?: return emptyMap()
    return Json { ignoreUnknownKeys = true }.decodeFromString(topTestiSerializer, file.readText())
}
