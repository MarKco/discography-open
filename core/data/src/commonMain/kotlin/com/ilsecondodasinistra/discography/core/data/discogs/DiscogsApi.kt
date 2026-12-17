package com.ilsecondodasinistra.discography.core.data.discogs

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class DiscogsException(val reason: Reason, message: String? = null, cause: Throwable? = null) : Exception(message ?: reason.name, cause) {
    enum class Reason { NoToken, NotFound, RateLimited, Network, Server }
}

/** The little bit of the Discogs API the app needs: GET a release/master/artist, download an image. */
class DiscogsApi internal constructor() {
    private val json = Json { ignoreUnknownKeys = true }
    private val gate = Mutex()
    @Volatile
    private var lastCall = 0L

    val hasToken: Boolean get() = DiscogsToken.VALUE.isNotBlank()

    /** `kind` is `release`, `master` or `artist`. */
    suspend fun get(kind: String, id: Long, throttled: Boolean = false): JsonObject = getPath("${kind}s/$id", throttled)

    /** Any API path (`marketplace/price_suggestions/123`). */
    suspend fun getPath(path: String, throttled: Boolean = false): JsonObject = withContext(Dispatchers.IO) {
        if (!hasToken) throw DiscogsException(DiscogsException.Reason.NoToken)
        // A call in the foreground doesn't wait, but counts: the paced bulk work keeps its distance from it
        // (Discogs allows 60 requests a minute for both together).
        if (throttled) pace() else lastCall = System.currentTimeMillis()
        val body = open("https://api.discogs.com/$path", authorized = true) { it.inputStream.bufferedReader().readText() }
        json.parseToJsonElement(body).jsonObject
    }

    /** Bulk work (restoring images) stays under Discogs' 60 requests/minute. */
    private suspend fun pace() = gate.withLock {
        val wait = MIN_INTERVAL_MS - (System.currentTimeMillis() - lastCall)
        if (wait > 0) delay(wait)
        lastCall = System.currentTimeMillis()
    }

    /** Downloads [url] into [target] (through a `.part` file). */
    suspend fun download(url: String, target: File) = withContext(Dispatchers.IO) {
        target.parentFile?.mkdirs()
        val part = File(target.path + ".part")
        open(url, authorized = false) { c -> part.outputStream().use { out -> c.inputStream.use { it.copyTo(out) } } }
        if (!part.renameTo(target)) throw IOException("rename ${part.path}")
    }

    private fun <T> open(url: String, authorized: Boolean, read: (HttpURLConnection) -> T): T {
        val connection = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", USER_AGENT)
                if (authorized) setRequestProperty("Authorization", "Discogs token=${DiscogsToken.VALUE}")
            }
        } catch (e: IOException) {
            throw DiscogsException(DiscogsException.Reason.Network, cause = e)
        }
        try {
            return when (val code = connection.responseCode) {
                200 -> read(connection)
                404 -> throw DiscogsException(DiscogsException.Reason.NotFound)
                429 -> throw DiscogsException(DiscogsException.Reason.RateLimited)
                else -> throw DiscogsException(DiscogsException.Reason.Server, "HTTP $code")
            }
        } catch (e: IOException) {
            throw DiscogsException(DiscogsException.Reason.Network, cause = e)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val MIN_INTERVAL_MS = 1_100L
        const val USER_AGENT = "DiscographyOffline/1.0 +personal-use"
    }
}
