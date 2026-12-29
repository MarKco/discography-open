package com.ilsecondodasinistra.discography.core.data.sync

import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.backup.BackupSettings
import com.ilsecondodasinistra.discography.core.data.backup.applyTo
import com.ilsecondodasinistra.discography.core.data.backup.toBackupSettings
import com.ilsecondodasinistra.discography.core.model.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

/**
 * What each device keeps for itself, saved in its own small file of the folder (`discography-<id>.device.json`, [SyncFile.settings]) so that a
 * reinstalled app can take the place of the device it was and find everything as it was: how the screens are laid out (list view and order, tabs,
 * detail blocks, summary tiles, folded cards, chart views and filters), the switches that depend on the device (haptics, notification of the
 * record playing, icons, Spotify) and its own sync choices (when it syncs, which notifications). Everything else in `BackupSettings` is shared by
 * all devices through the normal sync ([SettingsSyncSource]).
 *
 * The values are JSON as in `BackupSettings`; only those that differ from the default are written, so what is missing means "default".
 */
internal class DeviceSettings(
    private val preferences: UserPreferencesRepository,
    private val sync: SyncSettingsRepository,
) {
    private val defaults: JsonObject = UserPreferences().toBackupSettings().toJson()

    /** What this device keeps for itself, as it is now. */
    suspend fun snapshot(): Map<String, String> {
        val out = sortedMapOf<String, String>()
        val current = preferences.preferences.first().toBackupSettings().toJson()
        for (key in PER_DEVICE) {
            val value = current[key] ?: continue
            if (defaults[key] != value) out[key] = value.toString()
        }
        val config = sync.current()
        val fresh = SyncConfig()
        fun <T> put(key: String, value: T, default: T, json: (T) -> JsonElement) {
            if (value != default) out[key] = json(value).toString()
        }
        put(ON_OPEN, config.onOpen, fresh.onOpen, ::JsonPrimitive)
        put(OPEN_INTERVAL, config.openIntervalMs, fresh.openIntervalMs, ::JsonPrimitive)
        put(AFTER_CHANGE, config.afterChange, fresh.afterChange, ::JsonPrimitive)
        put(PERIODIC, config.periodicMs, fresh.periodicMs, ::JsonPrimitive)
        put(NOTIFY_CHANGES, config.notifyChanges, fresh.notifyChanges, ::JsonPrimitive)
        put(NOTIFY_DATA, config.notifyData, fresh.notifyData, ::JsonPrimitive)
        put(NOTIFY_PRICES, config.notifyPrices, fresh.notifyPrices, ::JsonPrimitive)
        put(NOTIFY_ERRORS, config.notifyErrors, fresh.notifyErrors, ::JsonPrimitive)
        return out
    }

    /**
     * Makes this device's own settings equal to [block]: what it says is set, what it doesn't say goes back to the default. [withSync] also
     * takes the sync choices (when taking another device's place); a copied layout leaves them alone.
     */
    suspend fun apply(block: Map<String, String>, withSync: Boolean) {
        val prefs = preferences.preferences.first()
        val merged = HashMap<String, JsonElement>(prefs.toBackupSettings().toJson())
        for (key in PER_DEVICE) {
            val value = block[key]?.let { runCatching { syncJson.parseToJsonElement(it) }.getOrNull() } ?: defaults[key]
            if (value != null) merged[key] = value
        }
        val settings = syncJson.decodeFromJsonElement(BackupSettings.serializer(), JsonObject(merged))
        preferences.restore(settings.applyTo(prefs))
        if (!withSync) return
        val fresh = SyncConfig()
        fun bool(key: String, default: Boolean) = block[key]?.let { runCatching { syncJson.parseToJsonElement(it).jsonPrimitive.boolean }.getOrNull() } ?: default
        fun long(key: String, default: Long) = block[key]?.let { runCatching { syncJson.parseToJsonElement(it).jsonPrimitive.long }.getOrNull() } ?: default
        sync.setOnOpen(bool(ON_OPEN, fresh.onOpen))
        sync.setOpenInterval(long(OPEN_INTERVAL, fresh.openIntervalMs))
        sync.setAfterChange(bool(AFTER_CHANGE, fresh.afterChange))
        sync.setPeriodic(long(PERIODIC, fresh.periodicMs))
        sync.setNotifyChanges(bool(NOTIFY_CHANGES, fresh.notifyChanges))
        sync.setNotifyData(bool(NOTIFY_DATA, fresh.notifyData))
        sync.setNotifyPrices(bool(NOTIFY_PRICES, fresh.notifyPrices))
        sync.setNotifyErrors(bool(NOTIFY_ERRORS, fresh.notifyErrors))
    }

    private fun BackupSettings.toJson(): JsonObject = syncJson.encodeToJsonElement(BackupSettings.serializer(), this).jsonObject

    companion object {
        /**
         * The fields of `BackupSettings` that belong to a device: list and wish-listening view, sort, tab and detail order, which tabs show,
         * summary tiles, folded cards, chart views and filters, and the switches that depend on the device. A new setting is shared unless it is added here.
         */
        val PER_DEVICE = setOf(
            "viewMode", "sortField", "sortAscending", "wishlistView",
            "tabOrder", "detailOrder", "statsTab", "pathsTab", "spendingTab", "overviewTab", "groupStats",
            "spendingKpis", "overviewKpis", "listeningKpis", "artistKpis",
            "collapsedCards", "radarCards", "lyricsFontStep", "lyricsTranslationFontStep",
            "crateHaptics", "listeningNotification", "notificationCountdown", "flipReminder", "nowPlayingLogo", "liveBadge", "spotifyButton", "spotifyAutoPlay", "songRecognition", "lastfmInStats", "lastfmEnabled",
        )

        private const val ON_OPEN = "sync.onOpen"
        private const val OPEN_INTERVAL = "sync.openIntervalMs"
        private const val AFTER_CHANGE = "sync.afterChange"
        private const val PERIODIC = "sync.periodicMs"
        private const val NOTIFY_CHANGES = "sync.notifyChanges"
        private const val NOTIFY_DATA = "sync.notifyData"
        private const val NOTIFY_PRICES = "sync.notifyPrices"
        private const val NOTIFY_ERRORS = "sync.notifyErrors"
    }
}
