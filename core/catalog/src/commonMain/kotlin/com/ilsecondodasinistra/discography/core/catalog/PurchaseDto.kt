package com.ilsecondodasinistra.discography.core.catalog

import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.ReviewFlag
import kotlinx.serialization.Serializable

/**
 * Purchase data read from the free-text collection notes by [PurchaseNoteParser] at import time.
 * It is only a suggestion: the app copies it into the user database once, and from then on the
 * user's own edits win (see `PurchaseSeedPlan`).
 *
 * [date] is `2016`, `2016-03` or `2016-03-17` (see `PartialDate`); [priceCents] is in euros and is
 * left null whenever [review] says the note was not clear enough.
 *
 * [fixedAt] (epoch millis, 0 = just a suggestion) marks a purchase checked against a document (a Discogs
 * order): the seeder rewrites the row of a copy whose own `updatedAt` is older than this, once (the row then
 * gets `updatedAt = fixedAt`); an edit the user makes afterwards is newer and stays.
 */
@Serializable
data class PurchaseDto(
    val kind: PurchaseKind = PurchaseKind.Unknown,
    val shop: String? = null,
    val date: String? = null,
    val priceCents: Int? = null,
    val review: List<ReviewFlag> = emptyList(),
    val fixedAt: Long = 0,
)
