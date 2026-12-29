package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.model.CoverTone
import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.RecordImage
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.SortField
import com.ilsecondodasinistra.discography.core.model.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class CoverToneSortTest {
    private fun record(key: String, cover: Boolean = true) = RecordSummary(
        key = key, releaseId = 1, title = key, artist = key, year = null, originalYear = null, label = "", catalogNumber = "", formatDisplay = "LP",
        formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(), styles = emptyList(),
        dateAdded = "", cover = if (cover) RecordImage("$key.webp", "$key-t.webp", 1, 1) else null, searchText = "",
    )

    private val tones = mapOf("blue-t.webp" to CoverTone(265, 0.1f, 0.4f), "red-t.webp" to CoverTone(30, 0.1f, 0.4f), "white-t.webp" to CoverTone(90, 0.001f, 0.95f))
    private val records = listOf(record("none", cover = false), record("white"), record("blue"), record("later"), record("red"))

    @Test
    fun coversGoByColourAndTheOnesNotMeasuredLast() {
        fun keys(ascending: Boolean) = RecordQuery.sort(records, SortOrder(SortField.Color, ascending), tones = tones).map { it.key }
        assertEquals(listOf("red", "blue", "white", "later", "none"), keys(ascending = true))
        assertEquals(listOf("white", "blue", "red", "later", "none"), keys(ascending = false))
    }

    @Test
    fun tonesSurviveTheirTextAndBrokenLinesAreDropped() {
        assertEquals(tones, CoverToneRepository.decode(CoverToneRepository.encode(tones)))
        assertEquals(setOf("a"), CoverToneRepository.decode("a 1 2 3\nb 1 x 3\n\nc").keys)
    }
}
