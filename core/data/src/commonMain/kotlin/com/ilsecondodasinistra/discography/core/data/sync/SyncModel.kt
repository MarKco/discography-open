package com.ilsecondodasinistra.discography.core.data.sync

import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One entity of the user's data as it travels between devices: [kind] says which list it belongs to (see [SyncSource.kind]),
 * [id] identifies it on every device, [updatedAt] (epoch millis) decides the winner when two devices disagree, [deleted] is a
 * tombstone (never a real delete, so that the deletion reaches the devices that were away) and [payload] the content (JSON text
 * made by the source, null for a tombstone).
 */
@Serializable
data class SyncEntry(
    val kind: String,
    val id: String,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val payload: String? = null,
)

/**
 * What a device writes in the shared folder: `discography-<deviceId>.json` and, for the lists that change all the time,
 * `discography-<deviceId>.activity.json` (see [SyncSource.group]): the whole state of that device (what it received too) split in
 * those files. Nobody else writes them, so the sync tool never makes `.sync-conflict` copies. Entries are sorted, so an unchanged
 * state is the same text, and a listen rewrites only the small file, not the one with the records added from the app.
 */
@Serializable
data class SyncFile(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val deviceId: String,
    val deviceName: String = "",
    /**
     * [com.ilsecondodasinistra.discography.core.catalog.CollectionId] of the catalog the device has. A file of another collection is never merged
     * (two people sharing a folder by mistake); empty = written by a version that didn't say, accepted.
     */
    val collection: String = "",
    /**
     * Only in `discography-<id>.device.json`: what this device keeps for itself (layout of the screens, switches, its sync choices; see
     * [DeviceSettings]), key → JSON value. Nobody merges it: it is read when a reinstalled app takes this device's place, or to copy its layout.
     */
    val settings: Map<String, String> = emptyMap(),
    val entries: List<SyncEntry> = emptyList(),
) {
    companion object {
        const val FORMAT = "discography-sync"
        const val VERSION = 1

        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

        /** The group that has no suffix in the file name. */
        const val MAIN = "main"

        /** The small file with a device's own settings: `discography-<id>.device.json`. */
        const val DEVICE = "device"

        /** A device's settings file (never read as data of the other devices). */
        fun isDeviceFile(name: String): Boolean = DEVICE_NAME.matches(name)

        private val DEVICE_NAME = Regex("""discography-[0-9a-fA-F-]{8,40}\.device\.json""")

        /** `discography-<deviceId>.json` for [MAIN], `discography-<deviceId>.<group>.json` for the others. */
        fun fileName(deviceId: String, group: String = MAIN) =
            if (group == MAIN) "discography-$deviceId.json" else "discography-$deviceId.$group.json"

        /** The device id of a file name made by [fileName]; null for any other file (Syncthing temporaries, conflict copies, other apps). */
        fun deviceIdOf(name: String): String? = NAME.matchEntire(name)?.groupValues?.get(1)

        /** Syncthing keeps both versions of a file two devices wrote: `discography-<id>[.group].sync-conflict-DATE-TIME-ID.json`. */
        const val CONFLICT_MARK = ".sync-conflict-"

        /** The device id of a conflict copy of one of this app's files; null for any other file. */
        fun conflictDeviceIdOf(name: String): String? = CONFLICT_NAME.matchEntire(name)?.groupValues?.get(1)

        /**
         * A conflict copy that this app already merged is renamed, not deleted: `discography-<id>[.group].resolved-<yyyyMMdd>-<the rest of the conflict name>.json`
         * (it still ends in `.json`, because some file providers add the extension when a rename doesn't have it, and it no longer has the conflict mark, so
         * nobody reads it or counts it as a conflict). After [RESOLVED_KEEP_DAYS] days it is deleted.
         */
        fun resolvedName(conflictName: String, now: Long): String =
            conflictName.replace(CONFLICT_MARK, ".resolved-${utcDate(now).format(DateTimeFormatter.BASIC_ISO_DATE)}-")

        /** The day an archived copy was resolved, null for any other file. */
        fun resolvedOn(name: String): LocalDate? =
            RESOLVED_NAME.matchEntire(name)?.groupValues?.get(2)?.let { runCatching { LocalDate.parse(it, DateTimeFormatter.BASIC_ISO_DATE) }.getOrNull() }

        fun utcDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

        /** How long an archived conflict copy stays in the folder. */
        const val RESOLVED_KEEP_DAYS = 30L

        private val RESOLVED_NAME = Regex("""discography-([0-9a-fA-F-]{8,40})(?:\.[a-z]{1,20})?\.resolved-(\d{8})-[^/]*\.json""")

        private val CONFLICT_NAME = Regex("""discography-([0-9a-fA-F-]{8,40})(?:\.[a-z]{1,20})?\.sync-conflict-[^/]*\.json""")

        private val NAME = Regex("""discography-([0-9a-fA-F-]{8,40})(?:\.[a-z]{1,20})?\.json""")

        /** The file belongs to another collection than [mine] (both known and different). */
        fun isForeign(file: SyncFile, mine: String) = mine.isNotEmpty() && file.collection.isNotEmpty() && file.collection != mine

        fun encode(file: SyncFile): String = json.encodeToString(serializer(), file)

        /** Null when [text] isn't a readable file of this format or comes from a newer version (it is left for the next round). */
        fun decode(text: String): SyncFile? {
            val file = runCatching { json.decodeFromString(serializer(), text) }.getOrNull() ?: return null
            return file.takeIf { it.format == FORMAT && it.version <= VERSION }
        }
    }
}

/** A list of the user's data the sync knows how to read and write. */
internal interface SyncSource {
    /** Stable name of the list, written in the files. */
    val kind: String

    /** The file of the device this list goes in ([SyncFile.MAIN], or a short name for lists that change often: a change rewrites only that file). */
    val group: String get() = SyncFile.MAIN

    /** The entities as they are now: id → content (canonical JSON: the same entity always gives the same text). */
    suspend fun snapshot(): Map<String, String>

    /**
     * When the content of an entity was really made, if the content says so (epoch millis; null = unknown, the round dates the change when it finds it).
     * A change found by a round is otherwise dated "now", which is wrong for a row a device writes by itself long after its date (a correction that comes
     * with an app update): it would beat an edit made meanwhile on another device. Never later than the round's own date.
     */
    fun stampOf(payload: String): Long? = null

    /**
     * An id this list no longer keeps (it moved elsewhere): what older versions still send for it is ignored, and it is forgotten here without
     * a tombstone, so a device that wasn't updated yet doesn't lose its own value.
     */
    fun retired(id: String): Boolean = false

    /**
     * Makes this device equal to what won: [upserts] (id → content) are inserted or replaced, [deletes] removed.
     * Returns the ids of the upserts it can't take **for now** (a purchase of a copy this device doesn't have): they are left as if
     * they had never arrived, not counted as deleted here.
     */
    suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String>
}

/** The folder can't be used any more (the permission was revoked, the folder was deleted or its provider is gone). */
internal class SyncFolderUnavailableException(message: String, cause: Throwable? = null) : java.io.IOException(message, cause)

/** The shared folder. */
internal interface SyncFolder {
    suspend fun list(): List<SyncFolderFile>
    suspend fun read(name: String): String?
    suspend fun write(name: String, text: String)

    /** Renames a file of the folder (the conflict copies this app merged). */
    suspend fun rename(name: String, newName: String)

    /** Deletes a file of the folder (archived conflict copies, after a month). Never used on a device's own data files. */
    suspend fun delete(name: String)
}

internal data class SyncFolderFile(val name: String, val size: Long, val modified: Long) {
    /** Changes whenever the file does. */
    val signature: String get() = "$size:$modified"
}

/** A conflict copy found in the folder: [file] is its name, [device] the name of the device that wrote the original (the id when nobody knows it). */
internal data class SyncConflict(val file: String, val device: String)

internal data class SyncKey(val kind: String, val id: String)

/** What the previous round left for an entity: its content digest, change time and whether it was deleted. */
internal data class SyncRow(val hash: String, val updatedAt: Long, val deleted: Boolean)

/** What a round remembers besides the entities: the signature of each file already read, the digest of each file this device wrote. */
internal data class SyncMeta(
    val files: Map<String, String> = emptyMap(),
    /** Group → digest of the text of this device's file for that group. */
    val exportHashes: Map<String, String> = emptyMap(),
    /** False until a round has completed: the first one imports the history without dating anything. */
    val everSynced: Boolean = false,
)

internal interface SyncStore {
    /** Cheap: no entities (a round that has nothing to do never loads them). */
    suspend fun meta(): SyncMeta

    suspend fun rows(): Map<SyncKey, SyncRow>

    /**
     * Saves what the round changed: [upserts] and [deletes] of rows ([replaceAll]: the rows become exactly [upserts], used by the first round
     * which ignores whatever an old install left), and the new [meta].
     */
    suspend fun save(upserts: Map<SyncKey, SyncRow>, deletes: Set<SyncKey>, replaceAll: Boolean, meta: SyncMeta)
}

internal fun sha256(text: String): String =
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
