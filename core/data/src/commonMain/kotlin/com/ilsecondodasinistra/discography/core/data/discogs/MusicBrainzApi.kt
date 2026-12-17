package com.ilsecondodasinistra.discography.core.data.discogs

import com.ilsecondodasinistra.discography.core.catalog.MbFetch
import com.ilsecondodasinistra.discography.core.catalog.MbFind
import com.ilsecondodasinistra.discography.core.catalog.MusicBrainz
import com.ilsecondodasinistra.discography.core.catalog.MusicBrainzCredits
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.ilsecondodasinistra.discography.core.model.MoodTag
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * Where an artist comes from, asked to MusicBrainz for the artists of releases added from Discogs (the catalog
 * shipped in the APK already has the nationality of the collection's artists). Best effort: any failure is just "unknown".
 * One request per second at most, as MusicBrainz asks.
 */
class MusicBrainzApi internal constructor() {
    private val json = Json { ignoreUnknownKeys = true }
    private val gate = Mutex()
    private var lastCall = 0L

    /** What a lookup found. [Unreachable] is worth trying again later; [None] is an answer. */
    sealed interface Lookup {
        /** [memberGenders]: one character per member when the artist is a band ([MusicBrainz.memberGenders]), else "". */
        data class Found(val match: MusicBrainz.Match, val memberGenders: String = "") : Lookup
        data object None : Lookup
        data object Unreachable : Lookup
    }

    /**
     * What MusicBrainz knows about the artist named [name] (nationality, type, years, gender). For a band it also asks
     * who the members are and what their genders are (two more requests). Only a network problem or a busy server is
     * [Lookup.Unreachable]; an answer that can't be read about the members just leaves them unknown.
     */
    suspend fun lookup(name: String): Lookup {
        val body = when (val r = get(MusicBrainz.searchUrl(name))) {
            Response.Failed -> return Lookup.Unreachable
            Response.Rejected -> return Lookup.None
            is Response.Body -> r.text
        }
        val match = runCatching { MusicBrainz.pick(name, json.parseToJsonElement(body).jsonObject) }.getOrNull() ?: return Lookup.None
        if (match.type != "Group" || match.id.isBlank()) return Lookup.Found(match)
        val relations = when (val r = get(MusicBrainz.lookupUrl(match.id))) {
            Response.Failed -> return Lookup.Unreachable
            Response.Rejected -> return Lookup.Found(match)
            is Response.Body -> r.text
        }
        val members = runCatching { MusicBrainz.memberIds(json.parseToJsonElement(relations).jsonObject) }.getOrNull() ?: return Lookup.Found(match)
        val known = mutableMapOf<String, String>()
        for (chunk in members.chunked(MusicBrainz.IDS_PER_SEARCH)) {
            val genders = when (val r = get(MusicBrainz.searchByIdsUrl(chunk))) {
                Response.Failed -> return Lookup.Unreachable
                Response.Rejected -> continue
                is Response.Body -> r.text
            }
            runCatching { MusicBrainz.genders(json.parseToJsonElement(genders).jsonObject) }.getOrNull()?.let { known += it }
        }
        return Lookup.Found(match, MusicBrainz.memberGenders(members, known))
    }

    /** What MusicBrainz knows about the first release of a Discogs master. [Unreachable] is worth trying again later. */
    sealed interface DateLookup {
        /** [date] is null when the master isn't linked to a release group, or the group has no date. */
        data class Found(val date: String?) : DateLookup
        data object Unreachable : DateLookup
    }

    /** First release date (`YYYY[-MM[-DD]]`) of the release group linked to the Discogs master [masterId]: one exact request. */
    suspend fun firstReleaseDate(masterId: Long): DateLookup = when (val r = get(MusicBrainz.releaseGroupByMasterUrl(masterId))) {
        Response.Failed -> DateLookup.Unreachable
        Response.Rejected -> DateLookup.Found(null)
        is Response.Body -> DateLookup.Found(runCatching { MusicBrainz.firstReleaseDate(json.parseToJsonElement(r.text).jsonObject) }.getOrNull())
    }

    /** The secondary types MusicBrainz gives to the release group of a Discogs master. [Unreachable] is worth trying again later. */
    sealed interface TagsLookup {
        data class Found(val tags: List<MoodTag>?) : TagsLookup
        data object Unreachable : TagsLookup
    }

    sealed interface TypesLookup {
        /** [types] is null when MusicBrainz doesn't know the master (not linked to a release group, or an unreadable answer). */
        data class Found(val types: List<String>?) : TypesLookup
        data object Unreachable : TypesLookup
    }

    /** The secondary types ("Live", "Compilation"…) of the release group linked to the Discogs master [masterId]: two exact requests. */
    suspend fun releaseGroupTypes(masterId: Long): TypesLookup {
        val link = when (val r = get(MusicBrainz.releaseGroupByMasterUrl(masterId))) {
            Response.Failed -> return TypesLookup.Unreachable
            Response.Rejected -> return TypesLookup.Found(null)
            is Response.Body -> r.text
        }
        val group = runCatching { MusicBrainzCredits.groupId(json.parseToJsonElement(link).jsonObject) }.getOrNull() ?: return TypesLookup.Found(null)
        return when (val r = get(MusicBrainzCredits.releaseGroupUrl(group))) {
            Response.Failed -> TypesLookup.Unreachable
            Response.Rejected -> TypesLookup.Found(null)
            is Response.Body -> TypesLookup.Found(runCatching { MusicBrainzCredits.secondaryTypes(json.parseToJsonElement(r.text).jsonObject) }.getOrNull())
        }
    }

    /** Community tags and genres of the release group linked to the Discogs master [masterId] (two requests); `Found(null)` = nothing linked. */
    suspend fun releaseGroupTags(masterId: Long): TagsLookup {
        val link = when (val r = get(MusicBrainz.releaseGroupByMasterUrl(masterId))) {
            Response.Failed -> return TagsLookup.Unreachable
            Response.Rejected -> return TagsLookup.Found(null)
            is Response.Body -> r.text
        }
        val group = runCatching { MusicBrainzCredits.groupId(json.parseToJsonElement(link).jsonObject) }.getOrNull() ?: return TagsLookup.Found(null)
        return when (val r = get(MusicBrainzCredits.releaseGroupUrl(group).replace("?fmt=json", "?inc=tags+genres&fmt=json"))) {
            Response.Failed -> TagsLookup.Unreachable
            Response.Rejected -> TagsLookup.Found(null)
            is Response.Body -> TagsLookup.Found(
                runCatching {
                    val body = json.parseToJsonElement(r.text).jsonObject
                    listOf("tags", "genres").flatMap { key ->
                        body[key]?.jsonArray.orEmpty().mapNotNull { t ->
                            val o = t.jsonObject
                            val name = o["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                            MoodTag(name, o["count"]?.jsonPrimitive?.intOrNull ?: 0)
                        }
                    }
                }.getOrNull(),
            )
        }
    }

    /**
     * The MusicBrainz release to take the credits of a Discogs release from (see [MusicBrainzCredits.find]: exact links only, up to
     * five requests, one per second). [MbFind.Unreachable] is worth trying again later; `Found(null)` is an answer ("nothing there").
     */
    suspend fun releaseCredits(masterId: Long?, releaseId: Long, year: Int?, country: String?, discogsTracks: Int): MbFind =
        MusicBrainzCredits.find(masterId, releaseId, year, country, discogsTracks) { _, url ->
            when (val r = get(url)) {
                is Response.Body -> MbFetch.Body(r.text)
                Response.Rejected -> MbFetch.Missing
                Response.Failed -> MbFetch.Failed
            }
        }

    private sealed interface Response {
        data class Body(val text: String) : Response

        /** A 4xx: asking again won't change it. */
        data object Rejected : Response

        /** Network problem, rate limit or server error: worth trying later. */
        data object Failed : Response
    }

    /** The body of [url], one request per second at most. */
    private suspend fun get(url: String): Response = withContext(Dispatchers.IO) {
        gate.withLock {
            val wait = MIN_INTERVAL_MS - (System.currentTimeMillis() - lastCall)
            if (wait > 0) delay(wait)
            lastCall = System.currentTimeMillis()
            runCatching {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 15_000
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    when (connection.responseCode) {
                        200 -> Response.Body(connection.inputStream.bufferedReader().readText())
                        429 -> Response.Failed
                        in 400..499 -> Response.Rejected
                        else -> Response.Failed
                    }
                } finally {
                    connection.disconnect()
                }
            }.getOrDefault(Response.Failed)
        }
    }

    private companion object {
        const val MIN_INTERVAL_MS = 1_100L
        const val USER_AGENT = "DiscographyOffline/1.0 (personal offline vinyl catalog)"
    }
}
