package com.ilsecondodasinistra.discography.core.data

import testsupport.orFail
import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * The shared data layer running on the desktop target with the real catalog: seeding from a folder, reading the collection, settings,
 * and a folder sync between two "devices". Skipped when the catalog folder is not there (a clone without the assets).
 */
class DesktopDataTest {
    private val catalogDir = File("src/main/assets/catalog")

    /** The tests that talk to Discogs/MusicBrainz run only with `DISCOGRAPHY_NETWORK_TESTS=1` (the lookups take ~30 minutes: 1 request per second). */
    private fun requireNetwork() = assumeTrue("set DISCOGRAPHY_NETWORK_TESTS=1 to run the tests that use the network", System.getenv("DISCOGRAPHY_NETWORK_TESTS") != null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val opened = mutableListOf<DesktopData>()

    @After
    fun tearDown() = runBlocking {
        // Stop everything that uses the databases (sync watcher, jobs) before closing them: SQLite is native code.
        scope.coroutineContext[Job].orFail().cancelAndJoin()
        opened.forEach { it.close() }
    }

    private fun device(name: String, folder: File): DesktopData =
        DesktopData(Files.createTempDirectory("discography-$name").toFile(), catalogDir, name, CopyTranscoder, scope).also { opened += it }

    @Test
    fun seedsTheRealCatalogAndReadsIt() = runBlocking {
        assumeTrue(File(catalogDir, "catalog.json").isFile)
        val expected = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(File(catalogDir, "catalog.json").readText()).records.size
        val data = device("seed", Files.createTempDirectory("sync").toFile())
        assertTrue(data.seeder.ensureSeeded())
        assertEquals(expected, data.collection.observeRecordCount().first())
        val key = data.collection.recordKeys().first()
        val record = data.collection.observeRecord(key).first()
        assertTrue(record != null && record.summary.title.isNotBlank())
        // A second start with the same catalog version doesn't seed again.
        assertEquals(false, data.seeder.ensureSeeded())
    }

    @Test
    fun settingsAreKeptAndSyncedBetweenTwoDevices() = runBlocking {
        assumeTrue(File(catalogDir, "catalog.json").isFile)
        val shared = Files.createTempDirectory("sync").toFile()
        val a = device("a", shared)
        val b = device("b", shared)
        a.seeder.ensureSeeded(); b.seeder.ensureSeeded()
        for (d in listOf(a, b)) {
            d.syncSettings.setFolder(shared.absolutePath)
            d.syncSettings.setEnabled(true)
            d.sync.start(scope)
        }

        val release = a.collection.observeSummaries().first().first().releaseId
        a.wishlist.add(release, addedAt = 5_000)
        a.preferences.setBirthYear(1975)
        a.preferences.setCardCollapsed("stats.trend", true)
        val ra = withTimeout(60_000) { a.sync.syncNow().await() }
        val rb = withTimeout(60_000) { b.sync.syncNow().await() }
        val diag = "a=$ra b=$rb files=${shared.list()?.sorted()} bConfig=${b.syncSettings.current().let { "${it.enabled} ${it.folderUri} ${it.lastResult}" }}"

        assertEquals(diag, listOf(release), b.wishlist.observe().first().map { it.releaseId })
        assertEquals(1975, b.preferences.preferences.first().birthYear)
        // Which cards are folded stays on each device.
        assertTrue(a.preferences.preferences.first().collapsedCards.contains("stats.trend"))
        assertTrue(b.preferences.preferences.first().collapsedCards.isEmpty())
        assertTrue(shared.list().orFail().any { it.startsWith("discography-") && it.endsWith(".json") })
    }

    /** Network + Discogs token: adds a real release the way the "Aggiungi da Discogs" screen does, then checks what lands on disk and in the collection. */
    @Test
    fun addsAReleaseFromDiscogsAndKeepsItAcrossRestarts() = runBlocking {
        requireNetwork()
        assumeTrue(File(catalogDir, "catalog.json").isFile)
        val dir = Files.createTempDirectory("discography-add").toFile()
        val first = DesktopData(dir, catalogDir, "add", CopyTranscoder, scope).also { opened += it }
        assumeTrue("no Discogs token compiled in", first.adder.available)
        first.seeder.ensureSeeded()
        val before = first.collection.observeRecordCount().first()
        val ref = first.adder.parse("https://www.discogs.com/release/39053606-U2-Carnaval-De-Luz").orFail()
        val prepared = first.adder.prepare(ref)
        assertEquals(39053606L, prepared.releaseId)
        val key = first.adder.add(prepared)
        assertEquals(before + 1, first.collection.observeRecordCount().first())
        assertTrue(first.collection.observeRecord(key).first().orFail().summary.title.isNotBlank())
        // The cover was downloaded and "converted" next to the app's files.
        assertTrue(File(dir, "files/added/images/r/39053606").isDirectory || File(dir, "files/added").walkTopDown().any { it.isFile })
        first.close()
        opened.remove(first)

        // A new start (same data folder): the added record survives the reseed because added.db is its source of truth.
        val second = DesktopData(dir, catalogDir, "add", CopyTranscoder, scope).also { opened += it }
        second.seeder.reseed()
        assertEquals(before + 1, second.collection.observeRecordCount().first())
    }

    /** Network: the background lookups (MusicBrainz, Discogs) that follow an add, run by the same code as the Android worker. */
    @Test
    fun addedRecordsGetTheirBackgroundLookups() = runBlocking {
        requireNetwork()
        assumeTrue(File(catalogDir, "catalog.json").isFile)
        val data = device("lookups", Files.createTempDirectory("sync").toFile())
        assumeTrue("no Discogs token compiled in", data.adder.available)
        data.seeder.ensureSeeded()
        val prepared = data.adder.prepare(data.adder.parse("https://www.discogs.com/release/39053084-Joni-Mitchell-Night-Ride-Home").orFail())
        data.adder.add(prepared)
        // The first run usually leaves something for the next one (the platform schedules the retry: WorkManager backoff on Android).
        var attempt = 0
        var outcome = ""
        do { outcome = data.runLookupsForTest(attempt++) } while (outcome == "Retry" && attempt < 4)
        val pending = data.pendingLookupsForTest()
        assertEquals("Done after $attempt attempts, left: $pending", "Done", outcome)
    }

    /** A conflict copy in a real folder (Syncthing made it): the other device's state is merged, the copy archived under a new name. */
    @Test
    fun aConflictCopyInARealFolderIsMergedAndArchived() = runBlocking {
        assumeTrue(File(catalogDir, "catalog.json").isFile)
        val shared = Files.createTempDirectory("sync").toFile()
        val a = device("a", shared)
        val c = device("c", shared)
        a.seeder.ensureSeeded(); c.seeder.ensureSeeded()
        for (d in listOf(a, c)) {
            d.syncSettings.setFolder(shared.absolutePath)
            d.syncSettings.setEnabled(true)
            d.sync.start(scope)
        }
        val release = c.collection.observeSummaries().first().first().releaseId
        c.wishlist.add(release, addedAt = 5_000)
        withTimeout(60_000) { c.sync.syncNow().await() }
        // What the folder holds from c is turned into a conflict copy of its file (and the real file is gone): only the copy knows the entry.
        val cFile = shared.listFiles().orFail().first { it.name.endsWith(".activity.json") && it.readText().contains("wishlist") }
        val copy = File(shared, cFile.name.removeSuffix(".json") + ".sync-conflict-20261020-101010-ABCDEFG.json")
        cFile.copyTo(copy)
        shared.listFiles().orFail().filter { it.name.startsWith("discography-") && ".sync-conflict-" !in it.name && c.syncSettings.let { true } && it.name.contains(cFile.name.substringBefore(".activity")) }.forEach { it.delete() }

        withTimeout(60_000) { a.sync.syncNow().await() }

        assertEquals(listOf(release), a.wishlist.observe().first().map { it.releaseId })
        assertTrue("the copy is no longer a conflict copy", shared.list().orFail().none { ".sync-conflict-" in it })
        assertTrue("it is archived", shared.list().orFail().any { ".resolved-" in it && it.endsWith(".json") })
    }

    private object CopyTranscoder : ImageTranscoder {
        override fun toWebp(source: File, target: File, thumb: File?, thumbWidth: Int) {
            source.copyTo(target, overwrite = true)
            thumb?.let { source.copyTo(it, overwrite = true) }
        }
    }

    /** The reinstall story: an app with data and its own layout, then a fresh install that finds it in the folder and takes its place. */
    @Test
    fun aFreshInstallTakingThePlaceOfADeviceGetsItsIdentityItsDataAndItsLayout() = runBlocking {
        assumeTrue(File(catalogDir, "catalog.json").isFile)
        val shared = Files.createTempDirectory("sync").toFile()
        val old = device("old", shared)
        old.seeder.ensureSeeded()
        old.syncSettings.setFolder(shared.absolutePath)
        old.syncSettings.setDeviceName("Il mio Mac")
        old.syncSettings.setEnabled(true)
        old.syncSettings.setNotifyErrors(true)
        old.sync.start(scope)
        val release = old.collection.observeSummaries().first().first().releaseId
        old.wishlist.add(release, addedAt = 5_000)
        old.preferences.setBirthYear(1975) // shared by all devices
        old.preferences.setCardCollapsed("stats.trend", true) // this device's own
        old.preferences.setCrateHaptics(false) // this device's own
        withTimeout(60_000) { old.sync.syncNow().await() }
        val oldId = old.syncSettings.deviceId()

        // The device is lost: a new install meets a folder with the old device's files.
        val fresh = device("fresh", shared)
        fresh.seeder.ensureSeeded()
        assertTrue(fresh.syncManager.needsPairing())
        val found = fresh.syncManager.otherDevices(shared.absolutePath)
        assertEquals(listOf("Il mio Mac"), found.map { it.name })
        assertTrue(found.single().hasLayout)
        fresh.syncSettings.setFolder(shared.absolutePath)
        fresh.syncManager.adopt(shared.absolutePath, found.single().id)
        fresh.syncSettings.setEnabled(true)
        fresh.sync.start(scope)
        withTimeout(60_000) { fresh.sync.syncNow().await() }

        assertEquals(oldId, fresh.syncSettings.deviceId())
        assertEquals("Il mio Mac", fresh.syncSettings.current().deviceName)
        assertEquals(listOf(release), fresh.wishlist.observe().first().map { it.releaseId })
        val prefs = fresh.preferences.preferences.first()
        assertEquals(1975, prefs.birthYear)
        assertTrue(prefs.collapsedCards.contains("stats.trend"))
        assertFalse(prefs.crateHaptics)
        assertTrue(fresh.syncSettings.current().notifyErrors)
        assertFalse(fresh.syncManager.needsPairing())
    }

    @Test
    fun aNewDeviceCanStartFromAnotherOnesLayoutWithoutItsIdentity() = runBlocking {
        assumeTrue(File(catalogDir, "catalog.json").isFile)
        val shared = Files.createTempDirectory("sync").toFile()
        val first = device("first", shared)
        first.seeder.ensureSeeded()
        first.syncSettings.setFolder(shared.absolutePath)
        first.syncSettings.setDeviceName("Telefono")
        first.syncSettings.setEnabled(true)
        first.syncSettings.setNotifyChanges(true)
        first.sync.start(scope)
        first.preferences.setCardCollapsed("genre", true)
        withTimeout(60_000) { first.sync.syncNow().await() }

        val second = device("second", shared)
        second.seeder.ensureSeeded()
        val other = second.syncManager.otherDevices(shared.absolutePath).single()
        second.syncSettings.setFolder(shared.absolutePath)
        second.syncManager.startNew(shared.absolutePath, copyLayoutOf = other.id)
        // The layout came along, the identity and the sync choices of the other did not.
        assertTrue(second.preferences.preferences.first().collapsedCards.contains("genre"))
        assertFalse(second.syncSettings.current().notifyChanges)
        assertTrue(second.syncSettings.deviceId() != first.syncSettings.deviceId())
        assertFalse(second.syncManager.needsPairing())
    }
}
