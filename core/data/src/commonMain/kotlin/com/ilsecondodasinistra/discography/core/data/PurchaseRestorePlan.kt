package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.data.backup.BackupPurchase
import com.ilsecondodasinistra.discography.core.database.CopyIdentity
import com.ilsecondodasinistra.discography.core.database.PurchaseEntity

/**
 * What importing the purchases of a `.discography` file does. A row of the file belongs to the copy with the
 * same release and "date added" (its key, `<id>-N`, may differ on this device); with no such copy it keeps its own key,
 * unless that key belongs to another copy here: the row is then dropped (it would show on the wrong record).
 *
 * - "Sostituisci" ([replace]): every current row goes, the file's rows are written.
 * - "Unisci": a row of the file is written when the copy has none, or when it was edited later than the current one
 *   (on a tie the current one stays). A copy whose key is held by a row of another copy is left alone.
 */
internal class PurchaseRestorePlan(val deleteKeys: List<String>, val upserts: List<BackupPurchase>)

internal fun planPurchaseRestore(
    current: List<PurchaseEntity>,
    incoming: List<BackupPurchase>,
    copies: List<CopyIdentity>,
    replace: Boolean,
    /** Folder sync: the incoming row of a copy replaces the current one whatever their dates (the sync already decided who is newer). */
    overwrite: Boolean = false,
): PurchaseRestorePlan {
    val claimed = HashSet<String>()
    val resolved = arrayOfNulls<BackupPurchase>(incoming.size)

    fun CopyIdentity.sameCopyAs(p: BackupPurchase) = releaseId == p.releaseId && dateAdded == p.dateAdded

    // Same key first, so that a shifted key never takes the copy of another row.
    incoming.forEachIndexed { index, p ->
        val copy = copies.firstOrNull { it.key == p.key && it.sameCopyAs(p) && it.key !in claimed } ?: return@forEachIndexed
        claimed += copy.key
        resolved[index] = p.copy(key = copy.key)
    }
    incoming.forEachIndexed { index, p ->
        if (resolved[index] != null) return@forEachIndexed
        val copy = copies.firstOrNull { it.sameCopyAs(p) && it.key !in claimed }
        if (copy != null) claimed += copy.key
        // No copy for it here: keep it under its own key only when no other copy has that key.
        if (copy == null && copies.any { it.key == p.key }) return@forEachIndexed
        resolved[index] = p.copy(key = copy?.key ?: p.key)
    }
    val rows = resolved.filterNotNull().distinctBy { it.key }
    if (replace) return PurchaseRestorePlan(current.map { it.key }, rows)

    val byKey = current.associateBy { it.key }
    val upserts = rows.filter { p ->
        val existing = byKey[p.key] ?: return@filter true
        existing.releaseId == p.releaseId && existing.dateAdded == p.dateAdded && (overwrite || p.updatedAt > existing.updatedAt)
    }
    return PurchaseRestorePlan(emptyList(), upserts)
}
