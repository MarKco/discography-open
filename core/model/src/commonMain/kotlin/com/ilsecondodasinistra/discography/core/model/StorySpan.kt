package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate

/** The stretch of time "Il tuo anno in vinile" tells about. [encode] is its text in links and saved keys. */
sealed interface StorySpan {
    data class Year(val year: Int) : StorySpan

    /** The [months] months that end today. */
    data class LastMonths(val months: Int) : StorySpan

    /** From the first listen to today. */
    data object Everything : StorySpan

    /** Chosen by hand, both days included. */
    data class Between(val from: LocalDate, val to: LocalDate) : StorySpan

    fun encode(): String = when (this) {
        is Year -> "$year"
        is LastMonths -> "m$months"
        Everything -> "all"
        is Between -> "${from}_$to"
    }

    /** First and last day; [firstListen] is where [Everything] starts. */
    fun days(today: LocalDate, firstListen: LocalDate): ClosedRange<LocalDate> = when (this) {
        is Year -> LocalDate.of(year, 1, 1)..LocalDate.of(year, 12, 31)
        is LastMonths -> today.minusMonths(months.toLong()).plusDays(1)..today
        Everything -> firstListen..maxOf(today, firstListen)
        is Between -> from..to
    }

    companion object {
        /** The ready-made stretches, in months. */
        val MONTHS = listOf(3, 6, 9, 12)

        /** Inverse of [encode]; null when [text] is none of those. */
        fun decode(text: String): StorySpan? = when {
            text == "all" -> Everything
            text.startsWith("m") -> text.drop(1).toIntOrNull()?.takeIf { it in 1..1200 }?.let(::LastMonths)
            "_" in text -> runCatching { text.split("_").map(LocalDate::parse) }.getOrNull()
                ?.takeIf { it.size == 2 && it[0] <= it[1] }?.let { Between(it[0], it[1]) }
            else -> text.toIntOrNull()?.takeIf { it in 1000..9999 }?.let(::Year)
        }
    }
}
