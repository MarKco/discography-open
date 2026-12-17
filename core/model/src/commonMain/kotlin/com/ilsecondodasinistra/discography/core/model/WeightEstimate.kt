package com.ilsecondodasinistra.discography.core.model

/**
 * Weight of a copy in grams. Discogs estimates it for every release (230 for an LP, 460 for a double, 85 for a 7");
 * records that lack the figure (older added ones) get the same value from their format. Formats we can't guess
 * ([FormatCategory.Other]: CDs, tapes…) have none and are left out of the sums.
 */
object WeightEstimate {
    fun grams(estimated: Int?, category: FormatCategory): Int? = estimated?.takeIf { it > 0 } ?: fallback(category)

    fun fallback(category: FormatCategory): Int? = when (category) {
        FormatCategory.SingleLp -> 230
        FormatCategory.DoubleLp -> 460
        FormatCategory.MultiLp -> 690
        FormatCategory.BoxSet -> 920
        FormatCategory.TenInch -> 170
        FormatCategory.SevenInch -> 85
        FormatCategory.Other -> null
    }

    /** Total weight and the average per copy over the copies that have a weight. */
    data class Total(val grams: Long, val copies: Int, val unknown: Int) {
        val averageGrams: Int get() = if (copies == 0) 0 else (grams / copies).toInt()
        val kilos: Double get() = grams / 1000.0
    }

    fun total(facts: List<RecordFacts>): Total {
        val known = facts.mapNotNull { it.weightGrams }
        return Total(known.sumOf { it.toLong() }, known.size, facts.size - known.size)
    }
}
