package com.ilsecondodasinistra.discography.importer

import testsupport.orFail
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardsTest {
    private fun ids(range: IntRange, dateAdded: String = "2020") = range.map { it.toLong() to dateAdded }.toSet()

    @Test
    fun aFewNewRecordsAreNormal() {
        assertFalse(recordChangesBlocked(ids(1..930), ids(1..950), allowed = false))
        assertFalse(recordChangesBlocked(ids(1..930), ids(1..930), allowed = false))
        assertFalse(recordChangesBlocked(ids(1..40), ids(1..60), allowed = false))
    }

    @Test
    fun anotherCollectionIsBlocked() {
        assertTrue(recordChangesBlocked(ids(1..930), ids(1000..1400), allowed = false))
        assertTrue(recordChangesBlocked(ids(1..930), ids(1..930, "2021"), allowed = false))
        assertTrue(recordChangesBlocked(ids(1..930), ids(1..300), allowed = false))
    }

    @Test
    fun theSameReleaseWithAnotherDateIsAnotherRecord() {
        assertTrue(recordChangesBlocked(ids(1..392), ids(1..392, "2020-01-01T00:00:00Z"), allowed = false))
    }

    @Test
    fun firstBuildAndPruneAreAllowed() {
        assertFalse(recordChangesBlocked(emptySet(), ids(1..930), allowed = false))
        assertFalse(recordChangesBlocked(ids(1..930), ids(1000..1400), allowed = true))
    }

    @Test
    fun frozenCatalogRefusesTheBuild() {
        val marker = File.createTempFile("frozen", ".txt").apply { writeText("Composed by hand on 2026-10-10.\n") }
        val reason = frozenReason(marker, forced = false).orFail()
        assertTrue(reason.contains("Composed by hand"))
        assertTrue(reason.contains("retext-catalog"))
        assertNull(frozenReason(marker, forced = true))
        marker.delete()
        assertNull(frozenReason(marker, forced = false))
    }
}
