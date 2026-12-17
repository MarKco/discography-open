package com.ilsecondodasinistra.discography.core.catalog

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The shops [PurchaseNoteParser] recognises in the purchase notes: canonical name → patterns (case ignored).
 * Several entries may share a name. [COMMON] holds the big online and chain shops anyone may write; the shops
 * of one collector (local record stores, fairs, markets) come from a JSON file (`tools/shops.json`, read by the
 * importer, [fromJson]) added on top with [plus].
 */
class ShopTable(val shops: List<Pair<String, Regex>>) {

    operator fun plus(other: ShopTable) = ShopTable(shops + other.shops)

    /** One entry of the JSON file: `{"name": "Record Store", "patterns": ["\\brecord\\s+store\\b"]}`. */
    @Serializable
    data class Entry(val name: String, val patterns: List<String>)

    companion object {
        private fun re(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

        val NONE = ShopTable(emptyList())

        val COMMON = ShopTable(
            listOf(
                "Amazon" to re("""\bamazon(?:\.(?:it|fr|com|de|co\.uk))?"""),
                "Discogs" to re("""\bdiscogs\b"""),
                "eBay" to re("""\bebay\b"""),
                "Feltrinelli" to re("""\bfeltrinelli\b"""),
                "MediaWorld" to re("""\bmedia\s?world\b"""),
                "Libraccio" to re("""\blibraccio\b"""),
                "IBS" to re("""\bibs\b"""),
                "FNAC" to re("""\bfnac\b"""),
                "Burning Shed" to re("""\bburning\s?shed\b"""),
                "DGMlive" to re("""\bdgm\s?live\b"""),
                "Edicola" to re("""\bedicola\b|\bprimaedicola\b|\bde\s+agostini\b"""),
            ),
        )

        private val json = Json { ignoreUnknownKeys = true }

        fun fromJson(text: String) = ShopTable(
            json.decodeFromString<List<Entry>>(text).flatMap { entry -> entry.patterns.map { entry.name to re(it) } },
        )
    }
}
