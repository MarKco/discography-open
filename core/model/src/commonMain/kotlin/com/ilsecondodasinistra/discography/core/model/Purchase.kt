package com.ilsecondodasinistra.discography.core.model

/** How a copy came into the collection. Only [Purchased] copies count as spending. */
enum class PurchaseKind { Purchased, Gift, Inherited, Unknown }

/**
 * Why the notes of a copy could not be turned into a reliable purchase: the price is left empty and
 * the copy is listed as "to review" until the user fixes it.
 */
enum class ReviewFlag {
    /** "circa", "credo", "pochi euro", "10 o 15€"… */
    ApproximatePrice,
    /** Several different amounts in the note (shipping, voucher, second copy…). */
    MultiplePrices,
    /** Amount in £ or $: only euros are supported. */
    ForeignCurrency,
    /** Discount or voucher: the amount paid is not the amount written. */
    Discount,
    /** Shipping is mentioned apart from the price. */
    Shipping,
    /** Bought together with other records, or swapped: the price may be the total. */
    Bundle,
    /** The note talks about more than one copy. */
    MultipleCopies,
    /** "Discogs? O mercatino?": more than one shop, or a doubt about it. */
    UncertainShop,
}

data class Shop(val id: Long, val name: String)

/** Where, when and for how much one copy (`key` = collection instance key) was bought. */
data class Purchase(
    val key: String,
    val releaseId: Long,
    val kind: PurchaseKind,
    val shop: Shop?,
    val date: PartialDate?,
    /** Euro cents; only set for [PurchaseKind.Purchased]. */
    val priceCents: Int?,
    val review: Set<ReviewFlag>,
) {
    val needsReview: Boolean get() = review.isNotEmpty()
}

/** What a copy cost and what it is worth: the money side of a collection record. */
data class CopyMoney(val purchase: Purchase?, val value: MarketValue?, val hideRipOffs: Boolean = false) {
    /** Euro cents of a purchase that has a price. */
    val paidCents: Int? get() = purchase?.takeIf { it.kind == PurchaseKind.Purchased }?.priceCents

    /** Value minus price paid: positive for a bargain; null for a rip-off when those are hidden. */
    val savedCents: Int?
        get() = paidCents?.let { paid -> value?.let { it.cents - paid } }?.takeUnless { hideRipOffs && it < 0 }
}

/** A shop with the number of copies bought there. */
data class ShopWithCount(val shop: Shop, val copies: Int)

/** What the user typed for a copy: [shopName] is created if no shop has that name (ignoring case). */
data class PurchaseEdit(
    val kind: PurchaseKind,
    val shopName: String?,
    val date: PartialDate?,
    val priceCents: Int?,
)
