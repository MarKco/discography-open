package com.ilsecondodasinistra.discography.core.data.lastfm

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class LastfmException(val reason: Reason, message: String? = null, cause: Throwable? = null) : Exception(message ?: reason.name, cause) {
    /** [NoUser]: the profile does not exist or its listening is private. [Busy]: Last.fm asks to slow down or is overloaded, worth trying again later. */
    enum class Reason { NoKey, NoUser, Busy, Network, Server }
}

/** One play as Last.fm tells it. [at] is epoch seconds; [cover] is the album picture (null when Last.fm has none). */
data class LastfmPlay(val at: Long, val artist: String, val album: String, val track: String, val cover: String?)

/** A page of plays, newest first. [total] counts what the request asked for (the range), not the whole history. */
data class LastfmPage(val total: Int, val plays: List<LastfmPlay>)

/** What Last.fm knows of an album: its tracks and how long they are. [seconds] is null when Last.fm has no length for any of them. */
data class LastfmAlbumInfo(val trackCount: Int, val seconds: Int?, val cover: String?, val tracks: List<LastfmTrack>)

data class LastfmTrack(val name: String, val seconds: Int?)

/** What the download needs from Last.fm: the real [LastfmApi], or a fake in the tests. */
interface LastfmSource {
    val hasKey: Boolean
    suspend fun recent(user: String, to: Long? = null, from: Long? = null, limit: Int = LastfmApi.PAGE_SIZE): LastfmPage
    suspend fun albumInfo(artist: String, album: String): LastfmAlbumInfo?
}

/** The little bit of the Last.fm API the app needs (public profile: only the API key and the user name, nothing is written). */
class LastfmApi internal constructor() : LastfmSource {
    private val json = Json { ignoreUnknownKeys = true }
    private val gate = Mutex()
    @Volatile
    private var lastCall = 0L

    override val hasKey: Boolean get() = LastfmKey.VALUE.isNotBlank()

    /**
     * The plays of [user] up to [to] (inclusive; null = the newest) and after [from], [PAGE_SIZE] at a time, newest first. The "now playing" entry has no date and is left out.
     * Asking again with `to` = the oldest play of the page walks back through the history without depending on page numbers, which shift when a new play arrives.
     */
    override suspend fun recent(user: String, to: Long?, from: Long?, limit: Int): LastfmPage {
        val body = call("user.getrecenttracks", "user" to user, "limit" to limit.toString(), "to" to to?.toString(), "from" to from?.toString())
        return unreadable { page(body) }
    }

    private fun page(body: JsonObject): LastfmPage {
        val recent = body["recenttracks"]?.jsonObject ?: throw LastfmException(LastfmException.Reason.Server, "no recenttracks")
        val total = recent["@attr"]?.jsonObject?.get("total")?.jsonPrimitive?.content?.toIntOrNull() ?: 0
        val plays = recent.items("track").mapNotNull { track ->
            if (track["@attr"]?.jsonObject?.get("nowplaying") != null) return@mapNotNull null
            val at = track["date"]?.jsonObject?.get("uts")?.jsonPrimitive?.content?.toLongOrNull() ?: return@mapNotNull null
            val name = track["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
            LastfmPlay(
                at = at,
                artist = track["artist"]?.jsonObject?.get("#text")?.jsonPrimitive?.content.orEmpty(),
                album = track["album"]?.jsonObject?.get("#text")?.jsonPrimitive?.content.orEmpty(),
                track = name,
                cover = coverOf(track["image"]),
            )
        }
        return LastfmPage(total, plays)
    }

    /** The tracks of an album; null when Last.fm does not know it. */
    override suspend fun albumInfo(artist: String, album: String): LastfmAlbumInfo? {
        val body = try {
            call("album.getinfo", "artist" to artist, "album" to album, "autocorrect" to "1")
        } catch (e: LastfmException) {
            if (e.reason == LastfmException.Reason.NoUser) return null
            throw e
        }
        return unreadable {
            val info = body["album"]?.jsonObject ?: return@unreadable null
            val tracks = info["tracks"]?.jsonObject?.items("track").orEmpty().map { t ->
                LastfmTrack(t["name"]?.jsonPrimitive?.content.orEmpty(), t["duration"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 })
            }
            if (tracks.isEmpty()) return@unreadable null
            val lengths = tracks.mapNotNull { it.seconds }
            // A length is only trusted when every track has one: a partial sum would pass for the whole album.
            val total = if (lengths.size == tracks.size) lengths.sum() else null
            LastfmAlbumInfo(tracks.size, total, coverOf(info["image"]), tracks)
        }
    }

    /** An answer that is not shaped as expected (a field that is a string where an object was, a list that is not one) is a Last.fm problem, not a crash. */
    private inline fun <T> unreadable(read: () -> T): T = try {
        read()
    } catch (e: IllegalArgumentException) {
        throw LastfmException(LastfmException.Reason.Server, "unexpected answer", e)
    } catch (e: IllegalStateException) {
        throw LastfmException(LastfmException.Reason.Server, "unexpected answer", e)
    }

    private suspend fun call(method: String, vararg params: Pair<String, String?>): JsonObject = withContext(Dispatchers.IO) {
        if (!hasKey) throw LastfmException(LastfmException.Reason.NoKey)
        pace()
        val query = buildString {
            append("method=").append(method).append("&api_key=").append(LastfmKey.VALUE).append("&format=json")
            for ((k, v) in params) if (v != null) append('&').append(k).append('=').append(URLEncoder.encode(v, "UTF-8"))
        }
        val (code, text) = open("https://ws.audioscrobbler.com/2.0/?$query")
        val body = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
        val error = body?.get("error")?.jsonPrimitive?.intOrNull
        when {
            error != null -> throw LastfmException(
                when (error) {
                    // 6 = invalid parameters (user or album not found), 17 = the profile is private.
                    6, 17 -> LastfmException.Reason.NoUser
                    // 10 = invalid API key, 26 = suspended API key: nothing will work until the key changes.
                    10, 26 -> LastfmException.Reason.NoKey
                    // 8 = operation failed, 11 = service offline, 16 = temporary error, 29 = rate limit exceeded.
                    8, 11, 16, 29 -> LastfmException.Reason.Busy
                    else -> LastfmException.Reason.Server
                },
                "error $error: ${body["message"]?.jsonPrimitive?.content}\n${httpDescription(method, query, code, text)}",
            )
            code == 429 || code in 500..599 -> throw LastfmException(LastfmException.Reason.Busy, httpDescription(method, query, code, text))
            code != 200 || body == null -> throw LastfmException(LastfmException.Reason.Server, httpDescription(method, query, code, text))
            else -> body
        }
    }

    /** The whole exchange of a failed call, for the log: status, request (the API key hidden) and the start of the answer. */
    private fun httpDescription(method: String, query: String, code: Int, text: String): String {
        val safe = query.replace(Regex("api_key=[^&]*"), "api_key=***")
        val answer = text.trim().ifEmpty { "(empty body)" }.take(MAX_BODY)
        return "HTTP $code on GET /2.0/?$safe\nResponse ($method): $answer"
    }

    /** Last.fm allows about five calls a second: stay well under it. */
    private suspend fun pace() = gate.withLock {
        val wait = MIN_INTERVAL_MS - (System.currentTimeMillis() - lastCall)
        if (wait > 0) delay(wait)
        lastCall = System.currentTimeMillis()
    }

    private fun open(url: String): Pair<Int, String> {
        val connection = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 40_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
        } catch (e: IOException) {
            throw LastfmException(LastfmException.Reason.Network, cause = e)
        }
        try {
            val code = connection.responseCode
            // Errors carry their JSON body on the error stream.
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            return code to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } catch (e: IOException) {
            throw LastfmException(LastfmException.Reason.Network, cause = e)
        } finally {
            connection.disconnect()
        }
    }

    /** Last.fm gives a list as an object when it holds one element. */
    private fun JsonObject.items(key: String): List<JsonObject> = when (val v = this[key]) {
        is JsonArray -> v.map { it.jsonObject }
        is JsonObject -> listOf(v)
        else -> emptyList()
    }

    /** The 174 px picture (enough for a thumbnail); the grey star Last.fm gives to albums without one is no picture. */
    private fun coverOf(images: JsonElement?): String? {
        val list = (images as? JsonArray)?.map { it.jsonObject } ?: return null
        val url = (list.firstOrNull { it["size"]?.jsonPrimitive?.content == "large" } ?: list.lastOrNull())?.get("#text")?.jsonPrimitive?.content
        return url?.takeIf { it.isNotBlank() && PLACEHOLDER !in it }
    }

    companion object {
        const val PAGE_SIZE = 200
        private const val MIN_INTERVAL_MS = 300L
        private const val MAX_BODY = 1500
        private const val USER_AGENT = "DiscographyOffline/1.0 +personal-use"
        private const val PLACEHOLDER = "2a96cbd8b46e442fc41c2b86b821562f"
    }
}
