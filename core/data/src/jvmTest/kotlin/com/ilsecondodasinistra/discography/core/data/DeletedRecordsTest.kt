package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.database.DeletedRecordEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class DeletedRecordsTest {
    private fun record(key: String, releaseId: Long, date: String) = RecordDto(
        instanceKey = key, releaseId = releaseId, title = "T", artistsDisplay = "A", formatDisplay = "LP",
        catalogNumber = "", labelDisplay = "", folder = "Uncategorized", dateAdded = date,
    )

    private fun gone(key: String, releaseId: Long, date: String) = DeletedRecordEntity(key, releaseId, date, 0)

    private fun keys(records: List<RecordDto>, deleted: List<DeletedRecordEntity>) =
        withoutDeleted(records, deleted).map { it.instanceKey }

    @Test
    fun nothingDeletedKeepsEverything() {
        val records = listOf(record("1", 1, "a"), record("2", 2, "b"))
        assertEquals(listOf("1", "2"), keys(records, emptyList()))
    }

    @Test
    fun removesTheRecordWithThatKeyAndDate() {
        val records = listOf(record("1", 1, "a"), record("2", 2, "b"))
        assertEquals(listOf("2"), keys(records, listOf(gone("1", 1, "a"))))
    }

    @Test
    fun aDuplicateWhoseKeyShiftedIsFoundByDate() {
        // Copy "5-3" was removed; after a rebuild it is "5-2" (the other copy left the collection).
        val records = listOf(record("5", 5, "a"), record("5-2", 5, "c"))
        assertEquals(listOf("5"), keys(records, listOf(gone("5-3", 5, "c"))))
    }

    @Test
    fun copiesAddedAtTheSameTimeLoseOnlyOne() {
        val records = listOf(record("5", 5, "a"), record("5-2", 5, "a"))
        assertEquals(listOf("5"), keys(records, listOf(gone("5-2", 5, "a"))))
        assertEquals(emptyList<String>(), keys(records, listOf(gone("5-2", 5, "a"), gone("5", 5, "a"))))
    }

    @Test
    fun aDifferentDateIsADifferentCopy() {
        val records = listOf(record("1", 1, "a"))
        assertEquals(listOf("1"), keys(records, listOf(gone("1", 1, "z"))))
    }

    @Test
    fun aRemovedRecordNoLongerInTheCatalogIsIgnored() {
        val records = listOf(record("1", 1, "a"))
        assertEquals(listOf("1"), keys(records, listOf(gone("9", 9, "a"))))
    }
}
