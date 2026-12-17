package com.ilsecondodasinistra.discography.core.catalog

import com.ilsecondodasinistra.discography.core.model.MediaCondition
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * What Discogs said a release is worth on [date] (`yyyy-MM-dd`): [prices] maps a `MediaCondition`
 * code (`NM`, `VG+`…) to the suggested price in euro cents; [lowestCents] is the lowest price asked
 * for a copy and [forSale] how many copies are for sale. Shipped in `catalog.json` as the first
 * snapshot of the price history; the app adds its own when the user refreshes the prices.
 */
@Serializable
data class MarketDto(
    val releaseId: Long,
    val date: String,
    val prices: Map<String, Int> = emptyMap(),
    val lowestCents: Int? = null,
    val forSale: Int? = null,
)

/**
 * Reads the answers of `marketplace/price_suggestions/{id}` and `marketplace/stats/{id}`. Only euro
 * amounts are kept (the account currency of the token): anything else is ignored, not converted.
 */
object MarketParser {
    fun parse(releaseId: Long, date: LocalDate, suggestions: JsonObject?, stats: JsonObject?): MarketDto? {
        val prices = linkedMapOf<String, Int>()
        suggestions?.forEach { (name, entry) ->
            val condition = MediaCondition.fromDiscogs(name) ?: return@forEach
            euroCents(entry)?.let { prices[condition.code] = it }
        }
        val lowest = stats?.get("lowest_price")?.let(::euroCents)
        val forSale = (stats?.get("num_for_sale") as? JsonPrimitive)?.intOrNull
        if (prices.isEmpty() && lowest == null) return null
        return MarketDto(releaseId, date.toString(), prices, lowest, forSale)
    }

    /** `{"currency":"EUR","value":7.41}` or, in a release, a bare number of the account currency. */
    private fun euroCents(element: JsonElement): Int? {
        val (currency, value) = when (element) {
            is JsonObject -> element["currency"]?.jsonPrimitive?.content to element["value"]?.jsonPrimitive?.doubleOrNull
            is JsonPrimitive -> "EUR" to element.doubleOrNull
            else -> return null
        }
        if (currency != "EUR" || value == null) return null
        return Math.round(value * 100).toInt()
    }
}
