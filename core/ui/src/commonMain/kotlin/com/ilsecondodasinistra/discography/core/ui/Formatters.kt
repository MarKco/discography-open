package com.ilsecondodasinistra.discography.core.ui

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val italian = Locale.ITALIAN
private val longDate = DateTimeFormatter.ofPattern("d MMMM yyyy", italian)
private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", italian)

/** "2025-04-27 06:13:35" -> "27 aprile 2025". */
fun formatDateAdded(value: String): String = runCatching {
    LocalDateTime.parse(value.replace(' ', 'T')).format(longDate)
}.getOrDefault(value)

/** Discogs "released" can be "1976", "1976-06-00" or "1976-06-12". */
fun formatReleased(value: String): String {
    val parts = value.split("-")
    return runCatching {
        when {
            parts.size == 3 && parts[2] != "00" -> LocalDate.parse(value).format(longDate)
            parts.size >= 2 && parts[1] != "00" -> LocalDate.of(parts[0].toInt(), parts[1].toInt(), 1).format(monthYear)
            else -> parts[0]
        }
    }.getOrDefault(value)
}

/** Italian labels for Discogs grading. */
fun formatCondition(value: String): String = value
