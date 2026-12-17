package com.ilsecondodasinistra.discography.core.model

import java.time.LocalDate

/** The vinyl grades of Discogs, best first. [code] is the abbreviation inside the parentheses of the Discogs name. */
enum class MediaCondition(val code: String) {
    Mint("M"), NearMint("NM"), VeryGoodPlus("VG+"), VeryGood("VG"), GoodPlus("G+"), Good("G"), Fair("F"), Poor("P");

    companion object {
        /** Compiled once: called for every copy and snapshot of the stats. */
        private val GRADE_IN_PARENTHESES = Regex("""\(([^)]+)\)""")

        fun fromCode(code: String): MediaCondition? = entries.firstOrNull { it.code == code }

        /** "Very Good Plus (VG+)", "Near Mint (NM or M-)"… as in the collection export and the price suggestions. */
        fun fromDiscogs(name: String?): MediaCondition? {
            val inside = name?.let { GRADE_IN_PARENTHESES.find(it)?.groupValues?.get(1) } ?: return null
            return fromCode(inside.substringBefore(" or ").trim())
        }
    }
}

/**
 * What Discogs said a release is worth on [takenAt]: the suggested price for every condition
 * ([prices], euro cents) and the lowest price asked for a copy now ([lowestCents], [forSale] copies).
 */
data class MarketSnapshot(
    val releaseId: Long,
    val takenAt: LocalDate,
    val prices: Map<MediaCondition, Int>,
    val lowestCents: Int?,
    val forSale: Int?,
)

enum class MarketSource { Suggested, LowestForSale }

/** The market value of one copy. [condition] is set for a [MarketSource.Suggested] value. */
data class MarketValue(val cents: Int, val source: MarketSource, val condition: MediaCondition?, val takenAt: LocalDate)

/**
 * Value of a copy in [condition] (VG+ when it has none): the suggested price for that grade, or
 * the lowest price for sale when Discogs has no suggestion; null when it has neither.
 */
fun MarketSnapshot.valueFor(condition: MediaCondition?): MarketValue? {
    val grade = condition ?: MediaCondition.VeryGoodPlus
    prices[grade]?.let { return MarketValue(it, MarketSource.Suggested, grade, takenAt) }
    return lowestCents?.let { MarketValue(it, MarketSource.LowestForSale, null, takenAt) }
}

/** Paid price against market value: [savedCents] is positive when it was a bargain. */
data class PriceComparison(val savedCents: Int, val percent: Int) {
    val isBargain: Boolean get() = savedCents > 0
    val isRipOff: Boolean get() = savedCents < 0
}

/** Null when the market value is zero (no percentage to show). */
fun comparePrice(paidCents: Int, valueCents: Int): PriceComparison? {
    if (valueCents <= 0) return null
    val saved = valueCents - paidCents
    return PriceComparison(saved, Math.round(saved * 100.0 / valueCents).toInt())
}
