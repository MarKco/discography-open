package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.data.backup.BackupPurchase
import com.ilsecondodasinistra.discography.core.database.CopyIdentity
import com.ilsecondodasinistra.discography.core.database.PurchaseEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class PurchaseRestorePlanTest {
    private fun copy(key: String, release: Long, date: String) = CopyIdentity(key, release, date)

    private fun row(key: String, release: Long, date: String, updatedAt: Long = 0, price: Int? = 100) =
        PurchaseEntity(key, release, date, "Purchased", null, null, price, updatedAt = updatedAt)

    private fun incoming(key: String, release: Long, date: String, updatedAt: Long = 0, price: Int? = 999) =
        BackupPurchase(key, release, date, "Purchased", priceCents = price, updatedAt = updatedAt)

    private fun plan(current: List<PurchaseEntity>, file: List<BackupPurchase>, copies: List<CopyIdentity>, replace: Boolean = false) =
        planPurchaseRestore(current, file, copies, replace)

    @Test
    fun aCopyWithoutARowGetsTheOneOfTheFile() {
        val p = plan(emptyList(), listOf(incoming("1", 1, "a")), listOf(copy("1", 1, "a")))
        assertEquals(listOf("1"), p.upserts.map { it.key })
    }

    @Test
    fun theNewerEditWinsAndATieKeepsTheCurrentOne() {
        val copies = listOf(copy("1", 1, "a"), copy("2", 2, "b"), copy("3", 3, "c"))
        val current = listOf(row("1", 1, "a", updatedAt = 100), row("2", 2, "b", updatedAt = 100), row("3", 3, "c", updatedAt = 0))
        val file = listOf(incoming("1", 1, "a", updatedAt = 200), incoming("2", 2, "b", updatedAt = 100), incoming("3", 3, "c", updatedAt = 0))
        assertEquals(listOf("1"), plan(current, file, copies).upserts.map { it.key })
    }

    @Test
    fun anOlderFileNeverOverwritesAnEdit() {
        val current = listOf(row("1", 1, "a", updatedAt = 500))
        val p = plan(current, listOf(incoming("1", 1, "a", updatedAt = 400)), listOf(copy("1", 1, "a")))
        assertEquals(emptyList<String>(), p.upserts.map { it.key })
    }

    @Test
    fun aShiftedKeyIsFoundByReleaseAndDate() {
        // The file says "5-3"; on this device the same copy (added "c") is "5-2".
        val copies = listOf(copy("5", 5, "a"), copy("5-2", 5, "c"))
        val p = plan(emptyList(), listOf(incoming("5-3", 5, "c"), incoming("5", 5, "a")), copies)
        assertEquals(setOf("5-2", "5"), p.upserts.map { it.key }.toSet())
    }

    @Test
    fun aKeyNowHeldByAnotherCopyIsNotOverwrittenOnMerge() {
        // "5-2" used to be copy b in the file; here it is copy c, which already has its own row.
        val copies = listOf(copy("5-2", 5, "c"))
        val current = listOf(row("5-2", 5, "c", updatedAt = 1))
        val p = plan(current, listOf(incoming("5-2", 5, "b", updatedAt = 999)), copies)
        assertEquals(emptyList<String>(), p.upserts.map { it.key })
    }

    @Test
    fun aRowWhoseCopyIsGoneKeepsItsKey() {
        val p = plan(emptyList(), listOf(incoming("9", 9, "z")), listOf(copy("1", 1, "a")))
        assertEquals(listOf("9"), p.upserts.map { it.key })
    }

    @Test
    fun copiesAddedAtTheSameTimeEachGetTheirRow() {
        val copies = listOf(copy("5", 5, "a"), copy("5-2", 5, "a"))
        val p = plan(emptyList(), listOf(incoming("5-2", 5, "a", price = 2), incoming("5", 5, "a", price = 1)), copies)
        assertEquals(mapOf("5" to 1, "5-2" to 2), p.upserts.associate { it.key to it.priceCents })
    }

    @Test
    fun replaceDropsEveryCurrentRowAndWritesTheFile() {
        val current = listOf(row("1", 1, "a", updatedAt = 999), row("2", 2, "b"))
        val p = plan(current, listOf(incoming("1", 1, "a", updatedAt = 1)), listOf(copy("1", 1, "a"), copy("2", 2, "b")), replace = true)
        assertEquals(setOf("1", "2"), p.deleteKeys.toSet())
        assertEquals(listOf("1"), p.upserts.map { it.key })
    }

    @Test
    fun aRowWhoseKeyBelongsToAnotherCopyIsDroppedOnReplace() {
        val copies = listOf(copy("5", 5, "a"), copy("5-2", 5, "d"))
        val p = plan(emptyList(), listOf(incoming("5-2", 5, "b", price = 999)), copies, replace = true)
        assertEquals(emptyList<String>(), p.upserts.map { it.key })
    }

    @Test
    fun aRowWhoseKeyBelongsToAnotherCopyWithoutARowIsDroppedOnMerge() {
        val copies = listOf(copy("5", 5, "a"), copy("5-2", 5, "d"))
        val p = plan(listOf(row("5", 5, "a")), listOf(incoming("5-2", 5, "b", price = 999)), copies)
        assertEquals(emptyList<String>(), p.upserts.map { it.key })
    }
}
