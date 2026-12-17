package com.ilsecondodasinistra.discography.core.data.sync

import kotlin.coroutines.cancellation.CancellationException

/** One thing another device changed that this one now has too (what the notification talks about). */
internal data class SyncChange(
    val kind: String,
    val id: String,
    val deleted: Boolean,
    val deviceId: String,
    val deviceName: String,
    /** The entity was already here and only its content changed (a record added from the app that got its images, say): not something new. */
    val update: Boolean = false,
)

internal sealed interface SyncOutcome {
    /** The conflict copies Syncthing left in the folder that this round could not merge (unreadable, or from a newer version): they are left as they are. */
    val conflicts: List<SyncConflict>

    /** Files of other devices that belong to another collection (a folder shared by mistake): never merged, listed by name while they are in the folder. */
    val foreign: List<String>

    /** Nothing changed here, no file changed there: the round did no work at all (no merge, no log, no change to tell about). */
    data class NoChange(override val conflicts: List<SyncConflict> = emptyList(), override val foreign: List<String> = emptyList()) : SyncOutcome

    /**
     * @property changes what came from other devices and changed this one (empty on the very first round: the history comes in silently)
     * @property wrote at least one of this device's files was rewritten
     * @property filesSkipped files of other devices that couldn't be read or are from a newer version (tried again next round)
     * @property failedKinds lists whose incoming changes couldn't be applied (tried again next round)
     * @property conflicts conflict copies in the folder, whoever wrote them
     */
    data class Synced(
        val changes: List<SyncChange>,
        val wrote: Boolean,
        val filesSkipped: Int,
        val failedKinds: List<String>,
        override val conflicts: List<SyncConflict> = emptyList(),
        override val foreign: List<String> = emptyList(),
        /** Conflict copies this round merged and archived (they are not in [conflicts]). */
        val conflictsResolved: Int = 0,
        /** A conflict copy of this device's own file was written by a device with a name this one never had: two devices share the id. */
        val deviceIdClash: Boolean = false,
    ) : SyncOutcome
}

/**
 * One round of folder sync: **read and merge first, write after** (writing first would overwrite the others' work).
 *
 * The state of every entity is compared with what the previous round left ([SyncStore]): a different digest is a change made
 * here, a missing entity is a deletion (a tombstone, dated now). Entities are merged per (kind, id): the newest `updatedAt` wins, a tie
 * stays as it is here.
 *
 * Cheap on purpose (it runs in the background, on a phone):
 * - Local data is read **only for the lists in `dirtyKinds`** (the caller watches the databases); the others are taken from what the
 *   previous round remembered. Null = read everything (first round, and now and then as a safety net).
 * - Files of other devices are read only when their name, size or date changed.
 * - Each of this device's files ([SyncSource.group]) is written only when its content changed, and its lists are read for that only if
 *   something in the group changed.
 * - With nothing new on either side the round ends after listing the folder: no database read, no merge, no write.
 *
 * Dates: a change found by a round is dated `dirtySince` (when the first change after the previous round happened, so a periodic round
 * doesn't date an old edit as new) or now. On the very first round nothing is dated (0): history never beats a deletion made later elsewhere.
 */
internal class SyncEngine(
    /** In the order incoming changes are applied (added records before the purchases that need them). */
    private val sources: List<SyncSource>,
    private val folder: SyncFolder,
    private val store: SyncStore,
) {
    private class Local(var stamp: Long, var deleted: Boolean, var hash: String?, var payload: String?)

    private class Win(val entry: SyncEntry, val file: SyncFile, val fromCopy: Boolean = false)

    private sealed interface Decision {
        class Upsert(val win: Win, val update: Boolean = false) : Decision
        class Delete(val win: Win) : Decision
    }

    /**
     * [force] runs the round whatever the dirty-check says and rewrites the files (the device was renamed: they have to say so).
     * [dirtyKinds] are the lists that may have changed here since the previous round, null for all of them.
     */
    suspend fun run(
        deviceId: String,
        deviceName: String,
        now: Long,
        dirtySince: Long? = null,
        force: Boolean = false,
        dirtyKinds: Set<String>? = null,
        /** The names this device has had: a conflict copy of its own file by another name means another device uses its id. */
        knownNames: Set<String> = setOf(deviceName),
        /** The collection of this device's catalog (empty = unknown: nothing is refused). */
        collection: String = "",
        /** The files an earlier round found to be of another collection: still reported while they are in the folder. */
        foreignBefore: Set<String> = emptySet(),
        /** What this device keeps for itself, written in its `.device.json` file when it changed (null = not used). */
        deviceSettings: Map<String, String>? = null,
        /** This install just took the place of a device that was in the folder: its own files are read too, they hold what it had. */
        readOwnFiles: Boolean = false,
    ): SyncOutcome {
        val meta = store.meta()
        val first = !meta.everSynced
        val stamp = dirtySince?.coerceAtMost(now) ?: now
        val seenFiles = if (first) emptyMap() else meta.files
        val kinds = sources.map { it.kind }
        val sourceByKind = sources.associateBy { it.kind }
        val groups = sources.map { it.group }.distinct()
        val scan: Set<String> = if (first || dirtyKinds == null) kinds.toSet() else dirtyKinds.filterTo(HashSet()) { it in sourceByKind }

        // 1. The folder: a single listing says whether anyone else did anything.
        val files = folder.list()
        val ownNames = groups.associateWith { SyncFile.fileName(deviceId, it) }
        val listed = files.mapTo(HashSet()) { it.name }
        val missing = groups.filter { ownNames.getValue(it) !in listed }.toSet()
        val others = files
            .filter { it.name !in ownNames.values && !SyncFile.isDeviceFile(it.name) && SyncFile.deviceIdOf(it.name)?.let { id -> id != deviceId } == true }
            .sortedBy { it.name }
        // After taking the place of a device, the files it had written are the source of its history.
        val own = if (readOwnFiles) files.filter { it.name in ownNames.values } else emptyList()
        val toRead = (others + own).filter { seenFiles[it.name] != it.signature }
        // The device's own settings file: written again when its text changed, or if it is gone.
        val deviceText = deviceSettings?.let { SyncFile.encode(SyncFile(deviceId = deviceId, deviceName = deviceName, collection = collection, settings = it)) }
        val deviceHash = deviceText?.let(::sha256)
        val deviceFile = SyncFile.fileName(deviceId, SyncFile.DEVICE)
        val deviceStale = deviceHash != null && (deviceHash != meta.exportHashes[DEVICE_KEY] || deviceFile !in listed)
        // Archived conflict copies older than a month go (names only: nothing is read).
        val today = SyncFile.utcDate(now)
        for (old in files.filter { SyncFile.resolvedOn(it.name)?.plusDays(SyncFile.RESOLVED_KEEP_DAYS)?.isBefore(today) == true }) {
            try { folder.delete(old.name) } catch (e: CancellationException) { throw e } catch (e: Exception) { /* next round */ }
        }
        // Conflict copies are states like any other: they are read (once) and merged, then archived.
        val copies = files.filter { SyncFile.conflictDeviceIdOf(it.name) != null }.sortedBy { it.name }
        val copiesToRead = copies.filter { seenFiles[it.name] != it.signature }
        // The files must say which collection this is; one written before that (or by another catalog) is rewritten once, whatever else changed.
        val collectionStale = collection.isNotEmpty() && meta.exportHashes[COLLECTION_KEY] != collection
        val hashed = groups.all { it in meta.exportHashes } && !collectionStale
        // Conflict copies are told about even by a quiet round (the ones merged are not there any more, the ones that can't be merged stay).
        val conflicts = conflictsIn(files, deviceId, deviceName)
        if (!force && !first && scan.isEmpty() && toRead.isEmpty() && copiesToRead.isEmpty() && missing.isEmpty() && hashed && !deviceStale) {
            return SyncOutcome.NoChange(conflicts, foreignBefore.filter { it in listed }.sorted())
        }

        // 2. Where this device is: what the previous round remembered, corrected with a fresh read of the lists that changed.
        val cache = if (first) emptyMap() else store.rows()
        val local = HashMap<SyncKey, Local>()
        // Entities a list gave up (they moved elsewhere) leave this device's files at the next write, without a tombstone.
        val gaveUp = HashSet<String>()
        for ((key, row) in cache) {
            val source = sourceByKind[key.kind] ?: continue
            if (source.retired(key.id)) {
                gaveUp += key.kind
                continue
            }
            local[key] = Local(row.updatedAt, row.deleted, row.hash.takeIf { !row.deleted }, null)
        }
        val modified = HashSet<String>(gaveUp)
        if (first) modified += kinds
        val snapshots = HashMap<String, Map<String, String>>()

        /** [local] for [kind] made equal to [fresh] (what is there now): new or different entities are dated, missing ones are deleted. */
        fun reconcile(kind: String, fresh: Map<String, String>) {
            snapshots[kind] = fresh
            for ((id, payload) in fresh) {
                val key = SyncKey(kind, id)
                val hash = sha256(payload)
                val here = local[key]
                if (here != null && !here.deleted && here.hash == hash) {
                    here.payload = payload
                } else {
                    val made = if (first) 0 else sourceByKind[kind]?.stampOf(payload)?.takeIf { it > 0 }?.coerceAtMost(stamp) ?: stamp
                    local[key] = Local(made, false, hash, payload)
                    modified += kind
                }
            }
            for ((key, here) in local) {
                if (key.kind == kind && !here.deleted && key.id !in fresh) {
                    here.deleted = true
                    here.stamp = stamp
                    here.hash = null
                    here.payload = null
                    modified += kind
                }
            }
        }
        for (source in sources) if (source.kind in scan) reconcile(source.kind, source.snapshot())

        // 3. What the others have (only the files that changed).
        var skipped = 0
        val readNow = HashMap<String, String>()
        val foreignNow = LinkedHashSet<String>()
        val best = LinkedHashMap<SyncKey, Win>()
        fun offer(parsed: SyncFile, fromCopy: Boolean) {
            for (entry in parsed.entries) {
                val source = sourceByKind[entry.kind]
                if (source == null || source.retired(entry.id) || (!entry.deleted && entry.payload == null)) continue
                val key = SyncKey(entry.kind, entry.id)
                val current = best[key]
                if (current == null || entry.updatedAt > current.entry.updatedAt) best[key] = Win(entry, parsed, fromCopy)
            }
        }
        for (file in toRead) {
            val parsed = folder.read(file.name)?.let(SyncFile::decode)
            if (parsed == null || (parsed.deviceId == deviceId && !readOwnFiles)) {
                skipped++
                continue
            }
            readNow[file.name] = file.signature
            if (SyncFile.isForeign(parsed, collection)) {
                foreignNow += file.name
                continue
            }
            offer(parsed, fromCopy = false)
        }
        val mergedCopies = ArrayList<String>()
        var idClash = false
        for (copy in copiesToRead) {
            val parsed = folder.read(copy.name)?.let(SyncFile::decode)
            if (parsed == null) {
                // Unreadable or from a newer version: left alone and not read again unless it changes.
                readNow[copy.name] = copy.signature
                continue
            }
            // A copy of another collection is left alone (it shows up among the conflicts, never merged).
            if (SyncFile.isForeign(parsed, collection)) {
                readNow[copy.name] = copy.signature
                continue
            }
            mergedCopies += copy.name
            if (parsed.deviceId == deviceId && parsed.deviceName.isNotBlank() && parsed.deviceName !in knownNames) idClash = true
            offer(parsed, fromCopy = true)
        }

        // 4. Who wins, entity by entity.
        val decisions = LinkedHashMap<SyncKey, Decision>()
        for ((key, win) in best) {
            val remote = win.entry
            val here = local[key]
            when {
                here == null -> {
                    // Never heard of it: a deletion is only remembered (nothing to remove), anything else comes in.
                    if (remote.deleted) {
                        local[key] = Local(remote.updatedAt, true, null, null)
                        modified += key.kind
                    } else {
                        decisions[key] = Decision.Upsert(win)
                    }
                }
                remote.updatedAt <= here.stamp -> Unit
                remote.deleted -> if (here.deleted) {
                    here.stamp = remote.updatedAt
                    modified += key.kind
                } else {
                    decisions[key] = Decision.Delete(win)
                }
                here.deleted || here.hash != remote.payload?.let { sha256(it) } -> decisions[key] = Decision.Upsert(win, update = !here.deleted)
                else -> {
                    here.stamp = remote.updatedAt
                    modified += key.kind
                }
            }
        }

        // 5. Make this device equal to what won, list by list.
        val failed = LinkedHashSet<String>()
        val touched = LinkedHashSet<String>()
        val skippedKeys = HashSet<SyncKey>()
        for (source in sources) {
            val mine = decisions.filterKeys { it.kind == source.kind }
            if (mine.isEmpty()) continue
            val upserts = LinkedHashMap<String, String>()
            val deletes = LinkedHashSet<String>()
            for ((key, decision) in mine) when (decision) {
                is Decision.Upsert -> decision.win.entry.payload?.let { upserts[key.id] = it }
                is Decision.Delete -> deletes += key.id
            }
            try {
                source.apply(upserts, deletes).forEach { skippedKeys += SyncKey(source.kind, it) }
                touched += source.kind
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed += source.kind
            }
        }
        val changes = ArrayList<SyncChange>()
        for ((key, decision) in decisions) {
            if (key.kind in failed || key in skippedKeys) continue
            val win = when (decision) {
                is Decision.Upsert -> decision.win
                is Decision.Delete -> decision.win
            }
            if (!first && !win.fromCopy) changes += SyncChange(key.kind, key.id, decision is Decision.Delete, win.file.deviceId, win.file.deviceName, update = decision is Decision.Upsert && decision.update)
        }

        // 6. Where this device is after applying: whatever the apply didn't keep (a trimmed history, a missing record) counts as deleted here.
        for (kind in touched) {
            modified += kind
            val fresh = sourceByKind.getValue(kind).snapshot()
            for ((key, decision) in decisions) {
                if (key.kind != kind || key in skippedKeys) continue
                local[key] = when (decision) {
                    is Decision.Delete -> Local(decision.win.entry.updatedAt, true, null, null)
                    is Decision.Upsert -> fresh[key.id]?.let { Local(decision.win.entry.updatedAt, false, sha256(it), it) }
                        ?: Local(stamp, true, null, null)
                }
            }
            reconcile(kind, fresh)
        }

        // 7. This device's files, each written only when it differs from the last one (a tombstone older than a year is forgotten first).
        val cut = now - TOMBSTONE_MILLIS
        local.entries.removeAll { (key, here) -> (here.deleted && here.stamp < cut).also { if (it) modified += key.kind } }
        val written = HashMap<String, String>()
        var wrote = false
        for (group in groups) {
            val groupKinds = sources.filter { it.group == group }.map { it.kind }
            val must = force || group in missing || group !in meta.exportHashes || collectionStale || groupKinds.any { it in modified }
            if (!must) continue
            // The content of lists that weren't read yet (the group is rewritten because of another list in it).
            for (kind in groupKinds) if (kind !in snapshots) reconcile(kind, sourceByKind.getValue(kind).snapshot())
            val entries = local.entries
                .filter { it.key.kind in groupKinds }
                .sortedWith(compareBy({ kinds.indexOf(it.key.kind) }, { it.key.id }))
                .map { (key, here) -> SyncEntry(key.kind, key.id, here.stamp, here.deleted, here.payload) }
            val text = SyncFile.encode(SyncFile(deviceId = deviceId, deviceName = deviceName, collection = collection, entries = entries))
            val hash = sha256(text)
            written[group] = hash
            if (force || group in missing || collectionStale || hash != meta.exportHashes[group]) {
                folder.write(ownNames.getValue(group), text)
                wrote = true
            }
        }

        // 7a. The device's own settings (a small file of its own: it changes whenever a card is folded).
        if (deviceText != null && (force || deviceStale)) {
            folder.write(deviceFile, deviceText)
            deviceHash?.let { written[DEVICE_KEY] = it }
            wrote = true
        }

        // 7b. The conflict copies that were merged (and whose data is now in this device's files) are archived; if anything failed they stay and are merged again.
        val resolvedNames = HashSet<String>()
        if (failed.isEmpty()) for (name in mergedCopies) {
            try {
                folder.rename(name, SyncFile.resolvedName(name, now))
                resolvedNames += name
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Merged again next round (idempotent).
            }
        }

        // 8. Remember what changed. A file whose entries couldn't all be applied stays unread, to be read again.
        val upsertedRows = HashMap<SyncKey, SyncRow>()
        for ((key, here) in local) {
            val row = SyncRow(here.hash.orEmpty(), here.stamp, here.deleted)
            if (first || cache[key] != row) upsertedRows[key] = row
        }
        val deletedRows = if (first) emptySet() else cache.keys.filterTo(HashSet()) { it !in local }
        val listedOthers = others.mapTo(HashSet()) { it.name } + copies.map { it.name }
        val keptFiles = seenFiles.filterKeys { it in listedOthers }.toMutableMap()
        if (failed.isEmpty()) keptFiles += readNow
        store.save(
            upserts = upsertedRows,
            deletes = deletedRows,
            replaceAll = first,
            meta = SyncMeta(files = keptFiles, exportHashes = meta.exportHashes + written + (if (collection.isNotEmpty()) mapOf(COLLECTION_KEY to collection) else emptyMap()), everSynced = true),
        )
        val toReadNames = toRead.mapTo(HashSet()) { it.name }
        val foreign = (foreignBefore.filter { it in listed && it !in toReadNames } + foreignNow).distinct().sorted()
        return SyncOutcome.Synced(changes, wrote, skipped, failed.toList(), conflicts.filter { it.file !in resolvedNames }, foreign, resolvedNames.size, idClash)
    }

    /**
     * The conflict copies in [files], each named after the device that wrote the original: this one, or the one whose main file says so
     * (read only when a copy exists; the id when that file isn't there or can't be read).
     */
    private suspend fun conflictsIn(files: List<SyncFolderFile>, deviceId: String, deviceName: String): List<SyncConflict> {
        val copies = files.map { it.name }.filter { SyncFile.CONFLICT_MARK in it && SyncFile.conflictDeviceIdOf(it) != null }.sorted()
        if (copies.isEmpty()) return emptyList()
        val names = HashMap<String, String>()
        for (id in copies.mapNotNull(SyncFile::conflictDeviceIdOf).distinct()) {
            names[id] = when {
                id == deviceId -> deviceName
                else -> folder.read(SyncFile.fileName(id))?.let(SyncFile::decode)?.deviceName
            }?.takeIf { it.isNotBlank() } ?: id
        }
        return copies.mapNotNull { copy -> SyncFile.conflictDeviceIdOf(copy)?.let { SyncConflict(copy, names.getValue(it)) } }
    }

    companion object {
        /** Entry of the export hashes that remembers the collection written in this device's files. */
        private const val COLLECTION_KEY = "@collection"

        /** Entry of the export hashes with the digest of the device settings file. */
        private const val DEVICE_KEY = "@device"

        /** A tombstone older than this is forgotten (a device away for longer than a year could bring the entity back). */
        const val TOMBSTONE_MILLIS = 365L * 24 * 60 * 60 * 1000
    }
}
