package com.ilsecondodasinistra.discography.core.catalog

import testsupport.orFail
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.ReviewFlag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The notes are invented, written the way collectors write them in Discogs; the local shops come from a small [ShopTable] in JSON. */
class PurchaseNoteParserTest {
    private val shops = ShopTable.COMMON + ShopTable.fromJson(
        """
        [
          {"name": "Dischi del Borgo", "patterns": ["\\bdischi\\s+del\\s+borgo\\b", "\\bvia\\s+dei\\s+tigli\\b"]},
          {"name": "Spazio 33", "patterns": ["\\bspazio\\s*33\\b"]},
          {"name": "Casa del disco", "patterns": ["\\bcasa\\s+del\\s+disco\\b"]},
          {"name": "Il 21", "patterns": ["\\b(?:il|al)\\s+21\\b(?!\\s+(?:gennaio|febbraio|marzo|aprile|maggio|giugno|luglio|agosto|settembre|ottobre|novembre|dicembre)|[/-]\\d)"]},
          {"name": "Vinili Usati", "patterns": ["\\bvinili\\s+usati\\b"]},
          {"name": "Mercatino di Borgo Nuovo", "patterns": ["\\bmercatin\\w*[^.;?]{0,30}?\\bborgo\\s+nuovo\\b"]},
          {"name": "Fiera del disco di Lucca", "patterns": ["\\bfier\\w*(?:\\s+del\\s+disco)?(?:\\s*[-,]\\s*|\\s+(?:di|a|d')\\s*)lucca\\b"]},
          {"name": "Fiera del disco di Siena", "patterns": ["\\bfier\\w*(?:\\s+del\\s+disco)?(?:\\s*[-,]\\s*|\\s+(?:di|a|d')\\s*)siena\\b"]},
          {"name": "Fiera del disco di Arezzo", "patterns": ["\\barezzo\\b"]}
        ]
        """,
    )

    private fun parseOrNull(notes: String?) = PurchaseNoteParser.parse(notes, shops)
    private fun parse(notes: String) = parseOrNull(notes).orFail()

    private fun assertPurchase(notes: String, shop: String?, date: String?, cents: Int?, vararg review: ReviewFlag) {
        val p = parse(notes)
        assertEquals(notes, PurchaseKind.Purchased, p.kind)
        assertEquals("shop of $notes", shop, p.shop)
        assertEquals("date of $notes", date, p.date)
        assertEquals("price of $notes", cents, p.priceCents)
        assertEquals("review of $notes", review.toSet(), p.review.toSet())
    }

    @Test
    fun priceDateAndShopOfAClearNote() {
        assertPurchase("Comprato su Amazon, 32.89€ 24 febbraio 2025", "Amazon", "2025-02-24", 3289)
        assertPurchase("Amazon.it, 29 novembre 2022 - 23,79€", "Amazon", "2022-11-29", 2379)
        assertPurchase("Comprato da Vinili Usati a 5 euri. 13 settembre 2013", "Vinili Usati", "2013-09-13", 500)
        assertPurchase("Comprato Da Dischi Del Borgo. 9€. 21 Gennaio 2019", "Dischi del Borgo", "2019-01-21", 900)
    }

    @Test
    fun priceBeforeOrAfterTheDate() {
        assertPurchase("Fiera del disco di Lucca - 4/11/2017 - 10€", "Fiera del disco di Lucca", "2017-11-04", 1000)
        assertPurchase("2€ nel negozio di via dei Tigli. Luglio 2014", "Dischi del Borgo", "2014-07", 200)
        assertPurchase("Amazon.it, 16€, marzo 2020", "Amazon", "2020-03", 1600)
        assertPurchase("Amazon.it, gennaio 2024. €22,05", "Amazon", "2024-01", 2205)
    }

    @Test
    fun datesKeepTheirPrecision() {
        assertPurchase("Mercatino di Borgo Nuovo 2012 - 2€", "Mercatino di Borgo Nuovo", "2012", 200)
        assertPurchase("Negozio di via dei Tigli - gennaio 2016 - 2€", "Dischi del Borgo", "2016-01", 200)
        assertPurchase("Comprato su Amazon. Epifania 2018", "Amazon", "2018-01", null)
        assertPurchase("Comprato Da Dischi Del Borgo Il 26/07/2021. 10€", "Dischi del Borgo", "2021-07-26", 1000)
        assertPurchase("Amazon.it, 29-5-2019, 23€", "Amazon", "2019-05-29", 2300)
    }

    @Test
    fun noDateWhenTheNoteHasNone() {
        assertPurchase("Comprato su Discogs", "Discogs", null, null)
        assertPurchase("Comprato in via dei Tigli per 1€", "Dischi del Borgo", null, 100)
    }

    @Test
    fun aLaterPreciseMentionRefinesTheFirstOne() {
        assertPurchase(
            "Comprato su Amazon.it nel 2011, arrivato il 7 marzo 2011", "Amazon", "2011-03-07", null,
        )
    }

    @Test
    fun theSameShopWrittenInManyWays() {
        for (note in listOf("Amazon 2015", "Amazon.it - 2013", "Amazon.fr, ottobre 2017", "www.amazon.it 2011", "Comprato su amazon.it")) {
            assertEquals(note, "Amazon", parse(note).shop)
        }
        for (note in listOf("Fiera di Arezzo 2017 - 5€", "Fiera del disco di Arezzo, 2012", "Comprato alla fiera di Arezzo")) {
            assertEquals(note, "Fiera del disco di Arezzo", parse(note).shop)
        }
        assertEquals("Fiera del disco di Siena", parse("Fiera del disco - Siena - con Paolo. Settembre 2014 - 25€").shop)
    }

    @Test
    fun onlyTheCommonShopsWithoutATable() {
        assertEquals("Discogs", PurchaseNoteParser.parse("Comprato su Discogs").orFail().shop)
        assertNull(PurchaseNoteParser.parse("Comprato da Dischi del Borgo, 9€").orFail().shop)
    }

    @Test
    fun approximatePricesAreLeftEmpty() {
        assertPurchase("Discogs? Intorno ai 3€", null, null, null, ReviewFlag.ApproximatePrice, ReviewFlag.UncertainShop)
        assertPurchase("Comprato nuovo al Media World per 23€ circa. Gennaio 2020.", "MediaWorld", "2020-01", null, ReviewFlag.ApproximatePrice)
        assertPurchase("Comprato a Spazio 33, Lucca, nel 20 dicembre 2022. 23€, penso", "Spazio 33", "2022-12-20", null, ReviewFlag.ApproximatePrice)
        assertPurchase("Casa del disco, Lucca, gennaio 2024. 10 o 15€", "Casa del disco", "2024-01", null, ReviewFlag.ApproximatePrice)
        assertPurchase("Comprato per pochi euro a un festival nel 2024 con Paolo", null, "2024", null, ReviewFlag.ApproximatePrice)
    }

    @Test
    fun aDoubtAboutTheDateDoesNotSpoilThePrice() {
        // The "forse" is about the year, not about the 6€.
        assertPurchase("Comprato in via dei Tigli per 6€, forse nel 2015", "Dischi del Borgo", "2015", 600)
    }

    @Test
    fun severalAmountsNeedAReview() {
        assertPurchase("Comprato su Amazon - 14€ +3.5€ di spedizione - nell'ottobre 2016", "Amazon", "2016-10", null, ReviewFlag.MultiplePrices, ReviewFlag.Shipping)
        assertPurchase("Acquistato su Discogs il 26-03-2014 - pagato 1.5€ più spedizione", "Discogs", "2014-03-26", null, ReviewFlag.Shipping)
    }

    @Test
    fun discountsAndVouchersNeedAReview() {
        assertPurchase("Amazon.it, 7/9/2021 - 24€ con buono sconto", "Amazon", "2021-09-07", null, ReviewFlag.Discount)
        assertPurchase(
            "Comprato da Dischi del Borgo in svendita il 18 maggio 2024 - 24€ nominali poi scontati al 50%",
            "Dischi del Borgo", "2024-05-18", null, ReviewFlag.Discount,
        )
    }

    @Test
    fun foreignCurrencyIsNotConverted() {
        assertPurchase("Comprato a Londra, 25 febbraio 2017. 13£", null, "2017-02-25", null, ReviewFlag.ForeignCurrency)
        assertPurchase("Comprato a New York in vacanza nel luglio 2014 - 10$", null, "2014-07", null, ReviewFlag.ForeignCurrency)
    }

    @Test
    fun bundlesAndMoreCopiesNeedAReview() {
        assertPurchase(
            "Comprato - a scatola chiusa - in via dei Tigli nel marzo 2016. Preso insieme a \"Rimmel\" di De Gregori. 5€",
            "Dischi del Borgo", "2016-03", null, ReviewFlag.Bundle,
        )
        assertPurchase(
            "Comprato alla fiera di Lucca per 12€ per rimpiazzare la vecchia copia che aveva un problema",
            "Fiera del disco di Lucca", null, null, ReviewFlag.MultipleCopies,
        )
    }

    @Test
    fun peopleAreNotBundles() {
        assertPurchase("Comprato alla fiera del disco di Lucca con Paolo - 4 dicembre 2017 - 15€", "Fiera del disco di Lucca", "2017-12-04", 1500)
    }

    @Test
    fun anUncertainShopIsLeftEmpty() {
        for (note in listOf("Discogs? 2011", "2011 - Discogs o ebay", "Casa del disco?", "Comprato forse su Discogs, forse in fiera")) {
            val p = parse(note)
            assertNull(note, p.shop)
            assertEquals(note, listOf(ReviewFlag.UncertainShop), p.review)
        }
    }

    @Test
    fun giftsHaveNoPrice() {
        val gift = parse("Regalatomi da Luca a Spazio 33, 10 aprile 2021, costo originale 5€")
        assertEquals(PurchaseKind.Gift, gift.kind)
        assertEquals("Spazio 33", gift.shop)
        assertEquals("2021-04-10", gift.date)
        assertNull(gift.priceCents)
        assertEquals(PurchaseKind.Gift, parse("Regalo di compleanno di Giulia - 12 febbraio 2017").kind)
        assertEquals(PurchaseKind.Gift, parse("Regalato da Paolo, giugno 2014").kind)
    }

    @Test
    fun aGiftMentionedAfterTheBuyingIsStillAPurchase() {
        val p = parse("Comprato alla fiera del disco di Lucca il 20 marzo 2022 da Andrea, che nella stessa occasione mi ha regalato un altro disco. Pagato 25€")
        assertEquals(PurchaseKind.Purchased, p.kind)
        assertEquals(2500, p.priceCents)
    }

    @Test
    fun familyCollection() {
        assertEquals(PurchaseKind.Inherited, parse("Collezione Rossi").kind)
        assertEquals(PurchaseKind.Inherited, parse("Collezione Rossi / Bianchi").kind)
        val shop = parse("Collezione Rossi. Comprato da Casa del disco a Siena, presumibilmente nel 1978.")
        assertEquals(PurchaseKind.Inherited, shop.kind)
        assertEquals("Casa del disco", shop.shop)
        assertEquals("1978", shop.date)
        // A magazine series is not the family collection.
        assertEquals(PurchaseKind.Purchased, parse("Collezione Battisti in edicola. Novembre 2018 - 17.9€").kind)
    }

    @Test
    fun notesWithoutPurchaseDataGiveNothing() {
        assertNull(parseOrNull(null))
        assertNull(parseOrNull("  "))
        assertNull(parseOrNull("Copertina con firma, condizioni non ottimali ma c'è l'inserto con i testi"))
        assertNull(parseOrNull("Manca il 7'' EP"))
    }

    @Test
    fun aNoteWithOnlyADateKeepsIt() {
        val p = parse("Epifania 2015")
        assertEquals(PurchaseKind.Unknown, p.kind)
        assertEquals("2015-01", p.date)
    }

    @Test
    fun theNumberOfAShopIsNotADate() {
        assertEquals("Il 21", parse("Comprato al 21 a Siena il 28 aprile 2018. 19.5€").shop)
        assertNull(parse("Comprato al concerto - il 21 marzo 2013 - autografato").shop)
    }

    @Test
    fun thousandsSeparatorsAreUnderstood() {
        assertPurchase("Comprato a 1.500€ nel 2020", null, "2020", 150000)
        assertPurchase("Comprato a 1.234,50 € il 3/4/2019", null, "2019-04-03", 123450)
        assertPurchase("Comprato a 1500€ nel 2020", null, "2020", 150000)
    }

    @Test
    fun anImplausibleAmountIsNotAPrice() {
        assertPurchase("Comprato a 999999999999€", null, null, null, ReviewFlag.ApproximatePrice)
        assertPurchase("Comprato a 10.000€", null, null, null, ReviewFlag.ApproximatePrice)
    }

    @Test
    fun `a complete first date wins over a later one`() {
        assertEquals("2018-03-05", parse("Ordinato il 5 marzo 2018, arrivato il 20/03/2018").date)
    }
}
