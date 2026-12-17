package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.PurchaseDto
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.database.PurchaseEntity
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import org.junit.Assert.assertEquals
import org.junit.Test

class PurchaseSeedPlanTest {
    private val suggestion = PurchaseDto(PurchaseKind.Purchased, shop = "Amazon", date = "2016", priceCents = 1000)

    private fun record(key: String, releaseId: Long, date: String, purchase: PurchaseDto? = suggestion) = RecordDto(
        instanceKey = key, releaseId = releaseId, title = "T", artistsDisplay = "A", formatDisplay = "LP",
        catalogNumber = "", labelDisplay = "", folder = "Uncategorized", dateAdded = date, purchase = purchase,
    )

    private fun row(key: String, releaseId: Long, date: String, priceCents: Int? = 500) =
        PurchaseEntity(key, releaseId, date, kind = "Purchased", shopId = null, date = null, priceCents = priceCents)

    private fun plan(records: List<RecordDto>, rows: List<PurchaseEntity>, owned: Set<String> = emptySet()) = planPurchaseSeed(records, rows, owned)

    @Test
    fun theFirstSeedSuggestsEveryRecordWithAPurchase() {
        val p = plan(listOf(record("1", 1, "a"), record("2", 2, "b", purchase = null)), emptyList())
        assertEquals(listOf("1"), p.inserts.map { it.instanceKey })
        assertEquals(emptyList<String>(), p.oldKeys)
    }

    @Test
    fun aCopyWithARowIsNeverOverwritten() {
        val p = plan(listOf(record("1", 1, "a")), listOf(row("1", 1, "a")))
        assertEquals(emptyList<String>(), p.inserts.map { it.instanceKey })
        assertEquals(emptyList<String>(), p.oldKeys)
    }

    @Test
    fun aRowTheUserClearedStaysCleared() {
        // The row exists (empty purchase): the catalog suggestion must not come back.
        val cleared = row("1", 1, "a", priceCents = null)
        assertEquals(emptyList<String>(), plan(listOf(record("1", 1, "a")), listOf(cleared)).inserts.map { it.instanceKey })
    }

    @Test
    fun aShiftedKeyKeepsTheRowOfTheSameCopy() {
        // Copy "5-3" (added "c") is "5-2" after a rebuild: its row follows it, nothing is suggested again.
        val p = plan(listOf(record("5", 5, "a"), record("5-2", 5, "c")), listOf(row("5", 5, "a"), row("5-3", 5, "c")))
        assertEquals(listOf("5-3"), p.oldKeys)
        assertEquals(listOf("5-2"), p.rekeyed.map { it.key })
        assertEquals(emptyList<String>(), p.inserts.map { it.instanceKey })
    }

    @Test
    fun theRowOfARecordTheCatalogTookOverIsKeptAndFollowsItsDate() {
        // The user added release 7 in the app ("device" date) with a purchase; the catalog now has "7" with the CSV's date.
        val mine = row("7", 7, "device", priceCents = 1234)
        val p = plan(listOf(record("7", 7, "csv")), listOf(mine), owned = setOf("7"))
        assertEquals(listOf("7"), p.oldKeys)
        assertEquals(listOf("csv"), p.rekeyed.map { it.dateAdded })
        assertEquals(listOf(1234), p.rekeyed.map { it.priceCents })
        assertEquals(emptyList<String>(), p.inserts.map { it.instanceKey })
        assertEquals(emptyList<String>(), p.dropKeys)
    }

    @Test
    fun anOwnedKeyOfAnotherReleaseIsStillDropped() {
        // Same key but another release: not the same copy, the old row would show on the wrong record.
        val p = plan(listOf(record("7", 8, "csv")), listOf(row("7", 7, "device")), owned = setOf("7"))
        assertEquals(emptyList<String>(), p.oldKeys)
        assertEquals(listOf("7"), p.dropKeys)
    }

    @Test
    fun aKeyNowHeldByAnotherCopyDoesNotStealItsRow() {
        // "5-2" used to be copy "b"; now it is copy "c" (b left the collection). The row of "b" is an orphan.
        val p = plan(listOf(record("5", 5, "a"), record("5-2", 5, "c")), listOf(row("5", 5, "a"), row("5-2", 5, "b")))
        assertEquals(emptyList<String>(), p.oldKeys)
        assertEquals(listOf("5-2"), p.inserts.map { it.instanceKey })
    }

    @Test
    fun copiesAddedAtTheSameTimeEachKeepTheirRow() {
        val p = plan(listOf(record("5", 5, "a"), record("5-2", 5, "a")), listOf(row("5", 5, "a"), row("5-2", 5, "a")))
        assertEquals(emptyList<String>(), p.oldKeys)
        assertEquals(emptyList<String>(), p.inserts.map { it.instanceKey })
    }

    @Test
    fun aRowOfARemovedRecordIsLeftAlone() {
        val p = plan(listOf(record("1", 1, "a")), listOf(row("1", 1, "a"), row("9", 9, "z")))
        assertEquals(emptyList<String>(), p.oldKeys)
        assertEquals(emptyList<String>(), p.inserts.map { it.instanceKey })
    }

    @Test
    fun aGoneCopyWhoseKeyAnotherCopyTookIsDropped() {
        // "5-3" belonged to a copy added "c" that left; now "5-3" is a copy added "d" without any suggestion.
        val p = plan(listOf(record("5", 5, "a"), record("5-3", 5, "d", purchase = null)), listOf(row("5", 5, "a"), row("5-3", 5, "c")))
        assertEquals(listOf("5-3"), p.dropKeys)
    }

    @Test
    fun aGoneCopyWhoseKeyIsFreeKeepsItsRow() {
        val p = plan(listOf(record("1", 1, "a")), listOf(row("1", 1, "a"), row("9", 9, "z")))
        assertEquals(emptyList<String>(), p.dropKeys)
    }

    @Test
    fun aRekeyedRowIsNotDropped() {
        val p = plan(listOf(record("5", 5, "a"), record("5-2", 5, "c")), listOf(row("5", 5, "a"), row("5-3", 5, "c")))
        assertEquals(emptyList<String>(), p.dropKeys)
        assertEquals(listOf("5-3"), p.oldKeys)
    }

    private val fixed = PurchaseDto(PurchaseKind.Purchased, shop = "Discogs", date = "2011-05-27", priceCents = 198, fixedAt = 1_000)

    private fun rowEdited(key: String, releaseId: Long, date: String, updatedAt: Long) =
        row(key, releaseId, date).copy(updatedAt = updatedAt)

    @Test
    fun aCorrectionRewritesARowTheUserNeverEditedSince() {
        val p = plan(listOf(record("1", 1, "a", purchase = fixed)), listOf(rowEdited("1", 1, "a", updatedAt = 0)))
        assertEquals(listOf("1"), p.refreshed.map { it.instanceKey })
        assertEquals(emptyList<String>(), p.inserts.map { it.instanceKey })
    }

    @Test
    fun aCorrectionIsAppliedOnlyOnce() {
        // After the rewrite the row carries updatedAt = fixedAt: the next reseed leaves it alone.
        val p = plan(listOf(record("1", 1, "a", purchase = fixed)), listOf(rowEdited("1", 1, "a", updatedAt = 1_000)))
        assertEquals(emptyList<String>(), p.refreshed.map { it.instanceKey })
    }

    @Test
    fun anEditMadeAfterTheCorrectionWins() {
        val p = plan(listOf(record("1", 1, "a", purchase = fixed)), listOf(rowEdited("1", 1, "a", updatedAt = 5_000)))
        assertEquals(emptyList<String>(), p.refreshed.map { it.instanceKey })
    }

    @Test
    fun anEditMadeBeforeTheCorrectionIsReplaced() {
        val p = plan(listOf(record("1", 1, "a", purchase = fixed)), listOf(rowEdited("1", 1, "a", updatedAt = 999)))
        assertEquals(listOf("1"), p.refreshed.map { it.instanceKey })
    }

    @Test
    fun aRecordWithoutACorrectionIsNeverRefreshed() {
        val p = plan(listOf(record("1", 1, "a")), listOf(rowEdited("1", 1, "a", updatedAt = 0)))
        assertEquals(emptyList<String>(), p.refreshed.map { it.instanceKey })
    }

    @Test
    fun aCorrectedCopyWhoseKeyShiftedIsWrittenOnceUnderTheNewKey() {
        val p = plan(
            listOf(record("5", 5, "a"), record("5-2", 5, "c", purchase = fixed)),
            listOf(row("5", 5, "a"), rowEdited("5-3", 5, "c", updatedAt = 0)),
        )
        assertEquals(listOf("5-3"), p.oldKeys)
        assertEquals(emptyList<String>(), p.rekeyed.map { it.key })
        assertEquals(listOf("5-2"), p.refreshed.map { it.instanceKey })
    }
}
