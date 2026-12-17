package com.ilsecondodasinistra.discography.core.data

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

/** The preference files of the app, in the Android data directory. */
internal fun Context.appDataStores() = AppDataStores(dataStore, settingsDataStore, nowPlayingDataStore, syncDataStore)

/** Device-local state of the folder sync: never backed up and never synced. */
internal val Context.syncDataStore: DataStore<Preferences> by preferencesDataStore(name = "sync")

/** Internal state (catalog seeding): never backed up, it describes the local cache. */
internal val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "discography")

/** User settings: included in Android backups. */
internal val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = SETTINGS_STORE,
    produceMigrations = { context -> listOf(MoveSettingsMigration(context)) },
)

/** The record on the turntable: device-local, not backed up. */
internal val Context.nowPlayingDataStore: DataStore<Preferences> by preferencesDataStore(name = "now_playing")

internal const val SETTINGS_STORE = "settings"

/** User settings used to live with the seeding state: move them to the backed-up store. */
private class MoveSettingsMigration(private val context: Context) : DataMigration<Preferences> {
    private val keys = setOf("view_mode", "sort_field", "sort_ascending")

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        context.dataStore.data.first().asMap().keys.any { it.name in keys }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val moved = mutablePreferencesOf()
        currentData.asMap().forEach { (key, value) -> @Suppress("UNCHECKED_CAST") moved[key as Preferences.Key<Any>] = value }
        context.dataStore.data.first().asMap()
            .filterKeys { it.name in keys && it !in currentData.asMap() }
            .forEach { (key, value) -> @Suppress("UNCHECKED_CAST") moved[key as Preferences.Key<Any>] = value }
        return moved
    }

    override suspend fun cleanUp() {
        context.dataStore.edit { prefs -> prefs.asMap().keys.filter { it.name in keys }.forEach { prefs.remove(it) } }
    }
}
