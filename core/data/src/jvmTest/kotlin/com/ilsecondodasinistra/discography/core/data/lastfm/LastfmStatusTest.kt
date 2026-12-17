package com.ilsecondodasinistra.discography.core.data.lastfm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LastfmStatusTest {
    private val downloaded = LastfmStatus(plays = 1_000, complete = true, user = "someuser1990")

    @Test
    fun aUserWithNoHistoryHereNeedsTheFirstDownload() {
        assertTrue(LastfmStatus().needsDownload("someuser1990"))
        // A download that stopped half way: the history is not complete.
        assertTrue(LastfmStatus(plays = 500, complete = false, user = "someuser1990").needsDownload("someuser1990"))
    }

    @Test
    fun aDownloadedHistoryOfTheSameUserDoesNot() {
        assertFalse(downloaded.needsDownload("someuser1990"))
        assertFalse(downloaded.needsDownload("SomeUser1990"))
    }

    @Test
    fun anotherUserSetByTheSyncNeedsItsOwnDownload() {
        assertTrue(downloaded.needsDownload("someoneelse"))
    }

    @Test
    fun nothingIsAskedWithoutAUserOrWhileDownloading() {
        assertFalse(LastfmStatus().needsDownload(""))
        assertFalse(LastfmStatus(phase = LastfmPhase.Downloading).needsDownload("someuser1990"))
    }

    @Test
    fun aQuietUpdateOfAnAlreadyDownloadedHistoryIsNotTheFirstDownload() {
        // The card at the top of Ascolti only follows the first download: this status (running, complete, same user) must not count as one.
        val quiet = downloaded.copy(phase = LastfmPhase.Downloading)
        assertTrue(quiet.hasHistoryOf("SomeUser1990"))
        assertFalse(LastfmStatus(phase = LastfmPhase.Downloading, user = "someuser1990").hasHistoryOf("someuser1990"))
    }
}
