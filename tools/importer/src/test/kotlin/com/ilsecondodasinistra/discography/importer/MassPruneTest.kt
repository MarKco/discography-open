package com.ilsecondodasinistra.discography.importer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MassPruneTest {
    @Test
    fun aFewUnusedImagesAreNormal() {
        assertFalse(massPruneBlocked(unused = 12, onDisk = 7600, allowed = false))
        assertFalse(massPruneBlocked(unused = 25, onDisk = 100, allowed = false))
    }

    @Test
    fun droppingMostOfTheImagesIsBlockedUnlessAllowed() {
        // A fresh clone without tools/cache: every record would lose its images.
        assertTrue(massPruneBlocked(unused = 7600, onDisk = 7600, allowed = false))
        assertTrue(massPruneBlocked(unused = 900, onDisk = 7600, allowed = false))
        assertFalse(massPruneBlocked(unused = 7600, onDisk = 7600, allowed = true))
    }

    @Test
    fun aSmallCatalogIsNotBlockedForAHandfulOfFiles() {
        assertFalse(massPruneBlocked(unused = 20, onDisk = 40, allowed = false))
    }
}
