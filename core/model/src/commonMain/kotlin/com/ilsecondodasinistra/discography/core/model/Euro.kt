package com.ilsecondodasinistra.discography.core.model

import java.text.NumberFormat
import java.time.format.TextStyle
import java.util.Locale

/** "12,50 €" (Italian format, always two decimals). */
fun formatEuro(cents: Int, locale: Locale = Locale.ITALY): String {
    val format = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return format.format(cents / 100.0) + " €"
}

/**
 * Euro cents from what a person types: `12`, `12,5`, `12.50`, `€ 12,50`, `12 €`. Null when it is not
 * a non-negative amount with at most two decimals (a blank text is null too: check it first).
 */
fun parseEuroCents(text: String): Int? {
    val cleaned = text.replace("€", "").trim()
    val match = EURO_AMOUNT.matchEntire(cleaned) ?: return null
    val (whole, fraction) = match.destructured
    return whole.toInt() * 100 + fraction.padEnd(2, '0').ifEmpty { "0" }.toInt()
}

/** "12 € ", sign included for a difference: "+236,00 €" / "−13,55 €". */
fun formatSignedEuro(cents: Int, locale: Locale = Locale.ITALY): String =
    (if (cents > 0) "+" else if (cents < 0) "−" else "") + formatEuro(Math.abs(cents), locale)

/** "17 apr 2016", "apr 2016" or "2016": for a badge on a cover. */
fun PartialDate.formatShort(locale: Locale = Locale.ITALIAN): String {
    val monthName = month?.let { java.time.Month.of(it).getDisplayName(TextStyle.SHORT, locale).removeSuffix(".") }
    return when {
        day != null -> "$day $monthName $year"
        monthName != null -> "$monthName $year"
        else -> "$year"
    }
}

/** "17 aprile 2016", "aprile 2016" or "2016": only what the date knows. */
fun PartialDate.format(locale: Locale = Locale.ITALIAN): String {
    val monthName = month?.let { java.time.Month.of(it).getDisplayName(TextStyle.FULL, locale) }
    return when {
        day != null -> "$day $monthName $year"
        monthName != null -> "$monthName $year"
        else -> "$year"
    }
}

private val EURO_AMOUNT = Regex("""(\d{1,6})(?:[.,](\d{1,2}))?""")
