package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate
import java.time.YearMonth

/**
 * A date known only up to its year, month or day: purchase notes say "2012", "marzo 2016" or
 * "17 aprile 2016". Text form is `2016`, `2016-03`, `2016-03-17`.
 */
data class PartialDate(val year: Int, val month: Int? = null, val day: Int? = null) : Comparable<PartialDate> {
    init {
        require(year in 1000..9999) { "year $year" }
        require(month == null || month in 1..12) { "month $month" }
        require(day == null || (month != null && day in 1..YearMonth.of(year, month).lengthOfMonth())) { "day $day" }
    }

    /** First day covered by this date. */
    val start: LocalDate get() = LocalDate.of(year, month ?: 1, day ?: 1)

    /** Last day covered by this date. */
    val end: LocalDate
        get() = when {
            day != null -> start
            month != null -> YearMonth.of(year, month).atEndOfMonth()
            else -> LocalDate.of(year, 12, 31)
        }

    val isExact: Boolean get() = day != null

    override fun compareTo(other: PartialDate): Int =
        compareValuesBy(this, other, { it.year }, { it.month ?: 0 }, { it.day ?: 0 })

    override fun toString(): String = when {
        day != null -> "%04d-%02d-%02d".format(year, month, day)
        month != null -> "%04d-%02d".format(year, month)
        else -> "%04d".format(year)
    }

    companion object {
        private val PATTERN = Regex("""(\d{4})(?:-(\d{2})(?:-(\d{2}))?)?""")

        /** Inverse of [toString]; null when [text] is not a valid date of that shape. */
        fun parse(text: String): PartialDate? {
            val m = PATTERN.matchEntire(text.trim()) ?: return null
            val (y, mo, d) = m.destructured
            return runCatching {
                PartialDate(y.toInt(), mo.takeIf { it.isNotEmpty() }?.toInt(), d.takeIf { it.isNotEmpty() }?.toInt())
            }.getOrNull()
        }

        fun of(date: LocalDate) = PartialDate(date.year, date.monthValue, date.dayOfMonth)
    }
}
