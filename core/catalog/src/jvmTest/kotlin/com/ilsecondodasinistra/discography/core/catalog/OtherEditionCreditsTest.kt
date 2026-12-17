package com.ilsecondodasinistra.discography.core.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OtherEditionCreditsTest {
    private val titles = listOf("Uno", "Due", "Tre", "Quattro", "Cinque", "Sei")

    private fun tracks(titles: List<String> = this.titles) = titles.mapIndexed { i, t -> TrackDto("${i + 1}", "track", t) }

    private fun record(credits: List<CreditDto> = emptyList(), tracklist: List<TrackDto> = tracks()) = RecordDto(
        instanceKey = "1", releaseId = 1, title = "Acustica", artistsDisplay = "Eugenio Finardi", formatDisplay = "LP",
        tracklist = tracklist, credits = credits, catalogNumber = "", labelDisplay = "", folder = "", dateAdded = "",
    )

    private fun people(n: Int, base: Long = 100) = (0 until n).map { CreditDto(base + it, "Persona $it", null, "Guitar") }

    private fun edition(id: Long, credits: List<CreditDto>, tracklist: List<TrackDto> = tracks()) = OtherEditionCredits.Edition(id, credits, tracklist)

    @Test
    fun theRichestCompatibleEditionFillsAPoorRecordAndIsFlagged() {
        val poor = record(credits = listOf(CreditDto(900, "Altra Persona", null, "Guitar")))
        val result = OtherEditionCredits.merge(poor, listOf(edition(2, people(3)), edition(3, people(9)), edition(4, people(6))))
        assertEquals(10, OtherEditionCredits.people(result.record))
        assertTrue(result.record.credits.drop(1).all { it.main })
        // The pressing's own credit is untouched and unflagged.
        assertTrue(!result.record.credits.first().main)
    }

    @Test
    fun anEditionWithAnotherTracklistIsNotUsedEvenWhenRicher() {
        val other = tracks(listOf("Alfa", "Beta", "Gamma", "Delta", "Epsilon", "Zeta"))
        // Same positions (1–6) but different songs: positions match, so the sibling is told apart by an extra block of tracks.
        val bigger = other + tracks(listOf("Eta", "Theta", "Iota", "Kappa", "Lambda", "Mu")).mapIndexed { i, t -> t.copy(position = "${i + 7}") }
        val result = OtherEditionCredits.merge(record(), listOf(edition(2, people(20), bigger), edition(3, people(4))))
        assertEquals(4, OtherEditionCredits.people(result.record))
    }

    @Test
    fun aRecordThatIsAlreadyRichIsLeftAlone() {
        val rich = record(credits = people(OtherEditionCredits.MAX_PEOPLE + 1))
        assertEquals(0, OtherEditionCredits.merge(rich, listOf(edition(2, people(30, base = 500)))).added)
    }

    @Test
    fun mergingTwiceAddsNothingMore() {
        val first = OtherEditionCredits.merge(record(), listOf(edition(2, people(4))))
        val second = OtherEditionCredits.merge(first.record, listOf(edition(2, people(4))))
        assertEquals(0, second.added)
        assertEquals(first.record, second.record)
    }

    @Test
    fun theOwnReleaseAndPoorerEditionsAreNeverTheChoice() {
        val poor = record(credits = people(3, base = 900))
        assertNull(OtherEditionCredits.best(poor, listOf(edition(1, people(9)), edition(2, people(2, base = 500)))))
    }
}
