package com.ilsecondodasinistra.shazam

import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** A song the recognition found. */
data class RecognizedSong(
    /** Shazam's own id of the song. */
    val key: String?,
    val title: String,
    val artist: String,
    val album: String?,
    val label: String?,
    /** As Shazam writes it: usually the year. */
    val released: String?,
    val isrc: String?,
    val coverUrl: String?,
    /** Where in the song the recognised sample starts, in seconds, as the server reports it (null when it does not say). */
    val offsetSeconds: Double?,
)

sealed interface ShazamResult {
    data class Match(val song: RecognizedSong) : ShazamResult

    /** The server understood but knows no song for this sound; [retryAfterMs] is what it suggests before asking again. */
    data class NoMatch(val retryAfterMs: Long?) : ShazamResult

    /** HTTP 429: too many requests from this address. [retryAfterMs] is what the server asks to wait (its `Retry-After` header), null when it does not say. */
    data class RateLimited(val retryAfterMs: Long? = null) : ShazamResult

    /** No network, an unexpected status or an answer that is not what was expected. */
    data class Failure(val message: String) : ShazamResult
}

/**
 * Asks Shazam's discovery service to recognise a [SongSignature], the way its Android app does (no key, no account). The endpoint is **not a public API**: Shazam
 * can change or close it whenever it likes, so a [ShazamResult.Failure] is always a possible outcome. One request per recognition, nothing in the background.
 *
 * Only the signature travels (peaks of a spectrogram, no audio can be rebuilt from it). The position and the time zone sent are fixed values, as in SongRec: nothing about
 * the user's place leaves the device.
 */
class ShazamClient(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val userAgent: () -> String = { USER_AGENTS.random() },
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 30_000,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun recognize(signature: SongSignature): ShazamResult = withContext(Dispatchers.IO) {
        val body = requestBody(signature, clock())
        val url = "$baseUrl/${UUID.randomUUID().toString().uppercase()}/${UUID.randomUUID().toString().lowercase()}" +
            "?sync=true&webv3=true&sampling=true&connected=&shazamapiversion=v3&sharehub=true&video=v3"
        try {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                doOutput = true
                setRequestProperty("User-Agent", userAgent())
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Content-Language", "en_US")
            }
            try {
                connection.outputStream.use { it.write(body.toByteArray()) }
                when (val status = connection.responseCode) {
                    200 -> parse(connection.inputStream.use { it.readBytes().decodeToString() })
                    429 -> ShazamResult.RateLimited(parseRetryAfter(connection.getHeaderField("Retry-After")))
                    else -> ShazamResult.Failure("HTTP $status")
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: java.io.IOException) {
            ShazamResult.Failure(e.message ?: e::class.simpleName.orEmpty())
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://amp.shazam.com/discovery/v5/en/US/android/-/tag"

        private val USER_AGENTS = listOf(
            "Dalvik/2.1.0 (Linux; U; Android 6.0.1; SM-G920F Build/MMB29K)",
            "Dalvik/2.1.0 (Linux; U; Android 5.1.1; SM-J500FN Build/LMY48B)",
            "Dalvik/2.1.0 (Linux; U; Android 5.0; SM-G900F Build/LRX21T)",
            "Dalvik/2.1.0 (Linux; U; Android 6.0.1; SM-G928F Build/MMB29K)",
            "Dalvik/2.1.0 (Linux; U; Android 5.0; SM-N9005 Build/LRX21V)",
        )

        private val json = Json { ignoreUnknownKeys = true }

        /** The JSON a recognition request carries: the signature, its length and when it was taken (milliseconds since the epoch). */
        fun requestBody(signature: SongSignature, timestampMs: Long): String = buildJsonObject {
            put("geolocation", buildJsonObject {
                put("altitude", 300)
                put("latitude", 45)
                put("longitude", 2)
            })
            put("signature", buildJsonObject {
                put("samplems", (signature.numberSamples.toFloat() / signature.sampleRateHz * 1000f).toLong())
                put("timestamp", timestampMs)
                put("uri", signature.toUri())
            })
            put("timestamp", timestampMs)
            put("timezone", "Europe/Paris")
        }.toString()

        /** The `Retry-After` header as milliseconds: a number of seconds (a date is not read: null). Capped at a day so a nonsense value can't freeze anything. */
        fun parseRetryAfter(header: String?): Long? =
            header?.trim()?.toLongOrNull()?.takeIf { it >= 0 }?.coerceAtMost(86_400)?.times(1000)

        /** Reads the server's answer. */
        fun parse(text: String): ShazamResult {
            val root = try {
                json.parseToJsonElement(text) as? JsonObject
            } catch (e: Exception) {
                null
            } ?: return ShazamResult.Failure("answer is not JSON")
            val track = root["track"] as? JsonObject
            val title = track?.string("title")
            val artist = track?.string("subtitle")
            if (track == null || title == null || artist == null) {
                return ShazamResult.NoMatch((root["retryms"] as? JsonPrimitive)?.longOrNull)
            }
            val metadata = (track["sections"] as? JsonArray).orEmpty()
                .mapNotNull { it as? JsonObject }
                .firstOrNull { it.string("type") == "SONG" }
                ?.get("metadata")?.jsonArray.orEmpty()
                .mapNotNull { it as? JsonObject }
                .mapNotNull { m -> m.string("title")?.let { it to m.string("text") } }
                .toMap()
            val offset = (root["matches"] as? JsonArray)?.firstNotNullOfOrNull { (it as? JsonObject)?.get("offset")?.jsonPrimitive?.doubleOrNull }
            return ShazamResult.Match(
                RecognizedSong(
                    key = track.string("key"),
                    title = title,
                    artist = artist,
                    album = metadata["Album"],
                    label = metadata["Label"],
                    released = metadata["Released"],
                    isrc = track.string("isrc"),
                    coverUrl = (track["images"] as? JsonObject)?.string("coverart"),
                    offsetSeconds = offset,
                ),
            )
        }

        private fun JsonObject.string(name: String): String? = (this[name] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
    }
}
