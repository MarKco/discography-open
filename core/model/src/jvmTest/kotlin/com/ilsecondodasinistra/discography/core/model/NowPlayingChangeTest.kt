package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingChangeTest {
    // Side A: A1 0–100 s, A2 100–200 s; the record is turned over (30 s); side B: B1 230–330 s. Everything in ms from the start.
    private val tracks = listOf(
        SideTrack("A1", "Uno", 0, 100_000),
        SideTrack("A2", "Due", 100_000, 100_000),
        SideTrack("B1", "Tre", 230_000, 100_000),
    )
    private val playing = NowPlaying(1, "k", "T", "A", null, startedAt = 1_000_000, durationMs = 330_000, firstTrackMs = 100_000, side = tracks, recognized = true)
    private fun at(secondsIn: Long) = 1_000_000 + secondsIn * 1_000

    @Test
    fun trackAtIsNullWhileTheRecordIsBeingTurnedOverAndAfterTheEnd() {
        assertEquals("Uno", playing.trackAt(at(10))?.title)
        assertEquals("Due", playing.trackAt(at(199))?.title)
        assertNull(playing.trackAt(at(210)))
        assertEquals("Tre", playing.trackAt(at(231))?.title)
        assertNull(playing.trackAt(at(331)))
    }

    @Test
    fun theChangeKnowsHowLongIsLeft() {
        assertNull(playing.changeAt(at(150)))
        val change = playing.changeAt(at(210)).orFail()
        assertFalse(change.disc)
        assertEquals("Tre", change.next.title)
        assertEquals(20_000, change.remainingMs)
        assertNull(playing.changeAt(at(230)))
    }

    @Test
    fun aChangeToAnotherDiscIsToldApart() {
        val twoDiscs = listOf(SideTrack("B2", "x", 0, 100_000), SideTrack("C1", "y", 160_000, 100_000))
        val p = playing.copy(side = twoDiscs, durationMs = 260_000)
        assertTrue(p.changeAt(at(120)).orFail().disc)
        assertEquals(40_000, p.changeAt(at(120)).orFail().remainingMs)
    }

    @Test
    fun theListenedTimeLeavesOutThePause() {
        assertEquals(50_000, playing.activeAt(at(50)))
        assertEquals(200_000, playing.activeAt(at(215)))
        assertEquals(230_000, playing.activeAt(at(260)))
        assertEquals(300_000, playing.activeDurationMs)
        assertEquals(300_000, playing.activeAt(at(999)))
    }

    @Test
    fun withoutSidesNothingChanges() {
        val manual = playing.copy(side = emptyList(), recognized = false)
        assertEquals(215_000, manual.activeAt(at(215)))
        assertEquals(330_000, manual.activeDurationMs)
        assertNull(manual.changeAt(at(215)))
    }

    @Test
    fun putOnByHandTheSidesAreKnownButNoTrackIsSaidToBePlaying() {
        val manual = playing.copy(recognized = false)
        assertNull(manual.trackAt(at(10)))
        assertEquals("Tre", manual.changeAt(at(210)).orFail().next.title)
    }

    @Test
    fun theNextChangeIsTheOneThatHasNotBegun() {
        assertEquals(at(200), playing.nextChangeStart(at(0)))
        assertNull(playing.nextChangeStart(at(200)))
        assertNull(playing.recentChangeIndex(at(199), 120_000))
        assertEquals(2, playing.recentChangeIndex(at(200), 120_000))
        assertEquals(2, playing.recentChangeIndex(at(300), 120_000))
        assertNull(playing.recentChangeIndex(at(321), 120_000))
    }

    @Test
    fun aSideStartedEarlyOrLateMovesWhatFollows() {
        val early = playing.sideStartedAt(2, at(210)).orFail()
        assertEquals(210_000, early.side[2].startMs)
        assertEquals(310_000, early.durationMs)
        // Whoever was in another room got there when side B was thought to be half way.
        val late = playing.sideStartedAt(2, at(280)).orFail()
        assertEquals("Tre", late.trackAt(at(280))?.title)
        assertEquals(380_000, late.durationMs)
        assertEquals(200_000, late.activeAt(at(280)))
        assertNull(playing.sideStartedAt(2, at(150)))
        assertNull(playing.sideStartedAt(2, at(330)))
        assertNull(playing.sideStartedAt(1, at(210)))
        assertNull(playing.sideStartedAt(-1, at(210)))
    }

    @Test
    fun discsAreWorkedOutFromThePositions() {
        assertEquals(0, positionDisc("A1"))
        assertEquals(0, positionDisc("B3"))
        assertEquals(1, positionDisc("C1"))
        assertEquals(1, positionDisc("D2"))
        assertEquals(2, positionDisc("2-3"))
        assertEquals(0, positionDisc("7"))
        assertEquals(0, positionDisc("LP-A1"))
    }
}
