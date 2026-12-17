package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.PurchaseDto
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.database.PurchaseEntity

/**
 * What a (re)seed has to do with the purchases of the user database: the catalog only *suggests* a
 * purchase for the copies that have none yet, it never touches a row the user already has.
 *
 * - [rekeyed]: rows whose copy is still in the catalog under another key (the `<id>-N` key of a
 *   duplicate shifts when the catalog is rebuilt); they must be deleted under [oldKeys] and written
 *   again with the new key.
 * - [inserts]: catalog records with a suggested purchase and no row.
 * - [refreshed]: records whose catalog purchase carries a correction ([PurchaseDto.fixedAt]) newer than the last
 *   edit of the row they already have (`updatedAt`, 0 for a suggestion): the row is rewritten with the catalog's
 *   values and `updatedAt = fixedAt`, so it happens once and a later edit of the user wins.
 * - [dropKeys]: rows of a copy that is gone whose key now belongs to another copy: left there they would show
 *   the purchase of the old copy on the new one.
 */
internal class PurchaseSeedPlan(
    val oldKeys: List<String>,
    val rekeyed: List<PurchaseEntity>,
    val inserts: List<RecordDto>,
    val dropKeys: List<String> = emptyList(),
    val refreshed: List<RecordDto> = emptyList(),
)

/**
 * A row belongs to the copy with the same release and "date added"; among copies that share both,
 * the one with the same key goes first. Rows whose copy is gone (removed from the catalog) are left
 * alone, like the listens of removed records, unless another copy took their key.
 *
 * [ownedKeys] are the keys of records added from the app that the catalog now has under the same key (the release was
 * added to Discogs): their rows are the user's own, with the "date added" of the device, which the
 * catalog's copy never has. The row follows the copy (same key, same release) and takes its date; the user's
 * values stay and the catalog's suggestion does not replace them.
 */
internal fun planPurchaseSeed(records: List<RecordDto>, existing: List<PurchaseEntity>, ownedKeys: Set<String> = emptySet()): PurchaseSeedPlan {
    val claimed = HashSet<String>()
    val unmatched = mutableListOf<PurchaseEntity>()
    val rowOf = HashMap<String, PurchaseEntity>()

    fun RecordDto.sameCopyAs(row: PurchaseEntity) = releaseId == row.releaseId && dateAdded == row.dateAdded

    // Same key first, so that a shifted key can never steal the record of another row.
    for (row in existing) {
        val record = records.firstOrNull { it.instanceKey == row.key && it.sameCopyAs(row) && it.instanceKey !in claimed }
        if (record != null) { claimed += record.instanceKey; rowOf[record.instanceKey] = row } else unmatched += row
    }
    val oldKeys = mutableListOf<String>()
    val rekeyed = mutableListOf<PurchaseEntity>()
    for (row in unmatched.filter { it.key in ownedKeys }) {
        val record = records.firstOrNull { it.instanceKey == row.key && it.releaseId == row.releaseId && it.instanceKey !in claimed } ?: continue
        claimed += record.instanceKey
        rowOf[record.instanceKey] = row
        oldKeys += row.key
        rekeyed += row.copy(dateAdded = record.dateAdded)
    }
    for (row in unmatched) {
        if (row.key in oldKeys) continue
        val record = records.firstOrNull { it.sameCopyAs(row) && it.instanceKey !in claimed } ?: continue
        claimed += record.instanceKey
        rowOf[record.instanceKey] = row
        oldKeys += row.key
        rekeyed += row.copy(key = record.instanceKey)
    }
    val inserts = records.filter { it.purchase != null && it.instanceKey !in claimed }
    val recordKeys = records.mapTo(HashSet()) { it.instanceKey }
    val rekeyedFrom = oldKeys.toSet()
    val dropKeys = unmatched.filter { it.key !in rekeyedFrom && it.key in recordKeys }.map { it.key }
    val refreshed = records.filter { record ->
        val fixedAt = record.purchase?.fixedAt ?: 0
        fixedAt > 0 && rowOf[record.instanceKey]?.let { it.updatedAt < fixedAt } == true
    }
    val refreshedKeys = refreshed.mapTo(HashSet()) { it.instanceKey }
    return PurchaseSeedPlan(oldKeys, rekeyed.filter { it.key !in refreshedKeys }, inserts, dropKeys, refreshed)
}
