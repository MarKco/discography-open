package com.ilsecondodasinistra.discography.core.data.listening

import com.ilsecondodasinistra.discography.core.model.DISC_CHANGE_MS
import com.ilsecondodasinistra.discography.core.model.SIDE_CHANGE_MS
import com.ilsecondodasinistra.discography.core.data.recognition.SongRecognizer
import com.ilsecondodasinistra.discography.core.model.Format
import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.Record
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.Track
import com.ilsecondodasinistra.discography.core.model.TrackType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecordPositionTest {
    private fun track(position: String, title: String, duration: String?) = Track(position, TrackType.Track, title, duration, emptyList(), emptyList())

    private fun record(vararg tracks: Track) = Record(
        summary = RecordSummary(
            key = "k", releaseId = 1, title = "T", artist = "A", year = 1991, originalYear = null, label = "", catalogNumber = "",
            formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(),
            styles = emptyList(), dateAdded = "2020-01-01", cover = null, searchText = "",
        ),
        masterId = null, artists = emptyList(), released = null, country = null, labels = emptyList(),
        formats = listOf(Format("Vinyl", 1, listOf("LP"), null)), tracklist = tracks.toList(), credits = emptyList(), companies = emptyList(),
        identifiers = emptyList(), images = emptyList(), releaseNotes = null, community = null, mediaCondition = null, sleeveCondition = null, collectionNotes = null,
    )

    private val a1 = track("A1", "Uno", "4:00")
    private val a2 = track("A2", "Due", "5:00")
    private val b1 = track("B1", "Tre", "6:00")
    private val b2 = track("B2", "Quattro", "4:00")
    private val lp = record(a1, a2, b1, b2) // 19 minutes

    private val minute = 60_000L

    @Test
    fun theFirstTrackOfASideStartsAtZeroPlusTheTimeIntoTheSong() {
        assertEquals(30_000L, RecordPosition.elapsedMs(lp, a1, 30_000))
        assertEquals(30_000L, RecordPosition.elapsedMs(lp, b1, 30_000)) // side B: the platter has only side B on it
    }

    @Test
    fun theTracksBeforeItOnTheSameSideCount() {
        assertEquals(4 * minute + 90_000, RecordPosition.elapsedMs(lp, a2, 90_000))
        assertEquals(6 * minute + 10_000, RecordPosition.elapsedMs(lp, b2, 10_000))
    }

    @Test
    fun theTimeIntoTheSongNeverExceedsTheTrack() {
        assertEquals(4 * minute, RecordPosition.elapsedMs(lp, a1, 10 * minute))
    }

    @Test
    fun aMissingTimeCountsAsTheAverageOfTheKnownOnes() {
        val r = record(track("A1", "Uno", null), track("A2", "Due", "4:00"), track("A3", "Tre", "6:00"))
        assertEquals(5 * minute + 20_000, RecordPosition.elapsedMs(r, r.tracklist[1], 20_000))
    }

    @Test
    fun unknownPositionInTheSongIsTheStartOfTheTrack() {
        assertEquals(4 * minute, RecordPosition.elapsedMs(lp, a2, null))
    }

    @Test
    fun neverWithinTheLastMinuteOfTheRecord() {
        val r = record(track("A1", "Uno", "3:00"), track("A2", "Due", "2:00"))
        assertEquals(4 * minute, RecordPosition.elapsedMs(r, r.tracklist[1], 119_000)) // 5:00 total − 1:00
    }

    @Test
    fun theTrackIsFoundByTitleAmongTheRecordsOwnTracks() {
        assertEquals("B2", RecordPosition.trackOf(lp, "Quattro (Live)")?.position)
        assertNull(RecordPosition.trackOf(lp, "Cinque"))
    }

    @Test
    fun sidesOfTheUsualPositions() {
        assertEquals("A", RecordPosition.sideOf("A1"))
        assertEquals("B", RecordPosition.sideOf("b2"))
        assertEquals("A", RecordPosition.sideOf("LP-A1"))
        assertEquals("2", RecordPosition.sideOf("2-3"))
        assertEquals("", RecordPosition.sideOf("3"))
    }

    @Test
    fun theSongPositionNowIsTheOffsetPlusWhatWasRecordedAndTheTimeSpentAsking() {
        // 10 s recorded, the window is all of it: the offset is where the recording starts.
        assertEquals(120_000 + 10_000 + 1_500L, SongRecognizer.songPositionMs(120.0, 10, 1_500))
        // 15 s recorded: the signature covers the middle 12 s, which start 1.5 s in.
        assertEquals(((100.0 + 15 - 1.5) * 1000).toLong() + 1_000, SongRecognizer.songPositionMs(100.0, 15, 1_000))
        assertNull(SongRecognizer.songPositionMs(null, 10, 0))
    }

    @Test
    fun onlyALaterSideIsAskedAbout() {
        assertEquals(false, RecordPosition.isLaterSide(lp, a2))
        assertEquals(true, RecordPosition.isLaterSide(lp, b1))
        // No sides at all (numbered tracks): the whole record is assumed.
        val cd = record(track("1", "Uno", "3:00"), track("2", "Due", "3:00"))
        assertEquals(false, RecordPosition.isLaterSide(cd, cd.tracklist[1]))
        assertEquals("B", RecordPosition.sideLabel(b1))
    }

    @Test
    fun theWholeRecordGoesOnWithTheRecognisedSideFirst() {
        val s = RecordPosition.sideSession(lp, b2, 10_000, wholeRecord = true)
        // Turning the record over takes half a minute: the session is that much longer, and A1 starts after side B and the pause.
        assertEquals(19 * minute + SIDE_CHANGE_MS, s.durationMs)
        assertEquals(6 * minute + 10_000, s.elapsedMs)
        assertEquals(listOf("B1", "B2", "A1", "A2"), s.tracks.map { it.position })
        assertEquals(10 * minute + SIDE_CHANGE_MS, s.tracks[2].startMs)
        assertEquals(19 * minute, s.tracks.sumOf { it.durationMs })
    }

    @Test
    fun changingDiscTakesLongerThanTurningTheRecordOver() {
        val box = lp.copy(tracklist = listOf("A1", "B1", "C1", "D1").map { track(it, it, "5:00") })
        val s = RecordPosition.sideSession(box, box.tracklist[0], 0)
        // A→B: turn over; B→C: another disc; C→D: turn over.
        assertEquals(listOf(0L, 5 * minute + SIDE_CHANGE_MS, 10 * minute + SIDE_CHANGE_MS + DISC_CHANGE_MS, 15 * minute + 2 * SIDE_CHANGE_MS + DISC_CHANGE_MS), s.tracks.map { it.startMs })
    }

    @Test
    fun aRecordPutOnByHandHasSidesOnlyWhenEveryTrackHasATime() {
        val s = RecordPosition.wholeSession(lp)
        assertEquals(listOf("A1", "A2", "B1", "B2"), s?.tracks?.map { it.position })
        assertEquals(9 * minute + SIDE_CHANGE_MS, s?.tracks?.get(2)?.startMs)
        assertEquals(0L, s?.elapsedMs)
        assertNull(RecordPosition.wholeSession(record(a1, track("B1", "Tre", null))))
        // Nothing to turn over.
        assertNull(RecordPosition.wholeSession(record(a1, a2)))
        assertNull(RecordPosition.wholeSession(record(track("1", "Uno", "3:00"), track("2", "Due", "3:00"))))
        assertNull(RecordPosition.wholeSession(record()))
    }

    @Test
    fun onlyTheRecognisedSideIsASessionWhenAsked() {
        val s = RecordPosition.sideSession(lp, b2, 10_000, wholeRecord = false)
        assertEquals(10 * minute, s.durationMs)
        assertEquals(6 * minute + 10_000, s.elapsedMs)
        assertEquals(listOf("B1", "B2"), s.tracks.map { it.position })
        assertEquals(6 * minute, s.firstTrackMs)
    }
}
