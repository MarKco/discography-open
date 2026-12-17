package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.data.backup.BackupAdded
import org.junit.Assert.assertEquals
import org.junit.Test

class AddedRecordsRestoreTest {
    private fun item(key: String, releaseId: Long, date: String) = BackupAdded(
        record = RecordDto(
            instanceKey = key, releaseId = releaseId, title = "T", artistsDisplay = "A", formatDisplay = "LP",
            catalogNumber = "", labelDisplay = "", folder = "Uncategorized", dateAdded = date,
        ),
        addedAt = 0,
    )

    private fun plan(
        items: List<BackupAdded>,
        catalogKeys: Set<String> = emptySet(),
        taken: Set<String> = catalogKeys,
        known: Set<Pair<Long, String>> = emptySet(),
    ) = AddedRecordsRepository.planRestore(items, catalogKeys, taken, known).map { it.first.record.instanceKey to it.second }

    @Test
    fun freeKeysAreKept() {
        assertEquals(listOf("10" to "10", "11" to "11"), plan(listOf(item("10", 10, "a"), item("11", 11, "b"))))
    }

    @Test
    fun theCatalogOwnsItsKeys() {
        assertEquals(emptyList<Pair<String, String>>(), plan(listOf(item("10", 10, "a")), catalogKeys = setOf("10")))
    }

    @Test
    fun anotherCopyOfACatalogReleaseIsKept() {
        assertEquals(listOf("10-2" to "10-2"), plan(listOf(item("10-2", 10, "a")), catalogKeys = setOf("10")))
    }

    @Test
    fun alreadyAddedIsSkipped() {
        assertEquals(emptyList<Pair<String, String>>(), plan(listOf(item("10", 10, "a")), taken = setOf("10"), known = setOf(10L to "a")))
    }

    @Test
    fun aTakenKeyMovesToTheNextCopy() {
        // Same release, another date: this device already has copy "10" (different one).
        assertEquals(listOf("10" to "10-2"), plan(listOf(item("10", 10, "b")), taken = setOf("10"), known = setOf(10L to "a")))
    }

    @Test
    fun theSameFileTwiceDoesNotDuplicate() {
        assertEquals(listOf("10" to "10"), plan(listOf(item("10", 10, "a"), item("10", 10, "a"))))
    }
}
