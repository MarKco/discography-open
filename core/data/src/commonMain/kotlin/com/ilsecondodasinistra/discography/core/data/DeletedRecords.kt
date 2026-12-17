package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.database.DeletedRecordEntity

/**
 * The catalog [records] minus the ones the user removed. A removal is matched by release and "date
 * added" (the key of a duplicate, `<id>-N`, can shift when the catalog is rebuilt); among copies that
 * share both, the one with the same key goes first.
 */
internal fun withoutDeleted(records: List<RecordDto>, deleted: List<DeletedRecordEntity>): List<RecordDto> {
    if (deleted.isEmpty()) return records
    val hidden = HashSet<String>()
    for (d in deleted) {
        val same = records.filter { it.releaseId == d.releaseId && it.dateAdded == d.dateAdded && it.instanceKey !in hidden }
        val match = same.firstOrNull { it.instanceKey == d.key } ?: same.firstOrNull()
        if (match != null) hidden += match.instanceKey
    }
    return records.filter { it.instanceKey !in hidden }
}

/** A removed catalog record, as listed in Settings ([title] and [artist] are blank for old removals). */
data class DeletedRecord(
    val key: String,
    val releaseId: Long,
    val title: String,
    val artist: String,
    val coverThumbPath: String?,
)
