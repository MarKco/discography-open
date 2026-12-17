package com.ilsecondodasinistra.discography.importer

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * Discogs API client with an on-disk response cache (so an interrupted run resumes)
 * and a conservative rate limiter (authenticated limit is 60 requests/minute).
 */
class DiscogsClient(private val token: String, private val cacheDir: File) {

    private val http = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(20))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    private var lastCall = 0L

    /**
     * Returns the cached or fetched JSON body, or null when Discogs answers 404. One that keeps failing (server
     * errors) is skipped, not cached: the run goes on and the next one tries it again.
     */
    fun get(kind: String, id: Long): String? {
        val file = File(cacheDir, "$kind/$id.json")
        if (file.exists()) return file.readText().takeIf { it.isNotBlank() }
        val body = try {
            request("https://api.discogs.com/${kind}s/$id")
        } catch (e: GaveUp) {
            log("  ! skipped $kind $id: ${e.message}")
            return null
        }
        file.writeAtomically(body ?: "")
        return body
    }

    /** A raw API path, never cached (prices change): rate limited like the rest, null on 404. */
    fun getFresh(path: String): String? = request("https://api.discogs.com/$path")

    fun isCached(kind: String, id: Long) = File(cacheDir, "$kind/$id.json").exists()

    private fun request(url: String): String? {
        repeat(6) { attempt ->
            val wait = MIN_INTERVAL_MS - (System.currentTimeMillis() - lastCall)
            if (wait > 0) Thread.sleep(wait)
            lastCall = System.currentTimeMillis()
            val response = try {
                http.send(
                    HttpRequest.newBuilder(URI(url))
                        .header("User-Agent", USER_AGENT)
                        .header("Authorization", "Discogs token=$token")
                        .timeout(Duration.ofSeconds(30))
                        .GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
            } catch (e: Exception) {
                log("  ! $url: ${e.message}, retry ${attempt + 1}")
                Thread.sleep(5_000L * (attempt + 1))
                return@repeat
            }
            val remaining = response.headers().firstValue("X-Discogs-Ratelimit-Remaining").orElse("60").toIntOrNull() ?: 60
            when (response.statusCode()) {
                200 -> {
                    if (remaining < 3) Thread.sleep(20_000)
                    return response.body()
                }
                404 -> return null
                // A token Discogs refuses won't get better by waiting.
                401, 403 -> error("Discogs refused the token (HTTP ${response.statusCode()}): check tools/discogs.token")
                429 -> { log("  ! rate limited, pausing 60s"); Thread.sleep(60_000) }
                in 400..499 -> throw GaveUp("HTTP ${response.statusCode()}")
                else -> { log("  ! $url -> HTTP ${response.statusCode()}"); Thread.sleep(5_000L * (attempt + 1)) }
            }
        }
        throw GaveUp("still failing after 6 attempts: $url")
    }

    fun download(url: String, target: File): Boolean {
        if (target.exists() && target.length() > 0) return true
        repeat(5) { attempt ->
            try {
                val response = http.send(
                    HttpRequest.newBuilder(URI(url))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "image/jpeg,image/png,image/*;q=0.8")
                        .timeout(Duration.ofSeconds(60))
                        .GET().build(),
                    HttpResponse.BodyHandlers.ofByteArray(),
                )
                when (response.statusCode()) {
                    200 -> {
                        target.parentFile.mkdirs()
                        val tmp = File(target.path + ".part")
                        tmp.writeBytes(response.body())
                        tmp.renameTo(target)
                        return true
                    }
                    404, 403 -> { log("  ! image ${response.statusCode()}: $url"); return false }
                    429 -> Thread.sleep(30_000)
                    else -> Thread.sleep(3_000L * (attempt + 1))
                }
            } catch (e: Exception) {
                log("  ! image $url: ${e.message}")
                Thread.sleep(3_000L * (attempt + 1))
            }
        }
        return false
    }

    private companion object {
        const val MIN_INTERVAL_MS = 1_050L
        const val USER_AGENT = "DiscographyOfflineImporter/1.0 +personal-use"
    }
}

fun log(message: String) = println(message)

/** A request that keeps failing (or that Discogs rejects): skipped by [DiscogsClient.get], fatal elsewhere. */
class GaveUp(message: String) : Exception(message)

/**
 * Writes [text] through a `.part` file and an atomic rename: a run killed halfway (Ctrl-C, sleep) must not
 * leave a truncated JSON that the next run would take for a cached answer.
 */
internal fun File.writeAtomically(text: String) {
    parentFile.mkdirs()
    val part = File(path + ".part")
    part.writeText(text)
    Files.move(part.toPath(), toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
}
