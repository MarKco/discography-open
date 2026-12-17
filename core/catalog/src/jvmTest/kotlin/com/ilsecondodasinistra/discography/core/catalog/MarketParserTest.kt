package com.ilsecondodasinistra.discography.core.catalog

import testsupport.orFail
import java.time.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The JSON is what the Discogs API answered (2026-10-05). */
class MarketParserTest {
    private val day = LocalDate.of(2026, 10, 5)
    private fun obj(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    private val suggestions = obj(
        """{"Mint (M)":{"currency":"EUR","value":8.288125},"Near Mint (NM or M-)":{"currency":"EUR","value":7.415690789473684},
            "Very Good Plus (VG+)":{"currency":"EUR","value":5.670822368421053},"Very Good (VG)":{"currency":"EUR","value":3.9259539473684217},
            "Good Plus (G+)":{"currency":"EUR","value":2.1810855263157896},"Good (G)":{"currency":"EUR","value":1.3086513157894737},
            "Fair (F)":{"currency":"EUR","value":0.8724342105263159},"Poor (P)":{"currency":"EUR","value":0.43621710526315793}}""",
    )
    private val stats = obj("""{"num_for_sale":46,"lowest_price":{"value":5.86,"currency":"EUR"},"blocked_from_sale":false}""")

    @Test
    fun suggestionsAndStatsBecomeOneSnapshot() {
        val dto = MarketParser.parse(485327, day, suggestions, stats).orFail()
        assertEquals("2026-10-05", dto.date)
        assertEquals(829, dto.prices["M"])
        assertEquals(742, dto.prices["NM"])
        assertEquals(567, dto.prices["VG+"])
        assertEquals(44, dto.prices["P"])
        assertEquals(8, dto.prices.size)
        assertEquals(586, dto.lowestCents)
        assertEquals(46, dto.forSale)
    }

    @Test
    fun theStatsAloneAreEnough() {
        val dto = MarketParser.parse(1, day, null, stats).orFail()
        assertEquals(emptyMap<String, Int>(), dto.prices)
        assertEquals(586, dto.lowestCents)
    }

    @Test
    fun aReleaseNobodySellsHasNothing() {
        assertNull(MarketParser.parse(1, day, obj("{}"), obj("""{"num_for_sale":0,"lowest_price":null,"blocked_from_sale":false}""")))
        assertNull(MarketParser.parse(1, day, null, null))
    }

    @Test
    fun otherCurrenciesAreNotConverted() {
        val dollars = obj("""{"Near Mint (NM or M-)":{"currency":"USD","value":10.0}}""")
        assertNull(MarketParser.parse(1, day, dollars, obj("""{"lowest_price":{"value":9.0,"currency":"USD"}}""")))
    }

    @Test
    fun unknownConditionsAreSkipped() {
        val dto = MarketParser.parse(1, day, obj("""{"Generic":{"currency":"EUR","value":1.0},"Good (G)":{"currency":"EUR","value":2.5}}"""), null).orFail()
        assertEquals(mapOf("G" to 250), dto.prices)
    }
}
