package com.ilsecondodasinistra.discography.core.data.recognition

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ilsecondodasinistra.discography.core.data.AppDataStores
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** How a recognition ended. */
@Serializable
enum class RecognitionResult { Played, NotInCollection, NotRecognized, RateLimited, Unreachable }

/** One "Riconosci il disco": when, what Shazam heard (blank when nothing was recognised) and what was put on. */
@Serializable
data class RecognitionEntry(
    /** Epoch millis. */
    val at: Long,
    val result: RecognitionResult,
    val title: String = "",
    val artist: String = "",
    val album: String? = null,
    /** The record put on, when one was. */
    val recordKey: String? = null,
    val recordTitle: String? = null,
    /** What went wrong, for the failures: "HTTP 429, aspetta 30 s", the network error. Helps to see on which network it happens. */
    val detail: String? = null,
)

/**
 * The last [LIMIT] recognitions of this device. Kept in the `discography` preferences file: local to the device, not in backups and not synced.
 */
class RecognitionHistory internal constructor(stores: AppDataStores) {
    private val store = stores.state
    private val serializer = ListSerializer(RecognitionEntry.serializer())
    private val json = Json { ignoreUnknownKeys = true }

    /** Newest first. */
    val entries: Flow<List<RecognitionEntry>> = store.data.map { decode(it[KEY]) }

    suspend fun add(entry: RecognitionEntry) {
        store.edit { it[KEY] = encode((listOf(entry) + decode(it[KEY])).take(LIMIT)) }
    }

    suspend fun remove(at: Long) {
        store.edit { prefs -> prefs[KEY] = encode(decode(prefs[KEY]).filterNot { it.at == at }) }
    }

    suspend fun clear() {
        store.edit { it.remove(KEY) }
    }

    private fun decode(text: String?): List<RecognitionEntry> =
        if (text.isNullOrEmpty()) emptyList() else runCatching { json.decodeFromString(serializer, text) }.getOrDefault(emptyList())

    private fun encode(entries: List<RecognitionEntry>): String = json.encodeToString(serializer, entries)

    companion object {
        const val LIMIT = 100
        private val KEY = stringPreferencesKey("recognition_history")
    }
}
