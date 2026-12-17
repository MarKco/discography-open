package com.ilsecondodasinistra.discography

import androidx.lifecycle.ViewModel
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.CreditLookup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Answers "which records does this person appear on" (main artist or credits), for the credits of the detail (`LocalCreditLookup`). */
class CreditLookupViewModel constructor(
    private val repository: CollectionRepository,
) : ViewModel(), CreditLookup {

    // Already sorted by year and title.
    override fun recordsOf(artistId: Long): Flow<List<RecordSummary>> =
        repository.observeArtistAppearances(artistId).map { appearances -> appearances.map { it.record } }
}
