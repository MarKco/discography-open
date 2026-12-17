package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.ilsecondodasinistra.discography.core.model.MarketSnapshot
import com.ilsecondodasinistra.discography.core.model.Purchase
import com.ilsecondodasinistra.discography.core.model.PurchaseEdit
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.ShopWithCount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** Where, when and for how much a copy was bought: read and edit, provided once at the app root. */
interface PurchaseActions {
    /** The purchase of the copy with this collection key; null while it has no data. */
    fun purchase(key: String): Flow<Purchase?>

    /** What Discogs says the release is worth (the newest snapshot); null without prices. */
    fun market(releaseId: Long): Flow<MarketSnapshot?>

    /** The shops, the most used first. */
    val shops: Flow<List<ShopWithCount>>

    fun save(record: RecordSummary, edit: PurchaseEdit)

    /** "Segna come rivisto". */
    fun markReviewed(key: String)

    object None : PurchaseActions {
        override fun purchase(key: String): Flow<Purchase?> = emptyFlow()
        override fun market(releaseId: Long): Flow<MarketSnapshot?> = emptyFlow()
        override val shops: Flow<List<ShopWithCount>> = emptyFlow()
        override fun save(record: RecordSummary, edit: PurchaseEdit) = Unit
        override fun markReviewed(key: String) = Unit
    }
}

val LocalPurchaseActions = staticCompositionLocalOf<PurchaseActions> { PurchaseActions.None }
