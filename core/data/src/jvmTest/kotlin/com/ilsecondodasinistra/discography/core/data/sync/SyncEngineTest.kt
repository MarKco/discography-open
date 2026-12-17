package com.ilsecondodasinistra.discography.core.data.sync

import testsupport.orFail
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncEngineTest {

    private class FakeFolder : SyncFolder {
        val files = linkedMapOf<String, String>()
        private val modified = HashMap<String, Long>()
        private var clock = 0L
        var reads = 0
        var writes = 0
        val written = mutableListOf<String>()

        override suspend fun list() = files.map { (name, text) -> SyncFolderFile(name, text.length.toLong(), modified.getValue(name)) }
        override suspend fun read(name: String): String? = files[name].also { reads++ }
        override suspend fun write(name: String, text: String) {
            files[name] = text
            modified[name] = ++clock
            writes++
            written += name
        }

        override suspend fun rename(name: String, newName: String) {
            files[newName] = files.remove(name) ?: return
            modified[newName] = modified.remove(name) ?: 0
            renamed += name to newName
        }

        override suspend fun delete(name: String) {
            files.remove(name)
            modified.remove(name)
            deleted += name
        }

        val renamed = mutableListOf<Pair<String, String>>()
        val deleted = mutableListOf<String>()

        /** Something else (Syncthing, a user) puts a file there. */
        fun drop(name: String, text: String) = run { files[name] = text; modified[name] = ++clock }
    }

    private class FakeStore : SyncStore {
        var meta = SyncMeta()
        val rows = HashMap<SyncKey, SyncRow>()
        override suspend fun meta() = meta
        override suspend fun rows(): Map<SyncKey, SyncRow> = rows.toMap()
        override suspend fun save(upserts: Map<SyncKey, SyncRow>, deletes: Set<SyncKey>, replaceAll: Boolean, meta: SyncMeta) {
            if (replaceAll) rows.clear()
            rows.putAll(upserts)
            deletes.forEach { rows.remove(it) }
            this.meta = meta
        }
    }

    private class FakeSource(override val kind: String = "listen", override val group: String = SyncFile.MAIN) : SyncSource {
        val data = linkedMapOf<String, String>()
        var snapshots = 0
        var failApply = false
        /** Ids the source refuses to keep (a trimmed history). */
        val refuse = mutableSetOf<String>()
        /** Ids this list no longer keeps (they moved to the device's own settings). */
        val retiredIds = mutableSetOf<String>()

        override fun retired(id: String) = id in retiredIds

        override suspend fun snapshot(): Map<String, String> = data.toMap().also { snapshots++ }
        /** Ids that can't be taken yet (the copy a purchase belongs to isn't here). */
        val postpone = mutableSetOf<String>()

        override suspend fun apply(upserts: Map<String, String>, deletes: Set<String>): Set<String> {
            if (failApply) error("boom")
            upserts.forEach { (id, payload) -> if (id !in refuse && id !in postpone) data[id] = payload }
            deletes.forEach { data.remove(it) }
            return upserts.keys.filter { it in postpone }.toSet()
        }
    }

    private class Device(val id: String, val folder: FolderRef, name: String = id) {
        val source = FakeSource()
        /** A list that changes all the time: it has a file of its own. */
        val log = FakeSource("log", group = "activity")
        val store = FakeStore()
        val engine = SyncEngine(listOf(source, log), folder.folder, store)
        var name = name

        suspend fun sync(now: Long, dirtySince: Long? = null, force: Boolean = false, dirtyKinds: Set<String>? = null) =
            engine.run(id, name, now, dirtySince, force, dirtyKinds)
    }

    private class FolderRef(val folder: FakeFolder)

    private val a = "aaaaaaaa-0000-0000-0000-000000000001"
    private val b = "bbbbbbbb-0000-0000-0000-000000000002"

    private fun devices(): Pair<Device, Device> {
        val ref = FolderRef(FakeFolder())
        return Device(a, ref, "Telefono") to Device(b, ref, "Tablet")
    }

    private fun Pair<Device, Device>.folder() = first.folder.folder

    @Test
    fun anEntityCreatedOnOneDeviceReachesTheOther() = runTest {
        val devices = devices()
        val (phone, tablet) = devices
        tablet.sync(now = 500) // the first round of a device is silent: it has been through it
        phone.source.data["1:100"] = """{"w":1}"""
        phone.sync(now = 1_000)
        val outcome = tablet.sync(now = 2_000) as SyncOutcome.Synced
        assertEquals("""{"w":1}""", tablet.source.data["1:100"])
        assertEquals(listOf(SyncChange("listen", "1:100", false, a, "Telefono")), outcome.changes)
    }

    @Test
    fun theFirstRoundBringsTheHistoryInSilently() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        phone.source.data["y"] = "2"
        phone.sync(now = 2_000)
        val outcome = tablet.sync(now = 3_000) as SyncOutcome.Synced
        assertEquals(setOf("x", "y"), tablet.source.data.keys)
        assertTrue("first round: nothing to announce", outcome.changes.isEmpty())
        // The next one does announce.
        phone.source.data["z"] = "3"
        phone.sync(now = 4_000)
        assertEquals(listOf("z"), (tablet.sync(now = 5_000) as SyncOutcome.Synced).changes.map { it.id })
    }

    @Test
    fun withNothingNewOnEitherSideTheRoundDoesNoWork() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        phone.sync(now = 3_000)
        val reads = phone.folder.folder.reads
        val writes = phone.folder.folder.writes
        assertEquals(SyncOutcome.NoChange(), phone.sync(now = 4_000, dirtyKinds = emptySet()))
        assertEquals(SyncOutcome.NoChange(), tablet.sync(now = 5_000, dirtyKinds = emptySet()))
        // A full check (the safety net) finds nothing either: no remote read, no write.
        assertFalse((phone.sync(now = 6_000) as SyncOutcome.Synced).wrote)
        assertEquals(reads, phone.folder.folder.reads)
        assertEquals(writes, phone.folder.folder.writes)
    }

    @Test
    fun aDeletionIsPropagatedAndTheOlderCopyDoesNotComeBack() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        phone.sync(now = 3_000)
        tablet.source.data.remove("x")
        tablet.sync(now = 4_000)
        val outcome = phone.sync(now = 5_000) as SyncOutcome.Synced
        assertNull(phone.source.data["x"])
        assertEquals(listOf(SyncChange("listen", "x", true, b, "Tablet")), outcome.changes)
        // The phone's own file still said "x" until now: the tablet must not take it back.
        tablet.sync(now = 6_000)
        assertNull(tablet.source.data["x"])
    }

    @Test
    fun theNewestEditWinsAndATieStaysAsItIs() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["x"] = "old"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        phone.sync(now = 3_000)
        tablet.source.data["x"] = "tablet"
        tablet.sync(now = 4_000)
        phone.source.data["x"] = "phone"
        phone.sync(now = 5_000) // edited later than the tablet: the phone keeps its own
        assertEquals("phone", phone.source.data["x"])
        tablet.sync(now = 6_000)
        assertEquals("phone", tablet.source.data["x"])

        // Same date on both sides: each keeps its own.
        phone.source.data["t"] = "p"
        tablet.source.data["t"] = "t"
        phone.sync(now = 10_000)
        tablet.sync(now = 10_000)
        phone.sync(now = 11_000)
        tablet.sync(now = 11_000)
        assertEquals("p", phone.source.data["t"])
        assertEquals("t", tablet.source.data["t"])
    }

    @Test
    fun aChangeIsDatedWhenItHappenedNotWhenTheRoundRuns() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["x"] = "old"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        phone.sync(now = 3_000)
        // The tablet edits at 4_000 but only syncs at 9_000 (periodic); the phone edits at 6_000 and syncs at once.
        tablet.source.data["x"] = "tablet"
        phone.source.data["x"] = "phone"
        phone.sync(now = 6_000, dirtySince = 6_000)
        tablet.sync(now = 9_000, dirtySince = 4_000)
        phone.sync(now = 10_000)
        assertEquals("phone", phone.source.data["x"])
        tablet.sync(now = 11_000)
        assertEquals("phone", tablet.source.data["x"])
    }

    @Test
    fun anUnchangedStateDoesNotRewriteTheFile() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        val writes = phone.folder.folder.writes
        // The tablet's file appeared and says nothing new: the round runs but this device's file is identical, so no write.
        val outcome = phone.sync(now = 3_000) as SyncOutcome.Synced
        assertFalse(outcome.wrote)
        assertEquals(writes, phone.folder.folder.writes)
    }

    @Test
    fun filesThatAreNotOursOrCantBeReadAreSkipped() = runTest {
        val (phone, tablet) = devices()
        val folder = phone.folder.folder
        phone.source.data["x"] = "1"
        folder.drop("discography-cccccccc-0000-0000-0000-000000000003.json", "not json")
        folder.drop("discography-dddddddd-0000-0000-0000-000000000004.json", SyncFile.encode(SyncFile(deviceId = "dddddddd-0000-0000-0000-000000000004", entries = emptyList()).copy(version = 99)))
        folder.drop("discography-$a.json.sync-conflict-20260101", "{}")
        folder.drop(".syncthing.discography-eeeeeeee-0000-0000-0000-000000000005.json.tmp", "{}")
        folder.drop("other.json", "{}")
        val outcome = phone.sync(now = 1_000) as SyncOutcome.Synced
        assertEquals(2, outcome.filesSkipped)
        assertEquals(setOf("x"), tablet.run { sync(now = 2_000); source.data.keys })
    }

    @Test
    fun aListThatCantBeAppliedIsTriedAgainNextRound() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        tablet.source.failApply = true
        val failed = tablet.sync(now = 2_000) as SyncOutcome.Synced
        assertEquals(listOf("listen"), failed.failedKinds)
        assertTrue(tablet.source.data.isEmpty())
        tablet.source.failApply = false
        tablet.sync(now = 3_000)
        assertEquals("1", tablet.source.data["x"])
    }

    @Test
    fun aPostponedEntityIsNotDeletedHereAndComesInLater() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["p"] = "1"
        phone.sync(now = 1_000)
        tablet.source.postpone += "p"
        tablet.sync(now = 2_000)
        // Not taken, and not announced as a deletion either: the phone keeps its entity.
        phone.sync(now = 3_000)
        assertEquals("1", phone.source.data["p"])
        tablet.source.postpone.clear()
        phone.source.data["q"] = "2" // the phone's file changes, so the tablet reads it again
        phone.sync(now = 4_000)
        tablet.sync(now = 5_000)
        assertEquals("1", tablet.source.data["p"])
    }

    @Test
    fun whatTheSourceDoesNotKeepCountsAsDeletedHere() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["old"] = "1"
        phone.source.data["new"] = "2"
        phone.sync(now = 1_000)
        tablet.source.refuse += "old" // e.g. the quiz history keeps only the latest answers
        tablet.sync(now = 2_000)
        assertEquals(setOf("new"), tablet.source.data.keys)
        phone.sync(now = 3_000)
        assertEquals(setOf("new"), phone.source.data.keys)
    }

    @Test
    fun tombstonesOlderThanAYearAreForgotten() = runTest {
        val (phone, _) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        phone.source.data.remove("x")
        phone.sync(now = 2_000)
        assertTrue(phone.store.rows.values.single().deleted)
        phone.source.data["y"] = "2"
        phone.sync(now = 2_000 + SyncEngine.TOMBSTONE_MILLIS + 1)
        assertFalse(phone.store.rows.keys.any { it.id == "x" })
        assertTrue(phone.store.rows.keys.any { it.id == "y" })
    }

    @Test
    fun aMissingOwnFileIsWrittenAgain() = runTest {
        val (phone, _) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        phone.folder.folder.files.remove(SyncFile.fileName(a))
        val outcome = phone.sync(now = 2_000) as SyncOutcome.Synced
        assertTrue(outcome.wrote)
        assertTrue(SyncFile.fileName(a) in phone.folder.folder.files)
    }

    @Test
    fun aRenamedDeviceRewritesItsFile() = runTest {
        val (phone, _) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        phone.name = "Pixel"
        assertEquals(SyncOutcome.NoChange(), phone.sync(now = 2_000, dirtyKinds = emptySet()))
        assertTrue((phone.sync(now = 3_000, force = true) as SyncOutcome.Synced).wrote)
        val file = SyncFile.decode(phone.folder.folder.files.getValue(SyncFile.fileName(a))).orFail()
        assertEquals("Pixel", file.deviceName)
    }

    @Test
    fun theFilesOfTwoDevicesAreByteIdenticalWhenNothingChanges() = runTest {
        val (phone, _) = devices()
        phone.source.data["b"] = "2"
        phone.source.data["a"] = "1"
        phone.sync(now = 1_000)
        val first = phone.folder.folder.files.getValue(SyncFile.fileName(a))
        phone.source.data.clear()
        phone.source.data["a"] = "1"
        phone.source.data["b"] = "2"
        assertFalse((phone.sync(now = 2_000) as SyncOutcome.Synced).wrote)
        assertEquals(first, phone.folder.folder.files.getValue(SyncFile.fileName(a)))
    }

    @Test
    fun withNothingDirtyAndNothingNewTheDatabaseIsNotRead() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        phone.sync(now = 3_000)
        val reads = phone.source.snapshots + phone.log.snapshots
        assertEquals(SyncOutcome.NoChange(), phone.sync(now = 4_000, dirtyKinds = emptySet()))
        assertEquals(reads, phone.source.snapshots + phone.log.snapshots)
    }

    @Test
    fun onlyTheListThatChangedIsReadAndItsFileRewritten() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["rec"] = "big record"
        phone.log.data["l1"] = "listen"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        phone.sync(now = 3_000)
        val folder = phone.folder.folder
        folder.written.clear()
        val recordsRead = phone.source.snapshots

        phone.log.data["l2"] = "another listen"
        phone.sync(now = 4_000, dirtyKinds = setOf("log"))

        assertEquals(recordsRead, phone.source.snapshots)
        assertEquals(listOf(SyncFile.fileName(a, "activity")), folder.written)
        tablet.sync(now = 5_000)
        assertEquals("another listen", tablet.log.data["l2"])
        // The tablet read only the small file.
    }

    @Test
    fun aRemoteChangeStillWorksWhenNothingIsDirtyHere() = runTest {
        val (phone, tablet) = devices()
        tablet.sync(now = 500)
        phone.log.data["l"] = "1"
        phone.sync(now = 1_000)
        val outcome = tablet.sync(now = 2_000, dirtyKinds = emptySet()) as SyncOutcome.Synced
        assertEquals("1", tablet.log.data["l"])
        assertEquals(listOf("l"), outcome.changes.map { it.id })
        // Nothing local was read except the list that received something.
        assertEquals(0, tablet.source.snapshots - 1) // the first round's read only
    }

    @Test
    fun aDeletionOfAListenTravelsInTheSmallFile() = runTest {
        val (phone, tablet) = devices()
        phone.log.data["l"] = "1"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        phone.log.data.remove("l")
        phone.sync(now = 3_000, dirtyKinds = setOf("log"))
        tablet.sync(now = 4_000)
        assertNull(tablet.log.data["l"])
    }

    @Test
    fun anUnreadableConflictCopyIsFoundNamedAfterItsDeviceAndLeftInTheFolder() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        phone.sync(now = 3_000)
        val copy = "discography-$b.sync-conflict-20261020-101010-ABCDEFG.json"
        val activityCopy = "discography-$b.activity.sync-conflict-20261021-111111-HIJKLMN.json"
        phone.folder.folder.drop(copy, "{}")
        phone.folder.folder.drop(activityCopy, "{}")
        val expected = listOf(SyncConflict(activityCopy, "Tablet"), SyncConflict(copy, "Tablet"))
        // A new copy is read once (to see whether it can be merged): these can't be, so they stay, told as conflicts.
        val first = phone.sync(now = 4_000, dirtyKinds = emptySet()) as SyncOutcome.Synced
        assertEquals(expected, first.conflicts)
        assertEquals(0, first.conflictsResolved)
        assertTrue(copy in phone.folder.folder.files)
        // From then on a quiet round is quiet again (the copies are not read again), and still tells.
        val reads = phone.folder.folder.reads
        val quiet = phone.sync(now = 5_000, dirtyKinds = emptySet()) as SyncOutcome.NoChange
        assertEquals(expected, quiet.conflicts)
        assertEquals(reads + 1, phone.folder.folder.reads) // only the device's main file, to name it
        assertTrue(activityCopy in phone.folder.folder.files)
    }

    @Test
    fun aConflictCopyOfThisDevicesFileUsesItsNameAndAnUnknownDeviceItsId() = runTest {
        val (phone, _) = devices()
        phone.sync(now = 1_000)
        val own = "discography-$a.sync-conflict-20261020-101010-ABCDEFG.json"
        val stranger = "discography-cccccccc-0000-0000-0000-000000000003.sync-conflict-20261020-101010-ABCDEFG.json"
        phone.folder.folder.drop(own, "{}")
        phone.folder.folder.drop(stranger, "{}")
        val outcome = phone.sync(now = 2_000)
        assertEquals(
            listOf(SyncConflict(own, "Telefono"), SyncConflict(stranger, "cccccccc-0000-0000-0000-000000000003")),
            outcome.conflicts,
        )
    }

    @Test
    fun withoutConflictCopiesThereAreNoConflicts() = runTest {
        val (phone, tablet) = devices()
        phone.folder.folder.drop("notes.sync-conflict-20261020-101010-ABCDEFG.txt", "x") // not one of this app's files
        phone.source.data["x"] = "1"
        assertTrue(phone.sync(now = 1_000).conflicts.isEmpty())
        assertTrue(tablet.sync(now = 2_000).conflicts.isEmpty())
        assertTrue(phone.sync(now = 3_000, dirtyKinds = emptySet()).conflicts.isEmpty())
    }

    // -- conflict copies that can be merged

    private fun copyOf(deviceId: String, name: String, vararg entries: SyncEntry, version: Int = SyncFile.VERSION) =
        SyncFile.encode(SyncFile(version = version, deviceId = deviceId, deviceName = name, entries = entries.toList()))

    @Test
    fun aReadableConflictCopyIsMergedAndArchived() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        phone.sync(now = 3_000)
        val copy = "discography-$b.sync-conflict-20261020-101010-ABCDEFG.json"
        phone.folder.folder.drop(copy, copyOf(b, "Tablet", SyncEntry("listen", "y", 5_000, false, "2")))
        val outcome = phone.sync(now = 6_000) as SyncOutcome.Synced
        assertEquals("2", phone.source.data["y"])
        assertEquals(1, outcome.conflictsResolved)
        assertTrue("merged ones are not conflicts any more", outcome.conflicts.isEmpty())
        assertTrue("what came from a copy is not announced as another device's change", outcome.changes.isEmpty())
        // Archived, not deleted: renamed so that nobody reads it again or counts it.
        val archived = SyncFile.resolvedName(copy, 6_000)
        assertFalse(copy in phone.folder.folder.files)
        assertTrue(archived in phone.folder.folder.files)
        assertNull(SyncFile.conflictDeviceIdOf(archived))
        assertNull(SyncFile.deviceIdOf(archived))
        // The merged data is in this device's own file now.
        assertTrue("\"y\"" in phone.folder.folder.files.getValue(SyncFile.fileName(a, "activity")) || "\"y\"" in phone.folder.folder.files.getValue(SyncFile.fileName(a)))
        // And the tablet gets it from there.
        tablet.sync(now = 7_000)
        assertEquals("2", tablet.source.data["y"])
        // The tablet rewrote its file, so one more round reads it; after that everything is quiet and nothing is merged twice.
        phone.sync(now = 8_000, dirtyKinds = emptySet())
        assertTrue(phone.sync(now = 9_000, dirtyKinds = emptySet()) is SyncOutcome.NoChange)
    }

    @Test
    fun theNewestEntityWinsBetweenAFileAndItsConflictCopy() = runTest {
        val (phone, tablet) = devices()
        tablet.source.data["x"] = "old"
        tablet.sync(now = 1_000)
        phone.sync(now = 2_000)
        assertEquals("old", phone.source.data["x"])
        phone.folder.folder.drop("discography-$b.sync-conflict-20261020-101010-ABCDEFG.json", copyOf(b, "Tablet", SyncEntry("listen", "x", 9_000, false, "new")))
        phone.sync(now = 10_000)
        assertEquals("new", phone.source.data["x"])
        // An older state in a copy never beats what is here.
        phone.folder.folder.drop("discography-$b.sync-conflict-20261021-101010-ABCDEFG.json", copyOf(b, "Tablet", SyncEntry("listen", "x", 5_000, false, "older")))
        phone.sync(now = 11_000)
        assertEquals("new", phone.source.data["x"])
    }

    @Test
    fun aDeletionInAConflictCopyIsMergedToo() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        phone.sync(now = 3_000)
        phone.folder.folder.drop("discography-$b.sync-conflict-20261020-101010-ABCDEFG.json", copyOf(b, "Tablet", SyncEntry("listen", "x", 8_000, true)))
        phone.sync(now = 9_000)
        assertFalse("x" in phone.source.data)
    }

    @Test
    fun aCopyOfANewerVersionIsLeftAloneAndNotReadAgain() = runTest {
        val (phone, _) = devices()
        phone.sync(now = 1_000)
        val copy = "discography-$b.sync-conflict-20261020-101010-ABCDEFG.json"
        phone.folder.folder.drop(copy, copyOf(b, "Tablet", SyncEntry("listen", "y", 5_000, false, "2"), version = SyncFile.VERSION + 1))
        val first = phone.sync(now = 2_000) as SyncOutcome.Synced
        assertEquals(listOf(copy), first.conflicts.map { it.file })
        assertFalse("y" in phone.source.data)
        assertTrue(copy in phone.folder.folder.files)
        val reads = phone.folder.folder.reads
        val again = phone.sync(now = 3_000, dirtyKinds = emptySet()) as SyncOutcome.NoChange
        assertEquals(listOf(copy), again.conflicts.map { it.file })
        assertEquals("not read again", reads + 1, phone.folder.folder.reads) // only the (missing) main file lookup to name the device
    }

    @Test
    fun aCopyIsKeptAndMergedAgainWhenTheListCouldNotBeUpdated() = runTest {
        val (phone, _) = devices()
        phone.sync(now = 1_000)
        val copy = "discography-$b.sync-conflict-20261020-101010-ABCDEFG.json"
        phone.folder.folder.drop(copy, copyOf(b, "Tablet", SyncEntry("listen", "y", 5_000, false, "2")))
        phone.source.failApply = true
        val broken = phone.sync(now = 2_000) as SyncOutcome.Synced
        assertEquals(0, broken.conflictsResolved)
        assertTrue(copy in phone.folder.folder.files)
        phone.source.failApply = false
        val fixed = phone.sync(now = 3_000) as SyncOutcome.Synced
        assertEquals(1, fixed.conflictsResolved)
        assertEquals("2", phone.source.data["y"])
    }

    @Test
    fun archivedCopiesAreDeletedAfterAMonthButNotBefore() = runTest {
        val (phone, _) = devices()
        phone.sync(now = 1_000)
        val day = 24L * 60 * 60 * 1000
        val today = java.time.LocalDate.of(2026, 11, 18).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        val old = "discography-$b.resolved-20261010-20261001-101010-ABCDEFG.json" // 39 days ago
        val recent = "discography-$b.resolved-20261101-20261030-101010-ABCDEFG.json" // 17 days ago
        phone.folder.folder.drop(old, "{}")
        phone.folder.folder.drop(recent, "{}")
        phone.sync(now = today, dirtyKinds = emptySet())
        assertEquals(listOf(old), phone.folder.folder.deleted)
        assertTrue(recent in phone.folder.folder.files)
        assertNull("an archived copy is not a conflict", SyncFile.conflictDeviceIdOf(recent))
        // A day before the month is up it is still there.
        phone.sync(now = today + 13 * day, dirtyKinds = emptySet())
        assertTrue(recent in phone.folder.folder.files)
        phone.sync(now = today + 15 * day, dirtyKinds = emptySet())
        assertFalse(recent in phone.folder.folder.files)
    }

    @Test
    fun aCopyOfThisDevicesFileByAnUnknownNameMeansTwoDevicesShareTheId() = runTest {
        val (phone, _) = devices()
        phone.sync(now = 1_000)
        phone.folder.folder.drop("discography-$a.sync-conflict-20261020-101010-ABCDEFG.json", copyOf(a, "Altro PC", SyncEntry("listen", "y", 5_000, false, "2")))
        val clash = phone.engine.run(a, "Telefono", now = 2_000, knownNames = setOf("Telefono")) as SyncOutcome.Synced
        assertTrue(clash.deviceIdClash)
        // Still merged: nothing is lost.
        assertEquals("2", phone.source.data["y"])
        // A name this device used to have is not a clash (it was renamed).
        phone.folder.folder.drop("discography-$a.sync-conflict-20261021-101010-ABCDEFG.json", copyOf(a, "Vecchio nome", SyncEntry("listen", "z", 6_000, false, "3")))
        val renamed = phone.engine.run(a, "Telefono", now = 3_000, knownNames = setOf("Telefono", "Vecchio nome")) as SyncOutcome.Synced
        assertFalse(renamed.deviceIdClash)
        assertEquals("3", phone.source.data["z"])
    }

    /** A device's two files (the main one and the log's). */
    private fun filesOf(id: String) = listOf(SyncFile.fileName(id, "activity"), SyncFile.fileName(id)).sorted()

    private suspend fun Device.syncIn(collection: String, now: Long, foreignBefore: Set<String> = emptySet()) =
        engine.run(id, name, now, collection = collection, foreignBefore = foreignBefore)

    @Test
    fun aFileOfAnotherCollectionIsNeverMergedAndIsReported() = runTest {
        val (phone, tablet) = devices()
        tablet.syncIn("bbbb2222", now = 500)
        phone.source.data["x"] = "1"
        val first = phone.syncIn("aaaa1111", now = 1_000)
        assertEquals(filesOf(b), first.foreign)
        val outcome = tablet.syncIn("bbbb2222", now = 2_000) as SyncOutcome.Synced
        assertEquals(filesOf(a), outcome.foreign)
        assertTrue(tablet.source.data.isEmpty())
        assertTrue(outcome.changes.isEmpty())
        // The tablet's own file says which collection it is, and the phone does not take it either.
        assertEquals(filesOf(b), phone.syncIn("aaaa1111", now = 3_000, foreignBefore = first.foreign.toSet()).foreign)
        // A quiet round keeps telling, until the file leaves the folder.
        val quiet = tablet.syncIn("bbbb2222", now = 4_000, foreignBefore = outcome.foreign.toSet())
        assertEquals(filesOf(a), quiet.foreign)
        filesOf(a).forEach { tablet.folder.folder.delete(it) }
        assertTrue(tablet.syncIn("bbbb2222", now = 5_000, foreignBefore = outcome.foreign.toSet()).foreign.isEmpty())
    }

    @Test
    fun deviceOfTheSameCollectionSyncAsAlways() = runTest {
        val (phone, tablet) = devices()
        tablet.syncIn("aaaa1111", now = 500)
        phone.source.data["x"] = "1"
        phone.syncIn("aaaa1111", now = 1_000)
        val outcome = tablet.syncIn("aaaa1111", now = 2_000) as SyncOutcome.Synced
        assertTrue(outcome.foreign.isEmpty())
        assertEquals("1", tablet.source.data["x"])
    }

    @Test
    fun filesWrittenBeforeCollectionsExistedAreAcceptedAndRewrittenWithTheCollection() = runTest {
        val (phone, tablet) = devices()
        // The phone has the previous version of the app: its file has no collection (this is what that version writes).
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        val oldText = phone.folder.folder.files.getValue(SyncFile.fileName(a))
        assertFalse("collection" in oldText)
        assertEquals(oldText, SyncFile.encode(SyncFile.decode(oldText).orFail()))
        val outcome = tablet.syncIn("bbbb2222", now = 2_000) as SyncOutcome.Synced
        assertTrue(outcome.foreign.isEmpty())
        assertEquals("1", tablet.source.data["x"])
        assertEquals("bbbb2222", SyncFile.decode(tablet.folder.folder.files.getValue(SyncFile.fileName(b))).orFail().collection)
        // The phone updates later: it reads the tablet's file (it has a collection, the phone's catalog is the same) and writes its own with it.
        phone.syncIn("bbbb2222", now = 3_000)
        assertEquals("bbbb2222", SyncFile.decode(phone.folder.folder.files.getValue(SyncFile.fileName(a))).orFail().collection)
        assertEquals("1", phone.source.data["x"])
    }

    @Test
    fun aFileFromANewerAppWithExtraFieldsStillReads() {
        val text = """{"format":"discography-sync","version":1,"deviceId":"$a","collection":"aaaa1111","somethingNew":5,"entries":[]}"""
        assertEquals("aaaa1111", SyncFile.decode(text).orFail().collection)
    }

    private suspend fun Device.syncWith(settings: Map<String, String>?, now: Long, readOwn: Boolean = false, dirtyKinds: Set<String>? = null) =
        engine.run(id, name, now, dirtyKinds = dirtyKinds, deviceSettings = settings, readOwnFiles = readOwn)

    @Test
    fun theSettingsADeviceKeepsForItselfHaveAFileOfTheirOwnThatNoOneMerges() = runTest {
        val (phone, tablet) = devices()
        val deviceFile = SyncFile.fileName(a, SyncFile.DEVICE)
        phone.syncWith(mapOf("collapsedCards" to "\"genre\""), now = 1_000)
        val text = phone.folder.folder.files.getValue(deviceFile)
        assertEquals(mapOf("collapsedCards" to "\"genre\""), SyncFile.decode(text).orFail().settings)
        assertTrue(SyncFile.decode(text).orFail().entries.isEmpty())
        // The other device reads the data files, never this one: its own list stays as it is.
        tablet.source.data["mine"] = "1"
        tablet.syncWith(mapOf("collapsedCards" to "\"style\""), now = 2_000)
        assertEquals(mapOf("collapsedCards" to "\"genre\""), SyncFile.decode(phone.folder.folder.files.getValue(deviceFile)).orFail().settings)
        assertEquals(mapOf("collapsedCards" to "\"style\""), SyncFile.decode(phone.folder.folder.files.getValue(SyncFile.fileName(b, SyncFile.DEVICE))).orFail().settings)
        // Unchanged: a quiet round does nothing, not even a write.
        phone.syncWith(mapOf("collapsedCards" to "\"genre\""), now = 3_000)
        val writes = phone.folder.folder.writes
        assertEquals(SyncOutcome.NoChange(), phone.syncWith(mapOf("collapsedCards" to "\"genre\""), now = 4_000, dirtyKinds = emptySet()))
        assertEquals(writes, phone.folder.folder.writes)
        // Changed: only that small file is rewritten, even in a round with nothing dirty.
        val before = phone.folder.folder.files.getValue(SyncFile.fileName(a))
        val outcome = phone.syncWith(mapOf("collapsedCards" to "\"genre,style\""), now = 5_000, dirtyKinds = emptySet()) as SyncOutcome.Synced
        assertTrue(outcome.wrote)
        assertEquals(writes + 1, phone.folder.folder.writes)
        assertEquals(before, phone.folder.folder.files.getValue(SyncFile.fileName(a)))
        assertEquals(mapOf("collapsedCards" to "\"genre,style\""), SyncFile.decode(phone.folder.folder.files.getValue(deviceFile)).orFail().settings)
    }

    @Test
    fun aReinstalledDeviceTakingThePlaceOfAnotherFindsItsDataEvenWhenItIsTheOnlyOne() = runTest {
        val (phone, _) = devices()
        phone.source.data["x"] = "1"
        phone.log.data["l"] = "2"
        phone.syncWith(emptyMap(), now = 1_000)
        // The app is reinstalled: a new store, the same identity (what adopting does), and nothing else in the folder.
        val ref = phone.folder
        val reinstalled = Device(a, ref, "Telefono")
        val outcome = reinstalled.syncWith(emptyMap(), now = 2_000, readOwn = true) as SyncOutcome.Synced
        assertEquals("1", reinstalled.source.data["x"])
        assertEquals("2", reinstalled.log.data["l"])
        assertTrue(outcome.changes.isEmpty()) // the first round is silent
        // Its files still hold everything.
        assertEquals("1", SyncFile.decode(ref.folder.files.getValue(SyncFile.fileName(a))).orFail().entries.single { it.id == "x" }.payload)
    }

    @Test
    fun withoutAdoptingAnOwnFileIsNotReadAndTheNewInstallStartsEmpty() = runTest {
        val (phone, _) = devices()
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        val stranger = Device(a, phone.folder, "Telefono")
        stranger.sync(now = 2_000)
        assertTrue(stranger.source.data.isEmpty())
    }

    @Test
    fun anIdThatMovedElsewhereIsForgottenWithoutATombstoneAndNotTakenFromOthers() = runTest {
        val (phone, tablet) = devices()
        phone.source.data["old"] = "1"
        phone.sync(now = 1_000)
        tablet.sync(now = 2_000)
        assertEquals("1", tablet.source.data["old"])
        // The phone is updated: "old" is no longer a list entry here.
        phone.source.retiredIds += "old"
        phone.source.data.remove("old")
        phone.sync(now = 3_000)
        val file = SyncFile.decode(phone.folder.folder.files.getValue(SyncFile.fileName(a))).orFail()
        assertTrue(file.entries.none { it.id == "old" }) // not even a tombstone
        // The tablet (not updated) keeps its own value after hearing from the phone.
        tablet.sync(now = 4_000)
        assertEquals("1", tablet.source.data["old"])
    }

    @Test
    fun aChangedEntityThatWasAlreadyHereIsAnUpdateNotSomethingNew() = runTest {
        val (phone, tablet) = devices()
        tablet.sync(now = 500)
        phone.source.data["x"] = "1"
        phone.sync(now = 1_000)
        val first = tablet.sync(now = 2_000) as SyncOutcome.Synced
        assertFalse(first.changes.single().update)
        phone.source.data["x"] = "2"
        phone.sync(now = 3_000)
        val second = tablet.sync(now = 4_000) as SyncOutcome.Synced
        assertTrue(second.changes.single().update)
    }
}
