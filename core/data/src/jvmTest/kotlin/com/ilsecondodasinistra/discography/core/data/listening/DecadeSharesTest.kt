package com.ilsecondodasinistra.discography.core.data.listening

import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.StatsGroup
import com.ilsecondodasinistra.discography.core.model.decadeShares
import org.junit.Assert.assertEquals
import org.junit.Test

class DecadeSharesTest {

    private fun record(id: Long, year: Int?) = RecordSummary(
        key = "$id", releaseId = id, title = "t$id", artist = "a$id", year = year, originalYear = null,
        label = "L", catalogNumber = "", formatDisplay = "LP", formatCategory = FormatCategory.SingleLp,
        discCount = 1, rating = null, folder = "F", genres = emptyList(), styles = emptyList(),
        dateAdded = "2020-01-01 00:00:00", cover = null, searchText = "",
    )

    @Test
    fun `shares are of each total, decades from both sides, oldest first, no year left out`() {
        val shares = decadeShares(
            listOf(StatsGroup("1980", "1980", 3f, emptySet()), StatsGroup("1990", "1990", 1f, emptySet())),
            listOf(record(1, 1975), record(2, 1984), record(3, 1986), record(4, 1999), record(5, null)),
        )
        assertEquals(listOf(1970, 1980, 1990), shares.map { it.decade })
        assertEquals(listOf(0f, 0.75f, 0.25f), shares.map { it.listenShare })
        assertEquals(listOf(0.25f, 0.5f, 0.25f), shares.map { it.recordShare })
        assertEquals(listOf(1, 2, 1), shares.map { it.records })
    }

    @Test
    fun `no listens and no records give no decades`() {
        assertEquals(emptyList<Any>(), decadeShares(emptyList(), emptyList()))
    }
}
