package com.ilsecondodasinistra.discography.importer

import com.ilsecondodasinistra.discography.core.catalog.MusicBrainz
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * MusicBrainz requests with an on-disk cache (raw responses under `musicbrainz/<discogsId>.json`, so an
 * interrupted run resumes). MusicBrainz allows one request per second and asks for a User-Agent that identifies the app.
 */
class MusicBrainzClient(private val cacheDir: File) {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build()
    private var lastCall = 0L
    private var notFound = false

    /** The release group MusicBrainz links to a Discogs master (cached under `<masterId>.rg`); null when not linked or failing. */
    fun releaseGroup(masterId: Long): String? = get("$masterId.rg", MusicBrainz.releaseGroupByMasterUrl(masterId))

    fun isCached(cacheKey: String) = File(cacheDir, "musicbrainz/$cacheKey.json").exists()

    /** The search response for [name] (cached under [cacheKey]: the Discogs id, or `<id>.alias`); null when it keeps failing. */
    fun search(cacheKey: String, name: String): String? = get(cacheKey, MusicBrainz.searchUrl(name))

    /** The response of [url], cached under [cacheKey] (`<id>.members`, `<id>.membergenders.<n>`…); null when it keeps failing. */
    fun get(cacheKey: String, url: String): String? {
        val file = File(cacheDir, "musicbrainz/$cacheKey.json")
        if (file.exists()) return file.readText().takeIf { it.isNotBlank() }
        notFound = false
        val body = request(url)
        // A 404 is an answer ("not linked"): kept as an empty file so the next run doesn't ask again.
        if (body == null) {
            if (notFound) file.writeAtomically("")
            return null
        }
        file.writeAtomically(body)
        return body
    }

    private fun request(url: String): String? {
        repeat(5) { attempt ->
            val wait = MIN_INTERVAL_MS - (System.currentTimeMillis() - lastCall)
            if (wait > 0) Thread.sleep(wait)
            lastCall = System.currentTimeMillis()
            try {
                val response = http.send(
                    HttpRequest.newBuilder(URI(url)).header("User-Agent", USER_AGENT).header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(30)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
                when (response.statusCode()) {
                    200 -> return response.body()
                    // 503 = too many requests: wait and try again. Another 4xx won't change by asking again.
                    in 400..499 -> if (response.statusCode() != 429) {
                        if (response.statusCode() == 404) notFound = true else log("  ! $url -> HTTP ${response.statusCode()}")
                        return null
                    } else Thread.sleep(5_000L * (attempt + 1))
                    else -> { log("  ! $url -> HTTP ${response.statusCode()}"); Thread.sleep(5_000L * (attempt + 1)) }
                }
            } catch (e: Exception) {
                log("  ! $url: ${e.message}, retry ${attempt + 1}")
                Thread.sleep(5_000L * (attempt + 1))
            }
        }
        return null
    }

    private companion object {
        const val MIN_INTERVAL_MS = 1_100L
        const val USER_AGENT = "DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)"
    }
}
