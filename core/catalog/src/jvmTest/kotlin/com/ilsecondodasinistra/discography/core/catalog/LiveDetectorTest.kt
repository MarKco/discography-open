package com.ilsecondodasinistra.discography.core.catalog

import com.ilsecondodasinistra.discography.core.model.LiveState
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveDetectorTest {
    @Test
    fun musicBrainzSecondaryTypesDecide() {
        assertEquals(LiveState.Live, LiveDetector.fromMusicBrainz(listOf("Live")))
        assertEquals(LiveState.Live, LiveDetector.fromMusicBrainz(listOf("Compilation", "Live")))
        assertEquals(LiveState.None, LiveDetector.fromMusicBrainz(listOf("Compilation")))
        assertEquals(LiveState.None, LiveDetector.fromMusicBrainz(emptyList()))
    }

    @Test
    fun theTitleSaysLive() {
        for (title in listOf("Live At Leeds", "MTV Unplugged", "Dal Vivo - Miei Compagni Di Viaggio", "In Concerto - Arrangiamenti PFM", "Pressure Points - Camel Live In Concert", "Alchemy - Dire Straits Live")) {
            assertEquals(title, LiveState.Live, LiveDetector.fromHeuristic(title))
        }
    }

    @Test
    fun aStudioTitleIsNotLive() {
        assertEquals(LiveState.None, LiveDetector.fromHeuristic("Concerto Grosso Per I New Trolls"))
        assertEquals(LiveState.None, LiveDetector.fromHeuristic("Alive And Kicking Livestock"))
        assertEquals(LiveState.None, LiveDetector.fromHeuristic("Delivered"))
    }

    @Test
    fun theTitleMissesALiveRecordButTheTracksOrTheNotesGiveItAway() {
        val tracks = listOf("Intro (Live)", "Song One (Live)", "Song Two (Live)", "Song Three")
        assertEquals(LiveState.Live, LiveDetector.fromHeuristic("Livestock", trackTitles = tracks))
        assertEquals(LiveState.Live, LiveDetector.fromHeuristic("Fillmore", releaseNotes = "Recorded live at the Fillmore East."))
    }

    @Test
    fun aFewLiveTracksDoNotMakeALiveRecord() {
        val tracks = List(12) { "Song $it" } + "Bonus (Live)" + "Other (Live)" + "Third (Live)"
        assertEquals(LiveState.None, LiveDetector.fromHeuristic("Greatest Hits", trackTitles = tracks))
        assertEquals(LiveState.None, LiveDetector.fromHeuristic("Greatest Hits", releaseNotes = "Includes a live recording of one track."))
    }

    @Test
    fun anOverrideWinsThenMusicBrainzThenTheWords() {
        assertEquals(LiveState.Partial, LiveDetector.resolve(LiveState.Partial, listOf("Live"), LiveState.Live))
        assertEquals(LiveState.None, LiveDetector.resolve(LiveState.None, listOf("Live"), LiveState.Live))
        // MusicBrainz knows the record: "not live" is an answer, the heuristic doesn't overrule it.
        assertEquals(LiveState.None, LiveDetector.resolve(null, listOf("Compilation"), LiveState.Live))
        assertEquals(LiveState.Live, LiveDetector.resolve(null, listOf("Live"), LiveState.None))
        // MusicBrainz doesn't know it: the words.
        assertEquals(LiveState.Live, LiveDetector.resolve(null, null, LiveState.Live))
    }

    @Test
    fun savedNamesAreReadBack() {
        assertEquals(LiveState.Partial, LiveState.of("Partial"))
        assertEquals(LiveState.None, LiveState.of("nonsense"))
        assertEquals(LiveState.None, LiveState.of(null))
    }
}
