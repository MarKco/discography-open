package com.ilsecondodasinistra.discography.core.data.sync

import com.ilsecondodasinistra.discography.core.data.DeviceModel
import com.ilsecondodasinistra.discography.core.data.AppDataStores
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** How a round ended, for the "last sync" line in Settings. */
data class SyncLastResult(
    val at: Long,
    val kind: Kind,
    /** What came from other devices (a count of entities; 0 for [Kind.NoChange] and [Kind.Error]). */
    val changes: Int = 0,
    val error: SyncError? = null,
    /** Conflict copies found in the folder by that round (0 when none; [conflictDevices] names the devices that wrote the originals). */
    val conflicts: Int = 0,
    val conflictDevices: List<String> = emptyList(),
    /** Conflict copies that round merged by itself and archived. */
    val resolved: Int = 0,
    /** Names of the files in the folder that belong to another collection (ignored). */
    val foreign: List<String> = emptyList(),
) {
    enum class Kind { Ok, NoChange, Error }
}

enum class SyncError {
    /** The permission on the folder was revoked or the folder is gone. */
    FolderUnavailable,

    /** Anything else (input/output, a provider that fails). */
    Failed,
}

/** What the user chose, as the Settings page shows it. */
data class SyncConfig(
    val enabled: Boolean = false,
    /** `content://` address of the folder (a persistable SAF tree), null until one is picked. */
    val folderUri: String? = null,
    val deviceName: String = "",
    /** Sync when the app opens (at most once per [openIntervalMs]). */
    val onOpen: Boolean = true,
    val openIntervalMs: Long = DEFAULT_OPEN_INTERVAL,
    /** Sync a few seconds after every change made here. */
    val afterChange: Boolean = true,
    /** Background round every so often ([PERIODIC_INTERVALS]). */
    val periodicMs: Long = DEFAULT_PERIODIC,
    val notifyChanges: Boolean = false,
    val notifyData: Boolean = false,
    val notifyPrices: Boolean = false,
    val notifyErrors: Boolean = false,
    val lastResult: SyncLastResult? = null,
) {
    val anyNotification: Boolean get() = notifyChanges || notifyData || notifyPrices || notifyErrors
    val ready: Boolean get() = enabled && folderUri != null

    companion object {
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE
        const val DAY = 24 * HOUR

        /** Minimum time between two syncs triggered by opening the app; 0 = at every opening. */
        val OPEN_INTERVALS = listOf(0L, MINUTE, 5 * MINUTE, 15 * MINUTE, HOUR, 6 * HOUR)
        const val DEFAULT_OPEN_INTERVAL = MINUTE

        /** Background rounds: rare changes (a record bought now and then) don't need frequent ones. */
        val PERIODIC_INTERVALS = listOf(15 * MINUTE, HOUR, 2 * HOUR, 4 * HOUR, 12 * HOUR, DAY, 2 * DAY, 5 * DAY, 10 * DAY)
        const val DEFAULT_PERIODIC = 12 * HOUR
    }
}

/** What changed here since the last round: which lists, and since when (the date given to what the round finds). */
internal data class SyncDirty(val kinds: Set<String>, val since: Long?)

/**
 * Device-local state of the folder sync: never backed up and never synced (a folder permission, the name of this phone and the
 * intervals only make sense here). The persistent permission on the folder is kept by the system, the address here.
 */
class SyncSettingsRepository internal constructor(stores: AppDataStores, private val device: DeviceModel) {
    private val store = stores.sync

    val config: Flow<SyncConfig> = store.data.map { p ->
        SyncConfig(
            enabled = p[ENABLED] ?: false,
            folderUri = p[FOLDER],
            deviceName = p[DEVICE_NAME].orEmpty(),
            onOpen = p[ON_OPEN] ?: true,
            openIntervalMs = p[OPEN_INTERVAL] ?: SyncConfig.DEFAULT_OPEN_INTERVAL,
            afterChange = p[AFTER_CHANGE] ?: true,
            periodicMs = p[PERIODIC] ?: SyncConfig.DEFAULT_PERIODIC,
            notifyChanges = p[NOTIFY_CHANGES] ?: false,
            notifyData = p[NOTIFY_DATA] ?: false,
            notifyPrices = p[NOTIFY_PRICES] ?: false,
            notifyErrors = p[NOTIFY_ERRORS] ?: false,
            lastResult = p[LAST_RESULT]?.let(::decodeResult),
        )
    }

    suspend fun current(): SyncConfig = config.first()

    suspend fun setEnabled(enabled: Boolean) {
        store.edit { it[ENABLED] = enabled }
    }

    suspend fun setFolder(uri: String?) {
        store.edit { prefs ->
            // A device that has synced before is no stranger to a new folder: it is not asked who it is again.
            if (prefs[EVER_SYNCED] == true) prefs[PAIRED] = true
            if (uri == null) prefs.remove(FOLDER) else prefs[FOLDER] = uri
            // Another folder is another group of devices: what this device knew about the old one means nothing there.
            prefs.remove(META_FILES)
            prefs.remove(META_HASHES)
            prefs.remove(EVER_SYNCED)
            prefs.remove(LAST_RESULT)
            prefs.remove(CONFLICTS_NOTIFIED)
        }
    }

    /** The name other devices read in notifications; the files have to say it, so the next round rewrites them. */
    suspend fun setDeviceName(name: String) {
        store.edit {
            // The old name stays a name of this device (files written under it can still be around, in copies).
            val previous = it[DEVICE_NAME].orEmpty().ifBlank { device.name() }
            it[NAMES_USED] = it[NAMES_USED].orEmpty() + previous + name.trim()
            it[DEVICE_NAME] = name.trim()
            it[REWRITE] = true
        }
    }

    suspend fun setOnOpen(value: Boolean) {
        store.edit { it[ON_OPEN] = value }
    }
    suspend fun setOpenInterval(ms: Long) {
        store.edit { it[OPEN_INTERVAL] = ms }
    }
    suspend fun setAfterChange(value: Boolean) {
        store.edit { it[AFTER_CHANGE] = value }
    }
    suspend fun setPeriodic(ms: Long) {
        store.edit { it[PERIODIC] = ms }
    }
    suspend fun setNotifyChanges(value: Boolean) {
        store.edit { it[NOTIFY_CHANGES] = value }
    }
    suspend fun setNotifyData(value: Boolean) {
        store.edit { it[NOTIFY_DATA] = value }
    }
    suspend fun setNotifyPrices(value: Boolean) {
        store.edit { it[NOTIFY_PRICES] = value }
    }
    suspend fun setNotifyErrors(value: Boolean) {
        store.edit { it[NOTIFY_ERRORS] = value }
    }

    /** Stable identity of this install in the folder; created on first use. */
    internal suspend fun deviceId(): String {
        store.data.first()[DEVICE_ID]?.let { return it }
        var id = ""
        store.edit { prefs ->
            id = prefs[DEVICE_ID] ?: UUID.randomUUID().toString().also { prefs[DEVICE_ID] = it }
        }
        return id
    }

    /** True once this install has been through the first connection to a folder (who is this device?), or had synced before that question existed. */
    internal suspend fun isPaired(): Boolean = store.data.first().let { it[PAIRED] ?: it[EVER_SYNCED] ?: false }

    internal suspend fun markPaired() {
        store.edit { it[PAIRED] = true }
    }

    /**
     * This install takes the place of a device that is already in the folder (a reinstalled app): same id and name, and the first round reads that
     * device's own files too, as the source of what it had (with a single device in the folder they are the only copy).
     */
    internal suspend fun adoptIdentity(id: String, name: String) {
        store.edit {
            it[DEVICE_ID] = id
            val clean = name.trim()
            it[DEVICE_NAME] = clean
            it[NAMES_USED] = it[NAMES_USED].orEmpty() + clean
            it[ADOPTING] = true
            it[PAIRED] = true
            it[REWRITE] = true
        }
    }

    /** True until the first round after [adoptIdentity] has read the device's own files. */
    internal suspend fun adopting(): Boolean = store.data.first()[ADOPTING] ?: false

    internal suspend fun clearAdopting() {
        store.edit { it.remove(ADOPTING) }
    }

    /** A new identity for this install: two devices were found sharing one (a copied data folder). Their own files are rewritten under the new id. */
    internal suspend fun regenerateDeviceId() {
        store.edit {
            it[DEVICE_ID] = UUID.randomUUID().toString()
            it[REWRITE] = true
        }
    }

    /** The names this device has had (given by the user, or the model): a conflict copy of its own file by another name means a clone. */
    internal suspend fun knownNames(): Set<String> =
        store.data.first()[NAMES_USED].orEmpty() + deviceNameOrModel()

    /** The name given by the user, or the model of the phone. */
    internal suspend fun deviceNameOrModel(): String = current().deviceName.ifBlank { device.name() }

    // -- what the rounds remember

    internal suspend fun meta(): SyncMeta {
        val p = store.data.first()
        return SyncMeta(
            files = p[META_FILES]?.let { runCatching { json.decodeFromString(STRINGS, it) }.getOrNull() }.orEmpty(),
            exportHashes = p[META_HASHES]?.let { runCatching { json.decodeFromString(STRINGS, it) }.getOrNull() }.orEmpty(),
            everSynced = p[EVER_SYNCED] ?: false,
        )
    }

    internal suspend fun saveMeta(meta: SyncMeta) {
        store.edit {
            it[META_FILES] = json.encodeToString(STRINGS, meta.files)
            it[META_HASHES] = json.encodeToString(STRINGS, meta.exportHashes)
            it[EVER_SYNCED] = meta.everSynced
        }
    }

    /** True once if the files must be rewritten (the device was renamed). */
    internal suspend fun rewriteRequested(): Boolean = store.data.first()[REWRITE] ?: false

    internal suspend fun clearRewrite() {
        store.edit { it.remove(REWRITE) }
    }

    // -- dirty lists

    @Volatile
    private var knownDirty: Set<String> = emptySet()

    /** [kinds] changed at [at]. Remembered until a round has looked at them. */
    internal suspend fun markDirty(kinds: Set<String>, at: Long) {
        if (knownDirty.containsAll(kinds)) return
        store.edit { prefs ->
            val all = prefs[DIRTY_KINDS].orEmpty() + kinds
            prefs[DIRTY_KINDS] = all
            if (prefs[DIRTY_SINCE] == null) prefs[DIRTY_SINCE] = at
            knownDirty = all
        }
    }

    internal suspend fun dirty(): SyncDirty {
        val p = store.data.first()
        return SyncDirty(p[DIRTY_KINDS].orEmpty(), p[DIRTY_SINCE])
    }

    /** The round that saw [seen] is done: those lists are clean again (a list changed meanwhile stays dirty). */
    internal suspend fun clearDirty(seen: SyncDirty) {
        store.edit { prefs ->
            val left = prefs[DIRTY_KINDS].orEmpty() - seen.kinds
            if (left.isEmpty()) {
                prefs.remove(DIRTY_KINDS)
                prefs.remove(DIRTY_SINCE)
            } else {
                prefs[DIRTY_KINDS] = left
            }
            knownDirty = left
        }
    }

    // -- results, errors

    internal suspend fun lastAttempt(): Long = store.data.first()[LAST_ATTEMPT] ?: 0

    internal suspend fun setLastAttempt(at: Long) {
        store.edit { it[LAST_ATTEMPT] = at }
    }

    internal suspend fun lastFullScan(): Long = store.data.first()[LAST_FULL_SCAN] ?: 0

    internal suspend fun setLastFullScan(at: Long) {
        store.edit { it[LAST_FULL_SCAN] = at }
    }

    internal suspend fun saveResult(result: SyncLastResult) {
        store.edit { it[LAST_RESULT] = encodeResult(result) }
    }

    /** Another failed round in a row; returns how many. */
    internal suspend fun addFailure(): Int {
        var n = 0
        store.edit { prefs ->
            n = (prefs[ERROR_STREAK] ?: 0) + 1
            prefs[ERROR_STREAK] = n
        }
        return n
    }

    internal suspend fun errorNotified(): Boolean = store.data.first()[ERROR_NOTIFIED] ?: false

    internal suspend fun setErrorNotified(value: Boolean) {
        store.edit { it[ERROR_NOTIFIED] = value }
    }

    /** A round went well: failures start from zero and the next problem is told again. */
    internal suspend fun resetFailures() {
        store.edit {
            it.remove(ERROR_STREAK)
            it.remove(ERROR_NOTIFIED)
        }
    }

    /** Names of the conflict copies already told about, so the same ones are told once. */
    internal suspend fun conflictsNotified(): Set<String> = store.data.first()[CONFLICTS_NOTIFIED].orEmpty()

    internal suspend fun setConflictsNotified(names: Set<String>) {
        store.edit { if (names.isEmpty()) it.remove(CONFLICTS_NOTIFIED) else it[CONFLICTS_NOTIFIED] = names }
    }

    private fun encodeResult(r: SyncLastResult) = listOf(
        r.at, r.kind.name, r.changes, r.error?.name.orEmpty(), r.conflicts,
        r.conflictDevices.joinToString(",") { URLEncoder.encode(it, "UTF-8") },
        r.resolved,
        r.foreign.joinToString(",") { URLEncoder.encode(it, "UTF-8") },
    ).joinToString("|")

    private fun decodeResult(text: String): SyncLastResult? {
        val parts = text.split('|')
        if (parts.size < 4) return null
        return SyncLastResult(
            at = parts[0].toLongOrNull() ?: return null,
            kind = SyncLastResult.Kind.entries.firstOrNull { it.name == parts[1] } ?: return null,
            changes = parts[2].toIntOrNull() ?: 0,
            error = SyncError.entries.firstOrNull { it.name == parts[3] },
            conflicts = parts.getOrNull(4)?.toIntOrNull() ?: 0,
            conflictDevices = parts.getOrNull(5).orEmpty().split(',').filter { it.isNotEmpty() }.map { URLDecoder.decode(it, "UTF-8") },
            resolved = parts.getOrNull(6)?.toIntOrNull() ?: 0,
            foreign = parts.getOrNull(7).orEmpty().split(',').filter { it.isNotEmpty() }.map { URLDecoder.decode(it, "UTF-8") },
        )
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("enabled")
        val FOLDER = stringPreferencesKey("folder_uri")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val DEVICE_NAME = stringPreferencesKey("device_name")
        val NAMES_USED = stringSetPreferencesKey("device_names_used")
        val ON_OPEN = booleanPreferencesKey("on_open")
        val OPEN_INTERVAL = longPreferencesKey("open_interval")
        val AFTER_CHANGE = booleanPreferencesKey("after_change")
        val PERIODIC = longPreferencesKey("periodic")
        val NOTIFY_CHANGES = booleanPreferencesKey("notify_changes")
        val NOTIFY_DATA = booleanPreferencesKey("notify_data")
        val NOTIFY_PRICES = booleanPreferencesKey("notify_prices")
        val NOTIFY_ERRORS = booleanPreferencesKey("notify_errors")
        val LAST_RESULT = stringPreferencesKey("last_result")
        val META_FILES = stringPreferencesKey("meta_files")
        val META_HASHES = stringPreferencesKey("meta_hashes")
        val EVER_SYNCED = booleanPreferencesKey("ever_synced")
        val REWRITE = booleanPreferencesKey("rewrite")
        val DIRTY_KINDS = stringSetPreferencesKey("dirty_kinds")
        val DIRTY_SINCE = longPreferencesKey("dirty_since")
        val LAST_ATTEMPT = longPreferencesKey("last_attempt")
        val LAST_FULL_SCAN = longPreferencesKey("last_full_scan")
        val ERROR_STREAK = intPreferencesKey("error_streak")
        val ERROR_NOTIFIED = booleanPreferencesKey("error_notified")
        val CONFLICTS_NOTIFIED = stringSetPreferencesKey("conflicts_notified")
        val PAIRED = booleanPreferencesKey("paired")
        val ADOPTING = booleanPreferencesKey("adopting")
        val json = Json
        val STRINGS = MapSerializer(String.serializer(), String.serializer())
    }
}
