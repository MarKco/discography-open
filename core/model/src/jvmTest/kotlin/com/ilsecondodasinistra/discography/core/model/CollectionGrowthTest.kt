package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CollectionGrowthTest {
    private fun record(added: String, vararg genres: String) = RecordSummary(
        key = "k", releaseId = 1, title = "T", artist = "A", year = 1970, originalYear = 1970, label = "L", catalogNumber = "",
        formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "",
        genres = genres.toList(), styles = emptyList(), dateAdded = added, cover = null, searchText = "",
    )

    @Test
    fun countsEachRecordOnceInItsFirstGenreAndFillsEmptyYears() {
        val growth = CollectionGrowth.of(
            listOf(record("2018-01-01", "Rock", "Pop"), record("2018-05-05", "Rock"), record("2020-02-02", "Jazz")),
        ).orFail()
        assertEquals(listOf(2018, 2019, 2020), growth.years)
        assertEquals(listOf(2, 0, 1), growth.totals)
        assertEquals(listOf(2, 0, 0), growth.series.first { it.genre == "Rock" }.counts)
        assertEquals(listOf(0, 0, 1), growth.series.first { it.genre == "Jazz" }.counts)
        assertEquals(2018 to 2, growth.peak)
    }

    @Test
    fun smallGenresGoToOthers() {
        val records = (1..4).map { record("2019-0$it-01", "G$it") } + record("2020-01-01", "G1")
        val growth = CollectionGrowth.of(records, top = 2).orFail()
        assertEquals(listOf("G1", "G2", null), growth.series.map { it.genre })
        assertEquals(listOf(2, 0), growth.series.last().counts)
        assertEquals(listOf(4, 1), growth.totals)
    }

    @Test
    fun needsTwoYears() {
        assertNull(CollectionGrowth.of(listOf(record("2020-01-01", "Rock"), record("2020-06-01", "Rock"))))
        assertNull(CollectionGrowth.of(emptyList()))
    }

    @Test
    fun axisHoldsTheMaximumWithRoundLabels() {
        assertEquals(200 to listOf(0, 50, 100, 150, 200), CollectionGrowth.niceAxis(165))
        assertEquals(4 to listOf(0, 1, 2, 3, 4), CollectionGrowth.niceAxis(4))
        assertEquals(1 to listOf(0, 1), CollectionGrowth.niceAxis(0))
    }
}
