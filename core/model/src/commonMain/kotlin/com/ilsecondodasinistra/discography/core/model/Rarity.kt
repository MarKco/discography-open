package com.ilsecondodasinistra.discography.core.model

/** How hard a pressing is to come by, from the five bands down to [Unknown] (Discogs has no figures for it). */
enum class Rarity { VeryRare, Rare, Scarce, Uncommon, Common, Unknown }

/**
 * [Casual]: by how many Discogs users own the pressing (`have`). [Collector]: by how much it is wanted for each copy owned (`want / have`),
 * so a pressing few own and many chase rates higher than one few own and nobody wants.
 */
enum class RarityMode { Casual, Collector }

/** The thresholds were chosen on a real collection (about 900 records: about 1% very rare, 6% rare, 16% scarce, 44% uncommon, 33% common for Casual). */
object RarityScale {
    /** Casual: fewer owners than each bound = that band, from Very rare up to Uncommon; more = Common. */
    val CASUAL_HAVE = intArrayOf(30, 100, 250, 1500)

    /** Collector: a want/have ratio of at least each bound = that band (Very rare first); lower than the last = Common. */
    val COLLECTOR_RATIO = doubleArrayOf(1.2, 0.6, 0.3, 0.15)

    fun of(community: Community?, mode: RarityMode): Rarity {
        val have = community?.have ?: return Rarity.Unknown
        return when (mode) {
            RarityMode.Casual -> CASUAL_HAVE.indexOfFirst { have < it }.let { if (it < 0) Rarity.Common else Rarity.entries[it] }
            RarityMode.Collector -> {
                val want = community.want ?: return Rarity.Unknown
                val ratio = want.toDouble() / have.coerceAtLeast(1)
                COLLECTOR_RATIO.indexOfFirst { ratio >= it }.let { if (it < 0) Rarity.Common else Rarity.entries[it] }
            }
        }
    }
}
