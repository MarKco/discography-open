package com.ilsecondodasinistra.discography.core.catalog

import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.ReviewFlag

/**
 * Reads where, when and for how much a copy was bought from the free-text Discogs collection notes
 * ("Comprato da Dischi del Borgo il 12/01/2018. 13.9€"). The notes are Italian and written by
 * hand, so the rules are conservative: when a price is not clear (approximate, several amounts,
 * discount, shipping, bundle, foreign currency, more copies) it is left empty and a [ReviewFlag]
 * says why, so the user can fix it in the app. Dates keep the precision the note had.
 *
 * Shops come from a [ShopTable]: [ShopTable.COMMON] knows the big online and chain shops, the
 * collector's own ones come from `tools/shops.json` (extend it when a new shop shows up in the notes).
 */
object PurchaseNoteParser {

    /** Null when the notes say nothing about the purchase (conditions, signatures…). */
    fun parse(notes: String?, shops: ShopTable = ShopTable.COMMON): PurchaseDto? {
        val text = notes?.replace(Regex("""\s+"""), " ")?.trim().orEmpty()
        if (text.isEmpty()) return null

        val shopMatch = findShop(text, shops)
        val kind = kindOf(text, shopMatch.shop != null)
        val flags = linkedSetOf<ReviewFlag>()
        if (shopMatch.uncertain) flags += ReviewFlag.UncertainShop

        var price: Int? = null
        if (kind == PurchaseKind.Purchased) {
            val result = priceOf(text)
            flags += result.flags
            price = result.cents
        }
        if (COPIES.containsMatchIn(text)) {
            flags += ReviewFlag.MultipleCopies
            price = null
        }
        val date = findDate(text)

        val dto = PurchaseDto(kind, shopMatch.shop, date?.toString(), price, flags.toList())
        return dto.takeUnless {
            it.kind == PurchaseKind.Unknown && it.shop == null && it.date == null && it.priceCents == null && it.review.isEmpty()
        }
    }

    // --- kind -------------------------------------------------------------------------------

    private fun kindOf(text: String, hasShop: Boolean): PurchaseKind {
        if ((INHERITED.containsMatchIn(text) && !NOT_INHERITED.containsMatchIn(text)) || EREDITATO.containsMatchIn(text)) {
            return PurchaseKind.Inherited
        }
        if (OMAGGIO.containsMatchIn(text)) return PurchaseKind.Gift
        // "Comprato … mi ha regalato un altro disco" is a purchase: a gift comes before any buying word.
        val gift = GIFT.find(text)
        if (gift != null && !BOUGHT.containsMatchIn(text.substring(0, gift.range.first))) return PurchaseKind.Gift
        if (BOUGHT.containsMatchIn(text) || hasShop || EURO.containsMatchIn(text)) return PurchaseKind.Purchased
        return PurchaseKind.Unknown
    }

    // --- price ------------------------------------------------------------------------------

    private class PriceResult(val cents: Int?, val flags: Set<ReviewFlag>)

    private fun priceOf(text: String): PriceResult {
        val flags = linkedSetOf<ReviewFlag>()
        val amounts = (EURO.findAll(text) + EURO_PREFIX.findAll(text) + BARE_DECIMAL.findAll(text) + WORD_EURO.findAll(text)).toList()
        val foreign = FOREIGN.containsMatchIn(text)
        if (foreign) flags += ReviewFlag.ForeignCurrency
        if (VAGUE_AMOUNT.containsMatchIn(text) || ALTERNATIVE_AMOUNTS.containsMatchIn(text) ||
            amounts.any { isApproximate(text, it) }
        ) {
            flags += ReviewFlag.ApproximatePrice
        }
        val parsed = amounts.map { cents(it) }
        // An implausible amount ("999999999999€") is a typo or a different number: ask for a review.
        if (parsed.any { it == null }) flags += ReviewFlag.ApproximatePrice
        val values = parsed.filterNotNull().distinct()
        if (values.size > 1) flags += ReviewFlag.MultiplePrices
        // Whatever modifies the price only matters when there is a price to modify.
        if (values.isNotEmpty() || foreign) {
            if (DISCOUNT.containsMatchIn(text)) flags += ReviewFlag.Discount
            if (SHIPPING.containsMatchIn(text)) flags += ReviewFlag.Shipping
            if (BUNDLE.containsMatchIn(text)) flags += ReviewFlag.Bundle
        }
        val cents = values.singleOrNull()?.takeIf { flags.isEmpty() }
        return PriceResult(cents, flags)
    }

    /** Euro cents of an amount, or null when it is not credible (a record never costs [MAX_CENTS] or more). */
    private fun cents(match: MatchResult): Int? {
        val raw = match.groupValues[1].lowercase()
        val number = NUMBER_WORDS[raw]?.toString()
            ?: if (THOUSANDS.matches(raw)) raw.replace(".", "").replace(',', '.') else raw.replace(',', '.')
        val value = Math.round(number.toDouble() * 100)
        return value.takeIf { it < MAX_CENTS }?.toInt()
    }

    /** A "credo", "circa"… close to the amount, in the same sentence. */
    private fun isApproximate(text: String, amount: MatchResult): Boolean {
        val before = text.substring(0, amount.range.first).substringAfterLast(Regex("""[.;!?](?!\d)"""))
        val after = text.substring(amount.range.last + 1).let { rest ->
            rest.take(rest.indexOfFirst { it in ".;!?" }.let { if (it < 0) rest.length else it })
        }
        return BEFORE_AMOUNT_CUE.containsMatchIn(before) || AFTER_AMOUNT_CUE.containsMatchIn(after)
    }

    private fun String.substringAfterLast(delimiter: Regex): String =
        delimiter.findAll(this).lastOrNull()?.let { substring(it.range.last + 1) } ?: this

    // --- date -------------------------------------------------------------------------------

    private class Mention(val at: Int, val date: PartialDate)

    /** The first date in the text; a later, more precise mention of the same period refines it. */
    private fun findDate(text: String): PartialDate? {
        val mentions = mutableListOf<Mention>()
        var rest = text

        fun consume(regex: Regex, build: (MatchResult) -> PartialDate?) {
            rest = regex.replace(rest) { m ->
                val date = runCatching { build(m) }.getOrNull()
                if (date == null) m.value else {
                    mentions += Mention(m.range.first, date)
                    " ".repeat(m.value.length)
                }
            }
        }

        consume(NUMERIC_DATE) { m ->
            val (d, mo, y) = m.destructured
            PartialDate(y.toInt(), mo.toInt(), d.toInt()).takeIf { y.toInt() in YEARS }
        }
        consume(TEXT_DATE) { m ->
            PartialDate(m.groupValues[3].toInt(), month(m.groupValues[2]), m.groupValues[1].toInt())
                .takeIf { it.year in YEARS }
        }
        consume(MONTH_YEAR) { m -> PartialDate(m.groupValues[2].toInt(), month(m.groupValues[1])).takeIf { it.year in YEARS } }
        consume(EPIFANIA) { m -> PartialDate(m.groupValues[1].toInt(), 1) }
        consume(YEAR) { m -> PartialDate(m.groupValues[1].toInt()) }

        val first = mentions.minByOrNull { it.at }?.date ?: return null
        // A complete first date is the answer ("ordinato il 5 marzo 2018, arrivato il 20/03/2018" = the 5th);
        // else the most precise mention of that year (and month), the earliest in the text on a tie.
        if (first.day != null) return first
        val refinement = mentions.filter { it.date.year == first.year && (first.month == null || it.date.month == first.month) }
            .maxWithOrNull(compareBy<Mention> { precision(it.date) }.thenByDescending { it.at })?.date
        return refinement ?: first
    }

    private fun precision(date: PartialDate) = when {
        date.day != null -> 2
        date.month != null -> 1
        else -> 0
    }

    private fun month(name: String) = MONTHS.indexOf(name.lowercase()) + 1

    // --- shop -------------------------------------------------------------------------------

    private class ShopMatch(val shop: String?, val uncertain: Boolean)

    private fun findShop(text: String, shops: ShopTable): ShopMatch {
        val found = shops.shops.flatMap { (name, regex) -> regex.findAll(text).map { name to it } }
        val names = found.map { it.first }.distinct()
        if (names.isEmpty()) return ShopMatch(null, false)
        if (names.size > 1) return ShopMatch(null, true)
        val doubtful = found.any { (_, m) ->
            DOUBT_AFTER_SHOP.containsMatchIn(text.substring(m.range.last + 1)) ||
                DOUBT_BEFORE_SHOP.containsMatchIn(text.substring(0, m.range.first))
        }
        return if (doubtful) ShopMatch(null, true) else ShopMatch(names.single(), false)
    }

    // --- patterns ---------------------------------------------------------------------------

    private fun re(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

    private val MONTH_NAMES = "gennaio|febbraio|marzo|aprile|maggio|giugno|luglio|agosto|settembre|ottobre|novembre|dicembre"
    private val MONTHS = MONTH_NAMES.split('|')
    private val YEARS = 1950..2100

    private val NUMERIC_DATE = re("""(?<!\d)(\d{1,2})[/-](\d{1,2})[/-](\d{4})(?!\d)""")
    private val TEXT_DATE = re("""(?<!\d)(\d{1,2})\s+($MONTH_NAMES)\s+(?:del\s+|di\s+)?(\d{4})(?!\d)""")
    private val MONTH_YEAR = re("""($MONTH_NAMES)(?:\s*/\s*(?:$MONTH_NAMES))?\s*(?:del\s+|nel\s+|di\s+|,\s*)?(\d{4})(?!\d)""")
    private val EPIFANIA = re("""epifania\s+(?:del\s+|nel\s+)?(\d{4})(?!\d)""")
    private val YEAR = re("""(?<![\d.,€$£/-])((?:19[5-9]|20\d)\d)(?![\d€$£])(?!\s*(?:€|euro|euri))""")

    /** `12`, `12,5`, `12.50` or with thousands separators: `1.500`, `1.500,50`. */
    private const val AMOUNT = """\d{1,3}(?:\.\d{3})+(?:,\d{1,2})?|\d+(?:[.,]\d{1,2})?"""
    private val THOUSANDS = Regex("""\d{1,3}(?:\.\d{3})+(?:,\d{1,2})?""")
    private const val MAX_CENTS = 1_000_000L
    private val EURO = re("""(?<![\d.,])($AMOUNT)\s*(?:€|euro\b|euri\b|eur\b)""")
    private val EURO_PREFIX = re("""(?<!\d)(?<!\d\s)€\s*($AMOUNT)(?![\d])""")
    private val NUMBER_WORDS = mapOf(
        "un" to 1, "uno" to 1, "due" to 2, "tre" to 3, "quattro" to 4, "cinque" to 5, "sei" to 6, "sette" to 7, "otto" to 8,
        "nove" to 9, "dieci" to 10, "dodici" to 12, "quindici" to 15, "venti" to 20, "trenta" to 30, "cinquanta" to 50,
    )
    private val WORD_EURO = re("""\b(${NUMBER_WORDS.keys.joinToString("|")})\s+(?:euro|euri)\b""")
    private val BARE_DECIMAL = re("""\b(?:a|per|pagato|pagati)\s+(\d+[.,]\d{2})(?![\d/.€-])""")
    private val FOREIGN = re("""\d\s*[£$]|[£$]\s*\d|\bpochi\s+[£$]""")
    private val VAGUE_AMOUNT = re("""\b(?:pochi|pochissimi|poche|pochissimo|un\s+paio\s+di|qualche)\s*(?:€|euro|euri)|\bper\s+pochissimo""")
    private val ALTERNATIVE_AMOUNTS = re("""\d+(?:[.,]\d+)?\s*(?:o|oppure)\s*\d+(?:[.,]\d+)?\s*(?:€|euro|euri)""")
    private val BEFORE_AMOUNT_CUE = re(
        """(?:circa|intorno|credo|forse|mi\s+pare|penso|probabilmente|presumibilmente|mi\s+sembra|\bsui|più\s+o\s+meno|\btipo|""" +
            """al\s+massimo|più\s+di|meno\s+di|non\s+ricordo)\b[^.;!?]{0,18}$""",
    )
    private val AFTER_AMOUNT_CUE = re(
        """^[^.;!?]{0,3}(?:o\s+giù\s+di\s+lì|mi\s+pare|penso|credo|se\s+ricordo|se\s+non\s+ricordo|mi\s+sembra|circa|più\s+o\s+meno)""",
    )
    private val DISCOUNT = re("""\b(?:sconto|sconti|scontat\w*|nominali|buono|buoni|voucher|ribass\w*|premio\s+vinto|svendit\w*)\b""")
    private val SHIPPING = re("""\b(?:spese|spedizione)\b""")
    private val BUNDLE = re(
        """insieme\s+(?:a|ai|ad|alle|agli)\s+["“«]|""" +
            """insieme\s+(?:a|ai|ad|alle|agli)\s+[^.;!?]{0,40}\b(?:di|dei|dello|degli)\s+\p{Lu}|""" +
            """insieme\s+ai?\s+due\s+(?:lp|dischi)|\bscambiat\w*""",
    )
    private val COPIES = re("""\b(?:seconda|prima|altra|vecchia|nuova)\s+copia|\bdue\s+copie|\bprese\s+due\b|\bcopia\s+precedente""")

    private val INHERITED = re("""^\s*collezione\s+\p{L}+""")
    private val NOT_INHERITED = re("""edicola|€""")
    private val EREDITATO = re("""\bereditat\w*""")
    private val OMAGGIO = re("""\bomaggio\b""")
    private val GIFT = re("""\b(?:re)?galat\w*|\bregalo\b|\bbefana\b|\bdonato\s+da\b""")
    private val BOUGHT = re(
        """\b(?:compra\w*|acquista\w*|pagat\w*|preso|prese|prenotat\w*|ordinat\w*|pre-?order|preordine|prevendita|pre-?pre-?prevendita)\b""",
    )

    private val DOUBT_AFTER_SHOP = re("""^\s*\?""")
    private val DOUBT_BEFORE_SHOP = re("""\b(?:forse|credo|probabilmente|presumibilmente|magari)\s+(?:(?:su|da|a|al|alla|allo|in|nel|nella)\s+)?(?:l[ao]\s+)?$""")
}
