package com.ilsecondodasinistra.discography.core.catalog

import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import com.ilsecondodasinistra.discography.core.model.ReviewFlag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PurchaseOverrideTest {
    private val parsed = PurchaseDto(
        PurchaseKind.Purchased, shop = "Amazon", date = "2024-01", priceCents = null,
        review = listOf(ReviewFlag.Discount, ReviewFlag.ApproximatePrice),
    )

    private fun record(key: String, dateAdded: String) = RecordDto(
        instanceKey = key, releaseId = 1, title = "T", artistsDisplay = "A", formatDisplay = "LP",
        catalogNumber = "", labelDisplay = "", folder = "Uncategorized", dateAdded = dateAdded,
    )

    @Test
    fun setFieldsReplaceAndTheRestIsKept() {
        val result = applyOverride(parsed, PurchaseOverride("1", "d", priceCents = 2400))
        assertEquals(2400, result.priceCents)
        assertEquals("Amazon", result.shop)
        assertEquals("2024-01", result.date)
    }

    @Test
    fun theReviewFlagsAreAlwaysCleared() {
        assertEquals(emptyList<ReviewFlag>(), applyOverride(parsed, PurchaseOverride("1", "d")).review)
    }

    @Test
    fun anOverrideCanFillACopyTheParserFoundNothingAbout() {
        val result = applyOverride(null, PurchaseOverride("1", "d", shop = "Il 23", priceCents = 0))
        assertEquals(PurchaseKind.Purchased, result.kind)
        assertEquals(0, result.priceCents)
        assertNull(result.date)
    }

    @Test
    fun anOverrideAppliesOnlyToTheSameCopyOfTheSameCollection() {
        val overrides = listOf(PurchaseOverride("5", "2020-01-01"))
        assertEquals(overrides[0], overridesFor(overrides, record("5", "2020-01-01")))
        // Same release id in another collection (other "date added"): not ours.
        assertNull(overridesFor(overrides, record("5", "2021-06-01")))
        assertNull(overridesFor(overrides, record("5-2", "2020-01-01")))
    }

    @Test
    fun aCorrectionCarriesItsTimestampToThePurchase() {
        assertEquals(1234L, applyOverride(parsed, PurchaseOverride("1", "d", priceCents = 100, fixedAt = 1234)).fixedAt)
        assertEquals(0L, applyOverride(parsed, PurchaseOverride("1", "d", priceCents = 100)).fixedAt)
    }
}
