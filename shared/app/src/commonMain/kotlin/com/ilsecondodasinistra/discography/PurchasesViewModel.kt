package com.ilsecondodasinistra.discography

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.model.MarketSnapshot
import com.ilsecondodasinistra.discography.core.model.Purchase
import com.ilsecondodasinistra.discography.core.model.PurchaseEdit
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.ShopWithCount
import com.ilsecondodasinistra.discography.core.ui.PurchaseActions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** App-wide purchases (where, when, how much), exposed to every screen through `LocalPurchaseActions`. */
class PurchasesViewModel constructor(
    private val repository: PurchaseRepository,
    private val market: MarketRepository,
) : ViewModel(), PurchaseActions {

    override fun purchase(key: String): Flow<Purchase?> = repository.observe(key)

    override fun market(releaseId: Long): Flow<MarketSnapshot?> = market.observeLatest(releaseId)

    override val shops: Flow<List<ShopWithCount>> = repository.observeShopsWithCount()

    override fun save(record: RecordSummary, edit: PurchaseEdit) {
        viewModelScope.launch { repository.save(record, edit) }
    }

    override fun markReviewed(key: String) {
        viewModelScope.launch { repository.markReviewed(key) }
    }
}
