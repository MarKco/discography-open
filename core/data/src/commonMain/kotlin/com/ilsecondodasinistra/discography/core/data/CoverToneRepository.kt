package com.ilsecondodasinistra.discography.core.data

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ilsecondodasinistra.discography.core.model.CoverTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * The colour of each cover, by the path of its thumbnail. Measured once by whoever shows the covers (the screens can read images, this layer can't) and kept on this
 * device; a new catalog may bring another picture under the same path, so its tones are measured again.
 */
class CoverToneRepository internal constructor(stores: AppDataStores) {
    private val store = stores.state

    val tones: Flow<Map<String, CoverTone>> = store.data.map { it.saved() }.distinctUntilChanged().map(::decode)

    suspend fun add(measured: Map<String, CoverTone>) {
        if (measured.isEmpty()) return
        store.edit { prefs ->
            prefs[TONES] = encode(decode(prefs.saved()) + measured)
            prefs[CATALOG] = prefs[CatalogSeeder.SEEDED_CATALOG].orEmpty()
        }
    }

    private fun Preferences.saved(): String = this[TONES].takeIf { this[CATALOG] == this[CatalogSeeder.SEEDED_CATALOG].orEmpty() }.orEmpty()

    internal companion object {
        private val TONES = stringPreferencesKey("cover_tones")
        private val CATALOG = stringPreferencesKey("cover_tones_catalog")

        /** One line per cover, short because the file is rewritten with every other small fact it holds. */
        fun encode(tones: Map<String, CoverTone>): String =
            tones.entries.joinToString("\n") { (path, tone) -> "$path ${tone.hue} ${(tone.strength * 1000).toInt()} ${(tone.lightness * 1000).toInt()}" }

        /** Lines that can't be read are left out: those covers are measured again. */
        fun decode(text: String): Map<String, CoverTone> = text.lineSequence().mapNotNull { line ->
            val parts = line.split(' ')
            val hue = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            val strength = parts.getOrNull(2)?.toIntOrNull() ?: return@mapNotNull null
            val lightness = parts.getOrNull(3)?.toIntOrNull() ?: return@mapNotNull null
            parts[0] to CoverTone(hue, strength / 1000f, lightness / 1000f)
        }.toMap()
    }
}
