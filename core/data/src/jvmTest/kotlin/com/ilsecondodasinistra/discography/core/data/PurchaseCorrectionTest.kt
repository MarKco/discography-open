package com.ilsecondodasinistra.discography.core.data

import testsupport.orFail
import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.PurchaseEdit
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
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
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * The upgrade story of a corrected purchase (`PurchaseDto.fixedAt`) on the real catalog: a device that holds the old suggestions gets the
 * corrected values once, an edit of the user stays, and the folder sync never carries a stale correction over a newer edit.
 */
class PurchaseCorrectionTest {
    private val catalogDir = File("src/main/assets/catalog")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    /** Each device has its own scope: a DataStore lives as long as the scope that opened it, and a restart opens the same files again. */
    private val opened = mutableListOf<Pair<DesktopData, Job>>()
    private val json = Json { ignoreUnknownKeys = true }

    @After
    fun tearDown() = runBlocking {
        scope.coroutineContext[Job].orFail().cancelAndJoin()
        opened.toList().forEach { (data, job) -> job.cancelAndJoin(); data.close() }
    }

    private val scopeOf = HashMap<DesktopData, CoroutineScope>()

    private fun open(dir: File, catalog: File, name: String): DesktopData {
        val own = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        return DesktopData(dir, catalog, name, NoImages, own).also { opened += it to own.coroutineContext[Job].orFail(); scopeOf[it] = own }
    }

    private suspend fun close(data: DesktopData) {
        val entry = opened.first { it.first === data }
        entry.second.cancelAndJoin()
        data.close()
        opened -= entry
    }

    private object NoImages : ImageTranscoder {
        override fun toWebp(source: File, target: File, thumb: File?, thumbWidth: Int) = Unit
    }

    private val real: CatalogBundle by lazy { json.decodeFromString(File(catalogDir, "catalog.json").readText()) }

    /** The catalog as it was before the correction: the three copies get another price and no `fixedAt`. */
    private fun oldCatalog(vararg keys: String): File {
        val dir = Files.createTempDirectory("old-catalog").toFile()
        val old = real.copy(
            generatedAt = "2000-01-01T00:00:00Z",
            records = real.records.map { r ->
                if (r.instanceKey in keys) r.copy(purchase = r.purchase.orFail().copy(priceCents = 777, fixedAt = 0)) else r
            },
        )
        File(dir, "catalog.json").writeText(Json { encodeDefaults = false }.encodeToString(CatalogBundle.serializer(), old))
        File(dir, "version.txt").writeText(old.generatedAt)
        return dir
    }

    private suspend fun DesktopData.purchase(key: String) = purchases.observe(key).first()
    private suspend fun DesktopData.stamp(key: String) = purchases.backup().second.first { it.key == key }.updatedAt
    private suspend fun DesktopData.edit(key: String, cents: Int) {
        val r = collection.observeSummaries().first().first { it.key == key }
        purchases.save(r, PurchaseEdit(PurchaseKind.Purchased, "Fiera", PartialDate.parse("2020"), cents))
    }

    private val fixed get() = real.records.filter { (it.purchase?.fixedAt ?: 0) > 0 }
    private fun assumeAfterTheCorrection() = assumeTrue("the clock is before the correction", System.currentTimeMillis() > fixed.first().purchase.orFail().fixedAt)

    @Test
    fun anUpdatedAppGetsTheCorrectionOnceAndKeepsWhatTheUserEdited() = runBlocking {
        assumeTrue(File(catalogDir, "catalog.json").isFile && fixed.size >= 3)
        assumeAfterTheCorrection()
        val (x, y, w) = fixed.take(3).map { it.instanceKey }
        val z = real.records.first { it.purchase != null && (it.purchase.orFail().fixedAt) == 0L }.instanceKey
        val oldDir = oldCatalog(x, y, w, z)
        val dir = Files.createTempDirectory("device").toFile()

        val before = open(dir, oldDir, "phone")
        before.seeder.ensureSeeded()
        assertEquals(777, before.purchase(x).orFail().priceCents)
        assertEquals(0L, before.stamp(x))
        before.edit(y, 4242) // the user changed this copy after the correction was made
        close(before)

        val after = open(dir, catalogDir, "phone")
        assertTrue(after.seeder.ensureSeeded())
        val want = real.records.first { it.instanceKey == x }.purchase.orFail()
        val got = after.purchase(x).orFail()
        assertEquals(want.priceCents, got.priceCents)
        assertEquals(want.date, got.date?.toString())
        assertEquals(want.shop, got.shop?.name)
        assertEquals(want.fixedAt, after.stamp(x))
        assertEquals("the user's newer edit wins", 4242, after.purchase(y).orFail().priceCents)
        assertEquals("a suggestion without a correction is never rewritten", 777, after.purchase(z).orFail().priceCents)

        // Once: an edit after the correction survives the next reseed.
        after.edit(x, 55)
        after.seeder.reseed()
        assertEquals(55, after.purchase(x).orFail().priceCents)
    }

    @Test
    fun aCorrectionNeverOverridesANewerEditOfAnotherDeviceInTheSync() = runBlocking {
        assumeTrue(File(catalogDir, "catalog.json").isFile && fixed.isNotEmpty())
        assumeAfterTheCorrection()
        val x = fixed.first().instanceKey
        val oldDir = oldCatalog(x)
        val shared = Files.createTempDirectory("sync").toFile()
        val dirA = Files.createTempDirectory("device-a").toFile()
        val dirB = Files.createTempDirectory("device-b").toFile()

        var a = open(dirA, oldDir, "a")
        val b = open(dirB, oldDir, "b")
        a.seeder.ensureSeeded(); b.seeder.ensureSeeded()
        for (d in listOf(a, b)) {
            d.syncSettings.setFolder(shared.absolutePath); d.syncSettings.setEnabled(true); d.sync.start(scopeOf.getValue(d))
        }
        withTimeout(60_000) { a.sync.syncNow().await() }
        withTimeout(60_000) { b.sync.syncNow().await() }

        // B (still on the old catalog) edits the copy and syncs; A has not heard of it yet.
        b.edit(x, 4242)
        withTimeout(60_000) { b.sync.syncNow().await() }

        // A updates the app: the correction is written locally, then it syncs.
        close(a)
        a = open(dirA, catalogDir, "a")
        a.seeder.ensureSeeded()
        a.sync.start(scopeOf.getValue(a))
        withTimeout(60_000) { a.sync.syncNow().await() }
        withTimeout(60_000) { b.sync.syncNow().await() }
        withTimeout(60_000) { a.sync.syncNow().await() }

        assertEquals("B keeps its edit", 4242, b.purchase(x).orFail().priceCents)
        assertEquals("A takes B's newer edit instead of its own correction", 4242, a.purchase(x).orFail().priceCents)
    }
}
