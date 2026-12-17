package com.ilsecondodasinistra.discography.core.data.songtexts

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ilsecondodasinistra.discography.core.data.AppDataStores
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** What happened to one source for one track (or, for [Kind.Summary], to a whole record). */
@Serializable
enum class TranslationLogKind {
    /** A translation went in. */
    Placed,

    /** The source had a page but it did not fit the lyrics (the reason is in [TranslationLogEntry.detail]). */
    Rejected,

    /** The source could not answer: network, refusal (403/429), a verification page. The record stays pending. */
    Failed,

    /** One line per record at the end of a run. */
    Summary,
}

/** One line of the log of the translation search for added records. [at] = epoch millis. */
@Serializable
data class TranslationLogEntry(
    val at: Long,
    val kind: TranslationLogKind,
    /** "Album – Artist" of the record. */
    val record: String,
    /** The track's position and title, blank for a summary. */
    val track: String = "",
    /** The source's name ("Infinititesti", "Libri"…), blank for a summary. */
    val source: String = "",
    val detail: String = "",
)

/**
 * The last [LIMIT] entries (and at most [DAYS] days) of the search for translations of the records added from the app: what went in, what did not fit and what
 * could not be asked. Kept in the `discography` preferences file: local to the device, not in backups and not synced.
 */
class TranslationLog internal constructor(stores: AppDataStores) {
    private val store = stores.state
    private val serializer = ListSerializer(TranslationLogEntry.serializer())
    private val json = Json { ignoreUnknownKeys = true }

    /** Newest first. */
    val entries: Flow<List<TranslationLogEntry>> = store.data.map { decode(it[KEY]) }

    suspend fun add(new: List<TranslationLogEntry>) {
        if (new.isEmpty()) return
        val limit = System.currentTimeMillis() - DAYS * 86_400_000L
        store.edit { prefs -> prefs[KEY] = json.encodeToString(serializer, (new.reversed() + decode(prefs[KEY])).filter { it.at >= limit }.take(LIMIT)) }
    }

    suspend fun clear() {
        store.edit { it.remove(KEY) }
    }

    private fun decode(text: String?): List<TranslationLogEntry> =
        if (text.isNullOrEmpty()) emptyList() else runCatching { json.decodeFromString(serializer, text) }.getOrDefault(emptyList())

    companion object {
        const val LIMIT = 600
        const val DAYS = 14
        private val KEY = stringPreferencesKey("translation_log")
    }
}
