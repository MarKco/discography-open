package com.ilsecondodasinistra.discography.core.catalog

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Reading the answers of Genius' official API (`api.genius.com`) into [TrackNote]s: shared by the importer step and the app (records added from Discogs). */
object GeniusNotes {
    /** The song for a track: a hit by the same artist (any of a "A & B") and the same title (notes like "(2023 Remaster)" ignored), the one with most annotations: id and annotation count. */
    fun pickSong(searchJson: String, artist: String, title: String): Pair<Long, Int>? {
        val hits = runCatching { Json.parseToJsonElement(searchJson).jsonObject["response"]?.jsonObject?.get("hits")?.jsonArray }.getOrNull() ?: return null
        val wantedArtist = LyricsMatch.normalizeArtist(artist)
        val wantedTitle = LyricsMatch.normalize(title)
        return hits.mapNotNull { it.jsonObject["result"] as? JsonObject }.filter { r ->
            val primary = r["primary_artist"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull.orEmpty()
            val names = listOf(primary) + primary.split(Regex("""\s*(?:&|,|\bfeat\.?|\band\b)\s*""", RegexOption.IGNORE_CASE))
            names.any { LyricsMatch.normalizeArtist(it) == wantedArtist } && LyricsMatch.normalize(r["title"]?.jsonPrimitive?.contentOrNull.orEmpty()) == wantedTitle
        }.maxByOrNull { it["annotation_count"]?.jsonPrimitive?.intOrNull ?: 0 }
            ?.let { (it["id"] as JsonPrimitive).content.toLong() to (it["annotation_count"]?.jsonPrimitive?.intOrNull ?: 0) }
    }

    /** The next page number of a referents answer, null on the last one. */
    fun nextPage(referentsJson: String): Int? =
        runCatching { Json.parseToJsonElement(referentsJson).jsonObject["response"]?.jsonObject?.get("next_page")?.jsonPrimitive?.intOrNull }.getOrNull()

    /** The notes of a song from its referent pages: accepted annotations only, the best of each fragment, the most voted first. */
    fun notesOf(pages: List<String>): List<TrackNote> = pages.flatMap { page ->
        (runCatching { Json.parseToJsonElement(page).jsonObject["response"]?.jsonObject?.get("referents")?.jsonArray }.getOrNull() ?: JsonArray(emptyList())).mapNotNull { ref ->
            val r = ref.jsonObject
            val annotation = r["annotations"]?.jsonArray?.map { it.jsonObject }?.filter { it["state"]?.jsonPrimitive?.contentOrNull == "accepted" }
                ?.maxByOrNull { it["votes_total"]?.jsonPrimitive?.intOrNull ?: 0 } ?: return@mapNotNull null
            val text = annotation["body"]?.jsonObject?.get("plain")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.length >= 12 } ?: return@mapNotNull null
            val fragment = r["fragment"]?.jsonPrimitive?.contentOrNull.orEmpty().trim().let { if (it.startsWith("[") && it.endsWith("]")) "" else it }
            TrackNote(fragment, text, annotation["votes_total"]?.jsonPrimitive?.intOrNull ?: 0, annotation["verified"]?.jsonPrimitive?.booleanOrNull ?: false)
        }
    }.sortedByDescending { it.votes }.take(25)

    /** The song description ("About" box) from `/songs/<id>`; null when Genius has none (many songs have only "?"). */
    fun descriptionOf(json: String): TrackNote? {
        val plain = runCatching { Json.parseToJsonElement(json).jsonObject["response"]?.jsonObject?.get("song")?.jsonObject?.get("description")?.jsonObject?.get("plain")?.jsonPrimitive?.contentOrNull }.getOrNull()?.trim()
        return plain?.takeIf { it.length >= 20 && it != "?" }?.let { TrackNote(fragment = "", text = it, description = true) }
    }
}
