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

private val azSerializer = MapSerializer(Long.serializer(), MapSerializer(String.serializer(), TrackLyrics.serializer()))

/** The site asked for something other than a page (captcha, 403, 429): the run stops, nothing is done to get around it. */
private class AzBlocked(message: String) : Exception(message)

private class AzClient(private val dir: File) {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).followRedirects(HttpClient.Redirect.NORMAL).build()
    private var last = 0L

    /** The page of [url] cached as [name]; "" for a 404. Throws [AzBlocked] when the site pushes back. */
    fun get(name: String, url: String): String? {
        val file = File(dir, name)
        if (file.exists()) return file.readText()
        val wait = 3_000 - (System.currentTimeMillis() - last)
        if (wait > 0) Thread.sleep(wait)
        last = System.currentTimeMillis()
        return try {
            val r = http.send(
                HttpRequest.newBuilder(URI(url)).header("User-Agent", "DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)").timeout(Duration.ofSeconds(40)).GET().build(),
                HttpResponse.BodyHandlers.ofString(),
            )
            when (r.statusCode()) {
                200 -> {
                    if (r.body().contains("captcha", ignoreCase = true) && !r.body().contains("Usage of azlyrics.com")) throw AzBlocked("captcha at $url")
                    r.body().also { file.writeAtomically(it) }
                }
                404 -> "".also { file.writeAtomically(it) }
                403, 429 -> throw AzBlocked("HTTP ${r.statusCode()} at $url")
                else -> { log("  ! $url -> HTTP ${r.statusCode()}"); null }
            }
        } catch (e: AzBlocked) {
            throw e
        } catch (e: Exception) {
            log("  ! $url: ${e.message}"); null
        }
    }
}

/** AZLyrics addresses: lower case, letters and digits only; the artist without a leading "The". */
private fun azPart(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "").lowercase().replace(Regex("[^a-z0-9]"), "")
private fun azArtist(s: String) = azPart(s.replace(Regex("""\s*\(\d+\)$"""), "").replace(Regex("^the ", RegexOption.IGNORE_CASE), ""))

private fun unescapeHtml(s: String): String =
    s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#039;", "'").replace("&#39;", "'").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
        .replace(Regex("&#(\\d+);")) { it.groupValues[1].toInt().toChar().toString() }

private val AZ_LYRICS = Regex("""<!-- Usage of azlyrics\.com content[^>]*-->\s*(.*?)</div>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

/** The text of a song page: the block after the site's own comment, bracketed notes like "[Chorus]" kept out; null when there is none. */
internal fun parseAzLyrics(html: String): String? {
    val block = AZ_LYRICS.find(html)?.groupValues?.get(1) ?: return null
    val text = unescapeHtml(block.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n").replace(Regex("<[^>]+>"), "")).lines().map { it.trim() }
        .joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    return text.takeIf { it.length >= 40 }
}

/**
 * Lyrics from azlyrics.com for what the other sources left empty, **for personal use only** (the site's pages say third-party lyrics providers may not use its
 * content: this copy is read by one person and goes in no shared build). Its `robots.txt` allows `/lyrics/`; one request every 3 s, cached under
 * `tools/cache/azlyrics/`; a captcha, 403 or 429 stops the run. Plain text. Decisions in `tools/cache/azlyrics/matches.json`, merged by [fetchLyrics].
 */
internal fun fetchAzLyrics(output: File, cache: File) {
    val client = AzClient(File(cache, "azlyrics"))
    val records = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(output, "catalog.json").readText()).records.distinctBy { it.releaseId }
    val have = records.associate { r ->
        r.releaseId to (File(output, "lyrics/${r.releaseId}.json").takeIf { it.exists() }?.let { (Json.parseToJsonElement(it.readText()) as? JsonObject)?.keys }.orEmpty())
    }
    val missing = records.flatMap(::lyricsLines).filter { it.position !in have.getValue(it.release.releaseId) }
    log("lyrics-azlyrics: ${missing.size} tracks without lyrics")
    val matches = sortedMapOf<Long, MutableMap<String, TrackLyrics>>().also { m -> readAzMatches(cache).forEach { (id, p) -> m[id] = p.toMutableMap() } }
    var strict = 0; var loose = 0
    try {
        missing.forEachIndexed { i, line ->
            if (matches[line.release.releaseId]?.containsKey(line.position) == true) return@forEachIndexed
            val cleaned = line.title.replace(Regex("""\s*[(\[].*?[)\]]"""), "").substringBefore(" - ").substringBefore(" / ").substringBefore(" = ").replace(Regex("""^\s*\d{1,2}\s*[.)]\s+"""), "").trim()
            val titles = listOf(line.title to false, cleaned to true).filter { !it.second || !LyricsMatch.hasPartNote(line.title) }.filter { it.first.length >= 2 }.distinctBy { azPart(it.first) }
            for ((title, isCleaned) in titles) for (artist in LyricsMatch.artistVariants(line.artist).map(::azArtist).distinct()) {
                if (artist.isEmpty() || azPart(title).isEmpty()) continue
                val html = client.get("${artist}_${azPart(title)}.html", "https://www.azlyrics.com/lyrics/$artist/${azPart(title)}.html") ?: continue
                val text = parseAzLyrics(html) ?: continue
                matches.getOrPut(line.release.releaseId) { linkedMapOf() }[line.position] = TrackLyrics(text = text, other = isCleaned, title = line.title, site = "azlyrics")
                if (isCleaned) loose++ else strict++
                return@forEachIndexed
            }
            if ((i + 1) % 50 == 0) log("  ${i + 1}/${missing.size}: $strict same title, $loose cleaned title")
        }
    } catch (e: AzBlocked) {
        log("lyrics-azlyrics: STOPPED, the site pushed back (${e.message}). What was found so far is kept; nothing was done to get around it.")
    }
    File(cache, "azlyrics/matches.json").writeAtomically(Json { encodeDefaults = false; explicitNulls = false }.encodeToString(azSerializer, matches))
    log("lyrics-azlyrics: $strict with the same title, $loose with a cleaned title, for ${matches.size} releases. Now run `lyrics` to merge them.")
}

/** What [fetchAzLyrics] decided, by release id and position (empty when it never ran). */
internal fun readAzMatches(cache: File): Map<Long, Map<String, TrackLyrics>> {
    val file = File(cache, "azlyrics/matches.json").takeIf { it.exists() } ?: return emptyMap()
    return Json { ignoreUnknownKeys = true }.decodeFromString(azSerializer, file.readText())
}
